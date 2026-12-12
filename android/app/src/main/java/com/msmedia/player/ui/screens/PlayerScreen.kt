package com.msmedia.player.ui.screens

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.view.accessibility.AccessibilityManager
import androidx.annotation.OptIn as AndroidOptIn
import androidx.media3.common.util.UnstableApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.msmedia.player.data.ResizeModes
import com.msmedia.player.data.parseQuickSkipSeconds
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.components.AccessibilityLiveRegion
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.AudioDelayDialog
import com.msmedia.player.ui.components.ChoiceDialog
import com.msmedia.player.ui.components.ChoiceOption
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.EqualizerDialog
import com.msmedia.player.ui.components.MoreOptionsCallbacks
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.PlaybackIconButton
import com.msmedia.player.ui.components.PlayerMoreOptionsSheet
import com.msmedia.player.ui.components.SelectableChip
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.accessibleClick
import com.msmedia.player.ui.components.forwardStepLabel
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.msInteractiveBorder
import com.msmedia.player.ui.components.parseColor
import com.msmedia.player.ui.components.percentLabel
import com.msmedia.player.ui.components.quickSkipLabel
import com.msmedia.player.ui.components.rewindStepLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private val SEEK_STEP_PRESETS = listOf(5, 10, 15, 30, 60, 300, 600, 1800, 3600)
private val SPEED_PRESETS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f, 4f)

@Composable
fun PlayerScreen(
    vm: PlayerViewModel,
    state: PlayerUiState,
    innerPadding: PaddingValues,
    fullscreen: Boolean,
    pipMode: Boolean
) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    val eq by vm.eqState.collectAsStateWithLifecycle()
    val artwork by vm.artwork.collectAsStateWithLifecycle()
    var positionLiveText by remember { mutableStateOf("") }
    var positionLiveNonce by remember { mutableLongStateOf(0L) }

    var showMoreOptions by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showAudioDelay by remember { mutableStateOf(false) }
    var showSubtitles by remember { mutableStateOf(false) }
    var showTracks by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showAspect by remember { mutableStateOf(false) }
    var showAbLoop by remember { mutableStateOf(false) }
    var showCustomStepDialog by remember { mutableStateOf(false) }
    var customStepMinutes by remember { mutableStateOf("") }
    var customStepSeconds by remember { mutableStateOf("") }
    var controlsVisible by remember { mutableStateOf(true) }
    var lastAnnouncedPositionMs by remember(state.current?.uri) {
        mutableStateOf(state.positionMs)
    }
    val lang = LocalStrings.current.language
    val positionAnnouncement = str(
        "position_announcement",
        TimeFormat.spokenDuration(state.positionMs, lang),
        TimeFormat.spokenDuration((state.durationMs - state.positionMs).coerceAtLeast(0L), lang)
    )

    LaunchedEffect(
        state.current?.uri,
        state.hasMedia,
        state.positionMs,
        state.durationMs,
        settings.accessibility.announcePosition
    ) {
        val difference = state.positionMs - lastAnnouncedPositionMs
        if (
            !pipMode &&
            state.hasMedia &&
            state.durationMs > 0L &&
            settings.accessibility.announcePosition &&
            abs(difference) >= 2_000L
        ) {
            positionLiveText = positionAnnouncement
            positionLiveNonce += 1L
        }
        lastAnnouncedPositionMs = state.positionMs
    }

    val anyDialogOpen = showMoreOptions || showSleep || showEqualizer || showAudioDelay ||
        showSubtitles || showTracks || showBookmarks || showAspect || showAbLoop ||
        showCustomStepDialog

    val moreCallbacks = MoreOptionsCallbacks(
        onBookmarks = { showBookmarks = true },
        onSleepTimer = { showSleep = true },
        onAbLoop = { showAbLoop = true },
        onShare = {
            val sharePosition = TimeFormat.formatTime(state.positionMs)
            state.current?.let {
                actions.shareText("${it.displayTitle}\n${it.uri}\n$sharePosition")
            }
        },
        onToggleFavorite = { vm.toggleFavorite() },
        onToggleShuffle = { vm.toggleShuffle() },
        onCycleRepeat = { vm.cycleRepeatMode() },
        onEqualizer = { showEqualizer = true },
        onAudioDelay = { showAudioDelay = true },
        onTracks = { showTracks = true },
        onSubtitles = { showSubtitles = true },
        onAspectRatio = { showAspect = true },
        onFullscreen = { actions.setFullscreen(!fullscreen) },
        onPictureInPicture = { actions.enterPip() }
    )

    val persistentVideoSurface = remember(vm) {
        movableContentOf<String, Modifier> { resizeMode, mod ->
            PlayerSurface(vm, resizeMode, mod)
        }
    }

    if (pipMode) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (state.showVideoControls) {
                persistentVideoSurface(settings.videoResizeMode, Modifier.fillMaxSize())
                SubtitleOverlay(
                    state = state,
                    subtitleColor = settings.subtitle.textColor,
                    backgroundColor = settings.subtitle.backgroundColor,
                    fontScale = settings.subtitle.fontScale,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            } else {
                AudioArtwork(artwork = artwork, modifier = Modifier.fillMaxSize())
            }
        }
        return
    }

    if (!state.hasMedia) {
        LaunchedEffect(Unit) {
            if (fullscreen) actions.setFullscreen(false)
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(
                title = str("nav_player"),
                icon = AppIcons.PlayArrow,
                onBack = { actions.navigateBack() }
            )
            if (state.youtubeResolving) {
                SurfaceCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                liveRegion = LiveRegionMode.Polite
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            str("youtube_resolving"),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
            PlaybackErrorCard(state = state, vm = vm)
            if (!state.youtubeResolving) {
                EmptyState(
                    icon = AppIcons.PlayArrow,
                    title = str("no_media_title"),
                    hint = str("no_media_hint"),
                    action = {
                        val openFile = { actions.pickMedia() }
                        val openFileInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = openFile,
                            interactionSource = openFileInteraction,
                            modifier = Modifier.msInteractiveBorder(
                                interactionSource = openFileInteraction,
                                shape = RoundedCornerShape(50)
                            )
                        ) {
                            Text(str("open_file"))
                        }
                    }
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val accessibilityManager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    val touchExplorationActive = accessibilityManager?.isTouchExplorationEnabled == true

    LaunchedEffect(state.isPlaying, touchExplorationActive) {
        if (!state.isPlaying || touchExplorationActive) controlsVisible = true
    }
    LaunchedEffect(controlsVisible, state.isPlaying, anyDialogOpen, touchExplorationActive) {
        if (controlsVisible && state.isPlaying && !anyDialogOpen && !touchExplorationActive) {
            delay(4_500L)
            controlsVisible = false
        }
    }

    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenHeightDp = configuration.screenHeightDp
    val screenWidthDp = configuration.screenWidthDp
    val immersive = state.showVideoControls && (fullscreen || landscape)
    val openCustomStep: () -> Unit = {
        customStepMinutes = ""
        customStepSeconds = ""
        showCustomStepDialog = true
    }

    val cycleResizeMode: () -> Unit = {
        val modes = ResizeModes.all
        val nextIndex = (modes.indexOf(settings.videoResizeMode) + 1) % modes.size
        vm.setResizeMode(modes[nextIndex])
    }

    if (immersive) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            persistentVideoSurface(settings.videoResizeMode, Modifier.fillMaxSize())

            val showControlsLabel = str("show_controls")
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (!controlsVisible) {
                            Modifier.accessibleClick(
                                label = showControlsLabel,
                                action = { controlsVisible = true },
                                showFocusRing = false
                            )
                        } else {
                            Modifier
                        }
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = { offset ->
                                if (offset.x < size.width / 2f) {
                                    vm.seekByStep(false)
                                } else {
                                    vm.seekByStep(true)
                                }
                            }
                        )
                    }
            )

            SubtitleOverlay(
                state = state,
                subtitleColor = settings.subtitle.textColor,
                backgroundColor = settings.subtitle.backgroundColor,
                fontScale = settings.subtitle.fontScale,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = if (controlsVisible) 164.dp else 24.dp
                    )
            )

            if (controlsVisible) {
                // Sleek translucent cinema top scrim (crisp white ink over dark gradient)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xD9000000),
                                    Color(0x88000000),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides Color.White
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SmallIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                description = str("back"),
                                onClick = {
                                    if (fullscreen) {
                                        actions.setFullscreen(false)
                                    } else {
                                        actions.navigateBack()
                                    }
                                }
                            )
                            val fullTitle = state.current?.displayTitle ?: str("app_name")
                            Column(Modifier.weight(1f)) {
                                Text(
                                    fullTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics {
                                        heading()
                                        contentDescription = fullTitle
                                    }
                                )
                                if (state.isBuffering) {
                                    Text(
                                        str("buffering"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF7DD3FC)
                                    )
                                }
                            }
                            SmallIconButton(
                                icon = AppIcons.Aspect,
                                description = "${str("video_aspect")}: ${resizeModeShortLabel(settings.videoResizeMode)}",
                                onClick = cycleResizeMode
                            )
                            SmallIconButton(
                                icon = AppIcons.RotateScreen,
                                description = str("rotate_screen"),
                                onClick = { actions.toggleOrientation() }
                            )
                            SmallIconButton(
                                icon = AppIcons.PictureInPicture,
                                description = str("enter_pip"),
                                onClick = { actions.enterPip() }
                            )
                        }
                    }
                }

                // Sleek translucent cinema bottom overlay — never covers the video with an opaque card
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0x99000000),
                                    Color(0xE6000000)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    FullscreenOverlayControls(
                        state = state,
                        vm = vm,
                        fullscreen = fullscreen,
                        stepSec = settings.seekIntervalSec.coerceAtLeast(1),
                        resizeMode = settings.videoResizeMode,
                        onToggleFullscreen = { actions.setFullscreen(!fullscreen) },
                        onCycleAspect = cycleResizeMode,
                        onMoreOptions = { showMoreOptions = true }
                    )
                }
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Clean action top bar (Back + Title + Video-only PiP/Fullscreen; More Options moved to bottom)
            PlayerTopBar(
                state = state,
                fullscreen = fullscreen,
                onBack = { actions.navigateBack() },
                onPip = { actions.enterPip() },
                onFullscreen = { actions.setFullscreen(!fullscreen) }
            )

            if (state.showVideoControls) {
                // Adaptive cinema theater height: respects real video aspect ratio
                // (portrait 9:16, 4:3, square, or 16:9) and gives video genuine prominence.
                val naturalRatio = when (settings.videoResizeMode) {
                    ResizeModes.RATIO_4_3 -> 4f / 3f
                    ResizeModes.RATIO_16_9 -> 16f / 9f
                    else -> if (state.videoWidth > 0 && state.videoHeight > 0) {
                        (state.videoWidth.toFloat() / state.videoHeight.toFloat()).coerceIn(0.55f, 2.2f)
                    } else {
                        16f / 9f
                    }
                }
                val desiredHeightDp = (screenWidthDp / naturalRatio)
                val minVideoHeightDp = (screenHeightDp * 0.34f).coerceIn(240f, 340f)
                val maxVideoHeightDp = (screenHeightDp * 0.56f).coerceAtLeast(minVideoHeightDp)
                val videoHeightDp = desiredHeightDp.coerceIn(minVideoHeightDp, maxVideoHeightDp)

                val showPortraitControlsLabel = str("show_controls")
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(videoHeightDp.dp)
                        .background(Color.Black)
                        .then(
                            if (!controlsVisible) {
                                Modifier.accessibleClick(
                                    label = showPortraitControlsLabel,
                                    action = { controlsVisible = true },
                                    showFocusRing = false
                                )
                            } else {
                                Modifier
                            }
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { controlsVisible = !controlsVisible },
                                onDoubleTap = { offset ->
                                    if (offset.x < size.width / 2f) {
                                        vm.seekByStep(false)
                                    } else {
                                        vm.seekByStep(true)
                                    }
                                }
                            )
                        }
                ) {
                    persistentVideoSurface(settings.videoResizeMode, Modifier.fillMaxSize())

                    SubtitleOverlay(
                        state = state,
                        subtitleColor = settings.subtitle.textColor,
                        backgroundColor = settings.subtitle.backgroundColor,
                        fontScale = settings.subtitle.fontScale,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = if (controlsVisible) 56.dp else 12.dp
                            )
                    )

                    if (controlsVisible) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xCC000000))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Aspect ratio badge + video resolution indicator
                            Surface(
                                color = Color(0x99000000),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .accessibleClick(
                                        label = "${str("video_aspect")}: ${resizeModeShortLabel(settings.videoResizeMode)}",
                                        action = cycleResizeMode
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        AppIcons.Aspect,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color.White
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        resizeModeShortLabel(settings.videoResizeMode),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(
                                    androidx.compose.material3.LocalContentColor provides Color.White
                                ) {
                                    SmallIconButton(
                                        icon = AppIcons.RotateScreen,
                                        description = str("rotate_screen"),
                                        onClick = { actions.toggleOrientation() }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. File Name — full-width up to 2 lines, announced once in full for TalkBack
                PlayerTitleBlock(title = state.current?.displayTitle ?: str("app_name"))

                // 2. File Info — independent accessibility nodes, never bundled
                PlayerFileInfoSection(state = state)

                // Cover art for audio files — decorative only, never repeats file name
                if (!state.showVideoControls) {
                    val artworkHeight = if (landscape) 108.dp else 184.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(artworkHeight)
                            .clip(RoundedCornerShape(24.dp))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = { offset ->
                                        if (offset.x < size.width / 2f) {
                                            vm.seekByStep(false)
                                        } else {
                                            vm.seekByStep(true)
                                        }
                                    }
                                )
                            }
                    ) {
                        AudioArtwork(artwork = artwork, modifier = Modifier.fillMaxSize())
                    }
                }

                if (state.youtubeResolving) {
                    SurfaceCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {
                                    liveRegion = LiveRegionMode.Polite
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(str("youtube_resolving"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                ActiveStatusBadges(
                    state = state,
                    onSleepClick = { showSleep = true },
                    onAbClick = { showAbLoop = true }
                )

                // 3. Progress & Times, 4. Playback Settings, 5. Unified LTR Transport Bar
                SurfaceCard {
                    PlayerControlsPanel(
                        state = state,
                        vm = vm,
                        compact = false,
                        onCustomStep = openCustomStep
                    )
                }

                PlaybackErrorCard(state = state, vm = vm)

                // 6. More Options — strictly positioned at the bottom as the LAST item in
                // visual, keyboard, and TalkBack traversal order.
                MoreOptionsBottomButton(onClick = { showMoreOptions = true })
            }
        }
    }

    if (showMoreOptions) {
        PlayerMoreOptionsSheet(
            state = state,
            isFavorite = vm.isFavorite(state.current?.uri),
            fullscreen = fullscreen,
            callbacks = moreCallbacks,
            onDismiss = { showMoreOptions = false }
        )
    }

    if (showCustomStepDialog) {
        val parsedSeconds = parseQuickSkipSeconds(
            minutesInput = customStepMinutes,
            secondsInput = customStepSeconds
        )
        val hasInputError = (customStepMinutes.isNotBlank() || customStepSeconds.isNotBlank()) &&
            parsedSeconds == null
        AlertDialog(
            onDismissRequest = { showCustomStepDialog = false },
            title = { Text(str("seek_interval"), modifier = Modifier.semantics { heading() }) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        str("seek_step_custom_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customStepMinutes,
                        onValueChange = { value ->
                            customStepMinutes = value.filter(Char::isDigit).take(4)
                        },
                        label = { Text(str("quick_skip_custom_minutes")) },
                        isError = hasInputError,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customStepSeconds,
                        onValueChange = { value ->
                            customStepSeconds = value.filter(Char::isDigit).take(2)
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
                        parsedSeconds?.let { vm.setSeekStep(it) }
                        showCustomStepDialog = false
                    },
                    enabled = parsedSeconds != null && parsedSeconds > 0,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(str("done")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCustomStepDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(str("cancel"))
                }
            }
        )
    }

    AccessibilityLiveRegion(
        text = positionLiveText,
        nonce = positionLiveNonce
    )

    if (showSleep) {
        SleepTimerDialog(
            state = state,
            sleep = settings.sleepTimer,
            onDismiss = { showSleep = false },
            onOptionsChange = { fade, seconds, stopAfter ->
                vm.updateSleepTimerOptions(fade, seconds, stopAfter)
            },
            onSet = { minutes, fade, seconds, stopAfter ->
                vm.setSleepTimerAdvanced(minutes, fade, seconds, stopAfter)
            }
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

    if (showSubtitles && state.showVideoControls) {
        SubtitlesDialog(
            vm = vm,
            state = state,
            subtitle = settings.subtitle,
            onDismiss = { showSubtitles = false },
            onPick = { actions.pickSubtitle() },
            onExport = { format, name -> actions.exportSubtitle(format, name) }
        )
    }

    if (showTracks) {
        TracksDialog(
            state = state,
            showVideo = state.showVideoControls,
            onAudioSelected = { vm.selectAudioTrack(it) },
            onVideoSelected = { vm.selectVideoTrack(it) },
            onDismiss = { showTracks = false }
        )
    }

    if (showBookmarks) {
        BookmarksDialog(
            vm = vm,
            state = state,
            bookmarks = settings.bookmarks[state.current?.uri].orEmpty(),
            onDismiss = { showBookmarks = false }
        )
    }

    if (showAspect && state.showVideoControls) {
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
            onDismiss = { showAspect = false }
        )
    }

    if (showAbLoop) {
        AbLoopDialog(
            state = state,
            onSetA = { vm.setPointA() },
            onSetB = { vm.setPointB() },
            onClear = { vm.clearAbLoop() },
            onDismiss = { showAbLoop = false }
        )
    }
}

@Composable
private fun PlayerTopBar(
    state: PlayerUiState,
    fullscreen: Boolean,
    onBack: () -> Unit,
    onPip: () -> Unit,
    onFullscreen: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = str("back"),
                onClick = onBack
            )
            Text(
                text = str("nav_player"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )
            if (state.showVideoControls) {
                SmallIconButton(
                    icon = AppIcons.PictureInPicture,
                    description = str("enter_pip"),
                    onClick = onPip
                )
                SmallIconButton(
                    icon = if (fullscreen) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                    description = if (fullscreen) str("exit_fullscreen") else str("fullscreen"),
                    onClick = onFullscreen
                )
            }
        }
    }
}

@Composable
private fun MoreOptionsBottomButton(onClick: () -> Unit) {
    val label = str("more_options")
    SurfaceCard(
        onClick = onClick,
        accessibilityLabel = label
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = AppIcons.MoreVert,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayerTitleBlock(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                heading()
                contentDescription = title
            }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerFileInfoSection(state: PlayerUiState) {
    val title = state.current?.displayTitle.orEmpty()
    val artist = state.artist.takeIf { it.isNotBlank() && it != title }
    val album = state.album.takeIf { it.isNotBlank() && it != title && it != artist }
    val source = when {
        state.current?.isYouTube == true -> "YouTube"
        state.current?.isNetwork == true -> str("open_stream")
        else -> null
    }
    val trackPos = if (state.queue.size > 1 && state.currentIndex >= 0) {
        str("track_position", state.currentIndex + 1, state.queue.size)
    } else {
        null
    }
    val buffering = if (state.isBuffering) str("buffering") else null

    if (artist == null && album == null && source == null && trackPos == null && buffering == null) {
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (artist != null) {
            Text(
                text = artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (album != null) {
            Text(
                text = album,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (source != null || trackPos != null || buffering != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (source != null) {
                    Text(
                        text = source,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (trackPos != null) {
                    Text(
                        text = trackPos,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (buffering != null) {
                    Text(
                        text = buffering,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveStatusBadges(
    state: PlayerUiState,
    onSleepClick: () -> Unit,
    onAbClick: () -> Unit
) {
    val hasSleep = state.sleepActive
    val hasAb = state.abA > 0L || state.abB > 0L
    if (!hasSleep && !hasAb) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (hasSleep) {
            val rem = (state.sleepEndsAt - System.currentTimeMillis()).coerceAtLeast(0L)
            SelectableChip(
                label = "${str("sleep_timer")}: ${TimeFormat.formatTime(rem)}",
                selected = true,
                onClick = onSleepClick
            )
        }
        if (hasAb) {
            val abLabel = when {
                state.abA > 0L && state.abB > 0L ->
                    "${str("ab_loop")}: ${TimeFormat.formatTime(state.abA)} – ${TimeFormat.formatTime(state.abB)}"
                state.abA > 0L ->
                    "${str("ab_loop")}: ${str("ab_point_a")} ${TimeFormat.formatTime(state.abA)}"
                else ->
                    "${str("ab_loop")}: ${str("ab_point_b")} ${TimeFormat.formatTime(state.abB)}"
            }
            SelectableChip(
                label = abLabel,
                selected = true,
                onClick = onAbClick
            )
        }
    }
}

@AndroidOptIn(UnstableApi::class)
@Composable
private fun PlayerSurface(
    vm: PlayerViewModel,
    resizeMode: String,
    modifier: Modifier = Modifier
) {
    val forcedRatio = when (resizeMode) {
        ResizeModes.RATIO_16_9 -> 16f / 9f
        ResizeModes.RATIO_4_3 -> 4f / 3f
        else -> null
    }
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setKeepContentOnPlayerReset(true)
                    player = vm.player
                }
            },
            update = { view ->
                if (view.player !== vm.player) {
                    view.player = vm.player
                }
                view.resizeMode = when (resizeMode) {
                    ResizeModes.FILL, ResizeModes.RATIO_16_9, ResizeModes.RATIO_4_3 ->
                        AspectRatioFrameLayout.RESIZE_MODE_FILL
                    ResizeModes.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            onRelease = { view -> view.player = null },
            modifier = if (forcedRatio != null) {
                Modifier
                    .fillMaxSize()
                    .aspectRatio(forcedRatio, matchHeightConstraintsFirst = false)
            } else {
                Modifier.fillMaxSize()
            }
        )
    }
}

@Composable
private fun resizeModeShortLabel(mode: String): String = when (mode) {
    ResizeModes.FILL -> str("resize_fill")
    ResizeModes.ZOOM -> str("resize_zoom")
    ResizeModes.RATIO_16_9 -> str("resize_16_9")
    ResizeModes.RATIO_4_3 -> str("resize_4_3")
    else -> str("resize_fit")
}

/**
 * Compact, cinema-grade translucent overlay controls shown at the bottom of
 * fullscreen/landscape video playback. Preserves every TalkBack requirement
 * (≥48dp targets, physical-LTR 5-button transport order, accessible seek slider)
 * while keeping >75% of the video canvas clear and unobstructed.
 */
@Composable
private fun FullscreenOverlayControls(
    state: PlayerUiState,
    vm: PlayerViewModel,
    fullscreen: Boolean,
    stepSec: Int,
    resizeMode: String,
    onToggleFullscreen: () -> Unit,
    onCycleAspect: () -> Unit,
    onMoreOptions: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = strings.language
    val autoAnnouncePosition = LocalAppSettings.current.accessibility.announcePosition
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var speedExpanded by remember { mutableStateOf(false) }
    var seekAnnouncement by remember { mutableStateOf("") }
    var seekAnnouncementNonce by remember { mutableLongStateOf(0L) }

    val duration = state.durationMs
    val live = duration <= 0L
    val currentFraction = if (live) 0f else (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val shownFraction = if (dragging) dragFraction else currentFraction
    val shownPositionMs = if (live) state.positionMs else (duration * shownFraction).toLong()
    val remainingMs = if (live) 0L else (duration - shownPositionMs).coerceAtLeast(0L)
    val shownPercent = (shownFraction * 100f).roundToInt().coerceIn(0, 100)
    val sliderTitle = if (live) str("live_stream") else str("seek_slider_title")
    val sliderStateText = if (live) {
        str("live_stream")
    } else {
        str(
            "seek_slider_state",
            TimeFormat.spokenDuration(shownPositionMs, lang),
            TimeFormat.spokenDuration(duration, lang),
            percentLabel(shownPercent)
        )
    }

    fun announceFullscreenPosition(targetMs: Long) {
        if (duration <= 0L) return
        val clamped = targetMs.coerceIn(0L, duration)
        val rem = (duration - clamped).coerceAtLeast(0L)
        seekAnnouncement = strings.t(
            "position_announcement",
            TimeFormat.spokenDuration(clamped, lang),
            TimeFormat.spokenDuration(rem, lang)
        )
        seekAnnouncementNonce += 1L
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AccessibilityLiveRegion(text = seekAnnouncement, nonce = seekAnnouncementNonce)
        // High-contrast seek slider on dark scrim
        Slider(
            value = shownFraction * 100f,
            onValueChange = { value ->
                dragging = true
                dragFraction = (value / 100f).coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                if (dragging && duration > 0L) {
                    val targetMs = (duration * dragFraction).toLong()
                    vm.seekTo(targetMs)
                    if (!autoAnnouncePosition) {
                        announceFullscreenPosition(targetMs)
                    }
                }
                dragging = false
            },
            valueRange = 0f..100f,
            enabled = !live,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8),
                inactiveTrackColor = Color.White.copy(alpha = 0.30f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = sliderTitle
                    stateDescription = sliderStateText
                    progressBarRangeInfo = ProgressBarRangeInfo(shownPercent.toFloat(), 0f..100f, 99)
                    if (!live && duration > 0L) {
                        setProgress { requestedValue ->
                            val percent = requestedValue.coerceIn(0f, 100f).roundToInt()
                            val targetMs = duration * percent / 100L
                            vm.seekTo(targetMs)
                            announceFullscreenPosition(targetMs)
                            true
                        }
                    }
                }
        )

        // Compact single-line time strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val elapsedTalkBack = "${str("time_elapsed")}: ${TimeFormat.spokenDuration(shownPositionMs, lang)}"
            Text(
                text = TimeFormat.formatTime(shownPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.clearAndSetSemantics { contentDescription = elapsedTalkBack }
            )
            if (!live) {
                val remTalkBack = TimeFormat.spokenRemaining(remainingMs, lang)
                Text(
                    text = "−${TimeFormat.formatTime(remainingMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF7DD3FC),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = remTalkBack }
                )
            }
            val totalText = if (!live) TimeFormat.formatTime(duration) else str("live_stream")
            val totalTalkBack = if (!live) {
                "${str("time_total")}: ${TimeFormat.spokenDuration(duration, lang)}"
            } else {
                str("live_stream")
            }
            Text(
                text = totalText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.clearAndSetSemantics { contentDescription = totalTalkBack }
            )
        }

        // Single-row overlay control bar: Speed pill | Physical-LTR 5-button Transport | Mute + Fullscreen
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                val speedText = TimeFormat.formatSpeed(state.speed)
                Surface(
                    color = Color(0x88000000),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .accessibleClick("${str("playback_speed")}: $speedText", { speedExpanded = true })
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = speedText,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                DropdownMenu(
                    expanded = speedExpanded,
                    onDismissRequest = { speedExpanded = false }
                ) {
                    SPEED_PRESETS.forEach { option ->
                        val label = TimeFormat.formatSpeed(option)
                        val isSelected = abs(state.speed - option) < 0.01f
                        DropdownMenuItem(
                            text = {
                                Text(
                                    label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else null,
                            onClick = {
                                speedExpanded = false
                                vm.setSpeed(option)
                            },
                            modifier = Modifier.semantics {
                                selected = isSelected
                                role = Role.RadioButton
                            }
                        )
                    }
                }
            }

            // Physical LTR transport controls (Previous | Rewind | Play/Pause | Forward | Next)
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                androidx.compose.material3.LocalContentColor provides Color.White
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SmallIconButton(
                        icon = AppIcons.Previous,
                        description = str("previous"),
                        onClick = { vm.previous() }
                    )
                    SmallIconButton(
                        icon = AppIcons.Rewind,
                        description = rewindStepLabel(stepSec),
                        onClick = { vm.seekBySeconds(stepSec, false) }
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF38BDF8),
                        contentColor = Color(0xFF002438)
                    ) {
                        SmallIconButton(
                            icon = if (state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                            description = if (state.isPlaying) str("pause") else str("play"),
                            stateDescription = if (state.isPlaying) str("state_playing") else str("state_paused"),
                            onClick = { vm.togglePlayPause() }
                        )
                    }
                    SmallIconButton(
                        icon = AppIcons.Forward,
                        description = forwardStepLabel(stepSec),
                        onClick = { vm.seekBySeconds(stepSec, true) }
                    )
                    SmallIconButton(
                        icon = AppIcons.Next,
                        description = str("next"),
                        onClick = { vm.next() }
                    )
                }
            }

            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides Color.White
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallIconButton(
                        icon = if (state.volume <= 0.001f) AppIcons.VolumeOff else AppIcons.Volume,
                        description = if (state.volume <= 0.001f) str("unmute") else str("mute"),
                        onClick = { vm.toggleMute() }
                    )
                    SmallIconButton(
                        icon = if (fullscreen) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                        description = if (fullscreen) str("exit_fullscreen") else str("fullscreen"),
                        onClick = onToggleFullscreen
                    )
                    SmallIconButton(
                        icon = AppIcons.MoreVert,
                        description = str("more_options"),
                        onClick = onMoreOptions
                    )
                }
            }
        }

        PlaybackErrorCard(state = state, vm = vm)
    }
}

/**
 * Decorative artwork block for audio files. Displays embedded cover art from
 * Media3 MediaMetadata when present, otherwise falls back to the project's
 * default headphones badge. Purely visual so TalkBack never repeats the title.
 */
@Composable
private fun AudioArtwork(
    artwork: Bitmap?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clearAndSetSemantics {}
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (artwork != null) {
            val imageBitmap = remember(artwork) { artwork.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(18.dp)
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    AppIcons.Headphones,
                    contentDescription = null,
                    modifier = Modifier.size(46.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun SubtitleOverlay(
    state: PlayerUiState,
    subtitleColor: String,
    backgroundColor: String,
    fontScale: Float,
    modifier: Modifier = Modifier
) {
    val text = state.subtitleActive
    if (text.isBlank()) return
    Text(
        text = text,
        color = parseColor(subtitleColor, Color.White),
        fontSize = (16f * fontScale).sp,
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .widthIn(max = 620.dp)
            .background(
                color = parseColor(backgroundColor, Color.Transparent),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
private fun PlayerControlsPanel(
    state: PlayerUiState,
    vm: PlayerViewModel,
    compact: Boolean,
    onCustomStep: () -> Unit
) {
    val settings = LocalAppSettings.current
    val stepSec = settings.seekIntervalSec.coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
    ) {
        // 3. Progress bar and separated time indicators
        SeekRow(state = state, vm = vm)

        // 4. Playback settings (Speed, Seek Step, Volume) — setting name separated from current value
        SpeedAndSeekComboRow(
            speed = state.speed,
            stepSec = stepSec,
            onSpeedSelected = { vm.setSpeed(it) },
            onSeekStepSelected = { vm.setSeekStep(it) },
            onCustomStep = onCustomStep
        )

        VolumeRow(
            state = state,
            vm = vm,
            showMute = state.showVideoControls
        )

        if (!compact) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
        }

        // 5. Unified bottom transport bar — fixed physical LTR order even in Arabic RTL:
        // Previous | Rewind | Play/Pause | Forward | Next
        TransportControlsBar(state = state, stepSec = stepSec, vm = vm)
    }
}

@Composable
private fun SeekRow(state: PlayerUiState, vm: PlayerViewModel) {
    val strings = LocalStrings.current
    val lang = strings.language
    val autoAnnouncePosition = LocalAppSettings.current.accessibility.announcePosition
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var seekAnnouncement by remember { mutableStateOf("") }
    var seekAnnouncementNonce by remember { mutableLongStateOf(0L) }
    val duration = state.durationMs
    val live = duration <= 0L
    val currentFraction = if (live) {
        0f
    } else {
        (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
    val shownFraction = if (dragging) dragFraction else currentFraction
    val shownPositionMs = if (live) state.positionMs else (duration * shownFraction).toLong()
    val remainingMs = if (live) 0L else (duration - shownPositionMs).coerceAtLeast(0L)
    val shownPercent = (shownFraction * 100f).roundToInt().coerceIn(0, 100)
    val percentText = percentLabel(shownPercent)
    val sliderTitle = if (live) {
        str("live_stream")
    } else {
        str("seek_slider_title")
    }
    val sliderStateText = if (live) {
        str("live_stream")
    } else {
        str(
            "seek_slider_state",
            TimeFormat.spokenDuration(shownPositionMs, lang),
            TimeFormat.spokenDuration(duration, lang),
            percentText
        )
    }

    fun announceNewPosition(targetMs: Long) {
        if (duration <= 0L) return
        val clamped = targetMs.coerceIn(0L, duration)
        val rem = (duration - clamped).coerceAtLeast(0L)
        seekAnnouncement = strings.t(
            "position_announcement",
            TimeFormat.spokenDuration(clamped, lang),
            TimeFormat.spokenDuration(rem, lang)
        )
        seekAnnouncementNonce += 1L
    }

    Column(Modifier.fillMaxWidth()) {
        AccessibilityLiveRegion(text = seekAnnouncement, nonce = seekAnnouncementNonce)
        Slider(
            value = shownFraction * 100f,
            onValueChange = { value ->
                dragging = true
                dragFraction = (value / 100f).coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                if (dragging && duration > 0L) {
                    val targetMs = (duration * dragFraction).toLong()
                    vm.seekTo(targetMs)
                    if (!autoAnnouncePosition) {
                        announceNewPosition(targetMs)
                    }
                }
                dragging = false
            },
            valueRange = 0f..100f,
            enabled = !live,
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = sliderTitle
                    stateDescription = sliderStateText
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        shownPercent.toFloat(),
                        0f..100f,
                        99
                    )
                    if (!live && duration > 0L) {
                        setProgress { requestedValue ->
                            val percent = requestedValue.coerceIn(0f, 100f).roundToInt()
                            val targetMs = duration * percent / 100L
                            vm.seekTo(targetMs)
                            announceNewPosition(targetMs)
                            true
                        }
                    }
                }
        )
        val elapsedLabel = str("time_elapsed")
        val remainingLabel = str("time_remaining")
        val totalLabel = str("time_total")

        val elapsedDisplay = TimeFormat.formatTime(shownPositionMs)
        val remainingDisplay = if (!live) "−${TimeFormat.formatTime(remainingMs)}" else str("live_stream")
        val totalDisplay = when {
            !live -> TimeFormat.formatTime(duration)
            state.playbackState == Player.STATE_READY -> str("live_stream")
            else -> "--:--"
        }

        val elapsedTalkBack = "$elapsedLabel: ${TimeFormat.spokenDuration(shownPositionMs, lang)}"
        val remainingTalkBack = if (!live) {
            TimeFormat.spokenRemaining(remainingMs, lang)
        } else {
            str("live_stream")
        }
        val totalTalkBack = if (!live) {
            "$totalLabel: ${TimeFormat.spokenDuration(duration, lang)}"
        } else {
            str("live_stream")
        }

        val stackTimes = LocalDensity.current.fontScale >= 1.85f || LocalConfiguration.current.screenWidthDp < 320
        if (stackTimes) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TimeMetricRow(
                    caption = elapsedLabel,
                    value = elapsedDisplay,
                    spoken = elapsedTalkBack,
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                TimeMetricRow(
                    caption = remainingLabel,
                    value = remainingDisplay,
                    spoken = remainingTalkBack,
                    valueColor = MaterialTheme.colorScheme.primary
                )
                TimeMetricRow(
                    caption = totalLabel,
                    value = totalDisplay,
                    spoken = totalTalkBack,
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeMetricColumn(
                    caption = elapsedLabel,
                    value = elapsedDisplay,
                    spoken = elapsedTalkBack,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    alignment = Alignment.Start,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                TimeMetricColumn(
                    caption = remainingLabel,
                    value = remainingDisplay,
                    spoken = remainingTalkBack,
                    valueColor = MaterialTheme.colorScheme.primary,
                    alignment = Alignment.CenterHorizontally,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                TimeMetricColumn(
                    caption = totalLabel,
                    value = totalDisplay,
                    spoken = totalTalkBack,
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    alignment = Alignment.End,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun TimeMetricColumn(
    caption: String,
    value: String,
    spoken: String,
    valueColor: Color,
    alignment: Alignment.Horizontal,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = alignment
    ) {
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TimeMetricRow(
    caption: String,
    value: String,
    spoken: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Unified 5-button transport bar with fixed physical Left-to-Right order even
 * under Arabic RTL: Previous | Rewind | Play/Pause | Forward | Next.
 */
@Composable
private fun TransportControlsBar(
    state: PlayerUiState,
    stepSec: Int,
    vm: PlayerViewModel
) {
    val previousLabel = str("previous")
    val rewindLabel = rewindStepLabel(stepSec)
    val playPauseLabel = if (state.isPlaying) str("pause") else str("play")
    val forwardLabel = forwardStepLabel(stepSec)
    val nextLabel = str("next")

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaybackIconButton(
                icon = AppIcons.Previous,
                description = previousLabel,
                onClick = { vm.previous() }
            )
            PlaybackIconButton(
                icon = AppIcons.Rewind,
                description = rewindLabel,
                onClick = { vm.seekBySeconds(stepSec, false) }
            )
            PlaybackIconButton(
                icon = if (state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                description = playPauseLabel,
                stateDescription = if (state.isPlaying) str("state_playing") else str("state_paused"),
                onClick = { vm.togglePlayPause() },
                primary = true
            )
            PlaybackIconButton(
                icon = AppIcons.Forward,
                description = forwardLabel,
                onClick = { vm.seekBySeconds(stepSec, true) }
            )
            PlaybackIconButton(
                icon = AppIcons.Next,
                description = nextLabel,
                onClick = { vm.next() }
            )
        }
    }
}

@Composable
private fun SpeedAndSeekComboRow(
    speed: Float,
    stepSec: Int,
    onSpeedSelected: (Float) -> Unit,
    onSeekStepSelected: (Int) -> Unit,
    onCustomStep: () -> Unit
) {
    var speedExpanded by remember { mutableStateOf(false) }
    var seekExpanded by remember { mutableStateOf(false) }

    val speedTitle = str("playback_speed")
    val speedValue = TimeFormat.formatSpeed(speed)
    val seekTitle = str("seek_interval")
    val seekValue = quickSkipLabel(stepSec)
    val stack = LocalDensity.current.fontScale >= 1.5f || LocalConfiguration.current.screenWidthDp < 340

    @Composable
    fun SpeedCombo(modifier: Modifier) {
        Box(modifier = modifier) {
            ComboBoxSelector(
                title = speedTitle,
                value = speedValue,
                onClick = { speedExpanded = true },
                modifier = Modifier.fillMaxHeight()
            )
            DropdownMenu(
                expanded = speedExpanded,
                onDismissRequest = { speedExpanded = false }
            ) {
                SPEED_PRESETS.forEach { option ->
                    val label = TimeFormat.formatSpeed(option)
                    val isSelected = abs(speed - option) < 0.01f
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        modifier = Modifier.semantics { selected = isSelected },
                        onClick = {
                            speedExpanded = false
                            onSpeedSelected(option)
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun SeekCombo(modifier: Modifier) {
        Box(modifier = modifier) {
            ComboBoxSelector(
                title = seekTitle,
                value = seekValue,
                onClick = { seekExpanded = true },
                modifier = Modifier.fillMaxHeight()
            )
            DropdownMenu(
                expanded = seekExpanded,
                onDismissRequest = { seekExpanded = false }
            ) {
                SEEK_STEP_PRESETS.forEach { seconds ->
                    val label = quickSkipLabel(seconds)
                    val isSelected = stepSec == seconds
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        modifier = Modifier.semantics { selected = isSelected },
                        onClick = {
                            seekExpanded = false
                            onSeekStepSelected(seconds)
                        }
                    )
                }
                val isCustom = stepSec !in SEEK_STEP_PRESETS
                DropdownMenuItem(
                    text = {
                        Text(
                            str("seek_step_custom"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    trailingIcon = if (isCustom) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    modifier = Modifier.semantics { selected = isCustom },
                    onClick = {
                        seekExpanded = false
                        onCustomStep()
                    }
                )
            }
        }
    }

    if (stack) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpeedCombo(Modifier.fillMaxWidth())
            SeekCombo(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeedCombo(Modifier.weight(1f).fillMaxHeight())
            SeekCombo(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun ComboBoxSelector(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickAction = hapticClick(onClick)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .accessibleClick(
                label = "$title: $value",
                action = clickAction,
                role = Role.DropdownList
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VolumeRow(
    state: PlayerUiState,
    vm: PlayerViewModel,
    showMute: Boolean
) {
    val volumePercent = (state.volume * 100f).roundToInt().coerceIn(0, 100)
    val snapped = (volumePercent / 5) * 5
    val label = percentLabel(snapped)
    val volumeLabel = str("volume")
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = volumeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMute) {
                SmallIconButton(
                    icon = if (state.volume <= 0.001f) AppIcons.VolumeOff else AppIcons.Volume,
                    description = if (state.volume <= 0.001f) str("unmute") else str("mute"),
                    onClick = { vm.toggleMute() }
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (state.volume <= 0.001f) AppIcons.VolumeOff else AppIcons.Volume,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Slider(
                value = snapped.toFloat(),
                onValueChange = { vm.setVolume((it.roundToInt() / 5 * 5) / 100f) },
                valueRange = 0f..100f,
                steps = 19,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {
                        contentDescription = "$volumeLabel: $label"
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            snapped.toFloat(),
                            0f..100f,
                            19
                        )
                        setProgress { requestedValue ->
                            val percent = requestedValue.coerceIn(0f, 100f).roundToInt()
                            vm.setVolume((percent / 5 * 5) / 100f)
                            true
                        }
                    }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackErrorCard(state: PlayerUiState, vm: PlayerViewModel) {
    val key = state.errorKey ?: return
    SurfaceCard(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(
            str("playback_error"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(str(key), style = MaterialTheme.typography.bodyMedium)
        if (!state.errorDetail.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                state.errorDetail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            if (state.hasMedia) {
                Button(
                    onClick = { vm.retryPlayback() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(str("retry")) }
            }
            TextButton(
                onClick = { vm.clearError() },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(str("close")) }
        }
    }
}
