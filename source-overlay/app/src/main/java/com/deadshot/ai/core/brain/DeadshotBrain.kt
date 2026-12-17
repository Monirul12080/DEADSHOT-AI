package com.deadshot.ai.core.brain

import com.deadshot.ai.core.skills.SkillRegistry

/** Shared composition root for chat, skills and task orchestration. */
class DeadshotBrain(
    val skillRegistry: SkillRegistry = SkillRegistry(),
    val modelRouter: ModelRouter = ModelRouter()
) {
    val taskOrchestrator: TaskOrchestrator = TaskOrchestrator(skillRegistry)

    fun health(): BrainHealth {
        val ids = modelRouter.configuredProviderIds()
        return BrainHealth(
            registeredSkills = skillRegistry.all().size,
            configuredModelProviders = ids,
            canGenerateModelResponses = modelRouter.hasReadyProvider()
        )
    }

    /** Every model call passes through privacy routing; confidential data is local-only. */
    suspend fun generate(request: ModelRequest): Result<ModelResponse> {
        return when (val route = modelRouter.route(request)) {
            is ModelRouteResult.Unavailable -> Result.failure(IllegalStateException(route.reason))
            is ModelRouteResult.Available -> {
                route.provider.generate(request).mapCatching { response ->
                    require(response.text.isNotBlank()) { "The model returned an empty response." }
                    require(response.providerId == route.provider.id) {
                        "The model provider returned an unexpected provider identity."
                    }
                    response
                }
            }
        }
    }
}

data class BrainHealth(
    val registeredSkills: Int,
    val configuredModelProviders: List<String>,
    val canGenerateModelResponses: Boolean
)
