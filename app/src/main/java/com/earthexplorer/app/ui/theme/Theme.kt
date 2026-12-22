package com.earthexplorer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AmoledColorScheme = darkColorScheme(
    primary = AuroraTeal,
    onPrimary = TextOnAccent,
    primaryContainer = AuroraTealContainer,
    onPrimaryContainer = AuroraTeal,
    secondary = HorizonAmber,
    onSecondary = TextOnAccent,
    secondaryContainer = HorizonAmberContainer,
    onSecondaryContainer = HorizonAmber,
    error = SoftCoral,
    onError = AmoledBlack,
    errorContainer = SoftCoralContainer,
    onErrorContainer = SoftCoral,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = AmoledBlack,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceObsidian,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = ColorTokens.AmoledLow,
    surfaceContainer = SurfaceObsidian,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = GlassBorderStrong,
    outlineVariant = HairlineDivider
)

private val CharcoalColorScheme = darkColorScheme(
    primary = AuroraTeal,
    onPrimary = TextOnAccent,
    primaryContainer = AuroraTealContainer,
    onPrimaryContainer = AuroraTeal,
    secondary = HorizonAmber,
    onSecondary = TextOnAccent,
    secondaryContainer = HorizonAmberContainer,
    onSecondaryContainer = HorizonAmber,
    error = SoftCoral,
    onError = AmoledBlack,
    errorContainer = SoftCoralContainer,
    onErrorContainer = SoftCoral,
    background = CharcoalBackground,
    onBackground = TextPrimary,
    surface = CharcoalBackground,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CharcoalBackground,
    surfaceContainerLow = SurfaceObsidian,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = ColorTokens.CharcoalHighest,
    outline = GlassBorderStrong,
    outlineVariant = HairlineDivider
)

private object ColorTokens {
    val AmoledLow = androidx.compose.ui.graphics.Color(0xFF0A0E13)
    val CharcoalHighest = androidx.compose.ui.graphics.Color(0xFF283345)
}

@Composable
fun EarthExplorerTheme(
    amoledTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (amoledTheme) AmoledColorScheme else CharcoalColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EarthTypography,
        shapes = EarthShapes,
        content = content
    )
}
