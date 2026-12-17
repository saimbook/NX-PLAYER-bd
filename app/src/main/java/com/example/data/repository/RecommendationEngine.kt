package com.example.data.repository

import com.example.data.local.PlaybackHistoryEntity
import com.example.model.MediaItem
import com.example.model.MediaType

/**
 * Pure on-device suggestion engine using local watch history and favorites.
 * Performs zero network calls and keeps all signals strictly inside the device.
 */
object RecommendationEngine {

    fun suggestForYou(
        allItems: List<MediaItem>,
        history: List<PlaybackHistoryEntity>,
        favoriteUris: Set<String>,
        maxCount: Int = 12,
    ): List<MediaItem> {
        if (allItems.isEmpty()) return emptyList()
        if (history.isEmpty() && favoriteUris.isEmpty()) return emptyList()

        val itemsByUri = allItems.associateBy { it.uri.toString() }
        val historyByUri = history.associateBy { it.mediaUri }

        val folderWeights = HashMap<String, Double>()
        val artistWeights = HashMap<String, Double>()
        var videoAffinity = 0.0
        var audioAffinity = 0.0

        val nowMs = System.currentTimeMillis()
        history.sortedByDescending { it.updatedAtMs }.forEachIndexed { idx, h ->
            val recencyWeight = 1.0 / (1.0 + idx * 0.35)
            val ageDays = ((nowMs - h.updatedAtMs).coerceAtLeast(0L) / 86_400_000.0)
            val decay = 1.0 / (1.0 + ageDays * 0.15)
            val item = itemsByUri[h.mediaUri] ?: return@forEachIndexed

            val dur = if (item.durationMs > 0L) item.durationMs else h.durationMs
            val completion = if (dur > 0L) (h.positionMs.toDouble() / dur.toDouble()).coerceIn(0.0, 1.0) else 0.5
            val engagement = 0.6 + completion * 0.9
            val score = recencyWeight * decay * engagement

            folderWeights[item.folderId] = (folderWeights[item.folderId] ?: 0.0) + score
            item.artist?.takeIf { it.isNotBlank() }?.lowercase()?.let { artist ->
                artistWeights[artist] = (artistWeights[artist] ?: 0.0) + score
            }
            if (item.mediaType == MediaType.VIDEO) videoAffinity += score else audioAffinity += score
        }

        favoriteUris.forEach { uriStr ->
            val item = itemsByUri[uriStr] ?: return@forEach
            folderWeights[item.folderId] = (folderWeights[item.folderId] ?: 0.0) + 1.5
            item.artist?.takeIf { it.isNotBlank() }?.lowercase()?.let { artist ->
                artistWeights[artist] = (artistWeights[artist] ?: 0.0) + 1.5
            }
            if (item.mediaType == MediaType.VIDEO) videoAffinity += 1.2 else audioAffinity += 1.2
        }

        val preferVideo = videoAffinity >= audioAffinity
        val scored = ArrayList<Pair<MediaItem, Double>>(allItems.size)

        for (item in allItems) {
            val uriStr = item.uri.toString()
            val hist = historyByUri[uriStr]
            val isFavorite = uriStr in favoriteUris
            val folderBoost = (folderWeights[item.folderId] ?: 0.0) * 2.2
            val artistBoost = item.artist?.takeIf { it.isNotBlank() }?.lowercase()?.let {
                (artistWeights[it] ?: 0.0) * 1.8
            } ?: 0.0

            val typeBoost = when {
                preferVideo && item.mediaType == MediaType.VIDEO -> 0.9
                !preferVideo && item.mediaType == MediaType.AUDIO -> 0.9
                else -> 0.15
            }

            val dur = if (item.durationMs > 0L) item.durationMs else (hist?.durationMs ?: 0L)
            val progress = if (hist != null && dur > 0L) {
                (hist.positionMs.toDouble() / dur.toDouble()).coerceIn(0.0, 1.0)
            } else {
                0.0
            }

            // Favor discovery: unwatched items in favorite/watched folders or partially watched items get higher rank
            val noveltyBoost = when {
                hist == null -> 1.4
                progress in 0.05..0.85 -> 1.1
                else -> -0.6
            }
            val favBonus = if (isFavorite) 1.2 else 0.0
            val recencyTieBreak = (item.dateModifiedSec.coerceAtLeast(0L).toDouble() / 1_000_000_000.0).coerceAtMost(0.4)

            val total = folderBoost + artistBoost + typeBoost + noveltyBoost + favBonus + recencyTieBreak
            if (folderBoost > 0.0 || artistBoost > 0.0 || isFavorite || hist != null) {
                scored += item to total
            }
        }

        return scored
            .sortedWith(compareByDescending<Pair<MediaItem, Double>> { it.second }.thenByDescending { it.first.dateModifiedSec })
            .map { it.first }
            .distinctBy { it.uri.toString() }
            .take(maxCount)
    }
}
