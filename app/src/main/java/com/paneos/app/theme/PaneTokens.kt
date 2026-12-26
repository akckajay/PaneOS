package com.paneos.app.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object PaneTokens {
    // Logical desktop canvas height in units; width scales by device aspect ratio (e.g., 1280 for 20:9).
    const val LOGICAL_HEIGHT = 576f

    object Shapes {
        val windowRadius = 8.dp
        val controlRadius = 4.dp
        val noneRadius = 0.dp

        val window = RoundedCornerShape(windowRadius)
        val flyout = RoundedCornerShape(windowRadius)
        val menu = RoundedCornerShape(windowRadius)
        val dialog = RoundedCornerShape(windowRadius)

        val button = RoundedCornerShape(controlRadius)
        val input = RoundedCornerShape(controlRadius)
        val listHighlight = RoundedCornerShape(controlRadius)
        val tooltip = RoundedCornerShape(controlRadius)
        val slider = RoundedCornerShape(controlRadius)
        val progressBar = RoundedCornerShape(controlRadius)

        val snapped = RoundedCornerShape(noneRadius)
    }

    object Spacing {
        val xxs = 2.dp
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 24.dp
        val xxl = 32.dp

        val windowPadding = 16.dp
    }

    object Sizes {
        val titleBarHeight = 32.dp
        val windowButtonWidth = 46.dp
        val controlHeight = 32.dp
        val menuRowHeight = 36.dp
        val taskbarHeight = 48.dp
        val taskbarIconSize = 24.dp
        val taskbarTargetSize = 40.dp
        val desktopIconSize = 48.dp
        val startMenuWidth = 640.dp
        val startMenuMaxHeight = 520.dp
        val borderStroke = 1.dp
    }

    object Elevation {
        val desktop = 0.dp
        val windowInactive = 4.dp
        val windowActive = 10.dp
        val flyout = 16.dp
        val dialog = 24.dp
    }

    object Motion {
        const val PRESS_MS = 100
        const val WINDOW_MS = 200
        const val PANEL_MS = 250

        val easeOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
        val easeIn: Easing = CubicBezierEasing(0.7f, 0f, 0.84f, 0f)
    }
}

enum class PaneDepth {
    Desktop,
    Window,
    Flyout,
    Dialog
}

val LocalReducedMotion = staticCompositionLocalOf { false }
