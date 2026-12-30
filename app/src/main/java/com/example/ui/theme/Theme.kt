package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoidboundColorScheme = darkColorScheme(
    primary = LampAmber,
    onPrimary = VoidBlack,
    primaryContainer = LampAmberDeep,
    onPrimaryContainer = LampAmberBright,
    secondary = EclipseCyan,
    onSecondary = VoidBlack,
    secondaryContainer = EclipseCyanDim,
    onSecondaryContainer = StarlightWhite,
    tertiary = RelicViolet,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = StarlightWhite,
    surface = ObsidianSurface,
    onSurface = StarlightWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MistGrey,
    outline = ObsidianBorder,
    error = AbyssCrimson,
    onError = VoidBlack,
)

private val VoidboundShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun VoidboundTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoidboundColorScheme,
        typography = VoidboundTypography,
        shapes = VoidboundShapes,
        content = content,
    )
}
