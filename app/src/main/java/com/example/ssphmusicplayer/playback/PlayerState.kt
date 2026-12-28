package com.example.ssphmusicplayer.playback

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.ssphmusicplayer.model.Song

// What the UI knows about the player
class PlayerState {
    var controller: MediaController? = null
    var title by mutableStateOf<String?>(null)
        private set
    var artist by mutableStateOf("")
        private set
    var album by mutableStateOf("")
        private set
    var isPlaying by mutableStateOf(false)
        private set

    fun update(player: Player) {
        title = player.mediaMetadata.title?.toString()
        artist = player.mediaMetadata.artist?.toString().orEmpty()
        album = player.mediaMetadata.albumTitle?.toString().orEmpty()
        isPlaying = player.playWhenReady &&
                player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED
    }

    fun play(song: Song) {
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .build()
        val item = MediaItem.Builder().setUri(song.uri).setMediaMetadata(metadata).build()
        controller?.run {
            setMediaItem(item)
            prepare()
            play()
        }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            player.prepare()
            player.play()
        }
    }
}

// Connects the UI to PlaybackService
@Composable
fun rememberPlayerState(): PlayerState {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val state = remember { PlayerState() }

    DisposableEffect(Unit) {
        if (isPreview) return@DisposableEffect onDispose {}

        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            if (!future.isCancelled) {
                val controller = future.get()
                state.controller = controller
                state.update(controller)
                controller.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) {
                        state.update(player)
                    }
                })
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            state.controller = null
            MediaController.releaseFuture(future)
        }
    }
    return state
}