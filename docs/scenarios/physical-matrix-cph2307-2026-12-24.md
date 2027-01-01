# Physical-device matrix - CPH2307 (2026-12-24)

Physical-hardware validation pass for the v0.1.0 release candidate. Screenshots
and UI hierarchy dumps were captured to a local temp directory
(`survivor-physical-matrix-2026-12-24/`) and are **not committed**; this file
records what each artifact showed.

- Device: CPH2307 (OnePlus 10 Pro), Android 15 / API 35, serial `4a970e69`,
  1080x2400 @ 480dpi with density override 540 (~360x800 dp), font scale 1.0.
- Build: debug APK from the working tree on `main` at `1d292ee` plus the
  low-battery plain-language copy fix (and, after the pass, the
  text-to-speech-unavailable copy fix); installed with `adb install -r` so
  existing data was preserved.
- Defaults on device: no AI model, bundled SAMPLE knowledge pack only, no map
  pack, battery saver ON at ~41-46% (USB charging), Bluetooth OFF, TTS default
  engine `com.google.android.tts`, location mode 3 (on).

## Results

| Area | Action | Result |
|---|---|---|
| Low battery | Open Home with battery saver ON at 41-46% (USB charging) | **PASS** - banner "Low battery - Conserve: 41% - battery saver on" and plain sentence "Sync paused, downloads paused, AI extras paused, map updates limited." No debug booleans shown (copy fix in this pass). Calling and current situation stay available. Follow-up 2027-01-01: cause-aware headline now says "Battery saver is on - Conserve: 41%" when battery is not below 30%; live refresh verified in [power-profile-emulator-2027-01-01.md](power-profile-emulator-2027-01-01.md) |
| GPS / location | Field -> Use my location -> rationale -> system permission "While using the app" | **PASS** - "Fix: +/-26 m - age 136s - network - Degraded accuracy"; accuracy, age and source shown, no invented position |
| Compass | Field with physical sensor | **PASS** - "358 deg North - Heading from device sensor - accuracy: High accuracy" (later 359 deg) |
| Bluetooth probe | Field nearby probe with `bluetooth_on=0` | **PASS** - "Bluetooth is turned off on this phone. Survivor does not turn it on or scan for devices." Bluetooth was not toggled |
| Capability check | Expand on Field | **PASS** - "5 of 7 ready - 2 not ready": AI model Not installed; Knowledge pack v0.1.0-sample verified; Offline maps No map pack installed; GPS Provider on / permission granted; Storage 106.4 GB free; Battery; Last self-test Completed |
| Nearby queue | Toggle "Include my last location" | **PASS** - "Will include: +/-26 m - age 136s"; "Save to queue (stays on this phone)"; "No nearby messages queued yet." |
| Conversation (deterministic) | Ask "keep warm" | **PASS** - SAMPLE/unreviewed reply, "Offline guidance - no AI model", source `keep-warm-and-signal@0.1.0 (Deterministic)` |
| Camera capture | Attach photo -> rationale -> system CAMERA permission -> camera panel -> Take photo | **PASS** - panel copy "Camera active - preview below. Photo stays on this phone." and cannot-identify/never-uploaded caption; card "[photo: photo-1798155524946.jpg - stored locally]" with thumbnail; app-private `files/photos/photo-1798155524946.jpg` 782,889 bytes mode `-rw-------`. "Remove photo chip" detached the chip, said "Photo saved on this phone: photo-...jpg", file retained by design. Photo was dark (low light); no identification claimed |
| Microphone / voice | Rationale -> RECORD_AUDIO grant -> listen with no speech | **PASS** - "Listening... speak now"; after ~5 s silence "No speech recognised - try again - type instead" (honest fallback, no crash; no speech was fed) |
| Text-to-speech | Toggle "Read replies aloud", send message | **PASS (no crash)** - reply rendered; `tts_default_synth=com.google.android.tts`. `speak` result was ignored in UI; fixed in this pass to show "Text-to-speech is not available on this device - the reply is shown above as text." on failure. The unavailable branch itself was not exercised on this device (a synth is installed) |
| Airplane mode | `cmd connectivity airplane-mode enable`; verified `airplane_mode_on=1`, active default network none | **PASS** - see offline rows below |
| Offline call strip | Observe sticky call strip and call-options dialog offline | **PASS** - strip "No signal - a call may not connect"; dialog adds "Try moving to higher ground or another location." and "You can also dial 112, which may work on a different network." Call buttons still only open the dialler |
| Offline Emergency | Open Emergency, scroll scenario tiles and active situation | **PASS** - Lost outdoors / Bleeding / Power cut tiles and active "Lost outdoors (Active)" with Pause/Close; no crash, no fabricated progress |
| Offline Conversation | Send "bleeding" in airplane mode | **PASS** - "SAMPLE - unreviewed guidance, not expert-verified", "Offline guidance - no AI model", "Based on stored local guidance for 'bleeding'", severe-bleeding steps (call 999/112 first), escalation line "Open Emergency - call 999 / 112 first if someone is in danger", source `severe-bleeding-escalation@0.1.0 (Deterministic)` |
| Offline Field | Open Field, refresh location, open capability check | **PASS** - saved snapshot shown as "age 842s - saved snapshot"; after "Use my location" the platform returned "Fix: +/-100 m - age 4s - network - Good accuracy" while airplane mode was on (recorded as reported by the platform, not invented). Compass still live from sensor; "No map pack installed"; capability check still "5 of 7 ready - 2 not ready" with last self-test Completed |
| Offline Settings | Open Settings and scroll | **PASS** - renders fully; "Model: not installed. Map pack: not installed."; packs storage 1322 bytes / 2048 MB budget; sample pack Active v0.1.0-sample, not signed (integrity checked only), integrity verified; backup policy copy intact |
| Offline Disaster | Open Disaster | **PASS** - readiness rows shown; "No disaster profile is active." after airplane mode, matching the copy that losing connectivity never switches a disaster profile on |
| Restore | `cmd connectivity airplane-mode disable` | **PASS** - `airplane_mode_on=0`, `wifi_on=1`, Wi-Fi CONNECTED, cellular IN_SERVICE; call strip returned to "Opens your phone dialler. Survivor does not place the call." |
| Thermal / battery | `dumpsys thermalservice`, `dumpsys battery` during pass | **PASS (passive, no stress)** - Thermal Status 0 (NONE), battery ~29.6 C, CPU cluster 67.4-78.3 C; battery saver ON at 51-52% while USB charging, no throttling or crash. A controlled <20% CRITICAL-battery run was not performed on hardware |
| 200% font scale | `settings put system font_scale 2.0`, Field screen, then restored to 1.0 | **PASS (spot check)** - nav labels wrap balanced two lines ("Every-day", "Emer-gency", "Disas-ter"), intro/action/call strip do not clip; deep-scroll at 2x remains covered by the emulator accessibility and finish-gate passes |

## Device settings restored

Checked at the end of the pass: `airplane_mode_on=0`, `wifi_on=1`,
`bluetooth_on=0`, `location_mode=3`, `font_scale=1.0`,
`screen_off_timeout=1800000`, `stay_on_while_plugged_in=0` (set back with
`svc power stayon false`). Battery saver remains the device's own setting.

## Remaining gaps after this pass

- **Physical reboot pass** on CPH2307 still needs the owner's lock-screen PIN;
  the emulator reboot pass is recorded in
  [lost-person-run-2026-12-13.md](lost-person-run-2026-12-13.md).
- **Controlled low-battery / thermal stress** below 20% and sustained CPU load
  were not run; `PowerPolicy` thresholds are unit-tested and the saver banner was
  observed live.
- **TTS-unavailable copy** was verified by build/JVM only; the physical device
  has a working default engine.
