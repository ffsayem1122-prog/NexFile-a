package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.ui.components.FileInfoDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

@Composable
fun ImageViewerScreen(
    items: List<NexFileItem>,
    initialIndex: Int,
    starredPaths: Set<String>,
    repository: FileRepository,
    onBack: () -> Unit,
    onToggleStar: (NexFileItem) -> Unit,
    onShare: (NexFileItem) -> Unit,
    onMoveToVault: (NexFileItem) -> Unit,
    onDelete: (NexFileItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val safeItems = items.ifEmpty { return }
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, safeItems.lastIndex)) { safeItems.size }
    val currentItem = safeItems[pagerState.currentPage]
    val isStarred = starredPaths.contains(currentItem.path)

    var rotationDeg by remember(pagerState.currentPage) { mutableFloatStateOf(0f) }
    var showInfo by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val imgItem = safeItems[page]
            var scale by remember { mutableFloatStateOf(1f) }
            var offsetX by remember { mutableFloatStateOf(0f) }
            var offsetY by remember { mutableFloatStateOf(0f) }
            var bitmap by remember(imgItem.path) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(imgItem.path) {
                bitmap = withContext(Dispatchers.IO) {
                    try {
                        val stream = if (imgItem.isSaf && imgItem.uriString != null) {
                            context.contentResolver.openInputStream(Uri.parse(imgItem.uriString))
                        } else {
                            FileInputStream(File(imgItem.path))
                        }
                        stream?.use { BitmapFactory.decodeStream(it) }
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = imgItem.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY,
                                rotationZ = if (page == pagerState.currentPage) rotationDeg else 0f
                            )
                    )
                }
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color(0x88000000))
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(currentItem.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${pagerState.currentPage + 1} / ${safeItems.size}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
            }
            IconButton(onClick = { rotationDeg = (rotationDeg + 90f) % 360f }) {
                Icon(Icons.Outlined.RotateRight, contentDescription = stringResource(R.string.cd_rotate), tint = Color.White)
            }
            IconButton(onClick = { showInfo = true }) {
                Icon(Icons.Outlined.Info, contentDescription = "Info", tint = Color.White)
            }
        }

        // Bottom Toolbar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xCC070C14),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { onToggleStar(currentItem) }) {
                    Icon(
                        if (isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = stringResource(R.string.cd_star),
                        tint = if (isStarred) CyberEmerald else Color.White
                    )
                }
                IconButton(onClick = { onShare(currentItem) }) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share), tint = Color.White)
                }
                IconButton(onClick = { onMoveToVault(currentItem) }) {
                    Icon(Icons.Outlined.Lock, contentDescription = "Move to Safe Folder", tint = NeonCyan)
                }
                IconButton(onClick = { onDelete(currentItem) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete), tint = Color(0xFFFF6E6E))
                }
            }
        }

        if (showInfo) {
            FileInfoDialog(item = currentItem, repository = repository, onDismiss = { showInfo = false })
        }
    }
}

@Composable
fun PdfViewerScreen(
    item: NexFileItem,
    onBack: () -> Unit,
    onShare: (NexFileItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nightReading by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(item.path) {
        withContext(Dispatchers.IO) {
            try {
                val fd = if (item.isSaf && item.uriString != null) {
                    context.contentResolver.openFileDescriptor(Uri.parse(item.uriString), "r")
                } else {
                    ParcelFileDescriptor.open(File(item.path), ParcelFileDescriptor.MODE_READ_ONLY)
                }
                if (fd != null) {
                    pfd = fd
                    val pdf = PdfRenderer(fd)
                    renderer = pdf
                    pageCount = pdf.pageCount
                } else {
                    errorText = "Unable to open PDF document."
                }
            } catch (_: Exception) {
                errorText = "Invalid or protected PDF file."
            }
        }
    }

    LaunchedEffect(renderer, pageIndex) {
        val pdf = renderer ?: return@LaunchedEffect
        if (pageIndex !in 0 until pageCount) return@LaunchedEffect
        pageBitmap = withContext(Dispatchers.IO) {
            try {
                pdf.openPage(pageIndex).use { page ->
                    val scale = 2
                    val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
        }
    }

    val invertColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightReading) Color(0xFF0A0F16) else MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (pageCount > 0) "Page ${pageIndex + 1} of $pageCount • ${String.format(java.util.Locale.US, "%.1fx", zoom)}" else "PDF Reader",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { nightReading = !nightReading }) {
                Icon(if (nightReading) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, contentDescription = "Toggle night reading mode")
            }
            IconButton(onClick = { onShare(item) }) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share))
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            val bmp = pageBitmap
            if (errorText != null) {
                Text(errorText!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            } else if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    colorFilter = if (nightReading) invertColorFilter else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .graphicsLayer(scaleX = zoom, scaleY = zoom)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page")
                }
                Surface(
                    onClick = { if (pageCount > 0) showJumpDialog = true },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        "${pageIndex + 1} / $pageCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) }) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                }
                IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) }) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                }
                IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page")
                }
            }
        }
    }

    if (showJumpDialog) {
        TextInputDialog(
            title = "Jump to Page (1–$pageCount)",
            placeholder = "Page number",
            confirmLabel = "Go",
            onDismiss = { showJumpDialog = false },
            onConfirm = { input ->
                val target = input.toIntOrNull()
                if (target != null && target in 1..pageCount) {
                    pageIndex = target - 1
                }
                showJumpDialog = false
            }
        )
    }
}

@Composable
fun HtmlViewerScreen(
    item: NexFileItem,
    repository: FileRepository,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var htmlContent by remember { mutableStateOf<String?>(null) }
    var jsEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(item.path) {
        htmlContent = repository.readTextFile(item)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("HTML Preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text("JS", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(6.dp))
            Switch(checked = jsEnabled, onCheckedChange = { jsEnabled = it })
        }

        val content = htmlContent
        if (content != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewClient = WebViewClient()
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.javaScriptEnabled = jsEnabled
                        loadDataWithBaseURL("about:blank", content, "text/html", "UTF-8", null)
                    }
                },
                update = { view ->
                    if (view.settings.javaScriptEnabled != jsEnabled) {
                        view.settings.javaScriptEnabled = jsEnabled
                        view.loadDataWithBaseURL("about:blank", content, "text/html", "UTF-8", null)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
