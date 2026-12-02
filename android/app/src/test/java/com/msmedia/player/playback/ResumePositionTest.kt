package com.msmedia.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumePositionTest {

    @Test
    fun newFile_doesNotOfferResumeAndStartsAtZero() {
        val duration = 30 * 60_000L
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 0L,
                durationMs = duration,
                rememberPosition = true
            )
        )
        assertEquals(0L, ResumePolicy.computeResumePosition(0L, duration))
    }

    @Test
    fun resumedFile_rewindsWithinOneMinuteWithoutTenMinuteDrift() {
        val duration = 40 * 60_000L
        val saved = 19 * 60_000L + 30_000L // 19:30
        assertTrue(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = saved,
                durationMs = duration,
                rememberPosition = true
            )
        )
        val target = ResumePolicy.computeResumePosition(saved, duration)
        assertEquals(18 * 60_000L + 30_000L, target)
        val delta = saved - target
        assertTrue("Resume drift must be within 1 minute", delta in 0L..60_000L)
    }

    @Test
    fun finishedFile_doesNotOfferResume() {
        val duration = 10 * 60_000L
        val nearEnd = duration - 3_000L
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = nearEnd,
                durationMs = duration,
                rememberPosition = true
            )
        )
        assertEquals(0L, ResumePolicy.computeResumePosition(nearEnd, duration))
        assertEquals(0L, ResumePolicy.computeResumePosition(duration, duration))
    }

    @Test
    fun invalidPosition_negativeOrBeyondDurationRejected() {
        val duration = 10 * 60_000L
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = -15_000L,
                durationMs = duration,
                rememberPosition = true
            )
        )
        assertEquals(0L, ResumePolicy.computeResumePosition(-15_000L, duration))

        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = duration + 120_000L,
                durationMs = duration,
                rememberPosition = true
            )
        )
        assertEquals(0L, ResumePolicy.computeResumePosition(duration + 120_000L, duration))
    }

    @Test
    fun shortFile_doesNotOfferResume() {
        val shortDuration = 45_000L
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 25_000L,
                durationMs = shortDuration,
                rememberPosition = true
            )
        )
        assertEquals(0L, ResumePolicy.computeResumePosition(25_000L, shortDuration))
    }

    @Test
    fun unsavedOrDisabledRememberPosition_doesNotOfferResume() {
        val duration = 20 * 60_000L
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 0L,
                durationMs = duration,
                rememberPosition = true
            )
        )
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 5 * 60_000L,
                durationMs = duration,
                rememberPosition = false
            )
        )
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 5 * 60_000L,
                durationMs = duration,
                rememberPosition = true,
                isYouTube = true
            )
        )
        assertFalse(
            ResumePolicy.shouldOfferResume(
                savedPositionMs = 5 * 60_000L,
                durationMs = 0L,
                rememberPosition = true,
                isNetwork = true
            )
        )
    }

    @Test
    fun resumePositionWithLead_clampsBelowOneMinuteToZero() {
        assertEquals(18 * 60_000L + 30_000L, resumePositionWithLead(19 * 60_000L + 30_000L))
        assertEquals(0L, resumePositionWithLead(60_000L))
        assertEquals(0L, resumePositionWithLead(30_000L))
        assertEquals(0L, resumePositionWithLead(0L))
    }
}
