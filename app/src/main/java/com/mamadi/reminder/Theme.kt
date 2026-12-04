package com.mamadi.reminder

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0FF),
    onPrimaryContainer = Color(0xFF14137A),
    secondary = Color(0xFF0D9488),
    background = Color(0xFFF8F7FF),
    surface = Color(0xFFF8F7FF)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA5A6FF),
    onPrimary = Color(0xFF1B1A8F),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE0E0FF),
    secondary = Color(0xFF5EEAD4),
    background = Color(0xFF111118),
    surface = Color(0xFF111118)
)

@Composable
fun MamadiTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkScheme else LightScheme, content = content)
}
