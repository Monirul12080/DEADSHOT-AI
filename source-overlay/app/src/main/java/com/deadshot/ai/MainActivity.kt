package com.deadshot.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.deadshot.ai.core.device.DeviceProfileReader

private val Obsidian = Color(0xFF07090D)
private val Panel = Color(0xFF11151D)
private val PanelRaised = Color(0xFF171C26)
private val Crimson = Color(0xFFD12C45)
private val Silver = Color(0xFFE1E5EC)
private val Muted = Color(0xFF929CAB)
private val Line = Color(0xFF292F3A)
private val Navy = Obsidian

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

private data class Module(
    val name: String,
    val purpose: String,
    val state: String,
    val detail: String
)

private val modules = listOf(
    Module("Central AI Brain", "Reasoning, planning and model routing", "MODEL NOT READY",
        "Local GGUF inference is the primary brain; Gemini is optional. Import and load a compatible local model before offline responses can run."),
    Module("Voice Intelligence", "Wake word, speech recognition and speech output", "NOT CONFIGURED",
        "Microphone and background operation require explicit Android permissions and device-specific battery testing."),
    Module("Personal Memory", "Encrypted, owner-controlled memory", "ENCRYPTED LOCAL MEMORY",
        "Chat exchanges are saved only when selected, encrypted on this device and can be individually or fully deleted."),
    Module("Screen Intelligence", "Screen context, OCR and UI understanding", "PERMISSION REQUIRED",
        "Screen capture requires Android MediaProjection consent. Protected screens may not be capturable."),
    Module("Phone Operator", "Cross-app actions and workflow automation", "NOT CONFIGURED",
        "Accessibility and supported Android intents can assist with actions. Important or irreversible actions require owner approval."),
    Module("Agent System", "Specialist agents and task orchestration", "NOT CONNECTED",
        "Agents will use shared tools, scoped permissions, checkpoints and action verification."),
    Module("Knowledge Engine", "Local knowledge and retrieval", "LOCAL CATALOGUE",
        "The bundled catalogue provides module metadata. It is not a verified factual knowledge base and web research is not included yet."),
    Module("Creator Studio", "Research, scripts, voice, editing and publishing", "PLANNED IN CORE",
        "Research and production workflows will be integrated as compatible components."),
    Module("Productivity", "Tasks, reminders and workflows", "NOT CONNECTED",
        "Scheduling and background execution will use Android-supported APIs and respect battery restrictions."),
    Module("Security Center", "Permissions, approvals, audit and recovery", "FOUNDATION",
        "Permissions are requested only when a feature is enabled. Sensitive and irreversible actions require approval.")
)

@Composable
private fun DeadshotApp(runtime: DeadshotRuntime) {
    val nav = rememberNavController()
    val items = listOf("Home", "Chat", "Modules", "Device", "Security")
    val routes = listOf("home", "chat", "modules", "device", "security")
    Scaffold(
        containerColor = Obsidian,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0D1118),
                contentColor = Silver,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                items.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = nav.currentBackStackEntryAsState().value?.destination?.route == routes[index],
                        onClick = {
                            nav.navigate(routes[index]) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(
                                listOf("⌂", "◉", "▤", "▣", "◇")[index],
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        label = { Text(label, fontSize = 10.sp, letterSpacing = 0.2.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color(0xFFFF7185),
                            indicatorColor = Color(0xFF35131C),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                HomeScreen(
                    runtime = runtime,
                    onModules = { nav.navigate("modules") },
                    onChat = { nav.navigate("chat") },
                    onSetup = { nav.navigate("ai-setup") }
                )
            }
            composable("chat") { AssistantChatScreen(runtime.brain) { nav.navigate("ai-setup") } }
            composable("ai-setup") { AiSetupScreen(runtime) { nav.popBackStack() } }
            composable("modules") { ModulesScreen(runtime) }
            composable("device") { DeviceScreen() }
            composable("security") { SecurityScreen() }
        }
    }
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeadshotOrb(compact = true)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("DEADSHOT", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Silver, letterSpacing = 2.1.sp)
                Text("PERSONAL AI SYSTEM", fontSize = 8.sp, color = Muted, letterSpacing = 1.7.sp)
            }
        }
        Surface(
            color = Color(0xFF21131A),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF54212D))
        ) {
            Text("OWNER MODE", Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = Color(0xFFFF8999), fontSize = 9.sp, letterSpacing = 0.7.sp)
        }
    }
}

@Composable
private fun HomeScreen(
    runtime: DeadshotRuntime,
    onModules: () -> Unit,
    onChat: () -> Unit,
    onSetup: () -> Unit
) {
    val health = runtime.brain.health()
    val ready = health.canGenerateModelResponses
    val coreStatus = when {
        health.localModelReady && health.optionalOnlineModelReady -> "LOCAL CORE READY · ONLINE OPTIONAL"
        health.localModelReady -> "LOCAL CORE READY · OFFLINE"
        health.optionalOnlineModelReady -> "ONLINE CORE READY · LOCAL MODEL NOT LOADED"
        else -> "CORE STANDBY · MODEL SETUP REQUIRED"
    }
    Column(
        Modifier.fillMaxSize().background(Obsidian).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Header()

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PanelRaised),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Line)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("CENTRAL INTELLIGENCE", color = Color(0xFFFF8192), fontSize = 9.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold)
                DeadshotOrb(state = if (ready) "READY" else "STANDBY")
                Text("I AM DEADSHOT", color = Silver, fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Your personal intelligence system", color = Muted, fontSize = 12.sp)
                Surface(
                    color = if (ready) Color(0xFF14261F) else Color(0xFF2A1D13),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (ready) Color(0xFF285640) else Color(0xFF65421F))
                ) {
                    Row(
                        Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(Modifier.size(6.dp).background(if (ready) Color(0xFF73D6A1) else Color(0xFFFFBD69), CircleShape))
                        Text(coreStatus, color = if (ready) Color(0xFF9BE2B8) else Color(0xFFFFC985), fontSize = 8.sp, letterSpacing = 0.55.sp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Button(
                    onClick = onChat,
                    modifier = Modifier.fillMaxWidth().height(51.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text("TALK TO DEADSHOT", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                OutlinedButton(
                    onClick = onSetup,
                    modifier = Modifier.fillMaxWidth().height(47.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Silver),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text("AI CONNECTION & MODEL SETUP", fontSize = 11.sp, letterSpacing = 0.55.sp)
                }
            }
        }

        SectionHeading("SYSTEM SHORTCUTS", "Your main control points")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutCard("MODULES", "Explore capabilities", "▤", onModules, Modifier.weight(1f))
            ShortcutCard("AI SETUP", "Connect intelligence", "⌘", onSetup, Modifier.weight(1f))
        }

        SectionHeading("CORE DIRECTIVES", "How DEADSHOT operates")
        PrincipleCard("One central intelligence", "A single brain coordinates skills, tools and shared context.")
        PrincipleCard("You stay in control", "Sensitive, external and irreversible actions require your approval.")
        PrincipleCard("Honest system status", "A feature is shown as active only after implementation and testing.")
        Text(
            "Offline chat needs a compatible local model. Online intelligence is optional and depends on your configured provider.",
            color = Muted,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.45.sp)
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ShortcutCard(title: String, subtitle: String, glyph: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = Color(0xFF2B141C), shape = RoundedCornerShape(11.dp)) {
                Text(glyph, Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Color(0xFFFF8999), fontSize = 17.sp)
            }
            Text(title, color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PrincipleCard(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 4.dp).size(7.dp).background(Crimson, CircleShape))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = Silver, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(body, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ModulesScreen(runtime: DeadshotRuntime) {
    val health = runtime.brain.health()
    val brainState = when {
        health.localModelReady && health.optionalOnlineModelReady -> "LOCAL AI READY · GEMINI OPTIONAL"
        health.localModelReady -> "LOCAL AI READY · OFFLINE"
        health.optionalOnlineModelReady -> "OPTIONAL GEMINI READY · LOCAL MODEL NOT LOADED"
        else -> "MODEL NOT READY"
    }
    val currentModules = modules.map { module ->
        if (module.name == "Central AI Brain") module.copy(
            state = brainState,
            detail = "The local GGUF provider is the primary independent brain. Gemini is optional. Confidential prompts are routed to local AI only."
        ) else module
    }
    Column(Modifier.fillMaxSize().background(Obsidian).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Header()
        Spacer(Modifier.height(18.dp))
        SectionHeading("SYSTEM MODULES", "One platform · expandable specialist skills")
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(currentModules) { module ->
                val active = module.state.contains("READY") || module.state.contains("MEMORY")
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(17.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(module.name, color = Silver, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Surface(
                                color = if (active) Color(0xFF14261F) else Color(0xFF211820),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    module.state,
                                    Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    color = if (active) Color(0xFF9BE2B8) else Color(0xFFFF9BA9),
                                    fontSize = 8.sp,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }
                        Text(module.purpose, color = Muted, fontSize = 11.sp)
                        HorizontalDivider(color = Line, thickness = 0.7.dp)
                        Text(module.detail, color = Color(0xFFBAC2CF), fontSize = 10.sp, lineHeight = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val profile = remember { DeviceProfileReader.read(context) }
    val gb = 1024.0 * 1024.0 * 1024.0
    Column(Modifier.fillMaxSize().background(Obsidian).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Header()
        SectionHeading("DEVICE INTELLIGENCE", "Live diagnostics from Android")
        InfoRow("Manufacturer", profile.manufacturer)
        InfoRow("Model", profile.model)
        InfoRow("Android", "${profile.androidRelease} (API ${profile.apiLevel})")
        InfoRow("Supported ABIs", profile.supportedAbis.joinToString())
        InfoRow("Total RAM", "%.2f GB".format(profile.totalRamBytes / gb))
        InfoRow("Available RAM", "%.2f GB".format(profile.availableRamBytes / gb))
        InfoRow("Total data storage", "%.2f GB".format(profile.totalDataBytes / gb))
        InfoRow("Available data storage", "%.2f GB".format(profile.availableDataBytes / gb))
        InfoRow("Low-RAM device flag", profile.isLowRamDevice.toString())
        Text("Live values are read from Android at runtime. Available RAM and storage change over time.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun SecurityScreen() {
    Column(Modifier.fillMaxSize().background(Obsidian).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header()
        SectionHeading("SECURITY CENTER", "Owner-controlled permissions and actions")
        PrincipleCard("No root access", "The application uses public Android APIs and permissions. It will not bypass Android security controls.")
        PrincipleCard("Permission on demand", "Microphone, Accessibility and Screen Capture permissions are requested only when their feature is enabled.")
        PrincipleCard("Sensitive-action approval", "Payments, publishing, sending, account changes, sharing private data and destructive actions require explicit approval.")
        PrincipleCard("Emergency stop", "A global stop control will revoke active automation sessions and halt running tasks when implemented.")
        Text("No special permissions are requested by this foundation build.", color = Color(0xFF9BE2B8), fontSize = 11.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.weight(0.9f))
            Text(value, color = Silver, fontSize = 11.sp, modifier = Modifier.weight(1.1f))
        }
    }
}
