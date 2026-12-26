package com.paneos.app.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object PaneTheme {
    val colors: PaneColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPaneColors.current

    val typography: PaneTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPaneTypography.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Immutable
data class LogicalViewportMetrics(
    val logicalWidth: Dp,
    val logicalHeight: Dp,
    val scalePxPerUnit: Float
)

@Composable
fun PaneOsTheme(
    darkTheme: Boolean = true,
    accentColor: Color = PaneAccents.Cobalt,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) paneDarkColors(accentColor) else paneLightColors(accentColor)
    val typography = PaneTypography()

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.windowBackground,
            onBackground = colors.textPrimary,
            surface = colors.cardBackground,
            onSurface = colors.textPrimary,
            error = colors.danger,
            onError = colors.onDanger
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.windowBackground,
            onBackground = colors.textPrimary,
            surface = colors.cardBackground,
            onSurface = colors.textPrimary,
            error = colors.danger,
            onError = colors.onDanger
        )
    }

    MaterialTheme(colorScheme = materialScheme) {
        CompositionLocalProvider(
            LocalPaneColors provides colors,
            LocalPaneTypography provides typography,
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides colors.textPrimary,
            LocalTextStyle provides typography.body,
            content = content
        )
    }
}

/**
 * Scales the logical desktop so height is always 576 units and width follows the device aspect ratio
 * (e.g., 1280 units on a 20:9 display). Inside this viewport, 1.dp == 1 logical unit and 1.sp == 1 logical unit.
 */
@Composable
fun ScaledDesktopViewport(
    modifier: Modifier = Modifier,
    textScaleMultiplier: Float = 1f,
    content: @Composable (LogicalViewportMetrics) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.coerceAtLeast(1).toFloat()
        val widthPx = constraints.maxWidth.coerceAtLeast(1).toFloat()
        val scalePxPerUnit = heightPx / PaneTokens.LOGICAL_HEIGHT
        val logicalWidthUnits = widthPx / scalePxPerUnit
        val scaledDensity = Density(
            density = scalePxPerUnit,
            fontScale = textScaleMultiplier.coerceIn(0.85f, 1.35f)
        )
        val metrics = LogicalViewportMetrics(
            logicalWidth = logicalWidthUnits.dp,
            logicalHeight = PaneTokens.LOGICAL_HEIGHT.dp,
            scalePxPerUnit = scalePxPerUnit
        )

        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            Box(modifier = Modifier.fillMaxSize()) {
                content(metrics)
            }
        }
    }
}
