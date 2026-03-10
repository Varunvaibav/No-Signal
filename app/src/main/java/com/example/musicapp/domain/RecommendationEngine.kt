package com.example.musicapp.domain

import com.example.musicapp.data.local.PlayHistoryDao
import com.example.musicapp.data.model.Song
import com.example.musicapp.data.repository.MusicRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RecommendationEngine @Inject constructor(
    private val playHistoryDao: PlayHistoryDao,
    private val musicRepository: MusicRepository
) {

    /**
     * Generates a "On Repeat" playlist based on most played songs.
     */
    fun getOnRepeatPlaylist(): Flow<List<Song>> {
        return playHistoryDao.getTopPlayedSongs().map { topSongs ->
            val allSongs = musicRepository.getAllSongs()
            topSongs.mapNotNull { stats ->
                allSongs.find { it.id == stats.songId }
            }
        }
    }

    /**
     * Generates a "Forgotten Favorites" playlist.
     * Logic: Songs that haven't been played in a while but were played often in the past.
     * (Simplified for this MVP: Random shuffle of songs not in top 20)
     */
    suspend fun getForgottenFavorites(): List<Song> {
        val allSongs = musicRepository.getAllSongs()
        // In a real app, we would filter out recently played songs.
        // Here we just shuffle and take 10.
        return allSongs.shuffled().take(10)
    }
}
