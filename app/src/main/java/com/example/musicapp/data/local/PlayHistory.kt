package com.example.musicapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "play_history")
data class PlayHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val songId: Long,
    val songTitle: String,
    val songArtist: String,
    val playedAt: Long, // Timestamp in milliseconds
    val durationMs: Long, // Total Duration of the song
    val actualPlayedMs: Long, // Actual time listened
    val albumArtUri: String? = null
)
