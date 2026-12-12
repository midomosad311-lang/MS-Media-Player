package com.msmedia.player.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.ListenableFuture
import com.msmedia.player.MainActivity
import com.msmedia.player.MsMediaApp
import com.msmedia.player.R
import com.msmedia.player.data.AppSettings
import com.msmedia.player.data.EqualizerSettings
import com.msmedia.player.data.MediaRef
import com.msmedia.player.data.RepeatModes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.OkHttpClient
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

@UnstableApi
class PlaybackService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private val delayProcessor = DelayAudioProcessor()
    private val equalizerController = EqualizerController()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var sleepRunnable: Runnable? = null
    private var sleepFadeRunnable: Runnable? = null
    private var sleepActive: Boolean = false
    private var sleepStopAfterCurrent: Boolean = false
    private var volumeBeforeFade: Float = -1f
    private var abRunnable: Runnable? = null
    private var progressRunnable: Runnable? = null
    private var abA: Long = 0L
    private var abB: Long = 0L

    private val app: MsMediaApp get() = application as MsMediaApp
    private val settingsRepository get() = app.settings

    private val dataSourceFactory = SettingsDataSourceFactory()

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            equalizerController.attach(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val currentKey = currentMediaKey()
            if (isPlaying) {
                if (currentKey.isNotBlank()) {
                    lastActiveMediaKey = currentKey
                    recordActiveIncomplete()
                }
                startProgressSaver()
            } else {
                stopProgressSaver()
                if (player.playbackState != Player.STATE_ENDED) {
                    saveCurrentProgress()
                }
            }
            updateAbRunnable()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val previousKey = lastActiveMediaKey
            if (previousKey.isNotBlank() &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                settingsRepository.markMediaCompleted(previousKey)
            } else {
                saveCurrentProgress()
            }
            lastActiveMediaKey = mediaItem?.let(::mediaKeyFor).orEmpty()
            if (player.isPlaying && lastActiveMediaKey.isNotBlank()) {
                recordActiveIncomplete()
            }
            saveSession()
            if (sleepActive && sleepStopAfterCurrent && mediaItem != null &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                player.pause()
                cancelSleepTimer(restoreVolume = true)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                if (sleepActive && sleepStopAfterCurrent) {
                    cancelSleepTimer(restoreVolume = true)
                }
                if (abB > abA && abB > 0L) {
                    player.seekTo(abA)
                    player.play()
                    saveSession()
                } else {
                    // Actual playback completion: remove from incomplete list and
                    // clear stale resume position without modifying History.
                    val finishedKey = currentMediaKey().ifBlank { lastActiveMediaKey }
                    if (finishedKey.isNotBlank()) {
                        settingsRepository.markMediaCompleted(finishedKey)
                    }
                    saveSession(positionOverrideMs = 0L)
                    clearCurrentResumePosition()
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Nothing to do here: the UI receives the same error through the
            // MediaController and presents a readable message.
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .apply { PlaybackCommands.allCommands.forEach { add(it) } }
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            return handleCustomCommand(customCommand.customAction, args)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                // Route all speed/time-stretching consistently through Media3's
                // SonicAudioProcessor in 16-bit PCM (with pitch preserved at 1.0f)
                // instead of platform AudioTrack.setPlaybackParams which varies
                // across Android OEMs and conflicts with custom audio processors.
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(delayProcessor))
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
            }
        }
        renderersFactory.setEnableDecoderFallback(true)

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        player.addListener(playerListener)
        applySettings(settingsRepository.value, initial = true)

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.notification_channel_name)
                .build()
        )

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setCallback(sessionCallback)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        saveCurrentProgress()
        saveSession()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        saveCurrentProgress()
        saveSession()
        cancelSleepTimer(restoreVolume = false)
        handler.removeCallbacksAndMessages(null)
        sleepRunnable = null
        abRunnable = null
        progressRunnable = null
        equalizerController.detach()
        delayProcessor.reset()
        mediaSession?.release()
        mediaSession = null
        player.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------------
    // Settings and data source
    // ------------------------------------------------------------------

    private fun applySettings(settings: AppSettings, initial: Boolean = false) {
        delayProcessor.setDelayMs(settings.audioDelayMs)
        equalizerController.apply(settings.equalizer)
        player.setSeekBackIncrementMs(settings.seekIntervalSec.coerceAtLeast(1) * 1000L)
        player.setSeekForwardIncrementMs(settings.seekIntervalSec.coerceAtLeast(1) * 1000L)
        player.shuffleModeEnabled = settings.shuffle
        player.repeatMode = when (settings.repeatMode) {
            RepeatModes.ONE -> Player.REPEAT_MODE_ONE
            RepeatModes.ALL -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        player.pauseAtEndOfMediaItems = !settings.autoplayNext
        if (initial) {
            player.volume = (settings.defaultVolume.coerceIn(0, 100) / 100f)
            player.playbackParameters = PlaybackParameters(
                settings.defaultSpeed.coerceIn(0.25f, 4f),
                1.0f
            )
        }
    }

    private inner class SettingsDataSourceFactory : DataSource.Factory {
        @Volatile
        private var cachedKey: String = ""
        @Volatile
        private var cachedClient: OkHttpClient? = null

        private fun clientFor(settings: AppSettings): OkHttpClient {
            val key = settings.network.toString()
            cachedClient?.let { if (cachedKey == key) return it }
            val network = settings.network
            val timeout = network.timeoutMs.coerceAtLeast(5_000).toLong()
            val builder = OkHttpClient.Builder()
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .writeTimeout(timeout, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
            if (network.useProxy && network.proxyHost.isNotBlank()) {
                val address = InetSocketAddress(network.proxyHost.trim(), network.proxyPort)
                builder.proxy(Proxy(Proxy.Type.HTTP, address))
                if (network.proxyUser.isNotBlank()) {
                    builder.proxyAuthenticator(Authenticator { _, response ->
                        if (response.request.header("Proxy-Authorization") != null) {
                            null
                        } else {
                            response.request.newBuilder()
                                .header(
                                    "Proxy-Authorization",
                                    Credentials.basic(network.proxyUser, network.proxyPass)
                                )
                                .build()
                        }
                    })
                }
            }
            val client = builder.build()
            cachedKey = key
            cachedClient = client
            return client
        }

        override fun createDataSource(): DataSource {
            val settings = settingsRepository.value
            val network = settings.network
            val httpFactory = OkHttpDataSource.Factory(clientFor(settings))
                .setUserAgent(network.userAgent.ifBlank { "MSMediaPlayer/2.0 (Android)" })
            return DefaultDataSource.Factory(this@PlaybackService, httpFactory).createDataSource()
        }
    }

    private fun youTubeFactory(headers: Map<String, String>): DataSource.Factory {
        val settings = settingsRepository.value
        val client = OkHttpClient.Builder()
            .connectTimeout(settings.network.timeoutMs.coerceAtLeast(5_000).toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(settings.network.timeoutMs.coerceAtLeast(5_000).toLong(), TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()
        val http = OkHttpDataSource.Factory(client)
            .setUserAgent(settings.network.userAgent.ifBlank { "MSMediaPlayer/2.0 (Android)" })
            .setDefaultRequestProperties(headers)
        return DefaultDataSource.Factory(this, http)
    }

    // ------------------------------------------------------------------
    // Custom commands
    // ------------------------------------------------------------------

    private fun handleCustomCommand(action: String, args: Bundle): ListenableFuture<SessionResult> {
        return try {
            when (action) {
                PlaybackCommands.SET_EQUALIZER -> {
                    val enabled = args.getBoolean(PlaybackCommands.EXTRA_ENABLED, false)
                    val preset = args.getString(PlaybackCommands.EXTRA_PRESET) ?: "flat"
                    val levels = args.getIntArray(PlaybackCommands.EXTRA_LEVELS)
                    val eq = EqualizerSettings(
                        enabled = enabled,
                        preset = preset,
                        preamp = 0,
                        customLevels = levels?.map { it / 100f } ?: emptyList()
                    )
                    equalizerController.apply(eq)
                    settingsRepository.update { it.copy(equalizer = eq) }
                    PlaybackCommands.success()
                }

                PlaybackCommands.SET_AUDIO_DELAY -> {
                    val delay = args.getInt(PlaybackCommands.EXTRA_DELAY_MS, 0).coerceIn(-2000, 2000)
                    delayProcessor.setDelayMs(delay)
                    settingsRepository.update { it.copy(audioDelayMs = delay) }
                    PlaybackCommands.success()
                }

                PlaybackCommands.SET_SLEEP_TIMER -> {
                    scheduleSleep(
                        minutes = args.getInt(PlaybackCommands.EXTRA_MINUTES, 0),
                        fadeEnabled = args.getBoolean(PlaybackCommands.EXTRA_FADE_ENABLED, true),
                        fadeSeconds = args.getInt(PlaybackCommands.EXTRA_FADE_SECONDS, 20),
                        stopAfterCurrent = args.getBoolean(
                            PlaybackCommands.EXTRA_STOP_AFTER_CURRENT,
                            false
                        )
                    )
                    PlaybackCommands.success()
                }

                PlaybackCommands.SET_AB_LOOP -> {
                    setAbLoop(
                        args.getLong(PlaybackCommands.EXTRA_A, 0L),
                        args.getLong(PlaybackCommands.EXTRA_B, 0L)
                    )
                    PlaybackCommands.success()
                }

                PlaybackCommands.PLAY_YOUTUBE -> {
                    playYouTube(args)
                    PlaybackCommands.success()
                }

                PlaybackCommands.RELOAD_SETTINGS -> {
                    applySettings(settingsRepository.value)
                    PlaybackCommands.success()
                }

                PlaybackCommands.SAVE_PROGRESS -> {
                    saveCurrentProgress()
                    saveSession()
                    PlaybackCommands.success()
                }

                PlaybackCommands.STOP_SERVICE -> {
                    player.pause()
                    saveCurrentProgress()
                    saveSession()
                    stopSelf()
                    PlaybackCommands.success()
                }

                else -> PlaybackCommands.error(SessionResult.RESULT_ERROR_NOT_SUPPORTED)
            }
        } catch (t: Throwable) {
            PlaybackCommands.error(SessionResult.RESULT_ERROR_UNKNOWN)
        }
    }

    private fun playYouTube(args: Bundle) {
        val videoUrl = args.getString(PlaybackCommands.EXTRA_VIDEO_URL).orEmpty()
        val audioUrl = args.getString(PlaybackCommands.EXTRA_AUDIO_URL).orEmpty()
        val audioOnly = args.getBoolean(PlaybackCommands.EXTRA_AUDIO_ONLY, false)
        val title = args.getString(PlaybackCommands.EXTRA_TITLE).orEmpty().ifBlank { "YouTube" }
        val sourceUrl = args.getString(PlaybackCommands.EXTRA_SOURCE_URL).orEmpty()
        val durationMs = args.getLong(PlaybackCommands.EXTRA_DURATION_MS, 0L)
        val startPositionMs = args.getLong(PlaybackCommands.EXTRA_POSITION_MS, 0L).coerceAtLeast(0L)
        val autoplay = args.getBoolean(PlaybackCommands.EXTRA_AUTOPLAY, true)
        val headers = bundleToMap(args.getBundle(PlaybackCommands.EXTRA_HEADERS))
        val mimeVideo = args.getString(PlaybackCommands.EXTRA_MIME_VIDEO).orEmpty()
        val mimeAudio = args.getString(PlaybackCommands.EXTRA_MIME_AUDIO).orEmpty()
        val mediaId = "yt:${sourceUrl.ifBlank { videoUrl }}"
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist("YouTube")
            .build()

        if (audioOnly) {
            val url = audioUrl.ifBlank { videoUrl }
            if (url.isBlank()) return
            val item = MediaItem.Builder()
                .setUri(url)
                .setMediaId(mediaId)
                .setMediaMetadata(metadata)
                .apply { if (mimeAudio.isNotBlank()) setMimeType(mimeAudio) }
                .build()
            player.setMediaItem(item)
        } else if (audioUrl.isBlank() || videoUrl.isBlank()) {
            val url = videoUrl.ifBlank { audioUrl }
            if (url.isBlank()) return
            val item = MediaItem.Builder()
                .setUri(url)
                .setMediaId(mediaId)
                .setMediaMetadata(metadata)
                .apply { if (mimeVideo.isNotBlank()) setMimeType(mimeVideo) }
                .build()
            player.setMediaItem(item)
        } else {
            val videoItem = MediaItem.Builder()
                .setUri(videoUrl)
                .setMediaId(mediaId)
                .setMediaMetadata(metadata)
                .apply { if (mimeVideo.isNotBlank()) setMimeType(mimeVideo) }
                .build()
            val videoSource = ProgressiveMediaSource.Factory(youTubeFactory(headers))
                .createMediaSource(videoItem)
            val audioItem = MediaItem.Builder()
                .setUri(audioUrl)
                .apply { if (mimeAudio.isNotBlank()) setMimeType(mimeAudio) }
                .build()
            val audioSource = ProgressiveMediaSource.Factory(youTubeFactory(headers))
                .createMediaSource(audioItem)
            player.setMediaSource(MergingMediaSource(videoSource, audioSource))
        }
        if (durationMs > 0) {
            // Duration is informational; ExoPlayer discovers it while preparing.
        }
        if (startPositionMs > 0L) {
            player.seekTo(startPositionMs)
        }
        player.prepare()
        if (autoplay) player.play()
    }

    private fun bundleToMap(bundle: Bundle?): Map<String, String> {
        if (bundle == null) return emptyMap()
        val result = mutableMapOf<String, String>()
        for (key in bundle.keySet()) {
            val value = bundle.getString(key)
            if (!value.isNullOrBlank()) result[key] = value
        }
        return result
    }

    // ------------------------------------------------------------------
    // Sleep timer / A-B loop / progress
    // ------------------------------------------------------------------

    private fun scheduleSleep(
        minutes: Int,
        fadeEnabled: Boolean,
        fadeSeconds: Int,
        stopAfterCurrent: Boolean
    ) {
        cancelSleepTimer(restoreVolume = true)
        if (minutes <= 0) return
        sleepActive = true
        sleepStopAfterCurrent = stopAfterCurrent
        val totalMs = minutes.coerceIn(1, 24 * 60).toLong() * 60_000L
        val fadeMs = if (fadeEnabled) fadeSeconds.coerceIn(0, 60) * 1000L else 0L

        val stopRunnable = Runnable {
            player.pause()
            saveCurrentProgress()
            cancelSleepTimer(restoreVolume = true)
        }
        sleepRunnable = stopRunnable
        handler.postDelayed(stopRunnable, totalMs)

        if (fadeMs > 0L && totalMs > fadeMs) {
            val fadeStart = Runnable { startSleepFade(fadeMs) }
            sleepFadeRunnable = fadeStart
            handler.postDelayed(fadeStart, totalMs - fadeMs)
        }
    }

    /** Gradually lowers the output volume over [durationMs] before the stop. */
    private fun startSleepFade(durationMs: Long) {
        if (!sleepActive || durationMs <= 0L) return
        val base = player.volume.coerceIn(0f, 1f)
        volumeBeforeFade = base
        val startedAt = android.os.SystemClock.elapsedRealtime()
        val fade = object : Runnable {
            override fun run() {
                if (!sleepActive) return
                val elapsed = android.os.SystemClock.elapsedRealtime() - startedAt
                val fraction = (1f - elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                player.volume = base * fraction
                if (fraction > 0f && sleepActive) {
                    handler.postDelayed(this, 200L)
                }
            }
        }
        sleepFadeRunnable = fade
        handler.post(fade)
    }

    private fun cancelSleepTimer(restoreVolume: Boolean) {
        sleepRunnable?.let { handler.removeCallbacks(it) }
        sleepFadeRunnable?.let { handler.removeCallbacks(it) }
        sleepRunnable = null
        sleepFadeRunnable = null
        sleepActive = false
        sleepStopAfterCurrent = false
        if (restoreVolume && volumeBeforeFade >= 0f) {
            player.volume = volumeBeforeFade.coerceIn(0f, 1f)
        }
        volumeBeforeFade = -1f
    }

    private fun setAbLoop(a: Long, b: Long) {
        abA = a.coerceAtLeast(0L)
        abB = b.coerceAtLeast(0L)
        updateAbRunnable()
    }

    private fun updateAbRunnable() {
        abRunnable?.let { handler.removeCallbacks(it) }
        abRunnable = null
        if (abA < 0 || abB <= abA) return
        val runnable = object : Runnable {
            override fun run() {
                if (abB > abA && player.isPlaying) {
                    if (player.currentPosition >= abB) {
                        player.seekTo(abA)
                    }
                    handler.postDelayed(this, 120L)
                } else if (abB > abA) {
                    handler.postDelayed(this, 400L)
                }
            }
        }
        abRunnable = runnable
        handler.postDelayed(runnable, 120L)
    }

    private fun startProgressSaver() {
        if (progressRunnable != null) return
        val runnable = object : Runnable {
            override fun run() {
                saveCurrentProgress()
                if (player.isPlaying) {
                    handler.postDelayed(this, 5_000L)
                } else {
                    progressRunnable = null
                }
            }
        }
        progressRunnable = runnable
        handler.postDelayed(runnable, 5_000L)
    }

    private fun stopProgressSaver() {
        progressRunnable?.let { handler.removeCallbacks(it) }
        progressRunnable = null
    }

    private var lastActiveMediaKey: String = ""

    private fun mediaKeyFor(item: MediaItem): String =
        item.mediaId.ifBlank { item.localConfiguration?.uri?.toString().orEmpty() }

    private fun currentMediaKey(): String =
        player.currentMediaItem?.let(::mediaKeyFor).orEmpty()

    private fun recordActiveIncomplete() {
        try {
            val item = player.currentMediaItem ?: return
            if (player.playbackState == Player.STATE_ENDED) return
            val ref = mediaItemToRef(item, isCurrent = true)
            if (ref.uri.isBlank()) return
            val duration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: ref.durationMs
            val position = player.currentPosition.coerceAtLeast(0L)
            val isVideo = player.videoSize.width > 0 && player.videoSize.height > 0 &&
                !ref.mimeType.startsWith("audio", ignoreCase = true)
            settingsRepository.markMediaIncomplete(
                ref = ref,
                isVideo = isVideo,
                durationMs = duration,
                positionMs = position
            )
        } catch (_: Throwable) {
        }
    }

    private fun clearCurrentResumePosition() {
        try {
            val key = currentMediaKey()
            if (key.isNotBlank()) settingsRepository.saveResumePosition(key, 0L)
        } catch (_: Throwable) {
        }
    }

    private fun saveCurrentProgress() {
        try {
            val item = player.currentMediaItem ?: return
            if (player.playbackState == Player.STATE_ENDED) return
            val key = mediaKeyFor(item)
            if (key.isBlank()) return
            val position = player.currentPosition.coerceAtLeast(0L)
            val duration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
            if (position > 0L) {
                val ref = mediaItemToRef(item, isCurrent = true)
                val isVideo = player.videoSize.width > 0 && player.videoSize.height > 0 &&
                    !ref.mimeType.startsWith("audio", ignoreCase = true)
                settingsRepository.markMediaIncomplete(
                    ref = ref,
                    isVideo = isVideo,
                    durationMs = duration,
                    positionMs = position
                )
            }
            if (position < 1_000L) return
            if (duration > 0L && position >= duration - ResumePolicy.RESUME_END_GUARD_MS) {
                settingsRepository.saveResumePosition(key, 0L)
                return
            }
            settingsRepository.saveResumePosition(key, position)
        } catch (_: Throwable) {
        }
    }

    private fun saveSession(positionOverrideMs: Long? = null) {
        try {
            val count = player.mediaItemCount
            if (count == 0) return
            val items = (0 until count).map { index ->
                mediaItemToRef(player.getMediaItemAt(index), index == player.currentMediaItemIndex)
            }
            settingsRepository.saveSession(
                items = items,
                index = player.currentMediaItemIndex,
                positionMs = positionOverrideMs ?: player.currentPosition.coerceAtLeast(0L)
            )
        } catch (_: Throwable) {
        }
    }

    private fun mediaItemToRef(item: MediaItem, isCurrent: Boolean): MediaRef {
        val isYouTube = item.mediaId.startsWith("yt:")
        val uri = item.localConfiguration?.uri?.toString().orEmpty()
        val sourceUrl = if (isYouTube) item.mediaId.substringAfter("yt:") else uri
        val title = item.mediaMetadata.title?.toString().orEmpty()
        return MediaRef(
            uri = if (isYouTube) item.mediaId else uri,
            title = title,
            mimeType = item.localConfiguration?.mimeType.orEmpty(),
            durationMs = if (isCurrent) {
                player.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
            } else {
                0L
            },
            isNetwork = uri.startsWith("http", true) || uri.startsWith("rtsp", true) ||
                uri.startsWith("rtmp", true) || isYouTube,
            isYouTube = isYouTube,
            sourceUrl = sourceUrl,
            addedAt = System.currentTimeMillis()
        )
    }

    // ------------------------------------------------------------------
    // Notification channel
    // ------------------------------------------------------------------

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "msmp_playback"
    }
}
