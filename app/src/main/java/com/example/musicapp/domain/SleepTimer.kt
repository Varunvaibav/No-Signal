package com.example.musicapp.domain

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SleepTimer @Inject constructor() {
    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()
    
    private val _remainingTime = MutableStateFlow(0L)
    val remainingTime: StateFlow<Long> = _remainingTime.asStateFlow()
    
    private var timerJob: Job? = null
    private var onTimerComplete: (() -> Unit)? = null
    
    fun startTimer(durationMinutes: Int, onComplete: () -> Unit) {
        cancelTimer()
        
        _isActive.value = true
        onTimerComplete = onComplete
        val durationMillis = durationMinutes * 60 * 1000L
        _remainingTime.value = durationMillis
        
        timerJob = CoroutineScope(Dispatchers.Default).launch {
            val startTime = System.currentTimeMillis()
            val endTime = startTime + durationMillis
            
            while (System.currentTimeMillis() < endTime && isActive) {
                _remainingTime.value = endTime - System.currentTimeMillis()
                delay(1000)
            }
            
            if (_isActive.value) {
                _isActive.value = false
                _remainingTime.value = 0
                withContext(Dispatchers.Main) {
                    onTimerComplete?.invoke()
                }
            }
        }
    }
    
    fun cancelTimer() {
        timerJob?.cancel()
        _isActive.value = false
        _remainingTime.value = 0
        onTimerComplete = null
    }
    
    fun extendTimer(additionalMinutes: Int) {
        if (_isActive.value) {
            _remainingTime.value += additionalMinutes * 60 * 1000L
        }
    }
}
