package com.kidsos.kidveo.domain.logic

import com.kidsos.kidveo.domain.model.ChannelInfo
import com.kidsos.kidveo.domain.model.VideoItem

/**
 * Pure Kotlin filtering, grouping, and queue ordering helpers for KidVeo.
 * Kept free of Android framework types so KidVeoUnitTests runs fast on JVM.
 */
object CatalogFilter {

    const val ALL_CATEGORY = "All"

    fun categories(videos: List<VideoItem>): List<String> {
        val dynamic = videos.map { it.category.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return listOf(ALL_CATEGORY) + dynamic
    }

    fun regularVideos(videos: List<VideoItem>): List<VideoItem> =
        videos.filter { !it.isShort }

    fun shortsVideos(videos: List<VideoItem>): List<VideoItem> =
        videos.filter { it.isShort }

    fun filterFeed(
        videos: List<VideoItem>,
        category: String = ALL_CATEGORY,
        query: String = "",
        includeShorts: Boolean = false
    ): List<VideoItem> {
        val normalizedQuery = query.trim().lowercase()
        return videos.filter { item ->
            (includeShorts || !item.isShort) &&
                (category == ALL_CATEGORY || item.category.equals(category, ignoreCase = true)) &&
                (normalizedQuery.isEmpty() || matchesQuery(item, normalizedQuery))
        }
    }

    fun upNextQueue(current: VideoItem, allVideos: List<VideoItem>): List<VideoItem> {
        val candidates = allVideos.filter { !it.isShort && it.id != current.id }
        return candidates.sortedWith(
            compareByDescending<VideoItem> { it.category.equals(current.category, ignoreCase = true) }
                .thenByDescending { it.channelName.equals(current.channelName, ignoreCase = true) }
        )
    }

    fun channels(videos: List<VideoItem>): List<ChannelInfo> {
        return videos
            .groupBy { it.channelName }
            .map { (name, items) ->
                val first = items.first()
                ChannelInfo(
                    name = name,
                    badge = first.channelBadge,
                    colorHex = first.channelColorHex,
                    videoCount = items.size
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun toggleSet(current: Set<String>, item: String): Set<String> =
        if (current.contains(item)) current - item else current + item

    private fun matchesQuery(item: VideoItem, normalizedQuery: String): Boolean {
        return item.title.lowercase().contains(normalizedQuery) ||
            item.channelName.lowercase().contains(normalizedQuery) ||
            item.category.lowercase().contains(normalizedQuery) ||
            item.description.lowercase().contains(normalizedQuery)
    }
}
