package com.voicecloner.celebritycloner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = ColorPrimary,
    onPrimary = ColorTextPrimary,
    primaryContainer = ColorSurfaceAlt,
    onPrimaryContainer = ColorTextPrimary,
    secondary = ColorPrimaryCyan,
    onSecondary = ColorBg,
    background = ColorBg,
    onBackground = ColorTextPrimary,
    surface = ColorSurface,
    onSurface = ColorTextPrimary,
    surfaceVariant = ColorSurfaceAlt,
    onSurfaceVariant = ColorTextSecondary,
    error = ColorError,
    onError = ColorTextPrimary,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = appTypography(),
        shapes = AppShapes,
        content = content,
    )
}
