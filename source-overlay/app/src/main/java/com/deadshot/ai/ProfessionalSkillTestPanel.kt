package com.deadshot.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.DeadshotBrain
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.skills.ProfessionalSkillProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Owner-facing, in-Studio specialist test bench. This deliberately exercises
 * model-assisted role behaviour only; it does not pretend missing media,
 * research, device or publishing engines have executed.
 */
@Composable
fun ProfessionalSkillTestPanel(
    brain: DeadshotBrain,
    profiles: List<ProfessionalSkillProfile>
) {
    if (profiles.isEmpty()) return
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf(profiles.first().id) }
    var expanded by remember { mutableStateOf(false) }
    var task by remember { mutableStateOf("") }
    var resultsBySkill by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var publicTest by remember { mutableStateOf(false) }
    val selected = profiles.firstOrNull { it.id == selectedId } ?: profiles.first()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11151D)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SPECIALIST SKILL TEST BENCH", color = Color(0xFFFF8999), fontSize = 10.sp)
            Text(
                "All ${profiles.size} specialist roles are ACTIVE in AI-assisted TEST MODE. This checks role instructions and output quality; it does not execute missing production engines.",
                color = Color(0xFF9AA4B2), fontSize = 10.sp, lineHeight = 15.sp
            )
            Row {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selected.displayName, color = Color(0xFFE1E5EC), fontSize = 11.sp)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    profiles.forEach { profile ->
                        DropdownMenuItem(
                            text = { Text(profile.displayName, fontSize = 11.sp) },
                            onClick = {
                                selectedId = profile.id
                                expanded = false
                            }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TEST MODE: ACTIVE", color = Color(0xFF75D49B), fontSize = 9.sp)
                Text("PRODUCTION: NOT VERIFIED", color = Color(0xFFFFC66D), fontSize = 9.sp)
            }
            Text(selected.mission, color = Color(0xFFE1E5EC), fontSize = 11.sp, lineHeight = 16.sp)
            Text(
                "PRODUCTION READINESS: ${selected.readiness.name}",
                color = Color(0xFFFFC66D), fontSize = 9.sp
            )
            Text(
                "ENGINE DEPENDENCIES: ${selected.requiredEngines.joinToString(" · ")}",
                color = Color(0xFF9AA4B2), fontSize = 9.sp, lineHeight = 14.sp
            )
            Text(
                "QUALITY GATES: ${selected.qualityGates.size} checks · Results from the model are advisory, not production evidence.",
                color = Color(0xFF9AA4B2), fontSize = 9.sp
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = publicTest, onCheckedChange = { publicTest = it })
                Text(
                    "This test contains no private/personal information (allow optional online AI)",
                    color = Color(0xFF9AA4B2), fontSize = 9.sp
                )
            }
            OutlinedTextField(
                value = task,
                onValueChange = { task = it.take(2_000) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Test task for this specialist") },
                placeholder = { Text("Describe a real task to test…") },
                minLines = 2,
                maxLines = 5
            )
            Button(
                onClick = {
                    val profile = selected
                    val taskText = task.trim()
                    val request = buildString {
                        appendLine("SPECIALIST ROLE TEST — ${profile.displayName} (${profile.id})")
                        appendLine("Mission: ${profile.mission}")
                        appendLine("Expected outputs: ${profile.expectedOutputs.joinToString("; ")}")
                        appendLine("Required production engines (not automatically available in this test): ${profile.requiredEngines.joinToString("; ")}")
                        appendLine("Quality gates to self-check as a checklist, never as fabricated PASS evidence:")
                        profile.qualityGates.forEach { appendLine("- ${it.id}: ${it.description}") }
                        appendLine()
                        appendLine("STRICT TEST RULES:")
                        appendLine("1. This is model-assisted test mode. Do not claim to have run tools, rendered media, accessed a device, verified licences, fetched live analytics, or performed external actions.")
                        appendLine("2. Clearly separate completed reasoning from unavailable engine work and manual review.")
                        appendLine("3. Do not invent sources, measurements, file outputs, test evidence or approvals.")
                        appendLine("4. Identify assumptions, risks, likely errors and concrete next checks.")
                        appendLine("5. Produce the most useful specialist deliverable possible from the supplied information.")
                        appendLine("6. Organise the answer under: DELIVERABLE; ASSUMPTIONS; GATE-BY-GATE REVIEW (PASS / FAIL / NEEDS INPUT); LIKELY FAILURE MODES; REQUIRED REAL ENGINES; NEXT TESTS.")
                        appendLine("7. A PASS written by the model is only a proposed self-check and is not reproducible test evidence.")
                        appendLine()
                        appendLine("OWNER TEST TASK:")
                        append(taskText)
                    }.take(8_000)
                    busy = true
                    resultsBySkill = resultsBySkill + (profile.id to "Running ${profile.displayName} test…")
                    val sensitivity = if (publicTest) DataSensitivity.PUBLIC else DataSensitivity.PERSONAL
                    scope.launch {
                        try {
                            val response = brain.generate(ModelRequest(request, sensitivity))
                            val output = response.fold(
                                onSuccess = { it.text },
                                onFailure = { "Skill test failed: ${it.message ?: "model unavailable"}" }
                            )
                            resultsBySkill = resultsBySkill + (profile.id to output)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            resultsBySkill = resultsBySkill + (
                                profile.id to "Skill test failed safely: ${error.message ?: "unexpected error"}"
                            )
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && task.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (busy) "TEST RUNNING…" else "RUN SELECTED SKILL TEST")
            }
            val selectedResult = resultsBySkill[selected.id].orEmpty()
            if (selectedResult.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LAST TEST RESULT", color = Color(0xFFFF8999), fontSize = 9.sp)
                    OutlinedButton(
                        onClick = { resultsBySkill = resultsBySkill - selected.id },
                        enabled = !busy
                    ) { Text("CLEAR", fontSize = 9.sp) }
                }
                Text(selectedResult, color = Color(0xFFE1E5EC), fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
}
