package com.msmedia.player.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Single source of truth for every user preference.
 *
 * All fields live in one serialisable object which is persisted as JSON inside
 * SharedPreferences.  Writes are debounced so dragging a slider never blocks
 * the UI thread or wears out flash storage.
 */
class SettingsRepository(
    context: Context,
    private val scope: CoroutineScope
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val value: AppSettings get() = _state.value

    private var saveJob: Job? = null
    private val operationCounter = java.util.concurrent.atomic.AtomicLong(0L)

    private fun load(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            val loaded = json.decodeFromString<AppSettings>(raw)
            val dedupedHistory = loaded.history.distinctBy { it.uri }
            val migratedOps = if (loaded.historyOperations.isEmpty() && dedupedHistory.isNotEmpty()) {
                dedupedHistory.mapIndexed { idx, entry ->
                    val ts = entry.lastPlayedAt.takeIf { it > 0L } ?: entry.firstPlayedAt
                    HistoryOperation(
                        id = "migrated_${ts}_$idx",
                        uri = entry.uri,
                        title = entry.title,
                        itemType = HistoryItemTypes.infer(entry.toMediaRef(), entry.isVideo),
                        mimeType = entry.mimeType,
                        isVideo = entry.isVideo,
                        isNetwork = entry.isNetwork,
                        isYouTube = entry.isYouTube,
                        sourceUrl = entry.sourceUrl,
                        durationMs = entry.durationMs,
                        openedAt = ts
                    )
                }.sortedByDescending { it.openedAt }
            } else {
                loaded.historyOperations.sortedByDescending { it.openedAt }
            }
            loaded.copy(
                history = dedupedHistory,
                historyOperations = migratedOps,
                incompleteItems = loaded.incompleteItems.distinctBy { it.uri }
                    .sortedByDescending { it.updatedAt }
            )
        } catch (_: Throwable) {
            AppSettings()
        }
    }

    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        var result: AppSettings? = null
        _state.update { current ->
            transform(current).also { result = it }
        }
        scheduleSave()
        return result ?: _state.value
    }

    fun set(settings: AppSettings) {
        _state.value = settings
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch(Dispatchers.IO) {
            delay(300)
            persist()
        }
    }

    fun persistNow() {
        saveJob?.cancel()
        saveJob = null
        persist()
    }

    private fun persist() {
        try {
            prefs.edit()
                .putString(KEY_SETTINGS, json.encodeToString(_state.value))
                .apply()
        } catch (_: Throwable) {
            // Never crash because of a corrupt preference.
        }
    }

    // ------------------------------------------------------------------
    // Convenience helpers used across the app
    // ------------------------------------------------------------------

    fun addRecentFile(ref: MediaRef) {
        if (ref.uri.isBlank()) return
        update { s ->
            val list = (listOf(ref) + s.recentFiles.filterNot { it.uri == ref.uri })
                .take(MAX_RECENT_FILES)
            s.copy(recentFiles = list)
        }
    }

    fun addRecentUrl(url: String) {
        if (url.isBlank()) return
        update { s ->
            val list = (listOf(url) + s.recentUrls.filterNot { it == url })
                .take(MAX_RECENT_URLS)
            s.copy(recentUrls = list)
        }
    }

    fun removeRecentFile(uri: String) {
        update { s -> s.copy(recentFiles = s.recentFiles.filterNot { it.uri == uri }) }
    }

    fun removeRecentUrl(url: String) {
        update { s -> s.copy(recentUrls = s.recentUrls.filterNot { it == url }) }
    }

    fun clearRecents() {
        update { s -> s.copy(recentFiles = emptyList(), recentUrls = emptyList()) }
    }

    /**
     * Registers that the user opened [ref].  Repeated opens bump the play count
     * but never reset the accumulated listening time.
     */
    fun touchHistory(ref: MediaRef, isVideo: Boolean, durationMs: Long = 0L, positionMs: Long = -1L) {
        updateHistory(
            ref = ref,
            isVideo = isVideo,
            durationMs = durationMs,
            listenedDeltaMs = 0L,
            positionMs = positionMs,
            incrementPlayCount = true
        )
    }

    /** Adds real playback time (media-time delta, not wall-clock) to history. */
    fun recordPlayback(
        ref: MediaRef,
        isVideo: Boolean,
        durationMs: Long,
        listenedDeltaMs: Long,
        positionMs: Long
    ) {
        if (listenedDeltaMs <= 0L) return
        updateHistory(
            ref = ref,
            isVideo = isVideo,
            durationMs = durationMs,
            listenedDeltaMs = listenedDeltaMs,
            positionMs = positionMs,
            incrementPlayCount = false
        )
    }

    private fun updateHistory(
        ref: MediaRef,
        isVideo: Boolean,
        durationMs: Long,
        listenedDeltaMs: Long,
        positionMs: Long,
        incrementPlayCount: Boolean
    ) {
        if (ref.uri.isBlank()) return
        val now = System.currentTimeMillis()
        update { s ->
            val existing = s.history.firstOrNull { it.uri == ref.uri }
            val resolvedPosition = if (positionMs >= 0L) {
                positionMs
            } else {
                existing?.lastPositionMs ?: 0L
            }
            val entry = HistoryEntry(
                uri = ref.uri,
                title = ref.displayTitle,
                mimeType = ref.mimeType,
                isVideo = isVideo || existing?.isVideo == true,
                isNetwork = ref.isNetwork,
                isYouTube = ref.isYouTube,
                sourceUrl = ref.sourceUrl,
                durationMs = maxOf(existing?.durationMs ?: 0L, durationMs, ref.durationMs),
                listenedMs = (existing?.listenedMs ?: 0L) + listenedDeltaMs.coerceAtLeast(0L),
                lastPositionMs = resolvedPosition.coerceAtLeast(0L),
                firstPlayedAt = existing?.firstPlayedAt?.takeIf { it > 0L } ?: now,
                lastPlayedAt = now,
                playCount = if (incrementPlayCount) {
                    (existing?.playCount ?: 0) + 1
                } else {
                    existing?.playCount ?: 1
                }
            )
            val history = (listOf(entry) + s.history.filterNot { it.uri == ref.uri })
                .take(MAX_HISTORY_ENTRIES)
            s.copy(history = history)
        }
    }

    fun removeHistoryEntry(uri: String) {
        update { s ->
            s.copy(
                history = s.history.filterNot { it.uri == uri },
                historyOperations = s.historyOperations.filterNot { it.uri == uri }
            )
        }
    }

    fun clearHistory() {
        update { s ->
            s.copy(
                history = emptyList(),
                historyOperations = emptyList()
            )
        }
        persistNow()
    }

    /**
     * Records a brand-new, independent operation in [AppSettings.historyOperations].
     * Never merges or overwrites prior opens of the same file, folder, or URL.
     */
    fun recordHistoryOperation(
        uri: String,
        title: String,
        itemType: String,
        mimeType: String = "",
        isVideo: Boolean = false,
        isNetwork: Boolean = false,
        isYouTube: Boolean = false,
        sourceUrl: String = "",
        durationMs: Long = 0L,
        openedAt: Long = System.currentTimeMillis()
    ): HistoryOperation? {
        if (uri.isBlank()) return null
        val seq = operationCounter.incrementAndGet()
        val op = HistoryOperation(
            id = "op_${openedAt}_$seq",
            uri = uri,
            title = title.ifBlank { uri.substringAfterLast('/').ifBlank { uri } },
            itemType = itemType,
            mimeType = mimeType,
            isVideo = isVideo,
            isNetwork = isNetwork,
            isYouTube = isYouTube,
            sourceUrl = sourceUrl,
            durationMs = durationMs.coerceAtLeast(0L),
            openedAt = openedAt
        )
        update { s ->
            s.copy(
                historyOperations = HistoryOperationsLogic.recordOperation(
                    current = s.historyOperations,
                    operation = op,
                    maxEntries = MAX_HISTORY_OPERATIONS
                )
            )
        }
        persistNow()
        return op
    }

    fun removeHistoryOperation(operationId: String) {
        if (operationId.isBlank()) return
        update { s ->
            s.copy(historyOperations = s.historyOperations.filterNot { it.id == operationId })
        }
        persistNow()
    }

    // ------------------------------------------------------------------
    // Incomplete content tracking (strictly state-driven, independent of History)
    // ------------------------------------------------------------------

    fun markMediaIncomplete(
        ref: MediaRef,
        isVideo: Boolean,
        durationMs: Long = 0L,
        positionMs: Long = 0L
    ) {
        if (ref.uri.isBlank()) return
        val now = System.currentTimeMillis()
        val item = IncompleteMediaItem(
            uri = ref.uri,
            title = ref.displayTitle,
            itemType = HistoryItemTypes.infer(ref, isVideo),
            mimeType = ref.mimeType,
            isVideo = isVideo,
            isNetwork = ref.isNetwork,
            isYouTube = ref.isYouTube,
            sourceUrl = ref.sourceUrl,
            durationMs = maxOf(durationMs, ref.durationMs).coerceAtLeast(0L),
            lastPositionMs = positionMs.coerceAtLeast(0L),
            startedAt = now,
            updatedAt = now
        )
        update { s ->
            s.copy(
                incompleteItems = IncompleteMediaLogic.markStarted(
                    current = s.incompleteItems,
                    item = item,
                    maxEntries = MAX_INCOMPLETE_ITEMS
                )
            )
        }
    }

    /**
     * Called when playback actually completes (e.g. Player.STATE_ENDED or
     * natural auto-advance). Removes the item from incomplete content without
     * altering the operations history log.
     */
    fun markMediaCompleted(uri: String) {
        if (uri.isBlank()) return
        update { s ->
            val updatedResume = s.resumePositions.toMutableMap().apply { put(uri, 0L) }
            s.copy(
                incompleteItems = IncompleteMediaLogic.markCompleted(s.incompleteItems, uri),
                resumePositions = updatedResume
            )
        }
        persistNow()
    }

    fun removeIncompleteItem(uri: String) {
        if (uri.isBlank()) return
        update { s ->
            s.copy(incompleteItems = IncompleteMediaLogic.markCompleted(s.incompleteItems, uri))
        }
        persistNow()
    }

    fun clearIncompleteItems() {
        update { s -> s.copy(incompleteItems = emptyList()) }
        persistNow()
    }

    fun saveSession(items: List<MediaRef>, index: Int, positionMs: Long) {
        update { s ->
            s.copy(lastSession = SessionState(items = items.take(300), index = index, positionMs = positionMs))
        }
    }

    fun saveResumePosition(uri: String, positionMs: Long) {
        if (uri.isBlank()) return
        update { s ->
            val map = s.resumePositions.toMutableMap()
            map[uri] = positionMs.coerceAtLeast(0L)
            while (map.size > MAX_RESUME_ENTRIES) {
                map.remove(map.keys.first())
            }
            s.copy(resumePositions = map)
        }
    }

    fun resumePosition(uri: String): Long = value.resumePositions[uri] ?: 0L

    fun bookmarksFor(uri: String): List<Bookmark> = value.bookmarks[uri].orEmpty()

    fun addBookmark(uri: String, title: String, positionMs: Long): Bookmark {
        val bookmark = Bookmark(
            id = "bm_${System.currentTimeMillis()}_${(0..999).random()}",
            name = title,
            positionMs = positionMs.coerceAtLeast(0L),
            createdAt = System.currentTimeMillis()
        )
        update { s ->
            val list = (s.bookmarks[uri].orEmpty() + bookmark).sortedBy { it.positionMs }
            s.copy(bookmarks = s.bookmarks + (uri to list))
        }
        return bookmark
    }

    fun renameBookmark(uri: String, id: String, newName: String) {
        update { s ->
            val list = s.bookmarks[uri].orEmpty().map {
                if (it.id == id) it.copy(name = newName) else it
            }
            s.copy(bookmarks = s.bookmarks + (uri to list))
        }
    }

    fun deleteBookmark(uri: String, id: String) {
        update { s ->
            val list = s.bookmarks[uri].orEmpty().filterNot { it.id == id }
            s.copy(bookmarks = s.bookmarks + (uri to list))
        }
    }

    fun createPlaylist(name: String, items: List<MediaRef> = emptyList()) {
        val clean = name.trim()
        if (clean.isBlank()) return
        update { s -> s.copy(namedPlaylists = s.namedPlaylists + (clean to items)) }
    }

    fun renamePlaylist(oldName: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank() || oldName == clean) return
        update { s ->
            val items = s.namedPlaylists[oldName] ?: return@update s
            val map = s.namedPlaylists.toMutableMap()
            map.remove(oldName)
            map[clean] = items
            s.copy(namedPlaylists = map)
        }
    }

    fun deletePlaylist(name: String) {
        update { s ->
            s.copy(namedPlaylists = s.namedPlaylists - name)
        }
    }

    fun setPlaylistItems(name: String, items: List<MediaRef>) {
        update { s -> s.copy(namedPlaylists = s.namedPlaylists + (name to items)) }
    }

    fun addToPlaylist(name: String, items: List<MediaRef>) {
        update { s ->
            val old = s.namedPlaylists[name].orEmpty()
            val merged = old + items.filterNot { new -> old.any { it.uri == new.uri } }
            s.copy(namedPlaylists = s.namedPlaylists + (name to merged))
        }
    }

    // ------------------------------------------------------------------
    // Favorites and smart playlists
    // ------------------------------------------------------------------

    fun isFavorite(uri: String): Boolean =
        uri.isNotBlank() && value.favorites.any { it.uri == uri }

    /**
     * Adds [ref] to the favorites, or removes it when it is already there.
     * Returns the new favorite state.
     */
    fun toggleFavorite(ref: MediaRef): Boolean {
        if (ref.uri.isBlank()) return false
        var favorite = false
        update { s ->
            val existing = s.favorites.any { it.uri == ref.uri }
            favorite = !existing
            val favorites = if (existing) {
                s.favorites.filterNot { it.uri == ref.uri }
            } else {
                listOf(ref.copy(addedAt = System.currentTimeMillis())) +
                    s.favorites.filterNot { it.uri == ref.uri }
            }
            s.copy(favorites = favorites.take(MAX_FAVORITES))
        }
        return favorite
    }

    fun smartPlaylist(kind: String): List<MediaRef> = SmartPlaylistBuilder.items(value, kind)

    fun resetAll() {
        _state.value = AppSettings()
        persist()
    }

    companion object {
        const val PREFS_NAME = "msmp_settings"
        const val KEY_SETTINGS = "app_settings_json"
        const val MAX_RECENT_FILES = 40
        const val MAX_RECENT_URLS = 20
        const val MAX_RESUME_ENTRIES = 200
        const val MAX_HISTORY_ENTRIES = 500
        const val MAX_HISTORY_OPERATIONS = 1000
        const val MAX_INCOMPLETE_ITEMS = 200
        const val MAX_FAVORITES = 300
    }
}
