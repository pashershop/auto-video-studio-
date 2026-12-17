package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = BrushedGold,
    onPrimary = DeepInk,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = WarmGoldLight,
    secondary = SacredEmeraldDark,
    onSecondary = IvoryWhite,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldTextDark,
    tertiary = ParchmentSand,
    onTertiary = DeepInk,
    background = ObsidianBlack,
    onBackground = IvoryWhite,
    surface = DeepCharcoal,
    onSurface = IvoryWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = MutedStone,
    surfaceContainerLow = DeepCharcoal,
    surfaceContainer = ElevatedCharcoal,
    surfaceContainerHigh = SoftCharcoal,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutlineSubtle,
    error = SoftCoralError,
    onError = DeepInk
)

private val StudioLightColorScheme = lightColorScheme(
    primary = AntiqueGold,
    onPrimary = PureWhite,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = GoldInkLight,
    secondary = SacredEmeraldLight,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = EmeraldTextLight,
    tertiary = WarmSlate,
    onTertiary = PureWhite,
    background = WarmAlabaster,
    onBackground = DeepCharcoalInk,
    surface = PureWhite,
    onSurface = DeepCharcoalInk,
    surfaceVariant = SoftSandSurface,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLow = PureWhite,
    surfaceContainer = SoftSandSurface,
    surfaceContainerHigh = ElevatedSand,
    outline = SandOutline,
    outlineVariant = SandOutlineSubtle,
    error = DeepRedError,
    onError = PureWhite
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun IslamicStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
