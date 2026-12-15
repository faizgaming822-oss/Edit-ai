package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ObsidianGoldColorScheme = darkColorScheme(
    primary = PureGold,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepBronze,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = CharcoalPanel,
    onSecondaryContainer = ChampagneGold,
    tertiary = WarmAmber,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = IvoryText,
    surface = CarbonStudio,
    onSurface = IvoryText,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = WarmPewter,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonStudio,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = CharcoalPanel,
    outline = HairlineGold,
    outlineVariant = HairlineSubtle,
    error = CrimsonAlert,
    onError = IvoryText
)

private val EditorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EditorByFaizTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianGoldColorScheme,
        typography = AppTypography,
        shapes = EditorShapes,
        content = content
    )
}
