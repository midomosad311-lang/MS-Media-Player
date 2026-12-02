package com.msmedia.player.util

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.msmedia.player.subtitles.SubtitleText
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLDecoder

/** SAF/MediaStore helpers shared by the UI and the view model. */
object MediaFiles {

    private val mediaExtensions = setOf(
        "mp3", "m4a", "m4b", "aac", "flac", "wav", "ogg", "opus", "wma", "amr",
        "ac3", "dts", "mid", "midi", "ape", "alac", "aiff", "aif", "au", "ra",
        "ram", "mka", "mp2", "mpa", "wv", "tta",
        "mp4", "m4v", "mkv", "webm", "avi", "mov", "3gp", "3g2", "ts", "m2ts",
        "mts", "wmv", "asf", "flv", "mpg", "mpeg", "m1v", "m2v", "rm", "rmvb",
        "vob", "divx", "xvid", "ogv", "f4v", "mxf"
    )

    private val subtitleExtensions = setOf("srt", "vtt", "webvtt", "ass", "ssa", "ttml", "dfxp")
    private val playlistExtensions = setOf("m3u", "m3u8")

    fun displayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            var cursor: Cursor? = null
            try {
                cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val value = cursor.getString(index)
                        if (!value.isNullOrBlank()) return value
                    }
                }
            } catch (_: Throwable) {
            } finally {
                cursor?.close()
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.let { decode(it) }?.ifBlank { null }
            ?: fileNameFromUrl(uri.toString())
            ?: uri.toString()
    }

    fun size(context: Context, uri: Uri): Long {
        if (uri.scheme == "content") {
            var cursor: Cursor? = null
            try {
                cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index)
                }
            } catch (_: Throwable) {
            } finally {
                cursor?.close()
            }
        }
        return -1L
    }

    fun mimeType(context: Context, uri: Uri): String {
        val resolved = try {
            context.contentResolver.getType(uri)
        } catch (_: Throwable) {
            null
        }
        if (!resolved.isNullOrBlank()) return resolved
        val name = displayName(context, uri)
        return guessMime(name)
    }

    fun guessMime(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "opus" -> "audio/opus"
            "wma" -> "audio/x-ms-wma"
            "amr" -> "audio/amr"
            "mid", "midi" -> "audio/midi"
            "aiff", "aif" -> "audio/x-aiff"
            "au" -> "audio/basic"
            "ra", "ram" -> "audio/x-pn-realaudio"
            "mka" -> "audio/x-matroska"
            "mp2", "mpa" -> "audio/mpeg"
            "wv" -> "audio/x-wavpack"
            "tta" -> "audio/x-tta"
            "alac" -> "audio/alac"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "wmv" -> "video/x-ms-wmv"
            "asf" -> "video/x-ms-asf"
            "flv" -> "video/x-flv"
            "mpg", "mpeg", "m1v", "m2v" -> "video/mpeg"
            "rm", "rmvb" -> "application/vnd.rn-realmedia"
            "vob" -> "video/dvd"
            "divx" -> "video/divx"
            "xvid" -> "video/x-xvid"
            "ac3" -> "audio/ac3"
            "dts" -> "audio/vnd.dts"
            "ape" -> "audio/x-ape"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "3g2" -> "video/3gpp2"
            "ogv" -> "video/ogg"
            "f4v" -> "video/x-f4v"
            "mxf" -> "application/mxf"
            "ts", "m2ts", "mts" -> "video/mp2t"
            "m3u8" -> "application/x-mpegURL"
            "mpd" -> "application/dash+xml"
            "srt" -> "application/x-subrip"
            "vtt", "webvtt" -> "text/vtt"
            "ass", "ssa" -> "text/x-ssa"
            "ttml", "dfxp" -> "application/ttml+xml"
            "m3u" -> "audio/x-mpegurl"
            else -> "application/octet-stream"
        }
    }

    fun isMediaFile(name: String): Boolean {
        return name.substringAfterLast('.', "").lowercase() in mediaExtensions
    }

    fun isSubtitleFile(name: String): Boolean {
        return name.substringAfterLast('.', "").lowercase() in subtitleExtensions
    }

    fun isPlaylistFile(name: String): Boolean {
        return name.substringAfterLast('.', "").lowercase() in playlistExtensions
    }

    fun isNetwork(uri: Uri): Boolean {
        return uri.scheme?.lowercase() in setOf("http", "https", "rtsp", "rtmp", "rtmps")
    }

    fun durationMs(context: Context, uri: Uri): Long {
        if (isNetwork(uri)) return 0L
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun takePersistableReadPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {
        }
    }

    fun takePersistableTreePermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Throwable) {
        }
    }

    fun readBytes(context: Context, uri: Uri, maxBytes: Int = 32 * 1024 * 1024): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) break
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun readText(context: Context, uri: Uri): String? {
        val bytes = readBytes(context, uri) ?: return null
        return SubtitleText.decode(bytes, "UTF-8")
    }

    fun folderMediaFiles(context: Context, treeUri: Uri, maxFiles: Int = 2000): List<Uri> {
        val root = try {
            DocumentFile.fromTreeUri(context, treeUri)
        } catch (_: Throwable) {
            null
        } ?: return emptyList()
        val result = mutableListOf<Uri>()
        fun walk(directory: DocumentFile, depth: Int) {
            if (depth > 12 || result.size >= maxFiles) return
            val children = try {
                directory.listFiles()
            } catch (_: Throwable) {
                emptyArray()
            }
            for (child in children) {
                if (result.size >= maxFiles) return
                if (child.isDirectory) {
                    walk(child, depth + 1)
                } else if (child.isFile) {
                    val name = child.name.orEmpty()
                    val type = child.type.orEmpty()
                    if (isMediaFile(name) || type.startsWith("audio/") || type.startsWith("video/")) {
                        result += child.uri
                    }
                }
            }
        }
        walk(root, 0)
        return result.sortedBy { displayName(context, it).lowercase() }
    }

    fun fileNameFromUrl(url: String): String? {
        return try {
            val withoutQuery = url.substringBefore('?').substringBefore('#')
            val name = withoutQuery.substringAfterLast('/')
            if (name.isBlank()) null else decode(name)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decode(value: String): String {
        return try {
            URLDecoder.decode(value, "UTF-8")
        } catch (_: Throwable) {
            value
        }
    }

    fun uniqueName(base: String, existing: Set<String>): String {
        if (base !in existing) return base
        val dot = base.lastIndexOf('.')
        val stem = if (dot > 0) base.substring(0, dot) else base
        val suffix = if (dot > 0) base.substring(dot) else ""
        var index = 2
        while (true) {
            val candidate = "$stem ($index)$suffix"
            if (candidate !in existing) return candidate
            index++
        }
    }

    /**
     * Best-effort lookup of a subtitle stored next to a media file.  Works for
     * file:// URIs, for SAF documents from the external storage provider and,
     * on Android 10+, for MediaStore entries.  Providers may refuse access to
     * siblings without a tree grant, in which case null is returned.
     */
    fun findSiblingSubtitle(context: Context, uri: Uri): Uri? {
        val name = displayName(context, uri)
        val stem = name.substringBeforeLast('.', name).ifBlank { return null }
        val extensions = listOf("srt", "vtt", "ass", "ssa")

        if (uri.scheme == "file") {
            val file = uri.path?.let { File(it) }
            val parent = file?.parentFile
            if (parent != null) {
                for (ext in extensions) {
                    val candidate = File(parent, "$stem.$ext")
                    if (candidate.isFile && candidate.canRead()) return Uri.fromFile(candidate)
                }
            }
        }

        if (uri.scheme == "content") {
            val authority = uri.authority.orEmpty()
            if (authority == "com.android.externalstorage.documents") {
                try {
                    val documentId = DocumentsContract.getDocumentId(uri)
                    val parent = documentId.substringBeforeLast('/', "")
                    if (parent.isNotEmpty()) {
                        for (ext in extensions) {
                            val sibling = DocumentsContract.buildDocumentUri(
                                authority,
                                "$parent/$stem.$ext"
                            )
                            if (canOpen(context, sibling)) return sibling
                        }
                    }
                } catch (_: Throwable) {
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val mediaStoreUri = if (
                        authority == "com.android.providers.downloads.documents"
                    ) {
                        val documentId = DocumentsContract.getDocumentId(uri)
                        val mediaStoreId = documentId
                            .takeIf { it.startsWith("msf:") }
                            ?.substringAfter("msf:")
                            ?.toLongOrNull()
                        mediaStoreId?.let {
                            ContentUris.withAppendedId(
                                MediaStore.Files.getContentUri("external"),
                                it
                            )
                        } ?: uri
                    } else {
                        uri
                    }
                    var relativePath: String? = null
                    context.contentResolver.query(
                        mediaStoreUri,
                        arrayOf(MediaStore.MediaColumns.RELATIVE_PATH),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) relativePath = cursor.getString(0)
                    }
                    val parent = relativePath
                    if (!parent.isNullOrBlank()) {
                        val collection = MediaStore.Files.getContentUri("external")
                        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND " +
                            "${MediaStore.MediaColumns.DISPLAY_NAME}=?"
                        for (ext in extensions) {
                            context.contentResolver.query(
                                collection,
                                arrayOf(MediaStore.MediaColumns._ID),
                                selection,
                                arrayOf(parent, "$stem.$ext"),
                                null
                            )?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val id = cursor.getLong(0)
                                    return ContentUris.withAppendedId(collection, id)
                                }
                            }
                        }
                    }
                } catch (_: Throwable) {
                }
            }
        }
        return null
    }

    private fun canOpen(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { true } ?: false
        } catch (_: Throwable) {
            false
        }
    }
}
