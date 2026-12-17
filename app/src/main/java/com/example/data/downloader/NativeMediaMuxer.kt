package com.example.data.downloader

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer

data class ExtractedAudioResult(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val mimeType: String,
)

/**
 * On-device native MediaMuxer pipeline inspired by LinkLift (MIT, Copyright (c) 2026 RajnishOne).
 * Extracts audio tracks into playable M4A/WebM or muxes separate video & audio streams without FFmpeg.
 */
object NativeMediaMuxer {

    private const val SAMPLE_BUFFER_BYTES = 1024 * 1024

    suspend fun extractAudioToM4a(
        context: Context,
        sourceUri: Uri,
        sourceFileName: String,
    ): ExtractedAudioResult? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val extractor = MediaExtractor()
        val baseTitle = sourceFileName.substringBeforeLast('.', sourceFileName)
            .ifBlank { "nx_audio_${System.currentTimeMillis()}" }

        var tempOutput: File? = null
        var muxer: MediaMuxer? = null

        try {
            extractor.setDataSource(appContext, sourceUri, null)
            var audioTrackIdx = -1
            var audioFormat: MediaFormat? = null
            var audioMime = ""

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    audioFormat = fmt
                    audioMime = mime
                    break
                }
            }

            if (audioTrackIdx < 0 || audioFormat == null) {
                return@withContext null
            }

            val useWebm = audioMime.contains("opus", ignoreCase = true) ||
                audioMime.contains("vorbis", ignoreCase = true)
            val ext = if (useWebm) "webm" else "m4a"
            val outputMime = if (useWebm) "audio/webm" else "audio/mp4"
            val outputFormat = if (useWebm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            } else {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            }

            val outFileName = "${baseTitle}_audio.$ext"
            tempOutput = File(appContext.cacheDir, "mux_${System.currentTimeMillis()}.$ext")

            muxer = MediaMuxer(tempOutput.absolutePath, outputFormat)
            val muxTrackIdx = muxer.addTrack(audioFormat)
            muxer.start()

            extractor.selectTrack(audioTrackIdx)
            val maxSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                SAMPLE_BUFFER_BYTES
            }
            val buffer = ByteBuffer.allocate(maxSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                bufferInfo.flags = extractor.sampleFlags

                muxer.writeSampleData(muxTrackIdx, buffer, bufferInfo)
                extractor.advance()
            }

            muxer.stop()
            muxer.release()
            muxer = null

            val finalUri = persistAudioOutput(appContext, tempOutput, outFileName, outputMime)
                ?: return@withContext null
            val finalSize = tempOutput.length()
            tempOutput.delete()

            ExtractedAudioResult(
                uri = finalUri,
                fileName = outFileName,
                sizeBytes = finalSize,
                mimeType = outputMime,
            )
        } catch (_: Throwable) {
            runCatching { muxer?.release() }
            runCatching { tempOutput?.delete() }
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outputFile: File,
    ): Boolean = withContext(Dispatchers.IO) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val vIdx = findTrackIndex(videoExtractor, "video/")
            val aIdx = findTrackIndex(audioExtractor, "audio/")
            if (vIdx < 0 || aIdx < 0) return@withContext false

            videoExtractor.selectTrack(vIdx)
            audioExtractor.selectTrack(aIdx)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxVideoTrack = muxer.addTrack(videoExtractor.getTrackFormat(vIdx))
            val muxAudioTrack = muxer.addTrack(audioExtractor.getTrackFormat(aIdx))
            muxer.start()

            copySamples(videoExtractor, muxer, muxVideoTrack)
            copySamples(audioExtractor, muxer, muxAudioTrack)

            muxer.stop()
            true
        } catch (_: Throwable) {
            runCatching { outputFile.delete() }
            false
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith(mimePrefix)) return i
        }
        return -1
    }

    private fun copySamples(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        muxTrackIndex: Int,
    ) {
        val buffer = ByteBuffer.allocate(SAMPLE_BUFFER_BYTES)
        val info = MediaCodec.BufferInfo()
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            info.offset = 0
            info.size = size
            info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
            info.flags = extractor.sampleFlags
            muxer.writeSampleData(muxTrackIndex, buffer, info)
            extractor.advance()
        }
    }

    private fun persistAudioOutput(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
    ): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/NX_Player")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val inserted = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (inserted != null) {
                try {
                    resolver.openOutputStream(inserted)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out)
                        }
                    }
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(inserted, values, null, null)
                    return inserted
                } catch (_: Throwable) {
                    runCatching { resolver.delete(inserted, null, null) }
                }
            }
        }

        val fallbackDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
            "NX_Player",
        ).apply { mkdirs() }
        val target = File(fallbackDir, fileName)
        sourceFile.copyTo(target, overwrite = true)
        return Uri.fromFile(target)
    }
}
