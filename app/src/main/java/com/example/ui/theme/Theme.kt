package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SolarDeepTeal,
    onPrimary = Color.White,
    primaryContainer = SolarDeepTealContainer,
    onPrimaryContainer = SolarOnDeepTealContainer,
    secondary = SolarGold,
    onSecondary = Color.White,
    secondaryContainer = SolarGoldContainer,
    onSecondaryContainer = SolarOnGoldContainer,
    tertiary = SolarEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SolarEmeraldContainer,
    onTertiaryContainer = SolarOnEmeraldContainer,
    error = SolarDanger,
    onError = Color.White,
    errorContainer = SolarDangerContainer,
    onErrorContainer = SolarOnDangerContainer,
    background = SandBackground,
    onBackground = InkPrimary,
    surface = SandSurface,
    onSurface = InkPrimary,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SandOutline,
    outlineVariant = SandOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTeal,
    onPrimary = Color(0xFF042630),
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = Color(0xFFCFF2FC),
    secondary = DarkGold,
    onSecondary = Color(0xFF332100),
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFFFE6A8),
    tertiary = DarkEmerald,
    onTertiary = Color(0xFF003824),
    tertiaryContainer = DarkEmeraldContainer,
    onTertiaryContainer = Color(0xFFBDF7DD),
    error = DarkDanger,
    onError = Color(0xFF4B0C05),
    errorContainer = DarkDangerContainer,
    onErrorContainer = Color(0xFFFFDAD4),
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val SolarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class SolarExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val cardBorder: Color,
    val heroTintStart: Color,
    val heroTintEnd: Color
)

private val LightExtendedColors = SolarExtendedColors(
    warning = SolarGold,
    warningContainer = SolarGoldContainer,
    onWarningContainer = SolarOnGoldContainer,
    success = SolarEmerald,
    successContainer = SolarEmeraldContainer,
    onSuccessContainer = SolarOnEmeraldContainer,
    cardBorder = SandOutlineVariant,
    heroTintStart = Color(0xFF0B3D4C),
    heroTintEnd = Color(0xFF14596D)
)

private val DarkExtendedColors = SolarExtendedColors(
    warning = DarkGold,
    warningContainer = DarkGoldContainer,
    onWarningContainer = Color(0xFFFFE6A8),
    success = DarkEmerald,
    successContainer = DarkEmeraldContainer,
    onSuccessContainer = Color(0xFFBDF7DD),
    cardBorder = DarkOutlineVariant,
    heroTintStart = Color(0xFF0F2D37),
    heroTintEnd = Color(0xFF194554)
)

val LocalSolarColors = staticCompositionLocalOf { LightExtendedColors }

@Composable
fun SolarProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSolarColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SolarShapes,
            content = content
        )
    }
}
