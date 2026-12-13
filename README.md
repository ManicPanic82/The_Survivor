# The Survivor

An offline-first Resident Emergency Intelligence system for Android.

> **Core promise:** When the network disappears, The Survivor does not disappear with it.

[ROADMAP.md](ROADMAP.md) is the source of truth for product direction, scope and sequencing.

## Status

**Greenfield.** This repository is a new native-Android rebuild at HEAD `d7ee83f` (ROADMAP only at clone time). No shipped capability exists yet, and nothing in this repository should be described as a working emergency, medical, navigation or communications service. Features are built incrementally against the offline-first contract in [ROADMAP.md §4](ROADMAP.md#4-non-negotiable-offline-first-contract) and are only claimed when their release gate has passed on physical devices.

The Survivor does not replace emergency services, clinicians, trained rescuers or professional navigation judgement, and does not guarantee connectivity.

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
| [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) | Phase/milestone tracker, decision log (D1–D12, Q0) |
| [docs/ADR/](docs/ADR/) | Architecture decision records |
| [docs/scenarios/lost-person.md](docs/scenarios/lost-person.md) | First vertical-slice acceptance script |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Branch/PR flow, definition of done |
| [SECURITY.md](SECURITY.md) | Threat summary, reporting |

## Licence

Undecided (decision D10). **All rights reserved** until a licence is chosen and recorded. Do not assume reuse or redistribution rights.

## Provisional Phase-0 defaults (pending owner confirmation, 2026-12-13)

- Emergency numbers: UK-first — 999 primary, 112 secondary.
- `applicationId`: `com.manicpanic82.survivor`.
- Distribution: undecided (Google Play AAB vs sideload APK).
