# Privacy and Data (starter)

Starter from ROADMAP §8 (privacy) and Phase 0 risk registers. Policy details tracked in ADR-0009 (Status: Proposed).

## Local-first data

- Sensitive location, health-related emergency details, images, preparedness data, situations and conversation history remain **local by default**.
- Local data is authoritative; any sync is optional, user-enabled and never required to read or update records (see OFFLINE_CONTRACT.md §3).
- Optional cloud processing is explicit and consent-based; there is no hidden network dependency in startup, auth or emergency paths.
- Data classes stored on device: situations/tasks, sessions/messages (with provenance), waypoints/location snapshots, emergency contacts, preparedness items, settings (DataStore, preferences only).

## Just-in-time permissions

Permissions are requested just in time, at the point of need, with an in-app rationale shown before the system dialog. Denial degrades gracefully (manual waypoint, labelled-stale last-known fix, text path) — never a dead end.

| Permission | When | Notes |
|---|---|---|
| Location (fine/coarse) | User taps "use my location" (Field / snapshot) | No background location in M0–M2 (own ADR later) |
| `POST_NOTIFICATIONS` (API 33+) | Before download-completion / readiness notices | Denial → in-app status only |
| `INTERNET` + `ACCESS_NETWORK_STATE` | M2, with the pack downloader only | Never required by startup/emergency paths; CI-checked |
| Foreground service + type perms | Only when a service exists (M2 expedited download, M6 tracking) | API 34+ type rules; never started from boot/background in M0–M2 |
| Camera / mic | **Not declared** until M10 spikes | — |
| `CALL_PHONE` | **Never** | `ACTION_DIAL` `tel:999`/`tel:112` instead |
| Battery-optimisation exemption, exact alarms | **Never** in M0–M2 | Contradicts power strategy (§11) |

## Content-free logging exclusions

Two disjoint classes, never mixed:

- **May leave device only if reporting is explicitly adopted (ADR-0009)**: content-free operational events — opaque IDs, tool id/version + outcome, record/pack IDs + versions, verification outcomes, degraded flags, cancellation counts, battery transitions, restore success, sync queue depth.
- **On-device provenance only**: ids/versions/checksums/reviewer refs/supervisor decisions proving where guidance came from.

**Excluded always**: prompt and conversation text, transcripts, precise location, medical free text, pack contents, images. Crash reporting (if adopted, opt-in) must scrub the same classes; currently **no crash reporting in M0–M2** (decision D12).

## Export / backup — OPEN items

- [ ] Export format and scope (user-owned tables only; never packs/models) — ADR-0009.
- [ ] Backup encryption and key custody for situation + location history — ADR-0009 / ADR-0004.
- [ ] Retention, deletion controls and account-free data wipe.
- [ ] Downgrade/rollback path (Room is forward-only; JSON export re-import is the v1 candidate).
- [ ] Payload classification list for any future sync (ADR-0006).

Until these close, exports must not be described as backed up, and no cloud backup may be implied.
