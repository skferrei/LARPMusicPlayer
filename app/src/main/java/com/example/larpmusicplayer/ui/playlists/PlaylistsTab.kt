package com.example.larpmusicplayer.ui.playlists

import com.example.larpmusicplayer.model.reversedIf
import com.example.larpmusicplayer.ui.components.SortButton
import com.example.larpmusicplayer.ui.components.AlphabetIndex
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import com.example.larpmusicplayer.data.FAVORITES_ID
import com.example.larpmusicplayer.data.Playlist
import com.example.larpmusicplayer.model.PlaylistField
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.ui.components.SongItem

@Composable
fun PlaylistsTab(
    songs: List<Song>, // visible songs only, so hidden ones are left out
    openId: Long?,
    onOpen: (Long?) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onMoreClick: (Song) -> Unit,
    viewModel: PlaylistViewModel = viewModel()
) {
    val songsById = remember(songs) { songs.associateBy { it.uri.toString() } }
    fun songsOf(id: Long) = viewModel.songIds(id).mapNotNull { songsById[it] }

    val sort = viewModel.sort
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }

    val open = viewModel.playlists.find { it.id == openId }
    if (open != null) {
        val list = songsOf(open.id)
        BackHandler { onOpen(null) }
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onOpen(null) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("${open.name} (${list.size})", Modifier.weight(1f))
                IconButton(onClick = { onShuffle(list) }) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Random play")
                }
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.uri.toString() }) { song ->
                    SongItem(
                        song = song,
                        onMoreClick = { onMoreClick(song) },
                        modifier = Modifier.clickable { onPlay(list, list.indexOf(song)) }
                    )
                }
            }
        }
        return
    }

    val byName = compareBy<Playlist, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
    val main = when (sort.field) {
        PlaylistField.NAME -> byName
        PlaylistField.SONGS -> compareByDescending<Playlist> { songsOf(it.id).size }
        PlaylistField.CREATED -> compareByDescending<Playlist> { it.createdAt }
    }
    val sorted = viewModel.playlists.sortedWith(
        // Favorites is always first
        compareBy<Playlist> { it.id != FAVORITES_ID }
            .then(main.reversedIf(sort.reversed))
            .then(byName)
    )

    val listState = rememberLazyListState()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${sorted.size} playlist(s)", Modifier.weight(1f))
            IconButton(onClick = { creating = true }) {
                Icon(Icons.Default.Add, contentDescription = "New playlist")
            }
            SortButton(PlaylistField.entries, sort, onSelected = { viewModel.sort = it })
        }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(sorted, key = { it.id }) { playlist ->
                    ListItem(
                        headlineContent = { Text(playlist.name) },
                        supportingContent = { Text("${songsOf(playlist.id).size} song(s)") },
                        modifier = Modifier.clickable { onOpen(playlist.id) },
                        trailingContent = {
                            if (playlist.id != FAVORITES_ID) Row {
                                IconButton(onClick = { renaming = playlist }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename")
                                }
                                IconButton(onClick = { deleting = playlist }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    )
                }
            }
            if (sort.field == PlaylistField.NAME) {
                // Favorites is pinned at the top, so it is not indexed
                val names = sorted.map { if (it.id == FAVORITES_ID) null else it.name }
                AlphabetIndex(names, sort.reversed, listState, endPadding = 104.dp)
            }
        }
    }

    if (creating) NameDialog("New playlist", "", { viewModel.create(it) }) { creating = false }
    renaming?.let { playlist ->
        NameDialog("Rename playlist", playlist.name, { viewModel.rename(playlist.id, it) }) {
            renaming = null
        }
    }
    deleting?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${playlist.name}\"?") },
            text = { Text("The songs stay on your device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(playlist.id)
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}