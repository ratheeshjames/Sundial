package com.studio.sundial

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.preferences.ThemeMode
import com.studio.sundial.ui.components.LocalSundialPermissions
import com.studio.sundial.ui.components.SundialPermissionController
import com.studio.sundial.ui.navigation.SundialAppShell
import com.studio.sundial.ui.navigation.SundialPrivacyLockScreen
import com.studio.sundial.ui.state.SundialStudioViewModel
import com.studio.sundial.ui.theme.SundialTheme
import com.studio.sundial.widget.SundialWidgetIntents
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val studioViewModel: SundialStudioViewModel by viewModels()
    private val pendingWidgetDestination = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeWidgetIntent(intent)

        setContent {
            val preferences by studioViewModel.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep status & navigation bars cleanly styled with edge-to-edge rendering
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            // Runtime permission snapshot & launchers
            var permissionRefreshTick by remember { mutableIntStateOf(0) }
            val notificationLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                permissionRefreshTick++
            }
            val settingsActivityLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                permissionRefreshTick++
            }

            val lifecycleOwner = LocalLifecycleOwner.current

            // Biometric / Device-Credential Privacy Gate state
            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            var lockStatusMessage by remember { mutableStateOf<String?>(null) }
            var canFallbackUnlock by remember { mutableStateOf(false) }

            val triggerBiometricAuth = remember {
                {
                    launchBiometricAuthentication(
                        onSuccess = {
                            lockStatusMessage = null
                            canFallbackUnlock = false
                            isUnlocked = true
                        },
                        onFailureMessage = { message, allowFallback ->
                            lockStatusMessage = message
                            canFallbackUnlock = allowFallback
                        }
                    )
                }
            }

            DisposableEffect(lifecycleOwner, preferences.biometricLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> permissionRefreshTick++
                        Lifecycle.Event.ON_STOP -> {
                            if (preferences.biometricLockEnabled) {
                                isUnlocked = false
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(preferences.biometricLockEnabled, isUnlocked) {
                if (!preferences.biometricLockEnabled) {
                    isUnlocked = true
                    lockStatusMessage = null
                    canFallbackUnlock = false
                } else if (!isUnlocked) {
                    triggerBiometricAuth()
                }
            }

            val permissionController = remember(permissionRefreshTick) {
                SundialPermissionController(
                    notificationsGranted = checkNotificationPermission(),
                    exactAlarmsGranted = checkExactAlarmPermission(),
                    batteryUnrestricted = checkBatteryOptimizationIgnored(),
                    overlayGranted = Settings.canDrawOverlays(this@MainActivity),
                    usageAccessGranted = checkUsageAccessPermission(),
                    notificationListenerGranted = checkNotificationListenerPermission(),
                    requestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppNotificationSettings(settingsActivityLauncher::launch)
                        }
                    },
                    openExactAlarmSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            settingsActivityLauncher.launch(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:$packageName")
                                }
                            )
                        }
                    },
                    openBatteryOptimizationSettings = {
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        settingsActivityLauncher.launch(intent)
                    },
                    openOverlaySettings = {
                        settingsActivityLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                        )
                    },
                    openUsageAccessSettings = {
                        runCatching {
                            settingsActivityLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        }
                    },
                    openNotificationListenerSettings = {
                        runCatching {
                            settingsActivityLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    },
                    refreshPermissions = { permissionRefreshTick++ }
                )
            }

            SundialTheme(
                darkTheme = darkTheme,
                dynamicColor = preferences.useDynamicColor,
                oledPitchBlack = preferences.oledPitchBlack,
                circadianPhase = preferences.circadianMode.resolvePhase()
            ) {
                CompositionLocalProvider(LocalSundialPermissions provides permissionController) {
                    if (preferences.biometricLockEnabled && !isUnlocked) {
                        SundialPrivacyLockScreen(
                            statusMessage = lockStatusMessage,
                            canFallbackUnlock = canFallbackUnlock,
                            onRequestAuthenticate = triggerBiometricAuth,
                            onFallbackUnlock = { isUnlocked = true }
                        )
                    } else {
                        SundialAppShell(
                            viewModel = studioViewModel,
                            onLockNow = {
                                if (preferences.biometricLockEnabled) {
                                    isUnlocked = false
                                }
                            },
                            pendingWidgetDestination = pendingWidgetDestination.value,
                            onConsumeWidgetDestination = { pendingWidgetDestination.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(SundialWidgetIntents.EXTRA_LAUNCH_DESTINATION) ?: return
        val bindTaskId = intent.getLongExtra(SundialWidgetIntents.EXTRA_BIND_TASK_ID, -1L)
            .takeIf { it > 0L }
        val autoStart = intent.getBooleanExtra(SundialWidgetIntents.EXTRA_AUTO_START_FOCUS, false)
        pendingWidgetDestination.value = destination
        if (bindTaskId != null || autoStart) {
            studioViewModel.handleWidgetLaunch(taskId = bindTaskId, autoStartFocus = autoStart)
        }
        intent.removeExtra(SundialWidgetIntents.EXTRA_LAUNCH_DESTINATION)
        intent.removeExtra(SundialWidgetIntents.EXTRA_BIND_TASK_ID)
        intent.removeExtra(SundialWidgetIntents.EXTRA_AUTO_START_FOCUS)
    }

    private fun launchBiometricAuthentication(
        onSuccess: () -> Unit,
        onFailureMessage: (message: String, allowFallback: Boolean) -> Unit
    ) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onFailureMessage(getString(R.string.lock_error_unavailable), true)
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFailureMessage(errString.toString(), false)
                }

                override fun onAuthenticationFailed() {
                    onFailureMessage("Authentication not recognized. Try again.", false)
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lock_prompt_title))
            .setSubtitle(getString(R.string.lock_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }
    }

    private fun checkExactAlarmPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    private fun checkBatteryOptimizationIgnored(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java)
        return powerManager?.isIgnoringBatteryOptimizations(packageName) == true
    }

    private fun checkUsageAccessPermission(): Boolean {
        val appOps = getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun checkNotificationListenerPermission(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(packageName)
    }

    private fun openAppNotificationSettings(launch: (Intent) -> Unit) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        launch(intent)
    }
}
