package com.example.larpmusicplayer.ui.artists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.Artist
import com.example.larpmusicplayer.model.ArtistSort
import com.example.larpmusicplayer.ui.components.SongCover

@Composable
fun ArtistsTab(
    artists: List<Artist>, // already sorted
    sort: ArtistSort,
    onSortSelected: (ArtistSort) -> Unit,
    onOpen: (Artist) -> Unit,
    listState: LazyListState
) {
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (artists.size == 1) "1 artist" else "${artists.size} artists",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            Box {
                TextButton(onClick = { menuOpen = true }) { Text("Sort: ${sort.label}") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    ArtistSort.entries.forEach {
                        DropdownMenuItem(text = { Text(it.label) }, onClick = {
                            menuOpen = false
                            onSortSelected(it)
                            listState.requestScrollToItem(0)
                        })
                    }
                }
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(artists, key = { it.key }) { artist ->
                val count = artist.songs.size
                ListItem(
                    leadingContent = { SongCover(artist.coverUri) },
                    headlineContent = {
                        Text(artist.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = { Text(if (count == 1) "1 song" else "$count songs") },
                    modifier = Modifier.clickable { onOpen(artist) }
                )
            }
        }
    }
}