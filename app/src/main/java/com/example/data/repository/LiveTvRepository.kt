package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class LiveTvCategory {
    ALL,
    BANGLADESH,
    NEWS,
    SPORTS,
    FAVORITES,
}

data class LiveTvChannel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val category: String = "বাংলাদেশ",
)

object LiveTvRepository {

    const val LIVE_TV_FOLDER_ID = "live_tv"

    suspend fun loadChannelsFromAssets(context: Context): List<LiveTvChannel> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("channels.json").bufferedReader(Charsets.UTF_8).use { reader ->
                    parseChannelsJson(reader.readText())
                }
            }.getOrDefault(emptyList())
        }

    fun parseChannelsJson(rawJson: String): List<LiveTvChannel> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()

        val array = runCatching {
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("channels") ?: JSONArray()
                else -> JSONArray()
            }
        }.getOrNull() ?: return emptyList()

        val result = ArrayList<LiveTvChannel>(array.length())
        val seenIds = HashSet<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val streamUrl = obj.optString("streamUrl")
                .ifBlank { obj.optString("url") }
                .trim()

            if (name.isBlank() || (!streamUrl.startsWith("http://", ignoreCase = true) && !streamUrl.startsWith("https://", ignoreCase = true))) {
                continue
            }

            val rawId = obj.optString("id").trim().ifBlank {
                "${name.lowercase()}_${streamUrl.hashCode()}"
            }
            if (!seenIds.add(rawId)) continue

            val logo = obj.optString("logoUrl")
                .ifBlank { obj.optString("logo") }
                .trim()
                .takeIf { it.isNotBlank() }

            val category = obj.optString("category").trim().ifBlank { "বাংলাদেশ" }
            result += LiveTvChannel(
                id = rawId,
                name = name,
                streamUrl = streamUrl,
                logoUrl = logo,
                category = category,
            )
        }
        return result
    }

    fun matchesCategory(
        channel: LiveTvChannel,
        selected: LiveTvCategory,
        favoriteChannelIds: Set<String>,
    ): Boolean {
        val cat = channel.category.trim().lowercase()
        return when (selected) {
            LiveTvCategory.ALL -> true
            LiveTvCategory.FAVORITES -> channel.id in favoriteChannelIds
            LiveTvCategory.BANGLADESH -> cat.contains("বাংলাদেশ") || cat.contains("bangladesh") || cat == "bd"
            LiveTvCategory.NEWS -> cat.contains("সংবাদ") || cat.contains("news")
            LiveTvCategory.SPORTS -> cat.contains("খেলা") || cat.contains("sports") || cat.contains("sport")
        }
    }

    fun toMediaItem(channel: LiveTvChannel): MediaItem {
        return MediaItem(
            id = "livetv_${channel.id}",
            uri = Uri.parse(channel.streamUrl),
            title = channel.name,
            folderId = LIVE_TV_FOLDER_ID,
            folderName = "লাইভ টিভি",
            mediaType = MediaType.VIDEO,
            mimeType = "application/x-mpegURL",
            durationMs = 0L,
            sizeBytes = 0L,
            dateModifiedSec = 0L,
            isSafItem = false,
        )
    }
}
