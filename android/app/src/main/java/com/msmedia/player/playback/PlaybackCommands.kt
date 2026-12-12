package com.msmedia.player.playback

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * Custom commands exchanged between the UI's MediaController and the
 * PlaybackService.  Media3 only allows custom commands that were advertised in
 * MediaSession.Callback.onConnect, which is handled in PlaybackService.
 */
object PlaybackCommands {
    private const val PREFIX = "com.msmedia.player.command."

    const val SET_EQUALIZER = PREFIX + "SET_EQUALIZER"
    const val SET_AUDIO_DELAY = PREFIX + "SET_AUDIO_DELAY"
    const val SET_SLEEP_TIMER = PREFIX + "SET_SLEEP_TIMER"
    const val SET_AB_LOOP = PREFIX + "SET_AB_LOOP"
    const val PLAY_YOUTUBE = PREFIX + "PLAY_YOUTUBE"
    const val RELOAD_SETTINGS = PREFIX + "RELOAD_SETTINGS"
    const val STOP_SERVICE = PREFIX + "STOP_SERVICE"
    const val SAVE_PROGRESS = PREFIX + "SAVE_PROGRESS"

    const val EXTRA_ENABLED = "enabled"
    const val EXTRA_PRESET = "preset"
    const val EXTRA_LEVELS = "levels"
    const val EXTRA_DELAY_MS = "delay_ms"
    const val EXTRA_MINUTES = "minutes"
    const val EXTRA_FADE_ENABLED = "fade_enabled"
    const val EXTRA_FADE_SECONDS = "fade_seconds"
    const val EXTRA_STOP_AFTER_CURRENT = "stop_after_current"
    const val EXTRA_A = "a_ms"
    const val EXTRA_B = "b_ms"
    const val EXTRA_VIDEO_URL = "video_url"
    const val EXTRA_AUDIO_URL = "audio_url"
    const val EXTRA_TITLE = "title"
    const val EXTRA_MIME_VIDEO = "mime_video"
    const val EXTRA_MIME_AUDIO = "mime_audio"
    const val EXTRA_HEADERS = "headers"
    const val EXTRA_AUDIO_ONLY = "audio_only"
    const val EXTRA_SOURCE_URL = "source_url"
    const val EXTRA_DURATION_MS = "duration_ms"
    const val EXTRA_POSITION_MS = "position_ms"
    const val EXTRA_AUTOPLAY = "autoplay"

    val allCommands: List<SessionCommand> = listOf(
        SET_EQUALIZER,
        SET_AUDIO_DELAY,
        SET_SLEEP_TIMER,
        SET_AB_LOOP,
        PLAY_YOUTUBE,
        RELOAD_SETTINGS,
        STOP_SERVICE,
        SAVE_PROGRESS
    ).map { SessionCommand(it, Bundle.EMPTY) }

    fun success(): ListenableFuture<SessionResult> =
        ImmediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))

    @SuppressLint("WrongConstant")
    fun error(code: Int = SessionResult.RESULT_ERROR_BAD_VALUE): ListenableFuture<SessionResult> =
        ImmediateFuture(SessionResult(code))
}

/**
 * Minimal ListenableFuture for commands that complete synchronously.  Media3
 * exposes ListenableFuture but does not ship Guava's Futures utility, so this
 * tiny implementation keeps the APK free of a large dependency.
 */
class ImmediateFuture<T>(private val result: T) : ListenableFuture<T> {
    override fun cancel(mayInterruptIfRunning: Boolean): Boolean = false
    override fun isCancelled(): Boolean = false
    override fun isDone(): Boolean = true
    override fun get(): T = result
    override fun get(timeout: Long, unit: TimeUnit): T = result
    override fun addListener(listener: Runnable, executor: Executor) {
        executor.execute(listener)
    }
}
