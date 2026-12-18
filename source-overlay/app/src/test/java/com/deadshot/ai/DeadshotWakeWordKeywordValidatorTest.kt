package com.deadshot.ai

import com.deadshot.ai.core.audio.DeadshotWakeWordKeywordValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeadshotWakeWordKeywordValidatorTest {
    private val tokens = """
        ▁ 0
        ▁DE 1
        AD 2
        SH 3
        OT 4
        ▁FOR 5
        EV 6
        ER 7
    """.trimIndent()

    @Test
    fun acceptsOnlyADeadshotTaggedBpeSequenceFromThePinnedVocabulary() {
        assertTrue(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "▁DE AD SH OT @DEADSHOT",
                tokens
            )
        )
    }

    @Test
    fun rejectsUpstreamSampleKeywordInsteadOfTreatingItAsDeadshot() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "▁FOR EV ER",
                tokens
            )
        )
    }

    @Test
    fun rejectsPlainTextEvenWhenOriginalPhraseMarkerIsPresent() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "DEADSHOT @DEADSHOT",
                tokens
            )
        )
    }

    @Test
    fun rejectsPiecesThatDoNotExistInTheModelVocabulary() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "▁DE AD NOT_A_TOKEN @DEADSHOT",
                tokens
            )
        )
    }

    @Test
    fun rejectsMultipleKeywordEntriesAndWrongOriginalPhrase() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "▁DE AD SH OT @DEADSHOT\n▁FOR EV ER",
                tokens
            )
        )
        assertFalse(
            DeadshotWakeWordKeywordValidator.isConfiguredForDeadshot(
                "▁DE AD SH OT @FOREVER",
                tokens
            )
        )
    }
}
