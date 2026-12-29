package com.example.larpmusicplayer.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Highlighter
import com.example.larpmusicplayer.model.SearchEntry
import com.example.larpmusicplayer.model.SearchTab
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.model.searchNormalized
import com.example.larpmusicplayer.model.searchSongs
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.components.PlayerBar
import com.example.larpmusicplayer.ui.components.SongItem
import com.example.larpmusicplayer.ui.components.formatDate
import com.example.larpmusicplayer.ui.main.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Results(val query: String, val songs: List<Song>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    player: PlayerState,
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onQueueClick: () -> Unit,
    onMoreClick: (Song) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val pagerState = rememberPagerState { SearchTab.entries.size }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    BackHandler(onBack = onBack)

    // Already sorted with the All Songs sort
    val songs = viewModel.sortedSongs
    val entries = remember(songs) { lazy { songs.orEmpty().map(::SearchEntry) } }
    val normalized = query.searchNormalized()

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(end = 12.dp)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                    SearchTab.entries.forEach {
                        Tab(
                            selected = pagerState.currentPage == it.ordinal,
                            onClick = { scope.launch { pagerState.animateScrollToPage(it.ordinal) } },
                            text = { Text(it.title) }
                        )
                    }
                }
            }
        },
        bottomBar = { PlayerBar(player, onNowPlayingClick, onQueueClick) }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            verticalAlignment = Alignment.Top
        ) { page ->
            val tab = SearchTab.entries[page]
            // Null until the first search of this tab is done
            val results by produceState<Results?>(null, entries, normalized, tab) {
                value = if (normalized.isEmpty()) null else withContext(Dispatchers.Default) {
                    Results(normalized, searchSongs(entries.value, normalized, tab) { ensureActive() })
                }
            }
            val found = results
            if (found != null && normalized.isNotEmpty()) {
                // A new query starts at the top, coming back keeps the position
                key(found.query) {
                    val counts = viewModel.playCounts
                    val highlighter = remember { Highlighter(found.query) }
                    // Only the searched fields are highlighted
                    fun match(text: String, field: SearchTab) =
                        if (tab == SearchTab.ALL || tab == field) highlighter.range(text) else null
                    LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (found.songs.isEmpty()) item { Text("No songs found") }
                        items(found.songs, key = { it.uri.toString() }) { song ->
                            SongItem(
                                song = song,
                                titleMatch = match(song.title, SearchTab.SONGS),
                                artistMatch = match(song.artist, SearchTab.ARTISTS),
                                albumMatch = match(song.album, SearchTab.ALBUMS),
                                onMoreClick = {
                                    focusManager.clearFocus()
                                    onMoreClick(song)
                                },
                                modifier = Modifier.clickable {
                                    focusManager.clearFocus()
                                    player.playQueue(listOf(song), 0)
                                },
                                trailingText = when (viewModel.sortOrder.field) {
                                    SongField.DATE -> formatDate(song.dateModified)
                                    SongField.PLAYS -> "${counts[song.uri.toString()] ?: 0} plays"
                                    else -> null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}