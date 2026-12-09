package com.studio.sundial.service

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class StrictPermissionReadiness(
    val notificationsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false
) {
    /** Lock Phone requires Overlay + Notifications (x/2). */
    val lockPhoneReadyCount: Int
        get() = (if (notificationsGranted) 1 else 0) + (if (overlayGranted) 1 else 0)

    /** Block Apps requires Usage Access + Overlay + Notification Listener (x/3). */
    val blockAppsReadyCount: Int
        get() = (if (usageAccessGranted) 1 else 0) +
            (if (overlayGranted) 1 else 0) +
            (if (notificationListenerGranted) 1 else 0)
}

data class InstalledAppItem(
    val packageName: String,
    val label: String
)

/**
 * Hardware sensor and system-permission helper for Sundial's Strict Mode rules:
 * - Face-down detection via [Sensor.TYPE_ACCELEROMETER] (strictFlipPhone)
 * - Foreground package monitoring via [UsageStatsManager] (strictBlockApps)
 * - Permission readiness counters: Permissions (x/2) and Permissions (x/3)
 */
@Singleton
class StrictModeEnforcer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _isFaceDown = MutableStateFlow(false)
    val isFaceDown: StateFlow<Boolean> = _isFaceDown.asStateFlow()

    private var flipListenerRegistered = false

    private val flipListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER && event.values.size >= 3) {
                val z = event.values[2]
                // Z < -7.5 m/s^2 indicates screen face-down on a flat desk surface
                _isFaceDown.value = z < -7.5f
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun startFlipMonitoring() {
        if (flipListenerRegistered || accelerometer == null) return
        sensorManager?.registerListener(
            flipListener,
            accelerometer,
            SensorManager.SENSOR_DELAY_NORMAL
        )
        flipListenerRegistered = true
    }

    fun stopFlipMonitoring() {
        if (!flipListenerRegistered) return
        sensorManager?.unregisterListener(flipListener)
        flipListenerRegistered = false
        _isFaceDown.value = false
    }

    /**
     * Checks recent UsageStats foreground transitions and returns a matching blocked package
     * if the user switched into one while Strict Mode App Blocking is active.
     */
    fun detectBlockedForegroundPackage(blockedPackages: Set<String>): String? {
        if (blockedPackages.isEmpty() || !isUsageAccessGranted()) return null
        val usageStatsManager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 15_000L
        return runCatching {
            val events = usageStatsManager.queryEvents(startTime, endTime)
            val event = UsageEvents.Event()
            var latestForegroundPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                if (isResumed) {
                    latestForegroundPkg = event.packageName
                }
            }
            if (latestForegroundPkg != null &&
                latestForegroundPkg != context.packageName &&
                latestForegroundPkg in blockedPackages
            ) {
                latestForegroundPkg
            } else {
                null
            }
        }.getOrNull()
    }

    fun checkPermissionReadiness(): StrictPermissionReadiness {
        return StrictPermissionReadiness(
            notificationsGranted = isNotificationsGranted(),
            overlayGranted = Settings.canDrawOverlays(context),
            usageAccessGranted = isUsageAccessGranted(),
            notificationListenerGranted = isNotificationListenerGranted()
        )
    }

    fun isNotificationsGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isUsageAccessGranted(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isNotificationListenerGranted(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun queryLaunchableApps(): List<InstalledAppItem> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val apps = resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().takeIf { !it.isNullOrEmpty() } ?: pkg
                InstalledAppItem(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }

        return if (apps.isNotEmpty()) {
            apps
        } else {
            // Sensible curated distraction packages when package visibility is restricted on newer Android
            listOf(
                InstalledAppItem("com.google.android.youtube", "YouTube"),
                InstalledAppItem("com.instagram.android", "Instagram"),
                InstalledAppItem("com.zhiliaoapp.musically", "TikTok"),
                InstalledAppItem("com.reddit.frontpage", "Reddit"),
                InstalledAppItem("com.twitter.android", "X / Twitter"),
                InstalledAppItem("com.whatsapp", "WhatsApp"),
                InstalledAppItem("com.discord", "Discord"),
                InstalledAppItem("com.netflix.mediaclient", "Netflix")
            )
        }
    }
}
