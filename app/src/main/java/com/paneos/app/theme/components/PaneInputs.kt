package com.paneos.app.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import kotlin.math.roundToInt

@Composable
fun PaneTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    singleLine: Boolean = true
) {
    val colors = PaneTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bgColor = when {
        !enabled -> colors.controlDisabled
        isFocused -> colors.cardBackground
        isHovered -> colors.controlHover
        else -> colors.controlRest
    }

    Box(
        modifier = modifier
            .height(PaneTokens.Sizes.controlHeight)
            .clip(PaneTokens.Shapes.input)
            .background(bgColor)
            .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.input)
            .hoverable(interactionSource = interactionSource, enabled = enabled),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            interactionSource = interactionSource,
            textStyle = PaneTheme.typography.body.copy(
                color = if (enabled) colors.textPrimary else colors.textDisabled
            ),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PaneTokens.Spacing.sm),
            decorationBox = { innerTextField ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = PaneTheme.typography.body,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                innerTextField()
            }
        )
        // Fluent bottom accent focus line
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(if (isFocused) 2.dp else 1.dp)
                .background(if (isFocused) colors.accent else colors.borderStrong)
        )
    }
}

@Composable
fun PaneSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true
) {
    val colors = PaneTheme.colors
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)

    val thumbSize = 16.dp
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val usableWidthPx = (trackWidthPx - thumbSizePx).coerceAtLeast(1f)

    fun updateFromPx(x: Float) {
        val fraction = ((x - thumbSizePx / 2f) / usableWidthPx).coerceIn(0f, 1f)
        val mapped = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
        onValueChange(mapped)
    }

    Box(
        modifier = modifier
            .height(PaneTokens.Sizes.controlHeight)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset -> updateFromPx(offset.x) }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromPx(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Inactive track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(PaneTokens.Shapes.slider)
                .background(if (enabled) colors.borderStrong else colors.controlDisabled)
        )
        // Active track
        Box(
            modifier = Modifier
                .fillMaxWidth(normalized)
                .height(4.dp)
                .clip(PaneTokens.Shapes.slider)
                .background(if (enabled) colors.accent else colors.textDisabled)
        )
        // Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset((normalized * usableWidthPx).roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (enabled) colors.cardBackground else colors.controlDisabled)
                .border(2.dp, if (enabled) colors.accent else colors.textDisabled, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (enabled) colors.accent else colors.textDisabled)
            )
        }
    }
}

@Composable
fun <T> PaneDropdown(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = PaneTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        PaneButton(
            onClick = { if (enabled) expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = itemLabel(selectedItem),
                    style = PaneTheme.typography.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "▾",
                    style = PaneTheme.typography.caption,
                    color = colors.textSecondary
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(colors.flyoutBackground)
                .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
        ) {
            Column(modifier = Modifier.padding(PaneTokens.Spacing.xs)) {
                items.forEach { item ->
                    PaneMenuRow(
                        label = itemLabel(item),
                        selected = item == selectedItem,
                        onClick = {
                            expanded = false
                            onItemSelected(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PaneMenuRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    trailingText: String? = null
) {
    val colors = PaneTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        !enabled -> colors.flyoutBackground
        selected -> colors.accentSubtle
        isHovered -> colors.controlHover
        else -> colors.flyoutBackground
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PaneTokens.Sizes.menuRowHeight)
            .clip(PaneTokens.Shapes.listHighlight)
            .background(bg)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = PaneTokens.Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (selected) PaneTheme.typography.bodySemibold else PaneTheme.typography.body,
            color = when {
                !enabled -> colors.textDisabled
                selected -> colors.accent
                else -> colors.textPrimary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = PaneTheme.typography.caption,
                color = colors.textSecondary
            )
        }
    }
}
