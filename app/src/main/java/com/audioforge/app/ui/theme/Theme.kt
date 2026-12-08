package com.audioforge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = NavyCharcoalBg,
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
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}