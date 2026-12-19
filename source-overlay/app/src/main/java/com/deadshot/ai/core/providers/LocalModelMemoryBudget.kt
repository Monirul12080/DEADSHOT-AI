package com.deadshot.ai.core.providers

/**
 * Shared mobile RAM estimate for the mmap-backed, CPU-only Qwen text profile.
 * GGUF file length is not resident RAM. mmap allows model pages to remain
 * file-backed/reclaimable; add a small working-set allowance and reserve 256 MiB
 * for context, native runtime and OS headroom. Native allocation remains the
 * final authority, so this estimate cannot guarantee every Android firmware.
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
