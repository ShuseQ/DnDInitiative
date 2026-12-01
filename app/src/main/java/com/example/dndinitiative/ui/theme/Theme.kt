package com.example.dndinitiative.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = DeepCrimson,
    onPrimary = Color(0xFFFFF8F2),
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = Color(0xFF3C0A11),
    secondary = AntiqueGold,
    onSecondary = Color(0xFFFFF8EF),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF2B1D00),
    background = Parchment,
    onBackground = Ink,
    surface = ParchmentSurface,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECE2D0),
    onSurfaceVariant = Color(0xFF5C5244),
    outline = Color(0xFF8C8170),
    outlineVariant = Color(0xFFD8CDBA),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColorScheme = darkColorScheme(
    primary = RosyCrimson,
    onPrimary = Color(0xFF4A1118),
    primaryContainer = NightCrimsonContainer,
    onPrimaryContainer = Color(0xFFFFDADD),
    secondary = NightGold,
    onSecondary = Color(0xFF3D2E08),
    secondaryContainer = Color(0xFF56451A),
    onSecondaryContainer = Color(0xFFF8E3B0),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF4E4539),
    onSurfaceVariant = Color(0xFFD2C6B4),
    outline = Color(0xFF9C907E),
    outlineVariant = Color(0xFF4E4539),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun DndInitiativeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AppTypography,
        content = content
    )
}
