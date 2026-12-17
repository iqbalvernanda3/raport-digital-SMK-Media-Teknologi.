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
    primary = PrimaryBlue600,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlue100,
    onPrimaryContainer = Navy900,
    secondary = DarkBlue800,
    onSecondary = Color.White,
    secondaryContainer = Slate200,
    onSecondaryContainer = Navy900,
    tertiary = ClusterHighColor,
    onTertiary = Color.White,
    tertiaryContainer = ClusterHighContainer,
    onTertiaryContainer = ClusterHighOnContainer,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate200,
    error = ClusterLowColor,
    onError = Color.White,
    errorContainer = ClusterLowContainer,
    onErrorContainer = ClusterLowOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Navy900,
    primaryContainer = DarkBlue800,
    onPrimaryContainer = PrimaryBlue100,
    secondary = Color(0xFF93C5FD),
    onSecondary = Navy900,
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Slate100,
    tertiary = Color(0xFF34D399),
    onTertiary = Navy900,
    background = Color(0xFF061121),
    onBackground = Slate100,
    surface = Navy900,
    onSurface = Slate100,
    surfaceVariant = DarkBlue800,
    onSurfaceVariant = Slate400,
    outline = Color(0xFF284266),
    error = Color(0xFFF87171),
    onError = Navy900,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ClusterLowContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RaportDigitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
