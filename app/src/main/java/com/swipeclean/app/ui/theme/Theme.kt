package com.swipeclean.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SwipeColors {
    val Background = Color(0xFF0B0D12)
    val Surface = Color(0xFF141822)
    val SurfaceElevated = Color(0xFF1C2230)
    val Border = Color(0xFF252D3F)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val KeepGreen = Color(0xFF22C55E)
    val TrashRed = Color(0xFFEF4444)
    val AccentBlue = Color(0xFF3B82F6)
    val AccentAmber = Color(0xFFF59E0B)
}

private val DarkColorScheme = darkColorScheme(
    primary = SwipeColors.AccentBlue,
    onPrimary = Color.White,
    secondary = SwipeColors.KeepGreen,
    onSecondary = Color.Black,
    error = SwipeColors.TrashRed,
    onError = Color.White,
    background = SwipeColors.Background,
    onBackground = SwipeColors.TextPrimary,
    surface = SwipeColors.Surface,
    onSurface = SwipeColors.TextPrimary,
    surfaceVariant = SwipeColors.SurfaceElevated,
    onSurfaceVariant = SwipeColors.TextSecondary,
    outline = SwipeColors.Border
)

@Composable
fun SwipeCleanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
