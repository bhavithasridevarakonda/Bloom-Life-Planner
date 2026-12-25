package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BloomLightColorScheme = lightColorScheme(
    primary = BloomBerryRose,
    onPrimary = BloomCardSolid,
    primaryContainer = BloomSoftPinkContainer,
    onPrimaryContainer = BloomDeepRose,
    secondary = BloomPlumAccent,
    onSecondary = BloomCardSolid,
    secondaryContainer = BloomLavenderContainer,
    onSecondaryContainer = BloomTextMain,
    tertiary = BloomSuccessFg,
    onTertiary = BloomCardSolid,
    tertiaryContainer = BloomSuccessBg,
    onTertiaryContainer = BloomSuccessFg,
    background = BloomBlushBg,
    onBackground = BloomTextMain,
    surface = BloomCreamBg,
    onSurface = BloomTextMain,
    surfaceVariant = BloomLavenderBg,
    onSurfaceVariant = BloomTextMuted,
    surfaceContainerLowest = BloomCardSolid,
    surfaceContainerLow = BloomPetalTint,
    surfaceContainer = BloomCardSurface,
    surfaceContainerHigh = BloomSoftPinkContainer,
    surfaceContainerHighest = BloomLavenderContainer,
    outline = BloomCardBorder,
    outlineVariant = BloomCardBorder,
    error = BloomErrorFg,
    onError = BloomCardSolid,
    errorContainer = BloomErrorBg,
    onErrorContainer = BloomErrorFg,
)

val BloomShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BloomTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BloomLightColorScheme,
        typography = BloomTypography,
        shapes = BloomShapes,
        content = content,
    )
}
