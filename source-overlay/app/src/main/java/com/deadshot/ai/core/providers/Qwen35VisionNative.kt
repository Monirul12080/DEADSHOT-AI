package com.deadshot.ai.core.providers

/**
 * JNI surface for Qwen3.5 image understanding through llama.cpp MTMD.
 * This adapter accepts image files only; audio/video understanding is not exposed.
 * The native library is loaded by the existing Arm AIChat inference engine.
 */
class Qwen35VisionNative private constructor() {
    external fun initializeMmproj(mmprojPath: String): Int

    external fun processMediaPrompt(
        mediaPath: String,
        prompt: String,
        maxTokens: Int
    ): String

    companion object {
        val instance: Qwen35VisionNative by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            Qwen35VisionNative()
        }
    }
}
