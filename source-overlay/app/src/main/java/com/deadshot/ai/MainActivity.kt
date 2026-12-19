package com.deadshot.ai

import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.deadshot.ai.core.device.DeviceProfileReader
import com.deadshot.ai.core.device.DeadshotAccessibilityService
import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.workflow.TopicIdea
import com.deadshot.ai.core.workflow.TopicIdeaParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val Obsidian = Color(0xFF07090D)
private val Panel = Color(0xFF11151D)
private val PanelRaised = Color(0xFF171C26)
private val Crimson = Color(0xFF347CFF)
private val Silver = Color(0xFFE1E5EC)
private val Muted = Color(0xFF929CAB)
private val Line = Color(0xFF292F3A)

class MainActivity : ComponentActivity() {
    private lateinit var runtime: DeadshotRuntime

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 9, 13)
        window.navigationBarColor = android.graphics.Color.rgb(7, 9, 13)
        runtime = DeadshotRuntime(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Crimson,
                    onPrimary = Color.White,
                    secondary = Silver,
                    onSecondary = Obsidian,
                    tertiary = Crimson,
                    background = Obsidian,
                    onBackground = Silver,
                    surface = Panel,
                    onSurface = Silver,
                    surfaceVariant = PanelRaised,
                    onSurfaceVariant = Muted,
                    outline = Line,
                    error = Color(0xFFFF667A)
                )
            ) { DeadshotApp(runtime) }
        }
    }
}

/**
 * Minimal owner-facing shell. Specialist skills, agents and tool routing stay
 * inside the backend Master Brain; they are deliberately not app destinations.
 */
@Composable
private fun DeadshotApp(runtime: DeadshotRuntime) {
    // App-root scope survives bottom-navigation destination changes.
    val workflowScope = rememberCoroutineScope()
    val nav = rememberNavController()
    var studioPrompt by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val voicePreferences = remember(context) {
        context.getSharedPreferences("deadshot_voice_preferences", android.content.Context.MODE_PRIVATE)
    }
    var showWakeConsent by remember {
        mutableStateOf(!voicePreferences.getBoolean("wake_consent_prompted", false))
    }
    val wakePermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        voicePreferences.edit()
            .putBoolean("wake_consent_prompted", true)
            .putBoolean("always_ready_voice_enabled", granted)
            .apply()
        if (granted) {
            runCatching { com.deadshot.ai.core.audio.AudioCaptureController.start(context) }
                .onFailure {
                    com.deadshot.ai.core.audio.AudioUiStateStore.error(
                        "Always-Ready voice could not start: " + (it.message ?: "Android rejected the microphone service.")
                    )
                }
        }
        showWakeConsent = false
    }
    LaunchedEffect(Unit) {
        if (voicePreferences.getBoolean("always_ready_voice_enabled", false) &&
            context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !com.deadshot.ai.core.audio.AudioCaptureController.isActive
        ) {
            runCatching { com.deadshot.ai.core.audio.AudioCaptureController.start(context) }
        }
    }
    if (showWakeConsent) {
        AlertDialog(
            onDismissRequest = {
                voicePreferences.edit().putBoolean("wake_consent_prompted", true).apply()
                showWakeConsent = false
            },
            title = { Text("Enable Always-Ready Wake Word?") },
            text = {
                Text(
                    "DEADSHOT can keep one Android microphone foreground service active and listen locally for the English wake phrase “Deadshot”. Raw audio is not uploaded or saved. Android will show an ongoing microphone notification, and you can stop listening at any time."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        voicePreferences.edit()
                            .putBoolean("wake_consent_prompted", true)
                            .putBoolean("always_ready_voice_enabled", true)
                            .apply()
                        runCatching { com.deadshot.ai.core.audio.AudioCaptureController.start(context) }
                        showWakeConsent = false
                    } else {
                        wakePermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                }) { Text("ENABLE") }
            },
            dismissButton = {
                TextButton(onClick = {
                    voicePreferences.edit()
                        .putBoolean("wake_consent_prompted", true)
                        .putBoolean("always_ready_voice_enabled", false)
                        .apply()
                    showWakeConsent = false
                }) { Text("NOT NOW") }
            }
        )
    }
    val navItems = listOf(
        Triple("Home", "home", "⌂"),
        Triple("History", "history", "▤"),
        Triple("Studio", "studio", "✦"),
        Triple("Security", "security", "◇")
    )
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route ?: "home"
    val selectedRoute = when (currentRoute) {
        "ai-provider", "offline-model" -> "security"
        "chat" -> "home"
        else -> currentRoute
    }

    Scaffold(
        containerColor = Obsidian,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0D1118),
                contentColor = Silver,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                navItems.forEach { (label, route, glyph) ->
                    NavigationBarItem(
                        selected = selectedRoute == route,
                        onClick = {
                            nav.navigate(route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(glyph, fontSize = 19.sp, fontWeight = FontWeight.Medium) },
                        label = { Text(label, fontSize = 10.sp, letterSpacing = 0.2.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color(0xFF75E7FF),
                            indicatorColor = Color(0xFF12345A),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                DeadshotHomeScreen(
                    runtime = runtime,
                    onTalk = { nav.navigate("chat") },
                    onSettings = { nav.navigate("security") },
                    onProviderSettings = { nav.navigate("ai-provider") },
                    onModelSettings = { nav.navigate("offline-model") }
                )
            }
            composable("chat") {
                AssistantChatScreen(
                    brain = runtime.brain,
                    onSetup = { nav.navigate("security") },
                    initialPrompt = studioPrompt,
                    workflowScope = workflowScope,
                    onInitialPromptConsumed = { studioPrompt = null }
                )
            }
            composable("history") { ConversationHistoryScreen() }
            composable("studio") {
                CreatorStudioScreen(
                    brain = runtime.brain
                ) { format, topic ->
                    studioPrompt = buildString {
                        appendLine("START AUTONOMOUS CONTENT WORKFLOW — DEADSHOT CREATOR STUDIO")
                        appendLine("Content format: $format")
                        appendLine("Owner-selected topic: $topic")
                        appendLine("The owner has already selected the topic. Do not ask for routine creative approvals or pause between production stages.")
                        appendLine("Act as the Master Brain. Select the necessary backend specialist skills yourself, create a dependency-ordered workflow plan, and run each available registered engine in sequence.")
                        appendLine("For The Cosmic Lens, target a global English-speaking general audience with clear educational storytelling.")
                        appendLine("Narration: use one consistent primary narrator for the entire documentary. A second voice is rare and allowed only for a clearly justified expert quote, dialogue or dramatic contrast—not one voice per chapter.")
                        appendLine("Visual standard: every meaningful narration unit must map to a relevant visual. Use purposeful cinematic motion, diagrams, scene transitions and advanced kinetic typography. Never substitute a static-image slideshow with voice-over for a documentary.")
                        appendLine("Video standard: maximum 2560x1440 (2K QHD); do not generate 4K. Create a proxy preview and run internal visual, narration-sync, audio and continuity checks before the final render. Do not pause for routine creative approval.")
                        appendLine("Sources: verify material factual claims with real, traceable sources when the research connector is available. Show concise source credits in the opening/end disclaimer as appropriate. Never invent citations, licences, competitor metrics or source checks.")
                        appendLine("Final delivery ZIP must contain only: (1) final long-form documentary video, (2) exactly three Shorts videos, (3) one well-formatted TXT with title, description, hashtags and references for the long video and each Short, and (4) three or five advanced thumbnail options. Do not include temporary renders, project files, caches or unrelated extras.")
                        appendLine("Research titles, descriptions and hashtags for both the long video and each Short using the available research/metadata engines. Provide three or five distinct thumbnail options, not copied competitor designs.")
                        appendLine("Automatically research, verify, script, storyboard, plan motion graphics, direct narration, design sound, edit, render, quality-check, and prepare delivery assets when the corresponding real engines are available.")
                        appendLine("Do not ask the owner to approve ordinary local creative steps. Do not publish, upload, send messages, spend money, delete data or change accounts without explicit owner approval.")
                        appendLine("Never claim an engine, research source, render, audio track or file exists unless it actually executed and produced verifiable output. If an engine is unavailable, mark that workflow step BLOCKED and continue only with independent safe steps; clearly report what is missing.")
                        appendLine("Return a machine-readable workflow plan using the DEADSHOT_WORKFLOW_PLAN protocol when this task requires multiple steps. The app will validate every skill and execute only registered adapters.")
                        appendLine("No extra user interruption is allowed after topic selection unless a true blocker requires owner input.")
                    }
                    nav.navigate("chat") { launchSingleTop = true }
                }
            }
            composable("security") {
                SecurityScreen(
                    runtime = runtime,
                    onProviderSettings = { nav.navigate("ai-provider") },
                    onOfflineSettings = { nav.navigate("offline-model") }
                )
            }
            composable("ai-provider") {
                AiSetupScreen(runtime) { nav.popBackStack() }
            }
            composable("offline-model") {
                LocalModelSettingsScreen { nav.popBackStack() }
            }
        }
    }
}

@Composable
private fun CreatorStudioScreen(
    brain: com.deadshot.ai.core.brain.DeadshotBrain,
    onStartProject: (String, String) -> Unit
) {
    var ideaBrief by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("YouTube Documentary") }
    var topicIdeas by remember { mutableStateOf<List<TopicIdea>>(emptyList()) }
    var ideaMessage by remember { mutableStateOf("") }
    var loadingIdeas by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val formats = listOf("YouTube Documentary", "YouTube Shorts", "Research & Script")

    Column(
        Modifier.fillMaxSize()
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            DeadshotOrb(compact = true)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("CREATOR STUDIO", color = Silver, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text("Choose a topic; DEADSHOT handles the workflow", color = Muted, fontSize = 10.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PanelRaised),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("1 · DISCOVER TOPICS", color = Color(0xFFFF8192), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                Text("What should DEADSHOT explore?", color = Silver, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = ideaBrief,
                    onValueChange = { ideaBrief = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Interest, niche or audience") },
                    placeholder = { Text("e.g. Space mysteries for general viewers") },
                    minLines = 2,
                    maxLines = 3
                )
                Button(
                    onClick = {
                        val brief = ideaBrief.trim()
                        loadingIdeas = true
                        ideaMessage = "Generating topic ideas…"
                        topicIdeas = emptyList()
                        scope.launch {
                            try {
                                val request = ModelRequest(
                                    prompt = """
                                        You are the topic ideation specialist for The Cosmic Lens, an educational documentary channel for a global English-speaking general audience.
                                        Propose exactly five distinct, compelling long-form YouTube documentary topic ideas based on this interest: $brief
                                        Prioritise scientific curiosity, a clear central question, strong visual storytelling potential and truthful audience hooks.
                                        Do not claim a topic is trending, competitor-validated, or freshly researched. This is ideation only; live source and competitor verification happens in a later research workflow if that engine is available.
                                        Return only valid JSON with this exact schema:
                                        {"topics":[{"title":"...","hook":"...","angle":"..."}]}
                                        Each title must be concise, original and in English. Each hook must be one sentence. Each angle must explain the distinctive documentary approach in one sentence. No markdown or extra fields.
                                    """.trimIndent(),
                                    sensitivity = DataSensitivity.PUBLIC
                                )
                                val response = brain.generate(request).getOrThrow()
                                topicIdeas = TopicIdeaParser.parse(response.text)
                                ideaMessage = if (topicIdeas.isEmpty()) "No valid topic ideas were returned. Try a more specific subject."
                                    else "Choose one topic. Live trend and source verification is a later workflow step."
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                ideaMessage = "Topic discovery failed: ${error.message ?: "AI model unavailable"}"
                            } finally {
                                loadingIdeas = false
                            }
                        }
                    },
                    enabled = !loadingIdeas && ideaBrief.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                ) {
                    Text(if (loadingIdeas) "GENERATING TOPICS…" else "GENERATE TOPIC IDEAS")
                }
                if (ideaMessage.isNotBlank()) {
                    Text(ideaMessage, color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
                }
                topicIdeas.forEachIndexed { index, idea ->
                    OutlinedButton(
                        onClick = { topic = idea.title },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (topic == idea.title) Crimson else Line
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (topic == idea.title) Color(0xFFFF8999) else Silver
                        )
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${index + 1}. ${idea.title}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(idea.hook, color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
                            Text(idea.angle, color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
                            if (topic == idea.title) {
                                Text("SELECTED", color = Color(0xFFFF8999), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PanelRaised),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("2 · CONFIRM YOUR TOPIC", color = Color(0xFFFF8192), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Selected topic") },
                    placeholder = { Text("Choose an idea above or enter your own topic") },
                    minLines = 2,
                    maxLines = 3
                )
                Text("PROJECT TYPE", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    formats.forEach { option ->
                        val selected = format == option
                        OutlinedButton(
                            onClick = { format = option },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (selected) Color(0xFFFF8999) else Silver
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) Crimson else Line
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(option, fontSize = 12.sp)
                                if (selected) Text("SELECTED", color = Color(0xFFFF8999), fontSize = 8.sp, letterSpacing = 0.7.sp)
                            }
                        }
                    }
                }
                Text(
                    "After you start, DEADSHOT should run the available production stages automatically. It will not interrupt for routine creative approvals. Only sensitive external actions require your approval.",
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Button(
                    onClick = { onStartProject(format, topic.trim()) },
                    enabled = topic.isNotBlank() && !loadingIdeas,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                ) {
                    Text("START AUTONOMOUS WORKFLOW", fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ONE STUDIO · BACKEND SPECIALISTS", color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Text(
                "The Master Brain selects and sequences research, writing, visuals, voice, sound, editing, quality checks and delivery skills automatically. No separate skill menus or manual skill tests.",
                color = Muted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Text(
                "A workflow step is reported as blocked when its real engine is not integrated; DEADSHOT will never pretend a missing engine has completed work.",
                color = Muted,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun SecurityScreen(
    runtime: DeadshotRuntime,
    onProviderSettings: () -> Unit,
    onOfflineSettings: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var accessibilityInstalled by remember { mutableStateOf(DeadshotAccessibilityService.isInstalled(context)) }
    var accessibilityEnabled by remember { mutableStateOf(DeadshotAccessibilityService.isEnabled(context)) }
    var accessibilityConnected by remember { mutableStateOf(DeadshotAccessibilityService.isConnected(context)) }
    var accessibilityActionStatus by remember { mutableStateOf("") }
    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        val refresh = {
            accessibilityInstalled = DeadshotAccessibilityService.isInstalled(context)
            accessibilityEnabled = DeadshotAccessibilityService.isEnabled(context)
            accessibilityConnected = DeadshotAccessibilityService.isConnected(context)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        owner?.lifecycle?.addObserver(observer)
        refresh()
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    val profile = remember { DeviceProfileReader.read(context) }
    val health = runtime.brain.health()
    val providerStatus = when {
        health.localModelReady && health.optionalOnlineModelReady -> "QWEN LOCAL + QWEN CLOUD ONLINE READY"
        health.optionalOnlineModelReady -> "QWEN CLOUD ONLINE READY"
        health.localModelReady -> "QWEN LOCAL READY · QWEN CLOUD NOT CONNECTED"
        else -> "NO MODEL READY · CONFIGURE OR LOAD A MODEL"
    }
    val localModel = runtime.localModel
    val localEngineState by localModel.state.collectAsState()
    val gb = 1024.0 * 1024.0 * 1024.0
    val modelStatus = when {
        localModel.isQwen35Loaded -> "QWEN 3.5 MASTER BRAIN READY · OFFLINE"
        localModel.isQwen35Installed -> "QWEN MODEL VERIFIED · NOT IN RAM"
        localEngineState::class.simpleName == "Error" -> "LOCAL ENGINE ERROR"
        else -> "QWEN NOT DOWNLOADED · OWNER ACTION REQUIRED"
    }

    Column(
        Modifier.fillMaxSize().background(Obsidian).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            DeadshotOrb(compact = true)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SECURITY", color = Silver, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text("Privacy, permissions and device controls", color = Muted, fontSize = 10.sp)
            }
        }

        SecurityStatusCard(
            "ONLINE PROVIDER",
            providerStatus,
            "Manage optional Qwen Cloud credentials and data-routing preferences.",
            onProviderSettings
        )
        SecurityStatusCard(
            "QWEN 3.5-2B MASTER BRAIN",
            modelStatus,
            if (localModel.selectedModel != null) localModel.selectedModelDisplayName + ". Download, load or unload the verified local model here." else "Download and load the Qwen3.5-2B model for offline reasoning.",
            onOfflineSettings
        )

        OneShotScreenVisionCard(runtime = runtime, onProviderSettings = onProviderSettings)

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (accessibilityEnabled && accessibilityConnected) Color(0xFF397B59) else Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DEADSHOT PHONE CONTROL · ACCESSIBILITY", color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        !accessibilityInstalled -> "NOT DISCOVERED BY ANDROID"
                        accessibilityEnabled && accessibilityConnected -> "INSTALLED · ENABLED · CONNECTED"
                        accessibilityEnabled -> "INSTALLED · ENABLED · NOT CONNECTED"
                        else -> "INSTALLED · NOT ENABLED"
                    },
                    color = if (accessibilityInstalled && accessibilityEnabled && accessibilityConnected) Color(0xFF75D49B) else Color(0xFFFF8999),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when {
                        !accessibilityInstalled -> "Android is not reporting DEADSHOT AI Phone Control in its installed accessibility-service list. Confirm this updated app is installed, then reopen this page."
                        accessibilityEnabled && !accessibilityConnected -> "Android shows the service enabled, but it has not connected to the app process. Reopen Accessibility Settings and toggle DEADSHOT off, then on."
                        !accessibilityEnabled -> "Android has discovered the service. Open Accessibility Settings, find DEADSHOT AI Phone Control under installed or downloaded services, and enable it."
                        else -> "Android has discovered and enabled the service, and the service connection is active."
                    },
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                ) {
                    Text(if (accessibilityInstalled && accessibilityEnabled) "OPEN ACCESSIBILITY SETTINGS" else "ENABLE PHONE CONTROL")
                }
                Text(
                    "SERVICE LINK CHECK: connection alone does not mean the full phone-control engine is ready. Test the two owner-triggered navigation actions below.",
                    color = Muted, fontSize = 9.sp, lineHeight = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val ok = DeadshotAccessibilityService.performDiagnosticAction(
                                context, com.deadshot.ai.core.device.AccessibilityDiagnosticAction.BACK
                            )
                            accessibilityActionStatus = if (ok) "Android accepted BACK action." else "BACK action failed: service is not connected or Android rejected it."
                        },
                        enabled = accessibilityConnected,
                        modifier = Modifier.weight(1f)
                    ) { Text("TEST BACK", fontSize = 9.sp) }
                    OutlinedButton(
                        onClick = {
                            val ok = DeadshotAccessibilityService.performDiagnosticAction(
                                context, com.deadshot.ai.core.device.AccessibilityDiagnosticAction.RECENTS
                            )
                            accessibilityActionStatus = if (ok) "Android accepted RECENTS action." else "RECENTS action failed: service is not connected or Android rejected it."
                        },
                        enabled = accessibilityConnected,
                        modifier = Modifier.weight(1f)
                    ) { Text("TEST RECENTS", fontSize = 9.sp) }
                }
                if (accessibilityActionStatus.isNotBlank()) {
                    Text(accessibilityActionStatus, color = Muted, fontSize = 9.sp)
                }
            }
        }

        val audioInstallScope = rememberCoroutineScope()
        var wakeWordModelInstalled by remember { mutableStateOf(false) }
        var wakeWordModelPackInstalled by remember { mutableStateOf(false) }
        var whisperAsrInstalled by remember { mutableStateOf(false) }
        var environmentalSoundModelInstalled by remember { mutableStateOf(false) }
        var sileroVadModelInstalled by remember { mutableStateOf(false) }
        var audioInstallBusy by remember { mutableStateOf(false) }
        var environmentMonitoringEnabled by remember { mutableStateOf(com.deadshot.ai.core.audio.AudioMonitoringPreferences.isEnvironmentMonitoringEnabled(context)) }
        var audioInstallStatus by remember { mutableStateOf("Audio model packs are stored privately and downloaded only when you request them.") }
        LaunchedEffect(runtime.audioModelInstaller) {
            wakeWordModelPackInstalled = runCatching {
                runtime.audioModelInstaller.isWakeWordModelPackInstalled()
            }.getOrDefault(false)
            whisperAsrInstalled = runtime.offlineAsr.verifyInstalled()
            wakeWordModelInstalled = runCatching {
                runtime.audioModelInstaller.isWakeWordInstalled()
            }.getOrDefault(false)
            environmentalSoundModelInstalled = runCatching {
                runtime.audioModelInstaller.installedEnvironmentalSoundModelOrNull() != null
            }.getOrDefault(false)
            sileroVadModelInstalled = runCatching {
                runtime.audioModelInstaller.installedSileroVadModelOrNull() != null
            }.getOrDefault(false)
            audioInstallStatus = when {
                wakeWordModelInstalled && whisperAsrInstalled ->
                    "DEADSHOT wake phrase and Whisper Tiny are both installed and verified. Start or restart the microphone service to arm on-device voice commands."
                wakeWordModelInstalled ->
                    "Deadshot BPE keyword file and model assets are verified. Install Whisper Tiny, then start or restart the microphone service to activate voice commands."
                wakeWordModelPackInstalled ->
                    "Model files are hash-verified, but the upstream sample keyword list is not your Deadshot phrase. Tap APPLY DEADSHOT WAKE PHRASE below to install the CI-generated BPE file; detection remains disabled until validation passes."
                whisperAsrInstalled ->
                    "Whisper Tiny is installed and verified. Install the DEADSHOT Wake Word model and apply its generated BPE phrase to enable wake-word voice commands."
                else ->
                    "Audio model packs are stored privately and downloaded only when you request them."
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (wakeWordModelInstalled) Color(0xFF397B59) else Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("LOCAL AUDIO MODEL PACKS", color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        wakeWordModelInstalled -> "DEADSHOT WAKE PHRASE VERIFIED · NOT YET ACTIVE"
                        wakeWordModelPackInstalled -> "MODEL ASSETS INSTALLED · DEADSHOT KEYWORD SETUP REQUIRED"
                        else -> "WAKE WORD MODEL NOT INSTALLED"
                    },
                    color = if (wakeWordModelInstalled) Color(0xFF75D49B) else Muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(audioInstallStatus, color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
                OutlinedButton(
                    onClick = {
                        audioInstallBusy = true
                        audioInstallStatus = "Downloading Whisper Tiny multilingual offline ASR (about 99 MiB). The download can resume after network interruption; every file is SHA-256 verified before installation."
                        audioInstallScope.launch {
                            try {
                                runtime.offlineAsr.downloadModel()
                                whisperAsrInstalled = runtime.offlineAsr.verifyInstalled()
                                audioInstallStatus = if (whisperAsrInstalled) {
                                    "Whisper Tiny is installed. Its three model files were size- and SHA-256-verified; voice commands can now transcribe locally when the verified DEADSHOT wake phrase is active."
                                } else {
                                    "Whisper download finished, but the installed model marker is incomplete. Retry the installation."
                                }
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Throwable) {
                                audioInstallStatus = "Whisper Tiny installation failed: ${error.message ?: "unknown error"}. Any verified partial download can be resumed."
                            } finally {
                                audioInstallBusy = false
                            }
                        }
                    },
                    enabled = !audioInstallBusy && !whisperAsrInstalled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (whisperAsrInstalled) "WHISPER TINY INSTALLED · OFFLINE ASR READY"
                        else if (audioInstallBusy) "INSTALLING WHISPER TINY…"
                        else "DOWNLOAD & INSTALL WHISPER TINY (≈99 MiB)",
                        fontSize = 9.sp
                    )
                }
                Button(
                    onClick = {
                        audioInstallBusy = true
                        audioInstallStatus = "Downloading and verifying the English Wake Word model…"
                        audioInstallScope.launch {
                            try {
                                if (wakeWordModelPackInstalled) {
                                    runtime.audioModelInstaller.configureInstalledWakeWordPack()
                                } else {
                                    runtime.audioModelInstaller.installWakeWordPack()
                                }
                                wakeWordModelPackInstalled = runtime.audioModelInstaller.isWakeWordModelPackInstalled()
                                wakeWordModelInstalled = runtime.audioModelInstaller.isWakeWordInstalled()
                                audioInstallStatus = when {
                                    wakeWordModelInstalled -> "Deadshot BPE keyword file and model assets are verified. Install Whisper ASR, then start the microphone service to activate voice commands."
                                    wakeWordModelPackInstalled -> "Model archive installed and file hashes verified, but its sample keyword file is not a validated BPE sequence generated from the pinned DEADSHOT phrase. The listener remains disabled until a proper keyword file is generated."
                                    else -> "Installation finished without a valid model verification marker. The listener remains disabled."
                                }
                            } catch (error: Throwable) {
                                audioInstallStatus = "Wake Word installation failed: ${error.message ?: "unknown error"}. A partial download may be resumed on retry."
                            } finally {
                                audioInstallBusy = false
                            }
                        }
                    },
                    enabled = !audioInstallBusy && !wakeWordModelInstalled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                ) {
                    Text(
                        when {
                            audioInstallBusy -> "INSTALLING…"
                            wakeWordModelInstalled -> "DEADSHOT WAKE PHRASE VERIFIED"
                            wakeWordModelPackInstalled -> "APPLY DEADSHOT WAKE PHRASE"
                            else -> "DOWNLOAD & INSTALL WAKE WORD"
                        }
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("ENVIRONMENTAL SOUND MONITORING", color = Silver, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (environmentMonitoringEnabled) "Owner opt-in saved · restart audio service to apply"
                            else "Off by default · no environmental sound analysis",
                            color = Muted,
                            fontSize = 8.sp,
                            lineHeight = 12.sp
                        )
                    }
                    Switch(
                        checked = environmentMonitoringEnabled,
                        onCheckedChange = { enabled ->
                            environmentMonitoringEnabled = enabled
                            com.deadshot.ai.core.audio.AudioMonitoringPreferences.setEnvironmentMonitoringEnabled(context, enabled)
                            audioInstallStatus = if (enabled) {
                                "Environmental monitoring preference saved. It will remain inactive until the sound model is hash-verified; restart the audio service after installation."
                            } else {
                                "Environmental monitoring disabled. Restart the audio service to apply the change."
                            }
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        audioInstallBusy = true
                        audioInstallStatus = "Downloading AudioSet INT8 model and verifying its pinned model hash and immutable label file…"
                        audioInstallScope.launch {
                            try {
                                runtime.audioModelInstaller.installEnvironmentalSoundPack()
                                environmentalSoundModelInstalled =
                                    runtime.audioModelInstaller.installedEnvironmentalSoundModelOrNull() != null
                                audioInstallStatus = if (environmentalSoundModelInstalled) {
                                    "Environmental Sound model installed and verified. Enable monitoring and restart the audio service to activate it."
                                } else {
                                    "Environmental model installation did not produce a valid verification marker."
                                }
                            } catch (error: Throwable) {
                                audioInstallStatus = "Environmental Sound installation failed: " + (error.message ?: "unknown error") + ". Any verified partial download can be resumed."
                            } finally {
                                audioInstallBusy = false
                            }
                        }
                    },
                    enabled = !audioInstallBusy && !environmentalSoundModelInstalled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (environmentalSoundModelInstalled) "ENVIRONMENT SOUND MODEL INSTALLED" else "DOWNLOAD & INSTALL ENVIRONMENT SOUND", fontSize = 9.sp)
                }

                OutlinedButton(
                    onClick = {
                        audioInstallBusy = true
                        audioInstallStatus = "Downloading the 644 KB Sherpa Silero VAD model and verifying its pinned SHA-256…"
                        audioInstallScope.launch {
                            try {
                                runtime.audioModelInstaller.installSileroVadPack()
                                sileroVadModelInstalled =
                                    runtime.audioModelInstaller.installedSileroVadModelOrNull() != null
                                audioInstallStatus = if (sileroVadModelInstalled) {
                                    "Silero VAD installed and SHA-256 verified. Restart the microphone service to use it for post-wake voice segmentation; the lightweight energy gate remains the fallback when the model is absent."
                                } else {
                                    "Silero VAD installation did not produce a valid verification marker."
                                }
                            } catch (error: Throwable) {
                                audioInstallStatus = "Silero VAD installation failed: ${error.message ?: "unknown error"}. A verified partial download can be resumed."
                            } finally {
                                audioInstallBusy = false
                            }
                        }
                    },
                    enabled = !audioInstallBusy && !sileroVadModelInstalled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (sileroVadModelInstalled) "SILERO VAD INSTALLED · SHA-256 VERIFIED"
                        else "DOWNLOAD & INSTALL SILERO VAD (644 KB)",
                        fontSize = 9.sp
                    )
                }
            }
        }

        val audioCaptureEnabled by com.deadshot.ai.core.audio.AudioCaptureController.activeState.collectAsState()
        var audioCaptureStatus by remember { mutableStateOf("Microphone is off. No audio is being captured.") }
        val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                runCatching {
                    com.deadshot.ai.core.audio.AudioCaptureController.start(context)
                    audioCaptureStatus = "Microphone foreground service requested. The state above will change to ACTIVE only after Android initializes the recorder."
                }.onFailure {
                    audioCaptureStatus = "Could not start microphone service: ${it.message ?: "Android rejected the request"}"
                }
            } else {
                audioCaptureStatus = "Microphone permission was not granted."
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (audioCaptureEnabled) Color(0xFF397B59) else Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DEADSHOT AUDIO INTELLIGENCE", color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (audioCaptureEnabled) "MICROPHONE ACTIVE · SHARED STREAM RUNNING" else "MICROPHONE OFF",
                    color = if (audioCaptureEnabled) Color(0xFF75D49B) else Muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "This starts the single shared local microphone stream. Voice commands are armed only when a validated BPE keyword file for “DEADSHOT” and the Whisper ASR pack are present. Environmental tagging is separately opt-in and activates only after its model pack is verified.",
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Text(audioCaptureStatus, color = Muted, fontSize = 9.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                        },
                        enabled = !audioCaptureEnabled,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                    ) { Text("START AUDIO", fontSize = 9.sp) }
                    OutlinedButton(
                        onClick = {
                            com.deadshot.ai.core.audio.AudioCaptureController.stop(context)
                            audioCaptureStatus = "Microphone service stop requested by owner."
                        },
                        enabled = audioCaptureEnabled,
                        modifier = Modifier.weight(1f)
                    ) { Text("STOP AUDIO", fontSize = 9.sp) }
                }
            }
        }

        SecurityNote(
            "OWNER-TRIGGERED PHONE COMMANDS",
            "In Chat, use exact commands: “Deadshot go back”, “Deadshot go home”, “Deadshot open recent apps”, “Deadshot open notifications”, “Deadshot open quick settings”, or “Deadshot inspect screen”. Bangla equivalents are supported. Screen inspection reads accessible foreground text only—not a screenshot or OCR—skips password fields and does not collect in the background or upload screen text."
        )
        SecurityNote(
            "OWNER APPROVAL",
            "Sensitive actions such as publishing, sending messages, payments, account changes and deleting data must ask for approval before execution."
        )
        SecurityNote(
            "ANDROID PERMISSIONS",
            "Microphone, Accessibility and screen capture are requested only when the related feature is enabled. Android permission dialogs cannot be bypassed."
        )
        SecurityNote(
            "BACKEND SKILLS",
            "All 15 specialist roles stay behind the Master Brain. Research can fetch public scholarly metadata from Crossref and Europe PMC; the remaining production roles still need their real media, analytics and account engines."
        )
        SecurityNote(
            "OFFLINE BANGLA & MULTILINGUAL TTS ASSETS",
            if (runtime.ttsAssets.isBundled) {
                val models = runtime.ttsAssets.models().joinToString(" + ") { it.name }
                val sizeMb = runtime.ttsAssets.bundledSizeBytes() / (1024L * 1024L)
                "$models · about $sizeMb MB bundled in this APK. These are model assets only; the native eSpeak/ONNX and Mithi Android inference adapters must pass validation before they are shown as active offline voices."
            } else {
                "tiny-swara and Mithi Tiny assets are not present in this APK build."
            }
        )
        SecurityNote(
            "LEAN ON-DEMAND MASTER BRAIN",
            "Qwen3.5-2B GGUF weights are not embedded in the APK. The owner starts a one-time resumable download; the completed file is checked against its pinned SHA-256 and kept in app-private storage. Keep at least 1 GiB free."
        )
        SecurityNote(
            "CREATOR PROJECT PRIVACY",
            "Creator scripts, project metadata and version snapshots are encrypted at rest using an Android Keystore AES-GCM key. The raw encryption key is not stored in project files."
        )
        SecurityNote(
            "NO ROOT",
            "DEADSHOT uses supported Android APIs and does not attempt to bypass the device's security boundaries."
        )

        Text("DEVICE STATUS", color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        DeviceInfoRow("Device", "${profile.manufacturer} ${profile.model}")
        DeviceInfoRow("Android", "${profile.androidRelease} · API ${profile.apiLevel}")
        DeviceInfoRow("Total RAM", "%.2f GB".format(profile.totalRamBytes / gb))
        DeviceInfoRow("Available RAM", "%.2f GB".format(profile.availableRamBytes / gb))
        DeviceInfoRow("Free app storage", "%.2f GB".format(profile.availableDataBytes / gb))
        Text("Device and storage values are read from Android when this page opens. They can change while the app is running.", color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun SecurityStatusCard(title: String, status: String, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                Text(status, color = Color(0xFFFF8999), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Text(description, color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
            Text("OPEN SETTINGS  →", color = Color(0xFFFF8999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SecurityNote(title: String, description: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(Modifier.padding(top = 4.dp).size(6.dp).background(Crimson, CircleShape))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(description, color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun DeviceInfoRow(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Muted, fontSize = 10.sp)
            Text(value, color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
    }
}
