package com.msmedia.player.youtube

import com.msmedia.player.BuildConfig
import com.msmedia.player.data.NetworkSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YouTubeSearchItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val durationMs: Long,
    val viewCount: Long,
    val publishedText: String,
    val thumbnailUrl: String,
    val watchUrl: String
)

data class YouTubeSearchResponse(
    val query: String,
    val items: List<YouTubeSearchItem>,
    val nextPageToken: String? = null,
    val nextExtractorPage: Page? = null,
    val provider: String = YouTubeSearchService.PROVIDER_PUBLIC
)

/**
 * Real YouTube search service with two policy-compliant backends:
 *
 * 1. **Official YouTube Data API v3** (`search` + `videos` endpoints) whenever
 *    an API key is configured by the user in Settings -> Network or via
 *    `msmp.youtube.apiKey` in gitignored `local.properties` (never hardcoded).
 * 2. **Built-in Public YouTube Search** via NewPipeExtractor's [SearchInfo]
 *    when no API key is configured, so search immediately returns real live
 *    results, titles, channels, durations, view counts, and thumbnails.
 *
 * Strictly search & metadata discovery only — no unauthorized downloading,
 * ad-blocking, or audio-only extraction.
 */
object YouTubeSearchService {

    const val PROVIDER_DATA_API_V3 = "youtube_data_api_v3"
    const val PROVIDER_PUBLIC = "youtube_public_search"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun effectiveApiKey(settings: NetworkSettings): String {
        val userKey = settings.youtubeApiKey.trim()
        if (userKey.isNotEmpty()) return userKey
        return BuildConfig.YOUTUBE_API_KEY.trim()
    }

    fun search(
        query: String,
        settings: NetworkSettings,
        pageToken: String? = null,
        extractorPage: Page? = null
    ): YouTubeSearchResponse {
        val clean = query.trim()
        if (clean.isBlank()) {
            return YouTubeSearchResponse(query = "", items = emptyList())
        }
        val apiKey = effectiveApiKey(settings)
        return if (apiKey.isNotEmpty()) {
            searchViaDataApiV3(clean, apiKey, settings, pageToken)
        } else {
            searchViaExtractor(clean, settings, extractorPage)
        }
    }

    private fun searchViaDataApiV3(
        query: String,
        apiKey: String,
        settings: NetworkSettings,
        pageToken: String?
    ): YouTubeSearchResponse {
        val client = buildClient(settings)
        val searchUrl = "https://www.googleapis.com/youtube/v3/search".toHttpUrl().newBuilder()
            .addQueryParameter("part", "snippet")
            .addQueryParameter("type", "video")
            .addQueryParameter("maxResults", "15")
            .addQueryParameter("q", query)
            .addQueryParameter("key", apiKey)
            .apply {
                if (!pageToken.isNullOrBlank()) {
                    addQueryParameter("pageToken", pageToken)
                }
            }
            .build()

        val searchBody = executeGet(client, searchUrl.toString())
        val parsed = parseDataApiSearchJson(query, searchBody)
        if (parsed.items.isEmpty()) return parsed

        // Enrich with real video durations and view counts via videos.list
        val ids = parsed.items.map { it.videoId }.filter { it.isNotBlank() }.joinToString(",")
        if (ids.isBlank()) return parsed

        val detailsUrl = "https://www.googleapis.com/youtube/v3/videos".toHttpUrl().newBuilder()
            .addQueryParameter("part", "contentDetails,statistics")
            .addQueryParameter("id", ids)
            .addQueryParameter("key", apiKey)
            .build()

        val detailsMap = runCatching {
            parseDataApiVideoDetailsJson(executeGet(client, detailsUrl.toString()))
        }.getOrDefault(emptyMap())

        val enriched = parsed.items.map { item ->
            val detail = detailsMap[item.videoId]
            if (detail != null) {
                item.copy(
                    durationMs = detail.durationMs,
                    viewCount = detail.viewCount
                )
            } else {
                item
            }
        }
        return parsed.copy(items = enriched)
    }

    private fun searchViaExtractor(
        query: String,
        settings: NetworkSettings,
        nextPage: Page?
    ): YouTubeSearchResponse {
        YouTubeResolver.ensureExtractorInitialized(settings)
        val service = ServiceList.YouTube
        val queryHandler = service.searchQHFactory.fromQuery(query)
        val (rawItems, followingPage) = if (nextPage == null) {
            val info = SearchInfo.getInfo(service, queryHandler)
            info.relatedItems.orEmpty() to info.nextPage
        } else {
            val more = SearchInfo.getMoreItems(service, queryHandler, nextPage)
            more.items.orEmpty() to more.nextPage
        }

        val items = rawItems.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
            val url = item.url?.trim().orEmpty()
            if (url.isBlank()) return@mapNotNull null
            val videoId = extractVideoId(url)
            val rawThumb = item.thumbnails.orEmpty()
                .mapNotNull { it.url?.trim()?.takeIf(String::isNotBlank) }
                .map { if (it.startsWith("//")) "https:$it" else it }
                .firstOrNull { !it.contains("vi_webp", ignoreCase = true) }
            val thumb = when {
                videoId.isNotBlank() -> "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
                !rawThumb.isNullOrBlank() -> rawThumb
                else -> ""
            }
            YouTubeSearchItem(
                videoId = videoId,
                title = item.name?.trim().orEmpty().ifBlank { url },
                channelName = item.uploaderName?.trim().orEmpty(),
                durationMs = if (item.duration > 0L) item.duration * 1000L else 0L,
                viewCount = item.viewCount.coerceAtLeast(0L),
                publishedText = item.textualUploadDate?.trim().orEmpty(),
                thumbnailUrl = thumb,
                watchUrl = if (videoId.isNotBlank()) "https://www.youtube.com/watch?v=$videoId" else url
            )
        }

        return YouTubeSearchResponse(
            query = query,
            items = items,
            nextExtractorPage = followingPage,
            provider = PROVIDER_PUBLIC
        )
    }

    private fun executeGet(client: OkHttpClient, url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("YouTube API HTTP ${response.code}: ${body.take(180)}")
            }
            return body
        }
    }

    private fun buildClient(settings: NetworkSettings): OkHttpClient {
        val timeout = settings.timeoutMs.coerceAtLeast(10_000).toLong()
        val builder = OkHttpClient.Builder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
        if (settings.useProxy && settings.proxyHost.isNotBlank()) {
            val address = InetSocketAddress(settings.proxyHost.trim(), settings.proxyPort)
            builder.proxy(Proxy(Proxy.Type.HTTP, address))
            if (settings.proxyUser.isNotBlank()) {
                builder.proxyAuthenticator(Authenticator { _, response ->
                    if (response.request.header("Proxy-Authorization") != null) {
                        null
                    } else {
                        response.request.newBuilder()
                            .header(
                                "Proxy-Authorization",
                                Credentials.basic(settings.proxyUser, settings.proxyPass)
                            )
                            .build()
                    }
                })
            }
        }
        return builder.build()
    }

    // ------------------------------------------------------------------
    // Pure, unit-testable JSON & metadata parsers
    // ------------------------------------------------------------------

    internal data class VideoDetail(val durationMs: Long, val viewCount: Long)

    internal fun parseDataApiSearchJson(query: String, rawJson: String): YouTubeSearchResponse {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val nextToken = root["nextPageToken"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val array = root["items"]?.jsonArray ?: return YouTubeSearchResponse(
            query = query,
            items = emptyList(),
            nextPageToken = nextToken,
            provider = PROVIDER_DATA_API_V3
        )
        val items = array.mapNotNull { elem ->
            val obj = elem.jsonObject
            val idObj = obj["id"] as? JsonObject ?: return@mapNotNull null
            val videoId = idObj["videoId"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (videoId.isBlank()) return@mapNotNull null
            val snippet = obj["snippet"] as? JsonObject ?: return@mapNotNull null
            val title = decodeHtmlEntities(snippet["title"]?.jsonPrimitive?.content.orEmpty())
            val channel = decodeHtmlEntities(snippet["channelTitle"]?.jsonPrimitive?.content.orEmpty())
            val published = snippet["publishedAt"]?.jsonPrimitive?.content.orEmpty().take(10)
            val thumbs = snippet["thumbnails"] as? JsonObject
            val thumbUrl = (thumbs?.get("high") as? JsonObject)?.get("url")?.jsonPrimitive?.content
                ?: (thumbs?.get("medium") as? JsonObject)?.get("url")?.jsonPrimitive?.content
                ?: (thumbs?.get("default") as? JsonObject)?.get("url")?.jsonPrimitive?.content
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            YouTubeSearchItem(
                videoId = videoId,
                title = title.ifBlank { videoId },
                channelName = channel,
                durationMs = 0L,
                viewCount = 0L,
                publishedText = published,
                thumbnailUrl = thumbUrl,
                watchUrl = "https://www.youtube.com/watch?v=$videoId"
            )
        }
        return YouTubeSearchResponse(
            query = query,
            items = items,
            nextPageToken = nextToken,
            provider = PROVIDER_DATA_API_V3
        )
    }

    internal fun parseDataApiVideoDetailsJson(rawJson: String): Map<String, VideoDetail> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val array = root["items"]?.jsonArray ?: return emptyMap()
        val map = HashMap<String, VideoDetail>(array.size)
        for (elem in array) {
            val obj = elem.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (id.isBlank()) continue
            val contentDetails = obj["contentDetails"] as? JsonObject
            val isoDuration = contentDetails?.get("duration")?.jsonPrimitive?.content.orEmpty()
            val stats = obj["statistics"] as? JsonObject
            val views = stats?.get("viewCount")?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
            map[id] = VideoDetail(
                durationMs = parseIso8601DurationMs(isoDuration),
                viewCount = views.coerceAtLeast(0L)
            )
        }
        return map
    }

    /** Parses YouTube ISO-8601 durations such as `PT1H2M10S`, `PT4M13S`, or `PT45S`. */
    fun parseIso8601DurationMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        val match = ISO_DURATION_REGEX.matchEntire(iso.trim().uppercase(Locale.US)) ?: return 0L
        val days = match.groupValues[1].toLongOrNull() ?: 0L
        val hours = match.groupValues[2].toLongOrNull() ?: 0L
        val minutes = match.groupValues[3].toLongOrNull() ?: 0L
        val seconds = match.groupValues[4].toLongOrNull() ?: 0L
        return ((days * 86_400L) + (hours * 3_600L) + (minutes * 60L) + seconds) * 1000L
    }

    fun extractVideoId(url: String): String {
        val trimmed = url.trim()
        val shortMatch = Regex("youtu\\.be/([A-Za-z0-9_-]{11})").find(trimmed)
        if (shortMatch != null) return shortMatch.groupValues[1]
        val vParam = Regex("[?&]v=([A-Za-z0-9_-]{11})").find(trimmed)
        if (vParam != null) return vParam.groupValues[1]
        val shorts = Regex("/shorts/([A-Za-z0-9_-]{11})").find(trimmed)
        if (shorts != null) return shorts.groupValues[1]
        val embed = Regex("/embed/([A-Za-z0-9_-]{11})").find(trimmed)
        if (embed != null) return embed.groupValues[1]
        return ""
    }

    fun formatCompactCount(count: Long): String {
        if (count <= 0L) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    private fun decodeHtmlEntities(text: String): String = text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private val ISO_DURATION_REGEX =
        Regex("^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$")
}
