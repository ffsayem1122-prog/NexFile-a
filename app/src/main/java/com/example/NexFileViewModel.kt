package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppScreen
import com.example.data.ClipboardOp
import com.example.data.ClipboardState
import com.example.data.ConnectedFolder
import com.example.data.DisplayMode
import com.example.data.FileCategory
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.QuickShareEngine
import com.example.data.StorageStats
import com.example.data.VisualEffectType
import com.example.media.AudioPlayerController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class NexFileViewModel(application: Application) : AndroidViewModel(application) {

    val repository = FileRepository(application)
    val quickShareEngine = QuickShareEngine(application, repository.receivedRoot)

    private val _backStack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.Home))
    val currentScreen: StateFlow<AppScreen>
        get() = _currentScreen
    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)

    private val _displayMode = MutableStateFlow(repository.getDisplayMode())
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    private val _customBgUri = MutableStateFlow(repository.getCustomBgUri())
    val customBgUri: StateFlow<String?> = _customBgUri.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(repository.isAppLockEnabled())
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _showHidden = MutableStateFlow(repository.isShowHidden())
    val showHidden: StateFlow<Boolean> = _showHidden.asStateFlow()

    private val _selectedEffect = MutableStateFlow(repository.getSelectedVisualEffect())
    val selectedEffect: StateFlow<VisualEffectType> = _selectedEffect.asStateFlow()

    private val _isPlayerNightMode = MutableStateFlow(repository.isPlayerNightMode())
    val isPlayerNightMode: StateFlow<Boolean> = _isPlayerNightMode.asStateFlow()

    private val _starredPaths = MutableStateFlow(repository.getStarredPaths())
    val starredPaths: StateFlow<Set<String>> = _starredPaths.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<NexFileItem>>(emptyList())
    val recentFiles: StateFlow<List<NexFileItem>> = _recentFiles.asStateFlow()

    private val _connectedFolders = MutableStateFlow(repository.getConnectedFolders())
    val connectedFolders: StateFlow<List<ConnectedFolder>> = _connectedFolders.asStateFlow()

    private val _browserItems = MutableStateFlow<List<NexFileItem>>(emptyList())
    val browserItems: StateFlow<List<NexFileItem>> = _browserItems.asStateFlow()

    private val _vaultItems = MutableStateFlow<List<NexFileItem>>(emptyList())
    val vaultItems: StateFlow<List<NexFileItem>> = _vaultItems.asStateFlow()

    private val _allShareableFiles = MutableStateFlow<List<NexFileItem>>(emptyList())
    val allShareableFiles: StateFlow<List<NexFileItem>> = _allShareableFiles.asStateFlow()

    private val _clipboard = MutableStateFlow<ClipboardState?>(null)
    val clipboard: StateFlow<ClipboardState?> = _clipboard.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        AudioPlayerController.attachContext(application)
        refreshDashboard()
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun navigateTo(screen: AppScreen) {
        val next = _backStack.value + screen
        _backStack.value = next
        _currentScreen.value = screen
        loadForScreen(screen)
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        if (stack.size <= 1) return false
        val popped = stack.dropLast(1)
        _backStack.value = popped
        val top = popped.last()
        _currentScreen.value = top
        loadForScreen(top)
        return true
    }

    private fun loadForScreen(screen: AppScreen) {
        when (screen) {
            AppScreen.Home -> refreshDashboard()
            is AppScreen.Browser -> refreshBrowser(screen)
            AppScreen.SafeFolder -> refreshVault()
            AppScreen.QuickShare -> viewModelScope.launch {
                _allShareableFiles.value = repository.getAllWorkspaceFiles(includeVault = false)
            }
            else -> Unit
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            _storageStats.value = repository.computeStorageStats()
            _recentFiles.value = repository.getRecentFiles(20)
            _connectedFolders.value = repository.getConnectedFolders()
            _starredPaths.value = repository.getStarredPaths()
        }
    }

    fun refreshCurrentScreen() {
        loadForScreen(_currentScreen.value)
        refreshDashboard()
    }

    private fun refreshBrowser(screen: AppScreen.Browser) {
        viewModelScope.launch {
            _browserItems.value = when {
                screen.safTreeUri != null -> repository.listSafDirectory(screen.safTreeUri, screen.safDocId)
                screen.folderPath != null -> repository.listDirectory(screen.folderPath)
                screen.starredOnly -> repository.getStarredFiles()
                screen.recentsOnly -> repository.getRecentFiles(60)
                else -> repository.getFilesByCategory(screen.category)
            }
        }
    }

    fun refreshVault() {
        viewModelScope.launch {
            _vaultItems.value = repository.getVaultFiles()
            _storageStats.value = repository.computeStorageStats()
        }
    }

    fun openFileItem(item: NexFileItem, siblingList: List<NexFileItem> = emptyList()) {
        if (item.isDirectory) {
            val cur = _currentScreen.value as? AppScreen.Browser
            if (item.isSaf && cur?.safTreeUri != null) {
                val docId = try {
                    DocumentsContract.getDocumentId(Uri.parse(item.uriString))
                } catch (_: Exception) {
                    null
                }
                navigateTo(
                    AppScreen.Browser(
                        title = item.name,
                        safTreeUri = cur.safTreeUri,
                        safDocId = docId
                    )
                )
            } else {
                navigateTo(AppScreen.Browser(title = item.name, folderPath = item.path))
            }
            return
        }

        when (item.category) {
            FileCategory.VIDEOS -> navigateTo(AppScreen.VideoPlayer(item))
            FileCategory.AUDIO -> {
                val audioQueue = siblingList.filter { !it.isDirectory && it.category == FileCategory.AUDIO }
                    .ifEmpty { listOf(item) }
                val idx = audioQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                AudioPlayerController.playQueue(getApplication(), audioQueue, idx)
                navigateTo(AppScreen.AudioPlayer)
            }
            FileCategory.IMAGES -> {
                val imgs = siblingList.filter { !it.isDirectory && it.category == FileCategory.IMAGES }
                    .ifEmpty { listOf(item) }
                val idx = imgs.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                navigateTo(AppScreen.ImageViewer(imgs, idx))
            }
            else -> {
                when (item.extension.lowercase()) {
                    "pdf" -> navigateTo(AppScreen.PdfViewer(item))
                    "html", "htm" -> navigateTo(AppScreen.CodeEditor(item))
                    else -> {
                        if (FileRepository.isEditableCodeOrText(item)) {
                            navigateTo(AppScreen.CodeEditor(item))
                        } else {
                            repository.shareItems(listOf(item))
                        }
                    }
                }
            }
        }
    }

    fun switchVideoToBackgroundAudio(item: NexFileItem) {
        AudioPlayerController.playQueue(getApplication(), listOf(item), 0)
        emitMessage("Playing video audio in background")
        navigateBack()
    }

    fun setDisplayMode(mode: DisplayMode) {
        repository.setDisplayMode(mode)
        _displayMode.value = mode
    }

    fun setCustomBackground(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        repository.setCustomBgUri(uri.toString())
        _customBgUri.value = uri.toString()
        setDisplayMode(DisplayMode.CUSTOM_BG)
        emitMessage("Custom background updated")
    }

    fun toggleAppLock(enabled: Boolean) {
        if (enabled && !repository.hasPin()) {
            emitMessage("Set a PIN inside Safe Folder first")
            navigateTo(AppScreen.SafeFolder)
            return
        }
        repository.setAppLockEnabled(enabled)
        _appLockEnabled.value = enabled
        emitMessage(if (enabled) "App Lock enabled" else "App Lock disabled")
    }

    fun toggleShowHidden(show: Boolean) {
        repository.setShowHidden(show)
        _showHidden.value = show
        refreshCurrentScreen()
    }

    fun selectVisualEffect(effect: VisualEffectType) {
        repository.setSelectedVisualEffect(effect)
        _selectedEffect.value = effect
    }

    fun togglePlayerNightMode() {
        val next = !_isPlayerNightMode.value
        repository.setPlayerNightMode(next)
        _isPlayerNightMode.value = next
    }

    fun toggleStar(item: NexFileItem) {
        val starred = repository.toggleStar(item.path)
        _starredPaths.value = repository.getStarredPaths()
        emitMessage(if (starred) "Added to Starred" else "Removed from Starred")
        refreshCurrentScreen()
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val cur = _currentScreen.value as? AppScreen.Browser
            val dest = cur?.folderPath?.let { File(it) }
            val imported = repository.importUris(uris, targetFolder = dest)
            emitMessage("Imported ${imported.size} file(s)")
            refreshCurrentScreen()
            if (_currentScreen.value is AppScreen.QuickShare) {
                _allShareableFiles.value = repository.getAllWorkspaceFiles(includeVault = false)
            }
        }
    }

    fun connectSafFolder(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        repository.addConnectedFolder(uri)
        _connectedFolders.value = repository.getConnectedFolders()
        emitMessage("Connected device folder")
    }

    fun removeConnectedFolder(folder: ConnectedFolder) {
        repository.removeConnectedFolder(folder.treeUri)
        _connectedFolders.value = repository.getConnectedFolders()
        emitMessage("Disconnected ${folder.displayName}")
    }

    fun createFolder(name: String) {
        val cur = _currentScreen.value as? AppScreen.Browser
        val parent = cur?.folderPath ?: repository.workspaceRoot.absolutePath
        viewModelScope.launch {
            val ok = repository.createFolder(parent, name)
            emitMessage(if (ok) "Folder created" else "Could not create folder")
            refreshCurrentScreen()
        }
    }

    fun createFile(name: String, openImmediately: Boolean = false) {
        val cur = _currentScreen.value as? AppScreen.Browser
        val parent = cur?.folderPath ?: File(repository.workspaceRoot, "Documents").absolutePath
        viewModelScope.launch {
            val starter = when (name.substringAfterLast('.', "").lowercase()) {
                "html", "htm" -> "<!DOCTYPE html>\n<html>\n<head><title>NexFileO</title></head>\n<body style='font-family:sans-serif;background:#070C14;color:#00F5D4;padding:24px;'>\n  <h1>Hello from NexFileO</h1>\n  <p>Edit this HTML and tap Live Preview.</p>\n</body>\n</html>"
                "kt" -> "package com.example\n\nfun main() {\n    println(\"Hello NexFileO!\")\n}\n"
                else -> ""
            }
            val created = repository.createFile(parent, name, starter)
            if (created != null) {
                emitMessage("Created ${created.name}")
                refreshCurrentScreen()
                if (openImmediately) navigateTo(AppScreen.CodeEditor(created))
            }
        }
    }

    fun renameItem(item: NexFileItem, newName: String) {
        viewModelScope.launch {
            val ok = repository.renameFile(item, newName)
            emitMessage(if (ok) "Renamed to $newName" else "Rename failed")
            refreshCurrentScreen()
        }
    }

    fun batchRenameItems(items: List<NexFileItem>, prefix: String) {
        viewModelScope.launch {
            val count = repository.batchRename(items, prefix)
            emitMessage("Renamed $count item(s)")
            refreshCurrentScreen()
        }
    }

    suspend fun previewZip(item: NexFileItem) = repository.previewZipEntries(item)

    fun deleteItems(items: List<NexFileItem>) {
        viewModelScope.launch {
            val count = repository.deleteItems(items)
            emitMessage("Deleted $count item(s)")
            refreshCurrentScreen()
        }
    }

    fun setClipboard(items: List<NexFileItem>, op: ClipboardOp) {
        _clipboard.value = ClipboardState(items, op)
        emitMessage("${items.size} item(s) ready to ${if (op == ClipboardOp.CUT) "move" else "copy"}")
    }

    fun clearClipboard() {
        _clipboard.value = null
    }

    fun pasteHere() {
        val clip = _clipboard.value ?: return
        val cur = _currentScreen.value as? AppScreen.Browser ?: return
        val dest = cur.folderPath ?: return
        viewModelScope.launch {
            val count = repository.pasteItems(clip, dest)
            _clipboard.value = null
            emitMessage("Pasted $count item(s)")
            refreshCurrentScreen()
        }
    }

    fun moveToVault(items: List<NexFileItem>) {
        viewModelScope.launch {
            val moved = repository.moveToSafeFolder(items)
            emitMessage(if (moved > 0) "Moved $moved item(s) to Safe Folder" else "Nothing moved")
            refreshCurrentScreen()
        }
    }

    fun restoreFromVault(item: NexFileItem) {
        viewModelScope.launch {
            val count = repository.restoreFromSafeFolder(listOf(item))
            emitMessage(if (count > 0) "Restored ${item.name}" else "Restore failed")
            refreshVault()
            refreshDashboard()
        }
    }

    fun createZip(items: List<NexFileItem>, zipName: String) {
        val cur = _currentScreen.value as? AppScreen.Browser
        val dest = cur?.folderPath ?: File(repository.workspaceRoot, "Downloads").absolutePath
        viewModelScope.launch {
            val zip = repository.createZip(items, zipName, dest)
            emitMessage(if (zip != null) "Created ${zip.name}" else "ZIP creation failed")
            refreshCurrentScreen()
        }
    }

    fun unzipItem(item: NexFileItem) {
        viewModelScope.launch {
            val count = repository.unzipFile(item)
            emitMessage("Extracted $count file(s)")
            refreshCurrentScreen()
        }
    }

    fun shareItems(items: List<NexFileItem>) {
        repository.shareItems(items)
    }
}
