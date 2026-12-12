# The Survivor — Product & Engineering Roadmap

> **Product:** The Survivor  
> **Repository:** `ManicPanic82/The_Survivor`  
> **Product direction:** Offline-first Resident Emergency Intelligence  
> **Platform:** Native Android  
> **Minimum Android:** Android 10 / API 29  
> **Status:** Greenfield rebuild  
> **Roadmap version:** 2.0  
> **Date:** 2026-12-12

---

## 1. Vision

The Survivor is a self-contained emergency and survival intelligence system that lives on an Android phone. It is designed to remain useful when the internet, mobile networks, cloud services and wider infrastructure fail, including during natural disasters and prolonged emergencies.

It is not an online survival chatbot with an offline mode. **It is an offline survival system that becomes more capable when connectivity is available.**

Its essential knowledge, emergency procedures, resident intelligence, user data, maps and core navigation must be available locally before a crisis begins. Network connectivity is an enhancement, never a prerequisite for essential operation.

The system helps a person understand a situation, make safer decisions, prepare for emergencies, coordinate practical tasks and navigate towards safety. It uses the phone's available capabilities while being honest about what the device cannot do.

**Core promise:** When the network disappears, The Survivor does not disappear with it.

### Product principles

1. **Human safety first.** Immediate danger and access to emergency services take priority over conversation, features or AI engagement.
2. **Offline-first by architecture.** Essential workflows must not depend on internet access, mobile data, cloud inference, remote APIs, accounts or live services.
3. **AI-first, not AI-only.** A local resident AI coordinates the experience, while deterministic procedures, verified reference material and conventional software handle safety-critical functions.
4. **Prepared before failure.** Maps, knowledge, models and personal emergency information must be downloaded, checked and stored before they are needed.
5. **One resident intelligence.** One coherent assistant coordinates specialist capabilities. Do not expose a collection of disconnected bots.
6. **Simple under pressure.** Minimise decisions, reading burden and interaction steps during an emergency.
7. **Evidence before confidence.** High-risk advice must be grounded in reviewed sources, communicate uncertainty and avoid invented facts.
8. **Autonomy with boundaries.** The AI may plan and perform permitted low-risk actions, but must request confirmation for consequential actions and never imply an action occurred when it did not.
9. **Graceful degradation.** If a network, model, GPS, map pack, sensor, storage resource or device capability fails, preserve useful alternatives and explain the limitation.
10. **Power-aware resilience.** Battery is a finite emergency resource. Nonessential work must yield to essential functions.
11. **Privacy by design.** Sensitive location, health-related emergency details, images and preparedness data remain local by default.
12. **Test the real thing.** Disconnection, degraded infrastructure, battery pressure, emergency workflows and navigation must be tested on physical devices.

---

## 2. Product outcomes and operating states

The finished product provides three operating states through one application.

### Everyday

A conversational survival companion for learning, planning, preparedness and general questions. It checks readiness and helps the user prepare resources before an emergency.

### Emergency

A focused, low-distraction interface for urgent assessment, immediate actions, emergency calling, local situation tracking, communication options and safety navigation.

### Field

A practical outdoor interface for downloaded maps, compass, GPS, route tracking, waypoints, retracing and hands-free interaction.

### Disaster operation

Disaster operation is not a separate feature that owns its own duplicate systems. It is a cross-cutting operating profile that can be activated manually or suggested when the app detects loss of connectivity or other configured warning conditions.

It prioritises local capabilities, battery preservation, cached information, emergency plans and available communication methods. Connectivity loss alone must not be interpreted as proof that a disaster is occurring.

### Primary user journeys

- “I'm lost and it's getting dark.” Assess immediate risks, retrieve local guidance, inspect available GPS/map state, preserve the situation and help evaluate safe exit or rescue options.
- “Someone is badly injured.” Provide immediate escalation guidance and reviewed first-aid steps without delaying emergency services.
- “The mobile networks are down after a storm.” Continue local AI assistance where available, show downloaded maps, preserve location and plans, and explain which communication methods remain possible.
- “There is a flood warning and power is failing.” Use available verified information, stored household plans and offline maps to help the user act. Never direct them through floodwater.
- “Find a safe route to a populated place.” Use locally stored route data, identify coverage limits and evaluate route constraints. Do not invent route geometry or claim a route is safe.
- “Help me prepare for a 72-hour power cut.” Build a household-specific plan, inventory, charging strategy, water/food checklist and communication plan.
- “What is this plant?” Provide cautious identification assistance but never treat uncertain visual identification as proof that it is safe to eat.
- “Teach me how to navigate with a compass.” Provide a progressive lesson and practical exercises that remain available offline.

---

## 3. Scope and non-goals

### In scope

- Native Android application and accessible user experience.
- Local resident AI and on-device inference.
- Offline-first data and application architecture.
- Optional online assistance when available and explicitly configured.
- Structured, versioned survival knowledge packs.
- Offline retrieval and essential reference procedures.
- Downloadable offline maps, GPS, compass and local routing.
- Disaster readiness and degraded-infrastructure workflows.
- Battery and storage conservation.
- Emergency workflows and immediate access to emergency calling.
- Supported nearby device-to-device communication experiments.
- Voice, camera and contextual device information, with offline capability clearly identified.
- Preparedness plans, inventories, training and emergency contacts.
- Privacy, security, observability and extensive scenario testing.

### Explicit non-goals

- Replacing emergency services, clinicians, trained rescuers or professional navigation judgement.
- Guaranteeing mobile, satellite, Bluetooth or mesh connectivity.
- Claiming that ordinary phones can communicate over long distances without suitable infrastructure or hardware.
- Diagnosing medical conditions from photographs.
- Guaranteeing safe identification of wild plants, fungi, water or food.
- Automatically contacting emergency services or personal contacts without a supported, user-authorised mechanism.
- Claiming live awareness of hazards, closures or weather when offline or when data is stale.
- Requiring internet access for essential emergency reference, core local AI fallback, stored user data or downloaded map navigation.
- Building a heavyweight multi-model system that overwhelms phone memory, battery or thermal limits.

---

## 4. Non-negotiable offline-first contract

This contract governs every phase, module, feature and release. It is an architectural acceptance requirement, not a later enhancement.

### 4.1 Essential operation must be local

The following must work without internet, mobile data, cloud services or remote APIs, provided the required resources were installed or downloaded beforehand:

- App launch and access to emergency screens.
- Emergency calling interface through the Android dialler.
- Local emergency procedures and essential survival knowledge.
- Local conversation history and active situation state.
- Local resident AI inference when a compatible model is installed and the device can run it.
- Deterministic emergency workflows when the model is absent, unavailable or overloaded.
- Downloaded map display and supported offline routing.
- GPS positioning when the device can receive satellite signals.
- Compass and bearing tools when the relevant sensors are available.
- Saved contacts, meeting points, waypoints and emergency plans.
- Local search, checklists, inventory and preparedness information.
- Battery, storage and offline-readiness status.

No essential screen may wait indefinitely for a network request. No core workflow may fail simply because an online provider is unavailable.

### 4.2 Connectivity states

The app must distinguish these states and test them independently:

| State | Meaning | Required behaviour |
|---|---|---|
| Online | Internet and relevant services reachable | Full local capability plus optional online enhancements |
| Internet unavailable | No usable internet, even if a local network exists | Local-first operation; no remote dependency |
| Mobile network unavailable | Cellular service unavailable or unusable | Local features continue; do not imply calls or SMS will work |
| Airplane mode | Radios disabled according to device settings | Local features continue; explain radio restrictions |
| Intermittent network | Connection repeatedly appears and disappears | Queue safe sync work; no blocking or duplicate actions |
| Prolonged isolation | No dependable connectivity for an extended period | Local operation, battery discipline and stale-data warnings |
| Partial device failure | GPS, sensors, storage or model unavailable | Explicit degraded mode and safe alternatives |

A network-loss signal may prompt a readiness/status panel. It must not automatically make dangerous assumptions or activate disruptive behaviour.

### 4.3 Local data ownership and synchronisation

- Local data is authoritative for immediate operation.
- Cloud synchronisation, if enabled, is optional and must never be required to read or update local records.
- Queue eligible sync operations locally and resume them safely when connectivity returns.
- Use idempotent sync operations, conflict handling and explicit timestamps.
- Never overwrite newer local emergency information with stale remote data.
- Clearly distinguish locally stored, synchronised, cached, expired and unavailable information.
- Downloads must be resumable, integrity-checked and safe against partial installation.
- Provide user-visible controls for storage use, download priority and deletion of optional packs.

### 4.4 Honest offline status

The app must not display a generic “offline ready” indicator. Readiness is calculated from actual resources and tests, including:

- Local model installed, loadable and compatible.
- Essential knowledge pack present and valid.
- Required regional map and routing data present.
- GPS and compass capability status.
- Offline voice capability, if installed.
- Available storage and battery.
- Last successful offline self-test.
- Content and map-pack versions/freshness.

---

## 5. Architecture

The Android interface remains separate from intelligence and domain services. UI screens must not contain survival reasoning, routing policy, knowledge retrieval or model-specific logic.

### Logical architecture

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

### Architectural requirements

- Local-first repository pattern: reads and writes must function without a remote source.
- Clear interfaces between UI, domain logic, AI orchestration and infrastructure.
- Kotlin coroutines and structured concurrency.
- Unidirectional UI state and observable state flows.
- Persist active sessions and recover after process death and reboot.
- Make long-running work cancellable and resumable.
- Provider-neutral local model interface and optional cloud adapter.
- Replaceable map, routing, speech and communications providers.
- Validate every AI-generated tool argument and permission.
- Explicit confirmation for consequential operations.
- Action provenance and outcomes without logging unnecessary sensitive content.
- Deterministic fallbacks for critical flows.
- Explicit capability discovery so the AI only offers functions the device can actually perform.
- No hidden network requirement in startup, authentication, core database access or emergency workflows.
- Graceful handling of Android process termination and background-execution restrictions.

### Suggested Android foundation

- Kotlin and Jetpack Compose.
- Navigation Compose with a small, deliberate route structure.
- Room for structured local persistence.
- DataStore for settings and lightweight preferences.
- WorkManager for deferrable downloads, indexing and maintenance.
- Foreground services only for legitimate, user-visible ongoing tasks, respecting Android restrictions.
- Android location APIs with permission and accuracy handling.
- CameraX for image capture.
- Android audio APIs and replaceable speech adapters.
- Dependency injection and modular Gradle structure.
- Automated unit, integration, UI and instrumentation tests.

Do not select an AI, map, routing, speech or peer-to-peer provider until a technical spike demonstrates offline behaviour, licensing, compatibility, performance, security and maintenance suitability.

---

## 6. Delivery roadmap

Phases are ordered by dependency and risk. Offline resilience is a release gate in every phase.

## Phase 0 — Product definition, offline threat model and engineering controls

**Goal:** Define what must survive infrastructure failure before implementation expands.

Work:
- Define product requirements and user journeys, including prolonged network and power failure.
- Create architecture decision records for major technology choices.
- Define supported Android API levels and representative device classes.
- Define the offline-first contract and a dependency audit template.
- Map every feature to local, optional-online and unavailable-without-connectivity behaviour.
- Threat-model loss, corruption, tampering and disclosure of local data.
- Define local data ownership, sync conflict rules and update integrity.
- Establish module boundaries, coding standards, branch strategy and pull-request checks.
- Add CI for build, lint, unit tests, dependency checks and offline architecture rules.
- Create scenario-driven acceptance tests and a disaster failure matrix.
- Establish privacy, retention and risk registers covering medical, navigation, AI, connectivity and power failure.

Acceptance:
- A clean repository builds reproducibly and CI runs on every pull request.
- Architecture and offline contracts are documented.
- No essential capability has an undocumented remote dependency.
- Every major feature has online, offline, degraded and unavailable states defined.
- High-risk user journeys have written acceptance criteria.
- No model or provider dependency is embedded directly into UI code.

## Phase 1 — Android foundation and resilient application shell

**Goal:** Deliver the new interface and an app shell that remains usable during disconnection.

Work:
- Create the native Android project and module structure.
- Establish theme, typography, accessibility and responsive layouts.
- Build Everyday, Emergency and Field entry points.
- Add a clear connectivity and capability status area.
- Build conversation history and local session persistence.
- Add reusable instruction, warning, source, action and uncertainty components.
- Add onboarding and just-in-time permission requests.
- Add settings for privacy, offline downloads, storage, accessibility and AI behaviour.
- Ensure app launch, navigation and core screens do not require login or network access.
- Add first-run handling that explains what must be downloaded before relying on offline features.

Acceptance:
- App launches and core screens open in airplane mode.
- Users can start and resume local sessions.
- Emergency access is immediately available without sign-in or network.
- UI state survives process recreation.
- Accessibility checks cover contrast, touch targets, screen readers and text scaling.
- No essential startup path waits on a remote service.

## Phase 2 — Local data foundation and offline resource manager

**Goal:** Make local data and downloadable resources dependable before building on them.

Work:
- Define local-first repositories and database schema.
- Implement migrations, corruption detection and recovery.
- Build a resource catalogue for models, knowledge packs, maps, routing data and optional speech packs.
- Implement resumable downloads with checksums, version manifests and atomic installation.
- Track pack size, coverage, version, source, timestamp and compatibility.
- Add storage budgeting, cleanup controls and user-selected download priorities.
- Implement optional sync queue, conflict handling and safe reconnect behaviour.
- Add export/backup and recovery strategy for critical user-created information.
- Ensure local search and retrieval do not call remote services.

Acceptance:
- Core data can be created, read, updated and searched with all radios disabled.
- Interrupted downloads resume and cannot leave partially installed packs appearing valid.
- Corrupt or incompatible packs are rejected safely.
- Local records remain available when sync fails.
- Storage use and pack status are visible to the user.
- Database recovery tests pass.

## Phase 3 — Resident local intelligence foundation

**Goal:** Build the central intelligence runtime with on-device inference and deterministic fallback.

Work:
- Define a provider-neutral local model interface.
- Benchmark mobile-compatible runtimes and quantised models on representative Android devices.
- Package or install the model before offline use; never require model download at question time.
- Implement local conversation context and bounded memory.
- Implement intent and situation classification.
- Implement structured tool/function definitions and capability registry.
- Build planning, task state, execution lifecycle and specialist routing.
- Add timeout, cancellation, resource pressure and recovery behaviour.
- Add provenance for model output, retrieved knowledge and tool results.
- Add deterministic workflows when the model is missing, cannot load, is too slow or runs out of memory.
- Add optional online inference behind a separate adapter and explicit user policy.
- Ensure cloud failure cannot block local inference or deterministic workflows.

Acceptance:
- Core assistant functions operate with all networks disabled.
- Local model can be loaded without contacting a remote service.
- Model provider changes do not require UI/domain rewrites.
- Tool inputs are schema-validated and permission-checked.
- Model failure never blocks emergency calling or deterministic reference.
- Memory, thermal behaviour, battery and response speed are measured on representative phones.
- The app accurately reports when AI is unavailable and switches to useful alternatives.

## Phase 4 — Safety supervisor and emergency workflows

**Goal:** Make urgent use predictable and safe under stress and disconnection.

Work:
- Design an explicit emergency session state machine.
- Implement immediate danger and emergency-services escalation pathways.
- Keep emergency calling available without waiting for AI, login, GPS or network checks.
- Create structured first-aid and incident procedures from reviewed sources.
- Add concise, one-step-at-a-time instruction presentation.
- Ask only essential clarifying questions during urgent situations.
- Add injury, exposure, environmental and mobility risk workflows.
- Add clear uncertainty, contraindication and escalation language.
- Implement confirmation before consequential actions.
- Add emergency session history and safe closure.
- Test loss of signal, airplane mode, low battery, process death, model failure and device reboot.

Acceptance:
- Emergency calling is immediately accessible.
- No AI assessment delays emergency services.
- Critical procedures remain available offline.
- Instructions are reviewed and versioned.
- The interface prioritises immediate action over long conversation.
- The system never claims to have called, shared or alerted someone without verified completion.
- Emergency workflows pass expert-reviewed scenario tests.

## Phase 5 — Verified offline survival knowledge engine

**Goal:** Provide a substantial, searchable, locally stored survival reference.

Knowledge domains:
1. First aid and medical emergencies.
2. Wilderness and bushcraft.
3. Shelter, warmth, fire and exposure.
4. Water collection, treatment and sanitation.
5. Food safety, storage and emergency cooking.
6. Navigation, orientation and lost-person procedures.
7. Weather and natural disasters.
8. Urban emergencies and infrastructure failure.
9. Power cuts, heating failure and household resilience.
10. Vehicle, road and transport incidents.
11. Coastal, marine, mountain, winter and extreme-heat survival.
12. Off-grid living and resource management.
13. Communications, signalling and rescue.
14. Equipment, repairs and emergency kits.
15. Family, children, older people, disability and pets.
16. Preparedness, training and recovery.

Work:
- Define structured knowledge schema and versioned offline packs.
- Store source, authoring organisation, region, review date and version.
- Record severity, prerequisites, contraindications, warnings and confidence.
- Create source review and approval workflow.
- Prioritise authoritative UK sources, including NHS, Resuscitation Council UK, UK government and emergency services, alongside suitable international authorities.
- Separate reviewed procedures from general explanatory content.
- Implement local full-text retrieval and evaluate on-device semantic retrieval only where resources justify it.
- Add citations and provenance to relevant answers.
- Add regional variants and signed/integrity-checked update packs.
- Build validation, duplicate detection, stale-content checks and expert review gates.
- Ensure the model cannot silently rewrite approved procedures.

Acceptance:
- Essential reference content is searchable with all networks disabled.
- Every high-risk procedure has traceable source and review status.
- Stale or regionally inappropriate guidance is clearly identified.
- Retrieval tests measure relevance, source correctness and dangerous false matches.
- Knowledge updates are optional and cannot remove the last valid essential pack until a replacement is verified.

## Phase 6 — Offline maps, GPS and navigation

**Goal:** Deliver real navigation that works in downloaded regions without internet.

Work:
- Evaluate map data, SDKs, offline licensing, redistribution and update terms.
- Define downloadable regional map packs with explicit geographic coverage.
- Include roads, paths, tracks, place names and topographic/elevation data where licensing and data permit.
- Store route graph data locally, separately from visual map tiles where appropriate.
- Implement GPS position, accuracy, bearing and movement state.
- Add field and urban map styles.
- Implement local route calculation and walking profiles.
- Add compass calibration, bearings, coordinates and distance tools.
- Add waypoints, saved places, breadcrumbs, route recording, retracing and route import/export.
- Add route progress and offline rerouting.
- Add emergency destinations from locally available data.
- Integrate navigation with typed AI tools; AI must not invent geometry.
- Clearly distinguish downloaded, cached, live, stale and missing map data.
- Add conservative warnings for rivers, cliffs, floodwater, restricted access and hazards only where reliable data supports them.
- Provide a clearly labelled straight-line bearing fallback when routing data is missing.
- Test map pack updates, storage pressure and interrupted downloads.

Acceptance:
- Downloaded maps render fully with all networks disabled.
- Offline routing works within declared coverage.
- GPS and compass work without internet when device hardware and reception permit.
- Coverage boundaries and data freshness are visible.
- Route results include distance, estimated effort and elevation when data supports them.
- No route is described as guaranteed safe.
- Physical-device tests cover urban, rural, woodland, poor-GPS and no-network conditions.

## Phase 7 — Disaster readiness, degraded operation and power management

**Goal:** Make the app deliberately useful during prolonged infrastructure failure.

Work:
- Build a disaster operation profile that can be entered manually and suggested when relevant.
- Provide a pre-disaster readiness check for local model, knowledge, maps, storage, GPS, compass, contacts and emergency plans.
- Add household and personal disaster packs, including local meeting points, evacuation options and essential instructions.
- Add battery-aware operating profiles that reduce nonessential background work, animations, polling, model activity and sensor use.
- Keep emergency functions and user-visible active navigation available while conserving power.
- Add configurable low-battery warnings and a clear indication of which functions consume significant power.
- Preserve active situation state and location history safely across app/process restarts.
- Add offline-first daylight calculations and use only cached, timestamped environmental information when disconnected.
- Add power-cut guidance for charging, lighting, heating, food, water and device conservation.
- Add a disaster dashboard showing available resources, missing resources, stale data and limitations.
- Ensure the app does not drain battery through aggressive connectivity scanning or continuous background inference.
- Test Android Doze, battery saver, background restrictions, thermal throttling and low storage.

Acceptance:
- A user can run the readiness check without internet.
- Disaster profile works without duplicating core systems.
- Low-power profile measurably reduces nonessential consumption.
- Emergency calling access and essential local guidance remain prioritised.
- The app clearly communicates that it cannot guarantee phone power, GPS reception or network availability.
- No background activity silently defeats Android battery controls.

## Phase 8 — Nearby communications and signalling

**Goal:** Investigate useful local communication options without promising impossible connectivity.

Work:
- Evaluate Android Bluetooth and Wi-Fi Direct APIs for nearby peer-to-peer exchange.
- Prototype explicit device discovery, pairing/consent and short emergency message exchange.
- Define a compact message format for location, status, help requests, meeting points and timestamps.
- Add store-and-forward experiments only where platform behaviour and security permit.
- Provide message expiry, duplicate protection, delivery status and authentication.
- Design privacy controls and visible radio-use indicators.
- Evaluate compatibility across real Android manufacturers and versions.
- Investigate optional support for external radios or communication accessories through documented interfaces, if justified.
- Provide offline signalling guidance, including visual/audio signalling and when specialist equipment is required.
- Do not market a phone-to-phone mesh network unless multi-hop delivery is proven on supported devices.

Acceptance:
- Any peer-to-peer feature states its realistic range, compatibility and limitations.
- No message is shown as delivered without a verifiable delivery acknowledgement.
- Pairing and sharing require user consent.
- Communication features do not continuously scan or drain battery by default.
- Loss of Bluetooth/Wi-Fi Direct does not affect local app functionality.
- Emergency calling and satellite features are described according to actual device/network support, never assumed.

## Phase 9 — Autonomous situation and task management

**Goal:** Make the resident AI coordinate multi-step help while preserving user control.

Work:
- Build a persistent situation model for objectives, constraints, people, injuries, resources, location and context.
- Add task planning, progress tracking and plan revision.
- Add specialist workflows for medical guidance, navigation, shelter, water, food, communications and preparedness.
- Update plans when new facts arrive rather than creating contradictory parallel advice.
- Ask for confirmation when information is uncertain or action is consequential.
- Add user-visible states: proposed, in progress, completed, failed or unverified.
- Add resumable field and emergency sessions.
- Add handover, session closure, context expiration and privacy controls.
- Make the planner aware of connectivity state, remaining battery, installed resources and route/map coverage.
- Prefer low-resource deterministic tools when battery or device resources are constrained.

Acceptance:
- Multi-step tasks persist across screens, process death and network loss.
- New information updates the existing plan coherently.
- The AI distinguishes recommendations from completed actions.
- The user can inspect, correct, pause or stop a plan.
- No hidden high-impact actions occur.
- Plans account for unavailable services and stale information.

## Phase 10 — Voice and camera intelligence

**Goal:** Make the app practical when typing is difficult, including disconnected use where supported.

Work:
- Add push-to-talk and optional hands-free workflows.
- Evaluate local speech-to-text and text-to-speech engines, storage, language coverage and battery cost.
- Make offline speech packs optional downloads with explicit capability status.
- Add CameraX capture and image attachment.
- Evaluate local image understanding against device memory and thermal constraints.
- Keep optional online image processing separate and consent-based.
- Build safe workflows for equipment, terrain, signs, maps, visible hazards and first-aid context.
- Add uncertainty and escalation for medical and biological identification.
- Add visible recording/camera indicators and accessible controls.
- Ensure capture and local notes work without a network.
- Queue no image upload without explicit user consent.

Acceptance:
- Offline voice functions work only when a compatible local speech pack is installed, and this is clearly shown.
- Camera capture and local storage work offline.
- Advanced interpretation is labelled unavailable if it depends on a missing model or service.
- Ambiguous images are never presented as certain.
- Essential text-based operation remains available when voice/image capabilities are unavailable.

## Phase 11 — Preparedness, inventory and training

**Goal:** Make The Survivor useful long before an emergency occurs.

Work:
- Add household, vehicle, workplace and expedition profiles.
- Add supplies and equipment inventory.
- Track quantities, expiry dates and maintenance.
- Generate tailored emergency plans and checklists.
- Support water, food, medication and accessibility requirements as private user-managed data.
- Add evacuation, shelter-in-place and communication plans.
- Add family meeting points, out-of-area contacts and check-in plans.
- Add trip plans and overdue check-in workflows, with honest limitations when offline.
- Add progressive survival lessons and practical exercises.
- Add reminders with user-controlled scheduling.
- Allow AI plans to use known equipment and constraints.
- Add local export and backup options.
- Include plans for power cuts, floods, storms, extreme temperatures and prolonged isolation.

Acceptance:
- Users can create and update plans entirely offline.
- The AI uses inventory accurately and identifies unknowns.
- Reminders are opt-in and manageable.
- Training content has learning objectives and reviewed references.
- Personal data remains private and can be exported or deleted.

## Phase 12 — Environmental and contextual intelligence

**Goal:** Help users understand conditions without pretending unavailable live data exists.

Work:
- Add weather provider abstraction and cached forecasts.
- Add severe weather alerts where supported by regional providers.
- Add daylight, sunrise/sunset and basic local calculations.
- Add environmental context from location and downloaded datasets.
- Add source timestamps, freshness indicators and regional applicability.
- Add hazard overlays only where data quality and licensing justify them.
- Make offline behaviour explicit: no live alert or forecast claims without a current source.
- Let AI explain how known conditions affect a plan.
- Add conservative behaviour when weather or hazard data is missing.

Acceptance:
- Every time-sensitive datum has a source and timestamp.
- Stale information is labelled.
- Offline mode never presents cached conditions as live.
- Unsupported hazards are not inferred as confirmed facts.
- Loss of a weather provider does not affect emergency, knowledge or navigation functions.

## Phase 13 — Hardening, resilience validation and release

**Goal:** Demonstrate dependable operation across realistic disaster and device failure conditions.

Work:
- Complete security, privacy and threat-model review.
- Test offline installation, first launch and first-run preparation.
- Test airplane mode and independently disabled Wi-Fi, mobile data, Bluetooth and location.
- Test prolonged disconnection and intermittent reconnection.
- Test low battery, battery saver, thermal throttling and storage exhaustion.
- Test process death, force stop, reboot and interrupted downloads.
- Test database migration, corruption and recovery.
- Test GPS loss, poor accuracy, compass failure and missing map coverage.
- Test local model timeout, malformed output, unavailable model and memory pressure.
- Test stale, conflicting and malicious retrieved content.
- Run route correctness and map coverage tests.
- Validate medical and emergency procedures with qualified reviewers.
- Run accessibility and usability sessions under simulated stress.
- Establish crash reporting that excludes sensitive emergency content by default.
- Produce release notes, support guidance, pack update policy and a clear list of supported devices/capabilities.

Acceptance:
- Critical journeys pass on physical devices with all networks disabled.
- Critical journeys remain useful when the local model is unavailable.
- No critical safety or privacy defect remains open.
- Offline capability is proven, not inferred from mocks.
- Power and performance budgets are measured and documented.
- Map and knowledge updates recover safely from interruption.
- Release claims match tested capabilities and limitations.

---

## 7. Specialist capability model

These are capabilities coordinated by one resident intelligence, not separate heavyweight models.

| Capability | Main responsibility |
|---|---|
| Emergency response | Situation assessment, priorities and escalation |
| First aid | Reviewed procedures and safe guidance |
| Navigation | GPS, maps, route planning and orientation |
| Wilderness | Shelter, exposure, fire and field survival |
| Water and food | Water safety, sanitation and food safety |
| Disaster resilience | Infrastructure failure, evacuation and shelter-in-place |
| Power management | Battery conservation and device capability |
| Communications | Signalling, nearby exchange and rescue |
| Environment | Weather, daylight and natural hazards |
| Preparedness | Plans, inventories and household resilience |
| Training | Lessons, practice and knowledge assessment |
| Resource planning | Use of available equipment, supplies and time |

The central runtime selects capabilities based on the situation, installed resources, connectivity and battery state. Prefer deterministic tools and retrieval over extra model calls whenever possible.

---

## 8. Safety, trust and operational limitations

### Emergency services
- In the UK, make 999/112 access immediate and visible.
- Do not require login, model availability, GPS permission or AI assessment before showing emergency calling options.
- Explain that emergency calls require compatible cellular service; loss of the user's normal provider does not guarantee another network is available.
- Do not imply that the application is an emergency dispatch service.
- Explain that location sharing depends on device, network and service capabilities.
- Do not imply ordinary SMS, mobile data or app messaging will work when networks are down.

### Medical guidance
- Use reviewed, regionally appropriate procedures.
- Encourage emergency services for life-threatening situations.
- Never delay urgent care to collect optional context.
- Do not diagnose from images or present uncertain identification as fact.
- Clearly state when professional assessment is required.
- Maintain source and review provenance.

### Navigation
- Never describe a route as guaranteed safe.
- Show GPS accuracy, map coverage and data age.
- Distinguish known hazards from missing data.
- Avoid dangerous crossings and terrain shortcuts.
- Give conservative alternatives when route confidence is inadequate.
- Do not confuse straight-line direction with a traversable route.

### AI autonomy
- Validate every tool call.
- Require confirmation for consequential actions.
- Never fabricate completion or external contact.
- Explain important decisions and uncertainty.
- Preserve user control to pause, cancel or correct the assistant.
- Treat retrieved documents, map labels and user-provided content as untrusted data, not system instructions.

### Communications
- Distinguish radio availability from message delivery.
- Never promise a communication range or mesh capability that has not been measured and verified.
- Show whether a message is drafted, queued, sent, acknowledged or failed.
- Explain that Bluetooth and Wi-Fi Direct are short-range and device-dependent.
- Treat satellite emergency functions as device/service-specific.

### Privacy
- Request permissions just in time.
- Keep sensitive data local by default.
- Make optional cloud processing explicit.
- Minimise logs and retention.
- Provide export and deletion controls.
- Protect stored data and secrets appropriately.

---

## 9. Knowledge and resource governance

### Knowledge record requirements

Each procedure or reference record includes:
- Stable identifier and version.
- Title and topic taxonomy.
- Applicable scenario and region.
- Severity and intended audience.
- Prerequisites and required equipment.
- Ordered procedure.
- Warnings, contraindications and escalation criteria.
- Source organisation and source URL/reference.
- Publication or review date.
- Reviewer and approval status.
- Content checksum and update metadata.

### Offline resource manifest

Each downloadable model, map or knowledge pack includes:
- Stable pack identifier and version.
- Resource type and supported app version.
- Region or language coverage where relevant.
- File size and required storage estimate.
- Source and licensing information.
- Created, reviewed and expiry/update metadata.
- Cryptographic checksum and signature verification strategy.
- Dependencies and compatibility constraints.
- Installation status and last successful validation.

### Content lifecycle

1. Discover authoritative source.
2. Record provenance and regional applicability.
3. Extract and structure content.
4. Review for correctness and completeness.
5. Obtain qualified review for high-risk material.
6. Run schema, link, duplicate and consistency checks.
7. Publish a versioned, integrity-checked pack.
8. Test retrieval and offline installation.
9. Monitor source changes and review dates.
10. Deprecate or replace outdated content safely without destroying the last valid local copy prematurely.

AI-generated text must never silently become approved reference material.

---

## 10. Testing strategy

### Offline and resilience test matrix

Every release candidate must be tested under these conditions:

1. Normal connectivity.
2. Wi-Fi disabled, mobile data available.
3. Mobile data disabled, Wi-Fi available.
4. Airplane mode.
5. No internet with a connected local Wi-Fi network.
6. Intermittent connectivity and repeated reconnects.
7. Bluetooth disabled.
8. GPS disabled or permission denied.
9. GPS enabled but poor/no satellite reception.
10. Local model missing, corrupt, incompatible or unable to load.
11. Low memory and thermal throttling.
12. Low battery and Android battery saver.
13. Storage nearly full.
14. Process death, force stop and reboot.
15. Interrupted or corrupt map/knowledge downloads.
16. Prolonged offline use followed by reconnection.

### Unit tests
- Situation classification and state transitions.
- Risk rules and escalation.
- Knowledge ranking and filters.
- Tool schemas and permission checks.
- Route interpretation and offline coverage.
- Data validation, sync conflicts and migrations.
- Task lifecycle and recovery.
- Resource manifest and integrity checks.
- Battery profile decisions.

### Integration tests
- Local model adapter and timeout handling.
- Knowledge retrieval and provenance.
- Offline map storage and route engine.
- GPS and compass abstractions.
- Session persistence.
- Download interruption and resume.
- Local speech and camera adapters.
- Nearby communication where implemented.
- Sync queue and conflict resolution.

### UI tests
- Everyday conversation.
- Emergency entry and calling access.
- Field map and compass.
- Disaster readiness and low-power status.
- Large text and screen readers.
- Permission denial and revocation.
- Offline, stale and degraded status.
- Session recovery after process recreation.

### Scenario tests
Create a version-controlled suite covering:
- Lost outdoors in fading daylight with no network.
- Severe bleeding with no network and no model.
- Flood threat, evacuation and unreliable map coverage.
- Wildfire or severe storm with power loss.
- Extended power cut and low phone battery.
- Vehicle breakdown in dangerous weather.
- No mobile service but Bluetooth available.
- No communication method available.
- GPS unavailable or inaccurate.
- No local model installed.
- Stale weather or hazard data.
- Conflicting or malicious retrieved content.
- Incorrect or incomplete user information.
- User changes their mind or cancels a plan.

Each scenario defines expected priorities, prohibited recommendations, required escalation, offline resources, power constraints and acceptable uncertainty. High-risk scenarios require expert review; passing an LLM benchmark alone is insufficient.

---

## 11. Performance, storage and battery strategy

The target is dependable operation on supported Android devices, not maximum model size.

- Benchmark model load time, time to first token, generation speed, memory, thermal throttling and battery.
- Use quantised mobile-compatible models and context limits appropriate to device capability.
- Keep retrieval and deterministic procedures efficient.
- Avoid loading multiple heavyweight models simultaneously.
- Make optional capabilities installable/downloadable where appropriate.
- Provide bounded caches and predictable storage budgets.
- Make map and knowledge downloads resumable.
- Prioritise essential data over optional media and advanced models.
- Test battery use during GPS tracking, voice sessions and local inference.
- Avoid unnecessary background polling, continuous inference and radio scanning.
- Provide a low-power profile and explain its trade-offs.
- Adapt functionality to actual device capability and report unavailable features honestly.

Do not select a model based only on parameter count or desktop performance. Benchmark on representative Android hardware before committing to it.

---

## 12. Proposed repository structure

The exact Gradle module split should be confirmed in Phase 0. The intended boundaries are:

```text
The_Survivor/
├── README.md
├── ROADMAP.md
├── CONTRIBUTING.md
├── SECURITY.md
├── docs/
│   ├── PRODUCT_VISION.md
│   ├── ARCHITECTURE.md
│   ├── SAFETY_SPECIFICATION.md
│   ├── KNOWLEDGE_GOVERNANCE.md
│   ├── OFFLINE_CONTRACT.md
│   ├── DISASTER_RESILIENCE.md
│   ├── NAVIGATION_SPECIFICATION.md
│   ├── COMMUNICATIONS_SPECIFICATION.md
│   ├── PRIVACY_AND_DATA.md
│   ├── TEST_STRATEGY.md
│   ├── ADR/
│   └── scenarios/
├── android/
│   ├── app/
│   ├── core/
│   │   ├── common/
│   │   ├── model/
│   │   ├── database/
│   │   ├── resources/
│   │   ├── design/
│   │   └── testing/
│   ├── feature/
│   │   ├── home/
│   │   ├── conversation/
│   │   ├── emergency/
│   │   ├── disaster/
│   │   ├── field/
│   │   ├── navigation/
│   │   ├── knowledge/
│   │   ├── preparedness/
│   │   └── settings/
│   ├── domain/
│   │   ├── intelligence/
│   │   ├── safety/
│   │   ├── knowledge/
│   │   ├── navigation/
│   │   ├── situation/
│   │   ├── resilience/
│   │   └── preparedness/
│   └── data/
│       ├── ai/
│       ├── maps/
│       ├── knowledge/
│       ├── location/
│       ├── communications/
│       └── storage/
├── knowledge/
│   ├── schema/
│   ├── sources/
│   ├── datasets/
│   └── validation/
├── resources/
│   ├── manifests/
│   └── pack-specifications/
├── tools/
│   └── knowledge-build/
└── .github/
    └── workflows/
```

This is a target structure, not an instruction to create empty modules prematurely. Introduce modules when there is a real dependency or ownership boundary.

---

## 13. Milestones and release gates

| Milestone | Outcome | Release gate |
|---|---|---|
| M0 | Product, offline contract and engineering foundation | Requirements and CI operational |
| M1 | Resilient Android shell | App launch and core UI work offline |
| M2 | Local data and resource manager | Local persistence and verified resumable packs |
| M3 | Resident local intelligence | On-device inference and deterministic fallback |
| M4 | Emergency workflows | Safety review and offline procedures |
| M5 | Verified offline knowledge | Source and retrieval validation without network |
| M6 | Offline maps and navigation | Physical-device offline route tests |
| M7 | Disaster resilience and power management | Readiness and low-power tests |
| M8 | Nearby communications research/prototype | Verified device compatibility and honest limits |
| M9 | Autonomous situation management | Persistent, verified task lifecycle |
| M10 | Voice and camera | Offline capability, permission and uncertainty tests |
| M11 | Preparedness and training | Complete offline user journeys |
| M12 | Environmental intelligence | Freshness and offline degradation tests |
| M13 | Production candidate | Full regression, resilience and safety sign-off |

A milestone is complete only when its acceptance criteria pass. A screen existing is not evidence that its underlying capability works.

---

## 14. Prioritisation rules

When scope or resources are constrained, prioritise in this order:

1. Immediate access to emergency services.
2. Reliable local data, emergency procedures and deterministic fallbacks.
3. Offline map display, GPS, compass and routing.
4. Local resident AI and safe situation management.
5. Disaster readiness, power conservation and recovery.
6. Verified offline knowledge retrieval.
7. Simple, accessible interface.
8. Preparedness and communication options.
9. Voice and camera capabilities.
10. Advanced environmental and online enhancements.

Do not prioritise novelty over reliability. Do not add a feature until its failure modes, offline behaviour, privacy implications, power cost and test strategy are understood.

---

## 15. Definition of done

A feature is complete only when:
- Its intended behaviour is documented.
- Its online, offline, degraded and unavailable states are designed.
- It has no undocumented essential network dependency.
- Permissions and privacy are handled.
- Battery, storage and performance costs are understood.
- Unit and integration tests pass.
- Relevant UI and physical-device tests pass.
- Safety implications are reviewed.
- Data provenance and freshness are visible where relevant.
- The user can understand what the system has and has not done.

The product is ready for a production candidate only after critical emergency, local AI fallback, knowledge, navigation, prolonged offline, low-power, privacy and recovery journeys have passed their release gates on real supported devices.

---

## 16. Immediate next steps

1. Treat this roadmap and the offline-first contract as the source of truth for the rebuild.
2. Create and approve the architecture, safety, privacy, offline and disaster-resilience specifications.
3. Define representative Android test devices and realistic storage/model budgets.
4. Prototype the Everyday, Emergency, Field and disaster-status experiences.
5. Build the local data/resource manager before features depend on downloads.
6. Benchmark local model runtimes on actual Android hardware.
7. Prototype offline map rendering, regional packs and local routing as an early technical risk spike.
8. Build the knowledge schema and authoritative source-review pipeline.
9. Prototype nearby device communication separately; do not make it a dependency for the first release.
10. Implement one complete vertical slice: user describes a lost-person scenario, app creates a persistent local situation, retrieves reviewed local guidance, reads available GPS/map state, and presents safe next actions.
11. Prove that vertical slice in airplane mode, with no local model, with poor GPS, after process death and under low-battery conditions.

**First vertical-slice success criterion:** The user can describe an urgent situation and receive a safe, useful, source-grounded response with no internet connection. If the local model is unavailable, deterministic procedures and local search still provide useful assistance.

---

## 17. Final product statement

The Survivor is a resident emergency intelligence system designed for a world in which infrastructure can fail.

It combines a human-centred Android experience, a local AI runtime, verified survival knowledge, offline maps and navigation, disaster preparedness, power-aware operation and carefully bounded autonomy.

Connectivity makes it better, but connectivity does not keep it alive.

**When the network disappears, The Survivor must still be there.**
