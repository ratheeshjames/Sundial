package com.studio.sundial.ui.components

import androidx.compose.ui.graphics.Color
import com.studio.sundial.data.local.TaskPriority

/**
 * Safely parses a 6- or 8-digit hex string (e.g. "#B54924") into a Compose [Color].
 */
fun parseHexColor(hex: String, fallback: Color = Color(0xFFB54924)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun TaskPriority.composeColor(defaultColor: Color): Color {
    return if (this == TaskPriority.NONE) {
        defaultColor
    } else {
        parseHexColor(colorHex, defaultColor)
    }
}

fun formatMinutesAsHhMm(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return "%02d:%02d".format(h, m)
}

fun formatDurationCompact(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
