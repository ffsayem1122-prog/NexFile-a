package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClipboardOp
import com.example.data.ClipboardState
import com.example.data.FileCategory
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.SortOption
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import com.example.data.ZipPreviewEntry
import androidx.compose.runtime.LaunchedEffect
import com.example.data.formatFileSize
import com.example.ui.components.FileInfoDialog
import com.example.ui.components.FileThumbnailBox
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileBrowserScreen(
    title: String,
    items: List<NexFileItem>,
    initialCategory: FileCategory,
    currentFolderPath: String?,
    isSafMode: Boolean,
    starredPaths: Set<String>,
    clipboard: ClipboardState?,
    repository: FileRepository,
    startSearchFocused: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenItem: (NexFileItem, List<NexFileItem>) -> Unit,
    onToggleStar: (NexFileItem) -> Unit,
    onShareItems: (List<NexFileItem>) -> Unit,
    onDeleteItems: (List<NexFileItem>) -> Unit,
    onRenameItem: (NexFileItem, String) -> Unit,
    onBatchRename: (List<NexFileItem>, String) -> Unit,
    onMoveToVault: (List<NexFileItem>) -> Unit,
    onCopyOrCut: (List<NexFileItem>, ClipboardOp) -> Unit,
    onPasteHere: () -> Unit,
    onClearClipboard: () -> Unit,
    onCreateZip: (List<NexFileItem>, String) -> Unit,
    onUnzip: (NexFileItem) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onImportMedia: () -> Unit,
    onImportDocuments: () -> Unit
) {
    var searchOpen by remember { mutableStateOf(startSearchFocused) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(initialCategory) }
    var sortOption by remember { mutableStateOf(SortOption.NEWEST) }
    var isGridView by remember { mutableStateOf(initialCategory == FileCategory.IMAGES) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showZipDialog by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var zipPreviewTarget by remember { mutableStateOf<NexFileItem?>(null) }
    var zipPreviewList by remember { mutableStateOf<List<ZipPreviewEntry>>(emptyList()) }
    var renameTarget by remember { mutableStateOf<NexFileItem?>(null) }

    LaunchedEffect(zipPreviewTarget) {
        val target = zipPreviewTarget
        zipPreviewList = if (target != null) repository.previewZipEntries(target) else emptyList()
    }
    var infoTarget by remember { mutableStateOf<NexFileItem?>(null) }
    var deleteConfirmItems by remember { mutableStateOf<List<NexFileItem>>(emptyList()) }

    val selectionMode = selectedIds.isNotEmpty()
    BackHandler {
        if (selectionMode) selectedIds = emptySet()
        else onBack()
    }

    val filteredItems = remember(items, searchQuery, activeFilter, sortOption, currentFolderPath, isSafMode) {
        val byCat = if (currentFolderPath != null || isSafMode || activeFilter == FileCategory.ALL || activeFilter == FileCategory.DOWNLOADS) {
            items
        } else {
            items.filter { it.category == activeFilter }
        }
        val bySearch = if (searchQuery.isBlank()) byCat else byCat.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true)
        }
        when (sortOption) {
            SortOption.NEWEST -> bySearch.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenByDescending { it.lastModified })
            SortOption.OLDEST -> bySearch.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenBy { it.lastModified })
            SortOption.NAME_ASC -> bySearch.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            SortOption.LARGEST -> bySearch.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenByDescending { it.sizeBytes })
            SortOption.SMALLEST -> bySearch.sortedWith(compareByDescending<NexFileItem> { it.isDirectory }.thenBy { it.sizeBytes })
        }
    }

    val selectedObjects = remember(selectedIds, filteredItems) {
        filteredItems.filter { selectedIds.contains(it.id) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (selectionMode) selectedIds = emptySet() else onBack() }) {
                    Icon(
                        if (selectionMode) Icons.Outlined.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectionMode) "${selectedIds.size} selected" else title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${filteredItems.size} item(s)" + if (isSafMode) " • Connected Folder" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (selectionMode) {
                    IconButton(onClick = {
                        selectedIds = if (selectedIds.size == filteredItems.size) emptySet()
                        else filteredItems.map { it.id }.toSet()
                    }) {
                        Icon(Icons.Outlined.SelectAll, contentDescription = "Select all")
                    }
                } else {
                    IconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.cd_search))
                    }
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(
                            if (isGridView) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = stringResource(R.string.cd_toggle_view)
                        )
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort files")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label + if (opt == sortOption) "  ✓" else "") },
                                    onClick = { showSortMenu = false; sortOption = opt }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Refresh") },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                                onClick = { showSortMenu = false; onRefresh() }
                            )
                        }
                    }
                }
            }

            // Live Search Input
            AnimatedVisibility(visible = searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search files by name or extension…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("browser_search_input")
                )
            }

            // Category Filter Chips (on global views)
            if (currentFolderPath == null && !isSafMode && initialCategory == FileCategory.ALL) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        FileCategory.ALL,
                        FileCategory.VIDEOS,
                        FileCategory.AUDIO,
                        FileCategory.IMAGES,
                        FileCategory.DOCS_CODE,
                        FileCategory.ARCHIVES
                    )
                    items(chips) { cat ->
                        FilterChip(
                            selected = activeFilter == cat,
                            onClick = { activeFilter = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            // Paste Banner if clipboard active
            if (clipboard != null && currentFolderPath != null && !isSafMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.ContentPaste, null, tint = NeonCyan)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${clipboard.items.size} item(s) ready to ${if (clipboard.operation == ClipboardOp.CUT) "move" else "copy"}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearClipboard) { Text("Cancel") }
                        Button(onClick = onPasteHere) { Text("Paste") }
                    }
                }
            }

            // Content Area
            if (filteredItems.isEmpty()) {
                GlassEmptyState(
                    icon = Icons.Outlined.FolderOpen,
                    title = "No Files Found",
                    subtitle = "Import media or documents, or create a new folder/file right here.",
                    primaryActionLabel = stringResource(R.string.action_import_media),
                    onPrimaryAction = onImportMedia,
                    secondaryActionLabel = stringResource(R.string.action_import_files),
                    onSecondaryAction = onImportDocuments
                )
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isSelected = selectedIds.contains(item.id)
                        val isStar = starredPaths.contains(item.path)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, if (isSelected) NeonCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.combinedClickable(
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                    } else onOpenItem(item, filteredItems)
                                },
                                onLongClick = { selectedIds = selectedIds + item.id }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box {
                                    FileThumbnailBox(item = item, repository = repository, size = 76.dp)
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = NeonCyan,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                        )
                                    } else if (isStar) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = "Starred",
                                            tint = CyberEmerald,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(item.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (item.isDirectory) "${item.childCount} items" else formatFileSize(item.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isSelected = selectedIds.contains(item.id)
                        val isStar = starredPaths.contains(item.path)
                        var rowMenu by remember { mutableStateOf(false) }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, if (isSelected) NeonCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) {
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        } else onOpenItem(item, filteredItems)
                                    },
                                    onLongClick = { selectedIds = selectedIds + item.id }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    FileThumbnailBox(item = item, repository = repository, size = 46.dp)
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = NeonCyan,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (item.isDirectory) "Folder • ${item.childCount} items"
                                        else "${item.extension.uppercase().ifBlank { "FILE" }} • ${formatFileSize(item.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!item.isDirectory) {
                                    IconButton(onClick = { onToggleStar(item) }) {
                                        Icon(
                                            if (isStar) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                            contentDescription = stringResource(R.string.cd_star),
                                            tint = if (isStar) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Box {
                                    IconButton(onClick = { rowMenu = true }) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                                    }
                                    DropdownMenu(expanded = rowMenu, onDismissRequest = { rowMenu = false }) {
                                        DropdownMenuItem(text = { Text("Rename") }, onClick = { rowMenu = false; renameTarget = item })
                                        if (!item.isDirectory) {
                                            DropdownMenuItem(
                                                text = { Text("Share") },
                                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                                onClick = { rowMenu = false; onShareItems(listOf(item)) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Move to Safe Folder") },
                                                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                                onClick = { rowMenu = false; onMoveToVault(listOf(item)) }
                                            )
                                        }
                                        if (item.extension.equals("zip", ignoreCase = true) && !item.isSaf) {
                                            DropdownMenuItem(
                                                text = { Text("Preview & Extract ZIP") },
                                                leadingIcon = { Icon(Icons.Outlined.Archive, null) },
                                                onClick = { rowMenu = false; zipPreviewTarget = item }
                                            )
                                        }
                                        if (!item.isSaf) {
                                            DropdownMenuItem(
                                                text = { Text("Copy") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                                onClick = { rowMenu = false; onCopyOrCut(listOf(item), ClipboardOp.COPY) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Cut") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentCut, null) },
                                                onClick = { rowMenu = false; onCopyOrCut(listOf(item), ClipboardOp.CUT) }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Details") },
                                            leadingIcon = { Icon(Icons.Outlined.Info, null) },
                                            onClick = { rowMenu = false; infoTarget = item }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = CoralAlert) },
                                            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = CoralAlert) },
                                            onClick = { rowMenu = false; deleteConfirmItems = listOf(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Contextual Multi-Select Bar
            AnimatedVisibility(visible = selectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = { onCopyOrCut(selectedObjects, ClipboardOp.COPY); selectedIds = emptySet() }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy selected")
                        }
                        IconButton(onClick = { onCopyOrCut(selectedObjects, ClipboardOp.CUT); selectedIds = emptySet() }) {
                            Icon(Icons.Outlined.ContentCut, contentDescription = "Cut selected")
                        }
                        IconButton(onClick = { showBatchRenameDialog = true }) {
                            Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Batch rename")
                        }
                        IconButton(onClick = { showZipDialog = true }) {
                            Icon(Icons.Outlined.Archive, contentDescription = "Create ZIP")
                        }
                        IconButton(onClick = { onShareItems(selectedObjects); selectedIds = emptySet() }) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share))
                        }
                        IconButton(onClick = { onMoveToVault(selectedObjects); selectedIds = emptySet() }) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Move to Safe Folder", tint = CyberEmerald)
                        }
                        IconButton(onClick = { deleteConfirmItems = selectedObjects }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete), tint = CoralAlert)
                        }
                    }
                }
            }
        }

        // Floating Action Button to Create / Import
        if (!selectionMode && !isSafMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(18.dp)
            ) {
                FloatingActionButton(
                    onClick = { showCreateMenu = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("browser_fab")
                ) {
                    Icon(Icons.Outlined.NoteAdd, contentDescription = stringResource(R.string.cd_create_new))
                }
                DropdownMenu(expanded = showCreateMenu, onDismissRequest = { showCreateMenu = false }) {
                    if (currentFolderPath != null) {
                        DropdownMenuItem(
                            text = { Text("New Folder") },
                            leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null) },
                            onClick = { showCreateMenu = false; showNewFolderDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("New Code / Text File") },
                            leadingIcon = { Icon(Icons.Outlined.NoteAdd, null) },
                            onClick = { showCreateMenu = false; showNewFileDialog = true }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Import Photos & Videos") },
                        leadingIcon = { Icon(Icons.Outlined.UploadFile, null) },
                        onClick = { showCreateMenu = false; onImportMedia() }
                    )
                    DropdownMenuItem(
                        text = { Text("Import Audio & Docs") },
                        leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) },
                        onClick = { showCreateMenu = false; onImportDocuments() }
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "Create New Folder",
            placeholder = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name -> showNewFolderDialog = false; onCreateFolder(name) }
        )
    }

    if (showNewFileDialog) {
        TextInputDialog(
            title = "Create New File",
            initialValue = "notes.txt",
            placeholder = "e.g. index.html, main.kt, notes.txt",
            confirmLabel = "Create",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name -> showNewFileDialog = false; onCreateFile(name) }
        )
    }

    if (showZipDialog) {
        TextInputDialog(
            title = "Create ZIP Archive",
            initialValue = "NexArchive.zip",
            confirmLabel = "Compress",
            onDismiss = { showZipDialog = false },
            onConfirm = { zipName ->
                showZipDialog = false
                onCreateZip(selectedObjects, zipName)
                selectedIds = emptySet()
            }
        )
    }

    if (showBatchRenameDialog) {
        TextInputDialog(
            title = "Batch Rename (${selectedObjects.size} items)",
            initialValue = "NexFile",
            placeholder = "Prefix (adds _1, _2…)",
            confirmLabel = "Rename All",
            onDismiss = { showBatchRenameDialog = false },
            onConfirm = { prefix ->
                showBatchRenameDialog = false
                onBatchRename(selectedObjects, prefix)
                selectedIds = emptySet()
            }
        )
    }

    zipPreviewTarget?.let { zipItem ->
        AlertDialog(
            onDismissRequest = { zipPreviewTarget = null },
            title = { Text("ZIP Contents • ${zipPreviewList.size} entries") },
            text = {
                if (zipPreviewList.isEmpty()) {
                    Text("No readable entries found inside ${zipItem.name}.")
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(zipPreviewList) { entry ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    entry.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!entry.isDirectory) {
                                    Text(formatFileSize(entry.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = zipItem
                    zipPreviewTarget = null
                    onUnzip(target)
                }) {
                    Text("Extract All")
                }
            },
            dismissButton = {
                TextButton(onClick = { zipPreviewTarget = null }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename",
            initialValue = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { next ->
                renameTarget = null
                onRenameItem(target, next)
            }
        )
    }

    infoTarget?.let { target ->
        FileInfoDialog(item = target, repository = repository, onDismiss = { infoTarget = null })
    }

    if (deleteConfirmItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { deleteConfirmItems = emptyList() },
            title = { Text("Delete ${deleteConfirmItems.size} item(s)?") },
            text = { Text("These files will be permanently removed from your workspace.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteItems(deleteConfirmItems)
                    deleteConfirmItems = emptyList()
                    selectedIds = emptySet()
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmItems = emptyList() }) { Text("Cancel") }
            }
        )
    }
}
