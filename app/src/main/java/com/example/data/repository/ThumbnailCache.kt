package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ThumbnailCache {
    private const val MAX_CACHE_KB = 24 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun getCached(key: String): Bitmap? = cache.get(key)

    suspend fun loadThumbnail(context: Context, item: MediaItem): Bitmap? {
        val cacheKey = item.uri.toString()
        cache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(cacheKey)?.let { return@withContext it }
            val bitmap = try {
                if (item.mediaType == MediaType.VIDEO) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        runCatching {
                            context.contentResolver.loadThumbnail(item.uri, Size(420, 236), null)
                        }.getOrNull()
                    } else {
                        null
                    } ?: extractVideoFrame(context, item)
                } else {
                    extractAudioArt(context, item)
                }
            } catch (_: Exception) {
                null
            }
            if (bitmap != null) {
                cache.put(cacheKey, bitmap)
            }
            bitmap
        }
    }

    private fun extractVideoFrame(context: Context, item: MediaItem): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, item.uri)
            val raw = retriever.getFrameAtTime(2_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            raw?.let { src ->
                val targetW = 420
                val targetH = ((src.height.toFloat() / src.width.coerceAtLeast(1)) * targetW)
                    .toInt()
                    .coerceIn(120, 420)
                Bitmap.createScaledBitmap(src, targetW, targetH, true).also { scaled ->
                    if (scaled !== src) src.recycle()
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractAudioArt(context: Context, item: MediaItem): Bitmap? {
        val retriever = MediaMetadataRetriever()
        val embedded = try {
            retriever.setDataSource(context, item.uri)
            val art = retriever.embeddedPicture
            if (art != null) {
                decodeSampledBytes(art, 420, 420)
            } else null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        if (embedded != null) return embedded

        val albumId = item.albumId ?: return null
        return try {
            val albumArtUri = android.content.ContentUris.withAppendedId(
                android.net.Uri.parse("content://media/external/audio/albumart"),
                albumId,
            )
            context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                val raw = stream.readBytes()
                decodeSampledBytes(raw, 420, 420)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledBytes(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqWidth * 2 || bounds.outHeight / sample > reqHeight * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
