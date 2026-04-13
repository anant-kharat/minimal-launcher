package com.minimalauncher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AccentGreen = Color(0xFF4CAF50)
val AccentRed = Color(0xFFE53935)
val AccentAmber = Color(0xFFFFB300)
val DimText = Color(0xFF888888)

private val LauncherColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF111111),
    onSurface = Color.White,
    secondary = DimText,
    onSecondary = Color.Black,
    error = AccentRed,
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LauncherColorScheme,
        content = content,
    )
}
