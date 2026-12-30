package com.example.larpmusicplayer.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.larpmusicplayer.model.DEFAULT_SORT
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.ui.components.GroupOptionsSheet
import com.example.larpmusicplayer.model.albumKey
import com.example.larpmusicplayer.model.artistKey
import com.example.larpmusicplayer.playback.rememberPlayerState
import com.example.larpmusicplayer.ui.components.PlayerBar
import com.example.larpmusicplayer.ui.components.SongList
import com.example.larpmusicplayer.ui.components.SongOptionsSheet
import com.example.larpmusicplayer.ui.groups.GroupScreen
import com.example.larpmusicplayer.ui.groups.GroupsTab
import com.example.larpmusicplayer.ui.nowplaying.NowPlayingScreen
import com.example.larpmusicplayer.ui.playlists.PlaylistScreen
import com.example.larpmusicplayer.ui.playlists.PlaylistsTab
import com.example.larpmusicplayer.ui.queue.QueueScreen
import com.example.larpmusicplayer.ui.search.SearchScreen
import com.example.larpmusicplayer.ui.settings.SettingsScreen
import com.example.larpmusicplayer.ui.theme.LARPMusicPlayerTheme
import kotlinx.coroutines.launch

private val tabTitles = listOf("All Songs", "Playlists", "Artists", "Albums", "Files")

private const val QUEUE = "queue"
private const val NOW_PLAYING = "nowPlaying"
private const val SEARCH = "search"
private const val ARTIST = "artist:" // followed by the artist key
private const val ALBUM = "album:" // followed by the album key
private const val PLAYLIST = "playlist:" // followed by the playlist id

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    openNowPlaying: Boolean = false,
    onNowPlayingOpened: () -> Unit = {},
    viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
) {
    val player = rememberPlayerState()
    val context = LocalContext.current
    val pagerState = rememberPagerState { tabTitles.size }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val artistListState = rememberLazyListState()
    val albumListState = rememberLazyListState()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    // Pages opened above the tabs, the last one is displayed
    var pages by rememberSaveable { mutableStateOf(listOf<String>()) }
    // Keeps the scroll position of the pages underneath
    val stateHolder = rememberSaveableStateHolder()
    fun stateKey(index: Int) = "$index:${pages[index]}"
    fun openPage(page: String) {
        if (pages.lastOrNull() != page) pages = pages + page
    }
    fun closePage() {
        if (pages.isEmpty()) return
        stateHolder.removeState(stateKey(pages.lastIndex))
        pages = pages.dropLast(1)
    }
    val page = pages.lastOrNull()

    // Song whose options sheet is open
    var optionsId by rememberSaveable { mutableStateOf<String?>(null) }

    // Artist or album whose options sheet is open (same format as the pages)
    var groupOptions by rememberSaveable { mutableStateOf<String?>(null) }

    // From the notification: Back will then lead to All Songs
    LaunchedEffect(openNowPlaying) {
        if (openNowPlaying) {
            pagerState.requestScrollToPage(0)
            showSettings = false
            while (pages.isNotEmpty()) closePage()
            openPage(NOW_PLAYING)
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

    stateHolder.SaveableStateProvider(if (page == null) "main" else stateKey(pages.lastIndex)) {
        when {
            page == QUEUE -> QueueScreen(
                player = player,
                songs = viewModel.songs.orEmpty(),
                onMoreClick = { optionsId = it.uri.toString() },
                onBack = { closePage() }
            )
            page == NOW_PLAYING -> {
                val song = viewModel.songs?.find { it.uri.toString() == player.currentId }
                // Null if the group does not exist (ex: all its songs are hidden)
                val artistKey = song?.artistKey?.takeIf { key -> viewModel.artists.any { it.key == key } }
                val albumKey = song?.albumKey?.takeIf { key -> viewModel.albums.any { it.key == key } }
                NowPlayingScreen(
                    player = player,
                    onBack = { closePage() },
                    onQueueClick = { openPage(QUEUE) },
                    onArtistClick = artistKey?.let { { openPage(ARTIST + it) } },
                    onAlbumClick = albumKey?.let { { openPage(ALBUM + it) } }
                )
            }
            page == SEARCH -> SearchScreen(
                viewModel = viewModel,
                player = player,
                onBack = { closePage() },
                onNowPlayingClick = { openPage(NOW_PLAYING) },
                onQueueClick = { openPage(QUEUE) },
                onMoreClick = { optionsId = it.uri.toString() }
            )
            page != null && page.startsWith(PLAYLIST) -> PlaylistScreen(
                playlistId = page.removePrefix(PLAYLIST).toLong(),
                viewModel = viewModel,
                player = player,
                onBack = { closePage() },
                onNowPlayingClick = { openPage(NOW_PLAYING) },
                onQueueClick = { openPage(QUEUE) },
                onMoreClick = { optionsId = it.uri.toString() }
            )
            page != null -> {
                val isAlbum = page.startsWith(ALBUM)
                GroupScreen(
                    group = if (isAlbum) {
                        viewModel.albums.find { it.key == page.removePrefix(ALBUM) }
                    } else {
                        viewModel.artists.find { it.key == page.removePrefix(ARTIST) }
                    },
                    hiddenField = if (isAlbum) SongField.ALBUM else SongField.ARTIST,
                    viewModel = viewModel,
                    player = player,
                    onBack = { closePage() },
                    onNowPlayingClick = { openPage(NOW_PLAYING) },
                    onQueueClick = { openPage(QUEUE) },
                    onMoreClick = { optionsId = it.uri.toString() }
                )
            }
            else -> Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    Column {
                        MusicTopBar(
                            onSettingsClick = { showSettings = true },
                            onSearchClick = { openPage(SEARCH) }
                        )
                        PrimaryScrollableTabRow(
                            selectedTabIndex = pagerState.currentPage,
                            edgePadding = 8.dp
                        ) {
                            tabTitles.forEachIndexed { index, title ->
                                Tab(
                                    selected = pagerState.currentPage == index,
                                    onClick = {
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    },
                                    text = { Text(title) }
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    PlayerBar(
                        player,
                        onClick = { openPage(NOW_PLAYING) },
                        onQueueClick = { openPage(QUEUE) }
                    )
                }
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) { tab ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val list = viewModel.sortedSongs
                        when {
                            tab > 3 -> Text(tabTitles[tab])
                            !hasPermission -> TextButton(
                                onClick = { permissionLauncher.launch(permission) }
                            ) { Text("Allow access to audio files") }
                            list == null -> Text("Scanning...")
                            tab == 1 -> PlaylistsTab(
                                songs = viewModel.visibleSongs.orEmpty(),
                                onOpen = { openPage(PLAYLIST + it) }
                            )
                            tab == 2 -> GroupsTab(
                                groups = viewModel.sortedArtists,
                                noun = "artist",
                                sort = viewModel.artistSort,
                                onSortSelected = { viewModel.artistSort = it },
                                onOpen = { openPage(ARTIST + it.key) },
                                onMoreClick = { groupOptions = ARTIST + it.key },
                                listState = artistListState
                            )
                            tab == 3 -> GroupsTab(
                                groups = viewModel.sortedAlbums,
                                noun = "album",
                                sort = viewModel.albumSort,
                                onSortSelected = { viewModel.albumSort = it },
                                onOpen = { openPage(ALBUM + it.key) },
                                onMoreClick = { groupOptions = ALBUM + it.key },
                                listState = albumListState
                            )
                            else -> SongList(
                                songs = list,
                                sortOrder = viewModel.sortOrder,
                                onSortSelected = { viewModel.sortOrder = it },
                                playCounts = viewModel.playCounts,
                                isRefreshing = viewModel.isRefreshing,
                                onRefresh = viewModel::refresh,
                                onPlay = player::playQueue,
                                onMoreClick = { optionsId = it.uri.toString() },
                                listState = listState
                            )
                        }
                    }
                }
            }
        }
    }

    groupOptions?.let { target ->
        val group = if (target.startsWith(ALBUM)) {
            viewModel.albums.find { it.key == target.removePrefix(ALBUM) }
        } else {
            viewModel.artists.find { it.key == target.removePrefix(ARTIST) }
        }
        if (group != null) {
            GroupOptionsSheet(
                group = group,
                songs = viewModel.sorted(group.songs, DEFAULT_SORT),
                player = player,
                onDismiss = { groupOptions = null }
            )
        }
    }

    viewModel.songs?.find { it.uri.toString() == optionsId }?.let { song ->
        val artistPage = ARTIST + song.artistKey
        val albumPage = ALBUM + song.albumKey
        fun goTo(target: String): (() -> Unit)? = if (page == target) null else {
            {
                optionsId = null
                openPage(target)
            }
        }
        SongOptionsSheet(
            song = song,
            player = player,
            fromPlaylistId = page?.takeIf { it.startsWith(PLAYLIST) }?.removePrefix(PLAYLIST)?.toLong(),
            // Greyed out on the page it would open
            onGoToArtist = goTo(artistPage),
            onGoToAlbum = goTo(albumPage),
            onHide = { viewModel.setHidden(song, true) },
            onDeleted = viewModel::loadSongs,
            onDismiss = { optionsId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicTopBar(onSettingsClick: () -> Unit, onSearchClick: () -> Unit) {
    TopAppBar(
        title = { Text("LARP Music Player", maxLines = 1) },
        actions = {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
            IconButton(onClick = { /* TODO: themes */ }) {
                Icon(Icons.Default.Palette, contentDescription = "Themes")
            }
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Default.Search, contentDescription = "Search")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    LARPMusicPlayerTheme {
        MainScreen()
    }
}