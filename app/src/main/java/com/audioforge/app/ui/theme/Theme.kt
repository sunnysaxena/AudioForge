package com.audioforge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color.White,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = TextPrimaryWhite,
    secondary = EmeraldAccent,
    background = NavyCharcoalBg,
    onBackground = TextPrimaryWhite,
    surface = NavyCardSurface,
    onSurface = TextPrimaryWhite,
    surfaceVariant = NavyElevatedSurface,
    onSurfaceVariant = TextSecondaryMuted,
    outline = BorderSubtle,
    error = ErrorRed
)

@Composable
fun AudioForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        content = content
    )
}