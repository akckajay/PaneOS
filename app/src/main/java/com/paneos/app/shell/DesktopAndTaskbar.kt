package com.paneos.app.shell

import android.content.Context
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.paneos.app.apps.PaneApp
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneMenuRow
import com.paneos.app.windowing.PaneWindowManager
import com.paneos.app.windowing.WindowDisplayState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

enum class TaskbarPosition { Bottom, Top, Left, Right }
enum class TaskbarAlignment { Center, Left }
enum class DesktopIconSize(val iconDp: Float, val cellW: Float, val cellH: Float) {
    Small(36f, 76f, 80f),
    Medium(48f, 88f, 92f),
    Large(60f, 100f, 104f)
}

@Immutable
data class DesktopItem(
    val id: String,
    val label: String,
    val icon: PaneIcon,
    val appId: String,
    val gridCol: Int,
    val gridRow: Int,
    val nodePath: String? = null,
    val customIcon: (@Composable () -> Unit)? = null
)

@Composable
fun DesktopIconGrid(
    items: List<DesktopItem>,
    selectedIds: Set<String>,
    iconSize: DesktopIconSize,
    workArea: Rect,
    onSelect: (Set<String>) -> Unit,
    onOpen: (DesktopItem) -> Unit,
    onMoveItem: (String, Int, Int) -> Unit,
    onDesktopRightClick: (Offset) -> Unit,
    onItemAction: (DesktopItem, String) -> Unit
) {
    val colors = PaneTheme.colors
    val density = LocalDensity.current
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(items) {
                detectTapGestures(
                    onTap = { onSelect(emptySet()) },
                    onLongPress = { pos ->
                        onDesktopRightClick(Offset(pos.x / density.density, pos.y / density.density))
                    }
                )
            }
            .pointerInput(items) {
                detectDragGestures(
                    onDragStart = { start ->
                        marqueeStart = Offset(start.x / density.density, start.y / density.density)
                        marqueeEnd = marqueeStart
                    },
                    onDragEnd = {
                        marqueeStart = null
                        marqueeEnd = null
                    },
                    onDragCancel = {
                        marqueeStart = null
                        marqueeEnd = null
                    }
                ) { change, _ ->
                    change.consume()
                    val end = Offset(change.position.x / density.density, change.position.y / density.density)
                    marqueeEnd = end
                    val s = marqueeStart ?: return@detectDragGestures
                    val box = Rect(min(s.x, end.x), min(s.y, end.y), maxOf(s.x, end.x), maxOf(s.y, end.y))
                    val hit = items.filter { item ->
                        val ix = 16f + item.gridCol * iconSize.cellW
                        val iy = 16f + item.gridRow * iconSize.cellH
                        box.overlaps(Rect(ix, iy, ix + iconSize.cellW, iy + iconSize.cellH))
                    }.map { it.id }.toSet()
                    onSelect(hit)
                }
            }
    ) {
        items.forEach { item ->
            var showItemMenu by remember { mutableStateOf(false) }
            val isSelected = item.id in selectedIds
            val xPos = 16f + item.gridCol * iconSize.cellW
            val yPos = 16f + item.gridRow * iconSize.cellH

            Box(
                modifier = Modifier
                    .offset { IntOffset((xPos * density.density).roundToInt(), (yPos * density.density).roundToInt()) }
                    .size(iconSize.cellW.dp, iconSize.cellH.dp)
                    .clip(PaneTokens.Shapes.listHighlight)
                    .background(if (isSelected) colors.accent.copy(alpha = 0.28f) else Color.Transparent)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) colors.accent else Color.Transparent,
                        shape = PaneTokens.Shapes.listHighlight
                    )
                    .pointerInput(item.id) {
                        detectTapGestures(
                            onTap = { onSelect(setOf(item.id)) },
                            onDoubleTap = { onOpen(item) },
                            onLongPress = { showItemMenu = true }
                        )
                    }
                    .pointerInput(item.id, iconSize) {
                        var totalDx = 0f
                        var totalDy = 0f
                        detectDragGestures(
                            onDragEnd = {
                                val newCol = ((xPos + totalDx) / iconSize.cellW).roundToInt().coerceAtLeast(0)
                                val maxRow = ((workArea.height - iconSize.cellH) / iconSize.cellH).toInt().coerceAtLeast(0)
                                val newRow = ((yPos + totalDy) / iconSize.cellH).roundToInt().coerceIn(0, maxRow)
                                onMoveItem(item.id, newCol, newRow)
                            }
                        ) { change, drag ->
                            change.consume()
                            totalDx += drag.x / density.density
                            totalDy += drag.y / density.density
                        }
                    }
                    .padding(PaneTokens.Spacing.xs),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
                ) {
                    if (item.customIcon != null) {
                        Box(modifier = Modifier.size(iconSize.iconDp.dp), contentAlignment = Alignment.Center) {
                            item.customIcon.invoke()
                        }
                    } else {
                        PaneIconView(icon = item.icon, size = iconSize.iconDp.dp, tint = Color.White)
                    }
                    Text(
                        text = item.label,
                        style = PaneTheme.typography.caption,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownMenu(
                    expanded = showItemMenu,
                    onDismissRequest = { showItemMenu = false },
                    modifier = Modifier
                        .background(colors.flyoutBackground)
                        .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
                ) {
                    val actions = buildList {
                        add("Open")
                        add("Pin to Start")
                        add("Pin to taskbar")
                        if (item.nodePath != null || item.id.startsWith("pin:")) add("Delete") else add("Properties")
                    }
                    actions.forEach { act ->
                        PaneMenuRow(label = act, onClick = {
                            showItemMenu = false
                            onItemAction(item, act)
                        })
                    }
                }
            }
        }

        // Marquee selection box
        val ms = marqueeStart
        val me = marqueeEnd
        if (ms != null && me != null && (abs(ms.x - me.x) > 4f || abs(ms.y - me.y) > 4f)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val left = min(ms.x, me.x) * density.density
                val top = min(ms.y, me.y) * density.density
                val w = abs(ms.x - me.x) * density.density
                val h = abs(ms.y - me.y) * density.density
                drawRect(colors.accent.copy(alpha = 0.22f), Offset(left, top), Size(w, h))
                drawRect(colors.accent, Offset(left, top), Size(w, h), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
            }
        }
    }
}

@Composable
fun PaneTaskbar(
    position: TaskbarPosition,
    alignment: TaskbarAlignment,
    compact: Boolean,
    pinnedAppIds: List<String>,
    allApps: Map<String, PaneApp>,
    windowManager: PaneWindowManager,
    notificationCount: Int,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onWidgetsClick: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenApp: (PaneApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaneTheme.colors
    val context = LocalContext.current
    val isHorizontal = position == TaskbarPosition.Bottom || position == TaskbarPosition.Top
    val thickness = if (compact && isHorizontal) 38.dp else PaneTokens.Sizes.taskbarHeight
    val iconSize = if (compact && isHorizontal) 20.dp else PaneTokens.Sizes.taskbarIconSize
    val targetSize = if (compact && isHorizontal) 32.dp else PaneTokens.Sizes.taskbarTargetSize

    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableStateOf(100) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            batteryPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
            delay(10_000)
        }
    }

    val taskbarAppIds = remember(pinnedAppIds, windowManager.windows.toList()) {
        (pinnedAppIds + windowManager.windows.map { it.appId }).distinct()
    }

    val containerMod = modifier
        .then(if (isHorizontal) Modifier.fillMaxWidth().height(thickness) else Modifier.fillMaxHeight().width(thickness))
        .background(colors.windowBackground.copy(alpha = 0.88f))
        .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle)

    if (isHorizontal) {
        Row(
            modifier = containerMod.padding(horizontal = PaneTokens.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left / Widgets
            Row(verticalAlignment = Alignment.CenterVertically) {
                TaskbarIconButton(targetSize, onClick = onWidgetsClick) {
                    PaneIconView(PaneIcon.Widgets, size = iconSize)
                }
                if (alignment == TaskbarAlignment.Left) {
                    TaskbarCenterCluster(
                        targetSize = targetSize,
                        iconSize = iconSize,
                        showSearchBox = !compact,
                        taskbarAppIds = taskbarAppIds,
                        pinnedAppIds = pinnedAppIds,
                        allApps = allApps,
                        windowManager = windowManager,
                        onStartClick = onStartClick,
                        onSearchClick = onSearchClick,
                        onTaskViewClick = onTaskViewClick,
                        onOpenApp = onOpenApp,
                        onTogglePin = onTogglePin,
                        isHorizontal = true
                    )
                }
            }

            if (alignment == TaskbarAlignment.Center) {
                TaskbarCenterCluster(
                    targetSize = targetSize,
                    iconSize = iconSize,
                    showSearchBox = !compact,
                    taskbarAppIds = taskbarAppIds,
                    pinnedAppIds = pinnedAppIds,
                    allApps = allApps,
                    windowManager = windowManager,
                    onStartClick = onStartClick,
                    onSearchClick = onSearchClick,
                    onTaskViewClick = onTaskViewClick,
                    onOpenApp = onOpenApp,
                    onTogglePin = onTogglePin,
                    isHorizontal = true
                )
            }

            // System Tray + Show Desktop edge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                Row(
                    modifier = Modifier
                        .clip(PaneTokens.Shapes.button)
                        .clickable(onClick = onQuickSettingsClick)
                        .padding(horizontal = PaneTokens.Spacing.sm, vertical = PaneTokens.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                ) {
                    PaneIconView(PaneIcon.Wifi, size = 16.dp)
                    PaneIconView(PaneIcon.Volume, size = 16.dp)
                    PaneIconView(PaneIcon.Battery, size = 16.dp)
                    Text("$batteryPct%", style = PaneTheme.typography.caption, color = colors.textSecondary)
                }

                Column(
                    modifier = Modifier
                        .clip(PaneTokens.Shapes.button)
                        .clickable(onClick = onNotificationsClick)
                        .padding(horizontal = PaneTokens.Spacing.sm, vertical = 2.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(timeText, style = PaneTheme.typography.caption, color = colors.textPrimary)
                    Text(dateText, style = PaneTheme.typography.caption, color = colors.textSecondary)
                }

                Box(
                    modifier = Modifier
                        .clip(PaneTokens.Shapes.button)
                        .clickable(onClick = onNotificationsClick)
                        .padding(PaneTokens.Spacing.xs)
                ) {
                    PaneIconView(PaneIcon.Bell, size = 16.dp)
                    if (notificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }

                // Far-edge show desktop sliver
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(colors.borderSubtle.copy(alpha = 0.5f))
                        .clickable(onClick = onShowDesktopClick)
                )
            }
        }
    } else {
        // Vertical taskbar (Left or Right) — search box & compact hidden per spec
        Column(
            modifier = containerMod.padding(vertical = PaneTokens.Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                TaskbarIconButton(targetSize, onClick = onWidgetsClick) {
                    PaneIconView(PaneIcon.Widgets, size = iconSize)
                }
                TaskbarCenterCluster(
                    targetSize = targetSize,
                    iconSize = iconSize,
                    showSearchBox = false,
                    taskbarAppIds = taskbarAppIds,
                    pinnedAppIds = pinnedAppIds,
                    allApps = allApps,
                    windowManager = windowManager,
                    onStartClick = onStartClick,
                    onSearchClick = onSearchClick,
                    onTaskViewClick = onTaskViewClick,
                    onOpenApp = onOpenApp,
                    onTogglePin = onTogglePin,
                    isHorizontal = false
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .clip(PaneTokens.Shapes.button)
                        .clickable(onClick = onQuickSettingsClick)
                        .padding(PaneTokens.Spacing.xs)
                ) {
                    PaneIconView(PaneIcon.Wifi, size = 16.dp)
                }
                Text(
                    text = timeText,
                    style = PaneTheme.typography.caption,
                    color = colors.textPrimary,
                    modifier = Modifier.clickable(onClick = onNotificationsClick)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(colors.borderSubtle.copy(alpha = 0.5f))
                        .clickable(onClick = onShowDesktopClick)
                )
            }
        }
    }
}

@Composable
private fun TaskbarCenterCluster(
    targetSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    showSearchBox: Boolean,
    taskbarAppIds: List<String>,
    pinnedAppIds: List<String>,
    allApps: Map<String, PaneApp>,
    windowManager: PaneWindowManager,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onOpenApp: (PaneApp) -> Unit,
    onTogglePin: (String) -> Unit,
    isHorizontal: Boolean
) {
    val colors = PaneTheme.colors
    val content: @Composable () -> Unit = {
        TaskbarIconButton(targetSize, onClick = onStartClick) {
            PaneIconView(PaneIcon.Start, size = iconSize)
        }
        if (showSearchBox) {
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .width(150.dp)
                    .clip(CircleShape)
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .clickable(onClick = onSearchClick)
                    .padding(horizontal = PaneTokens.Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
            ) {
                PaneIconView(PaneIcon.Search, size = 14.dp, tint = colors.textSecondary)
                Text("Search", style = PaneTheme.typography.caption, color = colors.textSecondary)
            }
        } else {
            TaskbarIconButton(targetSize, onClick = onSearchClick) {
                PaneIconView(PaneIcon.Search, size = iconSize)
            }
        }
        TaskbarIconButton(targetSize, onClick = onTaskViewClick) {
            PaneIconView(PaneIcon.TaskView, size = iconSize)
        }

        taskbarAppIds.forEach { appId ->
            val app = allApps[appId] ?: return@forEach
            val appWindows = windowManager.windows.filter { it.appId == appId && it.virtualDesktopId == windowManager.activeDesktopId }
            val isRunning = appWindows.isNotEmpty()
            val isActive = appWindows.any { it.id == windowManager.focusedWindowId && it.state != WindowDisplayState.Minimised }
            var showMenu by remember { mutableStateOf(false) }

            Box {
                TaskbarIconButton(
                    targetSize = targetSize,
                    isActive = isActive,
                    isRunning = isRunning,
                    onClick = {
                        val first = appWindows.firstOrNull()
                        if (first == null) {
                            onOpenApp(app)
                        } else if (first.id == windowManager.focusedWindowId && first.state != WindowDisplayState.Minimised) {
                            windowManager.minimiseWindow(first.id)
                        } else {
                            windowManager.focusWindow(first.id)
                        }
                    },
                    onLongClick = { showMenu = true }
                ) {
                    Box(modifier = Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                        app.icon()
                    }
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier
                        .background(colors.flyoutBackground)
                        .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
                ) {
                    PaneMenuRow(
                        label = if (appId in pinnedAppIds) "Unpin from taskbar" else "Pin to taskbar",
                        onClick = {
                            showMenu = false
                            onTogglePin(appId)
                        }
                    )
                    if (isRunning) {
                        PaneMenuRow(
                            label = "Close window",
                            onClick = {
                                showMenu = false
                                appWindows.forEach { windowManager.closeWindow(it.id) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (isHorizontal) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) { content() }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) { content() }
    }
}

@Composable
private fun TaskbarIconButton(
    targetSize: androidx.compose.ui.unit.Dp,
    isActive: Boolean = false,
    isRunning: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = PaneTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        isActive -> colors.controlHover
        isHovered -> colors.controlHover.copy(alpha = 0.7f)
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .size(targetSize)
            .clip(PaneTokens.Shapes.button)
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
        content()
        if (isRunning) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(if (isActive) 16.dp else 6.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (isActive) colors.accent else colors.textSecondary)
            )
        }
    }
}
