package com.paneos.app.filesystem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Immutable
data class VirtualNode(
    val id: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val content: String = "",
    val mimeType: String = if (isDirectory) "inode/directory" else "text/plain",
    val modifiedAt: Long = System.currentTimeMillis(),
    val isTrashed: Boolean = false,
    val originalParentPath: String? = null
) {
    val fullPath: String
        get() = if (parentPath == "C:") "C:/$name" else "$parentPath/$name"
}

@Immutable
data class PhoneSafFolder(
    val uriString: String,
    val displayName: String
)

@Immutable
data class PhoneSafItem(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val isDirectory: Boolean,
    val sizeBytes: Long
)

@Stable
class VirtualFileSystem(private val context: Context) {
    val nodes = mutableStateListOf<VirtualNode>()
    val phoneFolders = mutableStateListOf<PhoneSafFolder>()
    val favourites = mutableStateListOf("C:/Desktop", "C:/Documents", "C:/Downloads", "C:/Pictures")

    private val storageFile = File(context.filesDir, "paneos_vfs.json")
    private val safPrefs = context.getSharedPreferences("paneos_saf", Context.MODE_PRIVATE)

    init {
        load()
        loadSafFolders()
    }

    private fun seedDefaults() {
        nodes.clear()
        val roots = listOf("Desktop", "Documents", "Downloads", "Pictures", "Music", "Videos")
        roots.forEach { folder ->
            nodes.add(VirtualNode(UUID.randomUUID().toString(), folder, "C:", true))
        }
        nodes.add(
            VirtualNode(
                id = UUID.randomUUID().toString(),
                name = "Welcome to PaneOS.txt",
                parentPath = "C:/Documents",
                isDirectory = false,
                content = "Welcome to PaneOS 26H2!\n\nAll apps share this virtual file system (C:).\nFiles saved in Notepad, Paint, or Browser appear here automatically."
            )
        )
        nodes.add(
            VirtualNode(
                id = UUID.randomUUID().toString(),
                name = "Notes.txt",
                parentPath = "C:/Desktop",
                isDirectory = false,
                content = "Tip: Press Volume Up to click, Volume Down to right-click, or switch to Direct Touch in Settings."
            )
        )
        save()
    }

    fun listChildren(path: String): List<VirtualNode> =
        nodes.filter { !it.isTrashed && it.parentPath == path }
            .sortedWith(compareByDescending<VirtualNode> { it.isDirectory }.thenBy { it.name.lowercase() })

    fun listTrashed(): List<VirtualNode> =
        nodes.filter { it.isTrashed }.sortedByDescending { it.modifiedAt }

    fun recentFiles(): List<VirtualNode> =
        nodes.filter { !it.isTrashed && !it.isDirectory }.sortedByDescending { it.modifiedAt }

    fun findNode(fullPath: String): VirtualNode? =
        nodes.firstOrNull { !it.isTrashed && it.fullPath == fullPath }

    fun createFolder(parentPath: String, name: String): VirtualNode {
        val unique = uniqueName(parentPath, name.ifBlank { "New folder" })
        val node = VirtualNode(UUID.randomUUID().toString(), unique, parentPath, true)
        nodes.add(node)
        save()
        return node
    }

    fun createOrUpdateFile(parentPath: String, name: String, content: String, mimeType: String = "text/plain"): VirtualNode {
        val existingIdx = nodes.indexOfFirst { !it.isTrashed && it.parentPath == parentPath && it.name == name && !it.isDirectory }
        val updated = if (existingIdx >= 0) {
            nodes[existingIdx].copy(content = content, mimeType = mimeType, modifiedAt = System.currentTimeMillis()).also {
                nodes[existingIdx] = it
            }
        } else {
            val node = VirtualNode(UUID.randomUUID().toString(), name, parentPath, false, content, mimeType)
            nodes.add(node)
            node
        }
        save()
        return updated
    }

    fun rename(id: String, newName: String) {
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0 || newName.isBlank()) return
        val old = nodes[idx]
        val oldPath = old.fullPath
        val updated = old.copy(name = newName.trim(), modifiedAt = System.currentTimeMillis())
        nodes[idx] = updated
        if (old.isDirectory) {
            val newPath = updated.fullPath
            for (i in nodes.indices) {
                if (nodes[i].parentPath == oldPath || nodes[i].parentPath.startsWith("$oldPath/")) {
                    nodes[i] = nodes[i].copy(parentPath = nodes[i].parentPath.replaceFirst(oldPath, newPath))
                }
            }
        }
        save()
    }

    fun copyNode(id: String, targetParentPath: String) {
        val src = nodes.firstOrNull { it.id == id } ?: return
        val name = uniqueName(targetParentPath, src.name)
        nodes.add(src.copy(id = UUID.randomUUID().toString(), name = name, parentPath = targetParentPath, modifiedAt = System.currentTimeMillis()))
        save()
    }

    fun moveNode(id: String, targetParentPath: String) {
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0) return
        val src = nodes[idx]
        val name = uniqueName(targetParentPath, src.name)
        nodes[idx] = src.copy(name = name, parentPath = targetParentPath, modifiedAt = System.currentTimeMillis())
        save()
    }

    fun moveToTrash(id: String) {
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0) return
        val node = nodes[idx]
        nodes[idx] = node.copy(isTrashed = true, originalParentPath = node.parentPath, modifiedAt = System.currentTimeMillis())
        save()
    }

    fun restoreFromTrash(id: String) {
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0) return
        val node = nodes[idx]
        val target = node.originalParentPath ?: "C:/Desktop"
        nodes[idx] = node.copy(isTrashed = false, originalParentPath = null, parentPath = target, modifiedAt = System.currentTimeMillis())
        save()
    }

    fun deletePermanently(id: String) {
        nodes.removeAll { it.id == id }
        save()
    }

    fun emptyTrash() {
        nodes.removeAll { it.isTrashed }
        save()
    }

    fun zipFile(id: String): VirtualNode? {
        val src = nodes.firstOrNull { it.id == id && !it.isDirectory } ?: return null
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(src.name))
            zos.write(src.content.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        val encoded = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
        return createOrUpdateFile(src.parentPath, "${src.name}.zip", encoded, "application/zip")
    }

    fun unzipFile(id: String): Int {
        val src = nodes.firstOrNull { it.id == id && it.name.endsWith(".zip") } ?: return 0
        val bytes = runCatching { android.util.Base64.decode(src.content, android.util.Base64.DEFAULT) }.getOrNull() ?: return 0
        var count = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val text = zis.readBytes().toString(Charsets.UTF_8)
                    createOrUpdateFile(src.parentPath, entry.name.substringAfterLast('/'), text)
                    count++
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return count
    }

    private fun uniqueName(parentPath: String, base: String): String {
        val existing = nodes.filter { !it.isTrashed && it.parentPath == parentPath }.map { it.name }.toSet()
        if (base !in existing) return base
        var n = 2
        while ("$base ($n)" in existing) n++
        return "$base ($n)"
    }

    fun addPhoneFolder(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val name = uri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Phone folder" } ?: "Phone folder"
        if (phoneFolders.none { it.uriString == uri.toString() }) {
            phoneFolders.add(PhoneSafFolder(uri.toString(), name))
            saveSafFolders()
        }
    }

    fun removePhoneFolder(uriString: String) {
        phoneFolders.removeAll { it.uriString == uriString }
        saveSafFolders()
    }

    fun listSafChildren(treeUri: Uri): List<PhoneSafItem> {
        val result = mutableListOf<PhoneSafItem>()
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    val name = cursor.getString(1) ?: "Unnamed"
                    val mime = cursor.getString(2) ?: "application/octet-stream"
                    val size = cursor.getLong(3)
                    val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    result.add(
                        PhoneSafItem(
                            uri = itemUri,
                            name = name,
                            mimeType = mime,
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            sizeBytes = size
                        )
                    )
                }
            }
        }
        return result
    }

    private fun saveSafFolders() {
        val arr = JSONArray()
        phoneFolders.forEach {
            arr.put(JSONObject().put("uri", it.uriString).put("name", it.displayName))
        }
        safPrefs.edit().putString("folders", arr.toString()).apply()
    }

    private fun loadSafFolders() {
        val raw = safPrefs.getString("folders", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            phoneFolders.clear()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                phoneFolders.add(PhoneSafFolder(o.getString("uri"), o.getString("name")))
            }
        }
    }

    fun resetToDefault() {
        seedDefaults()
    }

    private fun save() {
        val arr = JSONArray()
        nodes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("name", n.name)
                put("parentPath", n.parentPath)
                put("isDirectory", n.isDirectory)
                put("content", n.content)
                put("mimeType", n.mimeType)
                put("modifiedAt", n.modifiedAt)
                put("isTrashed", n.isTrashed)
                if (n.originalParentPath != null) put("originalParentPath", n.originalParentPath)
            })
        }
        storageFile.writeText(arr.toString())
    }

    private fun load() {
        if (!storageFile.exists()) {
            seedDefaults()
            return
        }
        runCatching {
            val arr = JSONArray(storageFile.readText())
            nodes.clear()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                nodes.add(
                    VirtualNode(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        parentPath = o.getString("parentPath"),
                        isDirectory = o.getBoolean("isDirectory"),
                        content = o.optString("content", ""),
                        mimeType = o.optString("mimeType", "text/plain"),
                        modifiedAt = o.optLong("modifiedAt", System.currentTimeMillis()),
                        isTrashed = o.optBoolean("isTrashed", false),
                        originalParentPath = if (o.has("originalParentPath")) o.getString("originalParentPath") else null
                    )
                )
            }
        }.onFailure { seedDefaults() }
    }
}
