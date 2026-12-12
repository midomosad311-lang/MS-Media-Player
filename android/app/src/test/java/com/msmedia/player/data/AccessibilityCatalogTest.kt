package com.msmedia.player.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the TalkBack-facing string catalogue: every accessibility key added in
 * the 4.1 audit must exist, be non-blank and keep its placeholders in all seven
 * languages, and Arabic must never fall back to English units or Latin A/B labels.
 */
class AccessibilityCatalogTest {

    private val languages = listOf("ar", "en", "es", "fr", "it", "pt", "tr")

    private val a11yKeys = listOf(
        "exit_fullscreen", "show_controls", "seek_slider_title", "seek_slider_state",
        "ms_short", "decrease_audio_delay", "increase_audio_delay",
        "decrease_subtitle_offset", "increase_subtitle_offset",
        "ab_point_a", "ab_point_b", "ab_not_set", "ab_loop_active",
        "screen_reader_always_on_desc", "value_configured", "state_playing", "state_paused",
        "color_white", "color_red", "color_orange", "color_yellow", "color_green",
        "color_cyan", "color_blue", "color_purple", "color_black", "color_dark_red",
        "color_dark_orange", "color_dark_green", "color_semi_black", "color_dark_semi_black",
        "color_light_semi_black", "color_semi_white", "color_bright_semi_white",
        "color_semi_navy", "color_transparent"
    )

    private val placeholders = mapOf(
        "seek_slider_state" to listOf("{0}", "{1}", "{2}"),
        "ab_loop_active" to listOf("{0}", "{1}"),
        "decrease_audio_delay" to listOf("{0}"),
        "increase_audio_delay" to listOf("{0}"),
        "decrease_subtitle_offset" to listOf("{0}"),
        "increase_subtitle_offset" to listOf("{0}"),
        "position_announcement" to listOf("{0}", "{1}")
    )

    private fun catalogDir(): File = listOf(
        File("src/main/assets/i18n"),
        File("app/src/main/assets/i18n")
    ).first { it.isDirectory }

    private fun load(code: String): Map<String, String> {
        val raw = File(catalogDir(), "$code.json").readText(Charsets.UTF_8)
        return Json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content }
    }

    @Test
    fun accessibilityKeys_presentNonBlankAndPlaceholderSafe_inAllSevenLanguages() {
        languages.forEach { code ->
            val map = load(code)
            a11yKeys.forEach { key ->
                val value = map[key]
                assertTrue("Missing $key in $code.json", value != null)
                assertTrue("Blank $key in $code.json", value!!.isNotBlank())
            }
            placeholders.forEach { (key, tokens) ->
                tokens.forEach { token ->
                    assertTrue("$key in $code.json lacks $token", map.getValue(key).contains(token))
                }
            }
        }
    }

    @Test
    fun colorNames_areDistinctPerLanguage() {
        languages.forEach { code ->
            val map = load(code)
            val names = a11yKeys.filter { it.startsWith("color_") }.map { map.getValue(it) }
            assertEquals("Duplicate colour names in $code.json", names.size, names.toSet().size)
            names.forEach { assertFalse("Hex code leaked in $code.json", it.contains("#")) }
        }
    }

    @Test
    fun arabicAccessibilityStrings_doNotUseEnglishUnitsOrLatinPointLabels() {
        val ar = load("ar")
        assertFalse(ar.getValue("ms_short").contains("ms"))
        assertFalse(ar.getValue("ab_point_a").contains("A"))
        assertFalse(ar.getValue("ab_point_b").contains("B"))
        assertFalse(ar.getValue("exit_fullscreen").any { it in 'A'..'z' })
        assertFalse(ar.getValue("seek_slider_title").any { it in 'A'..'z' })
    }
}
