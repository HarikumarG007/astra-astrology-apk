package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val YinDarkColorScheme = darkColorScheme(
    primary = TempleGold,
    onPrimary = Color(0xFF1A1300),
    primaryContainer = Color(0xFF2C2310),
    onPrimaryContainer = TempleGoldBright,
    secondary = Color(0xFF8AB4F8),
    onSecondary = Color(0xFF061833),
    secondaryContainer = Color(0xFF1F304D),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = AuspiciousEmerald,
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0909),
    errorContainer = Color(0xFF4C1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = CosmicNavyDark,
    onBackground = SandalwoodIvory,
    surface = CosmicSurfaceDark,
    onSurface = SandalwoodIvory,
    surfaceVariant = CosmicCardDark,
    onSurfaceVariant = Color(0xFFD5DCEB),
    surfaceContainerLow = CosmicSurfaceDark,
    surfaceContainer = CosmicCardDark,
    outline = Color(0xFF4A5878)
)

private val YangLightColorScheme = lightColorScheme(
    primary = DeepBronze,
    onPrimary = Color.White,
    primaryContainer = AmberGoldSoft,
    onPrimaryContainer = DeepBronzeDark,
    secondary = RoyalIndigo,
    onSecondary = Color.White,
    secondaryContainer = RoyalIndigoSoft,
    onSecondaryContainer = Color(0xFF0C1E38),
    tertiary = AuspiciousEmerald,
    onTertiary = Color.White,
    error = CautionCoral,
    onError = Color.White,
    errorContainer = CautionCoralSoft,
    onErrorContainer = Color(0xFF7F1D1D),
    background = SandalwoodIvory,
    onBackground = Color(0xFF1C1812),
    surface = SandalwoodIvory,
    onSurface = Color(0xFF1C1812),
    surfaceVariant = SandalwoodCard,
    onSurfaceVariant = Color(0xFF4C4539),
    surfaceContainerLow = SandalwoodSurface,
    surfaceContainer = SandalwoodSurface,
    outline = LightOutline
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) YinDarkColorScheme else YangLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
