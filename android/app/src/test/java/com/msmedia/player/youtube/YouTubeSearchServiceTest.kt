package com.msmedia.player.youtube

import com.msmedia.player.data.NetworkSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeSearchServiceTest {

    @Test
    fun parseIso8601DurationMs_handlesSecondsMinutesHoursAndDays() {
        assertEquals(45_000L, YouTubeSearchService.parseIso8601DurationMs("PT45S"))
        assertEquals(253_000L, YouTubeSearchService.parseIso8601DurationMs("PT4M13S"))
        assertEquals(3_723_000L, YouTubeSearchService.parseIso8601DurationMs("PT1H2M3S"))
        assertEquals(93_600_000L, YouTubeSearchService.parseIso8601DurationMs("P1DT2H"))
        assertEquals(0L, YouTubeSearchService.parseIso8601DurationMs(""))
        assertEquals(0L, YouTubeSearchService.parseIso8601DurationMs("invalid"))
    }

    @Test
    fun extractVideoId_handlesAllStandardYouTubeUrls() {
        assertEquals("jNQXAC9IVRw", YouTubeSearchService.extractVideoId("https://www.youtube.com/watch?v=jNQXAC9IVRw"))
        assertEquals("jNQXAC9IVRw", YouTubeSearchService.extractVideoId("https://youtu.be/jNQXAC9IVRw?t=12"))
        assertEquals("jNQXAC9IVRw", YouTubeSearchService.extractVideoId("https://www.youtube.com/shorts/jNQXAC9IVRw"))
        assertEquals("jNQXAC9IVRw", YouTubeSearchService.extractVideoId("https://www.youtube.com/embed/jNQXAC9IVRw"))
        assertEquals("", YouTubeSearchService.extractVideoId("https://example.com/video.mp4"))
    }

    @Test
    fun formatCompactCount_formatsThresholdsCleanly() {
        assertEquals("", YouTubeSearchService.formatCompactCount(0L))
        assertEquals("850", YouTubeSearchService.formatCompactCount(850L))
        assertEquals("1.5K", YouTubeSearchService.formatCompactCount(1_500L))
        assertEquals("2.4M", YouTubeSearchService.formatCompactCount(2_400_000L))
        assertEquals("1.2B", YouTubeSearchService.formatCompactCount(1_200_000_000L))
    }

    @Test
    fun parseDataApiSearchJson_decodesItemsEntitiesAndPagination() {
        val sample = """
            {
              "nextPageToken": "CAUQAA",
              "items": [
                {
                  "id": { "kind": "youtube#video", "videoId": "dQw4w9WgXcQ" },
                  "snippet": {
                    "title": "Rock &amp; Roll &#39;Live&#39;",
                    "channelTitle": "Studio &quot;Official&quot;",
                    "publishedAt": "2024-05-12T10:00:00Z",
                    "thumbnails": {
                      "high": { "url": "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg" }
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = YouTubeSearchService.parseDataApiSearchJson("rock", sample)
        assertEquals("rock", parsed.query)
        assertEquals("CAUQAA", parsed.nextPageToken)
        assertEquals(YouTubeSearchService.PROVIDER_DATA_API_V3, parsed.provider)
        assertEquals(1, parsed.items.size)

        val item = parsed.items.first()
        assertEquals("dQw4w9WgXcQ", item.videoId)
        assertEquals("Rock & Roll 'Live'", item.title)
        assertEquals("Studio \"Official\"", item.channelName)
        assertEquals("2024-05-12", item.publishedText)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", item.thumbnailUrl)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", item.watchUrl)
    }

    @Test
    fun parseDataApiVideoDetailsJson_extractsDurationAndViewCount() {
        val sample = """
            {
              "items": [
                {
                  "id": "dQw4w9WgXcQ",
                  "contentDetails": { "duration": "PT3M33S" },
                  "statistics": { "viewCount": "1500000000" }
                }
              ]
            }
        """.trimIndent()

        val details = YouTubeSearchService.parseDataApiVideoDetailsJson(sample)
        val detail = details["dQw4w9WgXcQ"]
        assertTrue(detail != null)
        assertEquals(213_000L, detail!!.durationMs)
        assertEquals(1_500_000_000L, detail.viewCount)
    }

    @Test
    fun effectiveApiKey_prefersUserConfiguredKeyWithoutHardcodedSecrets() {
        assertEquals("", YouTubeSearchService.effectiveApiKey(NetworkSettings(youtubeApiKey = "")))
        assertEquals(
            "USER_TEST_KEY",
            YouTubeSearchService.effectiveApiKey(NetworkSettings(youtubeApiKey = "  USER_TEST_KEY  "))
        )
    }
}
