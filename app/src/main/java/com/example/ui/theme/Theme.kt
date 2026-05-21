package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = NeonBlue,
    tertiary = StatusSyncingColor,
    background = DeepcoreBackground,
    surface = DeepcoreSurface,
    onPrimary = DeepcoreBackground,
    onSecondary = DeepcoreBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = DeepcoreSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DeepcoreOutline
)

// Define some light theme fallbacks
private val ColorLightCard = androidx.compose.ui.graphics.Color(0xFFF0F3F6)
private val ColorLightOutline = androidx.compose.ui.graphics.Color(0xFFD0D7DE)

private val LightColorScheme = lightColorScheme(
    primary = NeonBlue,
    secondary = ElectricCyan,
    tertiary = StatusSyncingColor,
    background = TextPrimary,
    surface = ColorLightCard,
    onPrimary = TextPrimary,
    onSecondary = TextPrimary,
    onBackground = DeepcoreBackground,
    onSurface = DeepcoreBackground,
    outline = ColorLightOutline
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme by default as mandated by DroidHost premium guidelines
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
