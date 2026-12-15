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

private val CozyLightColorScheme = lightColorScheme(
    primary = RichChickenBrown,
    onPrimary = Color.White,
    primaryContainer = SoftButterGold,
    onPrimaryContainer = DeepCoopEspresso,
    secondary = GoldenYellow,
    onSecondary = DarkCharcoal,
    secondaryContainer = WarmSandContainer,
    onSecondaryContainer = DeepCoopEspresso,
    tertiary = RoastedChestnut,
    onTertiary = Color.White,
    tertiaryContainer = DeepRoastContainer,
    onTertiaryContainer = DeepCoopEspresso,
    background = WarmCream,
    onBackground = DarkCharcoal,
    surface = SoftCreamSurface,
    onSurface = DarkCharcoal,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = WarmCharcoalMuted,
    outline = WarmOutline,
    error = PeriCrimson,
    onError = Color.White,
    errorContainer = PeriCrimsonContainer,
    onErrorContainer = PeriCrimson
)

private val CozyDarkColorScheme = darkColorScheme(
    primary = BrightHoneyGold,
    onPrimary = DarkCharcoal,
    primaryContainer = RichChickenBrown,
    onPrimaryContainer = WarmCream,
    secondary = GoldenYellow,
    onSecondary = DarkCharcoal,
    secondaryContainer = DarkRoastContainer,
    onSecondaryContainer = DarkWarmText,
    tertiary = RoastedChestnut,
    onTertiary = WarmCream,
    background = DarkRoastBackground,
    onBackground = DarkWarmText,
    surface = DarkRoastSurface,
    onSurface = DarkWarmText,
    surfaceVariant = DarkRoastContainer,
    onSurfaceVariant = DarkMutedText,
    outline = RichChickenBrown,
    error = Color(0xFFF28B82),
    onError = DarkCharcoal
)

val CozyCoopShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CozyCoopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CozyDarkColorScheme else CozyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CozyCoopTypography,
        shapes = CozyCoopShapes,
        content = content
    )
}
