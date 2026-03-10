package com.example.musicapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.media3.common.Player
import com.example.musicapp.ui.viewmodel.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val duration by viewModel.duration.collectAsState()

    if (currentSong == null) {
        LaunchedEffect(Unit) {
            onBack()
        }
        return
    }

    Scaffold(
        containerColor = Color.Black, // Deep dark background
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        "Now Playing", 
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.titleSmall
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    var showSleepTimerDialog by remember { mutableStateOf(false) }
                    val sleepTimerActive by viewModel.sleepTimerActive.collectAsState()
                    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsState()
                    
                    IconButton(onClick = { showSleepTimerDialog = true }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Timer,
                            contentDescription = "Sleep Timer",
                            tint = if (sleepTimerActive) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    
                    if (showSleepTimerDialog) {
                        AlertDialog(
                            onDismissRequest = { showSleepTimerDialog = false },
                            title = { Text("Sleep Timer") },
                            text = {
                                Column {
                                    if (sleepTimerActive) {
                                        Text("Timer active: ${formatTime(sleepTimerRemaining)} remaining")
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                viewModel.cancelSleepTimer()
                                                showSleepTimerDialog = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Cancel Timer")
                                        }
                                    } else {
                                        Text("Set music to stop after:")
                                        Spacer(modifier = Modifier.height(16.dp))
                                        listOf(5, 15, 30, 45, 60).forEach { minutes ->
                                            Button(
                                                onClick = {
                                                    viewModel.startSleepTimer(minutes)
                                                    showSleepTimerDialog = false
                                                },
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            ) {
                                                Text("$minutes minutes")
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showSleepTimerDialog = false }) {
                                    Text("Close")
                                }
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Album Art with Shadow
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .shadow(elevation = 24.dp, shape = RoundedCornerShape(24.dp), clip = false)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(currentSong?.albumArtUri)
                        .crossfade(true)
                        .error(android.R.drawable.ic_menu_gallery)
                        .build(),
                    contentDescription = "Album Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.DarkGray)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Song Info
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = currentSong?.title ?: "Unknown Title",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentSong?.artist ?: "Unknown Artist",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Custom Seekbar - Smooth and responsive
            var isDragging by remember { mutableStateOf(false) }
            var dragProgress by remember { mutableFloatStateOf(0f) }
            
            // Animate progress for smoothness
            val animatedProgress by animateFloatAsState(
                targetValue = if (isDragging) dragProgress else {
                    if (duration > 0) currentPosition.toFloat() / duration else 0f
                },
                animationSpec = if (isDragging) {
                    tween(durationMillis = 0) // Instant when dragging
                } else {
                    tween(durationMillis = 100, easing = LinearEasing) // Smooth when playing
                },
                label = "seekbar_progress"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                isDragging = true
                                val progress = (offset.x / size.width).coerceIn(0f, 1f)
                                dragProgress = progress
                                
                                tryAwaitRelease()
                                
                                if (duration > 0) {
                                    val seekPosition = (dragProgress * duration).toLong()
                                    viewModel.seekTo(seekPosition)
                                }
                                isDragging = false
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val progress = (offset.x / size.width).coerceIn(0f, 1f)
                                dragProgress = progress
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val progress = (change.position.x / size.width).coerceIn(0f, 1f)
                                dragProgress = progress
                            },
                            onDragEnd = {
                                if (duration > 0) {
                                    val seekPosition = (dragProgress * duration).toLong()
                                    viewModel.seekTo(seekPosition)
                                }
                                isDragging = false
                            }
                        )
                    }
            ) {
                // Background track
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.Center)
                ) {
                    // Inactive track
                    drawRoundRect(
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                    )
                    
                    // Active track with smooth animation
                    drawRoundRect(
                        color = androidx.compose.ui.graphics.Color.White,
                        size = androidx.compose.ui.geometry.Size(
                            width = this.size.width * animatedProgress,
                            height = this.size.height
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                    )
                }
                
                // Smaller thumb (20dp instead of 48dp)
                val thumbSize = 20.dp
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center) // Center vertically
                ) {
                    val trackWidth = maxWidth - thumbSize
                    Box(
                        modifier = Modifier
                            .offset(x = trackWidth * animatedProgress)
                            .size(thumbSize)
                            .align(Alignment.CenterStart) // Align to center vertically
                            .background(Color.White, shape = androidx.compose.foundation.shape.CircleShape)
                            .shadow(4.dp, shape = androidx.compose.foundation.shape.CircleShape)
                    )
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(currentPosition),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
                Text(
                    text = formatTime(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle Button
                IconButton(onClick = { viewModel.toggleShuffle() }) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (viewModel.shuffleMode.collectAsState().value) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f)
                    )
                }

                IconButton(onClick = { viewModel.skipToPrevious() }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(36.dp),
                        tint = Color.White
                    )
                }

                FilledIconButton(
                    onClick = { viewModel.togglePlayPause() },
                    modifier = Modifier.size(80.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(40.dp),
                        tint = Color.Black
                    )
                }

                IconButton(onClick = { viewModel.skipToNext() }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(36.dp),
                        tint = Color.White
                    )
                }

                // Repeat Button
                val repeatMode by viewModel.repeatMode.collectAsState()
                IconButton(onClick = { viewModel.toggleRepeat() }) {
                    Icon(
                        imageVector = when (repeatMode) {
                            Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                            else -> Icons.Default.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f)
                    )
                }
            }


            Spacer(modifier = Modifier.height(24.dp))

            // Queue Preview (Up Next)
            val queue by viewModel.queue.collectAsState()
            val currentSongSnapshot = currentSong
            val upNextSongs = remember(queue, currentSongSnapshot) {
                if (currentSongSnapshot != null && queue.isNotEmpty()) {
                    val currentIndex = queue.indexOfFirst { it.id == currentSongSnapshot.id }
                    if (currentIndex >= 0 && currentIndex < queue.size - 1) {
                        queue.subList(currentIndex + 1, queue.size)
                    } else {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }
            
            if (upNextSongs.isNotEmpty()) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(upNextSongs) { song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clickable { viewModel.playSong(song) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(song.albumArtUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.DarkGray),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (song.id == currentSong?.id) MaterialTheme.colorScheme.primary else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.6f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}
