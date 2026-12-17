package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.repository.MediaRepository
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.ui.player.PlayerUiState
import com.example.ui.player.VlcPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlayerSessionHolder {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _activeController = MutableStateFlow<VlcPlayerController?>(null)
    val activeController: StateFlow<VlcPlayerController?> = _activeController.asStateFlow()

    val currentUiState: PlayerUiState?
        get() = _activeController.value?.uiState?.value

    fun startSession(
        context: Context,
        repository: MediaRepository,
        playlist: List<MediaItem>,
        initialIndex: Int,
        startImmediately: Boolean = true,
        shuffleOnStart: Boolean? = null,
    ): VlcPlayerController {
        val safeIndex = initialIndex.coerceIn(0, (playlist.size - 1).coerceAtLeast(0))
        val existing = _activeController.value
        val targetItem = playlist[safeIndex]

        if (existing != null &&
            existing.uiState.value.currentItem.id == targetItem.id &&
            existing.uiState.value.playlist == playlist
        ) {
            if (shuffleOnStart != null) {
                existing.setShuffleEnabled(shuffleOnStart)
            }
            return existing
        }

        existing?.release()
        val controller = VlcPlayerController(
            context = context.applicationContext,
            repository = repository,
            initialPlaylist = playlist,
            initialIndex = safeIndex,
            scope = serviceScope,
        )
        if (shuffleOnStart != null) {
            controller.setShuffleEnabled(shuffleOnStart)
        }
        _activeController.value = controller
        if (startImmediately) {
            controller.startCurrentMedia()
            if (targetItem.mediaType == MediaType.AUDIO) {
                syncForegroundService(context)
            }
        }
        return controller
    }

    fun syncForegroundService(context: Context) {
        val controller = _activeController.value
        val state = controller?.uiState?.value
        if (controller != null && state != null && state.backgroundPlayEnabled && state.errorMessage == null) {
            val intent = Intent(context, PlaybackForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } else {
            context.stopService(Intent(context, PlaybackForegroundService::class.java))
        }
    }

    fun stopAndRelease(context: Context) {
        _activeController.value?.release()
        _activeController.value = null
        context.stopService(Intent(context, PlaybackForegroundService::class.java))
    }

    fun isPlayingVideoInBackgroundEligible(): Boolean {
        val state = currentUiState ?: return false
        return state.isPlaying && state.currentItem.mediaType == MediaType.VIDEO && state.errorMessage == null
    }
}
