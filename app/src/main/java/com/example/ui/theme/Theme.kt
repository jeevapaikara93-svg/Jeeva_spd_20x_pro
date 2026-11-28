package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val OctapadDarkColorScheme = darkColorScheme(
    primary = RolandAmber,
    onPrimary = ChassisObsidian,
    primaryContainer = BezelGunmetal,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricCyan,
    onSecondary = ChassisObsidian,
    secondaryContainer = LcdDeepScreen,
    onSecondaryContainer = LcdPhosphorCyan,
    tertiary = TaalEmerald,
    onTertiary = ChassisObsidian,
    error = RecCrimson,
    onError = TextPrimary,
    background = ChassisObsidian,
    onBackground = TextPrimary,
    surface = PanelSlate,
    onSurface = TextPrimary,
    surfaceVariant = BezelGunmetal,
    onSurfaceVariant = TextSecondary,
    outline = HardwareBorder
)

private val OctapadShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun OctapadTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OctapadDarkColorScheme,
        typography = OctapadTypography,
        shapes = OctapadShapes,
        content = content
    )
}
