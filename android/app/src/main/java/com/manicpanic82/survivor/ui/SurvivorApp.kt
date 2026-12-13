package com.manicpanic82.survivor.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import com.manicpanic82.survivor.SurvivorApplication
import com.manicpanic82.survivor.di.AppContainer
import com.manicpanic82.survivor.di.LocalAppContainer
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.AppSettings
import com.manicpanic82.survivor.domain.AssistantReply
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.DisasterProfileSettings
import com.manicpanic82.survivor.domain.LocationSnapshotRecord
import com.manicpanic82.survivor.domain.MessageRole
import com.manicpanic82.survivor.domain.ProvenanceType
import com.manicpanic82.survivor.domain.ReadinessCheckStatus
import com.manicpanic82.survivor.domain.SituationCheckpoint
import com.manicpanic82.survivor.domain.StoredMessage
import com.manicpanic82.survivor.domain.StoredReadinessCheck
import com.manicpanic82.survivor.domain.StoredWaypoint
import com.manicpanic82.survivor.domain.WaypointSource
import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import com.manicpanic82.survivor.ui.theme.SurvivorTheme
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

private const val DEFAULT_SESSION_ID = "default-session"

@Composable
fun SurvivorApp() {
    val appContext = LocalContext.current.applicationContext
    val container = remember(appContext) { (appContext as SurvivorApplication).container }
    CompositionLocalProvider(LocalAppContainer provides container) {
        SurvivorAppContent(container)
    }
}

@Composable
private fun SurvivorAppContent(container: AppContainer) {
    val scope = rememberCoroutineScope()
    var destination by remember { mutableStateOf(Destination.HOME) }
    var showCallConfirm by remember { mutableStateOf(false) }
    var selectedEmergencyCategory by remember { mutableStateOf<String?>(null) }

    val settings by container.settingsRepository.settings.collectAsState(initial = AppSettings())
    val capability by container.capabilityService.snapshot.collectAsState()
    val activeSituation by container.situationRepository.active.collectAsState(initial = null)
    val waypoints by container.waypointRepository.waypoints.collectAsState(initial = emptyList())
    val messages by container.messageRepository.messages(DEFAULT_SESSION_ID).collectAsState(initial = emptyList())
    val readinessChecks by container.readinessRepository.checks().collectAsState(initial = emptyList())
    val samplePack by container.packRepository.packState(AppContainer.SAMPLE_PACK_ID, AppContainer.SAMPLE_PACK_VERSION)
        .collectAsState(initial = null)
    var packsSizeBytes by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        container.capabilityService.refreshNow()
        packsSizeBytes = container.packsDirSizeBytes()
        if (container.packRepository.active(AppContainer.SAMPLE_PACK_ID) == null) {
            container.installBundledSamplePack()
            packsSizeBytes = container.packsDirSizeBytes()
        }
    }
    val lastSelfTestAt = readinessChecks.maxOfOrNull { it.checkedAt }
    val snapshot = capability.copy(lastSelfTestAt = lastSelfTestAt)

    SurvivorTheme(darkTheme = settings.themeDark ?: isSystemInDarkTheme()) {
        Scaffold(
            topBar = { TopBar(destination = destination, onNavigate = { destination = it }, onSettings = { destination = Destination.SETTINGS }) },
            bottomBar = { EmergencyCallBar(onClick = { showCallConfirm = true }) }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (destination) {
                    Destination.HOME -> HomeScreen(
                        snapshot = snapshot, container = container,
                        onNavigate = { destination = it },
                        onEmergencyCategory = { cat -> selectedEmergencyCategory = cat; destination = Destination.EMERGENCY },
                    )
                    Destination.EMERGENCY -> EmergencyScreen(
                        initialCategory = selectedEmergencyCategory,
                        activeSituation = activeSituation,
                        onClearCategory = { selectedEmergencyCategory = null },
                        onCreateOrRestore = { title ->
                            scope.launch { container.situationRepository.createOrRestore(title) }
                        },
                        onCheckpoint = { note, step ->
                            val id = activeSituation?.id
                            if (id != null) {
                                scope.launch {
                                    container.situationRepository.appendCheckpoint(
                                        SituationCheckpoint(id, note, System.currentTimeMillis(), step))
                                }
                            }
                        },
                        onTransition = { next ->
                            activeSituation?.id?.let { id -> scope.launch { container.situationRepository.transition(id, next) } }
                        },
                    )
                    Destination.FIELD -> FieldScreen(
                        snapshot = snapshot, waypoints = waypoints, container = container,
                        onAddWaypoint = { name ->
                            scope.launch {
                                val now = System.currentTimeMillis()
                                container.waypointRepository.add(StoredWaypoint(
                                    id = UUID.randomUUID().toString(), name = name, createdAt = now, updatedAt = now,
                                    source = WaypointSource.MANUAL))
                            }
                        },
                    )
                    Destination.CONVERSATION -> ConversationScreen(messages = messages, onSend = { query, reply, hits ->
                        scope.launch {
                            val now = System.currentTimeMillis()
                            container.messageRepository.append(StoredMessage(
                                UUID.randomUUID().toString(), DEFAULT_SESSION_ID, MessageRole.USER, query, now))
                            val first = hits.firstOrNull()?.record
                            container.messageRepository.append(StoredMessage(
                                id = UUID.randomUUID().toString(), sessionId = DEFAULT_SESSION_ID,
                                role = MessageRole.ASSISTANT, body = reply.message, createdAt = now + 1,
                                provenanceType = ProvenanceType.DETERMINISTIC,
                                knowledgeRefId = first?.id, knowledgePackVersion = first?.version, modelId = null))
                        }
                    })
                    Destination.SETTINGS -> SettingsScreen(
                        snapshot = snapshot, samplePack = samplePack, packsSizeBytes = packsSizeBytes,
                        settings = settings,
                        onVerifySamplePack = { scope.launch { container.installBundledSamplePack(); packsSizeBytes = container.packsDirSizeBytes() } },
                        onThemeDark = { dark -> scope.launch { container.settingsRepository.setThemeDark(dark) } },
                    )
                    Destination.DISASTER -> DisasterStatusScreen(
                        disaster = settings.disaster,
                        onSet = { profile -> scope.launch { container.settingsRepository.setDisaster(profile) } },
                        onClear = { scope.launch { container.settingsRepository.setDisaster(DisasterProfileSettings()) } },
                    )
                }
            }
        }
        if (showCallConfirm) CallConfirmDialog(onDismiss = { showCallConfirm = false })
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
    snapshot: CapabilitySnapshot,
    container: AppContainer,
    onNavigate: (Destination) -> Unit,
    onEmergencyCategory: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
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
        Button(onClick = {
            container.capabilityService.refreshNow()
            scope.launch {
                val now = System.currentTimeMillis()
                val fresh = container.capabilityService.snapshot.value.copy(lastSelfTestAt = now)
                val freshReport = ReadinessCalculator.calculate(fresh)
                container.readinessRepository.saveAll(freshReport.rows.map { row ->
                    StoredReadinessCheck(row.resourceKey, ReadinessCheckStatus.valueOf(row.status.name), row.detail, now)
                })
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Run self-test") }
        snapshot.lastSelfTestAt?.let { Text("Last self-test saved locally (epoch $it).", style = MaterialTheme.typography.bodySmall) }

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
    activeSituation: Situation?,
    onClearCategory: () -> Unit,
    onCreateOrRestore: (String) -> Unit,
    onCheckpoint: (String, Int?) -> Unit,
    onTransition: (SituationState) -> Unit,
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var answers by remember { mutableStateOf(mutableListOf<String>()) }
    var stepIndex by remember { mutableStateOf(0) }
    val activeSituationId = activeSituation?.id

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
                        // Create-or-restore persisted situation on first answer; checkpoint per answer.
                        if (answers.isEmpty()) onCreateOrRestore("Lost outdoors")
                        answers = answers.toMutableList().apply { add(opt) }
                        onCheckpoint("assessment-answer-${stepIndex + 1}: $opt", stepIndex)
                        stepIndex++
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) { Text(opt) }
            }
        } else if (record != null) {
            InstructionStepper(
                record = record,
                onStepAdvance = { idx -> onCheckpoint("stepper-advance-${record.id}", idx) },
                onDone = {
                    category = null
                    stepIndex = 0
                    answers = mutableListOf()
                    onClearCategory()
                }
            )
        }

        activeSituation?.let { s ->
            HorizontalDivider()
            Text("Active situation: ${s.title} (${s.state.name})", style = MaterialTheme.typography.bodyMedium)
            if (s.state == SituationState.ACTIVE) {
                OutlinedButton(onClick = { onTransition(SituationState.PAUSED) }) { Text("Pause situation") }
            } else if (s.state == SituationState.PAUSED) {
                OutlinedButton(onClick = { onTransition(SituationState.ACTIVE) }) { Text("Resume situation") }
            }
            OutlinedButton(onClick = {
                onTransition(SituationState.CLOSED)
                category = null; stepIndex = 0; answers = mutableListOf()
            }) { Text("Close situation") }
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
    onStepAdvance: (Int) -> Unit = {},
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
                    onClick = { onStepAdvance(index); index++ },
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

@Composable
private fun FieldScreen(
    snapshot: CapabilitySnapshot,
    waypoints: List<StoredWaypoint>,
    container: AppContainer,
    onAddWaypoint: (String) -> Unit,
) {
    var waypointName by remember { mutableStateOf("") }
    var showRationale by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var locationFixText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }

    fun requestFreshFix() {
        scope.launch {
            locationStatus = "Waiting for a location fix (up to 5 seconds)…"
            when (val result = container.locationProvider.freshFix(5_000L)) {
                is AppResult.Success -> {
                    val fix = result.data
                    locationFixText = "±${fix.accuracyM.toInt()} m · age ${(fix.ageMs / 1000)}s · ${fix.provider} · ${fix.quality.name}" +
                        (if (fix.isMock) " · mock location" else "")
                    locationStatus = "Location fix found (${fix.quality.name})."
                    val now = System.currentTimeMillis()
                    container.locationSnapshotRepository.save(LocationSnapshotRecord(
                        id = UUID.randomUUID().toString(), latitude = fix.latitude, longitude = fix.longitude,
                        accuracyM = fix.accuracyM, bearingDeg = null, provider = fix.provider,
                        capturedAt = fix.capturedAt, quality = fix.quality, isMock = fix.isMock))
                }
                is AppResult.Failure -> {
                    locationStatus = if (result.error == com.manicpanic82.survivor.domain.DomainError.PermissionDenied)
                        "Location permission denied or provider off. You can still add manual waypoints below."
                    else "No location fix available yet. You can still add manual waypoints below."
                    locationFixText = null
                }
            }
            container.capabilityService.refreshNow()
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) requestFreshFix() else locationStatus =
            "Location permission denied. You can still add manual waypoints below."
    }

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

        Button(onClick = { showRationale = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Use my location")
        }
        locationStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        locationFixText?.let { Text("Fix: $it", style = MaterialTheme.typography.bodyLarge) }
        Text("Coordinates are shown only as accuracy, age and provider. No bearing is invented.", style = MaterialTheme.typography.bodySmall)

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
                    onAddWaypoint(name)
                    waypointName = ""
                }
            },
            modifier = Modifier.heightIn(min = 56.dp),
            enabled = waypointName.isNotBlank()
        ) { Text("Add waypoint") }

        if (waypoints.isEmpty()) {
            Text(
                "No waypoints yet. Add a named place above; coordinates are optional.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            for (wp in waypoints) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(wp.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (wp.latitude != null) "Saved · ${wp.source.name}" else "Manual entry — no coordinates recorded",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text("Use your location?") },
            text = { Text("Survivor uses your location only to show a one-off fix with its accuracy and age, and to save a location snapshot on this device. It is never sent anywhere. You can deny this and still use manual waypoints.") },
            confirmButton = {
                Button(onClick = {
                    showRationale = false
                    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showRationale = false }) { Text("Not now") } },
        )
    }
}

// ------------------------- Conversation -------------------------

@Composable
private fun ConversationScreen(
    messages: List<StoredMessage>,
    onSend: (String, AssistantReply, List<com.manicpanic82.survivor.domain.KnowledgeHit>) -> Unit,
) {
    var input by remember { mutableStateOf("") }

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
            val fromUser = msg.role == MessageRole.USER
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = if (fromUser) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                } else {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (fromUser) "You" else "Survivor", style = MaterialTheme.typography.labelMedium)
                    Text(msg.body, style = MaterialTheme.typography.bodyLarge)
                    if (!fromUser) {
                        Text("SAMPLE — unreviewed guidance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        Text(DeterministicAssistant.NO_MODEL_LABEL, style = MaterialTheme.typography.labelMedium)
                        if (msg.knowledgeRefId != null) {
                            Text("Sources:", style = MaterialTheme.typography.labelMedium)
                            Text("• ${msg.knowledgeRefId}@${msg.knowledgePackVersion ?: "?"} (${msg.provenanceType?.name ?: "DETERMINISTIC"})", style = MaterialTheme.typography.bodySmall)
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
                        val hits = DeterministicSearch.search(q)
                        val reply = DeterministicAssistant.answer(q, hits)
                        onSend(q, reply, hits)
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
private fun DisasterStatusScreen(
    disaster: DisasterProfileSettings,
    onSet: (DisasterProfileSettings) -> Unit,
    onClear: () -> Unit,
) {
    var profileType by remember(disaster.type) { mutableStateOf(disaster.type ?: "") }
    var sinceText by remember(disaster.sinceText) { mutableStateOf(disaster.sinceText ?: "") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val active = disaster.active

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
                onClick = { onSet(DisasterProfileSettings(active = true, type = profileType.trim(), sinceText = sinceText.trim().ifBlank { null }, sinceEpochMs = System.currentTimeMillis())) },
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
                    onClear()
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
private fun SettingsScreen(
    snapshot: CapabilitySnapshot,
    samplePack: PackInstallRecord?,
    packsSizeBytes: Long,
    settings: AppSettings,
    onVerifySamplePack: () -> Unit,
    onThemeDark: (Boolean?) -> Unit,
) {
    var reduceMotion by remember { mutableStateOf(false) }
    var largeTextNote by remember { mutableStateOf(false) }
    var packStatus by remember { mutableStateOf<String?>(null) }
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }
    val darkChecked = settings.themeDark == true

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
            "Model: not installed. Map pack: not installed. Nothing is fetched automatically; " +
                "pack downloads run only from the explicit button below (bundled sample copy, offline).",
            style = MaterialTheme.typography.bodyMedium
        )
        Text("Packs storage used: $packsSizeBytes bytes. Storage budget: ${settings.storageBudgetMb} MB.", style = MaterialTheme.typography.bodyLarge)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SAMPLE knowledge pack", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (samplePack == null) "Not installed yet."
                    else "State: ${samplePack.state.name} · v${samplePack.version} · ${samplePack.signatureStatus.name} (checksum-only until signing closes) · ${samplePack.failureReason ?: "verified by SHA-256"}",
                    style = MaterialTheme.typography.bodyLarge)
                packStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { packStatus = "Verifying bundled sample pack…"; onVerifySamplePack() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Download / verify sample pack") }
            }
        }
        SettingSwitchRow(
            title = "Dark theme",
            subtitle = "Persisted in DataStore settings. Off follows your system appearance until toggled.",
            checked = darkChecked,
            onCheckedChange = { onThemeDark(it) }
        )

        HorizontalDivider()
        Text("About", style = MaterialTheme.typography.titleMedium)
        Text(
            "The Survivor stage 2 shell. Situations, waypoints, messages and settings persist locally " +
                "(Room/DataStore) and restore after process death. Emergency calling opens your " +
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
