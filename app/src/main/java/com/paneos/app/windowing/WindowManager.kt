package com.paneos.app.windowing

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.paneos.app.apps.PaneApp
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperStyle
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class WindowDisplayState {
    Normal,
    Minimised,
    Maximised,
    SnappedLeft,
    SnappedRight,
    SnappedTopLeft,
    SnappedTopRight,
    SnappedBottomLeft,
    SnappedBottomRight,
    SnappedLeftThird,
    SnappedCenterThird,
    SnappedRightThird
}

enum class ResizeEdge {
    Left, Right, Top, Bottom,
    TopLeft, TopRight, BottomLeft, BottomRight
}

@Immutable
data class VirtualDesktop(
    val id: String,
    val name: String,
    val wallpaperOverride: PaneWallpaperStyle? = null
)

@Stable
class PaneWindow(
    val id: String,
    val appId: String,
    title: String,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    state: WindowDisplayState = WindowDisplayState.Normal,
    zOrder: Int = 0,
    virtualDesktopId: String = "desktop-1"
) {
    var title by mutableStateOf(title)
    var x by mutableStateOf(x)
    var y by mutableStateOf(y)
    var width by mutableStateOf(width)
    var height by mutableStateOf(height)
    var normalBounds by mutableStateOf(Rect(x, y, x + width, y + height))
    var state by mutableStateOf(state)
    var zOrder by mutableIntStateOf(zOrder)
    var virtualDesktopId by mutableStateOf(virtualDesktopId)
    var badgeCount by mutableIntStateOf(0)
    var progress by mutableStateOf<Float?>(null)
}

@Stable
class PaneWindowManager(private val context: Context) {
    val windows = mutableStateListOf<PaneWindow>()
    val desktops = mutableStateListOf(
        VirtualDesktop("desktop-1", "Desktop 1"),
        VirtualDesktop("desktop-2", "Desktop 2")
    )
    var activeDesktopId by mutableStateOf("desktop-1")
    var focusedWindowId by mutableStateOf<String?>(null)
    var snapPreviewRect by mutableStateOf<Rect?>(null)
    var snapPreviewTarget by mutableStateOf<WindowDisplayState?>(null)

    private var nextZOrder = 1
    private val prefs = context.getSharedPreferences("paneos_windows", Context.MODE_PRIVATE)

    fun visibleWindowsOnActiveDesktop(): List<PaneWindow> =
        windows
            .filter { it.virtualDesktopId == activeDesktopId && it.state != WindowDisplayState.Minimised }
            .sortedBy { it.zOrder }

    fun openApp(
        app: PaneApp,
        workArea: Rect,
        allowMultiple: Boolean = true,
        customTitle: String? = null
    ): PaneWindow {
        if (!allowMultiple) {
            val existing = windows.firstOrNull { it.appId == app.id && it.virtualDesktopId == activeDesktopId }
            if (existing != null) {
                if (existing.state == WindowDisplayState.Minimised) {
                    existing.state = WindowDisplayState.Normal
                }
                focusWindow(existing.id)
                return existing
            }
        }

        val w = app.defaultSize.width.value.coerceAtMost(workArea.width - 24f)
        val h = app.defaultSize.height.value.coerceAtMost(workArea.height - 24f)
        val cascade = (windows.count { it.virtualDesktopId == activeDesktopId } % 6) * 24f
        val startX = (workArea.left + (workArea.width - w) / 2f + cascade).coerceIn(workArea.left, (workArea.right - w).coerceAtLeast(workArea.left))
        val startY = (workArea.top + (workArea.height - h) / 2f + cascade).coerceIn(workArea.top, (workArea.bottom - h).coerceAtLeast(workArea.top))

        val win = PaneWindow(
            id = UUID.randomUUID().toString(),
            appId = app.id,
            title = customTitle ?: app.title,
            x = startX,
            y = startY,
            width = w,
            height = h,
            zOrder = nextZOrder++,
            virtualDesktopId = activeDesktopId
        )
        windows.add(win)
        focusedWindowId = win.id
        saveState()
        return win
    }

    fun focusWindow(id: String) {
        val win = windows.firstOrNull { it.id == id } ?: return
        if (win.state == WindowDisplayState.Minimised) {
            win.state = WindowDisplayState.Normal
        }
        win.zOrder = nextZOrder++
        focusedWindowId = id
        saveState()
    }

    fun minimiseWindow(id: String) {
        val win = windows.firstOrNull { it.id == id } ?: return
        win.state = WindowDisplayState.Minimised
        if (focusedWindowId == id) {
            focusedWindowId = visibleWindowsOnActiveDesktop().lastOrNull()?.id
        }
        saveState()
    }

    fun minimiseAll() {
        windows.filter { it.virtualDesktopId == activeDesktopId }.forEach {
            it.state = WindowDisplayState.Minimised
        }
        focusedWindowId = null
        saveState()
    }

    fun closeWindow(id: String) {
        windows.removeAll { it.id == id }
        if (focusedWindowId == id) {
            focusedWindowId = visibleWindowsOnActiveDesktop().lastOrNull()?.id
        }
        saveState()
    }

    fun toggleMaximise(id: String, workArea: Rect) {
        val win = windows.firstOrNull { it.id == id } ?: return
        if (win.state == WindowDisplayState.Maximised) {
            restoreNormalBounds(win)
        } else {
            if (win.state == WindowDisplayState.Normal) {
                win.normalBounds = Rect(win.x, win.y, win.x + win.width, win.y + win.height)
            }
            win.x = workArea.left
            win.y = workArea.top
            win.width = workArea.width
            win.height = workArea.height
            win.state = WindowDisplayState.Maximised
        }
        focusWindow(id)
    }

    fun snapWindow(id: String, target: WindowDisplayState, workArea: Rect) {
        val win = windows.firstOrNull { it.id == id } ?: return
        if (win.state == WindowDisplayState.Normal) {
            win.normalBounds = Rect(win.x, win.y, win.x + win.width, win.y + win.height)
        }
        val r = rectForSnapTarget(target, workArea)
        win.x = r.left
        win.y = r.top
        win.width = r.width
        win.height = r.height
        win.state = target
        snapPreviewRect = null
        snapPreviewTarget = null
        focusWindow(id)
    }

    private fun restoreNormalBounds(win: PaneWindow) {
        val nb = win.normalBounds
        win.x = nb.left
        win.y = nb.top
        win.width = nb.width.coerceAtLeast(240f)
        win.height = nb.height.coerceAtLeast(180f)
        win.state = WindowDisplayState.Normal
    }

    fun moveWindow(id: String, dx: Float, dy: Float, workArea: Rect) {
        val win = windows.firstOrNull { it.id == id } ?: return
        if (win.state != WindowDisplayState.Normal) {
            restoreNormalBounds(win)
        }
        val minVisibleTitle = 64f
        win.x = (win.x + dx).coerceIn(
            workArea.left - win.width + minVisibleTitle,
            workArea.right - minVisibleTitle
        )
        win.y = (win.y + dy).coerceIn(
            workArea.top,
            workArea.bottom - PaneTokens.Sizes.titleBarHeight.value
        )
        win.normalBounds = Rect(win.x, win.y, win.x + win.width, win.y + win.height)
    }

    fun updateSnapPreview(cursorPos: androidx.compose.ui.geometry.Offset, workArea: Rect) {
        val edge = 18f
        val target = when {
            cursorPos.y <= workArea.top + edge && cursorPos.x <= workArea.left + edge * 2 -> WindowDisplayState.SnappedTopLeft
            cursorPos.y <= workArea.top + edge && cursorPos.x >= workArea.right - edge * 2 -> WindowDisplayState.SnappedTopRight
            cursorPos.y >= workArea.bottom - edge && cursorPos.x <= workArea.left + edge * 2 -> WindowDisplayState.SnappedBottomLeft
            cursorPos.y >= workArea.bottom - edge && cursorPos.x >= workArea.right - edge * 2 -> WindowDisplayState.SnappedBottomRight
            cursorPos.y <= workArea.top + edge -> WindowDisplayState.Maximised
            cursorPos.x <= workArea.left + edge -> WindowDisplayState.SnappedLeft
            cursorPos.x >= workArea.right - edge -> WindowDisplayState.SnappedRight
            else -> null
        }
        snapPreviewTarget = target
        snapPreviewRect = target?.let { rectForSnapTarget(it, workArea) }
    }

    fun resizeWindow(
        id: String,
        edge: ResizeEdge,
        dx: Float,
        dy: Float,
        minWidth: Float,
        minHeight: Float,
        workArea: Rect
    ) {
        val win = windows.firstOrNull { it.id == id } ?: return
        if (win.state != WindowDisplayState.Normal) {
            win.state = WindowDisplayState.Normal
        }
        var left = win.x
        var top = win.y
        var right = win.x + win.width
        var bottom = win.y + win.height

        if (edge == ResizeEdge.Left || edge == ResizeEdge.TopLeft || edge == ResizeEdge.BottomLeft) {
            left = (left + dx).coerceAtMost(right - minWidth)
        }
        if (edge == ResizeEdge.Right || edge == ResizeEdge.TopRight || edge == ResizeEdge.BottomRight) {
            right = (right + dx).coerceAtLeast(left + minWidth)
        }
        if (edge == ResizeEdge.Top || edge == ResizeEdge.TopLeft || edge == ResizeEdge.TopRight) {
            top = (top + dy).coerceIn(workArea.top, bottom - minHeight)
        }
        if (edge == ResizeEdge.Bottom || edge == ResizeEdge.BottomLeft || edge == ResizeEdge.BottomRight) {
            bottom = (bottom + dy).coerceAtLeast(top + minHeight)
        }

        win.x = left
        win.y = top
        win.width = right - left
        win.height = bottom - top
        win.normalBounds = Rect(win.x, win.y, win.x + win.width, win.y + win.height)
    }

    fun cycleFocusAltTab() {
        val list = windows.filter { it.virtualDesktopId == activeDesktopId }.sortedByDescending { it.zOrder }
        if (list.size <= 1) return
        val next = list[1]
        focusWindow(next.id)
    }

    fun addDesktop() {
        val idx = desktops.size + 1
        desktops.add(VirtualDesktop(UUID.randomUUID().toString(), "Desktop $idx"))
    }

    fun removeDesktop(id: String) {
        if (desktops.size <= 1) return
        val fallback = desktops.first { it.id != id }.id
        windows.filter { it.virtualDesktopId == id }.forEach { it.virtualDesktopId = fallback }
        desktops.removeAll { it.id == id }
        if (activeDesktopId == id) activeDesktopId = fallback
        saveState()
    }

    fun rectForSnapTarget(target: WindowDisplayState, workArea: Rect): Rect {
        val hw = workArea.width / 2f
        val hh = workArea.height / 2f
        val tw = workArea.width / 3f
        return when (target) {
            WindowDisplayState.Maximised -> workArea
            WindowDisplayState.SnappedLeft -> Rect(workArea.left, workArea.top, workArea.left + hw, workArea.bottom)
            WindowDisplayState.SnappedRight -> Rect(workArea.left + hw, workArea.top, workArea.right, workArea.bottom)
            WindowDisplayState.SnappedTopLeft -> Rect(workArea.left, workArea.top, workArea.left + hw, workArea.top + hh)
            WindowDisplayState.SnappedTopRight -> Rect(workArea.left + hw, workArea.top, workArea.right, workArea.top + hh)
            WindowDisplayState.SnappedBottomLeft -> Rect(workArea.left, workArea.top + hh, workArea.left + hw, workArea.bottom)
            WindowDisplayState.SnappedBottomRight -> Rect(workArea.left + hw, workArea.top + hh, workArea.right, workArea.bottom)
            WindowDisplayState.SnappedLeftThird -> Rect(workArea.left, workArea.top, workArea.left + tw, workArea.bottom)
            WindowDisplayState.SnappedCenterThird -> Rect(workArea.left + tw, workArea.top, workArea.left + tw * 2f, workArea.bottom)
            WindowDisplayState.SnappedRightThird -> Rect(workArea.left + tw * 2f, workArea.top, workArea.right, workArea.bottom)
            else -> workArea
        }
    }

    fun saveState() {
        val arr = JSONArray()
        windows.forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("appId", w.appId)
                put("title", w.title)
                put("x", w.x.toDouble())
                put("y", w.y.toDouble())
                put("width", w.width.toDouble())
                put("height", w.height.toDouble())
                put("state", w.state.name)
                put("zOrder", w.zOrder)
                put("desktopId", w.virtualDesktopId)
            })
        }
        prefs.edit().putString("saved_windows", arr.toString()).apply()
    }

    fun restoreState(knownAppIds: Set<String>) {
        val raw = prefs.getString("saved_windows", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            windows.clear()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val appId = obj.getString("appId")
                if (appId !in knownAppIds) continue
                val state = WindowDisplayState.entries.firstOrNull { it.name == obj.optString("state") }
                    ?: WindowDisplayState.Normal
                val win = PaneWindow(
                    id = obj.getString("id"),
                    appId = appId,
                    title = obj.getString("title"),
                    x = obj.getDouble("x").toFloat(),
                    y = obj.getDouble("y").toFloat(),
                    width = obj.getDouble("width").toFloat(),
                    height = obj.getDouble("height").toFloat(),
                    state = state,
                    zOrder = obj.optInt("zOrder", i + 1),
                    virtualDesktopId = obj.optString("desktopId", "desktop-1")
                )
                windows.add(win)
                if (win.zOrder >= nextZOrder) nextZOrder = win.zOrder + 1
            }
            focusedWindowId = visibleWindowsOnActiveDesktop().lastOrNull()?.id
        }
    }
}
