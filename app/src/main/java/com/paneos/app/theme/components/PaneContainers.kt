package com.paneos.app.theme.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.paneos.app.theme.PaneDepth
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens

@Composable
fun PaneCard(
    modifier: Modifier = Modifier,
    depth: PaneDepth = PaneDepth.Window,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PaneTheme.colors
    val elevation = when (depth) {
        PaneDepth.Desktop -> PaneTokens.Elevation.desktop
        PaneDepth.Window -> PaneTokens.Elevation.windowActive
        PaneDepth.Flyout -> PaneTokens.Elevation.flyout
        PaneDepth.Dialog -> PaneTokens.Elevation.dialog
    }
    val shape = when (depth) {
        PaneDepth.Desktop -> PaneTokens.Shapes.button
        PaneDepth.Window, PaneDepth.Flyout, PaneDepth.Dialog -> PaneTokens.Shapes.window
    }
    val bgColor = when (depth) {
        PaneDepth.Desktop -> colors.cardBackground
        PaneDepth.Window -> colors.cardBackground
        PaneDepth.Flyout -> colors.flyoutBackground
        PaneDepth.Dialog -> colors.dialogBackground
    }

    Column(
        modifier = modifier
            .shadow(elevation, shape)
            .clip(shape)
            .background(bgColor)
            .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, shape)
            .padding(PaneTokens.Spacing.lg),
        content = content
    )
}

@Composable
fun PaneTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    Row(
        modifier = modifier
            .height(PaneTokens.Sizes.controlHeight)
            .clip(PaneTokens.Shapes.button)
            .background(colors.cardSecondary)
            .padding(PaneTokens.Spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val isHovered by interactionSource.collectIsHoveredAsState()
            val bg = when {
                selected -> colors.cardBackground
                isHovered -> colors.controlHover
                else -> colors.cardSecondary
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(PaneTokens.Shapes.button)
                    .background(bg)
                    .then(
                        if (selected) {
                            Modifier.border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.button)
                        } else {
                            Modifier
                        }
                    )
                    .hoverable(interactionSource)
                    .clickable { onTabSelected(index) }
                    .padding(horizontal = PaneTokens.Spacing.md),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = if (selected) PaneTheme.typography.bodySemibold else PaneTheme.typography.body,
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PaneProgressBar(
    progress: Float?, // null = indeterminate
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    val reducedMotion = PaneTheme.reducedMotion

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(PaneTokens.Shapes.progressBar)
            .background(colors.borderSubtle)
    ) {
        if (progress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(PaneTokens.Shapes.progressBar)
                    .background(colors.accent)
            )
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "progress")
            val fraction by infiniteTransition.animateFloat(
                initialValue = 0.15f,
                targetValue = 0.85f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = if (reducedMotion) 1 else 1000,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "indeterminate"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(PaneTokens.Shapes.progressBar)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
fun PaneDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PaneTheme.colors
    Dialog(onDismissRequest = onDismissRequest) {
        PaneCard(
            depth = PaneDepth.Dialog,
            modifier = modifier.widthIn(min = 320.dp, max = 480.dp)
        ) {
            Text(
                text = title,
                style = PaneTheme.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column(
                modifier = Modifier.padding(vertical = PaneTokens.Spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                content = content
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

sealed interface PaneScreenState {
    data object Ready : PaneScreenState
    data class Loading(val message: String = "Loading…") : PaneScreenState
    data class Empty(val title: String, val nextStep: String, val actionLabel: String? = null) : PaneScreenState
    data class Error(val title: String, val nextStep: String, val retryLabel: String = "Try again") : PaneScreenState
}

@Composable
fun PaneStateOverlay(
    state: PaneScreenState,
    onAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    if (state is PaneScreenState.Ready) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(PaneTokens.Spacing.xl),
        contentAlignment = Alignment.Center
    ) {
        PaneCard(
            depth = PaneDepth.Window,
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            when (state) {
                is PaneScreenState.Loading -> {
                    Text(state.message, style = PaneTheme.typography.bodySemibold, color = colors.textPrimary)
                    Box(modifier = Modifier.padding(top = PaneTokens.Spacing.md)) {
                        PaneProgressBar(progress = null)
                    }
                }
                is PaneScreenState.Empty -> {
                    Text(state.title, style = PaneTheme.typography.subtitle, color = colors.textPrimary)
                    Text(
                        text = state.nextStep,
                        style = PaneTheme.typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = PaneTokens.Spacing.xs)
                    )
                    if (state.actionLabel != null) {
                        Box(modifier = Modifier.padding(top = PaneTokens.Spacing.md)) {
                            PaneTextButton(
                                text = state.actionLabel,
                                onClick = onAction,
                                variant = PaneButtonVariant.Accent
                            )
                        }
                    }
                }
                is PaneScreenState.Error -> {
                    Text(state.title, style = PaneTheme.typography.subtitle, color = colors.danger)
                    Text(
                        text = state.nextStep,
                        style = PaneTheme.typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = PaneTokens.Spacing.xs)
                    )
                    Box(modifier = Modifier.padding(top = PaneTokens.Spacing.md)) {
                        PaneTextButton(
                            text = state.retryLabel,
                            onClick = onAction,
                            variant = PaneButtonVariant.Accent
                        )
                    }
                }
                PaneScreenState.Ready -> Unit
            }
        }
    }
}
