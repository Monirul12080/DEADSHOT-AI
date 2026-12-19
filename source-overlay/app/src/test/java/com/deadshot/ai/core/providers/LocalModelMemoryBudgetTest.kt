package com.deadshot.ai.core.providers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalModelMemoryBudgetTest {
    private val mib = 1024L * 1024L

    @Test
    fun qwen1251MiBModelFitsThe1700MiBAvailableRamExample() {
        val modelBytes = 1_251L * mib
        val required = LocalModelMemoryBudget.requiredRamBytes(modelBytes)
        assertEquals(modelBytes + modelBytes / 16L + 256L * mib, required)
        assertTrue(1_700L * mib >= required)
    }

    @Test
    fun minimumFloorProtectsSmallerModels() {
        assertEquals(1_400L * mib, LocalModelMemoryBudget.requiredRamBytes(900L * mib))
    }

    @Test
    fun optionalVisionProjectorIsBudgetedSeparatelyFromTextLoading() {
        val textOnly = LocalModelMemoryBudget.requiredRamBytes(1_251L * mib)
        val withVision = LocalModelMemoryBudget.requiredRamBytes(1_251L * mib, 360L * mib)
        assertTrue(withVision > textOnly)
        assertTrue(withVision > 1_700L * mib)
    }
}
