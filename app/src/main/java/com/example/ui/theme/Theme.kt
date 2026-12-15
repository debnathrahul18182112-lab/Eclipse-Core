package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class EclipseAppTheme(val key: String, val label: String, val subtitle: String) {
    OBSIDIAN_BLUE(
        key = "obsidian_blue",
        label = "Obsidian Blue",
        subtitle = "Deep #0A0E1A obsidian-blue surfaces & cyan accents"
    ),
    AMOLED_GHOST(
        key = "amoled_ghost",
        label = "AMOLED Ghost",
        subtitle = "Pure #000000 black canvas with #0E0E12 ghost cards"
    );

    companion object {
        fun fromKey(raw: String?): EclipseAppTheme =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OBSIDIAN_BLUE
    }
}

@Immutable
data class EclipsePalette(
    val voidBg: Color,
    val surface: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val dialogOpaque: Color,
    val inputFocusedBg: Color,
    val inputUnfocusedBg: Color,
    val borderSubtle: Color,
    val borderGlass: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val navBarSurface: Color
)

val ObsidianBluePalette = EclipsePalette(
    voidBg = ObsidianVoid,
    surface = ObsidianSurface,
    cardSurface = Color(0xFF101729),
    cardElevated = Color(0xFF162038),
    dialogOpaque = Color(0xFF101729),
    inputFocusedBg = Color(0xFF151F38),
    inputUnfocusedBg = Color(0xFF0E1526),
    borderSubtle = Zinc800,
    borderGlass = GlassBorderLight,
    glowPrimary = NeonCyan.copy(alpha = 0.13f),
    glowSecondary = NeonBlue.copy(alpha = 0.12f),
    navBarSurface = Color(0xFF0D1322)
)

val AmoledGhostPalette = EclipsePalette(
    voidBg = AmoledVoid,
    surface = AmoledSurface,
    cardSurface = AmoledElevated,
    cardElevated = Color(0xFF14141A),
    dialogOpaque = AmoledElevated,
    inputFocusedBg = Color(0xFF15151C),
    inputUnfocusedBg = Color(0xFF0B0B0F),
    borderSubtle = AmoledBorder,
    borderGlass = Color(0x2860A5FA),
    glowPrimary = NeonCyan.copy(alpha = 0.06f),
    glowSecondary = NeonBlue.copy(alpha = 0.05f),
    navBarSurface = Color(0xFF050507)
)

val LocalEclipsePalette = staticCompositionLocalOf { ObsidianBluePalette }

private val ObsidianBlueColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = Color(0xFF0D2E42),
    onPrimaryContainer = NeonCyan,
    secondary = NeonBlue,
    onSecondary = ObsidianVoid,
    secondaryContainer = Color(0xFF13264D),
    onSecondaryContainer = NeonIndigo,
    tertiary = StatusSky,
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
    surfaceContainerHighest = Color(0xFF24355C),
    outline = Zinc700,
    outlineVariant = Zinc800,
    error = StatusAmber,
    onError = ObsidianVoid,
    errorContainer = Color(0xFF33260D),
    onErrorContainer = StatusRose
)

private val AmoledGhostColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = AmoledVoid,
    primaryContainer = Color(0xFF0B2330),
    onPrimaryContainer = NeonCyan,
    secondary = NeonIndigo,
    onSecondary = AmoledVoid,
    secondaryContainer = Color(0xFF141C2E),
    onSecondaryContainer = NeonIndigo,
    tertiary = StatusSky,
    onTertiary = AmoledVoid,
    background = AmoledVoid,
    onBackground = Zinc100,
    surface = AmoledElevated,
    onSurface = Zinc100,
    surfaceVariant = AmoledHigh,
    onSurfaceVariant = Zinc400,
    surfaceContainerLowest = AmoledVoid,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledElevated,
    surfaceContainerHigh = AmoledHigh,
    surfaceContainerHighest = Color(0xFF20202A),
    outline = Color(0xFF353542),
    outlineVariant = AmoledBorder,
    error = StatusAmber,
    onError = AmoledVoid,
    errorContainer = Color(0xFF2A200B),
    onErrorContainer = StatusRose
)

val EclipseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EclipseCoreTheme(
    appTheme: EclipseAppTheme = EclipseAppTheme.OBSIDIAN_BLUE,
    content: @Composable () -> Unit
) {
    val palette = when (appTheme) {
        EclipseAppTheme.OBSIDIAN_BLUE -> ObsidianBluePalette
        EclipseAppTheme.AMOLED_GHOST -> AmoledGhostPalette
    }
    val colorScheme = when (appTheme) {
        EclipseAppTheme.OBSIDIAN_BLUE -> ObsidianBlueColorScheme
        EclipseAppTheme.AMOLED_GHOST -> AmoledGhostColorScheme
    }

    CompositionLocalProvider(LocalEclipsePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EclipseTypography,
            shapes = EclipseShapes,
            content = content
        )
    }
}
