package com.studio.sundial.ui.focus

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * High-contrast OLED dark Fullscreen Split-Flap Flip Clock with 4 large digit cards
 * (MM top, SS bottom), top-left dismiss X, top-right mute / wall-clock / wake-lock toggles,
 * and a bottom circular Play/Pause button.
 */
@Composable
fun FullscreenFlipClockScreen(
    onExit: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isAmbientPlaying by viewModel.isAmbientPlaying.collectAsStateWithLifecycle()

    var showWallClock by remember { mutableStateOf(false) }
    var keepScreenAwake by remember(preferences.keepScreenOn) { mutableStateOf(preferences.keepScreenOn) }
    var currentWallTime by remember { mutableStateOf(LocalTime.now()) }

    val context = LocalContext.current
    DisposableEffect(keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(showWallClock) {
        while (showWallClock) {
            currentWallTime = LocalTime.now()
            delay(1_000L)
        }
    }

    val topPair = if (showWallClock) "%02d".format(currentWallTime.hour) else timerState.minutesPart
    val bottomPair = if (showWallClock) "%02d".format(currentWallTime.minute) else timerState.secondsPart

    val oledBlack = Color(0xFF000000)
    val cardSurface = Color(0xFF141414)
    val cardBorder = Color(0xFF282828)
    val digitInk = Color(0xFFF6F2EE)
    val subtleInk = Color(0xFF9C948E)
    val accentColor = MaterialTheme.colorScheme.primary

    val taskCaption = timerState.activeTaskTitle?.let {
        redactIfStealth(it, preferences.stealthRedactionMode)
    } ?: timerState.phase.label

    Surface(
        color = oledBlack,
        contentColor = digitInk,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top-left dismiss X
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .minimumInteractiveComponentSize()
                    .testTag("flip_clock_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_back),
                    tint = digitInk
                )
            }

            // Top-right mute, wall-clock, and wake-lock toggles
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = viewModel::toggleAmbientMute,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flip_clock_mute_toggle")
                ) {
                    Icon(
                        imageVector = if (isAmbientPlaying) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = if (isAmbientPlaying) "Mute ambient audio" else "Unmute ambient audio",
                        tint = if (isAmbientPlaying) accentColor else subtleInk
                    )
                }
                IconButton(
                    onClick = { showWallClock = !showWallClock },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flip_clock_wall_toggle")
                ) {
                    Icon(
                        imageVector = if (showWallClock) Icons.Filled.Schedule else Icons.Filled.Timer,
                        contentDescription = if (showWallClock) "Switch to session timer" else "Switch to wall clock",
                        tint = if (showWallClock) accentColor else subtleInk
                    )
                }
                IconButton(
                    onClick = {
                        keepScreenAwake = !keepScreenAwake
                        viewModel.setKeepScreenOn(keepScreenAwake)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flip_clock_wakelock_toggle")
                ) {
                    Icon(
                        imageVector = if (keepScreenAwake) Icons.Filled.LightMode else Icons.Outlined.LightMode,
                        contentDescription = if (keepScreenAwake) "Disable wake-lock" else "Keep screen awake",
                        tint = if (keepScreenAwake) accentColor else subtleInk
                    )
                }
            }

            // Center 4 large split-flap digit cards (MM top, SS bottom)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (showWallClock) "LOCAL TIME" else "${timerState.phase.label.uppercase()} · $taskCaption",
                    style = MaterialTheme.typography.labelLarge,
                    color = subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Top Row: Minutes (or Hours in Wall Clock mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SplitFlapSingleDigitCard(
                        digit = topPair.getOrElse(0) { '0' },
                        surfaceColor = cardSurface,
                        borderColor = cardBorder,
                        digitColor = digitInk,
                        hingeColor = oledBlack,
                        modifier = Modifier.weight(1f)
                    )
                    SplitFlapSingleDigitCard(
                        digit = topPair.getOrElse(1) { '0' },
                        surfaceColor = cardSurface,
                        borderColor = cardBorder,
                        digitColor = digitInk,
                        hingeColor = oledBlack,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom Row: Seconds (or Minutes in Wall Clock mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SplitFlapSingleDigitCard(
                        digit = bottomPair.getOrElse(0) { '0' },
                        surfaceColor = cardSurface,
                        borderColor = cardBorder,
                        digitColor = accentColor,
                        hingeColor = oledBlack,
                        modifier = Modifier.weight(1f)
                    )
                    SplitFlapSingleDigitCard(
                        digit = bottomPair.getOrElse(1) { '0' },
                        surfaceColor = cardSurface,
                        borderColor = cardBorder,
                        digitColor = accentColor,
                        hingeColor = oledBlack,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom circular Play / Pause button
            FilledIconButton(
                onClick = viewModel::togglePlayPause,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(68.dp)
                    .testTag("flip_clock_toggle_button")
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (timerState.isRunning) {
                        stringResource(R.string.action_pause_session)
                    } else {
                        stringResource(R.string.action_start_session)
                    },
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun SplitFlapSingleDigitCard(
    digit: Char,
    surfaceColor: Color,
    borderColor: Color,
    digitColor: Color,
    hingeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = SundialExpressiveShapes.flipClockTile,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(148.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                style = SundialTabularStyles.flipClockDigit,
                color = digitColor
            )
            // Classic mechanical split-flap center hinge line
            HorizontalDivider(
                color = hingeColor.copy(alpha = 0.85f),
                thickness = 3.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
