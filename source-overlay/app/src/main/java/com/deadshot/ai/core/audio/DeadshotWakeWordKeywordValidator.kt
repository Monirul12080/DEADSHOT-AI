package com.deadshot.ai.core.audio

/**
 * Structural guard for the English sherpa-onnx BPE keyword file.
 *
 * The upstream archive's sample keywords must never be mistaken for the
 * owner's requested wake phrase. A file is accepted only when it contains
 * one BPE-tokenized phrase, all pieces exist in the matching tokens.txt, and
 * its original-phrase marker is exactly @DEADSHOT.
 *
 * This validates the generated file's structure and vocabulary membership;
 * it does not generate BPE tokens or replace real wake-word accuracy testing.
 */
object DeadshotWakeWordKeywordValidator {
    fun isConfiguredForDeadshot(keywordText: String, tokenText: String): Boolean {
        val vocabulary = tokenText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.split(Regex("\\s+"), limit = 2).first() }
            .toSet()
        if (vocabulary.isEmpty()) return false

        val keywordLines = keywordText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()

        // A single configured wake phrase is expected; reject sample/demo lists.
        if (keywordLines.size != 1) return false

        val parts = keywordLines.single().split(Regex("\\s+"))
        val originalPhraseIndex = parts.indexOfLast { it.equals("@DEADSHOT", ignoreCase = true) }
        if (originalPhraseIndex <= 0 || originalPhraseIndex != parts.lastIndex) return false

        val metadataIndex = parts.indexOfFirst { it.startsWith(":") || it.startsWith("#") || it.startsWith("@") }
        if (metadataIndex <= 0 || metadataIndex > originalPhraseIndex) return false

        val bpePieces = parts.subList(0, metadataIndex)
        if (bpePieces.isEmpty() || !bpePieces.first().startsWith("▁")) return false
        if (bpePieces.any { it !in vocabulary }) return false

        // Only recognized score/threshold metadata may sit between BPE pieces and @DEADSHOT.
        val metadata = parts.subList(metadataIndex, originalPhraseIndex)
        if (metadata.any { !it.startsWith(":") && !it.startsWith("#") }) return false
        return true
    }
}
