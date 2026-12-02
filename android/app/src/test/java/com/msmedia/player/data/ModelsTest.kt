package com.msmedia.player.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun languages_sevenWithNativeNames() {
        assertEquals(7, Languages.codes.size)
        assertEquals(
            setOf("ar", "en", "fr", "it", "es", "pt", "tr"),
            Languages.codes.toSet()
        )
        Languages.codes.forEach { code ->
            assertTrue("missing native name for $code", Languages.nativeNames.containsKey(code))
        }
    }

    @Test
    fun languages_onlyArabicIsRtl() {
        assertTrue(Languages.isRtl("ar"))
        listOf("en", "fr", "it", "es", "pt", "tr", "system").forEach {
            assertFalse(it, Languages.isRtl(it))
        }
    }

    @Test
    fun settings_roundTripsThroughJson() {
        val original = AppSettings(
            language = "ar",
            theme = Themes.DARK,
            defaultVolume = 65,
            defaultSpeed = 1.25f,
            seekIntervalSec = 30,
            repeatMode = RepeatModes.ALL,
            shuffle = true,
            videoResizeMode = ResizeModes.ZOOM,
            audioDelayMs = -200
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<AppSettings>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun settings_decodeToleratesMissingFields() {
        val decoded = json.decodeFromString<AppSettings>("""{"language":"fr"}""")
        assertEquals("fr", decoded.language)
        assertEquals(100, decoded.defaultVolume)
        assertEquals(1.0f, decoded.defaultSpeed)
        assertEquals(Themes.LIGHT, decoded.theme)
        assertFalse(decoded.subtitle.ttsMuteMediaAudio)
    }

    @Test
    fun history_progressAndMediaRef() {
        val entry = HistoryEntry(
            uri = "content://media/external/audio/media/26",
            title = "Tone 440",
            mimeType = "audio/mpeg",
            durationMs = 200_000L,
            listenedMs = 50_000L,
            lastPositionMs = 40_000L,
            playCount = 2
        )
        assertEquals(0.25f, entry.progressFraction)
        assertEquals("Tone 440", entry.toMediaRef().displayTitle)
        assertEquals(entry.durationMs, entry.toMediaRef().durationMs)
        assertEquals(0f, entry.copy(durationMs = 0L).progressFraction)
        assertEquals(1f, entry.copy(listenedMs = 999_999L).progressFraction)
    }

    @Test
    fun history_roundTripsThroughJson() {
        val original = AppSettings(
            history = listOf(
                HistoryEntry(
                    uri = "https://example.com/live.m3u8",
                    title = "Live",
                    isVideo = false,
                    isNetwork = true,
                    listenedMs = 123_456L,
                    lastPlayedAt = 1_700_000_000_000L
                )
            )
        )
        val decoded = json.decodeFromString<AppSettings>(json.encodeToString(original))
        assertEquals(original.history, decoded.history)
        assertTrue(decoded.history.single().isNetwork)
    }

    @Test
    fun mediaRef_usesFallbackTitle() {
        assertEquals("movie.mkv", MediaRef(uri = "file:///movies/movie.mkv").displayTitle)
        assertEquals("Custom", MediaRef(uri = "file:///x", title = "Custom").displayTitle)
        assertEquals("x", MediaRef(uri = "file:///x").displayTitle)
    }

    @Test
    fun listsContainAllKnownModes() {
        assertEquals(listOf("off", "one", "all"), RepeatModes.all)
        assertEquals(4, Themes.all.size)
        assertEquals(5, ResizeModes.all.size)
        assertEquals(2, SubtitleSyncModes.all.size)
        assertEquals(4, StartupBehavior.all.size)
    }

    @Test
    fun mediaRefSerializesHeaders() {
        val ref = MediaRef(
            uri = "https://example.com/video",
            title = "Video",
            isNetwork = true,
            headers = mapOf("Referer" to "https://example.com/")
        )
        val decoded = json.decodeFromString<MediaRef>(json.encodeToString(ref))
        assertEquals(ref, decoded)
        assertEquals("https://example.com/", decoded.headers["Referer"])
    }

    @Test
    fun customQuickSkip_requiresMinutesAndBoundsOptionalSeconds() {
        assertEquals(120, parseQuickSkipSeconds("2", ""))
        assertEquals(150, parseQuickSkipSeconds("2", "30"))
        assertEquals(180, parseQuickSkipSeconds("2", "60"))
        assertEquals(null, parseQuickSkipSeconds("", "30"))
        assertEquals(null, parseQuickSkipSeconds("", "8", 8_000L))
        assertEquals(null, parseQuickSkipSeconds("", ""))
        assertEquals(null, parseQuickSkipSeconds("0", "30"))
        assertEquals(null, parseQuickSkipSeconds("2", "0"))
        assertEquals(null, parseQuickSkipSeconds("2", "61"))
        assertEquals(86_460, parseQuickSkipSeconds("1440", "60"))
        assertEquals(1_200_000, parseQuickSkipSeconds("20000", ""))
        assertEquals(1_200_000, parseQuickSkipSeconds("٢٠٠٠٠", ""))
    }

    @Test
    fun customQuickSkip_isBoundedByKnownMediaDuration() {
        assertEquals(3_600, parseQuickSkipSeconds("60", "", 60 * 60_000L))
        assertEquals(null, parseQuickSkipSeconds("61", "", 60 * 60_000L))
        assertEquals(7_200, parseQuickSkipSeconds("120", "", 120 * 60_000L))
        assertEquals(null, parseQuickSkipSeconds("120", "1", 120 * 60_000L))
    }
}
