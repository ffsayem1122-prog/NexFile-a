package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class FileRepository(private val context: Context) {

    val workspaceRoot: File = File(context.filesDir, "NexFileO").apply { mkdirs() }
    val vaultRoot: File = File(context.filesDir, ".SafeVault").apply { mkdirs() }
    val receivedRoot: File = File(context.filesDir, "Received").apply { mkdirs() }

    private val starredPrefs = context.getSharedPreferences("StarredMedia", Context.MODE_PRIVATE)
    private val appPrefs = context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
    private val resumePrefs = context.getSharedPreferences("VideoResumePrefs", Context.MODE_PRIVATE)
    private val playerPrefs = context.getSharedPreferences("PlayerThemePrefs", Context.MODE_PRIVATE)
    private val safPrefs = context.getSharedPreferences("SafFolderPrefs", Context.MODE_PRIVATE)

    private val thumbnailCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    init {
        // Ensure standard NexFileO subdirectories exist in app-private workspace
        listOf("Videos", "Audio", "Images", "Downloads", "Documents").forEach {
            File(workspaceRoot, it).mkdirs()
        }
    }

    // ---- Preferences ----

    fun getDisplayMode(): DisplayMode {
        val raw = appPrefs.getString("ui_display_mode", DisplayMode.DEFAULT_GLASS.id)
        return DisplayMode.entries.firstOrNull { it.id == raw } ?: DisplayMode.DEFAULT_GLASS
    }

    fun setDisplayMode(mode: DisplayMode) {
        appPrefs.edit().putString("ui_display_mode", mode.id).apply()
    }

    fun getCustomBgUri(): String? = appPrefs.getString("custom_bg_image_uri", null)
    fun setCustomBgUri(uri: String?) {
        appPrefs.edit().putString("custom_bg_image_uri", uri).apply()
    }

    fun isShowHidden(): Boolean = appPrefs.getBoolean("show_hidden", false)
    fun setShowHidden(show: Boolean) {
        appPrefs.edit().putBoolean("show_hidden", show).apply()
    }

    fun isAppLockEnabled(): Boolean = appPrefs.getBoolean("isFingerprintEnabled", false)
    fun setAppLockEnabled(enabled: Boolean) {
        appPrefs.edit().putBoolean("isFingerprintEnabled", enabled).apply()
    }

    fun hasPin(): Boolean = !appPrefs.getString("vault_pin_hash", null).isNullOrEmpty()

    fun setPin(pin: String) {
        appPrefs.edit().putString("vault_pin_hash", sha256Text("nexfile_salt_v1:$pin")).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val stored = appPrefs.getString("vault_pin_hash", null) ?: return false
        return stored == sha256Text("nexfile_salt_v1:$pin")
    }

    fun getSelectedVisualEffect(): VisualEffectType =
        VisualEffectType.fromId(playerPrefs.getString("selected_visual_effect_id", null))

    fun setSelectedVisualEffect(effect: VisualEffectType) {
        playerPrefs.edit().putString("selected_visual_effect_id", effect.id).apply()
    }

    fun isPlayerNightMode(): Boolean = playerPrefs.getBoolean("is_night_mode", true)
    fun setPlayerNightMode(night: Boolean) {
        playerPrefs.edit().putBoolean("is_night_mode", night).apply()
    }

    fun isAutoScrollCardMode(): Boolean = playerPrefs.getBoolean("auto_scroll_card_mode", true)
    fun setAutoScrollCardMode(enabled: Boolean) {
        playerPrefs.edit().putBoolean("auto_scroll_card_mode", enabled).apply()
    }

    fun getVideoResumePosition(key: String): Int = resumePrefs.getInt(key, 0)
    fun saveVideoResumePosition(key: String, positionMs: Int) {
        resumePrefs.edit().putInt(key, positionMs.coerceAtLeast(0)).apply()
    }

    // ---- Starred ----

    fun getStarredPaths(): Set<String> =
        starredPrefs.getStringSet("starred_list", emptySet())?.toSet() ?: emptySet()

    fun toggleStar(path: String): Boolean {
        val current = getStarredPaths().toMutableSet()
        val nowStarred = if (current.contains(path)) {
            current.remove(path)
            false
        } else {
            current.add(path)
            true
        }
        starredPrefs.edit().putStringSet("starred_list", current).apply()
        return nowStarred
    }

    // ---- Connected SAF folders ----

    fun getConnectedFolders(): List<ConnectedFolder> {
        val raw = safPrefs.getString("connected_folders", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(ConnectedFolder(obj.getString("uri"), obj.getString("name")))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addConnectedFolder(uri: Uri) {
        val name = queryDocumentName(uri) ?: uri.lastPathSegment?.substringAfterLast(':') ?: "Device Folder"
        val current = getConnectedFolders().filterNot { it.treeUri == uri.toString() }.toMutableList()
        current.add(ConnectedFolder(uri.toString(), name))
        saveConnectedFolders(current)
    }

    fun removeConnectedFolder(treeUri: String) {
        val current = getConnectedFolders().filterNot { it.treeUri == treeUri }
        saveConnectedFolders(current)
    }

    private fun saveConnectedFolders(list: List<ConnectedFolder>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("uri", it.treeUri).put("name", it.displayName))
        }
        safPrefs.edit().putString("connected_folders", arr.toString()).apply()
    }

    private fun queryDocumentName(treeUri: Uri): String? {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---- Storage stats ----

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val total = statFs.totalBytes
        val free = statFs.availableBytes
        val used = (total - free).coerceAtLeast(0L)

        val allWorkspaceFiles = collectFilesRecursively(workspaceRoot, includeHidden = isShowHidden(), isVault = false)
        val receivedFiles = collectFilesRecursively(receivedRoot, includeHidden = false, isVault = false)
        val combined = allWorkspaceFiles + receivedFiles
        val vaultFiles = collectFilesRecursively(vaultRoot, includeHidden = true, isVault = true)

        val starredSet = getStarredPaths()

        val videos = combined.filter { it.category == FileCategory.VIDEOS }
        val audios = combined.filter { it.category == FileCategory.AUDIO }
        val images = combined.filter { it.category == FileCategory.IMAGES }
        val docs = combined.filter { it.category == FileCategory.DOCS_CODE }
        val downloads = combined.filter {
            it.path.startsWith(File(workspaceRoot, "Downloads").absolutePath) ||
                it.path.startsWith(receivedRoot.absolutePath)
        }

        StorageStats(
            totalBytes = total,
            usedBytes = used,
            freeBytes = free,
            workspaceBytes = combined.sumOf { it.sizeBytes },
            vaultBytes = vaultFiles.sumOf { it.sizeBytes },
            videoCount = videos.size,
            videoBytes = videos.sumOf { it.sizeBytes },
            audioCount = audios.size,
            audioBytes = audios.sumOf { it.sizeBytes },
            imageCount = images.size,
            imageBytes = images.sumOf { it.sizeBytes },
            docCount = docs.size,
            docBytes = docs.sumOf { it.sizeBytes },
            downloadCount = downloads.size,
            downloadBytes = downloads.sumOf { it.sizeBytes },
            archiveCount = combined.count { it.category == FileCategory.ARCHIVES },
            starredCount = starredSet.size,
            vaultCount = vaultFiles.size
        )
    }

    // ---- Listing files ----

    suspend fun listDirectory(folderPath: String): List<NexFileItem> = withContext(Dispatchers.IO) {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val showHidden = isShowHidden()
        val starred = getStarredPaths()
        val isVault = folderPath.startsWith(vaultRoot.absolutePath)
        dir.listFiles()
            ?.filter { showHidden || !it.name.startsWith(".") }
            ?.map { fileToItem(it, starred, isVault) }
            ?.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenByDescending { it.lastModified })
            ?: emptyList()
    }

    suspend fun listSafDirectory(treeUriString: String, parentDocId: String?): List<NexFileItem> =
        withContext(Dispatchers.IO) {
            val treeUri = Uri.parse(treeUriString)
            val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val starred = getStarredPaths()
            val showHidden = isShowHidden()
            val results = mutableListOf<NexFileItem>()
            try {
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                )
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: "Unknown"
                        if (!showHidden && name.startsWith(".")) continue
                        val mime = cursor.getString(2) ?: "*/*"
                        val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                        val modified = if (cursor.isNull(4)) 0L else cursor.getLong(4)
                        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        val ext = if (isDir) "" else name.substringAfterLast('.', "").lowercase(Locale.US)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        results.add(
                            NexFileItem(
                                id = "saf:$id",
                                name = name,
                                path = docUri.toString(),
                                uriString = docUri.toString(),
                                isSaf = true,
                                isDirectory = isDir,
                                sizeBytes = size,
                                lastModified = modified,
                                mimeType = mime,
                                extension = ext,
                                category = if (isDir) FileCategory.FOLDERS else categorizeExtension(ext, mime),
                                isStarred = starred.contains(docUri.toString()),
                                isHidden = name.startsWith(".")
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                return@withContext emptyList()
            }
            results.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenByDescending { it.lastModified })
        }

    suspend fun getAllWorkspaceFiles(includeVault: Boolean = false): List<NexFileItem> =
        withContext(Dispatchers.IO) {
            val base = collectFilesRecursively(workspaceRoot, isShowHidden(), isVault = false) +
                collectFilesRecursively(receivedRoot, includeHidden = false, isVault = false)
            if (includeVault) {
                base + collectFilesRecursively(vaultRoot, includeHidden = true, isVault = true)
            } else base
        }

    suspend fun getRecentFiles(limit: Int = 20): List<NexFileItem> = withContext(Dispatchers.IO) {
        getAllWorkspaceFiles(includeVault = false)
            .sortedByDescending { it.lastModified }
            .take(limit)
    }

    suspend fun getFilesByCategory(category: FileCategory): List<NexFileItem> = withContext(Dispatchers.IO) {
        val all = getAllWorkspaceFiles(includeVault = false)
        when (category) {
            FileCategory.ALL -> all
            FileCategory.DOWNLOADS -> all.filter {
                it.path.startsWith(File(workspaceRoot, "Downloads").absolutePath) ||
                    it.path.startsWith(receivedRoot.absolutePath)
            }
            else -> all.filter { it.category == category }
        }.sortedByDescending { it.lastModified }
    }

    suspend fun getStarredFiles(): List<NexFileItem> = withContext(Dispatchers.IO) {
        val starredPaths = getStarredPaths()
        if (starredPaths.isEmpty()) return@withContext emptyList()
        val workspaceMap = getAllWorkspaceFiles(includeVault = false).associateBy { it.path }
        starredPaths.mapNotNull { path ->
            workspaceMap[path] ?: run {
                val f = File(path)
                if (f.exists() && !f.isDirectory) fileToItem(f, starredPaths, false) else null
            }
        }.sortedByDescending { it.lastModified }
    }

    suspend fun getVaultFiles(): List<NexFileItem> = withContext(Dispatchers.IO) {
        collectFilesRecursively(vaultRoot, includeHidden = true, isVault = true)
            .sortedByDescending { it.lastModified }
    }

    suspend fun searchFiles(query: String, category: FileCategory = FileCategory.ALL): List<NexFileItem> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim().lowercase(Locale.US)
            val base = getFilesByCategory(category)
            if (trimmed.isEmpty()) base else base.filter {
                it.name.lowercase(Locale.US).contains(trimmed) ||
                    it.extension.lowercase(Locale.US).contains(trimmed)
            }
        }

    private fun collectFilesRecursively(dir: File, includeHidden: Boolean, isVault: Boolean): List<NexFileItem> {
        if (!dir.exists()) return emptyList()
        val starred = getStarredPaths()
        val out = mutableListOf<NexFileItem>()
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (!includeHidden && child.name.startsWith(".") && child != vaultRoot) continue
                if (child.isDirectory) {
                    stack.add(child)
                } else {
                    out.add(fileToItem(child, starred, isVault))
                }
            }
        }
        return out
    }

    private fun fileToItem(file: File, starred: Set<String>, isVault: Boolean): NexFileItem {
        val ext = if (file.isDirectory) "" else file.extension.lowercase(Locale.US)
        val mime = if (file.isDirectory) "inode/directory" else guessMimeType(ext)
        val cat = if (file.isDirectory) FileCategory.FOLDERS else categorizeExtension(ext, mime)
        val childCount = if (file.isDirectory) (file.listFiles()?.size ?: 0) else 0
        val duration = if (!file.isDirectory && (cat == FileCategory.AUDIO || cat == FileCategory.VIDEOS)) {
            0L // lazily loaded when needed for fast listing speed
        } else 0L
        return NexFileItem(
            id = file.absolutePath,
            name = file.name,
            path = file.absolutePath,
            uriString = null,
            isSaf = false,
            isDirectory = file.isDirectory,
            sizeBytes = if (file.isDirectory) 0L else file.length(),
            lastModified = file.lastModified(),
            mimeType = mime,
            extension = ext,
            category = cat,
            durationMs = duration,
            childCount = childCount,
            isStarred = starred.contains(file.absolutePath),
            isInVault = isVault,
            isHidden = file.name.startsWith(".")
        )
    }

    // ---- Importing via zero-permission Photo Picker & Document Picker ----

    suspend fun importUris(uris: List<Uri>, targetFolder: File? = null): List<NexFileItem> =
        withContext(Dispatchers.IO) {
            val imported = mutableListOf<NexFileItem>()
            val starred = getStarredPaths()
            for (uri in uris) {
                try {
                    val name = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis()}"
                    val mime = context.contentResolver.getType(uri) ?: guessMimeType(name.substringAfterLast('.', ""))
                    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                    val category = categorizeExtension(ext, mime)
                    val destDir = targetFolder ?: when (category) {
                        FileCategory.VIDEOS -> File(workspaceRoot, "Videos")
                        FileCategory.AUDIO -> File(workspaceRoot, "Audio")
                        FileCategory.IMAGES -> File(workspaceRoot, "Images")
                        FileCategory.DOCS_CODE -> File(workspaceRoot, "Documents")
                        else -> File(workspaceRoot, "Downloads")
                    }
                    destDir.mkdirs()
                    val destFile = uniqueFile(destDir, name)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                    if (destFile.exists() && destFile.length() > 0L) {
                        imported.add(fileToItem(destFile, starred, false))
                    }
                } catch (_: Exception) {
                    // skip individual unreadable URI
                }
            }
            imported
        }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---- File operations ----

    suspend fun createFolder(parentPath: String, folderName: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = sanitizeName(folderName)
        if (safeName.isEmpty()) return@withContext false
        val target = File(parentPath, safeName)
        !target.exists() && target.mkdirs()
    }

    suspend fun createFile(parentPath: String, fileName: String, initialContent: String = ""): NexFileItem? =
        withContext(Dispatchers.IO) {
            val safeName = sanitizeName(fileName)
            if (safeName.isEmpty()) return@withContext null
            val dir = File(parentPath).apply { mkdirs() }
            val target = uniqueFile(dir, safeName)
            target.writeText(initialContent, Charsets.UTF_8)
            fileToItem(target, getStarredPaths(), parentPath.startsWith(vaultRoot.absolutePath))
        }

    suspend fun readTextFile(item: NexFileItem): String = withContext(Dispatchers.IO) {
        if (item.isSaf && item.uriString != null) {
            context.contentResolver.openInputStream(Uri.parse(item.uriString))?.bufferedReader()?.use {
                it.readText()
            } ?: ""
        } else {
            val f = File(item.path)
            if (f.exists()) f.readText(Charsets.UTF_8) else ""
        }
    }

    suspend fun writeTextFile(item: NexFileItem, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            if (item.isSaf && item.uriString != null) {
                context.contentResolver.openOutputStream(Uri.parse(item.uriString), "wt")?.bufferedWriter()?.use {
                    it.write(content)
                }
                true
            } else {
                File(item.path).writeText(content, Charsets.UTF_8)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun renameFile(item: NexFileItem, newName: String): Boolean = withContext(Dispatchers.IO) {
        val clean = sanitizeName(newName)
        if (clean.isEmpty()) return@withContext false
        if (item.isSaf && item.uriString != null) {
            return@withContext try {
                DocumentsContract.renameDocument(context.contentResolver, Uri.parse(item.uriString), clean) != null
            } catch (_: Exception) {
                false
            }
        }
        val source = File(item.path)
        val target = File(source.parentFile ?: workspaceRoot, clean)
        if (target.exists()) return@withContext false
        source.renameTo(target)
    }

    suspend fun batchRename(items: List<NexFileItem>, prefix: String): Int = withContext(Dispatchers.IO) {
        val cleanPrefix = sanitizeName(prefix)
        if (cleanPrefix.isEmpty()) return@withContext 0
        var count = 0
        items.forEachIndexed { idx, item ->
            if (item.isSaf) return@forEachIndexed
            val src = File(item.path)
            if (!src.exists()) return@forEachIndexed
            val ext = if (!item.isDirectory && item.extension.isNotBlank()) ".${item.extension}" else ""
            val dest = uniqueFile(src.parentFile ?: workspaceRoot, "${cleanPrefix}_${idx + 1}$ext")
            if (src.renameTo(dest)) count++
        }
        count
    }

    suspend fun previewZipEntries(item: NexFileItem): List<ZipPreviewEntry> = withContext(Dispatchers.IO) {
        if (item.isSaf) return@withContext emptyList()
        val src = File(item.path)
        if (!src.exists()) return@withContext emptyList()
        val list = mutableListOf<ZipPreviewEntry>()
        try {
            ZipInputStream(BufferedInputStream(FileInputStream(src))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && list.size < 100) {
                    list.add(ZipPreviewEntry(entry.name, entry.size.coerceAtLeast(0L), entry.isDirectory))
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
        }
        list
    }

    suspend fun deleteItems(items: List<NexFileItem>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (item in items) {
            val ok = try {
                if (item.isSaf && item.uriString != null) {
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.uriString))
                } else {
                    File(item.path).deleteRecursively()
                }
            } catch (_: Exception) {
                false
            }
            if (ok) deleted++
        }
        deleted
    }

    suspend fun pasteItems(clipboard: ClipboardState, targetFolderPath: String): Int = withContext(Dispatchers.IO) {
        var count = 0
        val destDir = File(targetFolderPath).apply { mkdirs() }
        for (item in clipboard.items) {
            if (item.isSaf) continue
            val src = File(item.path)
            if (!src.exists()) continue
            val dest = uniqueFile(destDir, src.name)
            try {
                if (clipboard.operation == ClipboardOp.CUT) {
                    if (!src.renameTo(dest)) {
                        src.copyRecursively(dest, overwrite = false)
                        src.deleteRecursively()
                    }
                } else {
                    src.copyRecursively(dest, overwrite = false)
                }
                count++
            } catch (_: Exception) {
                // continue
            }
        }
        count
    }

    suspend fun moveToSafeFolder(items: List<NexFileItem>): Int = withContext(Dispatchers.IO) {
        var moved = 0
        vaultRoot.mkdirs()
        for (item in items) {
            if (item.isDirectory || item.isInVault) continue
            try {
                val dest = uniqueFile(vaultRoot, item.name)
                if (item.isSaf && item.uriString != null) {
                    context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                        FileOutputStream(dest).use { output -> input.copyTo(output) }
                    }
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.uriString))
                    moved++
                } else {
                    val src = File(item.path)
                    if (src.exists()) {
                        if (!src.renameTo(dest)) {
                            src.copyTo(dest, overwrite = true)
                            src.delete()
                        }
                        moved++
                    }
                }
            } catch (_: Exception) {
                // skip
            }
        }
        moved
    }

    suspend fun restoreFromSafeFolder(items: List<NexFileItem>): Int = withContext(Dispatchers.IO) {
        var restored = 0
        for (item in items) {
            if (!item.isInVault) continue
            val src = File(item.path)
            if (!src.exists()) continue
            val targetSub = when (item.category) {
                FileCategory.VIDEOS -> "Videos"
                FileCategory.AUDIO -> "Audio"
                FileCategory.IMAGES -> "Images"
                FileCategory.DOCS_CODE -> "Documents"
                else -> "Downloads"
            }
            val destDir = File(workspaceRoot, targetSub).apply { mkdirs() }
            val dest = uniqueFile(destDir, src.name)
            try {
                if (!src.renameTo(dest)) {
                    src.copyTo(dest, overwrite = true)
                    src.delete()
                }
                restored++
            } catch (_: Exception) {
                // skip
            }
        }
        restored
    }

    suspend fun createZip(items: List<NexFileItem>, zipName: String, targetFolderPath: String): NexFileItem? =
        withContext(Dispatchers.IO) {
            val clean = sanitizeName(if (zipName.endsWith(".zip", true)) zipName else "$zipName.zip")
            val destDir = File(targetFolderPath).apply { mkdirs() }
            val zipFile = uniqueFile(destDir, clean)
            try {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                    for (item in items) {
                        if (item.isSaf) continue
                        val file = File(item.path)
                        if (file.exists()) {
                            addFileToZip(file, file.name, zos)
                        }
                    }
                }
                fileToItem(zipFile, getStarredPaths(), false)
            } catch (_: Exception) {
                zipFile.delete()
                null
            }
        }

    private fun addFileToZip(file: File, entryName: String, zos: ZipOutputStream) {
        if (file.isDirectory) {
            val children = file.listFiles() ?: return
            for (child in children) {
                addFileToZip(child, "$entryName/${child.name}", zos)
            }
        } else {
            zos.putNextEntry(ZipEntry(entryName))
            BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos, 64 * 1024) }
            zos.closeEntry()
        }
    }

    suspend fun unzipFile(item: NexFileItem): Int = withContext(Dispatchers.IO) {
        if (item.isSaf) return@withContext 0
        val src = File(item.path)
        if (!src.exists()) return@withContext 0
        val folderName = src.nameWithoutExtension
        val destDir = uniqueFile(src.parentFile ?: workspaceRoot, folderName).apply { mkdirs() }
        val canonicalDest = destDir.canonicalPath
        var extracted = 0
        try {
            ZipInputStream(BufferedInputStream(FileInputStream(src))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(destDir, entry.name)
                    // Zip-slip path traversal guard
                    if (!outFile.canonicalPath.startsWith(canonicalDest + File.separator)) {
                        entry = zis.nextEntry
                        continue
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { zis.copyTo(it, 64 * 1024) }
                        extracted++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
            // partial failure
        }
        extracted
    }

    // ---- Share via FileProvider ----

    fun shareItems(items: List<NexFileItem>) {
        if (items.isEmpty()) return
        val uris = ArrayList<Uri>()
        for (item in items) {
            val uri = if (item.isSaf && item.uriString != null) {
                Uri.parse(item.uriString)
            } else {
                val file = File(item.path)
                if (!file.exists()) continue
                // Copy vault files to cache before sharing if needed
                val sharable = if (item.isInVault) {
                    File(context.cacheDir, file.name).also { file.copyTo(it, overwrite = true) }
                } else file
                FileProvider.getUriForFile(context, "${context.packageName}.provider", sharable)
            }
            uris.add(uri)
        }
        if (uris.isEmpty()) return
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = items.first().mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, "Share with").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    // ---- Thumbnails & Media Metadata ----

    suspend fun loadThumbnail(item: NexFileItem, maxSize: Int = 256): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${item.path}_${item.lastModified}_$maxSize"
        thumbnailCache.get(key)?.let { return@withContext it }

        val bitmap: Bitmap? = try {
            when (item.category) {
                FileCategory.IMAGES -> {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    openStream(item)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, maxSize, maxSize)
                    opts.inJustDecodeBounds = false
                    openStream(item)?.use { BitmapFactory.decodeStream(it, null, opts) }
                }

                FileCategory.VIDEOS -> {
                    val retriever = MediaMetadataRetriever()
                    try {
                        if (item.isSaf && item.uriString != null) {
                            retriever.setDataSource(context, Uri.parse(item.uriString))
                        } else {
                            retriever.setDataSource(item.path)
                        }
                        retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.frameAtTime
                    } finally {
                        retriever.release()
                    }
                }

                FileCategory.AUDIO -> {
                    val retriever = MediaMetadataRetriever()
                    try {
                        if (item.isSaf && item.uriString != null) {
                            retriever.setDataSource(context, Uri.parse(item.uriString))
                        } else {
                            retriever.setDataSource(item.path)
                        }
                        val art = retriever.embeddedPicture
                        if (art != null) BitmapFactory.decodeByteArray(art, 0, art.size) else null
                    } finally {
                        retriever.release()
                    }
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }

        if (bitmap != null) {
            thumbnailCache.put(key, bitmap)
        }
        bitmap
    }

    suspend fun getMediaDurationMs(item: NexFileItem): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            if (item.isSaf && item.uriString != null) {
                retriever.setDataSource(context, Uri.parse(item.uriString))
            } else {
                retriever.setDataSource(item.path)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun openStream(item: NexFileItem) = if (item.isSaf && item.uriString != null) {
        context.contentResolver.openInputStream(Uri.parse(item.uriString))
    } else {
        FileInputStream(File(item.path))
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    suspend fun computeFileSha256(item: NexFileItem): String = withContext(Dispatchers.IO) {
        try {
            val md = MessageDigest.getInstance("SHA-256")
            openStream(item)?.use { input ->
                val buf = ByteArray(64 * 1024)
                var read = input.read(buf)
                while (read != -1) {
                    md.update(buf, 0, read)
                    read = input.read(buf)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    private fun sha256Text(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($i)$ext")
            i++
        }
        return candidate
    }

    private fun sanitizeName(name: String): String =
        name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")

    companion object {
        val VIDEO_EXT = setOf("mp4", "mkv", "3gp", "avi", "webm", "mov", "flv", "wmv")
        val AUDIO_EXT = setOf("mp3", "m4a", "wav", "aac", "ogg", "flac", "opus", "wma")
        val IMAGE_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
        val ARCHIVE_EXT = setOf("zip", "rar", "7z", "tar", "gz", "apk", "apks", "xapk")
        val CODE_EXT = setOf("kt", "java", "xml", "json", "html", "htm", "css", "js", "ts", "py", "php", "md", "txt", "csv", "yml", "yaml", "sh", "gradle")

        fun categorizeExtension(ext: String, mime: String): FileCategory {
            val e = ext.lowercase(Locale.US)
            return when {
                e in VIDEO_EXT || mime.startsWith("video/") -> FileCategory.VIDEOS
                e in AUDIO_EXT || mime.startsWith("audio/") -> FileCategory.AUDIO
                e in IMAGE_EXT || mime.startsWith("image/") -> FileCategory.IMAGES
                e in ARCHIVE_EXT || mime.contains("zip") || mime.contains("archive") -> FileCategory.ARCHIVES
                else -> FileCategory.DOCS_CODE
            }
        }

        fun guessMimeType(ext: String): String {
            val e = ext.lowercase(Locale.US)
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(e) ?: when (e) {
                "kt", "java", "md", "txt", "log", "json", "xml", "yml" -> "text/plain"
                "html", "htm" -> "text/html"
                "pdf" -> "application/pdf"
                else -> "*/*"
            }
        }

        fun isEditableCodeOrText(item: NexFileItem): Boolean =
            item.extension.lowercase(Locale.US) in CODE_EXT || item.mimeType.startsWith("text/")
    }
}
