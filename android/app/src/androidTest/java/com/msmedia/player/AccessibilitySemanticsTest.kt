package com.msmedia.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.msmedia.player.data.DeviceMediaItem
import com.msmedia.player.i18n.I18n
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.i18n.Strings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.ui.components.AudioDelayDialog
import com.msmedia.player.ui.components.BackgroundPalette
import com.msmedia.player.ui.components.ColorPalette
import com.msmedia.player.ui.components.PaletteDialog
import com.msmedia.player.ui.components.PlaybackIconButton
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.SelectableChip
import com.msmedia.player.ui.screens.AbLoopDialog
import com.msmedia.player.ui.screens.LibraryMediaCard
import com.msmedia.player.ui.screens.YouTubeResultCard
import com.msmedia.player.youtube.YouTubeSearchItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Jetpack Compose semantics regression tests for the M S Media Player 4.1
 * TalkBack audit. These verify the accessibility tree exposed to TalkBack
 * (labels, roles, states, actions); they do not verify spoken audio output.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilitySemanticsTest {

    @get:Rule
    val rule = createComposeRule()

    private fun strings(lang: String): Strings =
        I18n.load(InstrumentationRegistry.getInstrumentation().targetContext, lang)

    private fun setContent(lang: String, content: @Composable () -> Unit) {
        val s = strings(lang)
        rule.setContent {
            CompositionLocalProvider(LocalStrings provides s) { content() }
        }
    }

    private val noDuplicatedClickLabel = SemanticsMatcher("onClick label is not a copy of contentDescription") { node ->
        val label = node.config.getOrNull(SemanticsActions.OnClick)?.label
        val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
        label == null || label != desc
    }

    @Test
    fun libraryMediaCard_exposesPlayFavoriteAndQueueAsIndependentNodes() {
        val item = DeviceMediaItem(
            id = 1L, uri = "content://test/1", title = "Test Song",
            artist = "Artist", durationMs = 125_000L, isVideo = false
        )
        setContent("en") {
            LibraryMediaCard(item = item, favorite = true, onPlay = {}, onAddToQueue = {}, onToggleFavorite = {})
        }
        rule.onNodeWithContentDescription("Test Song. Audio file", substring = true, useUnmergedTree = false)
            .assertHasClickAction()
            .assert(noDuplicatedClickLabel)
        rule.onNodeWithContentDescription("Remove from favorites: Test Song")
            .assertHasClickAction()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
        rule.onNodeWithContentDescription("Add to queue: Test Song").assertHasClickAction()
        // Spoken duration (not raw 2:05) is part of the play label.
        rule.onNodeWithContentDescription("2 minutes, 5 seconds", substring = true).assertHasClickAction()
    }

    @Test
    fun youTubeResultCard_exposesPlayAndOpenExternalButtons() {
        val item = YouTubeSearchItem(
            videoId = "", title = "Demo Video", channelName = "Channel",
            durationMs = 61_000L, viewCount = 0L, publishedText = "",
            thumbnailUrl = "", watchUrl = "https://www.youtube.com/watch?v=x"
        )
        setContent("en") { YouTubeResultCard(item = item, onPlay = {}, onOpenExternal = {}) }
        rule.onNodeWithContentDescription("Play: Demo Video").assertHasClickAction()
        rule.onNodeWithContentDescription("Open in YouTube: Demo Video").assertHasClickAction()
        rule.onNodeWithContentDescription("1 minute, 1 second", substring = true).assertExists()
    }

    @Test
    fun audioDelayDialog_arabicUsesLocalizedUnitsAndDescriptiveStepButtons() {
        setContent("ar") { AudioDelayDialog(currentMs = 0, onDismiss = {}, onApply = {}) }
        rule.onAllNodesWithText("ms", substring = true).fetchSemanticsNodes().let {
            assertTrue("English 'ms' leaked into Arabic dialog", it.isEmpty())
        }
        rule.onNodeWithContentDescription("مللي ثانية", substring = true).assertExists()
        rule.onNodeWithContentDescription("تقليل تأخير الصوت", substring = true).assertHasClickAction()
        rule.onNodeWithContentDescription("زيادة تأخير الصوت", substring = true).assertHasClickAction()
        rule.onNodeWithText("تأخير الصوت").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun abLoopDialog_arabicHasNoLatinPlaceholdersAndClearIsDisabledWhenUnset() {
        setContent("ar") {
            AbLoopDialog(state = PlayerUiState(), onSetA = {}, onSetB = {}, onClear = {}, onDismiss = {})
        }
        assertTrue(
            "Em-dash placeholder leaked",
            rule.onAllNodesWithText("—", substring = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Latin 'A:' leaked",
            rule.onAllNodesWithText("A:", substring = true).fetchSemanticsNodes().isEmpty()
        )
        rule.onNodeWithContentDescription("النقطة أ: غير محددة").assertExists()
        rule.onNodeWithContentDescription("النقطة ب: غير محددة").assertExists()
        rule.onNodeWithText("مسح", substring = true).assertIsNotEnabled()
    }

    @Test
    fun abLoopDialog_clearEnabledWhenPointSet() {
        setContent("en") {
            AbLoopDialog(state = PlayerUiState(abA = 5_000L), onSetA = {}, onSetB = {}, onClear = {}, onDismiss = {})
        }
        rule.onNodeWithContentDescription("Point A: 5 seconds").assertExists()
        rule.onNodeWithContentDescription("Point B: Not set").assertExists()
        rule.onNodeWithText("Clear A-B").assertIsEnabled()
    }

    @Test
    fun paletteDialogs_announceHumanColorNamesNotHexCodes() {
        setContent("ar") {
            PaletteDialog(title = "t", selected = ColorPalette.first(), palette = ColorPalette + BackgroundPalette, onSelect = {}, onDismiss = {})
        }
        val nodes = rule.onAllNodesWithContentDescription("#", substring = true).fetchSemanticsNodes()
        assertTrue("Raw hex colour codes are exposed to TalkBack", nodes.isEmpty())
        rule.onNodeWithContentDescription("أبيض").assertExists()
        rule.onNodeWithContentDescription("شفاف").assertExists()
    }

    @Test
    fun selectableChip_supportsTabRoleAndSelectedState() {
        setContent("en") { SelectableChip(label = "Video (3)", selected = true, onClick = {}, role = Role.Tab) }
        rule.onNodeWithContentDescription("Video (3)")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .assert(noDuplicatedClickLabel)
    }

    @Test
    fun disabledPlaybackButton_isAnnouncedAsDisabled_andPlayPauseExposesState() {
        setContent("en") {
            androidx.compose.foundation.layout.Row {
                PlaybackIconButton(icon = AppIcons.Next, description = "Next", onClick = {}, enabled = false)
                PlaybackIconButton(icon = AppIcons.Pause, description = "Pause", onClick = {}, stateDescription = "Playing")
            }
        }
        rule.onNodeWithContentDescription("Next").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Pause")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Playing"))
            .assert(noDuplicatedClickLabel)
    }
}
