package com.kidsos.kidveo.domain

import com.kidsos.kidveo.domain.logic.CatalogFilter
import com.kidsos.kidveo.domain.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFilterTest {

    private val sampleVideos = listOf(
        VideoItem(
            id = "v1",
            title = "Exploring the Solar System",
            channelName = "Sky Science Kids",
            channelBadge = "SS",
            channelColorHex = "#2B9AF3",
            category = "Science",
            durationLabel = "0:06",
            viewsLabel = "1.2K watches",
            description = "Meet all 8 planets.",
            thumbnailAsset = "thumbs/thumb_solar.png",
            rawResName = "vid_solar_system",
            isShort = false,
            captions = listOf("Welcome aboard!")
        ),
        VideoItem(
            id = "v2",
            title = "Pizza Fractions Made Easy",
            channelName = "Number Buddies",
            channelBadge = "NB",
            channelColorHex = "#FF6B6B",
            category = "Learn",
            durationLabel = "0:06",
            viewsLabel = "980 watches",
            description = "Halves and quarters.",
            thumbnailAsset = "thumbs/thumb_fractions.png",
            rawResName = "vid_pizza_fractions",
            isShort = false,
            captions = listOf("Cut pizza into 4 slices.")
        ),
        VideoItem(
            id = "v3",
            title = "Journey of a Raindrop",
            channelName = "Earth Explorers",
            channelBadge = "EE",
            channelColorHex = "#2EB88A",
            category = "Science",
            durationLabel = "0:06",
            viewsLabel = "840 watches",
            description = "Water cycle fun.",
            thumbnailAsset = "thumbs/thumb_water.png",
            rawResName = "vid_water_cycle",
            isShort = false,
            captions = listOf("Rain falls gently.")
        ),
        VideoItem(
            id = "s1",
            title = "Why Do Stars Twinkle?",
            channelName = "Sky Science Kids",
            channelBadge = "SS",
            channelColorHex = "#9B7BFF",
            category = "Science",
            durationLabel = "0:06",
            viewsLabel = "3.1K watches",
            description = "Quick space short.",
            thumbnailAsset = "thumbs/short_stars.png",
            rawResName = "vid_quick_fun",
            isShort = true,
            captions = listOf("Air bends starlight!")
        )
    )

    @Test
    fun `categories starts with All and preserves distinct order`() {
        assertEquals(listOf("All", "Science", "Learn"), CatalogFilter.categories(sampleVideos))
    }

    @Test
    fun `filterFeed excludes shorts by default and filters by category and query`() {
        val allRegular = CatalogFilter.filterFeed(sampleVideos)
        assertEquals(listOf("v1", "v2", "v3"), allRegular.map { it.id })

        val scienceRegular = CatalogFilter.filterFeed(sampleVideos, category = "Science")
        assertEquals(listOf("v1", "v3"), scienceRegular.map { it.id })

        val pizzaQuery = CatalogFilter.filterFeed(sampleVideos, query = "pizza")
        assertEquals(listOf("v2"), pizzaQuery.map { it.id })
    }

    @Test
    fun `upNextQueue prioritizes matching category and excludes current and shorts`() {
        val queue = CatalogFilter.upNextQueue(sampleVideos[0], sampleVideos)
        assertEquals(listOf("v3", "v2"), queue.map { it.id })
    }

    @Test
    fun `channels groups videos by channel name`() {
        val channels = CatalogFilter.channels(sampleVideos)
        assertEquals(3, channels.size)
        val sky = channels.first { it.name == "Sky Science Kids" }
        assertEquals(2, sky.videoCount)
    }

    @Test
    fun `toggleSet adds and removes items cleanly`() {
        val added = CatalogFilter.toggleSet(emptySet(), "v1")
        assertTrue(added.contains("v1"))
        val removed = CatalogFilter.toggleSet(added, "v1")
        assertFalse(removed.contains("v1"))
    }
}
