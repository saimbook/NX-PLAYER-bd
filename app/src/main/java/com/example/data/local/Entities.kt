package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey val mediaUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "saf_folders")
data class SafFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAtMs: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long,
)

@Entity(
    tableName = "playlist_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId")],
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val mediaUri: String,
    val title: String,
    val mediaType: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val addedAtMs: Long,
)

@Entity(tableName = "private_media")
data class PrivateMediaEntity(
    @PrimaryKey val mediaUri: String,
    val title: String,
    val mediaType: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val addedAtMs: Long,
)

@Entity(tableName = "downloads")
data class DownloadEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val downloadManagerId: Long,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val mediaType: String,
    val status: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val localUri: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long,
)

@Entity(tableName = "favorite_media")
data class FavoriteMediaEntity(
    @PrimaryKey val mediaUri: String,
    val title: String,
    val mediaType: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val artist: String? = null,
    val album: String? = null,
    val albumId: Long? = null,
    val addedAtMs: Long,
)

@Entity(
    tableName = "video_bookmarks",
    indices = [Index("mediaUri")],
)
data class VideoBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaUri: String,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long,
)
