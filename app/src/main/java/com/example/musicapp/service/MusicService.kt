package com.example.musicapp.service

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MusicService : MediaSessionService() {

    @Inject
    lateinit var player: ExoPlayer
    
    @Inject
    lateinit var musicRepository: com.example.musicapp.data.repository.MusicRepository

    private var mediaSession: MediaSession? = null
    
    // Stats tracking
    private var currentSongId: String? = null
    private var startTime: Long = 0
    private var accumulatedTime: Long = 0
    private val serviceScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSession.Builder(this, player).build()
        
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                recordCurrentSongPlay()
                
                currentSongId = mediaItem?.mediaId
                accumulatedTime = 0
                if (player.isPlaying) {
                    startTime = System.currentTimeMillis()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    startTime = System.currentTimeMillis()
                } else {
                    if (startTime > 0) {
                        accumulatedTime += System.currentTimeMillis() - startTime
                    }
                }
            }
        })
    }
    
    private fun recordCurrentSongPlay() {
        val songIdStr = currentSongId ?: return
        if (accumulatedTime < 1000) return // Ignore plays less than 1 second
        
        // Add current session time if still playing (edge case)
        if (player.isPlaying && startTime > 0) {
            accumulatedTime += System.currentTimeMillis() - startTime
            startTime = System.currentTimeMillis()
        }
        
        val finalTime = accumulatedTime
        serviceScope.launch {
            try {
                val songId = songIdStr.toLongOrNull()
                if (songId != null) {
                    // We need to fetch the song object to record play. 
                    // This is a bit inefficient, ideally recordPlay should take ID.
                    // But for now, let's fetch it.
                    val songs = musicRepository.getAllSongs()
                    val song = songs.find { it.id == songId }
                    if (song != null) {
                        musicRepository.recordPlay(song, finalTime)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        recordCurrentSongPlay()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Record current play before stopping
        recordCurrentSongPlay()
        
        val player = mediaSession?.player
        // Stop service when app is removed from recents
        // This ensures no background tasks continue running
        if (player?.playWhenReady == false || player?.mediaItemCount == 0) {
            // If not playing, stop immediately
            stopSelf()
        } else {
            // If playing, pause first then stop after a short delay
            player?.pause()
            // Give time for pause to complete, then stop
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                stopSelf()
            }, 500)
        }
        super.onTaskRemoved(rootIntent)
    }
}
