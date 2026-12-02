package com.msmedia.player.subtitles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleParserTest {

    @Test
    fun parseSrt_parsesBasicCues() {
        val content = """
            1
            00:00:01,000 --> 00:00:03,500
            Hello world

            2
            00:00:04,000 --> 00:00:06,000
            Second line
            continues here
        """.trimIndent()
        val doc = SubtitleParser.parse("movie.srt", content)
        assertEquals("srt", doc.format)
        assertEquals(2, doc.cues.size)
        assertEquals(1, doc.cues[0].index)
        assertEquals(1_000L, doc.cues[0].startMs)
        assertEquals(3_500L, doc.cues[0].endMs)
        assertEquals("Hello world", doc.cues[0].text)
        assertEquals("Second line\ncontinues here", doc.cues[1].text)
    }

    @Test
    fun parseSrt_stripsInlineTagsAndEntities() {
        val content = """
            1
            00:00:01,000 --> 00:00:02,000
            <i>Italic</i> &amp; <b>bold</b>
        """.trimIndent()
        val doc = SubtitleParser.parse("a.srt", content)
        assertEquals("Italic & bold", doc.cues[0].text)
    }

    @Test
    fun parseSrt_supportsMissingBlankLines() {
        val content = """
            1
            00:00:01,000 --> 00:00:02,000
            First
            2
            00:00:03,000 --> 00:00:04,000
            Second
        """.trimIndent()
        val doc = SubtitleParser.parse("a.srt", content)
        assertEquals(2, doc.cues.size)
        assertEquals("Second", doc.cues[1].text)
    }

    @Test
    fun parseVtt_skipsNotesAndHeader() {
        val content = """
            WEBVTT

            NOTE This is a comment

            00:00:01.000 --> 00:00:02.500
            <c.yellow>Colored</c> text

            00:03.000 --> 00:04.000
            Short timestamps
        """.trimIndent()
        val doc = SubtitleParser.parse("subs.vtt", content)
        assertEquals("vtt", doc.format)
        assertEquals(2, doc.cues.size)
        assertEquals("Colored text", doc.cues[0].text)
        assertEquals(3_000L, doc.cues[1].startMs)
    }

    @Test
    fun parseAss_parsesDialogueWithFormat() {
        val content = """
            [Script Info]
            Title: Test

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:01.50,0:00:03.00,Default,,0,0,0,,{\i1}Hello{\i0} world
        """.trimIndent()
        val doc = SubtitleParser.parse("subs.ass", content)
        assertEquals("ass", doc.format)
        assertEquals(1, doc.cues.size)
        assertEquals(1_500L, doc.cues[0].startMs)
        assertEquals(3_000L, doc.cues[0].endMs)
        assertEquals("Hello world", doc.cues[0].text)
    }

    @Test
    fun parseTimestamp_acceptsCommaDotAndShortForms() {
        assertEquals(3_723_456L, SubtitleParser.parseTimestamp("01:02:03,456"))
        assertEquals(3_723_456L, SubtitleParser.parseTimestamp("01:02:03.456"))
        assertEquals(123_000L, SubtitleParser.parseTimestamp("02:03"))
        assertEquals(1_500L, SubtitleParser.parseTimestamp("00:00:01,5"))
        assertNull(SubtitleParser.parseTimestamp("not a time"))
    }

    @Test
    fun decode_detectsUtf8Bom() {
        val text = "مرحبا بالعالم"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            text.toByteArray(Charsets.UTF_8)
        assertEquals(text, SubtitleText.decode(bytes))
    }

    @Test
    fun decode_detectsUtf16LeBom() {
        val text = "Hello"
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            text.toByteArray(Charsets.UTF_16LE)
        assertEquals(text, SubtitleText.decode(bytes))
    }

    @Test
    fun parseBytes_usesUtf8() {
        val content = "1\n00:00:01,000 --> 00:00:02,000\nBonjour\n"
        val doc = SubtitleParser.parseBytes(content.toByteArray(Charsets.UTF_8), "a.srt")
        assertEquals("Bonjour", doc.cues.single().text)
    }

    @Test
    fun parse_emptyContentReturnsEmptyDocument() {
        val doc = SubtitleParser.parse("empty.srt", "")
        assertTrue(doc.cues.isEmpty())
    }

    @Test
    fun paragraphCues_mergesSmallGaps() {
        val cues = listOf(
            SubtitleCue(1, 0, 1_000, "One"),
            SubtitleCue(2, 1_200, 2_000, "Two"),
            SubtitleCue(3, 5_000, 6_000, "Three")
        )
        val merged = SubtitleParser.paragraphCues(cues, maxGapMs = 500)
        assertEquals(2, merged.size)
        assertEquals("One\nTwo", merged[0].text)
        assertEquals(0L, merged[0].startMs)
        assertEquals(2_000L, merged[0].endMs)
        assertEquals("Three", merged[1].text)
    }
}
