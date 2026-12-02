package com.msmedia.player.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.msmedia.player.data.Languages
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Small, dependency free translation catalog.
 *
 * Each language lives in `assets/i18n/<code>.json` as a flat key/value map.
 * English is always loaded as a fallback so a missing translation can never
 * show a blank label.  Strings are loaded synchronously once and cached, which
 * makes live language switching instantaneous.
 */
class Strings(
    val language: String,
    private val values: Map<String, String>,
    private val fallback: Map<String, String>
) {
    val isRtl: Boolean get() = Languages.isRtl(language)

    fun t(key: String, vararg args: Any?): String {
        var text = values[key] ?: fallback[key] ?: key
        args.forEachIndexed { index, arg ->
            text = text.replace("{$index}", arg?.toString() ?: "")
        }
        return text
    }

    fun has(key: String): Boolean = values.containsKey(key) || fallback.containsKey(key)

    companion object {
        val EMPTY = Strings("en", emptyMap(), emptyMap())
    }
}

object I18n {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cache = ConcurrentHashMap<String, Map<String, String>>()
    private var fallback: Map<String, String> = emptyMap()

    fun resolveLanguage(setting: String, systemLanguage: String = Locale.getDefault().language): String {
        if (Languages.isSupported(setting)) return setting
        return if (Languages.isSupported(systemLanguage)) systemLanguage else "en"
    }

    fun load(context: Context, setting: String): Strings {
        val language = resolveLanguage(setting)
        ensureFallback(context)
        val values = cache.getOrPut(language) { read(context, language) }
        return Strings(language, values, fallback)
    }

    private fun ensureFallback(context: Context) {
        if (fallback.isNotEmpty()) return
        synchronized(this) {
            if (fallback.isEmpty()) {
                fallback = read(context, "en")
            }
        }
    }

    private fun read(context: Context, language: String): Map<String, String> {
        return try {
            val text = context.assets.open("i18n/$language.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<Map<String, String>>(text)
        } catch (_: Throwable) {
            if (language == "en") emptyMap() else cache["en"] ?: emptyMap()
        }
    }
}

val LocalStrings = staticCompositionLocalOf { Strings.EMPTY }
