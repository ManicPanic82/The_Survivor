package com.manicpanic82.survivor.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.manicpanic82.survivor.domain.AssistantReply
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.DeterministicAssistant
import com.manicpanic82.survivor.domain.DeterministicSearch
import com.manicpanic82.survivor.domain.ReadinessCalculator
import com.manicpanic82.survivor.domain.ReadinessStatus
import com.manicpanic82.survivor.domain.SafetyContext
import com.manicpanic82.survivor.domain.SafetyDecision
import com.manicpanic82.survivor.domain.SafetySupervisor
import com.manicpanic82.survivor.domain.Situation
import com.manicpanic82.survivor.domain.SituationRules
import com.manicpanic82.survivor.domain.SituationState
import com.manicpanic82.survivor.ui.theme.DangerRed
import java.util.UUID

/**
 * Top-level destinations. Stage 1 uses simple state-based routing
 * (remember/mutableStateOf) instead of Navigation-Compose to keep the
 * shell dependency-light; navigation will be revisited when back-stack
 * and deep-link needs arrive.
 */
private enum class Destination {
    HOME, EMERGENCY, FIELD, CONVERSATION, SETTINGS, DISASTER
}

@Composable
fun SurvivorApp() {
    var destination by remember { mutableStateOf(Destination.HOME) }
    var showCallConfirm by remember { mutableStateOf(false) }
    var selectedEmergencyCategory by remember { mutableStateOf<String?>(null) }

    // In-memory situation (Room persistence arrives next stage).
    val situations = remember { mutableStateListOf<Situation>() }

    Scaffold(
        topBar = {
            TopBar(
                destination = destination,
                onNavigate = { destination = it },
                onSettings = { destination = Destination.SETTINGS }
            )
        },
        bottomBar = {
            EmergencyCallBar(onClick = { showCallConfirm = true })
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (destination) {
                Destination.HOME -> HomeScreen(
                    onNavigate = { destination = it },
                    onEmergencyCategory = { cat ->
                        selectedEmergencyCategory = cat
                        destination = Destination.EMERGENCY
                    }
                )
                Destination.EMERGENCY -> EmergencyScreen(
                    initialCategory = selectedEmergencyCategory,
                    situations = situations,
                    onClearCategory = { selectedEmergencyCategory = null }
                )
                Destination.FIELD -> FieldScreen()
                Destination.CONVERSATION -> ConversationScreen()
                Destination.SETTINGS -> SettingsScreen()
                Destination.DISASTER -> DisasterStatusScreen()
            }
        }
    }

    if (showCallConfirm) {
        CallConfirmDialog(
            onDismiss = { showCallConfirm = false }
        )
    }
}

// ------------------------- Top bar -------------------------

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    destination: Destination,
    onNavigate: (Destination) -> Unit,
    onSettings: () -> Unit
) {
    androidx.compose.material3.TopAppBar(
        title = { Text("The Survivor") },
        actions = {
            TextButton(onClick = { onNavigate(Destination.HOME) }) { Text("Home") }
            TextButton(onClick = { onNavigate(Destination.FIELD) }) { Text("Field") }
            TextButton(onClick = { onNavigate(Destination.DISASTER) }) { Text("Disaster") }
            IconButton(
                onClick = onSettings,
                modifier = Modifier.semantics { contentDescription = "Open settings" }
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings"
                )
            }
        }
    )
}

// ------------------------- Emergency call bar -------------------------

/**
 * Persistent bottom emergency bar. Always visible, never disabled.
 * Opens a confirm dialog; Survivor never places the call itself.
 */
@Composable
private fun EmergencyCallBar(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Call emergency services, 999 or 112. Cellular signal is needed to connect." },
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
        ) {
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Call 999 / 112 — cellular signal needed",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Opens your phone dialler. Survivor does not place the call.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CallConfirmDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Call emergency services?") },
        text = {
            Column {
                Text("Survivor does not place the call. It opens your phone dialler so you can call 999 or 112 yourself.")
                Spacer(Modifier.height(8.dp))
                Text("A cellular signal is needed to connect. If there is no signal, the call will not go through — try moving to higher ground or another location.")
                Spacer(Modifier.height(8.dp))
                Text("You can also dial 112, which may work on a different network.")
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onDismiss()
                    dialNow(context, "999")
                }) { Text("Call 999") }
                Button(onClick = {
                    onDismiss()
                    dialNow(context, "112")
                }) { Text("Call 112") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not now") }
        }
    )
}

private fun dialNow(context: android.content.Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL).apply {
        data = Uri.parse("tel:$number")
    }
    context.startActivity(intent)
}

// ------------------------- Home -------------------------

@Composable
private fun HomeScreen(
    onNavigate: (Destination) -> Unit,
    onEmergencyCategory: (String) -> Unit
) {
    val snapshot = remember {
        CapabilitySnapshot(
            modelInstalled = false,
            knowledgePackPresent = false,
            mapsPresent = false,
            gpsCapable = null,
            gpsDetail = "Not checked yet",
            storageFreeGb = null,
            batteryPercent = null,
            lastSelfTestAt = null
        )
    }
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Offline readiness", style = MaterialTheme.typography.titleLarge)
        Text(report.summary, style = MaterialTheme.typography.bodyLarge)
        Text(
            "Checked from stored capability state. Nothing here needs a network connection.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(4.dp))

        Text("What is ready, what is not", style = MaterialTheme.typography.titleMedium)
        for (row in report.rows) {
            ReadinessRowView(
                symbol = when (row.status) {
                    ReadinessStatus.PASS -> "✓"
                    ReadinessStatus.WARN -> "▲"
                    ReadinessStatus.FAIL -> "✕"
                    ReadinessStatus.UNKNOWN -> "?"
                },
                name = row.displayName,
                detail = row.detail
            )
        }

        HorizontalDivider()

        Text("Go to", style = MaterialTheme.typography.titleMedium)
        NavButton("Emergency guidance", "Step-by-step help, available offline") {
            onNavigate(Destination.EMERGENCY)
        }
        NavButton("Field", "Maps, GPS and waypoints — shows what is available") {
            onNavigate(Destination.FIELD)
        }
        NavButton("Conversation", "Ask questions; answers come only from stored local guidance") {
            onNavigate(Destination.CONVERSATION)
        }
        NavButton("Disaster status", "Manually record a disaster profile — never set automatically") {
            onNavigate(Destination.DISASTER)
        }
        NavButton("Settings", "Accessibility, storage and model status") {
            onNavigate(Destination.SETTINGS)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Survivor is sample software in stage 1. Stored guidance is labelled SAMPLE until it has been reviewed by qualified experts. It never replaces emergency services, clinicians, or trained rescuers.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun NavButton(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { contentDescription = "$title. $subtitle" },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun ReadinessRowView(symbol: String, name: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.size(32.dp),
            textAlign = TextAlign.Center
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ------------------------- Emergency -------------------------

private data class AssessmentQuestion(val prompt: String, val options: List<String>)

private val lostOutdoorsQuestions = listOf(
    AssessmentQuestion("Are you somewhere safe right now?", listOf("Yes", "No")),
    AssessmentQuestion("Is anyone injured besides being lost?", listOf("No injuries", "Yes — I need first-aid guidance")),
    AssessmentQuestion("How much daylight do you have left?", listOf("Plenty", "Getting dark soon", "Already dark")),
    AssessmentQuestion("How is your phone battery?", listOf("Good (>50%)", "Low (10–50%)", "Critical (<10%)"))
)

@Composable
private fun EmergencyScreen(
    initialCategory: String?,
    situations: MutableList<Situation>,
    onClearCategory: () -> Unit
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var answers by remember { mutableStateOf(mutableListOf<String>()) }
    var stepIndex by remember { mutableStateOf(0) }
    var activeSituationId by remember { mutableStateOf<String?>(null) }

    val record = remember(category) {
        when (category) {
            "Lost outdoors" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "lost-outdoors-stop-and-call" }
            "Bleeding" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "severe-bleeding-escalation" }
            "Power cut" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "keep-warm-and-signal" }
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Emergency", style = MaterialTheme.typography.titleLarge)
        Text(
            "Call 999 / 112 first if anyone is in immediate danger. Guidance below is SAMPLE until reviewed.",
            style = MaterialTheme.typography.bodyLarge
        )

        if (category == null) {
            CategoryTile("Lost outdoors", "Stop, assess, call for help") { category = it }
            CategoryTile("Bleeding", "Call emergency services first, then pressure") { category = it }
            CategoryTile("Power cut", "Keep warm, signal, conserve battery") { category = it }
        } else if (category == "Lost outdoors" && stepIndex < lostOutdoorsQuestions.size) {
            val q = lostOutdoorsQuestions[stepIndex]
            Text("Question ${stepIndex + 1} of ${lostOutdoorsQuestions.size}", style = MaterialTheme.typography.bodyMedium)
            Text(q.prompt, style = MaterialTheme.typography.titleMedium)
            for (opt in q.options) {
                Button(
                    onClick = {
                        // Create the situation on first answer (in-memory this stage).
                        if (answers.isEmpty()) {
                            val now = System.currentTimeMillis()
                            val created = SituationRules.createActiveIfNone(
                                existing = situations,
                                id = UUID.randomUUID().toString(),
                                createdAt = now,
                                title = "Lost outdoors"
                            )
                            if (created != null) {
                                situations.add(created)
                                activeSituationId = created.id
                            } else {
                                activeSituationId = SituationRules.activeOrNull(situations)?.id
                            }
                        }
                        answers = answers.toMutableList().apply { add(opt) }
                        stepIndex++
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) { Text(opt) }
            }
        } else if (record != null) {
            InstructionStepper(
                record = record,
                onDone = {
                    category = null
                    stepIndex = 0
                    answers = mutableListOf()
                    onClearCategory()
                }
            )
        }

        activeSituationId?.let { id ->
            val s = situations.firstOrNull { it.id == id }
            if (s != null) {
                HorizontalDivider()
                Text("Active situation: ${s.title} (${s.state.name})", style = MaterialTheme.typography.bodyMedium)
                if (s.state == SituationState.ACTIVE) {
                    OutlinedButton(onClick = { s.transitionTo(SituationState.PAUSED) }) {
                        Text("Pause situation")
                    }
                } else if (s.state == SituationState.PAUSED) {
                    OutlinedButton(onClick = { s.transitionTo(SituationState.ACTIVE) }) {
                        Text("Resume situation")
                    }
                }
                OutlinedButton(onClick = {
                    s.transitionTo(SituationState.CLOSED)
                    activeSituationId = null
                    category = null
                    stepIndex = 0
                    answers = mutableListOf()
                }) { Text("Close situation") }
            }
        }

        if (category != null && category != "Lost outdoors") {
            OutlinedButton(onClick = {
                category = null
                stepIndex = 0
                answers = mutableListOf()
                onClearCategory()
            }) { Text("Back to categories") }
        }
    }
}

@Composable
private fun CategoryTile(title: String, subtitle: String, onSelect: (String) -> Unit) {
    Card(
        onClick = { onSelect(title) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { contentDescription = "$title. $subtitle" },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun InstructionStepper(
    record: com.manicpanic82.survivor.domain.KnowledgeRecord,
    onDone: () -> Unit
) {
    var index by remember(record.id) { mutableStateOf(0) }
    val decision = remember(record) { SafetySupervisor.evaluate(record, SafetyContext()) }
    val steps = record.steps

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(record.title, style = MaterialTheme.typography.titleLarge)

        // Source + SAMPLE chip (text-first)
        val chipText = when (record.reviewStatus) {
            com.manicpanic82.survivor.domain.ReviewStatus.SAMPLE_UNREVIEWED ->
                "SAMPLE — unreviewed · ${record.sourceOrg} · v${record.version}"
            com.manicpanic82.survivor.domain.ReviewStatus.STALE ->
                "STALE — re-check before relying · ${record.sourceOrg}"
            com.manicpanic82.survivor.domain.ReviewStatus.REVIEWED ->
                "Reviewed · ${record.sourceOrg}"
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(chipText, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }

        // Escalation-first banner for high severity / supervisor decision
        if (decision is SafetyDecision.EscalationFirst) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Call 999 / 112 first", style = MaterialTheme.typography.titleMedium)
                    Text(decision.reason, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (decision is SafetyDecision.AllowWithSampleLabelling) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Sample guidance", style = MaterialTheme.typography.titleMedium)
                    Text(decision.reason, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Text("Step ${index + 1} of ${steps.size}", style = MaterialTheme.typography.bodyMedium)
        Text(
            steps[index],
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.fillMaxWidth()
        )

        // Warning block before action where relevant
        if (record.warnings.isNotEmpty() && index == 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Warnings", style = MaterialTheme.typography.titleSmall)
                    record.warnings.forEach { w -> Text("• $w", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        if (record.contraindications.isNotEmpty() && index == steps.lastIndex) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Important", style = MaterialTheme.typography.titleSmall)
                    record.contraindications.forEach { c -> Text("• $c", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (index > 0) {
                OutlinedButton(
                    onClick = { index-- },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                ) { Text("Back") }
            }
            if (index < steps.lastIndex) {
                Button(
                    onClick = { index++ },
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp)
                ) { Text("Next — I've done this") }
            } else {
                Button(
                    onClick = onDone,
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp)
                ) { Text("Finish") }
            }
        }
    }
}

// ------------------------- Field -------------------------

private data class Waypoint(val name: String, val note: String? = null)

@Composable
private fun FieldScreen() {
    var waypointName by remember { mutableStateOf("") }
    val waypoints = remember { mutableStateListOf<Waypoint>() }
    val snapshot = remember {
        CapabilitySnapshot(
            modelInstalled = false,
            knowledgePackPresent = false,
            mapsPresent = false,
            gpsCapable = null,
            gpsDetail = "Not checked — location permission not requested in stage 1",
            storageFreeGb = null,
            batteryPercent = null
        )
    }
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Field", style = MaterialTheme.typography.titleLarge)
        Text(
            "Honest capability state. Survivor does not invent a map, a position, or a route.",
            style = MaterialTheme.typography.bodyMedium
        )

        for (row in report.rows) {
            ReadinessRowView(
                symbol = when (row.status) {
                    ReadinessStatus.PASS -> "✓"
                    ReadinessStatus.WARN -> "▲"
                    ReadinessStatus.FAIL -> "✕"
                    ReadinessStatus.UNKNOWN -> "?"
                },
                name = row.displayName,
                detail = row.detail
            )
        }

        HorizontalDivider()

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No map pack installed", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Offline maps arrive with downloaded regional packs (next stages). " +
                        "Until then, Field shows capability state and your manual waypoints only. " +
                        "No bearing or distance is shown without coordinates you provided.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Text("Manual waypoints", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = waypointName,
            onValueChange = { waypointName = it },
            label = { Text("Waypoint name") },
            placeholder = { Text("e.g. Car park, fallen tree") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                val name = waypointName.trim()
                if (name.isNotEmpty()) {
                    waypoints.add(Waypoint(name = name))
                    waypointName = ""
                }
            },
            modifier = Modifier.heightIn(min = 56.dp),
            enabled = waypointName.isNotBlank()
        ) { Text("Add waypoint") }

        if (waypoints.isEmpty()) {
            Text(
                "No waypoints yet. Add a named place above; coordinates are not requested in stage 1.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            for (wp in waypoints) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(wp.name, style = MaterialTheme.typography.bodyLarge)
                        Text("Manual entry — no coordinates recorded", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// ------------------------- Conversation -------------------------

private data class ChatMessage(val fromUser: Boolean, val text: String, val reply: AssistantReply? = null)

@Composable
private fun ConversationScreen() {
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Conversation", style = MaterialTheme.typography.titleLarge)
        Text(
            "Answers are composed only from stored local guidance and labelled " +
                "\"${DeterministicAssistant.NO_MODEL_LABEL}\". No AI model is installed in stage 1.",
            style = MaterialTheme.typography.bodyMedium
        )

        if (messages.isEmpty()) {
            Text("Try:", style = MaterialTheme.typography.titleSmall)
            listOf(
                "I'm lost outdoors and it is getting dark",
                "Someone is bleeding heavily",
                "How do I keep warm and signal for help?"
            ).forEach { prompt ->
                OutlinedButton(
                    onClick = { input = prompt },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) { Text(prompt) }
            }
        }

        for (msg in messages) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = if (msg.fromUser) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                } else {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (msg.fromUser) "You" else "Survivor", style = MaterialTheme.typography.labelMedium)
                    Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                    msg.reply?.let { reply ->
                        if (reply.isSample) {
                            Text(
                                "SAMPLE — unreviewed guidance",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            DeterministicAssistant.NO_MODEL_LABEL,
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (reply.provenance.isNotEmpty()) {
                            Text("Sources:", style = MaterialTheme.typography.labelMedium)
                            reply.provenance.forEach { p ->
                                Text("• $p", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Ask about staying safe") },
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 3
            )
            Button(
                onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        messages.add(ChatMessage(fromUser = true, text = q))
                        val hits = DeterministicSearch.search(q)
                        val reply = DeterministicAssistant.answer(q, hits)
                        messages.add(ChatMessage(fromUser = false, text = reply.message, reply = reply))
                        input = ""
                    }
                },
                modifier = Modifier.heightIn(min = 56.dp),
                enabled = input.isNotBlank()
            ) { Text("Send") }
        }
    }
}

// ------------------------- Disaster status -------------------------

@Composable
private fun DisasterStatusScreen() {
    var profileType by remember { mutableStateOf("") }
    var sinceText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Disaster status", style = MaterialTheme.typography.titleLarge)
        Text(
            "A disaster profile is only ever set manually by you. " +
                "Losing connectivity, signal, or power never switches it on automatically, " +
                "and Survivor never claims a disaster is happening based on a missing signal.",
            style = MaterialTheme.typography.bodyMedium
        )

        if (!active) {
            Text("No disaster profile is active.", style = MaterialTheme.typography.bodyLarge)
            OutlinedTextField(
                value = profileType,
                onValueChange = { profileType = it },
                label = { Text("Type (your words)") },
                placeholder = { Text("e.g. Flooding in my area") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = sinceText,
                onValueChange = { sinceText = it },
                label = { Text("Since (your words)") },
                placeholder = { Text("e.g. 14:30 today") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(
                onClick = { active = true },
                modifier = Modifier.heightIn(min = 56.dp).fillMaxWidth(),
                enabled = profileType.isNotBlank()
            ) { Text("Set disaster profile") }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Disaster profile active (manual)", style = MaterialTheme.typography.titleMedium)
                    Text("Type: ${profileType.ifBlank { "—" }}", style = MaterialTheme.typography.bodyLarge)
                    Text("Since: ${sinceText.ifBlank { "—" }}", style = MaterialTheme.typography.bodyLarge)
                    Text("Source: entered by you. Not auto-detected.", style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.heightIn(min = 56.dp).fillMaxWidth()
            ) { Text("Clear disaster profile") }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear disaster profile?") },
            text = { Text("This removes the manually entered disaster profile. It does not delete any situations, waypoints, or stored guidance.") },
            confirmButton = {
                Button(onClick = {
                    active = false
                    profileType = ""
                    sinceText = ""
                    showClearConfirm = false
                }) { Text("Clear it") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Keep it") }
            }
        )
    }
}

// ------------------------- Settings -------------------------

@Composable
private fun SettingsScreen() {
    var reduceMotion by remember { mutableStateOf(false) }
    var largeTextNote by remember { mutableStateOf(false) }

    val snapshot = remember {
        CapabilitySnapshot(
            modelInstalled = false,
            knowledgePackPresent = false,
            mapsPresent = false,
            gpsCapable = null,
            storageFreeGb = null,
            batteryPercent = null
        )
    }
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)

        Text("Accessibility", style = MaterialTheme.typography.titleMedium)
        SettingSwitchRow(
            title = "Reduce motion",
            subtitle = "Shortens or disables animation. Placeholder in stage 1 — recorded but not yet applied to transitions.",
            checked = reduceMotion,
            onCheckedChange = { reduceMotion = it }
        )
        SettingSwitchRow(
            title = "Large text",
            subtitle = "Note only in stage 1: Survivor scales with your system font size up to 200%. " +
                "Use Android Settings → Display → Font size. No in-app override yet.",
            checked = largeTextNote,
            onCheckedChange = { largeTextNote = it }
        )

        HorizontalDivider()

        Text("Storage & resources", style = MaterialTheme.typography.titleMedium)
        Text(report.summary, style = MaterialTheme.typography.bodyLarge)
        for (row in report.rows) {
            ReadinessRowView(
                symbol = when (row.status) {
                    ReadinessStatus.PASS -> "✓"
                    ReadinessStatus.WARN -> "▲"
                    ReadinessStatus.FAIL -> "✕"
                    ReadinessStatus.UNKNOWN -> "?"
                },
                name = row.displayName,
                detail = row.detail
            )
        }
        Text(
            "Model: not installed. Knowledge pack: not installed. Map pack: not installed. " +
                "Downloads are not available in stage 1 and nothing is fetched automatically.",
            style = MaterialTheme.typography.bodyMedium
        )

        HorizontalDivider()
        Text("About", style = MaterialTheme.typography.titleMedium)
        Text(
            "The Survivor stage 1 shell. All state is held in memory only this stage; " +
                "persistence (Room/DataStore) arrives next stage. Emergency calling opens your " +
                "phone dialler — Survivor never places a call itself.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}

// Loading placeholder kept for future bounded async states (unused in stage 1 flows).
@Suppress("unused")
@Composable
private fun LoadingPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
