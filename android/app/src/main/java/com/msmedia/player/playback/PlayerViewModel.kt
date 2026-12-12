package com.msmedia.player.playback

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.msmedia.player.MsMediaApp
import com.msmedia.player.data.AppSettings
import com.msmedia.player.data.BackupManager
import com.msmedia.player.data.EqualizerSettings
import com.msmedia.player.data.HistoryItemTypes
import com.msmedia.player.data.HistoryOperation
import com.msmedia.player.data.IncompleteMediaItem
import com.msmedia.player.data.MediaLibraryRepository
import com.msmedia.player.data.MediaLibraryState
import com.msmedia.player.data.MediaRef
import com.msmedia.player.data.RepeatModes
import com.msmedia.player.data.StartupBehavior
import com.msmedia.player.data.SubtitleSyncModes
import com.msmedia.player.i18n.I18n
import com.msmedia.player.subtitles.SubtitleCue
import com.msmedia.player.subtitles.SubtitleExportFormat
import com.msmedia.player.subtitles.SubtitleExporter
import com.msmedia.player.subtitles.SubtitleParser
import com.msmedia.player.util.MediaFiles
import com.msmedia.player.util.PlaylistIO
import com.msmedia.player.util.TimeFormat
import com.msmedia.player.youtube.YouTubeCaption
import com.msmedia.player.youtube.YouTubeResolver
import com.msmedia.player.youtube.YouTubeSearchItem
import com.msmedia.player.youtube.YouTubeSearchService
import org.schabi.newpipe.extractor.Page
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.io.IOException

data class TrackChoice(
    val key: String,
    val label: String,
    val selected: Boolean
)

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<MediaRef> = emptyList(),
    val currentIndex: Int = -1,
    val current: MediaRef? = null,
    val errorKey: String? = null,
    val errorDetail: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val hasVideo: Boolean = false,
    val subtitleName: String = "",
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val subtitleActive: String = "",
    val subtitleLoading: Boolean = false,
    val hasSubtitleTracks: Boolean = false,
    val sleepEndsAt: Long = 0L,
    val sleepMinutes: Int = 0,
    val abA: Long = 0L,
    val abB: Long = 0L,
    val youtubeResolving: Boolean = false,
    val artist: String = "",
    val album: String = "",
    val audioTracks: List<TrackChoice> = emptyList(),
    val videoTracks: List<TrackChoice> = emptyList()
) {
    val hasMedia: Boolean get() = current != null
    val isLive: Boolean get() = durationMs <= 0L
    val sleepActive: Boolean get() = sleepEndsAt > 0L

    /** True for real audio content, including audio files with embedded artwork. */
    val isAudioOnly: Boolean
        get() {
            val ref = current ?: return false
            if (ref.mimeType.startsWith("audio", ignoreCase = true)) return true
            if (ref.mimeType.startsWith("video", ignoreCase = true)) return false
            val path = ref.uri.substringBefore('?').substringBefore('#').lowercase(Locale.US)
            return AUDIO_ONLY_EXTENSIONS.any { path.endsWith(it) }
        }

    val hasSubtitlesAvailable: Boolean
        get() = subtitleCues.isNotEmpty() || hasSubtitleTracks

    /**
     * Video-only controls (PiP, fullscreen, aspect, mute and video tracks) must
     * never appear for audio playback.
     */
    val showVideoControls: Boolean get() = hasVideo && !isAudioOnly
}

private val AUDIO_ONLY_EXTENSIONS = listOf(
    ".mp3", ".m4a", ".m4b", ".aac", ".flac", ".wav", ".ogg", ".opus",
    ".wma", ".amr", ".ac3", ".dts", ".mid", ".midi", ".ape", ".alac",
    ".aiff", ".aif", ".au", ".ra", ".ram", ".mka", ".mp2", ".mpa", ".wv", ".tta"
)

data class UiMessage(
    val id: Long,
    val key: String,
    val args: List<String> = emptyList(),
    val isError: Boolean = false
)

data class ResumePromptInfo(
    val title: String,
    val positionMs: Long,
    val durationMs: Long
)

/** A backup read from disk and waiting for the user to pick what to restore. */
data class RestorePromptInfo(
    val createdAt: Long,
    val settings: AppSettings
)

/** Which categories of a backup the user wants to apply. */
data class RestoreSelection(
    val preferences: Boolean = true,
    val playlists: Boolean = true,
    val history: Boolean = true,
    val bookmarks: Boolean = true,
    val favorites: Boolean = true,
    val resumePositions: Boolean = true
) {
    val hasAny: Boolean
        get() = preferences || playlists || history || bookmarks || favorites || resumePositions
}

private data class PendingOpen(
    val refs: List<MediaRef> = emptyList(),
    val index: Int = 0,
    val play: Boolean = true,
    val positionMs: Long = 0L,
    val queueIndex: Int? = null,
    val ref: MediaRef? = null
)

@OptIn(UnstableApi::class)
data class YouTubeSearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val items: List<YouTubeSearchItem> = emptyList(),
    val hasMore: Boolean = false,
    val hasSearched: Boolean = false,
    val provider: String = "",
    val errorKey: String? = null,
    val errorDetail: String? = null
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MsMediaApp
    private val settingsRepository get() = app.settings
    private val libraryRepository = MediaLibraryRepository(application.applicationContext)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    val mediaLibrary: StateFlow<MediaLibraryState> = libraryRepository.state

    private val _youtubeSearch = MutableStateFlow(YouTubeSearchUiState())
    val youtubeSearch: StateFlow<YouTubeSearchUiState> = _youtubeSearch.asStateFlow()

    private var youtubeSearchJob: Job? = null
    private var ytNextPageToken: String? = null
    private var ytNextExtractorPage: Page? = null

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    private val _resumePrompt = MutableStateFlow<ResumePromptInfo?>(null)
    val resumePrompt: StateFlow<ResumePromptInfo?> = _resumePrompt.asStateFlow()

    private val _restorePrompt = MutableStateFlow<RestorePromptInfo?>(null)
    val restorePrompt: StateFlow<RestorePromptInfo?> = _restorePrompt.asStateFlow()

    private val _artwork = MutableStateFlow<Bitmap?>(null)
    val artwork: StateFlow<Bitmap?> = _artwork.asStateFlow()

    val eqState = EqBridge.state

    private var artworkJob: Job? = null
    private var lastArtworkHash: Int = 0

    private var pendingOpen: PendingOpen? = null
    private var lastHistoryUri: String = ""
    private var lastHistoryPositionMs: Long = 0L
    private var historyPendingMs: Long = 0L
    private var historyPendingPositionMs: Long = 0L
    private var historyRef: MediaRef? = null
    private var historyLastFlushAt: Long = 0L
    private var historySuppressedUri: String? = null
    private var lastObservedMediaUri: String = ""

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var connecting = false
    private var connectAttempts = 0
    private var tickerJob: Job? = null
    private var hasUserOpened = false
    private var restored = false
    private var lastNonZeroVolume = 1f
    private var subtitleTtsRestoreVolume: Float? = null
    private var paragraphCache: List<SubtitleCue> = emptyList()
    private var paragraphCacheMode: String = ""
    private var subtitleMediaKey: String = ""
    private var subtitleLoadGeneration = 0
    private val knownRefs = mutableMapOf<String, MediaRef>()
    private val audioOverrides = mutableMapOf<String, TrackSelectionOverride>()
    private val videoOverrides = mutableMapOf<String, TrackSelectionOverride>()
    private var messageCounter = 0L

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsLocale: Locale? = null
    private var lastSpokenSubtitle = ""

    /** Exposed for the PlayerView; only read on the main thread. */
    val player: MediaController? get() = controller

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
            refreshPosition()
            if (isPlaying) {
                val st = _state.value
                val ref = st.current
                if (ref != null && st.playbackState != Player.STATE_ENDED) {
                    lastObservedMediaUri = ref.uri
                    settingsRepository.markMediaIncomplete(
                        ref = ref,
                        isVideo = st.showVideoControls || guessIsVideo(ref),
                        durationMs = st.durationMs.takeIf { it > 0L } ?: ref.durationMs,
                        positionMs = st.positionMs
                    )
                }
            } else {
                flushHistory()
                stopTts()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            refreshPosition()
            if (playbackState == Player.STATE_ENDED) {
                flushHistory()
                val st = _state.value
                val hasAbLoop = st.abB > st.abA && st.abB > 0L
                val completedUri = st.current?.uri.orEmpty().ifBlank { lastObservedMediaUri }
                if (!hasAbLoop && completedUri.isNotBlank()) {
                    settingsRepository.markMediaCompleted(completedUri)
                }
                sendCommand(PlaybackCommands.SAVE_PROGRESS)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val previousUri = lastObservedMediaUri
            flushHistory()
            if (previousUri.isNotBlank() &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                settingsRepository.markMediaCompleted(previousUri)
            }
            artworkJob?.cancel()
            lastArtworkHash = 0
            _artwork.value = null
            _state.value = _state.value.copy(
                errorKey = null,
                errorDetail = null,
                abA = 0L,
                abB = 0L,
                artist = "",
                album = ""
            )
            refreshQueue()
            lastObservedMediaUri = _state.value.current?.uri.orEmpty()
            refreshMetadata(runCatching { controller?.mediaMetadata }.getOrNull())
            onMediaChanged(mediaItem)
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            refreshMetadata(mediaMetadata)
        }

        override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
            refreshTracks(tracks)
            refreshPosition()
        }

        override fun onCues(cueGroup: CueGroup) {
            val text = cueGroup.cues
                .mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                .joinToString(" ")
            if (text.isNotEmpty()) {
                _state.value = _state.value.copy(hasSubtitleTracks = true)
                if (_state.value.isPlaying) speakSubtitleIfNeeded(text)
                syncSubtitleTtsMute()
            }
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            _state.value = _state.value.copy(
                videoWidth = videoSize.width,
                videoHeight = videoSize.height,
                hasVideo = videoSize.width > 0 && videoSize.height > 0
            )
        }

        override fun onPlayerError(error: PlaybackException) {
            val key = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "error_network"
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> "error_source"
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES -> "error_decode"
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> "error_unsupported"
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "error_file_not_found"
                else -> "error_unknown"
            }
            _state.value = _state.value.copy(
                errorKey = key,
                errorDetail = "${error.errorCodeName}: ${error.message.orEmpty()}".trim()
            )
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.value = _state.value.copy(repeatMode = repeatMode)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.value = _state.value.copy(shuffle = shuffleModeEnabled)
        }

        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
            _state.value = _state.value.copy(speed = playbackParameters.speed)
        }

        override fun onVolumeChanged(volume: Float) {
            _state.value = _state.value.copy(volume = volume)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            refreshPosition()
        }
    }

    private fun subtitleTtsMuteRequested(): Boolean {
        val subtitle = settingsRepository.value.subtitle
        val state = _state.value
        return subtitle.enabled &&
            subtitle.ttsEnabled &&
            subtitle.ttsMuteMediaAudio &&
            state.showVideoControls &&
            state.hasSubtitlesAvailable
    }

    private fun syncSubtitleTtsMute() {
        if (subtitleTtsMuteRequested()) {
            if (subtitleTtsRestoreVolume == null) {
                subtitleTtsRestoreVolume =
                    _state.value.volume.takeIf { it > 0f } ?: lastNonZeroVolume
            }
            if (_state.value.volume > 0f) {
                withController { it.volume = 0f }
                _state.value = _state.value.copy(volume = 0f)
            }
            return
        }

        val restoreVolume = subtitleTtsRestoreVolume ?: return
        subtitleTtsRestoreVolume = null
        setVolume(restoreVolume)
    }

    init {
        connect()
        startTicker()
        autoBackupIfNeeded()
    }

    // ------------------------------------------------------------------
    // Connection
    // ------------------------------------------------------------------

    fun reconnect() {
        if (controller != null || connecting) return
        connectAttempts = 0
        connect()
    }

    @OptIn(UnstableApi::class)
    private fun connect() {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            connecting = false
            try {
                val c = future.get()
                controller = c
                c.addListener(playerListener)
                connectAttempts = 0
                applyDefaults(c)
                _state.value = _state.value.copy(connected = true, errorKey = null)
                refreshAll()
                syncSubtitleTtsMute()
                maybeRestoreSession()
            } catch (_: Throwable) {
                controller = null
                _state.value = _state.value.copy(connected = false)
                connectAttempts++
                if (connectAttempts <= 10) {
                    viewModelScope.launch {
                        delay(2_000L)
                        connect()
                    }
                } else {
                    emit("service_disconnected", isError = true)
                }
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private fun applyDefaults(controller: MediaController) {
        val settings = settingsRepository.value
        try {
            val volume = settings.defaultVolume.coerceIn(0, 100) / 100f
            controller.volume = volume
            if (volume > 0f) lastNonZeroVolume = volume
            controller.playbackParameters = androidx.media3.common.PlaybackParameters(
                settings.defaultSpeed.coerceIn(0.25f, 4f),
                1.0f
            )
            controller.shuffleModeEnabled = settings.shuffle
            controller.repeatMode = when (settings.repeatMode) {
                RepeatModes.ONE -> Player.REPEAT_MODE_ONE
                RepeatModes.ALL -> Player.REPEAT_MODE_ALL
                else -> Player.REPEAT_MODE_OFF
            }
        } catch (_: Throwable) {
        }
    }

    private fun maybeRestoreSession() {
        if (restored) return
        restored = true
        if (hasUserOpened) return
        val settings = settingsRepository.value
        if (settings.startupBehavior == StartupBehavior.EMPTY) return
        val session = settings.lastSession
        val candidates = session.items.filterNot { it.isYouTube }
        if (candidates.isEmpty()) return
        val index = session.index.coerceIn(0, candidates.lastIndex)
        val position = if (settings.startupBehavior == StartupBehavior.RESUME ||
            settings.startupBehavior == StartupBehavior.LAST_FILE
        ) {
            session.positionMs.coerceAtLeast(0L)
        } else {
            0L
        }
        try {
            controller?.setMediaItems(candidates.map(::toMediaItem), index, position)
            controller?.prepare()
            refreshAll()
        } catch (_: Throwable) {
        }
    }

    // ------------------------------------------------------------------
    // Ticker
    // ------------------------------------------------------------------

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                refreshPosition()
                val hasSubtitles = _state.value.subtitleCues.isNotEmpty()
                val delayMs = when {
                    _state.value.isPlaying && hasSubtitles -> 120L
                    _state.value.isPlaying -> 250L
                    hasSubtitles -> 350L
                    else -> 700L
                }
                delay(delayMs)
            }
        }
    }

    private fun refreshPosition() {
        val c = controller ?: return
        val current = _state.value
        val rawPosition = runCatching { c.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
        val duration = runCatching { c.duration }.getOrDefault(0L)
            .let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        val resolvedDuration = if (duration > 0L) duration else current.durationMs
        val position = if (resolvedDuration > 0L) rawPosition.coerceAtMost(resolvedDuration) else rawPosition
        val buffered = runCatching { c.bufferedPosition }.getOrDefault(0L)
        val playing = runCatching { c.isPlaying }.getOrDefault(false)
        val playbackState = runCatching { c.playbackState }.getOrDefault(Player.STATE_IDLE)
        val videoSize = runCatching { c.videoSize }.getOrNull()
        val hasVideoTrack = runCatching {
            c.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
        }.getOrDefault(false)
        val active = activeSubtitle(position)
        if (playing) speakSubtitleIfNeeded(active)
        val now = System.currentTimeMillis()
        val sleepEndsAt = if (current.sleepEndsAt > 0 && now >= current.sleepEndsAt) 0L else current.sleepEndsAt
        val sleepMinutes = if (sleepEndsAt == 0L) 0 else current.sleepMinutes
        _state.value = current.copy(
            positionMs = position,
            durationMs = if (duration > 0) duration else current.durationMs,
            bufferedMs = buffered,
            isPlaying = playing,
            isBuffering = playbackState == Player.STATE_BUFFERING,
            playbackState = playbackState,
            hasVideo = hasVideoTrack || (videoSize?.width ?: 0) > 0,
            videoWidth = videoSize?.width ?: current.videoWidth,
            videoHeight = videoSize?.height ?: current.videoHeight,
            subtitleActive = active,
            sleepEndsAt = sleepEndsAt,
            sleepMinutes = sleepMinutes
        )
        syncSubtitleTtsMute()
        updateHistoryTick(position, playing)
    }

    /**
     * Counts real playback progress in media time.  A jump caused by seeking is
     * larger than the ticker window and is deliberately ignored, so the stored
     * amount is exactly what was listened to / watched.
     */
    private fun updateHistoryTick(positionMs: Long, playing: Boolean) {
        val ref = _state.value.current
        val uri = ref?.uri.orEmpty()
        val suppressed = historySuppressedUri
        if (suppressed != null && uri.isNotEmpty() && uri != suppressed) {
            // A different item started; a removed/cleared entry may be recorded again.
            historySuppressedUri = null
        }
        val recordable = uri != historySuppressedUri
        if (playing && ref != null && recordable) {
            val delta = if (uri == lastHistoryUri) positionMs - lastHistoryPositionMs else 0L
            if (delta in 1L..HISTORY_MAX_TICK_MS) {
                historyPendingMs += delta
                historyPendingPositionMs = positionMs
                historyRef = ref
            }
            val now = System.currentTimeMillis()
            if (historyPendingMs > 0L && now - historyLastFlushAt >= HISTORY_FLUSH_INTERVAL_MS) {
                flushHistory()
            }
        } else if (historyPendingMs > 0L) {
            flushHistory()
        }
        lastHistoryUri = uri
        lastHistoryPositionMs = positionMs
    }

    private fun flushHistory() {
        val ref = historyRef
        val delta = historyPendingMs
        val position = historyPendingPositionMs
        historyPendingMs = 0L
        historyRef = null
        historyLastFlushAt = System.currentTimeMillis()
        if (ref == null || delta <= 0L) return
        val current = _state.value
        val same = current.current?.uri == ref.uri
        val duration = if (same && current.durationMs > 0L) current.durationMs else ref.durationMs
        val isVideo = (same && current.showVideoControls) ||
            ref.mimeType.startsWith("video", ignoreCase = true)
        settingsRepository.recordPlayback(
            ref = ref,
            isVideo = isVideo,
            durationMs = duration,
            listenedDeltaMs = delta,
            positionMs = position
        )
        if (!same || current.playbackState != Player.STATE_ENDED) {
            settingsRepository.markMediaIncomplete(
                ref = ref,
                isVideo = isVideo,
                durationMs = duration,
                positionMs = position
            )
        }
        if (duration > 0L && position >= duration - ResumePolicy.RESUME_END_GUARD_MS) {
            settingsRepository.saveResumePosition(ref.uri, 0L)
        } else if (position >= 1_000L) {
            settingsRepository.saveResumePosition(ref.uri, position)
        }
    }

    private fun refreshAll() {
        val c = controller ?: return
        _state.value = _state.value.copy(
            speed = runCatching { c.playbackParameters.speed }.getOrDefault(1f),
            volume = runCatching { c.volume }.getOrDefault(1f),
            shuffle = runCatching { c.shuffleModeEnabled }.getOrDefault(false),
            repeatMode = runCatching { c.repeatMode }.getOrDefault(Player.REPEAT_MODE_OFF)
        )
        refreshQueue()
        refreshMetadata(runCatching { c.mediaMetadata }.getOrNull())
        refreshTracks(runCatching { c.currentTracks }.getOrNull())
        refreshPosition()
    }

    private fun refreshMetadata(metadata: MediaMetadata?) {
        val artist = metadata?.artist?.toString()?.trim().orEmpty()
        val album = metadata?.albumTitle?.toString()?.trim().orEmpty()
        val current = _state.value
        if (artist != current.artist || album != current.album) {
            _state.value = current.copy(artist = artist, album = album)
        }
        val bytes = metadata?.artworkData
        if (bytes == null || bytes.isEmpty()) {
            if (lastArtworkHash != 0 || _artwork.value != null) {
                artworkJob?.cancel()
                lastArtworkHash = 0
                _artwork.value = null
            }
            return
        }
        val hash = bytes.contentHashCode()
        if (hash == lastArtworkHash && _artwork.value != null) return
        lastArtworkHash = hash
        artworkJob?.cancel()
        artworkJob = viewModelScope.launch(Dispatchers.Default) {
            val decoded = decodeBoundedArtwork(bytes, maxDim = 512)
            _artwork.value = decoded
        }
    }

    private fun decodeBoundedArtwork(bytes: ByteArray, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return null
            var sampleSize = 1
            while (width / sampleSize > maxDim * 2 || height / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun refreshQueue() {
        val c = controller ?: return
        val items = try {
            (0 until c.mediaItemCount).map { index -> refFromItem(c.getMediaItemAt(index)) }
        } catch (_: Throwable) {
            return
        }
        val index = runCatching { c.currentMediaItemIndex }.getOrDefault(-1)
        _state.value = _state.value.copy(
            queue = items,
            currentIndex = index,
            current = items.getOrNull(index)
        )
    }

    private fun refreshTracks(tracks: androidx.media3.common.Tracks?) {
        val c = controller ?: return
        val source = tracks ?: runCatching { c.currentTracks }.getOrNull() ?: return
        val parameters = runCatching { c.trackSelectionParameters }.getOrNull()
        val overrides = parameters?.overrides.orEmpty()
        audioOverrides.clear()
        videoOverrides.clear()

        val audio = mutableListOf(TrackChoice("auto", "Auto", overrides.values.none { it.type == C.TRACK_TYPE_AUDIO }))
        val video = mutableListOf(TrackChoice("auto", "Auto", overrides.values.none { it.type == C.TRACK_TYPE_VIDEO }))
        val hasSubtitleTracks = source.groups.any {
            it.type == C.TRACK_TYPE_TEXT && it.isSupported
        }

        source.groups.forEach { group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val key = "a:${System.identityHashCode(group.mediaTrackGroup)}:$i"
                        audioOverrides[key] = TrackSelectionOverride(group.mediaTrackGroup, i)
                        audio += TrackChoice(
                            key = key,
                            label = audioLabel(group, i),
                            selected = overrides.values.any {
                                it.type == C.TRACK_TYPE_AUDIO &&
                                    it.mediaTrackGroup == group.mediaTrackGroup &&
                                    it.trackIndices.contains(i)
                            }
                        )
                    }
                }
                C.TRACK_TYPE_VIDEO -> {
                    for (i in 0 until group.length) {
                        val key = "v:${System.identityHashCode(group.mediaTrackGroup)}:$i"
                        videoOverrides[key] = TrackSelectionOverride(group.mediaTrackGroup, i)
                        video += TrackChoice(
                            key = key,
                            label = videoLabel(group, i),
                            selected = overrides.values.any {
                                it.type == C.TRACK_TYPE_VIDEO &&
                                    it.mediaTrackGroup == group.mediaTrackGroup &&
                                    it.trackIndices.contains(i)
                            }
                        )
                    }
                }
            }
        }
        _state.value = _state.value.copy(
            audioTracks = audio,
            videoTracks = video,
            hasSubtitleTracks = hasSubtitleTracks
        )
    }

    @OptIn(UnstableApi::class)
    private fun audioLabel(
        group: androidx.media3.common.Tracks.Group,
        index: Int
    ): String {
        val format = group.getTrackFormat(index)
        val label = format.label?.toString()?.takeIf { it.isNotBlank() }
        val language = format.language?.takeIf { it.isNotBlank() }
        val mime = format.sampleMimeType?.substringAfterLast('/')?.uppercase(Locale.US)
        val parts = mutableListOf<String>()
        parts += label ?: language?.uppercase(Locale.US) ?: mime ?: "Audio"
        if (label != null && language != null) parts += language.uppercase(Locale.US)
        format.channelCount.takeIf { it > 0 }?.let { parts += "$it ch" }
        if (format.bitrate > 0) parts += "${format.bitrate / 1000} kbps"
        return parts.joinToString(" · ")
    }

    private fun videoLabel(
        group: androidx.media3.common.Tracks.Group,
        index: Int
    ): String {
        val format = group.getTrackFormat(index)
        val parts = mutableListOf<String>()
        format.label?.toString()?.takeIf { it.isNotBlank() }?.let { parts += it }
        if (format.width > 0 && format.height > 0) parts += "${format.width}×${format.height}"
        if (format.frameRate > 0) parts += "${format.frameRate.toInt()} fps"
        if (parts.isEmpty()) parts += format.sampleMimeType ?: "Video"
        return parts.joinToString(" · ")
    }

    private fun refFromItem(item: MediaItem): MediaRef {
        val id = item.mediaId
        knownRefs[id]?.let { return it }
        val isYouTube = id.startsWith("yt:")
        val uri = runCatching { item.localConfiguration?.uri?.toString().orEmpty() }.getOrDefault("")
        val title = runCatching { item.mediaMetadata.title?.toString().orEmpty() }.getOrDefault("")
        return MediaRef(
            uri = id.ifBlank { uri },
            title = title,
            mimeType = runCatching { item.localConfiguration?.mimeType.orEmpty() }.getOrDefault(""),
            isNetwork = isYouTube || uri.startsWith("http", true) ||
                uri.startsWith("rtsp", true) || uri.startsWith("rtmp", true),
            isYouTube = isYouTube,
            sourceUrl = if (isYouTube) id.removePrefix("yt:") else uri,
            addedAt = System.currentTimeMillis()
        )
    }

    private fun toMediaItem(ref: MediaRef): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(ref.displayTitle)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .build()
        val builder = MediaItem.Builder()
            .setUri(ref.uri)
            .setMediaId(ref.uri)
            .setMediaMetadata(metadata)
        if (ref.mimeType.isNotBlank() && ref.mimeType != "application/octet-stream") {
            try {
                builder.setMimeType(ref.mimeType)
            } catch (_: Throwable) {
            }
        }
        return builder.build()
    }

    // ------------------------------------------------------------------
    // Opening media
    // ------------------------------------------------------------------

    fun openPickedUris(uris: List<Uri>, play: Boolean = true, addToQueue: Boolean = false) {
        if (uris.isEmpty()) return
        hasUserOpened = true
        viewModelScope.launch {
            val refs = withContext(Dispatchers.IO) {
                uris.mapNotNull { uriToRef(it) }
            }
            if (refs.isEmpty()) {
                emit("open_failed", isError = true)
                return@launch
            }
            if (addToQueue) addRefsToQueue(refs) else openMediaRefs(refs, 0, play)
        }
    }

    fun openFolder(treeUri: Uri, play: Boolean = true) {
        hasUserOpened = true
        viewModelScope.launch {
            val (folderName, refs) = withContext(Dispatchers.IO) {
                MediaFiles.takePersistableTreePermission(app, treeUri)
                val name = runCatching { DocumentFile.fromTreeUri(app, treeUri)?.name }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
                    ?: treeUri.toString()
                name to MediaFiles.folderMediaFiles(app, treeUri).mapNotNull { uriToRef(it) }
            }
            if (refs.isEmpty()) {
                emit("open_failed", isError = true)
                return@launch
            }
            settingsRepository.update { it.copy(lastFolderUri = treeUri.toString()) }
            settingsRepository.recordHistoryOperation(
                uri = treeUri.toString(),
                title = folderName,
                itemType = HistoryItemTypes.FOLDER
            )
            openMediaRefs(refs, 0, play)
        }
    }

    fun isFavorite(uri: String?): Boolean {
        return uri != null && settingsRepository.isFavorite(uri)
    }

    fun toggleFavorite() {
        _state.value.current?.let { toggleFavorite(it) }
    }

    fun toggleFavorite(ref: MediaRef) {
        val added = settingsRepository.toggleFavorite(ref)
        emit(if (added) "favorite_added" else "favorite_removed")
    }

    fun openUrl(url: String, title: String, play: Boolean = true, addToQueue: Boolean = false) {
        val trimmed = url.trim()
        if (!isSupportedUrl(trimmed)) {
            emit("invalid_url", isError = true)
            return
        }
        if (YouTubeResolver.isYouTubeUrl(trimmed)) {
            playYouTube(trimmed, audioOnly = false, play = play)
            return
        }
        hasUserOpened = true
        val name = title.trim().ifBlank {
            MediaFiles.fileNameFromUrl(trimmed) ?: trimmed
        }
        var mime = MediaFiles.guessMime(name)
        if (mime == "application/octet-stream") {
            mime = MediaFiles.guessMime(trimmed)
        }
        val ref = MediaRef(
            uri = trimmed,
            title = name,
            mimeType = if (mime == "application/octet-stream") "" else mime,
            isNetwork = true,
            addedAt = System.currentTimeMillis()
        )
        settingsRepository.addRecentUrl(trimmed)
        if (addToQueue) addRefsToQueue(listOf(ref)) else openMediaRefs(listOf(ref), 0, play)
    }

    private fun uriToRef(uri: Uri): MediaRef? {
        return try {
            if (uri.scheme == "content") {
                MediaFiles.takePersistableReadPermission(app, uri)
            }
            val name = MediaFiles.displayName(app, uri)
            val mime = MediaFiles.mimeType(app, uri)
            val network = MediaFiles.isNetwork(uri)
            val duration = if (network) 0L else MediaFiles.durationMs(app, uri)
            MediaRef(
                uri = uri.toString(),
                title = name,
                mimeType = if (mime == "application/octet-stream") "" else mime,
                durationMs = duration,
                isNetwork = network,
                addedAt = System.currentTimeMillis()
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun openMediaRefs(refs: List<MediaRef>, startIndex: Int = 0, play: Boolean = true, positionMs: Long = 0L) {
        val youtube = refs.filter { it.isYouTube }
        if (refs.size == 1 && youtube.size == 1) {
            playYouTube(youtube.first().sourceUrl, audioOnly = false, play = play)
            return
        }
        val playable = refs.filterNot { it.isYouTube }
        if (playable.isEmpty()) {
            emit("youtube_error", isError = true)
            return
        }
        val index = startIndex.coerceIn(0, playable.lastIndex)
        if (positionMs <= 0L) {
            val ref = playable[index]
            val saved = settingsRepository.resumePosition(ref.uri)
            if (shouldOfferResume(ref, saved)) {
                val resumePosition = ResumePolicy.computeResumePosition(saved, ref.durationMs)
                pendingOpen = PendingOpen(
                    refs = playable,
                    index = index,
                    play = play,
                    positionMs = resumePosition,
                    ref = ref
                )
                _resumePrompt.value = ResumePromptInfo(
                    title = ref.displayTitle,
                    positionMs = resumePosition,
                    durationMs = ref.durationMs
                )
                return
            }
        }
        doOpenMediaRefs(playable, index, play, positionMs)
    }

    private fun doOpenMediaRefs(
        refs: List<MediaRef>,
        index: Int,
        play: Boolean,
        positionMs: Long
    ) {
        hasUserOpened = true
        refs.forEach { knownRefs[it.uri] = it }
        historySuppressedUri = null
        if (play) {
            refs.getOrNull(index)?.let { ref ->
                val video = guessIsVideo(ref)
                settingsRepository.addRecentFile(ref)
                settingsRepository.touchHistory(ref, video, ref.durationMs)
                settingsRepository.recordHistoryOperation(
                    uri = ref.uri,
                    title = ref.displayTitle,
                    itemType = HistoryItemTypes.infer(ref, video),
                    mimeType = ref.mimeType,
                    isVideo = video,
                    isNetwork = ref.isNetwork,
                    isYouTube = ref.isYouTube,
                    sourceUrl = ref.sourceUrl,
                    durationMs = ref.durationMs
                )
                settingsRepository.markMediaIncomplete(
                    ref = ref,
                    isVideo = video,
                    durationMs = ref.durationMs,
                    positionMs = positionMs.coerceAtLeast(0L)
                )
                lastObservedMediaUri = ref.uri
            }
        }
        withController { controller ->
            controller.setMediaItems(refs.map(::toMediaItem), index, positionMs.coerceAtLeast(0L))
            controller.prepare()
            if (play) controller.play()
            refreshAll()
        }
    }

    fun playMediaRef(ref: MediaRef, play: Boolean = true) {
        if (ref.isYouTube) {
            playYouTube(ref.sourceUrl, audioOnly = false, play = play)
            return
        }
        openMediaRefs(listOf(ref), 0, play)
    }

    fun playIndex(index: Int) {
        val ref = _state.value.queue.getOrNull(index) ?: return
        val saved = settingsRepository.resumePosition(ref.uri)
        if (shouldOfferResume(ref, saved)) {
            val resumePosition = ResumePolicy.computeResumePosition(saved, ref.durationMs)
            pendingOpen = PendingOpen(
                positionMs = resumePosition,
                queueIndex = index,
                ref = ref
            )
            _resumePrompt.value = ResumePromptInfo(
                title = ref.displayTitle,
                positionMs = resumePosition,
                durationMs = ref.durationMs
            )
            return
        }
        withController { controller -> playQueueIndex(controller, index, 0L) }
    }

    private fun playQueueIndex(controller: MediaController, index: Int, positionMs: Long) {
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekTo(index, positionMs.coerceAtLeast(0L))
        controller.prepare()
        controller.play()
        refreshAll()
        historySuppressedUri = null
        _state.value.queue.getOrNull(index)?.let { ref ->
            val video = guessIsVideo(ref)
            settingsRepository.addRecentFile(ref)
            settingsRepository.touchHistory(ref, video, ref.durationMs)
            settingsRepository.recordHistoryOperation(
                uri = ref.uri,
                title = ref.displayTitle,
                itemType = HistoryItemTypes.infer(ref, video),
                mimeType = ref.mimeType,
                isVideo = video,
                isNetwork = ref.isNetwork,
                isYouTube = ref.isYouTube,
                sourceUrl = ref.sourceUrl,
                durationMs = ref.durationMs
            )
            settingsRepository.markMediaIncomplete(
                ref = ref,
                isVideo = video,
                durationMs = ref.durationMs,
                positionMs = positionMs.coerceAtLeast(0L)
            )
            lastObservedMediaUri = ref.uri
        }
    }

    fun resumePending() = resolvePendingPrompt(resume = true)

    fun startPendingFromBeginning() = resolvePendingPrompt(resume = false)

    private fun resolvePendingPrompt(resume: Boolean) {
        val pending = pendingOpen ?: return
        pendingOpen = null
        _resumePrompt.value = null
        val position = if (resume) pending.positionMs else 0L
        val queueIndex = pending.queueIndex
        if (queueIndex != null) {
            withController { controller -> playQueueIndex(controller, queueIndex, position) }
        } else {
            doOpenMediaRefs(pending.refs, pending.index, pending.play, position)
        }
    }

    private fun shouldOfferResume(ref: MediaRef, savedPositionMs: Long): Boolean {
        return ResumePolicy.shouldOfferResume(
            savedPositionMs = savedPositionMs,
            durationMs = ref.durationMs,
            rememberPosition = settingsRepository.value.rememberPosition,
            isYouTube = ref.isYouTube,
            isNetwork = ref.isNetwork
        )
    }

    private fun guessIsVideo(ref: MediaRef): Boolean {
        if (ref.mimeType.startsWith("video", ignoreCase = true)) return true
        if (ref.mimeType.startsWith("audio", ignoreCase = true)) return false
        val path = ref.uri.substringBefore('?').lowercase(Locale.US)
        return VIDEO_EXTENSIONS.any { path.endsWith(it) }
    }

    fun continueLastSession(play: Boolean = true) {
        val session = settingsRepository.value.lastSession
        if (session.items.isEmpty()) {
            emit("queue_empty")
            return
        }
        val current = session.items.getOrNull(session.index)
        if (current != null && current.isYouTube) {
            playYouTube(current.sourceUrl, audioOnly = false, play = play)
            return
        }
        val playable = session.items.filterNot { it.isYouTube }
        if (playable.isEmpty()) {
            emit("queue_empty")
            return
        }
        val currentId = current?.uri
        val index = playable.indexOfFirst { it.uri == currentId }.takeIf { it >= 0 } ?: 0
        val targetRef = playable[index]
        val resumePosition = ResumePolicy.computeResumePosition(session.positionMs, targetRef.durationMs)
        doOpenMediaRefs(playable, index, play, resumePosition)
    }

    fun addRefsToQueue(refs: List<MediaRef>) {
        val playable = refs.filterNot { it.isYouTube }
        if (playable.isEmpty()) return
        playable.forEach { knownRefs[it.uri] = it }
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                controller.setMediaItems(playable.map(::toMediaItem))
                controller.prepare()
            } else {
                controller.addMediaItems(playable.map(::toMediaItem))
                if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
            }
            refreshQueue()
            emit("file_added")
        }
    }

    fun removeQueueItem(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                refreshQueue()
            }
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        withController { controller ->
            if (from in 0 until controller.mediaItemCount && to in 0 until controller.mediaItemCount) {
                controller.moveMediaItem(from, to)
                refreshQueue()
            }
        }
    }

    fun clearQueue() {
        flushHistory()
        withController { controller ->
            controller.pause()
            controller.clearMediaItems()
            _state.value = _state.value.copy(queue = emptyList(), currentIndex = -1, current = null)
            clearSubtitleInternal()
            emit("queue_cleared")
        }
    }

    // ------------------------------------------------------------------
    // YouTube
    // ------------------------------------------------------------------

    fun playYouTube(
        url: String,
        audioOnly: Boolean = false,
        play: Boolean = true,
        startPositionMs: Long = 0L
    ) {
        if (!YouTubeResolver.isYouTubeUrl(url)) {
            _state.value = _state.value.copy(
                youtubeResolving = false,
                errorKey = "youtube_invalid_url",
                errorDetail = url.take(120)
            )
            emit("youtube_invalid_url", isError = true)
            return
        }
        hasUserOpened = true
        historySuppressedUri = null
        _state.value = _state.value.copy(
            youtubeResolving = true,
            errorKey = null,
            errorDetail = null
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { YouTubeResolver.resolve(url, settingsRepository.value.network) }
            }
            _state.value = _state.value.copy(youtubeResolving = false)
            result.onSuccess { stream ->
                settingsRepository.addRecentUrl(url)
                val useAudioOnly = audioOnly || stream.audioOnly
                val ref = MediaRef(
                    uri = "yt:${stream.sourceUrl}",
                    title = stream.title,
                    mimeType = if (useAudioOnly) stream.bestAudioMime else stream.videoMime,
                    durationMs = stream.durationMs,
                    isNetwork = true,
                    isYouTube = true,
                    sourceUrl = stream.sourceUrl,
                    headers = stream.headers,
                    addedAt = System.currentTimeMillis()
                )
                knownRefs[ref.uri] = ref
                settingsRepository.touchHistory(
                    ref = ref,
                    isVideo = !useAudioOnly,
                    durationMs = stream.durationMs
                )
                settingsRepository.recordHistoryOperation(
                    uri = ref.uri,
                    title = ref.displayTitle,
                    itemType = HistoryItemTypes.YOUTUBE,
                    mimeType = ref.mimeType,
                    isVideo = !useAudioOnly,
                    isNetwork = true,
                    isYouTube = true,
                    sourceUrl = stream.sourceUrl,
                    durationMs = stream.durationMs
                )
                settingsRepository.markMediaIncomplete(
                    ref = ref,
                    isVideo = !useAudioOnly,
                    durationMs = stream.durationMs,
                    positionMs = startPositionMs.coerceAtLeast(0L)
                )
                lastObservedMediaUri = ref.uri
                val headersBundle = Bundle().apply {
                    stream.headers.forEach { (key, value) -> putString(key, value) }
                }
                val args = bundleOf(
                    PlaybackCommands.EXTRA_VIDEO_URL to if (useAudioOnly) "" else stream.videoUrl,
                    PlaybackCommands.EXTRA_AUDIO_URL to if (useAudioOnly) stream.bestAudioUrl else stream.audioUrl,
                    PlaybackCommands.EXTRA_MIME_VIDEO to stream.videoMime,
                    PlaybackCommands.EXTRA_MIME_AUDIO to if (useAudioOnly) stream.bestAudioMime else stream.audioMime,
                    PlaybackCommands.EXTRA_TITLE to stream.title,
                    PlaybackCommands.EXTRA_SOURCE_URL to stream.sourceUrl,
                    PlaybackCommands.EXTRA_DURATION_MS to stream.durationMs,
                    PlaybackCommands.EXTRA_POSITION_MS to startPositionMs.coerceAtLeast(0L),
                    PlaybackCommands.EXTRA_AUDIO_ONLY to useAudioOnly,
                    PlaybackCommands.EXTRA_AUTOPLAY to play,
                    PlaybackCommands.EXTRA_HEADERS to headersBundle
                )
                sendCommand(PlaybackCommands.PLAY_YOUTUBE, args) {
                    viewModelScope.launch {
                        delay(250L)
                        refreshAll()
                        if (!useAudioOnly) {
                            stream.caption?.let { loadYouTubeCaption(ref, it) }
                        }
                    }
                }
            }.onFailure { err ->
                val root = generateSequence(err) { it.cause }.last()
                val key = when {
                    root is java.net.SocketTimeoutException ||
                        err.message?.contains("timeout", ignoreCase = true) == true -> "youtube_timeout"
                    root is java.net.UnknownHostException ||
                        root is java.net.ConnectException -> "error_network"
                    else -> "youtube_error"
                }
                _state.value = _state.value.copy(
                    errorKey = key,
                    errorDetail = err.localizedMessage?.take(160)
                )
                emit(key, isError = true)
            }
        }
    }

    // ------------------------------------------------------------------
    // Playback controls
    // ------------------------------------------------------------------

    fun play() = withController { it.play() }

    fun pause() = withController { it.pause() }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) controller.pause() else {
                if (controller.playbackState == Player.STATE_ENDED) controller.seekToDefaultPosition()
                controller.prepare()
                controller.play()
            }
        }
    }

    fun stop() {
        flushHistory()
        withController { controller ->
            controller.pause()
            controller.seekTo(0L)
        }
    }

    fun next() = withController { controller ->
        if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
    }

    fun previous() = withController { controller ->
        if (controller.hasPreviousMediaItem()) controller.seekToPreviousMediaItem()
        else controller.seekTo(0L)
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val duration = controller.duration.takeIf { it > 0 && it != C.TIME_UNSET }
            val target = if (duration != null) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
            controller.seekTo(target)
            refreshPosition()
        }
    }

    fun seekBy(deltaMs: Long) {
        withController { controller ->
            seekTo(controller.currentPosition + deltaMs)
        }
    }

    fun seekByStep(forward: Boolean) {
        val step = settingsRepository.value.seekIntervalSec.coerceAtLeast(1) * 1000L
        seekBy(if (forward) step else -step)
    }

    /** Quick skip button honouring the user picked [AppSettings.seekIntervalSec]. */
    fun seekQuick(forward: Boolean) = seekByStep(forward)

    fun seekBySeconds(seconds: Int, forward: Boolean) {
        val stepMs = seconds.coerceAtLeast(0).toLong() * 1000L
        seekBy(if (forward) stepMs else -stepMs)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4f)
        withController {
            it.playbackParameters = androidx.media3.common.PlaybackParameters(clamped, 1.0f)
        }
        _state.value = _state.value.copy(speed = clamped)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (subtitleTtsMuteRequested() && clamped > 0f) {
            updateSubtitleSettings { it.copy(ttsMuteMediaAudio = false) }
            subtitleTtsRestoreVolume = null
        }
        if (clamped > 0f) lastNonZeroVolume = clamped
        withController { it.volume = clamped }
        _state.value = _state.value.copy(volume = clamped)
    }

    fun toggleMute() {
        if (subtitleTtsMuteRequested()) {
            setSubtitleTtsMuteMediaAudio(false)
            return
        }
        val current = _state.value.volume
        setVolume(if (current > 0f) 0f else lastNonZeroVolume.coerceAtLeast(0.1f))
    }

    fun setShuffle(enabled: Boolean) {
        withController { it.shuffleModeEnabled = enabled }
        settingsRepository.update { it.copy(shuffle = enabled) }
        _state.value = _state.value.copy(shuffle = enabled)
    }

    fun toggleShuffle() = setShuffle(!_state.value.shuffle)

    fun setRepeatMode(mode: Int) {
        withController { it.repeatMode = mode }
        val key = when (mode) {
            Player.REPEAT_MODE_ONE -> RepeatModes.ONE
            Player.REPEAT_MODE_ALL -> RepeatModes.ALL
            else -> RepeatModes.OFF
        }
        settingsRepository.update { it.copy(repeatMode = key) }
        _state.value = _state.value.copy(repeatMode = mode)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        setRepeatMode(next)
    }

    fun setResizeMode(mode: String) {
        settingsRepository.update { it.copy(videoResizeMode = mode) }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorKey = null, errorDetail = null)
    }

    fun retryPlayback() {
        clearError()
        val current = controller
        if (current == null) {
            reconnect()
            return
        }
        try {
            current.prepare()
            current.play()
        } catch (_: Throwable) {
            reconnect()
        }
    }

    // ------------------------------------------------------------------
    // Tracks
    // ------------------------------------------------------------------

    fun selectAudioTrack(key: String) {
        val c = controller ?: return
        val params = c.trackSelectionParameters.buildUpon()
        if (key == "auto") {
            params.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        } else {
            audioOverrides[key]?.let { params.setOverrideForType(it) }
        }
        c.trackSelectionParameters = params.build()
        refreshTracks(null)
    }

    fun selectVideoTrack(key: String) {
        val c = controller ?: return
        val params = c.trackSelectionParameters.buildUpon()
        if (key == "auto") {
            params.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else {
            videoOverrides[key]?.let { params.setOverrideForType(it) }
        }
        c.trackSelectionParameters = params.build()
        refreshTracks(null)
    }

    // ------------------------------------------------------------------
    // Equalizer, delay, sleep timer, A-B loop
    // ------------------------------------------------------------------

    fun setEqualizer(enabled: Boolean, preset: String, levelsMb: List<Int>? = null) {
        val args = Bundle().apply {
            putBoolean(PlaybackCommands.EXTRA_ENABLED, enabled)
            putString(PlaybackCommands.EXTRA_PRESET, preset)
            levelsMb?.let { putIntArray(PlaybackCommands.EXTRA_LEVELS, it.toIntArray()) }
        }
        sendCommand(PlaybackCommands.SET_EQUALIZER, args)
        settingsRepository.update { settings ->
            settings.copy(
                equalizer = EqualizerSettings(
                    enabled = enabled,
                    preset = preset,
                    preamp = settings.equalizer.preamp,
                    customLevels = levelsMb?.map { it / 100f }
                        ?: settings.equalizer.customLevels
                )
            )
        }
    }

    fun setAudioDelay(delayMs: Int) {
        val clamped = delayMs.coerceIn(-2000, 2000)
        sendCommand(
            PlaybackCommands.SET_AUDIO_DELAY,
            bundleOf(PlaybackCommands.EXTRA_DELAY_MS to clamped)
        )
        settingsRepository.update { it.copy(audioDelayMs = clamped) }
    }

    fun setSleepTimer(minutes: Int) {
        val timer = settingsRepository.value.sleepTimer
        applySleepTimer(minutes, timer.fadeEnabled, timer.fadeSeconds, timer.stopAfterCurrent)
    }

    /**
     * Full sleep timer entry point used by the advanced dialog.  The service
     * already knows how to fade the volume and how to stop after the current
     * track; the view model only forwards the chosen options.
     */
    fun setSleepTimerAdvanced(
        minutes: Int,
        fadeEnabled: Boolean,
        fadeSeconds: Int,
        stopAfterCurrent: Boolean
    ) {
        settingsRepository.update {
            it.copy(
                sleepTimer = it.sleepTimer.copy(
                    fadeEnabled = fadeEnabled,
                    fadeSeconds = fadeSeconds.coerceIn(0, 60),
                    stopAfterCurrent = stopAfterCurrent,
                    lastMinutes = minutes.coerceIn(0, 24 * 60)
                )
            )
        }
        applySleepTimer(minutes, fadeEnabled, fadeSeconds, stopAfterCurrent)
    }

    /** Persists the options and re-arms an already running timer with them. */
    fun updateSleepTimerOptions(
        fadeEnabled: Boolean,
        fadeSeconds: Int,
        stopAfterCurrent: Boolean
    ) {
        settingsRepository.update {
            it.copy(
                sleepTimer = it.sleepTimer.copy(
                    fadeEnabled = fadeEnabled,
                    fadeSeconds = fadeSeconds.coerceIn(0, 60),
                    stopAfterCurrent = stopAfterCurrent
                )
            )
        }
        val current = _state.value
        if (current.sleepEndsAt > 0L) {
            val remainingMinutes = (
                (current.sleepEndsAt - System.currentTimeMillis())
                    .coerceAtLeast(0L) / 60_000L
                ).toInt().coerceAtLeast(1)
            applySleepTimer(remainingMinutes, fadeEnabled, fadeSeconds, stopAfterCurrent)
        }
    }

    private fun applySleepTimer(
        minutes: Int,
        fadeEnabled: Boolean,
        fadeSeconds: Int,
        stopAfterCurrent: Boolean
    ) {
        val clamped = minutes.coerceIn(0, 24 * 60)
        sendCommand(
            PlaybackCommands.SET_SLEEP_TIMER,
            bundleOf(
                PlaybackCommands.EXTRA_MINUTES to clamped,
                PlaybackCommands.EXTRA_FADE_ENABLED to fadeEnabled,
                PlaybackCommands.EXTRA_FADE_SECONDS to fadeSeconds.coerceIn(0, 60),
                PlaybackCommands.EXTRA_STOP_AFTER_CURRENT to stopAfterCurrent
            )
        )
        val endsAt = if (clamped > 0) System.currentTimeMillis() + clamped * 60_000L else 0L
        _state.value = _state.value.copy(sleepEndsAt = endsAt, sleepMinutes = clamped)
        if (clamped > 0) emit("announce_sleep_set", clamped.toString())
    }

    fun cancelSleepTimer() = setSleepTimer(0)

    fun setPointA() {
        val position = _state.value.positionMs
        val b = _state.value.abB
        _state.value = _state.value.copy(abA = position, abB = if (b > position) b else 0L)
        pushAbLoop()
        emit("announce_ab_set")
    }

    fun setPointB() {
        val position = _state.value.positionMs
        val a = _state.value.abA.coerceAtLeast(0L)
        if (position <= a) {
            emit("announce_ab_set")
            return
        }
        _state.value = _state.value.copy(abA = a, abB = position)
        pushAbLoop()
        emit("announce_ab_set")
    }

    fun clearAbLoop() {
        _state.value = _state.value.copy(abA = 0L, abB = 0L)
        pushAbLoop()
        emit("announce_ab_clear")
    }

    private fun pushAbLoop() {
        val state = _state.value
        sendCommand(
            PlaybackCommands.SET_AB_LOOP,
            bundleOf(
                PlaybackCommands.EXTRA_A to state.abA,
                PlaybackCommands.EXTRA_B to state.abB
            )
        )
    }

    // ------------------------------------------------------------------
    // Subtitles
    // ------------------------------------------------------------------

    fun loadSubtitle(uri: Uri) {
        subtitleLoadGeneration++
        val generation = subtitleLoadGeneration
        viewModelScope.launch {
            _state.value = _state.value.copy(subtitleLoading = true)
            val bytes = withContext(Dispatchers.IO) { MediaFiles.readBytes(app, uri) }
            val name = withContext(Dispatchers.IO) { MediaFiles.displayName(app, uri) }
            if (bytes == null) {
                if (generation != subtitleLoadGeneration) return@launch
                _state.value = _state.value.copy(subtitleLoading = false)
                emit("load_failed", isError = true)
                return@launch
            }
            val document = withContext(Dispatchers.Default) {
                runCatching {
                    SubtitleParser.parseBytes(bytes, name, settingsRepository.value.subtitle.encoding)
                }.getOrNull()
            }
            if (generation != subtitleLoadGeneration) return@launch
            if (document == null || document.cues.isEmpty()) {
                _state.value = _state.value.copy(subtitleLoading = false)
                emit("unsupported_subtitle", isError = true)
                return@launch
            }
            subtitleMediaKey = _state.value.current?.uri.orEmpty()
            paragraphCache = emptyList()
            _state.value = _state.value.copy(
                subtitleCues = document.cues,
                subtitleName = name,
                subtitleLoading = false,
                subtitleActive = ""
            )
            emit("subtitle_loaded", name)
        }
    }

    private fun loadYouTubeCaption(ref: MediaRef, caption: YouTubeCaption) {
        val generation = ++subtitleLoadGeneration
        _state.value = _state.value.copy(subtitleLoading = true)
        viewModelScope.launch {
            val document = try {
                withContext(Dispatchers.IO) {
                    val content = YouTubeResolver.downloadCaption(
                        caption,
                        settingsRepository.value.network
                    )
                    SubtitleParser.parse(
                        "${caption.label}.${caption.extension}",
                        content
                    )
                }
            } catch (error: IOException) {
                if (generation == subtitleLoadGeneration &&
                    _state.value.current?.uri == ref.uri
                ) {
                    _state.value = _state.value.copy(subtitleLoading = false)
                    emit("subtitle_load_failed", caption.label, isError = true)
                }
                return@launch
            } catch (error: IllegalArgumentException) {
                if (generation == subtitleLoadGeneration &&
                    _state.value.current?.uri == ref.uri
                ) {
                    _state.value = _state.value.copy(subtitleLoading = false)
                    emit("subtitle_load_failed", caption.label, isError = true)
                }
                return@launch
            }

            if (generation != subtitleLoadGeneration ||
                _state.value.current?.uri != ref.uri
            ) {
                return@launch
            }
            if (document.cues.isEmpty()) {
                _state.value = _state.value.copy(subtitleLoading = false)
                emit("unsupported_subtitle", isError = true)
                return@launch
            }
            subtitleMediaKey = ref.uri
            paragraphCache = emptyList()
            _state.value = _state.value.copy(
                subtitleCues = document.cues,
                subtitleName = caption.label,
                subtitleLoading = false,
                subtitleActive = ""
            )
            emit("subtitle_loaded", caption.label)
        }
    }

    fun clearSubtitle() {
        clearSubtitleInternal()
        emit("subtitle_none")
    }

    private fun clearSubtitleInternal() {
        subtitleLoadGeneration++
        subtitleMediaKey = ""
        paragraphCache = emptyList()
        _state.value = _state.value.copy(
            subtitleCues = emptyList(),
            subtitleName = "",
            subtitleActive = "",
            subtitleLoading = false
        )
    }

    private fun onMediaChanged(mediaItem: MediaItem?) {
        val ref = _state.value.current
        val key = ref?.uri.orEmpty()
        if (subtitleMediaKey != key) {
            clearSubtitleInternal()
            val settings = settingsRepository.value
            if (settings.subtitle.autoLoad && ref != null && !ref.isNetwork && !ref.isYouTube) {
                tryLoadSiblingSubtitle(ref.uri)
            }
        }
    }

    private fun tryLoadSiblingSubtitle(uriString: String) {
        viewModelScope.launch {
            val sibling = withContext(Dispatchers.IO) {
                runCatching { MediaFiles.findSiblingSubtitle(app, Uri.parse(uriString)) }.getOrNull()
            } ?: return@launch
            loadSubtitle(sibling)
        }
    }

    fun setSubtitleEnabled(enabled: Boolean) {
        updateSubtitleSettings { it.copy(enabled = enabled) }
        syncSubtitleTtsMute()
        if (!enabled) stopTts()
    }

    fun setSubtitleOffset(offsetMs: Long) {
        val clamped = offsetMs.coerceIn(-60_000L, 60_000L)
        updateSubtitleSettings { it.copy(offsetMs = clamped) }
        emit("announce_subtitle_offset", clamped.toString())
    }

    fun adjustSubtitleOffset(deltaMs: Long) {
        setSubtitleOffset(settingsRepository.value.subtitle.offsetMs + deltaMs)
    }

    fun setSubtitleFontScale(scale: Float) {
        updateSubtitleSettings { it.copy(fontScale = scale.coerceIn(0.6f, 2.2f)) }
    }

    fun setSubtitleTextColor(color: String) {
        updateSubtitleSettings { it.copy(textColor = color) }
    }

    fun setSubtitleBackgroundColor(color: String) {
        updateSubtitleSettings { it.copy(backgroundColor = color) }
    }

    fun setSubtitleSyncMode(mode: String) {
        updateSubtitleSettings { it.copy(syncMode = mode) }
        paragraphCache = emptyList()
    }

    fun setSubtitleEncoding(encoding: String) {
        updateSubtitleSettings { it.copy(encoding = encoding) }
    }

    fun setSubtitleAutoLoad(enabled: Boolean) {
        updateSubtitleSettings { it.copy(autoLoad = enabled) }
    }

    private fun updateSubtitleSettings(transform: (com.msmedia.player.data.SubtitleSettings) -> com.msmedia.player.data.SubtitleSettings) {
        settingsRepository.update { it.copy(subtitle = transform(it.subtitle)) }
    }

    // ------------------------------------------------------------------
    // Subtitle text-to-speech
    // ------------------------------------------------------------------

    fun setSubtitleTtsEnabled(enabled: Boolean) {
        updateSubtitleSettings { it.copy(ttsEnabled = enabled) }
        lastSpokenSubtitle = ""
        syncSubtitleTtsMute()
        if (enabled) {
            ensureTts()
        } else {
            stopTts()
        }
    }

    fun setSubtitleTtsMuteMediaAudio(enabled: Boolean) {
        updateSubtitleSettings { it.copy(ttsMuteMediaAudio = enabled) }
        syncSubtitleTtsMute()
    }

    fun setSubtitleTtsRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.0f)
        updateSubtitleSettings { it.copy(ttsRate = clamped) }
        runCatching { tts?.setSpeechRate(clamped) }
    }

    fun setSubtitleTtsVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateSubtitleSettings { it.copy(ttsVolume = clamped) }
    }

    fun testSubtitleTts() {
        val engine = ensureTts() ?: return
        viewModelScope.launch {
            var attempts = 0
            while (!ttsReady && attempts < 25) {
                delay(100L)
                attempts++
            }
            if (!ttsReady) {
                emit("tts_unavailable", isError = true)
                return@launch
            }
            applyTtsSettings()
            val text = I18n.load(app, settingsRepository.value.language)
                .t("tts_test_text")
            applyTtsLanguage(engine, localeForSubtitle(text))
            runCatching {
                engine.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    ttsParams(),
                    "tts_test"
                )
            }
        }
    }

    private fun ensureTts(): TextToSpeech? {
        tts?.let { return it }
        val engine = TextToSpeech(app) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) {
                emit("tts_unavailable", isError = true)
            } else {
                applyTtsSettings()
            }
        }
        tts = engine
        return engine
    }

    private fun applyTtsSettings() {
        val engine = tts ?: return
        val subtitle = settingsRepository.value.subtitle
        runCatching { engine.setSpeechRate(subtitle.ttsRate.coerceIn(0.5f, 2.0f)) }
        applyTtsLanguage(engine, localeForSubtitle(""))
    }

    /** Picks Arabic for Arabic text and keeps Latin scripts on a Latin voice. */
    private fun localeForSubtitle(text: String): Locale {
        if (text.any { it.code in 0x0600..0x06FF }) return Locale("ar")
        val device = Locale.getDefault()
        return if (device.language in LATIN_TTS_LANGUAGES) device else Locale.US
    }

    private fun applyTtsLanguage(engine: TextToSpeech, locale: Locale) {
        if (ttsLocale == locale) return
        val result = runCatching { engine.setLanguage(locale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            val fallback = runCatching { engine.setLanguage(Locale.US) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (fallback == TextToSpeech.LANG_MISSING_DATA ||
                fallback == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                emit("tts_unavailable", isError = true)
            }
        }
        ttsLocale = locale
    }

    private fun speakSubtitleIfNeeded(text: String) {
        val subtitleSettings = settingsRepository.value.subtitle
        if (!subtitleSettings.ttsEnabled || !subtitleSettings.enabled) return
        val clean = text.trim()
        if (clean.isEmpty() || clean == lastSpokenSubtitle) return
        lastSpokenSubtitle = clean
        val engine = ensureTts() ?: return
        if (!ttsReady) return
        applyTtsLanguage(engine, localeForSubtitle(clean))
        runCatching {
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, ttsParams(), "subtitle")
        }
    }

    private fun ttsParams(): Bundle = Bundle().apply {
        putFloat(
            TextToSpeech.Engine.KEY_PARAM_VOLUME,
            settingsRepository.value.subtitle.ttsVolume.coerceIn(0f, 1f)
        )
    }

    private fun stopTts() {
        lastSpokenSubtitle = ""
        runCatching { tts?.stop() }
    }

    fun exportSubtitles(uri: Uri, format: SubtitleExportFormat) {
        val state = _state.value
        val cues = state.subtitleCues
        if (cues.isEmpty()) {
            emit("nothing_to_export", isError = true)
            return
        }
        val offset = settingsRepository.value.subtitle.offsetMs
        val title = state.current?.displayTitle ?: state.subtitleName
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                SubtitleExporter.export(app, uri, cues, format, offset, title)
            }
            emit(if (success) "subtitle_exported" else "subtitle_export_failed", isError = !success)
        }
    }

    private fun activeSubtitle(positionMs: Long): String {
        val cues = _state.value.subtitleCues
        if (cues.isEmpty()) return ""
        val subtitle = settingsRepository.value.subtitle
        if (!subtitle.enabled) return ""
        val effective = (positionMs - subtitle.offsetMs).coerceAtLeast(0L)
        val source = if (subtitle.syncMode == SubtitleSyncModes.PARAGRAPH) {
            if (paragraphCache.isEmpty() || paragraphCacheMode != subtitle.syncMode) {
                paragraphCache = SubtitleParser.paragraphCues(cues)
                paragraphCacheMode = subtitle.syncMode
            }
            paragraphCache
        } else {
            cues
        }
        return source.firstOrNull { effective >= it.startMs && effective < it.endMs }?.text.orEmpty()
    }

    // ------------------------------------------------------------------
    // Playlists
    // ------------------------------------------------------------------

    fun playSmartPlaylist(kind: String) {
        val items = settingsRepository.smartPlaylist(kind)
        if (items.isEmpty()) {
            emit("smart_playlist_empty", isError = true)
            return
        }
        openMediaRefs(items, 0, play = true)
    }

    fun addSmartPlaylistToQueue(kind: String) {
        val items = settingsRepository.smartPlaylist(kind)
        if (items.isEmpty()) {
            emit("smart_playlist_empty", isError = true)
            return
        }
        addRefsToQueue(items)
    }

    fun importM3u(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { MediaFiles.readText(app, uri) }
            if (text.isNullOrBlank()) {
                emit("m3u_import_failed", isError = true)
                return@launch
            }
            val items = withContext(Dispatchers.Default) { PlaylistIO.parseM3u(text) }
            if (items.isEmpty()) {
                emit("m3u_import_failed", isError = true)
                return@launch
            }
            openMediaRefs(items, 0, play = true)
            emit("m3u_imported", items.size.toString())
        }
    }

    fun exportM3u(uri: Uri) {
        val items = _state.value.queue
        if (items.isEmpty()) {
            emit("queue_empty", isError = true)
            return
        }
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    app.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(PlaylistIO.toM3u(items).toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Throwable) {
                    false
                }
            }
            emit(if (success) "m3u_exported" else "m3u_import_failed", isError = !success)
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val queue = _state.value.queue
        if (queue.isEmpty()) {
            emit("queue_empty", isError = true)
            return
        }
        val clean = name.trim()
        if (clean.isBlank()) {
            emit("enter_name", isError = true)
            return
        }
        if (settingsRepository.value.namedPlaylists.containsKey(clean)) {
            emit("playlist_exists", isError = true)
            return
        }
        settingsRepository.createPlaylist(clean, queue)
        emit("queue_saved")
    }

    fun addQueueToPlaylist(name: String) {
        val queue = _state.value.queue
        if (queue.isEmpty()) {
            emit("queue_empty", isError = true)
            return
        }
        settingsRepository.addToPlaylist(name, queue)
        emit("playlist_added")
    }

    fun playPlaylist(name: String, startIndex: Int = 0) {
        val items = settingsRepository.value.namedPlaylists[name].orEmpty().filterNot { it.isYouTube }
        if (items.isEmpty()) {
            emit("playlist_empty", isError = true)
            return
        }
        openMediaRefs(items, startIndex.coerceIn(0, items.lastIndex), play = true)
    }

    fun addPickedUrisToPlaylist(name: String, uris: List<Uri>) {
        if (name.isBlank() || uris.isEmpty()) return
        viewModelScope.launch {
            val refs = withContext(Dispatchers.IO) {
                uris.mapNotNull { uriToRef(it) }
            }
            if (refs.isEmpty()) {
                emit("open_failed", isError = true)
                return@launch
            }
            settingsRepository.addToPlaylist(name, refs)
            emit("playlist_added")
        }
    }

    fun removePlaylistItem(name: String, index: Int) {
        val current = settingsRepository.value.namedPlaylists[name].orEmpty()
        if (index !in current.indices) return
        val updated = current.filterIndexed { i, _ -> i != index }
        settingsRepository.setPlaylistItems(name, updated)
    }

    fun deletePlaylist(name: String) {
        settingsRepository.deletePlaylist(name)
        emit("playlist_deleted")
    }

    fun renamePlaylist(oldName: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        if (settingsRepository.value.namedPlaylists.containsKey(clean) && clean != oldName) {
            emit("playlist_exists", isError = true)
            return
        }
        settingsRepository.renamePlaylist(oldName, clean)
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) {
            emit("enter_name", isError = true)
            return
        }
        if (settingsRepository.value.namedPlaylists.containsKey(clean)) {
            emit("playlist_exists", isError = true)
            return
        }
        settingsRepository.createPlaylist(clean)
        emit("playlist_created")
    }

    fun addPlaylistToQueue(name: String) {
        val items = settingsRepository.value.namedPlaylists[name].orEmpty().filterNot { it.isYouTube }
        if (items.isEmpty()) {
            emit("playlist_empty", isError = true)
            return
        }
        addRefsToQueue(items)
    }

    // ------------------------------------------------------------------
    // Bookmarks
    // ------------------------------------------------------------------

    fun addBookmark(name: String) {
        val current = _state.value.current
        if (current == null) {
            emit("no_media_title", isError = true)
            return
        }
        val clean = name.trim().ifBlank { TimeFormat.formatTime(_state.value.positionMs) }
        settingsRepository.addBookmark(current.uri, clean, _state.value.positionMs)
        emit("bookmark_added")
    }

    fun renameBookmark(id: String, name: String) {
        val current = _state.value.current ?: return
        val clean = name.trim()
        if (clean.isBlank()) return
        settingsRepository.renameBookmark(current.uri, id, clean)
    }

    fun deleteBookmark(id: String) {
        val current = _state.value.current ?: return
        settingsRepository.deleteBookmark(current.uri, id)
        emit("bookmark_deleted")
    }

    // ------------------------------------------------------------------
    // Recents, settings helpers
    // ------------------------------------------------------------------

    fun removeRecentFile(uri: String) = settingsRepository.removeRecentFile(uri)

    fun removeRecentUrl(url: String) = settingsRepository.removeRecentUrl(url)

    fun clearRecents() = settingsRepository.clearRecents()

    fun removeHistoryEntry(uri: String) {
        if (historyRef?.uri == uri) {
            historyPendingMs = 0L
            historyPendingPositionMs = 0L
            historyRef = null
        }
        historySuppressedUri = uri
        settingsRepository.removeHistoryEntry(uri)
        emit("history_removed")
    }

    fun removeHistoryOperation(operationId: String) {
        settingsRepository.removeHistoryOperation(operationId)
        emit("history_removed")
    }

    fun openHistoryOperation(op: HistoryOperation) {
        when (op.itemType) {
            HistoryItemTypes.FOLDER -> {
                runCatching { Uri.parse(op.uri) }.getOrNull()?.let { openFolder(it, play = true) }
            }
            HistoryItemTypes.YOUTUBE -> {
                val targetUrl = op.sourceUrl.ifBlank { op.uri.removePrefix("yt:") }
                playYouTube(targetUrl, audioOnly = !op.isVideo, play = true)
            }
            HistoryItemTypes.URL -> {
                openUrl(op.uri, op.title, play = true, addToQueue = false)
            }
            else -> {
                playMediaRef(op.toMediaRef(), play = true)
            }
        }
    }

    fun resumeIncompleteItem(item: IncompleteMediaItem) {
        val resumePos = item.lastPositionMs.coerceAtLeast(0L)
        if (item.isYouTube) {
            val targetUrl = item.sourceUrl.ifBlank { item.uri.removePrefix("yt:") }
            playYouTube(
                url = targetUrl,
                audioOnly = !item.isVideo,
                play = true,
                startPositionMs = resumePos
            )
            return
        }
        val ref = item.toMediaRef()
        doOpenMediaRefs(listOf(ref), index = 0, play = true, positionMs = resumePos)
    }

    fun playIncompleteFromStart(item: IncompleteMediaItem) {
        if (item.isYouTube) {
            val targetUrl = item.sourceUrl.ifBlank { item.uri.removePrefix("yt:") }
            playYouTube(url = targetUrl, audioOnly = !item.isVideo, play = true, startPositionMs = 0L)
            return
        }
        val ref = item.toMediaRef()
        doOpenMediaRefs(listOf(ref), index = 0, play = true, positionMs = 0L)
    }

    fun removeIncompleteItem(uri: String) {
        settingsRepository.removeIncompleteItem(uri)
        emit("incomplete_removed")
    }

    fun clearIncompleteItems() {
        settingsRepository.clearIncompleteItems()
        emit("incomplete_cleared")
    }

    fun clearHistory() {
        historyPendingMs = 0L
        historyPendingPositionMs = 0L
        historyRef = null
        historySuppressedUri = _state.value.current?.uri
        settingsRepository.clearHistory()
        emit("history_cleared")
    }

    fun setLanguage(language: String) = settingsRepository.update { it.copy(language = language) }

    fun setTheme(theme: String) = settingsRepository.update { it.copy(theme = theme) }

    fun updateSettings(transform: (AppSettings) -> AppSettings, reloadService: Boolean = true) {
        settingsRepository.update(transform)
        if (reloadService) sendCommand(PlaybackCommands.RELOAD_SETTINGS)
    }

    fun setQuickSkip(seconds: Int) {
        setSeekStep(seconds)
    }

    /** Changes how far the rewind/forward buttons and gestures jump. */
    fun setSeekStep(seconds: Int) {
        val clamped = seconds.coerceAtLeast(1)
        updateSettings(transform = {
            it.copy(seekIntervalSec = clamped, quickSkipSec = clamped)
        })
    }

    // ------------------------------------------------------------------
    // Backup / restore
    // ------------------------------------------------------------------

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                BackupManager.export(app, uri, settingsRepository.value)
            }
            emit(if (ok) "backup_saved" else "backup_failed", isError = !ok)
        }
    }

    fun exportHistoryCsv(uri: Uri) {
        val settings = settingsRepository.value
        val operations = settings.historyOperations
        if (operations.isEmpty() && settings.history.isEmpty()) {
            emit("history_empty_csv", isError = true)
            return
        }
        viewModelScope.launch {
            val strings = I18n.load(app, settings.language)
            val ok = withContext(Dispatchers.IO) {
                if (operations.isNotEmpty()) {
                    val headers = listOf(
                        "csv_title", "csv_uri", "csv_type", "history_date_label", "history_time_label"
                    ).map { strings.t(it) }
                    val typeLabels = mapOf(
                        HistoryItemTypes.AUDIO to strings.t("history_type_audio"),
                        HistoryItemTypes.VIDEO to strings.t("history_type_video"),
                        HistoryItemTypes.FOLDER to strings.t("history_type_folder"),
                        HistoryItemTypes.URL to strings.t("history_type_url"),
                        HistoryItemTypes.YOUTUBE to strings.t("history_type_youtube")
                    )
                    BackupManager.exportHistoryOperationsCsv(
                        context = app,
                        uri = uri,
                        operations = operations,
                        headers = headers,
                        typeLabels = typeLabels,
                        amLabel = strings.t("time_am"),
                        pmLabel = strings.t("time_pm")
                    )
                } else {
                    val headers = listOf(
                        "csv_title", "csv_uri", "csv_type", "csv_duration",
                        "csv_listened", "csv_progress", "csv_plays",
                        "csv_first_played", "csv_last_played", "csv_position"
                    ).map { strings.t(it) }
                    BackupManager.exportHistoryCsv(
                        context = app,
                        uri = uri,
                        history = settings.history,
                        headers = headers,
                        videoLabel = strings.t("video"),
                        audioLabel = strings.t("search_type_audio"),
                        dateLocale = Locale.forLanguageTag(
                            I18n.resolveLanguage(settings.language)
                        )
                    )
                }
            }
            emit(
                if (ok) "history_csv_exported" else "history_csv_failed",
                isError = !ok
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val envelope = withContext(Dispatchers.IO) { BackupManager.read(app, uri) }
            if (envelope == null) {
                emit("backup_invalid", isError = true)
                return@launch
            }
            _restorePrompt.value = RestorePromptInfo(
                createdAt = envelope.createdAt,
                settings = envelope.settings
            )
        }
    }

    fun dismissRestore() {
        _restorePrompt.value = null
    }

    fun applyRestore(selection: RestoreSelection) {
        val prompt = _restorePrompt.value ?: return
        if (!selection.hasAny) {
            emit("backup_none_selected", isError = true)
            return
        }
        val incoming = prompt.settings
        settingsRepository.update { current ->
            val categoryFields: AppSettings.() -> AppSettings = {
                copy(
                    namedPlaylists = if (selection.playlists) {
                        incoming.namedPlaylists
                    } else {
                        current.namedPlaylists
                    },
                    history = if (selection.history) incoming.history else current.history,
                    historyOperations = if (selection.history) {
                        incoming.historyOperations
                    } else {
                        current.historyOperations
                    },
                    bookmarks = if (selection.bookmarks) {
                        incoming.bookmarks
                    } else {
                        current.bookmarks
                    },
                    favorites = if (selection.favorites) {
                        incoming.favorites
                    } else {
                        current.favorites
                    },
                    resumePositions = if (selection.resumePositions) {
                        incoming.resumePositions
                    } else {
                        current.resumePositions
                    },
                    incompleteItems = if (selection.resumePositions) {
                        incoming.incompleteItems
                    } else {
                        current.incompleteItems
                    }
                )
            }
            if (selection.preferences) incoming.categoryFields() else current.categoryFields()
        }
        _restorePrompt.value = null
        sendCommand(PlaybackCommands.RELOAD_SETTINGS)
        emit("backup_restored")
    }

    /**
     * Writes a timestamped local backup when the configured interval has
     * elapsed.  [force] is used by the "back up now" button and always writes.
     */
    fun autoBackupIfNeeded(force: Boolean = false) {
        val settings = settingsRepository.value
        val backup = settings.backup
        if (!force) {
            if (!backup.autoEnabled) return
            val intervalMs = backup.intervalDays.coerceIn(1, 365) *
                24L * 60L * 60L * 1000L
            if (backup.lastBackupAt > 0L &&
                System.currentTimeMillis() - backup.lastBackupAt < intervalMs
            ) {
                return
            }
        }
        viewModelScope.launch {
            val current = settingsRepository.value
            val file = withContext(Dispatchers.IO) {
                BackupManager.autoBackup(app, current, current.backup.keepCount)
            }
            if (file != null) {
                settingsRepository.update {
                    it.copy(
                        backup = it.backup.copy(lastBackupAt = System.currentTimeMillis())
                    )
                }
                if (force) emit("backup_saved")
            } else if (force) {
                emit("backup_failed", isError = true)
            }
        }
    }

    fun resetAllSettings() {
        settingsRepository.resetAll()
        sendCommand(PlaybackCommands.RELOAD_SETTINGS)
        clearSubtitleInternal()
    }

    fun saveNow() {
        flushHistory()
        val current = _state.value
        val activeRef = current.current
        val uri = activeRef?.uri
        if (activeRef != null && !uri.isNullOrBlank() && current.playbackState != Player.STATE_ENDED) {
            if (current.positionMs > 0L) {
                settingsRepository.markMediaIncomplete(
                    ref = activeRef,
                    isVideo = current.showVideoControls || guessIsVideo(activeRef),
                    durationMs = current.durationMs.takeIf { it > 0L } ?: activeRef.durationMs,
                    positionMs = current.positionMs
                )
            }
            if (current.positionMs >= 1_000L) {
                if (current.durationMs > 0L &&
                    current.positionMs >= current.durationMs - ResumePolicy.RESUME_END_GUARD_MS
                ) {
                    settingsRepository.saveResumePosition(uri, 0L)
                } else {
                    settingsRepository.saveResumePosition(uri, current.positionMs)
                }
            }
        }
        sendCommand(PlaybackCommands.SAVE_PROGRESS)
        settingsRepository.persistNow()
    }

    fun notifySaved() {
        emit("settings_saved")
    }

    fun announcedPosition(): String {
        val state = _state.value
        return TimeFormat.formatTime(state.positionMs)
    }

    fun consumeMessage() {
        _message.value = null
    }

    // ------------------------------------------------------------------
    // Commands and messaging
    // ------------------------------------------------------------------

    private fun sendCommand(
        action: String,
        args: Bundle = Bundle.EMPTY,
        onSuccess: (() -> Unit)? = null
    ) {
        val controller = controller
        if (controller == null) {
            emit("service_disconnected", isError = true)
            return
        }
        val command = PlaybackCommands.allCommands.firstOrNull { it.customAction == action }
            ?: SessionCommand(action, Bundle.EMPTY)
        try {
            if (!controller.isSessionCommandAvailable(command)) {
                emit("service_disconnected", isError = true)
                return
            }
            val future = controller.sendCustomCommand(command, args)
            future.addListener({
                try {
                    val result = future.get()
                    if (result.resultCode == androidx.media3.session.SessionResult.RESULT_SUCCESS) {
                        onSuccess?.invoke()
                    } else {
                        emit("error_unknown", isError = true)
                    }
                } catch (_: Throwable) {
                    emit("service_disconnected", isError = true)
                }
            }, ContextCompat.getMainExecutor(app))
        } catch (_: Throwable) {
            emit("service_disconnected", isError = true)
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null) {
            action(existing)
            return
        }
        viewModelScope.launch {
            var attempts = 0
            while (controller == null && attempts < 60) {
                delay(100L)
                attempts++
            }
            val c = controller
            if (c != null) action(c) else emit("service_disconnected", isError = true)
        }
    }

    private fun emit(key: String, vararg args: String, isError: Boolean = false) {
        _message.value = UiMessage(
            id = ++messageCounter,
            key = key,
            args = args.toList(),
            isError = isError
        )
    }

    private fun emit(key: String, arg: String, isError: Boolean) {
        emit(key, arg, isError = isError)
    }

    private fun isSupportedUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("rtsp://") || lower.startsWith("rtmp://") ||
            lower.startsWith("rtmps://")
    }

    private companion object {
        const val RESUME_END_GUARD_MS = 5_000L
        const val HISTORY_FLUSH_INTERVAL_MS = 2_000L
        const val HISTORY_MAX_TICK_MS = 4_000L
        val LATIN_TTS_LANGUAGES = setOf("en", "fr", "it", "es", "pt", "tr")
        val VIDEO_EXTENSIONS = listOf(
            ".mp4", ".mkv", ".webm", ".mov", ".avi", ".m4v", ".ts", ".3gp",
            ".flv", ".wmv", ".asf", ".mpg", ".mpeg", ".m1v", ".m2v", ".rm",
            ".rmvb", ".vob", ".divx", ".xvid", ".3g2", ".ogv", ".f4v", ".mxf"
        )
    }

    // ------------------------------------------------------------------
    // Device MediaStore library & YouTube search
    // ------------------------------------------------------------------

    fun ensureMediaLibraryLoaded() {
        viewModelScope.launch {
            libraryRepository.ensureLoaded()
        }
    }

    fun refreshMediaLibrary() {
        viewModelScope.launch {
            libraryRepository.refresh()
        }
    }

    fun searchYouTube(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isBlank()) {
            clearYouTubeSearch()
            return
        }
        youtubeSearchJob?.cancel()
        ytNextPageToken = null
        ytNextExtractorPage = null
        _youtubeSearch.value = YouTubeSearchUiState(
            query = clean,
            loading = true,
            hasSearched = true
        )
        youtubeSearchJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    YouTubeSearchService.search(clean, settingsRepository.value.network)
                }
            }
            result.onSuccess { response ->
                ytNextPageToken = response.nextPageToken
                ytNextExtractorPage = response.nextExtractorPage
                _youtubeSearch.value = YouTubeSearchUiState(
                    query = clean,
                    loading = false,
                    items = response.items,
                    hasMore = response.nextPageToken != null || response.nextExtractorPage != null,
                    hasSearched = true,
                    provider = response.provider
                )
            }.onFailure { err ->
                _youtubeSearch.value = YouTubeSearchUiState(
                    query = clean,
                    loading = false,
                    items = emptyList(),
                    hasMore = false,
                    hasSearched = true,
                    errorKey = "youtube_search_error",
                    errorDetail = err.localizedMessage?.take(180)
                )
            }
        }
    }

    fun loadMoreYouTubeResults() {
        val current = _youtubeSearch.value
        if (current.loading || current.loadingMore || !current.hasMore) return
        val token = ytNextPageToken
        val page = ytNextExtractorPage
        if (token == null && page == null) return
        _youtubeSearch.value = current.copy(loadingMore = true, errorKey = null)
        youtubeSearchJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    YouTubeSearchService.search(
                        query = current.query,
                        settings = settingsRepository.value.network,
                        pageToken = token,
                        extractorPage = page
                    )
                }
            }
            result.onSuccess { response ->
                ytNextPageToken = response.nextPageToken
                ytNextExtractorPage = response.nextExtractorPage
                val merged = (current.items + response.items).distinctBy { it.watchUrl }
                _youtubeSearch.value = current.copy(
                    loadingMore = false,
                    items = merged,
                    hasMore = response.nextPageToken != null || response.nextExtractorPage != null,
                    provider = response.provider
                )
            }.onFailure { err ->
                _youtubeSearch.value = current.copy(
                    loadingMore = false,
                    errorKey = "youtube_search_error",
                    errorDetail = err.localizedMessage?.take(180)
                )
            }
        }
    }

    fun clearYouTubeSearch() {
        youtubeSearchJob?.cancel()
        ytNextPageToken = null
        ytNextExtractorPage = null
        _youtubeSearch.value = YouTubeSearchUiState()
    }

    override fun onCleared() {
        youtubeSearchJob?.cancel()
        flushHistory()
        tickerJob?.cancel()
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        controller?.removeListener(playerListener)
        controllerFuture?.let { future ->
            try {
                MediaController.releaseFuture(future)
            } catch (_: Throwable) {
            }
        }
        controller = null
        controllerFuture = null
        super.onCleared()
    }
}
