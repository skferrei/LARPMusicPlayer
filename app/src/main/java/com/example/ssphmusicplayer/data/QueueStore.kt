package com.example.ssphmusicplayer.data

import android.content.Context
import android.util.AtomicFile
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

// Keeps the queue and the playback position between app launches
class QueueStore(context: Context) {
    private val prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
    private val queueFile = AtomicFile(File(context.filesDir, "queue.json"))
    private val orderFile = AtomicFile(File(context.filesDir, "original_order.json"))

    val index get() = prefs.getInt("index", 0)
    val position get() = prefs.getLong("position", 0L)
    val repeatMode get() = prefs.getInt("repeat", 0)

    var isShuffled
        get() = prefs.getBoolean("shuffled", false)
        set(value) = prefs.edit().putBoolean("shuffled", value).apply()

    fun savePosition(index: Int, position: Long, repeatMode: Int) {
        prefs.edit()
            .putInt("index", index)
            .putLong("position", position)
            .putInt("repeat", repeatMode)
            .apply()
    }

    fun saveQueue(items: List<MediaItem>) = write(queueFile) {
        JSONArray(items.map {
            JSONObject()
                .put("id", it.mediaId)
                .put("title", it.mediaMetadata.title?.toString())
                .put("artist", it.mediaMetadata.artist?.toString())
                .put("album", it.mediaMetadata.albumTitle?.toString())
        }).toString()
    }

    fun loadQueue(): List<MediaItem> {
        val array = read(queueFile)
        return List(array.length()) {
            val song = array.getJSONObject(it)
            val id = song.getString("id") // the song uri
            MediaItem.Builder()
                .setMediaId(id)
                .setUri(id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.optString("title"))
                        .setArtist(song.optString("artist"))
                        .setAlbumTitle(song.optString("album"))
                        .build()
                )
                .build()
        }
    }

    // Order of the queue before any shuffle
    fun saveOriginalOrder(ids: List<String>) = write(orderFile) { JSONArray(ids).toString() }

    fun loadOriginalOrder(): List<String> {
        val array = read(orderFile)
        return List(array.length()) { array.getString(it) }
    }

    // Written in the background, one after the other, and never half-written
    private fun write(file: AtomicFile, content: () -> String) {
        writer.execute {
            val bytes = content().toByteArray()
            val stream = file.startWrite()
            try {
                stream.write(bytes)
                file.finishWrite(stream)
            } catch (e: Exception) {
                file.failWrite(stream)
            }
        }
    }

    private fun read(file: AtomicFile): JSONArray = try {
        JSONArray(String(file.readFully()))
    } catch (e: Exception) {
        JSONArray() // nothing saved yet
    }

    private companion object {
        val writer = Executors.newSingleThreadExecutor()
    }
}