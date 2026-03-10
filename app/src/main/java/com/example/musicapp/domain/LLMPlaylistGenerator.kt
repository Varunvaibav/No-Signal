package com.example.musicapp.domain

import com.example.musicapp.data.local.SongMetadataDao
import com.example.musicapp.data.local.SongMetadata
import com.example.musicapp.data.model.Song
import com.example.musicapp.data.repository.MusicRepository
import com.example.musicapp.data.repository.PlaylistRepository
import com.example.musicapp.data.repository.SettingsRepository
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LLMPlaylistGenerator @Inject constructor(
    private val songMetadataDao: SongMetadataDao,
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val settingsRepository: SettingsRepository
) {

    private val okHttpClient = OkHttpClient()

    sealed class AnalysisStatus {
        object Idle : AnalysisStatus()
        data class Processing(val progress: Float, val message: String) : AnalysisStatus()
        data class Success(val message: String) : AnalysisStatus()
        data class Error(val message: String) : AnalysisStatus()
    }

    private val _analysisStatus = MutableStateFlow<AnalysisStatus>(AnalysisStatus.Idle)
    val analysisStatus: StateFlow<AnalysisStatus> = _analysisStatus.asStateFlow()

    private val _debugLog = MutableStateFlow("")
    val debugLog: StateFlow<String> = _debugLog.asStateFlow()
    
    fun setStatus(status: AnalysisStatus) {
        _analysisStatus.value = status
    }

    private fun log(message: String) {
        _debugLog.value += "$message\n"
        println("LLM_DEBUG: $message")
    }

    suspend fun analyzeLibrary(apiKey: String, incremental: Boolean = false, generatePlaylists: Boolean = true) = withContext(Dispatchers.IO) {
        try {
            _analysisStatus.value = AnalysisStatus.Processing(0f, "Starting analysis...")
            _debugLog.value = "Starting analysis (Incremental: $incremental)...\n"

            val allSongs = musicRepository.getAllSongs()
            log("Found ${allSongs.size} songs in library.")

            val songsToAnalyze = if (incremental) {
                val existingIds = songMetadataDao.getAllAnalyzedSongIds().toSet()
                allSongs.filter { it.id !in existingIds }
            } else {
                allSongs
            }

            if (songsToAnalyze.isEmpty() && incremental) {
                log("No new songs to analyze.")
            } else if (songsToAnalyze.isEmpty() && !incremental) {
                _analysisStatus.value = AnalysisStatus.Error("No songs found in library")
                log("Error: No songs found")
                return@withContext
            } else {
                log("Fetching available models...")
                val modelName = fetchAvailableModel(apiKey)
                log("Selected model: $modelName")
                
                log("Analyzing ${songsToAnalyze.size} songs...")
                analyzeSongs(apiKey, songsToAnalyze, modelName)
            }

            // Check for cancellation
            if (!kotlin.coroutines.coroutineContext.isActive) {
                log("Analysis cancelled.")
                _analysisStatus.value = AnalysisStatus.Idle
                return@withContext
            }

            // Generate playlists after analysis ONLY if requested
            if (generatePlaylists) {
                val allMetadata = songMetadataDao.getAllMetadata()
                if (allMetadata.isNotEmpty()) {
                    val modelName = fetchAvailableModel(apiKey)
                    generatePlaylists(apiKey, allMetadata, modelName)
                }
            }

            _analysisStatus.value = AnalysisStatus.Success("Analysis complete!")
        } catch (e: kotlinx.coroutines.CancellationException) {
            log("Analysis cancelled.")
            _analysisStatus.value = AnalysisStatus.Idle
        } catch (e: Exception) {
            log("Error: ${e.message}")
            e.printStackTrace()
            _analysisStatus.value = AnalysisStatus.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun generateAIPlaylists(apiKey: String) = withContext(Dispatchers.IO) {
        try {
            _analysisStatus.value = AnalysisStatus.Processing(0f, "Generating AI playlists...")
            _debugLog.value = "Starting AI playlist generation...\n"

            val allMetadata = songMetadataDao.getAllMetadata()
            if (allMetadata.isEmpty()) {
                _analysisStatus.value = AnalysisStatus.Error("No metadata found. Analyze library first.")
                log("Error: No metadata found")
                return@withContext
            }

            log("Fetching available models...")
            val modelName = fetchAvailableModel(apiKey)
            log("Selected model: $modelName")
            
            generatePlaylists(apiKey, allMetadata, modelName)
            
            _analysisStatus.value = AnalysisStatus.Success("Playlist generation complete!")
        } catch (e: Exception) {
            log("Error: ${e.message}")
            e.printStackTrace()
            _analysisStatus.value = AnalysisStatus.Error(e.message ?: "Unknown error")
        }
    }

    private suspend fun fetchAvailableModel(apiKey: String): String = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey")
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                log("Failed to list models: ${response.code} - $responseBody")
                return@withContext "gemini-pro" // Fallback
            }

            val json = JSONObject(responseBody)
            val models = json.getJSONArray("models")
            val availableModels = mutableListOf<String>()
            
            for (i in 0 until models.length()) {
                val model = models.getJSONObject(i)
                val name = model.getString("name").replace("models/", "")
                if (model.optJSONArray("supportedGenerationMethods")?.toString()?.contains("generateContent") == true) {
                    availableModels.add(name)
                }
            }
            
            log("Available models: $availableModels")

            // Priority list for "cheap" and efficient models
            return@withContext when {
                availableModels.contains("gemini-2.0-flash-lite") -> "gemini-2.0-flash-lite"
                availableModels.contains("gemini-2.0-flash-lite-001") -> "gemini-2.0-flash-lite-001"
                availableModels.contains("gemini-1.5-flash") -> "gemini-1.5-flash"
                availableModels.contains("gemini-1.5-flash-001") -> "gemini-1.5-flash-001"
                availableModels.contains("gemini-2.5-flash") -> "gemini-2.5-flash"
                availableModels.contains("gemini-2.0-flash") -> "gemini-2.0-flash"
                availableModels.contains("gemini-pro") -> "gemini-pro"
                else -> availableModels.firstOrNull { it.contains("flash") } ?: availableModels.firstOrNull { it.startsWith("gemini") } ?: "gemini-pro"
            }
        } catch (e: Exception) {
            log("Error fetching models: ${e.message}")
            return@withContext "gemini-pro" // Fallback
        }
    }

    private suspend fun analyzeSongs(apiKey: String, songs: List<Song>, modelName: String) {
        val batchSize = settingsRepository.getLlmBatchSize()
        val maxBatches = 20
        val songsToProcess = songs.take(batchSize * maxBatches)
        val batches = songsToProcess.chunked(batchSize)
        val totalBatches = batches.size

        log("Using batch size: $batchSize (processing ${songsToProcess.size} songs in $totalBatches batches)")

        val allMetadata = mutableListOf<SongMetadata>()

        // Initialize Gemini Model
        val config = if (modelName.contains("flash")) {
            generationConfig {
                temperature = 0.7f
                responseMimeType = "application/json"
            }
        } else {
            generationConfig {
                temperature = 0.7f
            }
        }

        val generativeModel = GenerativeModel(
            modelName = modelName,
            apiKey = apiKey,
            generationConfig = config
        )

        batches.forEachIndexed { index, batch ->
            // Check for cancellation
            if (!kotlin.coroutines.coroutineContext.isActive) return

            val progress = 0.1f + (0.7f * (index.toFloat() / totalBatches))
            _analysisStatus.value = AnalysisStatus.Processing(progress, "Analyzing batch ${index + 1}/$totalBatches...")
            log("Processing batch ${index + 1}/$totalBatches...")

            val prompt = buildMetadataPrompt(batch)
            try {
                val response = generativeModel.generateContent(prompt)
                val responseJson = response.text ?: "{}"
                log("Raw Metadata Response for batch ${index + 1}: $responseJson")
                
                val metadataList = parseMetadataResponse(responseJson)
                
                // Save immediately to avoid memory pressure and data loss
                if (metadataList.isNotEmpty()) {
                    songMetadataDao.insertAllMetadata(metadataList)
                    log("Saved ${metadataList.size} metadata items to DB.")
                    allMetadata.addAll(metadataList) // Keep track for playlist generation if needed, or query DB later
                }
                
                log("Parsed ${metadataList.size} metadata items.")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                log("Error processing batch $index: ${e.message}")
                e.printStackTrace()
            }
        }

        // No need to save all at once anymore
        // if (allMetadata.isNotEmpty()) { ... }
    }

    private suspend fun generatePlaylists(apiKey: String, metadata: List<SongMetadata>, modelName: String) {
        _analysisStatus.value = AnalysisStatus.Processing(0.8f, "Generating playlists...")
        log("=== PLAYLIST GENERATION STARTED ===")
        log("Generating playlists from ${metadata.size} songs...")
        log("Model: $modelName")

        val config = if (modelName.contains("flash")) {
            generationConfig {
                temperature = 0.7f
                responseMimeType = "application/json"
            }
        } else {
            generationConfig {
                temperature = 0.7f
            }
        }

        val generativeModel = GenerativeModel(
            modelName = modelName,
            apiKey = apiKey,
            generationConfig = config
        )

        val summaryBatchSize = 1000
        val batches = metadata.chunked(summaryBatchSize)
        
        log("Processing ${batches.size} batch(es) for playlist generation")

        batches.forEachIndexed { index, batch ->
            // Check for cancellation
            if (!kotlin.coroutines.coroutineContext.isActive) return

            log("Generating playlists for batch ${index + 1} (size: ${batch.size})...")
            val prompt = buildPlaylistPrompt(batch)
            log("Prompt length: ${prompt.length} characters")
            try {
                val response = generativeModel.generateContent(prompt)
                val responseJson = response.text
                
                if (responseJson == null) {
                    log("ERROR: LLM returned null response!")
                    return@forEachIndexed
                }
                
                log("Raw Playlist Response (${responseJson.length} chars): ${responseJson.take(500)}...")
                val playlists = parsePlaylistResponse(responseJson)
                log("Parsed ${playlists.size} playlists from response")
                
                if (playlists.isEmpty()) {
                    log("WARNING: No playlists parsed from response!")
                } else {
                    createPlaylists(playlists)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                log("ERROR generating playlists: ${e.message}")
                e.printStackTrace()
            }
        }
        log("=== PLAYLIST GENERATION FINISHED ===")
    }

    private suspend fun createPlaylists(playlists: Map<String, List<Long>>) {
        log("=== CREATING PLAYLISTS ===")
        log("Total playlists to create: ${playlists.size}")
        
        if (playlists.isEmpty()) {
            log("WARNING: No playlists in response!")
            return
        }
        
        var successCount = 0
        playlists.forEach { (name, songIds) ->
             // Check for cancellation
            if (!kotlin.coroutines.coroutineContext.isActive) return

            if (songIds.isNotEmpty()) {
                val playlistId = playlistRepository.createPlaylist(name, isUserCreated = false)
                var addedCount = 0
                songIds.distinct().forEach { songId ->
                    try {
                        playlistRepository.addSongToPlaylist(playlistId, songId)
                        addedCount++
                    } catch (e: Exception) {
                        log("Failed to add song $songId: ${e.message}")
                    }
                }
                successCount++
                log("✓ Created playlist '$name' with $addedCount songs (ID: $playlistId)")
            } else {
                log("✗ Skipped empty playlist: '$name'")
            }
        }
        log("=== FINISHED: Created $successCount/${ playlists.size} playlists ===")
    }

    private fun buildMetadataPrompt(songs: List<Song>): String {
        val songListString = songs.joinToString("\n") { 
            "${it.id}|${it.title}|${it.artist}" 
        }

        return """Analyze these songs and return metadata for EVERY field. DO NOT leave fields empty.

SONGS (ID|Title|Artist):
$songListString

RULES:
- MUST fill ALL fields for EVERY song
- corrected_title: Clean title (remove source tags like "MassTamilan.com")
- corrected_artist: Clean artist name
- genre: Main genre (Tamil Film Music, Pop, Rock, Hip Hop, Classical, Electronic, Bollywood, etc.)
- sub_genre: Specific style (Romantic, Dance, Devotional, Item Song, Melody, etc.)
- decade: 1960s, 1970s, 1980s, 1990s, 2000s, 2010s, 2020s
- mood: Primary emotion (Romantic, Energetic, Sad, Happy, Calm, Inspirational, Party, Melancholic)
- mood_tags: Additional moods (comma separated)
- energy_level: Low, Medium, High
- year: Best guess year (YYYY)
- language: Tamil, Hindi, English, Telugu, Malayalam, etc.
- movie_name: Movie/Album name if identifiable (empty if not)
- instrumentation: Acoustic, Electronic, Orchestral, Traditional, Fusion

OUTPUT (JSON array, NO markdown):
[{"id":1,"corrected_title":"Title","corrected_artist":"Artist","genre":"Genre","sub_genre":"SubGenre","decade":"2020s","mood":"Romantic","mood_tags":"Love,Soft","energy_level":"Medium","year":"2023","language":"Tamil","movie_name":"Movie","instrumentation":"Orchestral"}]"""
    }

    private fun buildPlaylistPrompt(metadata: List<SongMetadata>): String {
        // Limit to 150 songs to avoid token limits
        val songsForPlaylists = metadata.take(150)
        val songListString = songsForPlaylists.joinToString("\n") { 
            "${it.songId}|${it.correctedTitle}|${it.genre}|${it.year}|${it.mood}" 
        }

        return """Create 6-10 playlists from ${songsForPlaylists.size} songs. Group by REAL SIMILARITIES.

SONGS (ID|Title|Genre|Year|Mood):
$songListString

CREATE 6-10 PLAYLISTS:
- 2-3 GENRE playlists (group same genre, 10-25 songs)
- 2-3 MOOD playlists (group same mood, 10-25 songs)  
- 1-2 DECADE playlists (group same decade, 10-20 songs)
- 1-2 MIXED playlists (genre+mood or decade+mood, 10-20 songs)

RULES:
- Minimum 10 songs per playlist
- Use creative names
- Use ONLY IDs from above

OUTPUT (JSON array):
[{"name":"Tamil Romantic Hits","song_ids":[1,2,3,4,5,6,7,8,9,10]}]"""
    }

    private fun cleanJson(json: String): String {
        var cleaned = json.trim()
        // Remove markdown code blocks
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7)
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3)
        }
        
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length - 3)
        }
        
        return cleaned.trim()
    }

    private fun parseMetadataResponse(json: String): List<SongMetadata> {
        val metadataList = mutableListOf<SongMetadata>()
        try {
            val cleanedJson = cleanJson(json)
            
            // Try to parse as array first (LLM returns this format)
            val metadataArray = try {
                JSONArray(cleanedJson)
            } catch (e: Exception) {
                // If that fails, try as object with "metadata" field
                try {
                    val jsonObject = JSONObject(cleanedJson)
                    jsonObject.getJSONArray("metadata")
                } catch (e2: Exception) {
                    log("Failed to parse metadata JSON as array or object: ${e.message}, ${e2.message}")
                    return emptyList()
                }
            }
            
            for (i in 0 until metadataArray.length()) {
                val item = metadataArray.getJSONObject(i)
                metadataList.add(
                    SongMetadata(
                        songId = item.getLong("id"),
                        correctedTitle = item.optString("corrected_title"),
                        correctedArtist = item.optString("corrected_artist"),
                        genre = item.optString("genre"),
                        subGenre = item.optString("sub_genre"),
                        decade = item.optString("decade"),
                        mood = item.optString("mood"),
                        moodTags = item.optString("mood_tags"),
                        energyLevel = item.optString("energy_level"),
                        year = item.optString("year"),
                        language = item.optString("language"),
                        movieName = item.optString("movie_name"),
                        instrumentation = item.optString("instrumentation")
                    )
                )
            }
        } catch (e: Exception) {
            log("JSON Parsing Error (Metadata): ${e.message}")
            // Log the problematic JSON for debugging
            log("Problematic JSON: $json")
        }
        return metadataList
    }

    private fun parsePlaylistResponse(json: String): Map<String, List<Long>> {
        val playlists = mutableMapOf<String, List<Long>>()
        try {
            val cleanedJson = cleanJson(json)
            
            // Try to parse as array first (LLM returns this format)
            val playlistArray = try {
                JSONArray(cleanedJson)
            } catch (e: Exception) {
                // If that fails, try as object with "playlists" field
                try {
                    val jsonObject = JSONObject(cleanedJson)
                    jsonObject.getJSONArray("playlists")
                } catch (e2: Exception) {
                    log("Failed to parse playlist JSON as array or object: ${e.message}, ${e2.message}")
                    return emptyMap()
                }
            }

            for (i in 0 until playlistArray.length()) {
                val item = playlistArray.getJSONObject(i)
                val name = item.getString("name")
                val songIdsArray = item.getJSONArray("song_ids")
                val songIds = mutableListOf<Long>()
                for (j in 0 until songIdsArray.length()) {
                    songIds.add(songIdsArray.getLong(j))
                }
                if (name.isNotBlank() && songIds.isNotEmpty()) {
                    playlists[name] = songIds
                }
            }
        } catch (e: Exception) {
            log("JSON Parsing Error (Playlists): ${e.message}")
            log("Problematic JSON: $json")
        }
        return playlists
    }
}
