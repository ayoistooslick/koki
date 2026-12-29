package com.koki.ui.theme

import androidx.compose.material3.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3D9B79),
    secondary = Color(0xFFE98E69),
    background = Color(0xFFFFF8EE),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF24342F),
    onSurface = Color(0xFF24342F)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8F36B),
    secondary = Color(0xFFFFB08A),
    background = Color(0xFF1A2420),
    surface = Color(0xFF24342F),
    onBackground = Color(0xFFF4D7AE),
    onSurface = Color(0xFFF4D7AE)
)

@Composable
fun KokiTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
