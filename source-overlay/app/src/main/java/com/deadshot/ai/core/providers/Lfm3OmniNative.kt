package com.deadshot.ai.core.providers

/**
 * Thin JNI surface for the current libmtmd image-input adapter.
 * Although the projector may advertise audio support, this Android JNI path
 * currently decodes image files only. Audio-file preprocessing/inference is
 * not implemented and must not be advertised as an active capability.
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
