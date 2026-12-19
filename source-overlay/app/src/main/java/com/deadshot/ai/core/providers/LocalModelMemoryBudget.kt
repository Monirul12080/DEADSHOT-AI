package com.deadshot.ai.core.providers

/**
 * Practical RAM budget for the CPU-only, mmap-backed Qwen text profile.
 *
 * GGUF file length is not identical to resident RAM: llama.cpp maps model
 * weights from app-private storage. Reserve 1/16 of mapped weights for runtime
 * working-set overhead plus 256 MiB for the 2K context, native runtime and OS
 * headroom. The native loader remains the final authority; a successful estimate
 * never guarantees that every device/firmware build can load the model.
 */
internal object LocalModelMemoryBudget {
    private const val MIB = 1024L * 1024L
    private const val MINIMUM_AVAILABLE_RAM_BYTES = 1_400L * MIB
    private const val RUNTIME_HEADROOM_BYTES = 256L * MIB
    private const val WEIGHT_WORKING_SET_DIVISOR = 16L

    fun requiredRamBytes(modelBytes: Long, additionalModelBytes: Long = 0L): Long {
        require(modelBytes > 0L) { "Model file size must be positive." }
        require(additionalModelBytes >= 0L) { "Additional model size cannot be negative." }
        val mappedWeights = Math.addExact(modelBytes, additionalModelBytes)
        val workingSetOverhead = mappedWeights / WEIGHT_WORKING_SET_DIVISOR
        return maxOf(
            MINIMUM_AVAILABLE_RAM_BYTES,
            Math.addExact(Math.addExact(mappedWeights, workingSetOverhead), RUNTIME_HEADROOM_BYTES)
        )
    }
}
