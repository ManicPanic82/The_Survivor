package com.manicpanic82.survivor.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.manicpanic82.survivor.domain.backup.IntegrityStatus
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manicpanic82.survivor.domain.ConnectivityState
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
import com.manicpanic82.survivor.domain.ReadinessRow
import com.manicpanic82.survivor.domain.ReadinessStatus
import com.manicpanic82.survivor.domain.SituationCheckpoint
import com.manicpanic82.survivor.domain.StoredMessage
import com.manicpanic82.survivor.domain.StoredReadinessCheck
import com.manicpanic82.survivor.domain.StoredWaypoint
import com.manicpanic82.survivor.domain.WaypointSource
import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import com.manicpanic82.survivor.domain.resources.SignatureStatus
import com.manicpanic82.survivor.domain.resources.needsBundledSampleInstall
import com.manicpanic82.survivor.ui.theme.SurvivorTheme
import com.manicpanic82.survivor.domain.DeterministicAssistant
import com.manicpanic82.survivor.domain.DeterministicSearch
import com.manicpanic82.survivor.domain.KnowledgeQuery
import com.manicpanic82.survivor.domain.intelligence.Intent as DomainIntent
import com.manicpanic82.survivor.domain.intelligence.IntentClassifier
import com.manicpanic82.survivor.domain.intelligence.ModelChunk
import com.manicpanic82.survivor.domain.intelligence.ModelRequest
import com.manicpanic82.survivor.domain.intelligence.RouteDecision
import com.manicpanic82.survivor.domain.intelligence.SituationPlanner
import com.manicpanic82.survivor.domain.intelligence.SpecialistRouter
import com.manicpanic82.survivor.domain.safety.EmergencyEvent
import com.manicpanic82.survivor.domain.safety.EmergencySession
import com.manicpanic82.survivor.domain.safety.EmergencySessionMachine
import com.manicpanic82.survivor.domain.safety.QuestionId
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.toList
import com.manicpanic82.survivor.domain.LocationFix
import com.manicpanic82.survivor.domain.PowerActions
import com.manicpanic82.survivor.domain.PowerLevel
import com.manicpanic82.survivor.domain.PowerPolicy
import com.manicpanic82.survivor.domain.PowerSnapshot
import com.manicpanic82.survivor.domain.ReadinessCalculator
import com.manicpanic82.survivor.domain.environment.DaylightCalculator
import com.manicpanic82.survivor.domain.environment.DaylightResult
import com.manicpanic82.survivor.domain.environment.EnvironmentContextBuilder
import com.manicpanic82.survivor.domain.navigation.CompassAccuracy
import com.manicpanic82.survivor.domain.navigation.CompassReading
import com.manicpanic82.survivor.domain.navigation.GeoMath
import com.manicpanic82.survivor.domain.navigation.RoutePlan
import com.manicpanic82.survivor.domain.navigation.RouteRequest
import com.manicpanic82.survivor.domain.SafetyContext
import com.manicpanic82.survivor.domain.SafetyDecision
import com.manicpanic82.survivor.domain.SafetySupervisor
import com.manicpanic82.survivor.domain.CapabilityState
import com.manicpanic82.survivor.domain.Situation
import com.manicpanic82.survivor.domain.SessionProgress
import com.manicpanic82.survivor.domain.SituationRules
import com.manicpanic82.survivor.domain.communications.NearbyKind
import com.manicpanic82.survivor.domain.communications.NearbyMessage
import com.manicpanic82.survivor.domain.communications.NearbyState
import com.manicpanic82.survivor.domain.speech.SpeechAvailability
import androidx.compose.foundation.Image
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import java.io.File
import com.manicpanic82.survivor.domain.SituationState
import com.manicpanic82.survivor.ui.theme.DangerRed
import com.manicpanic82.survivor.ui.theme.SuccessGreen
import com.manicpanic82.survivor.ui.theme.emergencyCallRed
import com.manicpanic82.survivor.ui.theme.warningTextColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Top-level destinations. Stage 1 uses simple state-based routing
 * (remember/mutableStateOf) instead of Navigation-Compose to keep the
 * shell dependency-light; navigation will be revisited when back-stack
 * and deep-link needs arrive.
 */
private enum class Destination {
    HOME, EMERGENCY, FIELD, CONVERSATION, SETTINGS, DISASTER, PREPAREDNESS
}

/** One primary bottom-bar tab: destination, label model and icon. */
private data class PrimaryNavTab(
    val destination: Destination,
    val tab: PrimaryTab,
    val icon: ImageVector,
)

private val primaryNavTabs = listOf(
    PrimaryNavTab(Destination.HOME, PrimaryTab.HOME, Icons.Filled.Home),
    PrimaryNavTab(Destination.EMERGENCY, PrimaryTab.EMERGENCY, Icons.Filled.Warning),
    PrimaryNavTab(Destination.FIELD, PrimaryTab.FIELD, Icons.Filled.Place),
    PrimaryNavTab(Destination.DISASTER, PrimaryTab.DISASTER, Icons.Filled.Notifications),
)

private const val DEFAULT_SESSION_ID = "default-session"

/** Human-readable local date/time for stored epoch-ms values (raw epoch was shown to users pre-2026-12-13). */
private fun formatEpochMs(epochMs: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.UK).format(Date(epochMs))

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
    // rememberSaveable: navigation state must survive Activity recreation
    // (rotation/config change). On the CPH2307, auto-rotate recreated the
    // Activity and every tab tap "reverted" to Home with plain remember
    // (device evidence 2026-12-13).
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var showCallConfirm by rememberSaveable { mutableStateOf(false) }
    var selectedEmergencyCategory by rememberSaveable { mutableStateOf<String?>(null) }
    // Bumped when the Emergency tab is tapped while it is already open, or when the
    // top-bar back icon is pressed inside an open category. The screen resets itself.
    var emergencyResetSignal by rememberSaveable { mutableStateOf(0) }
    var emergencyCategoryOpen by rememberSaveable { mutableStateOf(false) }

    val settings by container.settingsRepository.settings.collectAsState(initial = AppSettings())
    val capability by container.capabilityService.snapshot.collectAsState()
    val activeSituation by container.situationRepository.active.collectAsState(initial = null)
    val waypoints by container.waypointRepository.waypoints.collectAsState(initial = emptyList())
    val messages by container.messageRepository.messages(DEFAULT_SESSION_ID).collectAsState(initial = emptyList())
    val readinessChecks by container.readinessRepository.checks().collectAsState(initial = emptyList())
    val powerSnapshot by container.powerProfile.snapshot.collectAsState()
    val preparedItems by container.preparednessRepository.allItems().collectAsState(initial = emptyList())
    val emergencyContacts by container.emergencyContactRepository.contacts().collectAsState(initial = emptyList())
    val connectivityState by container.connectivityMonitor.state.collectAsState()
    var latestSnapshot by remember { mutableStateOf<LocationSnapshotRecord?>(null) }
    var cachedWeatherText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(destination) {
        latestSnapshot = runCatching { container.locationSnapshotRepository.latest() }.getOrNull()
        // Weather: cached-only provider — stale/unavailable is labelled, never shown as live.
        val w = container.weatherProvider.current("UK") as? AppResult.Success
        cachedWeatherText = w?.data?.let { weather ->
            if (weather.isStale) "Cached weather (stale): ${weather.description} — not live"
            else "Cached weather: ${weather.description} — not live (offline)"
        }
    }
    val samplePack by container.packRepository.packState(AppContainer.SAMPLE_PACK_ID, AppContainer.SAMPLE_PACK_VERSION)
        .collectAsState(initial = null)
    var packsSizeBytes by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        container.ensureKnowledgeSeeded()
        packsSizeBytes = container.packsDirSizeBytes()
        // The DB seed installs an ACTIVE knowledge_packs row with no file/checksum;
        // install the bundled file pack too (verified copy on disk) unless a
        // file-backed ACTIVE record already exists. Without this the file pack
        // never installs on first run (device evidence 2026-12-13: packs = 0 bytes,
        // Settings contradicted Home capability state).
        if (container.packRepository.active(AppContainer.SAMPLE_PACK_ID).needsBundledSampleInstall()) {
            container.installBundledSamplePack()
            packsSizeBytes = container.packsDirSizeBytes()
        }
        // Refresh only AFTER seed/install: refreshNow() is async and the snapshot is
        // what Home displays. Refreshing first left a fresh install showing the seed
        // row ("v0.1.0") while Settings already showed the installed file pack
        // ("v0.1.0-sample"), on both debug and release (device evidence 2026-12-17).
        container.capabilityService.refresh()
        container.refreshCapabilityRegistry()
    }
    val lastSelfTestAt = readinessChecks.maxOfOrNull { it.checkedAt }
    val snapshot = capability.copy(lastSelfTestAt = lastSelfTestAt)
    // Secondary screens reached from Home keep the Home tab marked; Settings has
    // its own top-bar route, so no primary tab is selected there.
    val selectedTab = when (destination) {
        Destination.EMERGENCY -> Destination.EMERGENCY
        Destination.FIELD -> Destination.FIELD
        Destination.DISASTER -> Destination.DISASTER
        Destination.HOME, Destination.CONVERSATION, Destination.PREPAREDNESS -> Destination.HOME
        Destination.SETTINGS -> null
    }

    SurvivorTheme(darkTheme = settings.themeDark ?: isSystemInDarkTheme()) {
        // App-level back: secondary screens and tabs step back to Home before the
        // system can finish the activity. Dialogs live in their own window and
        // dismiss themselves first; EmergencyScreen adds its own handler for
        // category/procedure detail, which takes priority over this one.
        BackHandler(enabled = destination != Destination.HOME) {
            destination = Destination.HOME
        }
        Scaffold(
            topBar = {
                TopBar(
                    onSettings = { destination = Destination.SETTINGS },
                    canGoBack = destination != Destination.HOME,
                    onBack = {
                        when {
                            // Inside an open Emergency category, back means "back to categories"
                            // (same as the system back gesture), not "leave the tab".
                            destination == Destination.EMERGENCY && emergencyCategoryOpen -> emergencyResetSignal++
                            destination != Destination.HOME -> destination = Destination.HOME
                            else -> Unit
                        }
                    },
                )
            },
            bottomBar = {
                // Emergency Console direction: the quiet, signal-aware call strip stays
                // persistent ABOVE the primary navigation bar (never disabled). The Column
                // owns the single navigation-bar inset; the strip keeps its own
                // navigationBarsPadding for standalone use (nested insets are consumed by
                // the parent), and the navigation bar adds none, so the two bars never
                // double-pad. Never fillMaxSize/fillMaxHeight inside bottomBar.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .navigationBarsPadding()
                ) {
                    EmergencyCallBar(
                        connectivityState = connectivityState,
                        onClick = { showCallConfirm = true },
                    )
                    SurvivorNavigationBar(
                        selected = selectedTab,
                        onSelect = { destination = it },
                        onReselect = {
                            // Re-tapping the current tab resets its internal state:
                            // an open category/procedure returns to the category list.
                            if (destination == Destination.EMERGENCY) emergencyResetSignal++
                        },
                    )
                }
            }
        ) { padding ->
            // Body line length stays readable on wide windows (tablet/landscape):
            // the whole app column is capped and centred, bars stay full width.
            Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                    when (destination) {
                    Destination.HOME -> HomeScreen(
                        snapshot = snapshot, container = container, activeSituation = activeSituation,
                        powerSnapshot = powerSnapshot, latestSnapshot = latestSnapshot,
                        connectivityState = connectivityState, cachedWeatherText = cachedWeatherText,
                        onNavigate = { destination = it },
                        onEmergencyCategory = { cat -> selectedEmergencyCategory = cat; destination = Destination.EMERGENCY },
                    )
                    Destination.EMERGENCY -> EmergencyScreen(
                        initialCategory = selectedEmergencyCategory,
                        resetSignal = emergencyResetSignal,
                        onCategoryOpenChanged = { emergencyCategoryOpen = it },
                        container = container,
                        activeSituation = activeSituation,
                        onClearCategory = { selectedEmergencyCategory = null },
                        onCreateOrRestore = { title, progress ->
                            scope.launch {
                                when (val r = container.situationRepository.createOrRestore(title)) {
                                    is AppResult.Success -> container.situationRepository.save(r.data.copy(progress = progress))
                                    is AppResult.Failure -> Unit
                                }
                            }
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
                        onProgress = { progress ->
                            // Persist assessment progress so a restored ACTIVE situation
                            // resumes where it left off (blank clears it).
                            activeSituation?.let { s ->
                                scope.launch {
                                    container.situationRepository.save(s.copy(progress = progress.ifBlank { null }))
                                }
                            }
                        },
                        onTransition = { next ->
                            activeSituation?.id?.let { id -> scope.launch { container.situationRepository.transition(id, next) } }
                        },
                    )
                    Destination.FIELD -> FieldScreen(
                        snapshot = snapshot, waypoints = waypoints, container = container,
                        latestSnapshot = latestSnapshot,
                        onAddWaypoint = { waypoint ->
                            scope.launch { container.waypointRepository.add(waypoint) }
                        },
                    )
                    Destination.PREPAREDNESS -> PreparednessScreen(container = container)
                    Destination.CONVERSATION -> ConversationScreen(
                        messages = messages, container = container,
                        onOpenEmergency = { destination = Destination.EMERGENCY },
                        onSend = { query, reply, hits ->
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
                        container = container,
                        snapshot = snapshot, samplePack = samplePack, packsSizeBytes = packsSizeBytes,
                        settings = settings, powerSnapshot = powerSnapshot,
                        onVerifySamplePack = { scope.launch { container.installBundledSamplePack(); packsSizeBytes = container.packsDirSizeBytes() } },
                        onThemeDark = { dark -> scope.launch { container.settingsRepository.setThemeDark(dark) } },
                    )
                    Destination.DISASTER -> DisasterStatusScreen(
                        disaster = settings.disaster, snapshot = snapshot, powerSnapshot = powerSnapshot,
                        preparedCount = preparedItems.size, contactsCount = emergencyContacts.size,
                        onSet = { profile -> scope.launch { container.settingsRepository.setDisaster(profile) } },
                        onClear = { scope.launch { container.settingsRepository.setDisaster(DisasterProfileSettings()) } },
                    )
                }
                }
            }
        }
        if (showCallConfirm) CallConfirmDialog(
            connectivityState = connectivityState,
            onDismiss = { showCallConfirm = false },
        )
    }
}

// ------------------------- Top bar -------------------------

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(onSettings: () -> Unit, canGoBack: Boolean = false, onBack: () -> Unit = {}) {
    androidx.compose.material3.TopAppBar(
        navigationIcon = {
            if (canGoBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            }
        },
        title = {
            // Single line and stable at 360dp: the title never wraps onto two lines
            // and never pushes the settings action off-screen. Ellipsis only if a
            // future, longer title cannot fit.
            Text(
                text = "The Survivor",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            // One label only: the icon is decorative and the button carries the
            // accessible name (TalkBack used to announce "Open settings, Settings").
            IconButton(onClick = onSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Open settings"
                )
            }
        }
    )
}

// ------------------------- Primary navigation -------------------------

/**
 * Primary bottom navigation bar.
 *
 * Material3's NavigationBar is fixed at 80dp and clips a wrapped label: at 200%
 * font scale on a 360dp-wide screen "Emergency" and "Disaster" need a second line.
 * This row is content-sized (80dp minimum) so both lines stay visible. Labels switch
 * to two balanced lines at large font scales ([NavigationLabels]) and the unbroken
 * word stays the accessible name.
 */
@Composable
private fun SurvivorNavigationBar(
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    onReselect: () -> Unit,
) {
    // At large font scales a full tab name cannot fit one 90dp line on a 360dp
    // screen, so labels switch to two explicitly balanced lines.
    val twoLineLabels = NavigationLabels.needsTwoLines(LocalDensity.current.fontScale)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .selectableGroup()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (item in primaryNavTabs) {
            val isSelected = selected == item.destination
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { if (isSelected) onReselect() else onSelect(item.destination) },
                    )
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                            else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = NavigationLabels.label(item.tab, twoLines = twoLineLabels),
                    modifier = Modifier.semantics {
                        contentDescription = NavigationLabels.spokenLabel(item.tab)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ------------------------- Emergency call bar -------------------------

/**
 * Persistent bottom emergency strip. Always visible, never disabled.
 * Opens a confirm dialog; Survivor never places the call itself.
 *
 * [connectivityState] only changes the honest second line - the strip never claims
 * a signal it does not have, and it never claims there is no signal when unsure.
 */
@Composable
private fun EmergencyCallBar(connectivityState: ConnectivityState, onClick: () -> Unit) {
    // NOTE: never use fillMaxSize()/fillMaxHeight() here. Scaffold measures the
    // bottomBar slot loosely (up to the full screen height), so a filling child
    // expands to cover the whole screen (regression caught on-device 2026-12-13).
    // Wrap content height, fill only the width, keep a >=48dp tap target.
    val detail = EmergencyCallStatus.detail(connectivityState)
    val noSignal = EmergencyCallStatus.isNoSignal(connectivityState)
    val callRed = emergencyCallRed()
    val detailColor = if (noSignal) warningTextColor() else MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = Modifier.fillMaxWidth()) {
        // Hairline top border separates the strip from the screen content.
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .navigationBarsPadding()
                .semantics(mergeDescendants = true) {
                    contentDescription = "Call emergency services, 999 or 112. $detail"
                },
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.dp, callRed.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = callRed,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Call 999 / 112",
                        style = MaterialTheme.typography.titleSmall,
                        color = callRed,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = detailColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun CallConfirmDialog(connectivityState: ConnectivityState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noSignal = EmergencyCallStatus.isNoSignal(connectivityState)
    val warningColor = warningTextColor()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Call emergency services?") },
        text = {
            Column {
                Text("Survivor does not place the call. It opens your phone dialler so you can call 999 or 112 yourself.")
                if (noSignal) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No signal - a call may not connect. Try moving to higher ground or another location.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = warningColor,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("You can also dial 112, which may work on a different network.")
            }
        },
        confirmButton = {
            // Hierarchy: 999 dominant (filled, error red, full width), 112 secondary
            // (outlined), Not now tertiary (text). The dialler handoff is unchanged:
            // both call actions only open the phone dialler with the chosen number.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        dialNow(context, "999")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Call 999", style = MaterialTheme.typography.titleMedium) }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        dialNow(context, "112")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Call 112") }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Not now") }
            }
        },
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
    activeSituation: Situation? = null,
    powerSnapshot: PowerSnapshot = PowerSnapshot(),
    latestSnapshot: LocationSnapshotRecord? = null,
    connectivityState: com.manicpanic82.survivor.domain.ConnectivityState = com.manicpanic82.survivor.domain.ConnectivityState.UNKNOWN,
    cachedWeatherText: String? = null,
    onNavigate: (Destination) -> Unit,
    onEmergencyCategory: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }
    // Stage 6 integrity: Unknown/Ok show nothing; Corrupt banners here only.
    // The persistent Emergency call bar is outside this screen and never blocked.
    val integrityStatus by container.integrityStatus.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Guidance-first entry (approved Emergency Console direction): "what to do
        // now" leads the Home content, before the readiness/capability rows. The
        // copy is the existing Emergency guidance card copy - no new survival text.
        Card(
            onClick = { onNavigate(Destination.EMERGENCY) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .semantics { contentDescription = "Emergency guidance. Step-by-step help, available offline. SAMPLE - unreviewed" },
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "What to do now",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    // Text-first honesty badge: stacked so it never squeezes into a
                    // narrow column at 200% font scale on a 360dp screen.
                    SampleBadge()
                }
                Text("Emergency guidance", style = MaterialTheme.typography.titleLarge)
                Text("Step-by-step help, available offline", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Text("Offline readiness", style = MaterialTheme.typography.titleLarge)
        Text(report.summary, style = MaterialTheme.typography.bodyLarge)
        ReadinessMissingLine(report.rows)

        if (integrityStatus is IntegrityStatus.Corrupt) {
            val corrupt = integrityStatus as IntegrityStatus.Corrupt
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Database check failed — export a backup now", style = MaterialTheme.typography.titleMedium)
                    Text("Detail: ${corrupt.detail}", style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { onNavigate(Destination.SETTINGS) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) { Text("Open Settings to export a backup") }
                }
            }
        }

        // Phase 7 power banner: copy is derived only from PowerPolicy actions, never over-claimed.
        if (powerSnapshot.profile != PowerLevel.NORMAL) {
            val shed = PowerPolicy.shedDescriptions(powerSnapshot.profile)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Low battery — ${UiLabels.powerLevel(powerSnapshot.profile)}: " +
                            "${powerSnapshot.levelPercent?.let { "$it%" } ?: "level unknown"}" +
                            if (powerSnapshot.powerSaveMode) " · battery saver on" else "",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (shed.isNotEmpty()) {
                        Text(
                            shed.joinToString(", ").replaceFirstChar { it.titlecase() } + ".",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // Phase 12 environment: calculated daylight + honest cached/unavailable weather.
        Text("Environment", style = MaterialTheme.typography.titleMedium)
        run {
            val now = System.currentTimeMillis()
            val lastFix = latestSnapshot?.let { snap ->
                LocationFix(snap.latitude, snap.longitude, snap.accuracyM, (now - snap.capturedAt).coerceAtLeast(0L),
                    snap.provider, snap.isMock, snap.quality, snap.capturedAt)
            }
            val fixNow = lastFix
            val daylight = fixNow?.let { fix ->
                DaylightCalculator.calculate(fix.latitude, fix.longitude, now / 86_400_000L)
            }
            val env = EnvironmentContextBuilder.build(now, lastFix, powerSnapshot, connectivityState, daylight, null)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (daylight is DaylightResult.Normal) {
                        val minutesLeft = ((daylight.sunsetUtcMinutes - (now / 60_000L % 1440)).toInt() + 1440) % 1440
                        val leftText = if (DaylightCalculator.isDaylight(now, fixNow.latitude, fixNow.longitude)) {
                            " · ${minutesLeft / 60}h ${minutesLeft % 60}m left"
                        } else " · currently dark (calculated)"
                        Text(
                            "Daylight (calculated): sunrise ${DaylightCalculator.formatUtc(daylight.sunriseUtcMinutes)}" +
                                " sunset ${DaylightCalculator.formatUtc(daylight.sunsetUtcMinutes)}$leftText",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(env.daylightLabel, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(env.daylightLabel, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        cachedWeatherText ?: "No live weather — offline mode never shows cached as live",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Text(
            "Checked from stored capability state. Nothing here needs a network connection.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = {
            scope.launch {
                val now = System.currentTimeMillis()
                // Await the refresh: reading snapshot.value right after refreshNow()
                // would persist the pre-refresh state as the self-test result.
                val fresh = container.capabilityService.refresh().copy(lastSelfTestAt = now)
                val freshReport = ReadinessCalculator.calculate(fresh)
                container.readinessRepository.saveAll(freshReport.rows.map { row ->
                    StoredReadinessCheck(row.resourceKey, ReadinessCheckStatus.valueOf(row.status.name), row.detail, now)
                })
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Run self-test") }
        snapshot.lastSelfTestAt?.let { Text("Last self-test saved locally (${formatEpochMs(it)}).", style = MaterialTheme.typography.bodySmall) }

        Spacer(Modifier.height(4.dp))

        Text("What is ready, what is not", style = MaterialTheme.typography.titleMedium)
        for (row in report.rows) {
            StatusRow(
                kind = StatusLabels.fromReadiness(row.status),
                label = row.displayName,
                detail = row.detail
            )
        }

        // Stage 3: planner-proposed tasks for the active situation (deterministic, low-battery/map aware).
        activeSituation?.let { situation ->
            HorizontalDivider()
            Text("Proposed tasks", style = MaterialTheme.typography.titleMedium)
            Text("For active situation: ${situation.title} (${UiLabels.situationState(situation.state)})", style = MaterialTheme.typography.bodyMedium)
            val guidanceRecord = remember(situation.title) {
                DeterministicSearch.search(situation.title).firstOrNull()?.record
            }
            val proposed = remember(situation.id, snapshot, powerSnapshot) {
                // Phase 7: feed PowerPolicy shed flag into the (already battery-aware) planner.
                SituationPlanner.plan(
                    situation, guidanceRecord, snapshot, hasGpsFix = latestSnapshot != null,
                    batterySaver = PowerPolicy.actionsFor(powerSnapshot.profile).shedModelEnhancement,
                )
            }
            if (proposed.isEmpty()) {
                Text("No tasks proposed. Open Emergency guidance for step-by-step help.", style = MaterialTheme.typography.bodyMedium)
            } else {
                for (task in proposed) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(task.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${task.kind} · ${UiLabels.taskState(task.state)}" + (task.provenanceRef?.let { " · $it" } ?: "") +
                                    (task.note?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Text("Go to", style = MaterialTheme.typography.titleMedium)
        NavButton("Field", "Maps, GPS and waypoints — shows what is available") {
            onNavigate(Destination.FIELD)
        }
        NavButton("Conversation", "Ask questions; answers come only from stored local guidance") {
            onNavigate(Destination.CONVERSATION)
        }
        NavButton("Preparedness", "Checklists, inventory, plan notes and emergency contacts — on this device only") {
            onNavigate(Destination.PREPAREDNESS)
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

/**
 * Text-first amber SAMPLE badge. The words carry the meaning; colour is only
 * reinforcement so the label stays readable for colour-blind users and TalkBack.
 */
@Composable
private fun SampleBadge(text: String = "SAMPLE - unreviewed") {
    val amber = warningTextColor()
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = amber.copy(alpha = 0.16f),
        contentColor = amber,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * Compact "what is missing" line shown directly under the readiness heading, so
 * the summary and every missing item are visible before the long status list.
 */
@Composable
private fun ReadinessMissingLine(rows: List<ReadinessRow>) {
    val missing = rows.filter { it.status == ReadinessStatus.FAIL }
    val attention = rows.filter { it.status == ReadinessStatus.WARN || it.status == ReadinessStatus.UNKNOWN }
    val text = buildString {
        if (missing.isEmpty()) append("No essential checks are missing.")
        else append("${missing.size} not ready: ${missing.joinToString { it.displayName }}")
        if (attention.isNotEmpty()) {
            append(if (missing.isEmpty()) "Needs attention: " else " · Needs attention: ")
            append(attention.joinToString { it.displayName })
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (missing.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else warningTextColor(),
    )
}

/**
 * One shared status row for readiness/capability lists (Home, Field, Disaster, Settings).
 *
 * The status is carried by the icon *shape* and by text (the icon's content description
 * plus the visible label/detail) - never by colour alone. [StatusKind] is mapped from
 * domain results by [StatusLabels] so the semantics are unit-tested without Compose.
 */
@Composable
internal fun StatusRow(kind: StatusKind, label: String, detail: String) {
    val icon = when (kind) {
        StatusKind.READY -> Icons.Filled.CheckCircle
        StatusKind.ATTENTION -> Icons.Filled.Warning
        StatusKind.NOT_READY -> Icons.Filled.Error
        StatusKind.UNKNOWN -> Icons.AutoMirrored.Filled.Help
        StatusKind.INFO -> Icons.Filled.Info
    }
    val tint = when (kind) {
        StatusKind.READY -> SuccessGreen
        StatusKind.ATTENTION -> warningTextColor()
        // Amber, never danger red: red stays reserved for emergency affordances.
        StatusKind.NOT_READY -> warningTextColor()
        StatusKind.UNKNOWN, StatusKind.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = StatusLabels.contentDescription(kind),
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
    resetSignal: Int = 0,
    onCategoryOpenChanged: (Boolean) -> Unit = {},
    container: AppContainer? = null,
    activeSituation: Situation?,
    onClearCategory: () -> Unit,
    onCreateOrRestore: (String, String) -> Unit,
    onCheckpoint: (String, Int?) -> Unit,
    onProgress: (String) -> Unit,
    onTransition: (SituationState) -> Unit,
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    // rememberSaveable: rotation must not wipe assessment answers.
    var answers by rememberSaveable { mutableStateOf<MutableList<String>>(arrayListOf()) }
    var stepIndex by rememberSaveable { mutableStateOf(0) }
    // Stage 3: pure EmergencySession machine drives assessment/stepper state (pause preserves answers).
    var session by remember { mutableStateOf<EmergencySession>(EmergencySession.Idle) }
    val activeSituationId = activeSituation?.id

    fun clearToCategories() {
        category = null
        stepIndex = 0
        answers = mutableListOf()
        session = EmergencySession.Idle
        onProgress("")
        onClearCategory()
    }

    // The app shell uses this to decide what the top-bar back icon means.
    LaunchedEffect(category) { onCategoryOpenChanged(category != null) }

    // Re-tapping the current Emergency tab (or top-bar back inside a category)
    // bumps the signal. Only a CHANGE resets: a restored signal after rotation
    // must not close the category the user is in.
    var lastResetSignal by remember { mutableStateOf(resetSignal) }
    LaunchedEffect(resetSignal) {
        if (resetSignal != lastResetSignal) {
            lastResetSignal = resetSignal
            if (category != null) clearToCategories()
        }
    }

    // Android back inside a category (assessment questionnaire or procedure
    // stepper) returns to the category list instead of leaving the tab. This
    // handler is composed after the app-level one, so it takes priority; open
    // dialogs are separate windows and still dismiss themselves first.
    BackHandler(enabled = category != null) { clearToCategories() }

    // Process-death resume: restore the persisted assessment progress (Room v3
    // situations.progress) for the ACTIVE situation, so the questionnaire resumes
    // at the saved question instead of restarting at Question 1.
    LaunchedEffect(activeSituationId, activeSituation?.progress) {
        val restored = SessionProgress.decode(activeSituation?.progress)
        if (restored != null && restored.first in 1..lostOutdoorsQuestions.size) {
            answers = restored.second.toMutableList()
            stepIndex = restored.first
            category = category ?: "Lost outdoors"
        }
    }

    val sampleRecord = remember(category) {
        when (category) {
            "Lost outdoors" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "lost-outdoors-stop-and-call" }
            "Bleeding" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "bleeding-pressure-to-wound" }
            "Power cut" -> com.manicpanic82.survivor.domain.SampleKnowledge.records.first { it.id == "power-cut-checklist" }
            else -> null
        }
    }
    // Repository-first guidance (integrity verified) with in-memory SAMPLE fallback on any DB failure.
    var repoRecord by remember(sampleRecord?.id) { mutableStateOf<com.manicpanic82.survivor.domain.KnowledgeRecord?>(null) }
    LaunchedEffect(sampleRecord?.id) {
        val rec = sampleRecord
        val c = container
        if (rec != null && c != null) {
            val result = c.knowledgeRepository.record(rec.id, rec.version)
            repoRecord = (result as? AppResult.Success)?.data // null on failure -> sampleRecord fallback below
        }
    }
    val record = repoRecord ?: sampleRecord

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Separate scroll state for each state (category list / assessment question
        // / category detail): key() replaces the scroll state whenever the state
        // changes, so entering a category always starts at the top and never
        // inherits the list offset (the intro and call banner used to clip away).
        // The header and intro scroll with the content so the category list gets
        // the full viewport and all three tiles fit without scrolling.
        key(category, stepIndex) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Emergency", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Call 999 / 112 first if anyone is in immediate danger. Guidance below is SAMPLE until reviewed.",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (category != null) {
                    OutlinedButton(
                        onClick = { clearToCategories() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Back to categories") }
                }

                if (category == null) {
                    CategoryTile("Lost outdoors", "Stop, assess, call for help", Icons.Filled.Explore) { category = it }
                    CategoryTile("Bleeding", "Call emergency services first, then pressure", Icons.Filled.MedicalServices) { category = it }
                    CategoryTile("Power cut", "Keep warm, signal, conserve battery", Icons.Filled.PowerSettingsNew) { category = it }
                } else if (category == "Lost outdoors" && stepIndex < lostOutdoorsQuestions.size) {
                    val q = lostOutdoorsQuestions[stepIndex]
                    Text("Question ${stepIndex + 1} of ${lostOutdoorsQuestions.size}", style = MaterialTheme.typography.bodyMedium)
                    QuestionProgressIndicator(total = lostOutdoorsQuestions.size, currentIndex = stepIndex)
                    Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                    for (opt in q.options) {
                        Button(
                            onClick = {
                                // Create-or-restore persisted situation on first answer; checkpoint per answer.
                                // Persist the first answer's progress together with creation: the
                                // activeSituation flow has not emitted yet at this point, so the
                                // onProgress(...) call below would be a no-op (device gap 2026-12-13).
                                val isFirstAnswer = answers.isEmpty()
                                answers = answers.toMutableList().apply { add(opt) }
                                if (isFirstAnswer) onCreateOrRestore("Lost outdoors", SessionProgress.encode(stepIndex + 1, answers))
                                val started = if (session is EmergencySession.Idle) {
                                    EmergencySessionMachine.reduce(session, EmergencyEvent.BeginAssessment)
                                } else session
                                session = EmergencySessionMachine.reduce(
                                    started, EmergencyEvent.Answer(QuestionId.entries[stepIndex.coerceIn(0, 3)], opt),
                                )
                                onCheckpoint("assessment-answer-${stepIndex + 1}: $opt", stepIndex)
                                stepIndex++
                                onProgress(SessionProgress.encode(stepIndex, answers))
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text(opt) }
                    }
                } else if (record != null) {
                    LaunchedEffect(record.id) {
                        if (session !is EmergencySession.PresentingStep && session !is EmergencySession.Paused) {
                            session = EmergencySessionMachine.reduce(
                                session, EmergencyEvent.BeginSteps(record.id, record.steps.size),
                            )
                        }
                    }
                    if (category == "Bleeding") {
                        // Escalation-first screen: call banner appears BEFORE any steps.
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Call 999 / 112 first", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Do not delay the emergency call to read the steps below. " +
                                        "These are SAMPLE, unreviewed general steps only.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    InstructionStepper(
                        record = record,
                        onStepAdvance = { idx ->
                            session = EmergencySessionMachine.reduce(session, EmergencyEvent.NextStep)
                            onCheckpoint("stepper-advance-${record.id}", idx)
                        },
                        onStepBack = {
                            session = EmergencySessionMachine.reduce(session, EmergencyEvent.PreviousStep)
                        },
                        onDone = {
                            session = EmergencySessionMachine.reduce(session, EmergencyEvent.Close("steps-completed"))
                            clearToCategories()
                        }
                    )
                }

                // Stage-3 session machine pause/resume (answers/progress preserved across pause).
                when (session) {
                    is EmergencySession.Assessing, is EmergencySession.PresentingStep ->
                        OutlinedButton(onClick = { session = EmergencySessionMachine.reduce(session, EmergencyEvent.Pause) }) {
                            Text("Pause emergency session")
                        }
                    is EmergencySession.Paused ->
                        OutlinedButton(onClick = { session = EmergencySessionMachine.reduce(session, EmergencyEvent.Resume) }) {
                            Text("Resume emergency session (answers kept)")
                        }
                    else -> Unit
                }

                activeSituation?.let { s ->
                    HorizontalDivider()
                    Text("Active situation: ${s.title} (${UiLabels.situationState(s.state)})", style = MaterialTheme.typography.bodyMedium)
                    if (s.state == SituationState.ACTIVE) {
                        OutlinedButton(onClick = { onTransition(SituationState.PAUSED) }) { Text("Pause situation") }
                    } else if (s.state == SituationState.PAUSED) {
                        OutlinedButton(onClick = { onTransition(SituationState.ACTIVE) }) { Text("Resume situation") }
                    }
                    OutlinedButton(onClick = {
                        onTransition(SituationState.CLOSED)
                        clearToCategories()
                    }) { Text("Close situation") }
                }

            }
        }
    }
}

/**
 * Compact segmented progress for the assessment questionnaire: one segment per
 * question, showing answered / current / upcoming. Fixed dp heights keep it
 * visible at 200% font scale, and the meaning is exposed as accessibility text
 * ("n of m answered") so it is never carried by colour alone.
 */
@Composable
private fun QuestionProgressIndicator(
    total: Int,
    currentIndex: Int,
    progressLabel: (answered: Int, total: Int) -> String =
        { answered, count -> "Question progress: $answered of $count answered" },
) {
    val segments = remember(total, currentIndex) { QuestionProgress.segments(total, currentIndex) }
    val answered = segments.count { it == QuestionProgressSegment.ANSWERED }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = progressLabel(answered, total)
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (segment in segments) {
            val color = when (segment) {
                QuestionProgressSegment.ANSWERED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                QuestionProgressSegment.CURRENT -> MaterialTheme.colorScheme.primary
                QuestionProgressSegment.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (segment == QuestionProgressSegment.CURRENT) 10.dp else 6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CategoryTile(title: String, subtitle: String, icon: ImageVector, onSelect: (String) -> Unit) {
    Card(
        onClick = { onSelect(title) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { contentDescription = "$title. $subtitle" },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Decorative: the card's semantics already carry the title and subtitle.
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun InstructionStepper(
    record: com.manicpanic82.survivor.domain.KnowledgeRecord,
    onStepAdvance: (Int) -> Unit = {},
    onStepBack: () -> Unit = {},
    onDone: () -> Unit
) {
    var index by remember(record.id) { mutableStateOf(0) }
    val decision = remember(record) { SafetySupervisor.evaluate(record, SafetyContext()) }
    val steps = record.steps

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(record.title, style = MaterialTheme.typography.titleLarge)

        // Source + SAMPLE chip (text-first). sourceOrg already starts with
        // "SAMPLE" for bundled content, so the chip must not repeat the word.
        val source = record.sourceOrg.trim()
        val chipText = when (record.reviewStatus) {
            com.manicpanic82.survivor.domain.ReviewStatus.SAMPLE_UNREVIEWED ->
                if (source.startsWith("SAMPLE", ignoreCase = true))
                    "$source · unreviewed · v${record.version}"
                else "SAMPLE - unreviewed · $source · v${record.version}"
            com.manicpanic82.survivor.domain.ReviewStatus.STALE ->
                "STALE — re-check before relying · $source"
            com.manicpanic82.survivor.domain.ReviewStatus.REVIEWED ->
                "Reviewed · $source"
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
        // Same segmented indicator as the assessment questionnaire - one visual
        // language for "where am I in a sequence".
        QuestionProgressIndicator(
            total = steps.size,
            currentIndex = index,
            progressLabel = { done, total -> "Procedure progress: $done of $total steps completed" },
        )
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
                    onClick = { index--; onStepBack() },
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
    latestSnapshot: LocationSnapshotRecord? = null,
    onAddWaypoint: (StoredWaypoint) -> Unit,
) {
    var waypointName by remember { mutableStateOf("") }
    var showRationale by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var locationFixText by remember { mutableStateOf<String?>(null) }
    var lastFix by remember { mutableStateOf<LocationFix?>(null) }
    var selectedWaypointId by remember { mutableStateOf<String?>(null) }
    var bearingPlan by remember { mutableStateOf<RoutePlan?>(null) }
    var bearingError by remember { mutableStateOf<String?>(null) }
    var bearingForWaypoint by remember { mutableStateOf<String?>(null) }
    var showCapabilities by remember { mutableStateOf(false) }
    // The capability card sits at the bottom of the Field list. Expanding it adds rows
    // below the fold, so the tap used to look like nothing happened; on expand we
    // animate the card to the top of the viewport instead.
    val fieldScrollState = rememberScrollState()
    var capabilityCardTopPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(showCapabilities) {
        if (showCapabilities) {
            // Two frames: the first lays out the newly expanded rows, so the scroll
            // range is current before we animate to the card's position.
            withFrameNanos { }
            withFrameNanos { }
            fieldScrollState.animateScrollTo(capabilityCardTopPx)
        }
    }
    // Stage 5 (Phase 8): nearby prototype form state. Stage 6: messages persist
    // durably (Room v2 nearby_messages); behaviour/UI copy unchanged.
    var nearbyKind by remember { mutableStateOf(NearbyKind.HELP_REQUEST) }
    var nearbyText by remember { mutableStateOf("") }
    var nearbyIncludeLocation by remember { mutableStateOf(false) }
    var nearbyMessages by remember { mutableStateOf<List<NearbyMessage>>(emptyList()) }
    var nearbyStatus by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        // all() sweeps expiry on load (same semantics as the in-memory store).
        nearbyMessages = container.nearbyMessageStore.all()
    }
    val compass by container.compassProvider.readings.collectAsState(
        initial = CompassReading.unavailable()
    )
    val scope = rememberCoroutineScope()
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }

    // Seed lastFix from the persisted stage-2 snapshot so bearing/distance work without a new fix.
    LaunchedEffect(latestSnapshot?.capturedAt) {
        if (lastFix == null && latestSnapshot != null) {
            val s = latestSnapshot
            val ageMs = (System.currentTimeMillis() - s.capturedAt).coerceAtLeast(0L)
            lastFix = LocationFix(s.latitude, s.longitude, s.accuracyM, ageMs, s.provider, s.isMock, s.quality, s.capturedAt)
            locationFixText = "±${s.accuracyM.toInt()} m · age ${ageMs / 1000}s · saved snapshot · ${s.provider} · ${UiLabels.locationQuality(s.quality)}" +
                (if (s.isMock) " · mock location" else "")
        }
    }

    fun showBearingFor(wp: StoredWaypoint) {
        scope.launch {
            bearingForWaypoint = wp.name
            bearingPlan = null; bearingError = null
            val result = container.routingEngine.route(
                RouteRequest(fromFix = lastFix, toWaypoint = wp, allowBearingFallback = true)
            )
            when (result) {
                is AppResult.Success -> bearingPlan = result.data
                is AppResult.Failure -> bearingError = "No bearing available: ${result.error.message}. " +
                    "Get a location fix and a waypoint with coordinates first — no bearing is invented."
            }
        }
    }

    fun requestFreshFix() {
        scope.launch {
            locationStatus = "Waiting for a location fix (up to 5 seconds)…"
            when (val result = container.locationProvider.freshFix(5_000L)) {
                is AppResult.Success -> {
                    val fix = result.data
                    lastFix = fix
                    locationFixText = "±${fix.accuracyM.toInt()} m · age ${(fix.ageMs / 1000)}s · ${fix.provider} · ${UiLabels.locationQuality(fix.quality)}" +
                        (if (fix.isMock) " · mock location" else "")
                    locationStatus = "Location fix found (${UiLabels.locationQuality(fix.quality)})."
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
            .verticalScroll(fieldScrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Field", style = MaterialTheme.typography.titleLarge)
        Text(
            "Honest capability state. Survivor does not invent a map, a position, or a route.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(onClick = { showRationale = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Use my location")
        }
        locationStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        locationFixText?.let { Text("Fix: $it", style = MaterialTheme.typography.bodyLarge) }
        Text("Coordinates are shown as accuracy, age and source. Bearing below is straight-line only — never a route.", style = MaterialTheme.typography.bodySmall)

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
                    val now = System.currentTimeMillis()
                    val fix = lastFix
                    onAddWaypoint(StoredWaypoint(
                        id = UUID.randomUUID().toString(), name = name, createdAt = now, updatedAt = now,
                        latitude = fix?.latitude, longitude = fix?.longitude, accuracyM = fix?.accuracyM,
                        source = if (fix != null) WaypointSource.GPS else WaypointSource.MANUAL))
                    waypointName = ""
                }
            },
            modifier = Modifier.heightIn(min = 56.dp),
            enabled = waypointName.isNotBlank()
        ) { Text("Add waypoint") }
        OutlinedButton(
            onClick = {
                val fix = lastFix
                if (fix != null) {
                    val now = System.currentTimeMillis()
                    onAddWaypoint(StoredWaypoint(
                        id = UUID.randomUUID().toString(),
                        name = waypointName.trim().ifBlank { "Current location" },
                        createdAt = now, updatedAt = now,
                        latitude = fix.latitude, longitude = fix.longitude, accuracyM = fix.accuracyM,
                        source = WaypointSource.GPS))
                    waypointName = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = lastFix != null,
        ) { Text(if (lastFix != null) "Save current location as waypoint" else "Save current location — needs a fix first") }

        if (waypoints.isEmpty()) {
            Text(
                "No waypoints yet. Add a named place above; coordinates are optional.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            for (wp in waypoints) {
                val fix = lastFix
                val bearingDistanceText = if (fix != null && wp.latitude != null && wp.longitude != null) {
                    val b = GeoMath.initialBearingDeg(fix.latitude, fix.longitude, wp.latitude, wp.longitude)
                    val d = GeoMath.haversineMeters(fix.latitude, fix.longitude, wp.latitude, wp.longitude)
                    val distText = if (d >= 1000.0) "%.2f km".format(d / 1000.0) else "${d.toInt()} m"
                    "${b.toInt()}° ${GeoMath.cardinal8(b)} · $distText (straight line)"
                } else null
                Card(
                    onClick = { selectedWaypointId = wp.id; showBearingFor(wp) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(wp.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (wp.latitude != null) "Saved · ${UiLabels.waypointSource(wp.source)}" else "Manual entry — no coordinates recorded",
                            style = MaterialTheme.typography.bodySmall)
                        if (bearingDistanceText != null) {
                            Text(bearingDistanceText, style = MaterialTheme.typography.bodyMedium)
                        } else if (fix == null) {
                            Text("No fix yet — get a fix to see bearing and distance.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("This waypoint has no coordinates — no bearing shown.", style = MaterialTheme.typography.bodySmall)
                        }
                        if (selectedWaypointId == wp.id) Text("Tap again to refresh bearing", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (bearingForWaypoint != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Bearing to: $bearingForWaypoint", style = MaterialTheme.typography.titleMedium)
                    val plan = bearingPlan
                    if (plan != null) {
                        Text(plan.label + ". Check ground conditions.", style = MaterialTheme.typography.bodyLarge)
                        val b = plan.bearingDeg
                        val distText = if (plan.distanceM >= 1000.0) "%.2f km".format(plan.distanceM / 1000.0) else "${plan.distanceM.toInt()} m"
                        if (b != null) {
                            Text("${b.toInt()}° ${GeoMath.cardinal8(b)} · $distText straight-line distance", style = MaterialTheme.typography.bodyLarge)
                        }
                        Text("Source: ${plan.source}", style = MaterialTheme.typography.bodyMedium)
                        lastFix?.let { fix ->
                            Text(
                                "From fix ±${fix.accuracyM.toInt()} m · age ${(fix.ageMs / 1000)}s · ${fix.provider} · ${UiLabels.locationQuality(fix.quality)}" +
                                    (if (fix.isMock) " · mock location" else ""),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        for (w in plan.coverageWarnings) Text(w, style = MaterialTheme.typography.bodySmall)
                    } else if (bearingError != null) {
                        Text(bearingError!!, style = MaterialTheme.typography.bodyMedium)
                        Text("Guidance: get a location fix above, save the waypoint with coordinates, then tap it again.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("Calculating straight-line bearing…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Stage 5 (Phase 8): nearby message queue. No radio session exists yet -
        // messages stay on this phone only and are labelled as such.
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Nearby messages", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            QueuedCountBadge(count = nearbyMessages.count { it.state == NearbyState.QUEUED })
        }
        val probeState = container.bluetoothProbeProvider.capability()
        val probeText = when (probeState) {
            is CapabilityState.Available -> "Bluetooth is available on this phone."
            is CapabilityState.Degraded -> plainNearbyCapability(probeState.detail)
            is CapabilityState.Unavailable -> plainNearbyCapability(probeState.detail)
        }
        Text(probeText, style = MaterialTheme.typography.bodySmall)
        Text(
            "Short-range messaging isn't available in this version. Messages stay on this phone. " +
                "Nothing is scanned, paired or connected.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Message type", style = MaterialTheme.typography.bodyMedium)
        // 2x2 grid with short labels: nothing wraps badly at 360dp / 200% font scale.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rowKinds in NearbyKind.entries.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in rowKinds) {
                        val modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        val label = UiLabels.nearbyKindShort(k)
                        if (k == nearbyKind) {
                            Button(onClick = { nearbyKind = k }, modifier = modifier) { Text(label) }
                        } else {
                            OutlinedButton(onClick = { nearbyKind = k }, modifier = modifier) { Text(label) }
                        }
                    }
                    if (rowKinds.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        OutlinedTextField(
            value = nearbyText,
            onValueChange = { nearbyText = it },
            label = { Text("Message") },
            placeholder = { Text("e.g. Need help at the car park") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            maxLines = 3,
        )
        // Whole row toggles: one merged TalkBack node announcing the label,
        // the explanation and the checkbox state - not an unlabelled checkbox.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = nearbyIncludeLocation,
                    role = Role.Checkbox,
                    onValueChange = { nearbyIncludeLocation = it },
                )
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = nearbyIncludeLocation, onCheckedChange = null)
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text("Include my last location", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Off by default. Your last GPS fix is stored with the queued message on this phone only.",
                    style = MaterialTheme.typography.bodySmall,
                )
                lastFix?.let { fix ->
                    Text(
                        "Will include: ±${fix.accuracyM.toInt()} m · age ${(fix.ageMs / 1000)}s",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Button(
            onClick = {
                val text = nearbyText.trim()
                if (text.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val fix = lastFix
                    val includeFix = nearbyIncludeLocation && fix != null
                    val message = NearbyMessage(
                        id = UUID.randomUUID().toString(),
                        kind = nearbyKind,
                        bodyText = text,
                        latitude = if (includeFix) fix.latitude else null,
                        longitude = if (includeFix) fix.longitude else null,
                        accuracyM = if (includeFix) fix.accuracyM else null,
                        createdAtEpochMs = now,
                        expiresAtEpochMs = now + 86_400_000L, // queued messages expire after 24h
                        senderLabel = "This phone",
                    )
                    scope.launch {
                        when (val result = container.nearbyMessageStore.queue(message, now)) {
                            is AppResult.Success -> {
                                nearbyMessages = container.nearbyMessageStore.all()
                                nearbyStatus = if (nearbyIncludeLocation && fix == null)
                                    "Queued without location — no fix available. Messages stay queued on this phone."
                                else "Queued on this phone. No device paired, so nothing has been sent anywhere."
                                nearbyText = ""
                            }
                            is AppResult.Failure -> nearbyStatus =
                                "Could not queue this message (${result.error.message}). Nothing was sent."
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = nearbyText.isNotBlank(),
        ) { Text("Save to queue (stays on this phone)") }
        if (nearbyText.isBlank()) {
            Text(
                "Type a message above to save it to the queue. Nothing is sent.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        nearbyStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (nearbyMessages.isEmpty()) {
            Text("No nearby messages queued yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (msg in nearbyMessages) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${UiLabels.nearbyKind(msg.kind)} · ${msg.state.label()}", style = MaterialTheme.typography.bodyLarge)
                        Text(msg.bodyText, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "From: ${msg.senderLabel}" + if (msg.latitude != null) " · location included (±${(msg.accuracyM ?: 0f).toInt()} m)" else " · no location included",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text("Expires ${formatEpochMs(msg.expiresAtEpochMs)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        HorizontalDivider()

        // Phase 6 compass: collected only while Field is shown; sensor unregisters on leaving.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Compass", style = MaterialTheme.typography.titleMedium)
                if (!compass.available || compass.headingDeg == null) {
                    Text("Compass unavailable on this device", style = MaterialTheme.typography.bodyLarge)
                    Text(compass.message ?: "No compass sensor was found. Survivor does not invent a heading.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${compass.headingDeg!!.toInt().toString().padStart(3, '0')}°",
                            style = MaterialTheme.typography.displayMedium,
                        )
                        Text(compass.cardinalText ?: "", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text("Heading from device sensor · accuracy: ${UiLabels.compassAccuracy(compass.accuracy)}", style = MaterialTheme.typography.bodyMedium)
                    if (compass.accuracy == CompassAccuracy.UNCALIBRATED || compass.accuracy == CompassAccuracy.LOW) {
                        Text(
                            "Uncalibrated compass — move the phone in a figure-of-eight away from metal and magnets, then re-check.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No map pack installed", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Offline maps aren't available in this version. Field shows what the phone can do, " +
                        "the compass, and your waypoints. With a GPS fix and a waypoint with coordinates, " +
                        "Survivor shows a straight-line bearing — never a fabricated route.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // The seven capability rows stay available but collapsed: detail on demand
        // instead of pushing the actions off the first screen.
        val readyCount = report.rows.count { it.status == ReadinessStatus.PASS }
        val problemCount = report.rows.count { it.status != ReadinessStatus.PASS }
        Card(
            onClick = { showCapabilities = !showCapabilities },
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    // Position inside the scrolling column: the scroll target on expand.
                    capabilityCardTopPx = coordinates.positionInParent().y.roundToInt()
                },
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Capability check", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$readyCount of ${report.rows.size} ready" +
                                if (problemCount > 0) " · $problemCount not ready" else "",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Icon(
                        imageVector = if (showCapabilities) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (showCapabilities) "Hide details" else "Show details",
                    )
                }
                if (showCapabilities) {
                    for (row in report.rows) {
                        StatusRow(
                            kind = StatusLabels.fromReadiness(row.status),
                            label = row.displayName,
                            detail = row.detail
                        )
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

/** Small text chip next to the Nearby section title: how many messages are queued. */
@Composable
private fun QueuedCountBadge(count: Int) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            "$count queued",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * Plain-language nearby capability: the platform detail is technical, the
 * user-facing limit is not. Never implies that anything was sent.
 */
private fun plainNearbyCapability(detail: String): String = when {
    detail.contains("turned off", ignoreCase = true) ->
        "Bluetooth is turned off on this phone. Survivor does not turn it on or scan for devices."
    detail.contains("not present", ignoreCase = true) ->
        "This phone has no Bluetooth. Messages can still be saved on this phone."
    else -> "Bluetooth is available, but Survivor does not scan or connect in this version."
}

/**
 * Repository-first knowledge search; on typed DB failure (or empty result) falls back to the
 * in-memory SAMPLE search. Both paths carry the same SAMPLE labelling downstream.
 */
private suspend fun searchKnowledgeWithFallback(
    container: AppContainer?,
    query: String,
): List<com.manicpanic82.survivor.domain.KnowledgeHit> {
    if (container != null) {
        val result = container.knowledgeRepository.search(KnowledgeQuery(query))
        val data = (result as? AppResult.Success)?.data
        if (!data.isNullOrEmpty()) return data
    }
    return DeterministicSearch.search(query)
}

// ------------------------- Conversation -------------------------

@Composable
private fun ConversationScreen(
    messages: List<StoredMessage>,
    container: AppContainer? = null,
    onOpenEmergency: () -> Unit = {},
    onSend: (String, AssistantReply, List<com.manicpanic82.survivor.domain.KnowledgeHit>) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var showEmergencyButton by remember { mutableStateOf(false) }
    val conversationScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Stage 5 (Phase 10, spike S3): honest voice availability + read-aloud (default OFF).
    val speechAvailability = remember(container) {
        container?.speechRecognition?.availability()
            ?: SpeechAvailability.Unavailable("Voice input unavailable on this device")
    }
    var readAloud by remember { mutableStateOf(false) }
    var ttsStatus by remember { mutableStateOf<String?>(null) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    DisposableEffect(container) {
        onDispose { container?.speechSynthesis?.stop() }
    }
    val lastAssistantBody = messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.body
    LaunchedEffect(lastAssistantBody, readAloud) {
        val body = lastAssistantBody
        if (readAloud && !body.isNullOrBlank()) {
            val synthesis = container?.speechSynthesis
            val result = synthesis?.speak(body)
            ttsStatus = if (synthesis == null || result is AppResult.Failure) {
                "Text-to-speech is not available on this device — the reply is shown above as text."
            } else {
                null
            }
        } else if (!readAloud) {
            container?.speechSynthesis?.stop()
            ttsStatus = null
        }
    }
    fun startListening() {
        val recognition = container?.speechRecognition ?: run {
            voiceStatus = "Voice input unavailable on this device — type instead"
            return
        }
        listening = true
        voiceStatus = "Listening… speak now"
        conversationScope.launch {
            try {
                recognition.startListening().collect { transcript ->
                    input = transcript
                    voiceStatus = "Heard: $transcript"
                }
            } catch (e: Exception) {
                voiceStatus = "${e.message ?: "Speech service unavailable or requires network"} — type instead"
            } finally {
                listening = false
            }
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else voiceStatus = "Microphone permission denied — type instead. Voice is optional and the text path is unaffected."
    }

    // Stage 5 (Phase 10): local-only photo attachment. No upload code exists.
    var attachedPhoto by remember { mutableStateOf<File?>(null) }
    var showCamera by remember { mutableStateOf(false) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var photoStatus by remember { mutableStateOf<String?>(null) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCamera = true
        else photoStatus = "Camera permission denied — you can still type your message. No photo was taken."
    }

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
                "\"${DeterministicAssistant.NO_MODEL_LABEL}\". No AI model is installed (offline built-in responses).",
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
                            Text("• ${msg.knowledgeRefId}@${msg.knowledgePackVersion ?: "?"} (${UiLabels.provenanceType(msg.provenanceType ?: ProvenanceType.DETERMINISTIC)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (showEmergencyButton) {
            Button(
                onClick = onOpenEmergency,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
            ) { Text("Open Emergency — call 999 / 112 first if someone is in danger") }
        }

        // Voice input (spike S3): mic stays visible but disabled with an explanation
        // when recognition is unavailable — typing always remains available.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val micEnabled = speechAvailability is SpeechAvailability.Available && !listening
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) startListening() else showMicRationale = true
                },
                modifier = Modifier.heightIn(min = 56.dp),
                enabled = micEnabled,
            ) { Text(if (listening) "Listening…" else "Voice input") }
            Column(modifier = Modifier.weight(1f)) {
                if (speechAvailability is SpeechAvailability.Unavailable) {
                    Text(
                        "Voice input unavailable on this device/offline — type instead",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        (speechAvailability as SpeechAvailability.Unavailable).reason,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text(
                        "Voice recognition may need a network-backed service on some devices. Typing always works.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        voiceStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

        // Read replies aloud (default OFF).
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Read replies aloud", style = MaterialTheme.typography.bodyLarge)
                Text("Uses this device's text-to-speech when available. Off by default.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = readAloud, onCheckedChange = { readAloud = it })
        }
        ttsStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

        // Photo attachment (Phase 10): local capture only, never uploaded.
        OutlinedButton(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) showCamera = true else showCameraRationale = true
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text("Attach photo") }
        photoStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        attachedPhoto?.let { file ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val thumbnail = remember(file.absolutePath) { decodeThumbnail(file)?.asImageBitmap() }
                    if (thumbnail != null) {
                        Image(bitmap = thumbnail, contentDescription = "Attached photo preview", modifier = Modifier.height(120.dp))
                    }
                    Text("[photo: ${file.name} — stored locally]", style = MaterialTheme.typography.bodyLarge)
                    Text("Photo stays on this phone", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Survivor cannot identify plants/medical conditions from photos.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = { attachedPhoto = null },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Remove photo chip") }
                }
            }
        }
        if (showCamera && container != null) {
            CameraCapturePanel(
                photoStore = container.photoStore,
                onPhotoCaptured = { file ->
                    attachedPhoto = file
                    showCamera = false
                    photoStatus = "Photo saved on this phone: ${file.name}"
                },
                onError = { message ->
                    photoStatus = message
                    showCamera = false
                },
                onClose = {
                    showCamera = false
                    photoStatus = "No photo taken. You can still type your message."
                },
            )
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
                        input = ""
                        conversationScope.launch {
                            // Stage-3 send path: deterministic intent rules -> specialist router ->
                            // repository search (in-memory SAMPLE fallback on DB failure) ->
                            // deterministic provider chunks appended as the reply.
                            val classified = IntentClassifier.classify(q)
                            showEmergencyButton = classified.intent == DomainIntent.Emergency
                            val hits = searchKnowledgeWithFallback(container, q)
                            val decision = container?.let {
                                SpecialistRouter.route(classified.intent, it.capabilityRegistry.snapshot.value)
                            }
                            val providerText = container?.localModelProvider?.generate(
                                ModelRequest(prompt = q, contextRefs = hits.map { it.record.id }),
                            )?.filterIsInstance<ModelChunk.TextDelta>()?.toList()
                                ?.joinToString("") { it.text }
                            val bodyText = providerText
                                ?: DeterministicAssistant.answer(q, hits).message
                            val reply = AssistantReply(
                                message = if (decision is RouteDecision.Unavailable) {
                                    "$bodyText\n${decision.fallbackText}"
                                } else bodyText,
                                provenance = hits.map {
                                    val r = it.record
                                    "${r.id}@${r.version} (${r.sourceOrg}, ${UiLabels.reviewStatus(r.reviewStatus)})"
                                },
                                isSample = hits.any { it.isSample },
                            )
                            val photoNote = attachedPhoto?.let { "\n[photo: ${it.name} — stored locally]" } ?: ""
                            attachedPhoto = null
                            onSend(q + photoNote, reply, hits)
                        }
                    }
                },
                modifier = Modifier.heightIn(min = 56.dp),
                enabled = input.isNotBlank()
            ) { Text("Send") }
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            title = { Text("Use the microphone for voice input?") },
            text = { Text("Survivor uses the microphone only while you tap Voice input, to turn speech into text on this device. Some phones use a network-backed recogniser; if it is unavailable, Survivor says so and typing still works. You can deny this and keep typing.") },
            confirmButton = {
                Button(onClick = {
                    showMicRationale = false
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showMicRationale = false }) { Text("Not now") } },
        )
    }
    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false },
            title = { Text("Use the camera to attach a photo?") },
            text = { Text("Survivor uses the camera only when you tap Attach photo. The photo is saved in app-private storage on this phone and is never uploaded. Survivor cannot identify plants or medical conditions from photos. You can deny this and keep typing.") },
            confirmButton = {
                Button(onClick = {
                    showCameraRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showCameraRationale = false }) { Text("Not now") } },
        )
    }
}

// ------------------------- Disaster status -------------------------

@Composable
private fun DisasterStatusScreen(
    disaster: DisasterProfileSettings,
    snapshot: CapabilitySnapshot = CapabilitySnapshot(),
    powerSnapshot: PowerSnapshot = PowerSnapshot(),
    preparedCount: Int = 0,
    contactsCount: Int = 0,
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

        // Phase 7 pre-disaster readiness: derived per-resource from CapabilitySnapshot + counts (no generic claim).
        Text("Pre-disaster readiness", style = MaterialTheme.typography.titleMedium)
        StatusRow(
            kind = if (snapshot.modelInstalled) StatusKind.READY else StatusKind.ATTENTION,
            label = "Local guidance / model",
            detail = if (snapshot.modelInstalled) "Model installed${snapshot.modelVersion?.let { " v$it" } ?: ""}"
                else "Deterministic guidance available; no AI model installed",
        )
        StatusRow(
            kind = if (snapshot.knowledgePackPresent && snapshot.knowledgePackValid) StatusKind.READY else StatusKind.NOT_READY,
            label = "Sample knowledge",
            detail = if (snapshot.knowledgePackPresent) "Installed v${snapshot.knowledgePackVersion ?: "?"} · integrity verified"
                else "No knowledge pack installed",
        )
        StatusRow(
            kind = if (snapshot.mapsPresent) StatusKind.READY else StatusKind.NOT_READY,
            label = "Offline maps",
            detail = if (snapshot.mapsPresent) (snapshot.mapsRegion?.let { "Region: $it" } ?: "Map pack present")
                else "No map pack installed — straight-line bearing only, no routes",
        )
        StatusRow(
            kind = when (snapshot.gpsCapable) { true -> StatusKind.READY; false -> StatusKind.NOT_READY; null -> StatusKind.UNKNOWN },
            label = "GPS",
            detail = snapshot.gpsDetail ?: "Not checked",
        )
        StatusRow(
            kind = when (snapshot.compassCapable) { true -> StatusKind.READY; false -> StatusKind.NOT_READY; null -> StatusKind.UNKNOWN },
            label = "Compass",
            detail = snapshot.compassDetail ?: "Not checked",
        )
        StatusRow(
            kind = when {
                snapshot.storageFreeGb == null -> StatusKind.UNKNOWN
                snapshot.storageFreeGb >= 2.0 -> StatusKind.READY
                else -> StatusKind.ATTENTION
            },
            label = "Storage",
            detail = snapshot.storageFreeGb?.let { "%.1f GB free".format(it) } ?: "Not checked",
        )
        StatusRow(
            kind = if (powerSnapshot.profile == PowerLevel.NORMAL) StatusKind.READY else StatusKind.ATTENTION,
            label = "Battery / power",
            detail = "${powerSnapshot.levelPercent?.let { "$it%" } ?: "level unknown"} · profile ${UiLabels.powerLevel(powerSnapshot.profile)}" +
                (if (powerSnapshot.charging) " · charging" else "") +
                (if (powerSnapshot.powerSaveMode) " · saver on" else "") +
                " · thermal ${UiLabels.thermalStatus(powerSnapshot.thermalStatus)}",
        )
        StatusRow(
            kind = if (preparedCount > 0) StatusKind.READY else StatusKind.UNKNOWN,
            label = "Preparedness items",
            detail = if (preparedCount > 0) "$preparedCount item(s) stored on this device" else "None added yet — see Preparedness",
        )
        StatusRow(
            kind = if (contactsCount > 0) StatusKind.READY else StatusKind.UNKNOWN,
            label = "Emergency contacts",
            detail = if (contactsCount > 0) "$contactsCount contact(s) stored on this device" else "None added yet — see Preparedness",
        )
        StatusRow(
            kind = if (snapshot.lastSelfTestAt != null) StatusKind.READY else StatusKind.UNKNOWN,
            label = "Last self-test",
            detail = snapshot.lastSelfTestAt?.let { "Run ${formatEpochMs(it)}" } ?: "Never run — run it from Home",
        )
        HorizontalDivider()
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

private fun signatureLabel(status: SignatureStatus): String = when (status) {
    SignatureStatus.VERIFIED -> "signature VERIFIED"
    SignatureStatus.INVALID -> "signature INVALID"
    SignatureStatus.UNVERIFIED -> "not signed (integrity checked only)"
}

@Composable
private fun SettingsScreen(
    container: AppContainer,
    snapshot: CapabilitySnapshot,
    samplePack: PackInstallRecord?,
    packsSizeBytes: Long,
    settings: AppSettings,
    powerSnapshot: PowerSnapshot = PowerSnapshot(),
    onVerifySamplePack: () -> Unit,
    onThemeDark: (Boolean?) -> Unit,
) {
    var packStatus by remember { mutableStateOf<String?>(null) }
    val report = remember(snapshot) { ReadinessCalculator.calculate(snapshot) }
    val darkChecked = settings.themeDark == true
    // Stage 6 backup (Phase 2/13): export to filesDir/exports + share; import via SAF.
    val backupScope = rememberCoroutineScope()
    val backupContext = LocalContext.current
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var lastExportFile by remember { mutableStateOf<File?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            backupScope.launch {
                val text = runCatching {
                    backupContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (text == null) {
                    backupStatus = "Import failed: could not read that file. Nothing was imported."
                } else when (val result = container.backupRepository.importFromJson(text)) {
                    is AppResult.Success -> backupStatus =
                        "Backup imported as new copies (${result.data.summary()}). Existing records were not changed or deleted."
                    is AppResult.Failure -> backupStatus =
                        "Import failed (${result.error.message}). Nothing was imported."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)

        Text("Accessibility", style = MaterialTheme.typography.titleMedium)
        // These two are not wired to anything yet, so they are shown disabled with
        // an explicit "Not available yet" state - no live no-op toggles ship.
        SettingSwitchRow(
            title = "Reduce motion",
            subtitle = "Survivor follows your system animation settings. Use Android Settings → Accessibility → Remove animations.",
            checked = false,
            onCheckedChange = {},
            enabled = false,
        )
        SettingSwitchRow(
            title = "Large text",
            subtitle = "Survivor scales with your system font size up to 200%. Use Android Settings → Display → Font size.",
            checked = false,
            onCheckedChange = {},
            enabled = false,
        )

        HorizontalDivider()

        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        SettingSwitchRow(
            title = "Dark theme",
            subtitle = "Saved on this phone. Off follows your system appearance until you change it.",
            checked = darkChecked,
            onCheckedChange = { onThemeDark(it) }
        )

        HorizontalDivider()
        Text("Power", style = MaterialTheme.typography.titleMedium)
        run {
            val actions = PowerPolicy.actionsFor(powerSnapshot.profile)
            val shed = PowerPolicy.shedDescriptions(powerSnapshot.profile)
            StatusRow(StatusKind.INFO, "Battery level", powerSnapshot.levelPercent?.let { "$it%" } ?: "Unknown on this device")
            StatusRow(StatusKind.INFO, "Charging", if (powerSnapshot.charging) "Charging" else "Not charging")
            StatusRow(StatusKind.INFO, "Battery saver", if (powerSnapshot.powerSaveMode) "On" else "Off")
            StatusRow(StatusKind.INFO, "Thermal status", UiLabels.thermalStatus(powerSnapshot.thermalStatus))
            StatusRow(
                if (powerSnapshot.profile == PowerLevel.NORMAL) StatusKind.READY else StatusKind.ATTENTION,
                "Power profile",
                "${UiLabels.powerLevel(powerSnapshot.profile)} (conserve <${PowerPolicy.CONSERVE_THRESHOLD_PERCENT}%, " +
                    "critical <${PowerPolicy.CRITICAL_THRESHOLD_PERCENT}% — very low battery)",
            )
            Text(
                if (shed.isEmpty()) "Nothing is shed at the current profile."
                else "Shed/deferred now: ${shed.joinToString(", ")}. " +
                    "(defer sync: ${actions.deferSync}, defer packs: ${actions.deferPacks}, " +
                    "AI extras paused: ${if (actions.shedModelEnhancement) "yes" else "no"}; map updates limited: ${if (actions.reduceMapRefresh) "yes" else "no"})",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        HorizontalDivider()
        Text("Storage & resources", style = MaterialTheme.typography.titleMedium)
        Text(report.summary, style = MaterialTheme.typography.bodyLarge)
        for (row in report.rows) {
            StatusRow(
                kind = StatusLabels.fromReadiness(row.status),
                label = row.displayName,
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
                    else "State: ${UiLabels.packState(samplePack.state)} · v${samplePack.version} · ${signatureLabel(samplePack.signatureStatus)} · ${samplePack.failureReason ?: if (samplePack.sha256 != null) "integrity verified" else "bundled copy, integrity not yet recorded"}",
                    style = MaterialTheme.typography.bodyLarge)
                packStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { packStatus = "Verifying bundled sample pack…"; onVerifySamplePack() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Verify bundled sample pack") }
            }
        }

        HorizontalDivider()
        Text("Backup", style = MaterialTheme.typography.titleMedium)
        Text(
            "Export writes a JSON backup file on this phone (filesDir/exports). It includes situations, " +
                "tasks, conversation messages, waypoints, emergency contacts and preparedness items. " +
                "Excluded: location snapshots, downloaded packs/models, readiness checks, the sync queue " +
                "and queued nearby messages. A backup is sensitive — it contains your messages, contacts " +
                "and waypoint coordinates — so only share it deliberately. Importing adds new copies with " +
                "new ids; nothing existing is overwritten or deleted. No cloud is involved.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(
            onClick = {
                backupScope.launch {
                    when (val result = container.backupRepository.exportFromDb()) {
                        is AppResult.Success -> {
                            lastExportFile = File(result.data.filePath)
                            backupStatus = "Backup exported to ${result.data.filePath} (${result.data.countsText()})."
                        }
                        is AppResult.Failure -> backupStatus =
                            "Export failed (${result.error.message}). Nothing was written."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        ) { Text("Export backup") }
        OutlinedButton(
            onClick = {
                val file = lastExportFile
                if (file != null && file.exists()) {
                    val uri = FileProvider.getUriForFile(backupContext, "${backupContext.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    backupContext.startActivity(Intent.createChooser(intent, "Share backup"))
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = lastExportFile != null
        ) { Text(if (lastExportFile != null) "Share exported backup" else "Share exported backup — export first") }
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf("application/json")) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        ) { Text("Import backup") }
        backupStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

        HorizontalDivider()
        Text("About", style = MaterialTheme.typography.titleMedium)
        Text(
            "The Survivor stage 2 shell. Situations, waypoints, messages and settings persist locally " +
                "(local storage) and restore after process death. Emergency calling opens your " +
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
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (enabled) subtitle else "Not available yet. $subtitle",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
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
