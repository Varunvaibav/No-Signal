package com.example.musicapp.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.musicapp.data.local.Playlist
import com.example.musicapp.data.model.Song

@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlaylistSelected: (Long) -> Unit
) {
    val targetPlaylists = playlists.filter { it.isUserCreated }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            if (targetPlaylists.isEmpty()) {
                Text("No playlists yet. Create one first!")
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp)
                ) {
                    items(targetPlaylists.size) { index ->
                        val playlist = targetPlaylists[index]
                        TextButton(
                            onClick = { onPlaylistSelected(playlist.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(playlist.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    song: Song, 
    onClick: () -> Unit,
    playlists: List<Playlist>,
    analyzedSongIds: Set<Long>,
    onAddToPlaylist: (Long, Long) -> Unit,
    onClearAiData: (Long) -> Unit,
    onViewAiMetadata: (Long) -> Unit
) {
    var showPlaylistMenu by remember { mutableStateOf(false) }
    val hasAiData = analyzedSongIds.contains(song.id)
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showPlaylistMenu = true }
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(song.albumArtUri)
                .crossfade(true)
                .error(android.R.drawable.ic_menu_gallery)
                .build(),
            contentDescription = "Album Art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.DarkGray)
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasAiData) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "✨",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
    
    // Song Options Menu
    if (showPlaylistMenu) {
        AlertDialog(
            onDismissRequest = { showPlaylistMenu = false },
            title = { Text("Song Options") },
            text = {
                Column {
                    if (hasAiData) {
                        TextButton(
                            onClick = {
                                onViewAiMetadata(song.id)
                                showPlaylistMenu = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("View AI Metadata")
                        }
                        
                        TextButton(
                            onClick = {
                                onClearAiData(song.id)
                                showPlaylistMenu = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear AI Data")
                        }
                        HorizontalDivider()
                    }
                    
                    Text("Add to Playlist:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 8.dp))
                    
                    val userPlaylists = playlists.filter { it.isUserCreated }
                    if (userPlaylists.isEmpty()) {
                        Text("No playlists yet. Create one first!")
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier.heightIn(max = 200.dp)
                        ) {
                            items(userPlaylists.size) { index ->
                                val playlist = userPlaylists[index]
                                TextButton(
                                    onClick = {
                                        onAddToPlaylist(playlist.id, song.id)
                                        showPlaylistMenu = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(playlist.name, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistMenu = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HorizontalSongItem(
    song: Song, 
    onClick: () -> Unit,
    playlists: List<Playlist>,
    onAddToPlaylist: (Long, Long) -> Unit
) {
    var showPlaylistMenu by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .width(140.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showPlaylistMenu = true }
            )
            .padding(8.dp)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(song.albumArtUri)
                .crossfade(true)
                .build(),
            contentDescription = song.title,
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    
    if (showPlaylistMenu) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showPlaylistMenu = false },
            onPlaylistSelected = { playlistId ->
                onAddToPlaylist(playlistId, song.id)
                showPlaylistMenu = false
            }
        )
    }
}
