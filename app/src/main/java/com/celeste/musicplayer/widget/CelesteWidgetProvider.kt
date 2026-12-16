package com.celeste.musicplayer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.celeste.musicplayer.MainActivity
import com.celeste.musicplayer.R
import com.celeste.musicplayer.audio.CelestePlaybackService

/**
 * Android Home-Screen Playback Widget replacing Windows CelesteMusicPlayer's Taskbar Player.
 */
class CelesteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllWidgets(context, lastTitle, lastArtist, lastIsPlaying)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val serviceAction = when (intent.action) {
            ACTION_PLAY_PAUSE -> CelestePlaybackService.ACTION_TOGGLE_PLAY_PAUSE
            ACTION_NEXT -> CelestePlaybackService.ACTION_NEXT
            ACTION_PREV -> CelestePlaybackService.ACTION_PREV
            else -> null
        }
        if (serviceAction != null) {
            val serviceIntent = Intent(context, CelestePlaybackService::class.java).apply {
                action = serviceAction
            }
            runCatching { context.startService(serviceIntent) }
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.celeste.musicplayer.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_NEXT = "com.celeste.musicplayer.ACTION_WIDGET_NEXT"
        const val ACTION_PREV = "com.celeste.musicplayer.ACTION_WIDGET_PREV"

        @Volatile
        private var lastTitle: String = "CelesteMusic"

        @Volatile
        private var lastArtist: String = "点击播放本地与网络音乐"

        @Volatile
        private var lastIsPlaying: Boolean = false

        fun updateAllWidgets(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
        ) {
            lastTitle = title
            lastArtist = artist
            lastIsPlaying = isPlaying

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CelesteWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                10,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val prevPending = broadcastPending(context, ACTION_PREV, 11)
            val playPending = broadcastPending(context, ACTION_PLAY_PAUSE, 12)
            val nextPending = broadcastPending(context, ACTION_NEXT, 13)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_celeste_player).apply {
                    setTextViewText(R.id.widget_title, title)
                    setTextViewText(R.id.widget_artist, artist)
                    setTextViewText(R.id.widget_btn_play, if (isPlaying) "⏸" else "▶")
                    setOnClickPendingIntent(R.id.widget_root, openPending)
                    setOnClickPendingIntent(R.id.widget_btn_prev, prevPending)
                    setOnClickPendingIntent(R.id.widget_btn_play, playPending)
                    setOnClickPendingIntent(R.id.widget_btn_next, nextPending)
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun broadcastPending(context: Context, actionName: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, CelesteWidgetProvider::class.java).apply {
                action = actionName
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
