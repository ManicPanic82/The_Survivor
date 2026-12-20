package com.manicpanic82.survivor.di

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.manicpanic82.survivor.data.local.LocationSnapshotRepositoryImpl
import com.manicpanic82.survivor.data.local.MessageRepositoryImpl
import com.manicpanic82.survivor.data.local.RoomKnowledgeRepositoryImpl
import com.manicpanic82.survivor.data.local.PackRepositoryImpl
import com.manicpanic82.survivor.data.local.ReadinessRepositoryImpl
import com.manicpanic82.survivor.data.local.SettingsRepositoryImpl
import com.manicpanic82.survivor.data.local.SituationRepositoryImpl
import com.manicpanic82.survivor.data.local.SurvivorDatabase
import com.manicpanic82.survivor.data.local.SyncQueueRepositoryImpl
import com.manicpanic82.survivor.data.local.WaypointRepositoryImpl
import com.manicpanic82.survivor.data.local.DataStoreWeatherCache
import com.manicpanic82.survivor.data.local.EmergencyContactRepositoryImpl
import com.manicpanic82.survivor.data.local.PreparednessRepositoryImpl
import com.manicpanic82.survivor.data.platform.AndroidSpeechRecognition
import com.manicpanic82.survivor.data.platform.AndroidSpeechSynthesis
import com.manicpanic82.survivor.data.platform.BluetoothProbeProvider
import com.manicpanic82.survivor.data.platform.CapabilityServiceImpl
import com.manicpanic82.survivor.data.platform.CompassProviderImpl
import com.manicpanic82.survivor.data.platform.ConnectivityMonitorImpl
import com.manicpanic82.survivor.data.platform.LocationProviderImpl
import com.manicpanic82.survivor.data.platform.PowerProfileImpl
import com.manicpanic82.survivor.data.local.BackupRepositoryImpl
import com.manicpanic82.survivor.data.local.RoomNearbyMessageStore
import com.manicpanic82.survivor.domain.backup.BackupFileStore
import com.manicpanic82.survivor.domain.backup.IntegrityStatus
import com.manicpanic82.survivor.domain.backup.mapQuickCheck
import com.manicpanic82.survivor.domain.camera.PhotoStore
import com.manicpanic82.survivor.domain.communications.NearbyProvider
import com.manicpanic82.survivor.domain.communications.UnavailableNearbyProvider
import com.manicpanic82.survivor.domain.environment.CachedOnlyWeatherProvider
import com.manicpanic82.survivor.domain.navigation.BearingOnlyRoutingEngine
import com.manicpanic82.survivor.domain.navigation.NoMapDataProvider
import com.manicpanic82.survivor.data.resources.HttpPackDownloader
import com.manicpanic82.survivor.data.resources.IntegrityVerifier
import com.manicpanic82.survivor.data.resources.PackDownloader
import com.manicpanic82.survivor.data.resources.PackInstaller
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.CapabilityId
import com.manicpanic82.survivor.domain.CapabilityState
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.resources.BundledPack
import com.manicpanic82.survivor.domain.intelligence.BuiltInTools
import com.manicpanic82.survivor.domain.intelligence.CapabilityRegistryImpl
import com.manicpanic82.survivor.domain.intelligence.DeterministicModelProvider
import com.manicpanic82.survivor.domain.intelligence.InMemoryProvenanceRecorder
import com.manicpanic82.survivor.domain.intelligence.ToolPipeline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

/** Manual DI composition root (plan §2/§4). UI consumes domain ports only. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: SurvivorDatabase = SurvivorDatabase.provide(appContext)
    val settingsRepository = SettingsRepositoryImpl(appContext)
    val situationRepository = SituationRepositoryImpl(database)
    val messageRepository = MessageRepositoryImpl(database)
    val waypointRepository = WaypointRepositoryImpl(database)
    val locationSnapshotRepository = LocationSnapshotRepositoryImpl(database)
    val readinessRepository = ReadinessRepositoryImpl(database)
    val packRepository = PackRepositoryImpl(database)
    val syncQueueRepository = SyncQueueRepositoryImpl(database)
    val connectivityMonitor = ConnectivityMonitorImpl(appContext)
    val locationProvider = LocationProviderImpl(appContext)
    // Stage 4 (Phases 6/7/12): no map/routing provider selected (spike S2 deferred) — bearing-only fallback.
    val mapDataProvider = NoMapDataProvider()
    val routingEngine = BearingOnlyRoutingEngine(mapDataProvider)
    val compassProvider = CompassProviderImpl(appContext)
    val powerProfile = PowerProfileImpl(appContext)
    val preparednessRepository = PreparednessRepositoryImpl(database)
    val emergencyContactRepository = EmergencyContactRepositoryImpl(database)
    val weatherCache = DataStoreWeatherCache(appContext)
    val weatherProvider = CachedOnlyWeatherProvider(weatherCache)
    // Stage 5 (Phases 8/10): nearby message protocol only — production provider is
    // Unavailable (no radio session/scan/connect, spike S4 deferred); the Bluetooth
    // probe only reports adapter presence/state for honest UI copy.
    // Stage 6: the queue is now durable (Room v2 nearby_messages, Migration(1,2));
    // same transition semantics as the in-memory domain store, which remains the
    // JVM-tested reference implementation of NearbyTransitions.
    val nearbyMessageStore = RoomNearbyMessageStore(database)
    // Stage 6 (Phase 2/13): offline backup export/import to filesDir/exports (no cloud).
    val backupFileStore = BackupFileStore(File(appContext.filesDir, "exports"))
    val backupRepository = BackupRepositoryImpl(database, backupFileStore)
    // Stage 6 (Phase 13): async startup integrity check; Unknown until it runs,
    // Corrupt only banners on Home — it can never block the Emergency path.
    private val _integrityStatus = MutableStateFlow<IntegrityStatus>(IntegrityStatus.Unknown)
    val integrityStatus: StateFlow<IntegrityStatus> = _integrityStatus.asStateFlow()
    val nearbyProvider: NearbyProvider = UnavailableNearbyProvider()
    val bluetoothProbeProvider = BluetoothProbeProvider(appContext)
    // Stage 5 (Phase 10): photos are local-only capture storage; no upload code exists.
    val photoStore = PhotoStore(File(appContext.filesDir, "photos"))
    // Stage 5 (Phase 10, spike S3): platform speech adapters behind domain ports;
    // availability is reported honestly per device (recognizer may be network-backed).
    val speechRecognition = AndroidSpeechRecognition(appContext)
    val speechSynthesis = AndroidSpeechSynthesis(appContext)
    val knowledgeRepository = RoomKnowledgeRepositoryImpl(database)
    val provenanceRecorder = InMemoryProvenanceRecorder()
    var capabilityServiceRef: CapabilityServiceImpl? = null
    val localModelProvider = DeterministicModelProvider()
    val toolPipeline = ToolPipeline(
        definitions = BuiltInTools.definitions,
        executors = BuiltInTools.executorsFor(
            capabilityProvider = { capabilityServiceRef?.snapshot?.value ?: com.manicpanic82.survivor.domain.CapabilitySnapshot() },
            searchProvider = { q ->
                val r = knowledgeRepository.search(com.manicpanic82.survivor.domain.KnowledgeQuery(q))
                (r as? com.manicpanic82.survivor.domain.AppResult.Success)?.data
                    ?: com.manicpanic82.survivor.domain.DeterministicSearch.search(q)
            },
        ),
        provenance = provenanceRecorder,
    )
    val capabilityRegistry = CapabilityRegistryImpl().also { registry ->
        // Model state: Deterministic present => Degraded("no AI model installed"); NoModel-only config => Unavailable.
        registry.update(
            com.manicpanic82.survivor.domain.CapabilitySnapshot(),
            mapOf(CapabilityId.MODEL to CapabilityState.Degraded("no AI model installed")),
        )
    }

    private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        seedScope.launch { knowledgeRepository.ensureSeeded() }
        seedScope.launch {
            _integrityStatus.value = runCatching {
                val rows = mutableListOf<String>()
                database.openHelper.writableDatabase.query("PRAGMA quick_check").use { cursor ->
                    while (cursor.moveToNext()) rows += cursor.getString(0) ?: ""
                }
                mapQuickCheck(rows)
            }.getOrDefault(IntegrityStatus.Unknown)
        }
    }

    /** Awaitable seed hook for UI startup (idempotent). */
    suspend fun ensureKnowledgeSeeded() = knowledgeRepository.ensureSeeded()

    val packDownloader: PackDownloader = HttpPackDownloader()
    val packsRoot: File = File(appContext.filesDir, "packs").apply { mkdirs() }
    val packInstaller = PackInstaller(packsRoot, packRepository)

    // Active-pack lookups are suspending Room reads; capability snapshot queries them best-effort.
    val capabilityService = CapabilityServiceImpl(
        appContext,
        hasActiveKnowledgePack = { runBlocking { packRepository.active(SAMPLE_PACK_ID) != null } },
        knowledgePackVersionProvider = { runBlocking { packRepository.active(SAMPLE_PACK_ID)?.version } },
    )

    init {
        capabilityServiceRef = capabilityService
        refreshCapabilityRegistry()
    }

    /** Rebuild registry snapshot from the live capability service; deterministic model => Degraded (no AI model). */
    fun refreshCapabilityRegistry() {
        capabilityRegistry.update(
            capabilityService.snapshot.value,
            mapOf(CapabilityId.MODEL to CapabilityState.Degraded("no AI model installed")),
        )
    }

    fun packsDirSizeBytes(): Long = packsRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Bundled-sample install (offline-deterministic): copy asset to staging, verify sha+size+signature via installer. */
    suspend fun installBundledSamplePack(): AppResult<Unit> {
        val manifest = BundledPack.SAMPLE_PACK_MANIFEST
        val bytes = appContext.assets.open(BundledPack.SAMPLE_PACK_ASSET).use { it.readBytes() }
        // The manifest is signed, so the asset must match it exactly before staging.
        if (bytes.size.toLong() != manifest.sizeBytes ||
            !IntegrityVerifier.hashesEqual(manifest.sha256, IntegrityVerifier.sha256(bytes))
        ) {
            return AppResult.Failure(DomainError.CorruptResource)
        }
        val staging = packInstaller.stagingDir(manifest.id, manifest.version)
        staging.mkdirs()
        java.io.File(staging, "payload.bin").writeBytes(bytes)
        return packInstaller.installFromStaged(manifest)
    }

    companion object {
        const val SAMPLE_PACK_ID = BundledPack.SAMPLE_PACK_ID
        const val SAMPLE_PACK_VERSION = BundledPack.SAMPLE_PACK_VERSION
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer not provided — wrap content in SurvivorApp / set from SurvivorApplication")
}
