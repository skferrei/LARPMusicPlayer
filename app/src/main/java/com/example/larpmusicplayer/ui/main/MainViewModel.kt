package com.example.larpmusicplayer.ui.main

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.larpmusicplayer.data.MusicRepository
import com.example.larpmusicplayer.model.Song
import com.example.larpmusicplayer.model.SortOrder
import com.example.larpmusicplayer.model.Artist
import com.example.larpmusicplayer.model.ArtistSort
import com.example.larpmusicplayer.model.DEFAULT_SORT
import com.example.larpmusicplayer.model.artistKey
import kotlinx.coroutines.launch
import java.text.Collator

class MainViewModel(private val repository: MusicRepository) : ViewModel() {
    // null while the first load is running
    var songs by mutableStateOf<List<Song>?>(null)
        private set
    var isRefreshing by mutableStateOf(false)
        private set

    var sortOrder by mutableStateOf(DEFAULT_SORT)
    var playCounts by mutableStateOf(emptyMap<String, Int>())
        private set

    private var hiddenIds by mutableStateOf(repository.hiddenIds)

    val visibleSongs by derivedStateOf { songs?.filter { it.uri.toString() !in hiddenIds } }
    val hiddenSongs by derivedStateOf { songs.orEmpty().filter { it.uri.toString() in hiddenIds } }

    var artistSort by mutableStateOf(ArtistSort.NAME)

    val artists by derivedStateOf {
        visibleSongs.orEmpty().groupBy { it.artistKey }.map { (key, songs) ->
            val newest = songs.maxBy { it.dateModified }
            // Change the last argument later to use the latest album cover
            Artist(key, newest.artist.trim(), songs, newest.uri)
        }
    }

    val sortedArtists by derivedStateOf {
        val collator = Collator.getInstance()
        val byName = Comparator<Artist> { a, b -> collator.compare(a.name, b.name) }
        artists.sortedWith(
            when (artistSort) {
                ArtistSort.NAME -> byName
                ArtistSort.NAME_DESC -> byName.reversed()
                ArtistSort.COUNT ->
                    compareByDescending<Artist> { it.songs.size }.then(byName)
            }
        )
    }

    fun sorted(songs: List<Song>, order: SortOrder) = songs.sortedWith(comparator(order))

    fun setHidden(song: Song, hidden: Boolean) {
        val id = song.uri.toString()
        hiddenIds = if (hidden) hiddenIds + id else hiddenIds - id
        repository.hiddenIds = hiddenIds
    }

    // Recomputed only when the songs, the order or the counts change
    val sortedSongs by derivedStateOf { visibleSongs?.sortedWith(comparator(sortOrder)) }

    init {
        viewModelScope.launch { repository.playCounts.collect { playCounts = it } }
    }

    private fun comparator(order: SortOrder): Comparator<Song> {
        val collator = Collator.getInstance() // handles case and accents
        fun text(field: (Song) -> String) =
            Comparator<Song> { a, b -> collator.compare(field(a), field(b)) }
        val title = text { it.title }

        return when (order) {
            SortOrder.NAME -> title
            SortOrder.NAME_DESC -> title.reversed()
            SortOrder.ARTIST -> text { it.artist }.then(text { it.album }).then(title)
            SortOrder.ALBUM -> text { it.album }.then(title)
            SortOrder.NEWEST -> compareByDescending<Song> { it.dateModified }.then(title)
            SortOrder.OLDEST -> compareBy<Song> { it.dateModified }.then(title)
            SortOrder.PLAYS ->
                compareByDescending<Song> { playCounts[it.uri.toString()] ?: 0 }.then(title)
        }
    }

    // Fisher-Yates shuffle: one pass over the list, very fast
    fun shuffledSongs(): List<Song> = visibleSongs.orEmpty().shuffled()

    fun loadSongs() {
        viewModelScope.launch { songs = repository.getSongs() }
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing = true
            songs = repository.getSongs()
            isRefreshing = false
        }
    }

    fun resetPlayCounts() = repository.resetPlayCounts()

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(MusicRepository(this[APPLICATION_KEY]!!)) }
        }
    }
}