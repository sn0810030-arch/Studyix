package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SquadXDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = ElectricPurpleContainer,
    onPrimaryContainer = ElectricPurpleBright,
    secondary = NeonBlue,
    onSecondary = ObsidianVoid,
    secondaryContainer = NeonBlueContainer,
    onSecondaryContainer = NeonBlueSoft,
    tertiary = CyberMagenta,
    onTertiary = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHighest,
    outline = GlassBorderPurple,
    outlineVariant = DividerDark,
    error = RoseAlert,
    onError = TextPrimary,
    errorContainer = RoseContainer,
    onErrorContainer = RoseAlert,
)

val SquadXShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SquadXTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SquadXDarkColorScheme,
        typography = SquadXTypography,
        shapes = SquadXShapes,
        content = content,
    )
}
