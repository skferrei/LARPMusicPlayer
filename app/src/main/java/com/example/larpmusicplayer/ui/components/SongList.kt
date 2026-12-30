package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.model.Sort
import com.example.larpmusicplayer.model.SortKind
import kotlinx.coroutines.launch

// Header + song rows + pull to refresh + back to top (All Songs and artist page)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongList(
    songs: List<Song>, // already sorted
    sortOrder: Sort<SongField>,
    onSortSelected: (Sort<SongField>) -> Unit,
    playCounts: Map<String, Int>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onMoreClick: (Song) -> Unit,
    sortFields: List<SongField> = SongField.entries,
    listState: LazyListState = rememberLazyListState()
) {
    val scope = rememberCoroutineScope()
    // True once about 20 songs have been scrolled past
    val showScrollTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 20 }
    }

    Column(Modifier.fillMaxSize()) {
        SongListHeader(
            count = songs.size,
            sortOrder = sortOrder,
            fields = sortFields,
            onSortSelected = {
                onSortSelected(it)
                listState.requestScrollToItem(0)
            },
            onShuffleClick = { if (songs.isNotEmpty()) onPlay(songs.shuffled(), 0) }
        )
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                // Leaves room so the button never hides the last song
                contentPadding = PaddingValues(bottom = 64.dp)
            ) {
                if (songs.isEmpty()) item { Text("No songs found") }
                items(songs, key = { it.uri.toString() }) { song ->
                    SongItem(
                        song = song,
                        onMoreClick = { onMoreClick(song) },
                        modifier = Modifier.clickable { onPlay(songs, songs.indexOf(song)) },
                        trailingText = when (sortOrder.field) {
                            SongField.DATE -> formatDate(song.dateModified)
                            SongField.PLAYS -> "${playCounts[song.uri.toString()] ?: 0} plays"
                            else -> null
                        }
                    )
                }
            }
            // Only when sorted by name, artist or album
            if (sortOrder.field.kind == SortKind.TEXT) {
                val names = remember(songs, sortOrder.field) {
                    songs.map {
                        when (sortOrder.field) {
                            SongField.ARTIST -> it.artist
                            SongField.ALBUM -> it.album
                            else -> it.title
                        }
                    }
                }
                AlphabetIndex(names, sortOrder.reversed, listState, endPadding = 40.dp)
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