package com.example.ui.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.repository.LiveTvCategory
import com.example.data.repository.LiveTvChannel
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.CyanWave
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SteelText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun LiveTvSectionContent(
    channels: List<LiveTvChannel>,
    selectedCategory: LiveTvCategory,
    favoriteChannelIds: Set<String>,
    isSearching: Boolean,
    onSelectCategory: (LiveTvCategory) -> Unit,
    onPlayChannel: (LiveTvChannel) -> Unit,
    onToggleFavoriteChannel: (LiveTvChannel) -> Unit,
    onRetryReload: () -> Unit,
) {
    val categories = listOf(
        LiveTvCategory.ALL to R.string.live_tv_cat_all,
        LiveTvCategory.BANGLADESH to R.string.live_tv_cat_bd,
        LiveTvCategory.NEWS to R.string.live_tv_cat_news,
        LiveTvCategory.SPORTS to R.string.live_tv_cat_sports,
        LiveTvCategory.FAVORITES to R.string.live_tv_cat_fav,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(categories) { (cat, labelRes) ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                        )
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_tv_cat_${cat.name.lowercase()}"),
                )
            }
        }

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ObsidianCard),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(
                            if (isSearching) R.string.empty_search_title else R.string.live_tv_empty_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (isSearching) R.string.empty_search_desc else R.string.live_tv_empty_desc,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelText,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = onRetryReload,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("live_tv_retry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.retry), color = IvoryText)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(channels, key = { it.id }) { channel ->
                    LiveTvChannelCard(
                        channel = channel,
                        isFavorite = channel.id in favoriteChannelIds,
                        onPlay = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavoriteChannel(channel) },
                    )
                }
                item {
                    Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                }
            }
        }
    }
}

@Composable
private fun LiveTvChannelCard(
    channel: LiveTvChannel,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val context = LocalContext.current
    val logoBitmap = produceState<Bitmap?>(initialValue = null, channel.logoUrl) {
        val path = channel.logoUrl
        if (!path.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) {
                when {
                    path.startsWith("asset://", ignoreCase = true) -> {
                        val assetPath = path.removePrefix("asset://")
                        runCatching {
                            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
                        }.getOrNull()
                    }
                    path.startsWith("file://", ignoreCase = true) -> {
                        val filePath = path.removePrefix("file://")
                        runCatching {
                            File(filePath).takeIf { it.exists() }?.inputStream()?.use { BitmapFactory.decodeStream(it) }
                        }.getOrNull()
                    }
                    else -> null
                }
            }
        }
    }.value

    Surface(
        onClick = onPlay,
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .testTag("live_tv_channel_card_${channel.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center,
            ) {
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap.asImageBitmap(),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = CoralFlame.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.live_tv_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralFlame,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Surface(
                        color = CyanMuted,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = channel.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanWave,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.favorites_title),
                    tint = if (isFavorite) CoralFlame else SteelText,
                )
            }

            Surface(
                onClick = onPlay,
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = channel.name,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
