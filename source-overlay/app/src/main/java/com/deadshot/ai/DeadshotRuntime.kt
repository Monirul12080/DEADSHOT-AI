package com.deadshot.ai

import android.content.Context
import com.deadshot.ai.core.brain.DeadshotBrain
import com.deadshot.ai.core.brain.ModelRouter
import com.deadshot.ai.core.providers.GeminiConfigurationStore
import com.deadshot.ai.core.providers.GeminiInteractionsProvider
import com.deadshot.ai.core.providers.LocalLlamaProvider
import com.deadshot.ai.core.providers.LocalLlamaRuntime

/** Wires the private local model first and optional online Gemini second. */
class DeadshotRuntime(context: Context) {
    val configuration = GeminiConfigurationStore(context.applicationContext)
    val localModel = LocalLlamaRuntime.getInstance(context.applicationContext)
    private val localProvider = LocalLlamaProvider(localModel)
    private val geminiProvider = GeminiInteractionsProvider(
        apiKey = configuration::readApiKey,
        allowPersonalData = configuration::allowPersonalData,
        modelId = configuration::modelId
    )

    val brain = DeadshotBrain(modelRouter = ModelRouter(initialProviders()))

    fun configure(apiKeyInput: String, modelId: String, allowPersonalData: Boolean) {
        if (apiKeyInput.isNotBlank()) configuration.saveApiKey(apiKeyInput)
        check(configuration.hasApiKey()) { "Enter a Gemini API key before connecting the provider." }
        configuration.setModelId(modelId)
        configuration.setAllowPersonalData(allowPersonalData)
        refreshProviders()
    }

    fun clearProvider() {
        configuration.clearApiKey()
        configuration.setAllowPersonalData(false)
        refreshProviders()
    }

    fun refreshProviders() {
        brain.modelRouter.replaceProviders(initialProviders())
    }

    private fun initialProviders() = buildList {
        add(localProvider)
        if (configuration.hasApiKey()) add(geminiProvider)
    }
}
