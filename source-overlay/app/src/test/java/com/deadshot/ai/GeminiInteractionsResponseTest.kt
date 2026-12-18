package com.deadshot.ai

import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.ModelImage
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.providers.buildGeminiInteractionInput
import com.deadshot.ai.core.providers.extractGeminiOutputText
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiInteractionsResponseTest {

    @Test
    fun extractsModelOutputFromOfficialStepsTimelineShape() {
        val response = JSONObject(
            """
            {
              "id": "interaction_test",
              "status": "completed",
              "steps": [
                { "type": "thought", "signature": "not-user-visible" },
                {
                  "type": "model_output",
                  "content": [
                    { "type": "text", "text": "Hello from Gemini." }
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        assertEquals("Hello from Gemini.", extractGeminiOutputText(response))
    }

    @Test
    fun imageRequestsUseOfficialInteractionsApiTextAndImageBlocks() {
        val bytes = byteArrayOf(10, 20, 30, 40)
        val request = ModelRequest(
            "Describe this screen.",
            DataSensitivity.PERSONAL,
            ModelImage("image/jpeg", bytes)
        )

        val input = buildGeminiInteractionInput(request) as JSONArray
        assertEquals("text", input.getJSONObject(0).getString("type"))
        assertEquals("Describe this screen.", input.getJSONObject(0).getString("text"))
        assertEquals("image", input.getJSONObject(1).getString("type"))
        assertEquals("image/jpeg", input.getJSONObject(1).getString("mime_type"))
        assertEquals(
            Base64.getEncoder().encodeToString(bytes),
            input.getJSONObject(1).getString("data")
        )
    }

    @Test
    fun textOnlyRequestsKeepTheStringInputContract() {
        val request = ModelRequest("Text only", DataSensitivity.PUBLIC)
        assertEquals("Text only", buildGeminiInteractionInput(request))
    }

    @Test
    fun prefersOutputTextConvenienceFieldWhenPresent() {
        val response = JSONObject(
            """
            {
              "output_text": "Preferred answer",
              "steps": [
                { "type": "model_output", "content": [{ "type": "text", "text": "Other answer" }] }
              ]
            }
            """.trimIndent()
        )

        assertEquals("Preferred answer", extractGeminiOutputText(response))
    }
}
