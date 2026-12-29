package com.example.ssphmusicplayer.data

import android.content.Context
import com.example.ssphmusicplayer.model.Song

// Single entry point to the music data (Room will be added behind it)
class MusicRepository(private val context: Context) {
    suspend fun getSongs(): List<Song> = scanSongs(context)

    val playCounts = PlayCountStore(context).counts
}