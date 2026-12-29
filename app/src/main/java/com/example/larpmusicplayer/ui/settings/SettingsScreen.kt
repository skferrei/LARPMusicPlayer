package com.example.larpmusicplayer.ui.settings

import com.example.larpmusicplayer.model.Song
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    hiddenSongs: List<Song>,
    onUnhide: (Song) -> Unit,
    onResetPlayCounts: () -> Unit,
    onBack: () -> Unit
) {
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val resolver = LocalContext.current.contentResolver

    // Android stores the granted folders for us, even after a restart
    fun loadFolders(): List<Uri> =
        resolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri }

    var folders by remember { mutableStateOf(loadFolders()) }
    var showDialog by rememberSaveable { mutableStateOf(false) }

    var confirmReset by rememberSaveable { mutableStateOf(false) }

    // System folder picker (internal storage and SD card)
    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            folders = loadFolders()
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            ListItem(
                headlineContent = { Text("Define available folders to scan") },
                supportingContent = { Text("${folders.size} folder(s) selected") },
                modifier = Modifier.clickable { showDialog = true }
            )
            ListItem(
                headlineContent = { Text("Hidden songs") },
                supportingContent = { Text("${hiddenSongs.size} song(s) hidden") },
                modifier = Modifier.clickable { showHidden = true }
            )
            ListItem(
                headlineContent = { Text("Reset play counts") },
                supportingContent = { Text("Set every song back to 0 plays") },
                modifier = Modifier.clickable { confirmReset = true }
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all play counts?") },
            text = { Text("Every song will go back to 0 plays. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetPlayCounts()
                    confirmReset = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }

    if (showHidden) {
        AlertDialog(
            onDismissRequest = { showHidden = false },
            title = { Text("Hidden songs") },
            text = {
                LazyColumn {
                    items(hiddenSongs) { song ->
                        ListItem(
                            headlineContent = { Text(song.title) },
                            supportingContent = { Text(song.artist) },
                            trailingContent = {
                                TextButton(onClick = { onUnhide(song) }) { Text("Unhide") }
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHidden = false }) { Text("Close") } }
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Folders to scan") },
            text = {
                if (folders.isEmpty()) {
                    Text("No folder selected")
                } else {
                    LazyColumn {
                        items(folders) { uri ->
                            ListItem(
                                // Shown as "primary:Music" or "1A2B-3C4D:Music" (SD card)
                                headlineContent = { Text(DocumentsContract.getTreeDocumentId(uri)) },
                                trailingContent = {
                                    IconButton(onClick = {
                                        resolver.releasePersistableUriPermission(
                                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                        folders = loadFolders()
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove")
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderPicker.launch(null) }) { Text("Add folder") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Close") }
            }
        )
    }
}