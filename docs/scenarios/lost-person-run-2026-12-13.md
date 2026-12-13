# Lost-person acceptance run (2026-12-13)

Results for the §16 script in [lost-person.md](lost-person.md). Screenshots and
hierarchy dumps were captured to a local temp evidence directory
(`survivor-slice-lost/`) and are **not committed** (binary artifacts); this file
records what each artifact showed.

- Device: CPH2307 (OnePlus 10 Pro), Android 15 / API 35, 1080x2400, density override 540.
- Build: debug APK from the working tree at the start of the run (before fixes #3/#4/#5).
- Setup: airplane mode ON, no AI model installed, GPS provider OFF (permission already
  granted), no map pack, battery saver ON, battery ~45-48%.

| # | Script step | Result |
|---|---|---|
| 1 | Launch in airplane mode; call bar usable immediately | **PASS** - `01-home-airplane.png` |
| 2 | Call bar -> call-options sheet, dismiss without dialling | **PASS** - `02-call-dialog.png` |
| 3 | Emergency "Lost outdoors", answer prompts, Situation row before advice | **PASS** - `Active situation: Lost outdoors (ACTIVE)` visible after the first answer |
| 4 | Procedure renders one step at a time, SAMPLE/source chips, "Step n of N", no auto-advance | **PASS** - `15-procedure.png`, `Step 1 of 6`, SAMPLE + source chips |
| 5 | Location request denied/timeout -> honest accuracy/age or no-fix, manual alternative | **PASS** - provider off shows an explicit no-fix state; no invented position |
| 6 | Route/direction request -> refuse to fabricate geometry (no map pack) | **PASS** - bearing-only path, no route geometry |
| 7 | Kill process mid-situation, relaunch, ACTIVE situation restored with progress intact | **PARTIAL** - situation restored; the questionnaire restarted at Question 1. Fixed in #4 (rotation-safe) and #5 (Room-backed progress); re-verified on emulator: Q3 of 4 resumed after `force-stop` |
| 8 | Reboot, relaunch, situation restored | **NOT RUN** - requires the phone's lock-screen PIN (owner action) |
| 9 | Low-battery pass (nonessential work shed, calling/current step still available) | **NOT RUN** - battery saver was on during the run, but no separate low-battery pass was executed |
| 10 | Close situation explicitly, history retained | **NOT RUN** - the run ended after step 6/7 due to the device dropping off USB |

Notes from the run:

- The OPlus memory guard killed the app once while switching from another app
  (`OsenseKillAction ... trigger mem guard`), and the display auto-rotated
  (ROTATION_0 <-> ROTATION_90), recreating the Activity. Both are device
  behaviours that exposed real app bugs (fixed in #3/#4).
- Driving the device purely over adb was unreliable (process kills, rotation),
  so some results were read from `uiautomator` hierarchy dumps instead of taps.

## Physical re-run on current main (later pass, same day)

- Device: CPH2307, Android 15 / API 35. Build: debug APK from `main` at `68c5a29`
  (includes #3/#4/#5). Installed with data preserved, so this also exercised the
  **real-data Room v2 -> v3 migration** (no crash, no data loss observed).
- Setup: airplane ON, no model, GPS provider OFF, no map pack, battery 38-39 %,
  Battery Saver off at start.

| # | Step | Result |
|---|---|---|
| 1 | Launch, no `FATAL EXCEPTION`, call bar visible | **PASS** |
| 3 | Lost outdoors: ACTIVE situation; answers Q1/Q2 | **PASS** |
| 7 | `am force-stop` then relaunch: Emergency resumed at **Question 3 of 4** with the ACTIVE situation | **PASS** - `room`-backed `progress` restored (this was the gap) |
| 4 | Remaining answers -> procedure "Step 1 of 6", SAMPLE + source chips | **PASS** |
| 9 | Low-battery: Battery Saver ON -> step and 999/112 bar still available (saver restored OFF afterwards) | **PASS** (nonessential shedding is covered by `PowerPolicy` unit tests, not re-verified visually) |
| 10 | Close situation -> "Active situation" block removed | **PASS** (history row retained in DB; direct DB inspection not possible - no `sqlite3` on device) |
| 8 | Reboot pass | **NOT RUN** - needs the owner's lock-screen PIN |

Device notes: the OPlus memory guard can kill the app when switching apps
(environment, not an app crash); auto-rotate recreates the Activity (state now
preserved). Airplane mode and Battery Saver were restored after the run.

Remaining to complete the script: the reboot pass, with the owner's PIN.
