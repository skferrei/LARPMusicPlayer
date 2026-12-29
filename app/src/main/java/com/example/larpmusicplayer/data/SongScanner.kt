package com.example.larpmusicplayer.data

import com.example.larpmusicplayer.model.Song
import android.content.ContentUris
import android.content.Context
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.MediaStore.Audio.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Folder(val volume: String, val path: String)

// Reads the system audio index (MediaStore): the files themselves are not opened
suspend fun scanSongs(context: Context): List<Song> = withContext(Dispatchers.IO) {
    val folders = selectedFolders(context)
    if (folders.isEmpty()) return@withContext emptyList()

    val columns = arrayOf(
        Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM, Media.DATE_MODIFIED,
        Media.VOLUME_NAME, Media.RELATIVE_PATH, Media.DURATION, Media.SIZE,
        Media.ALBUM_ARTIST
    )
    val songs = mutableListOf<Song>()
    context.contentResolver.query(Media.EXTERNAL_CONTENT_URI, columns, null, null, null)
        ?.use { cursor ->
            while (cursor.moveToNext()) {
                val volume = cursor.getString(5).orEmpty()
                val path = cursor.getString(6).orEmpty()
                val isSelected = folders.any {
                    it.volume.equals(volume, ignoreCase = true) &&
                            path.startsWith(it.path, ignoreCase = true)
                }
                if (!isSelected) continue

                songs += Song(
                    uri = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, cursor.getLong(0)),
                    title = cursor.getString(1).orEmpty(),
                    artist = cursor.getString(2).orUnknown("Unknown artist"),
                    album = cursor.getString(3).orUnknown("Unknown album"),
                    dateModified = cursor.getLong(4), // in seconds
                    durationMs = cursor.getLong(7),
                    sizeBytes = cursor.getLong(8),
                    albumArtist = cursor.getString(9).orUnknown("")
                )
            }
        }
    songs
}

// Converts "primary:Music" or "1A2B-3C4D:Music" into a MediaStore volume and path
private fun selectedFolders(context: Context): List<Folder> =
    context.contentResolver.persistedUriPermissions
        .filter { it.isReadPermission }
        .map {
            val id = DocumentsContract.getTreeDocumentId(it.uri)
            val root = id.substringBefore(':')
            var path = id.substringAfter(':', "")
            if (root == "home") path = "Documents/$path"
            val volume = if (root == "primary" || root == "home") {
                MediaStore.VOLUME_EXTERNAL_PRIMARY
            } else {
                root.lowercase()
            }
            // The trailing "/" prevents "Music" from matching "Music2"
            Folder(volume, if (path.isEmpty()) "" else path.trimEnd('/') + "/")
        }

private fun String?.orUnknown(fallback: String) =
    if (isNullOrBlank() || this == MediaStore.UNKNOWN_STRING) fallback else this