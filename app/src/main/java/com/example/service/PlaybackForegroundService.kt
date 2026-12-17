package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media.session.MediaButtonReceiver
import com.example.MainActivity
import com.example.R
import com.example.data.repository.ThumbnailCache
import com.example.model.MediaItem
import com.example.ui.player.PlayerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PlaybackForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var artJob: Job? = null

    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus: Boolean = false
    private var cachedArtUri: String? = null
    private var cachedArtBitmap: Bitmap? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                PlayerSessionHolder.activeController.value?.pausePlayback()
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        val controller = PlayerSessionHolder.activeController.value ?: return@OnAudioFocusChangeListener
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                controller.setAudioDucking(false)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                controller.setAudioDucking(true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                controller.pausePlayback()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                controller.pausePlayback()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannelIfNeeded()
        audioManager = getSystemService(AudioManager::class.java)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_REOPEN_PLAYER, true)
        }
        val sessionActivityPending = PendingIntent.getActivity(
            this,
            100,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val mediaButtonPending = MediaButtonReceiver.buildMediaButtonPendingIntent(
            this,
            PlaybackStateCompat.ACTION_PLAY_PAUSE,
        )

        mediaSession = MediaSessionCompat(this, "NxPlayerMediaSession").apply {
            setSessionActivity(sessionActivityPending)
            setMediaButtonReceiver(mediaButtonPending)
            setCallback(
                object : MediaSessionCompat.Callback() {
                    override fun onPlay() {
                        requestAudioFocusIfNeeded()
                        PlayerSessionHolder.activeController.value?.resumeOrPlay()
                    }

                    override fun onPause() {
                        PlayerSessionHolder.activeController.value?.pausePlayback()
                    }

                    override fun onSkipToNext() {
                        PlayerSessionHolder.activeController.value?.playNext()
                    }

                    override fun onSkipToPrevious() {
                        PlayerSessionHolder.activeController.value?.playPrevious()
                    }

                    override fun onSeekTo(pos: Long) {
                        PlayerSessionHolder.activeController.value?.seekTo(pos)
                    }

                    override fun onStop() {
                        PlayerSessionHolder.stopAndRelease(this@PlaybackForegroundService)
                        stopSelf()
                    }
                },
            )
            isActive = true
        }

        ContextCompat.registerReceiver(
            this,
            noisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == Intent.ACTION_MEDIA_BUTTON) {
            MediaButtonReceiver.handleIntent(mediaSession, intent)
        }

        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                val ctrl = PlayerSessionHolder.activeController.value
                if (ctrl?.uiState?.value?.isPlaying == false) {
                    requestAudioFocusIfNeeded()
                }
                ctrl?.togglePlayPause()
            }
            ACTION_NEXT -> {
                PlayerSessionHolder.activeController.value?.playNext()
            }
            ACTION_PREVIOUS -> {
                PlayerSessionHolder.activeController.value?.playPrevious()
            }
            ACTION_STOP -> {
                PlayerSessionHolder.stopAndRelease(this)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val controller = PlayerSessionHolder.activeController.value
        if (controller == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val current = controller.uiState.value
        if (current.isPlaying) {
            requestAudioFocusIfNeeded()
        }
        updateMediaSessionState(current)
        val initialNotif = buildNotification(current)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotif)
        }

        observerJob?.cancel()
        observerJob = scope.launch {
            var lastNotifiedItemUri: String? = null
            var lastNotifiedPlaying: Boolean? = null

            controller.uiState.collectLatest { state ->
                if (state.isPlaying && !hasAudioFocus) {
                    requestAudioFocusIfNeeded()
                }
                loadAlbumArtIfNeeded(state.currentItem)
                updateMediaSessionState(state)

                val uriStr = state.currentItem.uri.toString()
                if (lastNotifiedItemUri != uriStr || lastNotifiedPlaying != state.isPlaying) {
                    lastNotifiedItemUri = uriStr
                    lastNotifiedPlaying = state.isPlaying
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(state))
                }
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        observerJob?.cancel()
        artJob?.cancel()
        abandonAudioFocus()
        runCatching { unregisterReceiver(noisyReceiver) }
        runCatching {
            mediaSession.isActive = false
            mediaSession.release()
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun loadAlbumArtIfNeeded(item: MediaItem) {
        val uriStr = item.uri.toString()
        if (cachedArtUri == uriStr) return
        cachedArtUri = uriStr
        cachedArtBitmap = ThumbnailCache.getCached(uriStr)

        if (cachedArtBitmap == null) {
            artJob?.cancel()
            artJob = scope.launch {
                val bmp = ThumbnailCache.loadThumbnail(this@PlaybackForegroundService, item)
                if (cachedArtUri == uriStr && bmp != null) {
                    cachedArtBitmap = bmp
                    PlayerSessionHolder.activeController.value?.uiState?.value?.let { latest ->
                        updateMediaSessionState(latest)
                        getSystemService(NotificationManager::class.java)
                            ?.notify(NOTIFICATION_ID, buildNotification(latest))
                    }
                }
            }
        }
    }

    private fun updateMediaSessionState(state: PlayerUiState) {
        val item = state.currentItem
        val artist = item.artist?.takeIf { it.isNotBlank() } ?: item.folderName
        val album = item.album?.takeIf { it.isNotBlank() } ?: getString(R.string.app_name)
        val duration = state.durationMs.takeIf { it > 0L } ?: item.effectiveDurationMs

        val metadataBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, item.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)
        cachedArtBitmap?.let { art ->
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, art)
        }
        mediaSession.setMetadata(metadataBuilder.build())

        val playbackState = when {
            state.isBuffering -> PlaybackStateCompat.STATE_BUFFERING
            state.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP

        mediaSession.setPlaybackState(
            buildPlaybackStateCompat(
                playbackState,
                state.positionMs,
                state.playbackSpeed,
                actions,
            ),
        )
    }

    private fun buildPlaybackStateCompat(
        state: Int,
        position: Long,
        speed: Float,
        actions: Long,
    ): PlaybackStateCompat {
        return PlaybackStateCompat.Builder()
            .setActions(actions)
            .setState(state, position, speed)
            .build()
    }

    private fun buildNotification(state: PlayerUiState): Notification {
        val item = state.currentItem
        val subtitle = item.artist?.takeIf { it.isNotBlank() } ?: item.folderName

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_REOPEN_PLAYER, true)
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevPending = serviceActionPendingIntent(ACTION_PREVIOUS, 101)
        val playPausePending = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
        val nextPending = serviceActionPendingIntent(ACTION_NEXT, 103)
        val stopPending = serviceActionPendingIntent(ACTION_STOP, 104)

        val mediaStyle = MediaStyle()
            .setMediaSession(mediaSession.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setLargeIcon(cachedArtBitmap)
            .setContentTitle(item.title)
            .setContentText(subtitle)
            .setSubText(getString(R.string.app_name))
            .setContentIntent(openPending)
            .setDeleteIntent(stopPending)
            .setOngoing(state.isPlaying)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setStyle(mediaStyle)
            .addAction(
                android.R.drawable.ic_media_previous,
                getString(R.string.previous_media),
                prevPending,
            )
            .addAction(
                if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(R.string.play_pause),
                playPausePending,
            )
            .addAction(
                android.R.drawable.ic_media_next,
                getString(R.string.next_media),
                nextPending,
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.stop_playback),
                stopPending,
            )
            .build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PlaybackForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestAudioFocusIfNeeded() {
        if (hasAudioFocus) return
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusListener)
        }
        hasAudioFocus = false
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_playback),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.notification_channel_desc)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "drishya_playback_channel"
        private const val NOTIFICATION_ID = 4001
        const val EXTRA_REOPEN_PLAYER = "extra_reopen_player"
        const val ACTION_PLAY_PAUSE = "com.example.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.action.NEXT"
        const val ACTION_PREVIOUS = "com.example.action.PREVIOUS"
        const val ACTION_STOP = "com.example.action.STOP"
    }
}
