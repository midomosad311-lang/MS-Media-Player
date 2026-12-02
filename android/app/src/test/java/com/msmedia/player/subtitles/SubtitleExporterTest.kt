package com.msmedia.player.subtitles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class SubtitleExporterTest {

    private val cues = listOf(
        SubtitleCue(1, 1_000, 3_500, "Hello world"),
        SubtitleCue(2, 4_000, 6_000, "مرحبا بالعالم")
    )

    @Test
    fun suggestedName_usesExtensionAndStem() {
        assertEquals("movie.srt", SubtitleExporter.suggestedName("movie.srt", SubtitleExportFormat.SRT))
        assertEquals("movie.txt", SubtitleExporter.suggestedName("movie", SubtitleExportFormat.TXT))
        assertEquals("subtitles.pdf", SubtitleExporter.suggestedName("", SubtitleExportFormat.PDF))
    }

    @Test
    fun buildTxt_separatesCuesWithBlankLines() {
        val text = SubtitleExporter.buildTxt(cues)
        assertTrue(text.contains("Hello world"))
        assertTrue(text.contains("مرحبا بالعالم"))
        assertTrue(text.contains("\n\n"))
        assertTrue(text.endsWith("\n"))
    }

    @Test
    fun buildTxt_emptyReturnsEmptyString() {
        assertEquals("", SubtitleExporter.buildTxt(emptyList()))
    }

    @Test
    fun buildSrt_writesIndicesAndTimestamps() {
        val text = SubtitleExporter.buildSrt(cues)
        val expected = """
            1
            00:00:01,000 --> 00:00:03,500
            Hello world

            2
            00:00:04,000 --> 00:00:06,000
            مرحبا بالعالم
        """.trimIndent() + "\n"
        assertEquals(expected, text)
    }

    @Test
    fun buildSrt_appliesPositiveAndNegativeOffset() {
        val shifted = SubtitleExporter.buildSrt(cues.take(1), offsetMs = 1_500)
        assertTrue(shifted.contains("00:00:02,500 --> 00:00:05,000"))

        val clamped = SubtitleExporter.buildSrt(cues.take(1), offsetMs = -5_000)
        assertTrue(clamped.contains("00:00:00,000 --> 00:00:00,001"))
    }

    @Test
    fun buildDocx_producesValidZipWithDocument() {
        val bytes = SubtitleExporter.buildDocx(cues, title = "Test")
        assertTrue(bytes.size > 400)
        val entries = mutableSetOf<String>()
        var documentXml = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries += entry.name
                if (entry.name == "word/document.xml") {
                    documentXml = zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        assertTrue(entries.contains("[Content_Types].xml"))
        assertTrue(entries.contains("_rels/.rels"))
        assertTrue(entries.contains("word/document.xml"))
        assertTrue(documentXml.contains("Hello world"))
        assertTrue(documentXml.contains("مرحبا بالعالم"))
        assertTrue(documentXml.contains("w:bidi"))
        assertTrue(documentXml.contains("w:jc w:val=\"right\""))
    }

    @Test
    fun buildSrt_timestampsAreMonotonic() {
        val text = SubtitleExporter.buildSrt(cues)
        val timestamps = Regex("""\d{2}:\d{2}:\d{2},\d{3}""").findAll(text).toList()
        assertEquals(4, timestamps.size)
        val values = timestamps.map { it.value }
        assertEquals(values.sorted(), values)
    }
}
