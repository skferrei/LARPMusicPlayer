package com.example.larpmusicplayer.ui.components

import androidx.compose.material.icons.filled.Delete
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.larpmusicplayer.ui.playlists.AddToPlaylistDialog
import com.example.larpmusicplayer.ui.playlists.PlaylistViewModel
import android.app.Activity
import android.provider.MediaStore
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.playback.PlayerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsSheet(
    song: Song,
    player: PlayerState,
    fromPlaylistId: Long?, // set when opened from a playlist
    onGoToArtist: (() -> Unit)?, // null: greyed out
    onGoToAlbum: (() -> Unit)?,
    onHide: () -> Unit,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val id = song.uri.toString()
    val playlists: PlaylistViewModel = viewModel()
    var addingToPlaylist by remember { mutableStateOf(false) }

    // Android shows its own permission dialog before deleting the file
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            player.remove(setOf(id))
            playlists.removeEverywhere(id)
            onDeleted()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxHeight(0.66f).verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SongCover(song.uri, size = 64.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = listOf(
                            song.artist,
                            DateUtils.formatElapsedTime(song.durationMs / 1000),
                            Formatter.formatShortFileSize(context, song.sizeBytes)
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }

            // Grid: greyed out actions are not built yet
            Row(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                Tile(Icons.Default.Person, "Go to artist", Modifier.weight(1f), onGoToArtist)
                Tile(Icons.Default.Album, "Go to album", Modifier.weight(1f), onGoToAlbum)
                Tile(Icons.Default.Image, "Change cover", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Tile(Icons.Default.Edit, "Modify tags", Modifier.weight(1f))
                Tile(Icons.Default.VisibilityOff, "Hide song", Modifier.weight(1f)) {
                    player.remove(setOf(id))
                    onHide()
                    onDismiss()
                }
                Tile(Icons.Default.DeleteForever, "Delete from device", Modifier.weight(1f)) {
                    confirmDelete = true
                }
            }

            Action(Icons.AutoMirrored.Filled.PlaylistPlay, "Play next") {
                player.playNext(song)
                onDismiss()
            }
            Action(Icons.Default.AddToQueue, "Add to queue") {
                player.addToQueue(song)
                onDismiss()
            }
            Action(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to playlist") {
                addingToPlaylist = true
            }
            if (fromPlaylistId != null) {
                Action(Icons.Default.Delete, "Remove from this playlist") {
                    playlists.remove(fromPlaylistId, id)
                    onDismiss()
                }
            }
        }
    }

    if (addingToPlaylist) {
        AddToPlaylistDialog(songIds = listOf(id), onDismiss = { addingToPlaylist = false })
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this song?") },
            text = { Text("\"${song.title}\" will be deleted from your device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val request = MediaStore.createDeleteRequest(
                        context.contentResolver, listOf(song.uri)
                    )
                    deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Tile(icon: ImageVector, label: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    TextButton(onClick = { onClick?.invoke() }, enabled = onClick != null, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
internal fun Action(icon: ImageVector, label: String, onClick: (() -> Unit)? = null) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled = onClick != null) { onClick?.invoke() }
    )
}