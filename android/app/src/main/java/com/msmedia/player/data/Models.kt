package com.msmedia.player.data

import kotlinx.serialization.Serializable

fun parseQuickSkipSeconds(
    minutesInput: String,
    secondsInput: String,
    maxDurationMs: Long = 0L
): Int? {
    val secondsText = secondsInput.trim()
    val seconds = if (secondsText.isEmpty()) {
        0
    } else {
        parseWholeNumber(secondsText)?.takeIf { it in 1..60 } ?: return null
    }

    val minutesText = minutesInput.trim()
    if (minutesText.isEmpty()) return null
    val minutes = parseWholeNumber(minutesText) ?: return null
    if (minutes < 1) return null

    val totalSeconds = minutes.toLong() * 60L + seconds
    return if (
        totalSeconds in 1L..Int.MAX_VALUE.toLong() &&
        (maxDurationMs <= 0L || totalSeconds * 1000L <= maxDurationMs)
    ) {
        totalSeconds.toInt()
    } else {
        null
    }
}

private fun parseWholeNumber(input: String): Int? {
    val text = input.trim()
    if (text.isEmpty()) return null
    val normalized = StringBuilder(text.length)
    text.forEach { char ->
        val digit = char.digitToIntOrNull() ?: return null
        normalized.append(('0'.code + digit).toChar())
    }
    return normalized.toString().toIntOrNull()
}

/**
 * One entry in the playback queue.  The URI is always a real Android URI that
 * ExoPlayer can open (content://, file://, http(s)://, rtmp:// or a resolved
 * YouTube stream).
 */
@Serializable
data class MediaRef(
    val uri: String = "",
    val title: String = "",
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val isNetwork: Boolean = false,
    val isYouTube: Boolean = false,
    val sourceUrl: String = "",
    val headers: Map<String, String> = emptyMap(),
    val addedAt: Long = 0L
) {
    val displayTitle: String
        get() = title.ifBlank { uri.substringAfterLast('/').ifBlank { uri } }
}

@Serializable
data class Bookmark(
    val id: String = "",
    val name: String = "",
    val positionMs: Long = 0L,
    val createdAt: Long = 0L
)

object HistoryItemTypes {
    const val AUDIO = "audio"
    const val VIDEO = "video"
    const val FOLDER = "folder"
    const val URL = "url"
    const val YOUTUBE = "youtube"

    fun infer(ref: MediaRef, isVideo: Boolean): String = when {
        ref.isYouTube -> YOUTUBE
        ref.isNetwork -> URL
        isVideo || ref.mimeType.startsWith("video", ignoreCase = true) -> VIDEO
        else -> AUDIO
    }
}

/**
 * One independent open/playback operation recorded in the user's history log.
 * Repeated opens of the same file, folder, URL, or YouTube item are NEVER
 * merged or overwritten; each open gets its own [id] and exact [openedAt].
 */
@Serializable
data class HistoryOperation(
    val id: String = "",
    val uri: String = "",
    val title: String = "",
    val itemType: String = HistoryItemTypes.AUDIO,
    val mimeType: String = "",
    val isVideo: Boolean = false,
    val isNetwork: Boolean = false,
    val isYouTube: Boolean = false,
    val sourceUrl: String = "",
    val durationMs: Long = 0L,
    val openedAt: Long = 0L
) {
    val displayTitle: String
        get() = title.ifBlank { uri.substringAfterLast('/').ifBlank { uri } }

    fun toMediaRef(): MediaRef = MediaRef(
        uri = uri,
        title = title,
        mimeType = mimeType,
        durationMs = durationMs,
        isNetwork = isNetwork,
        isYouTube = isYouTube,
        sourceUrl = sourceUrl,
        addedAt = openedAt
    )
}

/**
 * One media item that the user started playing and has NOT yet finished.
 * Tracked strictly by actual playback state (added when playback starts,
 * updated with the latest position, and removed automatically upon actual
 * playback completion — independent of History and never based on a duration
 * threshold).
 */
@Serializable
data class IncompleteMediaItem(
    val uri: String = "",
    val title: String = "",
    val itemType: String = HistoryItemTypes.AUDIO,
    val mimeType: String = "",
    val isVideo: Boolean = false,
    val isNetwork: Boolean = false,
    val isYouTube: Boolean = false,
    val sourceUrl: String = "",
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val startedAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val displayTitle: String
        get() = title.ifBlank { uri.substringAfterLast('/').ifBlank { uri } }

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun toMediaRef(): MediaRef = MediaRef(
        uri = uri,
        title = title,
        mimeType = mimeType,
        durationMs = durationMs,
        isNetwork = isNetwork,
        isYouTube = isYouTube,
        sourceUrl = sourceUrl,
        addedAt = updatedAt
    )
}

/** Pure, deterministic history-operation rules (unit-tested on JVM). */
object HistoryOperationsLogic {
    fun recordOperation(
        current: List<HistoryOperation>,
        operation: HistoryOperation,
        maxEntries: Int = 1000
    ): List<HistoryOperation> {
        if (operation.uri.isBlank()) return current
        return (listOf(operation) + current)
            .sortedByDescending { it.openedAt }
            .take(maxEntries.coerceAtLeast(1))
    }

    fun otherOperationsFor(
        all: List<HistoryOperation>,
        target: HistoryOperation
    ): List<HistoryOperation> = all
        .filter { it.uri == target.uri && it.id != target.id }
        .sortedByDescending { it.openedAt }

    fun allOperationsForUri(
        all: List<HistoryOperation>,
        uri: String
    ): List<HistoryOperation> = all
        .filter { it.uri == uri }
        .sortedByDescending { it.openedAt }
}

/** Pure, state-driven incomplete-content lifecycle (no duration thresholds). */
object IncompleteMediaLogic {
    fun markStarted(
        current: List<IncompleteMediaItem>,
        item: IncompleteMediaItem,
        maxEntries: Int = 200
    ): List<IncompleteMediaItem> {
        if (item.uri.isBlank()) return current
        val existing = current.firstOrNull { it.uri == item.uri }
        val merged = item.copy(
            title = item.title.ifBlank { existing?.title.orEmpty() },
            mimeType = item.mimeType.ifBlank { existing?.mimeType.orEmpty() },
            sourceUrl = item.sourceUrl.ifBlank { existing?.sourceUrl.orEmpty() },
            durationMs = maxOf(item.durationMs, existing?.durationMs ?: 0L),
            lastPositionMs = if (item.lastPositionMs >= 0L) {
                item.lastPositionMs
            } else {
                existing?.lastPositionMs ?: 0L
            },
            startedAt = existing?.startedAt?.takeIf { it > 0L } ?: item.startedAt,
            updatedAt = maxOf(item.updatedAt, existing?.updatedAt ?: 0L)
        )
        return (listOf(merged) + current.filterNot { it.uri == item.uri })
            .sortedByDescending { it.updatedAt }
            .take(maxEntries.coerceAtLeast(1))
    }

    fun markCompleted(
        current: List<IncompleteMediaItem>,
        uri: String
    ): List<IncompleteMediaItem> {
        if (uri.isBlank()) return current
        return current.filterNot { it.uri == uri }
    }
}

/**
 * One persisted row in the on-device watch/listen history.  [listenedMs] is the
 * accumulated media time really played (seeking does not count), so the user
 * can see exactly how much of every file they consumed.
 */
@Serializable
data class HistoryEntry(
    val uri: String = "",
    val title: String = "",
    val mimeType: String = "",
    val isVideo: Boolean = false,
    val isNetwork: Boolean = false,
    val isYouTube: Boolean = false,
    val sourceUrl: String = "",
    val durationMs: Long = 0L,
    val listenedMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val firstPlayedAt: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 1
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (listenedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun toMediaRef(): MediaRef = MediaRef(
        uri = uri,
        title = title,
        mimeType = mimeType,
        durationMs = durationMs,
        isNetwork = isNetwork,
        isYouTube = isYouTube,
        sourceUrl = sourceUrl,
        addedAt = lastPlayedAt
    )
}

@Serializable
data class EqualizerSettings(
    val enabled: Boolean = false,
    val preset: String = "flat",
    val preamp: Int = 0,
    val customLevels: List<Float> = emptyList()
)

@Serializable
data class SubtitleSettings(
    val enabled: Boolean = true,
    val autoLoad: Boolean = true,
    val fontScale: Float = 1.0f,
    val textColor: String = "#FFFFFFFF",
    val backgroundColor: String = "#B3000000",
    val offsetMs: Long = 0L,
    val syncMode: String = "real_time",
    val encoding: String = "UTF-8",
    val ttsEnabled: Boolean = false,
    val ttsRate: Float = 1.0f,
    val ttsVolume: Float = 1.0f,
    val ttsMuteMediaAudio: Boolean = false
)

/** Advanced sleep-timer preferences. */
@Serializable
data class SleepTimerSettings(
    val fadeEnabled: Boolean = true,
    val fadeSeconds: Int = 20,
    val stopAfterCurrent: Boolean = false,
    val lastMinutes: Int = 30
)

/** Local automatic backup preferences. */
@Serializable
data class BackupSettings(
    val autoEnabled: Boolean = true,
    val intervalDays: Int = 7,
    val lastBackupAt: Long = 0L,
    val keepCount: Int = 3
)

@Serializable
data class NetworkSettings(
    val bufferMs: Int = 30_000,
    val timeoutMs: Int = 30_000,
    val userAgent: String = "MSMediaPlayer/2.0 (Android)",
    val useProxy: Boolean = false,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val proxyUser: String = "",
    val proxyPass: String = "",
    val youtubeApiKey: String = ""
)

@Serializable
data class AccessibilitySettings(
    val screenReaderSupport: Boolean = true,
    val announcePosition: Boolean = true,
    val haptics: Boolean = true,
    val largeControls: Boolean = false
)

@Serializable
data class PlaylistSettings(
    val autoLoad: Boolean = true,
    val saveOnExit: Boolean = true,
    val loopPlaylist: Boolean = false
)

@Serializable
data class SessionState(
    val items: List<MediaRef> = emptyList(),
    val index: Int = -1,
    val positionMs: Long = 0L
)

@Serializable
data class AppSettings(
    val language: String = "system",
    val theme: String = "light",
    val hardwareAcceleration: Boolean = true,
    val defaultVolume: Int = 100,
    val defaultSpeed: Float = 1.0f,
    val seekIntervalSec: Int = 10,
    val repeatMode: String = "off",
    val shuffle: Boolean = false,
    val autoplayNext: Boolean = true,
    val rememberPosition: Boolean = true,
    val startupBehavior: String = "empty",
    val equalizer: EqualizerSettings = EqualizerSettings(),
    val audioDelayMs: Int = 0,
    val subtitle: SubtitleSettings = SubtitleSettings(),
    val network: NetworkSettings = NetworkSettings(),
    val accessibility: AccessibilitySettings = AccessibilitySettings(),
    val playlist: PlaylistSettings = PlaylistSettings(),
    val sleepTimer: SleepTimerSettings = SleepTimerSettings(),
    val backup: BackupSettings = BackupSettings(),
    val favorites: List<MediaRef> = emptyList(),
    val quickSkipSec: Int = 30,
    val recentFiles: List<MediaRef> = emptyList(),
    val recentUrls: List<String> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val historyOperations: List<HistoryOperation> = emptyList(),
    val incompleteItems: List<IncompleteMediaItem> = emptyList(),
    val lastSession: SessionState = SessionState(),
    val bookmarks: Map<String, List<Bookmark>> = emptyMap(),
    val namedPlaylists: Map<String, List<MediaRef>> = emptyMap(),
    val resumePositions: Map<String, Long> = emptyMap(),
    val lastFolderUri: String = "",
    val videoResizeMode: String = "fit",
    val keepScreenOn: Boolean = true,
    val showNotification: Boolean = true,
    val autoPip: Boolean = false
)

object Languages {
    const val SYSTEM = "system"
    val codes = listOf("ar", "en", "fr", "it", "es", "pt", "tr")
    val nativeNames = mapOf(
        "ar" to "العربية",
        "en" to "English",
        "fr" to "Français",
        "it" to "Italiano",
        "es" to "Español",
        "pt" to "Português (Brasil)",
        "tr" to "Türkçe"
    )

    fun isSupported(code: String?): Boolean = code != null && code in codes
    fun isRtl(code: String): Boolean = code == "ar"
}

object StartupBehavior {
    const val EMPTY = "empty"
    const val LAST_FILE = "last_file"
    const val LAST_PLAYLIST = "last_playlist"
    const val RESUME = "resume"
    val all = listOf(EMPTY, LAST_FILE, LAST_PLAYLIST, RESUME)
}

object RepeatModes {
    const val OFF = "off"
    const val ONE = "one"
    const val ALL = "all"
    val all = listOf(OFF, ONE, ALL)
}

object Themes {
    const val SYSTEM = "system"
    const val DARK = "dark"
    const val LIGHT = "light"
    const val CONTRAST = "contrast"
    val all = listOf(SYSTEM, DARK, LIGHT, CONTRAST)
}

object ResizeModes {
    const val FIT = "fit"
    const val FILL = "fill"
    const val ZOOM = "zoom"
    const val RATIO_16_9 = "ratio16_9"
    const val RATIO_4_3 = "ratio4_3"
    val all = listOf(FIT, FILL, ZOOM, RATIO_16_9, RATIO_4_3)
}

object SubtitleSyncModes {
    const val REAL_TIME = "real_time"
    const val PARAGRAPH = "paragraph"
    val all = listOf(REAL_TIME, PARAGRAPH)
}

object SmartPlaylists {
    const val FAVORITES = "favorites"
    const val MOST_PLAYED = "most_played"
    const val RECENTLY_ADDED = "recently_added"
    const val UNFINISHED = "unfinished"
    val all = listOf(FAVORITES, MOST_PLAYED, RECENTLY_ADDED, UNFINISHED)
}

/**
 * Builds the four automatically maintained playlists from the persisted
 * library.  Keeping this pure makes the result deterministic and testable.
 */
object SmartPlaylistBuilder {
    fun items(settings: AppSettings, kind: String): List<MediaRef> = when (kind) {
        SmartPlaylists.FAVORITES -> settings.favorites.distinctBy { it.uri }

        SmartPlaylists.MOST_PLAYED -> settings.history
            .asSequence()
            .filter { it.playCount > 0 && it.uri.isNotBlank() }
            .sortedWith(
                compareByDescending<HistoryEntry> { it.playCount }
                    .thenByDescending { it.lastPlayedAt }
            )
            .take(MAX_SMART_ITEMS)
            .map { it.toMediaRef() }
            .toList()

        SmartPlaylists.RECENTLY_ADDED -> buildList {
            addAll(settings.recentFiles)
            addAll(
                settings.history.map {
                    it.toMediaRef().copy(
                        addedAt = it.firstPlayedAt.takeIf { first -> first > 0L }
                            ?: it.lastPlayedAt
                    )
                }
            )
        }
            .filter { it.uri.isNotBlank() }
            .distinctBy { it.uri }
            .sortedByDescending { it.addedAt }
            .take(MAX_SMART_ITEMS)

        SmartPlaylists.UNFINISHED -> if (settings.incompleteItems.isNotEmpty()) {
            settings.incompleteItems
                .asSequence()
                .filter { it.uri.isNotBlank() }
                .sortedByDescending { it.updatedAt }
                .take(MAX_SMART_ITEMS)
                .map { it.toMediaRef() }
                .toList()
        } else {
            settings.history
                .asSequence()
                .filter {
                    it.durationMs > 0L && it.listenedMs > 0L &&
                        it.listenedMs < it.durationMs - UNFINISHED_GUARD_MS
                }
                .sortedByDescending { it.lastPlayedAt }
                .take(MAX_SMART_ITEMS)
                .map { it.toMediaRef() }
                .toList()
        }

        else -> emptyList()
    }

    private const val MAX_SMART_ITEMS = 100
    private const val UNFINISHED_GUARD_MS = 5_000L
}
