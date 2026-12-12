# The Survivor — Product & Engineering Roadmap

> **Product:** The Survivor  
> **Repository:** `ManicPanic82/The_Survivor`  
> **Product direction:** Resident Emergency Intelligence  
> **Platform:** Native Android  
> **Minimum Android:** Android 10 / API 29  
> **Status:** Greenfield rebuild  
> **Roadmap version:** 1.0  
> **Date:** 2026-12-12

---

## 1. Vision

The Survivor is an AI-first, offline-capable emergency and survival companion that lives on a person's Android phone.

It is not a conventional survival encyclopedia with a chatbot bolted on. It is a resident intelligence system that helps a person understand a situation, make safer decisions, learn practical skills, prepare for emergencies and navigate towards safety.

The user should be able to describe what they need in ordinary language, speak hands-free, share a photograph or ask for help using their location. The system should coordinate the appropriate capabilities without requiring the user to understand its internal architecture.

**Core promise:** Tell The Survivor what is happening. It helps work out what matters, explains the safest practical next steps and uses the phone's available capabilities to help.

### Product principles

1. **Human safety first.** Immediate danger and access to emergency services take priority over conversation, features or AI engagement.
2. **AI-first, not AI-only.** AI coordinates the experience, while deterministic procedures, verified reference material and conventional software handle safety-critical functions.
3. **Offline-first.** Essential emergency guidance, downloaded maps, GPS positioning, compass and supported offline routing must remain useful without mobile data.
4. **One resident intelligence.** One coherent assistant coordinates specialist capabilities. Do not expose a collection of disconnected bots.
5. **Simple under pressure.** The interface must minimise decisions, reading burden and interaction steps during an emergency.
6. **Evidence before confidence.** High-risk advice must be grounded in reviewed sources, communicate uncertainty and avoid invented facts.
7. **Autonomy with boundaries.** The AI may plan and perform permitted low-risk actions, but must request confirmation for consequential actions and never imply an action occurred when it did not.
8. **Graceful degradation.** If the model, network, GPS, map data or a device capability fails, the app must explain the limitation and preserve useful alternatives.
9. **Privacy by design.** Location, health-related emergency details, images and personal preparedness data require careful local storage, explicit permissions and transparent controls.
10. **Test the real thing.** Offline operation, emergency workflows, navigation and safety behaviour must be tested on physical devices, not just mocked screens.

---

## 2. Product outcomes

The finished product should provide three operating states through one application:

### Everyday
A conversational survival companion for learning, planning, preparedness and general questions.

### Emergency
A focused, low-distraction interface for urgent assessment, immediate actions, emergency calling, location sharing assistance and safety navigation.

### Field
A practical outdoor interface for maps, compass, GPS, route tracking, waypoints, weather information and hands-free interaction.

These are modes of the same product, sharing the same resident intelligence, knowledge, user context and navigation services.

### Primary user journeys

- “I'm lost and it's getting dark.” The system assesses immediate risks, gathers only essential missing information, provides practical next steps and helps evaluate safe rescue or exit options.
- “Someone is badly injured.” The system immediately advises contacting emergency services where appropriate, then presents relevant, evidence-based first-aid guidance without delaying urgent care.
- “Find a safe route to a populated place.” The system checks location and available map coverage, identifies candidate destinations, evaluates route constraints and clearly explains the selected route and uncertainty.
- “Help me prepare for a 72-hour power cut.” The system builds a household-specific plan, inventory and actionable checklist.
- “What is this plant?” The system may provide identification assistance but must never treat an uncertain visual identification as proof that a plant or fungus is safe to eat.
- “Teach me how to navigate with a compass.” The system provides a progressive lesson and practical exercises.

---

## 3. Scope and non-goals

### In scope

- Native Android application and accessible user experience.
- Resident AI orchestration and local model integration.
- Optional online assistance when available and explicitly configured.
- Structured, versioned survival knowledge base.
- Offline retrieval and essential reference procedures.
- GPS, compass, offline map packs, routing and route recording.
- Emergency workflows and direct access to emergency calling.
- Voice, camera and contextual device information.
- Preparedness plans, inventories and training.
- Privacy, security, observability and extensive scenario testing.

### Explicit non-goals

- Replacing emergency services, clinicians, trained rescuers or professional navigation judgement.
- Diagnosing medical conditions from photographs.
- Guaranteeing safe identification of wild plants, fungi, water or food.
- Automatically contacting emergency services or personal contacts without a supported, user-authorised mechanism.
- Claiming live awareness of hazards, closures or weather when offline or when data is stale.
- Building a heavyweight multi-model system that overwhelms phone memory, battery or thermal limits.
- Requiring an internet connection for essential emergency reference and core offline navigation.

---

## 4. Architecture

The Android interface must remain separate from the intelligence and domain services. UI screens should not contain survival reasoning, routing policy, knowledge retrieval or model-specific logic.

### Logical architecture

```text
Android UI
  Everyday | Emergency | Field
       |
Application / Presentation Layer
  Conversation | Session | Navigation | Preparedness
       |
Resident Intelligence Runtime
  Situation Manager
  Intent & Context Interpreter
  Risk / Safety Supervisor
  Planner & Task Coordinator
  Specialist Capability Router
  Memory & Session Manager
  Action Executor
  Verification & Provenance
       |
Domain Services
  Knowledge | Navigation | Location | Weather
  Voice | Camera | Contacts | Preparedness
       |
Infrastructure
  Local Model Runtime | Optional Cloud Adapter
  SQLite / Search Index | Map Storage
  Android APIs | Network / Data Providers
```

### Architectural requirements

- Use clear interfaces between UI, domain logic, AI orchestration and infrastructure.
- Use Kotlin coroutines and structured concurrency.
- Use a unidirectional UI state model and observable state flows.
- Persist active sessions and recover them after process death.
- Make long-running work cancellable and resumable where appropriate.
- Keep model providers replaceable behind a stable inference interface.
- Keep map and routing providers replaceable behind stable domain interfaces.
- Treat AI-generated tool arguments as untrusted input and validate every action.
- Require explicit permission and user confirmation for consequential operations.
- Record action provenance and outcomes without logging unnecessary sensitive content.
- Provide deterministic fallbacks for critical flows.

### Suggested Android foundation

- Kotlin and Jetpack Compose.
- Navigation Compose with a small, deliberate route structure.
- Room for structured local persistence.
- DataStore for settings and lightweight preferences.
- WorkManager for deferrable downloads, indexing and maintenance.
- Foreground services only for legitimate, user-visible ongoing tasks, respecting Android background-execution restrictions.
- Android location APIs with clear permission and accuracy handling.
- CameraX for image capture.
- Android audio APIs and replaceable speech-to-text / text-to-speech adapters.
- Dependency injection and modular Gradle structure.
- Automated unit, integration, UI and instrumentation tests.

Do not lock the project to a specific AI, map, routing or speech vendor until a measured technical spike demonstrates that it meets offline, licensing, device compatibility, performance and maintenance requirements.

---

## 5. Delivery roadmap

Phases are ordered by dependency and risk, not by visual appeal. Each phase must have a demonstrable outcome and acceptance criteria.

## Phase 0 — Product definition and engineering controls

**Goal:** Establish a reliable foundation before implementation expands.

Work:
- Define product requirements and user journeys.
- Create architecture decision records for major technology choices.
- Define supported device and Android API targets.
- Establish module boundaries and dependency rules.
- Define coding standards, branch strategy and pull-request checks.
- Add CI for build, lint, unit tests and dependency checks.
- Establish test fixtures and scenario-driven acceptance tests.
- Define privacy, threat modelling and data-retention requirements.
- Create a risk register covering medical, navigation, offline and AI failure modes.

Acceptance:
- A clean repository builds reproducibly.
- CI runs on every pull request.
- Architecture boundaries and decisions are documented.
- High-risk user journeys have written acceptance criteria.
- No model or provider dependency is embedded directly into UI code.

## Phase 1 — Android foundation and new experience

**Goal:** Deliver the new simple interface and a robust application shell.

Work:
- Create the native Android project and module structure.
- Establish theme, typography, spacing, accessibility and responsive layouts.
- Build the Everyday home screen around one primary conversation.
- Add simple Emergency and Field entry points.
- Build conversation history and session persistence.
- Add a clear status area for location, connectivity, offline readiness and model availability.
- Create reusable message, instruction, warning, source and action components.
- Add onboarding that requests permissions only when needed.
- Add settings for privacy, offline downloads, accessibility and AI behaviour.

Acceptance:
- Users can start and resume conversations.
- The app remains usable on minimum supported Android.
- No unnecessary setup is required to ask a question.
- UI state survives process recreation.
- Emergency access is always easy to find.
- Accessibility checks cover contrast, touch targets, screen readers and text scaling.

## Phase 2 — Resident intelligence foundation

**Goal:** Build the central intelligence runtime independently of the UI.

Work:
- Define a provider-neutral model interface.
- Integrate a small, mobile-compatible local inference path.
- Add optional online inference behind a separate adapter and explicit policy.
- Implement conversation context and bounded memory.
- Implement intent and situation classification.
- Implement structured tool/function definitions.
- Build a capability registry and specialist routing.
- Add planning, task state and execution lifecycle.
- Add cancellation, timeout, retry and recovery behaviour.
- Add provenance for model output, retrieved knowledge and tool results.
- Implement safe fallback responses when inference is unavailable.

Acceptance:
- The same resident runtime can be used by chat, voice and emergency workflows.
- Model provider changes do not require UI or domain rewrites.
- Tool inputs are schema-validated and permission-checked.
- Sessions recover after process death.
- Model failure never blocks deterministic emergency reference or emergency calling.
- Performance, memory, thermal behaviour and battery consumption are measured on representative phones.

## Phase 3 — Safety supervisor and emergency workflows

**Goal:** Make urgent use predictable, safe and usable under stress.

Work:
- Design an explicit emergency session state machine.
- Implement immediate danger and emergency-services escalation pathways.
- Keep emergency calling available without waiting for AI.
- Create structured first-aid and incident procedures from reviewed sources.
- Add concise, one-step-at-a-time instruction presentation.
- Ask only essential clarifying questions during urgent situations.
- Add injury, exposure, environmental and mobility risk assessment workflows.
- Add clear uncertainty, contraindication and escalation language.
- Implement confirmation before consequential actions.
- Add emergency session history and safe session closure.
- Test interruptions, low battery, loss of signal, app process death and model failure.

Acceptance:
- A user can reach emergency calling immediately.
- No AI assessment delays an emergency call.
- Critical procedures remain available offline.
- Emergency instructions are reviewed and versioned.
- The interface prioritises immediate action and avoids long unstructured responses.
- The system never claims to have called, shared or alerted someone without verified completion.
- High-risk scenario tests meet agreed safety review criteria.

## Phase 4 — Verified survival knowledge engine

**Goal:** Give the resident AI a substantial, searchable and offline survival reference.

Knowledge domains:
1. First aid and medical emergencies.
2. Wilderness and bushcraft.
3. Shelter, warmth, fire and exposure.
4. Water collection, treatment and sanitation.
5. Food safety, storage and emergency cooking.
6. Navigation, orientation and lost-person procedures.
7. Weather and natural disasters.
8. Urban emergencies and infrastructure failure.
9. Vehicle, road and transport incidents.
10. Coastal, marine, mountain, winter and extreme-heat survival.
11. Off-grid living and resource management.
12. Communications, signalling and rescue.
13. Equipment, repairs and emergency kits.
14. Family, children, older people, disability and pets in emergencies.
15. Preparedness, training and recovery.

Work:
- Define a structured knowledge schema.
- Store source, authoring organisation, region, review date and version.
- Record severity, prerequisites, contraindications, warnings and confidence.
- Create a source review and approval workflow.
- Prioritise authoritative UK sources, including NHS, Resuscitation Council UK, UK government and emergency-service guidance, alongside appropriate international authorities.
- Separate reviewed procedures from general explanatory content.
- Implement local full-text and semantic retrieval where device resources permit.
- Add citations and source provenance to relevant answers.
- Add regional variants and update packs.
- Build dataset validation, duplicate detection and stale-content checks.
- Create expert review gates for high-risk medical and survival material.

Acceptance:
- Essential reference content is accessible offline.
- Every high-risk procedure has a traceable source and review status.
- Stale or regionally inappropriate guidance is not silently presented as current.
- Retrieval tests measure relevance, source correctness and dangerous false matches.
- The model cannot silently rewrite approved procedures.

## Phase 5 — Map, GPS and navigation

**Goal:** Deliver a real navigation system, not a map image with a location marker.

Work:
- Evaluate map data, SDKs, offline licensing and redistribution terms.
- Define downloadable regional map packs.
- Implement GPS position, accuracy, bearing and movement state.
- Add map styles appropriate to field and urban use.
- Add topographic and elevation support where data is available.
- Implement local route graph storage and offline route calculation.
- Add walking route profiles and route constraints.
- Add compass calibration and bearing tools.
- Add waypoints, saved places, breadcrumbs and route recording.
- Add route import/export using suitable open formats.
- Add route progress, rerouting and retracing.
- Add emergency destination discovery from available map data.
- Integrate route planning with the resident AI through typed navigation tools.
- Clearly distinguish live, cached, downloaded and unavailable data.
- Add route warnings and conservative handling of rivers, cliffs, floodwater, restricted access and other hazards where supported by reliable data.
- Provide a clearly labelled straight-line bearing fallback when routing data is missing.

Acceptance:
- GPS and compass remain useful without mobile data.
- Downloaded regions can be viewed and routed offline.
- The app clearly shows map coverage and data freshness.
- Route results include distance, estimated effort, elevation and limitations where data supports them.
- The AI can request routes and explain results but cannot invent route geometry.
- Navigation failures never create false claims of safety.
- Physical-device tests cover urban, rural, woodland and poor-GPS conditions.

## Phase 6 — Autonomous situation and task management

**Goal:** Turn the assistant into a context-aware companion that can coordinate multi-step help.

Work:
- Build a persistent situation model.
- Represent objectives, constraints, people, injuries, resources, location and environmental context.
- Add task planning and progress tracking.
- Add specialist capability workflows for medical guidance, navigation, shelter, water, food, communications and preparedness.
- Implement plan revision when new facts arrive.
- Ask for confirmation when information is uncertain or action is consequential.
- Add user-visible task state: proposed, in progress, completed, failed or unverified.
- Add resumable field and emergency sessions.
- Add explicit handover and session closure.
- Implement context expiration and privacy controls.

Acceptance:
- Multi-step tasks persist across screens and app restarts.
- New information updates the plan instead of creating contradictory parallel advice.
- The AI distinguishes recommendations from completed actions.
- The user can inspect, correct, pause or stop a plan.
- The system does not run hidden high-impact actions.

## Phase 7 — Voice and camera intelligence

**Goal:** Make the app practical when typing is difficult or the user needs to show the AI something.

Work:
- Add push-to-talk and optional hands-free voice workflows.
- Add speech-to-text and text-to-speech adapters.
- Evaluate offline speech options and their storage/performance costs.
- Add CameraX capture and image attachment.
- Add image understanding through supported local or optional online capability.
- Build safe image workflows for equipment, terrain, signs, maps, visible hazards and first-aid context.
- Add explicit uncertainty and escalation for medical and biological identification.
- Add accessible controls and clear recording/camera indicators.
- Support low-bandwidth and interrupted uploads without losing the session.

Acceptance:
- Users can speak a question and receive spoken or visual guidance.
- Camera use is explicit and visible.
- The app does not claim certainty from ambiguous images.
- Essential text-based operation remains available when voice or image models are unavailable.
- Voice and camera workflows respect privacy and permission revocation.

## Phase 8 — Preparedness, inventory and training

**Goal:** Make The Survivor useful long before an emergency occurs.

Work:
- Add household, vehicle, workplace and expedition profiles.
- Add supplies and equipment inventory.
- Track quantities, expiry dates and maintenance.
- Generate tailored emergency plans and checklists.
- Support water, food, medication and accessibility requirements as user-managed private data.
- Add evacuation and communication plans.
- Add trip planning and check-in plans.
- Add progressive survival lessons and practical exercises.
- Add reminders with user-controlled scheduling.
- Allow AI plans to use known equipment and constraints.
- Add export and backup options.

Acceptance:
- Users can create and update preparedness plans.
- The AI uses inventory data accurately and identifies unknowns.
- Reminders are opt-in and manageable.
- Training content has clear learning objectives and reviewed references.
- Personal data remains private and can be exported or deleted.

## Phase 9 — Environmental and contextual intelligence

**Goal:** Help users understand relevant conditions without pretending to have unavailable live data.

Work:
- Add weather provider abstraction and cached forecasts.
- Add severe weather alerts where supported by regional providers.
- Add daylight and sunrise/sunset calculations.
- Add environmental context from location and downloaded datasets.
- Add freshness indicators and source timestamps.
- Add hazard overlays only where data quality and licensing justify them.
- Add offline degradation behaviour.
- Let the AI explain how conditions affect a plan.

Acceptance:
- Every time-sensitive environmental datum has a source and timestamp.
- Stale information is labelled.
- Offline mode never presents cached conditions as live.
- Unsupported hazards are not inferred as confirmed facts.

## Phase 10 — Hardening, validation and release

**Goal:** Demonstrate that the application is dependable across supported devices and realistic conditions.

Work:
- Complete security and privacy review.
- Test local database migration and corruption recovery.
- Test offline installation, first launch and map/knowledge downloads.
- Test low-storage and low-battery behaviour.
- Test process death, reboot and interrupted downloads.
- Test GPS loss, poor accuracy and sensor failure.
- Test model timeout, malformed output and memory pressure.
- Run adversarial tests against dangerous AI instructions and prompt injection in retrieved content.
- Validate medical and emergency procedures with suitably qualified reviewers.
- Run route correctness and map coverage tests.
- Run accessibility and usability sessions.
- Establish crash reporting that excludes sensitive emergency content by default.
- Produce release notes, support guidance and an update policy.

Acceptance:
- All critical user journeys pass on physical devices.
- No critical safety or privacy defect remains open.
- Offline capability is verified in airplane mode.
- App performance and battery budgets are measured and documented.
- Knowledge and map update mechanisms recover safely from interruption.
- Release claims match tested capabilities and known limitations.

---

## 6. Specialist capability model

These are capabilities coordinated by the resident intelligence, not separate heavyweight models.

| Capability | Main responsibility |
|---|---|
| Emergency response | Situation assessment, priorities and escalation |
| First aid | Reviewed first-aid procedures and safe guidance |
| Navigation | GPS, maps, route planning and orientation |
| Wilderness | Shelter, exposure, fire and field survival |
| Water and food | Water safety, sanitation and food safety |
| Environment | Weather, daylight and natural hazards |
| Communications | Signalling, emergency communication and rescue |
| Preparedness | Plans, inventories and household resilience |
| Training | Lessons, practice and knowledge assessment |
| Resource planning | Use of available equipment and supplies |

The central runtime selects the necessary capabilities based on the situation. Prefer deterministic tools and retrieval over extra model calls whenever possible.

---

## 7. Safety and trust requirements

Safety is a product-wide requirement, not a final polish phase.

### Emergency services
- In the UK, make 999/112 access immediate and visible.
- Do not require login, model availability, GPS permission or AI assessment before showing emergency calling options.
- Do not imply that the application is an emergency dispatch service.
- Explain that location sharing with emergency services depends on device, network and service capabilities.

### Medical guidance
- Use reviewed, regionally appropriate procedures.
- Encourage emergency services for life-threatening situations.
- Never delay urgent care to collect optional context.
- Do not diagnose from images or present uncertain identification as fact.
- Clearly state when professional assessment is required.
- Maintain source and review provenance.

### Navigation
- Never describe a route as guaranteed safe.
- Show GPS accuracy and map coverage.
- Distinguish known hazards from missing data.
- Avoid recommending dangerous crossings or terrain shortcuts.
- Give conservative alternatives when route confidence is inadequate.
- Do not confuse straight-line direction with a traversable route.

### AI autonomy
- Validate every tool call.
- Require confirmation for consequential actions.
- Never fabricate completion or external contact.
- Provide an explanation of important decisions.
- Preserve user control to pause, cancel or correct the assistant.
- Treat retrieved documents, map labels and user-provided content as untrusted data, not system instructions.

### Privacy
- Request permissions just in time.
- Keep sensitive data local by default where practical.
- Make optional cloud processing explicit.
- Minimise logs and retention.
- Provide export and deletion controls.
- Protect stored data and secrets appropriately.

---

## 8. Offline capability contract

Offline must be tested as a first-class operating condition.

| Capability | Offline expectation |
|---|---|
| Emergency calling | Use Android dialler where cellular service is available |
| GPS | Device positioning can work without internet |
| Compass | Works when device sensor is available |
| Downloaded maps | Fully viewable offline |
| Offline routing | Works within downloaded routing coverage |
| Survival knowledge | Essential reviewed content available offline |
| Local AI | Available when compatible model is installed and device resources permit |
| Conversation | Local sessions and history available |
| Voice | Offline only where an offline speech engine is installed |
| Camera | Capture works; advanced interpretation depends on installed model capability |
| Weather | Cached data only, clearly timestamped |
| Live alerts | Unavailable without a suitable connection |

The application must display a truthful capability status. “Offline ready” should be based on actual installed knowledge, map coverage and model availability, not a generic green indicator.

---

## 9. Data and knowledge governance

### Knowledge record requirements

Each procedure or reference record should include:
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

### Content lifecycle

1. Discover authoritative source.
2. Record provenance and regional applicability.
3. Extract and structure content.
4. Review for correctness and completeness.
5. Obtain qualified review for high-risk material.
6. Run schema, link, duplicate and consistency checks.
7. Publish a versioned knowledge pack.
8. Test retrieval and offline installation.
9. Monitor for source changes and review dates.
10. Deprecate or replace outdated content safely.

AI-generated text must never silently become approved reference material.

---

## 10. Testing strategy

### Unit tests
- Situation classification and state transitions.
- Risk rules and escalation logic.
- Knowledge ranking and filters.
- Tool schemas and permission checks.
- Route result interpretation.
- Data validation and migrations.
- Task lifecycle and recovery.

### Integration tests
- Model adapter and timeout handling.
- Knowledge retrieval and provenance.
- Offline map storage and route engine.
- GPS and compass abstractions.
- Session persistence.
- Download interruption and resume.
- Voice and camera adapters.

### UI tests
- Everyday conversation.
- Emergency entry and calling access.
- Field map and compass.
- Large text and screen readers.
- Permission denial and revocation.
- Offline and degraded status.
- Session recovery after process recreation.

### Scenario tests
Create a version-controlled scenario suite covering:
- Lost outdoors in fading daylight.
- Cold exposure and possible hypothermia.
- Heat illness.
- Severe bleeding.
- Burns and choking.
- Flood threat and evacuation.
- Vehicle breakdown in dangerous weather.
- No mobile data and downloaded maps.
- GPS unavailable or inaccurate.
- No local model installed.
- Conflicting or malicious retrieved content.
- Incorrect or incomplete user information.
- User changes their mind or cancels a plan.

For each scenario, define expected priorities, prohibited recommendations, required escalation and acceptable uncertainty. High-risk scenarios require expert review; passing a language-model benchmark alone is not sufficient.

---

## 11. Performance and device strategy

The target is dependable operation on supported Android devices, not maximum model size.

- Benchmark model load time, time to first token, generation speed, memory and thermal throttling.
- Use quantised mobile-compatible models and context limits appropriate to device capability.
- Keep retrieval and deterministic procedures efficient.
- Avoid loading multiple heavyweight models simultaneously.
- Make optional capabilities installable or downloadable when appropriate.
- Use bounded caches and predictable storage limits.
- Make map and knowledge downloads resumable.
- Test battery use during GPS tracking and voice sessions.
- Adapt functionality to actual device capability and report unavailable features honestly.

Do not select a model based only on parameter count or desktop performance. Benchmark on representative Android hardware before committing to it.

---

## 12. Proposed repository structure

The exact Gradle module split should be confirmed in Phase 0, but the intended boundaries are:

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
│   ├── NAVIGATION_SPECIFICATION.md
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
│   │   ├── network/
│   │   ├── design/
│   │   └── testing/
│   ├── feature/
│   │   ├── home/
│   │   ├── conversation/
│   │   ├── emergency/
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
│   │   └── preparedness/
│   └── data/
│       ├── ai/
│       ├── maps/
│       ├── knowledge/
│       ├── location/
│       └── storage/
├── knowledge/
│   ├── schema/
│   ├── sources/
│   ├── datasets/
│   └── validation/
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
| M0 | Requirements and engineering foundation | Build and CI operational |
| M1 | New Android shell and interface | Core UI and session tests pass |
| M2 | Resident intelligence foundation | Local inference and safe tool execution |
| M3 | Emergency workflows | Safety review and offline procedures |
| M4 | Verified knowledge engine | Source and retrieval validation |
| M5 | Offline map and navigation | Physical-device offline route tests |
| M6 | Autonomous situation management | Persistent, verified task lifecycle |
| M7 | Voice and camera | Permission, privacy and uncertainty tests |
| M8 | Preparedness and training | Complete user journeys |
| M9 | Environmental intelligence | Freshness and offline degradation tests |
| M10 | Production candidate | Full regression and safety sign-off |

A milestone is complete only when its acceptance criteria pass. A screen existing is not evidence that its underlying capability works.

---

## 14. Prioritisation rules

When scope or resources are constrained, prioritise in this order:

1. Immediate access to emergency services.
2. Accurate, reviewed and offline emergency procedures.
3. Reliable GPS, map display and offline navigation.
4. Safe resident intelligence and situation management.
5. Essential offline knowledge retrieval.
6. Simple, accessible interface.
7. Voice and camera capabilities.
8. Preparedness, training and advanced environmental features.

Do not prioritise novelty over reliability. Do not add a feature until its failure modes, offline behaviour, privacy implications and test strategy are understood.

---

## 15. Definition of done

The Survivor is not ready for a real-world release merely because it builds or a demonstration looks convincing.

A feature is complete only when:
- Its intended behaviour is documented.
- Its failure and offline states are designed.
- Permissions and privacy are handled.
- Unit and integration tests pass.
- Relevant UI and physical-device tests pass.
- Safety implications are reviewed.
- Data provenance and freshness are visible where relevant.
- Performance is measured on supported devices.
- The user can understand what the system has and has not done.

The product is ready for a production candidate only after the critical emergency, knowledge, navigation, offline, privacy and recovery journeys have passed their release gates.

---

## 16. Immediate next steps

1. Establish the Android project and CI foundation.
2. Write and approve the architecture, safety, privacy and offline specifications.
3. Prototype the new Everyday, Emergency and Field experiences.
4. Build the resident intelligence interfaces before selecting a final model.
5. Prototype offline map rendering, map-pack storage and routing as an early technical risk spike.
6. Build the knowledge schema and source-review pipeline.
7. Implement one complete vertical slice: a user describes a lost-person scenario, the app creates a persistent situation, retrieves reviewed guidance, reads available location and map state, and presents safe next actions.
8. Test that vertical slice with no internet, no model and degraded GPS to prove graceful fallback.

**First vertical-slice success criterion:** The user can describe an urgent situation in ordinary language and receive a safe, useful, source-grounded response that remains available when the network or AI model is unavailable.

---

## 17. Final product statement

The Survivor is a resident emergency intelligence system, not a survival chatbot.

It combines a human-centred Android experience, verified survival knowledge, autonomous task coordination, offline-capable navigation and carefully bounded AI.

Its purpose is to help people prepare, understand their circumstances, make safer decisions and find their way towards help.

**The human should not need to understand the system. They should only need to tell it what they need.**
