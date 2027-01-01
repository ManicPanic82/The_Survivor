# The Survivor v0.1.0 - release notes (pre-release)

Offline-first Android emergency/survival app. This is an **internal pre-release**:
published guidance is SAMPLE and unreviewed by qualified experts, and the build is
not yet distributed. Not for public distribution or real emergency reliance.

## What is in v0.1.0

- **Shell**: Compose app with a persistent 999/112 call strip (opens the dialler;
  Survivor never places the call), bottom navigation (Everyday / Emergency / Field
  / Disaster), guidance-first Home, Settings, Conversation, Preparedness.
  Emergency Console graphite theme following system light/dark; plain-language
  copy; accessible at 2x font scale and 360dp width.
- **Local data**: Room v4 (`situations.progress` for session resume; durable
  nearby queue; pack signature status), explicit migrations 1->2, 2->3, 3->4 (no
  destructive fallback), DataStore settings, backup export/import (JSON, SAF),
  startup integrity check.
- **Resources**: signed knowledge packs (ECDSA P-256 manifest signatures,
  VERIFIED / rejected INVALID / UNVERIFIED-unsigned), bundled SAMPLE pack
  verified at first install, pack state UI. See `docs/PACK_SIGNING.md`.
- **Intelligence**: provider-neutral local model port with deterministic fallback;
  validated tool pipeline with safety-supervisor veto and provenance.
- **Emergency**: assessment-first flows (lost outdoors, bleeding, power cut),
  SAMPLE/source chips, step-by-step stepper, ACTIVE situation with process-death
  restore and persisted answer progress.
- **Field**: compass (sensor-backed), honest GPS state with accuracy and age,
  bearing-only navigation (never a fabricated route), waypoints, nearby-message
  queue prototype (no radio; nothing is sent).
- **Readiness/power/disaster**: capability snapshot, power profiles (CONSERVE at
  low battery / saver, CRITICAL below 20%), disaster profile is manual only,
  calculated daylight, cached-only weather (never shown as live).
- **Preparedness**: checklists, inventory, plan notes, contacts (dialler only),
  training lessons and an opt-in daily reminder.
- **Privacy**: local-only data, no account, no telemetry or crash reporting in
  v0.1.0, no network requirement for core flows. 7 declared permissions, no
  Bluetooth/scan/connect.

## Verification evidence (2026-12-13 .. 2026-12-24)

- JVM tests: **259 tests in 49 suites, 0 failures**; lint 0 errors.
- `testDebugUnitTest lintDebug assembleDebug assembleRelease` green.
- **Signed release APK**: minified `app-release.apk` (4.48 MB), V2 signer cert
  SHA-256 `bac2040e8d873dddcfe4c86adb4d2b4506b1fcaad6819d2be62a5a8f52028dc0`,
  verified with `apksigner verify --print-certs`.
- Instrumented Room migration tests (v1->v2, v2->v3, v3->v4) pass on-device
  (BlueStacks SM-G998B, Android 13 / API 33).
- Emulator/BlueStacks smoke passes: airplane mode, no model, no GPS provider,
  backup export, process death/force stop, low battery, 2x font scale, 360dp
  width. CPH2307 (Android 15): first vertical-slice passes, process-death
  resume, low battery, close; and the physical matrix pass 2026-12-24 (real
  GPS/compass/Bluetooth probe, camera, microphone, TTS, airplane-mode
  call-strip/Emergency/Conversation/Field/Settings/Disaster, passive thermal,
  200% font scale) - see `docs/scenarios/physical-matrix-cph2307-2026-12-24.md`.
- **UI finish gate: PASS** (round 3, 2026-12-24) across the six main screens
  (Home, Emergency, Procedure, Field, Nearby, Settings) at 1x and 360dp@200%.
- Power profile: saver and thermal-status changes now refresh the Home banner
  live; the banner headline names the real trigger (low battery, battery saver,
  or hot phone + saver) - verified on emulator 2027-01-01
  (`docs/scenarios/power-profile-emulator-2027-01-01.md`).
- Lost-person acceptance script: see `docs/scenarios/lost-person-run-2026-12-13.md`
  - the physical reboot pass still needs the owner's lock-screen PIN.

## Known limitations (honest)

- All procedures are **SAMPLE_UNREVIEWED** until expert medical/emergency review;
  do not rely on them as authoritative (reviewer package:
  `docs/EXPERT_REVIEW_PACKAGE.md`).
- No on-device model, map/routing provider, speech engine or P2P radio is
  bundled - spikes S1-S5 are deferred pending D9 device budgets and licences.
- Nearby messaging is a queued prototype; nothing is transmitted.
- Weather is a cached-only snapshot; there is no live weather provider.
- Crash reporting is deliberately absent in v0.1.0 (D12).
- Physical-device matrix gaps: the lost-person reboot pass on hardware needs the
  owner's lock-screen PIN, and a controlled <20% battery / sustained thermal
  stress run has not been performed (PowerPolicy thresholds are unit-tested;
  saver banner and passive thermal were observed on CPH2307).
- Distribution channel (Google Play AAB vs sideload APK) is undecided; the
  release keystore and pack-signing private key are owner-held outside the repo
  and must be backed up.

Support guidance, pack update policy and the supported-devices/capabilities list
are in [SUPPORT_AND_PACK_POLICY.md](SUPPORT_AND_PACK_POLICY.md).
