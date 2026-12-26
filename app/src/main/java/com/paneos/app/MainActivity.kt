package com.paneos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.paneos.app.settings.ThemeSettings
import com.paneos.app.settings.ThemeSettingsRepository
import com.paneos.app.shell.Phase1PreviewShell
import com.paneos.app.theme.PaneOsTheme
import com.paneos.app.theme.PaneWallpaperStyle
import com.paneos.app.theme.ScaledDesktopViewport
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repo: ThemeSettingsRepository) : ViewModel() {
    val themeSettings: StateFlow<ThemeSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeSettings()
    )

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { repo.setDarkTheme(enabled) }
    fun setAccentColor(color: Color) = viewModelScope.launch { repo.setAccentColor(color) }
    fun setWallpaper(style: PaneWallpaperStyle) = viewModelScope.launch { repo.setWallpaper(style) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { repo.setReducedMotion(enabled) }
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repo = (application as PaneOsApplication).themeSettingsRepository
                return MainViewModel(repo) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()

        setContent {
            val settings by viewModel.themeSettings.collectAsStateWithLifecycle()

            PaneOsTheme(
                darkTheme = settings.darkTheme,
                accentColor = settings.accentColor,
                reducedMotion = settings.reducedMotion
            ) {
                ScaledDesktopViewport { metrics ->
                    Phase1PreviewShell(
                        metrics = metrics,
                        settings = settings,
                        onToggleDarkTheme = viewModel::setDarkTheme,
                        onSelectAccent = viewModel::setAccentColor,
                        onSelectWallpaper = viewModel::setWallpaper,
                        onToggleReducedMotion = viewModel::setReducedMotion
                    )
                }
            }
        }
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
