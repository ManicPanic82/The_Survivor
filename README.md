# The Survivor

An offline-first Resident Emergency Intelligence system for Android.

> **Core promise:** When the network disappears, The Survivor does not disappear with it.

[ROADMAP.md](ROADMAP.md) is the source of truth for product direction, scope and sequencing.

## Status

A native-Android rebuild, merged on `main` through M0-M13 (PRs #1-#23). It is a **validated pre-release**: exercised on an Android 13 emulator (BlueStacks SM-G998B profile) and in part on a Nokia CPH2307 (Android 15), with a signed release APK. Nothing here is a shipped emergency, medical, navigation or communications service, and nothing should be relied on in a real emergency. Features are built against the offline-first contract in [ROADMAP.md §4](ROADMAP.md#4-non-negotiable-offline-first-contract); release gates still need the physical-device matrix, expert content review and licences (see [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) and [docs/SPIKES.md](docs/SPIKES.md)).

> **Disclaimer - read before relying on anything in this repository:** shipped guidance is **SAMPLE content: project-authored, unreviewed by qualified experts, and not approved medical/first-aid advice**. Validation so far is on an Android 13 emulator plus partial physical-device passes; the full physical-device matrix (camera, microphone, Bluetooth, thermal, GPS, reboot) is **not complete**. It is **not for real emergency reliance**. The Survivor does not replace emergency services (999/112), clinicians, trained rescuers or professional navigation judgement, and does not guarantee connectivity, location accuracy or message delivery.

### What exists now (current `main`, v0.1.0 pre-release)

- App shell (Home/Emergency/Field/Conversation/Disaster/Preparedness/Settings) with persistent Emergency call bar (ACTION_DIAL, never places calls).
- Room persistence (schema v4) + DataStore settings: situations, tasks, conversations, waypoints, contacts, preparedness; explicit migrations (1→2 nearby queue, 2→3 situation progress, 3→4 pack signature status), no destructive fallback.
- Deterministic guidance + SAMPLE knowledge pack (keyword search over stored rows; FTS deferred, spike S5); resident-intelligence ports with deterministic fallback (real model deferred, spike S1).
- Readiness self-test and power profiles; Field GPS/compass with straight-line bearing only (maps/routing provider deferred, spike S2).
- Preparedness checklists/inventory, training lessons, opt-in daily reminders, emergency contacts.
- CameraX local photo capture (stored on-device, never uploaded); platform speech adapters with honest availability (local speech engine deferred, spike S3).
- Nearby message protocol with a **durable** on-device queue (Room) - prototype only: no radio transport, nothing is sent anywhere (spike S4).
- Pack signing (D6b): ECDSA P-256 manifest signatures verified at install (VERIFIED / rejected INVALID / UNVERIFIED when unsigned); private key is kept outside the repository ([docs/PACK_SIGNING.md](docs/PACK_SIGNING.md)).
- Offline backup export/import (JSON file in `filesDir/exports`, share via OS, SAF import with fresh ids), startup database integrity check, minified **signed** release build (project release keystore outside the repo; cert SHA-256 `bac2040e8d873dddcfe4c86adb4d2b4506b1fcaad6819d2be62a5a8f52028dc0`).

## Build

Requires JDK 17 and Android SDK 36 (compile/target API 36, min API 29 — see [ADR-0001](docs/ADR/0001-bootstrap-versions.md)).

```powershell
cd android
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

## Documentation

| Document | Contents |
|---|---|
| [ROADMAP.md](ROADMAP.md) | Product vision, phases, milestones, gates (source of truth) |
| [docs/OFFLINE_CONTRACT.md](docs/OFFLINE_CONTRACT.md) | What must work locally, connectivity states, sync rules |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layering, frozen ports, trust boundaries |
| [docs/SAFETY_SPECIFICATION.md](docs/SAFETY_SPECIFICATION.md) | Safety rules, supervisor semantics, non-goals |
| [docs/PRIVACY_AND_DATA.md](docs/PRIVACY_AND_DATA.md) | Local-first data, permissions, logging exclusions |
| [docs/TEST_STRATEGY.md](docs/TEST_STRATEGY.md) | Offline test matrix, suites, physical-device gate |
| [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) | Phase/milestone tracker, decision log (D1-D12, Q0) |
| [docs/PACK_SIGNING.md](docs/PACK_SIGNING.md) | Pack-signing key generation, custody, signing and rotation (D6b) |
| [docs/SUPPORT_AND_PACK_POLICY.md](docs/SUPPORT_AND_PACK_POLICY.md) | Support guidance, pack update policy, supported devices/capabilities |
| [docs/RELEASE_NOTES_v0.1.0.md](docs/RELEASE_NOTES_v0.1.0.md) | v0.1.0 pre-release notes and verification evidence |
| [docs/EXPERT_REVIEW_PACKAGE.md](docs/EXPERT_REVIEW_PACKAGE.md) | Reviewer package for the SAMPLE procedures, questions and lessons |
| [docs/ADR/](docs/ADR/) | Architecture decision records |
| [docs/scenarios/lost-person.md](docs/scenarios/lost-person.md) | First vertical-slice acceptance script |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Branch/PR flow, definition of done |
| [SECURITY.md](SECURITY.md) | Threat summary, reporting |

## Licence

Proprietary - **all rights reserved** (decision D10, adopted 2026-12-17). No licence is granted and do not assume reuse or redistribution rights.

## Adopted defaults (owner delegated, 2026-12-17)

- Emergency numbers: UK-first — 999 primary, 112 secondary.
- `applicationId`: `com.manicpanic82.survivor`.
- Distribution: undecided (Google Play AAB vs sideload APK).
