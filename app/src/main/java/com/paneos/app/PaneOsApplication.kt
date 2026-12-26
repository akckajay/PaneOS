package com.paneos.app

import android.app.Application
import com.paneos.app.settings.ThemeSettingsRepository

class PaneOsApplication : Application() {
    val themeSettingsRepository: ThemeSettingsRepository by lazy {
        ThemeSettingsRepository(this)
    }
}
