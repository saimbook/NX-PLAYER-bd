package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM playback_history")
    fun observePlaybackHistory(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun getPlaybackPosition(mediaUri: String): PlaybackHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybackPosition(entry: PlaybackHistoryEntity)

    @Query("SELECT * FROM saf_folders ORDER BY addedAtMs DESC")
    fun observeSafFolders(): Flow<List<SafFolderEntity>>

    @Query("SELECT * FROM saf_folders ORDER BY addedAtMs DESC")
    suspend fun getSafFoldersOnce(): List<SafFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafFolder(folder: SafFolderEntity)

    @Query("DELETE FROM saf_folders WHERE treeUri = :treeUri")
    suspend fun deleteSafFolder(treeUri: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_items ORDER BY addedAtMs ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaUri = :mediaUri")
    suspend fun removePlaylistItem(playlistId: Long, mediaUri: String)

    // Private Folder
    @Query("SELECT * FROM private_media ORDER BY addedAtMs DESC")
    fun observePrivateMedia(): Flow<List<PrivateMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrivateMedia(entry: PrivateMediaEntity)

    @Query("DELETE FROM private_media WHERE mediaUri = :mediaUri")
    suspend fun deletePrivateMedia(mediaUri: String)

    @Query("DELETE FROM playback_history WHERE mediaUri = :mediaUri")
    suspend fun deleteHistoryByUri(mediaUri: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearPlaybackHistory()

    @Query("DELETE FROM playback_history")
    suspend fun clearPlaybackHistory()

    @Query("DELETE FROM playlist_items WHERE mediaUri = :mediaUri")
    suspend fun deletePlaylistItemsByUri(mediaUri: String)

    @Query("UPDATE playlist_items SET title = :newTitle WHERE mediaUri = :mediaUri")
    suspend fun renamePlaylistItemsByUri(mediaUri: String, newTitle: String)

    @Query("UPDATE private_media SET title = :newTitle WHERE mediaUri = :mediaUri")
    suspend fun renamePrivateMediaByUri(mediaUri: String, newTitle: String)

    // Downloader
    @Query("SELECT * FROM downloads ORDER BY createdAtMs DESC")
    fun observeDownloads(): Flow<List<DownloadEntryEntity>>

    @Query("SELECT * FROM downloads ORDER BY createdAtMs DESC")
    suspend fun getDownloadsOnce(): List<DownloadEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(entry: DownloadEntryEntity): Long

    @Query(
        "UPDATE downloads SET downloadManagerId = :dmId, status = :status, downloadedBytes = :downloaded, totalBytes = :total, localUri = :localUri, errorMessage = :error WHERE id = :id",
    )
    suspend fun updateDownloadState(
        id: Long,
        dmId: Long,
        status: String,
        downloaded: Long,
        total: Long,
        localUri: String?,
        error: String?,
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownloadById(id: Long)

    // Favorites
    @Query("SELECT * FROM favorite_media ORDER BY addedAtMs DESC")
    fun observeFavorites(): Flow<List<FavoriteMediaEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_media WHERE mediaUri = :mediaUri)")
    suspend fun isFavorite(mediaUri: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entry: FavoriteMediaEntity)

    @Query("DELETE FROM favorite_media WHERE mediaUri = :mediaUri")
    suspend fun deleteFavorite(mediaUri: String)

    @Query("UPDATE favorite_media SET title = :newTitle WHERE mediaUri = :mediaUri")
    suspend fun renameFavoriteByUri(mediaUri: String, newTitle: String)

    // Bookmarks
    @Query("SELECT * FROM video_bookmarks WHERE mediaUri = :mediaUri ORDER BY positionMs ASC")
    fun observeBookmarksForUri(mediaUri: String): Flow<List<VideoBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entry: VideoBookmarkEntity): Long

    @Query("DELETE FROM video_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("DELETE FROM video_bookmarks WHERE mediaUri = :mediaUri")
    suspend fun deleteBookmarksByUri(mediaUri: String)
}
