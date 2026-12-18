package com.deadshot.ai.core.providers

/**
 * Model-neutral JNI surface for libmtmd in the app's pinned llama.cpp build.
 * The library is loaded by the existing Arm AIChat inference engine before
 * these methods are called.
 */
class LlamaMultimodalNative private constructor() {
    external fun initializeMmproj(mmprojPath: String): Int

    external fun processMediaPrompt(
        mediaPath: String,
        prompt: String,
        maxTokens: Int
    ): String

    companion object {
        val instance: LlamaMultimodalNative by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            LlamaMultimodalNative()
        }
    }
}
