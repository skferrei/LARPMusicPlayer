package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.larpmusicplayer.model.Sort
import com.example.larpmusicplayer.model.SortField

// Sort button shared by all lists: each screen passes the fields it supports
@Composable
fun <F : SortField> SortButton(fields: List<F>, sort: Sort<F>, onSelected: (Sort<F>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val kind = sort.field.kind

    TextButton(onClick = { open = true }) {
        Column(horizontalAlignment = Alignment.End) {
            Text("Sort: ${sort.field.label}")
            Text(
                if (sort.reversed) kind.second else kind.first,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
    if (open) {
        SortSheet(
            fields = fields,
            sort = sort,
            onSelected = {
                open = false
                onSelected(it)
            },
            onDismiss = { open = false }
        )
    }
}

// Step 1: pick a field. Step 2: pick a direction, which applies the sort
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <F : SortField> SortSheet(
    fields: List<F>,
    sort: Sort<F>,
    onSelected: (Sort<F>) -> Unit,
    onDismiss: () -> Unit
) {
    var field by remember { mutableStateOf(sort.field) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxHeight(0.66f).verticalScroll(rememberScrollState())) {
            SectionTitle("Sort by")
            fields.forEach { Choice(it.label, it == field) { field = it } }
            HorizontalDivider()
            SectionTitle("Order")
            val current = field == sort.field
            Choice(field.kind.first, current && !sort.reversed) { onSelected(Sort(field)) }
            Choice(field.kind.second, current && sort.reversed) { onSelected(Sort(field, true)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}