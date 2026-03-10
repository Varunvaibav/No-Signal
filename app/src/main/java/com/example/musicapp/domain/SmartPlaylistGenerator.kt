package com.example.musicapp.domain

import android.content.Context
import com.example.musicapp.data.local.PlayHistoryDao
import com.example.musicapp.data.repository.MusicRepository
import com.example.musicapp.data.repository.PlaylistRepository
import com.example.musicapp.data.repository.SortOption
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SmartPlaylistGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository,
    private val playHistoryDao: PlayHistoryDao
) {
    private val prefs by lazy {
        context.getSharedPreferences("smart_playlists", Context.MODE_PRIVATE)
    }
    
    suspend fun generateSmartPlaylists() {
        // Check if already generated
        if (prefs.getBoolean("generated", false)) {
            return
        }
        
        val existingPlaylists = playlistRepository.allPlaylists.first()
        
        // Clean up any duplicates first
        val smartPlaylistNames = listOf("Top Hits", "Fresh Tunes", "Deep Focus", "Quick Bites")
        smartPlaylistNames.forEach { name ->
            val duplicates = existingPlaylists.filter { it.name == name }
            if (duplicates.size > 1) {
                // Keep the first, delete the rest
                duplicates.drop(1).forEach { playlist ->
                    playlistRepository.deletePlaylist(playlist)
                }
            }
        }
        
        // Refresh list after cleanup
        val cleanedPlaylists = playlistRepository.allPlaylists.first()
        
        // 1. Top Hits (Most Played)
        if (cleanedPlaylists.none { it.name == "Top Hits" }) {
            val topSongs = playHistoryDao.getTopPlayedSongs(50).first()
            if (topSongs.isNotEmpty()) {
                val playlistId = playlistRepository.createPlaylist("Top Hits", "🔥", isUserCreated = false)
                topSongs.forEach { stats ->
                    playlistRepository.addSongToPlaylist(playlistId, stats.songId)
                }
            }
        }
        
        // 2. Fresh Tunes (Recently Added)
        if (cleanedPlaylists.none { it.name == "Fresh Tunes" }) {
             val allSongs = musicRepository.getAllSongs(SortOption.DATE_ADDED_DESC)
             val recentSongs = allSongs.take(50)
             if (recentSongs.isNotEmpty()) {
                 val playlistId = playlistRepository.createPlaylist("Fresh Tunes", "🆕", isUserCreated = false)
                 recentSongs.forEach { song ->
                     playlistRepository.addSongToPlaylist(playlistId, song.id)
                 }
             }
        }
        
        // 3. Deep Focus (Long Songs > 5 mins)
        if (cleanedPlaylists.none { it.name == "Deep Focus" }) {
            val allSongs = musicRepository.getAllSongs()
            val longSongs = allSongs.filter { it.duration > 300_000 } // > 5 mins
            if (longSongs.isNotEmpty()) {
                val playlistId = playlistRepository.createPlaylist("Deep Focus", "🧘", isUserCreated = false)
                longSongs.take(30).forEach { song ->
                    playlistRepository.addSongToPlaylist(playlistId, song.id)
                }
            }
        }
        
        // 4. Quick Bites (Short Songs < 3 mins)
        if (cleanedPlaylists.none { it.name == "Quick Bites" }) {
            val allSongs = musicRepository.getAllSongs()
            val shortSongs = allSongs.filter { it.duration < 180_000 && it.duration > 30_000 } // < 3 mins, > 30s
            if (shortSongs.isNotEmpty()) {
                val playlistId = playlistRepository.createPlaylist("Quick Bites", "⚡", isUserCreated = false)
                shortSongs.take(30).forEach { song ->
                    playlistRepository.addSongToPlaylist(playlistId, song.id)
                }
            }
        }
        
        // Mark as generated
        prefs.edit().putBoolean("generated", true).apply()
    }
}
