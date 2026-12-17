package com.example.model

import android.net.Uri

enum class MediaType {
    VIDEO,
    AUDIO,
}

enum class MediaFilter {
    ALL,
    VIDEO,
    AUDIO,
}

enum class SortOption {
    NAME,
    DATE,
    SIZE,
}

enum class SortDirection {
    ASCENDING,
    DESCENDING,
}

enum class LibraryTab {
    FOLDERS,
    ALL_FILES,
    MUSIC,
    PLAYLISTS,
    DOWNLOADER,
}

enum class MusicSubTab {
    SONGS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class AspectMode {
    FIT,
    FILL,
    CROP,
}

enum class DecoderMode {
    AUTO,
    HARDWARE,
    SOFTWARE,
}

enum class DownloadStatus {
    PENDING,
    RUNNING,
    PAUSED,
    SUCCESSFUL,
    FAILED,
    CANCELLED,
}

data class MediaItem(
    val id: String,
    val uri: Uri,
    val title: String,
    val folderId: String,
    val folderName: String,
    val mediaType: MediaType,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val isSafItem: Boolean = false,
    val pairedSubtitleUri: Uri? = null,
    val resumePositionMs: Long = 0L,
    val lastKnownDurationMs: Long = 0L,
    val artist: String? = null,
    val album: String? = null,
    val albumId: Long? = null,
) {
    val effectiveDurationMs: Long
        get() = if (durationMs > 0L) durationMs else lastKnownDurationMs

    val progressFraction: Float
        get() {
            val total = effectiveDurationMs
            if (total <= 0L || resumePositionMs <= 0L) return 0f
            return (resumePositionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

data class MediaFolder(
    val id: String,
    val name: String,
    val videoCount: Int,
    val audioCount: Int,
    val totalSizeBytes: Long,
    val latestDateSec: Long,
    val isSafFolder: Boolean,
    val safTreeUri: Uri? = null,
    val items: List<MediaItem>,
)

data class MusicAlbum(
    val id: String,
    val name: String,
    val artist: String,
    val albumId: Long?,
    val songs: List<MediaItem>,
)

data class MusicArtist(
    val id: String,
    val name: String,
    val albumCount: Int,
    val songs: List<MediaItem>,
)

data class TrackOption(
    val id: Int,
    val name: String,
)

data class MediaPlaylist(
    val id: Long,
    val name: String,
    val items: List<MediaItem>,
)

data class DownloadTaskItem(
    val id: Long,
    val downloadManagerId: Long,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val mediaType: MediaType,
    val status: DownloadStatus,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val localUri: String?,
    val errorMessage: String?,
    val createdAtMs: Long,
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
}
