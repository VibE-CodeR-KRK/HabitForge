package com.example.habitforge.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.habitforge.logic.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = OnElectricLime,
    primaryContainer = ElectricLimeContainer,
    onPrimaryContainer = OnElectricLimeContainer,
    secondary = ForgeAmber,
    onSecondary = OnForgeAmber,
    secondaryContainer = ForgeAmberContainer,
    onSecondaryContainer = OnForgeAmberContainer,
    tertiary = ForgeCoral,
    tertiaryContainer = ForgeCoralContainer,
    onTertiaryContainer = OnForgeCoralContainer,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = ForgeCoral,
    errorContainer = ForgeCoralContainer,
    onErrorContainer = OnForgeCoralContainer
)

private val LightColorScheme = lightColorScheme(
    primary = ForestLime,
    onPrimary = OnForestLime,
    primaryContainer = ForestLimeContainer,
    onPrimaryContainer = OnForestLimeContainer,
    secondary = RichAmber,
    onSecondary = OnRichAmber,
    secondaryContainer = RichAmberContainer,
    onSecondaryContainer = OnRichAmberContainer,
    tertiary = LightCoral,
    tertiaryContainer = LightCoralContainer,
    onTertiaryContainer = OnLightCoralContainer,
    background = LightBg,
    onBackground = InkDark,
    surface = LightSurface,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = InkDarkMuted,
    surfaceContainerLowest = LightBg,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = LightCoral,
    errorContainer = LightCoralContainer,
    onErrorContainer = OnLightCoralContainer
)

val HabitforgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HabitforgeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = if (themeMode == ThemeMode.DARK) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HabitforgeTypography,
        shapes = HabitforgeShapes,
        content = content
    )
}
