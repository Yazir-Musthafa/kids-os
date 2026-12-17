package com.kidsos.kidveo.domain.model

data class VideoItem(
    val id: String,
    val title: String,
    val channelName: String,
    val channelBadge: String,
    val channelColorHex: String,
    val category: String,
    val durationLabel: String,
    val viewsLabel: String,
    val description: String,
    val thumbnailAsset: String,
    val rawResName: String,
    val isShort: Boolean,
    val captions: List<String>
)

data class ChannelInfo(
    val name: String,
    val badge: String,
    val colorHex: String,
    val videoCount: Int
)

enum class KidVeoTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    SUBSCRIPTIONS("Subscriptions"),
    LIBRARY("Library")
}
