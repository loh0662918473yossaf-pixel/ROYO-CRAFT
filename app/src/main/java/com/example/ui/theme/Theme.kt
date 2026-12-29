package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MiniCraftColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ObsidianDeep,
    primaryContainer = EmeraldDark,
    onPrimaryContainer = TextPrimary,
    secondary = DiamondCyan,
    onSecondary = ObsidianDeep,
    secondaryContainer = SlateCard,
    onSecondaryContainer = DiamondCyan,
    tertiary = AmberGold,
    onTertiary = ObsidianDeep,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = TerracottaRed,
    onError = TextPrimary,
)

private val MiniCraftShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun MiniCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MiniCraftColorScheme,
        typography = MiniCraftTypography,
        shapes = MiniCraftShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MiniCraftTheme(content = content)
}
