# Technical spikes (plan §8) - status after Stage 6 (2026-12-13); see the final matrix at the end

Spikes are evaluate-only and off the critical path: no provider is selected until its kill gates
pass on representative hardware (ROADMAP §§5/10/11, plan §8). Common kill gates: needs network for
core install/first-run; licence forbids offline redistribution/bundling; no viable API-29 path;
exceeds size/storage budget; latency/thermal/drain over budget; cannot sandbox/cancel or exfiltrates
prompts/location; effectively unmaintained upstream.

## S1 — Local LLM runtime: DEFERRED (no device)

Candidates (evaluate only, none selected): LiteRT-class runtimes, MediaPipe-LLM-class runtimes,
llama.cpp-class runtimes. Stage 3 ships the provider-neutral `LocalModelProvider` port
(`domain/intelligence/LocalModel.kt`) with `NoModelProvider` and `DeterministicModelProvider`
wrapping the existing deterministic assistant; a real engine plugs in behind the same port with no
UI/domain rewrite (ADR-0003 implemented v1 in code, pending device benchmarks).

Required device measurements before any adoption (ROADMAP §5/§11, D9 budgets TBD):
- [ ] API-29 low-end + mid + high reference devices named and measured (D9 still open)
- [ ] Model load time, time-to-first-token, generation tok/s at representative context sizes
- [ ] Peak RAM, thermal throttling behaviour over a sustained session, battery drain per turn
- [ ] Cancellation responsiveness (UI cancel -> no further tokens), OOM/low-memory behaviour
- [ ] Offline install path (no network at first use), quantised model size vs storage budget
- [ ] Structured-output reliability for tool proposals, and graceful `NoModelAvailable` degradation
- [ ] Licence for bundling/distribution of runtime + quantised weights, upstream maintenance health

Kill/degrade outcome: if no candidate passes, the app stays deterministic-only (current Stage 3 state).

## S5 — Search/DB perf (Room FTS5): DEFERRED to an API-29 device

Stage 3 deliberately does **not** bump the schema or add FTS. Interim retrieval is LIKE-free
keyword scoring: `RoomKnowledgeRepositoryImpl` fetches `knowledge_entries` rows, filters
region/severity before scoring, and reuses the pure domain `DeterministicSearch` scoring.
FTS5 needs on-device SQLite measurement at API 29 (query latency vs pack size, index build cost,
storage overhead on low-end flash) before it can be adopted as a v2 migration; see the stage-3 note
in `KnowledgeRepositoryImpl`. v1 also packs contraindications/keywords into `warningsJson` (no such
columns yet) — a v2 schema should promote them to real columns alongside any FTS decision.

## S2 — Offline maps + routing: DEFERRED (no provider selected; bearing-only fallback shipped)

Stage 4 (2026-12-13) ships the frozen ports with honest no-provider implementations — **no map
provider, tile/graph SDK, routing engine or licence has been selected**:

- `domain/navigation/NavigationPorts.kt`: `MapDataProvider` (separate from `RoutingEngine`, ADR-0005),
  `RegionId`, `MapCoverageState` (`Installed`/`NotInstalled`/`Corrupt`), `RouteRequest`/`RoutePlan`.
- Production config is `NoMapDataProvider` (`NotInstalled` for every region) +
  `BearingOnlyRoutingEngine`, which refuses with `OfflineUnavailable` unless the caller explicitly
  requests the bearing fallback, and then computes **only** a straight-line bearing/distance via the
  pure `GeoMath` (haversine/initial-bearing/cardinal/destination), labelled exactly
  "Straight-line bearing — not a route". It never fabricates drivable route geometry, and the
  planner still proposes no route task without a map pack.
- Field now shows that fallback honestly: waypoint rows show bearing+distance only when a fix and
  waypoint coordinates exist; tapping a waypoint shows the bearing-only card with fix accuracy/age;
  save-current-location waypoints store GPS coordinates.

Gates still open before any provider can be adopted (plan §8 S2, ROADMAP Phase 6):

- [ ] Licence: offline redistribution/bundling and per-pack data licence for candidate tile/graph data (D8/D10)
- [ ] Size/storage: per-region pack size vs the storage budget on a named low-end API-29 device (D9/D6)
- [ ] Device: offline rendering + local routing proven on representative hardware with networks disabled (no device this stage)
- [ ] Coverage/freshness: region packs with explicit coverage, version, freshness and corrupt-pack rejection
- [ ] Routing profile: walking profile, elevation/effort only where data supports it; never "guaranteed safe"
- [ ] Maintenance: upstream health, update cadence, and an API-29 path without a hard Play-services dependency

Kill/degrade outcome (current state): no provider passes yet, so the app stays bearing-only. See
ROADMAP Phase 6.

## S3 — Speech STT/TTS: DEFERRED (local-engine choice); honest-availability adapters shipped

Stage 5 (2026-12-13) ships platform adapters behind frozen ports — **no local speech engine is
selected** and no offline quality claim is made:

- `domain/speech/SpeechPorts.kt`: `SpeechRecognitionPort` (`availability()` +
  `startListening(): Flow<String>` partial/final) and `SpeechSynthesisPort`
  (`availability()` + `speak()` + `stop()`), with pure mappings
  (`SpeechRecognitionMapping` error-code -> message/retryable, `SpeechSynthesisMapping`
  TTS language-result -> availability, blank text = no-op).
- `data/platform/AndroidSpeech.kt`: `AndroidSpeechRecognition` uses
  `SpeechRecognizer` (`ACTION_RECOGNIZE_SPEECH`, FREE_FORM, `en-GB`,
  `EXTRA_PREFER_OFFLINE` where supported, `callbackFlow`, recogniser destroyed on
  collector close); listener errors map to the honest reason
  "Speech service unavailable or requires network". `AndroidSpeechSynthesis` wraps
  `TextToSpeech` with asynchronous init (!ready -> Unavailable, `en-GB` via
  `Locale.UK` when available, `QUEUE_FLUSH`).
- UI (Conversation): the mic button is disabled with an explanation ("Voice input
  unavailable on this device/offline — type instead") whenever availability is not
  Available; "Read replies aloud" defaults OFF and TTS stops on screen exit.
  `RECORD_AUDIO` is declared and requested just-in-time with a rationale before the
  first mic tap.

Why the engine choice stays DEFERRED: on-device speech availability is
device-dependent, and the platform recognizer is frequently network-backed — offline
quality in noise on a representative API-29 device cannot be asserted without
hardware (D9 still open). Text remains the fully supported path.

Gates still open before any local engine/pack can be adopted (plan §8 S3):

- [ ] Named API-29 reference devices measured: offline accuracy in noise, latency, battery/thermal cost
- [ ] Whether `EXTRA_PREFER_OFFLINE` actually yields an on-device recogniser per candidate device
- [ ] Language coverage beyond `en-GB`, pack size vs storage budget, install-without-network path
- [ ] Licence/bundling for any candidate engine or voice pack (D10)

Kill/degrade outcome (current state): no engine passes yet — voice is an honest,
optionally-available enhancement; typing is unaffected. See ROADMAP Phase 10.

## S4 — Nearby communications / P2P: DEFERRED (radio transport); message protocol shipped

Stage 5 (2026-12-13) ships the **message protocol only** — **no radio transport, no
scanning, no pairing/connection, and no mesh/long-range claim of any kind**:

- `domain/communications/Nearby.kt`: `NearbyMessage` (kind
  HELP_REQUEST/STATUS/LOCATION_SHARE/MEETING_POINT, optional lat/lon+accuracy,
  created/expires epoch ms, sender label), distinct lifecycle states
  Drafted/Queued/Sent/Acknowledged/Failed/Expired (never collapsed, never
  "delivered"), and pure `NearbyMessageStore` logic (expiry sweep -> Expired
  terminal excluded from sendable; dedup by id with duplicate counting; ack only
  QUEUED/SENT -> ACKNOWLEDGED with unknown ids ignored+counted; expiry<=created
  validation).
- `NearbyProvider` port: production default `UnavailableNearbyProvider` returns
  Unavailable ("No nearby session — Bluetooth/Wi-Fi Direct prototype not enabled")
  and a typed `UnsupportedCapability` failure on send — **no radio scanning by
  default**. `BluetoothProbeProvider` (`data/platform/NearbyProviders.kt`) only
  reports adapter presence/enabled via `BluetoothManager` with typed reasons; it
  does not scan/connect and never reports Available.
- UI (Field, "Nearby messages (prototype)"): compose form (kind chips, text,
  optional include-last-fix checkbox default OFF with consent copy), Queue button
  saves Drafted->Queued in the **in-memory** store, per-message state chips, and
  the honest line "No device paired — messages stay queued on this phone".
  **No permission is declared for scan/connect yet** — the manifest deliberately
  omits BLUETOOTH/BLUETOOTH_SCAN/BLUETOOTH_CONNECT this stage.
- Persistence note: queued messages are in-memory this stage. A durable
  store-forward entity would bump Room to v2 — recorded as a **Stage 6 schema-v2
  migration candidate** (no schema change in Stage 5).

Gates still open before any transport can be adopted (plan §8 S4):

- [ ] Real device pairing/consent tests across manufacturers/Android versions (range measured, never marketed)
- [ ] Bluetooth vs Wi-Fi Direct behaviour with radios off, battery cost of any discovery window
- [ ] Security/authentication of peer messages; expiry/dedup behaviour over a live link
- [ ] Permission design (scan/connect/location-adjacent) and visible radio-use indication

Kill/degrade outcome (current state): protocol + honest queue only; the radio
transport stays deferred pending device pairing tests. See ROADMAP Phase 8.

## Final spike matrix (end of Stage 6, 2026-12-13)

| Spike | Status after Stage 6 | What shipped instead | Unblock needs (external) |
|---|---|---|---|
| S1 Local LLM runtime | **Deferred** (no device) | Provider-neutral port + deterministic/no-model providers | Named API-29 reference devices (D9), load/latency/RAM/thermal measurements, runtime+weights licence |
| S2 Offline maps + routing | **Deferred** (no provider selected) | Bearing-only fallback, always labelled straight-line | Offline redistribution licence for tile/graph data, per-region pack sizes, on-device offline render/route proof |
| S3 Speech STT/TTS engine | **Deferred** (local engine unselected) | Platform adapters with honest availability; typing unaffected | On-device offline accuracy/latency/battery on named devices, pack licence/size |
| S4 Nearby radio transport | **Deferred** (no transport, no BT permissions) | Message protocol + durable Room v2 queue; Unavailable provider; BT presence probe only | Real-device pairing/consent across manufacturers, range/battery measurement, permission design, message authentication |
| S5 Room FTS5 search | **Deferred** (no schema change for FTS) | Keyword scoring over fetched rows (region/severity pre-filter) | API-29 device latency/index-cost measurements vs pack size; then a v3 migration decision |

Cross-cutting unblockers: representative reference devices and budgets (D9), content/map/model licences (D10), pack signing-key custody (D6b - **delegated and implemented 2026-12-20**, see [PACK_SIGNING.md](PACK_SIGNING.md); private-key backup remains an owner custody duty) and the release signing keystore. Room v2 in Stage 6 was for the durable nearby queue only - it does not pre-empt the S5 FTS decision (Room is now v4 after the pack signature-status column).

Device evidence (2026-12-13, emulator API 33 x86_64 — partial, does NOT unblock any spike): the deterministic fallback paths ran on-device — compass heading from the emulator sensor (314–315° NW, HIGH), one-off GPS fix (±1 m, GOOD), offline conversation/emergency guidance in airplane mode, and the Room v1→v2 migration test. S3 evidence is negative-by-design: speech recognition reported unavailable on the emulator and voice input stayed disabled-with-explanation (typing unaffected), consistent with keeping S3 deferred. No spike is unblocked by emulator evidence alone: gates still require named API-29/low-end physical devices (D9), real-brand sensor/radio behaviour (S2 GPS/compass truth, S4 pairing), offline speech accuracy in noise (S3), and licence/size decisions (S2/S3/S5). The physical phone attached during the run (CPH2307, Android 15) disconnected from USB before install completed, so no physical-device measurements were taken.
