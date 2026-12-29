package com.example.larpmusicplayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.larpmusicplayer.MainActivity
import com.example.larpmusicplayer.data.PlayCountStore
import com.example.larpmusicplayer.data.QueueStore

// Owns the player, so music keeps playing when the app is in the background
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var queueStore: QueueStore

    // Saves the position regularly, in case the system kills the app
    private val periodicSave = object : Runnable {
        override fun run() {
            session?.player?.let { if (it.isPlaying) savePosition(it) }
            handler.postDelayed(this, 5_000)
        }
    }

    private fun savePosition(player: Player) {
        queueStore.savePosition(
            player.currentMediaItemIndex, player.currentPosition, player.repeatMode
        )
    }

    override fun onCreate() {
        super.onCreate()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true) // pauses for calls and other apps
            .setHandleAudioBecomingNoisy(true)    // pauses when headphones are unplugged
            .build()
        // Restored before adding the listeners, so it does not count as a play
        queueStore = QueueStore(this)
        val saved = queueStore.loadQueue()
        if (saved.isNotEmpty()) {
            player.repeatMode = queueStore.repeatMode
            player.setMediaItems(
                saved, queueStore.index.coerceIn(0, saved.lastIndex), queueStore.position
            )
            player.prepare() // stays paused
        }

        player.addListener(object : Player.Listener {
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                    queueStore.saveQueue(
                        List(player.mediaItemCount) { player.getMediaItemAt(it) }
                    )
                }
            }

            override fun onEvents(player: Player, events: Player.Events) {
                savePosition(player)
            }
        })
        handler.post(periodicSave)

        // Opened when the media notification is tapped
        val openNowPlaying = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_NOW_PLAYING, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // A play is counted each time a song starts
        val playCounts = PlayCountStore(this)
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.let { playCounts.increment(it.mediaId) }
            }
        })
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openNowPlaying)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        handler.removeCallbacks(periodicSave)
        session?.run {
            savePosition(player)
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    // Keeps the service and its notification when the app is swiped away
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (session?.player?.mediaItemCount == 0) pauseAllPlayersAndStopSelf()
    }
}