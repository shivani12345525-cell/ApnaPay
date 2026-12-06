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

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = NavyDeep,
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = EmeraldContainerLight,
    secondary = Color(0xFF38BDF8),
    onSecondary = NavyDeep,
    secondaryContainer = NavyCard,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = SaffronGold,
    onTertiary = OnSaffronContainer,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = SaffronSoft,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = DebitRedContainer
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = NavySecondary,
    onSecondary = Color.White,
    secondaryContainer = NavyContainerLight,
    onSecondaryContainer = NavyDeep,
    tertiary = SaffronGold,
    onTertiary = Color.White,
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = OnSaffronContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = DebitRed,
    onError = Color.White,
    errorContainer = DebitRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val ApnaPayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApnaPayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ApnaPayTypography,
        shapes = ApnaPayShapes,
        content = content
    )
}
