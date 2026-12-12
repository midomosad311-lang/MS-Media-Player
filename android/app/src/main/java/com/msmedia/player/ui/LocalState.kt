package com.msmedia.player.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.msmedia.player.data.AppSettings
import com.msmedia.player.subtitles.SubtitleExportFormat

/**
 * Lambdas provided by MainActivity so every screen can trigger document
 * pickers, permissions, orientation, and navigation without knowing about
 * ActivityResult APIs.
 */
class AppActions(
    val pickMedia: () -> Unit = {},
    val pickMediaForPlaylist: (String) -> Unit = {},
    val pickFolder: () -> Unit = {},
    val pickSubtitle: () -> Unit = {},
    val pickM3u: () -> Unit = {},
    val exportSubtitle: (SubtitleExportFormat, String) -> Unit = { _, _ -> },
    val exportM3u: (String) -> Unit = {},
    val exportBackup: () -> Unit = {},
    val importBackup: () -> Unit = {},
    val exportHistoryCsv: () -> Unit = {},
    val openPermissions: () -> Unit = {},
    val requestMediaPermission: () -> Unit = {},
    val shareText: (String) -> Unit = {},
    val openExternalUrl: (String) -> Unit = {},
    val enterPip: () -> Unit = {},
    val requestTab: (Int) -> Unit = {},
    val openYouTubeSearch: () -> Unit = {},
    val navigateBack: () -> Unit = {},
    val setFullscreen: (Boolean) -> Unit = {},
    val toggleOrientation: () -> Unit = {}
)

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
val LocalAppActions = staticCompositionLocalOf { AppActions() }

object Tabs {
    const val HOME = 0
    const val PLAYER = 1
    const val PLAYLISTS = 2
    const val SETTINGS = 3
    const val ABOUT = 4
    const val SEARCH = 5
    const val HISTORY = 6
    const val LIBRARY = 7
    const val INCOMPLETE = 8
}
