package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonLight,
    onPrimaryContainer = CrimsonDark,
    secondary = SaffronGold,
    onSecondary = DarkInk,
    secondaryContainer = AmberBg,
    onSecondaryContainer = DarkInk,
    tertiary = RatingGreen,
    onTertiary = PureWhite,
    tertiaryContainer = RatingGreenBg,
    onTertiaryContainer = RatingGreen,
    background = LightBg,
    onBackground = DarkInk,
    surface = PureWhite,
    onSurface = DarkInk,
    surfaceVariant = SoftGrey,
    onSurfaceVariant = MutedInk,
    outline = SoftGrey,
    outlineVariant = ColorTokens.OutlineLight,
    error = CrimsonDark,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkCrimson,
    onPrimary = PureWhite,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = PureWhite,
    secondary = SaffronGold,
    onSecondary = DarkInk,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = SaffronGold,
    tertiary = RatingGreen,
    onTertiary = PureWhite,
    tertiaryContainer = DarkSurfaceElevated,
    onTertiaryContainer = RatingGreenBg,
    background = DarkSurfaceBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkCrimson,
    onError = PureWhite
)

private object ColorTokens {
    val OutlineLight = androidx.compose.ui.graphics.Color(0xFFDADCE0)
}

val PaharpurShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PaharpurEatsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PaharpurTypography,
        shapes = PaharpurShapes,
        content = content
    )
}
