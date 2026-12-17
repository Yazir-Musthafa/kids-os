package com.kidsos.kidveo.data

import android.content.Context
import android.net.Uri
import com.kidsos.kidveo.domain.model.VideoItem
import org.json.JSONArray

class KidVeoCatalogRepository(private val context: Context) {

    fun loadCatalog(): List<VideoItem> {
        val rawJson = context.assets.open(CATALOG_ASSET).bufferedReader().use { it.readText() }
        val array = JSONArray(rawJson)
        return List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            val captionsJson = obj.optJSONArray("captions")
            val captions = if (captionsJson != null) {
                List(captionsJson.length()) { cIdx -> captionsJson.optString(cIdx) }
                    .filter { it.isNotBlank() }
            } else {
                emptyList()
            }
            VideoItem(
                id = obj.getString("id"),
                title = obj.getString("title"),
                channelName = obj.getString("channelName"),
                channelBadge = obj.getString("channelBadge"),
                channelColorHex = obj.getString("channelColor"),
                category = obj.getString("category"),
                durationLabel = obj.getString("durationLabel"),
                viewsLabel = obj.getString("viewsLabel"),
                description = obj.getString("description"),
                thumbnailAsset = obj.getString("thumbnailAsset"),
                rawResName = obj.getString("rawResName"),
                isShort = obj.optBoolean("isShort", false),
                captions = captions
            )
        }
    }

    fun resolveVideoUri(video: VideoItem): Uri {
        val resId = context.resources.getIdentifier(video.rawResName, "raw", context.packageName)
        return Uri.parse("android.resource://${context.packageName}/$resId")
    }

    companion object {
        private const val CATALOG_ASSET = "kidveo_catalog.json"
    }
}
