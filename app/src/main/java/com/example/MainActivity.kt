package com.example

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.LibraryTab
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.service.PlaybackForegroundService
import com.example.service.PlayerSessionHolder
import com.example.ui.library.LibraryScreen
import com.example.ui.library.LibraryViewModel
import com.example.ui.library.OnboardingPermissionDialog
import com.example.ui.player.PlayerScreen
import com.example.ui.player.PlayerUiState
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeColor
import com.example.ui.theme.DrishyaPlayerTheme
import com.example.util.AppLocaleConfig
import com.example.util.FileOpOutcome
import com.example.util.FileOperations
import com.example.util.LocaleHelper
import com.example.util.PermissionHelper
import com.example.widget.WidgetStateStore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var externalOpenRequest by mutableStateOf<Pair<Uri, String?>?>(null)
    private var sharedDownloadText by mutableStateOf<String?>(null)
    private var widgetLaunchRequest by mutableStateOf<Pair<String, String?>?>(null)
    private var resumeTick by mutableIntStateOf(0)
    private var isPlayerVisible by mutableStateOf(false)
    private var isInPipMode by mutableStateOf(false)

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_PIP_TOGGLE_PLAY) {
                PlayerSessionHolder.activeController.value?.togglePlayPause()
                updatePipParams()
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleIncomingIntent(intent)

        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            IntentFilter(ACTION_PIP_TOGGLE_PLAY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val playerPrefs = com.example.data.local.PlayerPreferences(this)
        AppLocaleConfig.useBengaliDigits = (playerPrefs.getAppLanguage() == AppLanguage.BENGALI)

        setContent {
            var currentThemeColor by remember { mutableStateOf(playerPrefs.getThemeColor()) }
            var currentAppLanguage by remember { mutableStateOf(playerPrefs.getAppLanguage()) }

            DrishyaPlayerTheme(themeColor = currentThemeColor) {
                val libraryViewModel: LibraryViewModel = viewModel()
                val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
                val activeController by PlayerSessionHolder.activeController.collectAsStateWithLifecycle()
                val activePlayerState: PlayerUiState? = activeController?.uiState?.collectAsState()?.value

                val scope = rememberCoroutineScope()
                var permissionDenials by remember { mutableIntStateOf(0) }
                var requestedOnce by remember { mutableStateOf(false) }
                var showOnboardingDialog by remember { mutableStateOf(!playerPrefs.hasCompletedOnboarding()) }
                var pendingSenderOp by remember { mutableStateOf<Triple<String, MediaItem, String?>?>(null) }

                val intentSenderLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult(),
                ) { result ->
                    val pending = pendingSenderOp
                    pendingSenderOp = null
                    if (result.resultCode == Activity.RESULT_OK && pending != null) {
                        val (opType, item, newName) = pending
                        scope.launch {
                            if (opType == "DELETE") {
                                libraryViewModel.notifyMediaDeleted(item)
                                Toast.makeText(this@MainActivity, R.string.delete_success, Toast.LENGTH_SHORT).show()
                            } else if (opType == "RENAME" && newName != null) {
                                val ok = FileOperations.completeMediaStoreRename(this@MainActivity, item.uri, newName)
                                if (ok) {
                                    libraryViewModel.notifyMediaRenamed(item, newName)
                                    Toast.makeText(this@MainActivity, R.string.rename_success, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(this@MainActivity, R.string.rename_failed, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else if (pending != null) {
                        val msgRes = if (pending.first == "DELETE") R.string.delete_failed else R.string.rename_failed
                        Toast.makeText(this@MainActivity, msgRes, Toast.LENGTH_SHORT).show()
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) { results ->
                    val anyGranted = results.values.any { it }
                    if (!anyGranted) {
                        permissionDenials++
                    }
                    libraryViewModel.onPermissionUpdated()
                }

                val safFolderLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree(),
                ) { treeUri: Uri? ->
                    if (treeUri != null) {
                        libraryViewModel.addSafFolder(treeUri)
                    }
                }

                LaunchedEffect(showOnboardingDialog) {
                    if (!showOnboardingDialog &&
                        !requestedOnce &&
                        !PermissionHelper.hasAllMediaPermissions(this@MainActivity)
                    ) {
                        requestedOnce = true
                        permissionLauncher.launch(PermissionHelper.requiredMediaPermissions())
                    }
                }

                LaunchedEffect(resumeTick) {
                    if (resumeTick > 0) {
                        libraryViewModel.onPermissionUpdated()
                    }
                }

                val pendingExternal = externalOpenRequest
                LaunchedEffect(pendingExternal) {
                    if (pendingExternal != null) {
                        val (uri, mime) = pendingExternal
                        val externalItem = libraryViewModel.repository.resolveExternalItem(uri, mime)
                        PlayerSessionHolder.startSession(
                            context = this@MainActivity,
                            repository = libraryViewModel.repository,
                            playlist = listOf(externalItem),
                            initialIndex = 0,
                        )
                        isPlayerVisible = true
                        externalOpenRequest = null
                    }
                }

                val pendingShared = sharedDownloadText
                LaunchedEffect(pendingShared) {
                    if (pendingShared != null) {
                        isPlayerVisible = false
                        libraryViewModel.openDownloaderWithSharedText(pendingShared)
                        sharedDownloadText = null
                    }
                }

                val pendingWidgetReq = widgetLaunchRequest
                LaunchedEffect(pendingWidgetReq, libraryState.isLoading) {
                    if (pendingWidgetReq != null && !libraryState.isLoading) {
                        val (action, uriStr) = pendingWidgetReq
                        when (action) {
                            WidgetStateStore.ACTION_OPEN_MUSIC -> {
                                isPlayerVisible = false
                                libraryViewModel.onTabSelected(LibraryTab.MUSIC)
                                widgetLaunchRequest = null
                            }
                            ACTION_RESUME_VIDEO_FROM_WIDGET -> {
                                val targetUri = uriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                if (targetUri != null) {
                                    val found = libraryViewModel.findItemByUriString(uriStr)
                                        ?: libraryViewModel.repository.resolveExternalItem(targetUri, "video/*")
                                    val queue = libraryState.allItems
                                        .filter { it.mediaType == MediaType.VIDEO }
                                        .ifEmpty { listOf(found) }
                                    val idx = queue.indexOfFirst { it.uri == found.uri }.let { if (it >= 0) it else 0 }
                                    PlayerSessionHolder.startSession(
                                        context = this@MainActivity,
                                        repository = libraryViewModel.repository,
                                        playlist = queue,
                                        initialIndex = idx,
                                    )
                                    isPlayerVisible = true
                                }
                                widgetLaunchRequest = null
                            }
                            else -> {
                                val musicList = libraryState.musicSongs
                                if (musicList.isNotEmpty()) {
                                    val idx = uriStr?.let { target ->
                                        musicList.indexOfFirst { it.uri.toString() == target }
                                    }?.takeIf { it >= 0 } ?: 0
                                    val ctrl = PlayerSessionHolder.startSession(
                                        context = this@MainActivity,
                                        repository = libraryViewModel.repository,
                                        playlist = musicList,
                                        initialIndex = idx,
                                    )
                                    if (action == WidgetStateStore.ACTION_NEXT) ctrl.playNext()
                                    if (action == WidgetStateStore.ACTION_PREV) ctrl.playPrevious()
                                    isPlayerVisible = true
                                } else {
                                    isPlayerVisible = false
                                    libraryViewModel.onTabSelected(LibraryTab.MUSIC)
                                }
                                widgetLaunchRequest = null
                            }
                        }
                    }
                }

                LaunchedEffect(isPlayerVisible, activePlayerState?.isPlaying) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        updatePipParams()
                    }
                }

                val showSettingsFallback = permissionDenials >= 1 &&
                    PermissionHelper.requiredMediaPermissions().none { perm ->
                        ActivityCompat.shouldShowRequestPermissionRationale(this@MainActivity, perm)
                    }

                val controller = activeController
                if (isPlayerVisible && controller != null) {
                    PlayerScreen(
                        controller = controller,
                        isInPipMode = isInPipMode,
                        onEnterPip = { enterPipIfPossible() },
                        onBack = {
                            val bgEnabled = controller.uiState.value.backgroundPlayEnabled &&
                                controller.uiState.value.errorMessage == null
                            if (bgEnabled) {
                                PlayerSessionHolder.syncForegroundService(this@MainActivity)
                            } else {
                                PlayerSessionHolder.stopAndRelease(this@MainActivity)
                            }
                            isPlayerVisible = false
                            libraryViewModel.refreshLibrary()
                        },
                    )
                } else {
                    LibraryScreen(
                        state = libraryState,
                        activePlayerState = activePlayerState,
                        showSettingsFallback = showSettingsFallback,
                        onRequestPermission = {
                            permissionLauncher.launch(PermissionHelper.requiredMediaPermissions())
                        },
                        onOpenSettings = {
                            val settingsIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", packageName, null),
                            )
                            startActivity(settingsIntent)
                        },
                        onAddSafFolder = {
                            safFolderLauncher.launch(null)
                        },
                        onRemoveSafFolder = { folder ->
                            folder.safTreeUri?.let { libraryViewModel.removeSafFolder(it) }
                        },
                        onRefresh = {
                            libraryViewModel.refreshLibrary()
                        },
                        onSearchChange = libraryViewModel::onSearchQueryChange,
                        onTabSelected = libraryViewModel::onTabSelected,
                        onFilterSelected = libraryViewModel::onMediaFilterSelected,
                        onSortSelected = libraryViewModel::onSortSelected,
                        onFolderClick = { folder ->
                            libraryViewModel.openFolder(folder.id)
                        },
                        onBackFromFolder = {
                            libraryViewModel.closeFolder()
                        },
                        onOpenPlaylist = { pl ->
                            libraryViewModel.openPlaylist(pl.id)
                        },
                        onBackFromPlaylist = {
                            libraryViewModel.closePlaylist()
                        },
                        onCreatePlaylist = libraryViewModel::createPlaylist,
                        onDeletePlaylist = libraryViewModel::deletePlaylist,
                        onAddItemToPlaylist = libraryViewModel::addItemToPlaylist,
                        onRemoveItemFromPlaylist = libraryViewModel::removeItemFromPlaylist,
                        onSetupPrivatePin = libraryViewModel::setupPrivatePin,
                        onChangePrivatePin = libraryViewModel::changePrivatePin,
                        onUnlockPrivateFolder = libraryViewModel::unlockAndOpenPrivate,
                        onClosePrivateFolder = libraryViewModel::closePrivateFolder,
                        onLockInPrivate = libraryViewModel::lockMediaInPrivate,
                        onUnlockFromPrivate = libraryViewModel::unlockMediaFromPrivate,
                        onRenameMedia = { item, newName ->
                            scope.launch {
                                when (val res = FileOperations.renameMediaItem(this@MainActivity, item, newName)) {
                                    is FileOpOutcome.Success -> {
                                        val finalTitle = res.finalName ?: newName
                                        libraryViewModel.notifyMediaRenamed(item, finalTitle)
                                        Toast.makeText(this@MainActivity, R.string.rename_success, Toast.LENGTH_SHORT).show()
                                    }
                                    is FileOpOutcome.NeedsIntentSender -> {
                                        pendingSenderOp = Triple("RENAME", item, res.finalName)
                                        intentSenderLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                                    }
                                    FileOpOutcome.Failure -> {
                                        Toast.makeText(this@MainActivity, R.string.rename_failed, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        onDeleteMedia = { item ->
                            scope.launch {
                                when (val res = FileOperations.deleteMediaItem(this@MainActivity, item)) {
                                    is FileOpOutcome.Success -> {
                                        libraryViewModel.notifyMediaDeleted(item)
                                        Toast.makeText(this@MainActivity, R.string.delete_success, Toast.LENGTH_SHORT).show()
                                    }
                                    is FileOpOutcome.NeedsIntentSender -> {
                                        pendingSenderOp = Triple("DELETE", item, null)
                                        intentSenderLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                                    }
                                    FileOpOutcome.Failure -> {
                                        Toast.makeText(this@MainActivity, R.string.delete_failed, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        onShareMedia = { item ->
                            FileOperations.shareMediaItem(this@MainActivity, item)
                        },
                        onToggleFavorite = libraryViewModel::toggleFavorite,
                        onOpenFavorites = libraryViewModel::openFavorites,
                        onCloseFavorites = libraryViewModel::closeFavorites,
                        onOpenStorageAnalyzer = libraryViewModel::openStorageAnalyzer,
                        onCloseStorageAnalyzer = libraryViewModel::closeStorageAnalyzer,
                        onLargeFileThresholdChange = libraryViewModel::setLargeFileThresholdMb,
                        currentThemeColor = currentThemeColor,
                        currentLanguage = currentAppLanguage,
                        onSelectThemeColor = { color ->
                            playerPrefs.setThemeColor(color)
                            currentThemeColor = color
                        },
                        onSelectLanguage = { lang ->
                            if (lang != currentAppLanguage) {
                                playerPrefs.setAppLanguage(lang)
                                AppLocaleConfig.useBengaliDigits = (lang == AppLanguage.BENGALI)
                                currentAppLanguage = lang
                                recreate()
                            }
                        },
                        onPlayMedia = { item, playlist, shuffleOverride ->
                            val idx = playlist.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                            PlayerSessionHolder.startSession(
                                context = this@MainActivity,
                                repository = libraryViewModel.repository,
                                playlist = playlist,
                                initialIndex = idx,
                                shuffleOnStart = shuffleOverride,
                            )
                            isPlayerVisible = true
                        },
                        onPlayLastVideo = {
                            val active = PlayerSessionHolder.activeController.value
                            val currentState = active?.uiState?.value
                            if (currentState != null && currentState.currentItem.mediaType == MediaType.VIDEO) {
                                isPlayerVisible = true
                            } else {
                                val target = libraryState.lastPlayedVideo
                                if (target != null) {
                                    val videoQueue = libraryState.allItems
                                        .filter { it.mediaType == MediaType.VIDEO }
                                        .ifEmpty { listOf(target) }
                                    val idx = videoQueue.indexOfFirst { it.uri == target.uri }.coerceAtLeast(0)
                                    PlayerSessionHolder.startSession(
                                        context = this@MainActivity,
                                        repository = libraryViewModel.repository,
                                        playlist = videoQueue,
                                        initialIndex = idx,
                                    )
                                    isPlayerVisible = true
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        R.string.no_last_video,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        onMusicSubTabSelected = libraryViewModel::onMusicSubTabSelected,
                        onOpenMusicAlbum = { album ->
                            libraryViewModel.openMusicAlbum(album.id)
                        },
                        onOpenMusicArtist = { artist ->
                            libraryViewModel.openMusicArtist(artist.id)
                        },
                        onBackFromMusicCollection = {
                            libraryViewModel.closeMusicCollection()
                        },
                        onDownloadUrlChange = libraryViewModel::onDownloadUrlChange,
                        onAnalyzeDownload = libraryViewModel::analyzeDownloadInput,
                        onSelectDownloadVariant = libraryViewModel::selectDownloadVariant,
                        onStartDownload = libraryViewModel::startDownloadFromInput,
                        onPauseDownload = libraryViewModel::pauseDownload,
                        onResumeDownload = libraryViewModel::resumeDownload,
                        onCancelDownload = libraryViewModel::cancelDownload,
                        onRetryDownload = libraryViewModel::retryDownload,
                        onPlayDownloaded = { task ->
                            val playable = libraryViewModel.downloader.toPlayableMediaItem(task)
                            if (playable != null) {
                                PlayerSessionHolder.startSession(
                                    context = this@MainActivity,
                                    repository = libraryViewModel.repository,
                                    playlist = listOf(playable),
                                    initialIndex = 0,
                                )
                                isPlayerVisible = true
                            }
                        },
                        onExtractDownloadAudio = libraryViewModel::extractAudioFromDownload,
                        onDeleteDownloadEntry = libraryViewModel::deleteDownloadEntry,
                        onReopenPlayer = {
                            if (PlayerSessionHolder.activeController.value != null) {
                                isPlayerVisible = true
                            }
                        },
                        onMiniTogglePlay = {
                            PlayerSessionHolder.activeController.value?.togglePlayPause()
                        },
                        onMiniNext = {
                            PlayerSessionHolder.activeController.value?.playNext()
                        },
                        onMiniStop = {
                            PlayerSessionHolder.stopAndRelease(this@MainActivity)
                        },
                        onSendFeedback = { sendFeedbackEmail() },
                        onOpenLiveTv = libraryViewModel::openLiveTv,
                        onCloseLiveTv = libraryViewModel::closeLiveTv,
                        onSelectLiveTvCategory = libraryViewModel::selectLiveTvCategory,
                        onToggleFavoriteChannel = { ch -> libraryViewModel.toggleFavoriteChannel(ch.id) },
                        onReloadLiveTv = libraryViewModel::reloadLiveTvChannels,
                        onOpenForYou = libraryViewModel::openForYou,
                        onCloseForYou = libraryViewModel::closeForYou,
                        onSetRecommendationsEnabled = libraryViewModel::setRecommendationsEnabled,
                        onClearWatchHistory = libraryViewModel::clearWatchHistory,
                    )

                    if (showOnboardingDialog) {
                        OnboardingPermissionDialog(
                            onAllowAndStart = {
                                playerPrefs.setOnboardingCompleted(true)
                                showOnboardingDialog = false
                                requestedOnce = true
                                permissionLauncher.launch(PermissionHelper.requiredMediaPermissions())
                            },
                            onPickSafInstead = {
                                playerPrefs.setOnboardingCompleted(true)
                                showOnboardingDialog = false
                                safFolderLauncher.launch(null)
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlayerVisible && PlayerSessionHolder.isPlayingVideoInBackgroundEligible()) {
            val bgAudio = PlayerSessionHolder.currentUiState?.backgroundPlayEnabled == true
            if (!bgAudio) {
                enterPipIfPossible()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        if (isFinishing) {
            val bg = PlayerSessionHolder.currentUiState?.backgroundPlayEnabled == true
            if (!bg) {
                PlayerSessionHolder.stopAndRelease(this)
            }
        }
        super.onDestroy()
    }

    private fun sendFeedbackEmail() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:hacksamsul2@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback_subject))
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_LONG).show()
        }
    }

    private fun sendFeedbackEmail() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:hacksamsul2@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback_subject))
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_LONG).show()
        }
    }

    private fun enterPipIfPossible() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                enterPictureInPictureMode(buildPipParams())
            }
        }
    }

    private fun updatePipParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isPlayerVisible) {
            runCatching {
                setPictureInPictureParams(buildPipParams())
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(): PictureInPictureParams {
        val isPlaying = PlayerSessionHolder.currentUiState?.isPlaying == true
        val iconRes = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val toggleIntent = PendingIntent.getBroadcast(
            this,
            201,
            Intent(ACTION_PIP_TOGGLE_PLAY).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val action = RemoteAction(
            Icon.createWithResource(this, iconRes),
            getString(R.string.play_pause),
            getString(R.string.play_pause),
            toggleIntent,
        )
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(listOf(action))
            .build()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        when {
            intent?.action == Intent.ACTION_VIEW -> {
                val dataUri = intent.data ?: return
                externalOpenRequest = dataUri to intent.type
            }
            intent?.action == Intent.ACTION_SEND -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!shared.isNullOrBlank()) {
                    sharedDownloadText = shared
                }
            }
            intent?.hasExtra(WidgetStateStore.EXTRA_RESUME_VIDEO_URI) == true -> {
                val videoUri = intent.getStringExtra(WidgetStateStore.EXTRA_RESUME_VIDEO_URI)
                if (!videoUri.isNullOrBlank()) {
                    widgetLaunchRequest = ACTION_RESUME_VIDEO_FROM_WIDGET to videoUri
                }
            }
            intent?.hasExtra(WidgetStateStore.EXTRA_WIDGET_ACTION) == true -> {
                val action = intent.getStringExtra(WidgetStateStore.EXTRA_WIDGET_ACTION)
                val uri = intent.getStringExtra(WidgetStateStore.EXTRA_WIDGET_MEDIA_URI)
                if (!action.isNullOrBlank()) {
                    widgetLaunchRequest = action to uri
                }
            }
            intent?.getBooleanExtra(PlaybackForegroundService.EXTRA_REOPEN_PLAYER, false) == true -> {
                if (PlayerSessionHolder.activeController.value != null) {
                    isPlayerVisible = true
                }
            }
        }
    }

    companion object {
        private const val ACTION_PIP_TOGGLE_PLAY = "com.example.action.PIP_TOGGLE_PLAY"
        private const val ACTION_RESUME_VIDEO_FROM_WIDGET = "action_resume_video_from_widget"
    }
}
