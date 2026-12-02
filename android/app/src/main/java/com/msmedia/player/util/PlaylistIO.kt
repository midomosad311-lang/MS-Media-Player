package com.msmedia.player.util

import com.msmedia.player.data.MediaRef

/** M3U/M3U8 import and export without external dependencies. */
object PlaylistIO {

    fun toM3u(items: List<MediaRef>): String {
        val builder = StringBuilder()
        builder.append("#EXTM3U\n")
        for (item in items) {
            if (item.uri.isBlank()) continue
            val title = item.displayTitle.replace('\n', ' ').replace('\r', ' ').trim()
            val seconds = if (item.durationMs > 0) item.durationMs / 1000 else -1
            builder.append("#EXTINF:").append(seconds).append(',').append(title).append('\n')
            builder.append(item.uri).append('\n')
        }
        return builder.toString()
    }

    fun parseM3u(text: String): List<MediaRef> {
        val items = mutableListOf<MediaRef>()
        var pendingTitle: String = ""
        var pendingDurationMs: Long = 0L
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTM3U")) continue
            if (line.startsWith("#EXTINF:")) {
                val payload = line.removePrefix("#EXTINF:")
                val comma = payload.indexOf(',')
                val durationPart = if (comma >= 0) payload.substring(0, comma) else payload
                pendingTitle = if (comma >= 0) payload.substring(comma + 1).trim() else ""
                pendingDurationMs = durationPart.trim().toDoubleOrNull()?.let {
                    if (it > 0) (it * 1000).toLong() else 0L
                } ?: 0L
                continue
            }
            if (line.startsWith("#")) continue
            val uri = normalizeUri(line)
            if (uri.isBlank()) continue
            val fileName = MediaFiles.fileNameFromUrl(uri)
            val title = pendingTitle.ifBlank { fileName ?: uri }
            items += MediaRef(
                uri = uri,
                title = title,
                mimeType = MediaFiles.guessMime(fileName ?: title),
                durationMs = pendingDurationMs,
                isNetwork = uri.startsWith("http", true) ||
                    uri.startsWith("rtsp", true) ||
                    uri.startsWith("rtmp", true),
                addedAt = System.currentTimeMillis()
            )
            pendingTitle = ""
            pendingDurationMs = 0L
        }
        return items
    }

    private fun normalizeUri(line: String): String {
        return when {
            line.startsWith("http://", true) ||
                line.startsWith("https://", true) ||
                line.startsWith("rtsp://", true) ||
                line.startsWith("rtmp://", true) ||
                line.startsWith("content://", true) ||
                line.startsWith("file://", true) -> line
            line.startsWith("/") -> "file://$line"
            Regex("^[A-Za-z]:[\\\\/].*").matches(line) -> "file:///$line".replace('\\', '/')
            else -> line
        }
    }
}
