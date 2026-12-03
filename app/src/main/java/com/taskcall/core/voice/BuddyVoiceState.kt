package com.taskcall.core.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Enterprise-grade state coordinator for Buddy Voice wake phrase and hearing detection.
 * Provides real-time reactive signals to Compose UI for hearing animations and status signs.
 */
object BuddyVoiceState {
    private val _isListening = MutableStateFlow(false)
    val isListening = _isListening.asStateFlow()

    private val _isHearingSound = MutableStateFlow(false)
    val isHearingSound = _isHearingSound.asStateFlow()

    private val _lastHeardText = MutableStateFlow("")
    val lastHeardText = _lastHeardText.asStateFlow()

    private val _rmsVolume = MutableStateFlow(0f)
    val rmsVolume = _rmsVolume.asStateFlow()

    fun updateListening(active: Boolean) {
        _isListening.value = active
        if (!active) {
            _isHearingSound.value = false
            _rmsVolume.value = 0f
        }
    }

    fun updateHearingSound(hearing: Boolean, rms: Float = 0f) {
        _isHearingSound.value = hearing
        _rmsVolume.value = rms
    }

    fun updateHeardText(text: String) {
        _lastHeardText.value = text
    }
}
