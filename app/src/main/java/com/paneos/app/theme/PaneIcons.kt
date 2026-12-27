package com.paneos.app.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PaneIcon {
    Start,
    Search,
    TaskView,
    Widgets,
    ThisPc,
    RecycleBin,
    Folder,
    TextFile,
    Settings,
    Explorer,
    Notepad,
    Terminal,
    Calculator,
    Paint,
    Photos,
    Clock,
    Browser,
    MediaPlayer,
    Camera,
    Snipping,
    Store,
    Games,
    Mail,
    Calendar,
    Contacts,
    Todo,
    Weather,
    Maps,
    Security,
    TaskManager,
    StickyNotes,
    Docs,
    Sheets,
    Slides,
    SoundRecorder,
    VideoEditor,
    ChatHelper,
    Wifi,
    Battery,
    Volume,
    Bell,
    Power,
    Lock,
    User,
    ChevronUp,
    ChevronDown,
    Minimise,
    Maximise,
    Restore,
    Close,
    Shortcut
}

/**
 * Original 24-unit grid vector icon family with consistent stroke and corner style.
 */
@Composable
fun PaneIconView(
    icon: PaneIcon,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = PaneTheme.colors.textPrimary,
    accent: Color = PaneTheme.colors.accent
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (icon) {
            PaneIcon.Start -> {
                val r = CornerRadius(2.5f * u, 2.5f * u)
                drawRoundRect(accent, Offset(3f * u, 3f * u), Size(11f * u, 11f * u), r)
                drawRoundRect(Color(0xFF5CC0FF), Offset(10f * u, 10f * u), Size(11f * u, 11f * u), r)
            }
            PaneIcon.Search -> {
                drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = stroke)
                drawLine(tint, Offset(15.5f * u, 15.5f * u), Offset(20.5f * u, 20.5f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
            }
            PaneIcon.TaskView -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(tint, Offset(3f * u, 5f * u), Size(11f * u, 12f * u), r, style = stroke)
                drawRoundRect(accent, Offset(10f * u, 8f * u), Size(11f * u, 11f * u), r, style = stroke)
            }
            PaneIcon.Widgets -> {
                val r = CornerRadius(2.2f * u, 2.2f * u)
                drawRoundRect(accent, Offset(3f * u, 3f * u), Size(8f * u, 11f * u), r)
                drawRoundRect(tint.copy(alpha = 0.75f), Offset(13f * u, 3f * u), Size(8f * u, 8f * u), r)
                drawRoundRect(tint.copy(alpha = 0.55f), Offset(3f * u, 16f * u), Size(8f * u, 5f * u), r)
                drawRoundRect(accent.copy(alpha = 0.7f), Offset(13f * u, 13f * u), Size(8f * u, 8f * u), r)
            }
            PaneIcon.ThisPc -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(accent.copy(alpha = 0.2f), Offset(3f * u, 4f * u), Size(18f * u, 12f * u), r)
                drawRoundRect(tint, Offset(3f * u, 4f * u), Size(18f * u, 12f * u), r, style = stroke)
                drawLine(tint, Offset(9f * u, 19f * u), Offset(15f * u, 19f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 16f * u), Offset(12f * u, 19f * u), strokeWidth = 1.8f * u)
            }
            PaneIcon.RecycleBin -> {
                drawLine(tint, Offset(5f * u, 6f * u), Offset(19f * u, 6f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(9f * u, 4f * u), Offset(15f * u, 4f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                val p = Path().apply {
                    moveTo(6.5f * u, 6f * u)
                    lineTo(7.8f * u, 20f * u)
                    lineTo(16.2f * u, 20f * u)
                    lineTo(17.5f * u, 6f * u)
                }
                drawPath(p, tint, style = stroke)
                drawLine(accent, Offset(10f * u, 10f * u), Offset(10.3f * u, 16.5f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
                drawLine(accent, Offset(14f * u, 10f * u), Offset(13.7f * u, 16.5f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Folder, PaneIcon.Explorer -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(Color(0xFFE6A82E), Offset(3f * u, 6f * u), Size(18f * u, 13f * u), r)
                drawRoundRect(Color(0xFFF6C65B), Offset(3f * u, 9f * u), Size(18f * u, 10f * u), r)
                drawRoundRect(Color(0xFFE6A82E), Offset(3f * u, 4.5f * u), Size(8f * u, 3.5f * u), CornerRadius(1.5f * u, 1.5f * u))
            }
            PaneIcon.TextFile, PaneIcon.Notepad -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(tint.copy(alpha = 0.12f), Offset(5f * u, 3f * u), Size(14f * u, 18f * u), r)
                drawRoundRect(tint, Offset(5f * u, 3f * u), Size(14f * u, 18f * u), r, style = stroke)
                drawLine(accent, Offset(8f * u, 8.5f * u), Offset(16f * u, 8.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 12.5f * u), Offset(16f * u, 12.5f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 16.5f * u), Offset(13f * u, 16.5f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Settings -> {
                drawCircle(tint, radius = 7.5f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = 2.6f * u))
                drawCircle(accent, radius = 3f * u, center = Offset(12f * u, 12f * u))
            }
            PaneIcon.Terminal -> {
                val r = CornerRadius(2.5f * u, 2.5f * u)
                drawRoundRect(Color(0xFF1A1F29), Offset(3f * u, 4f * u), Size(18f * u, 16f * u), r)
                drawRoundRect(tint, Offset(3f * u, 4f * u), Size(18f * u, 16f * u), r, style = stroke)
                val p = Path().apply {
                    moveTo(7f * u, 9f * u)
                    lineTo(10.5f * u, 12f * u)
                    lineTo(7f * u, 15f * u)
                }
                drawPath(p, Color(0xFF60CDFF), style = stroke)
                drawLine(Color(0xFF60CDFF), Offset(12f * u, 15f * u), Offset(17f * u, 15f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Calculator -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(accent.copy(alpha = 0.2f), Offset(5f * u, 3f * u), Size(14f * u, 18f * u), r)
                drawRoundRect(tint, Offset(5f * u, 3f * u), Size(14f * u, 18f * u), r, style = stroke)
                drawRect(accent, Offset(7.5f * u, 5.5f * u), Size(9f * u, 3.5f * u))
                for (row in 0..2) {
                    for (col in 0..2) {
                        drawCircle(tint, 1f * u, Offset((8.5f + col * 3.5f) * u, (12f + row * 3f) * u))
                    }
                }
            }
            PaneIcon.Paint -> {
                drawCircle(Color(0xFFF59E0B), 3f * u, Offset(9f * u, 9f * u))
                drawCircle(Color(0xFF10B981), 3f * u, Offset(15f * u, 9f * u))
                drawCircle(Color(0xFF3B82F6), 3f * u, Offset(12f * u, 15f * u))
                drawCircle(tint, 8.5f * u, Offset(12f * u, 12f * u), style = stroke)
            }
            PaneIcon.Photos -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(Color(0xFF0EA5E9), Offset(3f * u, 4f * u), Size(18f * u, 16f * u), r)
                drawCircle(Color(0xFFFDE047), 2.2f * u, Offset(8f * u, 8.5f * u))
                val m = Path().apply {
                    moveTo(4f * u, 19f * u)
                    lineTo(10f * u, 12f * u)
                    lineTo(14f * u, 16f * u)
                    lineTo(17f * u, 13f * u)
                    lineTo(20f * u, 19f * u)
                    close()
                }
                drawPath(m, Color(0xFF0F766E))
            }
            PaneIcon.Clock -> {
                drawCircle(tint, 8.5f * u, Offset(12f * u, 12f * u), style = stroke)
                drawLine(accent, Offset(12f * u, 12f * u), Offset(12f * u, 7f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 12f * u), Offset(16f * u, 14f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Browser -> {
                drawCircle(accent.copy(alpha = 0.25f), 8.5f * u, Offset(12f * u, 12f * u))
                drawCircle(accent, 8.5f * u, Offset(12f * u, 12f * u), style = stroke)
                drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), strokeWidth = 1.4f * u)
                drawOval(tint, Offset(8f * u, 3.5f * u), Size(8f * u, 17f * u), style = stroke)
            }
            PaneIcon.Games -> {
                val r = CornerRadius(4f * u, 4f * u)
                drawRoundRect(accent.copy(alpha = 0.25f), Offset(3f * u, 7f * u), Size(18f * u, 10f * u), r)
                drawRoundRect(tint, Offset(3f * u, 7f * u), Size(18f * u, 10f * u), r, style = stroke)
                drawLine(tint, Offset(6.5f * u, 12f * u), Offset(9.5f * u, 12f * u), strokeWidth = 1.6f * u)
                drawLine(tint, Offset(8f * u, 10.5f * u), Offset(8f * u, 13.5f * u), strokeWidth = 1.6f * u)
                drawCircle(accent, 1.2f * u, Offset(15.5f * u, 10.5f * u))
                drawCircle(accent, 1.2f * u, Offset(17.5f * u, 12.5f * u))
            }
            PaneIcon.Wifi -> {
                drawCircle(tint, 1.4f * u, Offset(12f * u, 18.5f * u))
                drawArc(tint, 225f, 90f, false, Offset(8f * u, 13.5f * u), Size(8f * u, 8f * u), style = stroke)
                drawArc(tint, 225f, 90f, false, Offset(4.5f * u, 9.5f * u), Size(15f * u, 15f * u), style = stroke)
            }
            PaneIcon.Battery -> {
                val r = CornerRadius(1.5f * u, 1.5f * u)
                drawRoundRect(tint, Offset(3f * u, 7f * u), Size(16f * u, 10f * u), r, style = stroke)
                drawRect(tint, Offset(19.5f * u, 10f * u), Size(2f * u, 4f * u))
                drawRect(accent, Offset(5f * u, 9f * u), Size(10f * u, 6f * u))
            }
            PaneIcon.Volume -> {
                val p = Path().apply {
                    moveTo(4f * u, 10f * u)
                    lineTo(8f * u, 10f * u)
                    lineTo(13f * u, 6f * u)
                    lineTo(13f * u, 18f * u)
                    lineTo(8f * u, 14f * u)
                    lineTo(4f * u, 14f * u)
                    close()
                }
                drawPath(p, tint)
                drawArc(tint, -45f, 90f, false, Offset(14f * u, 8f * u), Size(5f * u, 8f * u), style = stroke)
            }
            PaneIcon.Bell -> {
                val p = Path().apply {
                    moveTo(12f * u, 4f * u)
                    cubicTo(8f * u, 4f * u, 7f * u, 8f * u, 7f * u, 14f * u)
                    lineTo(5f * u, 17f * u)
                    lineTo(19f * u, 17f * u)
                    lineTo(17f * u, 14f * u)
                    cubicTo(17f * u, 8f * u, 16f * u, 4f * u, 12f * u, 4f * u)
                }
                drawPath(p, tint, style = stroke)
                drawCircle(tint, 1.6f * u, Offset(12f * u, 19.5f * u))
            }
            PaneIcon.Power -> {
                drawArc(tint, -55f, 290f, false, Offset(5f * u, 5f * u), Size(14f * u, 14f * u), style = stroke)
                drawLine(tint, Offset(12f * u, 3.5f * u), Offset(12f * u, 11f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Lock -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(tint, Offset(5f * u, 10f * u), Size(14f * u, 10f * u), r, style = stroke)
                drawArc(tint, 180f, 180f, false, Offset(8f * u, 4.5f * u), Size(8f * u, 10f * u), style = stroke)
            }
            PaneIcon.User -> {
                drawCircle(accent, 4f * u, Offset(12f * u, 8f * u))
                drawArc(tint, 180f, 180f, false, Offset(5f * u, 13.5f * u), Size(14f * u, 12f * u), style = stroke)
            }
            PaneIcon.ChevronUp -> {
                val p = Path().apply {
                    moveTo(6f * u, 15f * u)
                    lineTo(12f * u, 9f * u)
                    lineTo(18f * u, 15f * u)
                }
                drawPath(p, tint, style = stroke)
            }
            PaneIcon.ChevronDown -> {
                val p = Path().apply {
                    moveTo(6f * u, 9f * u)
                    lineTo(12f * u, 15f * u)
                    lineTo(18f * u, 9f * u)
                }
                drawPath(p, tint, style = stroke)
            }
            PaneIcon.Minimise -> {
                drawLine(tint, Offset(7f * u, 12f * u), Offset(17f * u, 12f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Maximise -> {
                drawRect(tint, Offset(7f * u, 7f * u), Size(10f * u, 10f * u), style = Stroke(width = 1.5f * u))
            }
            PaneIcon.Restore -> {
                drawRect(tint, Offset(9f * u, 6f * u), Size(9f * u, 9f * u), style = Stroke(width = 1.4f * u))
                drawRect(tint, Offset(6f * u, 9f * u), Size(9f * u, 9f * u), style = Stroke(width = 1.4f * u))
            }
            PaneIcon.Close -> {
                drawLine(tint, Offset(7f * u, 7f * u), Offset(17f * u, 17f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(17f * u, 7f * u), Offset(7f * u, 17f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Shortcut -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(accent.copy(alpha = 0.2f), Offset(4f * u, 4f * u), Size(16f * u, 16f * u), r)
                drawRoundRect(tint, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), r, style = stroke)
                drawLine(accent, Offset(8f * u, 16f * u), Offset(16f * u, 8f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
            PaneIcon.MediaPlayer -> {
                val r = CornerRadius(3f * u, 3f * u)
                drawRoundRect(accent.copy(alpha = 0.22f), Offset(3f * u, 4f * u), Size(18f * u, 16f * u), r)
                drawRoundRect(accent, Offset(3f * u, 4f * u), Size(18f * u, 16f * u), r, style = stroke)
                val tri = Path().apply {
                    moveTo(10f * u, 8.5f * u)
                    lineTo(16f * u, 12f * u)
                    lineTo(10f * u, 15.5f * u)
                    close()
                }
                drawPath(tri, tint)
            }
            PaneIcon.Camera -> {
                val r = CornerRadius(2.5f * u, 2.5f * u)
                drawRoundRect(tint.copy(alpha = 0.14f), Offset(3f * u, 7f * u), Size(18f * u, 13f * u), r)
                drawRoundRect(tint, Offset(3f * u, 7f * u), Size(18f * u, 13f * u), r, style = stroke)
                val hump = Path().apply {
                    moveTo(8f * u, 7f * u)
                    lineTo(9.5f * u, 4.5f * u)
                    lineTo(14.5f * u, 4.5f * u)
                    lineTo(16f * u, 7f * u)
                }
                drawPath(hump, tint, style = stroke)
                drawCircle(accent, 3.6f * u, Offset(12f * u, 13.5f * u), style = stroke)
                drawCircle(accent.copy(alpha = 0.5f), 1.4f * u, Offset(12f * u, 13.5f * u))
            }
            PaneIcon.Snipping -> {
                drawCircle(accent, 2.6f * u, Offset(7f * u, 7f * u), style = stroke)
                drawCircle(accent, 2.6f * u, Offset(7f * u, 17f * u), style = stroke)
                drawLine(tint, Offset(9.2f * u, 8.5f * u), Offset(19f * u, 16.5f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(9.2f * u, 15.5f * u), Offset(19f * u, 7.5f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Docs -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(Color(0xFF0067C0).copy(alpha = 0.22f), Offset(4f * u, 3f * u), Size(16f * u, 18f * u), r)
                drawRoundRect(Color(0xFF0067C0), Offset(4f * u, 3f * u), Size(16f * u, 18f * u), r, style = stroke)
                drawLine(tint, Offset(8f * u, 8f * u), Offset(16f * u, 8f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 12f * u), Offset(16f * u, 12f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 16f * u), Offset(13.5f * u, 16f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
            }
            PaneIcon.Sheets -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(Color(0xFF107C10).copy(alpha = 0.22f), Offset(4f * u, 3f * u), Size(16f * u, 18f * u), r)
                drawRoundRect(Color(0xFF107C10), Offset(4f * u, 3f * u), Size(16f * u, 18f * u), r, style = stroke)
                drawLine(tint, Offset(4.5f * u, 9f * u), Offset(19.5f * u, 9f * u), strokeWidth = 1.4f * u)
                drawLine(tint, Offset(4.5f * u, 14f * u), Offset(19.5f * u, 14f * u), strokeWidth = 1.4f * u)
                drawLine(tint, Offset(11f * u, 3.5f * u), Offset(11f * u, 20.5f * u), strokeWidth = 1.4f * u)
            }
            PaneIcon.Slides -> {
                val r = CornerRadius(2f * u, 2f * u)
                drawRoundRect(Color(0xFFCA5010).copy(alpha = 0.22f), Offset(3f * u, 5f * u), Size(18f * u, 12.5f * u), r)
                drawRoundRect(Color(0xFFCA5010), Offset(3f * u, 5f * u), Size(18f * u, 12.5f * u), r, style = stroke)
                drawLine(tint, Offset(7f * u, 9.5f * u), Offset(13.5f * u, 9.5f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(7f * u, 13.5f * u), Offset(17f * u, 13.5f * u), strokeWidth = 1.4f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 17.5f * u), Offset(12f * u, 20.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(tint, Offset(8.5f * u, 20.5f * u), Offset(15.5f * u, 20.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            else -> {
                // Distinct geometric app badge for remaining system/everyday apps
                val r = CornerRadius(3f * u, 3f * u)
                drawRoundRect(accent.copy(alpha = 0.22f), Offset(4f * u, 4f * u), Size(16f * u, 16f * u), r)
                drawRoundRect(accent, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), r, style = stroke)
                drawCircle(tint, 3f * u, Offset(12f * u, 12f * u))
            }
        }
    }
}
