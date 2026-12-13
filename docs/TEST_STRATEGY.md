# Test Strategy

Summary of ROADMAP §10. Exact suite layout grows per milestone; the rules here are fixed from Phase 0.

## 16-condition offline matrix (§10)

Every release candidate must be tested under:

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

## Suites

- **Unit (JVM)** — situation classification/state transitions, risk rules & escalation, knowledge ranking/filters, tool schemas & permission checks, route interpretation & coverage, validation/sync-conflict/migration logic, task lifecycle & recovery, manifest/integrity checks, battery-profile decisions, readiness calculation, offline-architecture checks.
- **Integration** — local-model adapter & timeouts, knowledge retrieval & provenance, offline map storage & routing, GPS/compass abstractions, session persistence, download interruption/resume (fault injection), local speech/camera adapters, nearby comms (when built), sync queue & conflicts.
- **UI / instrumented** — Everyday conversation, Emergency entry & calling access (≤1 tap to call sheet), Field map & compass, disaster readiness & low-power status, large text & screen readers, permission denial/revocation, offline/stale/degraded status, session recovery after process recreation.
- **Scenario** — version-controlled scripts (see `docs/scenarios/`), each defining expected priorities, prohibited recommendations, required escalation, offline resources, power constraints and acceptable uncertainty. Starting set: lost outdoors in fading daylight with no network; severe bleeding with no network and no model; flood threat/evacuation; storm with power loss; extended power cut & low battery; vehicle breakdown in dangerous weather; local-only comms ceiling; no comms method; GPS unavailable/inaccurate; no local model; stale weather/hazard data; conflicting or malicious retrieved content; incomplete user information; user changes mind/cancels.

## Physical-device gate rule

**Mocks never substitute for the physical pass at a gate** (§10/§15). Offline resilience is proven, not inferred: critical journeys pass on real supported devices with radios disabled before any public capability claim. M0–M2/slice run the milestone subset (airplane launch, no-model fallback, poor/no GPS, process death/reboot, low battery, storage pressure, TalkBack/large-text); Phase 13 (M13) runs the full 16-condition matrix. Device-lab procurement delay never waives a gate.

## CI checks

On every pull request and push to `main` (`.github/workflows/android.yml`):

1. Secrets guard — `git ls-files` must never list `local.properties`, keystores or `*.jks`.
2. Offline-architecture starter check — AndroidManifest must never declare `CALL_PHONE` (grep; extended as the real architecture checks land).
3. `gradlew clean assembleDebug testDebugUnitTest lintDebug` on JDK 17.

Post-M2: instrumented smoke on emulator. Any `libs.versions.toml` change requires the dependency-audit fields in CONTRIBUTING.md. Offline-architecture violations fail CI even if feature tests pass.
