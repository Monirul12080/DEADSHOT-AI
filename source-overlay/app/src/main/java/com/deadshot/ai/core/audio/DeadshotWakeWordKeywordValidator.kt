package com.deadshot.ai.core.audio

/**
 * Structural guard for the English sherpa-onnx BPE keyword file.
 *
 * For BPE modeling units Sherpa expects only space-separated BPE pieces.
 * The original "DEADSHOT" phrase and the generated pieces are bound together
 * by the CI provenance manifest, which is verified by the installer.
 */
object DeadshotWakeWordKeywordValidator {
    fun isValidBpeKeywordFile(keywordText: String, tokenText: String): Boolean {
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

        // Only the one generated DEADSHOT phrase is allowed in this pack.
        if (keywordLines.size != 1) return false
        val pieces = keywordLines.single().split(Regex("\\s+"))
        if (pieces.isEmpty() || !pieces.first().startsWith("▁")) return false
        // BPE keyword files must not contain the @ORIGINAL suffix used by
        // other modeling units (for example phone+ppinyin).
        if (pieces.any { it.startsWith("@") || it.startsWith(":") || it.startsWith("#") }) return false
        return pieces.all { it in vocabulary }
    }
}
