package com.deadshot.ai

import com.deadshot.ai.core.providers.ModelDownloadProgress
import com.deadshot.ai.core.providers.RecommendedLocalModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendedLocalModelTest {
    @Test
    fun recommendedModelMetadataIsPinnedAndUsesHttps() {
        assertEquals("qwen3.5-0.8b-q4_0", RecommendedLocalModel.ID)
        assertTrue(RecommendedLocalModel.DOWNLOAD_URL.startsWith("https://"))
        assertTrue(RecommendedLocalModel.DOWNLOAD_URL.contains(RecommendedLocalModel.FILE_NAME))
        assertEquals(64, RecommendedLocalModel.SHA256.length)
        assertTrue(RecommendedLocalModel.SHA256.matches(Regex("[0-9a-f]{64}")))
        assertEquals("Apache-2.0", RecommendedLocalModel.LICENSE)
    }

    @Test
    fun downloadProgressCalculatesAndClampsPercentage() {
        assertEquals(50, ModelDownloadProgress(downloadedBytes = 50, totalBytes = 100).percent)
        assertEquals(100, ModelDownloadProgress(downloadedBytes = 150, totalBytes = 100).percent)
        assertEquals(0, ModelDownloadProgress(downloadedBytes = 20, totalBytes = null).percent)
        assertEquals(0, ModelDownloadProgress(downloadedBytes = 20, totalBytes = 0).percent)
    }

    @Test
    fun modelFileUsesTheGGUFFormat() {
        assertFalse(RecommendedLocalModel.DOWNLOAD_URL.isBlank())
        assertTrue(RecommendedLocalModel.FILE_NAME.endsWith(".gguf"))
    }
}
