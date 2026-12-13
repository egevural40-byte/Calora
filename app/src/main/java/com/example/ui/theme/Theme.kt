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
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = Color(0xFF0B1F44),
    secondary = RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = RoyalBlueSoft,
    onSecondaryContainer = Color(0xFF102E6B),
    tertiary = SkyCyan,
    onTertiary = Color.White,
    tertiaryContainer = SkyCyanSoft,
    onTertiaryContainer = Color(0xFF073B59),
    background = IceWhiteBg,
    onBackground = NavyInk,
    surface = PureWhiteCard,
    onSurface = NavyInk,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = NavyMuted,
    outline = IceOutline,
    outlineVariant = NavyPrimarySoft,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonSoft,
    onErrorContainer = AlertCrimson,
)

private val DarkColors = darkColorScheme(
    primary = PeriwinkleGlow,
    onPrimary = Color(0xFF091B3A),
    primaryContainer = Color(0xFF1A3A70),
    onPrimaryContainer = NavyPrimarySoft,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF07223B),
    secondaryContainer = Color(0xFF143563),
    onSecondaryContainer = SkyCyanSoft,
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF0B1F44),
    tertiaryContainer = Color(0xFF193C66),
    onTertiaryContainer = IceOffWhite,
    background = MidnightBg,
    onBackground = IceOffWhite,
    surface = MidnightCard,
    onSurface = IceOffWhite,
    surfaceVariant = MidnightVariant,
    onSurfaceVariant = SlateLight,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF1F355C),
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
