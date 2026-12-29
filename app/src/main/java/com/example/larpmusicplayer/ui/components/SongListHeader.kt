package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.larpmusicplayer.model.SortOrder

@Composable
fun SongListHeader(
    count: Int,
    sortOrder: SortOrder,
    options: List<SortOrder> = SortOrder.entries,
    onSortSelected: (SortOrder) -> Unit,
    onShuffleClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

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
        Box {
            TextButton(onClick = { expanded = true }) { Text("Sort: ${sortOrder.label}") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { order ->
                    DropdownMenuItem(
                        text = { Text(order.label) },
                        onClick = {
                            expanded = false
                            onSortSelected(order)
                        }
                    )
                }
            }
        }
    }
}