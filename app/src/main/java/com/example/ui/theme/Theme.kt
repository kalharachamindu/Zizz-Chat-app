package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PurpleLight,
    onPrimary = Color.Black,
    primaryContainer = PurpleDark,
    onPrimaryContainer = Color.White,
    secondary = ContainerBlueLight,
    onSecondary = ContainerBlueText,
    background = SleekDarkBackground,
    onBackground = Color(0xFFE6E1E5),
    surface = SleekDarkSurface,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = SleekDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCAC4D0)
)

private val LightColorScheme = lightColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = ContainerPurpleLight,
    onPrimaryContainer = ContainerPurpleText,
    secondary = ContainerBlueLight,
    onSecondary = ContainerBlueText,
    background = SleekLightBackground,
    onBackground = Color(0xFF1D1B20),
    surface = SleekLightSurface,
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = SleekLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF49454F),
    outline = SleekBorder
)

@Composable
fun ZizzTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
