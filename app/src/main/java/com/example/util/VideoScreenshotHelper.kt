package com.example.util

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

data class ScreenshotResult(
    val success: Boolean,
    val fileName: String? = null,
)

object VideoScreenshotHelper {

    suspend fun captureAndSave(
        context: Context,
        rootVideoView: View?,
        mediaUri: Uri,
        positionMs: Long,
        title: String,
    ): ScreenshotResult {
        val capturedBitmap = captureFromView(rootVideoView)
            ?: captureFromRetriever(context, mediaUri, positionMs)
            ?: return ScreenshotResult(success = false)

        return try {
            val cleanBase = title
                .substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9\\u0980-\\u09FF_-]+"), "_")
                .trim('_')
                .take(32)
                .ifBlank { "Video" }
            val fileName = "NX_${cleanBase}_${System.currentTimeMillis()}.png"
            val saved = saveBitmapToPictures(context, capturedBitmap, fileName)
            ScreenshotResult(success = saved, fileName = if (saved) fileName else null)
        } finally {
            capturedBitmap.recycle()
        }
    }

    private suspend fun captureFromView(root: View?): Bitmap? {
        if (root == null) return null
        val surfaceOrTexture = findRenderView(root) ?: return null
        return when (surfaceOrTexture) {
            is TextureView -> {
                if (surfaceOrTexture.isAvailable && surfaceOrTexture.width > 0 && surfaceOrTexture.height > 0) {
                    withContext(Dispatchers.Main.immediate) {
                        runCatching { surfaceOrTexture.bitmap }.getOrNull()
                    }
                } else {
                    null
                }
            }
            is SurfaceView -> {
                val w = surfaceOrTexture.width
                val h = surfaceOrTexture.height
                if (w <= 0 || h <= 0 || !surfaceOrTexture.holder.surface.isValid) {
                    return null
                }
                withTimeoutOrNull(1_500L) {
                    withContext(Dispatchers.Main.immediate) {
                        suspendCancellableCoroutine { cont ->
                            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            try {
                                PixelCopy.request(
                                    surfaceOrTexture,
                                    bitmap,
                                    { copyResult ->
                                        if (copyResult == PixelCopy.SUCCESS) {
                                            cont.resume(bitmap)
                                        } else {
                                            bitmap.recycle()
                                            cont.resume(null)
                                        }
                                    },
                                    Handler(Looper.getMainLooper()),
                                )
                            } catch (_: Throwable) {
                                bitmap.recycle()
                                cont.resume(null)
                            }
                        }
                    }
                }
            }
            else -> null
        }
    }

    private fun findRenderView(view: View): View? {
        if (view is SurfaceView && view.width > 0 && view.height > 0) return view
        if (view is TextureView && view.isAvailable && view.width > 0 && view.height > 0) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findRenderView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private suspend fun captureFromRetriever(
        context: Context,
        uri: Uri,
        positionMs: Long,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == ContentResolver.SCHEME_FILE && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val timeUs = (positionMs.coerceAtLeast(0L)) * 1_000L
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private suspend fun saveBitmapToPictures(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NX Player")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            return@withContext try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("OutputStream unavailable")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                true
            } catch (_: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                false
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: File(context.filesDir, "screenshots")
            val dir = File(baseDir, "NX Player").apply { mkdirs() }
            val outFile = File(dir, fileName)
            val saved = runCatching {
                outFile.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }.getOrDefault(false)
            if (saved) {
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            }
            saved
        }
    }
}
