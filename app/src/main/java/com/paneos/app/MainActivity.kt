package com.paneos.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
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
import com.paneos.app.apps.NotepadApp
import com.paneos.app.apps.OfficeLiteApp
import com.paneos.app.apps.PaintApp
import com.paneos.app.apps.PaneApp
import com.paneos.app.apps.PhotosApp
import com.paneos.app.apps.RecycleBinApp
import com.paneos.app.apps.SettingsApp
import com.paneos.app.apps.StickyNotesApp
import com.paneos.app.apps.SystemToolsApp
import com.paneos.app.apps.TaskManagerApp
import com.paneos.app.apps.TerminalApp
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

    private val pickFolderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vfs.addPhoneFolder(uri)
    }

    private val pickFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, contentResolver.getType(uri) ?: "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()

        vfs = VirtualFileSystem(this)
        windowManager = PaneWindowManager(this)

        val appsMap = buildAppsMap()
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
                            allApps = appsMap,
                            onUpdateSettings = viewModel::updateSettings,
                            onOpenSettingsCategory = { cat ->
                                pendingSettingsCategory = cat
                                appsMap["settings"]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) }
                            },
                            onPowerAction = { action ->
                                when (action) {
                                    PowerAction.Lock -> sessionStage = SessionStage.Locked
                                    PowerAction.Sleep -> sessionStage = SessionStage.Sleeping
                                    PowerAction.Restart -> sessionStage = SessionStage.Booting
                                    PowerAction.ShutDown -> finish()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun buildAppsMap(): Map<String, PaneApp> {
        lateinit var map: Map<String, PaneApp>
        val explorer = FileExplorerApp(
            vfs = vfs,
            onRequestPickPhoneFolder = { pickFolderLauncher.launch(null) },
            onRequestPickPhoneFile = { pickFileLauncher.launch(arrayOf("*/*")) },
            onOpenVirtualFile = { node ->
                val targetId = if (node.mimeType.startsWith("image")) "photos" else "notepad"
                map[targetId]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f)) }
            },
            onOpenPhoneItem = { item ->
                runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(item.uri, item.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    })
                }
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
            initialCategoryProvider = { pendingSettingsCategory }
        )
        val list = listOf(
            explorer,
            RecycleBinApp(vfs),
            NotepadApp(vfs),
            settingsApp,
            CalculatorApp(),
            PaintApp(vfs),
            PhotosApp { wp -> viewModel.updateSettings { it.copy(wallpaper = wp, darkTheme = wp.isDark) } },
            ClockApp(),
            TerminalApp(
                vfs = vfs,
                onTriggerBsod = { sessionStage = SessionStage.FakeCrash },
                onShutdown = { finish() }
            ),
            TaskManagerApp(windowManager),
            SystemToolsApp(),
            StickyNotesApp(vfs),
            OfficeLiteApp(),
            BrowserApp(vfs),
            EverydaySuiteApp(
                vfs = vfs,
                onOpenAppById = { id -> map[id]?.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f)) } },
                onOpenSettings = { settingsApp.let { windowManager.openApp(it, Rect(0f, 0f, logicalWidth, 528f), allowMultiple = false) } }
            ),
            GamesHubApp()
        )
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
