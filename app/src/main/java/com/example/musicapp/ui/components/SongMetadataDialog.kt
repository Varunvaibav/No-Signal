package com.example.musicapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.musicapp.data.local.SongMetadata

@Composable
fun SongMetadataDialog(
    metadata: SongMetadata,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI Metadata") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetadataItem("Corrected Title", metadata.correctedTitle)
                MetadataItem("Corrected Artist", metadata.correctedArtist)
                MetadataItem("Genre", metadata.genre)
                MetadataItem("Sub-Genre", metadata.subGenre)
                MetadataItem("Decade", metadata.decade)
                MetadataItem("Mood", metadata.mood)
                MetadataItem("Mood Tags", metadata.moodTags)
                MetadataItem("Energy Level", metadata.energyLevel)
                MetadataItem("Year", metadata.year)
                MetadataItem("Language", metadata.language)
                MetadataItem("Movie Name", metadata.movieName)
                MetadataItem("Instrumentation", metadata.instrumentation)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun MetadataItem(label: String, value: String?) {
    if (!value.isNullOrBlank()) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
