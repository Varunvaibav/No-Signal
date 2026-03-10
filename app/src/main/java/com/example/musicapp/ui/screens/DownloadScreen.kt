package com.example.musicapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.*
import com.example.musicapp.worker.DownloadWorker
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadScreen(
    onBack: () -> Unit
) {
    var url by remember { mutableStateOf("") }
    var downloadStatus by remember { mutableStateOf("") }
    var isDownloading by remember { mutableStateOf(false) }
    var currentWorkId by remember { mutableStateOf<UUID?>(null) }
    val context = LocalContext.current
    val workManager = WorkManager.getInstance(context)
    
    // Observe work status
    currentWorkId?.let { workId ->
        val workInfo by workManager.getWorkInfoByIdLiveData(workId).observeAsState()
        
        LaunchedEffect(workInfo) {
            when (workInfo?.state) {
                WorkInfo.State.RUNNING -> {
                    downloadStatus = "Downloading..."
                    isDownloading = true
                }
                WorkInfo.State.SUCCEEDED -> {
                    downloadStatus = "Download completed! ✓"
                    isDownloading = false
                }
                WorkInfo.State.FAILED -> {
                    val errorMsg = workInfo?.outputData?.getString("error") ?: "Download failed. Please try again."
                    downloadStatus = errorMsg
                    isDownloading = false
                }
                WorkInfo.State.CANCELLED -> {
                    downloadStatus = "Download cancelled."
                    isDownloading = false
                }
                else -> {}
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Download Music") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Enter YouTube URL to download as MP3",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("YouTube URL") },
                placeholder = { Text("https://youtube.com/watch?v=...") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isDownloading,
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        var cleanUrl = url.trim()
                        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                            cleanUrl = "https://$cleanUrl"
                        }
                        
                        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                            .setInputData(workDataOf("url" to cleanUrl))
                            .setConstraints(
                                Constraints.Builder()
                                    .setRequiredNetworkType(NetworkType.CONNECTED)
                                    .build()
                            )
                            .build()
                        
                        workManager.enqueue(request)
                        currentWorkId = request.id
                        downloadStatus = "Starting download..."
                        isDownloading = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = url.isNotEmpty() && !isDownloading
            ) {
                Text(if (isDownloading) "Downloading..." else "Download")
            }
            
            if (downloadStatus.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Status:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = downloadStatus,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        
                        if (isDownloading) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "ℹ️ Download Info",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "• Downloads are saved to: Music/OfflineMusicApp/",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Format: MP3 (best quality)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Files will appear in your library automatically",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
