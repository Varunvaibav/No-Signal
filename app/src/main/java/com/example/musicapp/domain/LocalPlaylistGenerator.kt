package com.example.musicapp.domain

import com.example.musicapp.data.local.SongMetadata
import com.example.musicapp.data.local.SongMetadataDao
import com.example.musicapp.data.repository.PlaylistRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalPlaylistGenerator @Inject constructor(
    private val songMetadataDao: SongMetadataDao,
    private val playlistRepository: PlaylistRepository
) {
    
    suspend fun generateSmartPlaylists(): Int {
        val metadata = songMetadataDao.getAllMetadata()
        
        if (metadata.isEmpty()) {
            return 0
        }
        
        var playlistCount = 0
        
        // 1. Decade-based playlists
        playlistCount += createDecadePlaylists(metadata)
        
        // 2. Genre-based playlists
        playlistCount += createGenrePlaylists(metadata)
        
        // 3. Mood-based playlists
        playlistCount += createMoodPlaylists(metadata)
        
        // 4. Language-based playlists
        playlistCount += createLanguagePlaylists(metadata)
        
        // 5. Energy level playlists
        playlistCount += createEnergyPlaylists(metadata)
        
        // 6. Creative mix playlists
        playlistCount += createMixedPlaylists(metadata)
        
        return playlistCount
    }
    
    private suspend fun createDecadePlaylists(metadata: List<SongMetadata>): Int {
        val decades = listOf("1960s", "1970s", "1980s", "1990s", "2000s", "2010s", "2020s")
        var count = 0
        
        for (decade in decades) {
            val songs = metadata.filter { it.decade == decade }
            if (songs.size >= 10) {
                val playlistId = playlistRepository.createPlaylist(
                    name = "$decade Hits",
                    isUserCreated = false
                )
                songs.forEach { song ->
                    playlistRepository.addSongToPlaylist(playlistId, song.songId)
                }
                count++
            }
        }
        
        return count
    }
    
    private suspend fun createGenrePlaylists(metadata: List<SongMetadata>): Int {
        val genreGroups = metadata
            .filter { !it.genre.isNullOrBlank() }
            .groupBy { it.genre!! }
            .filter { it.value.size >= 15 }
        
        var count = 0
        for ((genre, songs) in genreGroups) {
            val playlistName = when {
                genre.contains("Tamil", ignoreCase = true) -> "Tamil Music Collection"
                genre.contains("Bollywood", ignoreCase = true) -> "Bollywood Favorites"
                genre.contains("Pop", ignoreCase = true) -> "Pop Hits"
                genre.contains("Rock", ignoreCase = true) -> "Rock Classics"
                genre.contains("Hip Hop", ignoreCase = true) -> "Hip Hop Vibes"
                genre.contains("Electronic", ignoreCase = true) -> "Electronic Beats"
                genre.contains("Classical", ignoreCase = true) -> "Classical Melodies"
                else -> "$genre Collection"
            }
            
            val playlistId = playlistRepository.createPlaylist(
                name = playlistName,
                isUserCreated = false
            )
            songs.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        return count
    }
    
    private suspend fun createMoodPlaylists(metadata: List<SongMetadata>): Int {
        val moodGroups = metadata
            .filter { !it.mood.isNullOrBlank() }
            .groupBy { it.mood!! }
            .filter { it.value.size >= 15 }
        
        var count = 0
        for ((mood, songs) in moodGroups) {
            val playlistName = when (mood.lowercase()) {
                "romantic" -> "Love & Romance"
                "energetic" -> "Energetic Anthems"
                "calm" -> "Calm & Peaceful"
                "sad", "melancholic" -> "Melancholic Moods"
                "happy" -> "Feel Good Vibes"
                "inspirational" -> "Motivational Hits"
                else -> "$mood Music"
            }
            
            val playlistId = playlistRepository.createPlaylist(
                name = playlistName,
                isUserCreated = false
            )
            songs.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        return count
    }
    
    private suspend fun createLanguagePlaylists(metadata: List<SongMetadata>): Int {
        val languageGroups = metadata
            .filter { !it.language.isNullOrBlank() }
            .groupBy { it.language!! }
            .filter { it.value.size >= 20 }
        
        var count = 0
        for ((language, songs) in languageGroups) {
            val playlistId = playlistRepository.createPlaylist(
                name = "$language Songs",
                isUserCreated = false
            )
            songs.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        return count
    }
    
    private suspend fun createEnergyPlaylists(metadata: List<SongMetadata>): Int {
        var count = 0
        
        // High Energy
        val highEnergy = metadata.filter { 
            it.energyLevel?.equals("High", ignoreCase = true) == true 
        }
        if (highEnergy.size >= 15) {
            val playlistId = playlistRepository.createPlaylist(
                name = "High Energy Workout",
                isUserCreated = false
            )
            highEnergy.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Low Energy (Chill)
        val lowEnergy = metadata.filter { 
            it.energyLevel?.equals("Low", ignoreCase = true) == true 
        }
        if (lowEnergy.size >= 15) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Chill & Relax",
                isUserCreated = false
            )
            lowEnergy.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        return count
    }
    
    private suspend fun createMixedPlaylists(metadata: List<SongMetadata>): Int {
        var count = 0
        
        // Romantic 2010s
        val romantic2010s = metadata.filter { 
            it.mood?.equals("Romantic", ignoreCase = true) == true && 
            it.decade == "2010s"
        }
        if (romantic2010s.size >= 10) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Modern Love Songs",
                isUserCreated = false
            )
            romantic2010s.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Romantic 2020s
        val romantic2020s = metadata.filter { 
            it.mood?.equals("Romantic", ignoreCase = true) == true && 
            it.decade == "2020s"
        }
        if (romantic2020s.size >= 10) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Latest Romantic Hits",
                isUserCreated = false
            )
            romantic2020s.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Energetic Tamil
        val energeticTamil = metadata.filter { 
            it.mood?.equals("Energetic", ignoreCase = true) == true && 
            it.language?.equals("Tamil", ignoreCase = true) == true
        }
        if (energeticTamil.size >= 10) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Tamil Dance Party",
                isUserCreated = false
            )
            energeticTamil.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Bollywood Romance
        val bollywoodRomance = metadata.filter { 
            it.genre?.contains("Bollywood", ignoreCase = true) == true && 
            it.mood?.equals("Romantic", ignoreCase = true) == true
        }
        if (bollywoodRomance.size >= 10) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Bollywood Love Stories",
                isUserCreated = false
            )
            bollywoodRomance.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Party Anthems (High Energy + Dance genres)
        val partyAnthems = metadata.filter { 
            it.energyLevel?.equals("High", ignoreCase = true) == true && 
            (it.subGenre?.contains("Dance", ignoreCase = true) == true || 
             it.subGenre?.contains("Hip Hop", ignoreCase = true) == true)
        }
        if (partyAnthems.size >= 10) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Party Anthems",
                isUserCreated = false
            )
            partyAnthems.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        // Retro Collection (1980s + 1990s)
        val retro = metadata.filter { 
            it.decade == "1980s" || it.decade == "1990s"
        }
        if (retro.size >= 15) {
            val playlistId = playlistRepository.createPlaylist(
                name = "Retro Classics",
                isUserCreated = false
            )
            retro.forEach { song ->
                playlistRepository.addSongToPlaylist(playlistId, song.songId)
            }
            count++
        }
        
        return count
    }
}
