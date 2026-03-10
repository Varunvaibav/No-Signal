package com.example.musicapp.data.repository

import com.example.musicapp.data.local.Playlist
import com.example.musicapp.data.local.PlaylistDao
import com.example.musicapp.data.local.PlaylistSong
import com.example.musicapp.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class PlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val musicRepository: MusicRepository
) {
    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()

    suspend fun createPlaylist(name: String, icon: String? = null, isUserCreated: Boolean = true): Long {
        return playlistDao.insertPlaylist(Playlist(name = name, icon = icon, isUserCreated = isUserCreated))
    }

    suspend fun updatePlaylist(playlist: Playlist) {
        playlistDao.updatePlaylist(playlist)
    }

    suspend fun deletePlaylist(playlist: Playlist) {
        playlistDao.deletePlaylist(playlist)
    }

    suspend fun getPlaylistById(playlistId: Long): Playlist? {
        return playlistDao.getPlaylistById(playlistId)
    }

    suspend fun getSongsInPlaylist(playlistId: Long): List<Song> = withContext(Dispatchers.IO) {
        val playlistSongs = playlistDao.getSongsInPlaylist(playlistId)
        if (playlistSongs.isEmpty()) return@withContext emptyList()

        val allSongs = musicRepository.getAllSongs()
        val songMap = allSongs.associateBy { it.id }

        playlistSongs.mapNotNull { playlistSong ->
            songMap[playlistSong.songId]
        }
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        // Get current max position
        val currentSongs = playlistDao.getSongsInPlaylist(playlistId)
        val nextPosition = if (currentSongs.isEmpty()) 0 else currentSongs.maxOf { it.position } + 1
        
        playlistDao.addSongToPlaylist(PlaylistSong(playlistId, songId, nextPosition))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }
}
