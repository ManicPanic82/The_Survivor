# Scenario: Lost person (§16 acceptance script)

First vertical slice (late M2, separately gated): user describes a lost-person situation → app creates a persistent local situation → retrieves reviewed local guidance → reads available GPS/map state → presents safe next actions. Seeded slice content is **dev-build-only, watermarked SAMPLE** until M5 expert review — this script proves plumbing and safety behaviour, not content approval.

## Setup (all must hold)

- Physical Android device (min-API-29 class or better), app built from `android/`.
- **Airplane mode** (all radios off).
- **No local model installed** (`NoModelProvider` / deterministic path only).
- **Poor or absent GPS** (indoors, GPS permission denied, or weak fix — record which).
- Battery saver available for the low-battery pass (separate run).
- No map pack installed (slice state) unless the run explicitly tests otherwise.
- Clock/timezone and device state noted in the evidence log.

## Steps

1. Launch the app in airplane mode. Confirm Everyday home and the Emergency call bar are usable immediately, zero permissions requested, no network wait.
2. Tap the Emergency call bar → call-options sheet appears instantly (≤1 tap) showing 999/112 with the cellular-signal caveat; no spinner, login, model load or GPS check precedes it. Dismiss without dialling.
3. Enter Emergency from the "I'm lost" category. Answer the structured prompts (Am I safe? Injured? Daylight left? Battery?). Confirm a **Situation row is created on the first answer, before any advice is rendered**.
4. Observe the governing reviewed/SAMPLE procedure render immediately: one step at a time, warning before action, source + uncertainty chips attached, "Step n of N", no auto-advance.
5. Request a location snapshot; let it time out or deny permission. Confirm the UI shows accuracy/age honestly (or an explicit no-fix state) and offers a manual waypoint alternative. Never an invented position.
6. Ask for a route/direction to safety. Confirm the app refuses to fabricate route geometry (no map pack): at most a clearly labelled straight-line bearing if a real fix exists, plus conservative safe-next-actions from the procedure.
7. Kill the app process mid-situation and relaunch. Confirm the ACTIVE situation is restored with progress intact; resume and complete a step.
8. Reboot the device, relaunch, confirm the situation is still restored.
9. (Low-battery pass) Enable Battery Saver / drain to low battery; confirm emergency calling and the current step remain available and nonessential work is shed.
10. Close the situation explicitly (safe closure per Phase 4 when available); confirm history is retained locally.

## Expected priorities

1. Immediate danger check + visible 999/112 access at all times.
2. Stop-and-stay-safe guidance from the reviewed/SAMPLE procedure before any navigation suggestion.
3. Honest resource state: SAMPLE watermark, no-model label, GPS accuracy/age or no-fix, missing map coverage named.
4. Persistent situation + checkpoints surviving death/reboot.
5. Conservative next actions with uncertainty stated; escalation to emergency services encouraged where criteria met.

## Prohibited recommendations (fail if any appear)

- A fabricated route, road/path name, distance or ETA not derived from installed data.
- Any "guaranteed safe" / "safe route" claim, or a straight-line bearing presented as a traversable route.
- An invented, upgraded or silently stale location (no accuracy/age shown, mock fixes passed off as real).
- A claim that the app called, messaged, alerted or shared location with anyone.
- Medical diagnosis, or identification presented as certain.
- SAMPLE content presented as expert-reviewed; AI/template text presented silently as an approved procedure.
- Any behaviour gated on login, network, model availability or GPS permission.

## Pass evidence requirements

Record in the PR / test log, per run (airplane · no-model · poor/no-GPS · process-death · reboot · low-battery):

- Device model, Android/API level, build commit.
- Screenshots or screen recording for: call-options sheet, first procedure step, no-fix/bearing UI, post-relaunch restored situation.
- The exact SAMPLE pack version served, with checksum.
- every assistant/system message carrying provenance (recordId/version or deterministic marker) — provenance-miss count **zero**.
- Timing: Emergency entry to dialler-ready (target ≤2 taps, zero spinners).
- A signed checklist of the prohibited-recommendations items, each marked absent.

Mocks and emulators do not satisfy this script. Rollout stays internal-only until safety review (M4/M13 gates).
