package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.model.Sort

@Composable
fun SongListHeader(
    count: Int,
    sortOrder: Sort<SongField>,
    onSortSelected: (Sort<SongField>) -> Unit,
    fields: List<SongField>,
    onShuffleClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (count == 1) "1 song" else "$count songs",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onShuffleClick) {
            Icon(Icons.Default.Shuffle, contentDescription = "Random play")
        }
        SortButton(fields, sortOrder, onSortSelected)
    }
}