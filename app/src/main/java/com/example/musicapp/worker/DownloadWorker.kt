package com.example.musicapp.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString("url") ?: return@withContext Result.failure()

        setForeground(createForegroundInfo("Preparing download..."))

        try {
            // Use cache directory for temporary download to avoid permission issues
            val tempDir = File(applicationContext.cacheDir, "temp_downloads")
            if (!tempDir.exists()) {
                tempDir.mkdirs()
            }
            
            // Clean up old temp files
            tempDir.listFiles()?.forEach { it.delete() }

            val request = YoutubeDLRequest(url)
            request.addOption("-o", "${tempDir.absolutePath}/%(title)s.%(ext)s")
            request.addOption("-x") // Extract audio
            request.addOption("--audio-format", "mp3")
            request.addOption("--audio-quality", "0") // Best quality
            request.addOption("--no-playlist") // Download single video only
            request.addOption("--embed-thumbnail") // Embed album art
            request.addOption("--add-metadata") // Add metadata
            request.addOption("--restrict-filenames") // ASCII filenames to avoid filesystem issues

            // Execute download with progress callback
            YoutubeDL.getInstance().execute(request) { progress, _, line ->
                // Update notification with progress
                setForegroundAsync(createForegroundInfo("Downloading: $progress%"))
                
                // Update work progress
                setProgressAsync(workDataOf("progress" to progress.toFloat()))
            }

            // Move downloaded file to Music directory
            val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val downloadDir = File(musicDir, "OfflineMusicApp")
            if (!downloadDir.exists()) {
                downloadDir.mkdirs()
            }

            val downloadedFiles = tempDir.listFiles()?.filter { it.extension == "mp3" }
            if (downloadedFiles.isNullOrEmpty()) {
                throw Exception("No MP3 file found after download")
            }

            downloadedFiles.forEach { file ->
                val targetFile = File(downloadDir, file.name)
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                file.copyTo(targetFile, overwrite = true)
                file.delete()
                
                MediaScannerConnection.scanFile(
                    applicationContext,
                    arrayOf(targetFile.absolutePath),
                    arrayOf("audio/mpeg")
                ) { path, uri ->
                    android.util.Log.d("DownloadWorker", "Scanned: $path -> $uri")
                }
            }

            Result.success(workDataOf("message" to "Download completed!"))
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(workDataOf("error" to (e.message ?: "Download failed")))
        }
    }

    private fun createForegroundInfo(title: String): ForegroundInfo {
        val channelId = "download_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Music Downloads",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Shows progress of music downloads"
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Downloading Music")
            .setContentText(title)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return ForegroundInfo(
                1, 
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        }
        
        return ForegroundInfo(1, notification)
    }
}
