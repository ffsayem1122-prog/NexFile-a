package com.example.data

import androidx.compose.runtime.Immutable

enum class FileCategory(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    IMAGES("Images"),
    DOWNLOADS("Downloads"),
    DOCS_CODE("Docs & Code"),
    ARCHIVES("Archives"),
    FOLDERS("Folders")
}

enum class DisplayMode(val id: String, val title: String, val subtitle: String) {
    DEFAULT_GLASS("DEFAULT", "Default Mode", "Neon Cyan & Emerald Dark Glass"),
    DARK_CLEAN("DARK", "Dark Mode", "High-contrast clean obsidian surface"),
    AUTO_MODE("AUTO", "Auto Mode", "Day: Clean light • Night: Neon glass"),
    AURORA_3D("3D_MODE", "3D Mode", "Animated depth grid & neon horizon"),
    BUTTERFLY_3D("BUTTERFLY_3D", "Butterfly 3D", "Floating glowing orbs & ambient drift"),
    CUSTOM_BG("CUSTOM", "Custom Mode", "Your chosen photo as glass backdrop")
}

enum class SortOption(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME_ASC("Name (A–Z)"),
    LARGEST("Largest first"),
    SMALLEST("Smallest first")
}

enum class ClipboardOp { COPY, CUT }

@Immutable
data class ClipboardState(
    val items: List<NexFileItem>,
    val operation: ClipboardOp
)

@Immutable
data class NexFileItem(
    val id: String,
    val name: String,
    val path: String,
    val uriString: String? = null,
    val isSaf: Boolean = false,
    val isDirectory: Boolean = false,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val mimeType: String = "*/*",
    val extension: String = "",
    val category: FileCategory = FileCategory.DOCS_CODE,
    val durationMs: Long = 0L,
    val childCount: Int = 0,
    val isStarred: Boolean = false,
    val isInVault: Boolean = false,
    val isHidden: Boolean = false
)

@Immutable
data class StorageStats(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val workspaceBytes: Long = 0L,
    val vaultBytes: Long = 0L,
    val videoCount: Int = 0,
    val videoBytes: Long = 0L,
    val audioCount: Int = 0,
    val audioBytes: Long = 0L,
    val imageCount: Int = 0,
    val imageBytes: Long = 0L,
    val docCount: Int = 0,
    val docBytes: Long = 0L,
    val downloadCount: Int = 0,
    val downloadBytes: Long = 0L,
    val archiveCount: Int = 0,
    val starredCount: Int = 0,
    val vaultCount: Int = 0
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class ZipPreviewEntry(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

enum class VisualEffectType(
    val id: String,
    val title: String,
    val subtitle: String,
    val brandLabel: String
) {
    BEAT_RING(
        "sayem_hologram_beat",
        "\uD83E\uDD29_SAYEM_\uD83E\uDD70 Beat Ring",
        "Hologram arcs • 64 beat pillars • Live shockwave",
        "\uD83E\uDD29_SAYEM_\uD83E\uDD70"
    ),
    NEON_PULSE(
        "sayem6t9_neon_pulse",
        "SAYEM6T9 Neon Pulse",
        "Beat shockwave • 3-zone bars • Chin sparks",
        "SAYEM6T9"
    ),
    AURORA_GLASS(
        "aurora_glass_wave",
        "Aurora Glass Wave",
        "Frosted glass core • Dual wave • Floating orbs",
        "SAYEM6T9"
    ),
    CYBER_WAVE_3D(
        "cyber_wave_3d",
        "CyberWave 3D Spectrum",
        "3D orbit ring • 36 spectrum bars • Beat particles",
        "CYBER 3D"
    ),
    AURORA_RIBBON(
        "aurora_wave_ribbon",
        "Aurora Wave Ribbon",
        "Dual sine ribbon • Neon gradient • Floating sparks",
        "AURORA"
    ),
    LASER_EQ_GRID(
        "laser_eq_grid",
        "Laser EQ Grid",
        "24 neon bars • Peak dots • Live beat response",
        "LASER EQ"
    );

    companion object {
        fun fromId(id: String?): VisualEffectType =
            entries.firstOrNull { it.id == id } ?: BEAT_RING
    }
}

enum class VideoFitMode(val label: String) {
    FIT("Fit Screen (100%)"),
    FILL("Full Screen (Fill)"),
    MEDIUM("Medium (80%)"),
    COMPACT("Compact (60%)")
}

enum class RepeatMode(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

@Immutable
data class EqualizerBandState(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minMb: Short,
    val maxMb: Short
)

@Immutable
data class ShareTransferItem(
    val id: String,
    val fileName: String,
    val totalBytes: Long,
    val transferredBytes: Long = 0L,
    val sha256: String = "",
    val isComplete: Boolean = false,
    val isFailed: Boolean = false,
    val statusText: String = "Waiting…"
)

@Immutable
data class DiscoveredPeer(
    val name: String,
    val host: String,
    val port: Int,
    val lastSeenMs: Long
)

sealed interface AppScreen {
    data object Home : AppScreen
    data class Browser(
        val title: String,
        val category: FileCategory = FileCategory.ALL,
        val folderPath: String? = null,
        val safTreeUri: String? = null,
        val safDocId: String? = null,
        val starredOnly: Boolean = false,
        val recentsOnly: Boolean = false,
        val openSearchFocused: Boolean = false
    ) : AppScreen

    data object AudioPlayer : AppScreen
    data class VideoPlayer(val item: NexFileItem) : AppScreen
    data object SafeFolder : AppScreen
    data object QuickShare : AppScreen
    data class ImageViewer(val items: List<NexFileItem>, val initialIndex: Int) : AppScreen
    data class PdfViewer(val item: NexFileItem) : AppScreen
    data class HtmlViewer(val item: NexFileItem) : AppScreen
    data class CodeEditor(val item: NexFileItem) : AppScreen
}

data class ConnectedFolder(
    val treeUri: String,
    val displayName: String
)

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024.0 && unitIdx < units.lastIndex) {
        value /= 1024.0
        unitIdx++
    }
    return if (unitIdx == 0) "$bytes B" else String.format(java.util.Locale.US, "%.1f %s", value, units[unitIdx])
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}
