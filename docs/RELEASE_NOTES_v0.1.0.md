# The Survivor v0.1.0 - release notes (pre-release)

Offline-first Android emergency/survival app. This is an **internal pre-release**:
guidance is SAMPLE and unreviewed, and the release APK is unsigned until an owner
signing key exists. Not for public distribution.

## What is in v0.1.0

- **Shell**: Compose app with a persistent 999/112 call strip (opens the dialler;
  Survivor never places the call), bottom navigation (Everyday / Emergency / Field
  / Disaster), guidance-first Home, Settings, Conversation, Preparedness.
- **Local data**: Room v3 (`situations.progress` for session resume), DataStore
  settings, backup export/import (JSON, SAF), integrity check.
- **Resources**: checksum-verified knowledge packs (bundled SAMPLE pack),
  SHA-256 atomic install, pack state UI.
- **Intelligence**: provider-neutral local model port with deterministic fallback;
  validated tool pipeline with safety-supervisor veto and provenance.
- **Emergency**: assessment-first flows (lost outdoors, bleeding, power cut),
  SAMPLE/source chips, step-by-step stepper, ACTIVE situation with process-death
  and reboot restore.
- **Field**: compass (sensor-backed), honest GPS state, bearing-only navigation
  (never a fabricated route), waypoints, nearby-message prototype (no radio).
- **Readiness/power/disaster**: capability snapshot, power profiles (CONSERVE at
  low battery / saver), disaster profile is manual only, calculated daylight,
  cached-only weather.
- **Preparedness**: checklists, inventory, plan notes, contacts, training lessons
  and an opt-in daily reminder.
- **Privacy**: local-only data, no account, no network requirement for core flows.

## Verification evidence (2026-12-13 .. 2026-12-16)

- JVM tests: 203 tests in 42 suites, 0 failures; lint 0 errors.
- Debug and release (unsigned) APKs build; 7 manifest permissions only.
- Instrumented Room migration tests (v1->v2, v2->v3) pass on-device.
- Emulator/BlueStacks and CPH2307 (Android 15) smoke passes: airplane mode,
  no model, no GPS provider, backup export, reboot restore, 2x font-scale pass.
- Lost-person acceptance script: all passes complete except physical reboot
  evidence recorded; see `docs/scenarios/lost-person-run-2026-12-13.md`.

## Known limitations (honest)

- All procedures are **SAMPLE_UNREVIEWED** until expert medical review; do not
  rely on them as authoritative.
- No on-device model, map/routing provider, speech engine or P2P radio is
  bundled - spikes S1-S5 are deferred pending device budgets and licences.
- Nearby messaging is a queued prototype; nothing is transmitted.
- Release APK is unsigned (owner keystore pending); LICENSE not decided (D10).
- Physical-device matrix is partial (real camera/mic/BT, thermal).
