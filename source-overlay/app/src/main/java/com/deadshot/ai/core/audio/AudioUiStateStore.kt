package com.deadshot.ai.core.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class AudioUiMode { IDLE, LISTENING, THINKING, SPEAKING, ERROR }

data class AudioUiState(
    val mode: AudioUiMode = AudioUiMode.IDLE,
    val status: String = "Audio is idle.",
    val interactionId: Long = 0L,
    val transcript: String = "",
    val response: String? = null,
    val source: String = "voice",
)

/** Ordered text-only event log; it never stores raw microphone frames. */
sealed class AudioUiEvent {
    abstract val sequenceId: Long
    abstract val interactionId: Long
    abstract val source: String

    data class Transcript(
        override val sequenceId: Long,
        override val interactionId: Long,
        override val source: String,
        val text: String,
    ) : AudioUiEvent()

    data class Response(
        override val sequenceId: Long,
        override val interactionId: Long,
        override val source: String,
        val text: String,
    ) : AudioUiEvent()
}

/**
 * Process-local audio UI state.
 *
 * The latest-state flow drives the Orb. The bounded event log preserves each
 * transcript and its response independently so concurrent voice and sound
 * classification requests cannot overwrite one another before Chat observes them.
 */
object AudioUiStateStore {
    private const val MAX_RETAINED_EVENTS = 64
    private val interactionIds = AtomicLong(0L)
    private val sequenceIds = AtomicLong(0L)
    private val sourceByInteraction = ConcurrentHashMap<Long, String>()
    private val eventLock = Any()

    private val mutable = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = mutable.asStateFlow()

    private val mutableEvents = MutableStateFlow<List<AudioUiEvent>>(emptyList())
    val events: StateFlow<List<AudioUiEvent>> = mutableEvents.asStateFlow()

    private fun publish(event: AudioUiEvent) {
        synchronized(eventLock) {
            mutableEvents.value = (mutableEvents.value + event).takeLast(MAX_RETAINED_EVENTS)
        }
    }

    fun armed() {
        mutable.value = mutable.value.copy(
            mode = AudioUiMode.LISTENING,
            status = "Wake-word listener is active.",
        )
    }

    fun listening() {
        mutable.value = mutable.value.copy(
            mode = AudioUiMode.LISTENING,
            status = "Wake phrase detected. Listening for your command.",
        )
    }

    fun transcript(text: String): Long {
        val id = interactionIds.incrementAndGet()
        sourceByInteraction[id] = "voice"
        mutable.value = AudioUiState(
            mode = AudioUiMode.THINKING,
            status = "Processing your voice command on-device where available.",
            interactionId = id,
            transcript = text,
            response = null,
            source = "voice",
        )
        publish(
            AudioUiEvent.Transcript(
                sequenceId = sequenceIds.incrementAndGet(),
                interactionId = id,
                source = "voice",
                text = text,
            )
        )
        return id
    }

    fun environmentalEvent(text: String): Long {
        val id = interactionIds.incrementAndGet()
        sourceByInteraction[id] = "environment"
        mutable.value = AudioUiState(
            mode = AudioUiMode.THINKING,
            status = "Environmental sound detected. Sending event context to the Master Brain.",
            interactionId = id,
            transcript = text,
            response = null,
            source = "environment",
        )
        publish(
            AudioUiEvent.Transcript(
                sequenceId = sequenceIds.incrementAndGet(),
                interactionId = id,
                source = "environment",
                text = text,
            )
        )
        return id
    }

    fun response(id: Long, text: String) {
        if (id <= 0L) return
        val source = sourceByInteraction.remove(id)
            ?: if (mutable.value.interactionId == id) mutable.value.source else "voice"

        // Always append the response event. An unrelated newer interaction
        // must not cause this completed result to disappear from Chat.
        publish(
            AudioUiEvent.Response(
                sequenceId = sequenceIds.incrementAndGet(),
                interactionId = id,
                source = source,
                text = text,
            )
        )

        if (mutable.value.interactionId == id) {
            mutable.value = mutable.value.copy(
                mode = AudioUiMode.IDLE,
                status = if (source == "voice") "Voice command processed." else "Environmental sound event processed.",
                response = text,
            )
        }
    }

    fun speaking() {
        mutable.value = mutable.value.copy(
            mode = AudioUiMode.SPEAKING,
            status = "DEADSHOT is speaking.",
        )
    }

    fun idle(message: String = "Audio is idle.") {
        mutable.value = mutable.value.copy(mode = AudioUiMode.IDLE, status = message)
    }

    fun error(message: String) {
        mutable.value = mutable.value.copy(mode = AudioUiMode.ERROR, status = message)
    }
}
