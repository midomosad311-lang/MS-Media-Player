package com.msmedia.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.data.AppSettings
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.i18n.Strings
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.components.AccessibilityLiveRegion
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.MiniPlayer
import com.msmedia.player.ui.components.RestoreDialog
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.msInteractiveBorder
import com.msmedia.player.ui.components.str
import com.msmedia.player.ui.screens.AboutScreen
import com.msmedia.player.ui.screens.HistoryScreen
import com.msmedia.player.ui.screens.HomeScreen
import com.msmedia.player.ui.screens.IncompleteContentScreen
import com.msmedia.player.ui.screens.LibraryScreen
import com.msmedia.player.ui.screens.PlayerScreen
import com.msmedia.player.ui.screens.PlaylistsScreen
import com.msmedia.player.ui.screens.SearchScreen
import com.msmedia.player.ui.screens.SettingsScreen
import com.msmedia.player.ui.theme.MSMediaTheme
import com.msmedia.player.util.TimeFormat

@Composable
fun AppRoot(
    vm: PlayerViewModel,
    settings: AppSettings,
    strings: Strings,
    actions: AppActions,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    fullscreen: Boolean,
    pipMode: Boolean,
    startSearchOnYouTube: Boolean = false
) {
    MSMediaTheme(settings.theme) {
        CompositionLocalProvider(
            LocalStrings provides strings,
            LocalAppSettings provides settings,
            LocalAppActions provides actions,
            LocalLayoutDirection provides if (strings.isRtl) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
        ) {
            val state by vm.state.collectAsStateWithLifecycle()
            val artwork by vm.artwork.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            val resumePrompt by vm.resumePrompt.collectAsStateWithLifecycle()
            val restorePrompt by vm.restorePrompt.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val stateHolder = rememberSaveableStateHolder()
            var fullscreenAnnouncement by remember { mutableStateOf("") }
            var fullscreenAnnouncementNonce by remember { mutableLongStateOf(0L) }

            // Persistent bottom navigation across all primary destinations (hidden only in Player/fullscreen)
            val showMainNav = !fullscreen && selectedTab != Tabs.PLAYER
            val showMiniPlayer = !fullscreen && state.hasMedia && selectedTab != Tabs.PLAYER

            LaunchedEffect(message?.id) {
                val current = message ?: return@LaunchedEffect
                val text = strings.t(current.key, *current.args.toTypedArray())
                if (fullscreen) {
                    // SnackbarHost is hidden in fullscreen; announce via polite live region (API 23–37 safe).
                    fullscreenAnnouncement = text
                    fullscreenAnnouncementNonce += 1L
                } else {
                    // SnackbarHost announces via its own liveRegion — avoid double speech.
                    snackbarHostState.showSnackbar(
                        message = text,
                        duration = if (current.isError) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                }
                vm.consumeMessage()
            }

            if (pipMode) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    PlayerScreen(
                        vm = vm,
                        state = state,
                        innerPadding = PaddingValues(0.dp),
                        fullscreen = true,
                        pipMode = true
                    )
                }
                return@CompositionLocalProvider
            }

            BackHandler(enabled = fullscreen) { actions.setFullscreen(false) }
            BackHandler(enabled = !fullscreen && selectedTab != Tabs.HOME) {
                onNavigateBack()
            }
            LaunchedEffect(selectedTab, fullscreen) {
                if (selectedTab != Tabs.PLAYER && fullscreen) actions.setFullscreen(false)
            }

            val view = LocalView.current
            SideEffect {
                view.keepScreenOn = settings.keepScreenOn && state.isPlaying
            }

            Scaffold(
                snackbarHost = {
                    if (!fullscreen) SnackbarHost(snackbarHostState)
                },
                bottomBar = {
                    if (showMiniPlayer || showMainNav) {
                        Column {
                            if (showMiniPlayer) {
                                MiniPlayer(
                                    state = state,
                                    onOpen = { onTabSelected(Tabs.PLAYER) },
                                    onPlayPause = { vm.togglePlayPause() },
                                    onNext = { vm.next() },
                                    onStop = { vm.stop() },
                                    artwork = artwork
                                )
                            }
                            if (showMainNav) {
                                AppBottomBar(
                                    selectedTab = selectedTab,
                                    onTabSelected = onTabSelected
                                )
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { padding ->
                Box(Modifier.fillMaxSize()) {
                    AccessibilityLiveRegion(
                        text = fullscreenAnnouncement,
                        nonce = fullscreenAnnouncementNonce
                    )
                    stateHolder.SaveableStateProvider(key = selectedTab) {
                        when (selectedTab) {
                            Tabs.HOME -> HomeScreen(vm = vm, state = state, innerPadding = padding)
                            Tabs.LIBRARY -> LibraryScreen(vm = vm, innerPadding = padding)
                            Tabs.PLAYER -> PlayerScreen(
                                vm = vm,
                                state = state,
                                innerPadding = padding,
                                fullscreen = fullscreen,
                                pipMode = false
                            )
                            Tabs.PLAYLISTS -> PlaylistsScreen(
                                vm = vm,
                                state = state,
                                innerPadding = padding
                            )
                            Tabs.SETTINGS -> SettingsScreen(vm = vm, innerPadding = padding)
                            Tabs.ABOUT -> AboutScreen(
                                innerPadding = padding,
                                onBack = onNavigateBack
                            )
                            Tabs.SEARCH -> SearchScreen(
                                vm = vm,
                                state = state,
                                innerPadding = padding,
                                startOnYouTube = startSearchOnYouTube
                            )
                            Tabs.HISTORY -> HistoryScreen(
                                vm = vm,
                                innerPadding = padding
                            )
                            Tabs.INCOMPLETE -> IncompleteContentScreen(
                                vm = vm,
                                innerPadding = padding
                            )
                        }
                    }
                }
            }

            val restore = restorePrompt
            if (restore != null) {
                RestoreDialog(
                    info = restore,
                    onDismiss = { vm.dismissRestore() },
                    onApply = { vm.applyRestore(it) }
                )
            }

            val prompt = resumePrompt
            if (prompt != null) {
                val spokenResumePos = TimeFormat.spokenDuration(prompt.positionMs, strings.language)
                val spokenPromptMsg = str("resume_prompt_message", spokenResumePos)
                val spokenResumeBtn = str("resume_from_position", spokenResumePos)
                AlertDialog(
                    onDismissRequest = {
                        vm.startPendingFromBeginning()
                        onTabSelected(Tabs.PLAYER)
                    },
                    title = { Text(str("resume_prompt_title"), modifier = Modifier.semantics { heading() }) },
                    text = {
                        Text(
                            str(
                                "resume_prompt_message",
                                TimeFormat.formatTime(prompt.positionMs)
                            ),
                            modifier = Modifier.clearAndSetSemantics { contentDescription = spokenPromptMsg }
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                vm.resumePending()
                                onTabSelected(Tabs.PLAYER)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = spokenResumeBtn }
                        ) {
                            Text(
                                str(
                                    "resume_from_position",
                                    TimeFormat.formatTime(prompt.positionMs)
                                ),
                                modifier = Modifier.clearAndSetSemantics {}
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                vm.startPendingFromBeginning()
                                onTabSelected(Tabs.PLAYER)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(str("start_from_beginning"))
                        }
                    }
                )
            }
        }
    }
}

private data class TabItem(val index: Int, val label: String, val icon: ImageVector)

@Composable
private fun AppBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val items = listOf(
        TabItem(Tabs.HOME, str("nav_home"), Icons.Default.Home),
        TabItem(Tabs.LIBRARY, str("nav_library"), AppIcons.Library),
        TabItem(Tabs.PLAYLISTS, str("nav_playlists"), Icons.AutoMirrored.Filled.List),
        TabItem(Tabs.SEARCH, str("search_title"), AppIcons.Search),
        TabItem(Tabs.SETTINGS, str("nav_settings"), Icons.Default.Settings)
    )
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp
        ) {
            items.forEach { item ->
                val isSelected = selectedTab == item.index
                val selectTab = hapticClick { onTabSelected(item.index) }
                val tabInteraction = remember { MutableInteractionSource() }
                NavigationBarItem(
                    selected = isSelected,
                    onClick = selectTab,
                    interactionSource = tabInteraction,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .msInteractiveBorder(
                            interactionSource = tabInteraction,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = item.label
                            role = Role.Tab
                            selected = isSelected
                        },
                    icon = {
                        Icon(
                            item.icon,
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            item.label,
                            modifier = Modifier.clearAndSetSemantics {},
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}
