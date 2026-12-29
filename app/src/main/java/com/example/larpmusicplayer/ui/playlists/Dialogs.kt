package com.example.larpmusicplayer.ui.playlists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

// Asks for a playlist name (create or rename)
@Composable
fun NameDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onConfirm(name)
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddToPlaylistDialog(
    songIds: List<String>,
    onDismiss: () -> Unit,
    viewModel: PlaylistViewModel = viewModel()
) {
    var checked by remember { mutableStateOf(emptySet<Long>()) }
    var creating by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column {
                TextButton(onClick = { creating = true }) { Text("+ New playlist") }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(viewModel.playlists.sortedBy { it.id != 1L }) { playlist ->
                        // Already in this playlist: ticked and locked
                        val inPlaylist = viewModel.songIds(playlist.id).toHashSet()
                        val present = songIds.all { it in inPlaylist }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = present || playlist.id in checked,
                                enabled = !present,
                                onCheckedChange = {
                                    checked = if (it) checked + playlist.id else checked - playlist.id
                                }
                            )
                            Text(playlist.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = checked.isNotEmpty(), onClick = {
                viewModel.addAll(songIds, checked)
                onDismiss()
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (creating) {
        NameDialog("New playlist", "", { name ->
            viewModel.create(name) { id -> checked = checked + id }
        }) { creating = false }
    }
}