package com.paneos.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.paneos.app.apps.PaneApp
import com.paneos.app.filesystem.VirtualFileSystem
import com.paneos.app.settings.PaneOsSettings
import com.paneos.app.theme.LogicalViewportMetrics
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperCanvas
import com.paneos.app.theme.components.PaneMenuRow
import com.paneos.app.windowing.PaneWindowFrame
import com.paneos.app.windowing.PaneWindowManager
import kotlin.math.roundToInt

@Composable
fun PaneOsDesktopShell(
    metrics: LogicalViewportMetrics,
    settings: PaneOsSettings,
    vfs: VirtualFileSystem,
    windowManager: PaneWindowManager,
    cursorController: CursorController,
    allApps: Map<String, PaneApp>,
    androidApps: List<PaneApp> = emptyList(),
    onLaunchExternalApp: (String) -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    onUpdateSettings: ((PaneOsSettings) -> PaneOsSettings) -> Unit,
    onPowerAction: (PowerAction) -> Unit,
    onOpenSettingsCategory: (String) -> Unit,
    onOpenCamera: () -> Unit = {}
) {
    val colors = PaneTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current
    val wUnits = metrics.logicalWidth.value
    val hUnits = metrics.logicalHeight.value
    val isHorizontalTaskbar = settings.taskbarPosition == TaskbarPosition.Bottom || settings.taskbarPosition == TaskbarPosition.Top
    val tbThickness = if (settings.taskbarCompact && isHorizontalTaskbar) 38f else PaneTokens.Sizes.taskbarHeight.value

    val workArea = remember(wUnits, hUnits, settings.taskbarPosition, tbThickness) {
        when (settings.taskbarPosition) {
            TaskbarPosition.Bottom -> Rect(0f, 0f, wUnits, hUnits - tbThickness)
            TaskbarPosition.Top -> Rect(0f, tbThickness, wUnits, hUnits)
            TaskbarPosition.Left -> Rect(tbThickness, 0f, wUnits, hUnits)
            TaskbarPosition.Right -> Rect(0f, 0f, wUnits - tbThickness, hUnits)
        }
    }

    var activePanel by remember { mutableStateOf(ActivePanel.None) }
    var searchInitialQuery by remember { mutableStateOf("") }
    var quickSettings by remember { mutableStateOf(QuickSettingsState()) }
    var showTutorial by remember(settings.showMouseTutorialOnStartup) { mutableStateOf(settings.showMouseTutorialOnStartup) }
    var desktopContextPos by remember { mutableStateOf<Offset?>(null) }

    val pinPrefs = remember { context.getSharedPreferences("paneos_pins", android.content.Context.MODE_PRIVATE) }
    val pinnedApps = remember {
        val saved = pinPrefs.getString("taskbar_pins", null)
        val initial = if (!saved.isNullOrBlank()) saved.split("|").filter { it.isNotBlank() }
        else listOf("explorer", "browser", "pptx_viewer", "office_lite", "snipping_tool", "media_viewer", "settings", "games")
        mutableStateListOf<String>().apply { addAll(initial) }
    }
    val pinnedDesktopIds = remember {
        val saved = pinPrefs.getString("desktop_pins", null)
        val initial = if (!saved.isNullOrBlank()) saved.split("|").filter { it.isNotBlank() } else emptyList()
        mutableStateListOf<String>().apply { addAll(initial) }
    }
    fun persistPins() {
        pinPrefs.edit()
            .putString("taskbar_pins", pinnedApps.joinToString("|"))
            .putString("desktop_pins", pinnedDesktopIds.joinToString("|"))
            .apply()
    }

    val combinedAppsMap = remember(allApps, androidApps) {
        allApps + androidApps.associateBy { it.id }
    }
    fun launchApp(app: PaneApp) {
        PaneSoundPlayer.playClick(settings.startupSounds)
        if (app.id.startsWith("android:")) {
            onLaunchExternalApp(app.id)
        } else {
            windowManager.openApp(app, workArea)
        }
    }

    val recentSearches = remember { mutableStateListOf<String>() }
    val notifications = remember {
        mutableStateListOf(
            PaneNotification("1", "PaneOS", "Welcome to PaneOS 26H2", "Explore Desktop Hub, Live Video Wallpaper, PaneChrome, PaneOffice & PaneDocs.", "Just now")
        )
    }

    val desktopItems = remember(vfs.nodes.toList(), pinnedDesktopIds.toList(), combinedAppsMap) {
        val base = mutableListOf(
            DesktopItem("this_pc", "Phone Files", PaneIcon.ThisPc, "explorer", 0, 0),
            DesktopItem("pane_docs", "PDF & PPTX", PaneIcon.Slides, "pptx_viewer", 0, 1),
            DesktopItem("pane_chrome", "PaneChrome", PaneIcon.Browser, "browser", 0, 2),
            DesktopItem("pane_office", "PaneOffice", PaneIcon.Docs, "office_lite", 0, 3),
            DesktopItem("snipping", "Snipping Tool", PaneIcon.Snipping, "snipping_tool", 1, 0),
            DesktopItem("camera_hub", "Camera & Video", PaneIcon.Camera, "camera_action", 1, 1),
            DesktopItem("recycle", "Recycle Bin", PaneIcon.RecycleBin, "recycle_bin", 1, 2)
        )
        vfs.listChildren("C:/Desktop").forEachIndexed { i, node ->
            val slot = 7 + i
            base.add(
                DesktopItem(
                    id = node.id,
                    label = node.name,
                    icon = if (node.isDirectory) PaneIcon.Folder else PaneIcon.TextFile,
                    appId = if (node.isDirectory) "explorer" else "notepad",
                    gridCol = slot / 4,
                    gridRow = slot % 4,
                    nodePath = node.fullPath
                )
            )
        }
        val offsetBase = 7 + vfs.listChildren("C:/Desktop").size
        pinnedDesktopIds.forEachIndexed { idx, appId ->
            val app = combinedAppsMap[appId] ?: return@forEachIndexed
            val slot = offsetBase + idx
            base.add(
                DesktopItem(
                    id = "pin:$appId",
                    label = app.title,
                    icon = PaneIcon.Start,
                    appId = appId,
                    gridCol = slot / 4,
                    gridRow = slot % 4,
                    customIcon = app.icon
                )
            )
        }
        base
    }
    var selectedDesktopIds by remember { mutableStateOf(setOf<String>()) }
    val desktopPositions = remember { mutableMapOf<String, Pair<Int, Int>>() }

    val positionedDesktopItems = desktopItems.map { item ->
        val override = desktopPositions[item.id]
        if (override != null) item.copy(gridCol = override.first, gridRow = override.second) else item
    }

    val currentDesktopWallpaper = windowManager.desktops
        .firstOrNull { it.id == windowManager.activeDesktopId }
        ?.wallpaperOverride ?: settings.wallpaper

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper (supports Cobalt Silk HD and live looping phone video wallpaper)
        PaneWallpaperCanvas(
            style = currentDesktopWallpaper,
            customWallpaperUri = settings.customWallpaperUri,
            customVideoWallpaperUri = settings.customVideoWallpaperUri,
            videoPaused = settings.videoWallpaperPaused,
            pauseOnBatterySaver = settings.pauseVideoOnBatterySaver,
            reducedMotion = settings.reducedMotion
        )

        // Work Area (Desktop + Windows + Panels)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (workArea.left * density.density).roundToInt(),
                        (workArea.top * density.density).roundToInt()
                    )
                }
                .size(workArea.width.dp, workArea.height.dp)
        ) {
            // Desktop icons
            DesktopIconGrid(
                items = positionedDesktopItems,
                selectedIds = selectedDesktopIds,
                iconSize = settings.desktopIconSize,
                workArea = Rect(0f, 0f, workArea.width, workArea.height),
                onSelect = { selectedDesktopIds = it; activePanel = ActivePanel.None },
                onOpen = { item ->
                    if (item.appId == "camera_action") {
                        PaneSoundPlayer.playClick(settings.startupSounds)
                        onOpenCamera()
                    } else {
                        allApps[item.appId]?.let {
                            PaneSoundPlayer.playClick(settings.startupSounds)
                            windowManager.openApp(it, workArea)
                        }
                    }
                },
                onMoveItem = { id, col, row -> desktopPositions[id] = col to row },
                onDesktopRightClick = { pos -> desktopContextPos = pos },
                onItemAction = { item, action ->
                    when (action) {
                        "Open" -> if (item.appId == "camera_action") onOpenCamera() else allApps[item.appId]?.let { windowManager.openApp(it, workArea) }
                        "Delete" -> item.nodePath?.let { path -> vfs.findNode(path)?.let { vfs.moveToTrash(it.id) } }
                        "Pin to Start" -> if (item.appId != "camera_action" && item.appId !in pinnedApps) pinnedApps.add(item.appId)
                    }
                }
            )

            // Desktop context menu
            DropdownMenu(
                expanded = desktopContextPos != null,
                onDismissRequest = { desktopContextPos = null },
                modifier = Modifier
                    .background(colors.flyoutBackground)
                    .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
            ) {
                PaneMenuRow("View: Large icons", onClick = { desktopContextPos = null; onUpdateSettings { it.copy(desktopIconSize = DesktopIconSize.Large) } })
                PaneMenuRow("View: Medium icons", onClick = { desktopContextPos = null; onUpdateSettings { it.copy(desktopIconSize = DesktopIconSize.Medium) } })
                PaneMenuRow("View: Small icons", onClick = { desktopContextPos = null; onUpdateSettings { it.copy(desktopIconSize = DesktopIconSize.Small) } })
                PaneMenuRow("New folder", onClick = { desktopContextPos = null; vfs.createFolder("C:/Desktop", "New folder") })
                PaneMenuRow("New text file", onClick = { desktopContextPos = null; vfs.createOrUpdateFile("C:/Desktop", "New Note.txt", "") })
                PaneMenuRow("Personalise", onClick = { desktopContextPos = null; onOpenSettingsCategory("Personalisation") })
                PaneMenuRow("Open in Terminal", onClick = {
                    desktopContextPos = null
                    allApps["terminal"]?.let { windowManager.openApp(it, workArea) }
                })
            }

            // Snap preview ghost
            windowManager.snapPreviewRect?.let { r ->
                Box(
                    modifier = Modifier
                        .offset { IntOffset(((r.left - workArea.left) * density.density).roundToInt(), ((r.top - workArea.top) * density.density).roundToInt()) }
                        .size(r.width.dp, r.height.dp)
                        .clip(PaneTokens.Shapes.window)
                        .background(colors.accent.copy(alpha = 0.22f))
                        .border(2.dp, colors.accent, PaneTokens.Shapes.window)
                )
            }
        }

        // Open Windows (positioned in logical desktop coordinates)
        windowManager.visibleWindowsOnActiveDesktop().forEach { win ->
            val app = allApps[win.appId] ?: return@forEach
            PaneWindowFrame(
                window = win,
                app = app,
                isFocused = win.id == windowManager.focusedWindowId,
                workArea = workArea,
                windowManager = windowManager
            )
        }

        // Scrim to dismiss open flyout panels
        if (activePanel != ActivePanel.None) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activePanel = ActivePanel.None }
            )
        }

        // Panel alignment follows taskbar position
        val panelAlignment = when (settings.taskbarPosition) {
            TaskbarPosition.Bottom -> Alignment.BottomCenter
            TaskbarPosition.Top -> Alignment.TopCenter
            TaskbarPosition.Left -> Alignment.CenterStart
            TaskbarPosition.Right -> Alignment.CenterEnd
        }
        val trayAlignment = when (settings.taskbarPosition) {
            TaskbarPosition.Bottom -> Alignment.BottomEnd
            TaskbarPosition.Top -> Alignment.TopEnd
            TaskbarPosition.Left -> Alignment.BottomStart
            TaskbarPosition.Right -> Alignment.BottomEnd
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (settings.taskbarPosition == TaskbarPosition.Left) (tbThickness + 8).dp else 12.dp,
                    end = if (settings.taskbarPosition == TaskbarPosition.Right) (tbThickness + 8).dp else 12.dp,
                    top = if (settings.taskbarPosition == TaskbarPosition.Top) (tbThickness + 8).dp else 12.dp,
                    bottom = if (settings.taskbarPosition == TaskbarPosition.Bottom) (tbThickness + 8).dp else 12.dp
                )
        ) {
            Box(modifier = Modifier.align(panelAlignment)) {
                StartMenuPanel(
                    visible = activePanel == ActivePanel.Start,
                    userName = settings.userName,
                    showUserFooter = settings.startShowFooter,
                    sizeMode = settings.startMenuSize,
                    showPinned = settings.startShowPinned,
                    showRecent = settings.startShowRecent,
                    showAll = settings.startShowAll,
                    pinnedAppIds = pinnedApps,
                    recentFiles = vfs.recentFiles(),
                    allApps = allApps.values.toList(),
                    androidApps = androidApps,
                    onDismiss = { activePanel = ActivePanel.None },
                    onOpenApp = ::launchApp,
                    onOpenSearch = { q ->
                        searchInitialQuery = q
                        activePanel = ActivePanel.Search
                    },
                    onPowerAction = onPowerAction,
                    onPinToTaskbar = { app ->
                        if (app.id !in pinnedApps) {
                            pinnedApps.add(app.id)
                            persistPins()
                        }
                    },
                    onPinToDesktop = { app ->
                        if (app.id !in pinnedDesktopIds) {
                            pinnedDesktopIds.add(app.id)
                            persistPins()
                        }
                    },
                    onTogglePinStart = { app ->
                        if (app.id in pinnedApps) pinnedApps.remove(app.id) else pinnedApps.add(app.id)
                        persistPins()
                    }
                )
                SearchPanel(
                    visible = activePanel == ActivePanel.Search,
                    initialQuery = searchInitialQuery,
                    recentSearches = recentSearches,
                    allApps = allApps.values.toList() + androidApps,
                    settingEntries = listOf(
                        "Display & scale" to "System",
                        "Theme & Accent" to "Personalisation",
                        "Taskbar & Start" to "Personalisation",
                        "Mouse & Touchpad" to "Bluetooth & devices",
                        "Accounts & PIN" to "Accounts",
                        "Updates" to "Updates"
                    ),
                    files = vfs.nodes.filter { !it.isTrashed },
                    onDismiss = { activePanel = ActivePanel.None },
                    onOpenApp = ::launchApp,
                    onOpenSettingCategory = { cat -> onOpenSettingsCategory(cat) },
                    onRecordSearch = { term -> if (term.isNotBlank() && term !in recentSearches) recentSearches.add(0, term) },
                    onOpenUrl = onOpenUrl,
                    onSetDarkTheme = { dark ->
                        onUpdateSettings {
                            val nextWp = if (dark && !it.wallpaper.isDark) com.paneos.app.theme.PaneWallpaperStyle.DarkCobalt
                            else if (!dark && it.wallpaper.isDark) com.paneos.app.theme.PaneWallpaperStyle.LightBloom
                            else it.wallpaper
                            it.copy(darkTheme = dark, wallpaper = nextWp)
                        }
                    }
                )
            }

            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                WidgetsBoardPanel(
                    visible = activePanel == ActivePanel.Widgets,
                    onDismiss = { activePanel = ActivePanel.None },
                    onOpenAppById = { id -> allApps[id]?.let(::launchApp) },
                    onOpenCamera = onOpenCamera,
                    onOpenWallpaperSettings = { onOpenSettingsCategory("Personalisation") }
                )
            }

            Box(modifier = Modifier.align(trayAlignment)) {
                QuickSettingsPanel(
                    visible = activePanel == ActivePanel.QuickSettings,
                    state = quickSettings,
                    onUpdate = { quickSettings = it },
                    onOpenSettings = {
                        activePanel = ActivePanel.None
                        onOpenSettingsCategory("Home")
                    }
                )
                NotificationsCalendarPanel(
                    visible = activePanel == ActivePanel.Notifications,
                    notifications = notifications,
                    doNotDisturb = quickSettings.doNotDisturb,
                    onToggleDnd = { quickSettings = quickSettings.copy(doNotDisturb = it) },
                    onClearAll = { notifications.clear() }
                )
            }
        }

        TaskViewOverlay(
            visible = activePanel == ActivePanel.TaskView,
            windowManager = windowManager,
            onDismiss = { activePanel = ActivePanel.None }
        )

        // Taskbar docked to selected edge
        val tbAlign = when (settings.taskbarPosition) {
            TaskbarPosition.Bottom -> Alignment.BottomCenter
            TaskbarPosition.Top -> Alignment.TopCenter
            TaskbarPosition.Left -> Alignment.CenterStart
            TaskbarPosition.Right -> Alignment.CenterEnd
        }
        PaneTaskbar(
            position = settings.taskbarPosition,
            alignment = settings.taskbarAlignment,
            compact = settings.taskbarCompact,
            pinnedAppIds = pinnedApps,
            allApps = combinedAppsMap,
            windowManager = windowManager,
            notificationCount = notifications.size,
            onStartClick = { activePanel = if (activePanel == ActivePanel.Start) ActivePanel.None else ActivePanel.Start },
            onSearchClick = {
                searchInitialQuery = ""
                activePanel = if (activePanel == ActivePanel.Search) ActivePanel.None else ActivePanel.Search
            },
            onTaskViewClick = { activePanel = if (activePanel == ActivePanel.TaskView) ActivePanel.None else ActivePanel.TaskView },
            onWidgetsClick = { activePanel = if (activePanel == ActivePanel.Widgets) ActivePanel.None else ActivePanel.Widgets },
            onQuickSettingsClick = { activePanel = if (activePanel == ActivePanel.QuickSettings) ActivePanel.None else ActivePanel.QuickSettings },
            onNotificationsClick = { activePanel = if (activePanel == ActivePanel.Notifications) ActivePanel.None else ActivePanel.Notifications },
            onShowDesktopClick = { windowManager.minimiseAll() },
            onTogglePin = { id ->
                if (id in pinnedApps) pinnedApps.remove(id) else pinnedApps.add(id)
                persistPins()
            },
            onOpenApp = ::launchApp,
            modifier = Modifier.align(tbAlign)
        )

        // Startup Mouse Tutorial
        if (showTutorial) {
            MouseTutorialDialog(
                showOnStartup = settings.showMouseTutorialOnStartup,
                onShowOnStartupChange = { v -> onUpdateSettings { it.copy(showMouseTutorialOnStartup = v) } },
                onDismiss = { showTutorial = false }
            )
        }

        // In-app Brightness & Night Light overlays (always non-touch-blocking)
        if (quickSettings.nightLight) {
            Box(Modifier.fillMaxSize().background(Color(0x33FF8C24)))
        }
        if (quickSettings.brightness < 0.99f) {
            val alpha = (1f - quickSettings.brightness).coerceIn(0f, 0.65f)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = alpha)))
        }

        // Virtual Cursor Overlay on top of everything
        CursorOverlay(
            controller = cursorController,
            scalePxPerUnit = metrics.scalePxPerUnit
        )
    }
}
