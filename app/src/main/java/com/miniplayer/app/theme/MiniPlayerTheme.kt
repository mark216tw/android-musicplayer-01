package com.miniplayer.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private fun color(hue: Float, saturation: Float, lightness: Float) =
    Color.hsl(((hue % 360f) + 360f) % 360f, saturation, lightness)

private fun contrastingContent(background: Color) =
    if (background.luminance() > 0.34f) Color(0xFF17120F) else Color.White

private fun lightScheme(hue: Float) = color(hue, 0.72f, 0.39f).let { primary ->
    lightColorScheme(
        primary = primary,
        onPrimary = contrastingContent(primary),
        primaryContainer = color(hue, 0.86f, 0.90f),
        onPrimaryContainer = color(hue, 0.76f, 0.16f),
        secondary = color(hue + 28f, 0.42f, 0.40f),
        secondaryContainer = color(hue + 28f, 0.54f, 0.89f),
        tertiary = color(hue + 75f, 0.48f, 0.40f),
        background = color(hue, 0.20f, 0.98f),
        surface = color(hue, 0.20f, 0.98f),
        surfaceVariant = color(hue, 0.25f, 0.91f),
        outline = color(hue, 0.12f, 0.50f),
    )
}

private fun darkScheme(hue: Float) = color(hue, 0.72f, 0.73f).let { primary ->
    darkColorScheme(
        primary = primary,
        onPrimary = contrastingContent(primary),
        primaryContainer = color(hue, 0.62f, 0.29f),
        onPrimaryContainer = color(hue, 0.80f, 0.91f),
        secondary = color(hue + 28f, 0.48f, 0.72f),
        secondaryContainer = color(hue + 28f, 0.38f, 0.28f),
        tertiary = color(hue + 75f, 0.48f, 0.72f),
        background = color(hue, 0.12f, 0.08f),
        surface = color(hue, 0.12f, 0.08f),
        surfaceVariant = color(hue, 0.18f, 0.18f),
        outline = color(hue, 0.10f, 0.61f),
    )
}

@Composable
fun MiniPlayerTheme(
    settings: ThemeSettings,
    content: @Composable (isDark: Boolean) -> Unit,
) {
    val isDark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (isDark) darkScheme(settings.hue) else lightScheme(settings.hue)) {
        content(isDark)
    }
}
