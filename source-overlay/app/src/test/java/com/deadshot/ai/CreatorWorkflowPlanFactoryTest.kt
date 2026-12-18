package com.deadshot.ai

import com.deadshot.ai.core.workflow.CreatorWorkflowPlanFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorWorkflowPlanFactoryTest {
    @Test
    fun documentaryFallbackBuildsSequentialMultiSkillPipeline() {
        val plan = CreatorWorkflowPlanFactory.create("creator-test01", "YouTube Documentary", "Venus")
        assertEquals(13, plan.steps.size)
        assertEquals("Venus", plan.steps.first().instruction.substringAfter("OWNER-SELECTED TOPIC: "))
        assertEquals("research_verification", plan.steps.first().skillId)
        assertEquals("documentary_quality_controller", plan.steps.first { it.id == "qa" }.skillId)
        assertTrue(plan.steps.first { it.id == "qa" }.dependsOn.containsAll(
            listOf("research", "script", "storyboard", "sound", "edit", "rights", "packaging")
        ))
    }

    @Test
    fun shortsAndResearchFormatsUseSmallerPipelines() {
        val shorts = CreatorWorkflowPlanFactory.create("creator-short01", "YouTube Shorts", "Mars")
        val research = CreatorWorkflowPlanFactory.create("creator-research01", "Research & Script", "Oceans")
        assertTrue(shorts.steps.size < 13)
        assertEquals(5, research.steps.size)
        assertTrue(shorts.steps.all { it.actionKind.name == "CREATE_LOCAL_DRAFT" })
    }

    @Test
    fun invalidTopicIsRejected() {
        try {
            CreatorWorkflowPlanFactory.create("creator-test01", "YouTube Documentary", " ")
            throw AssertionError("Blank topic must be rejected.")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}
