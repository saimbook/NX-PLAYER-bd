package com.example.ui.player

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.R
import com.example.data.local.PlayerPreferences
import com.example.data.local.VideoBookmarkEntity
import com.example.data.repository.MediaRepository
import com.example.model.AspectMode
import com.example.model.DecoderMode
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.RepeatMode
import com.example.model.TrackOption
import com.example.util.formatDuration
import com.example.util.toBengaliDigits
import com.example.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File
import java.io.FileNotFoundException

data class PlayerUiState(
    val currentItem: MediaItem,
    val currentIndex: Int,
    val playlist: List<MediaItem>,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = true,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val audioTracks: List<TrackOption> = emptyList(),
    val selectedAudioTrackId: Int = -1,
    val subtitleTracks: List<TrackOption> = emptyList(),
    val selectedSubtitleTrackId: Int = -1,
    val subtitleFontSize: Int = 18,
    val subtitleColorRgb: Int = 0xFFFFFF,
    val subtitleDelayMs: Long = 0L,
    val hasVideoOutput: Boolean = true,
    val aspectMode: AspectMode = AspectMode.FIT,
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val backgroundPlayEnabled: Boolean = false,
    val volumeBoostPercent: Int = 100,
    val equalizerEnabled: Boolean = false,
    val equalizerPresetIndex: Int = 0,
    val equalizerPresets: List<String> = emptyList(),
    val equalizerBandFreqs: List<Float> = emptyList(),
    val equalizerBandAmps: List<Float> = emptyList(),
    val abPointAMs: Long? = null,
    val abPointBMs: Long? = null,
    val sleepTimerRemainingMs: Long? = null,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isCurrentFavorite: Boolean = false,
    val bookmarks: List<VideoBookmarkEntity> = emptyList(),
    val errorMessage: String? = null,
    val resumedNoticeVisible: Boolean = false,
    val statusMessage: String? = null,
) {
    val hasPrevious: Boolean
        get() = repeatMode != RepeatMode.OFF || currentIndex > 0 || (shuffleEnabled && playlist.size > 1)

    val hasNext: Boolean
        get() = repeatMode != RepeatMode.OFF || currentIndex in 0 until (playlist.size - 1) || (shuffleEnabled && playlist.size > 1)
}

class VlcPlayerController(
    private val context: Context,
    private val repository: MediaRepository,
    initialPlaylist: List<MediaItem>,
    initialIndex: Int,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val preferences = PlayerPreferences(appContext)
    private var libVlc: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activePfd: ParcelFileDescriptor? = null
    private var attachedLayout: VLCVideoLayout? = null
    private var progressSaveJob: Job? = null
    private var resumeSeekTargetMs: Long = 0L
    private var resumeSeekApplied: Boolean = false
    private var pendingPairedSubUri: Uri? = null
    private var autoSubApplied: Boolean = false
    private var manualSrtCacheUri: Uri? = null

    private var activeEqualizer: MediaPlayer.Equalizer? = null
    private var sleepTimerJob: Job? = null
    private var bookmarksJob: Job? = null
    private val shuffleHistory = ArrayDeque<Int>()
    private var isAudioDucked: Boolean = false

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            currentItem = initialPlaylist[initialIndex],
            currentIndex = initialIndex,
            playlist = initialPlaylist,
            subtitleFontSize = preferences.getSubtitleFontSize(),
            subtitleColorRgb = preferences.getSubtitleColorRgb(),
            hasVideoOutput = initialPlaylist[initialIndex].mediaType == MediaType.VIDEO,
            decoderMode = preferences.getDecoderMode(),
            backgroundPlayEnabled = initialPlaylist[initialIndex].mediaType == MediaType.AUDIO,
            volumeBoostPercent = preferences.getVolumeBoostPercent(),
            equalizerEnabled = preferences.isEqualizerEnabled(),
            equalizerPresetIndex = preferences.getEqualizerPresetIndex(),
            shuffleEnabled = preferences.isShuffleEnabled(),
            repeatMode = preferences.getRepeatMode(),
        ),
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        initEngine()
    }

    private fun initEngine() {
        try {
            val decMode = _uiState.value.decoderMode
            val subSize = _uiState.value.subtitleFontSize
            val subColor = _uiState.value.subtitleColorRgb
            val options = arrayListOf(
                "--subsdec-encoding=UTF-8",
                "--freetype-rel-fontsize=$subSize",
                "--freetype-color=$subColor",
                "--freetype-outline-thickness=3",
                "--freetype-background-opacity=110",
                when (decMode) {
                    DecoderMode.SOFTWARE -> "--avcodec-hw=none"
                    DecoderMode.HARDWARE,
                    DecoderMode.AUTO -> "--avcodec-hw=any"
                },
                "--audio-time-stretch",
                "--no-drop-late-frames",
                "--no-skip-frames",
            )
            libVlc = LibVLC(appContext, options)
            mediaPlayer = MediaPlayer(libVlc).apply {
                setEventListener { event ->
                    handleVlcEvent(event)
                }
            }
            initEqualizerMetadataAndApply()
            applyVolumeBoost(_uiState.value.volumeBoostPercent)
        } catch (_: Throwable) {
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = appContext.getString(R.string.error_corrupt_desc),
                )
            }
        }
    }

    fun attachVideoLayout(layout: VLCVideoLayout) {
        val player = mediaPlayer ?: return
        if (attachedLayout === layout) return
        runCatching {
            if (attachedLayout != null) {
                player.detachViews()
            }
            attachedLayout = layout
            player.attachViews(layout, null, true, true)
            applyAspectMode(_uiState.value.aspectMode)
        }
    }

    fun detachVideoLayout() {
        runCatching {
            if (attachedLayout != null) {
                mediaPlayer?.detachViews()
                attachedLayout = null
            }
        }
    }

    fun startCurrentMedia() {
        loadAndPlay(_uiState.value.currentIndex)
    }

    fun retryCurrentMedia() {
        loadAndPlay(_uiState.value.currentIndex)
    }

    fun playNext() {
        val state = _uiState.value
        val size = state.playlist.size
        if (size == 0) return

        val nextIndex = when {
            state.shuffleEnabled && size > 1 -> {
                shuffleHistory.addLast(state.currentIndex)
                if (shuffleHistory.size > 40) shuffleHistory.removeFirst()
                val candidates = state.playlist.indices.filter { it != state.currentIndex }
                candidates.random()
            }
            state.currentIndex < size - 1 -> state.currentIndex + 1
            state.repeatMode == RepeatMode.ALL -> 0
            else -> return
        }

        saveCurrentPositionNow()
        loadAndPlay(nextIndex)
    }

    fun playPrevious() {
        val state = _uiState.value
        val size = state.playlist.size
        if (size == 0) return

        val prevIndex = when {
            state.shuffleEnabled && shuffleHistory.isNotEmpty() -> shuffleHistory.removeLast()
            state.shuffleEnabled && size > 1 -> {
                state.playlist.indices.filter { it != state.currentIndex }.random()
            }
            state.currentIndex > 0 -> state.currentIndex - 1
            state.repeatMode == RepeatMode.ALL -> size - 1
            else -> return
        }

        saveCurrentPositionNow()
        loadAndPlay(prevIndex)
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        preferences.setShuffleEnabled(next)
        if (!next) shuffleHistory.clear()
        _uiState.update {
            it.copy(
                shuffleEnabled = next,
                statusMessage = appContext.getString(
                    if (next) R.string.shuffle_on else R.string.shuffle_off,
                ),
            )
        }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        if (_uiState.value.shuffleEnabled == enabled) return
        preferences.setShuffleEnabled(enabled)
        if (!enabled) shuffleHistory.clear()
        _uiState.update { it.copy(shuffleEnabled = enabled) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        preferences.setRepeatMode(next)
        val msgRes = when (next) {
            RepeatMode.OFF -> R.string.repeat_off
            RepeatMode.ALL -> R.string.repeat_all
            RepeatMode.ONE -> R.string.repeat_one
        }
        _uiState.update {
            it.copy(
                repeatMode = next,
                statusMessage = appContext.getString(msgRes),
            )
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (_uiState.value.errorMessage != null) return
        try {
            if (player.isPlaying) {
                player.pause()
                saveCurrentPositionNow()
            } else {
                player.play()
            }
        } catch (_: Throwable) {
            reportError(appContext.getString(R.string.error_corrupt_desc))
        }
    }

    fun resumeOrPlay() {
        val player = mediaPlayer ?: return
        if (_uiState.value.errorMessage != null) return
        try {
            if (!player.isPlaying) {
                player.play()
            }
        } catch (_: Throwable) {
        }
    }

    fun pausePlayback() {
        try {
            val player = mediaPlayer ?: return
            if (player.isPlaying) {
                player.pause()
            }
            saveCurrentPositionNow()
        } catch (_: Throwable) {
        }
    }

    fun setAudioDucking(ducking: Boolean) {
        isAudioDucked = ducking
        applyVolumeBoost(_uiState.value.volumeBoostPercent)
    }

    fun seekTo(targetMs: Long) {
        val player = mediaPlayer ?: return
        val duration = _uiState.value.durationMs
        val clamped = if (duration > 0L) targetMs.coerceIn(0L, duration) else targetMs.coerceAtLeast(0L)
        try {
            player.time = clamped
            _uiState.update { it.copy(positionMs = clamped) }
        } catch (_: Throwable) {
        }
    }

    fun seekBy(deltaMs: Long) {
        val current = _uiState.value.positionMs
        seekTo(current + deltaMs)
    }

    fun restartFromBeginning() {
        resumeSeekTargetMs = 0L
        resumeSeekApplied = true
        seekTo(0L)
        _uiState.update { it.copy(resumedNoticeVisible = false) }
    }

    fun dismissResumedNotice() {
        _uiState.update { it.copy(resumedNoticeVisible = false) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun toggleBackgroundPlay() {
        _uiState.update { current ->
            val next = !current.backgroundPlayEnabled
            current.copy(
                backgroundPlayEnabled = next,
                statusMessage = appContext.getString(
                    if (next) R.string.background_audio_on else R.string.background_audio_off,
                ),
            )
        }
    }

    fun toggleFavorite() {
        val item = _uiState.value.currentItem
        scope.launch {
            val isFav = repository.toggleFavorite(item)
            _uiState.update {
                it.copy(
                    isCurrentFavorite = isFav,
                    statusMessage = appContext.getString(
                        if (isFav) R.string.favorite_added else R.string.favorite_removed,
                    ),
                )
            }
        }
    }

    fun addBookmark(note: String) {
        val item = _uiState.value.currentItem
        val pos = runCatching { mediaPlayer?.time }.getOrNull()?.takeIf { it >= 0L }
            ?: _uiState.value.positionMs
        val finalLabel = note.trim().ifBlank { formatDuration(pos) }
        scope.launch {
            repository.addBookmark(item.uri.toString(), pos, finalLabel)
            _uiState.update {
                it.copy(statusMessage = appContext.getString(R.string.bookmark_added))
            }
        }
    }

    fun deleteBookmark(id: Long) {
        scope.launch {
            repository.deleteBookmark(id)
            _uiState.update {
                it.copy(statusMessage = appContext.getString(R.string.bookmark_deleted))
            }
        }
    }

    fun cycleAspectMode(): AspectMode {
        val next = when (_uiState.value.aspectMode) {
            AspectMode.FIT -> AspectMode.FILL
            AspectMode.FILL -> AspectMode.CROP
            AspectMode.CROP -> AspectMode.FIT
        }
        setAspectMode(next)
        return next
    }

    fun setAspectMode(mode: AspectMode) {
        applyAspectMode(mode)
        val labelRes = when (mode) {
            AspectMode.FIT -> R.string.aspect_fit
            AspectMode.FILL -> R.string.aspect_fill
            AspectMode.CROP -> R.string.aspect_crop
        }
        _uiState.update {
            it.copy(
                aspectMode = mode,
                statusMessage = "${appContext.getString(R.string.aspect_mode_label)}: ${appContext.getString(labelRes)}",
            )
        }
    }

    private fun applyAspectMode(mode: AspectMode) {
        val player = mediaPlayer ?: return
        runCatching {
            player.videoScale = when (mode) {
                AspectMode.FIT -> MediaPlayer.ScaleType.SURFACE_BEST_FIT
                AspectMode.FILL -> MediaPlayer.ScaleType.SURFACE_FILL
                AspectMode.CROP -> MediaPlayer.ScaleType.SURFACE_FIT_SCREEN
            }
        }
    }

    fun setDecoderMode(mode: DecoderMode) {
        if (_uiState.value.decoderMode == mode) return
        preferences.setDecoderMode(mode)
        val labelRes = when (mode) {
            DecoderMode.AUTO -> R.string.decoder_auto
            DecoderMode.HARDWARE -> R.string.decoder_hw
            DecoderMode.SOFTWARE -> R.string.decoder_sw
        }
        _uiState.update {
            it.copy(
                decoderMode = mode,
                statusMessage = "${appContext.getString(R.string.decoder_label)}: ${appContext.getString(labelRes)}",
            )
        }
        recreateEngineAndResume()
    }

    private fun recreateEngineAndResume() {
        val currentPos = runCatching { mediaPlayer?.time }.getOrNull()?.takeIf { it > 0L }
            ?: _uiState.value.positionMs
        val currentLayout = attachedLayout
        val idx = _uiState.value.currentIndex
        val currentDur = _uiState.value.durationMs

        scope.launch {
            if (currentPos > 0L) {
                repository.savePlaybackPosition(_uiState.value.currentItem.uri, currentPos, currentDur)
            }
            withContext(Dispatchers.Main.immediate) {
                runCatching { mediaPlayer?.stop() }
                if (currentLayout != null) {
                    runCatching { mediaPlayer?.detachViews() }
                    attachedLayout = null
                }
                runCatching { mediaPlayer?.release() }
                mediaPlayer = null
                runCatching { libVlc?.release() }
                libVlc = null
                closeActivePfd()

                initEngine()
                if (currentLayout != null) {
                    attachVideoLayout(currentLayout)
                }
                loadAndPlay(idx)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val player = mediaPlayer ?: return
        try {
            player.rate = speed
            _uiState.update { it.copy(playbackSpeed = speed) }
        } catch (_: Throwable) {
        }
    }

    fun selectAudioTrack(trackId: Int) {
        val player = mediaPlayer ?: return
        try {
            player.setAudioTrack(trackId)
            refreshTracks()
        } catch (_: Throwable) {
        }
    }

    fun selectSubtitleTrack(trackId: Int) {
        val player = mediaPlayer ?: return
        try {
            player.setSpuTrack(trackId)
            refreshTracks()
        } catch (_: Throwable) {
        }
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        val nextDelayMs = (_uiState.value.subtitleDelayMs + deltaMs).coerceIn(-60_000L, 60_000L)
        runCatching { mediaPlayer?.spuDelay = nextDelayMs * 1000L }
        _uiState.update { it.copy(subtitleDelayMs = nextDelayMs) }
    }

    fun resetSubtitleDelay() {
        runCatching { mediaPlayer?.spuDelay = 0L }
        _uiState.update { it.copy(subtitleDelayMs = 0L) }
    }

    fun updateSubtitleStyle(fontSize: Int, colorRgb: Int) {
        val clampedSize = fontSize.coerceIn(12, 34)
        val maskedColor = colorRgb and 0xFFFFFF
        if (_uiState.value.subtitleFontSize == clampedSize && _uiState.value.subtitleColorRgb == maskedColor) {
            return
        }
        preferences.setSubtitleFontSize(clampedSize)
        preferences.setSubtitleColorRgb(maskedColor)
        _uiState.update {
            it.copy(
                subtitleFontSize = clampedSize,
                subtitleColorRgb = maskedColor,
            )
        }
        recreateEngineAndResume()
    }

    private fun initEqualizerMetadataAndApply() {
        runCatching {
            val presetCount = MediaPlayer.Equalizer.getPresetCount()
            val presets = (0 until presetCount).map { idx ->
                MediaPlayer.Equalizer.getPresetName(idx) ?: "Preset ${idx + 1}"
            }
            val bandCount = MediaPlayer.Equalizer.getBandCount()
            val freqs = (0 until bandCount).map { idx ->
                MediaPlayer.Equalizer.getBandFrequency(idx)
            }
            val presetIdx = _uiState.value.equalizerPresetIndex.coerceIn(0, (presetCount - 1).coerceAtLeast(0))
            val eq = if (presetCount > 0) {
                MediaPlayer.Equalizer.createFromPreset(presetIdx)
            } else {
                MediaPlayer.Equalizer.create()
            }
            activeEqualizer = eq
            val amps = (0 until bandCount).map { idx -> eq.getAmp(idx) }
            _uiState.update {
                it.copy(
                    equalizerPresets = presets,
                    equalizerPresetIndex = presetIdx,
                    equalizerBandFreqs = freqs,
                    equalizerBandAmps = amps,
                )
            }
            if (_uiState.value.equalizerEnabled) {
                mediaPlayer?.setEqualizer(eq)
            } else {
                mediaPlayer?.setEqualizer(null)
            }
        }
    }

    fun setVolumeBoost(percent: Int) {
        val clamped = percent.coerceIn(0, 200)
        preferences.setVolumeBoostPercent(clamped)
        applyVolumeBoost(clamped)
        _uiState.update { it.copy(volumeBoostPercent = clamped) }
    }

    private fun applyVolumeBoost(percent: Int) {
        runCatching {
            val clamped = percent.coerceIn(0, 200)
            val effective = if (isAudioDucked) (clamped * 0.35f).toInt().coerceAtLeast(15) else clamped
            mediaPlayer?.volume = effective
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        preferences.setEqualizerEnabled(enabled)
        runCatching {
            mediaPlayer?.setEqualizer(if (enabled) activeEqualizer else null)
        }
        _uiState.update { it.copy(equalizerEnabled = enabled) }
    }

    fun selectEqualizerPreset(presetIndex: Int) {
        val presetCount = _uiState.value.equalizerPresets.size
        if (presetIndex !in 0 until presetCount) return
        preferences.setEqualizerPresetIndex(presetIndex)
        preferences.setEqualizerEnabled(true)
        runCatching {
            val eq = MediaPlayer.Equalizer.createFromPreset(presetIndex)
            activeEqualizer = eq
            val bandCount = MediaPlayer.Equalizer.getBandCount()
            val amps = (0 until bandCount).map { idx -> eq.getAmp(idx) }
            mediaPlayer?.setEqualizer(eq)
            _uiState.update {
                it.copy(
                    equalizerEnabled = true,
                    equalizerPresetIndex = presetIndex,
                    equalizerBandAmps = amps,
                )
            }
        }
    }

    fun setEqualizerBandAmp(bandIndex: Int, ampDb: Float) {
        val eq = activeEqualizer ?: return
        val clamped = ampDb.coerceIn(-20f, 20f)
        runCatching {
            eq.setAmp(bandIndex, clamped)
            if (_uiState.value.equalizerEnabled) {
                mediaPlayer?.setEqualizer(eq)
            }
            val updated = _uiState.value.equalizerBandAmps.toMutableList()
            if (bandIndex in updated.indices) {
                updated[bandIndex] = clamped
            }
            _uiState.update { it.copy(equalizerBandAmps = updated) }
        }
    }

    fun setAbPointA() {
        val pos = _uiState.value.positionMs.coerceAtLeast(0L)
        _uiState.update { state ->
            val validB = state.abPointBMs?.takeIf { it > pos + 500L }
            state.copy(abPointAMs = pos, abPointBMs = validB)
        }
    }

    fun setAbPointB() {
        val pos = _uiState.value.positionMs.coerceAtLeast(0L)
        val pointA = _uiState.value.abPointAMs ?: 0L
        if (pos <= pointA + 500L) return
        _uiState.update { it.copy(abPointAMs = pointA, abPointBMs = pos) }
        seekTo(pointA)
    }

    fun clearAbRepeat() {
        _uiState.update { it.copy(abPointAMs = null, abPointBMs = null) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingMs = null) }
            return
        }
        var remaining = minutes * 60_000L
        _uiState.update { it.copy(sleepTimerRemainingMs = remaining) }
        sleepTimerJob = scope.launch {
            while (remaining > 0L) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _uiState.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            pausePlayback()
            _uiState.update {
                it.copy(
                    sleepTimerRemainingMs = null,
                    statusMessage = "${appContext.getString(R.string.sleep_timer)} শেষ হয়েছে",
                )
            }
        }
    }

    fun loadExternalSrt(uri: Uri) {
        val player = mediaPlayer ?: return
        scope.launch {
            val tempUri = copySubtitleToCache(uri)
            if (tempUri == null) {
                _uiState.update {
                    it.copy(statusMessage = appContext.getString(R.string.srt_load_failed))
                }
                return@launch
            }
            manualSrtCacheUri = tempUri
            val added = runCatching {
                player.addSlave(IMedia.Slave.Type.Subtitle, tempUri, true)
            }.getOrDefault(false)
            if (added) {
                delay(200L)
                refreshTracks()
                _uiState.update {
                    it.copy(statusMessage = appContext.getString(R.string.srt_loaded))
                }
            } else {
                _uiState.update {
                    it.copy(statusMessage = appContext.getString(R.string.srt_load_failed))
                }
            }
        }
    }

    private fun loadAndPlay(index: Int) {
        val playlist = _uiState.value.playlist
        val item = playlist.getOrNull(index) ?: return
        val vlc = libVlc ?: run {
            reportError(appContext.getString(R.string.error_corrupt_desc))
            return
        }
        val player = mediaPlayer ?: run {
            reportError(appContext.getString(R.string.error_corrupt_desc))
            return
        }

        progressSaveJob?.cancel()
        resumeSeekTargetMs = 0L
        resumeSeekApplied = false
        val currentSameItem = _uiState.value.currentItem.id == item.id
        if (!currentSameItem) {
            manualSrtCacheUri = null
        }
        pendingPairedSubUri = manualSrtCacheUri ?: item.pairedSubtitleUri
        autoSubApplied = false

        _uiState.update {
            it.copy(
                currentItem = item,
                currentIndex = index,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = item.effectiveDurationMs,
                audioTracks = emptyList(),
                selectedAudioTrackId = -1,
                subtitleTracks = emptyList(),
                selectedSubtitleTrackId = -1,
                hasVideoOutput = item.mediaType == MediaType.VIDEO,
                backgroundPlayEnabled = if (item.mediaType == MediaType.AUDIO) true else it.backgroundPlayEnabled,
                abPointAMs = if (currentSameItem) it.abPointAMs else null,
                abPointBMs = if (currentSameItem) it.abPointBMs else null,
                errorMessage = null,
                resumedNoticeVisible = false,
                statusMessage = null,
            )
        }

        bookmarksJob?.cancel()
        bookmarksJob = scope.launch {
            repository.observeBookmarks(item.uri.toString()).collect { list ->
                _uiState.update { it.copy(bookmarks = list) }
            }
        }

        scope.launch {
            val isFav = repository.isFavorite(item.uri.toString())
            _uiState.update { it.copy(isCurrentFavorite = isFav) }
            val saved = repository.getSavedPosition(item.uri)
            if (saved != null && saved.positionMs > 5_000L) {
                val dur = if (saved.durationMs > 0L) saved.durationMs else item.effectiveDurationMs
                if (dur <= 0L || saved.positionMs < (dur * 0.96).toLong()) {
                    resumeSeekTargetMs = saved.positionMs
                }
            }

            withContext(Dispatchers.Main.immediate) {
                try {
                    player.stop()
                    player.media = null
                } catch (_: Throwable) {
                }
                closeActivePfd()

                try {
                    val media = createMediaForItem(vlc, item)
                    if (media == null) {
                        reportError(appContext.getString(R.string.error_corrupt_desc))
                        return@withContext
                    }
                    when (_uiState.value.decoderMode) {
                        DecoderMode.AUTO -> media.setHWDecoderEnabled(true, false)
                        DecoderMode.HARDWARE -> media.setHWDecoderEnabled(true, true)
                        DecoderMode.SOFTWARE -> {
                            media.setHWDecoderEnabled(false, false)
                            media.addOption(":avcodec-hw=none")
                        }
                    }
                    player.media = media
                    media.release()
                    player.rate = _uiState.value.playbackSpeed
                    applyVolumeBoost(_uiState.value.volumeBoostPercent)
                    if (_uiState.value.equalizerEnabled) {
                        runCatching { player.setEqualizer(activeEqualizer) }
                    }
                    player.play()
                    startPeriodicSave()
                } catch (_: SecurityException) {
                    reportError(appContext.getString(R.string.error_permission_desc))
                } catch (_: FileNotFoundException) {
                    reportError(appContext.getString(R.string.error_permission_desc))
                } catch (_: Throwable) {
                    reportError(buildPlaybackErrorMessage())
                }
            }
        }
    }

    private fun createMediaForItem(vlc: LibVLC, item: MediaItem): Media? {
        val scheme = item.uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            return Media(vlc, item.uri)
        }
        if (item.uri.scheme == ContentResolver.SCHEME_FILE && item.uri.path != null) {
            val file = File(item.uri.path!!)
            if (!file.exists() || file.length() <= 0L) {
                return null
            }
            return Media(vlc, file.absolutePath)
        }

        val pfd = appContext.contentResolver.openFileDescriptor(item.uri, "r")
        if (pfd != null) {
            if (pfd.statSize == 0L) {
                runCatching { pfd.close() }
                return null
            }
            activePfd = pfd
            return Media(vlc, pfd.fileDescriptor)
        }

        return Media(vlc, item.uri)
    }

    private fun handleVlcEvent(event: MediaPlayer.Event) {
        when (event.type) {
            MediaPlayer.Event.Opening -> {
                _uiState.update { it.copy(isBuffering = true, errorMessage = null) }
            }

            MediaPlayer.Event.Buffering -> {
                val buffering = event.buffering < 100f
                _uiState.update { it.copy(isBuffering = buffering) }
            }

            MediaPlayer.Event.Playing -> {
                val player = mediaPlayer
                val dur = player?.length?.takeIf { it > 0L } ?: _uiState.value.durationMs
                _uiState.update {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        durationMs = dur,
                        errorMessage = null,
                    )
                }
                applyResumeAndPairedSubtitleIfNeeded()
                applyVolumeBoost(_uiState.value.volumeBoostPercent)
                refreshTracks()
                syncWidgetsAsync(isPlaying = true)
            }

            MediaPlayer.Event.Paused -> {
                _uiState.update { it.copy(isPlaying = false, isBuffering = false) }
                saveCurrentPositionNow()
                syncWidgetsAsync(isPlaying = false)
            }

            MediaPlayer.Event.Stopped -> {
                _uiState.update { it.copy(isPlaying = false, isBuffering = false) }
                syncWidgetsAsync(isPlaying = false)
            }

            MediaPlayer.Event.TimeChanged -> {
                val time = event.timeChanged.coerceAtLeast(0L)
                val dur = mediaPlayer?.length?.takeIf { it > 0L } ?: _uiState.value.durationMs
                val pointA = _uiState.value.abPointAMs
                val pointB = _uiState.value.abPointBMs
                if (pointA != null && pointB != null && time >= pointB) {
                    runCatching { mediaPlayer?.time = pointA }
                    _uiState.update { it.copy(positionMs = pointA, durationMs = dur, isBuffering = false) }
                } else {
                    _uiState.update { it.copy(positionMs = time, durationMs = dur, isBuffering = false) }
                }
            }

            MediaPlayer.Event.LengthChanged -> {
                val dur = event.lengthChanged.coerceAtLeast(0L)
                if (dur > 0L) {
                    _uiState.update { it.copy(durationMs = dur) }
                    applyResumeAndPairedSubtitleIfNeeded()
                }
            }

            MediaPlayer.Event.Vout -> {
                val hasVideo = event.voutCount > 0 || _uiState.value.currentItem.mediaType == MediaType.VIDEO
                _uiState.update { it.copy(hasVideoOutput = event.voutCount > 0) }
                if (hasVideo) {
                    refreshTracks()
                }
            }

            MediaPlayer.Event.ESAdded,
            MediaPlayer.Event.ESDeleted,
            MediaPlayer.Event.ESSelected -> {
                refreshTracks()
            }

            MediaPlayer.Event.EndReached -> {
                val state = _uiState.value
                val item = state.currentItem
                val dur = state.durationMs
                if (item.folderId != com.example.data.repository.LiveTvRepository.LIVE_TV_FOLDER_ID) {
                    scope.launch {
                        repository.savePlaybackPosition(item.uri, 0L, dur)
                    }
                }
                when {
                    state.repeatMode == RepeatMode.ONE -> loadAndPlay(state.currentIndex)
                    state.hasNext -> playNext()
                    else -> {
                        _uiState.update { it.copy(isPlaying = false, positionMs = dur) }
                        syncWidgetsAsync(isPlaying = false)
                    }
                }
            }

            MediaPlayer.Event.EncounteredError -> {
                reportError(buildPlaybackErrorMessage())
            }
        }
    }

    private fun buildPlaybackErrorMessage(): String {
        return if (_uiState.value.currentItem.folderId == com.example.data.repository.LiveTvRepository.LIVE_TV_FOLDER_ID) {
            appContext.getString(R.string.live_tv_stream_offline)
        } else {
            appContext.getString(R.string.error_corrupt_desc)
        }
    }

    private fun applyResumeAndPairedSubtitleIfNeeded() {
        val player = mediaPlayer ?: return
        if (!resumeSeekApplied && resumeSeekTargetMs > 0L) {
            resumeSeekApplied = true
            val target = resumeSeekTargetMs
            runCatching {
                player.time = target
                _uiState.update {
                    it.copy(
                        positionMs = target,
                        resumedNoticeVisible = true,
                    )
                }
            }
            scope.launch {
                delay(4_500L)
                _uiState.update { it.copy(resumedNoticeVisible = false) }
            }
        }

        val pairedUri = pendingPairedSubUri
        if (!autoSubApplied && pairedUri != null) {
            autoSubApplied = true
            loadExternalSrt(pairedUri)
        }
    }

    private fun refreshTracks() {
        val player = mediaPlayer ?: return
        val audio = runCatching {
            player.audioTracks?.mapIndexed { idx, desc ->
                TrackOption(
                    id = desc.id,
                    name = normalizeTrackLabel(desc.name, desc.id, "ট্র্যাক ${idx + 1}"),
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())

        val subs = runCatching {
            player.spuTracks?.mapIndexed { idx, desc ->
                TrackOption(
                    id = desc.id,
                    name = normalizeTrackLabel(desc.name, desc.id, "সাবটাইটেল ${idx + 1}"),
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())

        val currentAudio = runCatching { player.audioTrack }.getOrDefault(-1)
        val currentSub = runCatching { player.spuTrack }.getOrDefault(-1)

        _uiState.update {
            it.copy(
                audioTracks = audio,
                selectedAudioTrackId = currentAudio,
                subtitleTracks = subs,
                selectedSubtitleTrackId = currentSub,
            )
        }
    }

    private fun normalizeTrackLabel(raw: String?, id: Int, fallback: String): String {
        if (id == -1) return appContext.getString(R.string.subtitle_off)
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isBlank() || cleaned.equals("Disable", ignoreCase = true)) {
            return fallback.toBengaliDigits()
        }
        return cleaned.toBengaliDigits()
    }

    private suspend fun copySubtitleToCache(uri: Uri): Uri? = withContext(Dispatchers.IO) {
        try {
            val subDir = File(appContext.cacheDir, "subtitles").apply { mkdirs() }
            subDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 3_600_000L) {
                    old.delete()
                }
            }
            val dest = File(subDir, "sub_${System.currentTimeMillis()}.srt")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > 10L * 1024L * 1024L) {
                            dest.delete()
                            return@withContext null
                        }
                        output.write(buffer, 0, read)
                    }
                    if (total == 0L) {
                        dest.delete()
                        return@withContext null
                    }
                }
            } ?: return@withContext null
            Uri.fromFile(dest)
        } catch (_: Exception) {
            null
        }
    }

    private fun startPeriodicSave() {
        progressSaveJob?.cancel()
        progressSaveJob = scope.launch {
            while (true) {
                delay(3_000L)
                val state = _uiState.value
                if (state.isPlaying &&
                    state.positionMs > 0L &&
                    state.currentItem.folderId != com.example.data.repository.LiveTvRepository.LIVE_TV_FOLDER_ID
                ) {
                    repository.savePlaybackPosition(
                        uri = state.currentItem.uri,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                    )
                    if (state.currentItem.mediaType == MediaType.VIDEO) {
                        WidgetStateStore.updateVideoResumeState(
                            context = appContext,
                            item = state.currentItem,
                            uri = state.currentItem.uri,
                            title = state.currentItem.title,
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                        )
                    }
                }
            }
        }
    }

    private fun saveCurrentPositionNow() {
        val state = _uiState.value
        if (state.errorMessage != null) return
        if (state.currentItem.folderId == com.example.data.repository.LiveTvRepository.LIVE_TV_FOLDER_ID) return
        val pos = runCatching { mediaPlayer?.time }.getOrNull()?.takeIf { it >= 0L } ?: state.positionMs
        val dur = runCatching { mediaPlayer?.length }.getOrNull()?.takeIf { it > 0L } ?: state.durationMs
        if (pos > 0L) {
            scope.launch {
                repository.savePlaybackPosition(state.currentItem.uri, pos, dur)
                if (state.currentItem.mediaType == MediaType.VIDEO) {
                    WidgetStateStore.updateVideoResumeState(
                        context = appContext,
                        item = state.currentItem,
                        uri = state.currentItem.uri,
                        title = state.currentItem.title,
                        positionMs = pos,
                        durationMs = dur,
                    )
                }
            }
        }
    }

    private fun syncWidgetsAsync(isPlaying: Boolean) {
        val item = _uiState.value.currentItem
        scope.launch {
            if (item.mediaType == MediaType.AUDIO) {
                WidgetStateStore.updateMusicState(appContext, item, isPlaying)
            } else {
                val pos = runCatching { mediaPlayer?.time }.getOrNull()?.takeIf { it >= 0L } ?: _uiState.value.positionMs
                val dur = runCatching { mediaPlayer?.length }.getOrNull()?.takeIf { it > 0L } ?: _uiState.value.durationMs
                WidgetStateStore.updateVideoResumeState(
                    context = appContext,
                    item = item,
                    uri = item.uri,
                    title = item.title,
                    positionMs = pos,
                    durationMs = dur,
                )
            }
        }
    }

    private fun reportError(message: String) {
        progressSaveJob?.cancel()
        _uiState.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = message,
            )
        }
    }

    private fun closeActivePfd() {
        runCatching { activePfd?.close() }
        activePfd = null
    }

    fun release() {
        saveCurrentPositionNow()
        progressSaveJob?.cancel()
        sleepTimerJob?.cancel()
        bookmarksJob?.cancel()
        runCatching { mediaPlayer?.stop() }
        detachVideoLayout()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { libVlc?.release() }
        libVlc = null
        closeActivePfd()
    }
}
