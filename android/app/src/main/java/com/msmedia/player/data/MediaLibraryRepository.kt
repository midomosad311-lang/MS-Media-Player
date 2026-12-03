package com.msmedia.player.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

data class DeviceMediaItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val folder: String = "",
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val isVideo: Boolean = false,
    val width: Int = 0,
    val height: Int = 0
) {
    fun toMediaRef(): MediaRef = MediaRef(
        uri = uri,
        title = title,
        mimeType = mimeType,
        durationMs = durationMs,
        isNetwork = false,
        isYouTube = false,
        addedAt = dateAddedSec * 1000L
    )
}

enum class LibrarySortOrder {
    DATE_ADDED,
    TITLE,
    DURATION,
    ARTIST
}

data class MediaLibraryState(
    val loading: Boolean = false,
    val loadedOnce: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val hasVideoPermission: Boolean = false,
    val audioItems: List<DeviceMediaItem> = emptyList(),
    val videoItems: List<DeviceMediaItem> = emptyList(),
    val errorMessage: String? = null
) {
    val hasAnyPermission: Boolean get() = hasAudioPermission || hasVideoPermission
    val allItems: List<DeviceMediaItem> get() = videoItems + audioItems
}

/**
 * Pure, deterministic filtering, sorting, and folder grouping helpers for
 * [DeviceMediaItem] collections so library behavior is fast and unit-testable.
 */
object MediaLibraryFilter {

    fun filterAndSort(
        items: List<DeviceMediaItem>,
        query: String = "",
        sortOrder: LibrarySortOrder = LibrarySortOrder.DATE_ADDED,
        folderFilter: String? = null
    ): List<DeviceMediaItem> {
        val cleanQuery = query.trim()
        val filtered = items.asSequence()
            .filter { item ->
                folderFilter.isNullOrBlank() || item.folder.equals(folderFilter, ignoreCase = true)
            }
            .filter { item ->
                if (cleanQuery.isBlank()) {
                    true
                } else {
                    item.title.contains(cleanQuery, ignoreCase = true) ||
                        item.artist.contains(cleanQuery, ignoreCase = true) ||
                        item.album.contains(cleanQuery, ignoreCase = true) ||
                        item.folder.contains(cleanQuery, ignoreCase = true)
                }
            }
            .toList()

        return when (sortOrder) {
            LibrarySortOrder.TITLE -> filtered.sortedBy { it.title.lowercase(Locale.getDefault()) }
            LibrarySortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
            LibrarySortOrder.ARTIST -> filtered.sortedWith(
                compareBy<DeviceMediaItem> {
                    it.artist.ifBlank { "zzzz" }.lowercase(Locale.getDefault())
                }.thenBy { it.title.lowercase(Locale.getDefault()) }
            )
            LibrarySortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
        }
    }

    fun groupByFolder(items: List<DeviceMediaItem>): List<Pair<String, List<DeviceMediaItem>>> {
        return items
            .groupBy { it.folder.ifBlank { "Device" } }
            .entries
            .sortedBy { it.key.lowercase(Locale.getDefault()) }
            .map { it.key to it.value }
    }
}

/**
 * Asynchronous, cached Android [MediaStore] repository for local Audio and
 * Video discovery. Runs strictly off the main thread and avoids redundant
 * rescans unless explicitly refreshed or permissions change.
 */
class MediaLibraryRepository(private val appContext: Context) {

    private val _state = MutableStateFlow(MediaLibraryState())
    val state: StateFlow<MediaLibraryState> = _state.asStateFlow()

    fun hasAudioPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun hasVideoPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            isGranted(Manifest.permission.READ_MEDIA_VIDEO) ||
                isGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    suspend fun ensureLoaded() {
        val current = _state.value
        val audioOk = hasAudioPermission()
        val videoOk = hasVideoPermission()
        if (current.loading) return
        if (current.loadedOnce &&
            current.hasAudioPermission == audioOk &&
            current.hasVideoPermission == videoOk
        ) {
            return
        }
        refresh()
    }

    suspend fun refresh() {
        val audioOk = hasAudioPermission()
        val videoOk = hasVideoPermission()
        _state.value = _state.value.copy(
            loading = true,
            hasAudioPermission = audioOk,
            hasVideoPermission = videoOk,
            errorMessage = null
        )
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val audio = if (audioOk) queryAudio() else emptyList()
                val video = if (videoOk) queryVideo() else emptyList()
                audio to video
            }
        }
        result.onSuccess { (audio, video) ->
            _state.value = MediaLibraryState(
                loading = false,
                loadedOnce = true,
                hasAudioPermission = audioOk,
                hasVideoPermission = videoOk,
                audioItems = audio,
                videoItems = video,
                errorMessage = null
            )
        }.onFailure { err ->
            _state.value = _state.value.copy(
                loading = false,
                loadedOnce = true,
                errorMessage = err.localizedMessage ?: "Failed to scan media library"
            )
        }
    }

    private fun queryAudio(): List<DeviceMediaItem> {
        val items = ArrayList<DeviceMediaItem>(64)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.SIZE} > 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        appContext.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id).toString()
                val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().trim() else ""
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty().trim() else ""
                val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Audio $id" }
                val rawArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty().trim() else ""
                val artist = if (rawArtist.equals("<unknown>", ignoreCase = true)) "" else rawArtist
                val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol).orEmpty().trim() else ""
                val album = if (rawAlbum.equals("<unknown>", ignoreCase = true)) "" else rawAlbum
                val folder = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty().trim() else ""
                items += DeviceMediaItem(
                    id = id,
                    uri = contentUri,
                    title = title,
                    artist = artist,
                    album = album,
                    folder = folder,
                    mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty().ifBlank { "audio/*" } else "audio/*",
                    durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L,
                    sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L,
                    dateAddedSec = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L,
                    isVideo = false
                )
            }
        }
        return items
    }

    private fun queryVideo(): List<DeviceMediaItem> {
        val items = ArrayList<DeviceMediaItem>(64)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Video.Media.SIZE} > 0"
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        appContext.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
            val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
            val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
            val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id).toString()
                val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().trim() else ""
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty().trim() else ""
                val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Video $id" }
                val folder = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty().trim() else ""
                items += DeviceMediaItem(
                    id = id,
                    uri = contentUri,
                    title = title,
                    folder = folder,
                    mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty().ifBlank { "video/*" } else "video/*",
                    durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L,
                    sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L,
                    dateAddedSec = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L,
                    isVideo = true,
                    width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0,
                    height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                )
            }
        }
        return items
    }
}
