package com.msmedia.player.subtitles

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.msmedia.player.util.TimeFormat
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class SubtitleExportFormat(val extension: String, val mimeType: String) {
    TXT("txt", "text/plain"),
    SRT("srt", "application/x-subrip"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    PDF("pdf", "application/pdf");

    companion object {
        fun fromKey(key: String): SubtitleExportFormat? =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
    }
}

/**
 * Exports subtitle cues to TXT, SRT, DOCX and PDF without any third party
 * dependency.  PDF rendering uses [StaticLayout], which applies the platform's
 * bidi algorithm and Arabic shaping; DOCX uses the minimal OpenXML package.
 */
object SubtitleExporter {

    fun suggestedName(sourceName: String, format: SubtitleExportFormat): String {
        val stem = sourceName.substringBeforeLast('.', sourceName).ifBlank { "subtitles" }
        return "$stem.${format.extension}"
    }

    fun buildTxt(cues: List<SubtitleCue>): String {
        if (cues.isEmpty()) return ""
        return cues.joinToString("\n\n") { it.text.trim() } + "\n"
    }

    fun buildSrt(cues: List<SubtitleCue>, offsetMs: Long = 0L): String {
        if (cues.isEmpty()) return ""
        val builder = StringBuilder()
        cues.forEachIndexed { index, cue ->
            val start = (cue.startMs + offsetMs).coerceAtLeast(0L)
            val end = (cue.endMs + offsetMs).coerceAtLeast(start + 1L)
            builder.append(index + 1).append('\n')
            builder.append(TimeFormat.srtTimestamp(start))
                .append(" --> ")
                .append(TimeFormat.srtTimestamp(end))
                .append('\n')
            builder.append(cue.text.trim()).append('\n')
            if (index != cues.lastIndex) builder.append('\n')
        }
        return builder.toString()
    }

    /** Builds a valid minimal .docx package in memory. */
    fun buildDocx(cues: List<SubtitleCue>, offsetMs: Long = 0L, title: String = ""): ByteArray {
        val paragraphs = StringBuilder()
        paragraphs.append(paragraph(title.ifBlank { "Subtitles" }, size = 32, bold = true, center = true))
        cues.forEach { cue ->
            val start = (cue.startMs + offsetMs).coerceAtLeast(0L)
            val end = (cue.endMs + offsetMs).coerceAtLeast(start + 1L)
            val stamp = "${TimeFormat.srtTimestamp(start)} --> ${TimeFormat.srtTimestamp(end)}"
            paragraphs.append(paragraph(stamp, size = 16, color = "808080"))
            paragraphs.append(paragraph(cue.text.trim(), size = 24, rtl = containsArabic(cue.text)))
        }

        val document = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                $paragraphs
                <w:sectPr>
                  <w:pgSz w:w="11906" w:h="16838"/>
                  <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/>
                </w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()

        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val relationships = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            fun add(name: String, content: String) {
                val entry = ZipEntry(name)
                entry.time = 0L
                zip.putNextEntry(entry)
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", relationships)
            add("word/document.xml", document)
        }
        return output.toByteArray()
    }

    fun writePdf(
        output: OutputStream,
        cues: List<SubtitleCue>,
        offsetMs: Long = 0L,
        title: String = ""
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val titlePaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.BLACK
        }
        val stampPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 9.5f
            color = Color.rgb(128, 128, 128)
        }
        val textPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 13f
            color = Color.BLACK
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = margin

        fun newPage() {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = margin
        }

        fun drawLayout(layout: StaticLayout) {
            if (y + layout.height > pageHeight - margin) newPage()
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        val heading = title.ifBlank { "Subtitles" }
        drawLayout(
            StaticLayout.Builder.obtain(heading, 0, heading.length, titlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.ANYRTL_LTR)
                .setIncludePad(false)
                .build()
        )
        y += 6f

        cues.forEach { cue ->
            val start = (cue.startMs + offsetMs).coerceAtLeast(0L)
            val end = (cue.endMs + offsetMs).coerceAtLeast(start + 1L)
            val stamp = "${TimeFormat.srtTimestamp(start)} --> ${TimeFormat.srtTimestamp(end)}"
            drawLayout(
                StaticLayout.Builder.obtain(stamp, 0, stamp.length, stampPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .build()
            )
            val text = cue.text.trim()
            if (text.isNotEmpty()) {
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, textPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(TextDirectionHeuristics.ANYRTL_LTR)
                    .setLineSpacing(2f, 1f)
                    .setIncludePad(false)
                    .build()
                drawLayout(layout)
            }
            y += 4f
        }

        pdf.finishPage(page)
        pdf.writeTo(output)
        pdf.close()
    }

    fun export(
        context: Context,
        uri: Uri,
        cues: List<SubtitleCue>,
        format: SubtitleExportFormat,
        offsetMs: Long = 0L,
        title: String = ""
    ): Boolean {
        if (cues.isEmpty()) return false
        return try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                when (format) {
                    SubtitleExportFormat.TXT ->
                        output.write(buildTxt(cues).toByteArray(Charsets.UTF_8))
                    SubtitleExportFormat.SRT ->
                        output.write(buildSrt(cues, offsetMs).toByteArray(Charsets.UTF_8))
                    SubtitleExportFormat.DOCX ->
                        output.write(buildDocx(cues, offsetMs, title))
                    SubtitleExportFormat.PDF ->
                        writePdf(output, cues, offsetMs, title)
                }
            } ?: return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun paragraph(
        text: String,
        size: Int,
        bold: Boolean = false,
        center: Boolean = false,
        color: String = "000000",
        rtl: Boolean = false
    ): String {
        val properties = StringBuilder()
        if (bold) properties.append("<w:b/>")
        if (color != "000000") properties.append("<w:color w:val=\"$color\"/>")
        properties.append("<w:sz w:val=\"$size\"/><w:szCs w:val=\"$size\"/>")
        val paragraphProperties = StringBuilder()
        if (rtl) {
            paragraphProperties.append("<w:bidi/>")
            paragraphProperties.append("<w:jc w:val=\"right\"/>")
        } else if (center) {
            paragraphProperties.append("<w:jc w:val=\"center\"/>")
        }
        return buildString {
            append("<w:p>")
            if (paragraphProperties.isNotEmpty()) {
                append("<w:pPr>").append(paragraphProperties).append("</w:pPr>")
            }
            append("<w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:cs=\"Arial\"/>")
            append(properties)
            append("</w:rPr><w:t xml:space=\"preserve\">")
            append(escapeXml(text))
            append("</w:t></w:r></w:p>")
        }
    }

    private fun escapeXml(value: String): String {
        val builder = StringBuilder(value.length + 16)
        for (ch in value) {
            when (ch) {
                '&' -> builder.append("&amp;")
                '<' -> builder.append("&lt;")
                '>' -> builder.append("&gt;")
                '"' -> builder.append("&quot;")
                '\'' -> builder.append("&apos;")
                '\n' -> builder.append("</w:t><w:br/><w:t xml:space=\"preserve\">")
                '\r' -> Unit
                else -> if (ch.code >= 0x20) builder.append(ch)
            }
        }
        return builder.toString()
    }

    private val arabicRanges = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    private fun containsArabic(text: String): Boolean = arabicRanges.containsMatchIn(text)
}
