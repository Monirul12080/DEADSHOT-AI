package com.deadshot.ai

import com.deadshot.ai.core.audio.AudioUiEvent
import com.deadshot.ai.core.audio.AudioUiMode
import com.deadshot.ai.core.audio.AudioUiStateStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioUiStateStoreTest {
    @Test
    fun concurrentVoiceAndEnvironmentEventsKeepBothResponses() {
        val startIndex = AudioUiStateStore.events.value.size

        val voiceId = AudioUiStateStore.transcript("Open settings.")
        val environmentId = AudioUiStateStore.environmentalEvent("Doorbell (confidence 0.91)")

        // Complete the older request after the newer interaction has become current.
        AudioUiStateStore.response(voiceId, "Opening settings is not available in this build.")
        AudioUiStateStore.response(environmentId, "A doorbell may have sounded.")

        val emitted = AudioUiStateStore.events.value.drop(startIndex)
        val transcripts = emitted.filterIsInstance<AudioUiEvent.Transcript>()
        val responses = emitted.filterIsInstance<AudioUiEvent.Response>()

        assertEquals(2, transcripts.size)
        assertEquals(2, responses.size)
        assertEquals(voiceId, transcripts[0].interactionId)
        assertEquals("voice", transcripts[0].source)
        assertEquals(environmentId, transcripts[1].interactionId)
        assertEquals("environment", transcripts[1].source)
        assertEquals(voiceId, responses[0].interactionId)
        assertEquals("voice", responses[0].source)
        assertEquals(environmentId, responses[1].interactionId)
        assertEquals("environment", responses[1].source)

        // The older response must not reset or replace the newer interaction's UI state.
        assertEquals(environmentId, AudioUiStateStore.state.value.interactionId)
        assertEquals(AudioUiMode.IDLE, AudioUiStateStore.state.value.mode)
        assertEquals("A doorbell may have sounded.", AudioUiStateStore.state.value.response)
        assertTrue(emitted.zipWithNext().all { (first, second) -> first.sequenceId < second.sequenceId })
    }
}
