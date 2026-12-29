package com.example.larpmusicplayer.playback

import android.content.ComponentName
import android.content.Intent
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
import com.example.larpmusicplayer.data.QueueStore
import com.example.larpmusicplayer.model.Song

// What the UI knows about the player
class PlayerState(private val store: QueueStore) {
    private var originalOrder = store.loadOriginalOrder()
    private var shuffledState by mutableStateOf(store.isShuffled)

    // Saved on every change
    var isShuffled: Boolean
        get() = shuffledState
        private set(value) {
            shuffledState = value
            store.isShuffled = value
        }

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
        currentIndex = player.currentMediaItemIndex
        currentId = player.currentMediaItem?.mediaId
        repeatMode = player.repeatMode
        title = player.mediaMetadata.title?.toString()
        artist = player.mediaMetadata.artist?.toString().orEmpty()
        album = player.mediaMetadata.albumTitle?.toString().orEmpty()
        isPlaying = player.playWhenReady &&
                player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED
    }

    // The player owns the queue (single source of truth)
    var queue by mutableStateOf<List<MediaItem>>(emptyList())
        private set
    var currentIndex by mutableStateOf(0)
        private set
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
        private set

    var currentId by mutableStateOf<String?>(null) // the song uri
        private set

    // Both are in milliseconds
    fun position(): Long = controller?.currentPosition ?: 0L
    fun duration(): Long = controller?.duration?.coerceAtLeast(0L) ?: 0L

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceIn(0L, duration()))
    }

    fun skipBy(deltaMs: Long) = seekTo(position() + deltaMs)

    // Restarts the song if it has played for a few seconds
    fun previous() {
        controller?.seekToPrevious()
    }

    fun next() {
        controller?.seekToNext()
    }

    fun readQueue(player: Player) {
        queue = List(player.mediaItemCount) { player.getMediaItemAt(it) }
    }

    fun playQueue(songs: List<Song>, startIndex: Int) {
        originalOrder = songs.map { it.uri.toString() }
        store.saveOriginalOrder(originalOrder)
        isShuffled = false
        controller?.run {
            setMediaItems(songs.map { it.toMediaItem() }, startIndex, 0L)
            prepare()
            play()
        }
    }

    fun playAt(index: Int) {
        controller?.run {
            seekTo(index, 0L)
            prepare()
            play()
        }
    }

    // Moves the song right after the current one, adding it if needed
    fun playNext(song: Song) {
        val player = controller ?: return
        if (queue.isEmpty()) return startQueueWith(song)
        val from = queue.indexOfFirst { it.mediaId == song.uri.toString() }
        val current = player.currentMediaItemIndex
        when {
            from < 0 -> player.addMediaItem(current + 1, song.toMediaItem())
            from < current -> player.moveMediaItem(from, current)
            from > current -> player.moveMediaItem(from, current + 1)
        }
    }

    // Moves the song to the end of the queue, adding it if needed
    fun addToQueue(song: Song) {
        val player = controller ?: return
        if (queue.isEmpty()) return startQueueWith(song)
        val from = queue.indexOfFirst { it.mediaId == song.uri.toString() }
        if (from < 0) player.addMediaItem(song.toMediaItem())
        else player.moveMediaItem(from, player.mediaItemCount - 1)
    }

    // Same as above for a whole artist or album, keeping its order
    fun playNext(songs: List<Song>) = insert(songs, next = true)

    fun addToQueue(songs: List<Song>) = insert(songs, next = false)

    private fun insert(songs: List<Song>, next: Boolean) {
        val player = controller ?: return
        if (queue.isEmpty()) {
            player.setMediaItems(songs.map { it.toMediaItem() })
            player.prepare()
            return
        }
        // The current song stays where it is, the others are moved rather than duplicated
        val current = player.currentMediaItem?.mediaId
        val items = songs.filter { it.uri.toString() != current }.map { it.toMediaItem() }
        remove(items.map { it.mediaId }.toSet())
        if (next) player.addMediaItems(player.currentMediaItemIndex + 1, items)
        else player.addMediaItems(items)
    }

    // Empty queue: the song is loaded but stays paused
    private fun startQueueWith(song: Song) {
        controller?.setMediaItem(song.toMediaItem())
        controller?.prepare()
    }

    fun move(from: Int, to: Int) {
        controller?.moveMediaItem(from, to)
    }

    // Applies a whole new order without interrupting the current song
    fun setOrder(items: List<MediaItem>) {
        val player = controller ?: return
        val currentId = player.currentMediaItem?.mediaId
        val index = items.indexOfFirst { it.mediaId == currentId }
        if (index < 0) return
        // Items read back from the session may have lost their uri
        val ready = items.map { it.buildUpon().setUri(it.mediaId).build() }
        player.removeMediaItems(player.currentMediaItemIndex + 1, player.mediaItemCount)
        player.removeMediaItems(0, player.currentMediaItemIndex)
        player.addMediaItems(0, ready.subList(0, index))
        player.addMediaItems(ready.subList(index + 1, ready.size))
    }

    // On: new shuffle with the current song first. Off: back to the initial order
    fun toggleShuffle() {
        val current = queue.getOrNull(currentIndex) ?: return
        val newOrder = if (isShuffled) {
            val byId = queue.associateBy { it.mediaId }
            val restored = originalOrder.mapNotNull { byId[it] } // removed songs stay removed
            val known = originalOrder.toSet()
            restored + queue.filter { it.mediaId !in known }
        } else {
            listOf(current) + (queue - current).shuffled()
        }
        setOrder(newOrder)
        // Read now, so the new order and the shuffle state reach the UI together
        controller?.let {
            update(it)
            readQueue(it)
        }
        isShuffled = !isShuffled
    }

    fun remove(ids: Set<String>) {
        val player = controller ?: return
        // From the end, one call per block of neighbouring songs
        var end = queue.size
        for (i in queue.indices.reversed()) {
            if (queue[i].mediaId !in ids) {
                if (i + 1 < end) player.removeMediaItems(i + 1, end)
                end = i
            }
        }
        if (end > 0) player.removeMediaItems(0, end)
    }

    fun clear() {
        controller?.clearMediaItems()
        originalOrder = emptyList()
        store.saveOriginalOrder(originalOrder)
        isShuffled = false
    }

    // Off -> current song -> whole queue -> off
    fun cycleRepeatMode() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun Song.toMediaItem() = MediaItem.Builder()
        .setMediaId(uri.toString()) // also identifies the song in the queue
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()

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
    val state = remember { PlayerState(QueueStore(context.applicationContext)) }

    DisposableEffect(Unit) {
        if (isPreview) return@DisposableEffect onDispose {}

        // A started service survives the app closing, even if nothing was played yet
        runCatching { context.startService(Intent(context, PlaybackService::class.java)) }

        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            if (!future.isCancelled) {
                val controller = future.get()
                state.controller = controller
                state.update(controller)
                state.readQueue(controller)
                controller.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) {
                        state.update(player)
                        // Reading thousands of items only when the queue changes
                        if (events.contains(Player.EVENT_TIMELINE_CHANGED)) state.readQueue(player)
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