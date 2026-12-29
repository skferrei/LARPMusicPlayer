package com.example.ssphmusicplayer.ui.components

import androidx.compose.ui.unit.Dp
import android.content.Context
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import com.example.ssphmusicplayer.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDate(seconds: Long): String =
    SimpleDateFormat("MM-yyyy", Locale.US).format(Date(seconds * 1000))

// Reusable row for every song list (all songs, artist, album, playlist)
@Composable
fun SongItem(
    song: Song,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
    trailingText: String? = null // shown next to the more button
) {
    val details = listOfNotNull(
        song.artist,
        song.album,
        if (showDate) formatDate(song.dateModified) else null
    ).joinToString(" • ")

    Row(
        modifier = modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(song.uri)
        Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(Icons.Default.MoreVert, contentDescription = "More options")
        }
    }
}

// Small cover, shared by song rows and the bottom bar
@Composable
fun SongCover(uri: Uri, size: Dp = 48.dp) {
    val context = LocalContext.current
    // The cover is loaded only when it is displayed
    val cover by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { loadCover(context, uri) }
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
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