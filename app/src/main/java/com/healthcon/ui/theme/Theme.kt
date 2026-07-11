package com.healthcon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary              = Indigo40,
    onPrimary            = Color.White,
    primaryContainer     = Indigo80,
    onPrimaryContainer   = Indigo10,
    secondary            = Sky40,
    onSecondary          = Color.White,
    secondaryContainer   = Sky80,
    onSecondaryContainer = Slate900,
    tertiary             = Coral40,
    onTertiary           = Color.White,
    tertiaryContainer    = Coral80,
    onTertiaryContainer  = Slate900,
    background           = Slate50,
    onBackground         = Slate900,
    surface              = Color.White,
    onSurface            = Slate900,
    surfaceVariant       = Slate100,
    onSurfaceVariant     = Slate600,
    outline              = Slate200,
    outlineVariant       = Slate200,
)

private val DarkColors = darkColorScheme(
    primary              = Indigo60,
    onPrimary            = Indigo10,
    primaryContainer     = Indigo40,
    onPrimaryContainer   = Indigo80,
    secondary            = Sky60,
    onSecondary          = Slate900,
    secondaryContainer   = Sky40,
    onSecondaryContainer = Sky80,
    tertiary             = Coral60,
    onTertiary           = Slate900,
    tertiaryContainer    = Coral40,
    onTertiaryContainer  = Coral80,
    background           = Slate950,
    onBackground         = Slate100,
    surface              = Slate900,
    onSurface            = Slate100,
    surfaceVariant       = Slate800,
    onSurfaceVariant     = Slate400,
    outline              = Slate800,
    outlineVariant       = Slate800,
)

/**
 * Vibrant brand theme. Dynamic Material You is intentionally OFF — we want the indigo + sky +
 * coral palette (and the gradients keyed off it) to look the same on every device, not be
 * recoloured by the user's wallpaper.
 */
@Composable
fun HealthconTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography  = HealthconTypography,
        shapes      = HealthconShapes,
        content     = content,
    )
}
