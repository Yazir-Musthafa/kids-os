package com.kidsos.kidveo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kidsos.kidveo.domain.logic.CatalogFilter
import com.kidsos.kidveo.domain.model.KidVeoTab
import com.kidsos.kidveo.domain.model.VideoItem
import com.kidsos.kidveo.ui.components.CompactVideoRow
import com.kidsos.kidveo.ui.components.KidVeoMiniplayer
import com.kidsos.kidveo.ui.components.LibraryScreen
import com.kidsos.kidveo.ui.components.ShortsScreen
import com.kidsos.kidveo.ui.components.ShortsShelfSection
import com.kidsos.kidveo.ui.components.SubscriptionsScreen
import com.kidsos.kidveo.ui.components.VideoOptionsBottomSheet
import com.kidsos.kidveo.ui.components.WatchScreenOverlay
import com.kidsos.kidveo.ui.components.YouTubeTopBar
import com.kidsos.kidveo.ui.components.YouTubeVideoCard
import com.kidsos.kidveo.ui.theme.KidVeoTheme
import com.kidsos.kidveo.ui.theme.LocalKidVeoColors

class KidVeoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KidVeoTheme {
                KidVeoRoot(onExit = { finish() })
            }
        }
    }
}

@Composable
private fun KidVeoRoot(
    onExit: () -> Unit,
    vm: KidVeoViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var optionsTarget by remember { mutableStateOf<VideoItem?>(null) }
    var showSafeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.consumeStatusMessage()
    }

    BackHandler {
        when {
            state.isWatchExpanded -> vm.minimizeWatch()
            state.searchActive -> vm.setSearchActive(false)
            state.selectedTab != KidVeoTab.HOME -> vm.selectTab(KidVeoTab.HOME)
            else -> onExit()
        }
    }

    val allShorts = remember(state.allVideos) { CatalogFilter.shortsVideos(state.allVideos) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (state.selectedTab != KidVeoTab.SHORTS) {
                    YouTubeTopBar(
                        searchActive = state.searchActive,
                        searchQuery = state.searchQuery,
                        categories = state.categories,
                        selectedCategory = state.selectedCategory,
                        showCategoryChips = state.selectedTab == KidVeoTab.HOME && !state.searchActive,
                        onSearchToggle = { vm.setSearchActive(it) },
                        onSearchQueryChange = { vm.updateSearchQuery(it) },
                        onCategorySelected = { vm.selectCategory(it) },
                        onSafeBadgeClick = { showSafeDialog = true }
                    )
                }
            },
            bottomBar = {
                Column {
                    val activeVideo = state.activeVideo
                    if (activeVideo != null && !state.isWatchExpanded && state.selectedTab != KidVeoTab.SHORTS) {
                        KidVeoMiniplayer(
                            video = activeVideo,
                            isPlaying = state.isPlayerPlaying,
                            onExpand = { vm.expandWatch() },
                            onTogglePlay = { vm.expandWatch() },
                            onClose = { vm.closeMiniplayer() }
                        )
                    }
                    KidVeoBottomBar(
                        selectedTab = state.selectedTab,
                        onSelectTab = { vm.selectTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (state.searchActive && state.selectedTab != KidVeoTab.SHORTS) {
                    val results = remember(state.allVideos, state.searchQuery) {
                        CatalogFilter.filterFeed(
                            videos = state.allVideos,
                            category = CatalogFilter.ALL_CATEGORY,
                            query = state.searchQuery,
                            includeShorts = true
                        )
                    }
                    if (results.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No matching videos found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try searching Solar, Pizza, Dolphins, or Origami.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(results, key = { it.id }) { item ->
                                CompactVideoRow(
                                    video = item,
                                    isNowPlaying = state.activeVideo?.id == item.id,
                                    onPlay = { vm.openVideo(it) },
                                    onMoreClick = { optionsTarget = it }
                                )
                            }
                        }
                    }
                } else {
                    when (state.selectedTab) {
                        KidVeoTab.HOME -> {
                            HomeFeedContent(
                                allVideos = state.allVideos,
                                shorts = allShorts,
                                selectedCategory = state.selectedCategory,
                                savedIds = state.savedIds,
                                onPlayVideo = { vm.openVideo(it) },
                                onOpenShort = { vm.openShortById(it.id) },
                                onViewAllShorts = { vm.selectTab(KidVeoTab.SHORTS) },
                                onChannelClick = { vm.openChannelInSubscriptions(it) },
                                onMoreClick = { optionsTarget = it }
                            )
                        }

                        KidVeoTab.SHORTS -> {
                            ShortsScreen(
                                shorts = allShorts,
                                initialIndex = state.activeShortIndex,
                                likedIds = state.likedIds,
                                savedIds = state.savedIds,
                                subscribedChannels = state.subscribedChannels,
                                captionsEnabled = state.captionsEnabled,
                                resolveUri = { vm.resolveVideoUri(it) },
                                onPageChanged = { vm.updateActiveShortIndex(it) },
                                onToggleLike = { vm.toggleLike(it) },
                                onToggleSave = { vm.toggleSave(it) },
                                onToggleSubscribe = { vm.toggleSubscribe(it) },
                                onToggleCaptions = { vm.toggleCaptions() },
                                onOpenChannel = { vm.openChannelInSubscriptions(it) }
                            )
                        }

                        KidVeoTab.SUBSCRIPTIONS -> {
                            SubscriptionsScreen(
                                channels = state.channels,
                                subscribedChannels = state.subscribedChannels,
                                selectedChannel = state.selectedSubscriptionChannel,
                                videos = remember(state.allVideos) {
                                    CatalogFilter.regularVideos(state.allVideos)
                                },
                                savedIds = state.savedIds,
                                onSelectChannelFilter = { vm.filterSubscriptionChannel(it) },
                                onToggleSubscribe = { vm.toggleSubscribe(it) },
                                onPlayVideo = { vm.openVideo(it) },
                                onMoreClick = { optionsTarget = it }
                            )
                        }

                        KidVeoTab.LIBRARY -> {
                            LibraryScreen(
                                allVideos = state.allVideos,
                                historyIds = state.historyIds,
                                likedIds = state.likedIds,
                                savedIds = state.savedIds,
                                subscribedCount = state.subscribedChannels.size,
                                onPlayVideo = { vm.openVideo(it) },
                                onClearHistory = { vm.clearHistory() },
                                onMoreClick = { optionsTarget = it }
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen Watch Sheet Overlay (slides up cleanly like YouTube)
        AnimatedVisibility(
            visible = state.isWatchExpanded && state.activeVideo != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            val active = state.activeVideo
            if (active != null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val upNext = remember(active.id, state.allVideos) {
                        CatalogFilter.upNextQueue(active, state.allVideos)
                    }
                    Box(modifier = Modifier.padding(top = 24.dp)) {
                        WatchScreenOverlay(
                            video = active,
                            videoUri = vm.resolveVideoUri(active),
                            upNext = upNext,
                            isLiked = state.likedIds.contains(active.id),
                            isSaved = state.savedIds.contains(active.id),
                            isSubscribed = state.subscribedChannels.contains(active.channelName),
                            captionsEnabled = state.captionsEnabled,
                            autoplayEnabled = state.autoplayEnabled,
                            loopEnabled = state.loopEnabled,
                            onMinimize = { vm.minimizeWatch() },
                            onSelectVideo = { vm.openVideo(it) },
                            onToggleLike = { vm.toggleLike(active.id) },
                            onToggleSave = { vm.toggleSave(active.id) },
                            onToggleSubscribe = { vm.toggleSubscribe(active.channelName) },
                            onOpenChannel = { vm.openChannelInSubscriptions(active.channelName) },
                            onToggleCaptions = { vm.toggleCaptions() },
                            onToggleAutoplay = { vm.toggleAutoplay() },
                            onToggleLoop = { vm.toggleLoop() },
                            onPlayingStateChanged = { vm.setPlayerPlaying(it) },
                            onVideoEnded = { vm.playNextIfAutoplay() },
                            onMoreClick = { optionsTarget = it }
                        )
                    }
                }
            }
        }
    }

    val target = optionsTarget
    if (target != null) {
        VideoOptionsBottomSheet(
            video = target,
            isSaved = state.savedIds.contains(target.id),
            isSubscribed = state.subscribedChannels.contains(target.channelName),
            onDismiss = { optionsTarget = null },
            onPlayNow = { vm.openVideo(target) },
            onToggleSave = { vm.toggleSave(target.id) },
            onToggleSubscribe = { vm.toggleSubscribe(target.channelName) },
            onOpenChannel = { vm.openChannelInSubscriptions(target.channelName) }
        )
    }

    if (showSafeDialog) {
        val ext = LocalKidVeoColors.current
        AlertDialog(
            onDismissRequest = { showSafeDialog = false },
            shape = RoundedCornerShape(28.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = ext.safeMint,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("KidVeo Safe Mode") },
            text = {
                Text(
                    "All videos, Shorts, and thumbnails play 100% offline inside Kids OS. " +
                        "There are no ads, no public comments, and no external links."
                )
            },
            confirmButton = {
                TextButton(onClick = { showSafeDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun HomeFeedContent(
    allVideos: List<VideoItem>,
    shorts: List<VideoItem>,
    selectedCategory: String,
    savedIds: Set<String>,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenShort: (VideoItem) -> Unit,
    onViewAllShorts: () -> Unit,
    onChannelClick: (String) -> Unit,
    onMoreClick: (VideoItem) -> Unit
) {
    val feedVideos = remember(allVideos, selectedCategory) {
        CatalogFilter.filterFeed(
            videos = allVideos,
            category = selectedCategory,
            includeShorts = false
        )
    }
    val matchingShorts = remember(shorts, selectedCategory) {
        if (selectedCategory == CatalogFilter.ALL_CATEGORY) {
            shorts
        } else {
            shorts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val firstBatch = feedVideos.take(2)
    val restBatch = if (feedVideos.size > 2) feedVideos.drop(2) else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        items(firstBatch, key = { it.id }) { video ->
            YouTubeVideoCard(
                video = video,
                isSaved = savedIds.contains(video.id),
                onPlay = onPlayVideo,
                onChannelClick = onChannelClick,
                onMoreClick = onMoreClick
            )
        }

        if (matchingShorts.isNotEmpty()) {
            item(key = "shorts_shelf") {
                ShortsShelfSection(
                    shorts = matchingShorts,
                    onShortClick = onOpenShort,
                    onViewAllShorts = onViewAllShorts
                )
            }
        }

        items(restBatch, key = { it.id }) { video ->
            YouTubeVideoCard(
                video = video,
                isSaved = savedIds.contains(video.id),
                onPlay = onPlayVideo,
                onChannelClick = onChannelClick,
                onMoreClick = onMoreClick
            )
        }
    }
}

@Composable
private fun KidVeoBottomBar(
    selectedTab: KidVeoTab,
    onSelectTab: (KidVeoTab) -> Unit
) {
    val isDarkTab = selectedTab == KidVeoTab.SHORTS
    val containerColor = if (isDarkTab) {
        androidx.compose.ui.graphics.Color(0xFF0A0D14)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isDarkTab) {
        androidx.compose.ui.graphics.Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    NavigationBar(
        containerColor = containerColor,
        tonalElevation = 0.dp
    ) {
        KidVeoTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                KidVeoTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                KidVeoTab.SHORTS -> if (selected) Icons.Rounded.Bolt else Icons.Outlined.Bolt
                KidVeoTab.SUBSCRIPTIONS -> if (selected) Icons.Rounded.Subscriptions else Icons.Outlined.Subscriptions
                KidVeoTab.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = contentColor,
                    selectedTextColor = contentColor,
                    unselectedIconColor = contentColor.copy(alpha = 0.65f),
                    unselectedTextColor = contentColor.copy(alpha = 0.65f),
                    indicatorColor = if (isDarkTab) {
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    }
                )
            )
        }
    }
}
