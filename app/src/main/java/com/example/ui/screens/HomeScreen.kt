package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConnectedFolder
import com.example.data.DisplayMode
import com.example.data.FileCategory
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.StorageStats
import com.example.data.formatFileSize
import com.example.ui.components.BatteryGaugeBadge
import com.example.ui.components.FileThumbnailBox
import com.example.ui.components.NetworkStatusPill
import com.example.ui.components.NexFileLogoMark
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    stats: StorageStats,
    recentFiles: List<NexFileItem>,
    connectedFolders: List<ConnectedFolder>,
    displayMode: DisplayMode,
    appLockEnabled: Boolean,
    showHidden: Boolean,
    isWifi: Boolean,
    isMobile: Boolean,
    repository: FileRepository,
    onOpenCategory: (FileCategory, String) -> Unit,
    onOpenInternalStorage: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenQuickShare: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAudioStudio: () -> Unit,
    onOpenRecentItem: (NexFileItem) -> Unit,
    onOpenConnectedFolder: (ConnectedFolder) -> Unit,
    onRemoveConnectedFolder: (ConnectedFolder) -> Unit,
    onImportMedia: () -> Unit,
    onImportDocuments: () -> Unit,
    onConnectDeviceFolder: () -> Unit,
    onPickCustomBackground: () -> Unit,
    onSelectDisplayMode: (DisplayMode) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleShowHidden: (Boolean) -> Unit,
    onCreateNewCodeFile: () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NexFileLogoMark(size = 40.dp)
                        Column {
                            Text("NexFileO", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Pro File & Media Suite", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("DISPLAY MODES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    DisplayMode.entries.forEach { mode ->
                        val active = mode == displayMode
                        Surface(
                            onClick = {
                                if (mode == DisplayMode.CUSTOM_BG) {
                                    onPickCustomBackground()
                                } else {
                                    onSelectDisplayMode(mode)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(mode.title, style = MaterialTheme.typography.titleSmall, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = CyberEmerald, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("App Lock", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = appLockEnabled, onCheckedChange = onToggleAppLock)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Visibility, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Show Hidden Files", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = showHidden, onCheckedChange = onToggleShowHidden)
                    }

                    Spacer(Modifier.weight(1f))

                    Surface(
                        onClick = { scope.launch { drawerState.close() }; showAboutDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("About NexFileO v1.0", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(Icons.Outlined.Menu, contentDescription = stringResource(R.string.cd_open_menu))
                        }
                        NexFileLogoMark(size = 28.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "NexFileO",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        NetworkStatusPill(isWifi = isWifi, isMobile = isMobile)
                        Spacer(Modifier.width(6.dp))
                        BatteryGaugeBadge()
                    }
                }

                // Search Launcher Bar
                item {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Search videos, music, docs, code…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Storage Hero Card with Animated Neon Ring
                item {
                    StorageHeroCard(
                        stats = stats,
                        onOpenInternalStorage = onOpenInternalStorage
                    )
                }

                // Quick Action Strip (zero-permission imports & P2P share)
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            QuickActionPill("Import Media", Icons.Outlined.UploadFile, NeonCyan, onImportMedia)
                        }
                        item {
                            QuickActionPill("Audio & Docs", Icons.Outlined.FolderOpen, CyberEmerald, onImportDocuments)
                        }
                        item {
                            QuickActionPill("Connect Folder", Icons.Outlined.Storage, ElectricBlue, onConnectDeviceFolder)
                        }
                        item {
                            QuickActionPill("New Code File", Icons.Outlined.Code, ElectricViolet, onCreateNewCodeFile)
                        }
                        item {
                            QuickActionPill("Quick Share", Icons.Outlined.Share, AmberGlow, onOpenQuickShare)
                        }
                    }
                }

                // Recent Files Strip
                item {
                    SectionHeader(title = "Recent Files", actionLabel = "See all", onAction = onOpenRecents)
                    Spacer(Modifier.height(8.dp))
                    if (recentFiles.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = onImportMedia)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("No recent files yet", style = MaterialTheme.typography.titleSmall)
                                    Text("Tap to import photos, videos, music, PDFs or code", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(recentFiles.take(10), key = { it.id }) { file ->
                                Surface(
                                    onClick = { onOpenRecentItem(file) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier.width(136.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        FileThumbnailBox(item = file, repository = repository, size = 116.dp, modifier = Modifier.fillMaxWidth())
                                        Spacer(Modifier.height(8.dp))
                                        Text(file.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(formatFileSize(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Categories Grid
                item {
                    SectionHeader(title = "Categories")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CategoryTile(
                                title = "Videos",
                                subtitle = "${stats.videoCount} files",
                                icon = Icons.Outlined.Movie,
                                tint = CoralAlert,
                                onClick = { onOpenCategory(FileCategory.VIDEOS, "Videos") },
                                modifier = Modifier.weight(1f).testTag("cat_videos")
                            )
                            CategoryTile(
                                title = "Audio",
                                subtitle = "${stats.audioCount} tracks",
                                icon = Icons.Outlined.AudioFile,
                                tint = CyberEmerald,
                                onClick = { onOpenCategory(FileCategory.AUDIO, "Audio") },
                                modifier = Modifier.weight(1f).testTag("cat_audio")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CategoryTile(
                                title = "Images",
                                subtitle = "${stats.imageCount} photos",
                                icon = Icons.Outlined.Image,
                                tint = ElectricBlue,
                                onClick = { onOpenCategory(FileCategory.IMAGES, "Images") },
                                modifier = Modifier.weight(1f).testTag("cat_images")
                            )
                            CategoryTile(
                                title = "Downloads",
                                subtitle = "${stats.downloadCount} items",
                                icon = Icons.Outlined.Download,
                                tint = AmberGlow,
                                onClick = { onOpenCategory(FileCategory.DOWNLOADS, "Downloads") },
                                modifier = Modifier.weight(1f).testTag("cat_downloads")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CategoryTile(
                                title = "Docs & Code",
                                subtitle = "${stats.docCount} files",
                                icon = Icons.Outlined.Code,
                                tint = ElectricViolet,
                                onClick = { onOpenCategory(FileCategory.DOCS_CODE, "Docs & Code") },
                                modifier = Modifier.weight(1f).testTag("cat_docs")
                            )
                            CategoryTile(
                                title = "Internal",
                                subtitle = "Browse folders",
                                icon = Icons.Outlined.Folder,
                                tint = NeonCyan,
                                onClick = onOpenInternalStorage,
                                modifier = Modifier.weight(1f).testTag("cat_internal")
                            )
                        }
                    }
                }

                // Collections & Pro Tools
                item {
                    SectionHeader(title = "Collections & Tools")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CategoryTile(
                                title = "Starred",
                                subtitle = "${stats.starredCount} saved",
                                icon = Icons.Outlined.StarOutline,
                                tint = AmberGlow,
                                onClick = onOpenStarred,
                                modifier = Modifier.weight(1f).testTag("tool_starred")
                            )
                            CategoryTile(
                                title = "Safe Folder",
                                subtitle = "${stats.vaultCount} locked",
                                icon = Icons.Outlined.Lock,
                                tint = CyberEmerald,
                                onClick = onOpenSafeFolder,
                                modifier = Modifier.weight(1f).testTag("tool_safe_folder")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CategoryTile(
                                title = "Quick Share",
                                subtitle = "LAN P2P Radar",
                                icon = Icons.Outlined.Share,
                                tint = NeonCyan,
                                onClick = onOpenQuickShare,
                                modifier = Modifier.weight(1f).testTag("tool_quick_share")
                            )
                            CategoryTile(
                                title = "FX Studio",
                                subtitle = "6 Audio Visualizers",
                                icon = Icons.Outlined.AudioFile,
                                tint = ElectricViolet,
                                onClick = onOpenAudioStudio,
                                modifier = Modifier.weight(1f).testTag("tool_fx_studio")
                            )
                        }
                    }
                }

                // Connected Device Folders (SAF)
                if (connectedFolders.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Connected Storage Folders")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            connectedFolders.forEach { folder ->
                                Surface(
                                    onClick = { onOpenConnectedFolder(folder) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Storage, null, tint = NeonCyan)
                                        Spacer(Modifier.width(12.dp))
                                        Text(folder.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onRemoveConnectedFolder(folder) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Disconnect folder", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("NexFileO v1.0") },
            text = {
                Text(
                    "Fast modern file manager & media suite featuring:\n\n" +
                        "• 6 live 60fps Audio Visualizers + Equalizer & Bass Boost\n" +
                        "• Pro Video Player with gestures, speed, PiP & Background Audio\n" +
                        "• Biometric & SHA-256 PIN Safe Folder Vault\n" +
                        "• Syntax-Highlighted Code Editor & Live HTML Preview\n" +
                        "• Native PDF Reader with Night Reading Mode\n" +
                        "• Radar Scan LAN Quick Share with SHA-256 verification"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun StorageHeroCard(
    stats: StorageStats,
    onOpenInternalStorage: () -> Unit
) {
    val animatedSweep by animateFloatAsState(
        targetValue = stats.usedFraction,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "storage_sweep"
    )
    Surface(
        onClick = onOpenInternalStorage,
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.6f), CyberEmerald.copy(alpha = 0.4f)))),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_hero_card")
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color(0xFF1A3042),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(NeonCyan, CyberEmerald, NeonCyan)),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedSweep,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(stats.usedFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Internal Storage", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${formatFileSize(stats.usedBytes)} used of ${formatFileSize(stats.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${formatFileSize(stats.freeBytes)} available • Workspace ${formatFileSize(stats.workspaceBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberEmerald
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CategoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
