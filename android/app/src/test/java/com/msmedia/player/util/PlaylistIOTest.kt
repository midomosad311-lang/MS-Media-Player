package com.msmedia.player.util

import com.msmedia.player.data.MediaRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistIOTest {

    @Test
    fun export_producesExtendedM3u() {
        val items = listOf(
            MediaRef(uri = "content://media/1", title = "First", durationMs = 65_000),
            MediaRef(uri = "https://example.com/stream.mp3", title = "Live")
        )
        val text = PlaylistIO.toM3u(items)
        assertTrue(text.startsWith("#EXTM3U\n"))
        assertTrue(text.contains("#EXTINF:65,First\ncontent://media/1\n"))
        assertTrue(text.contains("#EXTINF:-1,Live\nhttps://example.com/stream.mp3\n"))
    }

    @Test
    fun export_skipsBlankUris() {
        val text = PlaylistIO.toM3u(listOf(MediaRef(uri = "", title = "Broken")))
        assertEquals("#EXTM3U\n", text)
    }

    @Test
    fun parse_roundTripsExportedPlaylist() {
        val items = listOf(
            MediaRef(uri = "file:///music/song%20one.mp3", title = "Song One", durationMs = 180_000),
            MediaRef(uri = "https://radio.example/live", title = "Radio", durationMs = 0)
        )
        val parsed = PlaylistIO.parseM3u(PlaylistIO.toM3u(items))
        assertEquals(2, parsed.size)
        assertEquals("file:///music/song%20one.mp3", parsed[0].uri)
        assertEquals("Song One", parsed[0].title)
        assertEquals(180_000, parsed[0].durationMs)
        assertEquals("Radio", parsed[1].title)
        assertTrue(parsed[1].isNetwork)
    }

    @Test
    fun parse_handlesCommentsAndBlankLines() {
        val content = """
            #EXTM3U
            # a comment

            #EXTINF:12.5, My Track
            /storage/emulated/0/Music/track.mp3
            #EXTINF:-1,Live stream
            http://example.com/live.m3u8
        """.trimIndent()
        val parsed = PlaylistIO.parseM3u(content)
        assertEquals(2, parsed.size)
        assertEquals("file:///storage/emulated/0/Music/track.mp3", parsed[0].uri)
        assertEquals(12_500, parsed[0].durationMs)
        assertEquals("My Track", parsed[0].title)
        assertEquals("application/x-mpegURL", parsed[1].mimeType)
    }

    @Test
    fun parse_normalizesWindowsPaths() {
        val parsed = PlaylistIO.parseM3u("C:\\Music\\one.flac")
        assertEquals(1, parsed.size)
        assertEquals("file:///C:/Music/one.flac", parsed[0].uri)
        assertFalse(parsed[0].isNetwork)
    }

    @Test
    fun parse_usesFileNameWhenTitleMissing() {
        val parsed = PlaylistIO.parseM3u("https://example.com/media/movie.mp4")
        assertEquals("movie.mp4", parsed[0].title)
        assertEquals("video/mp4", parsed[0].mimeType)
    }

    @Test
    fun parse_emptyTextReturnsNoItems() {
        assertTrue(PlaylistIO.parseM3u("").isEmpty())
        assertTrue(PlaylistIO.parseM3u("#EXTM3U\n").isEmpty())
    }
}
