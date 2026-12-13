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

private val LightColors = lightColorScheme(
    primary = FlameOrange,
    onPrimary = Color.White,
    primaryContainer = FlameOrangeContainer,
    onPrimaryContainer = EspressoInk,
    secondary = CoralFlame,
    onSecondary = Color.White,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = CoralFlameDeep,
    tertiary = SunGold,
    onTertiary = EspressoInk,
    tertiaryContainer = SunGoldSoft,
    onTertiaryContainer = EspressoInk,
    background = WarmCreamBg,
    onBackground = EspressoInk,
    surface = WarmSurfaceCard,
    onSurface = EspressoInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = EspressoMuted,
    outline = WarmOutline,
    outlineVariant = FlameOrangeSoft,
    error = CoralFlameDeep,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = CoralFlameDeep,
)

private val DarkColors = darkColorScheme(
    primary = FlameOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4F2100),
    onPrimaryContainer = FlameOrangeSoft,
    secondary = CoralFlame,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF591122),
    onSecondaryContainer = CoralSoft,
    tertiary = SunGold,
    onTertiary = EspressoInk,
    tertiaryContainer = Color(0xFF4D3500),
    onTertiaryContainer = SunGoldSoft,
    background = DarkVolcanicBg,
    onBackground = WarmOffWhite,
    surface = DarkSurfaceCard,
    onSurface = WarmOffWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = WarmMutedLight,
    outline = DarkOutline,
    outlineVariant = Color(0xFF3E2A20),
    error = CoralFlame,
    onError = Color.White,
    errorContainer = Color(0xFF591122),
    onErrorContainer = CoralSoft,
)

val AlevShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AlevAdimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Dynamic color intentionally disabled to preserve the vibrant no-green tangerine/coral/gold brand identity.
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AlevShapes,
        content = content
    )
}
