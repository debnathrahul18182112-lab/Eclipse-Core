package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EclipseDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorTokens.CyanContainer,
    onPrimaryContainer = NeonCyan,
    secondary = NeonIndigo,
    onSecondary = ObsidianVoid,
    secondaryContainer = ColorTokens.IndigoContainer,
    onSecondaryContainer = NeonIndigo,
    tertiary = NeonViolet,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = Zinc100,
    surface = ObsidianSurface,
    onSurface = Zinc100,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = Zinc400,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianHigh,
    outline = Zinc700,
    outlineVariant = Zinc800,
    error = StatusRose,
    onError = ObsidianVoid,
    errorContainer = ColorTokens.RoseContainer,
    onErrorContainer = StatusRose
)

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0A2A34)
    val IndigoContainer = androidx.compose.ui.graphics.Color(0xFF1E1E3F)
    val RoseContainer = androidx.compose.ui.graphics.Color(0xFF3A121D)
}

val EclipseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EclipseCoreTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EclipseDarkColorScheme,
        typography = EclipseTypography,
        shapes = EclipseShapes,
        content = content
    )
}
