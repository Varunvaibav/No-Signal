package com.example.musicapp.data.repository

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val encryptedPrefs: SharedPreferences
) {
    private val _apiKey = MutableStateFlow(getApiKey())
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _autoRefreshInterval = MutableStateFlow(getAutoRefreshInterval())
    val autoRefreshInterval: StateFlow<Long> = _autoRefreshInterval.asStateFlow()

    private val _llmBatchSize = MutableStateFlow(getLlmBatchSize())
    val llmBatchSize: StateFlow<Int> = _llmBatchSize.asStateFlow()

    companion object {
        private const val KEY_API_KEY = "groq_api_key"
        private const val KEY_AUTO_REFRESH_INTERVAL = "auto_refresh_interval"
        private const val KEY_LLM_BATCH_SIZE = "llm_batch_size"
        private const val KEY_THEME = "app_theme"
        
        const val DEFAULT_AUTO_REFRESH_INTERVAL = 0L // 0 = disabled
        const val DEFAULT_LLM_BATCH_SIZE = 30 // Increased from 10 for faster processing
    }

    fun saveApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(KEY_API_KEY, apiKey).apply()
        _apiKey.value = apiKey
    }

    fun getApiKey(): String {
        return encryptedPrefs.getString(KEY_API_KEY, "") ?: ""
    }

    fun clearApiKey() {
        encryptedPrefs.edit().remove(KEY_API_KEY).apply()
        _apiKey.value = ""
    }

    fun hasApiKey(): Boolean {
        return getApiKey().isNotBlank()
    }

    fun saveAutoRefreshInterval(intervalMs: Long) {
        encryptedPrefs.edit().putLong(KEY_AUTO_REFRESH_INTERVAL, intervalMs).apply()
        _autoRefreshInterval.value = intervalMs
    }

    fun getAutoRefreshInterval(): Long {
        return encryptedPrefs.getLong(KEY_AUTO_REFRESH_INTERVAL, DEFAULT_AUTO_REFRESH_INTERVAL)
    }

    fun saveLlmBatchSize(size: Int) {
        encryptedPrefs.edit().putInt(KEY_LLM_BATCH_SIZE, size).apply()
        _llmBatchSize.value = size
    }

    fun getLlmBatchSize(): Int {
        return encryptedPrefs.getInt(KEY_LLM_BATCH_SIZE, DEFAULT_LLM_BATCH_SIZE)
    }

    fun saveTheme(theme: String) {
        encryptedPrefs.edit().putString(KEY_THEME, theme).apply()
    }

    fun getTheme(): String {
        return encryptedPrefs.getString(KEY_THEME, "system") ?: "system"
    }
}
