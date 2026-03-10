package com.example.musicapp.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.musicapp.data.local.PlayHistory
import com.example.musicapp.data.local.PlayHistoryDao
import com.example.musicapp.data.local.PlayHistoryStats
import com.example.musicapp.data.model.Song
import com.example.musicapp.data.local.SongMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playHistoryDao: PlayHistoryDao,
    private val songMetadataDao: com.example.musicapp.data.local.SongMetadataDao
) {
    suspend fun getAllSongs(sortBy: SortOption = SortOption.TITLE_ASC): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        
        val sortOrder = when (sortBy) {
            SortOption.TITLE_ASC -> "${MediaStore.Audio.Media.TITLE} ASC"
            SortOption.TITLE_DESC -> "${MediaStore.Audio.Media.TITLE} DESC"
            SortOption.ARTIST_ASC -> "${MediaStore.Audio.Media.ARTIST} ASC"
            SortOption.ARTIST_DESC -> "${MediaStore.Audio.Media.ARTIST} DESC"
            SortOption.DATE_ADDED_DESC -> "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            SortOption.DATE_ADDED_ASC -> "${MediaStore.Audio.Media.DATE_ADDED} ASC"
            SortOption.DURATION_ASC -> "${MediaStore.Audio.Media.DURATION} ASC"
            SortOption.DURATION_DESC -> "${MediaStore.Audio.Media.DURATION} DESC"
        }

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn)
                val artist = cursor.getString(artistColumn)
                val album = cursor.getString(albumColumn)
                val duration = cursor.getLong(durationColumn)
                val albumId = cursor.getLong(albumIdColumn)

                val contentUri: Uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )

                songs.add(Song(id, title, artist, album, duration, contentUri, albumArtUri))
            }
        }
        songs
    }
    
    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext getAllSongs()
        
        val songs = mutableListOf<Song>()
        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND (" +
                "${MediaStore.Audio.Media.TITLE} LIKE ? OR " +
                "${MediaStore.Audio.Media.ARTIST} LIKE ? OR " +
                "${MediaStore.Audio.Media.ALBUM} LIKE ?)"
        
        val searchPattern = "%$query%"
        val selectionArgs = arrayOf(searchPattern, searchPattern, searchPattern)

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn)
                val artist = cursor.getString(artistColumn)
                val album = cursor.getString(albumColumn)
                val duration = cursor.getLong(durationColumn)
                val albumId = cursor.getLong(albumIdColumn)

                val contentUri: Uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )

                songs.add(Song(id, title, artist, album, duration, contentUri, albumArtUri))
            }
        }
        songs
    }

    suspend fun scanFolder(uri: Uri): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val tree = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri) ?: return@withContext emptyList()

        tree.listFiles().forEach { file ->
            if (file.isFile && (file.type?.startsWith("audio/") == true || file.name?.endsWith(".mp3", true) == true)) {
                try {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, file.uri)

                    val title = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE) ?: file.name ?: "Unknown"
                    val artist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                    val album = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                    val durationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val duration = durationStr?.toLongOrNull() ?: 0L

                    // Generate a pseudo-ID based on hashcode
                    val id = file.uri.toString().hashCode().toLong()

                    songs.add(Song(id, title, artist, album, duration, file.uri, null))
                    retriever.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return@withContext songs
    }
    
    // Play History Methods
    suspend fun recordPlay(song: Song, actualPlayedMs: Long) {
        val playHistory = PlayHistory(
            songId = song.id,
            songTitle = song.title,
            songArtist = song.artist,
            playedAt = System.currentTimeMillis(),
            durationMs = song.duration,
            actualPlayedMs = actualPlayedMs,
            albumArtUri = song.albumArtUri?.toString()
        )
        playHistoryDao.insert(playHistory)
    }
    
    fun getRecentlyPlayedSongs(): Flow<List<Song>> {
        return playHistoryDao.getRecentlyPlayed(20).map { historyList ->
            // Get unique songs from history
            val uniqueSongs = mutableMapOf<Long, PlayHistory>() // Changed key to Long for songId
            historyList.forEach { history ->
                if (!uniqueSongs.containsKey(history.songId)) {
                    uniqueSongs[history.songId] = history
                }
            }
            
            // Convert to Song objects
            uniqueSongs.values.map { history ->
                Song(
                    id = history.songId,
                    title = history.songTitle,
                    artist = history.songArtist,
                    album = "", // Album is not stored in PlayHistory, so default to empty
                    duration = history.durationMs,
                    contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, history.songId), // Reconstruct contentUri
                    albumArtUri = history.albumArtUri?.let { Uri.parse(it) }
                )
            }
        }
    }
    
    fun getPlaybackStatsFlow(): Flow<PlaybackStats> {
        return kotlinx.coroutines.flow.combine(
            playHistoryDao.getTotalPlaysFlow(),
            playHistoryDao.getTotalListeningTimeMsFlow(),
            playHistoryDao.getMostPlayedSongFlow()
        ) { totalPlays, totalTimeMs, mostPlayed ->
            PlaybackStats(
                totalPlays = totalPlays,
                totalListeningTimeMs = totalTimeMs ?: 0L,
                mostPlayedSong = mostPlayed
            )
        }
    }
    suspend fun deleteAllLlmData() {
        songMetadataDao.deleteAllMetadata()
    }

    suspend fun deleteSongLlmData(songId: Long) {
        songMetadataDao.deleteMetadata(songId)
    }

    suspend fun getAnalyzedSongIds(): List<Long> {
        return songMetadataDao.getAllAnalyzedSongIds()
    }
    suspend fun getSongMetadata(songId: Long): SongMetadata? {
        return songMetadataDao.getMetadata(songId)
    }
}

data class PlaybackStats(
    val totalPlays: Int,
    val totalListeningTimeMs: Long,
    val mostPlayedSong: PlayHistoryStats?
)

enum class SortOption {
    TITLE_ASC,
    TITLE_DESC,
    ARTIST_ASC,
    ARTIST_DESC,
    DATE_ADDED_DESC,
    DATE_ADDED_ASC,
    DURATION_ASC,
    DURATION_DESC
}

