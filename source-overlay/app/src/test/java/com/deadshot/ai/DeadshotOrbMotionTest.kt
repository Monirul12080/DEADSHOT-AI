package com.deadshot.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class DeadshotOrbMotionTest {
    @Test
    fun listeningThinkingSpeakingAndErrorUseDistinctMotionProfiles() {
        val listening = orbMotionProfile("LISTENING")
        val thinking = orbMotionProfile("THINKING")
        val speaking = orbMotionProfile("SPEAKING")
        val error = orbMotionProfile("ERROR")
        val ready = orbMotionProfile("READY")

        assertEquals(980, listening.durationMillis)
        assertEquals(620, thinking.durationMillis)
        assertEquals(420, speaking.durationMillis)
        assertEquals(1_250, error.durationMillis)
        assertEquals(1_900, ready.durationMillis)

        assertEquals(1.035f, listening.targetScale)
        assertEquals(1.045f, thinking.targetScale)
        assertEquals(1.055f, speaking.targetScale)
        assertEquals(0.90f, error.alpha)
        assertEquals(1.00f, ready.alpha)
    }

    @Test
    fun stateMatchingIsCaseInsensitiveAndSupportsProcessingAliases() {
        assertEquals(orbMotionProfile("LISTENING"), orbMotionProfile("listening"))
        assertEquals(orbMotionProfile("THINKING"), orbMotionProfile("Generating"))
        assertEquals(orbMotionProfile("SPEAKING"), orbMotionProfile("speaking"))
        assertEquals(orbMotionProfile("ERROR"), orbMotionProfile("runtime error"))
    }
}
