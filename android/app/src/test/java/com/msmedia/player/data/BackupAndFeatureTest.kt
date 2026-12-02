package com.msmedia.player.data

import androidx.annotation.OptIn as AndroidOptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.msmedia.player.i18n.I18n
import com.msmedia.player.playback.DelayAudioProcessor
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.util.PlaylistIO
import com.msmedia.player.youtube.YouTubeResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class BackupAndFeatureTest {

    @Test
    fun backupJson_roundTripsCompleteUserData() {
        val ref = MediaRef(
            uri = "content://media/external/audio/1",
            title = "Track One.mp3",
            mimeType = "audio/mpeg",
            durationMs = 240_000L
        )
        val settings = AppSettings(
            language = "ar",
            seekIntervalSec = 300,
            quickSkipSec = 300,
            favorites = listOf(ref),
            history = listOf(
                HistoryEntry(
                    uri = ref.uri,
                    title = ref.title,
                    mimeType = ref.mimeType,
                    durationMs = ref.durationMs,
                    listenedMs = 120_000L,
                    lastPositionMs = 120_000L,
                    playCount = 3
                )
            ),
            bookmarks = mapOf(
                ref.uri to listOf(Bookmark(id = "b1", name = "Chorus", positionMs = 65_000L))
            ),
            namedPlaylists = mapOf("My List" to listOf(ref)),
            resumePositions = mapOf(ref.uri to 120_000L)
        )

        val raw = BackupManager.encodeToJson(settings, appVersion = "2.0")
        val envelope = BackupManager.decodeFromJson(raw)
        assertNotNull(envelope)
        assertEquals("2.0", envelope!!.appVersion)
        assertEquals(BackupManager.SCHEMA_VERSION, envelope.schema)
        assertEquals(settings, envelope.settings)
    }

    @Test
    fun backupJson_rejectsCorruptOrInvalidFilesSafely() {
        assertNull(BackupManager.decodeFromJson(""))
        assertNull(BackupManager.decodeFromJson("   "))
        assertNull(BackupManager.decodeFromJson("not json at all"))
        assertNull(BackupManager.decodeFromJson("{}"))
        assertNull(BackupManager.decodeFromJson("""{"schema":999,"settings":{}}"""))
        assertNull(BackupManager.decodeFromJson("""{"schema":0,"settings":{}}"""))
        assertNull(BackupManager.decodeFromJson("""{"schema":1,"settings":"invalid"}"""))
    }

    @Test
    fun csvCell_escapesCommasQuotesAndNewlines() {
        assertEquals("Plain", BackupManager.csvCell("Plain"))
        assertEquals("\"Hello, World\"", BackupManager.csvCell("Hello, World"))
        assertEquals("\"Say \"\"Hi\"\"\"", BackupManager.csvCell("Say \"Hi\""))
        assertEquals("\"Line1\nLine2\"", BackupManager.csvCell("Line1\r\nLine2"))
    }

    @Test
    fun playerUiState_separatesAudioAndVideoControlsStrictly() {
        val mp3WithAlbumArt = PlayerUiState(
            current = MediaRef(uri = "file:///music/song.mp3", title = "song.mp3", mimeType = ""),
            hasVideo = true
        )
        assertTrue(mp3WithAlbumArt.isAudioOnly)
        assertFalse(mp3WithAlbumArt.showVideoControls)

        val audioMime = PlayerUiState(
            current = MediaRef(uri = "content://media/1", title = "Clip", mimeType = "audio/flac"),
            hasVideo = true
        )
        assertTrue(audioMime.isAudioOnly)
        assertFalse(audioMime.showVideoControls)

        val videoFile = PlayerUiState(
            current = MediaRef(uri = "file:///videos/movie.mp4", title = "movie.mp4", mimeType = "video/mp4"),
            hasVideo = true
        )
        assertFalse(videoFile.isAudioOnly)
        assertTrue(videoFile.showVideoControls)
    }

    @Test
    fun i18nResolveLanguage_followsDeviceAndSupportsAllSeven() {
        assertEquals("ar", I18n.resolveLanguage(Languages.SYSTEM, systemLanguage = "ar"))
        assertEquals("fr", I18n.resolveLanguage(Languages.SYSTEM, systemLanguage = "fr"))
        assertEquals("tr", I18n.resolveLanguage(Languages.SYSTEM, systemLanguage = "tr"))
        assertEquals("en", I18n.resolveLanguage(Languages.SYSTEM, systemLanguage = "de"))
        assertEquals("es", I18n.resolveLanguage("es", systemLanguage = "ar"))
    }

    @Test
    fun smartPlaylists_buildDeterministicLists() {
        val a = MediaRef(uri = "file:///a.mp3", title = "A", durationMs = 200_000L, addedAt = 100L)
        val b = MediaRef(uri = "file:///b.mp3", title = "B", durationMs = 200_000L, addedAt = 200L)
        val settings = AppSettings(
            favorites = listOf(a),
            history = listOf(
                HistoryEntry(uri = a.uri, title = "A", durationMs = 200_000L, listenedMs = 199_000L, playCount = 5, lastPlayedAt = 10L),
                HistoryEntry(uri = b.uri, title = "B", durationMs = 200_000L, listenedMs = 60_000L, playCount = 2, lastPlayedAt = 20L)
            )
        )
        assertEquals(listOf(a.uri), SmartPlaylistBuilder.items(settings, SmartPlaylists.FAVORITES).map { it.uri })
        assertEquals(listOf(a.uri, b.uri), SmartPlaylistBuilder.items(settings, SmartPlaylists.MOST_PLAYED).map { it.uri })
        assertEquals(listOf(b.uri), SmartPlaylistBuilder.items(settings, SmartPlaylists.UNFINISHED).map { it.uri })
    }

    @AndroidOptIn(UnstableApi::class)
    @Test
    fun delayAudioProcessor_shiftsPcmFramesForPositiveAndNegativeDelay() {
        val proc = DelayAudioProcessor()
        val fmt = AudioProcessor.AudioFormat(1000, 1, C.ENCODING_PCM_16BIT) // 1 frame = 2 bytes = 1ms
        proc.setDelayMs(2) // 2 frames = 4 bytes delay
        proc.configure(fmt)
        val input = ByteBuffer.wrap(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
        proc.queueInput(input)
        val out = proc.getOutput()
        val bytes = ByteArray(out.remaining())
        out.get(bytes)
        // First 4 bytes are silence (0), followed by first 4 bytes of input (1,2,3,4)
        assertEquals(listOf<Byte>(0, 0, 0, 0, 1, 2, 3, 4), bytes.toList())

        // Negative delay (-2ms) skips the first 4 bytes
        proc.setDelayMs(-2)
        val input2 = ByteBuffer.wrap(byteArrayOf(10, 20, 30, 40, 50, 60, 70, 80))
        proc.queueInput(input2)
        val out2 = proc.getOutput()
        val bytes2 = ByteArray(out2.remaining())
        out2.get(bytes2)
        assertEquals(listOf<Byte>(50, 60, 70, 80), bytes2.toList())
    }

    @Test
    fun playlistM3u_roundTripsAndHandlesEmptyOrCorruptInputs() {
        val refs = listOf(
            MediaRef(uri = "file:///sdcard/a.mp3", title = "Song A", durationMs = 120_000L),
            MediaRef(uri = "https://example.com/live.mp4", title = "Video B", durationMs = 60_000L, isNetwork = true)
        )
        val m3u = PlaylistIO.toM3u(refs)
        val parsed = PlaylistIO.parseM3u(m3u)
        assertEquals(2, parsed.size)
        assertEquals("Song A", parsed[0].title)
        assertEquals("https://example.com/live.mp4", parsed[1].uri)

        assertTrue(PlaylistIO.parseM3u("").isEmpty())
        assertTrue(PlaylistIO.parseM3u("#EXTM3U\n#EXTINF:10,Only Comment\n   \n").isEmpty())
    }

    @Test
    fun youTubeResolver_validatesUrlPatternsStrictly() {
        assertTrue(YouTubeResolver.isYouTubeUrl("https://www.youtube.com/watch?v=jNQXAC9IVRw"))
        assertTrue(YouTubeResolver.isYouTubeUrl("https://youtu.be/jNQXAC9IVRw"))
        assertTrue(YouTubeResolver.isYouTubeUrl("https://music.youtube.com/watch?v=jNQXAC9IVRw"))
        assertFalse(YouTubeResolver.isYouTubeUrl("https://example.com/video.mp4"))
        assertFalse(YouTubeResolver.isYouTubeUrl("not a url"))
        assertFalse(YouTubeResolver.isYouTubeUrl(""))
    }

    @Test
    fun i18nCatalogs_haveFullParityAndV4AboutDeveloperContent() {
        val dir = listOf(
            File("src/main/assets/i18n"),
            File("app/src/main/assets/i18n")
        ).first { it.isDirectory }

        val langs = listOf("ar", "en", "fr", "it", "es", "pt", "tr")
        val parsed = langs.associateWith { code ->
            val raw = File(dir, "$code.json").readText(Charsets.UTF_8)
            Json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content }
        }

        val baseKeys = parsed.getValue("en").keys
        assertTrue(baseKeys.size >= 560)
        langs.forEach { code ->
            val map = parsed.getValue(code)
            assertEquals("Key mismatch in $code.json", baseKeys, map.keys)
            map.forEach { (k, v) ->
                assertTrue("Empty value for $code.$k", v.isNotBlank())
            }
            assertFalse(
                "contact_hint in $code.json should not mention GitHub",
                map.getValue("contact_hint").contains("github", ignoreCase = true)
            )
        }

        assertEquals("محمد مسعد أبو النجا", parsed.getValue("ar").getValue("developer_name"))
        assertEquals("Mohamed Mosad Abu El-Naga", parsed.getValue("en").getValue("developer_name"))
        assertEquals(
            "مطور مواقع ويب وتطبيقات للأندرويد والويندوز.",
            parsed.getValue("ar").getValue("developer_role")
        )
        assertEquals("حول التطبيق", parsed.getValue("ar").getValue("about_app_title"))
        assertEquals("حول المطور", parsed.getValue("ar").getValue("about_developer_title"))
        assertEquals("التواصل مع المطور", parsed.getValue("ar").getValue("contact_developer_title"))
    }

    @Test
    fun backupJson_v4CompatibleWithV2AndV4Envelopes() {
        val settings = AppSettings(language = "ar", seekIntervalSec = 15)
        val rawV2 = BackupManager.encodeToJson(settings, appVersion = "2.0")
        val rawV4 = BackupManager.encodeToJson(settings, appVersion = "4.0")
        assertEquals(settings, BackupManager.decodeFromJson(rawV2)?.settings)
        assertEquals(settings, BackupManager.decodeFromJson(rawV4)?.settings)
    }
}
