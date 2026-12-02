package com.msmedia.player.playback

/**
 * Pure resume-position logic shared by [PlayerViewModel] and [PlaybackService].
 *
 * Keeps resume positions within one minute of the last saved playback point
 * (rewinding by up to [RESUME_LEAD_MS] for context) without ever introducing
 * unintended multi-minute drift or prompting on new, short, finished, or
 * invalid positions.
 */
object ResumePolicy {
    const val RESUME_LEAD_MS = 60_000L
    const val RESUME_END_GUARD_MS = 5_000L
    const val SHORT_FILE_THRESHOLD_MS = 60_000L

    /**
     * Computes the target resume position (in milliseconds) for a saved
     * playback position.
     *
     * Returns 0 for invalid (negative or beyond duration), unsaved, short,
     * or finished positions.
     */
    fun computeResumePosition(savedPositionMs: Long, durationMs: Long = 0L): Long {
        if (savedPositionMs <= 0L) return 0L
        if (durationMs > 0L) {
            if (durationMs <= SHORT_FILE_THRESHOLD_MS) return 0L
            if (savedPositionMs > durationMs) return 0L
            if (savedPositionMs >= durationMs - RESUME_END_GUARD_MS) return 0L
        }
        return (savedPositionMs - RESUME_LEAD_MS).coerceAtLeast(0L)
    }

    /**
     * Returns true only when prompting the user to resume makes sense:
     * remembering position is enabled, the media is not a YouTube/live stream,
     * the file is not short or finished, the saved position is valid, and the
     * resulting resume target is strictly greater than 0.
     */
    fun shouldOfferResume(
        savedPositionMs: Long,
        durationMs: Long,
        rememberPosition: Boolean,
        isYouTube: Boolean = false,
        isNetwork: Boolean = false
    ): Boolean {
        if (!rememberPosition) return false
        if (isYouTube) return false
        if (durationMs <= 0L && isNetwork) return false
        return computeResumePosition(savedPositionMs, durationMs) > 0L
    }
}

internal const val RESUME_LEAD_MS = ResumePolicy.RESUME_LEAD_MS

internal fun resumePositionWithLead(positionMs: Long, durationMs: Long = 0L): Long =
    ResumePolicy.computeResumePosition(positionMs, durationMs)
