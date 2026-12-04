package com.sahil.vehicletracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class SemanticColors(
    val active: Color,
    val activeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val overdue: Color,
    val overdueContainer: Color
)

private val LightSemanticColors = SemanticColors(
    active = StatusActiveLight,
    activeContainer = StatusActiveContainerLight,
    warning = StatusWarningLight,
    warningContainer = StatusWarningContainerLight,
    overdue = StatusOverdueLight,
    overdueContainer = StatusOverdueContainerLight
)

private val DarkSemanticColors = SemanticColors(
    active = StatusActiveDark,
    activeContainer = StatusActiveContainerDark,
    warning = StatusWarningDark,
    warningContainer = StatusWarningContainerDark,
    overdue = StatusOverdueDark,
    overdueContainer = StatusOverdueContainerDark
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = SteelBlueLight,
    onPrimary = OnSteelBlueLight,
    primaryContainer = SteelBlueContainerLight,
    onPrimaryContainer = OnSteelBlueContainerLight,
    secondary = SlateLight,
    onSecondary = OnSlateLight,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = OnSlateContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = StatusOverdueLight,
    onError = Color.White,
    errorContainer = StatusOverdueContainerLight,
    onErrorContainer = StatusOverdueLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SteelBlueDark,
    onPrimary = OnSteelBlueDark,
    primaryContainer = SteelBlueContainerDark,
    onPrimaryContainer = OnSteelBlueContainerDark,
    secondary = SlateDark,
    onSecondary = OnSlateDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    error = StatusOverdueDark,
    onError = Color(0xFF2B0B0B),
    errorContainer = StatusOverdueContainerDark,
    onErrorContainer = StatusOverdueDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun GarageLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
