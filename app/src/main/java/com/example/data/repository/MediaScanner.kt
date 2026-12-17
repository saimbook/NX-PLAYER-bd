package com.example.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.SafFolderEntity
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.util.PermissionHelper
import java.io.File

object MediaScanner {

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "ts", "m4v", "mpg", "mpeg", "vob",
    )

    private val audioExtensions = setOf(
        "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr", "mid", "midi",
    )

    fun scanMediaStore(context: Context): List<MediaItem> {
        val results = mutableListOf<MediaItem>()
        if (PermissionHelper.hasVideoPermission(context)) {
            results += scanMediaStoreVideos(context.contentResolver)
        }
        if (PermissionHelper.hasAudioPermission(context)) {
            results += scanMediaStoreAudio(context.contentResolver)
        }
        return results
    }

    private fun scanMediaStoreVideos(resolver: ContentResolver): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
        )

        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    if (idCol < 0) continue
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val title = displayName
                        ?: (if (titleCol >= 0) cursor.getString(titleCol) else null)
                        ?: "ভিডিও_$id"
                    val duration = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateMod = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: "video/*"
                    val bucketName = (if (bucketNameCol >= 0) cursor.getString(bucketNameCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: extractParentFolderName(if (dataCol >= 0) cursor.getString(dataCol) else null)
                        ?: "অন্যান্য ভিডিও"
                    val bucketId = (if (bucketIdCol >= 0) cursor.getString(bucketIdCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: "ms_folder_$bucketName"

                    items += MediaItem(
                        id = "ms_v_$id",
                        uri = contentUri,
                        title = title,
                        folderId = "ms_$bucketId",
                        folderName = bucketName,
                        mediaType = MediaType.VIDEO,
                        mimeType = mime,
                        durationMs = duration,
                        sizeBytes = size,
                        dateModifiedSec = dateMod,
                        isSafItem = false,
                    )
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        return items
    }

    private fun scanMediaStoreAudio(resolver: ContentResolver): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_ID)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

        try {
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val bucketIdCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_ID)
                } else -1
                val bucketNameCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1

                while (cursor.moveToNext()) {
                    if (idCol < 0) continue
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val title = displayName
                        ?: (if (titleCol >= 0) cursor.getString(titleCol) else null)
                        ?: "অডিও_$id"
                    val duration = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateMod = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: "audio/*"
                    val bucketName = (if (bucketNameCol >= 0) cursor.getString(bucketNameCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: extractParentFolderName(if (dataCol >= 0) cursor.getString(dataCol) else null)
                        ?: "অন্যান্য অডিও"
                    val bucketId = (if (bucketIdCol >= 0) cursor.getString(bucketIdCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: "ms_folder_$bucketName"
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                    val albumId = if (albumIdCol >= 0 && !cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else null
                    val cleanArtist = rawArtist?.trim()?.takeIf {
                        it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                    }
                    val cleanAlbum = rawAlbum?.trim()?.takeIf {
                        it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                    }

                    items += MediaItem(
                        id = "ms_a_$id",
                        uri = contentUri,
                        title = title,
                        folderId = "ms_$bucketId",
                        folderName = bucketName,
                        mediaType = MediaType.AUDIO,
                        mimeType = mime,
                        durationMs = duration,
                        sizeBytes = size,
                        dateModifiedSec = dateMod,
                        isSafItem = false,
                        artist = cleanArtist,
                        album = cleanAlbum,
                        albumId = albumId,
                    )
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        return items
    }

    fun scanSafFolder(context: Context, safFolder: SafFolderEntity): List<MediaItem> {
        val treeUri = runCatching { Uri.parse(safFolder.treeUri) }.getOrNull() ?: return emptyList()
        val resolver = context.contentResolver
        val collected = mutableListOf<MediaItem>()

        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return emptyList()
        }

        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)
        val visited = HashSet<String>()

        while (queue.isNotEmpty()) {
            val (docId, depth) = queue.removeFirst()
            if (!visited.add(docId) || depth > 4) continue

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )

            val subPending = mutableListOf<MediaItem>()
            val srtMap = HashMap<String, Uri>()

            try {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        if (idCol < 0) continue
                        val childId = cursor.getString(idCol) ?: continue
                        val name = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: childId
                        val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: ""
                        val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) {
                            cursor.getLong(sizeCol).coerceAtLeast(0L)
                        } else 0L
                        val modMs = if (modCol >= 0 && !cursor.isNull(modCol)) {
                            cursor.getLong(modCol).coerceAtLeast(0L)
                        } else 0L

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < 4) {
                                queue.add(childId to (depth + 1))
                            }
                            continue
                        }

                        val ext = name.substringAfterLast('.', "").lowercase()
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                        if (ext == "srt") {
                            val base = name.substringBeforeLast('.').lowercase()
                            srtMap[base] = docUri
                            continue
                        }

                        val mediaType = classifyMediaType(mime, ext) ?: continue
                        subPending += MediaItem(
                            id = "saf_${treeUri.hashCode()}_$childId",
                            uri = docUri,
                            title = name,
                            folderId = "saf_${safFolder.treeUri}",
                            folderName = safFolder.displayName,
                            mediaType = mediaType,
                            mimeType = mime.ifBlank {
                                if (mediaType == MediaType.VIDEO) "video/*" else "audio/*"
                            },
                            durationMs = 0L,
                            sizeBytes = size,
                            dateModifiedSec = modMs / 1000L,
                            isSafItem = true,
                        )
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }

            for (item in subPending) {
                val base = item.title.substringBeforeLast('.').lowercase()
                collected += item.copy(pairedSubtitleUri = srtMap[base])
            }
        }
        return collected
    }

    fun resolveSafFolderName(context: Context, treeUri: Uri): String {
        try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
        }
        return treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: "যুক্ত ফোল্ডার"
    }

    fun resolveExternalUri(context: Context, uri: Uri, mimeHint: String?): MediaItem {
        var displayName: String? = null
        var sizeBytes = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        } catch (_: Exception) {
        }

        val resolvedTitle = displayName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "বাহ্যিক মিডিয়া"
        val resolvedMime = mimeHint?.takeIf { it.isNotBlank() }
            ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
            ?: ""
        val ext = resolvedTitle.substringAfterLast('.', "").lowercase()
        val mediaType = classifyMediaType(resolvedMime, ext) ?: MediaType.VIDEO

        return MediaItem(
            id = "ext_${uri.toString().hashCode()}",
            uri = uri,
            title = resolvedTitle,
            folderId = "external",
            folderName = "বাইরের অ্যাপ",
            mediaType = mediaType,
            mimeType = resolvedMime.ifBlank {
                if (mediaType == MediaType.VIDEO) "video/*" else "audio/*"
            },
            durationMs = 0L,
            sizeBytes = sizeBytes,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            isSafItem = uri.scheme == ContentResolver.SCHEME_CONTENT,
        )
    }

    private fun classifyMediaType(mime: String, ext: String): MediaType? {
        return when {
            mime.startsWith("video/") -> MediaType.VIDEO
            mime.startsWith("audio/") -> MediaType.AUDIO
            ext in videoExtensions -> MediaType.VIDEO
            ext in audioExtensions -> MediaType.AUDIO
            else -> null
        }
    }

    private fun extractParentFolderName(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return runCatching { File(path).parentFile?.name?.takeIf { it.isNotBlank() } }.getOrNull()
    }
}
