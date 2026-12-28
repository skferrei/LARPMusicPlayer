package com.example.ssphmusicplayer.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ssphmusicplayer.data.MusicRepository
import com.example.ssphmusicplayer.model.Song
import kotlinx.coroutines.launch

class MainViewModel(private val repository: MusicRepository) : ViewModel() {
    // null while the first load is running
    var songs by mutableStateOf<List<Song>?>(null)
        private set
    var isRefreshing by mutableStateOf(false)
        private set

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

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(MusicRepository(this[APPLICATION_KEY]!!)) }
        }
    }
}