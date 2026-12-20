package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.RepeatMode
import com.example.data.VisualEffectType
import com.example.data.formatDuration
import com.example.media.AudioPlaybackState
import com.example.ui.components.FileInfoDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.components.VisualEffectCanvas
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NexFileTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    playbackState: AudioPlaybackState,
    selectedEffect: VisualEffectType,
    isNightMode: Boolean,
    starredPaths: Set<String>,
    repository: FileRepository,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onPresetSelect: (Int) -> Unit,
    onBassChange: (Short) -> Unit,
    onQueueSelect: (Int) -> Unit,
    onEffectSelect: (VisualEffectType) -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleStar: (NexFileItem) -> Unit,
    onShare: (NexFileItem) -> Unit,
    onMoveToVault: (NexFileItem) -> Unit,
    onRename: (NexFileItem, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showEffectsSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val track = playbackState.currentTrack
    val isStarred = track != null && starredPaths.contains(track.path)

    NexFileTheme(forceDayMode = !isNightMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (isNightMode) {
                                listOf(Color(0xFF070C14), Color(0xFF0B1826), Color(0xFF070C14))
                            } else {
                                listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.background)
                            }
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("audio_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NEXFILEO STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = selectedEffect.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onToggleNightMode) {
                            Icon(
                                imageVector = if (isNightMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Toggle player day or night mode"
                            )
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                if (track != null) {
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        onClick = { showMoreMenu = false; showRenameDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share audio") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                        onClick = { showMoreMenu = false; onShare(track) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Move to Safe Folder") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                        onClick = { showMoreMenu = false; onMoveToVault(track) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("File info") },
                                        leadingIcon = { Icon(Icons.Outlined.Info, null) },
                                        onClick = { showMoreMenu = false; showInfoDialog = true }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Visualizer Hero Stage (Swipe left/right to skip tracks, tap to open FX Studio)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable { showEffectsSheet = true }
                            .pointerInput(Unit) {
                                var dragTotal = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { dragTotal = 0f },
                                    onDragEnd = {
                                        if (dragTotal < -90f) onNext()
                                        else if (dragTotal > 90f) onPrev()
                                    },
                                    onHorizontalDrag = { _, delta -> dragTotal += delta }
                                )
                            }
                            .testTag("visualizer_stage"),
                        shape = RoundedCornerShape(30.dp),
                        color = if (isNightMode) Color(0x990C1B2A) else Color(0xFF0A1624),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.28f))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            VisualEffectCanvas(
                                effectType = selectedEffect,
                                isPlaying = playbackState.isPlaying,
                                brandLabel = selectedEffect.brandLabel,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp),
                                shape = RoundedCornerShape(50),
                                color = Color(0xAA070C14),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Tap: ${VisualEffectType.entries.size} FX • Swipe: Prev/Next",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Track title & star
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.name?.substringBeforeLast('.') ?: "No Track Selected",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(track?.extension?.uppercase() ?: "AUDIO")
                                    append(" • ")
                                    append("Queue ${if (playbackState.currentIndex >= 0) playbackState.currentIndex + 1 else 0}/${playbackState.queue.size}")
                                    if (playbackState.sleepRemainingMs > 0L) {
                                        append(" • Sleep ${formatDuration(playbackState.sleepRemainingMs)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (track != null) {
                            IconButton(onClick = { onToggleStar(track) }) {
                                Icon(
                                    imageVector = if (isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                    contentDescription = stringResource(R.string.cd_star),
                                    tint = if (isStarred) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Seek Slider
                    val dur = playbackState.durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (playbackState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac -> onSeek((frac * dur).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(playbackState.positionMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDuration(playbackState.durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Main Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.cd_previous), modifier = Modifier.size(34.dp))
                        }
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("audio_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.cd_next), modifier = Modifier.size(34.dp))
                        }
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = stringResource(R.string.cd_repeat),
                                tint = if (playbackState.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Studio Quick Action Bar
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = { showEffectsSheet = true }) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(R.string.cd_visual_effects), tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { showEqSheet = true }) {
                                Icon(Icons.Outlined.Equalizer, contentDescription = stringResource(R.string.cd_equalizer))
                            }
                            Box {
                                IconButton(onClick = { showSpeedMenu = true }) {
                                    Icon(Icons.Outlined.Speed, contentDescription = "Playback speed")
                                }
                                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x" + if (spd == playbackState.playbackSpeed) "  ✓" else "") },
                                            onClick = { showSpeedMenu = false; onSpeedChange(spd) }
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(onClick = { showSleepMenu = true }) {
                                    Icon(
                                        Icons.Outlined.Timer,
                                        contentDescription = stringResource(R.string.cd_sleep_timer),
                                        tint = if (playbackState.sleepRemainingMs > 0L) CyberEmerald else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }) {
                                    listOf(0 to "Off", 5 to "5 minutes", 15 to "15 minutes", 30 to "30 minutes", 60 to "60 minutes").forEach { (mins, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = { showSleepMenu = false; onSleepTimer(mins) }
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { showQueueSheet = true }) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue")
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            // Visual Effects Studio Bottom Sheet
            if (showEffectsSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showEffectsSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Text("Visual Effects Studio", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Choose from ${VisualEffectType.entries.size} live 60fps reactive visualizers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 28.dp)
                        ) {
                            items(VisualEffectType.entries) { fx ->
                                val active = fx == selectedEffect
                                Surface(
                                    onClick = { onEffectSelect(fx); showEffectsSheet = false },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF070C14))
                                        ) {
                                            VisualEffectCanvas(effectType = fx, isPlaying = true, brandLabel = "FX", modifier = Modifier.fillMaxSize())
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(fx.title, style = MaterialTheme.typography.titleSmall)
                                            Text(fx.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (active) {
                                            Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Equalizer & Bass Boost Sheet
            if (showEqSheet) {
                ModalBottomSheet(onDismissRequest = { showEqSheet = false }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Equalizer & Bass Boost", style = MaterialTheme.typography.headlineMedium)
                        if (playbackState.eqPresets.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(playbackState.eqPresets) { idx, name ->
                                    FilterChip(
                                        selected = idx == playbackState.activePreset,
                                        onClick = { onPresetSelect(idx) },
                                        label = { Text(name) }
                                    )
                                }
                            }
                        }
                        if (playbackState.eqBands.isEmpty()) {
                            Text(
                                "Audio equalizer binds automatically once a track is actively playing on this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            playbackState.eqBands.forEach { band ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000}kHz" else "${band.centerFreqHz}Hz",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.width(56.dp)
                                    )
                                    Slider(
                                        value = band.levelMb.toFloat(),
                                        onValueChange = { onBandLevelChange(band.index, it.toInt().toShort()) },
                                        valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${band.levelMb / 100}dB",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.width(42.dp)
                                    )
                                }
                            }
                        }
                        Text("Bass Boost: ${(playbackState.bassStrength / 10)}%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = playbackState.bassStrength.toFloat(),
                            onValueChange = { onBassChange(it.toInt().toShort()) },
                            valueRange = 0f..1000f
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }

            // Queue Sheet
            if (showQueueSheet) {
                ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Text("Playing Queue (${playbackState.queue.size})", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(playbackState.queue) { idx, item ->
                                val isCur = idx == playbackState.currentIndex
                                Surface(
                                    onClick = { onQueueSelect(idx); showQueueSheet = false },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCur) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(28.dp))
                                        Text(
                                            text = item.name.substringBeforeLast('.'),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isCur) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showRenameDialog && track != null) {
                TextInputDialog(
                    title = "Rename Audio",
                    initialValue = track.name,
                    onDismiss = { showRenameDialog = false },
                    onConfirm = { newName ->
                        showRenameDialog = false
                        onRename(track, newName)
                    }
                )
            }

            if (showInfoDialog && track != null) {
                FileInfoDialog(item = track, repository = repository, onDismiss = { showInfoDialog = false })
            }
        }
    }
}
