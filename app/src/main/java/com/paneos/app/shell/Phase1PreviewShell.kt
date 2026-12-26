package com.paneos.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.paneos.app.settings.ThemeSettings
import com.paneos.app.theme.LogicalViewportMetrics
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.PaneDepth
import com.paneos.app.theme.PaneOsLogo
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperCanvas
import com.paneos.app.theme.PaneWallpaperStyle
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneCard
import com.paneos.app.theme.components.PaneDialog
import com.paneos.app.theme.components.PaneDropdown
import com.paneos.app.theme.components.PaneProgressBar
import com.paneos.app.theme.components.PaneScreenState
import com.paneos.app.theme.components.PaneSlider
import com.paneos.app.theme.components.PaneStateOverlay
import com.paneos.app.theme.components.PaneTabStrip
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle
import com.paneos.app.theme.components.PaneTooltip
import kotlin.math.roundToInt

/**
 * Phase 1 verification shell: demonstrates the 576-unit scaled landscape viewport,
 * Selawik typography, light/dark themes, accent colors, original wallpapers, and shared Fluent UI kit.
 */
@Composable
fun Phase1PreviewShell(
    metrics: LogicalViewportMetrics,
    settings: ThemeSettings,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectAccent: (Color) -> Unit,
    onSelectWallpaper: (PaneWallpaperStyle) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit
) {
    val colors = PaneTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var sampleText by remember { mutableStateOf("PaneOS 26H2") }
    var sliderValue by remember { mutableFloatStateOf(0.65f) }
    var showDialog by remember { mutableStateOf(false) }
    var previewState by remember { mutableStateOf<PaneScreenState>(PaneScreenState.Ready) }

    Box(modifier = Modifier.fillMaxSize()) {
        PaneWallpaperCanvas(style = settings.wallpaper)

        // Centered preview window on the 576-unit logical desktop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(PaneTokens.Spacing.xl),
            contentAlignment = Alignment.Center
        ) {
            PaneCard(
                depth = PaneDepth.Window,
                modifier = Modifier.width(860.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
                    ) {
                        PaneOsLogo(size = 32.dp)
                        Column {
                            Text(
                                text = "PaneOS · Phase 1 Foundation",
                                style = PaneTheme.typography.subtitle,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Logical canvas: ${metrics.logicalWidth.value.roundToInt()} × ${metrics.logicalHeight.value.roundToInt()} units · Selawik UI",
                                style = PaneTheme.typography.caption,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        PaneToggle(
                            checked = settings.darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            label = if (settings.darkTheme) "Dark" else "Light"
                        )
                        PaneTextButton(
                            text = "Dialog",
                            onClick = { showDialog = true },
                            variant = PaneButtonVariant.Accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

                PaneTabStrip(
                    tabs = listOf("Theme & Wallpapers", "Controls", "States"),
                    selectedIndex = selectedTab,
                    onTabSelected = {
                        selectedTab = it
                        previewState = PaneScreenState.Ready
                    }
                )

                Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Text("Accent colour", style = PaneTheme.typography.bodySemibold)
                            Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)) {
                                PaneAccents.presets.forEach { (name, color) ->
                                    val selected = settings.accentColor == color
                                    Row(
                                        modifier = Modifier
                                            .clip(PaneTokens.Shapes.button)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) colors.textPrimary else colors.borderSubtle,
                                                shape = PaneTokens.Shapes.button
                                            )
                                            .clickable { onSelectAccent(color) }
                                            .padding(horizontal = PaneTokens.Spacing.sm, vertical = PaneTokens.Spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Text(name, style = PaneTheme.typography.caption)
                                    }
                                }
                            }

                            Text("Original wallpapers", style = PaneTheme.typography.bodySemibold)
                            val options = if (settings.darkTheme) {
                                PaneWallpaperStyle.darkWallpapers
                            } else {
                                PaneWallpaperStyle.lightWallpapers
                            }
                            PaneDropdown(
                                items = options,
                                selectedItem = settings.wallpaper,
                                onItemSelected = onSelectWallpaper,
                                itemLabel = { it.label },
                                modifier = Modifier.width(280.dp)
                            )

                            PaneToggle(
                                checked = settings.reducedMotion,
                                onCheckedChange = onToggleReducedMotion,
                                label = "Reduced motion"
                            )
                        }

                        1 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                PaneTextButton("Standard", onClick = {})
                                PaneTextButton("Accent", onClick = {}, variant = PaneButtonVariant.Accent)
                                PaneTextButton("Subtle", onClick = {}, variant = PaneButtonVariant.Subtle)
                                PaneTextButton("Danger", onClick = {}, variant = PaneButtonVariant.Danger)
                                PaneTextButton("Disabled", onClick = {}, enabled = false)
                            }

                            PaneTextBox(
                                value = sampleText,
                                onValueChange = { sampleText = it },
                                placeholder = "Type something…",
                                modifier = Modifier.width(320.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
                            ) {
                                PaneSlider(
                                    value = sliderValue,
                                    onValueChange = { sliderValue = it },
                                    modifier = Modifier.width(260.dp)
                                )
                                Text(
                                    text = "${(sliderValue * 100).roundToInt()}%",
                                    style = PaneTheme.typography.bodySemibold
                                )
                            }

                            PaneProgressBar(progress = sliderValue, modifier = Modifier.width(320.dp))
                            PaneTooltip(text = "Fluent 4-unit radius tooltip")
                        }

                        2 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                                PaneTextButton("Ready", onClick = { previewState = PaneScreenState.Ready })
                                PaneTextButton("Loading", onClick = {
                                    previewState = PaneScreenState.Loading("Preparing PaneOS workspace…")
                                })
                                PaneTextButton("Empty", onClick = {
                                    previewState = PaneScreenState.Empty(
                                        title = "No items yet",
                                        nextStep = "Create a new item or reset the view.",
                                        actionLabel = "Reset view"
                                    )
                                })
                                PaneTextButton("Error", onClick = {
                                    previewState = PaneScreenState.Error(
                                        title = "Simulated error",
                                        nextStep = "Nothing was changed. Click below to recover."
                                    )
                                })
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            ) {
                                if (previewState is PaneScreenState.Ready) {
                                    Text(
                                        text = "Select Loading, Empty, or Error above to verify shared state screens.",
                                        style = PaneTheme.typography.body,
                                        color = colors.textSecondary
                                    )
                                } else {
                                    PaneStateOverlay(
                                        state = previewState,
                                        onAction = { previewState = PaneScreenState.Ready }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        PaneDialog(
            title = "PaneOS Phase 1",
            onDismissRequest = { showDialog = false },
            actions = {
                PaneTextButton(
                    text = "Close",
                    onClick = { showDialog = false },
                    variant = PaneButtonVariant.Accent
                )
            }
        ) {
            Text(
                text = "Theme tokens, Selawik typography, 576-unit desktop scaling, and shared Fluent components are active.",
                style = PaneTheme.typography.body,
                color = colors.textSecondary
            )
        }
    }
}
