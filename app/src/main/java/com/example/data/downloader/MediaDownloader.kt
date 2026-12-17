package com.example.data.downloader

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.example.data.local.DownloadEntryEntity
import com.example.data.local.MediaDao
import com.example.model.DownloadStatus
import com.example.model.DownloadTaskItem
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface DownloadEnqueueResult {
    data class Enqueued(val id: Long) : DownloadEnqueueResult
    data class Invalid(val message: String) : DownloadEnqueueResult
}

class MediaDownloader(
    private val context: Context,
    private val mediaDao: MediaDao,
) {
    private val appContext = context.applicationContext
    private val downloadManager = appContext.getSystemService(DownloadManager::class.java)
    private val downloaderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencySemaphore = Semaphore(3)

    private val partDir: File by lazy {
        File(appContext.filesDir, "nx_dl_parts").apply { mkdirs() }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pauseRequestedIds = ConcurrentHashMap.newKeySet<Long>()
    private val cancelRequestedIds = ConcurrentHashMap.newKeySet<Long>()

    @Volatile
    var onDownloadCompleted: (() -> Unit)? = null

    val downloadsFlow: Flow<List<DownloadTaskItem>> = mediaDao.observeDownloads().map { rows ->
        rows.map { row ->
            DownloadTaskItem(
                id = row.id,
                downloadManagerId = row.downloadManagerId,
                url = row.url,
                fileName = row.fileName,
                mimeType = row.mimeType,
                mediaType = if (row.mediaType == MediaType.AUDIO.name) MediaType.AUDIO else MediaType.VIDEO,
                status = DownloadStatus.entries.firstOrNull { it.name == row.status } ?: DownloadStatus.PENDING,
                downloadedBytes = row.downloadedBytes,
                totalBytes = row.totalBytes,
                localUri = row.localUri,
                errorMessage = row.errorMessage,
                createdAtMs = row.createdAtMs,
            )
        }
    }

    suspend fun recoverInterruptedDownloads() = withContext(Dispatchers.IO) {
        val rows = mediaDao.getDownloadsOnce()
        for (row in rows) {
            if (row.downloadManagerId == 0L &&
                (row.status == DownloadStatus.RUNNING.name || row.status == DownloadStatus.PENDING.name) &&
                !activeJobs.containsKey(row.id)
            ) {
                val partFile = partFileFor(row.id)
                val existingBytes = if (partFile.exists()) partFile.length() else row.downloadedBytes
                mediaDao.updateDownloadState(
                    id = row.id,
                    dmId = 0L,
                    status = DownloadStatus.PAUSED.name,
                    downloaded = existingBytes,
                    total = row.totalBytes,
                    localUri = row.localUri,
                    error = null,
                )
            }
        }
    }

    suspend fun enqueueDownload(rawInput: String): DownloadEnqueueResult = withContext(Dispatchers.IO) {
        val cleanUrl = extractHttpUrl(rawInput)
            ?: return@withContext DownloadEnqueueResult.Invalid("সঠিক http:// বা https:// লিংক দিন")

        val parsed = runCatching { Uri.parse(cleanUrl) }.getOrNull()
        if (parsed == null || parsed.host.isNullOrBlank()) {
            return@withContext DownloadEnqueueResult.Invalid("লিংকটি সঠিক নয়")
        }

        val (fileName, mimeType, mediaType) = inferFileDetails(parsed)

        val rowId = mediaDao.insertDownload(
            DownloadEntryEntity(
                downloadManagerId = 0L,
                url = cleanUrl,
                fileName = fileName,
                mimeType = mimeType,
                mediaType = mediaType.name,
                status = DownloadStatus.PENDING.name,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        launchTransfer(rowId, cleanUrl, fileName, mimeType, mediaType, expectedTotal = 0L, resumeFromBytes = 0L)
        DownloadEnqueueResult.Enqueued(rowId)
    }

    suspend fun enqueuePreviewDownload(
        preview: LinkPreview,
        selectedVariant: LinkQualityVariant? = null,
    ): DownloadEnqueueResult = withContext(Dispatchers.IO) {
        val targetUrl = selectedVariant?.url ?: preview.resolvedUrl
        val targetMime = selectedVariant?.mimeType ?: preview.mimeType
        val targetType = selectedVariant?.mediaType ?: preview.mediaType
        val targetSize = (selectedVariant?.contentLengthBytes ?: preview.contentLengthBytes).coerceAtLeast(0L)

        val parsed = runCatching { Uri.parse(targetUrl) }.getOrNull()
        if (parsed == null || parsed.host.isNullOrBlank()) {
            return@withContext DownloadEnqueueResult.Invalid("সমাধানকৃত লিংকটি সঠিক নয়")
        }

        val finalTitle = if (selectedVariant != null && targetType != preview.mediaType) {
            val base = preview.title.substringBeforeLast('.', preview.title)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(targetMime)
                ?: if (targetType == MediaType.AUDIO) "m4a" else "mp4"
            "$base.$ext"
        } else {
            preview.title
        }

        val rowId = mediaDao.insertDownload(
            DownloadEntryEntity(
                downloadManagerId = 0L,
                url = targetUrl,
                fileName = finalTitle,
                mimeType = targetMime,
                mediaType = targetType.name,
                status = DownloadStatus.PENDING.name,
                totalBytes = targetSize,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        launchTransfer(rowId, targetUrl, finalTitle, targetMime, targetType, expectedTotal = targetSize, resumeFromBytes = 0L)
        DownloadEnqueueResult.Enqueued(rowId)
    }

    suspend fun pauseDownload(item: DownloadTaskItem) = withContext(Dispatchers.IO) {
        if (item.downloadManagerId > 0L) return@withContext
        pauseRequestedIds.add(item.id)
        cancelRequestedIds.remove(item.id)
        activeJobs[item.id]?.cancel()
        val partFile = partFileFor(item.id)
        val downloaded = if (partFile.exists()) partFile.length() else item.downloadedBytes
        mediaDao.updateDownloadState(
            id = item.id,
            dmId = 0L,
            status = DownloadStatus.PAUSED.name,
            downloaded = downloaded,
            total = item.totalBytes,
            localUri = item.localUri,
            error = null,
        )
    }

    suspend fun resumeDownload(item: DownloadTaskItem) = withContext(Dispatchers.IO) {
        if (item.downloadManagerId > 0L) return@withContext
        pauseRequestedIds.remove(item.id)
        cancelRequestedIds.remove(item.id)
        val partFile = partFileFor(item.id)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        mediaDao.updateDownloadState(
            id = item.id,
            dmId = 0L,
            status = DownloadStatus.PENDING.name,
            downloaded = existingBytes,
            total = item.totalBytes,
            localUri = null,
            error = null,
        )
        launchTransfer(
            rowId = item.id,
            url = item.url,
            fileName = item.fileName,
            mimeType = item.mimeType,
            mediaType = item.mediaType,
            expectedTotal = item.totalBytes,
            resumeFromBytes = existingBytes,
        )
    }

    private fun launchTransfer(
        rowId: Long,
        url: String,
        fileName: String,
        mimeType: String,
        mediaType: MediaType,
        expectedTotal: Long,
        resumeFromBytes: Long,
    ) {
        activeJobs[rowId]?.cancel()
        pauseRequestedIds.remove(rowId)
        cancelRequestedIds.remove(rowId)

        val job = downloaderScope.launch {
            val partFile = partFileFor(rowId)
            var downloadedSoFar = if (resumeFromBytes > 0L && partFile.exists()) partFile.length() else 0L
            var totalBytes = expectedTotal

            try {
                concurrencySemaphore.withPermit {
                    if (!isActive || rowId in pauseRequestedIds || rowId in cancelRequestedIds) return@withPermit

                    val reqBuilder = Request.Builder()
                        .url(url)
                        .header("User-Agent", USER_AGENT)
                    if (downloadedSoFar > 0L) {
                        reqBuilder.header("Range", "bytes=$downloadedSoFar-")
                    }

                    okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful && resp.code != 206) {
                            val msg = when (resp.code) {
                                401, 403 -> "লগইন বা অনুমতি সুরক্ষিত লিংক (HTTP ${resp.code})"
                                404 -> "সার্ভারে ফাইলটি পাওয়া যায়নি (404)"
                                else -> "সার্ভার ত্রুটি (HTTP ${resp.code})"
                            }
                            mediaDao.updateDownloadState(
                                id = rowId,
                                dmId = 0L,
                                status = DownloadStatus.FAILED.name,
                                downloaded = downloadedSoFar,
                                total = totalBytes,
                                localUri = null,
                                error = msg,
                            )
                            return@withPermit
                        }

                        val isPartial = resp.code == 206
                        if (!isPartial && downloadedSoFar > 0L) {
                            downloadedSoFar = 0L
                        }

                        val body = resp.body ?: run {
                            mediaDao.updateDownloadState(
                                id = rowId,
                                dmId = 0L,
                                status = DownloadStatus.FAILED.name,
                                downloaded = downloadedSoFar,
                                total = totalBytes,
                                localUri = null,
                                error = "ফাইলের ডেটা পাওয়া যায়নি",
                            )
                            return@withPermit
                        }

                        val respLen = body.contentLength()
                        if (respLen > 0L) {
                            totalBytes = if (isPartial) downloadedSoFar + respLen else respLen
                        }

                        mediaDao.updateDownloadState(
                            id = rowId,
                            dmId = 0L,
                            status = DownloadStatus.RUNNING.name,
                            downloaded = downloadedSoFar,
                            total = totalBytes,
                            localUri = null,
                            error = null,
                        )

                        var lastEmitMs = System.currentTimeMillis()
                        body.byteStream().use { input ->
                            FileOutputStream(partFile, isPartial).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (isActive && rowId !in pauseRequestedIds && rowId !in cancelRequestedIds) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                    downloadedSoFar += read

                                    val now = System.currentTimeMillis()
                                    if (now - lastEmitMs >= 400L) {
                                        lastEmitMs = now
                                        mediaDao.updateDownloadState(
                                            id = rowId,
                                            dmId = 0L,
                                            status = DownloadStatus.RUNNING.name,
                                            downloaded = downloadedSoFar,
                                            total = totalBytes,
                                            localUri = null,
                                            error = null,
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }

                        when {
                            rowId in cancelRequestedIds -> {
                                runCatching { partFile.delete() }
                                mediaDao.updateDownloadState(
                                    id = rowId,
                                    dmId = 0L,
                                    status = DownloadStatus.CANCELLED.name,
                                    downloaded = downloadedSoFar,
                                    total = totalBytes,
                                    localUri = null,
                                    error = "ব্যবহারকারী বাতিল করেছেন",
                                )
                            }
                            rowId in pauseRequestedIds -> {
                                mediaDao.updateDownloadState(
                                    id = rowId,
                                    dmId = 0L,
                                    status = DownloadStatus.PAUSED.name,
                                    downloaded = downloadedSoFar,
                                    total = totalBytes,
                                    localUri = null,
                                    error = null,
                                )
                            }
                            !isActive -> {
                                mediaDao.updateDownloadState(
                                    id = rowId,
                                    dmId = 0L,
                                    status = DownloadStatus.PAUSED.name,
                                    downloaded = downloadedSoFar,
                                    total = totalBytes,
                                    localUri = null,
                                    error = null,
                                )
                            }
                            else -> {
                                val finalSize = partFile.length().coerceAtLeast(downloadedSoFar)
                                val savedUri = persistCompletedFile(partFile, fileName, mimeType)
                                runCatching { partFile.delete() }
                                if (savedUri != null) {
                                    mediaDao.updateDownloadState(
                                        id = rowId,
                                        dmId = 0L,
                                        status = DownloadStatus.SUCCESSFUL.name,
                                        downloaded = finalSize,
                                        total = finalSize,
                                        localUri = savedUri.toString(),
                                        error = null,
                                    )
                                    onDownloadCompleted?.invoke()
                                } else {
                                    mediaDao.updateDownloadState(
                                        id = rowId,
                                        dmId = 0L,
                                        status = DownloadStatus.FAILED.name,
                                        downloaded = finalSize,
                                        total = totalBytes,
                                        localUri = null,
                                        error = "ফাইল সংরক্ষণে সমস্যা হয়েছে",
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
                if (rowId in cancelRequestedIds) {
                    runCatching { partFile.delete() }
                    mediaDao.updateDownloadState(
                        id = rowId,
                        dmId = 0L,
                        status = DownloadStatus.CANCELLED.name,
                        downloaded = downloadedSoFar,
                        total = totalBytes,
                        localUri = null,
                        error = "ব্যবহারকারী বাতিল করেছেন",
                    )
                } else {
                    mediaDao.updateDownloadState(
                        id = rowId,
                        dmId = 0L,
                        status = DownloadStatus.PAUSED.name,
                        downloaded = if (partFile.exists()) partFile.length() else downloadedSoFar,
                        total = totalBytes,
                        localUri = null,
                        error = null,
                    )
                }
            } catch (_: Throwable) {
                mediaDao.updateDownloadState(
                    id = rowId,
                    dmId = 0L,
                    status = DownloadStatus.FAILED.name,
                    downloaded = downloadedSoFar,
                    total = totalBytes,
                    localUri = null,
                    error = "নেটওয়ার্ক ত্রুটি — আবার চেষ্টা করুন",
                )
            } finally {
                activeJobs.remove(rowId)
            }
        }
        activeJobs[rowId] = job
    }

    private fun partFileFor(rowId: Long): File = File(partDir, "dl_$rowId.part")

    private fun persistCompletedFile(partFile: File, fileName: String, mimeType: String): Uri? {
        if (!partFile.exists()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = appContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NX_Player")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()
            if (itemUri != null) {
                val copied = runCatching {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        partFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    val finish = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(itemUri, finish, null, null)
                    true
                }.getOrDefault(false)
                if (copied) return itemUri
                runCatching { resolver.delete(itemUri, null, null) }
            }
        }

        val appDownloadsDir = File(
            appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "NX_Player",
        ).apply { mkdirs() }
        val uniqueDest = resolveUniqueDestFile(appDownloadsDir, fileName)
        return runCatching {
            partFile.copyTo(uniqueDest, overwrite = true)
            MediaScannerConnection.scanFile(appContext, arrayOf(uniqueDest.absolutePath), arrayOf(mimeType), null)
            Uri.fromFile(uniqueDest)
        }.getOrNull()
    }

    private fun resolveUniqueDestFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "")
        var counter = 1
        while (candidate.exists() && counter < 200) {
            val nextName = if (ext.isNotBlank()) "${base}_$counter.$ext" else "${base}_$counter"
            candidate = File(dir, nextName)
            counter++
        }
        return candidate
    }

    suspend fun recordExtractedAudio(sourceUrl: String, extracted: ExtractedAudioResult): Long =
        withContext(Dispatchers.IO) {
            mediaDao.insertDownload(
                DownloadEntryEntity(
                    downloadManagerId = -1L,
                    url = sourceUrl,
                    fileName = extracted.fileName,
                    mimeType = extracted.mimeType,
                    mediaType = MediaType.AUDIO.name,
                    status = DownloadStatus.SUCCESSFUL.name,
                    downloadedBytes = extracted.sizeBytes,
                    totalBytes = extracted.sizeBytes,
                    localUri = extracted.uri.toString(),
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
        }

    suspend fun syncActiveDownloads(): Boolean = withContext(Dispatchers.IO) {
        val rows = mediaDao.getDownloadsOnce()
        val hasActiveOkHttp = rows.any {
            it.downloadManagerId == 0L &&
                (it.status == DownloadStatus.PENDING.name || it.status == DownloadStatus.RUNNING.name)
        }

        val dm = downloadManager
        val activeDmRows = if (dm != null) {
            rows.filter {
                it.downloadManagerId > 0L && (
                    it.status == DownloadStatus.PENDING.name ||
                        it.status == DownloadStatus.RUNNING.name ||
                        it.status == DownloadStatus.PAUSED.name
                    )
            }
        } else emptyList()

        if (activeDmRows.isEmpty()) return@withContext hasActiveOkHttp

        val ids = activeDmRows.map { it.downloadManagerId }.toLongArray()
        val query = DownloadManager.Query().setFilterById(*ids)
        val seenIds = HashSet<Long>()

        try {
            dm?.query(query)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val bytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val localUriCol = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val reasonCol = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

                while (cursor.moveToNext()) {
                    if (idCol < 0 || statusCol < 0) continue
                    val dmId = cursor.getLong(idCol)
                    seenIds.add(dmId)
                    val row = activeDmRows.firstOrNull { it.downloadManagerId == dmId } ?: continue

                    val dmStatus = cursor.getInt(statusCol)
                    val downloaded = if (bytesCol >= 0) cursor.getLong(bytesCol).coerceAtLeast(0L) else 0L
                    val total = if (totalCol >= 0) cursor.getLong(totalCol).coerceAtLeast(0L) else 0L
                    val localUri = if (localUriCol >= 0) cursor.getString(localUriCol) else null
                    val reason = if (reasonCol >= 0) cursor.getInt(reasonCol) else 0

                    val mappedStatus = when (dmStatus) {
                        DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING.name
                        DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED.name
                        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.SUCCESSFUL.name
                        DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED.name
                        else -> DownloadStatus.PENDING.name
                    }
                    val errorMsg = if (dmStatus == DownloadManager.STATUS_FAILED) {
                        mapFailureReasonToBengali(reason)
                    } else null

                    mediaDao.updateDownloadState(
                        id = row.id,
                        dmId = dmId,
                        status = mappedStatus,
                        downloaded = downloaded,
                        total = total,
                        localUri = localUri ?: row.localUri,
                        error = errorMsg,
                    )
                }
            }
        } catch (_: Exception) {
        }

        for (row in activeDmRows) {
            if (row.downloadManagerId !in seenIds) {
                mediaDao.updateDownloadState(
                    id = row.id,
                    dmId = row.downloadManagerId,
                    status = DownloadStatus.CANCELLED.name,
                    downloaded = row.downloadedBytes,
                    total = row.totalBytes,
                    localUri = row.localUri,
                    error = "ডাউনলোড বাতিল হয়েছে",
                )
            }
        }
        true
    }

    suspend fun cancelDownload(item: DownloadTaskItem) = withContext(Dispatchers.IO) {
        cancelRequestedIds.add(item.id)
        pauseRequestedIds.remove(item.id)
        activeJobs[item.id]?.cancel()
        if (item.downloadManagerId > 0L) {
            runCatching { downloadManager?.remove(item.downloadManagerId) }
        }
        runCatching { partFileFor(item.id).delete() }
        mediaDao.updateDownloadState(
            id = item.id,
            dmId = item.downloadManagerId,
            status = DownloadStatus.CANCELLED.name,
            downloaded = item.downloadedBytes,
            total = item.totalBytes,
            localUri = item.localUri,
            error = "ব্যবহারকারী বাতিল করেছেন",
        )
    }

    suspend fun retryDownload(item: DownloadTaskItem): DownloadEnqueueResult = withContext(Dispatchers.IO) {
        val parsed = runCatching { Uri.parse(item.url) }.getOrNull()
        if (parsed == null || parsed.host.isNullOrBlank()) {
            return@withContext DownloadEnqueueResult.Invalid("লিংকটি সঠিক নয়")
        }

        if (item.downloadManagerId > 0L) {
            runCatching { downloadManager?.remove(item.downloadManagerId) }
        }
        runCatching { partFileFor(item.id).delete() }

        mediaDao.updateDownloadState(
            id = item.id,
            dmId = 0L,
            status = DownloadStatus.PENDING.name,
            downloaded = 0L,
            total = 0L,
            localUri = null,
            error = null,
        )
        launchTransfer(item.id, item.url, item.fileName, item.mimeType, item.mediaType, expectedTotal = 0L, resumeFromBytes = 0L)
        DownloadEnqueueResult.Enqueued(item.id)
    }

    suspend fun deleteDownloadEntry(item: DownloadTaskItem) = withContext(Dispatchers.IO) {
        cancelRequestedIds.add(item.id)
        activeJobs[item.id]?.cancel()
        if (item.downloadManagerId > 0L &&
            (item.status == DownloadStatus.PENDING || item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.PAUSED)
        ) {
            runCatching { downloadManager?.remove(item.downloadManagerId) }
        }
        runCatching { partFileFor(item.id).delete() }
        mediaDao.deleteDownloadById(item.id)
    }

    fun toPlayableMediaItem(item: DownloadTaskItem): MediaItem? {
        val uriStr = item.localUri ?: return null
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
        return MediaItem(
            id = "dl_${item.id}",
            uri = uri,
            title = item.fileName,
            folderId = "nx_downloads",
            folderName = "NX ডাউনলোড",
            mediaType = item.mediaType,
            mimeType = item.mimeType,
            durationMs = 0L,
            sizeBytes = item.totalBytes,
            dateModifiedSec = item.createdAtMs / 1000L,
            isSafItem = false,
        )
    }

    private fun inferFileDetails(uri: Uri): Triple<String, String, MediaType> {
        val audioExts = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma")
        val videoExts = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "ts", "m4v")
        val rawSegment = uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
        val sanitized = rawSegment.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .take(80)

        val extFromSeg = sanitized.substringAfterLast('.', "").lowercase()
        val isAudio = extFromSeg in audioExtensions || extFromSeg in audioExts
        val isVideo = extFromSeg in videoExts

        val finalExt = when {
            isAudio || isVideo -> extFromSeg
            else -> "mp4"
        }
        val baseName = if (sanitized.isNotBlank() && sanitized != finalExt) {
            if (sanitized.contains('.')) sanitized else "$sanitized.$finalExt"
        } else {
            "nx_media_${System.currentTimeMillis()}.$finalExt"
        }

        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(finalExt)
            ?: if (isAudio) "audio/mpeg" else "video/mp4"
        val mediaType = if (isAudio || mime.startsWith("audio/")) MediaType.AUDIO else MediaType.VIDEO
        return Triple(baseName, mime, mediaType)
    }

    private fun mapFailureReasonToBengali(reason: Int): String {
        return when (reason) {
            DownloadManager.ERROR_CANNOT_RESUME -> "ডাউনলোড পুনরায় শুরু করা যায়নি"
            DownloadManager.ERROR_DEVICE_NOT_FOUND -> "স্টোরেজ পাওয়া যায়নি"
            DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "ফাইলটি আগে থেকেই আছে"
            DownloadManager.ERROR_FILE_ERROR -> "ফাইল সংরক্ষণে সমস্যা হয়েছে"
            DownloadManager.ERROR_HTTP_DATA_ERROR -> "সার্ভার থেকে ডেটা পাওয়া যায়নি"
            DownloadManager.ERROR_INSUFFICIENT_SPACE -> "ফোনে পর্যাপ্ত জায়গা নেই"
            DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "অনেক বেশি রিডাইরেক্ট হয়েছে"
            DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "সার্ভার লিংকটি গ্রহণ করেনি"
            else -> "ডাউনলোড ব্যর্থ হয়েছে (লিংক বা নেটওয়ার্ক পরীক্ষা করুন)"
        }
    }

    companion object {
        private val audioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma")
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

        fun extractHttpUrl(rawText: String?): String? {
            return LinkLiftEngine.sanitizeSharedUrl(rawText)
        }
    }
}
