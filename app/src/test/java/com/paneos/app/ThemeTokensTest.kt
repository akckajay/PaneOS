package com.paneos.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.paneDarkColors
import com.paneos.app.theme.paneLightColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ThemeTokensTest {

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = foreground.luminance().toDouble() + 0.05
        val l2 = background.luminance().toDouble() + 0.05
        return max(l1, l2) / min(l1, l2)
    }

    @Test
    fun lightThemeTextContrastMeetsWcagAA() {
        val colors = paneLightColors()
        assertTrue(
            "Primary text on window background must be >= 4.5:1",
            contrastRatio(colors.textPrimary, colors.windowBackground) >= 4.5
        )
        assertTrue(
            "Secondary text on card background must be >= 4.5:1",
            contrastRatio(colors.textSecondary, colors.cardBackground) >= 4.5
        )
    }

    @Test
    fun darkThemeTextContrastMeetsWcagAA() {
        val colors = paneDarkColors()
        assertTrue(
            "Primary text on window background must be >= 4.5:1",
            contrastRatio(colors.textPrimary, colors.windowBackground) >= 4.5
        )
        assertTrue(
            "Secondary text on card background must be >= 4.5:1",
            contrastRatio(colors.textSecondary, colors.cardBackground) >= 4.5
        )
    }

    @Test
    fun accentOnAccentContrastMeetsWcagAA() {
        PaneAccents.presets.forEach { (name, accent) ->
            val light = paneLightColors(accent)
            val dark = paneDarkColors(accent)
            assertTrue(
                "Light onAccent for $name must be >= 4.5:1",
                contrastRatio(light.onAccent, light.accent) >= 4.5
            )
            assertTrue(
                "Dark onAccent for $name must be >= 4.5:1",
                contrastRatio(dark.onAccent, dark.accent) >= 4.5
            )
        }
    }
}
