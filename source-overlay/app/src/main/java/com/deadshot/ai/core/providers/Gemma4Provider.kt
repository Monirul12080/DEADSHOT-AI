package com.deadshot.ai.core.providers

import com.deadshot.ai.core.brain.ModelProvider
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.brain.ModelResponse
import kotlinx.coroutines.CancellationException

/** Device-only provider backed by Google's LiteRT-LM Gemma 4 E2B runtime. */
class Gemma4Provider(
    private val runtime: Gemma4Runtime
) : ModelProvider {
    override val id: String = "local-gemma-4-e2b"
    override val isLocal: Boolean = true
    override val supportsPersonalData: Boolean = true
    override val isReady: Boolean
        get() = runtime.isReady

    override suspend fun generate(request: ModelRequest): Result<ModelResponse> {
        return try {
            require(isReady) { "Download and load Gemma 4 E2B before using local AI." }
            val answer = runtime.generate(request.prompt)
            require(answer.isNotBlank()) { "Gemma 4 returned an empty response." }
            Result.success(ModelResponse(answer, id))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}
