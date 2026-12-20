# Security

## Threat summary

The Survivor stores sensitive local data — emergency plans, situations, location history, health-related context entered by the user — and must remain trustworthy when infrastructure fails. The Phase-0 threat model (ROADMAP §6, Phase 0) covers four classes against local data:

- **Loss** — process death, reboot, battery exhaustion or storage pressure destroying an active situation or user-created records.
- **Corruption** — interrupted downloads, database damage or schema errors producing wrong or unreadable guidance.
- **Tampering** — altered, malicious or stale content packs, map data or retrieved documents steering the user or the resident intelligence.
- **Disclosure** — sensitive content (locations, medical free text, conversations, pack contents) leaking through logs, crash reports, sync or backups.

Mitigations are specified in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (trust boundaries TB-1–TB-6), [docs/OFFLINE_CONTRACT.md](docs/OFFLINE_CONTRACT.md) (local-authoritative data, integrity-checked packs) and [docs/PRIVACY_AND_DATA.md](docs/PRIVACY_AND_DATA.md).

## Content-free observability

Operational logging, if it ever leaves the device, is content-free by design: opaque IDs, tool/pack/record versions and outcomes, verification results, queue depths, battery transitions. Conversation text, transcripts, precise location, medical free text and knowledge-pack contents are excluded always (see ADR-0009, Status: Proposed).

## Resource-pack integrity

Downloadable packs (models, knowledge, maps) are staged, checksum-verified and only then atomically activated; a corrupt or incompatible pack is quarantined and never served. **Pack signing (D6b, delegated 2026-12-20):** manifests carry an optional ECDSA P-256 (`SHA256withECDSA`) signature over a fixed canonical form of identity, content digest, region, minimum app version and size. The installer verifies it against one project-controlled public key embedded in the app: a valid signature records `VERIFIED`, an invalid one is rejected as `INVALID` and never activated, and an unsigned pack keeps the legacy `UNVERIFIED` checksum-only path. Custody, backup and rotation of the private key (kept outside the repository) are in [docs/PACK_SIGNING.md](docs/PACK_SIGNING.md). Signing does not protect against a modified APK (the trusted key ships inside it) and offline devices cannot check revocation.

## Backup files and integrity check (Stage 6)

A backup export is **plain JSON containing sensitive user records** — situations, conversation messages, emergency contacts and waypoint coordinates (location snapshots, photos and queued nearby messages are excluded by construction). Treat exported files like the records themselves: sharing or copying them out of the app is a disclosure decision, and imports should only come from files you produced or trust. At startup the app runs an asynchronous SQLite `PRAGMA quick_check`; a corrupt result only banners on Home advising an immediate backup export — it never blocks emergency calling or any emergency path, and an inconclusive check is shown as unknown, not healthy.

## Reporting a vulnerability

Report privately — do not open a public issue for security problems:

- Preferred: GitHub Private Vulnerability Reporting on this repository.
- Alternatively, contact the repository owner via GitHub (@ManicPanic82).

> TODO(owner): publish a dedicated security contact address.

Please include affected version/commit, reproduction steps and impact. Expect an acknowledgement within a reasonable timeframe; there is no SLA yet.

## Scope note

The Survivor is not an emergency dispatch service and does not replace 999/112, clinicians or trained rescuers (see [docs/SAFETY_SPECIFICATION.md](docs/SAFETY_SPECIFICATION.md)).
