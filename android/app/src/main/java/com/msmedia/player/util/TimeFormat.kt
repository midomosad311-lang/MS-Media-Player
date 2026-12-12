package com.msmedia.player.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Time and number formatting shared by the UI, the accessibility announcer and
 * the subtitle exporter.  Everything is pure Kotlin so it can be unit tested
 * on the JVM without an emulator.
 */
object TimeFormat {

    /** 1:02:03 or 2:03 (negative values are clamped to zero). */
    fun formatTime(milliseconds: Long, forceHours: Boolean = false): String {
        val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0 || forceHours) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    /** 01:02:03,456 (SRT timestamp). */
    fun srtTimestamp(milliseconds: Long): String {
        val ms = milliseconds.coerceAtLeast(0L)
        val hours = ms / 3_600_000
        val minutes = (ms % 3_600_000) / 60_000
        val seconds = (ms % 60_000) / 1000
        val millis = ms % 1000
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    /** 00:01:02.345 (WebVTT timestamp). */
    fun vttTimestamp(milliseconds: Long): String = srtTimestamp(milliseconds).replace(',', '.')

    /** 1.0× */
    fun formatSpeed(speed: Float): String {
        val rounded = (speed * 100).roundToInt() / 100f
        return if (abs(rounded - rounded.toInt()) < 0.001f) {
            "${rounded.toInt()}.0×"
        } else {
            String.format(Locale.US, "%.2f×", rounded).replace(",", ".")
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return if (index == 0) {
            "${value.toLong()} ${units[index]}"
        } else {
            String.format(Locale.US, "%.1f %s", value, units[index])
        }
    }

    fun formatDate(timestampMs: Long, locale: Locale = Locale.getDefault()): String {
        if (timestampMs <= 0) return ""
        val pattern = "dd/MM/yyyy HH:mm"
        return try {
            SimpleDateFormat(pattern, locale).format(Date(timestampMs))
        } catch (_: Throwable) {
            ""
        }
    }

    fun formatDateTime(timestampMs: Long): String = formatDate(timestampMs)

    /** Clear calendar date for operation history (dd/MM/yyyy). */
    fun formatOperationDate(
        timestampMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (timestampMs <= 0L) return ""
        return try {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestampMs }
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val month = cal.get(Calendar.MONTH) + 1
            val year = cal.get(Calendar.YEAR)
            String.format(Locale.US, "%02d/%02d/%04d", day, month, year)
        } catch (_: Throwable) {
            ""
        }
    }

    /**
     * Strict 12-hour time with hour, minute, and localized AM/PM period
     * (e.g., "12:05 صباحاً", "03:45 مساءً", "3:45 PM").
     */
    fun formatOperationTime12h(
        timestampMs: Long,
        amLabel: String,
        pmLabel: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (timestampMs <= 0L) return ""
        return try {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestampMs }
            val hour24 = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            val isPm = hour24 >= 12
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val period = if (isPm) pmLabel else amLabel
            String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
        } catch (_: Throwable) {
            ""
        }
    }

    /** Combined date + 12-hour time string for history display & TalkBack. */
    fun formatOperationDateTime12h(
        timestampMs: Long,
        amLabel: String,
        pmLabel: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (timestampMs <= 0L) return ""
        val date = formatOperationDate(timestampMs, timeZone)
        val time = formatOperationTime12h(timestampMs, amLabel, pmLabel, timeZone)
        return if (date.isNotEmpty() && time.isNotEmpty()) "$date · $time" else date + time
    }

    /**
     * Natural spoken duration with correct Arabic singular/dual/plural forms
     * and reasonable plural handling for the other six languages.
     */
    fun spokenDuration(milliseconds: Long, language: String): String {
        val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val parts = mutableListOf<String>()
        if (hours > 0) parts += unit(hours.toInt(), language, HOURS)
        if (minutes > 0) parts += unit(minutes.toInt(), language, MINUTES)
        if (seconds > 0 || parts.isEmpty()) parts += unit(seconds.toInt(), language, SECONDS)
        val joiner = when (language) {
            "ar" -> " و"
            "fr" -> " et "
            "it" -> " e "
            "es" -> " y "
            "pt" -> " e "
            "tr" -> " "
            else -> ", "
        }
        return parts.joinToString(joiner)
    }

    /** Spoken remaining time, e.g. "5 دقائق و3 ثوانٍ متبقية". */
    fun spokenRemaining(milliseconds: Long, language: String): String {
        val duration = spokenDuration(milliseconds, language)
        return when (language) {
            "ar" -> "$duration متبقية"
            "fr" -> "$duration restantes"
            "it" -> "$duration rimanenti"
            "es" -> "$duration restantes"
            "pt" -> "$duration restantes"
            "tr" -> "$duration kaldı"
            else -> "$duration remaining"
        }
    }

    private data class UnitWords(
        val singular: String,
        val dual: String?,
        val few: String,
        val many: String,
        val invariant: Boolean = false
    )

    private val HOURS = UnitWords(
        singular = "1 hour", dual = null, few = "hours", many = "hours"
    )
    private val MINUTES = UnitWords(
        singular = "1 minute", dual = null, few = "minutes", many = "minutes"
    )
    private val SECONDS = UnitWords(
        singular = "1 second", dual = null, few = "seconds", many = "seconds"
    )

    private val AR_HOURS = UnitWords("ساعة واحدة", "ساعتان", "ساعات", "ساعة")
    private val AR_MINUTES = UnitWords("دقيقة واحدة", "دقيقتان", "دقائق", "دقيقة")
    private val AR_SECONDS = UnitWords("ثانية واحدة", "ثانيتان", "ثوانٍ", "ثانية")

    private val FR_HOURS = UnitWords("1 heure", null, "heures", "heures")
    private val FR_MINUTES = UnitWords("1 minute", null, "minutes", "minutes")
    private val FR_SECONDS = UnitWords("1 seconde", null, "secondes", "secondes")

    private val IT_HOURS = UnitWords("1 ora", null, "ore", "ore")
    private val IT_MINUTES = UnitWords("1 minuto", null, "minuti", "minuti")
    private val IT_SECONDS = UnitWords("1 secondo", null, "secondi", "secondi")

    private val ES_HOURS = UnitWords("1 hora", null, "horas", "horas")
    private val ES_MINUTES = UnitWords("1 minuto", null, "minutos", "minutos")
    private val ES_SECONDS = UnitWords("1 segundo", null, "segundos", "segundos")

    private val PT_HOURS = UnitWords("1 hora", null, "horas", "horas")
    private val PT_MINUTES = UnitWords("1 minuto", null, "minutos", "minutos")
    private val PT_SECONDS = UnitWords("1 segundo", null, "segundos", "segundos")

    private val TR_HOURS = UnitWords("1 saat", null, "saat", "saat", invariant = true)
    private val TR_MINUTES = UnitWords("1 dakika", null, "dakika", "dakika", invariant = true)
    private val TR_SECONDS = UnitWords("1 saniye", null, "saniye", "saniye", invariant = true)

    private fun unit(count: Int, language: String, english: UnitWords): String = when (language) {
        "ar" -> {
            val words = when (english) {
                HOURS -> AR_HOURS
                MINUTES -> AR_MINUTES
                else -> AR_SECONDS
            }
            when {
                count == 1 -> words.singular
                count == 2 -> words.dual ?: words.singular
                count in 3..10 -> "$count ${words.few}"
                else -> "$count ${words.many}"
            }
        }
        "fr" -> {
            val words = when (english) {
                HOURS -> FR_HOURS
                MINUTES -> FR_MINUTES
                else -> FR_SECONDS
            }
            if (count == 1) words.singular else "$count ${words.few}"
        }
        "it" -> {
            val words = when (english) {
                HOURS -> IT_HOURS
                MINUTES -> IT_MINUTES
                else -> IT_SECONDS
            }
            if (count == 1) words.singular else "$count ${words.few}"
        }
        "es" -> {
            val words = when (english) {
                HOURS -> ES_HOURS
                MINUTES -> ES_MINUTES
                else -> ES_SECONDS
            }
            if (count == 1) words.singular else "$count ${words.few}"
        }
        "pt" -> {
            val words = when (english) {
                HOURS -> PT_HOURS
                MINUTES -> PT_MINUTES
                else -> PT_SECONDS
            }
            if (count == 1) words.singular else "$count ${words.few}"
        }
        "tr" -> {
            val words = when (english) {
                HOURS -> TR_HOURS
                MINUTES -> TR_MINUTES
                else -> TR_SECONDS
            }
            if (count == 1) words.singular else "$count ${words.few}"
        }
        else -> {
            if (count == 1) english.singular else "$count ${english.few}"
        }
    }
}
