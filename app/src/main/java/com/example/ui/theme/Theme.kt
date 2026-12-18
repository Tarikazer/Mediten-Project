package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = WebBlueLight,
    onPrimary = Color.White,
    primaryContainer = WebBlueSoftLight,
    onPrimaryContainer = WebBlueLight,
    secondary = WebBlueLight,
    onSecondary = Color.White,
    secondaryContainer = WebBlueSoftLight,
    onSecondaryContainer = WebBlueLight,
    tertiary = WebMutedLight,
    onTertiary = Color.White,
    background = WebBgLight,
    onBackground = WebTextLight,
    surface = WebSurfaceLight,
    onSurface = WebTextLight,
    surfaceVariant = WebSurfaceAltLight,
    onSurfaceVariant = WebMutedLight,
    surfaceContainerLowest = WebSurfaceLight,
    surfaceContainerLow = WebSurfaceLight,
    surfaceContainer = WebSurfaceAltLight,
    surfaceContainerHigh = WebBgLight,
    surfaceContainerHighest = WebBorderLight,
    outline = WebBorderLight,
    outlineVariant = WebBorderLight,
    error = WebRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = WebBlueDark,
    onPrimary = Color(0xFF072340),
    primaryContainer = WebBlueSoftDark,
    onPrimaryContainer = WebBlueDark,
    secondary = WebBlueDark,
    onSecondary = Color(0xFF072340),
    secondaryContainer = WebBlueSoftDark,
    onSecondaryContainer = WebBlueDark,
    tertiary = WebMutedDark,
    onTertiary = WebBgDark,
    background = WebBgDark,
    onBackground = WebTextDark,
    surface = WebSurfaceDark,
    onSurface = WebTextDark,
    surfaceVariant = WebSurfaceAltDark,
    onSurfaceVariant = WebMutedDark,
    surfaceContainerLowest = WebSurfaceDark,
    surfaceContainerLow = WebSurfaceDark,
    surfaceContainer = WebSurfaceAltDark,
    surfaceContainerHigh = WebBgDark,
    surfaceContainerHighest = WebBorderDark,
    outline = WebBorderDark,
    outlineVariant = WebBorderDark,
    error = WebRedDark,
    onError = Color(0xFF3E0A07)
)

val MeditenShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun MeditenSavTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MeditenTypography,
        shapes = MeditenShapes,
        content = content
    )
}
