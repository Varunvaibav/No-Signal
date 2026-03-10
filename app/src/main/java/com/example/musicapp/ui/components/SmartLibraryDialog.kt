package com.example.musicapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.musicapp.domain.LLMPlaylistGenerator
import com.example.musicapp.ui.viewmodel.MusicViewModel
import com.example.musicapp.ui.viewmodel.SettingsViewModel

@Composable
fun SmartLibraryDialog(
    onDismiss: () -> Unit,
    viewModel: MusicViewModel,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val apiKey by settingsViewModel.apiKey.collectAsState()
    val status by viewModel.analysisStatus.collectAsState()
    val debugLog by viewModel.debugLog.collectAsState()
    val hasApiKey = apiKey.isNotBlank()
    val clipboardManager = LocalClipboardManager.current

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clip(MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Smart Library",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                // Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    // API Key Status
                    if (!hasApiKey) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "No API Key Configured",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        "Please configure your Google Gemini API key in Settings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Status Section
                    Text(
                        "Status",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            when (val currentStatus = status) {
                                is LLMPlaylistGenerator.AnalysisStatus.Idle -> {
                                    Text("Ready to analyze", style = MaterialTheme.typography.bodyMedium)
                                }
                                is LLMPlaylistGenerator.AnalysisStatus.Processing -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Processing...", style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { currentStatus.progress },
                                        modifier = Modifier.fillMaxWidth().height(4.dp),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(currentStatus.message, style = MaterialTheme.typography.bodySmall)
                                }
                                is LLMPlaylistGenerator.AnalysisStatus.Success -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(currentStatus.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                is LLMPlaylistGenerator.AnalysisStatus.Error -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(currentStatus.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Actions Section
                    if (hasApiKey) {
                        Text(
                            "Analysis",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.analyzeNewSongs(apiKey) },
                                modifier = Modifier.weight(1f),
                                enabled = status !is LLMPlaylistGenerator.AnalysisStatus.Processing
                            ) {
                                Text("Analyze New")
                            }
                            Button(
                                onClick = { viewModel.analyzeLibrary(apiKey) },
                                modifier = Modifier.weight(1f),
                                enabled = status !is LLMPlaylistGenerator.AnalysisStatus.Processing
                            ) {
                                Text("Full Analysis")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            "Playlists",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.generateAIPlaylists(apiKey) },
                                modifier = Modifier.weight(1f),
                                enabled = status !is LLMPlaylistGenerator.AnalysisStatus.Processing
                            ) {
                                Text("AI Playlists")
                            }
                            Button(
                                onClick = { viewModel.generateLocalPlaylists() },
                                modifier = Modifier.weight(1f),
                                enabled = status !is LLMPlaylistGenerator.AnalysisStatus.Processing
                            ) {
                                Text("Smart (Local)")
                            }
                        }
                        
                        if (status is LLMPlaylistGenerator.AnalysisStatus.Processing) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.cancelAnalysis() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Cancel Operation")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Debug Logs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Debug Logs", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(debugLog))
                            }
                        ) {
                            Text("Copy")
                        }
                    }
                    
                    val scrollState = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(
                                text = debugLog.ifEmpty { "Waiting for logs..." },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                color = Color(0xFF00FF00), // Matrix green for terminal feel
                                modifier = Modifier.verticalScroll(scrollState)
                            )
                        }
                        // Custom Scrollbar
                        androidx.compose.animation.AnimatedVisibility(
                            visible = scrollState.maxValue > 0,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(Color.White.copy(alpha = 0.1f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(fraction = if (scrollState.maxValue == 0) 1f else 1f / (scrollState.maxValue + 1000) * 1000) // Rough approximation
                                        .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
