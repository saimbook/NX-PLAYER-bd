package com.example.ui.library

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.downloader.LinkQualityVariant
import com.example.data.repository.DuplicateGroup
import com.example.data.repository.LiveTvCategory
import com.example.data.repository.LiveTvChannel
import com.example.data.repository.LiveTvRepository
import com.example.data.repository.ThumbnailCache
import com.example.model.DownloadTaskItem
import com.example.model.LibraryTab
import com.example.model.MediaFilter
import com.example.model.MediaFolder
import com.example.model.MediaItem
import com.example.model.MediaPlaylist
import com.example.model.MediaType
import com.example.model.MusicAlbum
import com.example.model.MusicArtist
import com.example.model.MusicSubTab
import com.example.model.SortDirection
import com.example.model.SortOption
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeColor
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.CyanWave
import com.example.ui.theme.DimText
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SteelText
import com.example.util.formatDateSec
import com.example.util.formatDuration
import com.example.util.formatFileSize
import com.example.util.toBengali

import com.example.ui.player.PlayerUiState

private enum class PinDialogMode {
    NONE,
    SET_PIN,
    ENTER_PIN,
    CHANGE_PIN,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    activePlayerState: PlayerUiState?,
    showSettingsFallback: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddSafFolder: () -> Unit,
    onRemoveSafFolder: (MediaFolder) -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onTabSelected: (LibraryTab) -> Unit,
    onFilterSelected: (MediaFilter) -> Unit,
    onSortSelected: (SortOption, SortDirection) -> Unit,
    onFolderClick: (MediaFolder) -> Unit,
    onBackFromFolder: () -> Unit,
    onOpenPlaylist: (MediaPlaylist) -> Unit,
    onBackFromPlaylist: () -> Unit,
    onCreatePlaylist: (name: String, initialItem: MediaItem?) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddItemToPlaylist: (playlistId: Long, item: MediaItem) -> Unit,
    onRemoveItemFromPlaylist: (playlistId: Long, item: MediaItem) -> Unit,
    onSetupPrivatePin: (pin: String, itemToLock: MediaItem?) -> Unit,
    onChangePrivatePin: (pin: String) -> Unit,
    onUnlockPrivateFolder: (pin: String) -> Boolean,
    onClosePrivateFolder: () -> Unit,
    onLockInPrivate: (MediaItem) -> Unit,
    onUnlockFromPrivate: (MediaItem) -> Unit,
    onRenameMedia: (MediaItem, String) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onOpenFavorites: () -> Unit,
    onCloseFavorites: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onCloseStorageAnalyzer: () -> Unit,
    onLargeFileThresholdChange: (Int) -> Unit,
    currentThemeColor: AppThemeColor,
    currentLanguage: AppLanguage,
    onSelectThemeColor: (AppThemeColor) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onPlayMedia: (item: MediaItem, playlist: List<MediaItem>, shuffleOverride: Boolean?) -> Unit,
    onPlayLastVideo: () -> Unit,
    onMusicSubTabSelected: (MusicSubTab) -> Unit,
    onOpenMusicAlbum: (MusicAlbum) -> Unit,
    onOpenMusicArtist: (MusicArtist) -> Unit,
    onBackFromMusicCollection: () -> Unit,
    onDownloadUrlChange: (String) -> Unit,
    onAnalyzeDownload: () -> Unit,
    onSelectDownloadVariant: (LinkQualityVariant) -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: (DownloadTaskItem) -> Unit,
    onResumeDownload: (DownloadTaskItem) -> Unit,
    onCancelDownload: (DownloadTaskItem) -> Unit,
    onRetryDownload: (DownloadTaskItem) -> Unit,
    onPlayDownloaded: (DownloadTaskItem) -> Unit,
    onExtractDownloadAudio: (DownloadTaskItem) -> Unit,
    onDeleteDownloadEntry: (DownloadTaskItem) -> Unit,
    onReopenPlayer: () -> Unit,
    onMiniTogglePlay: () -> Unit,
    onMiniNext: () -> Unit,
    onMiniStop: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLiveTv: () -> Unit,
    onCloseLiveTv: () -> Unit,
    onSelectLiveTvCategory: (LiveTvCategory) -> Unit,
    onToggleFavoriteChannel: (LiveTvChannel) -> Unit,
    onReloadLiveTv: () -> Unit,
    onOpenForYou: () -> Unit,
    onCloseForYou: () -> Unit,
    onSetRecommendationsEnabled: (Boolean) -> Unit,
    onClearWatchHistory: () -> Unit,
) {
    var isSearchOpen by remember { mutableStateOf(false) }

    when {
        isSearchOpen -> BackHandler {
            onSearchChange("")
            isSearchOpen = false
        }
        state.inPrivateFolder -> BackHandler(onBack = onClosePrivateFolder)
        state.inStorageAnalyzerView -> BackHandler(onBack = onCloseStorageAnalyzer)
        state.inForYouView -> BackHandler(onBack = onCloseForYou)
        state.inLiveTvView -> BackHandler(onBack = onCloseLiveTv)
        state.inFavoritesView -> BackHandler(onBack = onCloseFavorites)
        state.selectedFolderId != null -> BackHandler(onBack = onBackFromFolder)
        state.selectedPlaylistId != null -> BackHandler(onBack = onBackFromPlaylist)
        state.selectedMusicAlbumId != null || state.selectedMusicArtistId != null ->
            BackHandler(onBack = onBackFromMusicCollection)
        state.activeTab == LibraryTab.MUSIC || state.activeTab == LibraryTab.DOWNLOADER ->
            BackHandler { onTabSelected(LibraryTab.FOLDERS) }
    }

    var showSortSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showThemeLanguageDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingPlaylistAddItem by remember { mutableStateOf<MediaItem?>(null) }
    var pinDialogMode by remember { mutableStateOf(PinDialogMode.NONE) }
    var pendingPrivateLockItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingRenameItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingDeletePlaylist by remember { mutableStateOf<MediaPlaylist?>(null) }
    var pendingDeleteDownload by remember { mutableStateOf<DownloadTaskItem?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val screenContext = LocalContext.current

    val openPrivateEntry: () -> Unit = {
        pendingPrivateLockItem = null
        pinDialogMode = if (state.hasPrivatePin) PinDialogMode.ENTER_PIN else PinDialogMode.SET_PIN
    }

    val requestLockItem: (MediaItem) -> Unit = { item ->
        if (state.hasPrivatePin) {
            onLockInPrivate(item)
        } else {
            pendingPrivateLockItem = item
            pinDialogMode = PinDialogMode.SET_PIN
        }
    }

    val inMusicSub = state.selectedMusicAlbumId != null || state.selectedMusicArtistId != null
    val subHeaderTitle = when {
        state.inPrivateFolder -> stringResource(R.string.private_folder)
        state.inStorageAnalyzerView -> stringResource(R.string.storage_analyzer_title)
        state.inForYouView -> stringResource(R.string.for_you_title)
        state.inLiveTvView -> stringResource(R.string.live_tv_title)
        state.inFavoritesView -> stringResource(R.string.favorites_title)
        state.selectedFolderId != null -> state.selectedFolderName
        state.selectedPlaylistId != null -> state.selectedPlaylistName
        inMusicSub -> state.selectedMusicCollectionTitle
        state.activeTab == LibraryTab.MUSIC -> stringResource(R.string.tab_music)
        state.activeTab == LibraryTab.DOWNLOADER -> stringResource(R.string.tab_downloader)
        else -> null
    }
    val showPlayLastVideoFab = !isSearchOpen &&
        !state.inPrivateFolder &&
        !state.inStorageAnalyzerView &&
        !state.inForYouView &&
        !state.inLiveTvView &&
        state.activeTab != LibraryTab.DOWNLOADER &&
        state.activeTab != LibraryTab.MUSIC

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (showPlayLastVideoFab) {
                FloatingActionButton(
                    onClick = onPlayLastVideo,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                    modifier = Modifier.testTag("play_last_video_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.play_last_video),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (activePlayerState != null) {
                    MiniPlayerBar(
                        playerState = activePlayerState,
                        onOpenPlayer = onReopenPlayer,
                        onTogglePlay = onMiniTogglePlay,
                        onNext = onMiniNext,
                        onStop = onMiniStop,
                    )
                }
                NxBottomNavigationBar(
                    activeTab = state.activeTab,
                    onTabSelected = { tab ->
                        isSearchOpen = false
                        onTabSelected(tab)
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                MxTopHeader(
                    subTitle = subHeaderTitle,
                    isSearchOpen = isSearchOpen,
                    searchQuery = state.searchQuery,
                    showSearchAndSort = state.activeTab != LibraryTab.DOWNLOADER,
                    mediaFilter = state.mediaFilter,
                    onOpenSearch = { isSearchOpen = true },
                    onCloseSearch = {
                        onSearchChange("")
                        isSearchOpen = false
                    },
                    onSearchChange = onSearchChange,
                    onOpenSortSheet = { showSortSheet = true },
                    onBackFromSub = {
                        when {
                            state.inPrivateFolder -> onClosePrivateFolder()
                            state.inStorageAnalyzerView -> onCloseStorageAnalyzer()
                            state.inForYouView -> onCloseForYou()
                            state.inLiveTvView -> onCloseLiveTv()
                            state.inFavoritesView -> onCloseFavorites()
                            state.selectedFolderId != null -> onBackFromFolder()
                            state.selectedPlaylistId != null -> onBackFromPlaylist()
                            inMusicSub -> onBackFromMusicCollection()
                            state.activeTab == LibraryTab.MUSIC || state.activeTab == LibraryTab.DOWNLOADER ->
                                onTabSelected(LibraryTab.FOLDERS)
                        }
                    },
                    onAddSafFolder = onAddSafFolder,
                    onRefresh = onRefresh,
                    onOpenPrivateFolder = openPrivateEntry,
                    onOpenFavorites = {
                        isSearchOpen = false
                        onOpenFavorites()
                    },
                    onOpenStorageAnalyzer = {
                        isSearchOpen = false
                        onOpenStorageAnalyzer()
                    },
                    onFilterSelected = onFilterSelected,
                    onOpenMusic = {
                        isSearchOpen = false
                        onTabSelected(LibraryTab.MUSIC)
                    },
                    onOpenForYou = {
                        isSearchOpen = false
                        onOpenForYou()
                    },
                    onOpenLiveTv = {
                        isSearchOpen = false
                        onOpenLiveTv()
                    },
                    onOpenDownloader = {
                        isSearchOpen = false
                        onTabSelected(LibraryTab.DOWNLOADER)
                    },
                    onOpenThemeAndLanguage = { showThemeLanguageDialog = true },
                    onOpenAbout = { showAboutDialog = true },
                )

                HorizontalDivider(
                    color = ObsidianOutline.copy(alpha = 0.35f),
                    thickness = 1.dp,
                )

                if (!state.hasMediaPermission &&
                    state.activeTab != LibraryTab.DOWNLOADER &&
                    !state.inLiveTvView
                ) {
                    PermissionBannerCard(
                        showSettingsFallback = showSettingsFallback,
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        state.isLoading && state.allItems.isEmpty() && state.folders.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        state.inPrivateFolder && state.isPrivateUnlocked -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { pinDialogMode = PinDialogMode.CHANGE_PIN },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.change_pin), color = IvoryText)
                                    }
                                    Button(
                                        onClick = onClosePrivateFolder,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("লক করুন")
                                    }
                                }
                                MediaItemsCollection(
                                    items = state.privateItems,
                                    favoriteUris = state.favoriteUriSet,
                                    isSearching = state.searchQuery.isNotBlank(),
                                    isPrivateView = true,
                                    onItemClick = { item ->
                                        onPlayMedia(item, state.privateItems, null)
                                    },
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToPlaylist = { pendingPlaylistAddItem = it },
                                    onLockToggle = onUnlockFromPrivate,
                                    onRenameMedia = { pendingRenameItem = it },
                                    onDeleteMedia = { pendingDeleteItem = it },
                                    onShareMedia = onShareMedia,
                                    onAddSafFolder = onAddSafFolder,
                                    onRefresh = onRefresh,
                                )
                            }
                        }

                        state.inStorageAnalyzerView -> {
                            StorageAnalyzerCollection(
                                isScanning = state.isAnalyzingStorage,
                                duplicateGroups = state.duplicateGroups,
                                largeFiles = state.largeFiles,
                                thresholdMb = state.largeFileThresholdMb,
                                onThresholdChange = onLargeFileThresholdChange,
                                onPlayItem = { item ->
                                    onPlayMedia(item, listOf(item), null)
                                },
                                onRequestDelete = { item ->
                                    pendingDeleteItem = item
                                },
                            )
                        }

                        state.inLiveTvView -> {
                            LiveTvSectionContent(
                                channels = state.liveTvChannels,
                                selectedCategory = state.liveTvCategory,
                                favoriteChannelIds = state.favoriteChannelIds,
                                isSearching = state.searchQuery.isNotBlank(),
                                onSelectCategory = onSelectLiveTvCategory,
                                onPlayChannel = { channel ->
                                    val queue = state.liveTvChannels.map { LiveTvRepository.toMediaItem(it) }
                                    val selectedItem = LiveTvRepository.toMediaItem(channel)
                                    onPlayMedia(selectedItem, queue.ifEmpty { listOf(selectedItem) }, false)
                                },
                                onToggleFavoriteChannel = onToggleFavoriteChannel,
                                onRetryReload = onReloadLiveTv,
                            )
                        }

                        state.inForYouView -> {
                            ForYouSectionContent(
                                items = state.forYouItems,
                                recommendationsEnabled = state.recommendationsEnabled,
                                favoriteUris = state.favoriteUriSet,
                                onToggleRecommendations = onSetRecommendationsEnabled,
                                onRequestClearHistory = { showClearHistoryDialog = true },
                                onPlayItem = { item ->
                                    onPlayMedia(item, state.forYouItems.ifEmpty { listOf(item) }, null)
                                },
                                onRefresh = onRefresh,
                            )
                        }

                        state.inLiveTvView -> {
                            LiveTvSectionContent(
                                channels = state.liveTvChannels,
                                selectedCategory = state.liveTvCategory,
                                favoriteChannelIds = state.favoriteChannelIds,
                                isSearching = state.searchQuery.isNotBlank(),
                                onSelectCategory = onSelectLiveTvCategory,
                                onPlayChannel = { channel ->
                                    val queue = state.liveTvChannels.map { LiveTvRepository.toMediaItem(it) }
                                    val selectedItem = LiveTvRepository.toMediaItem(channel)
                                    onPlayMedia(selectedItem, queue.ifEmpty { listOf(selectedItem) }, false)
                                },
                                onToggleFavoriteChannel = onToggleFavoriteChannel,
                                onRetryReload = onReloadLiveTv,
                            )
                        }

                        state.inFavoritesView -> {
                            if (state.favoriteItems.isEmpty()) {
                                FavoritesEmptyState(onRefresh = onRefresh)
                            } else {
                                MediaItemsCollection(
                                    items = state.favoriteItems,
                                    favoriteUris = state.favoriteUriSet,
                                    isSearching = state.searchQuery.isNotBlank(),
                                    onItemClick = { item ->
                                        onPlayMedia(item, state.favoriteItems, null)
                                    },
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToPlaylist = { pendingPlaylistAddItem = it },
                                    onLockToggle = requestLockItem,
                                    onRenameMedia = { pendingRenameItem = it },
                                    onDeleteMedia = { pendingDeleteItem = it },
                                    onShareMedia = onShareMedia,
                                    onAddSafFolder = onAddSafFolder,
                                    onRefresh = onRefresh,
                                )
                            }
                        }

                        state.selectedFolderId != null -> {
                            MediaItemsCollection(
                                items = state.selectedFolderItems,
                                favoriteUris = state.favoriteUriSet,
                                isSearching = state.searchQuery.isNotBlank(),
                                onItemClick = { item ->
                                    onPlayMedia(item, state.selectedFolderItems, null)
                                },
                                onToggleFavorite = onToggleFavorite,
                                onAddToPlaylist = { pendingPlaylistAddItem = it },
                                onLockToggle = requestLockItem,
                                onRenameMedia = { pendingRenameItem = it },
                                onDeleteMedia = { pendingDeleteItem = it },
                                onShareMedia = onShareMedia,
                                onAddSafFolder = onAddSafFolder,
                                onRefresh = onRefresh,
                            )
                        }

                        state.selectedPlaylistId != null -> {
                            val plId = state.selectedPlaylistId
                            MediaItemsCollection(
                                items = state.selectedPlaylistItems,
                                favoriteUris = state.favoriteUriSet,
                                isSearching = state.searchQuery.isNotBlank(),
                                onItemClick = { item ->
                                    onPlayMedia(item, state.selectedPlaylistItems, null)
                                },
                                onToggleFavorite = onToggleFavorite,
                                onAddToPlaylist = { pendingPlaylistAddItem = it },
                                onLockToggle = requestLockItem,
                                onRenameMedia = { pendingRenameItem = it },
                                onDeleteMedia = { pendingDeleteItem = it },
                                onShareMedia = onShareMedia,
                                onRemoveFromCurrentPlaylist = { item ->
                                    onRemoveItemFromPlaylist(plId, item)
                                },
                                onAddSafFolder = onAddSafFolder,
                                onRefresh = onRefresh,
                            )
                        }

                        state.activeTab == LibraryTab.FOLDERS -> {
                            FoldersCollection(
                                folders = state.folders,
                                continueWatchingItems = state.continueWatchingItems,
                                forYouItems = if (state.recommendationsEnabled) state.forYouItems else emptyList(),
                                isSearching = state.searchQuery.isNotBlank(),
                                onContinueWatchingClick = { item ->
                                    val queue = state.allItems
                                        .filter { it.mediaType == MediaType.VIDEO }
                                        .ifEmpty { state.continueWatchingItems }
                                    onPlayMedia(item, queue, null)
                                },
                                onForYouClick = { item ->
                                    onPlayMedia(item, state.forYouItems.ifEmpty { listOf(item) }, null)
                                },
                                onOpenForYou = onOpenForYou,
                                onFolderClick = onFolderClick,
                                onRemoveSafFolder = onRemoveSafFolder,
                                onAddSafFolder = onAddSafFolder,
                                onRefresh = onRefresh,
                            )
                        }

                        state.activeTab == LibraryTab.MUSIC -> {
                            MusicSectionContent(
                                subTab = state.musicSubTab,
                                songs = state.musicSongs,
                                albums = state.musicAlbums,
                                artists = state.musicArtists,
                                playlists = state.playlists,
                                favoriteUris = state.favoriteUriSet,
                                selectedAlbumId = state.selectedMusicAlbumId,
                                selectedArtistId = state.selectedMusicArtistId,
                                selectedCollectionSongs = state.selectedMusicCollectionSongs,
                                onSelectSubTab = onMusicSubTabSelected,
                                onOpenAlbum = onOpenMusicAlbum,
                                onOpenArtist = onOpenMusicArtist,
                                onOpenPlaylist = onOpenPlaylist,
                                onCreatePlaylist = { showCreatePlaylistDialog = true },
                                onPlayMedia = { item, queue, shuffle ->
                                    onPlayMedia(item, queue, shuffle)
                                },
                                onToggleFavorite = onToggleFavorite,
                                onAddToPlaylist = { pendingPlaylistAddItem = it },
                                onLockToggle = requestLockItem,
                                onRenameMedia = { pendingRenameItem = it },
                                onDeleteMedia = { pendingDeleteItem = it },
                                onShareMedia = onShareMedia,
                                onRefresh = onRefresh,
                            )
                        }

                        state.activeTab == LibraryTab.PLAYLISTS -> {
                            PlaylistsCollection(
                                playlists = state.playlists,
                                favoriteCount = state.favoriteItems.size,
                                onOpenFavorites = onOpenFavorites,
                                onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                onPlaylistClick = onOpenPlaylist,
                                onPlayAllClick = { pl ->
                                    if (pl.items.isNotEmpty()) {
                                        onPlayMedia(pl.items.first(), pl.items, null)
                                    }
                                },
                                onDeletePlaylist = { pl -> pendingDeletePlaylist = pl },
                            )
                        }

                        state.activeTab == LibraryTab.DOWNLOADER -> {
                            DownloaderSectionContent(
                                urlInput = state.downloadUrlInput,
                                statusMessage = state.downloadStatusMessage,
                                isAnalyzing = state.isAnalyzingLink,
                                analyzedPreview = state.analyzedLinkPreview,
                                selectedVariant = state.selectedDownloadVariant,
                                extractingAudioId = state.extractingAudioId,
                                downloads = state.downloads,
                                onUrlChange = onDownloadUrlChange,
                                onAnalyzeLink = onAnalyzeDownload,
                                onSelectVariant = onSelectDownloadVariant,
                                onStartDownload = onStartDownload,
                                onPauseDownload = onPauseDownload,
                                onResumeDownload = onResumeDownload,
                                onCancelDownload = onCancelDownload,
                                onRetryDownload = onRetryDownload,
                                onPlayDownloaded = onPlayDownloaded,
                                onExtractAudio = onExtractDownloadAudio,
                                onDeleteEntry = { dl -> pendingDeleteDownload = dl },
                            )
                        }

                        else -> {
                            MediaItemsCollection(
                                items = state.allItems,
                                favoriteUris = state.favoriteUriSet,
                                isSearching = state.searchQuery.isNotBlank(),
                                onItemClick = { item ->
                                    onPlayMedia(item, state.allItems, null)
                                },
                                onToggleFavorite = onToggleFavorite,
                                onAddToPlaylist = { pendingPlaylistAddItem = it },
                                onLockToggle = requestLockItem,
                                onRenameMedia = { pendingRenameItem = it },
                                onDeleteMedia = { pendingDeleteItem = it },
                                onShareMedia = onShareMedia,
                                onAddSafFolder = onAddSafFolder,
                                onRefresh = onRefresh,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = IvoryText,
        ) {
            SortBottomSheetContent(
                currentOption = state.sortOption,
                currentDirection = state.sortDirection,
                onSelect = { opt, dir ->
                    onSortSelected(opt, dir)
                    showSortSheet = false
                },
            )
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name, pendingPlaylistAddItem)
                pendingPlaylistAddItem = null
                showCreatePlaylistDialog = false
            },
        )
    }

    val targetItem = pendingPlaylistAddItem
    if (targetItem != null && !showCreatePlaylistDialog) {
        AddToPlaylistDialog(
            itemTitle = targetItem.title,
            playlists = state.playlists,
            onSelectPlaylist = { playlistId ->
                onAddItemToPlaylist(playlistId, targetItem)
                pendingPlaylistAddItem = null
            },
            onCreateNew = {
                showCreatePlaylistDialog = true
            },
            onDismiss = { pendingPlaylistAddItem = null },
        )
    }

    if (pinDialogMode != PinDialogMode.NONE) {
        PrivatePinDialog(
            mode = pinDialogMode,
            onVerifyPin = { pin ->
                val ok = onUnlockPrivateFolder(pin)
                if (ok) {
                    pinDialogMode = PinDialogMode.NONE
                }
                ok
            },
            onSaveNewPin = { pin ->
                if (pinDialogMode == PinDialogMode.CHANGE_PIN) {
                    onChangePrivatePin(pin)
                } else {
                    onSetupPrivatePin(pin, pendingPrivateLockItem)
                    pendingPrivateLockItem = null
                }
                pinDialogMode = PinDialogMode.NONE
            },
            onDismiss = {
                pendingPrivateLockItem = null
                pinDialogMode = PinDialogMode.NONE
            },
        )
    }

    val renameTarget = pendingRenameItem
    if (renameTarget != null) {
        RenameFileDialog(
            currentTitle = renameTarget.title,
            onDismiss = { pendingRenameItem = null },
            onConfirm = { newName ->
                onRenameMedia(renameTarget, newName)
                pendingRenameItem = null
            },
        )
    }

    val deleteTarget = pendingDeleteItem
    if (deleteTarget != null) {
        DeleteFileConfirmDialog(
            itemTitle = deleteTarget.title,
            onDismiss = { pendingDeleteItem = null },
            onConfirm = {
                onDeleteMedia(deleteTarget)
                pendingDeleteItem = null
            },
        )
    }

    val deletePlaylistTarget = pendingDeletePlaylist
    if (deletePlaylistTarget != null) {
        ConfirmSimpleDeleteDialog(
            title = stringResource(R.string.confirm_delete_playlist_title),
            itemName = deletePlaylistTarget.name,
            desc = stringResource(R.string.confirm_delete_playlist_desc),
            onDismiss = { pendingDeletePlaylist = null },
            onConfirm = {
                onDeletePlaylist(deletePlaylistTarget.id)
                pendingDeletePlaylist = null
            },
        )
    }

    val deleteDownloadTarget = pendingDeleteDownload
    if (deleteDownloadTarget != null) {
        ConfirmSimpleDeleteDialog(
            title = stringResource(R.string.confirm_delete_download_title),
            itemName = deleteDownloadTarget.fileName,
            desc = stringResource(R.string.confirm_delete_download_desc),
            onDismiss = { pendingDeleteDownload = null },
            onConfirm = {
                onDeleteDownloadEntry(deleteDownloadTarget)
                pendingDeleteDownload = null
            },
        )
    }

    if (showThemeLanguageDialog) {
        SettingsDialog(
            currentThemeColor = currentThemeColor,
            currentLanguage = currentLanguage,
            recommendationsEnabled = state.recommendationsEnabled,
            onSelectThemeColor = onSelectThemeColor,
            onSelectLanguage = onSelectLanguage,
            onToggleRecommendations = onSetRecommendationsEnabled,
            onRequestClearHistory = {
                showThemeLanguageDialog = false
                showClearHistoryDialog = true
            },
            onSendFeedback = {
                showThemeLanguageDialog = false
                onSendFeedback()
            },
            onOpenPrivacyPolicy = {
                showThemeLanguageDialog = false
                showPrivacyPolicyDialog = true
            },
            onDismiss = { showThemeLanguageDialog = false },
        )
    }

    if (showClearHistoryDialog) {
        ClearWatchHistoryConfirmDialog(
            onDismiss = { showClearHistoryDialog = false },
            onConfirm = {
                onClearWatchHistory()
                showClearHistoryDialog = false
                android.widget.Toast.makeText(
                    screenContext,
                    R.string.for_you_history_cleared,
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicyDialog = false })
    }

    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun MxTopHeader(
    subTitle: String?,
    isSearchOpen: Boolean,
    searchQuery: String,
    showSearchAndSort: Boolean,
    mediaFilter: MediaFilter,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSortSheet: () -> Unit,
    onBackFromSub: () -> Unit,
    onAddSafFolder: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPrivateFolder: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onFilterSelected: (MediaFilter) -> Unit,
    onOpenMusic: () -> Unit,
    onOpenForYou: () -> Unit,
    onOpenLiveTv: () -> Unit,
    onOpenDownloader: () -> Unit,
    onOpenThemeAndLanguage: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    var overflowExpanded by remember { mutableStateOf(false) }

    if (isSearchOpen) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onCloseSearch,
                modifier = Modifier.testTag("close_search_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.go_back),
                    tint = IvoryText,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = DimText,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = IvoryText),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_input"),
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_search),
                        tint = SteelText,
                    )
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = if (subTitle != null) 4.dp else 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (subTitle != null) {
            IconButton(
                onClick = onBackFromSub,
                modifier = Modifier.testTag("back_to_folders_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_folders),
                    tint = IvoryText,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = subTitle,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        if (showSearchAndSort) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("search_icon_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.open_search),
                    tint = IvoryText,
                )
            }
            IconButton(
                onClick = onOpenSortSheet,
                modifier = Modifier.testTag("sort_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = stringResource(R.string.sort_label),
                    tint = IvoryText,
                )
            }
        }

        Box {
            IconButton(
                onClick = { overflowExpanded = true },
                modifier = Modifier.testTag("more_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = IvoryText,
                )
            }
            DropdownMenu(
                expanded = overflowExpanded,
                onDismissRequest = { overflowExpanded = false },
                containerColor = ObsidianElevated,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_folder), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = {
                        overflowExpanded = false
                        onAddSafFolder()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.refresh_library), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = IvoryText)
                    },
                    onClick = {
                        overflowExpanded = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.private_folder), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenPrivateFolder()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.favorites_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralFlame)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenFavorites()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.storage_analyzer_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = CyanWave)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenStorageAnalyzer()
                    },
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))
                Text(
                    text = stringResource(R.string.filter_menu_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.filter_all),
                            color = if (mediaFilter == MediaFilter.ALL) MaterialTheme.colorScheme.primary else IvoryText,
                        )
                    },
                    trailingIcon = if (mediaFilter == MediaFilter.ALL) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = {
                        overflowExpanded = false
                        onFilterSelected(MediaFilter.ALL)
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.filter_video),
                            color = if (mediaFilter == MediaFilter.VIDEO) MaterialTheme.colorScheme.primary else IvoryText,
                        )
                    },
                    trailingIcon = if (mediaFilter == MediaFilter.VIDEO) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = {
                        overflowExpanded = false
                        onFilterSelected(MediaFilter.VIDEO)
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.filter_audio),
                            color = if (mediaFilter == MediaFilter.AUDIO) MaterialTheme.colorScheme.primary else IvoryText,
                        )
                    },
                    trailingIcon = if (mediaFilter == MediaFilter.AUDIO) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = {
                        overflowExpanded = false
                        onFilterSelected(MediaFilter.AUDIO)
                    },
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tab_music), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CyanWave)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenMusic()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.for_you_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.testTag("menu_for_you"),
                    onClick = {
                        overflowExpanded = false
                        onOpenForYou()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.for_you_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.testTag("menu_for_you"),
                    onClick = {
                        overflowExpanded = false
                        onOpenForYou()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.live_tv_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = CoralFlame)
                    },
                    modifier = Modifier.testTag("menu_live_tv"),
                    onClick = {
                        overflowExpanded = false
                        onOpenLiveTv()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tab_downloader), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenDownloader()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    modifier = Modifier.testTag("menu_theme_language"),
                    onClick = {
                        overflowExpanded = false
                        onOpenThemeAndLanguage()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.about_title), color = IvoryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = SteelText)
                    },
                    onClick = {
                        overflowExpanded = false
                        onOpenAbout()
                    },
                )
            }
        }
    }
}

@Composable
private fun NxBottomNavigationBar(
    activeTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            color = ObsidianOutline.copy(alpha = 0.45f),
            thickness = 1.dp,
        )
        NavigationBar(
            containerColor = ObsidianSurface,
            contentColor = IvoryText,
            windowInsets = WindowInsets.navigationBars,
        ) {
            NavigationBarItem(
                selected = activeTab == LibraryTab.FOLDERS,
                onClick = { onTabSelected(LibraryTab.FOLDERS) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = stringResource(R.string.tab_folders),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_folders),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = SteelText,
                    unselectedTextColor = SteelText,
                ),
                modifier = Modifier.testTag("tab_folders"),
            )
            NavigationBarItem(
                selected = activeTab == LibraryTab.ALL_FILES,
                onClick = { onTabSelected(LibraryTab.ALL_FILES) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = stringResource(R.string.tab_all_media),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_all_media),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = SteelText,
                    unselectedTextColor = SteelText,
                ),
                modifier = Modifier.testTag("tab_all_files"),
            )
            NavigationBarItem(
                selected = activeTab == LibraryTab.PLAYLISTS,
                onClick = { onTabSelected(LibraryTab.PLAYLISTS) },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = stringResource(R.string.playlists_tab),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.playlists_tab),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = SteelText,
                    unselectedTextColor = SteelText,
                ),
                modifier = Modifier.testTag("tab_playlists"),
            )
        }
    }
}

@Composable
private fun PermissionBannerCard(
    showSettingsFallback: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.permission_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.permission_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = if (showSettingsFallback) onOpenSettings else onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("permission_grant_button"),
            ) {
                Icon(
                    imageVector = if (showSettingsFallback) Icons.Rounded.Settings else Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (showSettingsFallback) R.string.permission_settings else R.string.permission_grant,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun FoldersCollection(
    folders: List<MediaFolder>,
    continueWatchingItems: List<MediaItem>,
    forYouItems: List<MediaItem>,
    isSearching: Boolean,
    onContinueWatchingClick: (MediaItem) -> Unit,
    onForYouClick: (MediaItem) -> Unit,
    onOpenForYou: () -> Unit,
    onFolderClick: (MediaFolder) -> Unit,
    onRemoveSafFolder: (MediaFolder) -> Unit,
    onAddSafFolder: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (folders.isEmpty() && continueWatchingItems.isEmpty() && forYouItems.isEmpty()) {
        EmptyStateView(
            isSearching = isSearching,
            onAddSafFolder = onAddSafFolder,
            onRefresh = onRefresh,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1
        if (columns == 1) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
            ) {
                if (!isSearching && continueWatchingItems.isNotEmpty()) {
                    item(key = "continue_watching_section") {
                        ContinueWatchingRow(
                            items = continueWatchingItems,
                            onItemClick = onContinueWatchingClick,
                        )
                    }
                }
                if (!isSearching && forYouItems.isNotEmpty()) {
                    item(key = "for_you_section") {
                        ForYouHomeRow(
                            items = forYouItems,
                            onItemClick = onForYouClick,
                            onOpenForYouScreen = onOpenForYou,
                        )
                    }
                }
                items(folders, key = { it.id }) { folder ->
                    FolderListRow(
                        folder = folder,
                        onClick = { onFolderClick(folder) },
                        onRemove = { onRemoveSafFolder(folder) },
                    )
                    HorizontalDivider(
                        color = ObsidianOutline.copy(alpha = 0.25f),
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(start = 76.dp),
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = 88.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!isSearching && continueWatchingItems.isNotEmpty()) {
                    item(
                        key = "continue_watching_section",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        ContinueWatchingRow(
                            items = continueWatchingItems,
                            onItemClick = onContinueWatchingClick,
                        )
                    }
                }
                if (!isSearching && forYouItems.isNotEmpty()) {
                    item(
                        key = "for_you_section",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        ForYouHomeRow(
                            items = forYouItems,
                            onItemClick = onForYouClick,
                            onOpenForYouScreen = onOpenForYou,
                        )
                    }
                }
                items(folders, key = { it.id }) { folder ->
                    FolderListRow(
                        folder = folder,
                        onClick = { onFolderClick(folder) },
                        onRemove = { onRemoveSafFolder(folder) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingRow(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp)
            .testTag("continue_watching_section"),
    ) {
        Text(
            text = stringResource(R.string.continue_watching),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { "cw_${it.uri}" }) { item ->
                ContinueWatchingCard(
                    item = item,
                    onClick = { onItemClick(item) },
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(
            color = ObsidianOutline.copy(alpha = 0.25f),
            thickness = 0.75.dp,
        )
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItem,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val thumbKey = item.uri.toString()
    val thumb by produceState<Bitmap?>(initialValue = ThumbnailCache.getCached(thumbKey), key1 = thumbKey) {
        if (value == null) {
            value = ThumbnailCache.loadThumbnail(context, item)
        }
    }
    Surface(
        onClick = onClick,
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(164.dp)
            .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .testTag("continue_watching_card"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center,
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb!!.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (item.effectiveDurationMs > 0L) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp),
                    ) {
                        Text(
                            text = "${formatDuration(item.resumePositionMs)} / ${formatDuration(item.effectiveDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { item.progressFraction.coerceAtLeast(0.03f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = ObsidianOutline.copy(alpha = 0.55f),
                )
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FolderListRow(
    folder: MediaFolder,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("folder_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (folder.isSafFolder) CyanMuted else MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (folder.isSafFolder) Icons.Rounded.FolderSpecial else Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (folder.isSafFolder) CyanWave else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (folder.isSafFolder) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = CyanMuted,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.saf_folder_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanWave,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val totalFiles = folder.videoCount + folder.audioCount
            Text(
                text = "${totalFiles.toBengali()}টি ফাইল",
                style = MaterialTheme.typography.bodyMedium,
                color = SteelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (folder.isSafFolder && folder.safTreeUri != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.remove_folder),
                    tint = SteelText,
                )
            }
        }
    }
}

@Composable
private fun MediaItemsCollection(
    items: List<MediaItem>,
    favoriteUris: Set<String>,
    isSearching: Boolean,
    isPrivateView: Boolean = false,
    onItemClick: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onLockToggle: (MediaItem) -> Unit,
    onRenameMedia: (MediaItem) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRemoveFromCurrentPlaylist: ((MediaItem) -> Unit)? = null,
    onAddSafFolder: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (items.isEmpty()) {
        EmptyStateView(
            isSearching = isSearching,
            onAddSafFolder = onAddSafFolder,
            onRefresh = onRefresh,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1
        if (columns == 1) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    val isFav = item.uri.toString() in favoriteUris
                    MediaItemCard(
                        item = item,
                        isPrivateView = isPrivateView,
                        isFavorite = isFav,
                        onClick = { onItemClick(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        onAddToPlaylist = { onAddToPlaylist(item) },
                        onLockToggle = { onLockToggle(item) },
                        onRename = { onRenameMedia(item) },
                        onDelete = { onDeleteMedia(item) },
                        onShare = { onShareMedia(item) },
                        onRemoveFromPlaylist = onRemoveFromCurrentPlaylist?.let { fn -> { fn(item) } },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    val isFav = item.uri.toString() in favoriteUris
                    MediaItemCard(
                        item = item,
                        isPrivateView = isPrivateView,
                        isFavorite = isFav,
                        onClick = { onItemClick(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        onAddToPlaylist = { onAddToPlaylist(item) },
                        onLockToggle = { onLockToggle(item) },
                        onRename = { onRenameMedia(item) },
                        onDelete = { onDeleteMedia(item) },
                        onShare = { onShareMedia(item) },
                        onRemoveFromPlaylist = onRemoveFromCurrentPlaylist?.let { fn -> { fn(item) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaItemCard(
    item: MediaItem,
    isPrivateView: Boolean = false,
    isFavorite: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onLockToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val thumbKey = item.uri.toString()
    val thumb by produceState<Bitmap?>(initialValue = ThumbnailCache.getCached(thumbKey), key1 = thumbKey) {
        if (value == null) {
            value = ThumbnailCache.loadThumbnail(context, item)
        }
    }

    Surface(
        onClick = onClick,
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .testTag("media_item_card"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Thumbnail / Audio Artwork
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (item.mediaType == MediaType.VIDEO) ObsidianElevated else CyanMuted,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb!!.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            ObsidianVoid.copy(alpha = 0.6f),
                                        ),
                                    ),
                                ),
                        )
                    } else {
                        Icon(
                            imageVector = if (item.mediaType == MediaType.VIDEO) {
                                Icons.Rounded.Movie
                            } else {
                                Icons.Rounded.MusicNote
                            },
                            contentDescription = null,
                            tint = if (item.mediaType == MediaType.VIDEO) MaterialTheme.colorScheme.primary else CyanWave,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    if (item.effectiveDurationMs > 0L) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp),
                        ) {
                            Text(
                                text = formatDuration(item.effectiveDurationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryText,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (item.sizeBytes > 0L) {
                            Text(
                                text = formatFileSize(item.sizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = SteelText,
                            )
                        }
                        if (item.dateModifiedSec > 0L) {
                            Text(
                                text = formatDateSec(item.dateModifiedSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = DimText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (item.pairedSubtitleUri != null) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Subtitles,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SRT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                if (isFavorite) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = stringResource(R.string.remove_from_favorites),
                            tint = CoralFlame,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                MediaOverflowMenu(
                    isPrivateView = isPrivateView,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist,
                    onLockToggle = onLockToggle,
                    onRename = onRename,
                    onDelete = onDelete,
                    onShare = onShare,
                    onRemoveFromPlaylist = onRemoveFromPlaylist,
                )
            }

            if (item.progressFraction > 0.01f) {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = ObsidianOutline.copy(alpha = 0.4f),
                )
            }
        }
    }
}

@Composable
internal fun MediaOverflowMenu(
    isPrivateView: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onLockToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuExpanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = SteelText,
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = ObsidianElevated,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites,
                        ),
                        color = IvoryText,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = CoralFlame,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onToggleFavorite()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.add_to_playlist), color = IvoryText) },
                leadingIcon = {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = {
                    menuExpanded = false
                    onAddToPlaylist()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (isPrivateView) R.string.unlock_from_private else R.string.lock_in_private,
                        ),
                        color = IvoryText,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isPrivateView) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = CyanWave,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onLockToggle()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_file), color = IvoryText) },
                leadingIcon = {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = {
                    menuExpanded = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.rename_file), color = IvoryText) },
                leadingIcon = {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = IvoryText)
                },
                onClick = {
                    menuExpanded = false
                    onRename()
                },
            )
            if (onRemoveFromPlaylist != null) {
                DropdownMenuItem(
                    text = { Text("প্লেলিস্ট থেকে সরান", color = CoralFlame) },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralFlame)
                    },
                    onClick = {
                        menuExpanded = false
                        onRemoveFromPlaylist()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_file), color = ErrorCrimson) },
                leadingIcon = {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorCrimson)
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyStateView(
    isSearching: Boolean,
    onAddSafFolder: () -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ObsidianCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(
                if (isSearching) R.string.empty_search_title else R.string.empty_library_title,
            ),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (isSearching) R.string.empty_search_desc else R.string.empty_library_desc,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = SteelText,
        )
        if (!isSearching) {
            Spacer(modifier = Modifier.height(18.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAddSafFolder,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = ObsidianVoid,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_folder),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.retry),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun SortBottomSheetContent(
    currentOption: SortOption,
    currentDirection: SortDirection,
    onSelect: (SortOption, SortDirection) -> Unit,
) {
    var option by remember(currentOption) { mutableStateOf(currentOption) }
    var direction by remember(currentDirection) { mutableStateOf(currentDirection) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.sort_label),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )

        val options = listOf(
            SortOption.NAME to stringResource(R.string.sort_name),
            SortOption.DATE to stringResource(R.string.sort_date),
            SortOption.SIZE to stringResource(R.string.sort_size),
        )
        options.forEach { (opt, label) ->
            val selected = option == opt
            Surface(
                onClick = {
                    option = opt
                    onSelect(option, direction)
                },
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                        shape = RoundedCornerShape(14.dp),
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.primary else IvoryText,
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val ascSelected = direction == SortDirection.ASCENDING
            Surface(
                onClick = {
                    direction = SortDirection.ASCENDING
                    onSelect(option, direction)
                },
                color = if (ascSelected) MaterialTheme.colorScheme.primary else ObsidianCard,
                contentColor = if (ascSelected) ObsidianVoid else IvoryText,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.sort_asc), style = MaterialTheme.typography.labelLarge)
                }
            }

            val descSelected = direction == SortDirection.DESCENDING
            Surface(
                onClick = {
                    direction = SortDirection.DESCENDING
                    onSelect(option, direction)
                },
                color = if (descSelected) MaterialTheme.colorScheme.primary else ObsidianCard,
                contentColor = if (descSelected) ObsidianVoid else IvoryText,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.sort_desc), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    playerState: PlayerUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
) {
    Surface(
        onClick = onOpenPlayer,
        color = ObsidianElevated,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            )
            .testTag("mini_player_bar"),
    ) {
        Column {
            val total = playerState.durationMs.coerceAtLeast(1L)
            val progress = (playerState.positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = ObsidianOutline,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val miniContext = LocalContext.current
                val miniKey = playerState.currentItem.uri.toString()
                val miniThumb by produceState<Bitmap?>(
                    initialValue = ThumbnailCache.getCached(miniKey),
                    key1 = miniKey,
                ) {
                    if (value == null) {
                        value = ThumbnailCache.loadThumbnail(miniContext, playerState.currentItem)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (miniThumb != null) {
                        Image(
                            bitmap = miniThumb!!.asImageBitmap(),
                            contentDescription = playerState.currentItem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.currentItem.mediaType == MediaType.AUDIO) {
                                Icons.Rounded.MusicNote
                            } else {
                                Icons.Rounded.Movie
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerState.currentItem.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.now_playing),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.play_pause),
                        tint = IvoryText,
                    )
                }
                if (playerState.hasNext) {
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.next_media),
                            tint = IvoryText,
                        )
                    }
                }
                IconButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.stop_playback),
                        tint = SteelText,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesEmptyState(
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ObsidianCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CoralFlame,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_favorites_title),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_favorites_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = SteelText,
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRefresh,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.retry), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun StorageAnalyzerCollection(
    isScanning: Boolean,
    duplicateGroups: List<DuplicateGroup>,
    largeFiles: List<MediaItem>,
    thresholdMb: Int,
    onThresholdChange: (Int) -> Unit,
    onPlayItem: (MediaItem) -> Unit,
    onRequestDelete: (MediaItem) -> Unit,
) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Duplicates, 1 = Large files
    val thresholds = listOf(50, 100, 500, 1024)

    Column(modifier = Modifier.fillMaxSize()) {
        // Safe deletion notice banner
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.analyzer_safe_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                )
            }
        }

        // Sub-tabs: Duplicates vs Large files
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val dupLabel = "${stringResource(R.string.duplicates_tab)} (${duplicateGroups.size.toBengali()})"
            val largeLabel = "${stringResource(R.string.large_files_tab)} (${largeFiles.size.toBengali()})"
            listOf(0 to dupLabel, 1 to largeLabel).forEach { (idx, label) ->
                val selected = selectedSubTab == idx
                Surface(
                    onClick = { selectedSubTab = idx },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .testTag("analyzer_tab_$idx"),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else IvoryText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (selectedSubTab == 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(thresholds) { mb ->
                    val selected = thresholdMb == mb
                    val chipText = if (mb >= 1024) "১ GB+" else "${mb.toBengali()} MB+"
                    Surface(
                        onClick = { onThresholdChange(mb) },
                        color = if (selected) MaterialTheme.colorScheme.primary else ObsidianCard,
                        contentColor = if (selected) ObsidianVoid else IvoryText,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                            shape = RoundedCornerShape(10.dp),
                        ),
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        if (isScanning) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.analyzer_scanning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelText,
                    )
                }
            }
        } else if (selectedSubTab == 0) {
            if (duplicateGroups.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = CyanWave,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.no_duplicates_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.no_duplicates_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelText,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(duplicateGroups, key = { it.signature }) { group ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.duplicate_group_count, group.items.size.toBengali()),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = stringResource(R.string.reclaimable_size, formatFileSize(group.reclaimableBytes)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoralFlame,
                                    )
                                }
                                group.items.forEach { item ->
                                    AnalyzerFileRow(
                                        item = item,
                                        onPlay = { onPlayItem(item) },
                                        onDeleteClick = { onRequestDelete(item) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (largeFiles.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.no_large_files_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.no_large_files_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelText,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(largeFiles, key = { it.uri.toString() }) { item ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                AnalyzerFileRow(
                                    item = item,
                                    onPlay = { onPlayItem(item) },
                                    onDeleteClick = { onRequestDelete(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyzerFileRow(
    item: MediaItem,
    onPlay: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (item.mediaType == MediaType.AUDIO) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
                contentDescription = null,
                tint = if (item.mediaType == MediaType.AUDIO) CyanWave else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.folderName} • ${formatFileSize(item.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = SteelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.testTag("analyzer_delete_${item.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.delete_file),
                tint = CoralFlame,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistsCollection(
    playlists: List<MediaPlaylist>,
    favoriteCount: Int,
    onOpenFavorites: () -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (MediaPlaylist) -> Unit,
    onPlayAllClick: (MediaPlaylist) -> Unit,
    onDeletePlaylist: (MediaPlaylist) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenFavorites,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_favorites_button"),
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralFlame, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("${stringResource(R.string.favorites_title)} (${favoriteCount.toBengali()})", color = IvoryText)
            }
            Button(
                onClick = onCreatePlaylistClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("create_playlist_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.create_playlist), style = MaterialTheme.typography.labelLarge)
            }
        }

        if (playlists.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.empty_playlist_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_playlist_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelText,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(playlists, key = { it.id }) { pl ->
                    Surface(
                        onClick = { onPlaylistClick(pl) },
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${pl.items.size.toBengali()}টি ফাইল",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SteelText,
                                )
                            }
                            if (pl.items.isNotEmpty()) {
                                IconButton(onClick = { onPlayAllClick(pl) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.play_pause),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeletePlaylist(pl) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete_playlist),
                                    tint = SteelText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(stringResource(R.string.create_playlist), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.playlist_name_hint), color = DimText) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = ObsidianOutline,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianVoid),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun AddToPlaylistDialog(
    itemTitle: String,
    playlists: List<MediaPlaylist>,
    onSelectPlaylist: (Long) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(stringResource(R.string.add_to_playlist), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = itemTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_playlist_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelText,
                    )
                } else {
                    playlists.forEach { pl ->
                        Surface(
                            onClick = { onSelectPlaylist(pl.id) },
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text(
                                    text = "${pl.items.size.toBengali()}টি",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianVoid),
            ) {
                Text(stringResource(R.string.create_playlist))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun PrivatePinDialog(
    mode: PinDialogMode,
    onVerifyPin: (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isSetOrChange = mode == PinDialogMode.SET_PIN || mode == PinDialogMode.CHANGE_PIN
    val titleRes = when (mode) {
        PinDialogMode.SET_PIN -> R.string.set_pin_title
        PinDialogMode.CHANGE_PIN -> R.string.change_pin
        PinDialogMode.ENTER_PIN,
        PinDialogMode.NONE -> R.string.enter_pin_title
    }
    val mismatchText = stringResource(R.string.pin_mismatch)
    val wrongText = stringResource(R.string.pin_wrong)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        pin = digits
                        errorMsg = null
                    },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.pin_hint), color = DimText) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ObsidianOutline,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isSetOrChange) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { raw ->
                            confirmPin = raw.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        singleLine = true,
                        placeholder = { Text("PIN আবার লিখুন", color = DimText) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ObsidianOutline,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = ErrorCrimson,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSetOrChange) {
                        if (pin.length < 4 || pin != confirmPin) {
                            errorMsg = mismatchText
                        } else {
                            onSaveNewPin(pin)
                        }
                    } else {
                        if (!onVerifyPin(pin)) {
                            errorMsg = wrongText
                        }
                    }
                },
                enabled = pin.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianVoid),
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun RenameFileDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initialBase = remember(currentTitle) {
        currentTitle.substringBeforeLast('.', currentTitle)
    }
    var newName by remember(currentTitle) { mutableStateOf(initialBase) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(stringResource(R.string.rename_file), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = ObsidianOutline,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newName) },
                enabled = newName.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianVoid),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun DeleteFileConfirmDialog(
    itemTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = SteelText,
        title = {
            Text(stringResource(R.string.confirm_delete_title), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(itemTitle, style = MaterialTheme.typography.titleMedium, color = IvoryText, maxLines = 2)
                Text(stringResource(R.string.confirm_delete_desc), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson, contentColor = IvoryText),
            ) {
                Text(stringResource(R.string.delete_file))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun ConfirmSimpleDeleteDialog(
    title: String,
    itemName: String,
    desc: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = SteelText,
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(itemName, style = MaterialTheme.typography.titleMedium, color = IvoryText, maxLines = 2)
                Text(desc, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson, contentColor = IvoryText),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.delete_file))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDialog(
    currentThemeColor: AppThemeColor,
    currentLanguage: AppLanguage,
    recommendationsEnabled: Boolean,
    onSelectThemeColor: (AppThemeColor) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleRecommendations: (Boolean) -> Unit,
    onRequestClearHistory: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorOptions = listOf(
        AppThemeColor.AMBER to R.string.theme_amber,
        AppThemeColor.CYAN to R.string.theme_cyan,
        AppThemeColor.EMERALD to R.string.theme_emerald,
        AppThemeColor.CRIMSON to R.string.theme_crimson,
        AppThemeColor.VIOLET to R.string.theme_violet,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.choose_theme_color),
                        style = MaterialTheme.typography.titleSmall,
                        color = SteelText,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        colorOptions.forEach { (themeColor, labelRes) ->
                            val selected = themeColor == currentThemeColor
                            Surface(
                                onClick = { onSelectThemeColor(themeColor) },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 60.dp)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) themeColor.primary else ObsidianOutline,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .testTag("theme_color_${themeColor.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(themeColor.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ObsidianVoid,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) IvoryText else SteelText,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.choose_language),
                        style = MaterialTheme.typography.titleSmall,
                        color = SteelText,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val languages = listOf(
                            AppLanguage.BENGALI to R.string.lang_bengali,
                            AppLanguage.ENGLISH to R.string.lang_english,
                        )
                        languages.forEach { (lang, labelRes) ->
                            val selected = lang == currentLanguage
                            Surface(
                                onClick = { onSelectLanguage(lang) },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .testTag("language_${lang.tag}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.primary else IvoryText,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.for_you_toggle),
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Switch(
                        checked = recommendationsEnabled,
                        onCheckedChange = onToggleRecommendations,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                OutlinedButton(
                    onClick = onRequestClearHistory,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_clear_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = CoralFlame,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.for_you_clear_history),
                        color = IvoryText,
                    )
                }

                OutlinedButton(
                    onClick = onSendFeedback,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("send_feedback_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.send_feedback),
                        color = IvoryText,
                    )
                }

                OutlinedButton(
                    onClick = onOpenPrivacyPolicy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("privacy_policy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Policy,
                        contentDescription = null,
                        tint = CyanWave,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.privacy_policy),
                        color = IvoryText,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.about_close))
            }
        },
    )
}

@Composable
private fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Policy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(stringResource(R.string.privacy_policy), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.privacy_policy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelText,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.about_close))
            }
        },
    )
}

@Composable
fun OnboardingPermissionDialog(
    onAllowAndStart: () -> Unit,
    onPickSafInstead: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText,
                )
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_perm_why_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_perm_why_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelText,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAllowAndStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_allow_button"),
            ) {
                Text(stringResource(R.string.onboarding_allow_start))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onPickSafInstead,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_saf_button"),
            ) {
                Text(stringResource(R.string.onboarding_skip_saf), color = SteelText)
            }
        },
    )
}





