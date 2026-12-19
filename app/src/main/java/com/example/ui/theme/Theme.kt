package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = CoralEnergy,
    onPrimary = Color.White,
    primaryContainer = CoralEnergySoft,
    onPrimaryContainer = CoralEnergyDeep,
    secondary = OceanBlue,
    onSecondary = Color.White,
    secondaryContainer = OceanBlueSoft,
    onSecondaryContainer = OceanBlueDeep,
    tertiary = ElectricGreen,
    onTertiary = Color.White,
    tertiaryContainer = ElectricGreenSoft,
    onTertiaryContainer = ElectricGreenDeep,
    background = IceWhiteBg,
    onBackground = NavyInk,
    surface = PureWhiteCard,
    onSurface = NavyInk,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = NavyMuted,
    outline = IceOutline,
    outlineVariant = CoralEnergySoft,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonSoft,
    onErrorContainer = AlertCrimson,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7252),
    onPrimary = Color(0xFF2B0A00),
    primaryContainer = Color(0xFF4A1D12),
    onPrimaryContainer = CoralEnergySoft,
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0A1F42),
    secondaryContainer = Color(0xFF172C52),
    onSecondaryContainer = OceanBlueSoft,
    tertiary = Color(0xFF22E595),
    onTertiary = Color(0xFF002E1A),
    tertiaryContainer = Color(0xFF0F3D2A),
    onTertiaryContainer = ElectricGreenSoft,
    background = MidnightBg,
    onBackground = IceOffWhite,
    surface = MidnightCard,
    onSurface = IceOffWhite,
    surfaceVariant = MidnightVariant,
    onSurfaceVariant = SlateLight,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF24324A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = AlertCrimsonSoft,
)

val CaloraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CaloraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = CaloraShapes,
        content = content
    )
}
