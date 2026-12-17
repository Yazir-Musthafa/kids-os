package com.kidsos.kidveo.data

import android.content.Context
import android.content.SharedPreferences

class KidVeoPrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_SUBSCRIBED_CHANNELS)) {
            prefs.edit()
                .putStringSet(KEY_SUBSCRIBED_CHANNELS, DEFAULT_SUBSCRIPTIONS)
                .apply()
        }
    }

    fun getLikedIds(): Set<String> =
        prefs.getStringSet(KEY_LIKED_IDS, emptySet())?.toSet() ?: emptySet()

    fun saveLikedIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_LIKED_IDS, ids).apply()
    }

    fun getSavedIds(): Set<String> =
        prefs.getStringSet(KEY_SAVED_IDS, emptySet())?.toSet() ?: emptySet()

    fun saveSavedIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SAVED_IDS, ids).apply()
    }

    fun getSubscribedChannels(): Set<String> =
        prefs.getStringSet(KEY_SUBSCRIBED_CHANNELS, emptySet())?.toSet() ?: emptySet()

    fun saveSubscribedChannels(channels: Set<String>) {
        prefs.edit().putStringSet(KEY_SUBSCRIBED_CHANNELS, channels).apply()
    }

    fun getHistoryIds(): List<String> {
        val raw = prefs.getString(KEY_HISTORY_ORDER, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    fun recordHistory(videoId: String): List<String> {
        val updated = (listOf(videoId) + getHistoryIds().filterNot { it == videoId }).take(MAX_HISTORY)
        prefs.edit().putString(KEY_HISTORY_ORDER, updated.joinToString(",")).apply()
        return updated
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY_ORDER).apply()
    }

    fun isCaptionsEnabled(): Boolean = prefs.getBoolean(KEY_CAPTIONS, true)

    fun setCaptionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAPTIONS, enabled).apply()
    }

    fun isAutoplayEnabled(): Boolean = prefs.getBoolean(KEY_AUTOPLAY, true)

    fun setAutoplayEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOPLAY, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "kidveo_prefs"
        private const val KEY_LIKED_IDS = "liked_ids"
        private const val KEY_SAVED_IDS = "saved_ids"
        private const val KEY_SUBSCRIBED_CHANNELS = "subscribed_channels"
        private const val KEY_HISTORY_ORDER = "history_order"
        private const val KEY_CAPTIONS = "captions_enabled"
        private const val KEY_AUTOPLAY = "autoplay_enabled"
        private const val MAX_HISTORY = 24
        private val DEFAULT_SUBSCRIPTIONS = setOf(
            "Sky Science Kids",
            "Number Buddies",
            "Earth Explorers",
            "Melody Meadow"
        )
    }
}
