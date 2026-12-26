package com.paneos.app.windowing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.paneos.app.apps.PaneApp
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import kotlin.math.roundToInt

@Composable
fun PaneWindowFrame(
    window: PaneWindow,
    app: PaneApp,
    isFocused: Boolean,
    workArea: Rect,
    windowManager: PaneWindowManager,
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    val density = LocalDensity.current
    val isSnappedOrMax = window.state != WindowDisplayState.Normal
    val shape = if (isSnappedOrMax) PaneTokens.Shapes.snapped else PaneTokens.Shapes.window
    val elevation = if (isFocused) PaneTokens.Elevation.windowActive else PaneTokens.Elevation.windowInactive
    var showSnapLayouts by remember { mutableStateOf(false) }

    val minW = app.minimumSize.width.value
    val minH = app.minimumSize.height.value

    AnimatedVisibility(
        visible = window.state != WindowDisplayState.Minimised,
        enter = fadeIn(tween(PaneTokens.Motion.WINDOW_MS)) + scaleIn(initialScale = 0.92f, animationSpec = tween(PaneTokens.Motion.WINDOW_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.WINDOW_MS)) + scaleOut(targetScale = 0.92f, animationSpec = tween(PaneTokens.Motion.WINDOW_MS))
    ) {
        Box(
            modifier = modifier
                .offset {
                    IntOffset(
                        (window.x * density.density).roundToInt(),
                        (window.y * density.density).roundToInt()
                    )
                }
                .size(window.width.dp, window.height.dp)
                .shadow(elevation, shape)
                .clip(shape)
                .background(colors.windowBackground.copy(alpha = 0.96f))
                .border(
                    width = PaneTokens.Sizes.borderStroke,
                    color = if (isFocused) colors.borderStrong else colors.borderSubtle,
                    shape = shape
                )
                .pointerInput(window.id) {
                    detectTapGestures(onPress = {
                        windowManager.focusWindow(window.id)
                    })
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 32-unit Mica-like Title Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PaneTokens.Sizes.titleBarHeight)
                        .background(
                            if (isFocused) colors.accent.copy(alpha = 0.08f) else Color.Transparent
                        )
                        .pointerInput(window.id) {
                            detectTapGestures(
                                onTap = { windowManager.focusWindow(window.id) },
                                onDoubleTap = { windowManager.toggleMaximise(window.id, workArea) }
                            )
                        }
                        .pointerInput(window.id, workArea) {
                            detectDragGestures(
                                onDragStart = { windowManager.focusWindow(window.id) },
                                onDragEnd = {
                                    val target = windowManager.snapPreviewTarget
                                    if (target != null) {
                                        windowManager.snapWindow(window.id, target, workArea)
                                    }
                                    windowManager.snapPreviewRect = null
                                    windowManager.snapPreviewTarget = null
                                    windowManager.saveState()
                                },
                                onDragCancel = {
                                    windowManager.snapPreviewRect = null
                                    windowManager.snapPreviewTarget = null
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val dx = dragAmount.x / density.density
                                val dy = dragAmount.y / density.density
                                windowManager.moveWindow(window.id, dx, dy, workArea)
                                val cursorApprox = Offset(
                                    window.x + change.position.x / density.density,
                                    window.y + change.position.y / density.density
                                )
                                windowManager.updateSnapPreview(cursorApprox, workArea)
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = PaneTokens.Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                            app.icon()
                        }
                        Text(
                            text = window.title,
                            style = PaneTheme.typography.caption,
                            color = if (isFocused) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 46-unit wide window caption buttons
                    Row(modifier = Modifier.fillMaxHeight()) {
                        WindowCaptionButton(
                            icon = PaneIcon.Minimise,
                            isDanger = false,
                            onClick = { windowManager.minimiseWindow(window.id) }
                        )
                        Box {
                            WindowCaptionButton(
                                icon = if (window.state == WindowDisplayState.Maximised) PaneIcon.Restore else PaneIcon.Maximise,
                                isDanger = false,
                                onClick = { windowManager.toggleMaximise(window.id, workArea) },
                                onLongClick = { showSnapLayouts = true }
                            )
                            DropdownMenu(
                                expanded = showSnapLayouts,
                                onDismissRequest = { showSnapLayouts = false },
                                modifier = Modifier
                                    .background(colors.flyoutBackground)
                                    .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.flyout)
                            ) {
                                SnapLayoutsFlyout(
                                    onSelect = { target ->
                                        showSnapLayouts = false
                                        windowManager.snapWindow(window.id, target, workArea)
                                    }
                                )
                            }
                        }
                        WindowCaptionButton(
                            icon = PaneIcon.Close,
                            isDanger = true,
                            onClick = { windowManager.closeWindow(window.id) }
                        )
                    }
                }

                // App content area
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.windowBackground)
                ) {
                    app.content(window.id)
                }
            }

            // 4 edges + 4 corners resize handles (10-unit touch targets)
            if (window.state == WindowDisplayState.Normal) {
                val edgeHit = 10.dp
                // Right
                ResizeHandle(
                    Modifier.align(Alignment.CenterEnd).width(edgeHit).fillMaxHeight(),
                    ResizeEdge.Right, window.id, minW, minH, workArea, windowManager, density.density
                )
                // Left
                ResizeHandle(
                    Modifier.align(Alignment.CenterStart).width(edgeHit).fillMaxHeight(),
                    ResizeEdge.Left, window.id, minW, minH, workArea, windowManager, density.density
                )
                // Bottom
                ResizeHandle(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(edgeHit),
                    ResizeEdge.Bottom, window.id, minW, minH, workArea, windowManager, density.density
                )
                // Top
                ResizeHandle(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(6.dp),
                    ResizeEdge.Top, window.id, minW, minH, workArea, windowManager, density.density
                )
                // Corners
                ResizeHandle(Modifier.align(Alignment.BottomEnd).size(16.dp), ResizeEdge.BottomRight, window.id, minW, minH, workArea, windowManager, density.density)
                ResizeHandle(Modifier.align(Alignment.BottomStart).size(16.dp), ResizeEdge.BottomLeft, window.id, minW, minH, workArea, windowManager, density.density)
                ResizeHandle(Modifier.align(Alignment.TopEnd).size(12.dp), ResizeEdge.TopRight, window.id, minW, minH, workArea, windowManager, density.density)
                ResizeHandle(Modifier.align(Alignment.TopStart).size(12.dp), ResizeEdge.TopLeft, window.id, minW, minH, workArea, windowManager, density.density)
            }
        }
    }
}

@Composable
private fun ResizeHandle(
    modifier: Modifier,
    edge: ResizeEdge,
    windowId: String,
    minW: Float,
    minH: Float,
    workArea: Rect,
    windowManager: PaneWindowManager,
    densityScale: Float
) {
    Box(
        modifier = modifier.pointerInput(windowId, edge) {
            detectDragGestures(
                onDragStart = { windowManager.focusWindow(windowId) },
                onDragEnd = { windowManager.saveState() }
            ) { change, dragAmount ->
                change.consume()
                windowManager.resizeWindow(
                    id = windowId,
                    edge = edge,
                    dx = dragAmount.x / densityScale,
                    dy = dragAmount.y / densityScale,
                    minWidth = minW,
                    minHeight = minH,
                    workArea = workArea
                )
            }
        }
    )
}

@Composable
private fun WindowCaptionButton(
    icon: PaneIcon,
    isDanger: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = PaneTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        isDanger && isHovered -> colors.danger
        isHovered -> colors.controlHover
        else -> Color.Transparent
    }
    val tint = if (isDanger && isHovered) colors.onDanger else colors.textPrimary

    Box(
        modifier = Modifier
            .width(PaneTokens.Sizes.windowButtonWidth)
            .fillMaxHeight()
            .background(bg)
            .hoverable(interactionSource)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        PaneIconView(icon = icon, size = 14.dp, tint = tint)
    }
}

@Composable
private fun SnapLayoutsFlyout(onSelect: (WindowDisplayState) -> Unit) {
    val colors = PaneTheme.colors
    Column(
        modifier = Modifier.padding(PaneTokens.Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
    ) {
        Text("Snap layouts", style = PaneTheme.typography.caption, color = colors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            // Halves
            Row(
                modifier = Modifier
                    .size(56.dp, 36.dp)
                    .border(1.dp, colors.borderStrong, PaneTokens.Shapes.button)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.accent.copy(alpha = 0.35f)).clickable { onSelect(WindowDisplayState.SnappedLeft) })
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedRight) })
            }
            // Thirds
            Row(
                modifier = Modifier
                    .size(64.dp, 36.dp)
                    .border(1.dp, colors.borderStrong, PaneTokens.Shapes.button)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.accent.copy(alpha = 0.35f)).clickable { onSelect(WindowDisplayState.SnappedLeftThird) })
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedCenterThird) })
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedRightThird) })
            }
            // Quarters
            Column(
                modifier = Modifier
                    .size(56.dp, 36.dp)
                    .border(1.dp, colors.borderStrong, PaneTokens.Shapes.button)
                    .padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors.accent.copy(alpha = 0.35f)).clickable { onSelect(WindowDisplayState.SnappedTopLeft) })
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedTopRight) })
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedBottomLeft) })
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors.controlHover).clickable { onSelect(WindowDisplayState.SnappedBottomRight) })
                }
            }
        }
    }
}
