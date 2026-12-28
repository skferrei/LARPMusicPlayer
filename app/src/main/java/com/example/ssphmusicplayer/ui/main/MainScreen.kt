package com.example.ssphmusicplayer.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ssphmusicplayer.ui.components.SongItem
import com.example.ssphmusicplayer.ui.settings.SettingsScreen
import com.example.ssphmusicplayer.ui.theme.SSPHMusicPlayerTheme
import kotlinx.coroutines.launch

private val tabTitles = listOf("All Songs", "Playlists", "Artists", "Albums", "Files")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    // UI-only state: selected tab and settings page
    val player = rememberPlayerState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current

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
        SettingsScreen(onBack = { showSettings = false })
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
        bottomBar = { PlayerBar(player) }
    ) { innerPadding ->
        // Placeholder tab content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            val list = viewModel.songs
            when {
                selectedTab != 0 -> Text(tabTitles[selectedTab])
                !hasPermission -> TextButton(onClick = { permissionLauncher.launch(permission) }) {
                    Text("Allow access to audio files")
                }
                list == null -> Text("Scanning...")
                // Pull down at the top of the list to refresh
                else -> PullToRefreshBox(
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (list.isEmpty()) item { Text("No songs found") }
                        items(list, key = { it.uri.toString() }) { song ->
                            SongItem(
                                song = song,
                                onMoreClick = { /* TODO: song options */ },
                                modifier = Modifier.clickable { player.play(song) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicTopBar(onSettingsClick: () -> Unit) {
    TopAppBar(
        title = { Text("SSPH", maxLines = 1) },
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