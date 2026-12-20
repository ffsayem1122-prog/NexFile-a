package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.VideoFitMode
import com.example.data.formatDuration
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    item: NexFileItem,
    repository: FileRepository,
    isStarred: Boolean,
    onBack: () -> Unit,
    onToggleStar: (NexFileItem) -> Unit,
    onShare: (NexFileItem) -> Unit,
    onMoveToVault: (NexFileItem) -> Unit,
    onSwitchToBackgroundAudio: (NexFileItem) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }
    var videoAspect by remember { mutableFloatStateOf(16f / 9f) }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var fitMode by remember { mutableStateOf(VideoFitMode.FIT) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var isLandscape by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showRatioMenu by remember { mutableStateOf(false) }

    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var brightnessLevel by remember { mutableFloatStateOf(0.6f) }

    BackHandler {
        mediaPlayer?.let {
            try {
                repository.saveVideoResumePosition(item.path, it.currentPosition)
            } catch (_: Exception) {
            }
        }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onBack()
    }

    // Sleep timer tick
    LaunchedEffect(sleepRemainingSec) {
        if (sleepRemainingSec > 0) {
            delay(1000L)
            sleepRemainingSec--
            if (sleepRemainingSec == 0) {
                mediaPlayer?.let {
                    if (it.isPlaying) {
                        it.pause()
                        isPlaying = false
                    }
                }
            }
        }
    }

    // Progress ticker
    LaunchedEffect(mediaPlayer, isPlaying) {
        while (true) {
            mediaPlayer?.let { mp ->
                try {
                    if (mp.isPlaying) {
                        positionMs = mp.currentPosition.toLong()
                        durationMs = mp.duration.toLong().coerceAtLeast(1L)
                    }
                } catch (_: Exception) {
                }
            }
            delay(250L)
        }
    }

    // Clear gesture HUD
    LaunchedEffect(gestureLabel) {
        if (gestureLabel != null) {
            delay(900L)
            gestureLabel = null
        }
    }

    DisposableEffect(item.path) {
        onDispose {
            try {
                mediaPlayer?.let {
                    repository.saveVideoResumePosition(item.path, it.currentPosition)
                    it.stop()
                    it.release()
                }
            } catch (_: Exception) {
            }
            mediaPlayer = null
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun applySpeed(newSpeed: Float) {
        speed = newSpeed
        mediaPlayer?.let { mp ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mp.isPlaying) {
                    mp.playbackParams = PlaybackParams().setSpeed(newSpeed)
                }
            } catch (_: Exception) {
            }
        }
    }

    val containerFraction = when (fitMode) {
        VideoFitMode.FIT -> 1f
        VideoFitMode.FILL -> 1f
        VideoFitMode.MEDIUM -> 0.80f
        VideoFitMode.COMPACT -> 0.60f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(controlsLocked, durationMs) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (controlsLocked) return@detectTapGestures
                        val mp = mediaPlayer ?: return@detectTapGestures
                        val delta = if (offset.x < size.width / 2f) -10_000 else 10_000
                        val target = (mp.currentPosition + delta).coerceIn(0, durationMs.toInt())
                        mp.seekTo(target)
                        positionMs = target.toLong()
                        gestureLabel = if (delta < 0) "−10s" else "+10s"
                    }
                )
            }
            .pointerInput(controlsLocked, durationMs) {
                detectDragGestures { change, dragAmount ->
                    if (controlsLocked) return@detectDragGestures
                    change.consume()
                    val isHorizontal = kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)
                    if (isHorizontal) {
                        val mp = mediaPlayer ?: return@detectDragGestures
                        val shift = (dragAmount.x * 120).toInt()
                        val target = (mp.currentPosition + shift).coerceIn(0, durationMs.toInt())
                        mp.seekTo(target)
                        positionMs = target.toLong()
                        gestureLabel = "Seek ${formatDuration(target.toLong())}"
                    } else if (change.position.x < size.width / 2f) {
                        // Brightness gesture
                        brightnessLevel = (brightnessLevel - dragAmount.y / 600f).coerceIn(0.05f, 1.0f)
                        activity?.window?.let { win ->
                            val lp = win.attributes
                            lp.screenBrightness = brightnessLevel
                            win.attributes = lp
                        }
                        gestureLabel = "Brightness ${(brightnessLevel * 100).toInt()}%"
                    } else {
                        // Volume gesture
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val step = if (dragAmount.y < -18f) 1 else if (dragAmount.y > 18f) -1 else 0
                        if (step != 0) {
                            val nextVol = (curVol + step).coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                            gestureLabel = "Volume ${(nextVol * 100) / maxVol}%"
                        }
                    }
                }
            }
    ) {
        // Hardware TextureView video surface
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(containerFraction)
                .then(
                    if (fitMode == VideoFitMode.FILL) Modifier.fillMaxSize()
                    else Modifier.aspectRatio(videoAspect)
                )
        ) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                try {
                                    val mp = MediaPlayer().apply {
                                        setSurface(Surface(st))
                                        if (item.isSaf && item.uriString != null) {
                                            setDataSource(ctx, Uri.parse(item.uriString))
                                        } else {
                                            setDataSource(item.path)
                                        }
                                        setOnVideoSizeChangedListener { _, vw, vh ->
                                            if (vw > 0 && vh > 0) videoAspect = vw.toFloat() / vh.toFloat()
                                        }
                                        setOnPreparedListener { player ->
                                            durationMs = player.duration.toLong().coerceAtLeast(1L)
                                            val resume = repository.getVideoResumePosition(item.path)
                                            if (resume in 2000..(player.duration - 2000)) {
                                                player.seekTo(resume)
                                                positionMs = resume.toLong()
                                            }
                                            player.start()
                                            isPlaying = true
                                        }
                                        setOnCompletionListener {
                                            isPlaying = false
                                            repository.saveVideoResumePosition(item.path, 0)
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayer = mp
                                } catch (_: Exception) {
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gesture Feedback HUD
        AnimatedVisibility(
            visible = gestureLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC070C14),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val lbl = gestureLabel.orEmpty()
                    if (lbl.startsWith("Brightness")) Icon(Icons.Outlined.BrightnessMedium, null, tint = NeonCyan)
                    else if (lbl.startsWith("Volume")) Icon(Icons.Outlined.VolumeUp, null, tint = CyberEmerald)
                    Text(lbl, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        }

        // Top & Bottom Overlay Controls
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xAA000000), Color.Transparent, Color.Transparent, Color(0xCC000000))
                        )
                    )
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!controlsLocked) {
                        IconButton(onClick = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                        }
                        Text(
                            text = item.name.substringBeforeLast('.'),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onToggleStar(item) }) {
                            Icon(
                                if (isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                contentDescription = stringResource(R.string.cd_star),
                                tint = if (isStarred) CyberEmerald else Color.White
                            )
                        }
                        IconButton(onClick = { onShare(item) }) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share), tint = Color.White)
                        }
                        IconButton(onClick = { onSwitchToBackgroundAudio(item) }) {
                            Icon(Icons.Outlined.Headphones, contentDescription = "Background audio mode", tint = NeonCyan)
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(onClick = { controlsLocked = !controlsLocked }) {
                        Icon(
                            if (controlsLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(R.string.cd_lock_controls),
                            tint = if (controlsLocked) NeonCyan else Color.White
                        )
                    }
                }

                // Center Play/Pause + Skip
                if (!controlsLocked) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val target = (positionMs - 10_000L).coerceAtLeast(0L)
                                mediaPlayer?.seekTo(target.toInt())
                                positionMs = target
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        Surface(
                            onClick = {
                                mediaPlayer?.let { mp ->
                                    if (mp.isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        mp.start()
                                        applySpeed(speed)
                                        isPlaying = true
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = NeonCyan
                        ) {
                            Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = Color(0xFF070C14),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val target = (positionMs + 10_000L).coerceAtMost(durationMs)
                                mediaPlayer?.seekTo(target.toInt())
                                positionMs = target
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }

                    // Bottom bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatDuration(positionMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Slider(
                                value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac ->
                                    val target = (frac * durationMs).toLong()
                                    mediaPlayer?.seekTo(target.toInt())
                                    positionMs = target
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = NeonCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(formatDuration(durationMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Aspect ratio
                            Box {
                                IconButton(onClick = { showRatioMenu = true }) {
                                    Icon(Icons.Outlined.AspectRatio, contentDescription = "Screen ratio", tint = Color.White)
                                }
                                DropdownMenu(expanded = showRatioMenu, onDismissRequest = { showRatioMenu = false }) {
                                    VideoFitMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(mode.label) },
                                            onClick = { showRatioMenu = false; fitMode = mode }
                                        )
                                    }
                                }
                            }
                            // Speed
                            Box {
                                IconButton(onClick = { showSpeedMenu = true }) {
                                    Icon(Icons.Outlined.Speed, contentDescription = "Playback speed", tint = NeonCyan)
                                }
                                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x") },
                                            onClick = { showSpeedMenu = false; applySpeed(spd) }
                                        )
                                    }
                                }
                            }
                            // Sleep timer
                            Box {
                                IconButton(onClick = { showSleepMenu = true }) {
                                    Icon(
                                        Icons.Outlined.Timer,
                                        contentDescription = stringResource(R.string.cd_sleep_timer),
                                        tint = if (sleepRemainingSec > 0) CyberEmerald else Color.White
                                    )
                                }
                                DropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }) {
                                    listOf(0 to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min", 60 to "60 min").forEach { (mins, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = { showSleepMenu = false; sleepRemainingSec = mins * 60 }
                                        )
                                    }
                                }
                            }
                            // Rotate
                            IconButton(onClick = {
                                isLandscape = !isLandscape
                                activity?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                }
                            }) {
                                Icon(Icons.Outlined.ScreenRotation, contentDescription = stringResource(R.string.cd_rotate), tint = Color.White)
                            }
                            // PiP
                            IconButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                                    try {
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        activity.enterPictureInPictureMode(params)
                                    } catch (_: Exception) {
                                    }
                                }
                            }) {
                                Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = stringResource(R.string.cd_pip), tint = Color.White)
                            }
                            // Hide in Safe Folder
                            IconButton(onClick = { onMoveToVault(item) }) {
                                Icon(Icons.Outlined.Lock, contentDescription = "Move to Safe Folder", tint = CyberEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
