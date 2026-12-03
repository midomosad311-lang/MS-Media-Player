package com.msmedia.player.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Lightweight, memory-bounded thumbnail and album-art loader.
 *
 * Uses a bounded [LruCache] (capped at 12 MB or 1/10th of available heap),
 * decodes bitmaps with [BitmapFactory.Options.inSampleSize] off the UI thread,
 * and avoids pulling in heavy third-party image libraries.
 */
object ThumbnailLoader {

    private val maxCacheBytes: Int = run {
        val maxMem = Runtime.getRuntime().maxMemory().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        (maxMem / 10).coerceIn(4 * 1024 * 1024, 12 * 1024 * 1024)
    }

    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun getCached(key: String): Bitmap? = if (key.isBlank()) null else cache.get(key)

    fun clear() {
        cache.evictAll()
    }

    suspend fun loadRemote(url: String, maxDim: Int = 480, fallbackUrl: String = ""): Bitmap? {
        val normalized = normalizeUrl(url)
        val normalizedFallback = normalizeUrl(fallbackUrl)
        if (normalized.isBlank() && normalizedFallback.isBlank()) return null
        val key = "net:$maxDim:${normalized.ifBlank { normalizedFallback }}"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            val candidates = listOf(normalized, normalizedFallback)
                .filter(String::isNotBlank)
                .distinct()
            for (candidate in candidates) {
                val decoded = fetchAndDecode(candidate, maxDim)
                if (decoded != null) {
                    cache.put(key, decoded)
                    return@withContext decoded
                }
            }
            null
        }
    }

    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> trimmed
        }
    }

    private fun fetchAndDecode(url: String, maxDim: Int): Bitmap? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                .header("Accept", "image/jpeg,image/png,image/webp,image/*,*/*;q=0.8")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bytes = response.body?.bytes() ?: return null
                if (bytes.isEmpty() || bytes.size > 4 * 1024 * 1024) return null
                decodeBounded(bytes, maxDim)
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadLocalThumbnail(
        context: Context,
        uriString: String,
        isVideo: Boolean,
        maxDim: Int = 256
    ): Bitmap? {
        if (uriString.isBlank()) return null
        val key = "local:${if (isVideo) "v" else "a"}:$maxDim:$uriString"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
            val loaded = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        context.contentResolver.loadThumbnail(uri, Size(maxDim, maxDim), null)
                    }.getOrNull()
                } else {
                    null
                } ?: fallbackMetadataThumbnail(context, uri, isVideo, maxDim)
            } catch (_: Throwable) {
                null
            }
            loaded?.also { cache.put(key, it) }
        }
    }

    private fun fallbackMetadataThumbnail(
        context: Context,
        uri: Uri,
        isVideo: Boolean,
        maxDim: Int
    ): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            if (isVideo) {
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                frame?.let { scaleDown(it, maxDim) }
            } else {
                retriever.embeddedPicture?.let { decodeBounded(it, maxDim) }
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeBounded(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return null
        var sample = 1
        while (w / sample > maxDim * 2 || h / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val dstW = (w * ratio).toInt().coerceAtLeast(1)
        val dstH = (h * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, dstW, dstH, true)
        if (scaled !== src) src.recycle()
        return scaled
    }
}

@Composable
fun RemoteThumbnail(
    url: String,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    fallbackUrl: String = "",
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    var bitmap by remember(url, fallbackUrl) {
        mutableStateOf(ThumbnailLoader.getCached("net:480:${url.ifBlank { fallbackUrl }}"))
    }
    LaunchedEffect(url, fallbackUrl) {
        if (bitmap == null && (url.isNotBlank() || fallbackUrl.isNotBlank())) {
            bitmap = ThumbnailLoader.loadRemote(url, maxDim = 480, fallbackUrl = fallbackUrl)
        }
    }
    Box(
        modifier = modifier.background(placeholderColor),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            val img = remember(bmp) { bmp.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = iconTint
            )
        }
    }
}

@Composable
fun LocalMediaThumbnail(
    uri: String,
    isVideo: Boolean,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    placeholderColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val context = LocalContext.current
    val cacheKey = "local:${if (isVideo) "v" else "a"}:256:$uri"
    var bitmap by remember(uri, isVideo) {
        mutableStateOf(ThumbnailLoader.getCached(cacheKey))
    }
    LaunchedEffect(uri, isVideo) {
        if (bitmap == null && uri.isNotBlank()) {
            bitmap = ThumbnailLoader.loadLocalThumbnail(context, uri, isVideo, maxDim = 256)
        }
    }
    Box(
        modifier = modifier.background(placeholderColor),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            val img = remember(bmp) { bmp.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = iconTint
            )
        }
    }
}
