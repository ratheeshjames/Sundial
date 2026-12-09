package com.studio.sundial.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R
import com.studio.sundial.MainActivity
import com.studio.sundial.data.preferences.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Resilient foreground service that keeps Sundial's active Pomodoro countdown visible on the
 * lock screen and notification shade with inline Pause/Resume, Stop, and +5m Extend actions,
 * while coordinating Strict Mode hardware sensors.
 */
@AndroidEntryPoint
class FocusTimerService : Service() {

    @Inject
    lateinit var timerEngine: FocusTimerEngine

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var strictModeEnforcer: StrictModeEnforcer

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var lastNotificationTimeText: String = ""
    private var lastNotificationStatus: TimerRunStatus? = null
    private var isInForeground: Boolean = false

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE_RESUME -> timerEngine.togglePlayPause()
            ACTION_STOP -> {
                timerEngine.stopAndReset()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_EXTEND_5M -> timerEngine.extendSession(5)
            ACTION_START_OR_SYNC, null -> Unit
        }

        promoteToForeground(timerEngine.state.value, stealthEnabled = false)
        observeEngineAndPreferences()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        observerJob?.cancel()
        strictModeEnforcer.stopFlipMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeEngineAndPreferences() {
        if (observerJob != null) return
        observerJob = serviceScope.launch {
            combine(
                timerEngine.state,
                preferencesRepository.userPreferencesFlow
            ) { snapshot, prefs -> snapshot to prefs }
                .collectLatest { (snapshot, prefs) ->
                    if (prefs.strictModeEnabled && prefs.strictFlipPhone && snapshot.isRunning) {
                        strictModeEnforcer.startFlipMonitoring()
                    } else {
                        strictModeEnforcer.stopFlipMonitoring()
                    }

                    if (!snapshot.isSessionActive) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@collectLatest
                    }

                    val timeText = snapshot.formattedTime
                    if (timeText != lastNotificationTimeText || snapshot.status != lastNotificationStatus) {
                        lastNotificationTimeText = timeText
                        lastNotificationStatus = snapshot.status
                        updateNotification(snapshot, prefs.stealthRedactionMode)
                    }
                }
        }
    }

    private fun promoteToForeground(snapshot: FocusTimerSnapshot, stealthEnabled: Boolean) {
        val notification = buildNotification(snapshot, stealthEnabled)
        if (!isInForeground) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isInForeground = true
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(snapshot: FocusTimerSnapshot, stealthEnabled: Boolean) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(snapshot, stealthEnabled))
    }

    private fun buildNotification(
        snapshot: FocusTimerSnapshot,
        stealthEnabled: Boolean
    ): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_CONTENT,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeLabel = if (snapshot.isRunning) {
            getString(R.string.action_pause_session)
        } else {
            getString(R.string.action_resume_session)
        }

        val taskLabel = when {
            stealthEnabled -> getString(R.string.stealth_redacted_task)
            !snapshot.activeTaskTitle.isNullOrBlank() -> snapshot.activeTaskTitle
            else -> getString(R.string.focus_studio_title)
        }

        val statusSuffix = if (snapshot.isPaused) " · Paused" else ""
        val contentTitle = "${snapshot.formattedTime} · ${snapshot.phase.label}$statusSuffix"
        val contentText = buildString {
            append(taskLabel)
            if (snapshot.isFaceDownDetected) {
                append(" · Face-down active")
            }
            snapshot.strictBlockedPackageAlert?.let {
                append(" · Distraction detected")
            }
        }

        return NotificationCompat.Builder(this, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setContentIntent(contentPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(
                0,
                pauseResumeLabel,
                serviceActionIntent(ACTION_PAUSE_RESUME, REQ_PAUSE_RESUME)
            )
            .addAction(
                0,
                getString(R.string.focus_stop_session),
                serviceActionIntent(ACTION_STOP, REQ_STOP)
            )
            .addAction(
                0,
                getString(R.string.focus_extend_5m),
                serviceActionIntent(ACTION_EXTEND_5M, REQ_EXTEND)
            )
            .build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, FocusTimerService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            getString(R.string.focus_notification_channel_timer),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent lock-screen Pomodoro countdown controls"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            getString(R.string.focus_notification_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "End-of-session alerts and exact task reminders"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(timerChannel)
        nm.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_TIMER = "sundial_focus_timer_channel"
        const val CHANNEL_ALERTS = "sundial_focus_alerts_channel"
        const val NOTIFICATION_ID = 4201

        const val ACTION_START_OR_SYNC = "com.studio.sundial.action.START_OR_SYNC"
        const val ACTION_PAUSE_RESUME = "com.studio.sundial.action.PAUSE_RESUME"
        const val ACTION_STOP = "com.studio.sundial.action.STOP"
        const val ACTION_EXTEND_5M = "com.studio.sundial.action.EXTEND_5M"

        private const val REQ_CONTENT = 100
        private const val REQ_PAUSE_RESUME = 101
        private const val REQ_STOP = 102
        private const val REQ_EXTEND = 103
    }
}
