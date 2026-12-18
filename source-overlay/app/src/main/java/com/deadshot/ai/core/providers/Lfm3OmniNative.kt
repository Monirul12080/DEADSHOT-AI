package com.deadshot.ai.core.providers

/**
 * JNI surface for the pinned llama.cpp MTMD adapter.
 * The current Android JNI helper supports image files only.
 * Audio and video preprocessing are not enabled in this Android build.
 * The library is loaded by the existing Arm AIChat inference engine before
 * these methods are called.
 */
class Lfm3OmniNative private constructor() {
    external fun initializeMmproj(mmprojPath: String): Int

    external fun processMediaPrompt(
        mediaPath: String,
        prompt: String,
        maxTokens: Int
    ): String

    companion object {
        val instance: Lfm3OmniNative by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            Lfm3OmniNative()
        }
    }
}
