package com.msmedia.player

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.data.AppSettings
import com.msmedia.player.i18n.I18n
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.subtitles.SubtitleExportFormat
import com.msmedia.player.subtitles.SubtitleExporter
import com.msmedia.player.ui.AppActions
import com.msmedia.player.ui.AppRoot
import com.msmedia.player.ui.Tabs

/**
 * Single activity host.  It owns the document pickers, picture-in-picture and
 * window chrome; every other feature lives in Compose screens backed by
 * [PlayerViewModel] and [com.msmedia.player.playback.PlaybackService].
 */
class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()
    private val app: MsMediaApp get() = application as MsMediaApp

    private var backStack by mutableStateOf(listOf(Tabs.HOME))
    private val selectedTab: Int get() = backStack.lastOrNull() ?: Tabs.HOME
    private var fullscreenEnabled by mutableStateOf(false)
    private var pipMode by mutableStateOf(false)
    private var initialSearchModeYouTube by mutableStateOf(false)

    private fun navigateTo(tab: Int) {
        if (tab != Tabs.PLAYER && fullscreenEnabled) {
            setFullscreenMode(false)
        }
        if (tab != Tabs.SEARCH) {
            initialSearchModeYouTube = false
        }
        if (tab == Tabs.HOME) {
            backStack = listOf(Tabs.HOME)
            return
        }
        if (selectedTab == tab) return
        backStack = backStack.filterNot { it == tab } + tab
    }

    private fun navigateBack() {
        if (fullscreenEnabled) {
            setFullscreenMode(false)
            return
        }
        initialSearchModeYouTube = false
        backStack = if (backStack.size > 1) {
            backStack.dropLast(1)
        } else {
            listOf(Tabs.HOME)
        }
    }

    private var pendingSubtitleFormat: SubtitleExportFormat? = null
    private var pendingExportKind: Int = EXPORT_NONE
    private var pendingPlaylistTarget: String? = null

    private val createDocumentLauncher =
        registerForActivityResult(CreateDocumentWithMime()) { uri -> handleCreatedDocument(uri) }

    private val openMediaLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isEmpty()) return@registerForActivityResult
            uris.forEach(::takeReadPermission)
            navigateTo(Tabs.PLAYER)
            viewModel.openPickedUris(uris)
        }

    private val openPlaylistMediaLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            val target = pendingPlaylistTarget
            pendingPlaylistTarget = null
            if (uris.isEmpty() || target.isNullOrBlank()) return@registerForActivityResult
            uris.forEach(::takeReadPermission)
            viewModel.addPickedUrisToPlaylist(target, uris)
        }

    private val openFolderLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) return@registerForActivityResult
            navigateTo(Tabs.PLAYER)
            viewModel.openFolder(uri)
        }

    private val openSubtitleLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                takeReadPermission(uri)
                viewModel.loadSubtitle(uri)
            }
        }

    private val openM3uLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                takeReadPermission(uri)
                navigateTo(Tabs.PLAYER)
                viewModel.importM3u(uri)
            }
        }

    private val openBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                takeReadPermission(uri)
                viewModel.importBackup(uri)
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val mediaPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            viewModel.refreshMediaLibrary()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermissionIfNeeded()
        requestMediaPermissionIfNeeded()
        handleIntent(intent)

        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val strings = remember(settings.language) {
                I18n.load(applicationContext, settings.language)
            }
            val actions = remember {
                buildActions()
            }
            AppRoot(
                vm = viewModel,
                settings = settings,
                strings = strings,
                actions = actions,
                selectedTab = selectedTab,
                onTabSelected = ::navigateTo,
                onNavigateBack = ::navigateBack,
                fullscreen = fullscreenEnabled,
                pipMode = pipMode,
                startSearchOnYouTube = initialSearchModeYouTube
            )
        }
    }

    private fun buildActions(): AppActions = AppActions(
        pickMedia = {
            openMediaLauncher.launch(
                arrayOf(
                    "video/*",
                    "audio/*",
                    "application/ogg",
                    "application/octet-stream"
                )
            )
        },
        pickMediaForPlaylist = { playlistName ->
            pendingPlaylistTarget = playlistName
            openPlaylistMediaLauncher.launch(
                arrayOf(
                    "video/*",
                    "audio/*",
                    "application/ogg",
                    "application/octet-stream"
                )
            )
        },
        pickFolder = { openFolderLauncher.launch(null) },
        pickSubtitle = {
            openSubtitleLauncher.launch(
                arrayOf(
                    "application/x-subrip",
                    "text/vtt",
                    "text/plain",
                    "application/octet-stream"
                )
            )
        },
        pickM3u = {
            openM3uLauncher.launch(
                arrayOf(
                    "audio/x-mpegurl",
                    "audio/mpegurl",
                    "application/x-mpegurl",
                    "application/vnd.apple.mpegurl",
                    "text/plain",
                    "application/octet-stream"
                )
            )
        },
        exportSubtitle = { format, name ->
            pendingSubtitleFormat = format
            pendingExportKind = EXPORT_SUBTITLE
            val suggested = SubtitleExporter.suggestedName(name.ifBlank { "subtitles" }, format)
            createDocumentLauncher.launch(format.mimeType to suggested)
        },
        exportM3u = { name ->
            pendingExportKind = EXPORT_M3U
            val clean = name.trim().ifBlank { "M S Media Player" }
                .removeSuffix(".m3u").removeSuffix(".m3u8")
            createDocumentLauncher.launch("audio/x-mpegurl" to "$clean.m3u")
        },
        exportBackup = {
            pendingExportKind = EXPORT_BACKUP
            createDocumentLauncher.launch(
                "application/json" to "msmedia-player-backup.json"
            )
        },
        importBackup = {
            openBackupLauncher.launch(
                arrayOf("application/json", "text/plain", "application/octet-stream")
            )
        },
        exportHistoryCsv = {
            pendingExportKind = EXPORT_HISTORY_CSV
            createDocumentLauncher.launch("text/csv" to "msmedia-history.csv")
        },
        openPermissions = { openAppSettings() },
        requestMediaPermission = { requestMediaPermissionIfNeeded(forceFullAccess = true) },
        shareText = { text ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text)
            try {
                startActivity(Intent.createChooser(send, null))
            } catch (_: Throwable) {
            }
        },
        openExternalUrl = { url ->
            try {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Throwable) {
            }
        },
        enterPip = { enterPip() },
        requestTab = { navigateTo(it) },
        openYouTubeSearch = {
            initialSearchModeYouTube = true
            navigateTo(Tabs.SEARCH)
        },
        navigateBack = { navigateBack() },
        setFullscreen = { setFullscreenMode(it) },
        toggleOrientation = { toggleScreenOrientation() }
    )

    private fun handleCreatedDocument(uri: Uri?) {
        val kind = pendingExportKind
        val format = pendingSubtitleFormat
        pendingExportKind = EXPORT_NONE
        pendingSubtitleFormat = null
        if (uri == null) return
        when (kind) {
            EXPORT_SUBTITLE -> format?.let { viewModel.exportSubtitles(uri, it) }
            EXPORT_M3U -> viewModel.exportM3u(uri)
            EXPORT_BACKUP -> viewModel.exportBackup(uri)
            EXPORT_HISTORY_CSV -> viewModel.exportHistoryCsv(uri)
        }
    }

    // ------------------------------------------------------------------
    // Window / picture in picture
    // ------------------------------------------------------------------

    private fun isLargeScreen(): Boolean =
        resources.configuration.smallestScreenWidthDp >= 600

    private fun applyRequestedOrientation(orientation: Int) {
        // Android 16/17 (API 36/37) ignores orientation locks on large screens (sw >= 600dp);
        // keep adaptive orientation on tablets/foldables while allowing landscape fullscreen on phones.
        if (isLargeScreen() && orientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) return
        runCatching {
            requestedOrientation = orientation
        }
    }

    private fun setFullscreenMode(enabled: Boolean) {
        fullscreenEnabled = enabled
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            val state = viewModel.state.value
            val isPortraitVideo = state.videoHeight > 0 && state.videoWidth > 0 &&
                state.videoHeight > state.videoWidth
            if (!isPortraitVideo &&
                resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
            ) {
                applyRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
            }
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            applyRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        }
    }

    private fun toggleScreenOrientation() {
        val next = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        applyRequestedOrientation(next)
    }

    private fun enterPip() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) return
        // Picture-in-picture is a video-only feature.
        val state = viewModel.state.value
        if (!state.showVideoControls) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ratio = if (state.videoWidth > 0 && state.videoHeight > 0) {
                    val raw = state.videoWidth.toFloat() / state.videoHeight.toFloat()
                    when {
                        raw > 2.35f -> Rational(235, 100)
                        raw < 0.45f -> Rational(45, 100)
                        else -> Rational(state.videoWidth, state.videoHeight)
                    }
                } else {
                    Rational(16, 9)
                }
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(ratio)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                enterPictureInPictureMode()
            }
        } catch (_: Throwable) {
            // Device policy or a missing feature can reject PiP; ignore.
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode)
        pipMode = isInPictureInPictureMode
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipMode = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val settings = app.settings.value
        val state = viewModel.state.value
        if (!pipMode && settings.autoPip && selectedTab == Tabs.PLAYER &&
            state.showVideoControls && state.isPlaying
        ) {
            enterPip()
        }
    }

    override fun onStop() {
        viewModel.saveNow()
        super.onStop()
    }

    // ------------------------------------------------------------------
    // Intents
    // ------------------------------------------------------------------

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                when (data.scheme?.lowercase()) {
                    "content", "file", "android.resource" -> {
                        navigateTo(Tabs.PLAYER)
                        viewModel.openPickedUris(listOf(data))
                    }
                    "http", "https", "rtsp", "rtmp", "rtmps" -> {
                        navigateTo(Tabs.PLAYER)
                        viewModel.openUrl(data.toString(), "")
                    }
                    else -> Unit
                }
            }

            Intent.ACTION_SEND -> {
                val stream = parcelableStream(intent)
                if (stream != null) {
                    navigateTo(Tabs.PLAYER)
                    viewModel.openPickedUris(listOf(stream))
                    return
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!text.isNullOrBlank()) openSharedText(text)
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val streams = parcelableStreamList(intent)
                if (!streams.isNullOrEmpty()) {
                    navigateTo(Tabs.PLAYER)
                    viewModel.openPickedUris(streams)
                    return
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!text.isNullOrBlank()) openSharedText(text)
            }
        }
    }

    private fun openSharedText(text: String) {
        val url = firstUrl(text) ?: text.trim().takeIf {
            it.contains("youtu.be") || it.contains("youtube.com")
        }
        if (url.isNullOrBlank()) return
        navigateTo(Tabs.PLAYER)
        viewModel.openUrl(url, "")
    }

    private fun firstUrl(text: String): String? {
        val match = URL_REGEX.find(text) ?: return null
        return match.value.trimEnd('.', ',', ')', ']', '}', '\'', '"', '،', '؛')
    }

    @Suppress("DEPRECATION")
    private fun parcelableStream(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun parcelableStreamList(intent: Intent): List<Uri> {
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }
        return list.orEmpty()
    }

    private fun takeReadPermission(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestMediaPermissionIfNeeded(forceFullAccess: Boolean = false) {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasFullVideo = ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            val hasPartialVisual = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) == PackageManager.PERMISSION_GRANTED
            val hasAudio = ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            buildList {
                if (!hasFullVideo && (forceFullAccess || !hasPartialVisual)) {
                    add(Manifest.permission.READ_MEDIA_VIDEO)
                }
                if (!hasAudio) {
                    add(Manifest.permission.READ_MEDIA_AUDIO)
                }
            }
        } else {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                emptyList()
            }
        }
        if (permissions.isNotEmpty()) {
            mediaPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    /** Opens the system app settings screen so permissions can be reviewed. */
    private fun openAppSettings() {
        try {
            startActivity(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val EXPORT_NONE = 0
        const val EXPORT_SUBTITLE = 1
        const val EXPORT_M3U = 2
        const val EXPORT_BACKUP = 3
        const val EXPORT_HISTORY_CSV = 4

        val URL_REGEX = Regex("https?://[^\\s<>\"]+")
    }
}

/** CreateDocument with both a MIME type and a suggested name decided at runtime. */
private class CreateDocumentWithMime :
    ActivityResultContract<Pair<String, String>, Uri?>() {

    override fun createIntent(context: Context, input: Pair<String, String>): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.first)
            .putExtra(Intent.EXTRA_TITLE, input.second)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}
