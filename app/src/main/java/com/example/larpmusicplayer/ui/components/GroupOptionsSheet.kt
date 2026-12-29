package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.model.SongGroup
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.playlists.AddToPlaylistDialog

// Options of an artist or an album
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupOptionsSheet(
    group: SongGroup,
    songs: List<Song>, // songs of the group, newest first
    player: PlayerState,
    onDismiss: () -> Unit
) {
    var addingToPlaylist by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxHeight(0.66f).verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SongCover(group.coverUri, size = 64.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(group.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (songs.size == 1) "1 song" else "${songs.size} songs",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Action(Icons.Default.PlayArrow, "Play") {
                player.playQueue(songs, 0)
                onDismiss()
            }
            Action(Icons.AutoMirrored.Filled.PlaylistPlay, "Play next") {
                player.playNext(songs)
                onDismiss()
            }
            Action(Icons.Default.AddToQueue, "Add to queue") {
                player.addToQueue(songs)
                onDismiss()
            }
            Action(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to playlist") {
                addingToPlaylist = true
            }
        }
    }

    if (addingToPlaylist) {
        AddToPlaylistDialog(
            songIds = songs.map { it.uri.toString() },
            onDismiss = { addingToPlaylist = false }
        )
    }
}