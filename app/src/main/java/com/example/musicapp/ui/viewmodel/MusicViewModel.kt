package com.example.musicapp.ui.viewmodel

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicapp.data.model.Song
import com.example.musicapp.data.local.SongMetadata
import com.example.musicapp.data.repository.MusicRepository
import com.example.musicapp.data.repository.PlaybackStats
import com.example.musicapp.domain.RecommendationEngine
import com.example.musicapp.domain.LLMPlaylistGenerator
import com.example.musicapp.service.MusicService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MusicViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val recommendationEngine: RecommendationEngine,
    private val sleepTimer: com.example.musicapp.domain.SleepTimer,
    private val playlistRepository: com.example.musicapp.data.repository.PlaylistRepository,
    private val smartPlaylistGenerator: com.example.musicapp.domain.SmartPlaylistGenerator,
    private val llmPlaylistGenerator: com.example.musicapp.domain.LLMPlaylistGenerator,
    private val offlineMetadataPlaylistGenerator: com.example.musicapp.domain.OfflineMetadataPlaylistGenerator,
    private val localPlaylistGenerator: com.example.musicapp.domain.LocalPlaylistGenerator,
    private val settingsRepository: com.example.musicapp.data.repository.SettingsRepository
) : ViewModel() {

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _onRepeatPlaylist = MutableStateFlow<List<Song>>(emptyList())
    val onRepeatPlaylist: StateFlow<List<Song>> = _onRepeatPlaylist.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(com.example.musicapp.data.repository.SortOption.TITLE_ASC)
    val sortOption: StateFlow<com.example.musicapp.data.repository.SortOption> = _sortOption.asStateFlow()

    val sleepTimerActive = sleepTimer.isActive
    val sleepTimerRemaining = sleepTimer.remainingTime
    
    val playlists = playlistRepository.allPlaylists
    
    private val _recentlyPlayedSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentlyPlayedSongs: StateFlow<List<Song>> = _recentlyPlayedSongs.asStateFlow()
    
    private val _playbackStats = MutableStateFlow<PlaybackStats?>(null)
    val playbackStats: StateFlow<PlaybackStats?> = _playbackStats.asStateFlow()
    
    private val _forYouSongs = MutableStateFlow<List<Song>>(emptyList())
    val forYouSongs: StateFlow<List<Song>> = _forYouSongs.asStateFlow()


    private var autoRefreshJob: kotlinx.coroutines.Job? = null

    init {
        initializeController()
        loadSongs()
        loadRecentlyPlayed()
        loadStats()
        generateSmartPlaylists()
        startAutoRefresh()
        refreshAnalyzedSongIds()
    }
    
    private fun startAutoRefresh() {
        autoRefreshJob?.cancel()
        viewModelScope.launch {
            settingsRepository.autoRefreshInterval.collect { intervalMs ->
                autoRefreshJob?.cancel()
                if (intervalMs > 0) {
                    autoRefreshJob = viewModelScope.launch {
                        while (true) {
                            kotlinx.coroutines.delay(intervalMs)
                            loadStats()
                            loadRecentlyPlayed()
                        }
                    }
                }
            }
        }
    }
    
    val analysisStatus = llmPlaylistGenerator.analysisStatus
    val debugLog = llmPlaylistGenerator.debugLog
    
    private var analysisJob: kotlinx.coroutines.Job? = null

    private val _analyzedSongIds = MutableStateFlow<Set<Long>>(emptySet())
    val analyzedSongIds: StateFlow<Set<Long>> = _analyzedSongIds.asStateFlow()

    fun analyzeLibrary(apiKey: String) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            // Only analyze metadata, don't generate playlists automatically
            llmPlaylistGenerator.analyzeLibrary(apiKey, incremental = false, generatePlaylists = false)
            refreshAnalyzedSongIds()
        }
    }

    fun analyzeNewSongs(apiKey: String) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            // Only analyze metadata, don't generate playlists automatically
            llmPlaylistGenerator.analyzeLibrary(apiKey, incremental = true, generatePlaylists = false)
            refreshAnalyzedSongIds()
        }
    }
    
    fun generateAIPlaylists(apiKey: String) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            llmPlaylistGenerator.generateAIPlaylists(apiKey)
            // Playlists are automatically refreshed via Flow
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        viewModelScope.launch {
            // Reset status to idle manually if needed, or let the generator handle it
            // The generator handles it in the catch block, but we can force it here too if needed.
            // But since we are cancelling the job, the generator's coroutine will be cancelled.
        }
    }

    fun clearAllLlmData() {
        viewModelScope.launch {
            musicRepository.deleteAllLlmData()
            refreshAnalyzedSongIds()
        }
    }

    fun clearSongLlmData(songId: Long) {
        viewModelScope.launch {
            musicRepository.deleteSongLlmData(songId)
            refreshAnalyzedSongIds()
        }
    }

    private fun refreshAnalyzedSongIds() {
        viewModelScope.launch {
            try {
                _analyzedSongIds.value = musicRepository.getAnalyzedSongIds().toSet()
            } catch (e: Exception) {
                e.printStackTrace()
                _analyzedSongIds.value = emptySet()
            }
        }
    }

    private fun generateSmartPlaylists() {
        viewModelScope.launch {
            try {
                // Generate local smart playlists
                smartPlaylistGenerator.generateSmartPlaylists()
                // Generate offline metadata playlists (genre, artist, album)
                offlineMetadataPlaylistGenerator.generateOfflineMetadataPlaylists()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun generateLocalPlaylists() {
        viewModelScope.launch {
            try {
                llmPlaylistGenerator.setStatus(LLMPlaylistGenerator.AnalysisStatus.Processing(0f, "Generating smart playlists..."))
                val count = localPlaylistGenerator.generateSmartPlaylists()
                llmPlaylistGenerator.setStatus(LLMPlaylistGenerator.AnalysisStatus.Success("Created $count smart playlists!"))
                // Playlists are automatically refreshed via Flow
            } catch (e: Exception) {
                e.printStackTrace()
                llmPlaylistGenerator.setStatus(LLMPlaylistGenerator.AnalysisStatus.Error("Failed to generate playlists: ${e.message}"))
            }
        }
    }

    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, MusicService::class.java))
        mediaControllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            mediaController = mediaControllerFuture?.get()
            setupPlayerListener()
        }, MoreExecutors.directExecutor())
    }

    private fun setupPlayerListener() {
        mediaController?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Update current song based on mediaItem
                mediaItem?.mediaMetadata?.extras?.getString("SONG_ID")?.toLongOrNull()?.let { id ->
                    val song = _songs.value.find { it.id == id }
                    _currentSong.value = song
                    _duration.value = song?.duration ?: 0L
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _duration.value = mediaController?.duration ?: 0L
                }
            }
            
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleMode.value = shuffleModeEnabled
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = repeatMode
            }
        })

        // Start progress update loop
        viewModelScope.launch {
            while (true) {
                if (_isPlaying.value) {
                    _currentPosition.value = mediaController?.currentPosition ?: 0L
                }
                kotlinx.coroutines.delay(100L)
            }
        }
    }

    fun loadSongs() {
        viewModelScope.launch {
            try {
                val allSongs = musicRepository.getAllSongs(_sortOption.value)
                val filtered = if (_searchQuery.value.isNotEmpty()) {
                    allSongs.filter {
                        it.title.contains(_searchQuery.value, ignoreCase = true) ||
                        it.artist.contains(_searchQuery.value, ignoreCase = true) ||
                        it.album.contains(_searchQuery.value, ignoreCase = true)
                    }
                } else {
                    allSongs
                }
                _songs.value = filtered
                
                // Initialize For You with random songs
                if (_forYouSongs.value.isEmpty() && filtered.isNotEmpty()) {
                    _forYouSongs.value = filtered.shuffled().take(10)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private val _searchResults = MutableStateFlow<List<Song>>(emptyList())
    val searchResults: StateFlow<List<Song>> = _searchResults.asStateFlow()

    fun searchSongs(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            try {
                if (query.isBlank()) {
                    _searchResults.value = emptyList()
                    // Optionally reset main list or keep it as is. 
                    // For now, let's keep the main list showing all songs if query is cleared, 
                    // but we might want to decouple them.
                    // If we want the main list to ALSO filter, we can do that here.
                    // But for "dropdown" search, we usually just update suggestions.
                    // Let's update BOTH for now so the user sees results in both places if they want.
                    loadSongs() // Reloads all songs into _songs
                } else {
                    val results = musicRepository.searchSongs(query)
                    _searchResults.value = results
                    _songs.value = results // Also filter main list for consistency
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        loadSongs()
    }

    fun setSortOption(option: com.example.musicapp.data.repository.SortOption) {
        _sortOption.value = option
        loadSongs()
    }

    private val _selectedSongMetadata = MutableStateFlow<SongMetadata?>(null)
    val selectedSongMetadata: StateFlow<SongMetadata?> = _selectedSongMetadata.asStateFlow()

    fun getSongMetadata(songId: Long) {
        viewModelScope.launch {
            try {
                _selectedSongMetadata.value = musicRepository.getSongMetadata(songId)
            } catch (e: Exception) {
                e.printStackTrace()
                _selectedSongMetadata.value = null
            }
        }
    }

    fun clearSelectedSongMetadata() {
        _selectedSongMetadata.value = null
    }


    fun importMusicFromFolder(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val newSongs = musicRepository.scanFolder(uri)
                _songs.value = newSongs
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playSong(song: Song) {
        // If queue is empty, set it to all songs
        if (_queue.value.isEmpty()) {
            _queue.value = _songs.value
        }
        
        val index = _queue.value.indexOfFirst { it.id == song.id }
        if (index != -1) {
            setupQueueAndPlay(index)
        } else {
            // Fallback if song not in queue, just play it alone
            playSingleSong(song)
        }
    }
    
    fun playAll(songs: List<Song>, startIndex: Int = 0) {
        _queue.value = songs
        setupQueueAndPlay(startIndex)
    }

    fun playPlaylist(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        _queue.value = songs
        if (shuffle) {
            toggleShuffle() // Ensure shuffle is on
            // If shuffle is on, ExoPlayer handles the order. 
            // But we might want to start with a specific song?
            // If shuffle is true, we just set shuffle mode and play.
        } else {
             if (_shuffleMode.value) toggleShuffle() // Ensure shuffle is off
        }
        setupQueueAndPlay(startIndex)
    }

    private fun setupQueueAndPlay(startIndex: Int) {
        val mediaItems = _queue.value.map { song ->
            MediaItem.Builder()
                .setUri(song.contentUri)
                .setMediaId(song.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .setArtworkUri(song.albumArtUri)
                        .setExtras(android.os.Bundle().apply { putString("SONG_ID", song.id.toString()) })
                        .build()
                )
                .build()
        }
        
        mediaController?.setMediaItems(mediaItems, startIndex, 0L)
        mediaController?.prepare()
        mediaController?.play()
    }

    private fun playSingleSong(song: Song) {
        val mediaItem = MediaItem.Builder()
            .setUri(song.contentUri)
            .setMediaId(song.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.albumArtUri)
                    .setExtras(android.os.Bundle().apply { putString("SONG_ID", song.id.toString()) })
                    .build()
            )
            .build()

        mediaController?.setMediaItem(mediaItem)
        mediaController?.prepare()
        mediaController?.play()
        _currentSong.value = song
    }

    fun togglePlayPause() {
        if (mediaController?.isPlaying == true) {
            mediaController?.pause()
        } else {
            mediaController?.play()
        }
    }
    
    fun skipToNext() {
        mediaController?.seekToNext()
    }
    
    fun skipToPrevious() {
        mediaController?.seekToPrevious()
    }
    
    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
    }
    
    fun toggleShuffle() {
        val newMode = !(_shuffleMode.value)
        mediaController?.shuffleModeEnabled = newMode
        _shuffleMode.value = newMode
    }
    
    fun toggleRepeat() {
        val newMode = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        mediaController?.repeatMode = newMode
        _repeatMode.value = newMode
    }
    
    fun startSleepTimer(minutes: Int) {
        sleepTimer.startTimer(minutes) {
            // Pause playback when timer completes
            mediaController?.pause()
        }
    }
    
    fun cancelSleepTimer() {
        sleepTimer.cancelTimer()
    }
    
    fun createPlaylist(name: String, icon: String? = null) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name, icon)
        }
    }
    
    fun deletePlaylist(playlist: com.example.musicapp.data.local.Playlist) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlist)
        }
    }
    
    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            playlistRepository.addSongToPlaylist(playlistId, songId)
        }
    }
    
    private fun loadRecentlyPlayed() {
        viewModelScope.launch {
            musicRepository.getRecentlyPlayedSongs().collect { songs ->
                _recentlyPlayedSongs.value = songs
            }
        }
    }
    
    private fun loadStats() {
        viewModelScope.launch {
            musicRepository.getPlaybackStatsFlow().collect { stats ->
                _playbackStats.value = stats
            }
        }
    }
    

    
    fun refreshForYou() {
        _forYouSongs.value = _songs.value.shuffled().take(10)
    }
    
    suspend fun getSongsInPlaylist(playlistId: Long): List<Song> {
        return playlistRepository.getSongsInPlaylist(playlistId)
    }
    
    override fun onCleared() {
        super.onCleared()
        autoRefreshJob?.cancel()
        mediaController?.release()
        mediaControllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        sleepTimer.cancelTimer()
    }
}

