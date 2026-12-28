package com.example.ssphmusicplayer.ui.components

import android.content.Context
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ssphmusicplayer.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Reusable row for every song list (all songs, artist, album, playlist)
@Composable
fun SongItem(song: Song, onMoreClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // The cover is loaded only when the row is displayed
    val cover by produceState<ImageBitmap?>(null, song.uri) {
        value = withContext(Dispatchers.IO) { loadCover(context, song.uri) }
    }

    val date = SimpleDateFormat("MM-yyyy", Locale.US).format(Date(song.dateModified * 1000))

    ListItem(
        modifier = modifier,
        leadingContent = {
            Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                val image = cover
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.MusicNote, contentDescription = null)
                }
            }
        },
        headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text("${song.artist} • ${song.album} • $date", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options")
            }
        }
    )
}

// Keeps the last covers in memory, for smooth scrolling
private val coverCache = LruCache<Uri, ImageBitmap>(100)

private fun loadCover(context: Context, uri: Uri): ImageBitmap? =
    coverCache.get(uri) ?: try {
        context.contentResolver.loadThumbnail(uri, Size(160, 160), null)
            .asImageBitmap()
            .also { coverCache.put(uri, it) }
    } catch (e: Exception) {
        null // no cover
    }