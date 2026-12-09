package com.studio.sundial.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalCircadianPalette = staticCompositionLocalOf<CircadianFocusPalette> {
    circadianPaletteFor(CircadianPhase.DAWN_AMBER, darkTheme = false)
}

object SundialTheme {
    val circadianPalette: CircadianFocusPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCircadianPalette.current
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SundialTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    oledPitchBlack: Boolean = false,
    circadianPhase: CircadianPhase = CircadianPhase.fromCurrentHour(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SundialDarkColorScheme
        else -> SundialLightColorScheme
    }

    val colorScheme = if (darkTheme && oledPitchBlack) {
        baseScheme.withOledPitchBlack()
    } else {
        baseScheme
    }

    val circadianPalette = circadianPaletteFor(phase = circadianPhase, darkTheme = darkTheme)

    CompositionLocalProvider(LocalCircadianPalette provides circadianPalette) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = SundialShapes,
            typography = SundialTypography,
            content = content
        )
    }
}
