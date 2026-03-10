package com.example.musicapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.musicapp.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val apiKey: StateFlow<String> = settingsRepository.apiKey
    val autoRefreshInterval: StateFlow<Long> = settingsRepository.autoRefreshInterval
    val llmBatchSize: StateFlow<Int> = settingsRepository.llmBatchSize

    fun saveApiKey(apiKey: String) {
        settingsRepository.saveApiKey(apiKey)
    }

    fun clearApiKey() {
        settingsRepository.clearApiKey()
    }

    fun saveAutoRefreshInterval(intervalMs: Long) {
        settingsRepository.saveAutoRefreshInterval(intervalMs)
    }

    fun saveLlmBatchSize(size: Int) {
        settingsRepository.saveLlmBatchSize(size)
    }
}
