package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.util.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WidgetVoid = ColorProvider(Color(0xFF07090E))
private val WidgetCard = ColorProvider(Color(0xFF0E1320))
private val WidgetElevated = ColorProvider(Color(0xFF1A2236))
private val WidgetAmber = ColorProvider(Color(0xFFFFB300))
private val WidgetCyan = ColorProvider(Color(0xFF26C6DA))
private val WidgetIvory = ColorProvider(Color(0xFFF4F6FA))
private val WidgetSteel = ColorProvider(Color(0xFF9AA5BA))

private fun openMusicIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(WidgetStateStore.EXTRA_WIDGET_ACTION, WidgetStateStore.ACTION_OPEN_MUSIC)
    }

private fun openResumeVideoIntent(context: Context, videoUri: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (videoUri.isNotBlank()) {
            putExtra(WidgetStateStore.EXTRA_RESUME_VIDEO_URI, videoUri)
        }
    }

class SmallMusicWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            WidgetStateStore.getMusicSnapshot(context)
        }
        provideContent {
            SmallMusicContent(context = context, snapshot = snapshot)
        }
    }
}

@Composable
private fun SmallMusicContent(
    context: Context,
    snapshot: WidgetMusicSnapshot,
) {
    val title = snapshot.title.ifBlank { context.getString(R.string.widget_no_music) }
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetCard)
            .cornerRadius(20.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clickable(actionStartActivity(openMusicIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(WidgetElevated)
                .cornerRadius(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_music),
                contentDescription = context.getString(R.string.tab_music),
                modifier = GlanceModifier.size(20.dp),
            )
        }

        Spacer(modifier = GlanceModifier.width(10.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                maxLines = 1,
                style = TextStyle(
                    color = WidgetIvory,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = context.getString(R.string.app_name),
                maxLines = 1,
                style = TextStyle(
                    color = WidgetAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        WidgetTransportButtons(isPlaying = snapshot.isPlaying, compact = true)
    }
}

class LargeMusicWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (snapshot, artBitmap) = withContext(Dispatchers.IO) {
            val snap = WidgetStateStore.getMusicSnapshot(context)
            val bmp = WidgetStateStore.decodeWidgetBitmap(context, snap.artPath, 160, 160)
            snap to bmp
        }
        provideContent {
            LargeMusicContent(
                context = context,
                snapshot = snapshot,
                artBitmap = artBitmap,
            )
        }
    }
}

@Composable
private fun LargeMusicContent(
    context: Context,
    snapshot: WidgetMusicSnapshot,
    artBitmap: Bitmap?,
) {
    val title = snapshot.title.ifBlank { context.getString(R.string.widget_no_music) }
    val artist = snapshot.artist.ifBlank { context.getString(R.string.widget_tap_to_open) }

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetVoid)
            .cornerRadius(22.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openMusicIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(84.dp)
                .background(WidgetElevated)
                .cornerRadius(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (artBitmap != null) {
                Image(
                    provider = ImageProvider(artBitmap),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp),
                )
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_music),
                    contentDescription = title,
                    modifier = GlanceModifier.size(34.dp),
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.app_name),
                maxLines = 1,
                style = TextStyle(
                    color = WidgetAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = title,
                maxLines = 1,
                style = TextStyle(
                    color = WidgetIvory,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = artist,
                maxLines = 1,
                style = TextStyle(
                    color = WidgetSteel,
                    fontSize = 12.sp,
                ),
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            WidgetTransportButtons(isPlaying = snapshot.isPlaying, compact = false)
        }
    }
}

@Composable
private fun WidgetTransportButtons(
    isPlaying: Boolean,
    compact: Boolean,
) {
    val btnSize = if (compact) 36.dp else 40.dp
    val playSize = if (compact) 40.dp else 44.dp
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = GlanceModifier
                .size(btnSize)
                .background(WidgetElevated)
                .cornerRadius(20.dp)
                .clickable(
                    actionRunCallback<MusicTransportActionCallback>(
                        actionParametersOf(WidgetActionParams.KEY_ACTION to WidgetStateStore.ACTION_PREV),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_prev),
                contentDescription = "আগেরটি",
                modifier = GlanceModifier.size(18.dp),
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Box(
            modifier = GlanceModifier
                .size(playSize)
                .background(WidgetAmber)
                .cornerRadius(22.dp)
                .clickable(
                    actionRunCallback<MusicTransportActionCallback>(
                        actionParametersOf(WidgetActionParams.KEY_ACTION to WidgetStateStore.ACTION_PLAY_PAUSE),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                ),
                contentDescription = "চালু বা বিরতি",
                modifier = GlanceModifier.size(20.dp),
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Box(
            modifier = GlanceModifier
                .size(btnSize)
                .background(WidgetElevated)
                .cornerRadius(20.dp)
                .clickable(
                    actionRunCallback<MusicTransportActionCallback>(
                        actionParametersOf(WidgetActionParams.KEY_ACTION to WidgetStateStore.ACTION_NEXT),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_next),
                contentDescription = "পরেরটি",
                modifier = GlanceModifier.size(18.dp),
            )
        }
    }
}

class ResumeVideoWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (snapshot, thumbBitmap) = withContext(Dispatchers.IO) {
            val snap = WidgetStateStore.getVideoSnapshot(context)
            val bmp = WidgetStateStore.decodeWidgetBitmap(context, snap.thumbPath, 240, 135)
            snap to bmp
        }
        provideContent {
            ResumeVideoContent(
                context = context,
                snapshot = snapshot,
                thumbBitmap = thumbBitmap,
            )
        }
    }
}

@Composable
private fun ResumeVideoContent(
    context: Context,
    snapshot: WidgetVideoSnapshot,
    thumbBitmap: Bitmap?,
) {
    val hasVideo = snapshot.uri.isNotBlank() && snapshot.title.isNotBlank()
    val title = if (hasVideo) snapshot.title else context.getString(R.string.widget_no_video)
    val subText = if (hasVideo && snapshot.durationMs > 0L) {
        "${formatDuration(snapshot.positionMs)} / ${formatDuration(snapshot.durationMs)}"
    } else if (hasVideo && snapshot.positionMs > 0L) {
        "${formatDuration(snapshot.positionMs)} থেকে চালু করুন"
    } else {
        context.getString(R.string.widget_tap_to_open)
    }

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetCard)
            .cornerRadius(22.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openResumeVideoIntent(context, snapshot.uri))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .width(116.dp)
                .height(74.dp)
                .background(WidgetElevated)
                .cornerRadius(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbBitmap != null) {
                Image(
                    provider = ImageProvider(thumbBitmap),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(14.dp),
                )
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_video),
                    contentDescription = title,
                    modifier = GlanceModifier.size(30.dp),
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_resume_header),
                maxLines = 1,
                style = TextStyle(
                    color = WidgetAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = title,
                maxLines = 2,
                style = TextStyle(
                    color = WidgetIvory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = subText,
                maxLines = 1,
                style = TextStyle(
                    color = WidgetCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

class SmallMusicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallMusicWidget()
}

class LargeMusicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeMusicWidget()
}

class ResumeVideoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ResumeVideoWidget()
}
