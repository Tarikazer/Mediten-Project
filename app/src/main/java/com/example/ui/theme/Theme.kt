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
    primary = MeditenRed,
    onPrimary = Color.White,
    primaryContainer = MeditenRedLight,
    onPrimaryContainer = MeditenOnRedContainer,
    secondary = MeditenBlue,
    onSecondary = Color.White,
    secondaryContainer = MeditenBlueLight,
    onSecondaryContainer = MeditenOnBlueContainer,
    tertiary = MeditenSlate,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFCFD),
    surfaceContainer = Color(0xFFF6F7F9),
    surfaceContainerHigh = Color(0xFFF1F3F5),
    surfaceContainerHighest = Color(0xFFE9ECEF),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF5260),
    onPrimary = Color(0xFF5F000D),
    primaryContainer = Color(0xFF8C0D1D),
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = Color(0xFF66B2FF),
    onSecondary = Color(0xFF00325A),
    secondaryContainer = Color(0xFF004980),
    onSecondaryContainer = Color(0xFFD7E8FA),
    tertiary = Color(0xFFB5BAC0),
    onTertiary = Color(0xFF23262A),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0C0E10),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF1F2328),
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF2E343C),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val MeditenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
