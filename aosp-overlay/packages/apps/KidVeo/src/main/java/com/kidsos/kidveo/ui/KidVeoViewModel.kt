package com.kidsos.kidveo.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.kidsos.kidveo.data.KidVeoCatalogRepository
import com.kidsos.kidveo.data.KidVeoPrefsStore
import com.kidsos.kidveo.domain.logic.CatalogFilter
import com.kidsos.kidveo.domain.model.ChannelInfo
import com.kidsos.kidveo.domain.model.KidVeoTab
import com.kidsos.kidveo.domain.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class KidVeoUiState(
    val allVideos: List<VideoItem> = emptyList(),
    val categories: List<String> = listOf(CatalogFilter.ALL_CATEGORY),
    val channels: List<ChannelInfo> = emptyList(),
    val selectedTab: KidVeoTab = KidVeoTab.HOME,
    val selectedCategory: String = CatalogFilter.ALL_CATEGORY,
    val searchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedSubscriptionChannel: String? = null,
    val activeVideo: VideoItem? = null,
    val isWatchExpanded: Boolean = false,
    val isPlayerPlaying: Boolean = false,
    val activeShortIndex: Int = 0,
    val likedIds: Set<String> = emptySet(),
    val savedIds: Set<String> = emptySet(),
    val subscribedChannels: Set<String> = emptySet(),
    val historyIds: List<String> = emptyList(),
    val captionsEnabled: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val loopEnabled: Boolean = false,
    val statusMessage: String? = null
)

class KidVeoViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = KidVeoCatalogRepository(application)
    private val prefs = KidVeoPrefsStore(application)

    private val _uiState = MutableStateFlow(KidVeoUiState())
    val uiState: StateFlow<KidVeoUiState> = _uiState.asStateFlow()

    init {
        val videos = repo.loadCatalog()
        _uiState.value = KidVeoUiState(
            allVideos = videos,
            categories = CatalogFilter.categories(videos),
            channels = CatalogFilter.channels(videos),
            likedIds = prefs.getLikedIds(),
            savedIds = prefs.getSavedIds(),
            subscribedChannels = prefs.getSubscribedChannels(),
            historyIds = prefs.getHistoryIds(),
            captionsEnabled = prefs.isCaptionsEnabled(),
            autoplayEnabled = prefs.isAutoplayEnabled()
        )
    }

    fun resolveVideoUri(video: VideoItem): Uri = repo.resolveVideoUri(video)

    fun selectTab(tab: KidVeoTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                isWatchExpanded = false,
                searchActive = if (tab == KidVeoTab.SHORTS) false else it.searchActive
            )
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(
                searchActive = active,
                searchQuery = if (active) it.searchQuery else ""
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openVideo(video: VideoItem) {
        if (video.isShort) {
            openShortById(video.id)
            return
        }
        val updatedHistory = prefs.recordHistory(video.id)
        _uiState.update {
            it.copy(
                activeVideo = video,
                isWatchExpanded = true,
                isPlayerPlaying = true,
                historyIds = updatedHistory
            )
        }
    }

    fun openShortById(shortId: String) {
        val shorts = CatalogFilter.shortsVideos(_uiState.value.allVideos)
        val idx = shorts.indexOfFirst { it.id == shortId }.coerceAtLeast(0)
        val target = shorts.getOrNull(idx)
        val updatedHistory = if (target != null) prefs.recordHistory(target.id) else _uiState.value.historyIds
        _uiState.update {
            it.copy(
                selectedTab = KidVeoTab.SHORTS,
                isWatchExpanded = false,
                searchActive = false,
                activeShortIndex = idx,
                historyIds = updatedHistory
            )
        }
    }

    fun updateActiveShortIndex(index: Int) {
        val shorts = CatalogFilter.shortsVideos(_uiState.value.allVideos)
        val target = shorts.getOrNull(index)
        val updatedHistory = if (target != null) prefs.recordHistory(target.id) else _uiState.value.historyIds
        _uiState.update { it.copy(activeShortIndex = index, historyIds = updatedHistory) }
    }

    fun minimizeWatch() {
        _uiState.update { it.copy(isWatchExpanded = false) }
    }

    fun expandWatch() {
        if (_uiState.value.activeVideo != null) {
            _uiState.update { it.copy(isWatchExpanded = true) }
        }
    }

    fun closeMiniplayer() {
        _uiState.update {
            it.copy(activeVideo = null, isWatchExpanded = false, isPlayerPlaying = false)
        }
    }

    fun setPlayerPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlayerPlaying = playing) }
    }

    fun toggleLike(videoId: String) {
        val next = CatalogFilter.toggleSet(_uiState.value.likedIds, videoId)
        prefs.saveLikedIds(next)
        val msg = if (next.contains(videoId)) "Added to Liked Videos" else "Removed from Liked Videos"
        _uiState.update { it.copy(likedIds = next, statusMessage = msg) }
    }

    fun toggleSave(videoId: String) {
        val next = CatalogFilter.toggleSet(_uiState.value.savedIds, videoId)
        prefs.saveSavedIds(next)
        val msg = if (next.contains(videoId)) "Saved to Watch Later" else "Removed from Watch Later"
        _uiState.update { it.copy(savedIds = next, statusMessage = msg) }
    }

    fun toggleSubscribe(channelName: String) {
        val next = CatalogFilter.toggleSet(_uiState.value.subscribedChannels, channelName)
        prefs.saveSubscribedChannels(next)
        val msg = if (next.contains(channelName)) "Subscribed to $channelName" else "Unsubscribed from $channelName"
        _uiState.update { it.copy(subscribedChannels = next, statusMessage = msg) }
    }

    fun filterSubscriptionChannel(channelName: String?) {
        _uiState.update { it.copy(selectedSubscriptionChannel = channelName) }
    }

    fun openChannelInSubscriptions(channelName: String) {
        _uiState.update {
            it.copy(
                selectedTab = KidVeoTab.SUBSCRIPTIONS,
                selectedSubscriptionChannel = channelName,
                isWatchExpanded = false,
                searchActive = false
            )
        }
    }

    fun toggleCaptions() {
        val next = !_uiState.value.captionsEnabled
        prefs.setCaptionsEnabled(next)
        _uiState.update {
            it.copy(
                captionsEnabled = next,
                statusMessage = if (next) "Captions turned on" else "Captions turned off"
            )
        }
    }

    fun toggleAutoplay() {
        val next = !_uiState.value.autoplayEnabled
        prefs.setAutoplayEnabled(next)
        _uiState.update { it.copy(autoplayEnabled = next) }
    }

    fun toggleLoop() {
        _uiState.update { it.copy(loopEnabled = !it.loopEnabled) }
    }

    fun clearHistory() {
        prefs.clearHistory()
        _uiState.update { it.copy(historyIds = emptyList(), statusMessage = "Watch history cleared") }
    }

    fun playNextIfAutoplay() {
        val state = _uiState.value
        val current = state.activeVideo ?: return
        if (!state.autoplayEnabled) return
        val next = CatalogFilter.upNextQueue(current, state.allVideos).firstOrNull() ?: return
        openVideo(next)
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
