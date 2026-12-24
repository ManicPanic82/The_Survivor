# Support guidance, pack update policy and supported capabilities

Status: **v0.1.0 pre-release (2026-12-24)**. This document covers the Phase 13
deliverables "release notes, support guidance, pack update policy and a clear list
of supported devices/capabilities". Release notes live in
[RELEASE_NOTES_v0.1.0.md](RELEASE_NOTES_v0.1.0.md); release gates and open items
live in [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md).

## What The Survivor is - and is not

- It is an offline-first Android companion that shows **SAMPLE** emergency
  guidance, local checklists, compass/GPS helpers and a nearby-message queue.
- It is **not** an emergency dispatch service, a medical device, a navigator with
  maps, or a messaging app. It does not place calls, send messages, share your
  location or upload anything.
- **All procedures are SAMPLE content: project-authored and not reviewed by
  qualified medical or emergency experts.** Do not rely on them as authoritative.
  Call 999 (or 112) first in a real emergency; the call strip only opens your
  phone's dialler.
- Emergency calls need compatible cellular service. The app never claims a call
  or message will connect.

## Supported devices and software

| Item | Supported in v0.1.0 |
|---|---|
| Android version | API 29 (Android 10) to API 36; compile/target SDK 36 |
| Form factor | Phone, portrait, 360dp width and up (D7); tablets/foldables later |
| Locale | UK English (en-GB) only (D4); UK emergency numbers 999 primary, 112 secondary (D1) |
| Network | Not required for guidance, checklists, compass, GPS, backup or queueing; no live weather, no map downloads |
| Declared permissions | `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `CAMERA` (optional feature), `RECORD_AUDIO` (optional feature), `POST_NOTIFICATIONS`. No Bluetooth/scan/connect permission. |
| Release artefact | Signed, minified APK (`android/app/build/outputs/apk/release/app-release.apk`); distribution channel (Play AAB vs sideload) still undecided |

Validated so far: BlueStacks emulator profile SM-G998B, Android 13 (API 33),
1920x1080 @ 320dpi, including 360dp at 200% font scale; instrumented Room
migrations v1→v2, v2→v3 and v3→v4 passed there. Physical Nokia CPH2307 (Android 15)
was used for the first vertical-slice passes but the remaining physical
camera/microphone/Bluetooth/thermal/GPS matrix and the lost-person reboot pass
(needs the owner's lock-screen PIN) are **not yet done**. See
`docs/scenarios/lost-person-run-2026-12-13.md`.

## Capability matrix (honest)

| Capability | v0.1.0 state |
|---|---|
| Emergency call strip | Always visible, never disabled; opens the dialler only |
| Guidance / assessment | Deterministic, offline, SAMPLE-watermarked |
| Resident model | Deterministic/no-model fallback only; real on-device engine deferred to spike S1 |
| Knowledge search | Keyword scoring over stored rows; FTS deferred to spike S5 |
| Maps / routing | No map pack; compass + straight-line bearing only, never a fabricated route (spike S2) |
| GPS / location | Platform `LocationManager`; shows accuracy and age or an explicit no-fix state |
| Compass | Device sensor when present; honest "unavailable" otherwise |
| Nearby messages | Durable on-device queue prototype; nothing is sent (radio transport deferred, spike S4) |
| Voice / camera | CameraX local photo capture (stays on this phone); platform speech adapters with honest availability (local speech engine deferred, spike S3) |
| Weather / environment | Calculated daylight offline; cached-only weather snapshot, never shown as live |
| Preparedness / training | Checklists, inventory, plan, contacts (dialler only), lessons and opt-in daily reminder |
| Backup | Local JSON export/import through the system picker; contains sensitive data |
| Crash reporting | None in v0.1.0 (D12) - no telemetry of any kind leaves the device |

## Support guidance

1. **Emergency first.** If anyone is in immediate danger, use the 999/112 strip
   or your phone's dialler. If the strip shows no connection, the app still
   opens the dialler; emergency calls may work on another network if one is
   available, but this is never guaranteed.
2. **SAMPLE badges are not decoration.** Any card marked SAMPLE is unreviewed
   content. Treat it as general orientation, not expert advice.
3. **Where data lives.** Everything is on this phone: a Room database in app
   storage, preferences in DataStore, exported backups in the app's private
   `exports` folder, photos in the app's private `photos` folder. Nothing is
   uploaded. Clearing app storage or uninstalling deletes it - export a backup
   first if you need a copy.
4. **Backup/restore.** Settings → Backup/Export writes a JSON file through the
   system share sheet; import reads a JSON file through the system picker and
   re-ids records so it merges rather than overwrites.
5. **Reporting a problem.** Use the issue template in the repository
   (`CONTRIBUTING.md`); never include real location, medical details or personal
   data from a device. Security issues follow [SECURITY.md](../SECURITY.md).
6. **Known limits to tell users.** No map display, no routing, no radio
   messaging, no on-device speech engine, no reviewed procedures, no crash
   telemetry. These are listed in the release notes.

## Pack update policy

- **Bundled only in v0.1.0 (D6).** The app ships one bundled SAMPLE pack and
  verifies it at install; there are no automatic downloads of large packs.
- **Every update is a new version.** A pack is identified by `id@version`; the
  installer validates the manifest, the payload size and the SHA-256 digest
  before activating anything, and checks the version against the installed
  record.
- **Signing (D6b, see [PACK_SIGNING.md](PACK_SIGNING.md)).**
  - Manifests carry an ECDSA P-256 / SHA-256 signature over the canonical
    `survivor-pack-manifest/v1` bytes, verified against the project public key
    embedded in `TrustedPackKeys`.
  - `VERIFIED`: installs and records VERIFIED - the normal state for the bundled
    pack and for any future signed pack.
  - `INVALID`: rejected outright; the record is marked CORRUPT/INVALID and
    nothing is activated. A bad signature is never a warning.
  - `UNVERIFIED` (no signature): installs as before but is clearly labelled as
    not signed; this exists only so legacy unsigned packs can be inspected
    locally, never as a distribution path.
- **Interrupted updates.** Download/install is atomic temp-file + rename with a
  digest check, so a kill mid-install leaves the previous pack state intact.
- **Key rotation.** Generate a new P-256 pair with `tools/pack-signing`, add the
  new public key to `TrustedPackKeys` and ship it in an app update before signing
  packs with it; keep the old key until every supported app version trusts the
  new one. Full runbook in [PACK_SIGNING.md](PACK_SIGNING.md).
- **Content review gate.** A pack stops being SAMPLE only when every record has
  a reviewer identity, `reviewDate` and a 64-hex content checksum; until then the
  SAMPLE watermark stays on screen in every language register.
- **Custody.** The pack-signing private key and the Android release keystore are
  kept outside this repository (gitignored); they are owner-held and must be
  backed up outside the repo. Losing the pack key blocks signing new packs until
  a rotation ships; losing the release keystore blocks in-place APK updates.
