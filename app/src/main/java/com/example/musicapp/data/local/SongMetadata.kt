package com.example.musicapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "song_metadata")
data class SongMetadata(
    @PrimaryKey val songId: Long, // Matches MediaStore ID
    val correctedTitle: String? = null,
    val correctedArtist: String? = null,
    val genre: String? = null,
    val subGenre: String? = null,
    val decade: String? = null,
    val mood: String? = null,
    val moodTags: String? = null, // Comma separated
    val energyLevel: String? = null, // Low, Medium, High
    val year: String? = null,
    val language: String? = null,
    val movieName: String? = null,
    val instrumentation: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
