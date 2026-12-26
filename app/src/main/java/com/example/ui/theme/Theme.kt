package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.notifications.BloomAccentTheme

private val BloomBlushColorScheme = lightColorScheme(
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

private val BloomLavenderColorScheme = lightColorScheme(
    primary = LavenderPrimary,
    onPrimary = BloomCardSolid,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = LavenderDeep,
    secondary = BloomBerryRose,
    onSecondary = BloomCardSolid,
    secondaryContainer = BloomSoftPinkContainer,
    onSecondaryContainer = BloomTextMain,
    tertiary = BloomSuccessFg,
    onTertiary = BloomCardSolid,
    tertiaryContainer = BloomSuccessBg,
    onTertiaryContainer = BloomSuccessFg,
    background = LavenderBgStart,
    onBackground = BloomTextMain,
    surface = BloomCreamBg,
    onSurface = BloomTextMain,
    surfaceVariant = LavenderBgMid,
    onSurfaceVariant = BloomTextMuted,
    surfaceContainerLowest = BloomCardSolid,
    surfaceContainerLow = LavenderBgStart,
    surfaceContainer = BloomCardSurface,
    surfaceContainerHigh = LavenderContainer,
    surfaceContainerHighest = BloomSoftPinkContainer,
    outline = BloomCardBorder,
    outlineVariant = BloomCardBorder,
    error = BloomErrorFg,
    onError = BloomCardSolid,
    errorContainer = BloomErrorBg,
    onErrorContainer = BloomErrorFg,
)

private val BloomMintColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = BloomCardSolid,
    primaryContainer = MintContainer,
    onPrimaryContainer = MintDeep,
    secondary = BloomPlumAccent,
    onSecondary = BloomCardSolid,
    secondaryContainer = BloomLavenderContainer,
    onSecondaryContainer = BloomTextMain,
    tertiary = WaterDeepBlue,
    onTertiary = BloomCardSolid,
    tertiaryContainer = WaterSoftWash,
    onTertiaryContainer = WaterDeepBlue,
    background = MintBgStart,
    onBackground = BloomTextMain,
    surface = BloomCreamBg,
    onSurface = BloomTextMain,
    surfaceVariant = MintBgMid,
    onSurfaceVariant = BloomTextMuted,
    surfaceContainerLowest = BloomCardSolid,
    surfaceContainerLow = MintBgStart,
    surfaceContainer = BloomCardSurface,
    surfaceContainerHigh = MintContainer,
    surfaceContainerHighest = WaterSoftWash,
    outline = BloomCardBorder,
    outlineVariant = BloomCardBorder,
    error = BloomErrorFg,
    onError = BloomCardSolid,
    errorContainer = BloomErrorBg,
    onErrorContainer = BloomErrorFg,
)

fun bloomBackgroundColors(accentTheme: BloomAccentTheme): List<Color> = when (accentTheme) {
    BloomAccentTheme.BLUSH -> listOf(BloomBlushBg, BloomLavenderBg, BloomBlushBg)
    BloomAccentTheme.LAVENDER -> listOf(LavenderBgStart, LavenderBgMid, BloomBlushBg)
    BloomAccentTheme.MINT -> listOf(MintBgStart, MintBgMid, MintBgStart)
}

val BloomShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BloomTheme(
    accentTheme: BloomAccentTheme = BloomAccentTheme.BLUSH,
    content: @Composable () -> Unit,
) {
    val scheme = when (accentTheme) {
        BloomAccentTheme.BLUSH -> BloomBlushColorScheme
        BloomAccentTheme.LAVENDER -> BloomLavenderColorScheme
        BloomAccentTheme.MINT -> BloomMintColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = BloomTypography,
        shapes = BloomShapes,
        content = content,
    )
}
