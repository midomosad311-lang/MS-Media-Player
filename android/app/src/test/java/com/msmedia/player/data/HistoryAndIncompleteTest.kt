package com.msmedia.player.data

import com.msmedia.player.util.TimeFormat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

class HistoryAndIncompleteTest {

    @Test
    fun historyOperations_recordsRepeatedOpensIndependentlyNewestFirst() {
        val uri = "content://media/external/audio/42"
        var ops = emptyList<HistoryOperation>()
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(
                id = "op_1",
                uri = uri,
                title = "Lecture 01.mp3",
                itemType = HistoryItemTypes.AUDIO,
                openedAt = 1_000L
            )
        )
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(
                id = "op_2",
                uri = uri,
                title = "Lecture 01.mp3",
                itemType = HistoryItemTypes.AUDIO,
                openedAt = 2_000L
            )
        )
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(
                id = "op_3",
                uri = uri,
                title = "Lecture 01.mp3",
                itemType = HistoryItemTypes.AUDIO,
                openedAt = 3_000L
            )
        )

        // Three distinct operations must exist — never merged or overwritten
        assertEquals(3, ops.size)
        assertEquals(listOf("op_3", "op_2", "op_1"), ops.map { it.id })
        assertEquals(listOf(3_000L, 2_000L, 1_000L), ops.map { it.openedAt })

        // "Other operations for this item" excludes the current operation
        val others = HistoryOperationsLogic.otherOperationsFor(ops, ops.first())
        assertEquals(listOf("op_2", "op_1"), others.map { it.id })
    }

    @Test
    fun historyOperations_supportsFilesFoldersUrlsAndYouTube() {
        var ops = emptyList<HistoryOperation>()
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(id = "f1", uri = "content://tree/music", title = "Music", itemType = HistoryItemTypes.FOLDER, openedAt = 100L)
        )
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(id = "f2", uri = "content://tree/music", title = "Music", itemType = HistoryItemTypes.FOLDER, openedAt = 200L)
        )
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(id = "u1", uri = "https://example.com/live.m3u8", title = "Live", itemType = HistoryItemTypes.URL, isNetwork = true, openedAt = 300L)
        )
        ops = HistoryOperationsLogic.recordOperation(
            ops,
            HistoryOperation(id = "y1", uri = "yt:https://youtu.be/abc", title = "YT Clip", itemType = HistoryItemTypes.YOUTUBE, isYouTube = true, isVideo = true, openedAt = 400L)
        )

        assertEquals(4, ops.size)
        assertEquals(listOf(HistoryItemTypes.YOUTUBE, HistoryItemTypes.URL, HistoryItemTypes.FOLDER, HistoryItemTypes.FOLDER), ops.map { it.itemType })
        assertEquals(1, HistoryOperationsLogic.otherOperationsFor(ops, ops.first { it.id == "f2" }).size)
        assertTrue(HistoryOperationsLogic.otherOperationsFor(ops, ops.first { it.id == "y1" }).isEmpty())
    }

    @Test
    fun incompleteContent_tracksStateStrictlyWithoutDurationThreshold() {
        val audioUri = "content://media/audio/1"
        val streamUri = "https://stream.example.com/radio"
        val ytUri = "yt:https://youtu.be/xyz"

        var list = emptyList<IncompleteMediaItem>()
        // Even 0-duration streams and 99.5% played files remain incomplete until actual completion
        list = IncompleteMediaLogic.markStarted(
            list,
            IncompleteMediaItem(
                uri = audioUri,
                title = "Podcast.mp3",
                itemType = HistoryItemTypes.AUDIO,
                durationMs = 100_000L,
                lastPositionMs = 99_500L,
                startedAt = 10L,
                updatedAt = 20L
            )
        )
        list = IncompleteMediaLogic.markStarted(
            list,
            IncompleteMediaItem(
                uri = streamUri,
                title = "Radio Stream",
                itemType = HistoryItemTypes.URL,
                isNetwork = true,
                durationMs = 0L,
                lastPositionMs = 5_000L,
                startedAt = 30L,
                updatedAt = 40L
            )
        )
        list = IncompleteMediaLogic.markStarted(
            list,
            IncompleteMediaItem(
                uri = ytUri,
                title = "Tutorial",
                itemType = HistoryItemTypes.YOUTUBE,
                isVideo = true,
                isNetwork = true,
                isYouTube = true,
                sourceUrl = "https://youtu.be/xyz",
                durationMs = 300_000L,
                lastPositionMs = 45_000L,
                startedAt = 50L,
                updatedAt = 60L
            )
        )

        assertEquals(3, list.size)
        assertEquals(listOf(ytUri, streamUri, audioUri), list.map { it.uri })

        // Actual completion removes ONLY the completed item
        val afterComplete = IncompleteMediaLogic.markCompleted(list, audioUri)
        assertEquals(2, afterComplete.size)
        assertFalse(afterComplete.any { it.uri == audioUri })
        assertTrue(afterComplete.any { it.uri == streamUri })
        assertTrue(afterComplete.any { it.uri == ytUri })
    }

    @Test
    fun timeFormat_12HourArabicAndEnglishFormattingIsAccurate() {
        val utc = TimeZone.getTimeZone("UTC")
        fun ts(year: Int, monthZeroBased: Int, day: Int, hour24: Int, minute: Int): Long {
            return Calendar.getInstance(utc).apply {
                set(year, monthZeroBased, day, hour24, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val midnight = ts(2026, Calendar.DECEMBER, 4, 0, 5)
        val morning = ts(2026, Calendar.DECEMBER, 4, 9, 30)
        val noon = ts(2026, Calendar.DECEMBER, 4, 12, 0)
        val afternoon = ts(2026, Calendar.DECEMBER, 4, 15, 45)
        val lateNight = ts(2026, Calendar.DECEMBER, 4, 23, 59)

        assertEquals("04/12/2026", TimeFormat.formatOperationDate(midnight, utc))
        assertEquals("12:05 صباحاً", TimeFormat.formatOperationTime12h(midnight, "صباحاً", "مساءً", utc))
        assertEquals("9:30 صباحاً", TimeFormat.formatOperationTime12h(morning, "صباحاً", "مساءً", utc))
        assertEquals("12:00 مساءً", TimeFormat.formatOperationTime12h(noon, "صباحاً", "مساءً", utc))
        assertEquals("3:45 مساءً", TimeFormat.formatOperationTime12h(afternoon, "صباحاً", "مساءً", utc))
        assertEquals("11:59 مساءً", TimeFormat.formatOperationTime12h(lateNight, "صباحاً", "مساءً", utc))
        assertEquals("3:45 PM", TimeFormat.formatOperationTime12h(afternoon, "AM", "PM", utc))
    }

    @Test
    fun backupJson_persistsHistoryOperationsAndIncompleteIndependently() {
        val settings = AppSettings(
            language = "ar",
            historyOperations = listOf(
                HistoryOperation(id = "o1", uri = "file:///a.mp3", title = "A", itemType = HistoryItemTypes.AUDIO, openedAt = 100L),
                HistoryOperation(id = "o2", uri = "file:///a.mp3", title = "A", itemType = HistoryItemTypes.AUDIO, openedAt = 200L)
            ),
            incompleteItems = listOf(
                IncompleteMediaItem(uri = "file:///b.mp4", title = "B", itemType = HistoryItemTypes.VIDEO, isVideo = true, durationMs = 60_000L, lastPositionMs = 15_000L, startedAt = 150L, updatedAt = 250L)
            )
        )
        val raw = BackupManager.encodeToJson(settings, appVersion = "4.2")
        val decoded = BackupManager.decodeFromJson(raw)
        assertNotNull(decoded)
        assertEquals(2, decoded!!.settings.historyOperations.size)
        assertEquals(1, decoded.settings.incompleteItems.size)
        assertEquals(settings.historyOperations, decoded.settings.historyOperations)
        assertEquals(settings.incompleteItems, decoded.settings.incompleteItems)
    }

    @Test
    fun allSevenLanguages_haveCompleteNewKeysAndCorrectDirectionality() {
        val dir = listOf(
            File("src/main/assets/i18n"),
            File("app/src/main/assets/i18n")
        ).first { it.isDirectory }

        val langs = Languages.codes
        assertEquals(7, langs.size)
        assertTrue(Languages.isRtl("ar"))
        langs.filterNot { it == "ar" }.forEach { code ->
            assertFalse("Expected LTR for $code", Languages.isRtl(code))
        }

        val catalogs = langs.associateWith { code ->
            val raw = File(dir, "$code.json").readText(Charsets.UTF_8)
            Json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content }
        }
        val enKeys = catalogs.getValue("en").keys
        assertTrue(enKeys.size >= 627)

        val requiredKeys = listOf(
            "browse_media", "incomplete_content", "nav_library",
            "other_operations_for_item", "more_options", "time_am", "time_pm",
            "history_date_label", "history_time_label", "language_switcher_title",
            "resume_playback", "history_type_audio", "history_type_video",
            "history_type_folder", "history_type_url", "history_type_youtube"
        )
        langs.forEach { code ->
            val map = catalogs.getValue(code)
            assertEquals("Key parity mismatch for $code", enKeys, map.keys)
            requiredKeys.forEach { key ->
                assertTrue("Blank/missing $code.$key", map[key]?.isNotBlank() == true)
            }
        }

        val ar = catalogs.getValue("ar")
        assertEquals("تصفح الوسائط", ar["browse_media"])
        assertEquals("المحتوى غير المكتمل", ar["incomplete_content"])
        assertEquals("المكتبة", ar["nav_library"])
        assertEquals("عمليات أخرى لهذا الملف", ar["other_operations_for_item"])
        assertEquals("صباحاً", ar["time_am"])
        assertEquals("مساءً", ar["time_pm"])
        assertEquals("المزيد من الخيارات", ar["more_options"])
    }
}
