package com.example

import android.Manifest
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.data.FileCategory
import com.example.media.AudioPlayerController
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.NexAmbientBackground
import com.example.ui.components.PinLockPad
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.CodeEditorScreen
import com.example.ui.screens.FileBrowserScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HtmlViewerScreen
import com.example.ui.screens.ImageViewerScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.QuickShareScreen
import com.example.ui.screens.SafeFolderScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.NexFileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexFileOApp()
        }
    }
}

@Composable
fun NexFileOApp(vm: NexFileViewModel = viewModel()) {
    val context = LocalContext.current
    val screen by vm.currentScreen.collectAsState()
    val displayMode by vm.displayMode.collectAsState()
    val customBgUri by vm.customBgUri.collectAsState()
    val appLockEnabled by vm.appLockEnabled.collectAsState()
    val showHidden by vm.showHidden.collectAsState()
    val selectedEffect by vm.selectedEffect.collectAsState()
    val isPlayerNight by vm.isPlayerNightMode.collectAsState()
    val starredPaths by vm.starredPaths.collectAsState()
    val stats by vm.storageStats.collectAsState()
    val recentFiles by vm.recentFiles.collectAsState()
    val connectedFolders by vm.connectedFolders.collectAsState()
    val browserItems by vm.browserItems.collectAsState()
    val vaultItems by vm.vaultItems.collectAsState()
    val shareableFiles by vm.allShareableFiles.collectAsState()
    val clipboard by vm.clipboard.collectAsState()
    val playbackState by AudioPlayerController.state.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    // Request POST_NOTIFICATIONS gracefully on API 33+ when user starts audio playback
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Zero-permission Photo Picker for Photos & Videos
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) vm.importUris(uris)
    }

    // Zero-permission Photo Picker for Custom Background
    val bgPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setCustomBackground(uri)
    }

    // Zero-permission Document Picker for Audio / PDFs / HTML / Code / ZIPs
    val docsPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) vm.importUris(uris)
    }

    // Zero-permission SAF Folder Connector for device storage folders
    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) vm.connectSafFolder(uri)
    }

    // App Lock gate state
    var appUnlocked by remember { mutableStateOf(!vm.repository.isAppLockEnabled() || !vm.repository.hasPin()) }
    var lockError by remember { mutableStateOf<String?>(null) }

    fun triggerAppBiometric() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("NexFileO App Lock")
                    .setSubtitle("Unlock with fingerprint")
                    .setNegativeButton("Use PIN", context.mainExecutor, DialogInterface.OnClickListener { _, _ -> })
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    context.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            appUnlocked = true
                            lockError = null
                        }
                    }
                )
            } catch (_: Exception) {
            }
        }
    }

    val isWifi = remember(screen) { vm.quickShareEngine.isWifiConnected() }
    val isMobile = remember(screen) { vm.quickShareEngine.isMobileDataConnected() }

    BackHandler(enabled = screen !is AppScreen.Home && appUnlocked) {
        vm.navigateBack()
    }

    NexFileTheme(displayMode = displayMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            NexAmbientBackground(displayMode = displayMode, customBgUri = customBgUri)

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { _ ->
                if (!appUnlocked) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PinLockPad(
                            title = "NexFileO Locked",
                            subtitle = "Enter your 4-digit PIN or use fingerprint to continue.",
                            errorMessage = lockError,
                            onBiometricClick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                { triggerAppBiometric() }
                            } else null,
                            onPinComplete = { pin ->
                                if (vm.repository.verifyPin(pin)) {
                                    appUnlocked = true
                                    lockError = null
                                } else {
                                    lockError = "Incorrect PIN"
                                }
                            }
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = screen,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                            label = "screen_transition"
                        ) { target ->
                            when (target) {
                                AppScreen.Home -> HomeScreen(
                                    stats = stats,
                                    recentFiles = recentFiles,
                                    connectedFolders = connectedFolders,
                                    displayMode = displayMode,
                                    appLockEnabled = appLockEnabled,
                                    showHidden = showHidden,
                                    isWifi = isWifi,
                                    isMobile = isMobile,
                                    repository = vm.repository,
                                    onOpenCategory = { cat, label ->
                                        vm.navigateTo(AppScreen.Browser(title = label, category = cat))
                                    },
                                    onOpenInternalStorage = {
                                        vm.navigateTo(
                                            AppScreen.Browser(
                                                title = "Internal Storage",
                                                folderPath = vm.repository.workspaceRoot.absolutePath
                                            )
                                        )
                                    },
                                    onOpenRecents = {
                                        vm.navigateTo(AppScreen.Browser(title = "Recent Files", recentsOnly = true))
                                    },
                                    onOpenStarred = {
                                        vm.navigateTo(AppScreen.Browser(title = "Starred", starredOnly = true))
                                    },
                                    onOpenSafeFolder = { vm.navigateTo(AppScreen.SafeFolder) },
                                    onOpenQuickShare = { vm.navigateTo(AppScreen.QuickShare) },
                                    onOpenSearch = {
                                        vm.navigateTo(
                                            AppScreen.Browser(
                                                title = "Search",
                                                category = FileCategory.ALL,
                                                openSearchFocused = true
                                            )
                                        )
                                    },
                                    onOpenAudioStudio = { vm.navigateTo(AppScreen.AudioPlayer) },
                                    onOpenRecentItem = { item -> vm.openFileItem(item, recentFiles) },
                                    onShareRecentItem = { item -> vm.shareItems(listOf(item)) },
                                    onRenameRecentItem = vm::renameItem,
                                    onMoveRecentToVault = { item -> vm.moveToVault(listOf(item)) },
                                    onDeleteRecentItem = { item -> vm.deleteItems(listOf(item)) },
                                    onOpenConnectedFolder = { folder ->
                                        vm.navigateTo(
                                            AppScreen.Browser(
                                                title = folder.displayName,
                                                safTreeUri = folder.treeUri
                                            )
                                        )
                                    },
                                    onRemoveConnectedFolder = vm::removeConnectedFolder,
                                    onImportMedia = {
                                        mediaPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onImportDocuments = { docsPickerLauncher.launch(arrayOf("*/*")) },
                                    onConnectDeviceFolder = { folderPickerLauncher.launch(null) },
                                    onPickCustomBackground = {
                                        bgPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onSelectDisplayMode = vm::setDisplayMode,
                                    onToggleAppLock = vm::toggleAppLock,
                                    onToggleShowHidden = vm::toggleShowHidden,
                                    onCreateNewCodeFile = {
                                        vm.createFile("index.html", openImmediately = true)
                                    }
                                )

                                is AppScreen.Browser -> FileBrowserScreen(
                                    title = target.title,
                                    items = browserItems,
                                    initialCategory = target.category,
                                    currentFolderPath = target.folderPath,
                                    isSafMode = target.safTreeUri != null,
                                    starredPaths = starredPaths,
                                    clipboard = clipboard,
                                    repository = vm.repository,
                                    startSearchFocused = target.openSearchFocused,
                                    onBack = { vm.navigateBack() },
                                    onRefresh = vm::refreshCurrentScreen,
                                    onOpenItem = { item, list -> vm.openFileItem(item, list) },
                                    onToggleStar = vm::toggleStar,
                                    onShareItems = vm::shareItems,
                                    onDeleteItems = vm::deleteItems,
                                    onRenameItem = vm::renameItem,
                                    onBatchRename = vm::batchRenameItems,
                                    onMoveToVault = vm::moveToVault,
                                    onCopyOrCut = vm::setClipboard,
                                    onPasteHere = vm::pasteHere,
                                    onClearClipboard = vm::clearClipboard,
                                    onCreateZip = vm::createZip,
                                    onUnzip = vm::unzipItem,
                                    onCreateFolder = vm::createFolder,
                                    onCreateFile = { name -> vm.createFile(name, openImmediately = true) },
                                    onImportMedia = {
                                        mediaPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onImportDocuments = { docsPickerLauncher.launch(arrayOf("*/*")) }
                                )

                                AppScreen.AudioPlayer -> AudioPlayerScreen(
                                    playbackState = playbackState,
                                    selectedEffect = selectedEffect,
                                    isNightMode = isPlayerNight,
                                    starredPaths = starredPaths,
                                    repository = vm.repository,
                                    onBack = { vm.navigateBack() },
                                    onTogglePlay = AudioPlayerController::togglePlayPause,
                                    onSeek = AudioPlayerController::seekTo,
                                    onPrev = AudioPlayerController::skipPrevious,
                                    onNext = { AudioPlayerController.skipNext() },
                                    onToggleShuffle = AudioPlayerController::toggleShuffle,
                                    onCycleRepeat = AudioPlayerController::cycleRepeatMode,
                                    onSpeedChange = AudioPlayerController::setSpeed,
                                    onSleepTimer = AudioPlayerController::setSleepTimer,
                                    onBandLevelChange = AudioPlayerController::setBandLevel,
                                    onPresetSelect = AudioPlayerController::applyPreset,
                                    onBassChange = AudioPlayerController::setBassStrength,
                                    onQueueSelect = AudioPlayerController::selectQueueIndex,
                                    onEffectSelect = vm::selectVisualEffect,
                                    onToggleNightMode = vm::togglePlayerNightMode,
                                    onToggleStar = vm::toggleStar,
                                    onShare = { vm.shareItems(listOf(it)) },
                                    onMoveToVault = { vm.moveToVault(listOf(it)); vm.navigateBack() },
                                    onRename = vm::renameItem
                                )

                                is AppScreen.VideoPlayer -> VideoPlayerScreen(
                                    item = target.item,
                                    repository = vm.repository,
                                    isStarred = starredPaths.contains(target.item.path),
                                    onBack = { vm.navigateBack() },
                                    onToggleStar = vm::toggleStar,
                                    onShare = { vm.shareItems(listOf(it)) },
                                    onMoveToVault = { vm.moveToVault(listOf(it)); vm.navigateBack() },
                                    onSwitchToBackgroundAudio = vm::switchVideoToBackgroundAudio
                                )

                                AppScreen.SafeFolder -> SafeFolderScreen(
                                    items = vaultItems,
                                    repository = vm.repository,
                                    onBack = { vm.navigateBack() },
                                    onOpenItem = { item -> vm.openFileItem(item, vaultItems) },
                                    onRestoreItem = vm::restoreFromVault,
                                    onDeleteItem = { vm.deleteItems(listOf(it)) },
                                    onShareItem = { vm.shareItems(listOf(it)) },
                                    onRefresh = vm::refreshVault
                                )

                                AppScreen.QuickShare -> QuickShareScreen(
                                    engine = vm.quickShareEngine,
                                    availableFiles = shareableFiles,
                                    onBack = { vm.navigateBack() },
                                    onPickFilesToImportAndSend = { docsPickerLauncher.launch(arrayOf("*/*")) }
                                )

                                is AppScreen.ImageViewer -> ImageViewerScreen(
                                    items = target.items,
                                    initialIndex = target.initialIndex,
                                    starredPaths = starredPaths,
                                    repository = vm.repository,
                                    onBack = { vm.navigateBack() },
                                    onToggleStar = vm::toggleStar,
                                    onShare = { vm.shareItems(listOf(it)) },
                                    onMoveToVault = { vm.moveToVault(listOf(it)); vm.navigateBack() },
                                    onDelete = { vm.deleteItems(listOf(it)); vm.navigateBack() }
                                )

                                is AppScreen.PdfViewer -> PdfViewerScreen(
                                    item = target.item,
                                    onBack = { vm.navigateBack() },
                                    onShare = { vm.shareItems(listOf(it)) }
                                )

                                is AppScreen.HtmlViewer -> HtmlViewerScreen(
                                    item = target.item,
                                    repository = vm.repository,
                                    onBack = { vm.navigateBack() }
                                )

                                is AppScreen.CodeEditor -> CodeEditorScreen(
                                    item = target.item,
                                    repository = vm.repository,
                                    onBack = { vm.navigateBack() },
                                    onPreviewHtml = { vm.navigateTo(AppScreen.HtmlViewer(it)) },
                                    onMessage = vm::emitMessage
                                )
                            }
                        }

                        // Persistent Floating Mini Audio Player on non-fullscreen player screens
                        if (screen is AppScreen.Home || screen is AppScreen.Browser || screen is AppScreen.SafeFolder || screen is AppScreen.QuickShare) {
                            MiniAudioPlayerBar(
                                playbackState = playbackState,
                                onOpenPlayer = { vm.navigateTo(AppScreen.AudioPlayer) },
                                onTogglePlay = AudioPlayerController::togglePlayPause,
                                onNext = { AudioPlayerController.skipNext() },
                                onClose = AudioPlayerController::stopAndClear,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (screen is AppScreen.Home) 74.dp else 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
