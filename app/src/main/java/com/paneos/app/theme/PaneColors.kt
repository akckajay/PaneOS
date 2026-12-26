package com.paneos.app.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Immutable
data class PaneColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val windowBackground: Color,
    val cardBackground: Color,
    val cardSecondary: Color,
    val flyoutBackground: Color,
    val dialogBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val controlRest: Color,
    val controlHover: Color,
    val controlPressed: Color,
    val controlDisabled: Color,
    val divider: Color,
    val danger: Color,
    val onDanger: Color,
    val success: Color,
    val warning: Color,
    val scrim: Color
)

object PaneAccents {
    val Cobalt = Color(0xFF0067C0)
    val Teal = Color(0xFF008272)
    val Violet = Color(0xFF744DA9)
    val Rose = Color(0xFFC239B3)
    val Amber = Color(0xFFCA5010)
    val Emerald = Color(0xFF107C10)

    val presets: List<Pair<String, Color>> = listOf(
        "Cobalt" to Cobalt,
        "Teal" to Teal,
        "Violet" to Violet,
        "Rose" to Rose,
        "Amber" to Amber,
        "Emerald" to Emerald
    )
}

fun paneLightColors(accent: Color = PaneAccents.Cobalt): PaneColors {
    val onAccent = if (accent.luminance() > 0.42f) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
    return PaneColors(
        isDark = false,
        accent = accent,
        onAccent = onAccent,
        accentSubtle = accent.copy(alpha = 0.12f),
        windowBackground = Color(0xFFF3F3F3),
        cardBackground = Color(0xFFFBFBFB),
        cardSecondary = Color(0xFFEDEDED),
        flyoutBackground = Color(0xFFF6F6F6),
        dialogBackground = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF1A1A1A),
        textSecondary = Color(0xFF5A5A5A), // >= 4.5:1 on #F3F3F3 and #FBFBFB
        textDisabled = Color(0xFF8A8A8A),
        borderSubtle = Color(0xFFDCDCDC),
        borderStrong = Color(0xFFBDBDBD),
        controlRest = Color(0xFFFBFBFB),
        controlHover = Color(0xFFEBEBEB),
        controlPressed = Color(0xFFDCDCDC),
        controlDisabled = Color(0xFFE8E8E8),
        divider = Color(0xFFE2E2E2),
        danger = Color(0xFFC42B1C),
        onDanger = Color(0xFFFFFFFF),
        success = Color(0xFF0F7B0F),
        warning = Color(0xFF9D5D00),
        scrim = Color(0x4D000000)
    )
}

fun paneDarkColors(accent: Color = PaneAccents.Cobalt): PaneColors {
    val effectiveAccent = if (accent == PaneAccents.Cobalt) Color(0xFF60CDFF) else accent
    val onAccent = if (effectiveAccent.luminance() > 0.42f) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
    return PaneColors(
        isDark = true,
        accent = effectiveAccent,
        onAccent = onAccent,
        accentSubtle = effectiveAccent.copy(alpha = 0.18f),
        windowBackground = Color(0xFF202020),
        cardBackground = Color(0xFF2B2B2B),
        cardSecondary = Color(0xFF262626),
        flyoutBackground = Color(0xFF2C2C2C),
        dialogBackground = Color(0xFF2B2B2B),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFC8C8C8), // >= 4.5:1 on #202020 and #2B2B2B
        textDisabled = Color(0xFF7A7A7A),
        borderSubtle = Color(0xFF3A3A3A),
        borderStrong = Color(0xFF525252),
        controlRest = Color(0xFF333333),
        controlHover = Color(0xFF3E3E3E),
        controlPressed = Color(0xFF2A2A2A),
        controlDisabled = Color(0xFF292929),
        divider = Color(0xFF383838),
        danger = Color(0xFFE84839),
        onDanger = Color(0xFFFFFFFF),
        success = Color(0xFF6CCB5F),
        warning = Color(0xFFFCE100),
        scrim = Color(0x73000000)
    )
}

val LocalPaneColors = staticCompositionLocalOf { paneDarkColors() }
