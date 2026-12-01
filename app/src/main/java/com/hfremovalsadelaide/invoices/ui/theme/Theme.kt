package com.hfremovalsadelaide.invoices.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.settings.ThemeMode

private val HFRemovalsLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = ForestSoftTint,
    onPrimaryContainer = ForestGreen,
    secondary = GoldAccent,
    onSecondary = ForestCanopy,
    secondaryContainer = GoldSoftTint,
    onSecondaryContainer = GoldDeep,
    tertiary = ForestActive,
    onTertiary = PureWhite,
    background = SageSurface,
    onBackground = DeepInk,
    surface = WarmWhite,
    onSurface = DeepInk,
    surfaceVariant = IvoryContainer,
    onSurfaceVariant = MutedSage,
    outline = SageOutline,
    outlineVariant = SageOutline,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainerTint,
    onErrorContainer = ErrorCrimson
)

private val HFRemovalsDarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkCanvas,
    primaryContainer = Color(0xFF15382D),
    onPrimaryContainer = Color(0xFFC9EFE2),
    secondary = DarkGoldAccent,
    onSecondary = DarkCanvas,
    secondaryContainer = Color(0xFF332914),
    onSecondaryContainer = DarkGoldAccent,
    tertiary = GoldShimmer,
    onTertiary = DarkCanvas,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkError,
    onError = DarkErrorContainer,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError
)

val HFRemovalsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HFRemovalsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) HFRemovalsDarkColorScheme else HFRemovalsLightColorScheme,
        typography = HFRemovalsTypography,
        shapes = HFRemovalsShapes,
        content = content
    )
}
