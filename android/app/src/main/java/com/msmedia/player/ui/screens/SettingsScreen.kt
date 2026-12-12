package com.msmedia.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.BuildConfig
import com.msmedia.player.data.AccessibilitySettings
import com.msmedia.player.data.AppSettings
import com.msmedia.player.data.Languages
import com.msmedia.player.data.PlaylistSettings
import com.msmedia.player.data.parseQuickSkipSeconds
import com.msmedia.player.data.RepeatModes
import com.msmedia.player.data.ResizeModes
import com.msmedia.player.data.StartupBehavior
import com.msmedia.player.data.SubtitleSyncModes
import com.msmedia.player.data.Themes
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.AudioDelayDialog
import com.msmedia.player.ui.components.BackgroundPalette
import com.msmedia.player.ui.components.ChoiceDialog
import com.msmedia.player.ui.components.ChoiceOption
import com.msmedia.player.ui.components.ChoiceRow
import com.msmedia.player.ui.components.ColorPalette
import com.msmedia.player.ui.components.ConfirmDialog
import com.msmedia.player.ui.components.EqualizerDialog
import com.msmedia.player.ui.components.InputDialog
import com.msmedia.player.ui.components.LabeledSlider
import com.msmedia.player.ui.components.LanguageSwitcherDialog
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.PaletteDialog
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SettingRow
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.SwitchRow
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.localizedColorName
import com.msmedia.player.ui.components.offsetLabel
import com.msmedia.player.ui.components.parseColor
import com.msmedia.player.ui.components.percentLabel
import com.msmedia.player.ui.components.presetLabel
import com.msmedia.player.ui.components.quickSkipLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat
import kotlin.math.roundToInt

private const val SEC_GENERAL = "general"
private const val SEC_APPEARANCE = "appearance"
private const val SEC_PLAYBACK = "playback"
private const val SEC_AUDIO = "audio"
private const val SEC_SUBTITLES = "subtitles"
private const val SEC_NETWORK = "network"
private const val SEC_PLAYLIST = "playlist"
private const val SEC_ACCESSIBILITY = "accessibility"
private const val SEC_STORAGE = "storage"
private const val SEC_ABOUT = "about"
private const val QUICK_SKIP_CUSTOM_OPTION = -1

private data class SettingsSectionDef(
    val key: String,
    val titleKey: String,
    val descriptionKey: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: PlayerViewModel, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    val eq by vm.eqState.collectAsStateWithLifecycle()

    var section by rememberSaveable { mutableStateOf<String?>(null) }
    var choiceTarget by remember { mutableStateOf<String?>(null) }
    var inputTarget by remember { mutableStateOf<String?>(null) }
    var paletteTarget by remember { mutableStateOf<String?>(null) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showAudioDelay by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showClearRecents by remember { mutableStateOf(false) }
    var showCustomQuickSkip by remember { mutableStateOf(false) }
    var customQuickSkipMinutes by remember { mutableStateOf("") }
    var customQuickSkipSeconds by remember { mutableStateOf("") }

    var defaultVolume by remember(settings.defaultVolume) {
        mutableFloatStateOf(settings.defaultVolume.toFloat())
    }
    var bufferSeconds by remember(settings.network.bufferMs) {
        mutableFloatStateOf(settings.network.bufferMs / 1000f)
    }
    var timeoutSeconds by remember(settings.network.timeoutMs) {
        mutableFloatStateOf(settings.network.timeoutMs / 1000f)
    }
    var subtitleSizePercent by remember(settings.subtitle.fontScale) {
        mutableFloatStateOf((settings.subtitle.fontScale * 100f).coerceIn(60f, 220f))
    }
    var subtitleOffset by remember(settings.subtitle.offsetMs) {
        mutableFloatStateOf(settings.subtitle.offsetMs.toFloat())
    }
    var sleepFadeSeconds by remember(settings.sleepTimer.fadeSeconds) {
        mutableFloatStateOf(settings.sleepTimer.fadeSeconds.toFloat())
    }

    val update: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        vm.updateSettings(transform, reloadService = true)
    }
    val updateQuiet: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        vm.updateSettings(transform, reloadService = false)
    }
    val updateNetwork: ((com.msmedia.player.data.NetworkSettings) ->
        com.msmedia.player.data.NetworkSettings) -> Unit = { block ->
        update { it.copy(network = block(it.network)) }
    }
    val updatePlaylist: ((PlaylistSettings) -> PlaylistSettings) -> Unit = { block ->
        updateQuiet { it.copy(playlist = block(it.playlist)) }
    }
    val updateAccessibility: ((AccessibilitySettings) -> AccessibilitySettings) -> Unit = { block ->
        updateQuiet { it.copy(accessibility = block(it.accessibility)) }
    }

    val sections = listOf(
        SettingsSectionDef(
            SEC_GENERAL,
            "settings_general",
            "settings_general_desc",
            Icons.Default.Settings,
            MaterialTheme.colorScheme.primary
        ),
        SettingsSectionDef(
            SEC_APPEARANCE,
            "settings_appearance",
            "settings_appearance_desc",
            AppIcons.Palette,
            MaterialTheme.colorScheme.tertiary
        ),
        SettingsSectionDef(
            SEC_PLAYBACK,
            "settings_playback",
            "settings_playback_desc",
            AppIcons.PlayArrow,
            MaterialTheme.colorScheme.secondary
        ),
        SettingsSectionDef(
            SEC_AUDIO,
            "settings_audio",
            "settings_audio_desc",
            AppIcons.Equalizer,
            MaterialTheme.colorScheme.tertiary
        ),
        SettingsSectionDef(
            SEC_SUBTITLES,
            "settings_subtitles",
            "settings_subtitles_desc",
            AppIcons.Subtitles,
            MaterialTheme.colorScheme.secondary
        ),
        SettingsSectionDef(
            SEC_NETWORK,
            "settings_network",
            "settings_network_desc",
            AppIcons.Link,
            MaterialTheme.colorScheme.primary
        ),
        SettingsSectionDef(
            SEC_PLAYLIST,
            "settings_playlist",
            "settings_playlist_desc",
            AppIcons.Queue,
            MaterialTheme.colorScheme.secondary
        ),
        SettingsSectionDef(
            SEC_ACCESSIBILITY,
            "settings_accessibility",
            "settings_accessibility_desc",
            AppIcons.Headphones,
            MaterialTheme.colorScheme.tertiary
        ),
        SettingsSectionDef(
            SEC_STORAGE,
            "settings_storage",
            "settings_storage_desc",
            AppIcons.Folder,
            MaterialTheme.colorScheme.primary
        ),
        SettingsSectionDef(
            SEC_ABOUT,
            "nav_about",
            "app_tagline",
            Icons.Default.Info,
            MaterialTheme.colorScheme.secondary
        )
    )

    BackHandler(enabled = section != null) { section = null }

    val currentSection = section
    if (currentSection == null) {
        ScreenList(innerPadding) {
            item {
                PageHeader(
                    title = str("nav_settings"),
                    icon = Icons.Default.Settings
                )
            }
            items(sections, key = { it.key }) { def ->
                SettingsSectionCard(
                    def = def,
                    summary = settingsSectionSummary(def.key, settings),
                    onClick = { section = def.key }
                )
            }
        }
    } else if (currentSection == SEC_ABOUT) {
        AboutScreen(
            innerPadding = innerPadding,
            onBack = { section = null }
        )
    } else {
        val def = sections.firstOrNull { it.key == currentSection } ?: sections.first()
        ScreenList(innerPadding) {
            item {
                PageHeader(
                    title = str(def.titleKey),
                    icon = def.icon,
                    onBack = { section = null }
                )
            }
            when (currentSection) {
                SEC_GENERAL -> item {
                    SettingsGroup {
                        ChoiceRow(
                            title = str("language"),
                            value = languageLabel(settings.language),
                            icon = AppIcons.Language,
                            onClick = { choiceTarget = "language" }
                        )
                        ChoiceRow(
                            title = str("startup_behavior"),
                            value = startupLabel(settings.startupBehavior),
                            icon = AppIcons.Clock,
                            onClick = { choiceTarget = "startup" }
                        )
                        SwitchRow(
                            title = str("remember_position"),
                            checked = settings.rememberPosition,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(rememberPosition = value) }
                            }
                        )
                        SwitchRow(
                            title = str("keep_screen_on"),
                            checked = settings.keepScreenOn,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(keepScreenOn = value) }
                            }
                        )
                        SwitchRow(
                            title = str("show_notification"),
                            checked = settings.showNotification,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(showNotification = value) }
                            }
                        )
                        SwitchRow(
                            title = str("auto_pip"),
                            checked = settings.autoPip,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(autoPip = value) }
                            }
                        )
                    }
                }

                SEC_APPEARANCE -> item {
                    SettingsGroup {
                        ChoiceRow(
                            title = str("theme"),
                            value = themeLabel(settings.theme),
                            icon = AppIcons.Palette,
                            onClick = { choiceTarget = "theme" }
                        )
                    }
                }

                SEC_PLAYBACK -> item {
                    SettingsGroup {
                        LabeledSlider(
                            title = str("default_volume"),
                            valueLabel = percentLabel(defaultVolume.roundToInt()),
                            value = defaultVolume,
                            range = 0f..100f,
                            steps = 19,
                            onValueChange = {
                                defaultVolume = (it / 5f).roundToInt() * 5f
                            },
                            onValueChangeFinished = {
                                updateQuiet {
                                    it.copy(defaultVolume = defaultVolume.roundToInt())
                                }
                            }
                        )
                        ChoiceRow(
                            title = str("default_speed"),
                            value = TimeFormat.formatSpeed(settings.defaultSpeed),
                            icon = AppIcons.Speed,
                            onClick = { choiceTarget = "speed" }
                        )
                        ChoiceRow(
                            title = str("seek_interval"),
                            value = quickSkipLabel(settings.seekIntervalSec),
                            icon = AppIcons.Forward,
                            onClick = { choiceTarget = "seek" }
                        )
                        SwitchRow(
                            title = str("sleep_fade"),
                            checked = settings.sleepTimer.fadeEnabled,
                            onCheckedChange = { value ->
                                vm.updateSleepTimerOptions(
                                    value,
                                    sleepFadeSeconds.roundToInt(),
                                    settings.sleepTimer.stopAfterCurrent
                                )
                            }
                        )
                        if (settings.sleepTimer.fadeEnabled) {
                            LabeledSlider(
                                title = str("sleep_fade_seconds"),
                                valueLabel = "${sleepFadeSeconds.roundToInt()} ${str("seconds_short")}",
                                value = sleepFadeSeconds,
                                range = 0f..60f,
                                steps = 11,
                                onValueChange = {
                                    sleepFadeSeconds = (it / 5f).roundToInt() * 5f
                                },
                                onValueChangeFinished = {
                                    vm.updateSleepTimerOptions(
                                        settings.sleepTimer.fadeEnabled,
                                        sleepFadeSeconds.roundToInt(),
                                        settings.sleepTimer.stopAfterCurrent
                                    )
                                }
                            )
                        }
                        SwitchRow(
                            title = str("sleep_stop_after_current"),
                            checked = settings.sleepTimer.stopAfterCurrent,
                            onCheckedChange = { value ->
                                vm.updateSleepTimerOptions(
                                    settings.sleepTimer.fadeEnabled,
                                    sleepFadeSeconds.roundToInt(),
                                    value
                                )
                            }
                        )
                        ChoiceRow(
                            title = str("repeat"),
                            value = repeatLabel(settings.repeatMode),
                            icon = AppIcons.Repeat,
                            onClick = { choiceTarget = "repeat" }
                        )
                        SwitchRow(
                            title = str("shuffle"),
                            checked = settings.shuffle,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(shuffle = value) }
                            }
                        )
                        SwitchRow(
                            title = str("autoplay_next"),
                            checked = settings.autoplayNext,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(autoplayNext = value) }
                            }
                        )
                        SwitchRow(
                            title = str("hardware_acceleration"),
                            checked = settings.hardwareAcceleration,
                            onCheckedChange = { value ->
                                updateQuiet { it.copy(hardwareAcceleration = value) }
                            }
                        )
                        ChoiceRow(
                            title = str("video_aspect"),
                            value = resizeLabel(settings.videoResizeMode),
                            icon = AppIcons.Aspect,
                            onClick = { choiceTarget = "resize" }
                        )
                    }
                }

                SEC_AUDIO -> item {
                    SettingsGroup {
                        ChoiceRow(
                            title = str("equalizer"),
                            value = if (settings.equalizer.enabled) {
                                presetLabel(settings.equalizer.preset)
                            } else {
                                str("none")
                            },
                            icon = AppIcons.Equalizer,
                            onClick = { showEqualizer = true }
                        )
                        ChoiceRow(
                            title = str("audio_delay"),
                            value = offsetLabel(settings.audioDelayMs.toLong()),
                            icon = AppIcons.Headphones,
                            onClick = { showAudioDelay = true }
                        )
                    }
                }

                SEC_SUBTITLES -> item {
                    SettingsGroup {
                        SwitchRow(
                            title = str("subtitles_enabled"),
                            checked = settings.subtitle.enabled,
                            onCheckedChange = { vm.setSubtitleEnabled(it) }
                        )
                        SwitchRow(
                            title = str("auto_load_subtitles"),
                            checked = settings.subtitle.autoLoad,
                            onCheckedChange = { vm.setSubtitleAutoLoad(it) }
                        )
                        SwitchRow(
                            title = str("tts_enabled"),
                            checked = settings.subtitle.ttsEnabled,
                            onCheckedChange = { vm.setSubtitleTtsEnabled(it) }
                        )
                        if (settings.subtitle.ttsEnabled) {
                            SwitchRow(
                                title = str("tts_mute_media_audio"),
                                checked = settings.subtitle.ttsMuteMediaAudio,
                                onCheckedChange = { vm.setSubtitleTtsMuteMediaAudio(it) }
                            )
                            LabeledSlider(
                                title = str("tts_rate"),
                                valueLabel = TimeFormat.formatSpeed(settings.subtitle.ttsRate),
                                value = settings.subtitle.ttsRate,
                                range = 0.5f..2.0f,
                                steps = 5,
                                onValueChange = { vm.setSubtitleTtsRate(it) }
                            )
                            LabeledSlider(
                                title = str("tts_volume"),
                                valueLabel = percentLabel(
                                    (settings.subtitle.ttsVolume * 100).roundToInt()
                                ),
                                value = settings.subtitle.ttsVolume,
                                range = 0f..1f,
                                steps = 9,
                                onValueChange = { vm.setSubtitleTtsVolume(it) }
                            )
                            OutlinedButton(
                                onClick = { vm.testSubtitleTts() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("tts_test"))
                            }
                        }
                        LabeledSlider(
                            title = str("subtitle_font_size"),
                            valueLabel = percentLabel(subtitleSizePercent.roundToInt()),
                            value = subtitleSizePercent,
                            range = 60f..220f,
                            steps = 15,
                            onValueChange = {
                                subtitleSizePercent = (it / 10f).roundToInt() * 10f
                            },
                            onValueChangeFinished = {
                                vm.setSubtitleFontScale(subtitleSizePercent / 100f)
                            }
                        )
                        LabeledSlider(
                            title = str("subtitle_offset"),
                            valueLabel = offsetLabel(subtitleOffset.toLong()),
                            value = subtitleOffset,
                            range = -10_000f..10_000f,
                            steps = 199,
                            onValueChange = {
                                subtitleOffset = Math.round(it / 100f) * 100f
                            },
                            onValueChangeFinished = {
                                vm.setSubtitleOffset(subtitleOffset.toLong())
                            }
                        )
                        ColorChoiceRow(
                            title = str("subtitle_color"),
                            colorHex = settings.subtitle.textColor,
                            onClick = { paletteTarget = "text" }
                        )
                        ColorChoiceRow(
                            title = str("subtitle_background"),
                            colorHex = settings.subtitle.backgroundColor,
                            onClick = { paletteTarget = "background" }
                        )
                        ChoiceRow(
                            title = str("subtitle_sync_mode"),
                            value = if (settings.subtitle.syncMode == SubtitleSyncModes.PARAGRAPH) {
                                str("sync_paragraph")
                            } else {
                                str("sync_real_time")
                            },
                            icon = AppIcons.Timer,
                            onClick = { choiceTarget = "sync" }
                        )
                        ChoiceRow(
                            title = str("subtitle_encoding"),
                            value = settings.subtitle.encoding,
                            icon = AppIcons.File,
                            onClick = { choiceTarget = "encoding" }
                        )
                    }
                }

                SEC_NETWORK -> {
                    item {
                        SettingsGroup {
                            LabeledSlider(
                                title = str("buffer_size"),
                                valueLabel = "${bufferSeconds.roundToInt()} ${str("seconds_short")}",
                                value = bufferSeconds,
                                range = 5f..120f,
                                steps = 22,
                                onValueChange = {
                                    bufferSeconds = (it / 5f).roundToInt() * 5f
                                },
                                onValueChangeFinished = {
                                    updateNetwork {
                                        it.copy(bufferMs = bufferSeconds.roundToInt() * 1000)
                                    }
                                }
                            )
                            LabeledSlider(
                                title = str("network_timeout"),
                                valueLabel = "${timeoutSeconds.roundToInt()} ${str("seconds_short")}",
                                value = timeoutSeconds,
                                range = 5f..120f,
                                steps = 22,
                                onValueChange = {
                                    timeoutSeconds = (it / 5f).roundToInt() * 5f
                                },
                                onValueChangeFinished = {
                                    updateNetwork {
                                        it.copy(timeoutMs = timeoutSeconds.roundToInt() * 1000)
                                    }
                                }
                            )
                            ChoiceRow(
                                title = str("youtube_api_key"),
                                value = if (settings.network.youtubeApiKey.isBlank()) {
                                    str("youtube_api_key_auto")
                                } else {
                                    "••••••"
                                },
                                accessibilityValue = if (settings.network.youtubeApiKey.isBlank()) {
                                    str("youtube_api_key_auto")
                                } else {
                                    str("value_configured")
                                },
                                icon = AppIcons.YouTube,
                                onClick = { inputTarget = "yt_api_key" }
                            )
                            ChoiceRow(
                                title = str("user_agent"),
                                value = settings.network.userAgent,
                                icon = AppIcons.Link,
                                onClick = { inputTarget = "ua" }
                            )
                            SwitchRow(
                                title = str("use_proxy"),
                                checked = settings.network.useProxy,
                                onCheckedChange = { value ->
                                    updateNetwork { it.copy(useProxy = value) }
                                }
                            )
                            if (settings.network.useProxy) {
                                ChoiceRow(
                                    title = str("proxy_host"),
                                    value = settings.network.proxyHost.ifBlank { str("unknown") },
                                    icon = AppIcons.Link,
                                    onClick = { inputTarget = "proxy_host" }
                                )
                                ChoiceRow(
                                    title = str("proxy_port"),
                                    value = settings.network.proxyPort.toString(),
                                    icon = AppIcons.Timer,
                                    onClick = { inputTarget = "proxy_port" }
                                )
                                ChoiceRow(
                                    title = str("proxy_username"),
                                    value = settings.network.proxyUser.ifBlank { str("none") },
                                    icon = AppIcons.Headphones,
                                    onClick = { inputTarget = "proxy_user" }
                                )
                                ChoiceRow(
                                    title = str("proxy_password"),
                                    value = if (settings.network.proxyPass.isBlank()) {
                                        str("none")
                                    } else {
                                        "••••••"
                                    },
                                    accessibilityValue = if (settings.network.proxyPass.isBlank()) {
                                        str("none")
                                    } else {
                                        str("value_configured")
                                    },
                                    icon = AppIcons.Link,
                                    onClick = { inputTarget = "proxy_pass" }
                                )
                            }
                        }
                    }
                }

                SEC_PLAYLIST -> item {
                    SettingsGroup {
                        SwitchRow(
                            title = str("playlist_autoload"),
                            checked = settings.playlist.autoLoad,
                            onCheckedChange = { value ->
                                updatePlaylist { it.copy(autoLoad = value) }
                            }
                        )
                        SwitchRow(
                            title = str("playlist_save_exit"),
                            checked = settings.playlist.saveOnExit,
                            onCheckedChange = { value ->
                                updatePlaylist { it.copy(saveOnExit = value) }
                            }
                        )
                        SwitchRow(
                            title = str("loop_playlist"),
                            checked = settings.playlist.loopPlaylist,
                            onCheckedChange = { value ->
                                updatePlaylist { it.copy(loopPlaylist = value) }
                            }
                        )
                    }
                }

                SEC_ACCESSIBILITY -> item {
                    SettingsGroup {
                        SettingRow(
                            title = str("screen_reader"),
                            subtitle = str("screen_reader_always_on_desc"),
                            icon = AppIcons.Headphones
                        )
                        SwitchRow(
                            title = str("announce_position"),
                            checked = settings.accessibility.announcePosition,
                            onCheckedChange = { value ->
                                updateAccessibility { it.copy(announcePosition = value) }
                            }
                        )
                        SwitchRow(
                            title = str("haptics"),
                            checked = settings.accessibility.haptics,
                            onCheckedChange = { value ->
                                updateAccessibility { it.copy(haptics = value) }
                            }
                        )
                        SwitchRow(
                            title = str("large_controls"),
                            checked = settings.accessibility.largeControls,
                            onCheckedChange = { value ->
                                updateAccessibility { it.copy(largeControls = value) }
                            }
                        )
                    }
                }

                SEC_STORAGE -> item {
                    SettingsGroup {
                        SettingRow(
                            title = str("browse_device"),
                            subtitle = settings.lastFolderUri.ifBlank {
                                str("open_folder_desc")
                            },
                            icon = AppIcons.Folder,
                            onClick = { actions.pickFolder() }
                        )
                        SettingRow(
                            title = str("permissions_title"),
                            subtitle = str("permissions_body"),
                            icon = AppIcons.File,
                            onClick = { actions.openPermissions() }
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            str("backup_section"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { heading() }
                        )
                        SettingRow(
                            title = str("export_backup"),
                            icon = AppIcons.Backup,
                            onClick = { actions.exportBackup() }
                        )
                        SettingRow(
                            title = str("import_backup"),
                            icon = AppIcons.Restore,
                            onClick = { actions.importBackup() }
                        )
                        SettingRow(
                            title = str("history_export_csv"),
                            icon = AppIcons.Download,
                            onClick = { actions.exportHistoryCsv() }
                        )
                        SwitchRow(
                            title = str("auto_backup"),
                            checked = settings.backup.autoEnabled,
                            onCheckedChange = { value ->
                                updateQuiet {
                                    it.copy(backup = it.backup.copy(autoEnabled = value))
                                }
                            }
                        )
                        if (settings.backup.autoEnabled) {
                            ChoiceRow(
                                title = str("backup_interval"),
                                value = str(
                                    "days_count",
                                    settings.backup.intervalDays
                                ),
                                icon = AppIcons.Clock,
                                onClick = { choiceTarget = "backup_interval" }
                            )
                            ChoiceRow(
                                title = str("backup_keep"),
                                value = itemsCountLabel(settings.backup.keepCount),
                                icon = AppIcons.Queue,
                                onClick = { choiceTarget = "backup_keep" }
                            )
                        }
                        SettingRow(
                            title = str("backup_now"),
                            subtitle = if (settings.backup.lastBackupAt > 0L) {
                                str(
                                    "last_backup",
                                    TimeFormat.formatDateTime(settings.backup.lastBackupAt)
                                )
                            } else {
                                str("never_backed_up")
                            },
                            icon = AppIcons.Backup,
                            onClick = { vm.autoBackupIfNeeded(force = true) }
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showClearRecents = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("clear_recents"))
                            }
                            OutlinedButton(
                                onClick = { showReset = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("reset_settings"))
                            }
                        }
                    }
                }
            }
        }
    }

    val target = choiceTarget
    if (target != null) {
        when (target) {
            "language" -> {
                LanguageSwitcherDialog(
                    selectedLanguage = settings.language,
                    onSelect = { vm.setLanguage(it) },
                    onDismiss = { choiceTarget = null }
                )
            }

            "theme" -> {
                val labels = mapOf(
                    Themes.SYSTEM to str("theme_system"),
                    Themes.DARK to str("theme_dark"),
                    Themes.LIGHT to str("theme_light"),
                    Themes.CONTRAST to str("theme_contrast")
                )
                ChoiceDialog(
                    title = str("theme"),
                    options = Themes.all.map { ChoiceOption(it, labels[it] ?: it) },
                    selected = settings.theme,
                    onSelect = { vm.setTheme(it) },
                    onDismiss = { choiceTarget = null }
                )
            }

            "startup" -> {
                val labels = mapOf(
                    StartupBehavior.EMPTY to str("startup_empty"),
                    StartupBehavior.LAST_FILE to str("startup_last_file"),
                    StartupBehavior.LAST_PLAYLIST to str("startup_last_playlist"),
                    StartupBehavior.RESUME to str("startup_resume")
                )
                ChoiceDialog(
                    title = str("startup_behavior"),
                    options = StartupBehavior.all.map { ChoiceOption(it, labels[it] ?: it) },
                    selected = settings.startupBehavior,
                    onSelect = { value ->
                        updateQuiet { it.copy(startupBehavior = value) }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "speed" -> {
                val speeds = listOf(
                    0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f,
                    2f, 2.5f, 3f, 4f
                )
                ChoiceDialog(
                    title = str("default_speed"),
                    options = speeds.map { ChoiceOption(it, TimeFormat.formatSpeed(it)) },
                    selected = settings.defaultSpeed,
                    onSelect = { value ->
                        updateQuiet { it.copy(defaultSpeed = value) }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "seek" -> {
                val intervals = listOf(5, 10, 15, 30, 60, 300, 600, 1800, 3600)
                ChoiceDialog(
                    title = str("seek_interval"),
                    options = intervals.map {
                        ChoiceOption(it, quickSkipLabel(it))
                    } + ChoiceOption(QUICK_SKIP_CUSTOM_OPTION, str("seek_step_custom")),
                    selected = if (settings.seekIntervalSec in intervals) {
                        settings.seekIntervalSec
                    } else {
                        QUICK_SKIP_CUSTOM_OPTION
                    },
                    onSelect = { value ->
                        if (value == QUICK_SKIP_CUSTOM_OPTION) {
                            customQuickSkipMinutes = ""
                            customQuickSkipSeconds = ""
                            showCustomQuickSkip = true
                        } else {
                            vm.setSeekStep(value)
                        }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "backup_interval" -> {
                val intervals = listOf(1, 3, 7, 14, 30)
                ChoiceDialog(
                    title = str("backup_interval"),
                    options = intervals.map {
                        ChoiceOption(it, str("days_count", it))
                    },
                    selected = settings.backup.intervalDays,
                    onSelect = { value ->
                        updateQuiet {
                            it.copy(backup = it.backup.copy(intervalDays = value))
                        }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "backup_keep" -> {
                val counts = listOf(1, 2, 3, 5, 10)
                ChoiceDialog(
                    title = str("backup_keep"),
                    options = counts.map {
                        ChoiceOption(it, itemsCountLabel(it))
                    },
                    selected = settings.backup.keepCount,
                    onSelect = { value ->
                        updateQuiet {
                            it.copy(backup = it.backup.copy(keepCount = value))
                        }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "repeat" -> {
                val labels = mapOf(
                    RepeatModes.OFF to str("repeat_off"),
                    RepeatModes.ONE to str("repeat_one"),
                    RepeatModes.ALL to str("repeat_all")
                )
                ChoiceDialog(
                    title = str("repeat"),
                    options = RepeatModes.all.map { ChoiceOption(it, labels[it] ?: it) },
                    selected = settings.repeatMode,
                    onSelect = { value ->
                        updateQuiet { it.copy(repeatMode = value) }
                    },
                    onDismiss = { choiceTarget = null }
                )
            }

            "resize" -> {
                val labels = mapOf(
                    ResizeModes.FIT to str("resize_fit"),
                    ResizeModes.FILL to str("resize_fill"),
                    ResizeModes.ZOOM to str("resize_zoom"),
                    ResizeModes.RATIO_16_9 to str("resize_16_9"),
                    ResizeModes.RATIO_4_3 to str("resize_4_3")
                )
                ChoiceDialog(
                    title = str("video_aspect"),
                    options = ResizeModes.all.map { ChoiceOption(it, labels[it] ?: it) },
                    selected = settings.videoResizeMode,
                    onSelect = { vm.setResizeMode(it) },
                    onDismiss = { choiceTarget = null }
                )
            }

            "sync" -> {
                ChoiceDialog(
                    title = str("subtitle_sync_mode"),
                    options = listOf(
                        ChoiceOption(SubtitleSyncModes.REAL_TIME, str("sync_real_time")),
                        ChoiceOption(SubtitleSyncModes.PARAGRAPH, str("sync_paragraph"))
                    ),
                    selected = settings.subtitle.syncMode,
                    onSelect = { vm.setSubtitleSyncMode(it) },
                    onDismiss = { choiceTarget = null }
                )
            }

            "encoding" -> {
                val encodings = listOf(
                    "UTF-8", "UTF-16", "windows-1256", "windows-1252", "ISO-8859-1"
                )
                ChoiceDialog(
                    title = str("subtitle_encoding"),
                    options = encodings.map { ChoiceOption(it, it) },
                    selected = settings.subtitle.encoding,
                    onSelect = { vm.setSubtitleEncoding(it) },
                    onDismiss = { choiceTarget = null }
                )
            }
        }
    }

    val input = inputTarget
    if (input != null) {
        val title: String
        val label: String
        val initial: String
        val type: KeyboardType
        when (input) {
            "ua" -> {
                title = str("user_agent")
                label = str("user_agent")
                initial = settings.network.userAgent
                type = KeyboardType.Text
            }
            "yt_api_key" -> {
                title = str("youtube_api_key")
                label = str("youtube_api_key_hint")
                initial = settings.network.youtubeApiKey
                type = KeyboardType.Password
            }
            "proxy_host" -> {
                title = str("proxy_host")
                label = str("proxy_host")
                initial = settings.network.proxyHost
                type = KeyboardType.Uri
            }
            "proxy_port" -> {
                title = str("proxy_port")
                label = str("proxy_port")
                initial = settings.network.proxyPort.toString()
                type = KeyboardType.Number
            }
            "proxy_user" -> {
                title = str("proxy_username")
                label = str("proxy_username")
                initial = settings.network.proxyUser
                type = KeyboardType.Text
            }
            else -> {
                title = str("proxy_password")
                label = str("proxy_password")
                initial = settings.network.proxyPass
                type = KeyboardType.Password
            }
        }
        InputDialog(
            title = title,
            label = label,
            initialValue = initial,
            keyboardType = type,
            allowEmpty = true,
            onConfirm = { value ->
                when (input) {
                    "ua" -> updateNetwork { it.copy(userAgent = value) }
                    "yt_api_key" -> updateNetwork { it.copy(youtubeApiKey = value) }
                    "proxy_host" -> updateNetwork { it.copy(proxyHost = value) }
                    "proxy_port" -> updateNetwork {
                        it.copy(proxyPort = value.toIntOrNull()?.coerceIn(1, 65535) ?: it.proxyPort)
                    }
                    "proxy_user" -> updateNetwork { it.copy(proxyUser = value) }
                    "proxy_pass" -> updateNetwork { it.copy(proxyPass = value) }
                }
                inputTarget = null
            },
            onDismiss = { inputTarget = null }
        )
    }

    if (showCustomQuickSkip) {
        val customSeconds =
            parseQuickSkipSeconds(customQuickSkipMinutes, customQuickSkipSeconds)
        val hasInputError = (customQuickSkipMinutes.isNotBlank() || customQuickSkipSeconds.isNotBlank()) &&
            customSeconds == null
        AlertDialog(
            onDismissRequest = { showCustomQuickSkip = false },
            title = { Text(str("seek_interval"), modifier = Modifier.semantics { heading() }) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customQuickSkipMinutes,
                        onValueChange = { value ->
                            customQuickSkipMinutes = value.filter(Char::isDigit).take(10)
                        },
                        label = { Text(str("quick_skip_custom_minutes")) },
                        isError = hasInputError,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customQuickSkipSeconds,
                        onValueChange = { value ->
                            customQuickSkipSeconds = value.filter(Char::isDigit).take(2)
                        },
                        label = { Text(str("quick_skip_custom_seconds")) },
                        isError = hasInputError,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hasInputError) {
                        Text(
                            str("quick_skip_custom_invalid"),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        customSeconds?.let(vm::setSeekStep)
                        showCustomQuickSkip = false
                    },
                    enabled = customSeconds != null && customSeconds > 0,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(str("ok")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCustomQuickSkip = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(str("cancel"))
                }
            }
        )
    }

    val palette = paletteTarget
    if (palette != null) {
        PaletteDialog(
            title = if (palette == "text") {
                str("subtitle_color")
            } else {
                str("subtitle_background")
            },
            selected = if (palette == "text") {
                settings.subtitle.textColor
            } else {
                settings.subtitle.backgroundColor
            },
            palette = if (palette == "text") ColorPalette else BackgroundPalette,
            onSelect = { color ->
                if (palette == "text") {
                    vm.setSubtitleTextColor(color)
                } else {
                    vm.setSubtitleBackgroundColor(color)
                }
            },
            onDismiss = { paletteTarget = null }
        )
    }

    if (showEqualizer) {
        EqualizerDialog(
            eq = eq,
            onDismiss = { showEqualizer = false },
            onApply = { enabled, preset, levels ->
                vm.setEqualizer(enabled, preset, levels)
            }
        )
    }

    if (showAudioDelay) {
        AudioDelayDialog(
            currentMs = settings.audioDelayMs,
            onDismiss = { showAudioDelay = false },
            onApply = { vm.setAudioDelay(it) }
        )
    }

    if (showReset) {
        ConfirmDialog(
            title = str("reset_settings"),
            message = str("reset_settings_confirm"),
            onConfirm = { vm.resetAllSettings() },
            onDismiss = { showReset = false }
        )
    }

    if (showClearRecents) {
        ConfirmDialog(
            title = str("clear_recents"),
            message = str("clear_recents_confirm"),
            onConfirm = { vm.clearRecents() },
            onDismiss = { showClearRecents = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    def: SettingsSectionDef,
    summary: String,
    onClick: () -> Unit
) {
    SurfaceCard(
        onClick = onClick,
        accessibilityLabel = "${str(def.titleKey)}. $summary"
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                def.accent.copy(alpha = 0.26f),
                                def.accent.copy(alpha = 0.10f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    def.icon,
                    contentDescription = null,
                    modifier = Modifier.size(27.dp),
                    tint = def.accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    str(def.titleKey),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = def.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    SurfaceCard {
        content()
    }
}

@Composable
private fun ColorChoiceRow(
    title: String,
    colorHex: String,
    onClick: () -> Unit
) {
    val colorName = localizedColorName(colorHex)
    SettingRow(
        title = title,
        icon = AppIcons.Palette,
        onClick = onClick,
        accessibilityLabel = "$title. $colorName",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(parseColor(colorHex, Color.Transparent))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            CircleShape
                        )
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    colorName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}

@Composable
private fun settingsSectionSummary(key: String, settings: AppSettings): String {
    return when (key) {
        SEC_GENERAL -> listOf(
            languageLabel(settings.language),
            startupLabel(settings.startupBehavior)
        ).joinToString(" · ")
        SEC_APPEARANCE -> themeLabel(settings.theme)
        SEC_PLAYBACK -> listOf(
            percentLabel(settings.defaultVolume),
            TimeFormat.formatSpeed(settings.defaultSpeed)
        ).joinToString(" · ")
        SEC_AUDIO -> if (settings.equalizer.enabled) {
            presetLabel(settings.equalizer.preset)
        } else {
            offsetLabel(settings.audioDelayMs.toLong())
        }
        SEC_SUBTITLES -> listOf(
            percentLabel((settings.subtitle.fontScale * 100f).roundToInt()),
            settings.subtitle.encoding
        ).joinToString(" · ")
        SEC_NETWORK -> listOf(
            "${settings.network.bufferMs / 1000} ${str("seconds_short")}",
            "${settings.network.timeoutMs / 1000} ${str("seconds_short")}"
        ).joinToString(" · ")
        SEC_PLAYLIST -> itemsCountLabel(settings.namedPlaylists.size)
        SEC_ACCESSIBILITY -> buildList {
            if (settings.accessibility.screenReaderSupport) add(str("screen_reader"))
            if (settings.accessibility.largeControls) add(str("large_controls"))
        }.joinToString(" · ")
        SEC_STORAGE -> itemsCountLabel(settings.recentFiles.size + settings.recentUrls.size)
        SEC_ABOUT -> str("version_label", BuildConfig.VERSION_NAME)
        else -> ""
    }
}

@Composable
private fun languageLabel(code: String): String {
    return if (code == Languages.SYSTEM) {
        str("language_system")
    } else {
        Languages.nativeNames[code] ?: code
    }
}

@Composable
private fun themeLabel(theme: String): String = when (theme) {
    Themes.DARK -> str("theme_dark")
    Themes.LIGHT -> str("theme_light")
    Themes.CONTRAST -> str("theme_contrast")
    else -> str("theme_system")
}

@Composable
private fun startupLabel(value: String): String = when (value) {
    StartupBehavior.LAST_FILE -> str("startup_last_file")
    StartupBehavior.LAST_PLAYLIST -> str("startup_last_playlist")
    StartupBehavior.RESUME -> str("startup_resume")
    else -> str("startup_empty")
}

@Composable
private fun repeatLabel(value: String): String = when (value) {
    RepeatModes.ONE -> str("repeat_one")
    RepeatModes.ALL -> str("repeat_all")
    else -> str("repeat_off")
}

@Composable
private fun resizeLabel(value: String): String = when (value) {
    ResizeModes.FILL -> str("resize_fill")
    ResizeModes.ZOOM -> str("resize_zoom")
    ResizeModes.RATIO_16_9 -> str("resize_16_9")
    ResizeModes.RATIO_4_3 -> str("resize_4_3")
    else -> str("resize_fit")
}
