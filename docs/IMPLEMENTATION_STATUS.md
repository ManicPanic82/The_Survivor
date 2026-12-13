# Implementation Status

Roadmap coverage tracker (ROADMAP §§6/13). A phase/milestone counts complete only when its acceptance criteria pass; a screen existing is not evidence the capability works.

## Phases / milestones

| Phase | Milestone | Scope | Status |
|---|---|---|---|
| 0 | M0 | Product definition, offline contract, engineering controls, CI | **In progress** — docs/hygiene/CI landed 2026-12-13; Android scaffold in `android/` is the next stage (parallel workstream) |
| 1 | M1 | Resilient Android shell (Everyday/Emergency/Field/DisasterStatus) | **Stage 1 landed 2026-12-13** (`3b914dc`) — shell + deterministic domain, 26 tests, lint 0 errors |
| 2 | M2 | Local data + resource-pack manager | **Stage 2 implemented 2026-12-13 (uncommitted, pending main-agent verification)** — Room v1 (`exportSchema=true`, schemas committed), DataStore settings, repositories, pack installer/downloader/WorkManager, connectivity/capability/location platform adapters; 42 JVM tests pass, lint 0 errors, clean assembleDebug green. Physical-device/offline/reboot gates still pending (no emulator/device in this stage) |
| — | Slice | First vertical slice (§16 lost-person; late M2, separately gated) | Not started — android module, next stage |
| 3 | M3 | Resident local intelligence (on-device model + deterministic fallback) | **Stage 3 implemented 2026-12-13 (uncommitted, pending main-agent verification)** — provider-neutral `LocalModelProvider` port + `NoModelProvider`/`DeterministicModelProvider`/`FakeModelProvider`, deterministic `IntentClassifier` + `SpecialistRouter`, `CapabilityRegistryImpl`, validated `ToolPipeline` (schema -> confirmation -> supervisor veto -> provenance) with read-only built-in tools; JVM tests green (see test count below). Real on-device engine **deferred to spike S1** — no device benchmarks yet (D9 open) |
| 4 | M4 | Safety supervisor + emergency workflows | **Stage 3 implemented 2026-12-13 (uncommitted)** — pure `EmergencySession` state machine (assessing/presenting/paused/closed, pause preserves answers, invalid transitions ignored), `SafetySupervisor` tool veto, escalation-first Bleeding screen (call 999/112 banner before steps, SAMPLE chip). Expert review of procedures still pending |
| 5 | M5 | Verified offline knowledge engine | **Stage 3 implemented 2026-12-13 (uncommitted)** — `KnowledgeRecord.validate()` (SAMPLE records flagged UNVERIFIED not invalid; reviewed records require 64-hex SHA-256), `RoomKnowledgeRepositoryImpl` (region/severity filter before domain scoring, checksum-verified `record()`), idempotent SAMPLE seed on container init. **FTS deferred (S5)** — no schema bump this stage; interim keyword scoring over fetched rows |
| 6 | M6 | Offline maps, GPS, navigation | Not started |
| 7 | M7 | Disaster readiness, degraded operation, power | Not started |
| 8 | M8 | Nearby communications research/prototype | Not started |
| 9 | M9 | Autonomous situation/task management | **Stage 3 implemented 2026-12-13 (uncommitted)** — deterministic pure `SituationPlanner` (escalation-first for high severity, low-battery sheds non-essential tasks, no-map-pack proposes no route task — manual waypoint only with a GPS fix); Home shows proposed tasks for the active situation. Persistence of proposals stays with repository/UI (`situation.proposeTasks` is proposal-only) |
| 10 | M10 | Voice and camera intelligence | Not started |
| 11 | M11 | Preparedness, inventory, training | Not started |
| 12 | M12 | Environmental/contextual intelligence | Not started |
| 13 | M13 | Hardening, resilience validation, release | Not started |

Sensor/provider-dependent phases (M3 model, M6 maps/routing, M8 comms, M10 voice/camera) additionally remain blocked on spike gates S1–S5 (plan §8) and representative-device budgets (D9). No provider is selected until its spike passes.

## Decisions and open questions

Copied from plan §11 (2026-12-12). **Provisional defaults dated 2026-12-13, pending owner confirmation** are marked ⚠.

| ID | Question | State |
|---|---|---|
| D1 | Region/emergency numbers: UK-first vs locale-detected + region packs | ⚠ **Provisional (2026-12-13): UK-first, 999 primary / 112 secondary** — pending owner confirmation |
| D2 | Brand palette/tone | Open — placeholder tokens only |
| D3 | Theme defaults (light/dark only vs sunlight/night-red in v1) | Open |
| D4 | Units/locales beyond en-GB in Phase 1 | Open |
| D5 | Emergency haptics/sound defaults; location adapter choice (platform vs Fused) | Open — spike-gated |
| D6 | Pre-download bundle: bundled vs first-run download, size/storage floor | Open |
| D7 | Form factors: phone-only Phase 1 vs tablet/foldable in scope | Open |
| D8 | Maps provider tile look | Open — folded into spike S2 |
| D9 | Representative devices (API-29 low-end + mid + high) and storage/RAM/battery/latency budgets | Open — blocks M3 benchmarks; physical gates never waived for lack of hardware |
| D10 | `LICENSE` + per-pack data licences | ⚠ **Undecided (2026-12-13): all rights reserved, no LICENSE file** — decide before any external contribution |
| D11 | `applicationId` / namespace | ⚠ **Provisional (2026-12-13): `com.manicpanic82.survivor`** — pending owner confirmation, lock in ADR-0001 before first public build |
| D12 | Crash reporting | **None in M0–M2**; opt-in scrubbed design deferred to Phase 13 / ADR-0009 |
| Q0 | Confirm sibling `Survival/…yaml` is a different project, do not merge | Open — confirm before any data seeding |
| — | Distribution: Google Play AAB vs sideload APK (or both) | ⚠ **Undecided (2026-12-13)** — blocks signing/targetSdk finalisation |
| — | Pack signing-key custody/rotation (D6b, ADR-0004) | **OPEN** |
| — | Sync conflict policy + payload classification (ADR-0006) | **OPEN** |
| — | Backup/export policy for situation + location (ADR-0009) | **OPEN** |
| — | `PowerProfile` thresholds (ADR-0008) | **OPEN** |
| — | Seed-pack authorship/reviewer workflow + revalidation after reviewDate | Open — **SAMPLE watermark until expert review** |

Single-active-situation enforcement is adopted (max-one-ACTIVE in repository transaction; plan §4). Device environment and version pins are recorded in [ADR-0001](ADR/0001-bootstrap-versions.md).

Stage-2 pins (verified live against maven-metadata 2026-12-13): Room `2.8.5`, KSP `2.2.21-2.0.5` (Kotlin 2.2.21 train), DataStore-preferences `1.3.0`, WorkManager-ktx `2.12.0`. ADR-0002 persistence: **Accepted (v1 schema) 2026-12-13** — see ADR index; signature status remains `UNVERIFIED` until D6b closes.

Stage-3 note (2026-12-13, uncommitted): ADR-0003 (provider-neutral `LocalModelProvider`) and ADR-0007 (safety supervisor + tool validation) move **Proposed -> Implemented v1 in code** — port + deterministic/no-model fakes, intent/router, capability registry, tool pipeline with supervisor veto and confirmation, emergency session machine, planner, Room knowledge repository + seed. Both remain **pending device benchmarks / spike gates** (S1 local LLM, S5 FTS — see [SPIKES.md](SPIKES.md)); no real model engine, FTS index or schema change shipped this stage. Only new dependency: test-only `kotlinx-coroutines-test` `1.10.2` (same train as the existing coroutines `1.10.2`, already in the local Gradle cache) for `runTest` cancellation tests.
