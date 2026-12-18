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
    """.trimIndent()

    @Test
    fun acceptsOnlySpaceSeparatedBpePiecesFromThePinnedVocabulary() {
        assertTrue(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "▁DE AD SH OT",
                tokens
            )
        )
    }

    @Test
    fun rejectsUpstreamSampleKeywordInsteadOfTreatingItAsDeadshot() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "▁FOR EV",
                tokens
            )
        )
    }

    @Test
    fun rejectsPlainTextAndNonBpeOriginalPhraseSuffix() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "DEADSHOT",
                tokens
            )
        )
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "▁DE AD SH OT @DEADSHOT",
                tokens
            )
        )
    }

    @Test
    fun rejectsPiecesThatDoNotExistInTheModelVocabulary() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "▁DE AD NOT_A_TOKEN",
                tokens
            )
        )
    }

    @Test
    fun rejectsMultipleKeywordEntriesAndMissingWordBoundary() {
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "▁DE AD SH OT\n▁FOR EV",
                tokens
            )
        )
        assertFalse(
            DeadshotWakeWordKeywordValidator.isValidBpeKeywordFile(
                "DE AD",
                tokens
            )
        )
    }
}
