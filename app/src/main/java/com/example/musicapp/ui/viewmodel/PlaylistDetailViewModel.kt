package com.example.musicapp.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicapp.data.local.Playlist
import com.example.musicapp.data.model.Song
import com.example.musicapp.data.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val playlistId: Long = savedStateHandle.get<String>("playlistId")?.toLongOrNull() 
        ?: throw IllegalArgumentException("Playlist ID not found in SavedStateHandle")

    private val _playlist = MutableStateFlow<Playlist?>(null)
    val playlist = _playlist.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs = _songs.asStateFlow()

    init {
        loadPlaylist()
    }

    private fun loadPlaylist() {
        viewModelScope.launch {
            _playlist.value = playlistRepository.getPlaylistById(playlistId)
            _songs.value = playlistRepository.getSongsInPlaylist(playlistId)
        }
    }

    fun removeSong(song: Song) {
        viewModelScope.launch {
            playlistRepository.removeSongFromPlaylist(playlistId, song.id)
            loadPlaylist() // Refresh
        }
    }
    
    fun updatePlaylist(name: String, icon: String?) {
        viewModelScope.launch {
            _playlist.value?.let { current ->
                val updated = current.copy(name = name, icon = icon)
                playlistRepository.updatePlaylist(updated)
                _playlist.value = updated
            }
        }
    }
}
