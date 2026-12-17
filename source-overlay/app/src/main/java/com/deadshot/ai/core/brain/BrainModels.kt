package com.deadshot.ai.core.brain

import com.deadshot.ai.core.domain.ActionKind

enum class TaskStatus { QUEUED, NEEDS_APPROVAL, RUNNING, SUCCEEDED, FAILED, BLOCKED }

data class BrainTask(
    val id: String,
    val instruction: String,
    val skillId: String,
    val actionKind: ActionKind = ActionKind.UNKNOWN,
    val requiresApproval: Boolean = false
)

data class BrainTaskResult(
    val taskId: String,
    val status: TaskStatus,
    val message: String
)

enum class DataSensitivity { PUBLIC, PERSONAL, CONFIDENTIAL }

data class ModelRequest(
    val prompt: String,
    val sensitivity: DataSensitivity = DataSensitivity.PERSONAL
)

data class ModelResponse(val text: String, val providerId: String)

sealed class ModelRouteResult {
    data class Available(val provider: ModelProvider) : ModelRouteResult()
    data class Unavailable(val reason: String) : ModelRouteResult()
}

interface ModelProvider {
    val id: String
    val supportsPersonalData: Boolean

    /** True only when inference stays on this Android device. */
    val isLocal: Boolean get() = false

    /** Dynamic readiness: a local provider is available only while a model is loaded. */
    val isReady: Boolean get() = true

    suspend fun generate(request: ModelRequest): Result<ModelResponse>
}
