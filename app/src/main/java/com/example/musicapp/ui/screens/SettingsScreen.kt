package com.example.musicapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.musicapp.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val apiKey by viewModel.apiKey.collectAsState()
    val autoRefreshInterval by viewModel.autoRefreshInterval.collectAsState()
    val llmBatchSize by viewModel.llmBatchSize.collectAsState()
    
    var apiKeyInput by remember { mutableStateOf(apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // API Configuration Section
            Text(
                "API Configuration",
                style = MaterialTheme.typography.titleLarge
            )
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Google Gemini API Key",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Get your FREE API key at aistudio.google.com/apikey",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("API Key") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    if (showApiKey) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    "Toggle visibility"
                                )
                            }
                        },
                        singleLine = true
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveApiKey(apiKeyInput)
                                showSaveSuccess = true
                            },
                            modifier = Modifier.weight(1f),
                            enabled = apiKeyInput.isNotBlank()
                        ) {
                            Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save")
                        }
                        
                        if (apiKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearApiKey()
                                    apiKeyInput = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Clear")
                            }
                        }
                    }
                    
                    if (showSaveSuccess) {
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(2000)
                            showSaveSuccess = false
                        }
                        Text(
                            "✓ API key saved securely",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    HorizontalDivider()
                    
                    Text(
                        "Manage AI Data",
                        style = MaterialTheme.typography.titleMedium
                    )
                    
                    val musicViewModel: com.example.musicapp.ui.viewmodel.MusicViewModel = hiltViewModel()
                    var showClearConfirm by remember { mutableStateOf(false) }
                    
                    Button(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Filled.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear All AI Data")
                    }
                    
                    if (showClearConfirm) {
                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            title = { Text("Clear All AI Data?") },
                            text = { Text("This will delete all AI-generated metadata and playlists. This action cannot be undone.") },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        musicViewModel.clearAllLlmData()
                                        showClearConfirm = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Clear All")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearConfirm = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }

            // App Preferences Section
            Text(
                "App Preferences",
                style = MaterialTheme.typography.titleLarge
            )
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Auto-refresh interval
                    Text(
                        "Auto-refresh Stats",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Automatically refresh statistics on home screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    val refreshOptions = listOf(
                        0L to "Disabled",
                        10000L to "10 seconds",
                        30000L to "30 seconds",
                        60000L to "1 minute"
                    )
                    
                    refreshOptions.forEach { (interval, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = autoRefreshInterval == interval,
                                onClick = { viewModel.saveAutoRefreshInterval(interval) }
                            )
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    
                    Divider()
                    
                    // LLM Batch Size
                    Text(
                        "LLM Batch Size: $llmBatchSize songs",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Songs per batch (higher = faster, fewer API calls)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Slider(
                        value = llmBatchSize.toFloat(),
                        onValueChange = { viewModel.saveLlmBatchSize(it.toInt()) },
                        valueRange = 10f..50f,
                        steps = 7,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("10", style = MaterialTheme.typography.bodySmall)
                        Text("50", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // About Section
            Text(
                "About",
                style = MaterialTheme.typography.titleLarge
            )
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Music App",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Version 1.0.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "AI-powered music player with smart playlists",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
