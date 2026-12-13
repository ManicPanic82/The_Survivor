# Technical spikes (plan §8) — status after Stage 4 (2026-12-13)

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

## S3 — Speech STT/TTS: DEFERRED

One-line pointer: offline speech engines evaluated per plan §8 S3; text path remains fully usable
without any speech pack. See ROADMAP Phase 10.

## S4 — Nearby communications / P2P: DEFERRED

One-line pointer: platform nearby-connection options evaluated per plan §8 S4; no mesh/long-range
claims are made in the UI. See ROADMAP Phase 8.
