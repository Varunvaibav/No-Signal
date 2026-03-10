package com.example.musicapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayHistoryDao {
    @Insert
    suspend fun insert(playHistory: PlayHistory)
    
    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun getRecentlyPlayed(limit: Int = 20): Flow<List<PlayHistory>>
    
    @Query("SELECT COUNT(DISTINCT songId) FROM play_history")
    suspend fun getTotalUniqueSongsPlayed(): Int
    
    @Query("SELECT COUNT(*) FROM play_history")
    fun getTotalPlaysFlow(): Flow<Int>
    
    @Query("SELECT SUM(actualPlayedMs) FROM play_history")
    fun getTotalListeningTimeMsFlow(): Flow<Long?>
    
    @Query("""
        SELECT songId, songTitle, songArtist, COUNT(*) as playCount 
        FROM play_history 
        GROUP BY songId 
        ORDER BY playCount DESC 
        LIMIT 1
    """)
    fun getMostPlayedSongFlow(): Flow<PlayHistoryStats?>
    
    @Query("""
        SELECT songId, songTitle, songArtist, COUNT(*) as playCount 
        FROM play_history 
        GROUP BY songId 
        ORDER BY playCount DESC 
        LIMIT :limit
    """)
    fun getTopPlayedSongs(limit: Int = 20): Flow<List<PlayHistoryStats>>
    
    @Query("DELETE FROM play_history")
    suspend fun clearAll()
}

data class PlayHistoryStats(
    val songId: Long,
    val songTitle: String,
    val songArtist: String,
    val playCount: Int
)
