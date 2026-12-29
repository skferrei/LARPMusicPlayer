package com.example.ssphmusicplayer.ui.main

import com.example.ssphmusicplayer.ui.playlists.PlaylistsTab
import com.example.ssphmusicplayer.ui.components.SongOptionsSheet
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ssphmusicplayer.playback.rememberPlayerState
import com.example.ssphmusicplayer.ui.components.PlayerBar
import com.example.ssphmusicplayer.model.SortOrder
import com.example.ssphmusicplayer.ui.components.SongItem
import com.example.ssphmusicplayer.ui.components.SongListHeader
import com.example.ssphmusicplayer.ui.components.formatDate
import com.example.ssphmusicplayer.ui.nowplaying.NowPlayingScreen
import com.example.ssphmusicplayer.ui.queue.QueueScreen
import com.example.ssphmusicplayer.ui.settings.SettingsScreen
import com.example.ssphmusicplayer.ui.theme.SSPHMusicPlayerTheme
import kotlinx.coroutines.launch

private val tabTitles = listOf("All Songs", "Playlists", "Artists", "Albums", "Files")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    openNowPlaying: Boolean = false,
    onNowPlayingOpened: () -> Unit = {},
    viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
) {
    // UI-only state: selected tab and settings page
    val player = rememberPlayerState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // True once about 20 songs have been scrolled past
    val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex >= 20 } }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    var openPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Song whose options sheet is open
    var optionsId by rememberSaveable { mutableStateOf<String?>(null) }
    val optionsSheet: @Composable () -> Unit = {
        viewModel.songs?.find { it.uri.toString() == optionsId }?.let { song ->
            SongOptionsSheet(
                song = song,
                player = player,
                fromPlaylistId = openPlaylistId.takeIf { selectedTab == 1 && !showQueue },
                onHide = { viewModel.setHidden(song, true) },
                onDeleted = viewModel::loadSongs,
                onDismiss = { optionsId = null }
            )
        }
    }

    // From the notification: Back will then lead to All Songs
    LaunchedEffect(openNowPlaying) {
        if (openNowPlaying) {
            selectedTab = 0
            showSettings = false
            showQueue = false
            showNowPlaying = true
            onNowPlayingOpened()
        }
    }

    // Permission needed to read the system audio index
    val permission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasPermission by remember {
        mutableStateOf(context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(permission)
    }

    // Load at startup and each time the settings page is closed
    LaunchedEffect(showSettings, hasPermission) {
        if (!showSettings && hasPermission) viewModel.loadSongs()
    }

    if (showSettings) {
        SettingsScreen(
            hiddenSongs = viewModel.hiddenSongs,
            onUnhide = { viewModel.setHidden(it, false) },
            onResetPlayCounts = viewModel::resetPlayCounts,
            onBack = { showSettings = false }
        )
        return
    }

    if (showQueue) {
        QueueScreen(
            player = player,
            songs = viewModel.songs.orEmpty(),
            onMoreClick = { optionsId = it.uri.toString() },
            onBack = { showQueue = false }
        )
        optionsSheet()
        return
    }

    // Checked after the queue, so leaving the queue comes back here
    if (showNowPlaying) {
        NowPlayingScreen(
            player = player,
            onBack = { showNowPlaying = false },
            onQueueClick = { showQueue = true }
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                MusicTopBar(onSettingsClick = { showSettings = true })
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 8.dp
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }
            }
        },
        bottomBar = { PlayerBar(
            player,
            onClick = { showNowPlaying = true },
            onQueueClick = { showQueue = true }
        ) }
    ) { innerPadding ->
        // Placeholder tab content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            val list = viewModel.sortedSongs
            when {
                selectedTab > 1 -> Text(tabTitles[selectedTab])
                !hasPermission -> TextButton(onClick = { permissionLauncher.launch(permission) }) {
                    Text("Allow access to audio files")
                }
                list == null -> Text("Scanning...")
                selectedTab == 1 -> PlaylistsTab(
                    songs = viewModel.visibleSongs.orEmpty(),
                    openId = openPlaylistId,
                    onOpen = { openPlaylistId = it },
                    onPlay = player::playQueue,
                    onShuffle = { if (it.isNotEmpty()) player.playQueue(it.shuffled(), 0) },
                    onMoreClick = { optionsId = it.uri.toString() }
                )
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    val order = viewModel.sortOrder
                    SongListHeader(
                        count = list.size,
                        sortOrder = order,
                        onSortSelected = {
                            viewModel.sortOrder = it
                            listState.requestScrollToItem(0) // back to the top
                        },
                        onShuffleClick = {
                            val shuffled = viewModel.shuffledSongs()
                            if (shuffled.isNotEmpty()) player.playQueue(shuffled, 0)
                        }
                    )
                    // Pull down at the top of the list to refresh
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
                            if (list.isEmpty()) item { Text("No songs found") }
                            items(list, key = { it.uri.toString() }) { song ->
                                val byDate = order == SortOrder.NEWEST || order == SortOrder.OLDEST
                                SongItem(
                                    song = song,
                                    onMoreClick = { optionsId = song.uri.toString() },
                                    modifier = Modifier.clickable {
                                        player.playQueue(list, list.indexOf(song))
                                    },
                                    trailingText = when {
                                        byDate -> formatDate(song.dateModified)
                                        order == SortOrder.PLAYS ->
                                            "${viewModel.playCounts[song.uri.toString()] ?: 0} plays"
                                        else -> null
                                    }
                                )
                            }
                        }
                        if (showScrollTop) {
                            SmallFloatingActionButton(
                                onClick = { scope.launch { listState.scrollToItem(0) } },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                            }
                        }
                    }
                }
            }
        }
    }
    optionsSheet()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicTopBar(onSettingsClick: () -> Unit) {
    TopAppBar(
        title = { Text("SSPH Music Player", maxLines = 1) },
        actions = {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
            IconButton(onClick = { /* TODO: themes */ }) {
                Icon(Icons.Default.Palette, contentDescription = "Themes")
            }
            IconButton(onClick = { /* TODO: search */ }) {
                Icon(Icons.Default.Search, contentDescription = "Search")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    SSPHMusicPlayerTheme {
        MainScreen()
    }
}