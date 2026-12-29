package com.example.larpmusicplayer.ui.queue

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.components.LoopButton
import com.example.larpmusicplayer.ui.components.ShuffleButton
import com.example.larpmusicplayer.ui.components.SongItem
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun QueueScreen(
    player: PlayerState,
    songs: List<Song>,
    onMoreClick: (Song) -> Unit,
    onBack: () -> Unit
) {
    val songsById = remember(songs) { songs.associateBy { it.uri.toString() } }
    // Local copy, reordered live while dragging
    val rows = remember { player.queue.toMutableStateList() }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<String>()) }

    // Opens on the current song
    val listState = rememberLazyListState(player.currentIndex)
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        rows.add(to.index, rows.removeAt(from.index))
    }

    var shownShuffle by remember { mutableStateOf(player.isShuffled) }
    LaunchedEffect(player.queue, player.isShuffled) {
        rows.clear()
        rows.addAll(player.queue)
        // Shuffle turned on or off: back to the current song
        if (shownShuffle != player.isShuffled) {
            shownShuffle = player.isShuffled
            listState.requestScrollToItem(player.currentIndex)
        }
    }

    val scope = rememberCoroutineScope()
    // True once about 20 songs have been scrolled past
    val showScrollTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 20 }
    }

    fun onDropped(id: String) {
        val to = rows.indexOfFirst { it.mediaId == id }
        if (to < 0) return
        if (id in selected && selected.size > 1) {
            // Gathers all selected songs where the dragged one was dropped
            val group = rows.filter { it.mediaId in selected }
            val others = rows.filterNot { it.mediaId in selected }.toMutableList()
            others.addAll(rows.take(to).count { it.mediaId !in selected }, group)
            player.setOrder(others)
        } else {
            val from = player.queue.indexOfFirst { it.mediaId == id }
            if (from >= 0 && from != to) player.move(from, to)
        }
    }

    BackHandler(onBack = onBack)

    Scaffold { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            Text(
                text = "Song Queue",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
            )
            val position = if (player.queue.isEmpty()) 0 else player.currentIndex + 1
            Text("$position/${player.queue.size}", modifier = Modifier.padding(start = 16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected.isNotEmpty()) {
                    TextButton(onClick = {
                        player.remove(selected)
                        selected = emptySet()
                    }) { Text("Remove (${selected.size})") }
                }
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                ShuffleButton(player)
                LoopButton(player)
                IconButton(onClick = {
                    selecting = !selecting
                    selected = emptySet()
                }) {
                    Icon(
                        Icons.Default.Checklist,
                        contentDescription = "Select",
                        tint = if (selecting) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                IconButton(onClick = {
                    player.clear()
                    selected = emptySet()
                }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Empty queue")
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // Leaves room so the button never hides the last song
                    contentPadding = PaddingValues(bottom = 64.dp)
                ) {
                    items(rows, key = { it.mediaId }) { item ->
                        val id = item.mediaId
                        val song = songsById[id]
                        ReorderableItem(reorderState, key = id) {
                            fun toggle() {
                                selected = if (id in selected) selected - id else selected + id
                            }
                            val isCurrent = player.queue.getOrNull(player.currentIndex)?.mediaId == id
                            val background = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(background)
                                    // Long press to drag, so that swiping still scrolls
                                    .longPressDraggableHandle(onDragStopped = { onDropped(id) })
                                    .clickable {
                                        if (selecting) toggle()
                                        else player.playAt(player.queue.indexOfFirst { it.mediaId == id })
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selecting) {
                                    Checkbox(checked = id in selected, onCheckedChange = { toggle() })
                                }
                                if (song != null) {
                                    SongItem(song = song, onMoreClick = { onMoreClick(song) })
                                } else {
                                    // The song is not in the loaded list: show its title only
                                    Text(
                                        text = item.mediaMetadata.title?.toString().orEmpty(),
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (showScrollTop) {
                    SmallFloatingActionButton(
                        onClick = { scope.launch { listState.scrollToItem(0) } },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                    }
                }
            }
        }
    }
}