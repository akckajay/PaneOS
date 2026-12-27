package com.paneos.app.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.paneos.app.shell.DesktopIconSize
import com.paneos.app.shell.StartMenuSize
import com.paneos.app.shell.TaskbarAlignment
import com.paneos.app.shell.TaskbarPosition
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.PaneWallpaperStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fullSettingsDataStore by preferencesDataStore(name = "paneos_full_settings")

@Immutable
data class PaneOsSettings(
    val darkTheme: Boolean = true,
    val accentColor: Color = PaneAccents.Cobalt,
    val wallpaper: PaneWallpaperStyle = PaneWallpaperStyle.DarkCobaltSilk,
    val reducedMotion: Boolean = false,
    val textScale: Float = 1.0f,
    val taskbarPosition: TaskbarPosition = TaskbarPosition.Bottom,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.Center,
    val taskbarCompact: Boolean = false,
    val startMenuSize: StartMenuSize = StartMenuSize.Automatic,
    val startShowPinned: Boolean = true,
    val startShowRecent: Boolean = true,
    val startShowAll: Boolean = true,
    val startShowFooter: Boolean = true,
    val desktopIconSize: DesktopIconSize = DesktopIconSize.Medium,
    val cursorSpeed: Float = 1.35f,
    val cursorSize: Float = 1.0f,
    val directTouchMode: Boolean = false,
    val tapToClick: Boolean = true,
    val swapVolumeKeys: Boolean = false,
    val showMouseTutorialOnStartup: Boolean = true,
    val userName: String = "PaneOS User",
    val pinCode: String = "",
    val startupSounds: Boolean = true,
    val firstRunDone: Boolean = false,
    val region: String = "India",
    val keyboardLayout: String = "English (US)",
    val gameMode: Boolean = true,
    val activityHistory: Boolean = true,
    val customWallpaperUri: String? = null,
    val customVideoWallpaperUri: String? = null,
    val videoWallpaperPaused: Boolean = false,
    val pauseVideoOnBatterySaver: Boolean = true
)

class PaneSettingsRepository(private val context: Context) {
    private object K {
        val DARK = booleanPreferencesKey("dark_theme")
        val ACCENT = intPreferencesKey("accent_argb")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val CUSTOM_VIDEO_WALLPAPER_URI = stringPreferencesKey("custom_video_wallpaper_uri")
        val VIDEO_WALLPAPER_PAUSED = booleanPreferencesKey("video_wallpaper_paused")
        val PAUSE_VIDEO_BATTERY_SAVER = booleanPreferencesKey("pause_video_battery_saver")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val TB_POS = stringPreferencesKey("tb_pos")
        val TB_ALIGN = stringPreferencesKey("tb_align")
        val TB_COMPACT = booleanPreferencesKey("tb_compact")
        val START_SIZE = stringPreferencesKey("start_size")
        val START_PINNED = booleanPreferencesKey("start_pinned")
        val START_RECENT = booleanPreferencesKey("start_recent")
        val START_ALL = booleanPreferencesKey("start_all")
        val START_FOOTER = booleanPreferencesKey("start_footer")
        val DESKTOP_ICON = stringPreferencesKey("desktop_icon")
        val CURSOR_SPEED = floatPreferencesKey("cursor_speed")
        val CURSOR_SIZE = floatPreferencesKey("cursor_size")
        val DIRECT_TOUCH = booleanPreferencesKey("direct_touch")
        val TAP_CLICK = booleanPreferencesKey("tap_click")
        val SWAP_VOL = booleanPreferencesKey("swap_vol")
        val TUTORIAL = booleanPreferencesKey("show_tutorial")
        val USER_NAME = stringPreferencesKey("user_name")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val SOUNDS = booleanPreferencesKey("sounds")
        val FIRST_RUN = booleanPreferencesKey("first_run_done")
        val REGION = stringPreferencesKey("region")
        val KEYBOARD = stringPreferencesKey("keyboard")
        val GAME_MODE = booleanPreferencesKey("game_mode")
        val ACTIVITY_HIST = booleanPreferencesKey("activity_hist")
    }

    val settingsFlow: Flow<PaneOsSettings> = context.fullSettingsDataStore.data.map { p ->
        val dark = p[K.DARK] ?: true
        val wp = p[K.WALLPAPER]?.let { name -> PaneWallpaperStyle.entries.firstOrNull { it.name == name } }
            ?: if (dark) PaneWallpaperStyle.DarkCobaltSilk else PaneWallpaperStyle.LightBloom
        PaneOsSettings(
            darkTheme = dark,
            accentColor = p[K.ACCENT]?.let { Color(it) } ?: PaneAccents.Cobalt,
            wallpaper = wp,
            reducedMotion = p[K.REDUCED_MOTION] ?: false,
            textScale = p[K.TEXT_SCALE] ?: 1.0f,
            taskbarPosition = p[K.TB_POS]?.let { s -> TaskbarPosition.entries.firstOrNull { it.name == s } } ?: TaskbarPosition.Bottom,
            taskbarAlignment = p[K.TB_ALIGN]?.let { s -> TaskbarAlignment.entries.firstOrNull { it.name == s } } ?: TaskbarAlignment.Center,
            taskbarCompact = p[K.TB_COMPACT] ?: false,
            startMenuSize = p[K.START_SIZE]?.let { s -> StartMenuSize.entries.firstOrNull { it.name == s } } ?: StartMenuSize.Automatic,
            startShowPinned = p[K.START_PINNED] ?: true,
            startShowRecent = p[K.START_RECENT] ?: true,
            startShowAll = p[K.START_ALL] ?: true,
            startShowFooter = p[K.START_FOOTER] ?: true,
            desktopIconSize = p[K.DESKTOP_ICON]?.let { s -> DesktopIconSize.entries.firstOrNull { it.name == s } } ?: DesktopIconSize.Medium,
            cursorSpeed = p[K.CURSOR_SPEED] ?: 1.35f,
            cursorSize = p[K.CURSOR_SIZE] ?: 1.0f,
            directTouchMode = p[K.DIRECT_TOUCH] ?: false,
            tapToClick = p[K.TAP_CLICK] ?: true,
            swapVolumeKeys = p[K.SWAP_VOL] ?: false,
            showMouseTutorialOnStartup = p[K.TUTORIAL] ?: true,
            userName = p[K.USER_NAME] ?: "PaneOS User",
            pinCode = p[K.PIN_CODE] ?: "",
            startupSounds = p[K.SOUNDS] ?: true,
            firstRunDone = p[K.FIRST_RUN] ?: false,
            region = p[K.REGION] ?: "India",
            keyboardLayout = p[K.KEYBOARD] ?: "English (US)",
            gameMode = p[K.GAME_MODE] ?: true,
            activityHistory = p[K.ACTIVITY_HIST] ?: true,
            customWallpaperUri = p[K.CUSTOM_WALLPAPER_URI],
            customVideoWallpaperUri = p[K.CUSTOM_VIDEO_WALLPAPER_URI],
            videoWallpaperPaused = p[K.VIDEO_WALLPAPER_PAUSED] ?: false,
            pauseVideoOnBatterySaver = p[K.PAUSE_VIDEO_BATTERY_SAVER] ?: true
        )
    }

    suspend fun update(block: (PaneOsSettings) -> PaneOsSettings) {
        context.fullSettingsDataStore.edit { p ->
            val current = PaneOsSettings(
                darkTheme = p[K.DARK] ?: true,
                accentColor = p[K.ACCENT]?.let { Color(it) } ?: PaneAccents.Cobalt,
                wallpaper = p[K.WALLPAPER]?.let { name -> PaneWallpaperStyle.entries.firstOrNull { it.name == name } } ?: PaneWallpaperStyle.DarkCobaltSilk,
                reducedMotion = p[K.REDUCED_MOTION] ?: false,
                textScale = p[K.TEXT_SCALE] ?: 1.0f,
                taskbarPosition = p[K.TB_POS]?.let { s -> TaskbarPosition.entries.firstOrNull { it.name == s } } ?: TaskbarPosition.Bottom,
                taskbarAlignment = p[K.TB_ALIGN]?.let { s -> TaskbarAlignment.entries.firstOrNull { it.name == s } } ?: TaskbarAlignment.Center,
                taskbarCompact = p[K.TB_COMPACT] ?: false,
                startMenuSize = p[K.START_SIZE]?.let { s -> StartMenuSize.entries.firstOrNull { it.name == s } } ?: StartMenuSize.Automatic,
                startShowPinned = p[K.START_PINNED] ?: true,
                startShowRecent = p[K.START_RECENT] ?: true,
                startShowAll = p[K.START_ALL] ?: true,
                startShowFooter = p[K.START_FOOTER] ?: true,
                desktopIconSize = p[K.DESKTOP_ICON]?.let { s -> DesktopIconSize.entries.firstOrNull { it.name == s } } ?: DesktopIconSize.Medium,
                cursorSpeed = p[K.CURSOR_SPEED] ?: 1.35f,
                cursorSize = p[K.CURSOR_SIZE] ?: 1.0f,
                directTouchMode = p[K.DIRECT_TOUCH] ?: false,
                tapToClick = p[K.TAP_CLICK] ?: true,
                swapVolumeKeys = p[K.SWAP_VOL] ?: false,
                showMouseTutorialOnStartup = p[K.TUTORIAL] ?: true,
                userName = p[K.USER_NAME] ?: "PaneOS User",
                pinCode = p[K.PIN_CODE] ?: "",
                startupSounds = p[K.SOUNDS] ?: true,
                firstRunDone = p[K.FIRST_RUN] ?: false,
                region = p[K.REGION] ?: "India",
                keyboardLayout = p[K.KEYBOARD] ?: "English (US)",
                gameMode = p[K.GAME_MODE] ?: true,
                activityHistory = p[K.ACTIVITY_HIST] ?: true,
                customWallpaperUri = p[K.CUSTOM_WALLPAPER_URI],
                customVideoWallpaperUri = p[K.CUSTOM_VIDEO_WALLPAPER_URI],
                videoWallpaperPaused = p[K.VIDEO_WALLPAPER_PAUSED] ?: false,
                pauseVideoOnBatterySaver = p[K.PAUSE_VIDEO_BATTERY_SAVER] ?: true
            )
            val next = block(current)
            p[K.DARK] = next.darkTheme
            p[K.ACCENT] = next.accentColor.toArgb()
            p[K.WALLPAPER] = next.wallpaper.name
            if (next.customWallpaperUri.isNullOrBlank()) {
                p.remove(K.CUSTOM_WALLPAPER_URI)
            } else {
                p[K.CUSTOM_WALLPAPER_URI] = next.customWallpaperUri
            }
            if (next.customVideoWallpaperUri.isNullOrBlank()) {
                p.remove(K.CUSTOM_VIDEO_WALLPAPER_URI)
            } else {
                p[K.CUSTOM_VIDEO_WALLPAPER_URI] = next.customVideoWallpaperUri
            }
            p[K.VIDEO_WALLPAPER_PAUSED] = next.videoWallpaperPaused
            p[K.PAUSE_VIDEO_BATTERY_SAVER] = next.pauseVideoOnBatterySaver
            p[K.REDUCED_MOTION] = next.reducedMotion
            p[K.TEXT_SCALE] = next.textScale
            p[K.TB_POS] = next.taskbarPosition.name
            p[K.TB_ALIGN] = next.taskbarAlignment.name
            p[K.TB_COMPACT] = next.taskbarCompact
            p[K.START_SIZE] = next.startMenuSize.name
            p[K.START_PINNED] = next.startShowPinned
            p[K.START_RECENT] = next.startShowRecent
            p[K.START_ALL] = next.startShowAll
            p[K.START_FOOTER] = next.startShowFooter
            p[K.DESKTOP_ICON] = next.desktopIconSize.name
            p[K.CURSOR_SPEED] = next.cursorSpeed
            p[K.CURSOR_SIZE] = next.cursorSize
            p[K.DIRECT_TOUCH] = next.directTouchMode
            p[K.TAP_CLICK] = next.tapToClick
            p[K.SWAP_VOL] = next.swapVolumeKeys
            p[K.TUTORIAL] = next.showMouseTutorialOnStartup
            p[K.USER_NAME] = next.userName
            p[K.PIN_CODE] = next.pinCode
            p[K.SOUNDS] = next.startupSounds
            p[K.FIRST_RUN] = next.firstRunDone
            p[K.REGION] = next.region
            p[K.KEYBOARD] = next.keyboardLayout
            p[K.GAME_MODE] = next.gameMode
            p[K.ACTIVITY_HIST] = next.activityHistory
        }
    }

    suspend fun resetAll() {
        context.fullSettingsDataStore.edit { it.clear() }
    }
}
