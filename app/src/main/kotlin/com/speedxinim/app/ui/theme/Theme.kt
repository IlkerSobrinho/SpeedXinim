package com.speedxinim.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = Color.White,
    primaryContainer = MintLight,
    onPrimaryContainer = MintDark,
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = CoralLight,
    onSecondaryContainer = Color(0xFF9A3412),
    tertiary = VioletTurbo,
    onTertiary = Color.White,
    tertiaryContainer = VioletLight,
    onTertiaryContainer = Color(0xFF3730A3),
    background = CreamBackground,
    onBackground = TextPrimaryLight,
    surface = CardSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondaryLight,
    outline = SoftOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF064E3B),
    primaryContainer = Color(0xFF113A34),
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = Color(0xFFFF967B),
    onSecondary = Color(0xFF431407),
    secondaryContainer = Color(0xFF3F231E),
    onSecondaryContainer = Color(0xFFFFD8CC),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF2B244D),
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF243044),
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkOutline
)

@Composable
fun SpeedXinimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpeedXinimTypography,
        content = content
    )
}
