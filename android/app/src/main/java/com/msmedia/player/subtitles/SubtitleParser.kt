package com.msmedia.player.subtitles

import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class SubtitleDocument(
    val format: String,
    val cues: List<SubtitleCue>
)

/**
 * Decoder that understands BOMs and the encodings most commonly used for
 * Arabic subtitle files.  It prefers strict UTF-8 and only falls back to legacy
 * code pages when the bytes are not valid UTF-8.
 */
object SubtitleText {
    fun decode(bytes: ByteArray, preferred: String = "UTF-8"): String {
        if (bytes.isEmpty()) return ""
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return decodeWith(bytes, 3, bytes.size - 3, "UTF-8")
                ?: String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return decodeWith(bytes, 2, bytes.size - 2, "UTF-16LE")
                ?: String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return decodeWith(bytes, 2, bytes.size - 2, "UTF-16BE")
                ?: String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }

        val preferredClean = preferred.trim().uppercase()
        val candidates = linkedSetOf<String>()
        if (preferredClean.isNotBlank() && preferredClean != "AUTO") candidates += preferredClean
        candidates += "UTF-8"
        candidates += "WINDOWS-1256"
        candidates += "WINDOWS-1252"
        candidates += "ISO-8859-1"
        for (charset in candidates) {
            val decoded = decodeWith(bytes, 0, bytes.size, charset)
            if (decoded != null) return decoded.removePrefix("\uFEFF")
        }
        return String(bytes, Charsets.ISO_8859_1)
    }

    private fun decodeWith(bytes: ByteArray, offset: Int, length: Int, charsetName: String): String? {
        val charset: Charset = try {
            Charset.forName(charsetName)
        } catch (_: Throwable) {
            return null
        }
        return try {
            val decoder = charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes, offset, length)).toString().removePrefix("\uFEFF")
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Own subtitle parser for SRT, WebVTT, ASS and SSA.
 *
 * We keep our own model because it gives us a uniform timing model for the
 * live overlay, the timing offset control and the TXT/SRT/DOCX/PDF exporters.
 */
object SubtitleParser {

    private val timestampLine = Regex("""(\d{1,3}:\d{2}:\d{2}[,.]\d{1,3}|\d{1,3}:\d{2}[,.]\d{1,3})\s*-->\s*(\d{1,3}:\d{2}:\d{2}[,.]\d{1,3}|\d{1,3}:\d{2}[,.]\d{1,3})""")

    fun parseBytes(bytes: ByteArray, fileName: String, encoding: String = "UTF-8"): SubtitleDocument {
        val content = SubtitleText.decode(bytes, encoding)
        return parse(fileName, content)
    }

    fun parse(fileName: String, content: String): SubtitleDocument {
        val normalized = content.replace("\r\n", "\n").replace('\r', '\n').removePrefix("\uFEFF")
        val extension = fileName.substringAfterLast('.', "").lowercase()
        val format = when {
            extension in setOf("vtt", "webvtt") -> "vtt"
            extension in setOf("ass", "ssa") -> "ass"
            extension == "srt" -> "srt"
            normalized.contains("WEBVTT", ignoreCase = true) -> "vtt"
            normalized.contains("[Script Info]", ignoreCase = true) ||
                normalized.contains("Dialogue:", ignoreCase = true) -> "ass"
            else -> "srt"
        }
        val cues = when (format) {
            "vtt" -> parseVtt(normalized)
            "ass" -> parseAss(normalized)
            else -> parseSrt(normalized)
        }.let { if (it.isEmpty() && format != "srt") parseSrt(normalized) else it }
        val cleaned = cues
            .filter { it.text.isNotBlank() && it.endMs > it.startMs }
            .sortedBy { it.startMs }
            .mapIndexed { index, cue -> cue.copy(index = index + 1) }
        return SubtitleDocument(format, cleaned)
    }

    private fun parseSrt(content: String): List<SubtitleCue> {
        val blocks = content.split(Regex("""\n[ \t]*\n"""))
        val cues = mutableListOf<SubtitleCue>()
        for (block in blocks) {
            val lines = block.lines()
            if (lines.isEmpty()) continue
            var timeIndex = -1
            var match: MatchResult? = null
            for ((index, line) in lines.withIndex()) {
                val result = timestampLine.find(line)
                if (result != null) {
                    timeIndex = index
                    match = result
                    break
                }
            }
            if (timeIndex < 0 || match == null) continue
            val start = parseTimestamp(match.groupValues[1]) ?: continue
            val end = parseTimestamp(match.groupValues[2]) ?: continue
            val text = lines.drop(timeIndex + 1)
                .joinToString("\n")
                .trim()
                .let { stripInlineTags(it) }
                .let { decodeEntities(it) }
            if (text.isNotBlank()) cues += SubtitleCue(0, start, end, text)
        }
        if (cues.isNotEmpty()) {
            // A file without blank lines between cues produces fewer blocks
            // than timestamps; re-parse it line by line so no cue is lost.
            val timestampCount = timestampLine.findAll(content).count()
            if (timestampCount > cues.size) return parseTimedText(content)
            return cues
        }
        // Fallback for files without blank lines between cues.
        return parseTimedText(content)
    }

    private fun parseVtt(content: String): List<SubtitleCue> {
        val withoutHeader = content.lines()
            .filterNot { it.trim().startsWith("WEBVTT") }
            .joinToString("\n")
        val blocks = withoutHeader.split(Regex("""\n[ \t]*\n"""))
        val cues = mutableListOf<SubtitleCue>()
        for (block in blocks) {
            val trimmed = block.trim()
            if (trimmed.isEmpty()) continue
            val first = trimmed.lineSequence().firstOrNull()?.trim().orEmpty()
            if (first.startsWith("NOTE") || first.startsWith("STYLE") || first.startsWith("REGION")) continue
            val lines = trimmed.lines()
            val timeIndex = lines.indexOfFirst { it.contains("-->") }
            if (timeIndex < 0) continue
            val match = timestampLine.find(lines[timeIndex]) ?: continue
            val start = parseTimestamp(match.groupValues[1]) ?: continue
            val end = parseTimestamp(match.groupValues[2]) ?: continue
            val text = lines.drop(timeIndex + 1)
                .joinToString("\n")
                .trim()
                .let { stripInlineTags(it) }
                .let { decodeEntities(it) }
            if (text.isNotBlank()) cues += SubtitleCue(0, start, end, text)
        }
        return cues
    }

    private fun parseAss(content: String): List<SubtitleCue> {
        val lines = content.lines()
        var inEvents = false
        var fields = listOf(
            "Layer", "Start", "End", "Style", "Name",
            "MarginL", "MarginR", "MarginV", "Effect", "Text"
        )
        val cues = mutableListOf<SubtitleCue>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.startsWith("[")) {
                inEvents = line.equals("[Events]", ignoreCase = true)
                continue
            }
            if (!inEvents) continue
            if (line.startsWith("Format:", ignoreCase = true)) {
                fields = line.substringAfter(':').split(',').map { it.trim() }
                continue
            }
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val payload = line.substringAfter(':').trim()
            val parts = payload.split(',', limit = fields.size)
            if (parts.size < fields.size) continue
            val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
            val endIndex = fields.indexOfFirst { it.equals("End", ignoreCase = true) }
            val textIndex = fields.indexOfFirst { it.equals("Text", ignoreCase = true) }
            if (startIndex < 0 || endIndex < 0 || textIndex < 0) continue
            val start = parseAssTimestamp(parts[startIndex]) ?: continue
            val end = parseAssTimestamp(parts[endIndex]) ?: continue
            var text = parts[textIndex]
                .replace("\\N", "\n")
                .replace("\\n", "\n")
                .replace("\\h", " ")
                .replace(Regex("""\{[^}]*\}"""), "")
            text = decodeEntities(stripInlineTags(text)).trim()
            if (text.isNotBlank()) cues += SubtitleCue(0, start, end, text)
        }
        return cues
    }

    private fun parseTimedText(content: String): List<SubtitleCue> {
        val matches = timestampLine.findAll(content).toList()
        if (matches.isEmpty()) return emptyList()
        val cues = mutableListOf<SubtitleCue>()
        for ((index, match) in matches.withIndex()) {
            val start = parseTimestamp(match.groupValues[1]) ?: continue
            val end = parseTimestamp(match.groupValues[2]) ?: continue
            val from = match.range.last + 1
            val to = if (index + 1 < matches.size) matches[index + 1].range.first else content.length
            val rawText = content.substring(from.coerceAtMost(content.length), to.coerceAtLeast(from))
            val text = rawText.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .filterNot { Regex("""^\d+$""").matches(it) }
                .joinToString("\n")
                .let { stripInlineTags(it) }
                .let { decodeEntities(it) }
            if (text.isNotBlank()) cues += SubtitleCue(0, start, end, text)
        }
        return cues
    }

    fun parseTimestamp(value: String): Long? {
        val cleaned = value.trim().replace(',', '.')
        val dot = cleaned.lastIndexOf('.')
        val fraction = if (dot >= 0) cleaned.substring(dot + 1) else "0"
        val main = if (dot >= 0) cleaned.substring(0, dot) else cleaned
        val parts = main.split(':')
        if (parts.size !in 2..3) return null
        val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        val minutes = if (parts.size == 3) parts[1].toLongOrNull() ?: return null else parts[0].toLongOrNull() ?: return null
        val seconds = if (parts.size == 3) parts[2].toLongOrNull() ?: return null else parts[1].toLongOrNull() ?: return null
        val millis = when (fraction.length) {
            0 -> 0L
            1 -> fraction.padEnd(3, '0').toLongOrNull() ?: 0L
            2 -> fraction.padEnd(3, '0').toLongOrNull() ?: 0L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return ((hours * 60 + minutes) * 60 + seconds) * 1000 + millis
    }

    private fun parseAssTimestamp(value: String): Long? {
        val cleaned = value.trim().replace(',', '.')
        val parts = cleaned.split(':')
        if (parts.size != 3) return parseTimestamp(cleaned)
        val hours = parts[0].toLongOrNull() ?: return null
        val minutes = parts[1].toLongOrNull() ?: return null
        val secondsPart = parts[2]
        val dot = secondsPart.indexOf('.')
        val seconds = (if (dot >= 0) secondsPart.substring(0, dot) else secondsPart).toLongOrNull() ?: return null
        val fraction = if (dot >= 0) secondsPart.substring(dot + 1) else "0"
        val millis = when (fraction.length) {
            0 -> 0L
            1 -> (fraction.toLongOrNull() ?: 0L) * 100
            2 -> (fraction.toLongOrNull() ?: 0L) * 10
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return ((hours * 60 + minutes) * 60 + seconds) * 1000 + millis
    }

    private fun stripInlineTags(text: String): String {
        return text
            .replace(Regex("""<[^>]+>"""), "")
            .replace(Regex("""\{\\[^}]*\}"""), "")
    }

    private fun decodeEntities(text: String): String {
        var result = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
        result = result.replace(Regex("""&#(\d+);""")) { match ->
            match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
        }
        return result
    }

    /** Group nearby cues so "paragraph" mode can display a complete thought. */
    fun paragraphCues(cues: List<SubtitleCue>, maxGapMs: Long = 800, maxDurationMs: Long = 15_000): List<SubtitleCue> {
        if (cues.isEmpty()) return emptyList()
        val groups = mutableListOf<SubtitleCue>()
        var start = cues.first().startMs
        var end = cues.first().endMs
        val text = StringBuilder(cues.first().text)
        var index = 1
        while (index < cues.size) {
            val cue = cues[index]
            val gap = cue.startMs - end
            val mergedDuration = cue.endMs - start
            if (gap in 0..maxGapMs && mergedDuration <= maxDurationMs) {
                if (text.isNotEmpty()) text.append('\n')
                text.append(cue.text)
                end = maxOf(end, cue.endMs)
            } else {
                groups += SubtitleCue(groups.size + 1, start, end, text.toString())
                start = cue.startMs
                end = cue.endMs
                text.clear().append(cue.text)
            }
            index++
        }
        groups += SubtitleCue(groups.size + 1, start, end, text.toString())
        return groups
    }

    fun activeText(
        cues: List<SubtitleCue>,
        positionMs: Long,
        offsetMs: Long,
        paragraphMode: Boolean
    ): String {
        if (cues.isEmpty()) return ""
        val effective = (positionMs - offsetMs).coerceAtLeast(0L)
        val source = if (paragraphMode) paragraphCues(cues) else cues
        return source.filter { effective >= it.startMs && effective < it.endMs }
            .joinToString("\n") { it.text }
    }

    fun activeTextNear(
        cues: List<SubtitleCue>,
        positionMs: Long,
        offsetMs: Long,
        paragraphMode: Boolean
    ): String {
        val direct = activeText(cues, positionMs, offsetMs, paragraphMode)
        if (direct.isNotBlank()) return direct
        val effective = (positionMs - offsetMs).coerceAtLeast(0L)
        val source = if (paragraphMode) paragraphCues(cues) else cues
        val nearest = source.minByOrNull { cue ->
            when {
                effective < cue.startMs -> cue.startMs - effective
                effective > cue.endMs -> effective - cue.endMs
                else -> 0L
            }
        } ?: return ""
        val distance = when {
            effective < nearest.startMs -> nearest.startMs - effective
            effective > nearest.endMs -> effective - nearest.endMs
            else -> 0L
        }
        return if (distance <= 300L) nearest.text else ""
    }
}
