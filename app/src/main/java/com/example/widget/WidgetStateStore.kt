package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.glance.appwidget.updateAll
import com.example.data.repository.ThumbnailCache
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class WidgetMusicSnapshot(
    val uri: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artPath: String?,
)

data class WidgetVideoSnapshot(
    val uri: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val thumbPath: String?,
)

object WidgetStateStore {
    private const val PREFS_NAME = "nx_widget_state"
    private const val KEY_MUSIC_URI = "music_uri"
    private const val KEY_MUSIC_TITLE = "music_title"
    private const val KEY_MUSIC_ARTIST = "music_artist"
    private const val KEY_MUSIC_PLAYING = "music_playing"
    private const val KEY_MUSIC_ART_PATH = "music_art_path"

    private const val KEY_VIDEO_URI = "video_uri"
    private const val KEY_VIDEO_TITLE = "video_title"
    private const val KEY_VIDEO_POS = "video_pos"
    private const val KEY_VIDEO_DUR = "video_dur"
    private const val KEY_VIDEO_THUMB_PATH = "video_thumb_path"

    const val EXTRA_WIDGET_ACTION = "extra_widget_action"
    const val EXTRA_WIDGET_MEDIA_URI = "extra_widget_media_uri"
    const val EXTRA_RESUME_VIDEO_URI = "extra_resume_video_uri"
    const val ACTION_PLAY_PAUSE = "widget_play_pause"
    const val ACTION_NEXT = "widget_next"
    const val ACTION_PREV = "widget_prev"
    const val ACTION_OPEN_MUSIC = "widget_open_music"

    private val thumbMutex = Mutex()

    fun getMusicSnapshot(context: Context): WidgetMusicSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetMusicSnapshot(
            uri = prefs.getString(KEY_MUSIC_URI, "").orEmpty(),
            title = prefs.getString(KEY_MUSIC_TITLE, "").orEmpty(),
            artist = prefs.getString(KEY_MUSIC_ARTIST, "").orEmpty(),
            isPlaying = prefs.getBoolean(KEY_MUSIC_PLAYING, false),
            artPath = prefs.getString(KEY_MUSIC_ART_PATH, null),
        )
    }

    fun getVideoSnapshot(context: Context): WidgetVideoSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetVideoSnapshot(
            uri = prefs.getString(KEY_VIDEO_URI, "").orEmpty(),
            title = prefs.getString(KEY_VIDEO_TITLE, "").orEmpty(),
            positionMs = prefs.getLong(KEY_VIDEO_POS, 0L),
            durationMs = prefs.getLong(KEY_VIDEO_DUR, 0L),
            thumbPath = prefs.getString(KEY_VIDEO_THUMB_PATH, null),
        )
    }

    suspend fun updateMusicState(
        context: Context,
        item: MediaItem,
        isPlaying: Boolean,
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uriStr = item.uri.toString()
        val prevUri = prefs.getString(KEY_MUSIC_URI, null)
        val prevPlaying = prefs.getBoolean(KEY_MUSIC_PLAYING, false)
        val prevTitle = prefs.getString(KEY_MUSIC_TITLE, null)

        val artistLabel = item.artist?.takeIf { it.isNotBlank() } ?: item.folderName
        var artPath = prefs.getString(KEY_MUSIC_ART_PATH, null)

        if (prevUri != uriStr || artPath.isNullOrBlank()) {
            artPath = cacheWidgetBitmap(appContext, item, isVideo = false)
        }

        prefs.edit()
            .putString(KEY_MUSIC_URI, uriStr)
            .putString(KEY_MUSIC_TITLE, item.title)
            .putString(KEY_MUSIC_ARTIST, artistLabel)
            .putBoolean(KEY_MUSIC_PLAYING, isPlaying)
            .putString(KEY_MUSIC_ART_PATH, artPath)
            .apply()

        if (prevUri != uriStr || prevPlaying != isPlaying || prevTitle != item.title) {
            refreshMusicWidgets(appContext)
        }
    }

    suspend fun seedFallbackMusicIfEmpty(context: Context, firstAudio: MediaItem) {
        val snapshot = getMusicSnapshot(context)
        if (snapshot.uri.isBlank()) {
            updateMusicState(context, firstAudio, isPlaying = false)
        }
    }

    suspend fun updateVideoResumeState(
        context: Context,
        item: MediaItem?,
        uri: Uri,
        title: String,
        positionMs: Long,
        durationMs: Long,
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uriStr = uri.toString()
        val prevUri = prefs.getString(KEY_VIDEO_URI, null)
        var thumbPath = prefs.getString(KEY_VIDEO_THUMB_PATH, null)

        if (prevUri != uriStr || thumbPath.isNullOrBlank()) {
            val targetItem = item ?: MediaItem(
                id = "vid_${uriStr.hashCode()}",
                uri = uri,
                title = title,
                folderId = "recent",
                folderName = "সাম্প্রতিক",
                mediaType = MediaType.VIDEO,
                mimeType = "video/*",
                durationMs = durationMs,
                sizeBytes = 0L,
                dateModifiedSec = 0L,
            )
            thumbPath = cacheWidgetBitmap(appContext, targetItem, isVideo = true)
        }

        prefs.edit()
            .putString(KEY_VIDEO_URI, uriStr)
            .putString(KEY_VIDEO_TITLE, title)
            .putLong(KEY_VIDEO_POS, positionMs.coerceAtLeast(0L))
            .putLong(KEY_VIDEO_DUR, durationMs.coerceAtLeast(0L))
            .putString(KEY_VIDEO_THUMB_PATH, thumbPath)
            .apply()

        refreshVideoWidget(appContext)
    }

    suspend fun seedFallbackVideoIfEmpty(context: Context, videoItem: MediaItem) {
        val snapshot = getVideoSnapshot(context)
        if (snapshot.uri.isBlank()) {
            updateVideoResumeState(
                context = context,
                item = videoItem,
                uri = videoItem.uri,
                title = videoItem.title,
                positionMs = videoItem.resumePositionMs,
                durationMs = videoItem.effectiveDurationMs,
            )
        }
    }

    suspend fun refreshMusicWidgets(context: Context) {
        runCatching { SmallMusicWidget().updateAll(context.applicationContext) }
        runCatching { LargeMusicWidget().updateAll(context.applicationContext) }
    }

    suspend fun refreshVideoWidget(context: Context) {
        runCatching { ResumeVideoWidget().updateAll(context.applicationContext) }
    }

    private suspend fun cacheWidgetBitmap(
        context: Context,
        item: MediaItem,
        isVideo: Boolean,
    ): String? = withContext(Dispatchers.IO) {
        thumbMutex.withLock {
            val loaded = ThumbnailCache.loadThumbnail(context, item) ?: return@withLock null
            val maxW = if (isVideo) 240 else 160
            val maxH = if (isVideo) 135 else 160
            val scaled = scaleToMax(loaded, maxW, maxH)
            val dir = File(context.filesDir, "widget_thumbs").apply { mkdirs() }
            val outFile = File(dir, if (isVideo) "video_thumb.jpg" else "music_art.jpg")
            runCatching {
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                if (scaled !== loaded) scaled.recycle()
                outFile.absolutePath
            }.getOrNull()
        }
    }

    private fun scaleToMax(source: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val scale = minOf(maxW.toFloat() / w.toFloat(), maxH.toFloat() / h.toFloat(), 1f)
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    fun decodeWidgetBitmap(
        context: Context,
        path: String?,
        targetW: Int,
        targetH: Int,
    ): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        val capBytes = calculateWidgetMemoryCapBytes(context)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) {
            sample *= 2
        }
        while ((bounds.outWidth / sample) * (bounds.outHeight / sample) * 2L > capBytes) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }

    private fun calculateWidgetMemoryCapBytes(context: Context): Long {
        val dm = context.resources.displayMetrics
        // Respect RemoteViews max bitmap memory while capping to a safe widget share
        val screenCap = dm.widthPixels.toLong() * dm.heightPixels.toLong() * 6L
        return minOf(screenCap / 4L, 512L * 1024L).coerceAtLeast(128L * 1024L)
    }
}
