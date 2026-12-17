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
    onSecondary = Color(0xFF2C1E00),
    background = DarkForestBg,
    surface = DarkForestSurface,
    onBackground = Color(0xFFF3EFE4),
    onSurface = Color(0xFFF3EFE4),
)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    secondary = SunnyGold,
    onSecondary = Color(0xFF2C1E00),
    tertiary = StorybookWood,
    background = StorybookCream,
    surface = StorybookSurface,
    onBackground = Color(0xFF2A2118),
    onSurface = Color(0xFF2A2118),
)

@Composable
fun ChessCubTheme(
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
