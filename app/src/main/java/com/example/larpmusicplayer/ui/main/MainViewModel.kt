package com.example.larpmusicplayer.ui.main

import com.example.larpmusicplayer.model.SongGroup
import com.example.larpmusicplayer.model.albumKey
import com.example.larpmusicplayer.model.toGroups
import com.example.larpmusicplayer.model.GroupField
import com.example.larpmusicplayer.model.DEFAULT_SORT
import com.example.larpmusicplayer.model.Sort
import com.example.larpmusicplayer.model.SongField
import com.example.larpmusicplayer.model.artistKey
import com.example.larpmusicplayer.model.reversedIf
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
import kotlinx.coroutines.launch
import java.text.Collator

class MainViewModel(private val repository: MusicRepository) : ViewModel() {
    // null while the first load is running
    var songs by mutableStateOf<List<Song>?>(null)
        private set
    var isRefreshing by mutableStateOf(false)
        private set

    // One remembered sort per tab, one for all artist pages and one for all album pages
    var sortOrder by repository.sorts.state("songs", SongField.entries, DEFAULT_SORT)
    var artistSort by repository.sorts.state("artists", GroupField.entries, Sort(GroupField.NAME))
    var albumSort by repository.sorts.state("albums", GroupField.entries, Sort(GroupField.NAME))
    var artistPageSort by repository.sorts.state("artistPage", SongField.entries, DEFAULT_SORT)
    var albumPageSort by repository.sorts.state("albumPage", SongField.entries, DEFAULT_SORT)
    var playCounts by mutableStateOf(emptyMap<String, Int>())
        private set

    private var hiddenIds by mutableStateOf(repository.hiddenIds)

    val visibleSongs by derivedStateOf { songs?.filter { it.uri.toString() !in hiddenIds } }
    val hiddenSongs by derivedStateOf { songs.orEmpty().filter { it.uri.toString() in hiddenIds } }

    val artists by derivedStateOf {
        visibleSongs.orEmpty().toGroups({ it.artistKey }, { it.artist })
    }
    val albums by derivedStateOf {
        visibleSongs.orEmpty().toGroups({ it.albumKey }, { it.album })
    }
    val sortedArtists by derivedStateOf { sortGroups(artists, artistSort) }
    val sortedAlbums by derivedStateOf { sortGroups(albums, albumSort) }

    private fun sortGroups(groups: List<SongGroup>, sort: Sort<GroupField>): List<SongGroup> {
        val collator = Collator.getInstance()
        val byName = Comparator<SongGroup> { a, b -> collator.compare(a.name, b.name) }
        val main = when (sort.field) {
            GroupField.NAME -> byName
            GroupField.SONGS -> compareByDescending<SongGroup> { it.songs.size }
        }
        return groups.sortedWith(main.reversedIf(sort.reversed).then(byName))
    }

    fun sorted(songs: List<Song>, sort: Sort<SongField>) = songs.sortedWith(comparator(sort))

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

    private fun comparator(sort: Sort<SongField>): Comparator<Song> {
        val collator = Collator.getInstance() // handles case and accents
        fun text(field: (Song) -> String) =
            Comparator<Song> { a, b -> collator.compare(field(a), field(b)) }
        val title = text { it.title }

        val main = when (sort.field) {
            SongField.NAME -> title
            SongField.ARTIST -> text { it.artist }
            SongField.ALBUM -> text { it.album }
            SongField.DATE -> compareByDescending<Song> { it.dateModified }
            SongField.PLAYS ->
                compareByDescending<Song> { playCounts[it.uri.toString()] ?: 0 }
        }
        // Ties stay in A to Z order, whatever the direction
        val ties = if (sort.field == SongField.ARTIST) text { it.album }.then(title) else title
        return main.reversedIf(sort.reversed).then(ties)
    }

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