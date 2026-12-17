package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.FavoriteMediaEntity
import com.example.data.local.MediaDao
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.local.PrivateMediaEntity
import com.example.data.local.SafFolderEntity
import com.example.data.local.VideoBookmarkEntity
import com.example.model.MediaFolder
import com.example.model.MediaItem
import com.example.model.MediaPlaylist
import com.example.model.MediaType
import com.example.model.SortDirection
import com.example.model.SortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MediaRepository(
    private val context: Context,
    private val mediaDao: MediaDao,
) {
    private val prefs = context.getSharedPreferences("drishya_prefs", Context.MODE_PRIVATE)

    val playbackHistoryFlow: Flow<List<PlaybackHistoryEntity>> = mediaDao.observePlaybackHistory()
    val safFoldersFlow: Flow<List<SafFolderEntity>> = mediaDao.observeSafFolders()
    val playlistsFlow: Flow<List<PlaylistEntity>> = mediaDao.observePlaylists()
    val playlistItemsFlow: Flow<List<PlaylistItemEntity>> = mediaDao.observeAllPlaylistItems()
    val privateMediaFlow: Flow<List<PrivateMediaEntity>> = mediaDao.observePrivateMedia()
    val favoritesFlow: Flow<List<FavoriteMediaEntity>> = mediaDao.observeFavorites()

    fun loadSortOption(): SortOption {
        val name = prefs.getString("sort_option", SortOption.DATE.name)
        return SortOption.entries.firstOrNull { it.name == name } ?: SortOption.DATE
    }

    fun loadSortDirection(): SortDirection {
        val name = prefs.getString("sort_direction", SortDirection.DESCENDING.name)
        return SortDirection.entries.firstOrNull { it.name == name } ?: SortDirection.DESCENDING
    }

    fun saveSortPreference(option: SortOption, direction: SortDirection) {
        prefs.edit()
            .putString("sort_option", option.name)
            .putString("sort_direction", direction.name)
            .apply()
    }

    suspend fun scanAllMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val mediaStoreItems = MediaScanner.scanMediaStore(context)
        val safFolders = mediaDao.getSafFoldersOnce()
        val safItems = safFolders.flatMap { folder ->
            MediaScanner.scanSafFolder(context, folder)
        }
        // Deduplicate by URI string, keeping SAF item metadata if added manually
        val seenUris = HashSet<String>()
        val combined = ArrayList<MediaItem>(mediaStoreItems.size + safItems.size)
        for (item in safItems) {
            if (seenUris.add(item.uri.toString())) {
                combined += item
            }
        }
        for (item in mediaStoreItems) {
            if (seenUris.add(item.uri.toString())) {
                combined += item
            }
        }
        combined
    }

    suspend fun addSafFolder(treeUri: Uri): SafFolderEntity = withContext(Dispatchers.IO) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        val displayName = MediaScanner.resolveSafFolderName(context, treeUri)
        val entity = SafFolderEntity(
            treeUri = treeUri.toString(),
            displayName = displayName,
            addedAtMs = System.currentTimeMillis(),
        )
        mediaDao.insertSafFolder(entity)
        entity
    }

    suspend fun removeSafFolder(treeUriString: String) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(treeUriString)
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        mediaDao.deleteSafFolder(treeUriString)
    }

    suspend fun getSavedPosition(uri: Uri): PlaybackHistoryEntity? = withContext(Dispatchers.IO) {
        mediaDao.getPlaybackPosition(uri.toString())
    }

    suspend fun savePlaybackPosition(uri: Uri, positionMs: Long, durationMs: Long) {
        withContext(Dispatchers.IO) {
            mediaDao.upsertPlaybackPosition(
                PlaybackHistoryEntity(
                    mediaUri = uri.toString(),
                    positionMs = positionMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L),
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        mediaDao.clearPlaybackHistory()
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        mediaDao.clearPlaybackHistory()
    }

    fun resolveExternalItem(uri: Uri, mimeType: String?): MediaItem {
        return MediaScanner.resolveExternalUri(context, uri, mimeType)
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        mediaDao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        mediaDao.deletePlaylist(playlistId)
    }

    suspend fun addItemToPlaylist(playlistId: Long, item: MediaItem) = withContext(Dispatchers.IO) {
        mediaDao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaUri = item.uri.toString(),
                title = item.title,
                mediaType = item.mediaType.name,
                mimeType = item.mimeType,
                durationMs = item.effectiveDurationMs,
                sizeBytes = item.sizeBytes,
                folderName = item.folderName,
                addedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun removeItemFromPlaylist(playlistId: Long, mediaUri: String) = withContext(Dispatchers.IO) {
        mediaDao.removePlaylistItem(playlistId, mediaUri)
    }

    suspend fun lockInPrivate(item: MediaItem) = withContext(Dispatchers.IO) {
        mediaDao.insertPrivateMedia(
            PrivateMediaEntity(
                mediaUri = item.uri.toString(),
                title = item.title,
                mediaType = item.mediaType.name,
                mimeType = item.mimeType,
                durationMs = item.effectiveDurationMs,
                sizeBytes = item.sizeBytes,
                folderName = item.folderName,
                addedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun unlockFromPrivate(mediaUri: String) = withContext(Dispatchers.IO) {
        mediaDao.deletePrivateMedia(mediaUri)
    }

    suspend fun isFavorite(mediaUri: String): Boolean = withContext(Dispatchers.IO) {
        mediaDao.isFavorite(mediaUri)
    }

    suspend fun toggleFavorite(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val uriStr = item.uri.toString()
        val exists = mediaDao.isFavorite(uriStr)
        if (exists) {
            mediaDao.deleteFavorite(uriStr)
            false
        } else {
            mediaDao.insertFavorite(
                FavoriteMediaEntity(
                    mediaUri = uriStr,
                    title = item.title,
                    mediaType = item.mediaType.name,
                    mimeType = item.mimeType,
                    durationMs = item.effectiveDurationMs,
                    sizeBytes = item.sizeBytes,
                    folderName = item.folderName,
                    artist = item.artist,
                    album = item.album,
                    albumId = item.albumId,
                    addedAtMs = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    fun observeBookmarks(mediaUri: String): Flow<List<VideoBookmarkEntity>> =
        mediaDao.observeBookmarksForUri(mediaUri)

    suspend fun addBookmark(mediaUri: String, positionMs: Long, label: String): Long =
        withContext(Dispatchers.IO) {
            mediaDao.insertBookmark(
                VideoBookmarkEntity(
                    mediaUri = mediaUri,
                    positionMs = positionMs.coerceAtLeast(0L),
                    label = label.trim(),
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
        }

    suspend fun deleteBookmark(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.deleteBookmarkById(id)
    }

    suspend fun syncMediaDeleted(mediaUri: String) = withContext(Dispatchers.IO) {
        mediaDao.deleteHistoryByUri(mediaUri)
        mediaDao.deletePlaylistItemsByUri(mediaUri)
        mediaDao.deletePrivateMedia(mediaUri)
        mediaDao.deleteFavorite(mediaUri)
        mediaDao.deleteBookmarksByUri(mediaUri)
    }

    suspend fun syncMediaRenamed(mediaUri: String, newTitle: String) = withContext(Dispatchers.IO) {
        mediaDao.renamePlaylistItemsByUri(mediaUri, newTitle)
        mediaDao.renamePrivateMediaByUri(mediaUri, newTitle)
        mediaDao.renameFavoriteByUri(mediaUri, newTitle)
    }

    fun mapFavoriteItems(
        entities: List<FavoriteMediaEntity>,
        historyMap: Map<String, PlaybackHistoryEntity>,
        privateUriSet: Set<String>,
    ): List<MediaItem> {
        return entities.mapNotNull { row ->
            if (row.mediaUri in privateUriSet) return@mapNotNull null
            val uri = runCatching { Uri.parse(row.mediaUri) }.getOrNull() ?: return@mapNotNull null
            val history = historyMap[row.mediaUri]
            MediaItem(
                id = "fav_${row.mediaUri.hashCode()}",
                uri = uri,
                title = row.title,
                folderId = "favorites",
                folderName = row.folderName,
                mediaType = if (row.mediaType == MediaType.AUDIO.name) MediaType.AUDIO else MediaType.VIDEO,
                mimeType = row.mimeType,
                durationMs = row.durationMs,
                sizeBytes = row.sizeBytes,
                dateModifiedSec = row.addedAtMs / 1000L,
                resumePositionMs = history?.positionMs ?: 0L,
                lastKnownDurationMs = history?.durationMs ?: 0L,
                artist = row.artist,
                album = row.album,
                albumId = row.albumId,
            )
        }
    }

    fun mapPrivateItems(
        entities: List<PrivateMediaEntity>,
        historyMap: Map<String, PlaybackHistoryEntity>,
    ): List<MediaItem> {
        return entities.mapNotNull { row ->
            val uri = runCatching { Uri.parse(row.mediaUri) }.getOrNull() ?: return@mapNotNull null
            val history = historyMap[row.mediaUri]
            MediaItem(
                id = "priv_${row.mediaUri.hashCode()}",
                uri = uri,
                title = row.title,
                folderId = "private_vault",
                folderName = row.folderName,
                mediaType = if (row.mediaType == MediaType.AUDIO.name) MediaType.AUDIO else MediaType.VIDEO,
                mimeType = row.mimeType,
                durationMs = row.durationMs,
                sizeBytes = row.sizeBytes,
                dateModifiedSec = row.addedAtMs / 1000L,
                resumePositionMs = history?.positionMs ?: 0L,
                lastKnownDurationMs = history?.durationMs ?: 0L,
            )
        }
    }

    fun buildPlaylists(
        entities: List<PlaylistEntity>,
        itemEntities: List<PlaylistItemEntity>,
        historyMap: Map<String, PlaybackHistoryEntity>,
    ): List<MediaPlaylist> {
        val itemsByPlaylist = itemEntities.groupBy { it.playlistId }
        return entities.map { entity ->
            val mappedItems = itemsByPlaylist[entity.id].orEmpty().mapNotNull { row ->
                val uri = runCatching { Uri.parse(row.mediaUri) }.getOrNull() ?: return@mapNotNull null
                val history = historyMap[row.mediaUri]
                MediaItem(
                    id = "pl_${entity.id}_${row.id}",
                    uri = uri,
                    title = row.title,
                    folderId = "pl_${entity.id}",
                    folderName = entity.name,
                    mediaType = if (row.mediaType == MediaType.AUDIO.name) MediaType.AUDIO else MediaType.VIDEO,
                    mimeType = row.mimeType,
                    durationMs = row.durationMs,
                    sizeBytes = row.sizeBytes,
                    dateModifiedSec = row.addedAtMs / 1000L,
                    resumePositionMs = history?.positionMs ?: 0L,
                    lastKnownDurationMs = history?.durationMs ?: 0L,
                )
            }
            MediaPlaylist(
                id = entity.id,
                name = entity.name,
                items = mappedItems,
            )
        }
    }

    fun buildMusicAlbums(audioItems: List<MediaItem>): List<com.example.model.MusicAlbum> {
        val unknownAlbum = context.getString(com.example.R.string.unknown_album)
        val unknownArtist = context.getString(com.example.R.string.unknown_artist)
        return audioItems
            .groupBy { item ->
                val albumKey = item.album?.takeIf { it.isNotBlank() } ?: unknownAlbum
                val idPart = item.albumId?.toString() ?: albumKey.lowercase()
                "${idPart}_${albumKey.lowercase()}"
            }
            .map { (id, songs) ->
                val first = songs.first()
                com.example.model.MusicAlbum(
                    id = id,
                    name = first.album?.takeIf { it.isNotBlank() } ?: unknownAlbum,
                    artist = first.artist?.takeIf { it.isNotBlank() } ?: unknownArtist,
                    albumId = first.albumId,
                    songs = songs,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun buildMusicArtists(audioItems: List<MediaItem>): List<com.example.model.MusicArtist> {
        val unknownArtist = context.getString(com.example.R.string.unknown_artist)
        return audioItems
            .groupBy { item ->
                (item.artist?.takeIf { it.isNotBlank() } ?: unknownArtist).lowercase()
            }
            .map { (key, songs) ->
                val displayName = songs.first().artist?.takeIf { it.isNotBlank() } ?: unknownArtist
                val albumCount = songs.map { it.album?.ifBlank { "unknown" } ?: "unknown" }.distinct().size
                com.example.model.MusicArtist(
                    id = "artist_$key",
                    name = displayName,
                    albumCount = albumCount,
                    songs = songs,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun buildFolders(
        items: List<MediaItem>,
        safFolders: List<SafFolderEntity>,
    ): List<MediaFolder> {
        val grouped = items.groupBy { it.folderId }
        val result = mutableListOf<MediaFolder>()
        val safMap = safFolders.associateBy { "saf_${it.treeUri}" }

        for ((folderId, folderItems) in grouped) {
            val first = folderItems.first()
            val safEntity = safMap[folderId]
            result += MediaFolder(
                id = folderId,
                name = safEntity?.displayName ?: first.folderName,
                videoCount = folderItems.count { it.mediaType == MediaType.VIDEO },
                audioCount = folderItems.count { it.mediaType == MediaType.AUDIO },
                totalSizeBytes = folderItems.sumOf { it.sizeBytes },
                latestDateSec = folderItems.maxOfOrNull { it.dateModifiedSec } ?: 0L,
                isSafFolder = safEntity != null || first.isSafItem,
                safTreeUri = safEntity?.let { runCatching { Uri.parse(it.treeUri) }.getOrNull() },
                items = folderItems,
            )
        }

        // Also include manually added SAF folders even if empty so the user sees them & can remove
        for (saf in safFolders) {
            val fId = "saf_${saf.treeUri}"
            if (fId !in grouped) {
                result += MediaFolder(
                    id = fId,
                    name = saf.displayName,
                    videoCount = 0,
                    audioCount = 0,
                    totalSizeBytes = 0L,
                    latestDateSec = saf.addedAtMs / 1000L,
                    isSafFolder = true,
                    safTreeUri = runCatching { Uri.parse(saf.treeUri) }.getOrNull(),
                    items = emptyList(),
                )
            }
        }
        return result
    }
}
