package com.deadshot.ai.core.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class AudioUiMode { IDLE, LISTENING, THINKING, SPEAKING, ERROR }

data class AudioUiState(
    val mode: AudioUiMode = AudioUiMode.IDLE,
    val status: String = "Audio is idle.",
    val interactionId: Long = 0L,
    val transcript: String = "",
    val response: String? = null,\n    val source: String = "voice",
)

/** Process-local UI state. It contains text/status only, never raw microphone frames. */
object AudioUiStateStore {
    private val ids = AtomicLong(0L)
    private val mutable = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = mutable.asStateFlow()

    fun armed() {\n        mutable.value = mutable.value.copy(mode = AudioUiMode.LISTENING, status = "Wake-word listener is active.")\n    }\n\n    fun listening() {
        mutable.value = mutable.value.copy(mode = AudioUiMode.LISTENING, status = "Wake phrase detected. Listening for your command.")
    }

    fun transcript(text: String): Long {
        val id = ids.incrementAndGet()
        mutable.value = AudioUiState(
            mode = AudioUiMode.THINKING,
            status = "Processing your voice command on-device where available.",
            interactionId = id,
            transcript = text,
            response = null,
        )
        return id
    }

    fun environmentalEvent(text: String): Long {
        val id = ids.incrementAndGet()
        mutable.value = AudioUiState(
            mode = AudioUiMode.THINKING,
            status = "Environmental sound detected. Sending event context to the Master Brain.",
            interactionId = id,
            transcript = text,
            response = null,
            source = "environment",
        )
        return id
    }

    fun response(id: Long, text: String) {
        if (mutable.value.interactionId != id) return
        mutable.value = mutable.value.copy(
            mode = AudioUiMode.IDLE,
            status = "Voice command processed.",
            response = text,
        )
    }

    fun speaking() {
        mutable.value = mutable.value.copy(mode = AudioUiMode.SPEAKING, status = "DEADSHOT is speaking.")
    }

    fun idle(message: String = "Audio is idle.") {
        mutable.value = mutable.value.copy(mode = AudioUiMode.IDLE, status = message)
    }

    fun error(message: String) {
        mutable.value = mutable.value.copy(mode = AudioUiMode.ERROR, status = message)
    }
}
