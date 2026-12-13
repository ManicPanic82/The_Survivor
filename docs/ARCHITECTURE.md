# Architecture

Implements ROADMAP §5. The Android interface remains separate from intelligence and domain services. UI screens must not contain survival reasoning, routing policy, knowledge retrieval or model-specific logic.

## Layering (§5)

```text
Android UI
  Everyday | Emergency | Field | Disaster Status
       |
Application / Presentation Layer
  Conversation | Session | Navigation | Preparedness
       |
Resident Intelligence Runtime (LOCAL)
  Situation Manager
  Intent & Context Interpreter
  Risk / Safety Supervisor
  Planner & Task Coordinator
  Specialist Capability Router
  Memory & Session Manager
  Action Executor
  Verification & Provenance
       |
Local Domain Services
  Knowledge | Navigation | Location | Preparedness
  Emergency Procedures | Battery | Device Capability
  Voice | Camera | Nearby Communications
       |
Local Infrastructure
  On-device Model Runtime
  SQLite / Search Index | Map & Route Storage
  Android APIs | Local Files | Sensors
       |
Optional Connectivity Layer (NEVER REQUIRED)
  Cloud Model Adapter | Sync | Weather | Live Alerts
  Map/Knowledge Updates | External Data Providers
```

Dependency direction is inward: `ui → presentation → domain/resident → ports ← data/platform`. The composition root (`:app`, manual DI via `AppContainer`) wires implementations; UI never imports data implementations, network types or model/map SDKs. Domain imports only Kotlin stdlib + coroutines. Failures are typed `AppResult<T> = Success | Failure(DomainError)`.

## Modular-monolith-first decision

One `:app` Gradle module rooted at `android/` for M0–M2 + first vertical slice, internally layered exactly along §5 boundaries. The package map is the future module map; extraction is a package move, not a rewrite. ROADMAP §12's ~18-module tree is a target shape, **not** an instruction to create empty modules prematurely.

**Extraction triggers** (any one, ADR-recorded): second consumer; compile/test cost exceeds boundary cost; independent release cycle; safety needs a compile-time wall from UI; native-dependency conflict (extract `:core:model`). First expected extractions: `:core:database`, `:core:design`, then `domain:safety` at M4.

Provider choices (AI model, maps, routing, speech, peer-to-peer) are made only via technical spikes S1–S5 (plan §8) — never embedded in UI code, never on the critical path.

## Frozen ports (Phase 0)

These interfaces are frozen in Phase 0 with fakes/`NoModelProvider`; real providers land behind them via spikes.

| Port | Responsibility |
|---|---|
| `LocalModelProvider` | Provider-neutral on-device inference: descriptor + cancellable `generate()` flow. Canonical name; cloud adapter separate and disabled by default. |
| `KnowledgeRepository` | Local search + record lookup; every hit carries provenance (recordId, version, source, reviewDate, reviewer, checksum). |
| `MapDataProvider` | Regional map-pack state and local-only readiness. Separate from routing. |
| `RoutingEngine` | Local route calculation over installed data. Refuses rather than fabricating geometry. |
| `LocationProvider` | Fix flow with accuracy, age, provider, mock flag, permission state. Never silently upgrades a stale/poor fix. |
| `CapabilityRegistry` | Live `CapabilitySnapshot`: Available / Degraded / Unavailable + version per capability. The AI only offers functions the device can actually perform. |
| `ToolValidator` / `ToolExecutor` | Schema-validate + permission-check every proposed tool call; executor runs only validated, idempotent calls. Model invents no tools. |
| `ResourcePackManager` | Staged→verifying→active pack lifecycle; checksum (+signature when ADR-0004 closes), atomic activation, previous valid pack retained. |
| `SyncQueue` | Durable, idempotent, priority-ordered optional sync. Local/emergency paths never wait on it. |
| `SituationRepository` | Persistent active situation + checkpoints; survives process death and reboot. |
| `ConnectivityMonitor` | Connectivity state flow. Never gates local paths; no reachability pings. |
| `PowerProfile` | Battery/power snapshot driving low-power behaviour. Thresholds **OPEN** (ADR-0008, D9). |
| `SafetySupervisor` | Pure-Kotlin risk evaluation: Allow / Deny / RequireConfirmation / Degrade. Veto semantics in SAFETY_SPECIFICATION.md. |

## Trust boundaries

- **TB-1 UI↔Presentation** — immutable UI state only; no business logic in Composables.
- **TB-2 app↔untrusted content** — user text, pack text, map labels, cloud/P2P payloads are **data, never instructions**; provenance-tagged.
- **TB-3 model output↔execution** — schema-validate + permission-check + SafetySupervisor + user confirmation if consequential; no direct path from model text to action.
- **TB-4 app↔optional network** — named adapters only; no hidden network requirement in startup, authentication, database access or emergency workflows.
- **TB-5 app↔files/backups** — verify before activation; backup policy OPEN (ADR-0009).
- **TB-6 sensors/GPS** — accuracy, freshness and mock status displayed honestly, never silently upgraded.

Architectural requirements (ROADMAP §5): local-first repositories; Kotlin coroutines / structured concurrency; unidirectional UI state; persistence across process death and reboot; cancellable/resumable long-running work; deterministic fallbacks for critical flows; explicit confirmation for consequential operations; action provenance without logging sensitive content.
