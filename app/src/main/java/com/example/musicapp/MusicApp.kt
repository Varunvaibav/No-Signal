package com.example.musicapp

import android.app.Application
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch

@HiltAndroidApp
class MusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            YoutubeDL.getInstance().init(this)
            // Update binaries in background to avoid NetworkOnMainThreadException
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                try {
                    YoutubeDL.getInstance().updateYoutubeDL(this@MusicApp, YoutubeDL.UpdateChannel.STABLE)
                } catch (e: Exception) {
                    Log.e("MusicApp", "failed to update youtubedl-android", e)
                }
            }
        } catch (e: YoutubeDLException) {
            Log.e("MusicApp", "failed to initialize youtubedl-android", e)
        }
    }
}
