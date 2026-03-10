package com.example.musicapp.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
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
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.musicapp.data.model.Song
import com.example.musicapp.ui.components.MiniPlayer
import com.example.musicapp.ui.components.SmartLibraryDialog
import com.example.musicapp.ui.viewmodel.MusicViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState


import com.example.musicapp.ui.components.SongItem
import com.example.musicapp.ui.components.HorizontalSongItem
import com.example.musicapp.ui.components.PlaylistCard

@Composable
fun SectionHeader(
    title: String, 
    modifier: Modifier = Modifier,
    onRefresh: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        
        if (onRefresh != null) {
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    onSongClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
    onDiscoverClick: () -> Unit,
    onSettingsClick: () -> Unit = {}
) {
    val songs by viewModel.songs.collectAsState()
    val playlists by viewModel.playlists.collectAsState(initial = emptyList())
    val analyzedSongIds by viewModel.analyzedSongIds.collectAsState()
    
    val permissionState = rememberPermissionState(
        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    )

    LaunchedEffect(permissionState.status) {
        if (!permissionState.status.isGranted) {
            permissionState.launchPermissionRequest()
        } else {
            viewModel.loadSongs()
        }
    }

    val folderLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.importMusicFromFolder(it) }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Library", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    var showSortMenu by remember { mutableStateOf(false) }
                    
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Sort,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Title (A-Z)") },
                            onClick = {
                                viewModel.setSortOption(com.example.musicapp.data.repository.SortOption.TITLE_ASC)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Title (Z-A)") },
                            onClick = {
                                viewModel.setSortOption(com.example.musicapp.data.repository.SortOption.TITLE_DESC)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Artist (A-Z)") },
                            onClick = {
                                viewModel.setSortOption(com.example.musicapp.data.repository.SortOption.ARTIST_ASC)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Recently Added") },
                            onClick = {
                                viewModel.setSortOption(com.example.musicapp.data.repository.SortOption.DATE_ADDED_DESC)
                                showSortMenu = false
                            }
                        )
                    }
                    
                    IconButton(onClick = { folderLauncher.launch(null) }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Folder,
                            contentDescription = "Import Folder",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
                    var playlistName by remember { mutableStateOf("") }
                    
                    IconButton(onClick = { showCreatePlaylistDialog = true }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.PlaylistAdd,
                            contentDescription = "Create Playlist",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    var showSmartLibraryDialog by remember { mutableStateOf(false) }
                    IconButton(onClick = { showSmartLibraryDialog = true }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Star, 
                            contentDescription = "Smart Library",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (showSmartLibraryDialog) {
                        SmartLibraryDialog(
                            onDismiss = { showSmartLibraryDialog = false },
                            viewModel = viewModel
                        )
                    }
                    
                    if (showCreatePlaylistDialog) {
                        var playlistIcon by remember { mutableStateOf("") }
                        
                        AlertDialog(
                            onDismissRequest = { showCreatePlaylistDialog = false },
                            title = { Text("Create Playlist") },
                            text = {
                                Column {
                                    OutlinedTextField(
                                        value = playlistName,
                                        onValueChange = { playlistName = it },
                                        label = { Text("Playlist Name") },
                                        singleLine = true
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = playlistIcon,
                                        onValueChange = { playlistIcon = it },
                                        label = { Text("Icon (Emoji)") },
                                        placeholder = { Text("e.g. 🎵") },
                                        singleLine = true
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        if (playlistName.isNotBlank()) {
                                            viewModel.createPlaylist(playlistName, playlistIcon.ifBlank { null })
                                            playlistName = ""
                                            showCreatePlaylistDialog = false
                                        }
                                    }
                                ) {
                                    Text("Create")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                    
                    IconButton(onClick = onDownloadClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Add,
                            contentDescription = "Download Music",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        val currentSong by viewModel.currentSong.collectAsState()
        val isPlaying by viewModel.isPlaying.collectAsState()
        
        Box(modifier = Modifier.fillMaxSize()) {
            // Main content
            if (permissionState.status.isGranted) {
                val searchQuery by viewModel.searchQuery.collectAsState()
                val selectedMetadata by viewModel.selectedSongMetadata.collectAsState()
                
                // Metadata Dialog (outside LazyColumn for proper composition)
                if (selectedMetadata != null) {
                    com.example.musicapp.ui.components.SongMetadataDialog(
                        metadata = selectedMetadata!!,
                        onDismiss = { viewModel.clearSelectedSongMetadata() }
                    )
                }
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(bottom = if (currentSong != null) 72.dp else 0.dp)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                // Search Bar
                item {
                    val searchResults by viewModel.searchResults.collectAsState()
                    var active by remember { mutableStateOf(false) }

                    androidx.compose.material3.SearchBar(
                        query = searchQuery,
                        onQueryChange = { viewModel.searchSongs(it) },
                        onSearch = { active = false },
                        active = active,
                        onActiveChange = { active = it },
                        placeholder = { Text("Search songs, artists, albums...") },
                        leadingIcon = {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Search,
                                contentDescription = "Search"
                            )
                        },
                        trailingIcon = {
                            if (active) {
                                IconButton(onClick = {
                                    if (searchQuery.isNotEmpty()) {
                                        viewModel.searchSongs("")
                                    } else {
                                        active = false
                                    }
                                }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.Clear,
                                        contentDescription = "Close"
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (searchResults.isNotEmpty()) {
                            androidx.compose.foundation.lazy.LazyColumn {
                                items(searchResults) { song ->
                                    ListItem(
                                        headlineContent = { Text(song.title) },
                                        supportingContent = { Text("${song.artist} • ${song.album}") },
                                        leadingContent = {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(song.albumArtUri)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        },
                                        modifier = Modifier.clickable {
                                            viewModel.playSong(song)
                                            onSongClick()
                                            active = false
                                            viewModel.searchSongs("") // Optional: Clear search after selection
                                        }
                                    )
                                }
                            }
                        } else if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No results found")
                            }
                        }
                    }
                }
                
                // Stats Section
                item {
                    val stats by viewModel.playbackStats.collectAsState()
                    stats?.let { playbackStats ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "📊 Your Stats",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${playbackStats.totalPlays}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Songs Played",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                    Column {
                                        val hours = playbackStats.totalListeningTimeMs / (1000 * 60 * 60)
                                        val minutes = (playbackStats.totalListeningTimeMs / (1000 * 60)) % 60
                                        Text(
                                            text = "${hours}h ${minutes}m",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Listening Time",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "${songs.size}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "In Library",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                playbackStats.mostPlayedSong?.let { mostPlayed ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "🎵 Most Played: ${mostPlayed.songTitle} (${mostPlayed.playCount} plays)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
                
                // For You Section
                item {
                    val forYouSongs by viewModel.forYouSongs.collectAsState()
                    if (forYouSongs.isNotEmpty()) {
                        SectionHeader(
                            title = "For You",
                            onRefresh = { viewModel.refreshForYou() }
                        )
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            items(forYouSongs, key = { it.id }) { song ->
                                HorizontalSongItem(
                                    song = song,
                                    onClick = {
                                        viewModel.playSong(song)
                                        onSongClick()
                                    },
                                    playlists = playlists,
                                    onAddToPlaylist = { playlistId, songId ->
                                        viewModel.addSongToPlaylist(playlistId, songId)
                                    }
                                )
                            }
                        }
                    }
                }

                // Recently Played Section
                item {
                    val recentlyPlayed by viewModel.recentlyPlayedSongs.collectAsState()
                    if (recentlyPlayed.isNotEmpty()) {
                        SectionHeader(title = "Recently Played")
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            items(recentlyPlayed, key = { it.id }) { song ->
                                HorizontalSongItem(
                                    song = song,
                                    onClick = {
                                        val index = recentlyPlayed.indexOf(song)
                                        viewModel.playAll(recentlyPlayed, index)
                                        onSongClick()
                                    },
                                    playlists = playlists,
                                    onAddToPlaylist = { playlistId, songId ->
                                        viewModel.addSongToPlaylist(playlistId, songId)
                                    }
                                )
                            }
                        }
                    }
                }

                // Discover Section
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(onClick = onDiscoverClick),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "🎵 Discover",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Artist & Album Playlists",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Playlists Section
                item {
                    val allPlaylists by viewModel.playlists.collectAsState(initial = emptyList())
                    // Filter to show only user-created playlists
                    val userPlaylists = allPlaylists.filter { it.isUserCreated }
                    if (userPlaylists.isNotEmpty()) {
                        SectionHeader(title = "Your Playlists")
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            items(userPlaylists, key = { it.id }) { playlist ->
                                PlaylistCard(
                                    playlist = playlist,
                                    onClick = { onPlaylistClick(playlist.id) },
                                    onDelete = { viewModel.deletePlaylist(playlist) }
                                )
                            }
                        }
                    }
                }

                // All Songs Section
                item {
                    SectionHeader(title = "All Songs")
                }
                items(songs, key = { it.id }) { song ->
                    SongItem(
                        song = song,
                        onClick = {
                            // Play all songs starting from this one
                            val index = songs.indexOf(song)
                            viewModel.playAll(songs, index)
                            onSongClick()
                        },
                        playlists = playlists,
                        analyzedSongIds = analyzedSongIds,
                        onAddToPlaylist = { playlistId, songId ->
                            viewModel.addSongToPlaylist(playlistId, songId)
                        },
                        onClearAiData = { songId ->
                            viewModel.clearSongLlmData(songId)
                        },
                        onViewAiMetadata = { songId ->
                            viewModel.getSongMetadata(songId)
                        }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Permission required to access music.")
            }
        }
        
        // Mini Player at bottom
        if (currentSong != null) {
            MiniPlayer(
                song = currentSong!!,
                isPlaying = isPlaying,
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onNextClick = { viewModel.skipToNext() },
                onClick = onSongClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }
}
}
