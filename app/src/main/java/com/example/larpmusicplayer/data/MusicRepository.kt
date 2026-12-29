package com.example.larpmusicplayer.data

import android.content.Context
import com.example.larpmusicplayer.model.Song

// Single entry point to the music data (Room will be added behind it)
class MusicRepository(private val context: Context) {
    suspend fun getSongs(): List<Song> = scanSongs(context)

    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    // Uris of the hidden songs
    var hiddenIds: Set<String>
        get() = prefs.getStringSet("hidden", emptySet()).orEmpty().toSet()
        set(value) = prefs.edit().putStringSet("hidden", value).apply()

    val sorts = SortStore(context)

    private val playCountStore = PlayCountStore(context)
    val playCounts = playCountStore.counts

    fun resetPlayCounts() = playCountStore.reset()
}