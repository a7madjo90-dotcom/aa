package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ClinicalTeal,
    onPrimary = Color.White,
    primaryContainer = ClinicalTealContainer,
    onPrimaryContainer = OnClinicalTealContainer,
    secondary = SlateBlue,
    onSecondary = Color.White,
    secondaryContainer = SlateBlueContainer,
    onSecondaryContainer = OnSlateBlueContainer,
    tertiary = EmeraldOk,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldOkContainer,
    onTertiaryContainer = Color(0xFF063825),
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralAlertContainer,
    onErrorContainer = Color(0xFF54140C),
    background = MistBackground,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ClinicalOutline,
    outlineVariant = Color(0xFFE4ECF1)
)

private val DarkColors = darkColorScheme(
    primary = DarkTeal,
    onPrimary = Color(0xFF00363B),
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = ClinicalTealContainer,
    secondary = DarkSlate,
    onSecondary = Color(0xFF082538),
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = SlateBlueContainer,
    tertiary = Color(0xFF5ED4A1),
    onTertiary = Color(0xFF023823),
    tertiaryContainer = Color(0xFF0C4D33),
    onTertiaryContainer = EmeraldOkContainer,
    error = Color(0xFFFF8A7A),
    onError = Color(0xFF5B1209),
    errorContainer = Color(0xFF6B2017),
    onErrorContainer = CoralAlertContainer,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2F38)
)

val HemoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HemoTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HemoTypography,
            shapes = HemoShapes,
            content = content
        )
    }
}
