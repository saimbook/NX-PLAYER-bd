package com.example.data.repository

import android.content.ContentResolver
import android.content.Context
import com.example.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.security.MessageDigest

data class DuplicateGroup(
    val signature: String,
    val fileSizeBytes: Long,
    val items: List<MediaItem>,
) {
    val reclaimableBytes: Long
        get() = fileSizeBytes * (items.size - 1).coerceAtLeast(0)
}

data class CleanupAnalysisResult(
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val largeFiles: List<MediaItem> = emptyList(),
    val thresholdMb: Int = 50,
)

object MediaCleanupAnalyzer {

    private const val SAMPLE_CHUNK_BYTES = 32 * 1024

    fun filterLargeFiles(
        items: List<MediaItem>,
        minSizeBytes: Long,
    ): List<MediaItem> {
        val seenUris = HashSet<String>()
        return items
            .asSequence()
            .filter { it.sizeBytes >= minSizeBytes && seenUris.add(it.uri.toString()) }
            .sortedByDescending { it.sizeBytes }
            .toList()
    }

    suspend fun analyze(
        context: Context,
        items: List<MediaItem>,
        largeThresholdMb: Int,
    ): CleanupAnalysisResult = withContext(Dispatchers.IO) {
        val thresholdBytes = largeThresholdMb.toLong().coerceAtLeast(1L) * 1024L * 1024L
        val uniqueItems = items.distinctBy { it.uri.toString() }
        val largeFiles = filterLargeFiles(uniqueItems, thresholdBytes)

        val sizeBuckets = uniqueItems
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .filterValues { it.size >= 2 }

        val duplicateGroups = ArrayList<DuplicateGroup>()
        for ((sizeBytes, bucket) in sizeBuckets) {
            val byHash = HashMap<String, MutableList<MediaItem>>()
            for (item in bucket) {
                val hash = computeFastFingerprint(context, item, sizeBytes) ?: continue
                byHash.getOrPut(hash) { ArrayList() }.add(item)
            }
            for ((hash, matched) in byHash) {
                if (matched.size >= 2) {
                    duplicateGroups += DuplicateGroup(
                        signature = "${sizeBytes}_$hash",
                        fileSizeBytes = sizeBytes,
                        items = matched.sortedBy { it.dateModifiedSec },
                    )
                }
            }
        }

        duplicateGroups.sortByDescending { it.reclaimableBytes }

        CleanupAnalysisResult(
            duplicateGroups = duplicateGroups,
            largeFiles = largeFiles,
            thresholdMb = largeThresholdMb,
        )
    }

    private fun computeFastFingerprint(
        context: Context,
        item: MediaItem,
        sizeBytes: Long,
    ): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(sizeBytes.toString().toByteArray())

            if (item.uri.scheme == ContentResolver.SCHEME_FILE && item.uri.path != null) {
                val file = File(item.uri.path!!)
                if (!file.exists()) return null
                FileInputStream(file).use { fis ->
                    hashFileChannel(fis, sizeBytes, digest)
                }
            } else {
                context.contentResolver.openFileDescriptor(item.uri, "r")?.use { pfd ->
                    FileInputStream(pfd.fileDescriptor).use { fis ->
                        hashFileChannel(fis, sizeBytes, digest)
                    }
                } ?: context.contentResolver.openInputStream(item.uri)?.use { input ->
                    val buffer = ByteArray(SAMPLE_CHUNK_BYTES)
                    val readHead = input.read(buffer)
                    if (readHead > 0) {
                        digest.update(buffer, 0, readHead)
                    }
                } ?: return null
            }

            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private fun hashFileChannel(
        fis: FileInputStream,
        sizeBytes: Long,
        digest: MessageDigest,
    ) {
        val channel = fis.channel
        val buffer = ByteBuffer.allocate(SAMPLE_CHUNK_BYTES)

        // Head 32KB
        channel.position(0L)
        buffer.clear()
        val headRead = channel.read(buffer)
        if (headRead > 0) {
            buffer.flip()
            val arr = ByteArray(headRead)
            buffer.get(arr)
            digest.update(arr)
        }

        // Middle 32KB if file is large enough
        if (sizeBytes > SAMPLE_CHUNK_BYTES * 3L) {
            channel.position(sizeBytes / 2L)
            buffer.clear()
            val midRead = channel.read(buffer)
            if (midRead > 0) {
                buffer.flip()
                val arr = ByteArray(midRead)
                buffer.get(arr)
                digest.update(arr)
            }
        }

        // Tail 32KB if file exceeds head chunk
        if (sizeBytes > SAMPLE_CHUNK_BYTES) {
            val tailPos = (sizeBytes - SAMPLE_CHUNK_BYTES).coerceAtLeast(0L)
            channel.position(tailPos)
            buffer.clear()
            val tailRead = channel.read(buffer)
            if (tailRead > 0) {
                buffer.flip()
                val arr = ByteArray(tailRead)
                buffer.get(arr)
                digest.update(arr)
            }
        }
    }
}
