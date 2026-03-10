package com.example.musicapp.domain

import android.content.Context
import android.util.Log
import com.example.musicapp.data.repository.MusicRepository
import com.example.musicapp.data.repository.PlaylistRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OfflineMetadataPlaylistGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) {
    private val prefs by lazy {
        context.getSharedPreferences("offline_metadata_playlists", Context.MODE_PRIVATE)
    }

    suspend fun generateOfflineMetadataPlaylists() {
        // Check if already generated
        if (prefs.getBoolean("generated", false)) {
            Log.d("OfflineMetadataPlaylist", "Offline metadata playlists already generated")
            return
        }

        withContext(Dispatchers.IO) {
            try {
                Log.d("OfflineMetadataPlaylist", "Starting offline metadata playlist generation...")
                val allSongs = musicRepository.getAllSongs()
                if (allSongs.isEmpty()) {
                    Log.w("OfflineMetadataPlaylist", "No songs in library")
                    return@withContext
                }

                // Group by artist
                val artistMap = allSongs
                    .filter { it.artist.isNotBlank() && it.artist != "<unknown>" }
                    .groupBy { it.artist }

                // Group by album
                val albumMap = allSongs
                    .filter { !it.album.isNullOrBlank() && it.album != "<unknown>" }
                    .groupBy { it.album!! }

                Log.d("OfflineMetadataPlaylist", "Found ${artistMap.size} artists, ${albumMap.size} albums")

                // Create artist playlists
                createArtistPlaylists(artistMap)

                // Create album playlists
                createAlbumPlaylists(albumMap)

                // Mark as generated
                prefs.edit().putBoolean("generated", true).apply()
                Log.d("OfflineMetadataPlaylist", "Offline metadata playlist generation completed!")
            } catch (e: Exception) {
                Log.e("OfflineMetadataPlaylist", "Error generating playlists: ${e.message}", e)
            }
        }
    }

    private suspend fun createArtistPlaylists(artistMap: Map<String, List<com.example.musicapp.data.model.Song>>) {
        // Only create playlists for artists with 5+ songs
        artistMap.filter { it.value.size >= 5 }.forEach { (artist, songs) ->
            val playlistName = "$artist - All Songs"
            val icon = "🎤"
            
            val existing = playlistRepository.allPlaylists.first()
            if (existing.none { it.name == playlistName }) {
                val playlistId = playlistRepository.createPlaylist(playlistName, icon, isUserCreated = false)
                songs.forEach { song ->
                    playlistRepository.addSongToPlaylist(playlistId, song.id)
                }
                Log.d("OfflineMetadataPlaylist", "Created artist playlist: $playlistName with ${songs.size} songs")
            }
        }
    }

    private suspend fun createAlbumPlaylists(albumMap: Map<String, List<com.example.musicapp.data.model.Song>>) {
        // Only create playlists for albums with 3+ songs
        albumMap.filter { it.value.size >= 3 }.forEach { (album, songs) ->
            val playlistName = album
            val icon = "💿"
            
            val existing = playlistRepository.allPlaylists.first()
            if (existing.none { it.name == playlistName }) {
                val playlistId = playlistRepository.createPlaylist(playlistName, icon, isUserCreated = false)
                songs.forEach { song ->
                    playlistRepository.addSongToPlaylist(playlistId, song.id)
                }
                Log.d("OfflineMetadataPlaylist", "Created album playlist: $playlistName with ${songs.size} songs")
            }
        }
    }
}
