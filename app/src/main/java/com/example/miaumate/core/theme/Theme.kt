package com.example.miaumate.core.theme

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
    primary = Orange40,
    onPrimary = Color.White,
    primaryContainer = Orange90,
    onPrimaryContainer = Orange10,
    secondary = Sage40,
    onSecondary = Color.White,
    secondaryContainer = Sage90,
    onSecondaryContainer = Sage10,
    tertiary = Brown40,
    onTertiary = Color.White,
    tertiaryContainer = Brown90,
    onTertiaryContainer = Brown10,
    background = Cream,
    onBackground = InkBrown,
    surface = Cream,
    onSurface = InkBrown,
    surfaceVariant = CreamHigh,
    onSurfaceVariant = InkBrownVariant,
    surfaceContainerLowest = CreamLowest,
    surfaceContainerLow = CreamLow,
    surfaceContainer = CreamContainer,
    surfaceContainerHigh = CreamHigh,
    surfaceContainerHighest = CreamHighest,
    outline = OutlineWarm,
    outlineVariant = OutlineWarmVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = Orange80,
    onPrimary = Orange20,
    primaryContainer = Orange30,
    onPrimaryContainer = Orange90,
    secondary = Sage80,
    onSecondary = Sage20,
    secondaryContainer = Sage30,
    onSecondaryContainer = Sage90,
    tertiary = Brown80,
    onTertiary = Brown10,
    tertiaryContainer = Brown30,
    onTertiaryContainer = Brown90,
    background = NightBrown,
    onBackground = NightOnSurface,
    surface = NightBrown,
    onSurface = NightOnSurface,
    surfaceVariant = NightHigh,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightLowest,
    surfaceContainerLow = NightLow,
    surfaceContainer = NightContainer,
    surfaceContainerHigh = NightHigh,
    surfaceContainerHighest = NightHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant
)

private val MiauMateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/**
 * Tema MiauMate. Dynamic color sengaja tidak dipakai agar identitas warna
 * (cream, orange pastel, sage green) konsisten di semua perangkat.
 */
@Composable
fun MiauMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = MiauMateShapes,
        content = content
    )
}
