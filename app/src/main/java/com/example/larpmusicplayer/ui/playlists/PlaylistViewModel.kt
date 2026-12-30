package com.example.larpmusicplayer.ui.playlists

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.larpmusicplayer.data.FAVORITES_ID
import com.example.larpmusicplayer.data.Playlist
import com.example.larpmusicplayer.data.PlaylistDatabase
import com.example.larpmusicplayer.data.PlaylistSong
import com.example.larpmusicplayer.data.SortStore
import com.example.larpmusicplayer.model.PlaylistField
import com.example.larpmusicplayer.model.Sort
import kotlinx.coroutines.launch

class PlaylistViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = PlaylistDatabase.get(app).dao()

    var playlists by mutableStateOf(emptyList<Playlist>())
        private set
    var entries by mutableStateOf(emptyList<PlaylistSong>())
        private set

    var sort by SortStore(app).state("playlists", PlaylistField.entries, Sort(PlaylistField.NAME))

    init {
        // Favorites always exists (ignored if already there)
        viewModelScope.launch { dao.insert(Playlist(FAVORITES_ID, "Favorites")) }
        viewModelScope.launch { dao.playlists().collect { playlists = it } }
        viewModelScope.launch { dao.entries().collect { entries = it } }
    }

    // In the order the songs were added, or rearranged by the user
    fun songIds(playlistId: Long) =
        entries.filter { it.playlistId == playlistId }.map { it.songId }

    fun create(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            onCreated(dao.insert(Playlist(name = name.trim())))
        }
    }

    // Songs already in a playlist are ignored; the times keep the given order
    fun addAll(songIds: List<String>, playlistIds: Collection<Long>) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            dao.add(playlistIds.flatMap { playlist ->
                songIds.mapIndexed { i, song -> PlaylistSong(playlist, song, now + i) }
            })
        }
    }

    fun add(songId: String, playlistIds: Collection<Long>) {
        viewModelScope.launch { dao.add(playlistIds.map { PlaylistSong(it, songId) }) }
    }

    fun toggleFavorite(songId: String) {
        if (songId in songIds(FAVORITES_ID)) remove(FAVORITES_ID, songId)
        else add(songId, listOf(FAVORITES_ID))
    }

    // The order is stored in addedAt. Songs not displayed (hidden) keep their place.
    fun reorder(playlistId: Long, visibleIds: List<String>) {
        val current = entries.filter { it.playlistId == playlistId }
        if (current.isEmpty()) return
        val byId = current.associateBy { it.songId }
        val moved = visibleIds.mapNotNull { byId[it] }
        val movedIds = moved.map { it.songId }.toSet()
        val next = moved.iterator()
        val start = current.first().addedAt
        val reordered = current.mapIndexed { i, entry ->
            val placed = if (entry.songId in movedIds) next.next() else entry
            placed.copy(addedAt = start + i)
        }
        viewModelScope.launch { dao.update(reordered) }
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