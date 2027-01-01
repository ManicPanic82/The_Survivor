# Power-profile verification - emulator (2027-01-01)

Follow-up to the CPH2307 physical matrix. The emulator cannot override battery
level (`dumpsys battery set level` / `cmd battery set level` are ignored by the
BlueStacks battery service), so the CRITICAL-under-20% branch is covered by
`PowerPolicyTest`; this pass exercised the saver and thermal triggers live.

- Device: BlueStacks Tiramisu64, SM-G998B profile, Android 13 / API 33,
  1920x1080 @ 320dpi, font scale 1.0, debug APK built from `main` at `d76ed57`
  plus this change (installed with `-r`, data preserved).
- Evidence: local temp directory `survivor-critical-power-2027-01-01/` (not committed).

## Defects found on device and fixed in this pass

1. **Stale power snapshot while the app stayed open.** `PowerProfileImpl` only
   refreshed on `ACTION_BATTERY_CHANGED`, so turning Battery Saver on or a
   thermal-status change did not update the Home banner until the app was
   restarted. Fixed by also refreshing on `ACTION_POWER_SAVE_MODE_CHANGED` and
   `PowerManager.addThermalStatusListener`.
2. **Misleading banner headline.** The Home banner always started with
   "Low battery", so Battery Saver at 100% or saver + thermal MODERATE read
   "Low battery - Critical: 100%". The headline is now cause-aware via pure
   `UiLabels.powerBannerTitle`: "Low battery" only when the level is below 30%;
   otherwise "Battery saver is on" or "Phone is hot". The shed sentence is
   unchanged and still derived only from `PowerPolicy.shedDescriptions`.

## Live results (no app restart between steps)

| State applied | Home banner (first line) | Result |
|---|---|---|
| Normal (100%, saver off, thermal NONE) | none | **PASS** |
| `cmd power set-mode 1` (saver on, 100%) | "Battery saver is on - Conserve: 100%" + "Sync paused, downloads paused, AI extras paused, map updates limited." | **PASS** - updated live |
| `cmd thermalservice override-status 2` (thermal MODERATE + saver) | "Phone is hot - Critical: 100% - battery saver on" + same shed sentence | **PASS** - updated live |
| `cmd thermalservice reset` | "Battery saver is on - Conserve: 100%" | **PASS** - updated live |
| `cmd power set-mode 0` | none | **PASS** - updated live |

The 999/112 call strip and bottom navigation stayed visible and usable in every
state. Device state restored afterwards: `low_power=0`, thermal status 0,
battery 100%, no app data changed.

## Tests added

- `PowerPolicyTest`: `moderate and above count as hot` (isThermalHot mapping).
- `UiLabelsTest`: `power banner title names the actual trigger` (low battery,
  low battery + saver, saver only, saver + thermal, unknown level).

## Still outstanding

The physical <20% battery run and sustained thermal stress remain open hardware
gaps; the emulator battery service does not allow forcing the level.
