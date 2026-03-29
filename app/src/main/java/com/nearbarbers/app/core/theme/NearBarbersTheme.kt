package com.nearbarbers.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark Theme Colors (Primary - like the mockup)
private val NearBarbersGreen = Color(0xFF4CAF50)
private val DarkBg = Color(0xFF121212)
private val DarkCard = Color(0xFF1E1E1E)
private val DarkText = Color(0xFFFFFFFF)
private val GoldAccent = Color(0xFFFFB74D)

private val LightColors = lightColorScheme(
    primary = NearBarbersGreen,
    secondary = Color(0xFF264653),
    tertiary = GoldAccent,
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    error = Color(0xFFE74C3C),
    onBackground = Color(0xFF000000),
    onSurface = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = NearBarbersGreen,
    secondary = Color(0xFF66BB6A),
    tertiary = GoldAccent,
    background = DarkBg,
    surface = DarkCard,
    error = Color(0xFFE74C3C),
    onBackground = DarkText,
    onSurface = DarkText,
    onPrimary = Color(0xFF000000)
)

@Composable
fun NearBarbersTheme(
    darkTheme: Boolean = true,  // Force dark theme by default
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

