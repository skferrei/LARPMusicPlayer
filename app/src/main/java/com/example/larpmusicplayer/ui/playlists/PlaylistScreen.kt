package com.example.larpmusicplayer.ui.playlists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.components.PlayerBar
import com.example.larpmusicplayer.ui.components.SongItem
import com.example.larpmusicplayer.ui.main.MainViewModel
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    playlistId: Long,
    viewModel: MainViewModel,
    player: PlayerState,
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onQueueClick: () -> Unit,
    onMoreClick: (Song) -> Unit,
    playlists: PlaylistViewModel = viewModel()
) {
    val name = playlists.playlists.find { it.id == playlistId }?.name.orEmpty()
    // Hidden or missing songs are left out
    val songsById = remember(viewModel.visibleSongs) {
        viewModel.visibleSongs.orEmpty().associateBy { it.uri.toString() }
    }
    val songs = remember(songsById, playlists.entries) {
        playlists.songIds(playlistId).mapNotNull { songsById[it] }
    }

    // Local copy, reordered live while dragging
    val rows = remember { songs.toMutableStateList() }
    LaunchedEffect(songs) {
        rows.clear()
        rows.addAll(songs)
    }

    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        rows.add(to.index, rows.removeAt(from.index))
    }
    val scope = rememberCoroutineScope()
    // True once about 20 songs have been scrolled past
    val showScrollTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 20 }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = { PlayerBar(player, onNowPlayingClick, onQueueClick) }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (rows.size == 1) "1 song" else "${rows.size} songs",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (rows.isNotEmpty()) player.playQueue(rows.shuffled(), 0)
                }) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Random play")
                }
            }
            PullToRefreshBox(
                isRefreshing = viewModel.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // Leaves room so the button never hides the last song
                    contentPadding = PaddingValues(bottom = 64.dp)
                ) {
                    if (rows.isEmpty()) item { Text("No songs found") }
                    items(rows, key = { it.uri.toString() }) { song ->
                        ReorderableItem(reorderState, key = song.uri.toString()) {
                            SongItem(
                                song = song,
                                onMoreClick = { onMoreClick(song) },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    // Long press to drag, so that swiping still scrolls
                                    .longPressDraggableHandle(onDragStopped = {
                                        playlists.reorder(playlistId, rows.map { it.uri.toString() })
                                    })
                                    .clickable { player.playQueue(rows.toList(), rows.indexOf(song)) }
                            )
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