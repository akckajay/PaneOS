package com.paneos.app.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneDialog
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle

enum class PaneCursorShape {
    Arrow,
    Hand,
    TextBar,
    Move,
    Resize,
    Busy
}

@Stable
class CursorController {
    var position by mutableStateOf(Offset(640f, 288f))
    var shape by mutableStateOf(PaneCursorShape.Arrow)
    var isDragging by mutableStateOf(false)
    var showCursor by mutableStateOf(true)
    var speedMultiplier by mutableStateOf(1.35f)
    var sizeMultiplier by mutableStateOf(1.0f)
    var cursorColor by mutableStateOf(Color.White)
    var directTouchMode by mutableStateOf(false)
    var tapToClick by mutableStateOf(true)
    var swapVolumeKeys by mutableStateOf(false)

    fun moveBy(dxLogical: Float, dyLogical: Float, maxWidth: Float, maxHeight: Float) {
        val nextX = (position.x + dxLogical * speedMultiplier).coerceIn(0f, maxWidth - 1f)
        val nextY = (position.y + dyLogical * speedMultiplier).coerceIn(0f, maxHeight - 1f)
        position = Offset(nextX, nextY)
    }
}

@Composable
fun CursorOverlay(
    controller: CursorController,
    scalePxPerUnit: Float,
    modifier: Modifier = Modifier
) {
    if (!controller.showCursor || controller.directTouchMode) return

    val accentColor = PaneTheme.colors.accent
    Canvas(modifier = modifier.fillMaxSize()) {
        val x = controller.position.x * scalePxPerUnit
        val y = controller.position.y * scalePxPerUnit
        val s = scalePxPerUnit * controller.sizeMultiplier
        val fill = controller.cursorColor
        val outline = if (fill == Color.Black) Color.White else Color.Black

        when (controller.shape) {
            PaneCursorShape.Arrow, PaneCursorShape.Hand -> {
                val pointer = Path().apply {
                    moveTo(x, y)
                    lineTo(x, y + 18f * s)
                    lineTo(x + 4.8f * s, y + 13.8f * s)
                    lineTo(x + 8.5f * s, y + 21f * s)
                    lineTo(x + 11f * s, y + 19.6f * s)
                    lineTo(x + 7.2f * s, y + 12.6f * s)
                    lineTo(x + 13.2f * s, y + 12.6f * s)
                    close()
                }
                drawPath(pointer, fill)
                drawPath(pointer, outline, style = Stroke(width = 1.3f * s, join = StrokeJoin.Round))
            }
            PaneCursorShape.TextBar -> {
                drawLine(outline, Offset(x, y - 8f * s), Offset(x, y + 8f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)
                drawLine(fill, Offset(x, y - 8f * s), Offset(x, y + 8f * s), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
                drawLine(fill, Offset(x - 3f * s, y - 8f * s), Offset(x + 3f * s, y - 8f * s), strokeWidth = 1.5f * s)
                drawLine(fill, Offset(x - 3f * s, y + 8f * s), Offset(x + 3f * s, y + 8f * s), strokeWidth = 1.5f * s)
            }
            PaneCursorShape.Move, PaneCursorShape.Resize -> {
                drawCircle(outline, 7f * s, Offset(x, y), style = Stroke(width = 2.5f * s))
                drawCircle(fill, 5.5f * s, Offset(x, y), style = Stroke(width = 1.5f * s))
                drawCircle(accentColor, 2.2f * s, Offset(x, y))
            }
            PaneCursorShape.Busy -> {
                drawCircle(outline, 8f * s, Offset(x, y))
                drawCircle(accentColor, 6.5f * s, Offset(x, y))
            }
        }
    }
}

@Composable
fun MouseTutorialDialog(
    showOnStartup: Boolean,
    onShowOnStartupChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PaneTheme.colors
    PaneDialog(
        title = "PaneOS Mouse Controls",
        onDismissRequest = onDismiss,
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaneToggle(
                    checked = showOnStartup,
                    onCheckedChange = onShowOnStartupChange,
                    label = "Show on startup"
                )
                PaneTextButton(
                    text = "Got it!",
                    onClick = onDismiss,
                    variant = PaneButtonVariant.Accent
                )
            }
        }
    ) {
        val rows = listOf(
            "Move cursor" to "Swipe anywhere like a touchpad",
            "Left-click" to "Tap the screen or press Volume Up",
            "Right-click" to "Press Volume Down",
            "Double-click" to "Two quick taps or Volume Up presses",
            "Drag" to "Hold Volume Up + swipe, or double-tap, hold & swipe",
            "Scroll" to "Swipe with two fingers"
        )
        Column(verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            Text(
                text = "Taps click where the cursor is, not where your finger lands. You can switch to Direct Touch anytime in Settings.",
                style = PaneTheme.typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = PaneTokens.Spacing.xs)
            )
            rows.forEach { (action, control) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(action, style = PaneTheme.typography.bodySemibold, color = colors.textPrimary)
                    Text(control, style = PaneTheme.typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}
