package com.chesscub.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MeadowGreen,
    onPrimary = Color.White,
    secondary = SunnyGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = DarkTonalContainer,
    onSecondaryContainer = DarkOnTonalContainer,
    tertiary = LabAccent,
    background = DarkForestBg,
    surface = DarkForestSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    secondary = SunnyGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = LabTonalContainer,
    onSecondaryContainer = LabOnTonalContainer,
    tertiary = LabAccent,
    background = LabBackground,
    surface = LabSurface,
    surfaceVariant = LabSurfaceVariant,
    onSurfaceVariant = LabTextSecondary,
    onBackground = LabTextPrimary,
    onSurface = LabTextPrimary,
    outline = LabOutline,
    outlineVariant = LabSurfaceVariant,
)

@Composable
fun ChessLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
