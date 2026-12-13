# Offline Contract

Operationalises ROADMAP §4. This contract governs every phase, module, feature and release. It is an architectural acceptance requirement, not a later enhancement.

## 1. Essential local capability (§4.1)

The following must work without internet, mobile data, cloud services or remote APIs, provided the required resources were installed beforehand:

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

## 2. Connectivity states (§4.2)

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

A network-loss signal may prompt a readiness/status panel. It must not automatically make dangerous assumptions or activate disruptive behaviour. Connectivity loss alone does not prove a disaster is occurring.

## 3. Local-authoritative sync (§4.3)

- Local data is authoritative for immediate operation.
- Cloud synchronisation, if enabled, is optional and must never be required to read or update local records.
- Queue eligible sync operations locally and resume them safely when connectivity returns.
- Use idempotent sync operations, conflict handling and explicit timestamps.
- Never overwrite newer local emergency information with stale remote data.
- Clearly distinguish locally stored, synchronised, cached, expired and unavailable information.
- Downloads must be resumable, integrity-checked and safe against partial installation.
- Provide user-visible controls for storage use, download priority and deletion of optional packs.

Conflict policy details are **OPEN** — see ADR-0006 (docs/ADR/0002-0010-index.md).

## 4. Honest readiness (§4.4)

The app must not display a generic "offline ready" indicator. Readiness is calculated per-resource from actual resources and tests, including:

- Local model installed, loadable and compatible.
- Essential knowledge pack present and valid.
- Required regional map and routing data present.
- GPS and compass capability status.
- Offline voice capability, if installed.
- Available storage and battery.
- Last successful offline self-test.
- Content and map-pack versions/freshness.

`UNKNOWN` is a first-class readiness state. Each readiness row shows concrete detail (version, verified date, fix accuracy, free storage) and a fix action where one exists.
