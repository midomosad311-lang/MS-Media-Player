package com.msmedia.player.data

import android.content.Context
import android.net.Uri
import com.msmedia.player.BuildConfig
import com.msmedia.player.util.TimeFormat
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One self-describing backup document.  The envelope keeps the schema and the
 * app version so a future release can migrate old files instead of silently
 * misreading them.
 */
@Serializable
data class BackupEnvelope(
    val schema: Int = BackupManager.SCHEMA_VERSION,
    val appVersion: String = "",
    val createdAt: Long = 0L,
    val settings: AppSettings = AppSettings()
)

/**
 * File IO for backups, automatic local backups and history CSV export.
 * Every method returns a boolean instead of throwing so the UI can show a
 * translated message even when a document provider disappears mid-write.
 */
object BackupManager {

    const val SCHEMA_VERSION = 1
    private const val BACKUP_DIR = "backups"
    private const val AUTO_BACKUP_PREFIX = "auto-backup-"

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun encodeToJson(settings: AppSettings, appVersion: String = BuildConfig.VERSION_NAME): String {
        val envelope = BackupEnvelope(
            schema = SCHEMA_VERSION,
            appVersion = appVersion,
            createdAt = System.currentTimeMillis(),
            settings = settings
        )
        return json.encodeToString(envelope)
    }

    /**
     * Parses and validates a backup JSON string. Rejects empty, malformed,
     * unknown-schema, or non-backup JSON so current user data is never wiped
     * by an invalid file.
     */
    fun decodeFromJson(text: String): BackupEnvelope? {
        if (text.isBlank()) return null
        return try {
            val element = json.parseToJsonElement(text)
            if (element !is JsonObject) return null
            val schema = element["schema"]?.jsonPrimitive?.intOrNull ?: return null
            if (schema !in 1..SCHEMA_VERSION) return null
            if (element["settings"] !is JsonObject) return null
            json.decodeFromString<BackupEnvelope>(text)
        } catch (_: Throwable) {
            null
        }
    }

    fun export(context: Context, uri: Uri, settings: AppSettings): Boolean {
        return try {
            val encoded = encodeToJson(settings)
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(encoded.toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun read(context: Context, uri: Uri): BackupEnvelope? {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return null
            decodeFromJson(text)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Writes a timestamped copy inside the app's private storage and prunes old
     * copies.  Returns the created file, or null when writing failed.
     */
    fun autoBackup(context: Context, settings: AppSettings, keepCount: Int): File? {
        return try {
            val directory = File(context.filesDir, BACKUP_DIR).apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(directory, "$AUTO_BACKUP_PREFIX$stamp.json")
            val envelope = BackupEnvelope(
                appVersion = BuildConfig.VERSION_NAME,
                createdAt = System.currentTimeMillis(),
                settings = settings
            )
            file.writeText(json.encodeToString(envelope), Charsets.UTF_8)
            directory.listFiles()
                .orEmpty()
                .filter { it.name.startsWith(AUTO_BACKUP_PREFIX) }
                .sortedByDescending { it.lastModified() }
                .drop(keepCount.coerceIn(1, 20))
                .forEach { runCatching { it.delete() } }
            file
        } catch (_: Throwable) {
            null
        }
    }

    fun latestAutoBackup(context: Context): File? {
        val directory = File(context.filesDir, BACKUP_DIR)
        return directory.listFiles()
            .orEmpty()
            .filter { it.name.startsWith(AUTO_BACKUP_PREFIX) }
            .maxByOrNull { it.lastModified() }
    }

    fun exportHistoryCsv(
        context: Context,
        uri: Uri,
        history: List<HistoryEntry>,
        headers: List<String>,
        videoLabel: String,
        audioLabel: String,
        dateLocale: Locale
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(headers.joinToString(",") { csvCell(it) })
                    writer.newLine()
                    history.forEach { entry ->
                        val row = listOf(
                            entry.title,
                            entry.uri,
                            if (entry.isVideo) videoLabel else audioLabel,
                            TimeFormat.formatTime(entry.durationMs),
                            TimeFormat.formatTime(entry.listenedMs),
                            "${(entry.progressFraction * 100f).toInt().coerceIn(0, 100)}%",
                            entry.playCount.toString(),
                            formatDate(entry.firstPlayedAt, dateLocale),
                            formatDate(entry.lastPlayedAt, dateLocale),
                            TimeFormat.formatTime(entry.lastPositionMs)
                        )
                        writer.write(row.joinToString(",") { csvCell(it) })
                        writer.newLine()
                    }
                }
            } ?: return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun exportHistoryOperationsCsv(
        context: Context,
        uri: Uri,
        operations: List<HistoryOperation>,
        headers: List<String>,
        typeLabels: Map<String, String>,
        amLabel: String,
        pmLabel: String
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(headers.joinToString(",") { csvCell(it) })
                    writer.newLine()
                    operations.sortedByDescending { it.openedAt }.forEach { op ->
                        val row = listOf(
                            op.displayTitle,
                            op.uri,
                            typeLabels[op.itemType] ?: op.itemType,
                            TimeFormat.formatOperationDate(op.openedAt),
                            TimeFormat.formatOperationTime12h(op.openedAt, amLabel, pmLabel)
                        )
                        writer.write(row.joinToString(",") { csvCell(it) })
                        writer.newLine()
                    }
                }
            } ?: return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatDate(timestampMs: Long, locale: Locale): String {
        if (timestampMs <= 0L) return ""
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", locale).format(Date(timestampMs))
        } catch (_: Throwable) {
            ""
        }
    }

    /** RFC 4180 quoting; protects commas, quotes, and multi-line titles. */
    fun csvCell(value: String): String {
        val clean = value.replace("\r\n", "\n").replace('\r', '\n')
        return if (clean.any { it == ',' || it == '"' || it == '\n' }) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else {
            clean
        }
    }
}
