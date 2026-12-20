package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FileCategory
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.formatFileSize
import com.example.media.AudioPlaybackState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NexFileLogoMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val logoDesc = stringResource(R.string.cd_nexfile_logo)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoDesc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val grad = Brush.linearGradient(listOf(NeonCyan, CyberEmerald))

        val folder = Path().apply {
            moveTo(w * 0.12f, h * 0.24f)
            lineTo(w * 0.42f, h * 0.24f)
            lineTo(w * 0.52f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.82f)
            lineTo(w * 0.12f, h * 0.82f)
            close()
        }
        drawPath(folder, color = Color(0xFF0E2233))
        drawPath(folder, brush = grad, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))

        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.44f)
            lineTo(w * 0.66f, h * 0.58f)
            lineTo(w * 0.42f, h * 0.72f)
            close()
        }
        drawPath(play, brush = grad)
    }
}

@Composable
fun BatteryGaugeBadge(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pct = remember(context) {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }
    val tint = when {
        pct <= 20 -> CoralAlert
        pct <= 45 -> AmberGlow
        else -> CyberEmerald
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 18.dp, height = 10.dp)) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset.Zero,
                    size = Size(size.width * 0.88f, size.height),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                    style = Stroke(width = 1.6f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2f, 2f),
                    size = Size(((size.width * 0.88f) - 4f) * (pct / 100f), size.height - 4f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
                drawRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.90f, size.height * 0.28f),
                    size = Size(size.width * 0.10f, size.height * 0.44f)
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun NetworkStatusPill(
    isWifi: Boolean,
    isMobile: Boolean,
    modifier: Modifier = Modifier
) {
    val active = isWifi || isMobile
    val color = if (isWifi) NeonCyan else if (isMobile) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, if (active) color.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isWifi) Icons.Outlined.Wifi else Icons.Outlined.SignalCellularAlt,
                contentDescription = if (isWifi) "Wi-Fi connected" else if (isMobile) "Mobile data" else "Offline",
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isWifi) "Wi-Fi" else if (isMobile) "Data" else "Off",
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
fun RadarScanCanvas(
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy) * 0.92f

        listOf(0.32f, 0.62f, 0.92f).forEach { frac ->
            drawCircle(
                color = NeonCyan.copy(alpha = 0.22f),
                radius = maxR * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
        }
        if (active) {
            drawCircle(
                color = CyberEmerald.copy(alpha = (1f - pulse) * 0.55f),
                radius = maxR * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 4f)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, NeonCyan.copy(alpha = 0.42f), Color.Transparent)
                ),
                startAngle = sweep,
                sweepAngle = 70f,
                useCenter = true,
                topLeft = Offset(cx - maxR, cy - maxR),
                size = Size(maxR * 2f, maxR * 2f)
            )
        }
        drawCircle(color = NeonCyan, radius = 12f, center = Offset(cx, cy))
        drawCircle(color = CyberEmerald.copy(alpha = 0.35f), radius = 26f, center = Offset(cx, cy))
    }
}

fun categoryIcon(category: FileCategory): ImageVector = when (category) {
    FileCategory.FOLDERS -> Icons.Outlined.Folder
    FileCategory.VIDEOS -> Icons.Outlined.Movie
    FileCategory.AUDIO -> Icons.Outlined.AudioFile
    FileCategory.IMAGES -> Icons.Outlined.Image
    FileCategory.ARCHIVES -> Icons.Outlined.Archive
    else -> Icons.Outlined.Description
}

fun categoryTint(category: FileCategory): Color = when (category) {
    FileCategory.FOLDERS -> NeonCyan
    FileCategory.VIDEOS -> CoralAlert
    FileCategory.AUDIO -> CyberEmerald
    FileCategory.IMAGES -> ElectricBlue
    FileCategory.ARCHIVES -> AmberGlow
    else -> ElectricViolet
}

@Composable
fun FileThumbnailBox(
    item: NexFileItem,
    repository: FileRepository,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    var thumb by remember(item.path, item.lastModified) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.path, item.lastModified) {
        if (!item.isDirectory && (item.category == FileCategory.IMAGES || item.category == FileCategory.VIDEOS || item.category == FileCategory.AUDIO)) {
            thumb = repository.loadThumbnail(item, maxSize = 240)
        }
    }
    val tint = categoryTint(item.category)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (item.category == FileCategory.VIDEOS) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA070C14)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            Icon(
                imageVector = categoryIcon(item.category),
                contentDescription = item.category.label,
                tint = tint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    playbackState: AudioPlaybackState,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack
    AnimatedVisibility(visible = track != null, modifier = modifier) {
        if (track != null) {
            val progress = if (playbackState.durationMs > 0L) {
                (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clickable(onClick = onOpenPlayer)
                    .testTag("mini_audio_player"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 8.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.AudioFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.name.substringBeforeLast('.'),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (playbackState.isPlaying) "Now Playing • Tap for Visualizer" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier.testTag("mini_player_play_pause")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onNext) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(primaryActionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                TextButton(onClick = onSecondaryAction) {
                    Text(secondaryActionLabel, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String = "",
    placeholder: String = "",
    confirmLabel: String = "Confirm",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text(placeholder) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FileInfoDialog(
    item: NexFileItem,
    repository: FileRepository,
    onDismiss: () -> Unit
) {
    var sha256 by remember(item.path) { mutableStateOf("Calculating…") }
    LaunchedEffect(item.path) {
        if (!item.isDirectory) sha256 = repository.computeFileSha256(item).take(24) + "…"
    }
    val dateStr = remember(item.lastModified) {
        if (item.lastModified > 0L) {
            SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US).format(Date(item.lastModified))
        } else "Unknown"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Details", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Name", item.name)
                InfoRow("Type", if (item.isDirectory) "Folder" else item.mimeType)
                InfoRow("Size", if (item.isDirectory) "${item.childCount} items" else formatFileSize(item.sizeBytes))
                InfoRow("Modified", dateStr)
                InfoRow("Location", if (item.isInVault) "Safe Vault (private)" else if (item.isSaf) "Connected Storage" else item.path)
                if (!item.isDirectory) InfoRow("SHA-256", sha256)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun PinLockPad(
    title: String,
    subtitle: String,
    errorMessage: String?,
    onPinComplete: (String) -> Unit,
    onBiometricClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { i ->
                val filled = i < entered.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                )
            }
        }
        if (errorMessage != null) {
            Text(errorMessage, style = MaterialTheme.typography.labelMedium, color = CoralAlert)
        }

        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("BIO", "0", "DEL"))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "BIO" -> {
                                if (onBiometricClick != null) {
                                    TextButton(
                                        onClick = onBiometricClick,
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Text("Bio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                } else {
                                    Spacer(Modifier.size(68.dp))
                                }
                            }
                            "DEL" -> {
                                IconButton(
                                    onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Icon(Icons.Outlined.Backspace, contentDescription = "Delete digit", tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            else -> {
                                Surface(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (entered.length < 4) {
                                                entered += key
                                                if (entered.length == 4) {
                                                    val code = entered
                                                    entered = ""
                                                    onPinComplete(code)
                                                }
                                            }
                                        },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(key, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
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
