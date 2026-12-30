package com.example.larpmusicplayer.ui.groups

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.SongGroup
import com.example.larpmusicplayer.model.GroupField
import com.example.larpmusicplayer.model.Sort
import com.example.larpmusicplayer.ui.components.AlphabetIndex
import com.example.larpmusicplayer.ui.components.SortButton
import com.example.larpmusicplayer.ui.components.SongCover

@Composable
fun GroupsTab(
    groups: List<SongGroup>, // already sorted
    noun: String, // "artist" or "album"
    sort: Sort<GroupField>,
    onSortSelected: (Sort<GroupField>) -> Unit,
    onOpen: (SongGroup) -> Unit,
    onMoreClick: (SongGroup) -> Unit,
    listState: LazyListState
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (groups.size == 1) "1 $noun" else "${groups.size} ${noun}s",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            SortButton(GroupField.entries, sort, onSelected = {
                onSortSelected(it)
                listState.requestScrollToItem(0)
            })
        }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(groups, key = { it.key }) { group ->
                    val count = group.songs.size
                    ListItem(
                        leadingContent = { SongCover(group.coverUri) },
                        headlineContent = {
                            Text(group.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        supportingContent = { Text(if (count == 1) "1 song" else "$count songs") },
                        trailingContent = {
                            IconButton(onClick = { onMoreClick(group) }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options")
                            }
                        },
                        modifier = Modifier.clickable { onOpen(group) }
                    )
                }
            }
            if (sort.field == GroupField.NAME) {
                val names = remember(groups) { groups.map { it.name } }
                AlphabetIndex(names, sort.reversed, listState, endPadding = 56.dp)
            }
        }
    }
}