package com.msmedia.player.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaLibraryFilterTest {

    private val items = listOf(
        DeviceMediaItem(
            id = 1L,
            uri = "content://media/external/audio/1",
            title = "Zebra Song",
            artist = "Beta Band",
            album = "Night",
            folder = "Music",
            durationMs = 180_000L,
            dateAddedSec = 100L,
            isVideo = false
        ),
        DeviceMediaItem(
            id = 2L,
            uri = "content://media/external/audio/2",
            title = "Alpha Track",
            artist = "Alpha Artist",
            album = "Sunrise",
            folder = "Podcasts",
            durationMs = 600_000L,
            dateAddedSec = 300L,
            isVideo = false
        ),
        DeviceMediaItem(
            id = 3L,
            uri = "content://media/external/video/3",
            title = "Cinema Clip",
            artist = "",
            album = "",
            folder = "Movies",
            durationMs = 95_000L,
            dateAddedSec = 200L,
            isVideo = true,
            width = 1920,
            height = 1080
        )
    )

    @Test
    fun filterAndSort_supportsAllSortOrders() {
        val byDate = MediaLibraryFilter.filterAndSort(items, sortOrder = LibrarySortOrder.DATE_ADDED)
        assertEquals(listOf(2L, 3L, 1L), byDate.map { it.id })

        val byTitle = MediaLibraryFilter.filterAndSort(items, sortOrder = LibrarySortOrder.TITLE)
        assertEquals(listOf(2L, 3L, 1L), byTitle.map { it.id })

        val byDuration = MediaLibraryFilter.filterAndSort(items, sortOrder = LibrarySortOrder.DURATION)
        assertEquals(listOf(2L, 1L, 3L), byDuration.map { it.id })

        val byArtist = MediaLibraryFilter.filterAndSort(items, sortOrder = LibrarySortOrder.ARTIST)
        assertEquals(listOf(2L, 1L, 3L), byArtist.map { it.id })
    }

    @Test
    fun filterAndSort_matchesAcrossTitleArtistAlbumAndFolder() {
        assertEquals(listOf(1L), MediaLibraryFilter.filterAndSort(items, query = "Night").map { it.id })
        assertEquals(listOf(2L), MediaLibraryFilter.filterAndSort(items, query = "podcast").map { it.id })
        assertEquals(listOf(3L), MediaLibraryFilter.filterAndSort(items, folderFilter = "Movies").map { it.id })
        assertEquals(emptyList<Long>(), MediaLibraryFilter.filterAndSort(items, query = "nonexistent").map { it.id })
    }

    @Test
    fun groupByFolder_ordersAlphabetically() {
        val groups = MediaLibraryFilter.groupByFolder(items)
        assertEquals(listOf("Movies", "Music", "Podcasts"), groups.map { it.first })
        assertEquals(1, groups[0].second.size)
    }
}
