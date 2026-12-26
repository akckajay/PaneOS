package com.paneos.app.theme.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens

enum class PaneButtonVariant {
    Standard,
    Accent,
    Subtle,
    Danger
}

@Composable
fun PaneButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PaneButtonVariant = PaneButtonVariant.Standard,
    enabled: Boolean = true,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = PaneTokens.Spacing.md),
    content: @Composable RowScope.() -> Unit
) {
    val colors = PaneTheme.colors
    val reducedMotion = PaneTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val duration = if (reducedMotion) 0 else PaneTokens.Motion.PRESS_MS

    val targetBackground = when {
        !enabled -> colors.controlDisabled
        variant == PaneButtonVariant.Accent -> when {
            isPressed -> colors.accent.copy(alpha = 0.80f)
            isHovered -> colors.accent.copy(alpha = 0.90f)
            else -> colors.accent
        }
        variant == PaneButtonVariant.Danger -> when {
            isPressed -> colors.danger.copy(alpha = 0.80f)
            isHovered -> colors.danger.copy(alpha = 0.90f)
            else -> colors.danger
        }
        variant == PaneButtonVariant.Subtle -> when {
            selected -> colors.accentSubtle
            isPressed -> colors.controlPressed
            isHovered -> colors.controlHover
            else -> Color.Transparent
        }
        else -> when {
            selected -> colors.accentSubtle
            isPressed -> colors.controlPressed
            isHovered -> colors.controlHover
            else -> colors.controlRest
        }
    }

    val targetContent = when {
        !enabled -> colors.textDisabled
        variant == PaneButtonVariant.Accent -> colors.onAccent
        variant == PaneButtonVariant.Danger -> colors.onDanger
        selected -> colors.accent
        else -> colors.textPrimary
    }

    val backgroundColor by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(duration, easing = PaneTokens.Motion.easeOut),
        label = "buttonBg"
    )

    val borderColor = when {
        isFocused -> colors.accent
        !enabled -> colors.borderSubtle
        variant == PaneButtonVariant.Accent || variant == PaneButtonVariant.Danger -> Color.Transparent
        variant == PaneButtonVariant.Subtle && !selected -> Color.Transparent
        selected -> colors.accent
        else -> colors.borderSubtle
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = PaneTokens.Sizes.controlHeight)
            .height(PaneTokens.Sizes.controlHeight)
            .clip(PaneTokens.Shapes.button)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        shape = PaneTokens.Shapes.button,
        color = backgroundColor,
        border = if (borderColor != Color.Transparent) {
            BorderStroke(PaneTokens.Sizes.borderStroke, borderColor)
        } else {
            null
        }
    ) {
        CompositionLocalProvider(LocalContentColor provides targetContent) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm, Alignment.CenterHorizontally),
                content = content
            )
        }
    }
}

@Composable
fun PaneTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PaneButtonVariant = PaneButtonVariant.Standard,
    enabled: Boolean = true,
    selected: Boolean = false
) {
    PaneButton(
        onClick = onClick,
        modifier = modifier,
        variant = variant,
        enabled = enabled,
        selected = selected
    ) {
        Text(
            text = text,
            style = PaneTheme.typography.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PaneToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null
) {
    val colors = PaneTheme.colors
    val reducedMotion = PaneTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val duration = if (reducedMotion) 0 else PaneTokens.Motion.PRESS_MS

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.controlDisabled
            checked && isPressed -> colors.accent.copy(alpha = 0.80f)
            checked && isHovered -> colors.accent.copy(alpha = 0.90f)
            checked -> colors.accent
            isPressed -> colors.controlPressed
            isHovered -> colors.controlHover
            else -> Color.Transparent
        },
        animationSpec = tween(duration),
        label = "toggleTrack"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = tween(duration, easing = PaneTokens.Motion.easeOut),
        label = "toggleThumb"
    )

    val thumbColor = when {
        !enabled -> colors.textDisabled
        checked -> colors.onAccent
        else -> colors.textSecondary
    }

    Row(
        modifier = modifier
            .clip(PaneTokens.Shapes.button)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = PaneTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 20.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = PaneTokens.Sizes.borderStroke,
                    color = if (checked && enabled) colors.accent else colors.borderStrong,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(if (isPressed && enabled) 14.dp else 12.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
        if (label != null) {
            Text(
                text = label,
                style = PaneTheme.typography.body,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaneTooltip(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    Box(
        modifier = modifier
            .shadow(PaneTokens.Elevation.flyout, PaneTokens.Shapes.tooltip)
            .clip(PaneTokens.Shapes.tooltip)
            .background(colors.flyoutBackground)
            .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.tooltip)
            .padding(horizontal = PaneTokens.Spacing.sm, vertical = PaneTokens.Spacing.xs)
    ) {
        Text(
            text = text,
            style = PaneTheme.typography.caption,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
