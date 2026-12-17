package com.example.util

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed class FileOpOutcome {
    data class Success(val finalName: String? = null) : FileOpOutcome()
    data class NeedsIntentSender(val intentSender: IntentSender, val finalName: String? = null) : FileOpOutcome()
    data object Failure : FileOpOutcome()
}

object FileOperations {

    fun shareMediaItem(context: Context, item: MediaItem): Boolean {
        return runCatching {
            val shareUri = if (item.uri.scheme == ContentResolver.SCHEME_FILE && item.uri.path != null) {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    File(item.uri.path!!),
                )
            } else {
                item.uri
            }
            val mime = item.mimeType.ifBlank {
                if (item.mediaType == MediaType.VIDEO) "video/*" else "audio/*"
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, item.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, context.getString(R.string.share_file)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun normalizeNewName(oldTitle: String, inputName: String): String {
        val sanitized = inputName.trim()
            .replace("/", "_")
            .replace("\\", "_")
        if (sanitized.isEmpty()) return ""
        val oldExt = oldTitle.substringAfterLast('.', missingDelimiterValue = "")
        val hasNewExt = sanitized.contains('.') && sanitized.substringAfterLast('.').length in 1..6
        return if (!hasNewExt && oldExt.isNotBlank() && oldExt.length <= 6) {
            "$sanitized.$oldExt"
        } else {
            sanitized
        }
    }

    suspend fun renameMediaItem(
        context: Context,
        item: MediaItem,
        rawNewName: String,
    ): FileOpOutcome = withContext(Dispatchers.IO) {
        val finalName = normalizeNewName(item.title, rawNewName)
        if (finalName.isEmpty()) return@withContext FileOpOutcome.Failure

        try {
            if (item.uri.scheme == ContentResolver.SCHEME_FILE && item.uri.path != null) {
                val src = File(item.uri.path!!)
                val dst = File(src.parentFile, finalName)
                return@withContext if (src.exists() && src.renameTo(dst)) {
                    FileOpOutcome.Success(finalName)
                } else {
                    FileOpOutcome.Failure
                }
            }

            if (item.isSafItem || DocumentsContract.isDocumentUri(context, item.uri)) {
                val renamedUri = DocumentsContract.renameDocument(context.contentResolver, item.uri, finalName)
                return@withContext if (renamedUri != null) {
                    FileOpOutcome.Success(finalName)
                } else {
                    FileOpOutcome.Failure
                }
            }

            return@withContext performMediaStoreRename(context, item.uri, finalName)
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isMediaStoreUri(item.uri)) {
                val pi = MediaStore.createWriteRequest(context.contentResolver, listOf(item.uri))
                return@withContext FileOpOutcome.NeedsIntentSender(pi.intentSender, finalName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                return@withContext FileOpOutcome.NeedsIntentSender(sec.userAction.actionIntent.intentSender, finalName)
            }
            FileOpOutcome.Failure
        } catch (_: Exception) {
            FileOpOutcome.Failure
        }
    }

    suspend fun completeMediaStoreRename(
        context: Context,
        uri: Uri,
        finalName: String,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            performMediaStoreRename(context, uri, finalName) is FileOpOutcome.Success
        }.getOrDefault(false)
    }

    private fun performMediaStoreRename(
        context: Context,
        uri: Uri,
        finalName: String,
    ): FileOpOutcome {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
        }
        val rows = context.contentResolver.update(uri, values, null, null)
        return if (rows > 0) FileOpOutcome.Success(finalName) else FileOpOutcome.Failure
    }

    suspend fun deleteMediaItem(
        context: Context,
        item: MediaItem,
    ): FileOpOutcome = withContext(Dispatchers.IO) {
        try {
            if (item.uri.scheme == ContentResolver.SCHEME_FILE && item.uri.path != null) {
                val file = File(item.uri.path!!)
                return@withContext if (!file.exists() || file.delete()) {
                    FileOpOutcome.Success()
                } else {
                    FileOpOutcome.Failure
                }
            }

            if (item.isSafItem || DocumentsContract.isDocumentUri(context, item.uri)) {
                val ok = DocumentsContract.deleteDocument(context.contentResolver, item.uri)
                return@withContext if (ok) FileOpOutcome.Success() else FileOpOutcome.Failure
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isMediaStoreUri(item.uri)) {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.uri))
                return@withContext FileOpOutcome.NeedsIntentSender(pi.intentSender)
            }

            val deleted = context.contentResolver.delete(item.uri, null, null)
            if (deleted > 0) FileOpOutcome.Success() else FileOpOutcome.Failure
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isMediaStoreUri(item.uri)) {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.uri))
                return@withContext FileOpOutcome.NeedsIntentSender(pi.intentSender)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                return@withContext FileOpOutcome.NeedsIntentSender(sec.userAction.actionIntent.intentSender)
            }
            FileOpOutcome.Failure
        } catch (_: Exception) {
            FileOpOutcome.Failure
        }
    }

    private fun isMediaStoreUri(uri: Uri): Boolean {
        return uri.scheme == ContentResolver.SCHEME_CONTENT && uri.authority == MediaStore.AUTHORITY
    }
}
