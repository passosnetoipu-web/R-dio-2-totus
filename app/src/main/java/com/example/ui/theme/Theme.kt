package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TotusTuusDarkScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = ObsidianBg,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextIvory,
    tertiary = BroadcastGreen,
    onTertiary = ObsidianBg,
    tertiaryContainer = BroadcastGreenContainer,
    onTertiaryContainer = BroadcastGreen,
    background = ObsidianBg,
    onBackground = TextIvory,
    surface = SurfaceDark,
    onSurface = TextIvory,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextPewter,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHigh,
    outline = OutlineDark,
    outlineVariant = GoldSubtleBorder,
    error = OnAirRed,
    onError = TextIvory,
    errorContainer = OnAirRedContainer,
    onErrorContainer = OnAirRed
)

val RadioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TotusTuusRadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TotusTuusDarkScheme,
        typography = RadioTypography,
        shapes = RadioShapes,
        content = content
    )
}
