package com.paneos.app.apps

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.paneos.app.BuildConfig
import com.paneos.app.R
import com.paneos.app.settings.PaneOsSettings
import com.paneos.app.shell.DesktopIconSize
import com.paneos.app.shell.StartMenuSize
import com.paneos.app.shell.TaskbarAlignment
import com.paneos.app.shell.TaskbarPosition
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperStyle
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneDropdown
import com.paneos.app.theme.components.PaneProgressBar
import com.paneos.app.theme.components.PaneSlider
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle

private val settingsCategories = listOf(
    "Home",
    "System",
    "Bluetooth & devices",
    "Network & internet",
    "Personalisation",
    "Apps",
    "Accounts",
    "Time & language",
    "Gaming",
    "Accessibility",
    "Privacy & security",
    "Updates"
)

class SettingsApp(
    private val settingsProvider: () -> PaneOsSettings,
    private val onUpdateSettings: ((PaneOsSettings) -> PaneOsSettings) -> Unit,
    private val onResetPaneOs: () -> Unit,
    private val initialCategoryProvider: () -> String = { "Home" },
    private val onPickPhotoWallpaper: () -> Unit = {},
    private val onPickVideoWallpaper: () -> Unit = {}
) : PaneApp {
    override val id = "settings"
    override val title = "Settings"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Settings, size = 20.dp) }
    override val defaultSize = DpSize(780.dp, 460.dp)
    override val minimumSize = DpSize(500.dp, 320.dp)

    override val content: @Composable (String) -> Unit = {
        SettingsContent(
            settings = settingsProvider(),
            initialCategory = initialCategoryProvider(),
            onUpdate = onUpdateSettings,
            onReset = onResetPaneOs,
            onPickPhotoWallpaper = onPickPhotoWallpaper,
            onPickVideoWallpaper = onPickVideoWallpaper
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsContent(
    settings: PaneOsSettings,
    initialCategory: String,
    onUpdate: ((PaneOsSettings) -> PaneOsSettings) -> Unit,
    onReset: () -> Unit,
    onPickPhotoWallpaper: () -> Unit,
    onPickVideoWallpaper: () -> Unit
) {
    val colors = PaneTheme.colors
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var search by remember { mutableStateOf("") }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateChecking by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm)) {
        // Left navigation
        Column(
            modifier = Modifier
                .width(196.dp)
                .fillMaxHeight()
                .clip(PaneTokens.Shapes.button)
                .background(colors.cardSecondary)
                .padding(PaneTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) {
            PaneTextBox(value = search, onValueChange = { search = it }, placeholder = "Find a setting…")
            Spacer(Modifier.height(PaneTokens.Spacing.xs))
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                settingsCategories
                    .filter { search.isBlank() || it.contains(search, ignoreCase = true) }
                    .forEach { cat ->
                        val active = cat == selectedCategory
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PaneTokens.Shapes.listHighlight)
                                .background(if (active) colors.accentSubtle else colors.cardSecondary)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = PaneTokens.Spacing.sm, vertical = PaneTokens.Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat,
                                style = if (active) PaneTheme.typography.bodySemibold else PaneTheme.typography.body,
                                color = if (active) colors.accent else colors.textPrimary
                            )
                        }
                    }
            }
        }

        Spacer(Modifier.width(PaneTokens.Spacing.md))

        // Right category content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(PaneTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
        ) {
            Text(selectedCategory, style = PaneTheme.typography.title)

            when (selectedCategory) {
                "Home" -> {
                    SettingCard("Device · PaneOS 26H2", "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}") {
                        Text("User: ${settings.userName}", style = PaneTheme.typography.body)
                    }
                    SettingCard("Quick shortcuts", "Jump straight to common customisations") {
                        Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                            PaneTextButton("Personalisation", variant = PaneButtonVariant.Accent, onClick = { selectedCategory = "Personalisation" })
                            PaneTextButton("Mouse & Touch", onClick = { selectedCategory = "Bluetooth & devices" })
                            PaneTextButton("Updates", onClick = { selectedCategory = "Updates" })
                        }
                    }
                }

                "System" -> {
                    SettingCard("Display & scale", "Adjust text scale and motion") {
                        Text("Text scale: ${(settings.textScale * 100).toInt()}%", style = PaneTheme.typography.caption)
                        PaneSlider(
                            value = settings.textScale,
                            valueRange = 0.85f..1.3f,
                            onValueChange = { v -> onUpdate { it.copy(textScale = v) } }
                        )
                    }
                    SettingCard("Sound", "Original synthesised startup & click chimes") {
                        PaneToggle(
                            checked = settings.startupSounds,
                            onCheckedChange = { v -> onUpdate { it.copy(startupSounds = v) } },
                            label = "Startup and click sounds"
                        )
                    }
                    SettingCard("Recovery", "Reset PaneOS settings and virtual files") {
                        PaneTextButton("Reset PaneOS", variant = PaneButtonVariant.Danger, onClick = onReset)
                    }
                }

                "Bluetooth & devices" -> {
                    SettingCard("Mouse & Touchpad", "Configure cursor mode or direct touch") {
                        PaneToggle(
                            checked = settings.directTouchMode,
                            onCheckedChange = { v -> onUpdate { it.copy(directTouchMode = v) } },
                            label = "Direct touch mode (disable virtual cursor)"
                        )
                        PaneToggle(
                            checked = settings.tapToClick,
                            onCheckedChange = { v -> onUpdate { it.copy(tapToClick = v) } },
                            label = "Tap screen to left-click at cursor"
                        )
                        PaneToggle(
                            checked = settings.swapVolumeKeys,
                            onCheckedChange = { v -> onUpdate { it.copy(swapVolumeKeys = v) } },
                            label = "Swap Volume Up / Down mouse buttons"
                        )
                        Text("Cursor speed: ${"%.1f".format(settings.cursorSpeed)}x", style = PaneTheme.typography.caption)
                        PaneSlider(value = settings.cursorSpeed, valueRange = 0.6f..2.5f, onValueChange = { v -> onUpdate { it.copy(cursorSpeed = v) } })
                        Text("Cursor size: ${"%.1f".format(settings.cursorSize)}x", style = PaneTheme.typography.caption)
                        PaneSlider(value = settings.cursorSize, valueRange = 0.75f..1.75f, onValueChange = { v -> onUpdate { it.copy(cursorSize = v) } })
                    }
                }

                "Network & internet" -> {
                    SettingCard("Simulated connections", "PaneOS runs offline; Android handles real network for Browser") {
                        Text("Wi-Fi: Connected (Simulated) · Ethernet: Virtual Adapter · VPN: Off", style = PaneTheme.typography.body, color = colors.textSecondary)
                    }
                }

                "Personalisation" -> {
                    SettingCard("Theme & Accent", "Choose light or dark mode and accent colour") {
                        PaneToggle(
                            checked = settings.darkTheme,
                            onCheckedChange = { dark ->
                                onUpdate {
                                    val nextWp = if (dark && !it.wallpaper.isDark) PaneWallpaperStyle.DarkCobalt
                                    else if (!dark && it.wallpaper.isDark) PaneWallpaperStyle.LightBloom
                                    else it.wallpaper
                                    it.copy(darkTheme = dark, wallpaper = nextWp)
                                }
                            },
                            label = if (settings.darkTheme) "Dark theme" else "Light theme"
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaneAccents.presets.forEach { (name, color) ->
                                Row(
                                    modifier = Modifier
                                        .clip(PaneTokens.Shapes.button)
                                        .border(if (settings.accentColor == color) 2.dp else 1.dp, colors.borderStrong, PaneTokens.Shapes.button)
                                        .clickable { onUpdate { it.copy(accentColor = color) } }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                                    Text(name, style = PaneTheme.typography.caption)
                                }
                            }
                        }
                        PaneDropdown(
                            items = PaneWallpaperStyle.entries,
                            selectedItem = settings.wallpaper,
                            onItemSelected = { wp -> onUpdate { it.copy(wallpaper = wp, customWallpaperUri = null, customVideoWallpaperUri = null) } },
                            itemLabel = { it.label },
                            modifier = Modifier.width(240.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PaneTextButton(
                                text = "Choose photo from phone",
                                variant = PaneButtonVariant.Accent,
                                onClick = onPickPhotoWallpaper
                            )
                            if (!settings.customWallpaperUri.isNullOrBlank() || !settings.customVideoWallpaperUri.isNullOrBlank()) {
                                PaneTextButton(
                                    text = "Use built-in",
                                    onClick = { onUpdate { it.copy(customWallpaperUri = null, customVideoWallpaperUri = null) } }
                                )
                            }
                        }
                    }

                    SettingCard("Live Video Wallpaper", "Loop MP4 or WebM clips from your phone behind PaneOS windows.") {
                        val hasVideo = !settings.customVideoWallpaperUri.isNullOrBlank()
                        val videoName = if (hasVideo) {
                            runCatching { Uri.parse(settings.customVideoWallpaperUri).lastPathSegment?.substringAfterLast('/') }.getOrNull()
                                ?.ifBlank { "Phone_Video.mp4" } ?: "Phone_Video.mp4"
                        } else {
                            "Cobalt_Silk_HD.jpg (Built-in)"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(PaneTokens.Shapes.window)
                                .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.window)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.wallpaper_cobalt_silk),
                                contentDescription = "Active wallpaper preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(PaneTokens.Shapes.button)
                                    .background(if (hasVideo && !settings.videoWallpaperPaused) colors.accent else Color(0xCC14171D))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = when {
                                        hasVideo && settings.videoWallpaperPaused -> "Paused"
                                        hasVideo -> "Live · Muted Loop"
                                        else -> "HD Built-in"
                                    },
                                    style = PaneTheme.typography.caption,
                                    color = if (hasVideo && !settings.videoWallpaperPaused) colors.onAccent else Color.White
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color(0xBB14171D))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(videoName, style = PaneTheme.typography.bodySemibold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (hasVideo) "MP4/WebM loop · Muted" else "Apply Cobalt Silk or pick a phone clip",
                                        style = PaneTheme.typography.caption,
                                        color = Color(0xFFC1C6D4)
                                    )
                                }
                                if (hasVideo) {
                                    PaneTextButton(
                                        text = if (settings.videoWallpaperPaused) "Resume Loop" else "Pause Loop",
                                        onClick = { onUpdate { it.copy(videoWallpaperPaused = !it.videoWallpaperPaused) } }
                                    )
                                } else {
                                    PaneTextButton(
                                        text = "Apply",
                                        variant = PaneButtonVariant.Accent,
                                        onClick = { onUpdate { it.copy(wallpaper = PaneWallpaperStyle.DarkCobaltSilk, customWallpaperUri = null, customVideoWallpaperUri = null) } }
                                    )
                                }
                            }
                        }
                        PaneToggle(
                            checked = settings.pauseVideoOnBatterySaver,
                            onCheckedChange = { v -> onUpdate { it.copy(pauseVideoOnBatterySaver = v) } },
                            label = "Pause video when battery saver is on"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PaneTextButton(
                                text = "Pick Phone Video",
                                variant = PaneButtonVariant.Accent,
                                onClick = onPickVideoWallpaper
                            )
                            PaneTextButton(
                                text = "Cobalt Silk (HD)",
                                onClick = { onUpdate { it.copy(wallpaper = PaneWallpaperStyle.DarkCobaltSilk, customWallpaperUri = null, customVideoWallpaperUri = null) } }
                            )
                        }
                    }

                    SettingCard("Taskbar & Start", "Position, alignment, size, and Start sections") {
                        PaneDropdown(
                            items = TaskbarPosition.entries,
                            selectedItem = settings.taskbarPosition,
                            onItemSelected = { pos -> onUpdate { it.copy(taskbarPosition = pos) } },
                            itemLabel = { "Taskbar: ${it.name}" },
                            modifier = Modifier.width(220.dp)
                        )
                        PaneDropdown(
                            items = TaskbarAlignment.entries,
                            selectedItem = settings.taskbarAlignment,
                            onItemSelected = { al -> onUpdate { it.copy(taskbarAlignment = al) } },
                            itemLabel = { "Alignment: ${it.name}" },
                            modifier = Modifier.width(220.dp)
                        )
                        PaneToggle(settings.taskbarCompact, { v -> onUpdate { it.copy(taskbarCompact = v) } }, label = "Compact taskbar")
                        PaneDropdown(
                            items = StartMenuSize.entries,
                            selectedItem = settings.startMenuSize,
                            onItemSelected = { sz -> onUpdate { it.copy(startMenuSize = sz) } },
                            itemLabel = { "Start size: ${it.name}" },
                            modifier = Modifier.width(220.dp)
                        )
                        PaneToggle(settings.startShowPinned, { v -> onUpdate { it.copy(startShowPinned = v) } }, label = "Show Pinned in Start")
                        PaneToggle(settings.startShowRecent, { v -> onUpdate { it.copy(startShowRecent = v) } }, label = "Show Recommended in Start")
                        PaneToggle(settings.startShowAll, { v -> onUpdate { it.copy(startShowAll = v) } }, label = "Show All apps in Start")
                        PaneToggle(settings.startShowFooter, { v -> onUpdate { it.copy(startShowFooter = v) } }, label = "Show user footer in Start")
                        PaneDropdown(
                            items = DesktopIconSize.entries,
                            selectedItem = settings.desktopIconSize,
                            onItemSelected = { sz -> onUpdate { it.copy(desktopIconSize = sz) } },
                            itemLabel = { "Desktop icons: ${it.name}" },
                            modifier = Modifier.width(220.dp)
                        )
                    }
                }

                "Apps" -> {
                    SettingCard("Installed PaneOS apps", "Built-in offline desktop suite") {
                        Text("All core productivity, media, system, and game apps are ready.", style = PaneTheme.typography.body, color = colors.textSecondary)
                    }
                }

                "Accounts" -> {
                    SettingCard("Your info & Sign-in", "Local profile stored only on this device") {
                        PaneTextBox(
                            value = settings.userName,
                            onValueChange = { v -> onUpdate { it.copy(userName = v) } },
                            placeholder = "Display name"
                        )
                        PaneTextBox(
                            value = settings.pinCode,
                            onValueChange = { v -> onUpdate { it.copy(pinCode = v.filter { c -> c.isDigit() }.take(6)) } },
                            placeholder = "Optional PIN (leave blank for none)"
                        )
                    }
                }

                "Time & language" -> {
                    SettingCard("Region & Keyboard", "Simulated regional preferences") {
                        PaneTextBox(value = settings.region, onValueChange = { v -> onUpdate { it.copy(region = v) } }, placeholder = "Region")
                        PaneTextBox(value = settings.keyboardLayout, onValueChange = { v -> onUpdate { it.copy(keyboardLayout = v) } }, placeholder = "Keyboard")
                    }
                }

                "Gaming" -> {
                    SettingCard("Game Mode", "Optimise frame pacing for Solitaire, Minesweeper, Snake, and 2048") {
                        PaneToggle(settings.gameMode, { v -> onUpdate { it.copy(gameMode = v) } }, label = "Game Mode enabled")
                    }
                }

                "Accessibility" -> {
                    SettingCard("Visual effects & Pointer", "Reduce motion or show mouse tutorial") {
                        PaneToggle(settings.reducedMotion, { v -> onUpdate { it.copy(reducedMotion = v) } }, label = "Reduced motion")
                        PaneToggle(settings.showMouseTutorialOnStartup, { v -> onUpdate { it.copy(showMouseTutorialOnStartup = v) } }, label = "Show mouse tutorial on startup")
                    }
                }

                "Privacy & security" -> {
                    SettingCard("Permissions & History", "PaneOS requests zero background permissions") {
                        PaneToggle(settings.activityHistory, { v -> onUpdate { it.copy(activityHistory = v) } }, label = "Keep local recent files list")
                    }
                }

                "Updates" -> {
                    SettingCard("PaneOS Update (Simulated)", "Installed version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})") {
                        if (updateChecking) {
                            PaneProgressBar(progress = if (updateProgress > 0f) updateProgress else null)
                            Text("Checking for simulated updates…", style = PaneTheme.typography.caption, color = colors.textSecondary)
                        } else {
                            Text("You're up to date.", style = PaneTheme.typography.body, color = colors.success)
                        }
                        PaneTextButton("Check for updates", variant = PaneButtonVariant.Accent, onClick = {
                            updateChecking = !updateChecking
                            updateProgress = 1.0f
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = PaneTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PaneTokens.Shapes.window)
            .background(colors.cardBackground)
            .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.window)
            .padding(PaneTokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
    ) {
        Text(title, style = PaneTheme.typography.bodySemibold)
        Text(subtitle, style = PaneTheme.typography.caption, color = colors.textSecondary)
        content()
    }
}
