package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val BidnexDarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = OnNeonGreen,
    primaryContainer = NeonGreenContainer,
    onPrimaryContainer = NeonGreen,
    secondary = ElectricCyan,
    onSecondary = OnNeonGreen,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = ElectricCyan,
    tertiary = AmberGold,
    onTertiary = OnNeonGreen,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberGold,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepForestSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardDarkSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CardSubtleSurface,
    surfaceContainer = CardDarkSurface,
    surfaceContainerHigh = CardElevatedSurface,
    outline = BorderEmerald,
    outlineVariant = BorderSubtle,
    error = SignalRed,
    onError = TextPrimary,
    errorContainer = RedContainer,
    onErrorContainer = SignalRed
)

val BidnexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BidnexTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BidnexDarkColorScheme,
        typography = Typography,
        shapes = BidnexShapes,
        content = content
    )
}
