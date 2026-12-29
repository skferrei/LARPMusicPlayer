package com.example.larpmusicplayer.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.example.larpmusicplayer.model.DEFAULT_SORT
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.model.SongGroup
import com.example.larpmusicplayer.playback.PlayerState
import com.example.larpmusicplayer.ui.components.PlayerBar
import com.example.larpmusicplayer.ui.components.SongList
import com.example.larpmusicplayer.ui.main.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    group: SongGroup?, // null if it has no visible songs
    hiddenField: SongField, // sort that makes no sense on this page
    viewModel: MainViewModel,
    player: PlayerState,
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onQueueClick: () -> Unit,
    onMoreClick: (Song) -> Unit
) {
    // Starts at the default each time a page is opened
    var order by rememberSaveable { mutableStateOf(DEFAULT_SORT) }

    BackHandler(onBack = onBack)

    // Leaves the page when the last song was hidden or deleted
    val gone = viewModel.songs != null && group == null
    LaunchedEffect(gone) { if (gone) onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(group?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = { PlayerBar(player, onNowPlayingClick, onQueueClick) }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            if (group == null) {
                Text("Scanning...")
            } else {
                val counts = viewModel.playCounts
                val songs = remember(group, order, counts) {
                    viewModel.sorted(group.songs, order)
                }
                SongList(
                    songs = songs,
                    sortOrder = order,
                    sortFields = SongField.entries - hiddenField,
                    onSortSelected = { order = it },
                    playCounts = counts,
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    onPlay = player::playQueue,
                    onMoreClick = onMoreClick
                )
            }
        }
    }
}