package com.deadshot.ai.core.brain

/**
 * Privacy-aware routing. Local models can process personal and confidential data.
 * Cloud providers can process public data and only explicitly opted-in personal data.
 */
class ModelRouter(providers: List<ModelProvider> = emptyList()) {
    @Volatile
    private var providers: List<ModelProvider> = providers.toList()

    @Synchronized
    fun replaceProviders(next: List<ModelProvider>) {
        require(next.map { it.id }.distinct().size == next.size) {
            "Model provider IDs must be unique."
        }
        providers = next.toList()
    }

    fun route(request: ModelRequest): ModelRouteResult {
        val snapshot = providers
        val eligible = snapshot.firstOrNull { provider ->
            provider.isReady && when (request.sensitivity) {
                DataSensitivity.PUBLIC -> true
                DataSensitivity.PERSONAL -> provider.isLocal || provider.supportsPersonalData
                DataSensitivity.CONFIDENTIAL -> provider.isLocal
            }
        }
        return eligible?.let { ModelRouteResult.Available(it) }
            ?: ModelRouteResult.Unavailable(
                when {
                    snapshot.none { it.isReady } ->
                        "No AI model is ready. Load a local GGUF model or connect an online provider."
                    request.sensitivity == DataSensitivity.CONFIDENTIAL ->
                        "Confidential requests are device-only. Load a local model to process this message."
                    else ->
                        "No configured provider is permitted to process this data sensitivity."
                }
            )
    }

    fun configuredProviderIds(): List<String> = providers.map { it.id }

    fun hasReadyProvider(): Boolean = providers.any { it.isReady }
}
