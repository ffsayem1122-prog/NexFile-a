package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EqualizerBandState
import com.example.data.NexFileItem
import com.example.data.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val queue: List<NexFileItem> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: NexFileItem? = null,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepRemainingMs: Long = 0L,
    val audioSessionId: Int = 0,
    val eqBands: List<EqualizerBandState> = emptyList(),
    val eqPresets: List<String> = emptyList(),
    val activePreset: Int = 0,
    val bassStrength: Short = 0
)

object AudioPlayerController {
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun playQueue(context: Context, tracks: List<NexFileItem>, startIndex: Int) {
        if (tracks.isEmpty()) return
        appContext = context.applicationContext
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _state.value = _state.value.copy(queue = tracks, currentIndex = safeIdx)
        prepareAndPlay(tracks[safeIdx], safeIdx)
        startForegroundService(context)
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: run {
            val cur = _state.value.currentTrack
            if (cur != null) prepareAndPlay(cur, _state.value.currentIndex)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                mp.start()
                applySpeed(_state.value.playbackSpeed)
                _state.value = _state.value.copy(isPlaying = true)
            }
            updateNotification()
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
            mp.seekTo(clamped.toInt())
            _state.value = _state.value.copy(positionMs = clamped)
        } catch (_: Exception) {
        }
    }

    fun skipNext(autoAdvance: Boolean = false) {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (autoAdvance && st.repeatMode == RepeatMode.ONE) {
            prepareAndPlay(st.queue[st.currentIndex.coerceIn(0, st.queue.lastIndex)], st.currentIndex)
            return
        }
        val nextIdx = when {
            st.shuffleEnabled && st.queue.size > 1 -> {
                var r = st.currentIndex
                while (r == st.currentIndex) {
                    r = (st.queue.indices).random()
                }
                r
            }
            st.currentIndex + 1 < st.queue.size -> st.currentIndex + 1
            st.repeatMode == RepeatMode.ALL || !autoAdvance -> 0
            else -> {
                _state.value = st.copy(isPlaying = false, positionMs = st.durationMs)
                updateNotification()
                return
            }
        }
        prepareAndPlay(st.queue[nextIdx], nextIdx)
    }

    fun skipPrevious() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (st.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val prevIdx = if (st.currentIndex > 0) st.currentIndex - 1 else st.queue.lastIndex
        prepareAndPlay(st.queue[prevIdx], prevIdx)
    }

    fun selectQueueIndex(index: Int) {
        val st = _state.value
        if (index in st.queue.indices) {
            prepareAndPlay(st.queue[index], index)
        }
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(shuffleEnabled = !_state.value.shuffleEnabled)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(playbackSpeed = speed)
        applySpeed(speed)
    }

    private fun applySpeed(speed: Float) {
        val mp = mediaPlayer ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mp.isPlaying) {
                mp.playbackParams = PlaybackParams().setSpeed(speed)
            }
        } catch (_: Exception) {
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepRemainingMs = 0L)
            return
        }
        var remaining = minutes * 60_000L
        _state.value = _state.value.copy(sleepRemainingMs = remaining)
        sleepJob = scope.launch {
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1000L
                _state.value = _state.value.copy(sleepRemainingMs = remaining.coerceAtLeast(0L))
            }
            if (_state.value.isPlaying) {
                togglePlayPause()
            }
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        try {
            eq.setBandLevel(bandIndex, levelMb)
            val bands = _state.value.eqBands.map {
                if (it.index == bandIndex) it.copy(levelMb = levelMb) else it
            }
            _state.value = _state.value.copy(eqBands = bands)
        } catch (_: Exception) {
        }
    }

    fun applyPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        try {
            eq.usePreset(presetIndex.toShort())
            val bands = readEqBands(eq)
            _state.value = _state.value.copy(eqBands = bands, activePreset = presetIndex)
        } catch (_: Exception) {
        }
    }

    fun setBassStrength(strength: Short) {
        try {
            val clamped = strength.toInt().coerceIn(0, 1000).toShort()
            bassBoost?.setStrength(clamped)
            _state.value = _state.value.copy(bassStrength = clamped)
        } catch (_: Exception) {
        }
    }

    fun stopAndClear() {
        tickerJob?.cancel()
        sleepJob?.cancel()
        releaseAudioFx()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = AudioPlaybackState()
        appContext?.stopService(Intent(appContext, AudioPlaybackService::class.java))
    }

    private fun prepareAndPlay(item: NexFileItem, index: Int) {
        val ctx = appContext ?: return
        releaseAudioFx()
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(
            currentIndex = index,
            currentTrack = item,
            isPreparing = true,
            isPlaying = false,
            positionMs = 0L
        )
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            setOnPreparedListener { player ->
                player.start()
                applySpeed(_state.value.playbackSpeed)
                val sessionId = player.audioSessionId
                initAudioFx(sessionId)
                _state.value = _state.value.copy(
                    isPreparing = false,
                    isPlaying = true,
                    durationMs = player.duration.toLong().coerceAtLeast(0L),
                    audioSessionId = sessionId
                )
                startTicker()
                updateNotification()
            }
            setOnCompletionListener {
                skipNext(autoAdvance = true)
            }
            setOnErrorListener { _, _, _ ->
                _state.value = _state.value.copy(isPreparing = false, isPlaying = false)
                true
            }
        }
        mediaPlayer = mp
        try {
            if (item.isSaf && item.uriString != null) {
                mp.setDataSource(ctx, Uri.parse(item.uriString))
            } else {
                mp.setDataSource(item.path)
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            _state.value = _state.value.copy(isPreparing = false, isPlaying = false)
        }
    }

    private fun initAudioFx(sessionId: Int) {
        try {
            val eq = Equalizer(0, sessionId).apply { enabled = true }
            equalizer = eq
            val presets = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
            val bands = readEqBands(eq)
            _state.value = _state.value.copy(eqBands = bands, eqPresets = presets)
        } catch (_: Exception) {
        }
        try {
            bassBoost = BassBoost(0, sessionId).apply {
                enabled = true
                setStrength(_state.value.bassStrength)
            }
        } catch (_: Exception) {
        }
    }

    private fun readEqBands(eq: Equalizer): List<EqualizerBandState> {
        val range = eq.bandLevelRange
        val min = range.getOrNull(0) ?: (-1500).toShort()
        val max = range.getOrNull(1) ?: 1500.toShort()
        return (0 until eq.numberOfBands.toInt()).map { i ->
            val idx = i.toShort()
            EqualizerBandState(
                index = idx,
                centerFreqHz = eq.getCenterFreq(idx) / 1000,
                levelMb = eq.getBandLevel(idx),
                minMb = min,
                maxMb = max
            )
        }
    }

    private fun releaseAudioFx() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            _state.value = _state.value.copy(
                                positionMs = mp.currentPosition.toLong().coerceAtLeast(0L),
                                durationMs = mp.duration.toLong().coerceAtLeast(_state.value.durationMs)
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
                delay(200L)
            }
        }
    }

    private fun startForegroundService(context: Context) {
        try {
            val intent = Intent(context, AudioPlaybackService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
        }
    }

    fun updateNotification() {
        val ctx = appContext ?: return
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.notify(AudioPlaybackService.NOTIFICATION_ID, AudioPlaybackService.buildNotification(ctx))
    }
}

class AudioPlaybackService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AudioPlayerController.attachContext(this)
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> AudioPlayerController.togglePlayPause()
            ACTION_NEXT -> AudioPlayerController.skipNext()
            ACTION_PREV -> AudioPlayerController.skipPrevious()
            ACTION_STOP -> {
                AudioPlayerController.stopAndClear()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        startForeground(NOTIFICATION_ID, buildNotification(this))
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "nexfileo_audio_playback"
        const val NOTIFICATION_ID = 4091
        const val ACTION_PLAY_PAUSE = "com.example.nexfileo.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.nexfileo.NEXT"
        const val ACTION_PREV = "com.example.nexfileo.PREV"
        const val ACTION_STOP = "com.example.nexfileo.STOP"

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "NexFileO Audio Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Controls for background audio playback"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }

        fun buildNotification(context: Context): Notification {
            ensureChannel(context)
            val state = AudioPlayerController.state.value
            val title = state.currentTrack?.name?.substringBeforeLast('.') ?: "NexFileO Player"
            val subtitle = if (state.isPlaying) "Playing • ${state.playbackSpeed}x" else "Paused"

            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            fun serviceAction(req: Int, action: String): PendingIntent =
                PendingIntent.getService(
                    context,
                    req,
                    Intent(context, AudioPlaybackService::class.java).setAction(action),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(openIntent)
                .setOngoing(state.isPlaying)
                .setSilent(true)
                .addAction(android.R.drawable.ic_media_previous, "Prev", serviceAction(1, ACTION_PREV))
                .addAction(
                    if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (state.isPlaying) "Pause" else "Play",
                    serviceAction(2, ACTION_PLAY_PAUSE)
                )
                .addAction(android.R.drawable.ic_media_next, "Next", serviceAction(3, ACTION_NEXT))
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", serviceAction(4, ACTION_STOP))
                .build()
        }
    }
}
