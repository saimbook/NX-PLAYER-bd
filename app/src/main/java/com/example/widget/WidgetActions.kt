package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.MainActivity
import com.example.service.PlayerSessionHolder

object WidgetActionParams {
    val KEY_ACTION = ActionParameters.Key<String>("widget_action_key")
}

class MusicTransportActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val action = parameters[WidgetActionParams.KEY_ACTION] ?: WidgetStateStore.ACTION_PLAY_PAUSE
        val controller = PlayerSessionHolder.activeController.value
        if (controller != null) {
            when (action) {
                WidgetStateStore.ACTION_PLAY_PAUSE -> controller.togglePlayPause()
                WidgetStateStore.ACTION_NEXT -> controller.playNext()
                WidgetStateStore.ACTION_PREV -> controller.playPrevious()
            }
            val current = controller.uiState.value
            WidgetStateStore.updateMusicState(context, current.currentItem, current.isPlaying)
        } else {
            val snapshot = WidgetStateStore.getMusicSnapshot(context)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WidgetStateStore.EXTRA_WIDGET_ACTION, action)
                if (snapshot.uri.isNotBlank()) {
                    putExtra(WidgetStateStore.EXTRA_WIDGET_MEDIA_URI, snapshot.uri)
                }
            }
            context.startActivity(launchIntent)
        }
    }
}
