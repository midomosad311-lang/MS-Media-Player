package com.msmedia.player.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TimeFormatTest {

    @Test
    fun formatTime_withoutHours() {
        assertEquals("0:00", TimeFormat.formatTime(0))
        assertEquals("0:05", TimeFormat.formatTime(5_000))
        assertEquals("2:03", TimeFormat.formatTime(123_000))
        assertEquals("59:59", TimeFormat.formatTime(3_599_000))
    }

    @Test
    fun formatTime_withHours() {
        assertEquals("1:00:00", TimeFormat.formatTime(3_600_000))
        assertEquals("12:34:56", TimeFormat.formatTime(45_296_000))
        assertEquals("0:00:07", TimeFormat.formatTime(7_000, forceHours = true))
    }

    @Test
    fun formatTime_negativeIsClamped() {
        assertEquals("0:00", TimeFormat.formatTime(-5_000))
    }

    @Test
    fun srtTimestamp_formatsMilliseconds() {
        assertEquals("00:00:00,000", TimeFormat.srtTimestamp(0))
        assertEquals("01:02:03,456", TimeFormat.srtTimestamp(3_723_456))
        assertEquals("00:00:05,009", TimeFormat.srtTimestamp(5_009))
    }

    @Test
    fun vttTimestamp_usesDot() {
        assertEquals("01:02:03.456", TimeFormat.vttTimestamp(3_723_456))
    }

    @Test
    fun formatSpeed_keepsOneDecimalWhenNeeded() {
        assertEquals("1.0×", TimeFormat.formatSpeed(1f))
        assertEquals("1.50×", TimeFormat.formatSpeed(1.5f))
        assertEquals("0.75×", TimeFormat.formatSpeed(0.75f))
        assertEquals("2.0×", TimeFormat.formatSpeed(2f))
    }

    @Test
    fun formatSize_units() {
        assertEquals("0 B", TimeFormat.formatSize(0))
        assertEquals("512 B", TimeFormat.formatSize(512))
        assertTrue(TimeFormat.formatSize(1_536).contains("KB"))
        assertTrue(TimeFormat.formatSize(5L * 1024 * 1024).contains("MB"))
        assertTrue(TimeFormat.formatSize(3L * 1024 * 1024 * 1024).contains("GB"))
    }

    @Test
    fun spokenDuration_containsWords() {
        val spoken = TimeFormat.spokenDuration(125_000, "ar")
        assertTrue(spoken.isNotBlank())
        assertTrue(spoken.contains("دقيقت"))
    }

    @Test
    fun spokenDuration_zeroUsesPluralNotSingular_allLanguages() {
        // Regression: French and Portuguese previously announced "1 seconde" / "1 segundo" for 0 ms.
        assertEquals("0 seconds", TimeFormat.spokenDuration(0, "en"))
        assertEquals("0 secondes", TimeFormat.spokenDuration(0, "fr"))
        assertEquals("0 segundos", TimeFormat.spokenDuration(0, "pt"))
        assertEquals("0 segundos", TimeFormat.spokenDuration(0, "es"))
        assertEquals("0 secondi", TimeFormat.spokenDuration(0, "it"))
        assertEquals("0 saniye", TimeFormat.spokenDuration(0, "tr"))
        assertEquals("0 ثانية", TimeFormat.spokenDuration(0, "ar"))
    }

    @Test
    fun spokenDuration_singularAndPluralForms() {
        assertEquals("1 second", TimeFormat.spokenDuration(1_000, "en"))
        assertEquals("1 minute, 5 seconds", TimeFormat.spokenDuration(65_000, "en"))
        assertEquals("1 seconde", TimeFormat.spokenDuration(1_000, "fr"))
        assertEquals("2 secondes", TimeFormat.spokenDuration(2_000, "fr"))
        assertEquals("ثانية واحدة", TimeFormat.spokenDuration(1_000, "ar"))
        assertEquals("ثانيتان", TimeFormat.spokenDuration(2_000, "ar"))
        assertEquals("5 ثوانٍ", TimeFormat.spokenDuration(5_000, "ar"))
        assertEquals("1 hora", TimeFormat.spokenDuration(3_600_000, "pt"))
    }

    @Test
    fun formatDate_isDeterministicForLocale() {
        val stamp = 1_700_000_000_000L
        val first = TimeFormat.formatDate(stamp, Locale.US)
        val second = TimeFormat.formatDate(stamp, Locale.US)
        assertEquals(first, second)
        assertTrue(first.isNotBlank())
    }
}
