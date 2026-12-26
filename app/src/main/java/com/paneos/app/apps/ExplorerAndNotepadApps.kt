package com.paneos.app.apps

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paneos.app.filesystem.PhoneSafItem
import com.paneos.app.filesystem.VirtualFileSystem
import com.paneos.app.filesystem.VirtualNode
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneDialog
import com.paneos.app.theme.components.PaneScreenState
import com.paneos.app.theme.components.PaneStateOverlay
import com.paneos.app.theme.components.PaneTabStrip
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle

class FileExplorerApp(
    private val vfs: VirtualFileSystem,
    private val onRequestPickPhoneFolder: () -> Unit,
    private val onRequestPickPhoneFile: () -> Unit,
    private val onOpenVirtualFile: (VirtualNode) -> Unit,
    private val onOpenPhoneItem: (PhoneSafItem) -> Unit
) : PaneApp {
    override val id = "explorer"
    override val title = "File Explorer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Explorer, size = 20.dp) }
    override val defaultSize = DpSize(760.dp, 440.dp)
    override val minimumSize = DpSize(460.dp, 300.dp)

    override val content: @Composable (String) -> Unit = {
        FileExplorerContent(vfs, onRequestPickPhoneFolder, onRequestPickPhoneFile, onOpenVirtualFile, onOpenPhoneItem)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FileExplorerContent(
    vfs: VirtualFileSystem,
    onRequestPickPhoneFolder: () -> Unit,
    onRequestPickPhoneFile: () -> Unit,
    onOpenVirtualFile: (VirtualNode) -> Unit,
    onOpenPhoneItem: (PhoneSafItem) -> Unit
) {
    val colors = PaneTheme.colors
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf("Home") }
    val history = remember { mutableStateListOf("Home") }
    var historyIdx by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(true) }
    var selectedNode by remember { mutableStateOf<VirtualNode?>(null) }
    var clipboardNode by remember { mutableStateOf<VirtualNode?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("New folder") }
    var selectedSafFolderUri by remember { mutableStateOf<Uri?>(null) }
    var confirmDeletePhoneItem by remember { mutableStateOf<PhoneSafItem?>(null) }

    fun navigateTo(path: String) {
        selectedSafFolderUri = null
        currentPath = path
        selectedNode = null
        if (historyIdx < history.lastIndex) {
            history.subList(historyIdx + 1, history.size).clear()
        }
        history.add(path)
        historyIdx = history.lastIndex
    }

    Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm)) {
        // Navigation + Address breadcrumbs + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) {
            PaneTextButton("←", enabled = historyIdx > 0, onClick = {
                historyIdx--
                currentPath = history[historyIdx]
            })
            PaneTextButton("→", enabled = historyIdx < history.lastIndex, onClick = {
                historyIdx++
                currentPath = history[historyIdx]
            })
            PaneTextButton("↑", enabled = currentPath != "Home" && currentPath != "C:", onClick = {
                val parent = currentPath.substringBeforeLast('/', "Home")
                navigateTo(if (parent.isBlank()) "Home" else parent)
            })
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(PaneTokens.Sizes.controlHeight)
                    .clip(PaneTokens.Shapes.input)
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.input)
                    .padding(horizontal = PaneTokens.Spacing.sm),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (selectedSafFolderUri != null) "This phone › Selected folder" else currentPath,
                    style = PaneTheme.typography.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PaneTextBox(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search folder…",
                modifier = Modifier.width(160.dp)
            )
        }

        Spacer(modifier = Modifier.height(PaneTokens.Spacing.sm))

        // Command bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPath.startsWith("C:")) {
                PaneTextButton("+ Folder", onClick = { showNewFolderDialog = true })
                PaneTextButton("+ File", onClick = {
                    vfs.createOrUpdateFile(currentPath, "Document ${vfs.listChildren(currentPath).size + 1}.txt", "")
                })
                PaneTextButton("Copy", enabled = selectedNode != null, onClick = { clipboardNode = selectedNode })
                PaneTextButton("Paste", enabled = clipboardNode != null, onClick = {
                    clipboardNode?.let { vfs.copyNode(it.id, currentPath) }
                })
                PaneTextButton("Zip", enabled = selectedNode?.isDirectory == false, onClick = {
                    selectedNode?.let { vfs.zipFile(it.id) }
                })
                PaneTextButton("Delete", enabled = selectedNode != null, variant = PaneButtonVariant.Danger, onClick = {
                    selectedNode?.let {
                        vfs.moveToTrash(it.id)
                        selectedNode = null
                    }
                })
            } else if (currentPath == "This phone") {
                PaneTextButton("Add folder", onClick = onRequestPickPhoneFolder, variant = PaneButtonVariant.Accent)
                PaneTextButton("Open file", onClick = onRequestPickPhoneFile)
            }
            Spacer(modifier = Modifier.weight(1f))
            PaneTextButton(if (isGridView) "Details" else "Grid", onClick = { isGridView = !isGridView })
        }

        Spacer(modifier = Modifier.height(PaneTokens.Spacing.sm))

        // Main split: Sidebar + Content + Preview pane
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            // Left sidebar
            Column(
                modifier = Modifier
                    .width(156.dp)
                    .fillMaxHeight()
                    .clip(PaneTokens.Shapes.button)
                    .background(colors.cardSecondary)
                    .padding(PaneTokens.Spacing.xs)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SidebarEntry("Home", PaneIcon.Start, currentPath == "Home") { navigateTo("Home") }
                SidebarEntry("This phone", PaneIcon.ThisPc, currentPath == "This phone") { navigateTo("This phone") }
                SidebarEntry("Drive C:", PaneIcon.Folder, currentPath == "C:") { navigateTo("C:") }
                vfs.favourites.forEach { fav ->
                    SidebarEntry(fav.substringAfterLast('/'), PaneIcon.Folder, currentPath == fav) { navigateTo(fav) }
                }
            }

            // Center file list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(PaneTokens.Shapes.button)
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                    .padding(PaneTokens.Spacing.sm)
            ) {
                when {
                    currentPath == "This phone" -> {
                        if (selectedSafFolderUri != null) {
                            val safItems = remember(selectedSafFolderUri) { vfs.listSafChildren(selectedSafFolderUri!!) }
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PaneTextButton("← All phone folders", onClick = { selectedSafFolderUri = null })
                                if (safItems.isEmpty()) {
                                    Text("This folder is empty.", style = PaneTheme.typography.body, color = colors.textSecondary)
                                } else {
                                    safItems.forEach { item ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(PaneTokens.Shapes.listHighlight)
                                                .clickable { onOpenPhoneItem(item) }
                                                .padding(PaneTokens.Spacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                PaneIconView(if (item.isDirectory) PaneIcon.Folder else PaneIcon.TextFile, size = 18.dp)
                                                Text(item.name, style = PaneTheme.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                PaneTextButton("Open externally", onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                                                            setDataAndType(item.uri, item.mimeType)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        })
                                                    }
                                                })
                                                PaneTextButton("Delete", variant = PaneButtonVariant.Danger, onClick = { confirmDeletePhoneItem = item })
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (vfs.phoneFolders.isEmpty()) {
                            PaneStateOverlay(
                                state = PaneScreenState.Empty(
                                    title = "No phone folders linked",
                                    nextStep = "Tap Add folder to pick a real folder from your phone using Android's system picker.",
                                    actionLabel = "Add folder"
                                ),
                                onAction = onRequestPickPhoneFolder
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                                vfs.phoneFolders.forEach { folder ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(PaneTokens.Shapes.listHighlight)
                                            .clickable { selectedSafFolderUri = Uri.parse(folder.uriString) }
                                            .padding(PaneTokens.Spacing.sm),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            PaneIconView(PaneIcon.Folder, size = 20.dp)
                                            Text(folder.displayName, style = PaneTheme.typography.body)
                                        }
                                        PaneTextButton("Remove access", onClick = { vfs.removePhoneFolder(folder.uriString) })
                                    }
                                }
                            }
                        }
                    }
                    currentPath == "Home" -> {
                        val items = vfs.recentFiles()
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                            Text("Quick access", style = PaneTheme.typography.bodySemibold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                vfs.favourites.forEach { fav ->
                                    PaneTextButton(fav.substringAfterLast('/'), onClick = { navigateTo(fav) })
                                }
                            }
                            Text("Recent files", style = PaneTheme.typography.bodySemibold)
                            items.take(10).forEach { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(PaneTokens.Shapes.listHighlight)
                                        .clickable { onOpenVirtualFile(file) }
                                        .padding(PaneTokens.Spacing.xs),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PaneIconView(PaneIcon.TextFile, size = 18.dp)
                                    Text(file.name, style = PaneTheme.typography.body)
                                    Spacer(Modifier.weight(1f))
                                    Text(file.parentPath, style = PaneTheme.typography.caption, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                    else -> {
                        val children = vfs.listChildren(currentPath).filter {
                            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
                        }
                        if (children.isEmpty()) {
                            PaneStateOverlay(
                                state = PaneScreenState.Empty(
                                    title = "This folder is empty",
                                    nextStep = "Use + Folder or + File above to create something here."
                                )
                            )
                        } else if (isGridView) {
                            FlowRow(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                children.forEach { node ->
                                    val isSel = selectedNode?.id == node.id
                                    Column(
                                        modifier = Modifier
                                            .size(92.dp, 84.dp)
                                            .clip(PaneTokens.Shapes.button)
                                            .background(if (isSel) colors.accentSubtle else colors.cardSecondary)
                                            .clickable {
                                                if (isSel) {
                                                    if (node.isDirectory) navigateTo(node.fullPath) else onOpenVirtualFile(node)
                                                } else {
                                                    selectedNode = node
                                                }
                                            }
                                            .padding(PaneTokens.Spacing.xs),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        PaneIconView(if (node.isDirectory) PaneIcon.Folder else PaneIcon.TextFile, size = 28.dp)
                                        Text(node.name, style = PaneTheme.typography.caption, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        } else {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                children.forEach { node ->
                                    val isSel = selectedNode?.id == node.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(PaneTokens.Shapes.listHighlight)
                                            .background(if (isSel) colors.accentSubtle else colors.cardBackground)
                                            .clickable {
                                                if (isSel) {
                                                    if (node.isDirectory) navigateTo(node.fullPath) else onOpenVirtualFile(node)
                                                } else {
                                                    selectedNode = node
                                                }
                                            }
                                            .padding(PaneTokens.Spacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            PaneIconView(if (node.isDirectory) PaneIcon.Folder else PaneIcon.TextFile, size = 16.dp)
                                            Text(node.name, style = PaneTheme.typography.body)
                                        }
                                        Text(if (node.isDirectory) "Folder" else "${node.content.length} B", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preview pane
            selectedNode?.let { node ->
                Column(
                    modifier = Modifier
                        .width(170.dp)
                        .fillMaxHeight()
                        .clip(PaneTokens.Shapes.button)
                        .background(colors.cardSecondary)
                        .padding(PaneTokens.Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
                ) {
                    Text("Preview", style = PaneTheme.typography.bodySemibold)
                    Text(node.name, style = PaneTheme.typography.caption, color = colors.accent)
                    Text(if (node.isDirectory) "Folder" else "${node.content.length} bytes", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    if (!node.isDirectory) {
                        Text(node.content.take(240), style = PaneTheme.typography.caption, color = colors.textSecondary)
                        PaneTextButton("Open", onClick = { onOpenVirtualFile(node) }, variant = PaneButtonVariant.Accent)
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        PaneDialog(
            title = "New folder",
            onDismissRequest = { showNewFolderDialog = false },
            actions = {
                PaneTextButton("Cancel", onClick = { showNewFolderDialog = false })
                PaneTextButton("Create", variant = PaneButtonVariant.Accent, onClick = {
                    vfs.createFolder(currentPath, newFolderName)
                    showNewFolderDialog = false
                })
            }
        ) {
            PaneTextBox(value = newFolderName, onValueChange = { newFolderName = it }, placeholder = "Folder name")
        }
    }

    confirmDeletePhoneItem?.let { item ->
        PaneDialog(
            title = "Delete real phone file permanently?",
            onDismissRequest = { confirmDeletePhoneItem = null },
            actions = {
                PaneTextButton("Cancel", onClick = { confirmDeletePhoneItem = null })
                PaneTextButton("Delete permanently", variant = PaneButtonVariant.Danger, onClick = {
                    runCatching { android.provider.DocumentsContract.deleteDocument(context.contentResolver, item.uri) }
                    confirmDeletePhoneItem = null
                })
            }
        ) {
            Text(
                text = "Phone files skip the Recycle Bin and cannot be restored. Permanently delete \"${item.name}\"?",
                style = PaneTheme.typography.body,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SidebarEntry(label: String, icon: PaneIcon, selected: Boolean, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PaneTokens.Shapes.listHighlight)
            .background(if (selected) colors.accentSubtle else colors.cardSecondary)
            .clickable(onClick = onClick)
            .padding(horizontal = PaneTokens.Spacing.sm, vertical = PaneTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
    ) {
        PaneIconView(icon, size = 16.dp)
        Text(label, style = PaneTheme.typography.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

class RecycleBinApp(private val vfs: VirtualFileSystem) : PaneApp {
    override val id = "recycle_bin"
    override val title = "Recycle Bin"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.RecycleBin, size = 20.dp) }
    override val defaultSize = DpSize(560.dp, 360.dp)
    override val minimumSize = DpSize(360.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        val trashed = vfs.listTrashed()
        var showEmptyConfirm by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.lg)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recycle Bin (${trashed.size})", style = PaneTheme.typography.subtitle)
                PaneTextButton(
                    text = "Empty Recycle Bin",
                    enabled = trashed.isNotEmpty(),
                    variant = PaneButtonVariant.Danger,
                    onClick = { showEmptyConfirm = true }
                )
            }
            Spacer(Modifier.height(PaneTokens.Spacing.md))

            if (trashed.isEmpty()) {
                PaneStateOverlay(
                    state = PaneScreenState.Empty(
                        title = "Recycle Bin is empty",
                        nextStep = "Deleted virtual files appear here so you can restore them."
                    )
                )
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    trashed.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PaneTokens.Shapes.button)
                                .background(colors.cardBackground)
                                .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                                .padding(PaneTokens.Spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = PaneTheme.typography.bodySemibold)
                                Text("From: ${item.originalParentPath ?: "C:"}", style = PaneTheme.typography.caption, color = colors.textSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                                PaneTextButton("Restore", variant = PaneButtonVariant.Accent, onClick = { vfs.restoreFromTrash(item.id) })
                                PaneTextButton("Delete", variant = PaneButtonVariant.Danger, onClick = { vfs.deletePermanently(item.id) })
                            }
                        }
                    }
                }
            }
        }

        if (showEmptyConfirm) {
            PaneDialog(
                title = "Empty Recycle Bin?",
                onDismissRequest = { showEmptyConfirm = false },
                actions = {
                    PaneTextButton("Cancel", onClick = { showEmptyConfirm = false })
                    PaneTextButton("Empty", variant = PaneButtonVariant.Danger, onClick = {
                        vfs.emptyTrash()
                        showEmptyConfirm = false
                    })
                }
            ) {
                Text("All ${trashed.size} items in the Recycle Bin will be permanently deleted.", style = PaneTheme.typography.body)
            }
        }
    }
}

private data class NotepadTab(
    val title: String,
    val path: String?,
    val text: String,
    val dirty: Boolean = false
)

class NotepadApp(private val vfs: VirtualFileSystem) : PaneApp {
    override val id = "notepad"
    override val title = "Notepad"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Notepad, size = 20.dp) }
    override val defaultSize = DpSize(620.dp, 400.dp)
    override val minimumSize = DpSize(380.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        val tabs = remember {
            mutableStateListOf(
                NotepadTab("Untitled.txt", null, "Start typing in PaneOS Notepad…\nUse Save to store directly into C:/Documents.")
            )
        }
        var activeIdx by remember { mutableIntStateOf(0) }
        var wordWrap by remember { mutableStateOf(true) }
        var fontSizeSp by remember { mutableIntStateOf(14) }
        var showFind by remember { mutableStateOf(false) }
        var findQuery by remember { mutableStateOf("") }
        var replaceQuery by remember { mutableStateOf("") }
        var showSaveAs by remember { mutableStateOf(false) }
        var saveFileName by remember { mutableStateOf("Note.txt") }

        val current = tabs[activeIdx.coerceIn(0, tabs.lastIndex)]

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm)) {
            // Tabs + New tab
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                PaneTabStrip(
                    tabs = tabs.map { if (it.dirty) "${it.title} *" else it.title },
                    selectedIndex = activeIdx,
                    onTabSelected = { activeIdx = it },
                    modifier = Modifier.weight(1f)
                )
                PaneTextButton("+", onClick = {
                    tabs.add(NotepadTab("Untitled ${tabs.size + 1}.txt", null, ""))
                    activeIdx = tabs.lastIndex
                })
            }

            Spacer(Modifier.height(PaneTokens.Spacing.xs))

            // Toolbar
            Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                PaneTextButton("Save", variant = PaneButtonVariant.Accent, onClick = {
                    if (current.path == null) {
                        saveFileName = current.title
                        showSaveAs = true
                    } else {
                        val parent = current.path.substringBeforeLast('/')
                        val name = current.path.substringAfterLast('/')
                        vfs.createOrUpdateFile(parent, name, current.text)
                        tabs[activeIdx] = current.copy(dirty = false)
                    }
                })
                PaneTextButton("Save as", onClick = {
                    saveFileName = current.title
                    showSaveAs = true
                })
                PaneTextButton("Find/Replace", onClick = { showFind = !showFind })
                PaneTextButton("A-", onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(10) })
                PaneTextButton("A+", onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(28) })
                PaneToggle(checked = wordWrap, onCheckedChange = { wordWrap = it }, label = "Wrap")
            }

            if (showFind) {
                Spacer(Modifier.height(PaneTokens.Spacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    PaneTextBox(value = findQuery, onValueChange = { findQuery = it }, placeholder = "Find…", modifier = Modifier.weight(1f))
                    PaneTextBox(value = replaceQuery, onValueChange = { replaceQuery = it }, placeholder = "Replace…", modifier = Modifier.weight(1f))
                    PaneTextButton("Replace all", onClick = {
                        if (findQuery.isNotEmpty()) {
                            tabs[activeIdx] = current.copy(text = current.text.replace(findQuery, replaceQuery), dirty = true)
                        }
                    })
                }
            }

            Spacer(Modifier.height(PaneTokens.Spacing.xs))

            // Editor
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.input)
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.input)
                    .padding(PaneTokens.Spacing.md)
                    .verticalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = current.text,
                    onValueChange = { tabs[activeIdx] = current.copy(text = it, dirty = true) },
                    textStyle = PaneTheme.typography.body.copy(color = colors.textPrimary, fontSize = fontSizeSp.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Status bar
            val lines = current.text.count { it == '\n' } + 1
            val words = current.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = PaneTokens.Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Lines: $lines · Words: $words · Chars: ${current.text.length}", style = PaneTheme.typography.caption, color = colors.textSecondary)
                Text("Zoom: ${(fontSizeSp * 100 / 14)}% · UTF-8", style = PaneTheme.typography.caption, color = colors.textSecondary)
            }
        }

        if (showSaveAs) {
            PaneDialog(
                title = "Save into C:/Documents",
                onDismissRequest = { showSaveAs = false },
                actions = {
                    PaneTextButton("Cancel", onClick = { showSaveAs = false })
                    PaneTextButton("Save", variant = PaneButtonVariant.Accent, onClick = {
                        val safeName = saveFileName.ifBlank { "Untitled.txt" }
                        val saved = vfs.createOrUpdateFile("C:/Documents", safeName, current.text)
                        tabs[activeIdx] = current.copy(title = saved.name, path = saved.fullPath, dirty = false)
                        showSaveAs = false
                    })
                }
            ) {
                PaneTextBox(value = saveFileName, onValueChange = { saveFileName = it }, placeholder = "File name")
            }
        }
    }
}
