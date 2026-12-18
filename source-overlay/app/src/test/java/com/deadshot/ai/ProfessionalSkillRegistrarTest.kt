package com.deadshot.ai

import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.brain.ModelResponse
import com.deadshot.ai.core.skills.ProfessionalSkillCatalog
import com.deadshot.ai.core.skills.ProfessionalSkillRegistrar
import com.deadshot.ai.core.skills.SkillReadiness
import com.deadshot.ai.core.skills.SkillRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfessionalSkillRegistrarTest {
    @Test
    fun everyConfiguredBackendSpecialistIsRegisteredWithoutProductionUpgrade() {
        val profiles = ProfessionalSkillCatalog.all().map {
            it.copy(readiness = SkillReadiness.MODEL_ASSISTED_TEXT_ONLY)
        }
        val registry = SkillRegistry()
        ProfessionalSkillRegistrar.registerModelAssistedTextAdapters(
            registry = registry,
            profiles = profiles,
            generate = { Result.success(ModelResponse("text plan only", "test-provider")) }
        )
        assertEquals(15, profiles.size)
        assertEquals(profiles.map { it.id }.toSet(), registry.all().map { it.id }.toSet())
        assertTrue(profiles.all { it.readiness == SkillReadiness.MODEL_ASSISTED_TEXT_ONLY })
    }

    @Test
    fun specifiedOnlyProfilesAreNotRegisteredAsExecutableAdapters() {
        val registry = SkillRegistry()
        ProfessionalSkillRegistrar.registerModelAssistedTextAdapters(
            registry = registry,
            profiles = ProfessionalSkillCatalog.all(),
            generate = { _: ModelRequest -> Result.success(ModelResponse("text", "test-provider")) }
        )
        assertTrue(registry.all().isEmpty())
    }
}
