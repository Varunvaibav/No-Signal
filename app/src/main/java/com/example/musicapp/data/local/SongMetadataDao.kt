package com.example.musicapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SongMetadataDao {
    @Query("SELECT * FROM song_metadata WHERE songId = :songId")
    suspend fun getMetadata(songId: Long): SongMetadata?

    @Query("SELECT * FROM song_metadata")
    suspend fun getAllMetadata(): List<SongMetadata>

    @Query("SELECT songId FROM song_metadata")
    suspend fun getAllAnalyzedSongIds(): List<Long>



    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(metadata: SongMetadata)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMetadata(metadataList: List<SongMetadata>)

    @Query("DELETE FROM song_metadata")
    suspend fun deleteAllMetadata()

    @Query("DELETE FROM song_metadata WHERE songId = :songId")
    suspend fun deleteMetadata(songId: Long)
}
