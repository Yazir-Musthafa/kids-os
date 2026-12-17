package com.kidsos.kidveo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kidsos.kidveo.domain.model.ChannelInfo
import com.kidsos.kidveo.domain.model.VideoItem
import com.kidsos.kidveo.ui.theme.LocalKidVeoColors

@Composable
fun SubscriptionsScreen(
    channels: List<ChannelInfo>,
    subscribedChannels: Set<String>,
    selectedChannel: String?,
    videos: List<VideoItem>,
    savedIds: Set<String>,
    onSelectChannelFilter: (String?) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onMoreClick: (VideoItem) -> Unit
) {
    val ext = LocalKidVeoColors.current
    val visibleChannels = channels.filter { subscribedChannels.contains(it.name) }
    val filteredVideos = videos.filter { video ->
        if (selectedChannel != null) {
            video.channelName == selectedChannel
        } else {
            subscribedChannels.contains(video.channelName)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Horizontal YouTube Channel Avatar Strip
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onSelectChannelFilter(null) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedChannel == null) ext.chipSelectedBg
                                    else ext.chipDefaultBg
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selectedChannel == null) ext.chipSelectedText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }

                items(visibleChannels, key = { it.name }) { ch ->
                    val isSelected = selectedChannel == ch.name
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                onSelectChannelFilter(if (isSelected) null else ch.name)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChannelAvatar(
                                badge = ch.badge,
                                colorHex = ch.colorHex,
                                size = 50.dp
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = ext.subtleDivider)
        }

        if (selectedChannel != null) {
            val activeChannel = channels.firstOrNull { it.name == selectedChannel }
            if (activeChannel != null) {
                item {
                    val isSub = subscribedChannels.contains(activeChannel.name)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatar(
                            badge = activeChannel.badge,
                            colorHex = activeChannel.colorHex,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeChannel.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${activeChannel.videoCount} curated videos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            onClick = { onToggleSubscribe(activeChannel.name) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSub) ext.actionPillBg else ext.chipSelectedBg
                        ) {
                            Text(
                                text = if (isSub) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSub) MaterialTheme.colorScheme.onSurface else ext.chipSelectedText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredVideos.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Pick your favorite channels!",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap Subscribe on any channel below to see its videos here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    channels.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelAvatar(badge = ch.badge, colorHex = ch.colorHex, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { onToggleSubscribe(ch.name) },
                                shape = RoundedCornerShape(999.dp),
                                color = ext.chipSelectedBg
                            ) {
                                Text(
                                    text = "Subscribe",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.chipSelectedText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item { Spacer(modifier = Modifier.height(10.dp)) }
            items(filteredVideos, key = { it.id }) { video ->
                YouTubeVideoCard(
                    video = video,
                    isSaved = savedIds.contains(video.id),
                    onPlay = onPlayVideo,
                    onChannelClick = { onSelectChannelFilter(it) },
                    onMoreClick = onMoreClick
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    allVideos: List<VideoItem>,
    historyIds: List<String>,
    likedIds: Set<String>,
    savedIds: Set<String>,
    subscribedCount: Int,
    onPlayVideo: (VideoItem) -> Unit,
    onClearHistory: () -> Unit,
    onMoreClick: (VideoItem) -> Unit
) {
    val ext = LocalKidVeoColors.current
    val videoMap = remember(allVideos) { allVideos.associateBy { it.id } }
    val historyVideos = remember(historyIds, videoMap) { historyIds.mapNotNull { videoMap[it] } }
    val likedVideos = remember(likedIds, allVideos) { allVideos.filter { likedIds.contains(it.id) } }
    val savedVideos = remember(savedIds, allVideos) { allVideos.filter { savedIds.contains(it.id) } }

    var activePlaylistSection by remember { mutableStateOf("saved") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Kid Profile & Offline Safety Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ext.skyBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My KidVeo Library",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "100% Offline • $subscribedCount channels • ${allVideos.size} clips",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Watch History Horizontal Carousel
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (historyVideos.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            if (historyVideos.isEmpty()) {
                Text(
                    text = "Videos and Shorts you watch will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(historyVideos, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .width(154.dp)
                                .clickable { onPlayVideo(item) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                AsyncImage(
                                    model = "file:///android_asset/${item.thumbnailAsset}",
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ext.durationScrim)
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (item.isShort) "SHORT" else item.durationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.channelName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.6.dp,
                color = ext.subtleDivider,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        // Playlists Selector Cards: Watch Later & Liked Videos
        item {
            Text(
                text = "Playlists",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlaylistSummaryCard(
                    title = "Watch Later",
                    count = savedVideos.size,
                    icon = Icons.Rounded.Bookmark,
                    selected = activePlaylistSection == "saved",
                    accentColor = ext.warmSun,
                    onClick = { activePlaylistSection = "saved" },
                    modifier = Modifier.weight(1f)
                )
                PlaylistSummaryCard(
                    title = "Liked Videos",
                    count = likedVideos.size,
                    icon = Icons.Rounded.ThumbUp,
                    selected = activePlaylistSection == "liked",
                    accentColor = ext.skyBlue,
                    onClick = { activePlaylistSection = "liked" },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        val displayedList = if (activePlaylistSection == "saved") savedVideos else likedVideos
        if (displayedList.isEmpty()) {
            item {
                Text(
                    text = if (activePlaylistSection == "saved") {
                        "Tap Save on any video to keep it in Watch Later."
                    } else {
                        "Tap Like on videos you enjoy to collect them here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            items(displayedList, key = { it.id }) { video ->
                CompactVideoRow(
                    video = video,
                    onPlay = onPlayVideo,
                    onMoreClick = onMoreClick
                )
            }
        }
    }
}

@Composable
private fun PlaylistSummaryCard(
    title: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$count videos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
