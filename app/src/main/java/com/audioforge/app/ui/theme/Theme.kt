package com.audioforge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AudioForgeLightColors = lightColorScheme(
    primary = LightGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = LightGreenContainer,
    onPrimaryContainer = Color(0xFF052E16),
    secondary = LightGreenAccent,
    onSecondary = Color.White,
    secondaryContainer = LightGreenSoftTint,
    onSecondaryContainer = Color(0xFF052E16),
    background = WhiteBackground,
    onBackground = DarkTextPrimary,
    surface = WhiteBackground,
    onSurface = DarkTextPrimary,
    surfaceVariant = SoftMintSurface,
    onSurfaceVariant = MutedTextSecondary,
    outline = SoftBorderGreen,
    error = AlertRed,
    onError = Color.White
)

@Composable
fun AudioForgeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AudioForgeLightColors,
        content = content
    )
}