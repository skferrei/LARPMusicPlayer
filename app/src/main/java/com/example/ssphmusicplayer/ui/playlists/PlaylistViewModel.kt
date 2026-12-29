package com.example.ssphmusicplayer.ui.playlists

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ssphmusicplayer.data.FAVORITES_ID
import com.example.ssphmusicplayer.data.Playlist
import com.example.ssphmusicplayer.data.PlaylistDatabase
import com.example.ssphmusicplayer.data.PlaylistSong
import kotlinx.coroutines.launch

class PlaylistViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = PlaylistDatabase.get(app).dao()

    var playlists by mutableStateOf(emptyList<Playlist>())
        private set
    var entries by mutableStateOf(emptyList<PlaylistSong>())
        private set

    init {
        // Favorites always exists (ignored if already there)
        viewModelScope.launch { dao.insert(Playlist(FAVORITES_ID, "Favorites")) }
        viewModelScope.launch { dao.playlists().collect { playlists = it } }
        viewModelScope.launch { dao.entries().collect { entries = it } }
    }

    // In the order the songs were added
    fun songIds(playlistId: Long) =
        entries.filter { it.playlistId == playlistId }.map { it.songId }

    fun create(name: String, songId: String? = null) {
        viewModelScope.launch {
            val id = dao.insert(Playlist(name = name.trim()))
            if (songId != null) dao.add(listOf(PlaylistSong(id, songId)))
        }
    }

    fun add(songId: String, playlistIds: Collection<Long>) {
        viewModelScope.launch { dao.add(playlistIds.map { PlaylistSong(it, songId) }) }
    }

    fun toggleFavorite(songId: String) {
        if (songId in songIds(FAVORITES_ID)) remove(FAVORITES_ID, songId)
        else add(songId, listOf(FAVORITES_ID))
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { dao.rename(id, name.trim()) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { dao.delete(id) }
    }

    fun remove(playlistId: Long, songId: String) {
        viewModelScope.launch { dao.remove(playlistId, songId) }
    }

    fun removeEverywhere(songId: String) {
        viewModelScope.launch { dao.removeEverywhere(songId) }
    }
}