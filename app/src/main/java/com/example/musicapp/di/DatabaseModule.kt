package com.example.musicapp.di

import android.content.Context
import com.example.musicapp.data.local.MusicDatabase
import com.example.musicapp.data.local.PlayHistoryDao
import com.example.musicapp.data.local.PlaylistDao
import com.example.musicapp.data.local.SongMetadataDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MusicDatabase {
        return MusicDatabase.getDatabase(context)
    }
    
    @Provides
    fun providePlaylistDao(database: MusicDatabase): PlaylistDao {
        return database.playlistDao()
    }

    @Provides
    fun providePlayHistoryDao(database: MusicDatabase): PlayHistoryDao {
        return database.playHistoryDao()
    }

    @Provides
    fun provideSongMetadataDao(database: MusicDatabase): SongMetadataDao {
        return database.songMetadataDao()
    }
}
