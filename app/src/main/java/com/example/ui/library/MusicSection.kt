package com.example.ui.library

import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ThumbnailCache
import com.example.model.MediaItem
import com.example.model.MediaPlaylist
import com.example.model.MusicAlbum
import com.example.model.MusicArtist
import com.example.model.MusicSubTab
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.CyanWave
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SteelText
import com.example.util.formatDuration
import com.example.util.toBengali
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MusicSectionContent(
    subTab: MusicSubTab,
    songs: List<MediaItem>,
    albums: List<MusicAlbum>,
    artists: List<MusicArtist>,
    playlists: List<MediaPlaylist>,
    favoriteUris: Set<String>,
    selectedAlbumId: String?,
    selectedArtistId: String?,
    selectedCollectionSongs: List<MediaItem>,
    onSelectSubTab: (MusicSubTab) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onOpenArtist: (MusicArtist) -> Unit,
    onOpenPlaylist: (MediaPlaylist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onPlayMedia: (item: MediaItem, queue: List<MediaItem>, shuffle: Boolean) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onLockToggle: (MediaItem) -> Unit,
    onRenameMedia: (MediaItem) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
) {
    val inSubCollection = selectedAlbumId != null || selectedArtistId != null

    Column(modifier = Modifier.fillMaxSize()) {
        if (!inSubCollection) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MusicSubChip(
                    selected = subTab == MusicSubTab.SONGS,
                    label = stringResource(R.string.music_songs),
                    onClick = { onSelectSubTab(MusicSubTab.SONGS) },
                )
                MusicSubChip(
                    selected = subTab == MusicSubTab.ALBUMS,
                    label = stringResource(R.string.music_albums),
                    onClick = { onSelectSubTab(MusicSubTab.ALBUMS) },
                )
                MusicSubChip(
                    selected = subTab == MusicSubTab.ARTISTS,
                    label = stringResource(R.string.music_artists),
                    onClick = { onSelectSubTab(MusicSubTab.ARTISTS) },
                )
                MusicSubChip(
                    selected = subTab == MusicSubTab.PLAYLISTS,
                    label = stringResource(R.string.music_playlists),
                    onClick = { onSelectSubTab(MusicSubTab.PLAYLISTS) },
                )
            }
        }

        if (inSubCollection) {
            SongsListWithShuffleHeader(
                songs = selectedCollectionSongs,
                favoriteUris = favoriteUris,
                onPlay = { item, shuffle -> onPlayMedia(item, selectedCollectionSongs, shuffle) },
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = onAddToPlaylist,
                onLockToggle = onLockToggle,
                onRenameMedia = onRenameMedia,
                onDeleteMedia = onDeleteMedia,
                onShareMedia = onShareMedia,
                onRefresh = onRefresh,
            )
        } else {
            when (subTab) {
                MusicSubTab.SONGS -> {
                    SongsListWithShuffleHeader(
                        songs = songs,
                        favoriteUris = favoriteUris,
                        onPlay = { item, shuffle -> onPlayMedia(item, songs, shuffle) },
                        onToggleFavorite = onToggleFavorite,
                        onAddToPlaylist = onAddToPlaylist,
                        onLockToggle = onLockToggle,
                        onRenameMedia = onRenameMedia,
                        onDeleteMedia = onDeleteMedia,
                        onShareMedia = onShareMedia,
                        onRefresh = onRefresh,
                    )
                }

                MusicSubTab.ALBUMS -> {
                    if (albums.isEmpty()) {
                        MusicEmptyState(onRefresh = onRefresh)
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val cols = if (maxWidth >= 600.dp) 3 else 2
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(albums, key = { it.id }) { album ->
                                    AlbumGridCard(album = album, onClick = { onOpenAlbum(album) })
                                }
                            }
                        }
                    }
                }

                MusicSubTab.ARTISTS -> {
                    if (artists.isEmpty()) {
                        MusicEmptyState(onRefresh = onRefresh)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(artists, key = { it.id }) { artist ->
                                ArtistCard(artist = artist, onClick = { onOpenArtist(artist) })
                            }
                            item {
                                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }
                        }
                    }
                }

                MusicSubTab.PLAYLISTS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item {
                            Button(
                                onClick = onCreatePlaylist,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = ObsidianVoid,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.create_playlist), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        items(playlists, key = { it.id }) { pl ->
                            Surface(
                                onClick = { onOpenPlaylist(pl) },
                                color = ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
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
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SteelText,
                                        )
                                    }
                                    if (pl.items.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onPlayMedia(pl.items.random(), pl.items, true) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = stringResource(R.string.shuffle_play),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SongsListWithShuffleHeader(
    songs: List<MediaItem>,
    favoriteUris: Set<String>,
    onPlay: (item: MediaItem, shuffle: Boolean) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onLockToggle: (MediaItem) -> Unit,
    onRenameMedia: (MediaItem) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
) {
    if (songs.isEmpty()) {
        MusicEmptyState(onRefresh = onRefresh)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "shuffle_play_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onPlay(songs.random(), true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = ObsidianVoid,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_shuffle_play_button"),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.shuffle_play)} (${songs.size.toBengali()})",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Surface(
                    onClick = { onPlay(songs.first(), false) },
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyanWave, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সব চালান", style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    }
                }
            }
        }
        items(songs, key = { it.id }) { song ->
            val isFav = song.uri.toString() in favoriteUris
            SongRowCard(
                song = song,
                isFavorite = isFav,
                onClick = { onPlay(song, false) },
                onToggleFavorite = { onToggleFavorite(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onLockToggle = { onLockToggle(song) },
                onRename = { onRenameMedia(song) },
                onDelete = { onDeleteMedia(song) },
                onShare = { onShareMedia(song) },
            )
        }
        item {
            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun SongRowCard(
    song: MediaItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onLockToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
) {
    val context = LocalContext.current
    val artBitmap = produceState<Bitmap?>(initialValue = ThumbnailCache.getCached(song.uri.toString()), song.uri) {
        value = ThumbnailCache.loadThumbnail(context, song)
    }.value

    Surface(
        onClick = onClick,
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyanMuted),
                contentAlignment = Alignment.Center,
            ) {
                if (artBitmap != null) {
                    Image(
                        bitmap = artBitmap.asImageBitmap(),
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = CyanWave,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = listOfNotNull(
                    song.artist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_artist),
                    song.album?.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatDuration(song.effectiveDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites,
                    ),
                    tint = if (isFavorite) com.example.ui.theme.CoralFlame else SteelText,
                    modifier = Modifier.size(20.dp),
                )
            }
            MediaOverflowMenu(
                isPrivateView = false,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = onAddToPlaylist,
                onLockToggle = onLockToggle,
                onRename = onRename,
                onDelete = onDelete,
                onShare = onShare,
            )
        }
    }
}

@Composable
private fun AlbumGridCard(
    album: MusicAlbum,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = album.songs.firstOrNull()
    val albumArt = produceState<Bitmap?>(initialValue = null, album.id) {
        value = withContext(Dispatchers.IO) {
            if (album.albumId != null) {
                runCatching {
                    val uri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        album.albumId,
                    )
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            } else {
                null
            } ?: firstSong?.let { ThumbnailCache.loadThumbnail(context, it) }
        }
    }.value

    Surface(
        onClick = onClick,
        color = ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center,
            ) {
                if (albumArt != null) {
                    Image(
                        bitmap = albumArt.asImageBitmap(),
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${album.artist} • ${album.songs.size.toBengali()} গান",
                style = MaterialTheme.typography.labelSmall,
                color = SteelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistCard(
    artist: MusicArtist,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${artist.albumCount.toBengali()}টি অ্যালবাম • ${artist.songs.size.toBengali()}টি গান",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                )
            }
        }
    }
}

@Composable
private fun MusicSubChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ObsidianSurface,
            labelColor = SteelText,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ObsidianOutline,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
        ),
    )
}

@Composable
private fun MusicEmptyState(
    onRefresh: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.empty_music_title),
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_music_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SteelText,
            )
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("music_retry_button"),
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
