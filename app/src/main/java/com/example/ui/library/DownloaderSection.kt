package com.example.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.downloader.LinkLiftEngine
import com.example.data.downloader.LinkPreview
import com.example.data.downloader.LinkQualityVariant
import com.example.model.DownloadStatus
import com.example.model.DownloadTaskItem
import com.example.model.MediaType
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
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
import com.example.util.formatFileSize
import com.example.util.toBengali

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloaderSectionContent(
    urlInput: String,
    statusMessage: String?,
    isAnalyzing: Boolean,
    analyzedPreview: LinkPreview?,
    selectedVariant: LinkQualityVariant?,
    extractingAudioId: Long?,
    downloads: List<DownloadTaskItem>,
    onUrlChange: (String) -> Unit,
    onAnalyzeLink: () -> Unit,
    onSelectVariant: (LinkQualityVariant) -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: (DownloadTaskItem) -> Unit,
    onResumeDownload: (DownloadTaskItem) -> Unit,
    onCancelDownload: (DownloadTaskItem) -> Unit,
    onRetryDownload: (DownloadTaskItem) -> Unit,
    onPlayDownloaded: (DownloadTaskItem) -> Unit,
    onExtractAudio: (DownloadTaskItem) -> Unit,
    onDeleteEntry: (DownloadTaskItem) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val detectedPlatform = remember(urlInput) {
        val cleaned = LinkLiftEngine.sanitizeSharedUrl(urlInput)
        cleaned?.let { LinkLiftEngine.detectPlatform(it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "downloader_input_card") {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.downloader_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (detectedPlatform != null) {
                            Surface(
                                color = CyanMuted,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = detectedPlatform.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanWave,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.downloader_multi_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelText,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = onUrlChange,
                        singleLine = true,
                        placeholder = {
                            Text(stringResource(R.string.downloader_hint), color = DimText)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("downloader_url_input"),
                    )

                    if (isAnalyzing) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.downloader_analyzing),
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanWave,
                            )
                        }
                    }

                    if (analyzedPreview != null) {
                        val effectiveSelected = selectedVariant ?: analyzedPreview.variants.firstOrNull()
                        val displaySize = (effectiveSelected?.contentLengthBytes ?: analyzedPreview.contentLengthBytes)
                        val displayMime = effectiveSelected?.mimeType ?: analyzedPreview.mimeType
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CyanWave.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = analyzedPreview.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IvoryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                val sizeStr = if (displaySize > 0L) {
                                    " • ${formatFileSize(displaySize)}"
                                } else ""
                                Text(
                                    text = "${analyzedPreview.platform.label} • $displayMime$sizeStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanWave,
                                )
                                if (analyzedPreview.variants.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.downloader_quality_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SteelText,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        analyzedPreview.variants.forEach { variant ->
                                            val isSelected = effectiveSelected?.id == variant.id
                                            val chipSize = if (variant.contentLengthBytes > 0L) {
                                                " (${formatFileSize(variant.contentLengthBytes)})"
                                            } else ""
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onSelectVariant(variant) },
                                                label = {
                                                    Text(
                                                        text = "${variant.label}$chipSize",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                                    containerColor = ObsidianCard,
                                                    labelColor = IvoryText,
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("downloader_variant_${variant.id}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank()) {
                                    onUrlChange(text)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("downloader_paste_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = CyanWave,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.downloader_paste), color = IvoryText)
                        }

                        OutlinedButton(
                            onClick = onAnalyzeLink,
                            enabled = urlInput.isNotBlank() && !isAnalyzing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("downloader_analyze_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.downloader_analyze), color = IvoryText)
                        }

                        Button(
                            onClick = onStartDownload,
                            enabled = urlInput.isNotBlank() && !isAnalyzing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = ObsidianVoid,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("downloader_start_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.downloader_start),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        if (downloads.isEmpty()) {
            item(key = "downloader_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.downloader_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.downloader_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelText,
                        )
                    }
                }
            }
        } else {
            items(downloads, key = { it.id }) { item ->
                DownloadTaskCard(
                    item = item,
                    isExtractingAudio = extractingAudioId == item.id,
                    onPause = { onPauseDownload(item) },
                    onResume = { onResumeDownload(item) },
                    onCancel = { onCancelDownload(item) },
                    onRetry = { onRetryDownload(item) },
                    onPlay = { onPlayDownloaded(item) },
                    onExtractAudio = { onExtractAudio(item) },
                    onDelete = { onDeleteEntry(item) },
                )
            }
        }

        item {
            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadTaskCard(
    item: DownloadTaskItem,
    isExtractingAudio: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onPlay: () -> Unit,
    onExtractAudio: () -> Unit,
    onDelete: () -> Unit,
) {
    val statusText = when (item.status) {
        DownloadStatus.PENDING -> "অপেক্ষমান…"
        DownloadStatus.RUNNING -> {
            val pct = (item.progressFraction * 100f).toInt().toBengali()
            if (item.totalBytes > 0L) "ডাউনলোড হচ্ছে ($pct%)" else "ডাউনলোড হচ্ছে…"
        }
        DownloadStatus.PAUSED -> "বিরতিতে আছে"
        DownloadStatus.SUCCESSFUL -> "সম্পন্ন হয়েছে"
        DownloadStatus.FAILED -> item.errorMessage ?: "ডাউনলোড ব্যর্থ হয়েছে"
        DownloadStatus.CANCELLED -> "বাতিল করা হয়েছে"
    }

    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (item.status == DownloadStatus.SUCCESSFUL) MaterialTheme.colorScheme.primaryContainer else CyanMuted,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = if (item.status == DownloadStatus.SUCCESSFUL) MaterialTheme.colorScheme.primary else CyanWave,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (item.status) {
                            DownloadStatus.FAILED, DownloadStatus.CANCELLED -> ErrorCrimson
                            DownloadStatus.SUCCESSFUL -> MaterialTheme.colorScheme.primary
                            else -> CyanWave
                        },
                        maxLines = 2,
                    )
                    if (item.totalBytes > 0L) {
                        Text(
                            text = "${formatFileSize(item.downloadedBytes)} / ${formatFileSize(item.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelText,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.downloader_remove),
                        tint = SteelText,
                    )
                }
            }

            if (item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.PENDING || item.status == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(8.dp))
                if (item.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (item.status) {
                    DownloadStatus.PENDING, DownloadStatus.RUNNING -> {
                        if (item.downloadManagerId == 0L) {
                            OutlinedButton(
                                onClick = onPause,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloader_pause_${item.id}"),
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, tint = CyanWave, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.downloader_pause), color = IvoryText)
                            }
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.cancel), color = IvoryText)
                        }
                    }

                    DownloadStatus.PAUSED -> {
                        if (item.downloadManagerId == 0L) {
                            Button(
                                onClick = onResume,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloader_resume_${item.id}"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.downloader_resume))
                            }
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.cancel), color = IvoryText)
                        }
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.retry))
                        }
                    }

                    DownloadStatus.SUCCESSFUL -> {
                        Button(
                            onClick = onPlay,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = ObsidianVoid,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.downloader_play), fontWeight = FontWeight.SemiBold)
                        }

                        if (item.mediaType == MediaType.VIDEO) {
                            OutlinedButton(
                                onClick = onExtractAudio,
                                enabled = !isExtractingAudio,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                if (isExtractingAudio) {
                                    CircularProgressIndicator(
                                        color = CyanWave,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.downloader_extracting_m4a), color = CyanWave)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Audiotrack,
                                        contentDescription = null,
                                        tint = CyanWave,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.downloader_extract_m4a), color = IvoryText)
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
fun AboutAppDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        textContentColor = SteelText,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(text = "${stringResource(R.string.app_name)} (${BuildConfig.VERSION_NAME})")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "গোপনীয়তা ও অফলাইন নীতি",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "ভিডিও/মিউজিক লাইব্রেরি, প্লেলিস্ট, প্লেব্যাক পজিশন এবং প্রাইভেট ফোল্ডার সম্পূর্ণ অফলাইনে আপনার ফোনেই থাকে। INTERNET অনুমতি শুধুমাত্র ডাউনলোডার সেকশনে আপনার দেওয়া লিংক বিশ্লেষণ ও ডাউনলোডের জন্য ব্যবহৃত হয়—কোনো বিজ্ঞাপন, অ্যানালিটিক্স বা ট্র্যাকার নেই।",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryText,
                )
                Text(
                    text = "LinkLift কপিরাইট ও MIT লাইসেন্স",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "LinkLift (https://github.com/RajnishOne/linklift)\n" +
                        "Copyright (c) 2026 RajnishOne\n\n" +
                        "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, subject to the above copyright notice.\n\n" +
                        "NX প্লেয়ার-এ LinkLift-এর URL পার্সার, মিডিয়া স্ট্রিম অ্যানালাইজার ও নেটিভ MediaMuxer আর্কিটেকচার অ্যাডাপ্ট করা হয়েছে (Chaquopy/Python সাবমডিউল ছাড়াই)।",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                )
                Text(
                    text = "অন্যান্য ওপেন-সোর্স লাইসেন্স",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "• libVLC (VideoLAN Android): LGPL v2.1+\n" +
                        "• AndroidX Jetpack Compose, Room, Glance & Media: Apache License 2.0\n" +
                        "• OkHttp (Square): Apache License 2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.about_close), color = MaterialTheme.colorScheme.primary)
            }
        },
    )
}
