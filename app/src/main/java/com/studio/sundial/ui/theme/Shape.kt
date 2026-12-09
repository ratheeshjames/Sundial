package com.studio.sundial.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val SundialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
object SundialExpressiveShapes {
    val card: Shape = RoundedCornerShape(24.dp)
    val cardCompact: Shape = RoundedCornerShape(18.dp)
    val pill: Shape = CircleShape
    val asymmetricHero: Shape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 12.dp,
        bottomStart = 12.dp,
        bottomEnd = 28.dp
    )
    val asymmetricSheetTop: Shape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
    )
    val flipClockTile: Shape = RoundedCornerShape(22.dp)
}
