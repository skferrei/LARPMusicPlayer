package com.example.larpmusicplayer.ui.nowplaying

import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.larpmusicplayer.data.FAVORITES_ID
import com.example.larpmusicplayer.ui.playlists.AddToPlaylistDialog
import com.example.larpmusicplayer.ui.playlists.PlaylistViewModel
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.components.LoopButton
import com.example.larpmusicplayer.ui.components.ShuffleButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun NowPlayingScreen(
    player: PlayerState,
    onBack: () -> Unit,
    onQueueClick: () -> Unit,
    onArtistClick: (() -> Unit)?, // null if there is no artist page to open
    onAlbumClick: (() -> Unit)? // null if there is no album page to open
) {
    val context = LocalContext.current
    val id = player.currentId
    val playlists: PlaylistViewModel = viewModel()
    var addingToPlaylist by remember { mutableStateOf(false) }
    val isFavorite = id != null && id in playlists.songIds(FAVORITES_ID)

    // Large cover of the current song
    val cover by produceState<ImageBitmap?>(null, id) {
        value = null
        if (id != null) value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.loadThumbnail(id.toUri(), Size(1000, 1000), null)
                    .asImageBitmap()
            } catch (e: Exception) {
                null // no cover
            }
        }
    }

    // The player does not push its position, so it is read regularly
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var dragged by remember(id) { mutableStateOf<Float?>(null) } // while sliding
    LaunchedEffect(player) {
        while (true) {
            position = player.position()
            duration = player.duration()
            delay(250)
        }
    }

    BackHandler(onBack = onBack)

    if (addingToPlaylist && id != null) {
        AddToPlaylistDialog(songIds = listOf(id), onDismiss = { addingToPlaylist = false })
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val image = cover
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.aspectRatio(1f)
                    )
                } else {
                    Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(120.dp))
                }
            }

            Text(
                text = player.title ?: "No track",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = player.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable(enabled = onArtistClick != null) { onArtistClick?.invoke() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                IconButton(onClick = { id?.let { playlists.toggleFavorite(it) } }) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isFavorite) Color.Red else LocalContentColor.current
                    )
                }
                IconButton(onClick = { addingToPlaylist = id != null }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to playlist")
                }
                IconButton(onClick = { onAlbumClick?.invoke() }, enabled = onAlbumClick != null) {
                    Icon(Icons.Default.Album, contentDescription = "Go to album")
                }
                IconButton(onClick = onQueueClick) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { player.skipBy(-10_000) }) {
                    Icon(Icons.Default.Replay10, contentDescription = "Back 10 seconds")
                }
                Slider(
                    value = dragged ?: position.coerceAtMost(duration).toFloat(),
                    onValueChange = { dragged = it },
                    onValueChangeFinished = {
                        dragged?.let {
                            player.seekTo(it.toLong())
                            position = it.toLong()
                        }
                        dragged = null
                    },
                    valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { player.skipBy(10_000) }) {
                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTime(dragged?.toLong() ?: position), style = MaterialTheme.typography.labelMedium)
                Text(formatTime(duration), style = MaterialTheme.typography.labelMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShuffleButton(player)
                IconButton(onClick = player::previous) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                }
                FilledIconButton(onClick = player::togglePlayPause, modifier = Modifier.size(64.dp)) {
                    Icon(
                        if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (player.isPlaying) "Pause" else "Play"
                    )
                }
                IconButton(onClick = player::next) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                }
                LoopButton(player)
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}