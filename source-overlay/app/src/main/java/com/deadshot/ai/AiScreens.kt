package com.deadshot.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.ModelRequest
import kotlinx.coroutines.launch

private val AiPanel = Color(0xFF141820)
private val AiMuted = Color(0xFF9CA3AF)
private val AiText = Color(0xFFD5D8DE)
private val AiAccent = Color(0xFFB51F36)

private data class ChatLine(val id: Int, val isUser: Boolean, val text: String)

@Composable
fun AssistantChatScreen(brain: com.deadshot.ai.core.brain.DeadshotBrain, onSetup: () -> Unit) {
    val lines = remember { mutableStateListOf<ChatLine>() }
    var draft by remember { mutableStateOf("") }
    var publicPrompt by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var nextId by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val connected = brain.health().canGenerateModelResponses

    LaunchedEffect(lines.size, busy) {
        val last = lines.lastIndex
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF08090D)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("DEADSHOT ASSISTANT", color = AiText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (connected) "ONLINE PROVIDER CONFIGURED" else "NO AI PROVIDER CONNECTED", color = if (connected) Color(0xFF8ED6B1) else Color(0xFFFFC66D), fontSize = 10.sp)
            TextButton(onClick = onSetup) { Text("AI SETUP") }
        }
        if (!connected) {
            Card(colors = CardDefaults.cardColors(containerColor = AiPanel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Connect Gemini to start online chat", color = AiText, fontWeight = FontWeight.SemiBold)
                    Text("The provider is not active until you add your own Google AI Studio API key. No key is bundled in this app.", color = AiMuted, fontSize = 12.sp)
                    Button(onClick = onSetup) { Text("OPEN AI SETUP") }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lines, key = { it.id }) { line ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = if (line.isUser) Color(0xFF25202A) else AiPanel),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(if (line.isUser) "YOU" else "DEADSHOT", color = AiAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(line.text, color = AiText, fontSize = 13.sp)
                    }
                }
            }
            if (busy) item { Text("DEADSHOT is thinking…", color = AiMuted, fontSize = 12.sp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = publicPrompt, onCheckedChange = { publicPrompt = it })
            Text("This message contains no personal/private information", color = AiMuted, fontSize = 11.sp)
        }
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && !busy,
            placeholder = { Text("Message DEADSHOT…") },
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && !busy && draft.isNotBlank(),
            onClick = {
                val prompt = draft.trim()
                draft = ""
                lines += ChatLine(nextId++, true, prompt)
                busy = true
                scope.launch {
                    val sensitivity = if (publicPrompt) DataSensitivity.PUBLIC else DataSensitivity.PERSONAL
                    val response = brain.generate(ModelRequest(prompt, sensitivity))
                    response.fold(
                        onSuccess = { lines += ChatLine(nextId++, false, it.text) },
                        onFailure = { lines += ChatLine(nextId++, false, "Request not completed: ${it.message ?: "Unknown provider error"}") }
                    )
                    busy = false
                }
            }
        ) { Text(if (busy) "PLEASE WAIT" else "SEND MESSAGE") }
        Text("Online chat sends the prompt to Google Gemini. Confidential data is blocked. This screen does not save chat history yet.", color = AiMuted, fontSize = 10.sp)
    }
}

@Composable
fun AiSetupScreen(runtime: DeadshotRuntime, onBack: () -> Unit) {
    var apiKey by remember { mutableStateOf("") }
    var modelId by remember { mutableStateOf(runtime.configuration.modelId()) }
    var allowPersonal by remember { mutableStateOf(runtime.configuration.allowPersonalData()) }
    var status by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(runtime.configuration.hasApiKey()) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF08090D)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI PROVIDER SETUP", color = AiText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Optional online intelligence", color = AiMuted, fontSize = 12.sp)
        Card(colors = CardDefaults.cardColors(containerColor = AiPanel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (hasKey) "API KEY SAVED ENCRYPTED" else "NO API KEY SAVED", color = if (hasKey) Color(0xFF8ED6B1) else Color(0xFFFFC66D), fontSize = 10.sp)
                Text("Create a Gemini API key in Google AI Studio and paste it here. The key is encrypted with Android Keystore before it is saved; it is not embedded in the APK.", color = AiMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (hasKey) "Replace API key (optional)" else "Gemini API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, capitalization = KeyboardCapitalization.None),
                    singleLine = true
                )
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Gemini model ID") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowPersonal, onCheckedChange = { allowPersonal = it })
                    Text("Allow personal prompts to be sent to Google", color = AiText, fontSize = 12.sp)
                }
                Text("Disabled by default. When disabled, only prompts explicitly marked as public can be routed to Gemini. Confidential data is always blocked.", color = AiMuted, fontSize = 11.sp)
                Text("Requests use Google's stateless Interactions API setting (store=false). This opts out of server-side interaction storage; the provider still processes the request to answer it.", color = AiMuted, fontSize = 11.sp)
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        status = runCatching {
                            runtime.configure(apiKey, modelId, allowPersonal)
                            hasKey = runtime.configuration.hasApiKey()
                            apiKey = ""
                            "Provider connected. You can now open Assistant Chat."
                        }.getOrElse { it.message ?: "Could not save provider settings." }
                    }
                ) { Text("SAVE AND CONNECT") }
                if (hasKey) {
                    TextButton(onClick = {
                        status = runCatching {
                            runtime.clearProvider()
                            hasKey = runtime.configuration.hasApiKey()
                            apiKey = ""
                            "API key removed and provider disconnected."
                        }.getOrElse { it.message ?: "Could not remove the key." }
                    }) { Text("REMOVE SAVED API KEY") }
                }
                if (status.isNotBlank()) Text(status, color = AiText, fontSize = 12.sp)
            }
        }
        Text("Default model: gemini-3.5-flash-lite. Access and free-tier quotas depend on the Google account and project; the app does not guarantee free availability.", color = AiMuted, fontSize = 11.sp)
        TextButton(onClick = onBack) { Text("BACK") }
    }
}
