package com.example.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.example.data.downloader.DownloadEnqueueResult
import com.example.data.downloader.LinkAnalysisResult
import com.example.data.downloader.LinkLiftEngine
import com.example.data.downloader.LinkPlatform
import com.example.data.downloader.LinkPreview
import com.example.data.downloader.LinkQualityVariant
import com.example.data.downloader.MediaDownloader
import com.example.data.downloader.NativeMediaMuxer
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadEntryEntity
import com.example.data.local.FavoriteMediaEntity
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.local.PrivateMediaEntity
import com.example.data.local.SafFolderEntity
import com.example.data.repository.DuplicateGroup
import com.example.data.repository.LiveTvCategory
import com.example.data.repository.LiveTvChannel
import com.example.data.repository.LiveTvRepository
import com.example.data.repository.MediaCleanupAnalyzer
import com.example.data.repository.MediaRepository
import com.example.data.repository.RecommendationEngine
import com.example.model.DownloadStatus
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
import com.example.util.PermissionHelper
import com.example.widget.WidgetStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class LibraryUiState(
    val isLoading: Boolean = true,
    val hasMediaPermission: Boolean = false,
    val searchQuery: String = "",
    val activeTab: LibraryTab = LibraryTab.FOLDERS,
    val mediaFilter: MediaFilter = MediaFilter.ALL,
    val sortOption: SortOption = SortOption.DATE,
    val sortDirection: SortDirection = SortDirection.DESCENDING,
    val selectedFolderId: String? = null,
    val folders: List<MediaFolder> = emptyList(),
    val allItems: List<MediaItem> = emptyList(),
    val selectedFolderItems: List<MediaItem> = emptyList(),
    val selectedFolderName: String = "",
    val playlists: List<MediaPlaylist> = emptyList(),
    val selectedPlaylistId: Long? = null,
    val selectedPlaylistItems: List<MediaItem> = emptyList(),
    val selectedPlaylistName: String = "",
    val hasPrivatePin: Boolean = false,
    val isPrivateUnlocked: Boolean = false,
    val inPrivateFolder: Boolean = false,
    val privateItems: List<MediaItem> = emptyList(),
    val privateCount: Int = 0,
    // Music section
    val musicSubTab: MusicSubTab = MusicSubTab.SONGS,
    val musicSongs: List<MediaItem> = emptyList(),
    val musicAlbums: List<MusicAlbum> = emptyList(),
    val musicArtists: List<MusicArtist> = emptyList(),
    val selectedMusicAlbumId: String? = null,
    val selectedMusicArtistId: String? = null,
    val selectedMusicCollectionTitle: String = "",
    val selectedMusicCollectionSongs: List<MediaItem> = emptyList(),
    // Downloader section
    val downloads: List<DownloadTaskItem> = emptyList(),
    val downloadUrlInput: String = "",
    val downloadStatusMessage: String? = null,
    val isAnalyzingLink: Boolean = false,
    val analyzedLinkPreview: LinkPreview? = null,
    val selectedDownloadVariant: LinkQualityVariant? = null,
    val extractingAudioId: Long? = null,
    // Favorites
    val favoriteItems: List<MediaItem> = emptyList(),
    val favoriteUriSet: Set<String> = emptySet(),
    val inFavoritesView: Boolean = false,
    // Last played or latest video for quick-resume round button
    val lastPlayedVideo: MediaItem? = null,
    val continueWatchingItems: List<MediaItem> = emptyList(),
    // Duplicate & Large Files analyzer
    val inStorageAnalyzerView: Boolean = false,
    val isAnalyzingStorage: Boolean = false,
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val largeFiles: List<MediaItem> = emptyList(),
    val largeFileThresholdMb: Int = 50,
    // Live TV (assets/channels.json)
    val inLiveTvView: Boolean = false,
    val liveTvCategory: LiveTvCategory = LiveTvCategory.ALL,
    val liveTvChannels: List<LiveTvChannel> = emptyList(),
    val favoriteChannelIds: Set<String> = emptySet(),
    // For You (on-device suggestions)
    val recommendationsEnabled: Boolean = true,
    val inForYouView: Boolean = false,
    val forYouItems: List<MediaItem> = emptyList(),
)

private data class LibraryControls(
    val searchQuery: String = "",
    val activeTab: LibraryTab = LibraryTab.FOLDERS,
    val mediaFilter: MediaFilter = MediaFilter.ALL,
    val sortOption: SortOption = SortOption.DATE,
    val sortDirection: SortDirection = SortDirection.DESCENDING,
    val selectedFolderId: String? = null,
    val selectedPlaylistId: Long? = null,
    val hasMediaPermission: Boolean = false,
    val isLoading: Boolean = true,
    val hasPrivatePin: Boolean = false,
    val isPrivateUnlocked: Boolean = false,
    val inPrivateFolder: Boolean = false,
    val musicSubTab: MusicSubTab = MusicSubTab.SONGS,
    val selectedMusicAlbumId: String? = null,
    val selectedMusicArtistId: String? = null,
    val downloadUrlInput: String = "",
    val downloadStatusMessage: String? = null,
    val isAnalyzingLink: Boolean = false,
    val analyzedLinkPreview: LinkPreview? = null,
    val selectedDownloadVariant: LinkQualityVariant? = null,
    val extractingAudioId: Long? = null,
    val inFavoritesView: Boolean = false,
    val inStorageAnalyzerView: Boolean = false,
    val isAnalyzingStorage: Boolean = false,
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val largeFiles: List<MediaItem> = emptyList(),
    val largeFileThresholdMb: Int = 50,
    val inLiveTvView: Boolean = false,
    val liveTvCategory: LiveTvCategory = LiveTvCategory.ALL,
    val allLiveTvChannels: List<LiveTvChannel> = emptyList(),
    val favoriteChannelIds: Set<String> = emptySet(),
    val recommendationsEnabled: Boolean = true,
    val inForYouView: Boolean = false,
)

private data class DbBundle(
    val playlists: List<PlaylistEntity>,
    val playlistItems: List<PlaylistItemEntity>,
    val privateMedia: List<PrivateMediaEntity>,
    val downloads: List<DownloadTaskItem>,
    val favorites: List<FavoriteMediaEntity>,
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val playerPrefs = PlayerPreferences(application)
    val repository = MediaRepository(application, database.mediaDao())
    val downloader = MediaDownloader(application, database.mediaDao())

    private var downloadPollJob: Job? = null
    private var storageAnalysisJob: Job? = null

    private val rawItemsFlow = MutableStateFlow<List<MediaItem>>(emptyList())
    private val controlsFlow = MutableStateFlow(
        LibraryControls(
            sortOption = repository.loadSortOption(),
            sortDirection = repository.loadSortDirection(),
            hasMediaPermission = PermissionHelper.hasAnyMediaPermission(application),
            hasPrivatePin = playerPrefs.hasPrivatePin(),
            favoriteChannelIds = playerPrefs.getFavoriteChannelIds(),
            recommendationsEnabled = playerPrefs.isRecommendationsEnabled(),
        ),
    )

    private val dbCollectionsFlow = combine(
        repository.playlistsFlow,
        repository.playlistItemsFlow,
        repository.privateMediaFlow,
        downloader.downloadsFlow,
        repository.favoritesFlow,
    ) { playlists, items, privateMedia, downloads, favorites ->
        DbBundle(playlists, items, privateMedia, downloads, favorites)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        rawItemsFlow,
        repository.safFoldersFlow,
        repository.playbackHistoryFlow,
        dbCollectionsFlow,
        controlsFlow,
    ) { rawItems, safFolders, historyList, dbBundle, controls ->
        val historyMap = historyList.associateBy { it.mediaUri }
        val privateEntities = dbBundle.privateMedia
        val privateUriSet = privateEntities.mapTo(HashSet()) { it.mediaUri }

        val publicEnrichedItems = rawItems
            .filter { it.uri.toString() !in privateUriSet }
            .map { item ->
                val history = historyMap[item.uri.toString()]
                if (history != null) {
                    item.copy(
                        resumePositionMs = history.positionMs,
                        lastKnownDurationMs = history.durationMs,
                    )
                } else {
                    item
                }
            }

        val typeFiltered = when (controls.mediaFilter) {
            MediaFilter.ALL -> publicEnrichedItems
            MediaFilter.VIDEO -> publicEnrichedItems.filter { it.mediaType == MediaType.VIDEO }
            MediaFilter.AUDIO -> publicEnrichedItems.filter { it.mediaType == MediaType.AUDIO }
        }

        val query = controls.searchQuery.trim()
        val searchedItems = if (query.isEmpty()) {
            typeFiltered
        } else {
            typeFiltered.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.folderName.contains(query, ignoreCase = true)
            }
        }

        val sortedItems = sortMediaItems(searchedItems, controls.sortOption, controls.sortDirection)

        val allFolders = repository.buildFolders(
            items = typeFiltered,
            safFolders = if (controls.mediaFilter == MediaFilter.ALL) safFolders else emptyList(),
        ).let { folders ->
            if (query.isEmpty()) {
                folders
            } else {
                folders.filter { folder ->
                    folder.name.contains(query, ignoreCase = true) ||
                        folder.items.any { it.title.contains(query, ignoreCase = true) }
                }
            }
        }
        val sortedFolders = sortFolders(allFolders, controls.sortOption, controls.sortDirection)

        val currentFolder = controls.selectedFolderId?.let { id ->
            sortedFolders.firstOrNull { it.id == id }
        }
        val folderItems = currentFolder?.items?.let { items ->
            val qItems = if (query.isEmpty()) items else items.filter { it.title.contains(query, ignoreCase = true) }
            sortMediaItems(qItems, controls.sortOption, controls.sortDirection)
        } ?: emptyList()

        val allPlaylists = repository.buildPlaylists(
            entities = dbBundle.playlists,
            itemEntities = dbBundle.playlistItems.filter { it.mediaUri !in privateUriSet },
            historyMap = historyMap,
        )
        val filteredPlaylists = if (query.isEmpty()) {
            allPlaylists
        } else {
            allPlaylists.filter { pl ->
                pl.name.contains(query, ignoreCase = true) ||
                    pl.items.any { it.title.contains(query, ignoreCase = true) }
            }
        }
        val currentPlaylist = controls.selectedPlaylistId?.let { id ->
            allPlaylists.firstOrNull { it.id == id }
        }
        val playlistItems = currentPlaylist?.items?.let { items ->
            val typeItems = when (controls.mediaFilter) {
                MediaFilter.ALL -> items
                MediaFilter.VIDEO -> items.filter { it.mediaType == MediaType.VIDEO }
                MediaFilter.AUDIO -> items.filter { it.mediaType == MediaType.AUDIO }
            }
            if (query.isEmpty()) typeItems else typeItems.filter { it.title.contains(query, ignoreCase = true) }
        } ?: emptyList()

        val visiblePrivateItems = if (controls.isPrivateUnlocked && controls.inPrivateFolder) {
            val mapped = repository.mapPrivateItems(privateEntities, historyMap)
            val typed = when (controls.mediaFilter) {
                MediaFilter.ALL -> mapped
                MediaFilter.VIDEO -> mapped.filter { it.mediaType == MediaType.VIDEO }
                MediaFilter.AUDIO -> mapped.filter { it.mediaType == MediaType.AUDIO }
            }
            val queried = if (query.isEmpty()) typed else typed.filter { it.title.contains(query, ignoreCase = true) }
            sortMediaItems(queried, controls.sortOption, controls.sortDirection)
        } else {
            emptyList()
        }

        // Music section data (always AUDIO only)
        val allAudioItems = publicEnrichedItems.filter { it.mediaType == MediaType.AUDIO }
        val queriedAudio = if (query.isEmpty()) {
            allAudioItems
        } else {
            allAudioItems.filter {
                it.title.contains(query, ignoreCase = true) ||
                    (it.artist?.contains(query, ignoreCase = true) == true) ||
                    (it.album?.contains(query, ignoreCase = true) == true)
            }
        }
        val sortedSongs = sortMediaItems(queriedAudio, controls.sortOption, controls.sortDirection)
        val allAlbums = repository.buildMusicAlbums(allAudioItems).let { list ->
            if (query.isEmpty()) list else list.filter {
                it.name.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
            }
        }
        val allArtists = repository.buildMusicArtists(allAudioItems).let { list ->
            if (query.isEmpty()) list else list.filter { it.name.contains(query, ignoreCase = true) }
        }

        val activeAlbum = controls.selectedMusicAlbumId?.let { id -> allAlbums.firstOrNull { it.id == id } }
        val activeArtist = controls.selectedMusicArtistId?.let { id -> allArtists.firstOrNull { it.id == id } }
        val selectedMusicTitle = activeAlbum?.name ?: activeArtist?.name ?: ""
        val selectedMusicSongs = when {
            activeAlbum != null -> sortMediaItems(activeAlbum.songs, controls.sortOption, controls.sortDirection)
            activeArtist != null -> sortMediaItems(activeArtist.songs, controls.sortOption, controls.sortDirection)
            else -> emptyList()
        }

        val publicVideosByUri = publicEnrichedItems
            .asSequence()
            .filter { it.mediaType == MediaType.VIDEO }
            .associateBy { it.uri.toString() }
        val sortedHistory = historyList.sortedByDescending { it.updatedAtMs }
        val continueWatchingItems = sortedHistory
            .asSequence()
            .mapNotNull { hist ->
                val video = publicVideosByUri[hist.mediaUri] ?: return@mapNotNull null
                val dur = if (video.durationMs > 0L) video.durationMs else hist.durationMs
                val isInProgress = hist.positionMs > 5_000L &&
                    (dur <= 0L || hist.positionMs < (dur * 0.97).toLong())
                if (isInProgress) {
                    video.copy(
                        resumePositionMs = hist.positionMs,
                        lastKnownDurationMs = dur,
                    )
                } else {
                    null
                }
            }
            .take(12)
            .toList()

        val lastPlayedVideo = sortedHistory
            .asSequence()
            .mapNotNull { hist -> publicVideosByUri[hist.mediaUri] }
            .firstOrNull()
            ?: publicEnrichedItems.firstOrNull { it.mediaType == MediaType.VIDEO }

        val favoriteUriSet = dbBundle.favorites.mapTo(HashSet()) { it.mediaUri }
        val mappedFavorites = repository.mapFavoriteItems(
            entities = dbBundle.favorites,
            historyMap = historyMap,
            privateUriSet = privateUriSet,
        ).let { list ->
            val typed = when (controls.mediaFilter) {
                MediaFilter.ALL -> list
                MediaFilter.VIDEO -> list.filter { it.mediaType == MediaType.VIDEO }
                MediaFilter.AUDIO -> list.filter { it.mediaType == MediaType.AUDIO }
            }
            val queried = if (query.isEmpty()) typed else typed.filter {
                it.title.contains(query, ignoreCase = true) ||
                    (it.artist?.contains(query, ignoreCase = true) == true)
            }
            sortMediaItems(queried, controls.sortOption, controls.sortDirection)
        }

        val visibleLiveTvChannels = controls.allLiveTvChannels.filter { ch ->
            LiveTvRepository.matchesCategory(ch, controls.liveTvCategory, controls.favoriteChannelIds) &&
                (query.isEmpty() || ch.name.contains(query, ignoreCase = true) || ch.category.contains(query, ignoreCase = true))
        }

        val forYouSuggestions = if (controls.recommendationsEnabled) {
            val baseSuggestions = RecommendationEngine.suggestForYou(
                allItems = publicEnrichedItems,
                history = historyList,
                favoriteUris = favoriteUriSet,
                maxCount = 14,
            )
            if (query.isEmpty()) baseSuggestions else baseSuggestions.filter {
                it.title.contains(query, ignoreCase = true) || it.folderName.contains(query, ignoreCase = true)
            }
        } else {
            emptyList()
        }

        LibraryUiState(
            isLoading = controls.isLoading,
            hasMediaPermission = controls.hasMediaPermission,
            searchQuery = controls.searchQuery,
            activeTab = controls.activeTab,
            mediaFilter = controls.mediaFilter,
            sortOption = controls.sortOption,
            sortDirection = controls.sortDirection,
            selectedFolderId = currentFolder?.id,
            folders = sortedFolders,
            allItems = sortedItems,
            selectedFolderItems = folderItems,
            selectedFolderName = currentFolder?.name ?: "",
            playlists = filteredPlaylists,
            selectedPlaylistId = currentPlaylist?.id,
            selectedPlaylistItems = playlistItems,
            selectedPlaylistName = currentPlaylist?.name ?: "",
            hasPrivatePin = controls.hasPrivatePin,
            isPrivateUnlocked = controls.isPrivateUnlocked,
            inPrivateFolder = controls.inPrivateFolder,
            privateItems = visiblePrivateItems,
            privateCount = privateEntities.size,
            musicSubTab = controls.musicSubTab,
            musicSongs = sortedSongs,
            musicAlbums = allAlbums,
            musicArtists = allArtists,
            selectedMusicAlbumId = activeAlbum?.id,
            selectedMusicArtistId = activeArtist?.id,
            selectedMusicCollectionTitle = selectedMusicTitle,
            selectedMusicCollectionSongs = selectedMusicSongs,
            downloads = dbBundle.downloads,
            downloadUrlInput = controls.downloadUrlInput,
            downloadStatusMessage = controls.downloadStatusMessage,
            isAnalyzingLink = controls.isAnalyzingLink,
            analyzedLinkPreview = controls.analyzedLinkPreview,
            selectedDownloadVariant = controls.selectedDownloadVariant,
            extractingAudioId = controls.extractingAudioId,
            favoriteItems = mappedFavorites,
            favoriteUriSet = favoriteUriSet,
            inFavoritesView = controls.inFavoritesView,
            lastPlayedVideo = lastPlayedVideo,
            continueWatchingItems = continueWatchingItems,
            inStorageAnalyzerView = controls.inStorageAnalyzerView,
            isAnalyzingStorage = controls.isAnalyzingStorage,
            duplicateGroups = controls.duplicateGroups,
            largeFiles = controls.largeFiles,
            largeFileThresholdMb = controls.largeFileThresholdMb,
            inLiveTvView = controls.inLiveTvView,
            liveTvCategory = controls.liveTvCategory,
            liveTvChannels = visibleLiveTvChannels,
            favoriteChannelIds = controls.favoriteChannelIds,
            recommendationsEnabled = controls.recommendationsEnabled,
            inForYouView = controls.inForYouView,
            forYouItems = forYouSuggestions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState(),
    )

    init {
        downloader.onDownloadCompleted = { refreshLibrary() }
        refreshLibrary()
        reloadLiveTvChannels()
        viewModelScope.launch {
            downloader.recoverInterruptedDownloads()
            ensureDownloadPollingIfActive()
        }
    }

    fun onPermissionUpdated() {
        val hasPerm = PermissionHelper.hasAnyMediaPermission(getApplication())
        controlsFlow.update { it.copy(hasMediaPermission = hasPerm) }
        refreshLibrary()
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            val hasPerm = PermissionHelper.hasAnyMediaPermission(getApplication())
            controlsFlow.update { it.copy(isLoading = true, hasMediaPermission = hasPerm) }
            val scanned = repository.scanAllMedia()
            rawItemsFlow.value = scanned
            controlsFlow.update { it.copy(isLoading = false) }
            seedWidgetsFromLibrary(scanned)
            if (controlsFlow.value.inStorageAnalyzerView) {
                runStorageAnalysis()
            }
        }
    }

    fun reloadLiveTvChannels() {
        viewModelScope.launch {
            val channels = LiveTvRepository.loadChannelsFromAssets(getApplication())
            controlsFlow.update { it.copy(allLiveTvChannels = channels) }
        }
    }

    private suspend fun seedWidgetsFromLibrary(items: List<MediaItem>) {
        val app = getApplication<Application>()
        items.firstOrNull { it.mediaType == MediaType.AUDIO }?.let { firstSong ->
            WidgetStateStore.seedFallbackMusicIfEmpty(app, firstSong)
        }
        items.firstOrNull { it.mediaType == MediaType.VIDEO }?.let { firstVideo ->
            WidgetStateStore.seedFallbackVideoIfEmpty(app, firstVideo)
        }
    }

    fun findItemByUriString(uriStr: String): MediaItem? {
        return rawItemsFlow.value.firstOrNull { it.uri.toString() == uriStr }
    }

    fun onSearchQueryChange(query: String) {
        controlsFlow.update { it.copy(searchQuery = query) }
    }

    fun onTabSelected(tab: LibraryTab) {
        controlsFlow.update {
            it.copy(
                activeTab = tab,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
                inFavoritesView = false,
                inStorageAnalyzerView = false,
                inLiveTvView = false,
                inForYouView = false,
            )
        }
        if (tab == LibraryTab.DOWNLOADER) {
            ensureDownloadPollingIfActive()
        }
    }

    fun openForYou() {
        controlsFlow.update {
            it.copy(
                inForYouView = true,
                inLiveTvView = false,
                inFavoritesView = false,
                inStorageAnalyzerView = false,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
    }

    fun closeForYou() {
        controlsFlow.update { it.copy(inForYouView = false) }
    }

    fun setRecommendationsEnabled(enabled: Boolean) {
        playerPrefs.setRecommendationsEnabled(enabled)
        controlsFlow.update { it.copy(recommendationsEnabled = enabled) }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
        }
    }

    fun openLiveTv() {
        controlsFlow.update {
            it.copy(
                inLiveTvView = true,
                inForYouView = false,
                inFavoritesView = false,
                inStorageAnalyzerView = false,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
        reloadLiveTvChannels()
    }

    fun closeLiveTv() {
        controlsFlow.update { it.copy(inLiveTvView = false) }
    }

    fun selectLiveTvCategory(category: LiveTvCategory) {
        controlsFlow.update { it.copy(liveTvCategory = category) }
    }

    fun toggleFavoriteChannel(channelId: String) {
        val updated = playerPrefs.toggleFavoriteChannelId(channelId)
        controlsFlow.update { it.copy(favoriteChannelIds = updated) }
    }

    fun openFavorites() {
        controlsFlow.update {
            it.copy(
                inFavoritesView = true,
                inStorageAnalyzerView = false,
                inLiveTvView = false,
                inForYouView = false,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
    }

    fun closeFavorites() {
        controlsFlow.update { it.copy(inFavoritesView = false) }
    }

    fun openStorageAnalyzer() {
        controlsFlow.update {
            it.copy(
                inStorageAnalyzerView = true,
                inFavoritesView = false,
                inLiveTvView = false,
                inForYouView = false,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
        runStorageAnalysis()
    }

    fun closeStorageAnalyzer() {
        storageAnalysisJob?.cancel()
        controlsFlow.update { it.copy(inStorageAnalyzerView = false) }
    }

    fun setLargeFileThresholdMb(thresholdMb: Int) {
        controlsFlow.update { it.copy(largeFileThresholdMb = thresholdMb) }
        runStorageAnalysis()
    }

    private fun runStorageAnalysis() {
        storageAnalysisJob?.cancel()
        val thresholdMb = controlsFlow.value.largeFileThresholdMb
        val items = rawItemsFlow.value
        storageAnalysisJob = viewModelScope.launch {
            controlsFlow.update { it.copy(isAnalyzingStorage = true) }
            val result = MediaCleanupAnalyzer.analyze(
                context = getApplication(),
                items = items,
                largeThresholdMb = thresholdMb,
            )
            controlsFlow.update {
                it.copy(
                    isAnalyzingStorage = false,
                    duplicateGroups = result.duplicateGroups,
                    largeFiles = result.largeFiles,
                )
            }
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun onMusicSubTabSelected(subTab: MusicSubTab) {
        controlsFlow.update {
            it.copy(
                musicSubTab = subTab,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
            )
        }
    }

    fun openMusicAlbum(albumId: String) {
        controlsFlow.update {
            it.copy(
                selectedMusicAlbumId = albumId,
                selectedMusicArtistId = null,
            )
        }
    }

    fun openMusicArtist(artistId: String) {
        controlsFlow.update {
            it.copy(
                selectedMusicArtistId = artistId,
                selectedMusicAlbumId = null,
            )
        }
    }

    fun closeMusicCollection() {
        controlsFlow.update {
            it.copy(
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
            )
        }
    }

    fun onMediaFilterSelected(filter: MediaFilter) {
        controlsFlow.update { it.copy(mediaFilter = filter) }
    }

    fun onSortSelected(option: SortOption, direction: SortDirection) {
        repository.saveSortPreference(option, direction)
        controlsFlow.update { it.copy(sortOption = option, sortDirection = direction) }
    }

    fun openFolder(folderId: String) {
        controlsFlow.update {
            it.copy(
                selectedFolderId = folderId,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
    }

    fun closeFolder() {
        controlsFlow.update { it.copy(selectedFolderId = null) }
    }

    fun openPlaylist(playlistId: Long) {
        controlsFlow.update {
            it.copy(
                selectedPlaylistId = playlistId,
                selectedFolderId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
    }

    fun closePlaylist() {
        controlsFlow.update { it.copy(selectedPlaylistId = null) }
    }

    // Downloader actions (LinkLift Engine + DownloadManager + NativeMediaMuxer)
    fun onDownloadUrlChange(url: String) {
        controlsFlow.update {
            it.copy(
                downloadUrlInput = url,
                downloadStatusMessage = null,
                analyzedLinkPreview = null,
                selectedDownloadVariant = null,
            )
        }
    }

    fun selectDownloadVariant(variant: LinkQualityVariant) {
        controlsFlow.update { it.copy(selectedDownloadVariant = variant) }
    }

    fun openDownloaderWithSharedText(rawText: String) {
        val extracted = MediaDownloader.extractHttpUrl(rawText) ?: rawText.trim()
        controlsFlow.update {
            it.copy(
                activeTab = LibraryTab.DOWNLOADER,
                selectedFolderId = null,
                selectedPlaylistId = null,
                selectedMusicAlbumId = null,
                selectedMusicArtistId = null,
                inPrivateFolder = false,
                isPrivateUnlocked = false,
                downloadUrlInput = extracted,
                downloadStatusMessage = null,
                analyzedLinkPreview = null,
                selectedDownloadVariant = null,
            )
        }
        analyzeDownloadInput()
    }

    fun analyzeDownloadInput() {
        val input = controlsFlow.value.downloadUrlInput
        if (input.isBlank()) return
        viewModelScope.launch {
            controlsFlow.update {
                it.copy(
                    isAnalyzingLink = true,
                    downloadStatusMessage = null,
                    analyzedLinkPreview = null,
                    selectedDownloadVariant = null,
                )
            }
            when (val res = analyzeLinkWithChaquopy(input)) {
                is LinkAnalysisResult.Ready -> {
                    controlsFlow.update {
                        it.copy(
                            isAnalyzingLink = false,
                            analyzedLinkPreview = res.preview,
                            selectedDownloadVariant = res.preview.variants.firstOrNull(),
                            downloadStatusMessage = null,
                        )
                    }
                }
                is LinkAnalysisResult.RequiresExternalEngine -> {
                    controlsFlow.update {
                        it.copy(
                            isAnalyzingLink = false,
                            analyzedLinkPreview = null,
                            selectedDownloadVariant = null,
                            downloadStatusMessage = res.message,
                        )
                    }
                }
                is LinkAnalysisResult.Error -> {
                    controlsFlow.update {
                        it.copy(
                            isAnalyzingLink = false,
                            analyzedLinkPreview = null,
                            selectedDownloadVariant = null,
                            downloadStatusMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun startDownloadFromInput() {
        val current = controlsFlow.value
        val preview = current.analyzedLinkPreview
        val chosenVariant = current.selectedDownloadVariant
        val input = current.downloadUrlInput

        viewModelScope.launch {
            if (preview != null) {
                enqueuePreviewAndReset(preview, chosenVariant)
                return@launch
            }

            val clean = LinkLiftEngine.sanitizeSharedUrl(input)
            if (clean != null && LinkLiftEngine.hasDirectMediaExtension(clean)) {
                when (val res = downloader.enqueueDownload(clean)) {
                    is DownloadEnqueueResult.Enqueued -> {
                        controlsFlow.update {
                            it.copy(
                                downloadUrlInput = "",
                                analyzedLinkPreview = null,
                                selectedDownloadVariant = null,
                                downloadStatusMessage = "ডাউনলোড শুরু হয়েছে",
                            )
                        }
                        ensureDownloadPollingIfActive()
                    }
                    is DownloadEnqueueResult.Invalid -> {
                        controlsFlow.update { it.copy(downloadStatusMessage = res.message) }
                    }
                }
                return@launch
            }

            controlsFlow.update { it.copy(isAnalyzingLink = true, downloadStatusMessage = null) }
            when (val analysis = analyzeLinkWithChaquopy(input)) {
                is LinkAnalysisResult.Ready -> {
                    controlsFlow.update { it.copy(isAnalyzingLink = false) }
                    enqueuePreviewAndReset(analysis.preview, analysis.preview.variants.firstOrNull())
                }
                is LinkAnalysisResult.RequiresExternalEngine -> {
                    controlsFlow.update {
                        it.copy(
                            isAnalyzingLink = false,
                            downloadStatusMessage = analysis.message,
                        )
                    }
                }
                is LinkAnalysisResult.Error -> {
                    controlsFlow.update {
                        it.copy(
                            isAnalyzingLink = false,
                            downloadStatusMessage = analysis.message,
                        )
                    }
                }
            }
        }
    }

    private suspend fun analyzeLinkWithChaquopy(input: String): LinkAnalysisResult {
        return when (val base = LinkLiftEngine.analyzeLink(input)) {
            is LinkAnalysisResult.Ready,
            is LinkAnalysisResult.Error -> base
            is LinkAnalysisResult.RequiresExternalEngine -> {
                extractViaChaquopyYtdlp(
                    cleanedUrl = base.cleanedUrl,
                    platform = base.platform,
                    fallbackMessage = base.message,
                )
            }
        }
    }

    private suspend fun extractViaChaquopyYtdlp(
        cleanedUrl: String,
        platform: LinkPlatform,
        fallbackMessage: String,
    ): LinkAnalysisResult = withContext(Dispatchers.IO) {
        runCatching {
            val app = getApplication<Application>()
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(app))
            }
            val jsRuntimePath = listOf(
                File(app.filesDir, "qjs"),
                File(app.applicationInfo.nativeLibraryDir, "libqjs.so"),
            ).firstOrNull { it.exists() && it.canExecute() }?.absolutePath.orEmpty()

            val pyModule = Python.getInstance().getModule("ytdlp_bridge")
            val rawJson = pyModule.callAttr("extract_media", cleanedUrl, jsRuntimePath).toString()
            val json = JSONObject(rawJson)
            if (!json.optBoolean("ok", false)) {
                val err = json.optString("error").ifBlank { fallbackMessage }
                return@withContext LinkAnalysisResult.Error(err)
            }

            val arr = json.optJSONArray("variants")
                ?: return@withContext LinkAnalysisResult.Error(fallbackMessage)
            val variants = ArrayList<LinkQualityVariant>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").trim()
                if (url.isBlank()) continue
                val isAudio = obj.optBoolean("isAudio", false)
                val mime = obj.optString("mimeType").ifBlank {
                    if (isAudio) "audio/mp4" else "video/mp4"
                }
                variants += LinkQualityVariant(
                    id = obj.optString("id").ifBlank { "yt_$i" },
                    label = obj.optString("label").ifBlank { if (isAudio) "অডিও" else "ভিডিও" },
                    url = url,
                    mimeType = mime,
                    mediaType = if (isAudio) MediaType.AUDIO else MediaType.VIDEO,
                    contentLengthBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                )
            }

            val primary = variants.firstOrNull()
                ?: return@withContext LinkAnalysisResult.Error(fallbackMessage)
            val title = json.optString("title").ifBlank { "nx_video.mp4" }
            LinkAnalysisResult.Ready(
                LinkPreview(
                    originalUrl = cleanedUrl,
                    resolvedUrl = primary.url,
                    title = title,
                    mimeType = primary.mimeType,
                    mediaType = primary.mediaType,
                    contentLengthBytes = primary.contentLengthBytes,
                    platform = platform,
                    variants = variants,
                ),
            )
        }.getOrElse { err ->
            LinkAnalysisResult.Error(err.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackMessage)
        }
    }

    private suspend fun enqueuePreviewAndReset(
        preview: LinkPreview,
        selectedVariant: LinkQualityVariant? = null,
    ) {
        when (val res = downloader.enqueuePreviewDownload(preview, selectedVariant)) {
            is DownloadEnqueueResult.Enqueued -> {
                controlsFlow.update {
                    it.copy(
                        downloadUrlInput = "",
                        analyzedLinkPreview = null,
                        selectedDownloadVariant = null,
                        downloadStatusMessage = "ডাউনলোড শুরু হয়েছে",
                    )
                }
                ensureDownloadPollingIfActive()
            }
            is DownloadEnqueueResult.Invalid -> {
                controlsFlow.update { it.copy(downloadStatusMessage = res.message) }
            }
        }
    }

    fun extractAudioFromDownload(item: DownloadTaskItem) {
        val localUriStr = item.localUri ?: return
        val sourceUri = runCatching { Uri.parse(localUriStr) }.getOrNull() ?: return
        if (controlsFlow.value.extractingAudioId != null) return

        viewModelScope.launch {
            controlsFlow.update {
                it.copy(
                    extractingAudioId = item.id,
                    downloadStatusMessage = null,
                )
            }
            val extracted = NativeMediaMuxer.extractAudioToM4a(
                context = getApplication(),
                sourceUri = sourceUri,
                sourceFileName = item.fileName,
            )
            if (extracted != null) {
                downloader.recordExtractedAudio(item.url, extracted)
                refreshLibrary()
                controlsFlow.update {
                    it.copy(
                        extractingAudioId = null,
                        downloadStatusMessage = "M4A অডিও তৈরি হয়েছে: ${extracted.fileName}",
                    )
                }
            } else {
                controlsFlow.update {
                    it.copy(
                        extractingAudioId = null,
                        downloadStatusMessage = "ভিডিওটিতে আলাদা করার মতো অডিও ট্র্যাক পাওয়া যায়নি",
                    )
                }
            }
        }
    }

    fun pauseDownload(item: DownloadTaskItem) {
        viewModelScope.launch {
            downloader.pauseDownload(item)
        }
    }

    fun resumeDownload(item: DownloadTaskItem) {
        viewModelScope.launch {
            downloader.resumeDownload(item)
            controlsFlow.update { it.copy(downloadStatusMessage = null) }
            ensureDownloadPollingIfActive()
        }
    }

    fun cancelDownload(item: DownloadTaskItem) {
        viewModelScope.launch {
            downloader.cancelDownload(item)
        }
    }

    fun retryDownload(item: DownloadTaskItem) {
        viewModelScope.launch {
            when (val res = downloader.retryDownload(item)) {
                is DownloadEnqueueResult.Enqueued -> {
                    controlsFlow.update { it.copy(downloadStatusMessage = "আবার ডাউনলোড শুরু হয়েছে") }
                    ensureDownloadPollingIfActive()
                }
                is DownloadEnqueueResult.Invalid -> {
                    controlsFlow.update { it.copy(downloadStatusMessage = res.message) }
                }
            }
        }
    }

    fun deleteDownloadEntry(item: DownloadTaskItem) {
        viewModelScope.launch {
            downloader.deleteDownloadEntry(item)
        }
    }

    fun dismissDownloadMessage() {
        controlsFlow.update { it.copy(downloadStatusMessage = null) }
    }

    private fun ensureDownloadPollingIfActive() {
        if (downloadPollJob?.isActive == true) return
        downloadPollJob = viewModelScope.launch {
            var hadActive = true
            while (hadActive) {
                hadActive = downloader.syncActiveDownloads()
                if (hadActive) {
                    delay(850L)
                }
            }
            refreshLibrary()
        }
    }

    fun setupPrivatePin(pin: String, itemToLock: MediaItem? = null) {
        playerPrefs.savePrivatePin(pin)
        if (itemToLock != null) {
            viewModelScope.launch {
                repository.lockInPrivate(itemToLock)
            }
            controlsFlow.update { it.copy(hasPrivatePin = true) }
        } else {
            controlsFlow.update {
                it.copy(
                    hasPrivatePin = true,
                    isPrivateUnlocked = true,
                    inPrivateFolder = true,
                    selectedFolderId = null,
                    selectedPlaylistId = null,
                )
            }
        }
    }

    fun changePrivatePin(newPin: String) {
        playerPrefs.savePrivatePin(newPin)
        controlsFlow.update { it.copy(hasPrivatePin = true) }
    }

    fun unlockAndOpenPrivate(pin: String): Boolean {
        if (!playerPrefs.verifyPrivatePin(pin)) return false
        controlsFlow.update {
            it.copy(
                isPrivateUnlocked = true,
                inPrivateFolder = true,
                selectedFolderId = null,
                selectedPlaylistId = null,
            )
        }
        return true
    }

    fun closePrivateFolder() {
        controlsFlow.update {
            it.copy(
                inPrivateFolder = false,
                isPrivateUnlocked = false,
            )
        }
    }

    fun lockMediaInPrivate(item: MediaItem) {
        viewModelScope.launch {
            repository.lockInPrivate(item)
        }
    }

    fun unlockMediaFromPrivate(item: MediaItem) {
        viewModelScope.launch {
            repository.unlockFromPrivate(item.uri.toString())
        }
    }

    fun createPlaylist(name: String, initialItem: MediaItem? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(trimmed)
            if (initialItem != null) {
                repository.addItemToPlaylist(id, initialItem)
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            if (controlsFlow.value.selectedPlaylistId == playlistId) {
                controlsFlow.update { it.copy(selectedPlaylistId = null) }
            }
            repository.deletePlaylist(playlistId)
        }
    }

    fun addItemToPlaylist(playlistId: Long, item: MediaItem) {
        viewModelScope.launch {
            repository.addItemToPlaylist(playlistId, item)
        }
    }

    fun removeItemFromPlaylist(playlistId: Long, item: MediaItem) {
        viewModelScope.launch {
            repository.removeItemFromPlaylist(playlistId, item.uri.toString())
        }
    }

    fun notifyMediaDeleted(item: MediaItem) {
        viewModelScope.launch {
            repository.syncMediaDeleted(item.uri.toString())
            refreshLibrary()
        }
    }

    fun notifyMediaRenamed(item: MediaItem, newTitle: String) {
        viewModelScope.launch {
            repository.syncMediaRenamed(item.uri.toString(), newTitle)
            refreshLibrary()
        }
    }

    fun addSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            val added: SafFolderEntity = repository.addSafFolder(treeUri)
            refreshLibrary()
            controlsFlow.update { it.copy(selectedFolderId = "saf_${added.treeUri}") }
        }
    }

    fun removeSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            repository.removeSafFolder(treeUri.toString())
            if (controlsFlow.value.selectedFolderId == "saf_$treeUri") {
                controlsFlow.update { it.copy(selectedFolderId = null) }
            }
            refreshLibrary()
        }
    }

    private fun sortMediaItems(
        items: List<MediaItem>,
        option: SortOption,
        direction: SortDirection,
    ): List<MediaItem> {
        val comparator = when (option) {
            SortOption.NAME -> compareBy<MediaItem> { it.title.lowercase() }
            SortOption.DATE -> compareBy<MediaItem> { it.dateModifiedSec }.thenBy { it.title.lowercase() }
            SortOption.SIZE -> compareBy<MediaItem> { it.sizeBytes }.thenBy { it.title.lowercase() }
        }
        return if (direction == SortDirection.ASCENDING) {
            items.sortedWith(comparator)
        } else {
            items.sortedWith(comparator.reversed())
        }
    }

    private fun sortFolders(
        folders: List<MediaFolder>,
        option: SortOption,
        direction: SortDirection,
    ): List<MediaFolder> {
        val comparator = when (option) {
            SortOption.NAME -> compareBy<MediaFolder> { it.name.lowercase() }
            SortOption.DATE -> compareBy<MediaFolder> { it.latestDateSec }.thenBy { it.name.lowercase() }
            SortOption.SIZE -> compareBy<MediaFolder> { it.totalSizeBytes }.thenBy { it.name.lowercase() }
        }
        return if (direction == SortDirection.ASCENDING) {
            folders.sortedWith(comparator)
        } else {
            folders.sortedWith(comparator.reversed())
        }
    }
}
