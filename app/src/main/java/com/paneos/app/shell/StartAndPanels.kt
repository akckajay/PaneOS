package com.paneos.app.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paneos.app.apps.PaneApp
import com.paneos.app.filesystem.VirtualNode
import com.paneos.app.theme.PaneDepth
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneCard
import com.paneos.app.theme.components.PaneMenuRow
import com.paneos.app.theme.components.PaneProgressBar
import com.paneos.app.theme.components.PaneSlider
import com.paneos.app.theme.components.PaneTabStrip
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle
import com.paneos.app.windowing.PaneWindowManager
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.min

enum class StartMenuSize { Automatic, Small, Large }
enum class StartAllViewMode { Grid, List, Categories }
enum class PowerAction { Lock, Sleep, ShutDown, Restart }

@Immutable
data class PaneNotification(
    val id: String,
    val appName: String,
    val title: String,
    val body: String,
    val timeLabel: String
)

@Immutable
data class QuickSettingsState(
    val wifi: Boolean = true,
    val bluetooth: Boolean = true,
    val flightMode: Boolean = false,
    val energySaver: Boolean = false,
    val nightLight: Boolean = false,
    val highContrastHint: Boolean = false,
    val brightness: Float = 1.0f,
    val volume: Float = 0.7f,
    val doNotDisturb: Boolean = false
)

enum class ActivePanel {
    None,
    Start,
    Search,
    QuickSettings,
    Notifications,
    Widgets,
    TaskView
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartMenuPanel(
    visible: Boolean,
    userName: String,
    showUserFooter: Boolean,
    sizeMode: StartMenuSize,
    showPinned: Boolean,
    showRecent: Boolean,
    showAll: Boolean,
    pinnedAppIds: List<String>,
    recentFiles: List<VirtualNode>,
    allApps: List<PaneApp>,
    androidApps: List<PaneApp> = emptyList(),
    onDismiss: () -> Unit,
    onOpenApp: (PaneApp) -> Unit,
    onOpenSearch: (String) -> Unit,
    onPowerAction: (PowerAction) -> Unit,
    onPinToTaskbar: (PaneApp) -> Unit = {},
    onPinToDesktop: (PaneApp) -> Unit = {},
    onTogglePinStart: (PaneApp) -> Unit = {}
) {
    val colors = PaneTheme.colors
    var query by remember { mutableStateOf("") }
    var allViewMode by remember { mutableStateOf(StartAllViewMode.Grid) }
    var showPowerMenu by remember { mutableStateOf(false) }

    val width = when (sizeMode) {
        StartMenuSize.Small -> 480.dp
        StartMenuSize.Automatic, StartMenuSize.Large -> PaneTokens.Sizes.startMenuWidth
    }
    val maxHeight = when (sizeMode) {
        StartMenuSize.Small -> 420.dp
        StartMenuSize.Automatic, StartMenuSize.Large -> PaneTokens.Sizes.startMenuMaxHeight
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)) + slideInVertically(tween(PaneTokens.Motion.PANEL_MS)) { it / 6 },
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS)) + slideOutVertically(tween(PaneTokens.Motion.PANEL_MS)) { it / 6 }
    ) {
        PaneCard(
            depth = PaneDepth.Flyout,
            modifier = Modifier
                .width(width)
                .heightIn(max = maxHeight)
        ) {
            PaneTextBox(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isNotBlank()) onOpenSearch(it)
                },
                placeholder = "Search for apps, settings, and files…",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
            ) {
                if (showPinned) {
                    Text("Pinned", style = PaneTheme.typography.bodySemibold, color = colors.textPrimary)
                    val pinned = pinnedAppIds.mapNotNull { id -> allApps.firstOrNull { it.id == id } }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        pinned.forEach { app ->
                            StartAppTile(
                                app = app,
                                isPinned = app.id in pinnedAppIds,
                                onClick = {
                                    onDismiss()
                                    onOpenApp(app)
                                },
                                onTogglePinStart = { onTogglePinStart(app) },
                                onPinToTaskbar = { onPinToTaskbar(app) },
                                onPinToDesktop = { onPinToDesktop(app) }
                            )
                        }
                    }
                }

                if (showRecent) {
                    Text("Recommended", style = PaneTheme.typography.bodySemibold, color = colors.textPrimary)
                    if (recentFiles.isEmpty()) {
                        Text("Recent files and newly opened apps will appear here.", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    } else {
                        recentFiles.take(4).forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(PaneTokens.Shapes.listHighlight)
                                    .clickable {
                                        onDismiss()
                                        allApps.firstOrNull { it.id == "explorer" }?.let(onOpenApp)
                                    }
                                    .padding(PaneTokens.Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                PaneIconView(if (file.isDirectory) PaneIcon.Folder else PaneIcon.TextFile, size = 18.dp)
                                Text(file.name, style = PaneTheme.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (showAll) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("All apps", style = PaneTheme.typography.bodySemibold, color = colors.textPrimary)
                        PaneTabStrip(
                            tabs = listOf("Grid", "List", "Category"),
                            selectedIndex = allViewMode.ordinal,
                            onTabSelected = { allViewMode = StartAllViewMode.entries[it] }
                        )
                    }

                    when (allViewMode) {
                        StartAllViewMode.Grid -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                allApps.sortedBy { it.title }.forEach { app ->
                                    StartAppTile(
                                        app = app,
                                        isPinned = app.id in pinnedAppIds,
                                        onClick = {
                                            onDismiss()
                                            onOpenApp(app)
                                        },
                                        onTogglePinStart = { onTogglePinStart(app) },
                                        onPinToTaskbar = { onPinToTaskbar(app) },
                                        onPinToDesktop = { onPinToDesktop(app) }
                                    )
                                }
                            }
                        }
                        StartAllViewMode.List, StartAllViewMode.Categories -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                allApps.sortedBy { it.title }.forEach { app ->
                                    StartAppRow(
                                        app = app,
                                        isPinned = app.id in pinnedAppIds,
                                        onClick = {
                                            onDismiss()
                                            onOpenApp(app)
                                        },
                                        onTogglePinStart = { onTogglePinStart(app) },
                                        onPinToTaskbar = { onPinToTaskbar(app) },
                                        onPinToDesktop = { onPinToDesktop(app) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (androidApps.isNotEmpty()) {
                    Text(
                        "Android apps (${androidApps.size})",
                        style = PaneTheme.typography.bodySemibold,
                        color = colors.textPrimary
                    )
                    Text(
                        "Long-press an app to pin to Start, taskbar, or desktop.",
                        style = PaneTheme.typography.caption,
                        color = colors.textSecondary
                    )
                    when (allViewMode) {
                        StartAllViewMode.Grid -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                androidApps.forEach { app ->
                                    StartAppTile(
                                        app = app,
                                        isPinned = app.id in pinnedAppIds,
                                        onClick = {
                                            onDismiss()
                                            onOpenApp(app)
                                        },
                                        onTogglePinStart = { onTogglePinStart(app) },
                                        onPinToTaskbar = { onPinToTaskbar(app) },
                                        onPinToDesktop = { onPinToDesktop(app) }
                                    )
                                }
                            }
                        }
                        StartAllViewMode.List, StartAllViewMode.Categories -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                androidApps.forEach { app ->
                                    StartAppRow(
                                        app = app,
                                        isPinned = app.id in pinnedAppIds,
                                        onClick = {
                                            onDismiss()
                                            onOpenApp(app)
                                        },
                                        onTogglePinStart = { onTogglePinStart(app) },
                                        onPinToTaskbar = { onPinToTaskbar(app) },
                                        onPinToDesktop = { onPinToDesktop(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

            // Footer: user profile + power menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(PaneTokens.Sizes.borderStroke, colors.divider, PaneTokens.Shapes.button)
                    .padding(horizontal = PaneTokens.Spacing.md, vertical = PaneTokens.Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showUserFooter) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.accentSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            PaneIconView(PaneIcon.User, size = 16.dp)
                        }
                        Text(userName, style = PaneTheme.typography.bodySemibold)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Box {
                    PaneTextButton("Power", onClick = { showPowerMenu = true }, variant = PaneButtonVariant.Subtle)
                    DropdownMenu(
                        expanded = showPowerMenu,
                        onDismissRequest = { showPowerMenu = false },
                        modifier = Modifier
                            .background(colors.flyoutBackground)
                            .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
                    ) {
                        PaneMenuRow("Lock", onClick = { showPowerMenu = false; onDismiss(); onPowerAction(PowerAction.Lock) })
                        PaneMenuRow("Sleep", onClick = { showPowerMenu = false; onDismiss(); onPowerAction(PowerAction.Sleep) })
                        PaneMenuRow("Restart", onClick = { showPowerMenu = false; onDismiss(); onPowerAction(PowerAction.Restart) })
                        PaneMenuRow("Shut down", onClick = { showPowerMenu = false; onDismiss(); onPowerAction(PowerAction.ShutDown) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartAppTile(
    app: PaneApp,
    isPinned: Boolean = false,
    onClick: () -> Unit,
    onTogglePinStart: () -> Unit = {},
    onPinToTaskbar: () -> Unit = {},
    onPinToDesktop: () -> Unit = {}
) {
    val colors = PaneTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .size(84.dp, 72.dp)
                .clip(PaneTokens.Shapes.button)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(PaneTokens.Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                app.icon()
            }
            Spacer(modifier = Modifier.height(PaneTokens.Spacing.xs))
            Text(
                text = app.title,
                style = PaneTheme.typography.caption,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .background(colors.flyoutBackground)
                .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
        ) {
            PaneMenuRow("Open", onClick = { showMenu = false; onClick() })
            PaneMenuRow(if (isPinned) "Unpin from Start" else "Pin to Start", onClick = { showMenu = false; onTogglePinStart() })
            PaneMenuRow("Pin to taskbar", onClick = { showMenu = false; onPinToTaskbar() })
            PaneMenuRow("Pin to desktop", onClick = { showMenu = false; onPinToDesktop() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartAppRow(
    app: PaneApp,
    isPinned: Boolean = false,
    onClick: () -> Unit,
    onTogglePinStart: () -> Unit = {},
    onPinToTaskbar: () -> Unit = {},
    onPinToDesktop: () -> Unit = {}
) {
    val colors = PaneTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(PaneTokens.Sizes.menuRowHeight)
                .clip(PaneTokens.Shapes.listHighlight)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = PaneTokens.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
        ) {
            Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) { app.icon() }
            Text(app.title, style = PaneTheme.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .background(colors.flyoutBackground)
                .border(PaneTokens.Sizes.borderStroke, colors.borderSubtle, PaneTokens.Shapes.menu)
        ) {
            PaneMenuRow("Open", onClick = { showMenu = false; onClick() })
            PaneMenuRow(if (isPinned) "Unpin from Start" else "Pin to Start", onClick = { showMenu = false; onTogglePinStart() })
            PaneMenuRow("Pin to taskbar", onClick = { showMenu = false; onPinToTaskbar() })
            PaneMenuRow("Pin to desktop", onClick = { showMenu = false; onPinToDesktop() })
        }
    }
}

@Composable
fun SearchPanel(
    visible: Boolean,
    initialQuery: String,
    recentSearches: List<String>,
    allApps: List<PaneApp>,
    settingEntries: List<Pair<String, String>>,
    files: List<VirtualNode>,
    onDismiss: () -> Unit,
    onOpenApp: (PaneApp) -> Unit,
    onOpenSettingCategory: (String) -> Unit,
    onRecordSearch: (String) -> Unit,
    onOpenUrl: (String) -> Unit = {},
    onSetDarkTheme: (Boolean) -> Unit = {}
) {
    val colors = PaneTheme.colors
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS))
    ) {
        PaneCard(
            depth = PaneDepth.Flyout,
            modifier = Modifier
                .width(540.dp)
                .heightIn(max = 460.dp)
        ) {
            PaneTextBox(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search apps, math (e.g. 12*4), URL, or dark/light theme…",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                if (query.isBlank()) {
                    Text("Quick commands", style = PaneTheme.typography.bodySemibold, color = colors.textSecondary)
                    PaneMenuRow("Switch to Dark theme", trailingText = "Theme", onClick = { onDismiss(); onSetDarkTheme(true) })
                    PaneMenuRow("Switch to Light theme", trailingText = "Theme", onClick = { onDismiss(); onSetDarkTheme(false) })
                    Spacer(modifier = Modifier.height(PaneTokens.Spacing.xs))
                    Text("Recent searches", style = PaneTheme.typography.bodySemibold, color = colors.textSecondary)
                    if (recentSearches.isEmpty()) {
                        Text("No recent searches yet.", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    } else {
                        recentSearches.forEach { term ->
                            PaneMenuRow(label = term, onClick = { query = term })
                        }
                    }
                } else {
                    val raw = query.trim()
                    val q = raw.lowercase()
                    val mathResult = remember(raw) { evalSimpleMath(raw) }
                    val isUrl = raw.startsWith("http://", true) || raw.startsWith("https://", true) ||
                        (raw.contains('.') && !raw.contains(' ') && raw.length >= 4)
                    val showDarkCmd = "dark".startsWith(q) || q.contains("dark theme") || q == "theme"
                    val showLightCmd = "light".startsWith(q) || q.contains("light theme") || q == "theme"

                    val matchedApps = allApps.filter { fuzzyMatch(q, it.title.lowercase()) }
                    val matchedSettings = settingEntries.filter { fuzzyMatch(q, it.first.lowercase()) }
                    val matchedFiles = files.filter { fuzzyMatch(q, it.name.lowercase()) }

                    if (mathResult != null) {
                        PaneMenuRow(
                            label = "$raw = $mathResult",
                            trailingText = "Math",
                            onClick = { onRecordSearch(raw); query = mathResult }
                        )
                    }
                    if (isUrl) {
                        val normalized = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "https://$raw"
                        PaneMenuRow(
                            label = "Open $normalized",
                            trailingText = "URL",
                            onClick = {
                                onRecordSearch(raw)
                                onDismiss()
                                onOpenUrl(normalized)
                            }
                        )
                    }
                    if (showDarkCmd) {
                        PaneMenuRow(
                            label = "Switch to Dark theme",
                            trailingText = "Command",
                            onClick = { onRecordSearch(raw); onDismiss(); onSetDarkTheme(true) }
                        )
                    }
                    if (showLightCmd) {
                        PaneMenuRow(
                            label = "Switch to Light theme",
                            trailingText = "Command",
                            onClick = { onRecordSearch(raw); onDismiss(); onSetDarkTheme(false) }
                        )
                    }

                    if (mathResult == null && !isUrl && !showDarkCmd && !showLightCmd &&
                        matchedApps.isEmpty() && matchedSettings.isEmpty() && matchedFiles.isEmpty()
                    ) {
                        Text("No results for \"$query\". Try a shorter word.", style = PaneTheme.typography.body, color = colors.textSecondary)
                    } else {
                        matchedApps.forEach { app ->
                            PaneMenuRow(
                                label = app.title,
                                trailingText = "App",
                                onClick = {
                                    onRecordSearch(query)
                                    onDismiss()
                                    onOpenApp(app)
                                }
                            )
                        }
                        matchedSettings.forEach { (label, cat) ->
                            PaneMenuRow(
                                label = label,
                                trailingText = "Setting",
                                onClick = {
                                    onRecordSearch(query)
                                    onDismiss()
                                    onOpenSettingCategory(cat)
                                }
                            )
                        }
                        matchedFiles.take(8).forEach { node ->
                            PaneMenuRow(
                                label = node.name,
                                trailingText = if (node.isDirectory) "Folder" else "File",
                                onClick = {
                                    onRecordSearch(query)
                                    onDismiss()
                                    allApps.firstOrNull { it.id == "explorer" }?.let(onOpenApp)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun evalSimpleMath(input: String): String? {
    val clean = input.replace("×", "*").replace("÷", "/").replace(" ", "")
    if (clean.isEmpty() || !clean.any { it in "+-*/^()" }) return null
    if (!clean.all { it.isDigit() || it in ".+-*/^()" }) return null
    return runCatching {
        val parser = object {
            var pos = 0
            fun peek(): Char? = if (pos < clean.length) clean[pos] else null
            fun parseFactor(): Double {
                if (peek() == '+') { pos++; return parseFactor() }
                if (peek() == '-') { pos++; return -parseFactor() }
                if (peek() == '(') {
                    pos++
                    val v = parseExpr()
                    if (peek() == ')') pos++ else error("paren")
                    return v
                }
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
                if (start == pos) error("num")
                return clean.substring(start, pos).toDouble()
            }
            fun parsePower(): Double {
                val base = parseFactor()
                return if (peek() == '^') { pos++; Math.pow(base, parsePower()) } else base
            }
            fun parseTerm(): Double {
                var v = parsePower()
                while (peek() == '*' || peek() == '/') {
                    val op = clean[pos++]
                    val r = parsePower()
                    v = if (op == '*') v * r else v / r
                }
                return v
            }
            fun parseExpr(): Double {
                var v = parseTerm()
                while (peek() == '+' || peek() == '-') {
                    val op = clean[pos++]
                    val r = parseTerm()
                    v = if (op == '+') v + r else v - r
                }
                return v
            }
        }
        val res = parser.parseExpr()
        if (parser.pos != clean.length || res.isNaN() || res.isInfinite()) return null
        if (res == res.toLong().toDouble()) res.toLong().toString() else "%.6f".format(res).trimEnd('0').trimEnd('.')
    }.getOrNull()
}

private fun fuzzyMatch(query: String, target: String): Boolean {
    if (target.contains(query)) return true
    if (query.length < 3) return false
    // Tolerates 1-2 typos via bounded Levenshtein against words in target
    return target.split(" ", "-", "_").any { word ->
        levenshtein(query, word.take(query.length + 1)) <= if (query.length >= 5) 2 else 1
    }
}

private fun levenshtein(a: String, b: String): Int {
    val dp = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) dp[i][0] = i
    for (j in 0..b.length) dp[0][j] = j
    for (i in 1..a.length) {
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
        }
    }
    return dp[a.length][b.length]
}

@Composable
fun QuickSettingsPanel(
    visible: Boolean,
    state: QuickSettingsState,
    onUpdate: (QuickSettingsState) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = PaneTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS))
    ) {
        PaneCard(depth = PaneDepth.Flyout, modifier = Modifier.width(340.dp)) {
            Text("Quick settings", style = PaneTheme.typography.bodySemibold)
            Spacer(modifier = Modifier.height(PaneTokens.Spacing.sm))

            Column(verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                    QuickTile("Wi-Fi", state.wifi, Modifier.weight(1f)) { onUpdate(state.copy(wifi = !state.wifi)) }
                    QuickTile("Bluetooth", state.bluetooth, Modifier.weight(1f)) { onUpdate(state.copy(bluetooth = !state.bluetooth)) }
                    QuickTile("Flight mode", state.flightMode, Modifier.weight(1f)) { onUpdate(state.copy(flightMode = !state.flightMode)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                    QuickTile("Energy saver", state.energySaver, Modifier.weight(1f)) { onUpdate(state.copy(energySaver = !state.energySaver)) }
                    QuickTile("Night light", state.nightLight, Modifier.weight(1f)) { onUpdate(state.copy(nightLight = !state.nightLight)) }
                    QuickTile("Accessibility", state.highContrastHint, Modifier.weight(1f)) { onUpdate(state.copy(highContrastHint = !state.highContrastHint)) }
                }

                Text("Brightness (in-app)", style = PaneTheme.typography.caption, color = colors.textSecondary)
                PaneSlider(value = state.brightness, valueRange = 0.35f..1f, onValueChange = { onUpdate(state.copy(brightness = it)) })

                Text("Volume (in-app)", style = PaneTheme.typography.caption, color = colors.textSecondary)
                PaneSlider(value = state.volume, valueRange = 0f..1f, onValueChange = { onUpdate(state.copy(volume = it)) })

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Simulated toggles", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    PaneTextButton("All settings", onClick = onOpenSettings, variant = PaneButtonVariant.Subtle)
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PaneTextButton(
        text = label,
        onClick = onClick,
        modifier = modifier,
        variant = if (active) PaneButtonVariant.Accent else PaneButtonVariant.Standard
    )
}

@Composable
fun NotificationsCalendarPanel(
    visible: Boolean,
    notifications: List<PaneNotification>,
    doNotDisturb: Boolean,
    onToggleDnd: (Boolean) -> Unit,
    onClearAll: () -> Unit
) {
    val colors = PaneTheme.colors
    var focusSeconds by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000)
            focusSeconds--
        }
        if (focusSeconds == 0) focusRunning = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS))
    ) {
        PaneCard(depth = PaneDepth.Flyout, modifier = Modifier.width(340.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = PaneTheme.typography.bodySemibold)
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                    PaneToggle(checked = doNotDisturb, onCheckedChange = onToggleDnd, label = "DND")
                    PaneTextButton("Clear", onClick = onClearAll, variant = PaneButtonVariant.Subtle)
                }
            }

            Spacer(modifier = Modifier.height(PaneTokens.Spacing.sm))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                if (notifications.isEmpty()) {
                    Text("No new notifications.", style = PaneTheme.typography.caption, color = colors.textSecondary)
                } else {
                    notifications.forEach { n ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PaneTokens.Shapes.button)
                                .background(colors.cardSecondary)
                                .padding(PaneTokens.Spacing.sm)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.appName, style = PaneTheme.typography.caption, color = colors.accent)
                                Text(n.timeLabel, style = PaneTheme.typography.caption, color = colors.textSecondary)
                            }
                            Text(n.title, style = PaneTheme.typography.bodySemibold)
                            Text(n.body, style = PaneTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

            // Compact Month Calendar header + Focus timer
            val cal = Calendar.getInstance()
            val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale.getDefault()) ?: "Month"
            val year = cal.get(Calendar.YEAR)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            Text("$monthName $year · Today: $day", style = PaneTheme.typography.bodySemibold)
            Spacer(modifier = Modifier.height(PaneTokens.Spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val mins = focusSeconds / 60
                val secs = focusSeconds % 60
                Text(
                    text = "Focus: %02d:%02d".format(mins, secs),
                    style = PaneTheme.typography.body
                )
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                    PaneTextButton(
                        text = if (focusRunning) "Pause" else "Start",
                        onClick = { focusRunning = !focusRunning },
                        variant = PaneButtonVariant.Accent
                    )
                    PaneTextButton(
                        text = "Reset",
                        onClick = { focusRunning = false; focusSeconds = 25 * 60 }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetsBoardPanel(
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenAppById: (String) -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenWallpaperSettings: () -> Unit = {}
) {
    val colors = PaneTheme.colors
    val allWidgetIds = listOf("Weather", "Phone Drive", "Capture & Camera", "Recent Phone Docs", "Live Wallpaper", "Clock")
    var activeWidgets by remember {
        mutableStateOf(allWidgetIds)
    }
    var wideWidgets by remember { mutableStateOf(setOf("Weather", "Capture & Camera")) }

    val todayLabel = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    }
    val storageStats = remember(visible) {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            Triple(freeGb, totalGb, if (totalGb > 0.0) ((totalGb - freeGb) / totalGb).toFloat().coerceIn(0f, 1f) else 0f)
        }.getOrDefault(Triple(48.4, 128.0, 0.62f))
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS))
    ) {
        PaneCard(
            depth = PaneDepth.Flyout,
            modifier = Modifier
                .width(600.dp)
                .heightIn(max = 470.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    PaneIconView(PaneIcon.Widgets, size = 20.dp)
                    Text("Widgets Board", style = PaneTheme.typography.subtitle)
                    Text(todayLabel, style = PaneTheme.typography.caption, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                    val missing = allWidgetIds - activeWidgets.toSet()
                    if (missing.isNotEmpty()) {
                        PaneTextButton("+ Add ${missing.first()}", onClick = { activeWidgets = activeWidgets + missing.first() })
                    }
                    PaneTextButton("Close", onClick = onDismiss)
                }
            }
            Spacer(modifier = Modifier.height(PaneTokens.Spacing.md))

            FlowRow(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
            ) {
                activeWidgets.forEach { w ->
                    val isWide = w in wideWidgets
                    Column(
                        modifier = Modifier
                            .width(if (isWide) 356.dp else 174.dp)
                            .clip(PaneTokens.Shapes.window)
                            .background(colors.cardSecondary)
                            .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.window)
                            .padding(PaneTokens.Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(w, style = PaneTheme.typography.bodySemibold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isWide) "▣" else "▢",
                                    style = PaneTheme.typography.caption,
                                    color = colors.accent,
                                    modifier = Modifier.clickable {
                                        wideWidgets = if (isWide) wideWidgets - w else wideWidgets + w
                                    }
                                )
                                Text(
                                    text = "✕",
                                    style = PaneTheme.typography.caption,
                                    color = colors.textSecondary,
                                    modifier = Modifier.clickable { activeWidgets = activeWidgets - w }
                                )
                            }
                        }
                        when (w) {
                            "Weather" -> {
                                Text("26°C · Partly cloudy", style = PaneTheme.typography.bodySemibold, color = colors.accent)
                                Text("Clear breeze · Sample forecast", style = PaneTheme.typography.caption, color = colors.textSecondary)
                            }
                            "Phone Drive" -> {
                                val (freeGb, totalGb, usedFrac) = storageStats
                                Text(
                                    "${"%.1f".format(freeGb)} GB free",
                                    style = PaneTheme.typography.bodySemibold,
                                    color = colors.accent
                                )
                                Text(
                                    "of ${"%.0f".format(totalGb)} GB internal storage",
                                    style = PaneTheme.typography.caption,
                                    color = colors.textSecondary
                                )
                                PaneProgressBar(usedFrac)
                            }
                            "Capture & Camera" -> {
                                Text("Instant desktop tools · Region Snip or Camera", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                                    PaneTextButton("New Snip", variant = PaneButtonVariant.Accent, onClick = {
                                        onDismiss()
                                        onOpenAppById("snipping_tool")
                                    })
                                    PaneTextButton("Open Camera", onClick = {
                                        onDismiss()
                                        onOpenCamera()
                                    })
                                }
                            }
                            "Recent Phone Docs" -> {
                                Text("Slideshow & PDF Ready", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PaneTextButton("PPTX", onClick = {
                                        onDismiss()
                                        onOpenAppById("pptx_viewer")
                                    })
                                    PaneTextButton("PDF", onClick = {
                                        onDismiss()
                                        onOpenAppById("pdf_viewer")
                                    })
                                }
                            }
                            "Live Wallpaper" -> {
                                Text("MP4/WebM loop or Cobalt Silk HD", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                PaneTextButton("Customize", onClick = {
                                    onDismiss()
                                    onOpenWallpaperSettings()
                                })
                            }
                            "Clock" -> {
                                val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                Text(timeStr, style = PaneTheme.typography.bodySemibold, color = colors.accent)
                                Text("Local desktop clock", style = PaneTheme.typography.caption, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskViewOverlay(
    visible: Boolean,
    windowManager: PaneWindowManager,
    onDismiss: () -> Unit
) {
    val colors = PaneTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(PaneTokens.Motion.PANEL_MS)),
        exit = fadeOut(tween(PaneTokens.Motion.PANEL_MS))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(onClick = onDismiss)
                .padding(PaneTokens.Spacing.xl)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)) {
                    Text("Open windows", style = PaneTheme.typography.subtitle, color = Color.White)
                    val desktopWindows = windowManager.windows.filter { it.virtualDesktopId == windowManager.activeDesktopId }
                    if (desktopWindows.isEmpty()) {
                        Text("No open windows on this desktop.", style = PaneTheme.typography.body, color = Color.White.copy(alpha = 0.8f))
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)
                        ) {
                            desktopWindows.forEach { win ->
                                PaneCard(
                                    depth = PaneDepth.Window,
                                    modifier = Modifier
                                        .size(200.dp, 120.dp)
                                        .clickable {
                                            windowManager.focusWindow(win.id)
                                            onDismiss()
                                        }
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(win.title, style = PaneTheme.typography.bodySemibold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "✕",
                                            style = PaneTheme.typography.caption,
                                            color = colors.danger,
                                            modifier = Modifier.clickable { windowManager.closeWindow(win.id) }
                                        )
                                    }
                                    Spacer(Modifier.height(PaneTokens.Spacing.sm))
                                    Text("${win.width.toInt()} × ${win.height.toInt()}", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }

                // Virtual Desktops bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PaneTokens.Shapes.window)
                        .background(colors.flyoutBackground.copy(alpha = 0.92f))
                        .padding(PaneTokens.Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    windowManager.desktops.forEach { desk ->
                        val active = desk.id == windowManager.activeDesktopId
                        Row(
                            modifier = Modifier
                                .clip(PaneTokens.Shapes.button)
                                .background(if (active) colors.accentSubtle else colors.cardSecondary)
                                .border(1.dp, if (active) colors.accent else colors.borderSubtle, PaneTokens.Shapes.button)
                                .clickable {
                                    windowManager.activeDesktopId = desk.id
                                    onDismiss()
                                }
                                .padding(horizontal = PaneTokens.Spacing.md, vertical = PaneTokens.Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                        ) {
                            Text(desk.name, style = PaneTheme.typography.bodySemibold)
                            if (windowManager.desktops.size > 1) {
                                Text(
                                    "✕",
                                    style = PaneTheme.typography.caption,
                                    color = colors.textSecondary,
                                    modifier = Modifier.clickable { windowManager.removeDesktop(desk.id) }
                                )
                            }
                        }
                    }
                    PaneTextButton("+ New desktop", onClick = { windowManager.addDesktop() })
                }
            }
        }
    }
}
