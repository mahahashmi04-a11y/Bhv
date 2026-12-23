package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GhostlyDarkColorScheme = darkColorScheme(
    primary = SpectralCyan,
    onPrimary = GhostObsidian,
    primaryContainer = SpectralCyanContainer,
    onPrimaryContainer = SpectralCyanOnContainer,
    secondary = EtherealViolet,
    onSecondary = GhostIce,
    secondaryContainer = EtherealVioletContainer,
    onSecondaryContainer = EtherealVioletOnContainer,
    tertiary = SignalEmerald,
    onTertiary = GhostObsidian,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmerald,
    background = GhostObsidian,
    onBackground = GhostIce,
    surface = GhostSurface,
    onSurface = GhostIce,
    surfaceVariant = GhostSurfaceElevated,
    onSurfaceVariant = GhostMist,
    surfaceContainerLowest = GhostObsidian,
    surfaceContainerLow = GhostSurface,
    surfaceContainer = GhostSurfaceElevated,
    surfaceContainerHigh = GhostSurfaceHighest,
    surfaceContainerHighest = GhostSurfaceHighest,
    outline = GhostHairline,
    outlineVariant = GhostHairline.copy(alpha = 0.55f),
    error = SignalRose,
    onError = GhostObsidian,
    errorContainer = SignalRoseContainer,
    onErrorContainer = SignalRose
)

val GhostlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GhostlyTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = GhostlyDarkColorScheme,
        typography = GhostlyTypography,
        shapes = GhostlyShapes,
        content = content
    )
}
