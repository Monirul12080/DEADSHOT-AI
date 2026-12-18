package com.deadshot.ai

import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.DeadshotBrain
import com.deadshot.ai.core.brain.ModelImage
import com.deadshot.ai.core.brain.ModelProvider
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.brain.ModelResponse
import com.deadshot.ai.core.brain.ModelRouteResult
import com.deadshot.ai.core.brain.ProviderMode
import com.deadshot.ai.core.brain.ModelRouter
import com.deadshot.ai.core.providers.buildGeminiInteractionInput
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ScreenVisionRoutingTest {
    @Test
    fun imageRequestsPreferVerifiedLocalQwenVision() {
        val local = StubProvider("qwen-local", isLocal = true, supportsImages = true)
        val cloud = StubProvider("gemini", supportsImages = true)
        val router = ModelRouter(listOf(local, cloud))
        val request = ModelRequest("Describe this screen", DataSensitivity.PERSONAL, ModelImage("image/jpeg", byteArrayOf(1, 2, 3)))

        assertEquals(listOf("qwen-local", "gemini"), router.candidates(request).map { it.id })
        assertEquals("qwen-local", (router.route(request) as ModelRouteResult.Available).provider.id)
    }

    @Test
    fun localOnlyVisionNeverFallsBackToGemini() = runBlocking {
        val local = StubProvider("qwen-local", isLocal = true, supportsImages = true, fail = true)
        val cloud = StubProvider("gemini", supportsImages = true)
        val brain = DeadshotBrain(modelRouter = ModelRouter(listOf(local, cloud)))
        val request = ModelRequest(
            "Describe",
            DataSensitivity.PERSONAL,
            ModelImage("image/jpeg", byteArrayOf(1, 2, 3)),
            ProviderMode.LOCAL_ONLY
        )
        val result = brain.generate(request)

        assertTrue(result.isFailure)
        assertEquals(1, local.calls)
        assertEquals(0, cloud.calls)
    }

    @Test
    fun cloudVisionRequiresExplicitCloudOnlyMode() {
        val local = StubProvider("qwen-local", isLocal = true, supportsImages = true)
        val cloud = StubProvider("gemini", supportsImages = true)
        val router = ModelRouter(listOf(local, cloud))
        val request = ModelRequest(
            "Describe",
            DataSensitivity.PERSONAL,
            ModelImage("image/jpeg", byteArrayOf(1, 2, 3)),
            ProviderMode.CLOUD_ONLY
        )

        assertEquals(listOf("gemini"), router.candidates(request).map { it.id })
    }

    @Test
    fun automaticImageRequestsNeverUploadWhenLocalVisionIsUnavailable() = runBlocking {
        val local = StubProvider("qwen-local", isLocal = true, supportsImages = false)
        val cloud = StubProvider("gemini", supportsImages = true)
        val brain = DeadshotBrain(modelRouter = ModelRouter(listOf(local, cloud)))
        val result = brain.generate(ModelRequest("Describe", DataSensitivity.PERSONAL, ModelImage("image/jpeg", byteArrayOf(1, 2, 3))))

        assertTrue(result.isFailure)
        assertEquals(0, local.calls)
        assertEquals(0, cloud.calls)
    }

    @Test
    fun confidentialImageNeverRoutesToCloudEvenWhenCloudOnlyIsRequested() {
        val local = StubProvider("qwen-local", isLocal = true, supportsImages = true)
        val cloud = StubProvider("gemini", supportsImages = true)
        val router = ModelRouter(listOf(local, cloud))
        val request = ModelRequest(
            "Describe",
            DataSensitivity.CONFIDENTIAL,
            ModelImage("image/jpeg", byteArrayOf(1, 2, 3)),
            ProviderMode.CLOUD_ONLY
        )

        assertTrue(router.candidates(request).isEmpty())
    }

    @Test
    fun imagePayloadUsesTextAndBase64ImageBlocks() {
        val bytes = byteArrayOf(10, 20, 30, 40)
        val input = buildGeminiInteractionInput(
            ModelRequest("Describe", DataSensitivity.PERSONAL, ModelImage("image/jpeg", bytes))
        ) as JSONArray
        assertEquals("text", input.getJSONObject(0).getString("type"))
        assertEquals("Describe", input.getJSONObject(0).getString("text"))
        assertEquals("image", input.getJSONObject(1).getString("type"))
        assertEquals("image/jpeg", input.getJSONObject(1).getString("mime_type"))
        assertEquals(Base64.getEncoder().encodeToString(bytes), input.getJSONObject(1).getString("data"))
    }

    @Test
    fun textOnlyRequestsRemainCompatible() {
        assertEquals("plain text", buildGeminiInteractionInput(ModelRequest("plain text", DataSensitivity.PUBLIC)))
    }

    private class StubProvider(
        override val id: String,
        override val isLocal: Boolean = false,
        override val supportsImages: Boolean = false,
        private val fail: Boolean = false
    ) : ModelProvider {
        override val supportsPersonalData: Boolean = true
        var calls = 0
        override suspend fun generate(request: ModelRequest): Result<ModelResponse> {
            calls++
            return if (fail) Result.failure(IllegalStateException("vision unavailable"))
            else Result.success(ModelResponse("screen description", id))
        }
    }
}
