package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CoreTuneDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = IndigoAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldOk,
    onTertiary = ObsidianBg,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = TerminalBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateElevated,
    surfaceContainerHigh = SlateHigh,
    outline = BorderSubtle,
    outlineVariant = TerminalBorder,
    error = CoralDanger,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = TextPrimary
)

private val CoreTuneShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CoreTuneTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CoreTuneDarkColorScheme,
        typography = AppTypography,
        shapes = CoreTuneShapes,
        content = content
    )
}
