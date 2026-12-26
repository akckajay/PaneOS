package com.paneos.app.settings

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.PaneWallpaperStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.paneSettingsDataStore by preferencesDataStore(name = "paneos_settings")

data class ThemeSettings(
    val darkTheme: Boolean = true,
    val accentColor: Color = PaneAccents.Cobalt,
    val wallpaper: PaneWallpaperStyle = PaneWallpaperStyle.DarkCobalt,
    val reducedMotion: Boolean = false
)

class ThemeSettingsRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_ARGB = intPreferencesKey("accent_argb")
        val WALLPAPER = stringPreferencesKey("wallpaper_name")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    }

    val settingsFlow: Flow<ThemeSettings> = context.paneSettingsDataStore.data.map { prefs ->
        val dark = prefs[Keys.DARK_THEME] ?: true
        val accent = prefs[Keys.ACCENT_ARGB]?.let { Color(it) } ?: PaneAccents.Cobalt
        val wallpaperName = prefs[Keys.WALLPAPER]
        val wallpaper = wallpaperName?.let { name ->
            PaneWallpaperStyle.entries.firstOrNull { it.name == name }
        } ?: if (dark) PaneWallpaperStyle.DarkCobalt else PaneWallpaperStyle.LightBloom
        val reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false

        ThemeSettings(
            darkTheme = dark,
            accentColor = accent,
            wallpaper = wallpaper,
            reducedMotion = reducedMotion
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.paneSettingsDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
            val currentName = prefs[Keys.WALLPAPER]
            val current = PaneWallpaperStyle.entries.firstOrNull { it.name == currentName }
            if (current == null || current.isDark != enabled) {
                prefs[Keys.WALLPAPER] = if (enabled) {
                    PaneWallpaperStyle.DarkCobalt.name
                } else {
                    PaneWallpaperStyle.LightBloom.name
                }
            }
        }
    }

    suspend fun setAccentColor(color: Color) {
        context.paneSettingsDataStore.edit { prefs ->
            prefs[Keys.ACCENT_ARGB] = color.toArgb()
        }
    }

    suspend fun setWallpaper(style: PaneWallpaperStyle) {
        context.paneSettingsDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER] = style.name
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.paneSettingsDataStore.edit { prefs ->
            prefs[Keys.REDUCED_MOTION] = enabled
        }
    }
}
