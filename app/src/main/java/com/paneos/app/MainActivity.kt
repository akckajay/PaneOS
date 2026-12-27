package com.paneos.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.paneos.app.apps.BrowserApp
import com.paneos.app.apps.CalculatorApp
import com.paneos.app.apps.ClockApp
import com.paneos.app.apps.EverydaySuiteApp
import com.paneos.app.apps.FileExplorerApp
import com.paneos.app.apps.GamesHubApp
import com.paneos.app.apps.MediaViewerApp
import com.paneos.app.apps.NotepadApp
import com.paneos.app.apps.OfficeLiteApp
import com.paneos.app.apps.PaintApp
import com.paneos.app.apps.PaneApp
import com.paneos.app.apps.PdfViewerApp
import com.paneos.app.apps.PhotosApp
import com.paneos.app.apps.PptxViewerApp
import com.paneos.app.apps.RecycleBinApp
import com.paneos.app.apps.SettingsApp
import com.paneos.app.apps.SnippingToolApp
import com.paneos.app.apps.StickyNotesApp
import com.paneos.app.apps.SystemToolsApp
import com.paneos.app.apps.TaskManagerApp
import com.paneos.app.apps.TerminalApp
import com.paneos.app.apps.WebSitePaneApp
import com.paneos.app.filesystem.VirtualFileSystem
import com.paneos.app.settings.PaneOsSettings
import com.paneos.app.settings.PaneSettingsRepository
import com.paneos.app.shell.BootScreen
import com.paneos.app.shell.CursorController
import com.paneos.app.shell.FakeCrashScreen
import com.paneos.app.shell.FirstRunSetupScreen
import com.paneos.app.shell.LockScreen
import com.paneos.app.shell.PaneOsDesktopShell
import com.paneos.app.shell.PaneSoundPlayer
import com.paneos.app.shell.PowerAction
import com.paneos.app.shell.SessionStage
import com.paneos.app.shell.SignInScreen
import com.paneos.app.shell.SleepScreen
import com.paneos.app.theme.PaneOsTheme
import com.paneos.app.theme.ScaledDesktopViewport
import com.paneos.app.windowing.PaneWindowManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repo: PaneSettingsRepository) : ViewModel() {
    val settings: StateFlow<PaneOsSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PaneOsSettings()
    )

    fun updateSettings(block: (PaneOsSettings) -> PaneOsSettings) {
        viewModelScope.launch { repo.update(block) }
    }

    fun resetAll() {
        viewModelScope.launch { repo.resetAll() }
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel((application as PaneOsApplication).paneSettingsRepository) as T
            }
        }
    }

    private lateinit var vfs: VirtualFileSystem
    private lateinit var windowManager: PaneWindowManager
    private val cursorController = CursorController()

    private var scalePxPerUnit = 1f
    private var logicalWidth = 1280f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var totalMoveDistance = 0f
    private var downTimeMs = 0L
    private var isSyntheticDragActive = false
    private var syntheticDownTime = 0L
    private var volumeUpHeld = false
    private var lastTapUpTime = 0L
    private var pendingSettingsCategory by mutableStateOf("Home")
    private var sessionStage by mutableStateOf(SessionStage.Booting)
    private var currentMediaUri by mutableStateOf<Uri?>(null)
    private var currentPdfUri by mutableStateOf<Uri?>(null)
    private var currentPptxUri by mutableStateOf<Uri?>(null)
    private var appsMapState by mutableStateOf<Map<String, PaneApp>>(emptyMap())
    private var androidAppsState by mutableStateOf<List<PaneApp>>(emptyList())
    private lateinit var browserApp: BrowserApp

    private val pickFolderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vfs.addPhoneFolder(uri)
    }

    private val pickWallpaperLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSettings { it.copy(customWallpaperUri = uri.toString(), customVideoWallpaperUri = null) }
        }
    }

    private val pickVideoWallpaperLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSettings {
                it.copy(
                    customVideoWallpaperUri = uri.toString(),
                    customWallpaperUri = null,
                    videoWallpaperPaused = false
                )
            }
        }
    }

    private val pickFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            openUriInPaneOs(uri, contentResolver.getType(uri) ?: "*/*", uri.lastPathSegment ?: "")
        }
    }

    private fun openUriInPaneOs(uri: Uri, mimeType: String, name: String) {
        val lowerName = name.lowercase()
        val rect = Rect(0f, 0f, logicalWidth, 528f)
        when {
            mimeType.startsWith("video/") || mimeType.startsWith("audio/") ||
                lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") || lowerName.endsWith(".mp3") || lowerName.endsWith(".wav") -> {
                currentMediaUri = uri
                appsMapState["media_viewer"]?.let { windowManager.openApp(it, rect, allowMultiple = false) }
            }
            mimeType == "application/pdf" || lowerName.endsWith(".pdf") -> {
                currentPdfUri = uri
                appsMapState["pdf_viewer"]?.let { windowManager.openApp(it, rect, allowMultiple = false) }
            }
            mimeType.contains("presentationml") || lowerName.endsWith(".pptx") -> {
                currentPptxUri = uri
                appsMapState["pptx_viewer"]?.let { windowManager.openApp(it, rect, allowMultiple = false) }
            }
            else -> {
                runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    })
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()

        vfs = VirtualFileSystem(this)
        windowManager = PaneWindowManager(this)

        val appsMap = buildAppsMap()
        appsMapState = appsMap
        androidAppsState = loadAndroidApps()
        windowManager.restoreState(appsMap.keys)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            cursorController.speedMultiplier = settings.cursorSpeed
            cursorController.sizeMultiplier = settings.cursorSize
            cursorController.directTouchMode = settings.directTouchMode
            cursorController.tapToClick = settings.tapToClick
            cursorController.swapVolumeKeys = settings.swapVolumeKeys

            PaneOsTheme(
                darkTheme = settings.darkTheme,
                accentColor = settings.accentColor,
                reducedMotion = settings.reducedMotion
            ) {
                ScaledDesktopViewport(textScaleMultiplier = settings.textScale) { metrics ->
                    scalePxPerUnit = metrics.scalePxPerUnit
                    logicalWidth = metrics.logicalWidth.value

                    when (sessionStage) {
                        SessionStage.Booting -> BootScreen {
                            PaneSoundPlayer.playStartupChime(settings.startupSounds)
                            sessionStage = if (settings.firstRunDone) SessionStage.Locked else SessionStage.FirstRunSetup
                        }
                        SessionStage.FirstRunSetup -> FirstRunSetupScreen(
                            settings = settings,
                            onComplete = { updated ->
                                viewModel.updateSettings { updated }
                                sessionStage = SessionStage.Desktop
                            }
                        )
                        SessionStage.Locked -> LockScreen(
                            wallpaper = settings.wallpaper,
                            onUnlock = {
                                sessionStage = if (settings.pinCode.isEmpty()) SessionStage.Desktop else SessionStage.SignIn
                            }
                        )
                        SessionStage.SignIn -> SignInScreen(
                            settings = settings,
                            onSignedIn = { sessionStage = SessionStage.Desktop },
                            onForgotPinReset = {
                                viewModel.updateSettings { it.copy(pinCode = "") }
                                sessionStage = SessionStage.Desktop
                            }
                        )
                        SessionStage.Sleeping -> SleepScreen {
                            sessionStage = SessionStage.Locked
                        }
                        SessionStage.FakeCrash -> FakeCrashScreen {
                            sessionStage = SessionStage.Booting
                        }
                        SessionStage.Desktop -> PaneOsDesktopShell(
                            metrics = metrics,
                            settings = settings,
                            vfs = vfs,
                            windowManager = windowManager,
                            cursorController = cursorController,
                            allApps = appsMapState,
                            androidApps = androidAppsState,
                            onLaunchExternalApp = { appId ->
                                val pkg = appId.removePrefix("android:")
                                runCatching {
                                    packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                                }
                            },
                            onOpenUrl = { url ->
                                browserApp.openUrl(url)
                                windowManager.openApp(browserApp, Rect(0f, 0f, logicalWidth, 528f))
                            },
                            onUpdateSettings = viewModel::updateSettings,
                            onOpenSettingsCategory = { cat ->
                                pendingSettingsCategory = cat
                                appsMapState["settings"]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) }
                            },
                            onPowerAction = { action ->
                                when (action) {
                                    PowerAction.Lock -> sessionStage = SessionStage.Locked
                                    PowerAction.Sleep -> sessionStage = SessionStage.Sleeping
                                    PowerAction.Restart -> sessionStage = SessionStage.Booting
                                    PowerAction.ShutDown -> finish()
                                }
                            },
                            onOpenCamera = {
                                runCatching {
                                    startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                                }.onFailure {
                                    runCatching { startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE)) }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun loadAndroidApps(): List<PaneApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { packageManager.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        return resolved
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(packageManager)?.toString()?.ifBlank { pkg } ?: pkg
                val bmp = runCatching { info.loadIcon(packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                object : PaneApp {
                    override val id = "android:$pkg"
                    override val title = label
                    override val icon: @Composable () -> Unit = {
                        if (bmp != null) {
                            Image(bitmap = bmp, contentDescription = label, modifier = Modifier.size(28.dp))
                        }
                    }
                    override val defaultSize = DpSize(640.dp, 400.dp)
                    override val minimumSize = DpSize(360.dp, 240.dp)
                    override val content: @Composable (String) -> Unit = {}
                }
            }
            .sortedBy { it.title.lowercase() }
    }

    private fun loadWebApps(): List<WebSitePaneApp> {
        val prefs = getSharedPreferences("paneos_webapps", Context.MODE_PRIVATE)
        val raw = prefs.getString("items", null).orEmpty()
        if (raw.isBlank()) return emptyList()
        val palette = listOf(0xFF0078D4L, 0xFF107C10L, 0xFFD83B01L, 0xFF881798L, 0xFF008272L)
        return raw.lines().mapIndexedNotNull { idx, line ->
            val parts = line.split("\t")
            if (parts.size < 3) return@mapIndexedNotNull null
            WebSitePaneApp(
                id = parts[0],
                title = parts[1],
                startUrl = parts[2],
                accentHex = palette[idx % palette.size]
            )
        }
    }

    private fun installWebApp(name: String, url: String) {
        val id = "web:${url.hashCode()}"
        val prefs = getSharedPreferences("paneos_webapps", Context.MODE_PRIVATE)
        val existing = prefs.getString("items", "").orEmpty().lines().filter { it.isNotBlank() && !it.startsWith("$id\t") }
        val updated = (existing + "$id\t${name.replace("\t", " ")}\t$url").joinToString("\n")
        prefs.edit().putString("items", updated).apply()
        val webApp = WebSitePaneApp(id = id, title = name, startUrl = url)
        appsMapState = appsMapState + (id to webApp)
    }

    private fun buildAppsMap(): Map<String, PaneApp> {
        lateinit var map: Map<String, PaneApp>
        val explorer = FileExplorerApp(
            vfs = vfs,
            onRequestPickPhoneFolder = { pickFolderLauncher.launch(null) },
            onRequestPickPhoneFile = { pickFileLauncher.launch(arrayOf("*/*")) },
            onOpenVirtualFile = { node ->
                val targetId = if (node.mimeType.startsWith("image")) "photos" else "notepad"
                appsMapState[targetId]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f)) }
            },
            onOpenPhoneItem = { item ->
                openUriInPaneOs(item.uri, item.mimeType, item.name)
            }
        )
        val settingsApp = SettingsApp(
            settingsProvider = { viewModel.settings.value },
            onUpdateSettings = viewModel::updateSettings,
            onResetPaneOs = {
                viewModel.resetAll()
                vfs.resetToDefault()
                sessionStage = SessionStage.FirstRunSetup
            },
            initialCategoryProvider = { pendingSettingsCategory },
            onPickPhotoWallpaper = { pickWallpaperLauncher.launch(arrayOf("image/*")) },
            onPickVideoWallpaper = { pickVideoWallpaperLauncher.launch(arrayOf("video/mp4", "video/webm", "video/*")) }
        )
        browserApp = BrowserApp(
            vfs = vfs,
            onInstallWebApp = ::installWebApp,
            onOpenDownloads = { appsMapState["explorer"]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f)) } }
        )
        val list = listOf(
            explorer,
            RecycleBinApp(vfs),
            NotepadApp(vfs),
            settingsApp,
            CalculatorApp(),
            PaintApp(vfs),
            PhotosApp { wp -> viewModel.updateSettings { it.copy(wallpaper = wp, darkTheme = wp.isDark, customWallpaperUri = null, customVideoWallpaperUri = null) } },
            ClockApp(),
            TerminalApp(
                vfs = vfs,
                onTriggerBsod = { sessionStage = SessionStage.FakeCrash },
                onShutdown = { finish() }
            ),
            TaskManagerApp(windowManager),
            SystemToolsApp(),
            StickyNotesApp(vfs),
            OfficeLiteApp(vfs),
            SnippingToolApp(vfs),
            browserApp,
            MediaViewerApp(
                mediaUriProvider = { currentMediaUri },
                onPickMedia = { pickFileLauncher.launch(arrayOf("video/*", "audio/*")) }
            ),
            PdfViewerApp(
                pdfUriProvider = { currentPdfUri },
                onPickPdf = { pickFileLauncher.launch(arrayOf("application/pdf")) },
                onSwitchToSlides = { appsMapState["pptx_viewer"]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) } }
            ),
            PptxViewerApp(
                pptxUriProvider = { currentPptxUri },
                onPickPptx = { pickFileLauncher.launch(arrayOf("application/vnd.openxmlformats-officedocument.presentationml.presentation", "*/*")) },
                onSwitchToPdf = { appsMapState["pdf_viewer"]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) } }
            ),
            EverydaySuiteApp(
                vfs = vfs,
                onOpenAppById = { id -> appsMapState[id]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f)) } },
                onOpenSettings = { settingsApp.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) } }
            ),
            GamesHubApp()
        ) + loadWebApps()
        map = list.associateBy { it.id }
        return map
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Synthetic events emitted at the virtual cursor bypass touchpad interception
        if (ev.deviceId == -99 || cursorController.directTouchMode || sessionStage != SessionStage.Desktop) {
            return super.dispatchTouchEvent(ev)
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = ev.x
                lastTouchY = ev.y
                totalMoveDistance = 0f
                downTimeMs = SystemClock.uptimeMillis()
                // Double-tap-hold initiates drag
                if (downTimeMs - lastTapUpTime < 260L) {
                    isSyntheticDragActive = true
                    syntheticDownTime = SystemClock.uptimeMillis()
                    dispatchSyntheticAtCursor(MotionEvent.ACTION_DOWN, syntheticDownTime)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dxPx = ev.x - lastTouchX
                val dyPx = ev.y - lastTouchY
                totalMoveDistance += kotlin.math.abs(dxPx) + kotlin.math.abs(dyPx)
                lastTouchX = ev.x
                lastTouchY = ev.y

                if (ev.pointerCount >= 2) {
                    // Two-finger swipe scroll at cursor
                    val props = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE })
                    val coords = arrayOf(MotionEvent.PointerCoords().apply {
                        x = cursorController.position.x * scalePxPerUnit
                        y = cursorController.position.y * scalePxPerUnit
                        setAxisValue(MotionEvent.AXIS_VSCROLL, dyPx / 24f)
                    })
                    val scrollEv = MotionEvent.obtain(
                        downTimeMs, SystemClock.uptimeMillis(), MotionEvent.ACTION_SCROLL,
                        1, props, coords, 0, 0, 1f, 1f, -99, 0, android.view.InputDevice.SOURCE_MOUSE, 0
                    )
                    super.dispatchTouchEvent(scrollEv)
                    scrollEv.recycle()
                } else {
                    cursorController.moveBy(dxPx / scalePxPerUnit, dyPx / scalePxPerUnit, logicalWidth, 576f)
                    if (isSyntheticDragActive || volumeUpHeld) {
                        dispatchSyntheticAtCursor(MotionEvent.ACTION_MOVE, syntheticDownTime)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isSyntheticDragActive) {
                    dispatchSyntheticAtCursor(MotionEvent.ACTION_UP, syntheticDownTime)
                    isSyntheticDragActive = false
                } else if (cursorController.tapToClick && totalMoveDistance < 18f && SystemClock.uptimeMillis() - downTimeMs < 250L) {
                    performCursorClick()
                    lastTapUpTime = SystemClock.uptimeMillis()
                }
            }
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (sessionStage == SessionStage.Desktop && !cursorController.directTouchMode) {
            val leftCode = if (cursorController.swapVolumeKeys) KeyEvent.KEYCODE_VOLUME_DOWN else KeyEvent.KEYCODE_VOLUME_UP
            val rightCode = if (cursorController.swapVolumeKeys) KeyEvent.KEYCODE_VOLUME_UP else KeyEvent.KEYCODE_VOLUME_DOWN
            if (keyCode == leftCode) {
                if (!volumeUpHeld) {
                    volumeUpHeld = true
                    syntheticDownTime = SystemClock.uptimeMillis()
                    dispatchSyntheticAtCursor(MotionEvent.ACTION_DOWN, syntheticDownTime)
                }
                return true
            }
            if (keyCode == rightCode) {
                // Right-click simulated via long-press at cursor
                val now = SystemClock.uptimeMillis()
                dispatchSyntheticAtCursor(MotionEvent.ACTION_DOWN, now)
                return true
            }
        }
        if (keyCode == KeyEvent.KEYCODE_TAB && event?.isAltPressed == true) {
            windowManager.cycleFocusAltTab()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (sessionStage == SessionStage.Desktop && !cursorController.directTouchMode) {
            val leftCode = if (cursorController.swapVolumeKeys) KeyEvent.KEYCODE_VOLUME_DOWN else KeyEvent.KEYCODE_VOLUME_UP
            val rightCode = if (cursorController.swapVolumeKeys) KeyEvent.KEYCODE_VOLUME_UP else KeyEvent.KEYCODE_VOLUME_DOWN
            if (keyCode == leftCode && volumeUpHeld) {
                volumeUpHeld = false
                dispatchSyntheticAtCursor(MotionEvent.ACTION_UP, syntheticDownTime)
                return true
            }
            if (keyCode == rightCode) {
                dispatchSyntheticAtCursor(MotionEvent.ACTION_UP, SystemClock.uptimeMillis())
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun performCursorClick() {
        val now = SystemClock.uptimeMillis()
        dispatchSyntheticAtCursor(MotionEvent.ACTION_DOWN, now)
        dispatchSyntheticAtCursor(MotionEvent.ACTION_UP, now)
    }

    private fun dispatchSyntheticAtCursor(action: Int, downTime: Long) {
        val sx = cursorController.position.x * scalePxPerUnit
        val sy = cursorController.position.y * scalePxPerUnit
        val props = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_FINGER })
        val coords = arrayOf(MotionEvent.PointerCoords().apply { x = sx; y = sy; pressure = 1f; size = 1f })
        val ev = MotionEvent.obtain(
            downTime, SystemClock.uptimeMillis(), action,
            1, props, coords, 0, 0, 1f, 1f, -99, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0
        )
        super.dispatchTouchEvent(ev)
        ev.recycle()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
