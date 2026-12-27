package com.paneos.app.apps

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paneos.app.filesystem.VirtualFileSystem
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneProgressBar
import com.paneos.app.theme.components.PaneTabStrip
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle
import com.paneos.app.windowing.PaneWindowManager
import kotlinx.coroutines.delay
import kotlin.random.Random

// 1. TASK MANAGER
class TaskManagerApp(private val windowManager: PaneWindowManager) : PaneApp {
    override val id = "task_manager"
    override val title = "Task Manager"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.TaskManager, size = 20.dp) }
    override val defaultSize = DpSize(560.dp, 380.dp)
    override val minimumSize = DpSize(380.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var tab by remember { mutableIntStateOf(0) }
        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            PaneTabStrip(listOf("Processes", "Performance", "Startup"), tab, { tab = it })
            when (tab) {
                0 -> {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        windowManager.windows.forEach { win ->
                            Row(
                                Modifier.fillMaxWidth().clip(PaneTokens.Shapes.button).background(colors.cardBackground).padding(PaneTokens.Spacing.sm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(win.title, style = PaneTheme.typography.bodySemibold)
                                    Text("App ID: ${win.appId} · ${win.state.name}", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                }
                                PaneTextButton("End task", variant = PaneButtonVariant.Danger, onClick = { windowManager.closeWindow(win.id) })
                            }
                        }
                    }
                }
                1 -> {
                    Text("CPU (Simulated): 14% · Memory: 2.4 / 8.0 GB", style = PaneTheme.typography.bodySemibold)
                    PaneProgressBar(0.14f)
                    Text("GPU: 6% · Disk C: 1% · Network: 0 Kbps", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    PaneProgressBar(0.30f)
                }
                2 -> {
                    Text("Startup apps: PaneOS Shell (Enabled), File Indexer (Enabled)", style = PaneTheme.typography.body, color = colors.textSecondary)
                }
            }
        }
    }
}

// 2. SYSTEM TOOLS & SECURITY (Run, Control Panel, Registry, Device Mgr, Disk Cleanup, Security)
class SystemToolsApp : PaneApp {
    override val id = "system_tools"
    override val title = "System & Security"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Security, size = 20.dp) }
    override val defaultSize = DpSize(620.dp, 400.dp)
    override val minimumSize = DpSize(400.dp, 280.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var tab by remember { mutableIntStateOf(0) }
        var firewall by remember { mutableStateOf(true) }
        var scanProgress by remember { mutableStateOf(1f) }
        var scanStatus by remember { mutableStateOf("No threats found (Simulated)") }

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            PaneTabStrip(listOf("Security", "Registry", "Devices", "Cleanup"), tab, { tab = it })
            when (tab) {
                0 -> {
                    Text("PaneOS Security (Simulation only)", style = PaneTheme.typography.bodySemibold, color = colors.accent)
                    PaneToggle(firewall, { firewall = it }, label = "Simulated Firewall")
                    PaneProgressBar(scanProgress)
                    Text(scanStatus, style = PaneTheme.typography.body)
                    PaneTextButton("Run quick scan", variant = PaneButtonVariant.Accent, onClick = {
                        scanStatus = "Quick scan complete: 0 issues (Simulated)"
                        scanProgress = 1f
                    })
                }
                1 -> {
                    Text("Registry Viewer (Read-only, Simulated)", style = PaneTheme.typography.bodySemibold)
                    Text("HKEY_CURRENT_USER\\Software\\PaneOS\\Version = \"26H2\"\nHKEY_LOCAL_MACHINE\\SYSTEM\\PaneOS\\Build = 26200", style = PaneTheme.typography.caption, color = colors.textSecondary)
                }
                2 -> {
                    Text("Device Manager (Simulated)", style = PaneTheme.typography.bodySemibold)
                    Text("• Display: Scaled 576p Compositor\n• Input: PaneOS Virtual Touchpad\n• Storage: Virtual Drive C:", style = PaneTheme.typography.body, color = colors.textSecondary)
                }
                3 -> {
                    Text("Disk Cleanup (Simulated)", style = PaneTheme.typography.bodySemibold)
                    Text("Temporary virtual cache: 12.4 MB", style = PaneTheme.typography.body, color = colors.textSecondary)
                }
            }
        }
    }
}

// 3. STICKY NOTES & MINI OFFICE
class StickyNotesApp(private val vfs: VirtualFileSystem) : PaneApp {
    override val id = "sticky_notes"
    override val title = "Sticky Notes"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.StickyNotes, size = 20.dp) }
    override val defaultSize = DpSize(440.dp, 360.dp)
    override val minimumSize = DpSize(300.dp, 240.dp)

    override val content: @Composable (String) -> Unit = {
        val noteColors = listOf(Color(0xFFFFF2AB), Color(0xFFD7F9DB), Color(0xFFD5ECFF), Color(0xFFFCD9EC))
        var colorIdx by remember { mutableIntStateOf(0) }
        var text by remember { mutableStateOf("Quick sticky note.\nAutosaves to C:/Documents/StickyNote.txt.") }

        Column(Modifier.fillMaxSize().background(noteColors[colorIdx]).padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    noteColors.forEachIndexed { i, c ->
                        Box(Modifier.size(18.dp).background(c).border(1.dp, Color.Black).clickable { colorIdx = i })
                    }
                }
                PaneTextButton("Save", onClick = { vfs.createOrUpdateFile("C:/Documents", "StickyNote.txt", text) })
            }
            PaneTextBox(value = text, onValueChange = {
                text = it
                vfs.createOrUpdateFile("C:/Documents", "StickyNote.txt", it)
            }, singleLine = false, modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}

class OfficeLiteApp(
    private val vfs: VirtualFileSystem? = null
) : PaneApp {
    override val id = "office_lite"
    override val title = "PaneOffice Suite"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Docs, size = 20.dp) }
    override val defaultSize = DpSize(720.dp, 460.dp)
    override val minimumSize = DpSize(440.dp, 320.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var tab by remember { mutableIntStateOf(0) }
        var docTitle by remember { mutableStateOf("Project_Notes.docx") }
        var docText by remember {
            mutableStateOf(
                "Quarterly Engineering Brief\n\n" +
                    "PaneOS introduces local video wallpapers, built-in Chromium browsing (PaneChrome), " +
                    "and native PDF/PPTX slideshow presentation—designed as a distraction-free desktop alternative."
            )
        }
        var boldHint by remember { mutableStateOf(false) }
        var italicHint by remember { mutableStateOf(false) }
        var savedLabel by remember { mutableStateOf("AutoSaved") }

        val sheetRows = remember {
            mutableStateListOf(
                listOf("Storage (GB)", "42.0", "48.4"),
                listOf("Docs Indexed", "12", "20"),
                listOf("Slide Decks", "3", "6")
            )
        }

        val slides = remember {
            mutableStateListOf(
                "Decoy Presentation Deck" to "Quickly draft and present slides offline inside PaneOS.",
                "Live Video Wallpapers" to "Loop MP4 or WebM clips from your phone behind PaneOS windows.",
                "Native PDF & PPTX" to "Read PDFs and present PPTX decks with thumbnail rail & laser pointer."
            )
        }
        var slideIdx by remember { mutableIntStateOf(0) }
        var newSlideTitle by remember { mutableStateOf("") }

        fun saveDoc() {
            val safeName = docTitle.trim().ifBlank { "Project_Notes.docx" }
            val fileName = if (safeName.endsWith(".txt")) safeName else "$safeName.txt"
            vfs?.createOrUpdateFile("C:/Documents", fileName, docText)
            savedLabel = "Saved"
        }

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaneTabStrip(listOf("PaneWriter", "PaneSheets", "PaneSlides"), tab, { tab = it })
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(PaneTokens.Shapes.button)
                            .background(colors.success.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(savedLabel, style = PaneTheme.typography.caption, color = colors.success)
                    }
                    if (tab == 0) {
                        PaneTextButton("Save", variant = PaneButtonVariant.Accent, onClick = ::saveDoc)
                    }
                }
            }

            when (tab) {
                0 -> {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaneTextBox(docTitle, { docTitle = it; savedLabel = "Editing…" }, placeholder = "Document name…", modifier = Modifier.weight(1f))
                        PaneTextButton(if (boldHint) "[B]" else "B", onClick = { boldHint = !boldHint; docText += " **bold**" })
                        PaneTextButton(if (italicHint) "[I]" else "I", onClick = { italicHint = !italicHint; docText += " *italic*" })
                        PaneTextButton("• List", onClick = { docText += "\n• " })
                    }
                    PaneTextBox(
                        value = docText,
                        onValueChange = {
                            docText = it
                            savedLabel = "AutoSaved"
                            if (vfs != null) {
                                val safeName = docTitle.trim().ifBlank { "Project_Notes.docx" }
                                vfs.createOrUpdateFile("C:/Documents", "$safeName.txt", it)
                            }
                        },
                        singleLine = false,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val words = docText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                        Text("Words: $words · Export Format: .DOCX / .PDF / .TXT", style = PaneTheme.typography.caption, color = colors.textSecondary)
                        Text("Word Alternative", style = PaneTheme.typography.caption, color = colors.accent)
                    }
                }
                1 -> {
                    Text("PaneSheets (Excel Alternative) — Live =SUM calculation", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(PaneTokens.Shapes.button)
                            .background(colors.cardSecondary)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Item", style = PaneTheme.typography.bodySemibold, modifier = Modifier.weight(1.4f))
                        Text("Q1", style = PaneTheme.typography.bodySemibold, modifier = Modifier.weight(0.8f))
                        Text("Q2", style = PaneTheme.typography.bodySemibold, modifier = Modifier.weight(0.8f))
                        Text("Total", style = PaneTheme.typography.bodySemibold, color = colors.accent, modifier = Modifier.weight(0.8f))
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sheetRows.forEachIndexed { rowIdx, row ->
                            val q1 = row[1].toDoubleOrNull() ?: 0.0
                            val q2 = row[2].toDoubleOrNull() ?: 0.0
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PaneTextBox(row[0], { sheetRows[rowIdx] = listOf(it, row[1], row[2]) }, modifier = Modifier.weight(1.4f))
                                PaneTextBox(row[1], { sheetRows[rowIdx] = listOf(row[0], it, row[2]) }, modifier = Modifier.weight(0.8f))
                                PaneTextBox(row[2], { sheetRows[rowIdx] = listOf(row[0], row[1], it) }, modifier = Modifier.weight(0.8f))
                                Text(
                                    "%.1f".format(q1 + q2),
                                    style = PaneTheme.typography.bodySemibold,
                                    color = colors.accent,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                    }
                    val grandQ1 = sheetRows.sumOf { it[1].toDoubleOrNull() ?: 0.0 }
                    val grandQ2 = sheetRows.sumOf { it[2].toDoubleOrNull() ?: 0.0 }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        PaneTextButton("+ Add Row", onClick = { sheetRows.add(listOf("New Item", "0", "0")) })
                        Text(
                            "=SUM(B:C) → Q1: ${"%.1f".format(grandQ1)} · Q2: ${"%.1f".format(grandQ2)} · Total: ${"%.1f".format(grandQ1 + grandQ2)}",
                            style = PaneTheme.typography.caption,
                            color = colors.accent
                        )
                    }
                }
                2 -> {
                    val safeIdx = slideIdx.coerceIn(slides.indices)
                    val (slideTitle, slideBody) = slides[safeIdx]
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(PaneTokens.Shapes.window)
                            .background(colors.cardBackground)
                            .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.window)
                            .padding(PaneTokens.Spacing.xl),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("PaneSlides · Slide ${safeIdx + 1} / ${slides.size}", style = PaneTheme.typography.caption, color = colors.accent)
                        Spacer(Modifier.height(8.dp))
                        Text(slideTitle, style = PaneTheme.typography.title, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(slideBody, style = PaneTheme.typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PaneTextButton("← Prev", onClick = { slideIdx = (slideIdx - 1 + slides.size) % slides.size })
                        PaneTextButton("Next →", variant = PaneButtonVariant.Accent, onClick = { slideIdx = (slideIdx + 1) % slides.size })
                        Spacer(Modifier.width(8.dp))
                        PaneTextBox(newSlideTitle, { newSlideTitle = it }, placeholder = "New slide title…", modifier = Modifier.weight(1f))
                        PaneTextButton("+ Add Slide", onClick = {
                            if (newSlideTitle.isNotBlank()) {
                                slides.add(newSlideTitle.trim() to "Created offline in PaneSlides.")
                                slideIdx = slides.lastIndex
                                newSlideTitle = ""
                            }
                        })
                    }
                }
            }
        }
    }
}

// SNIPPING TOOL (captures a virtual snip summary into C:/Pictures with annotation note)
class SnippingToolApp(private val vfs: VirtualFileSystem) : PaneApp {
    override val id = "snipping_tool"
    override val title = "Snipping Tool"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Snipping, size = 20.dp) }
    override val defaultSize = DpSize(520.dp, 360.dp)
    override val minimumSize = DpSize(340.dp, 240.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var mode by remember { mutableIntStateOf(0) }
        var note by remember { mutableStateOf("Desktop region capture note") }
        var snipCount by remember { mutableIntStateOf(0) }
        var status by remember { mutableStateOf("Ready: Choose region or fullscreen snip.") }

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PaneTabStrip(listOf("Region", "Window", "Fullscreen"), mode, { mode = it })
                PaneTextButton("New Snip", variant = PaneButtonVariant.Accent, onClick = {
                    snipCount++
                    val modeName = listOf("Region", "Window", "Fullscreen")[mode]
                    val fileName = "Snip_${snipCount}_$modeName.txt"
                    vfs.createOrUpdateFile("C:/Pictures", fileName, "PaneOS $modeName Snip #$snipCount\n$note")
                    status = "Saved $fileName to C:/Pictures"
                })
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.button)
                    .background(colors.cardSecondary)
                    .border(1.dp, colors.accent.copy(alpha = 0.5f), PaneTokens.Shapes.button)
                    .padding(PaneTokens.Spacing.md),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaneIconView(PaneIcon.Snipping, size = 36.dp)
                    Text(status, style = PaneTheme.typography.bodySemibold, textAlign = TextAlign.Center)
                    Text("Snips are saved locally in C:/Pictures inside PaneOS.", style = PaneTheme.typography.caption, color = colors.textSecondary)
                }
            }
            PaneTextBox(note, { note = it }, placeholder = "Annotation note for snip…", modifier = Modifier.fillMaxWidth())
        }
    }
}

// 4. BROWSER (with real WebView when online: tabs, back/forward, downloads, install as app)
private data class BrowserTabState(
    val id: Int,
    val title: String = "New Tab",
    val url: String = "https://example.com",
    val pendingLoadUrl: String? = "https://example.com",
    val loadTrigger: Int = 1,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

class WebSitePaneApp(
    override val id: String,
    override val title: String,
    val startUrl: String,
    accentHex: Long = 0xFF0078D4L
) : PaneApp {
    private val badgeColor = Color(accentHex)
    override val icon: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(PaneTokens.Shapes.button)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title.take(1).uppercase(),
                style = PaneTheme.typography.caption,
                color = Color.White
            )
        }
    }
    override val defaultSize = DpSize(760.dp, 460.dp)
    override val minimumSize = DpSize(400.dp, 280.dp)

    @SuppressLint("SetJavaScriptEnabled")
    override val content: @Composable (String) -> Unit = {
        var webViewRef by remember { mutableStateOf<WebView?>(null) }
        var currentUrl by remember { mutableStateOf(startUrl) }
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaneTextButton("←", onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() })
                PaneTextButton("↻", onClick = { webViewRef?.reload() })
                Text(currentUrl, style = PaneTheme.typography.caption, color = PaneTheme.colors.textSecondary, modifier = Modifier.weight(1f), maxLines = 1)
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                            }
                        }
                        loadUrl(startUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}

class BrowserApp(
    private val vfs: VirtualFileSystem,
    private val onInstallWebApp: (name: String, url: String) -> Unit = { _, _ -> },
    private val onOpenDownloads: () -> Unit = {}
) : PaneApp {
    override val id = "browser"
    override val title = "PaneChrome"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Browser, size = 20.dp) }
    override val defaultSize = DpSize(820.dp, 480.dp)
    override val minimumSize = DpSize(440.dp, 300.dp)

    private var nextUrlOverride: String? = null
    fun openUrl(url: String) {
        nextUrlOverride = url
    }

    @SuppressLint("SetJavaScriptEnabled")
    override val content: @Composable (String) -> Unit = {
        val initial = nextUrlOverride?.also { nextUrlOverride = null } ?: "https://www.google.com"
        var nextTabId by remember { mutableIntStateOf(2) }
        val tabs = remember { mutableStateListOf(BrowserTabState(id = 1, title = "PaneChrome", url = initial, pendingLoadUrl = initial, loadTrigger = 1)) }
        var activeTabId by remember { mutableIntStateOf(1) }
        val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
        var address by remember(activeTabId, activeTab.url) { mutableStateOf(activeTab.url) }
        var desktopUa by remember { mutableStateOf(true) }
        var statusMsg by remember { mutableStateOf<String?>(null) }
        val webViews = remember { mutableMapOf<Int, WebView>() }
        val bookmarks = remember {
            listOf(
                "GitHub" to "https://github.com",
                "YouTube" to "https://www.youtube.com",
                "Google" to "https://www.google.com",
                "Wikipedia" to "https://wikipedia.org"
            )
        }
        val desktopUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

        fun updateTab(tabId: Int, block: (BrowserTabState) -> BrowserTabState) {
            val idx = tabs.indexOfFirst { it.id == tabId }
            if (idx >= 0) tabs[idx] = block(tabs[idx])
        }

        fun normalizeUrl(raw: String): String {
            val t = raw.trim()
            return when {
                t.startsWith("http://", true) || t.startsWith("https://", true) -> t
                t.contains('.') && !t.contains(' ') -> "https://$t"
                else -> "https://www.google.com/search?q=${Uri.encode(t)}"
            }
        }

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            // Tab strip + Desktop UA badge
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    val selected = tab.id == activeTab.id
                    Row(
                        modifier = Modifier
                            .clip(PaneTokens.Shapes.button)
                            .background(if (selected) PaneTheme.colors.accentSubtle else PaneTheme.colors.cardSecondary)
                            .border(1.dp, if (selected) PaneTheme.colors.accent else PaneTheme.colors.borderSubtle, PaneTokens.Shapes.button)
                            .clickable { activeTabId = tab.id }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(tab.title.take(18), style = PaneTheme.typography.caption, maxLines = 1)
                        if (tabs.size > 1) {
                            Text(
                                "×",
                                style = PaneTheme.typography.caption,
                                color = PaneTheme.colors.textSecondary,
                                modifier = Modifier.clickable {
                                    webViews.remove(tab.id)?.destroy()
                                    tabs.removeAll { it.id == tab.id }
                                    if (activeTabId == tab.id) activeTabId = tabs.first().id
                                }
                            )
                        }
                    }
                }
                PaneTextButton("+", onClick = {
                    val newId = nextTabId++
                    tabs.add(BrowserTabState(id = newId, title = "New Tab", url = "https://www.google.com", pendingLoadUrl = "https://www.google.com", loadTrigger = 1))
                    activeTabId = newId
                })
                Spacer(Modifier.weight(1f))
                PaneTextButton(
                    if (desktopUa) "Desktop UA" else "Mobile UA",
                    variant = if (desktopUa) PaneButtonVariant.Accent else PaneButtonVariant.Standard,
                    onClick = {
                        desktopUa = !desktopUa
                        webViews[activeTab.id]?.let { wv ->
                            wv.settings.userAgentString = if (desktopUa) desktopUserAgent else null
                            wv.reload()
                        }
                        statusMsg = if (desktopUa) "Switched to Desktop user-agent" else "Switched to Mobile user-agent"
                    }
                )
            }

            // Navigation & omnibox bar
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                PaneTextButton("←", enabled = activeTab.canGoBack, onClick = { webViews[activeTab.id]?.goBack() })
                PaneTextButton("→", enabled = activeTab.canGoForward, onClick = { webViews[activeTab.id]?.goForward() })
                PaneTextButton("↻", onClick = { webViews[activeTab.id]?.reload() })
                val isSecure = activeTab.url.startsWith("https://", ignoreCase = true)
                Box(
                    Modifier
                        .clip(PaneTokens.Shapes.button)
                        .background(PaneTheme.colors.cardSecondary)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (isSecure) "HTTPS" else "HTTP",
                        style = PaneTheme.typography.caption,
                        color = if (isSecure) PaneTheme.colors.success else PaneTheme.colors.warning
                    )
                }
                PaneTextBox(address, { address = it }, placeholder = "Search or enter URL…", modifier = Modifier.weight(1f))
                PaneTextButton("Go", variant = PaneButtonVariant.Accent, onClick = {
                    val target = normalizeUrl(address)
                    address = target
                    updateTab(activeTab.id) { it.copy(url = target, pendingLoadUrl = target, loadTrigger = it.loadTrigger + 1) }
                })
                PaneTextButton("Install app", onClick = {
                    val cleanName = activeTab.title.ifBlank { Uri.parse(activeTab.url).host ?: "Web App" }.take(20)
                    onInstallWebApp(cleanName, activeTab.url)
                    statusMsg = "Installed \"$cleanName\" as a PaneOS app!"
                })
                PaneTextButton("Save link", onClick = {
                    vfs.createOrUpdateFile("C:/Downloads", "Bookmark.url.txt", activeTab.url)
                    statusMsg = "Saved bookmark to C:/Downloads"
                })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                bookmarks.forEach { (label, bm) ->
                    PaneTextButton(label, onClick = {
                        address = bm
                        updateTab(activeTab.id) { it.copy(url = bm, pendingLoadUrl = bm, loadTrigger = it.loadTrigger + 1) }
                    })
                }
                PaneTextButton("Downloads", onClick = onOpenDownloads)
                statusMsg?.let { msg ->
                    Spacer(Modifier.weight(1f))
                    Text(msg, style = PaneTheme.typography.caption, color = PaneTheme.colors.accent, maxLines = 1)
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth().clip(PaneTokens.Shapes.button).border(1.dp, PaneTheme.colors.borderSubtle, PaneTokens.Shapes.button)) {
                val tabId = activeTab.id
                val trigger = activeTab.loadTrigger
                androidx.compose.runtime.key(tabId) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            tag = 0
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = desktopUa
                            settings.loadWithOverviewMode = desktopUa
                            settings.userAgentString = if (desktopUa) desktopUserAgent else null
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (view != null) {
                                        val finalUrl = url ?: view.url ?: return
                                        val host = runCatching { Uri.parse(finalUrl).host }.getOrNull() ?: "Page"
                                        updateTab(tabId) {
                                            it.copy(
                                                url = finalUrl,
                                                title = view.title?.ifBlank { host } ?: host,
                                                canGoBack = view.canGoBack(),
                                                canGoForward = view.canGoForward()
                                            )
                                        }
                                        if (activeTabId == tabId) address = finalUrl
                                    }
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        updateTab(tabId) { it.copy(title = title) }
                                    }
                                }
                            }
                            setDownloadListener { dlUrl, userAgent, contentDisposition, mimetype, _ ->
                                val fileName = URLUtil.guessFileName(dlUrl, contentDisposition, mimetype)
                                runCatching {
                                    val req = DownloadManager.Request(Uri.parse(dlUrl))
                                        .setTitle(fileName)
                                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                                    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                    dm.enqueue(req)
                                    vfs.createOrUpdateFile("C:/Downloads", "$fileName.url.txt", dlUrl)
                                    statusMsg = "Downloading $fileName"
                                }.onFailure {
                                    statusMsg = "Download failed: ${it.message}"
                                }
                            }
                            webViews[tabId] = this
                            val initialUrl = tabs.firstOrNull { it.id == tabId }?.pendingLoadUrl ?: "https://www.google.com"
                            tag = tabs.firstOrNull { it.id == tabId }?.loadTrigger ?: 1
                            loadUrl(initialUrl)
                        }
                    },
                    update = { webView ->
                        val tabState = tabs.firstOrNull { it.id == tabId } ?: return@AndroidView
                        val lastTrigger = (webView.tag as? Int) ?: 0
                        if (trigger != lastTrigger && tabState.pendingLoadUrl != null) {
                            webView.tag = trigger
                            webView.loadUrl(tabState.pendingLoadUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                }
            }
        }
    }
}

// 5. MEDIA, STORE, CHAT ASSISTANT & EVERYDAY
class EverydaySuiteApp(
    private val vfs: VirtualFileSystem,
    private val onOpenAppById: (String) -> Unit,
    private val onOpenSettings: () -> Unit
) : PaneApp {
    override val id = "chat_helper"
    override val title = "PaneOS Assistant & Everyday"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.ChatHelper, size = 20.dp) }
    override val defaultSize = DpSize(580.dp, 400.dp)
    override val minimumSize = DpSize(380.dp, 280.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var tab by remember { mutableIntStateOf(0) }
        var prompt by remember { mutableStateOf("") }
        val messages = remember {
            mutableStateListOf("Assistant (Offline rule-based helper — not AI): Type 'open notepad', 'open settings', 'open calculator', or 'open games'.")
        }
        val installedOptional = remember { mutableStateListOf("Solitaire", "2048", "Minesweeper", "Snake") }

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            PaneTabStrip(listOf("Assistant", "Store", "Mail & To-do", "Weather & Maps"), tab, { tab = it })
            when (tab) {
                0 -> {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        messages.forEach { Text(it, style = PaneTheme.typography.body) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaneTextBox(prompt, { prompt = it }, placeholder = "Ask to open an app or setting…", modifier = Modifier.weight(1f))
                        PaneTextButton("Send", variant = PaneButtonVariant.Accent, onClick = {
                            val q = prompt.lowercase()
                            messages.add("You: $prompt")
                            when {
                                "notepad" in q -> { onOpenAppById("notepad"); messages.add("Opened Notepad.") }
                                "calc" in q -> { onOpenAppById("calculator"); messages.add("Opened Calculator.") }
                                "setting" in q -> { onOpenSettings(); messages.add("Opened Settings.") }
                                "game" in q -> { onOpenAppById("games"); messages.add("Opened Games.") }
                                "paint" in q -> { onOpenAppById("paint"); messages.add("Opened Paint.") }
                                else -> messages.add("Rule-based helper (not AI): Try 'open notepad', 'open calculator', 'open settings', or 'open games'.")
                            }
                            prompt = ""
                        })
                    }
                }
                1 -> {
                    Text("PaneOS Store (Offline optional apps)", style = PaneTheme.typography.bodySemibold)
                    listOf("Solitaire", "2048", "Minesweeper", "Snake", "Media Player").forEach { item ->
                        val installed = item in installedOptional
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item, style = PaneTheme.typography.body)
                            PaneTextButton(if (installed) "Uninstall" else "Install", onClick = {
                                if (installed) installedOptional.remove(item) else installedOptional.add(item)
                            })
                        }
                    }
                }
                2 -> {
                    Text("Mail (Local sample): Welcome to PaneOS 26H2!", style = PaneTheme.typography.body)
                    Text("To-do: Explore File Explorer · Try Snap Layouts · Play 2048", style = PaneTheme.typography.body, color = colors.textSecondary)
                }
                3 -> {
                    Text("Weather (Sample): 26°C · Clear skies", style = PaneTheme.typography.bodySemibold)
                    Text("Maps (Static offline preview): PaneOS Campus · 0 km", style = PaneTheme.typography.body, color = colors.textSecondary)
                }
            }
        }
    }
}

// 6. GAMES HUB (Snake, 2048, Minesweeper, Solitaire)
class GamesHubApp : PaneApp {
    override val id = "games"
    override val title = "Games"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Games, size = 20.dp) }
    override val defaultSize = DpSize(540.dp, 460.dp)
    override val minimumSize = DpSize(380.dp, 360.dp)

    override val content: @Composable (String) -> Unit = {
        var tab by remember { mutableIntStateOf(0) }
        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            PaneTabStrip(listOf("2048", "Snake", "Minesweeper", "Solitaire"), tab, { tab = it })
            when (tab) {
                0 -> Game2048View()
                1 -> SnakeGameView()
                2 -> MinesweeperView()
                3 -> MiniSolitaireView()
            }
        }
    }
}

@Composable
private fun Game2048View() {
    val colors = PaneTheme.colors
    var board by remember { mutableStateOf(List(4) { MutableList(4) { 0 } }.also { it[0][0] = 2; it[1][2] = 2 }.map { it.toList() }) }

    fun spawn(b: List<List<Int>>): List<List<Int>> {
        val empties = mutableListOf<Pair<Int, Int>>()
        for (r in 0..3) for (c in 0..3) if (b[r][c] == 0) empties.add(r to c)
        if (empties.isEmpty()) return b
        val (r, c) = empties.random()
        return b.mapIndexed { ri, row -> row.mapIndexed { ci, v -> if (ri == r && ci == c) 2 else v } }
    }

    fun slideLeft(row: List<Int>): List<Int> {
        val nonZero = row.filter { it != 0 }.toMutableList()
        val merged = mutableListOf<Int>()
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                merged.add(nonZero[i] * 2)
                i += 2
            } else {
                merged.add(nonZero[i])
                i++
            }
        }
        while (merged.size < 4) merged.add(0)
        return merged
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            board.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { v ->
                        Box(
                            Modifier.size(56.dp).clip(PaneTokens.Shapes.button).background(if (v == 0) colors.cardSecondary else colors.accent.copy(alpha = 0.25f)).border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (v == 0) "" else v.toString(), style = PaneTheme.typography.subtitle)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaneTextButton("←", onClick = { board = spawn(board.map { slideLeft(it) }) })
            PaneTextButton("→", onClick = { board = spawn(board.map { slideLeft(it.reversed()).reversed() }) })
            PaneTextButton("↑", onClick = {
                val cols = (0..3).map { c -> slideLeft((0..3).map { r -> board[r][c] }) }
                board = spawn((0..3).map { r -> (0..3).map { c -> cols[c][r] } })
            })
            PaneTextButton("↓", onClick = {
                val cols = (0..3).map { c -> slideLeft((0..3).map { r -> board[r][c] }.reversed()).reversed() }
                board = spawn((0..3).map { r -> (0..3).map { c -> cols[c][r] } })
            })
            PaneTextButton("Reset", onClick = { board = List(4) { List(4) { 0 } }.let(::spawn).let(::spawn) })
        }
    }
}

@Composable
private fun SnakeGameView() {
    var snake by remember { mutableStateOf(listOf(5 to 5, 4 to 5, 3 to 5)) }
    var food by remember { mutableStateOf(10 to 6) }
    var dir by remember { mutableStateOf(1 to 0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(alive) {
        while (alive) {
            delay(220)
            val head = snake.first()
            val next = (head.first + dir.first) to (head.second + dir.second)
            if (next.first !in 0..15 || next.second !in 0..11 || next in snake) {
                alive = false
            } else {
                val grew = next == food
                snake = listOf(next) + if (grew) snake else snake.dropLast(1)
                if (grew) food = Random.nextInt(16) to Random.nextInt(12)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Canvas(Modifier.size(320.dp, 240.dp).background(Color(0xFF121820)).border(1.dp, PaneTheme.colors.borderStrong)) {
            val cw = size.width / 16f
            val ch = size.height / 12f
            drawRect(Color(0xFFE11D48), Offset(food.first * cw, food.second * ch), Size(cw, ch))
            snake.forEachIndexed { idx, (x, y) ->
                drawRect(if (idx == 0) Color(0xFF38BDF8) else Color(0xFF0284C7), Offset(x * cw, y * ch), Size(cw - 1f, ch - 1f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaneTextButton("←", onClick = { dir = -1 to 0 })
            PaneTextButton("↑", onClick = { dir = 0 to -1 })
            PaneTextButton("↓", onClick = { dir = 0 to 1 })
            PaneTextButton("→", onClick = { dir = 1 to 0 })
            PaneTextButton(if (alive) "Score: ${snake.size - 3}" else "Restart", variant = PaneButtonVariant.Accent, onClick = {
                snake = listOf(5 to 5, 4 to 5, 3 to 5); dir = 1 to 0; alive = true
            })
        }
    }
}

@Composable
private fun MinesweeperView() {
    val mines = remember { mutableStateOf(setOf(2, 7, 11, 19, 23)) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    var hitMine by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        for (r in 0..4) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0..4) {
                    val idx = r * 5 + c
                    val isRev = idx in revealed
                    val isMine = idx in mines.value
                    Box(
                        Modifier.size(44.dp).clip(PaneTokens.Shapes.button)
                            .background(if (isRev) PaneTheme.colors.cardBackground else PaneTheme.colors.controlRest)
                            .border(1.dp, PaneTheme.colors.borderSubtle, PaneTokens.Shapes.button)
                            .clickable(enabled = !hitMine) {
                                revealed = revealed + idx
                                if (isMine) hitMine = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val label = when {
                            !isRev -> ""
                            isMine -> "✸"
                            else -> "·"
                        }
                        Text(label, style = PaneTheme.typography.bodySemibold, color = if (isMine && isRev) PaneTheme.colors.danger else PaneTheme.colors.textPrimary)
                    }
                }
            }
        }
        PaneTextButton(if (hitMine) "Boom! Reset" else "Reset", variant = PaneButtonVariant.Accent, onClick = {
            revealed = emptySet(); hitMine = false
        })
    }
}

@Composable
private fun MiniSolitaireView() {
    var deck by remember { mutableStateOf((1..13).shuffled()) }
    var foundation by remember { mutableIntStateOf(0) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Mini Solitaire · Foundation: $foundation / 13", style = PaneTheme.typography.bodySemibold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PaneTextButton("Draw (${deck.size})", onClick = {
                if (deck.isNotEmpty()) {
                    val top = deck.first()
                    if (top == foundation + 1) {
                        foundation++
                        deck = deck.drop(1)
                    } else {
                        deck = deck.drop(1) + top
                    }
                }
            })
            PaneTextButton("New deal", variant = PaneButtonVariant.Accent, onClick = {
                deck = (1..13).shuffled(); foundation = 0
            })
        }
        Text("Current card: ${deck.firstOrNull() ?: "Won!"} (Goal: ${foundation + 1})", style = PaneTheme.typography.subtitle, textAlign = TextAlign.Center)
    }
}
