package com.studio.sundial.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.time.LocalTime

// Warm Terracotta & Slate-Sage Editorial Fallback Palette (Light)
val TerracottaPrimaryLight = Color(0xFFB54924)
val OnTerracottaPrimaryLight = Color(0xFFFFFFFF)
val TerracottaPrimaryContainerLight = Color(0xFFFFDBD0)
val OnTerracottaPrimaryContainerLight = Color(0xFF3C0E00)

val SlateSageSecondaryLight = Color(0xFF476359)
val OnSlateSageSecondaryLight = Color(0xFFFFFFFF)
val SlateSageSecondaryContainerLight = Color(0xFFC9E8DB)
val OnSlateSageSecondaryContainerLight = Color(0xFF032018)

val SunlitOchreTertiaryLight = Color(0xFF7D5700)
val OnSunlitOchreTertiaryLight = Color(0xFFFFFFFF)
val SunlitOchreTertiaryContainerLight = Color(0xFFFFDEA6)
val OnSunlitOchreTertiaryContainerLight = Color(0xFF271900)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

// Warm Travertine Light Tonal Surface Container Hierarchy
val SurfaceLight = Color(0xFFFCF7F2)
val OnSurfaceLight = Color(0xFF211A16)
val SurfaceVariantLight = Color(0xFFF3E4DB)
val OnSurfaceVariantLight = Color(0xFF52443C)
val OutlineLight = Color(0xFF85746B)
val OutlineVariantLight = Color(0xFFD7C3B8)
val InverseSurfaceLight = Color(0xFF372F2A)
val InverseOnSurfaceLight = Color(0xFFFCEEE6)
val InversePrimaryLight = Color(0xFFFFB59C)
val SurfaceTintLight = TerracottaPrimaryLight
val ScrimLight = Color(0xFF000000)

val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF8F1EA)
val SurfaceContainerLight = Color(0xFFF2E9E1)
val SurfaceContainerHighLight = Color(0xFFECE2D9)
val SurfaceContainerHighestLight = Color(0xFFE5DAD0)

// Warm Terracotta & Slate-Sage Editorial Fallback Palette (Dark)
val TerracottaPrimaryDark = Color(0xFFFFB59C)
val OnTerracottaPrimaryDark = Color(0xFF621E04)
val TerracottaPrimaryContainerDark = Color(0xFF8B3212)
val OnTerracottaPrimaryContainerDark = Color(0xFFFFDBD0)

val SlateSageSecondaryDark = Color(0xFFADCCC0)
val OnSlateSageSecondaryDark = Color(0xFF19362C)
val SlateSageSecondaryContainerDark = Color(0xFF304B42)
val OnSlateSageSecondaryContainerDark = Color(0xFFC9E8DB)

val SunlitOchreTertiaryDark = Color(0xFFF5BF54)
val OnSunlitOchreTertiaryDark = Color(0xFF422C00)
val SunlitOchreTertiaryContainerDark = Color(0xFF5F4100)
val OnSunlitOchreTertiaryContainerDark = Color(0xFFFFDEA6)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

// Warm Espresso Dark Tonal Surface Container Hierarchy
val SurfaceDark = Color(0xFF171210)
val OnSurfaceDark = Color(0xFFEDE0D9)
val SurfaceVariantDark = Color(0xFF52443C)
val OnSurfaceVariantDark = Color(0xFFD7C3B8)
val OutlineDark = Color(0xFF9F8D83)
val OutlineVariantDark = Color(0xFF52443C)
val InverseSurfaceDark = Color(0xFFEDE0D9)
val InverseOnSurfaceDark = Color(0xFF362F2B)
val InversePrimaryDark = Color(0xFFB54924)
val SurfaceTintDark = TerracottaPrimaryDark
val ScrimDark = Color(0xFF000000)

val SurfaceContainerLowestDark = Color(0xFF120D0B)
val SurfaceContainerLowDark = Color(0xFF201A17)
val SurfaceContainerDark = Color(0xFF241E1B)
val SurfaceContainerHighDark = Color(0xFF2F2824)
val SurfaceContainerHighestDark = Color(0xFF3A332F)

// True OLED Pitch-Black Tonal Container Steps
val OledPitchBlack = Color(0xFF000000)
val OledContainerLow = Color(0xFF0A0908)
val OledContainer = Color(0xFF12100E)
val OledContainerHigh = Color(0xFF1A1715)
val OledContainerHighest = Color(0xFF24201D)

val SundialLightColorScheme: ColorScheme = lightColorScheme(
    primary = TerracottaPrimaryLight,
    onPrimary = OnTerracottaPrimaryLight,
    primaryContainer = TerracottaPrimaryContainerLight,
    onPrimaryContainer = OnTerracottaPrimaryContainerLight,
    secondary = SlateSageSecondaryLight,
    onSecondary = OnSlateSageSecondaryLight,
    secondaryContainer = SlateSageSecondaryContainerLight,
    onSecondaryContainer = OnSlateSageSecondaryContainerLight,
    tertiary = SunlitOchreTertiaryLight,
    onTertiary = OnSunlitOchreTertiaryLight,
    tertiaryContainer = SunlitOchreTertiaryContainerLight,
    onTertiaryContainer = OnSunlitOchreTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    inversePrimary = InversePrimaryLight,
    surfaceTint = SurfaceTintLight,
    scrim = ScrimLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight
)

val SundialDarkColorScheme: ColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = OnTerracottaPrimaryDark,
    primaryContainer = TerracottaPrimaryContainerDark,
    onPrimaryContainer = OnTerracottaPrimaryContainerDark,
    secondary = SlateSageSecondaryDark,
    onSecondary = OnSlateSageSecondaryDark,
    secondaryContainer = SlateSageSecondaryContainerDark,
    onSecondaryContainer = OnSlateSageSecondaryContainerDark,
    tertiary = SunlitOchreTertiaryDark,
    onTertiary = OnSunlitOchreTertiaryDark,
    tertiaryContainer = SunlitOchreTertiaryContainerDark,
    onTertiaryContainer = OnSunlitOchreTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    inversePrimary = InversePrimaryDark,
    surfaceTint = SurfaceTintDark,
    scrim = ScrimDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark
)

fun ColorScheme.withOledPitchBlack(): ColorScheme = copy(
    surface = OledPitchBlack,
    background = OledPitchBlack,
    surfaceContainerLowest = OledPitchBlack,
    surfaceContainerLow = OledContainerLow,
    surfaceContainer = OledContainer,
    surfaceContainerHigh = OledContainerHigh,
    surfaceContainerHighest = OledContainerHighest
)

/**
 * Circadian Focus Palette tokens tuned for the Pomodoro Focus Studio across four solar phases.
 */
enum class CircadianPhase(val label: String, val solarWindow: String) {
    DAWN_AMBER("Dawn Amber", "05:00 – 10:59"),
    MIDDAY_CRISP_SKY("Midday Crisp Sky", "11:00 – 16:59"),
    DUSK_INDIGO("Dusk Indigo", "17:00 – 20:59"),
    STARLIT_NIGHT("Starlit Night", "21:00 – 04:59");

    companion object {
        fun fromCurrentHour(hour: Int = LocalTime.now().hour): CircadianPhase = when (hour) {
            in 5..10 -> DAWN_AMBER
            in 11..16 -> MIDDAY_CRISP_SKY
            in 17..20 -> DUSK_INDIGO
            else -> STARLIT_NIGHT
        }
    }
}

@Immutable
data class CircadianFocusPalette(
    val phase: CircadianPhase,
    val dialAccent: Color,
    val dialTrack: Color,
    val horizonStart: Color,
    val horizonEnd: Color,
    val studioInk: Color,
    val studioSubtleInk: Color,
    val glowHighlight: Color
)

fun circadianPaletteFor(phase: CircadianPhase, darkTheme: Boolean): CircadianFocusPalette =
    when (phase) {
        CircadianPhase.DAWN_AMBER -> if (darkTheme) {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFFF3AD61),
                dialTrack = Color(0xFF3E2B1E),
                horizonStart = Color(0xFF3A2316),
                horizonEnd = Color(0xFF1F1612),
                studioInk = Color(0xFFFFEFE0),
                studioSubtleInk = Color(0xFFD8B99D),
                glowHighlight = Color(0xFFD96B43)
            )
        } else {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFFC85D2A),
                dialTrack = Color(0xFFF2DAC7),
                horizonStart = Color(0xFFFFEFE0),
                horizonEnd = Color(0xFFF8DFC7),
                studioInk = Color(0xFF331B0E),
                studioSubtleInk = Color(0xFF704D38),
                glowHighlight = Color(0xFFEAA148)
            )
        }

        CircadianPhase.MIDDAY_CRISP_SKY -> if (darkTheme) {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFF7EC5D6),
                dialTrack = Color(0xFF1F3238),
                horizonStart = Color(0xFF152830),
                horizonEnd = Color(0xFF121A1D),
                studioInk = Color(0xFFE4F4F8),
                studioSubtleInk = Color(0xFFA2C2CB),
                glowHighlight = Color(0xFF5FA693)
            )
        } else {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFF286E82),
                dialTrack = Color(0xFFD2E7EC),
                horizonStart = Color(0xFFEAF5F8),
                horizonEnd = Color(0xFFD9EAE8),
                studioInk = Color(0xFF0E2930),
                studioSubtleInk = Color(0xFF42626A),
                glowHighlight = Color(0xFF478879)
            )
        }

        CircadianPhase.DUSK_INDIGO -> if (darkTheme) {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFFA9A6F2),
                dialTrack = Color(0xFF292746),
                horizonStart = Color(0xFF241E3E),
                horizonEnd = Color(0xFF161325),
                studioInk = Color(0xFFECEBFF),
                studioSubtleInk = Color(0xFFB7B4DC),
                glowHighlight = Color(0xFFE18C67)
            )
        } else {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFF4C4996),
                dialTrack = Color(0xFFDCDCF7),
                horizonStart = Color(0xFFEEEEFC),
                horizonEnd = Color(0xFFF4E2DB),
                studioInk = Color(0xFF1B1942),
                studioSubtleInk = Color(0xFF53507A),
                glowHighlight = Color(0xFFC56B49)
            )
        }

        CircadianPhase.STARLIT_NIGHT -> if (darkTheme) {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFFD8C289),
                dialTrack = Color(0xFF1E2230),
                horizonStart = Color(0xFF10131F),
                horizonEnd = Color(0xFF07080E),
                studioInk = Color(0xFFF3EFE2),
                studioSubtleInk = Color(0xFF9EA5BC),
                glowHighlight = Color(0xFF7B8EC8)
            )
        } else {
            CircadianFocusPalette(
                phase = phase,
                dialAccent = Color(0xFF303B5C),
                dialTrack = Color(0xFFD5DBE8),
                horizonStart = Color(0xFFE7EBF4),
                horizonEnd = Color(0xFFDCE1EC),
                studioInk = Color(0xFF13192B),
                studioSubtleInk = Color(0xFF4A5470),
                glowHighlight = Color(0xFF9A7C38)
            )
        }
    }
