package com.paneos.app

import android.app.Application
import com.paneos.app.settings.PaneSettingsRepository
import com.paneos.app.settings.ThemeSettingsRepository

class PaneOsApplication : Application() {
    val themeSettingsRepository: ThemeSettingsRepository by lazy {
        ThemeSettingsRepository(this)
    }
    val paneSettingsRepository: PaneSettingsRepository by lazy {
        PaneSettingsRepository(this)
    }
}
