package com.celeste.musicplayer.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.celeste.musicplayer.MainActivity
import com.celeste.musicplayer.widget.CelesteWidgetProvider
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Background Media3 MediaSessionService powering Hi-Res local playback, CUE clipping,
 * authenticated WebDAV/Subsonic/Jellyfin streaming via OkHttpDataSource, lock-screen controls,
 * and home-screen widget synchronization.
 */
@OptIn(UnstableApi::class)
class CelestePlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request()
                val auth = authHeadersByUrl[req.url.toString()]
                val nextReq = if (!auth.isNullOrBlank()) {
                    req.newBuilder().header("Authorization", auth).build()
                } else {
                    req
                }
                chain.proceed(nextReq)
            }
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            CelesteDspController.attachToAudioSession(player.audioSessionId)
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    CelesteDspController.attachToAudioSession(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncWidget(player)
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                syncWidget(player)
            }
        })

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = mediaSession?.player
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> player?.let {
                if (it.isPlaying) it.pause() else it.play()
            }
            ACTION_NEXT -> player?.seekToNextMediaItem()
            ACTION_PREV -> player?.let {
                if (it.currentPosition > 3_000L) it.seekTo(0L) else it.seekToPreviousMediaItem()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun syncWidget(player: Player) {
        val meta = player.currentMediaItem?.mediaMetadata
        CelesteWidgetProvider.updateAllWidgets(
            context = this,
            title = meta?.title?.toString().orEmpty().ifBlank { "CelesteMusic" },
            artist = meta?.artist?.toString().orEmpty().ifBlank { "等待播放" },
            isPlaying = player.isPlaying,
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        CelesteDspController.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.celeste.musicplayer.SERVICE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.celeste.musicplayer.SERVICE_NEXT"
        const val ACTION_PREV = "com.celeste.musicplayer.SERVICE_PREV"

        private val authHeadersByUrl = ConcurrentHashMap<String, String>()

        fun registerAuthHeader(url: String, authHeader: String) {
            if (url.isNotBlank() && authHeader.isNotBlank()) {
                authHeadersByUrl[url] = authHeader
            }
        }
    }
}
