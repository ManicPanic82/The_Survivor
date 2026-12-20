# Expert review package — SAMPLE emergency and survival content

Status: **SAMPLE_UNREVIEWED** · Version reviewed: `0.1.0` records (app `0.1.0`) · Region: UK
Prepared: 2026-12-20 · Reviewer: _not yet assigned_

---

## 1. Purpose

This document collects, verbatim, every piece of emergency/survival guidance the app currently
shows, so a qualified medical/first-aid expert can review it without reading any code.

- **All content here is placeholder.** Every record has review status `SAMPLE_UNREVIEWED` and is
  labelled as sample/unverified in the app. None of it is fit for reliance until an expert signs it
  off.
- **The app never diagnoses.** The content makes no diagnosis claims, and the project's safety
  specification forbids diagnosis (including from photographs) and requires emergency services to
  be encouraged for life-threatening situations (see `docs/SAFETY_SPECIFICATION.md`).
- **What we ask of the reviewer:** for each procedure, **approve**, **approve with changes**, or
  **reject**, with comments. The checklists in §6 provide the fields.

Nothing in this document has been reworded, summarised or added to. Steps, warnings and
contraindications are copied exactly from the source (including the source's own punctuation and
dashes).

---

## 2. Content inventory

| # | Id | Title | Domain | Severity | Review status |
|---|----|-------|--------|----------|---------------|
| 1 | `lost-outdoors-stop-and-call` | Lost outdoors — stop and call for help | navigation | HIGH | SAMPLE_UNREVIEWED |
| 2 | `keep-warm-and-signal` | Keep warm and signal for rescue | shelter | MODERATE | SAMPLE_UNREVIEWED |
| 3 | `severe-bleeding-escalation` | Severe bleeding — call emergency services first | first-aid | CRITICAL | SAMPLE_UNREVIEWED |
| 4 | `bleeding-pressure-to-wound` | Pressure on a wound — general steps first-aid | first-aid | CRITICAL | SAMPLE_UNREVIEWED |
| 5 | `power-cut-checklist` | Power cut — household checklist | resilience | MODERATE | SAMPLE_UNREVIEWED |

Where the content appears:

- **Emergency screen** (guided flow): category *Lost outdoors* → record 1 (after the 4 assessment
  questions in §4); *Bleeding* → record 4 (with a "Call 999 / 112 first" banner shown **before** any
  step); *Power cut* → record 5.
- **Training lessons** (§5) point at records 1, 2 and 5.
- All records are also seeded into the on-device knowledge base and can be reached through search.
- Record 3 is referenced by the bundled SAMPLE pack asset (`sample-knowledge.txt`) but is not on the
  Emergency screen's category path.
- In the step view, **warnings** are shown as a block on the first step and **contraindications**
  ("Important") are shown only on the **last** step; the source/SAMPLE chip is always visible.

---

## 3. Procedures (verbatim)

### 3.1 `lost-outdoors-stop-and-call`

| Field | Value |
|---|---|
| Title | Lost outdoors — stop and call for help |
| Version | `0.1.0` |
| Domain | navigation |
| Severity | HIGH |
| Source organisation | SAMPLE — not yet sourced from an authoritative body |
| Review status | SAMPLE_UNREVIEWED |

**Steps**

1. Stop walking. Continuing without a known direction usually makes the situation worse.
2. Sit down somewhere safe to think. Check yourself and anyone with you for injury.
3. If you have mobile signal, call 999 / 112 and describe your location as precisely as you can.
4. If you do not know where you are, state the last place or feature you recognised and the direction you travelled.
5. Stay in place once you have called, unless staying is unsafe. Keep your phone on and conserve battery.
6. Make yourself visible or audible: use a whistle, torch flashes, or bright clothing if available.

**Warnings**

- Do not rely on a phone compass or map app if the map data is old, missing, or does not cover your area.
- Do not attempt to cross rivers, cliffs, or unfamiliar terrain in poor visibility.

**Contraindications**

- If stopping means remaining in immediate danger (rising water, avalanche risk, hypothermia exposure with no shelter), move only as far as needed to reach safety, then stop and call.

---

### 3.2 `keep-warm-and-signal`

| Field | Value |
|---|---|
| Title | Keep warm and signal for rescue |
| Version | `0.1.0` |
| Domain | shelter |
| Severity | MODERATE |
| Source organisation | SAMPLE — not yet sourced from an authoritative body |
| Review status | SAMPLE_UNREVIEWED |

**Steps**

1. Put on dry layers if available; windproof outer layer reduces heat loss.
2. Shelter from wind and rain using terrain, trees, or a bivvy/tarp if carried.
3. Eat and drink small amounts if you are able and have supplies.
4. Signal at regular intervals: three whistle blasts or torch flashes, pause, repeat.
5. Keep your phone warm against your body to preserve battery.
6. If night is falling, prepare to stay put safely until daylight.

**Warnings**

- Do not light a fire in dry or windy conditions where it could spread uncontrolled.
- Shivering that stops, confusion, or slurred speech can indicate serious cold exposure — seek emergency help urgently.

**Contraindications**

- Do not rub frost-affected skin vigorously. Do not apply direct high heat to cold-numbed skin.

---

### 3.3 `severe-bleeding-escalation`

| Field | Value |
|---|---|
| Title | Severe bleeding — call emergency services first |
| Version | `0.1.0` |
| Domain | first-aid |
| Severity | CRITICAL |
| Source organisation | SAMPLE — not yet sourced from NHS / Resuscitation Council UK |
| Review status | SAMPLE_UNREVIEWED |

**Steps**

1. Call 999 / 112 immediately. Say clearly that someone is bleeding heavily and give your location.
2. Ask a bystander to call if you need both hands free. Do not delay calling to read on.
3. Apply firm, steady pressure over the wound with a clean cloth or dressing.
4. Keep pressure on until emergency services take over or you are able to hand over safely.
5. Raise the injured limb if it is not suspected broken and pressure can be maintained.
6. Keep the casualty warm and still while waiting. Monitor breathing.

**Warnings**

- This sample does not replace trained first-aid instruction. Follow the call handler's instructions.
- Do not remove an embedded object. Apply pressure around it, not on it.

**Contraindications**

- If the wound is to the neck or torso and pressure is not possible, follow the emergency call handler's instructions exactly.

---

### 3.4 `bleeding-pressure-to-wound`

| Field | Value |
|---|---|
| Title | Pressure on a wound — general steps first-aid |
| Version | `0.1.0` |
| Domain | first-aid |
| Severity | CRITICAL |
| Source organisation | SAMPLE — not yet sourced from NHS / Resuscitation Council UK |
| Review status | SAMPLE_UNREVIEWED |

**Steps**

1. Call 999 / 112 first if the wound is deep, spurting, uncontrolled, or the person is unwell. Do not delay the call to read these steps.
2. If safe to do so, press firmly over the wound with a clean cloth, dressing, or your hand.
3. Keep steady pressure on and do not repeatedly lift the cloth to check.
4. If blood soaks through, add another cloth on top rather than removing the first.
5. Keep the casualty warm and still while waiting for emergency services, and follow the call handler's instructions.

**Warnings**

- This sample does not replace trained first-aid instruction. Follow the call handler's instructions.
- Wash your hands or use gloves if available, but do not delay pressure or the emergency call to find them.

**Contraindications**

- EMERGENCY ESCALATION FIRST: if bleeding is severe or uncontrolled, STOP and call 999 / 112 before any other step. Do not remove an object embedded in the wound — press around it and follow the call handler.

> Presentation note: on the Emergency screen this record is preceded by a red banner reading
> "Call 999 / 112 first" and "Do not delay the emergency call to read the steps below. These are
> SAMPLE, unreviewed general steps only."

---

### 3.5 `power-cut-checklist`

| Field | Value |
|---|---|
| Title | Power cut — household checklist |
| Version | `0.1.0` |
| Domain | resilience |
| Severity | MODERATE |
| Source organisation | SAMPLE — not yet sourced from an authoritative body |
| Review status | SAMPLE_UNREVIEWED |

**Steps**

1. Keep fridge and freezer doors closed; food keeps longer if the cold stays in.
2. Use a torch rather than candles where possible; never leave candles unattended and keep them away from curtains and bedding.
3. Conserve phone battery: bright screen off, background apps closed, charger/power bank connected if you have one.
4. Check on neighbours who may need help, especially older people or anyone dependent on powered equipment; call 999 / 112 if someone is in immediate danger.
5. Avoid opening doors and windows unnecessarily in cold weather; layer clothing and move to one warm room.
6. If you smell gas or suspect a carbon monoxide risk from generators or camping stoves indoors, get out and call emergency services from outside.

**Warnings**

- Never use a barbecue, camping stove, or generator indoors or in a garage — carbon monoxide can kill without smell or taste.
- This sample checklist is not official network-operator guidance.

**Contraindications**

- None recorded for this record.

---

## 4. Assessment questions (Lost outdoors)

Asked before record 1 is shown, in this order, verbatim:

| # | Question | Options |
|---|----------|---------|
| 1 | Are you somewhere safe right now? | Yes · No |
| 2 | Is anyone injured besides being lost? | No injuries · Yes — I need first-aid guidance |
| 3 | How much daylight do you have left? | Plenty · Getting dark soon · Already dark |
| 4 | How is your phone battery? | Good (>50%) · Low (10–50%) · Critical (<10%) |

Notes: answers are only recorded and displayed back (they are not used to diagnose, triage or alter
the guidance shown). Answers are preserved across screen rotation and app restarts.

---

## 5. Training lessons

Each lesson points at existing records; lessons add no guidance of their own.

| Lesson id | Title | Objective (verbatim) | Records referenced | Duration |
|---|---|---|---|---|
| `lesson-lost-outdoors` | Lost outdoors — stop, think, signal | Practise the stop-and-call routine: stop walking, assess, call 999/112 if you can, and make yourself visible or audible. | `lost-outdoors-stop-and-call` | 10 min |
| `lesson-warmth-shelter` | Warmth and shelter basics | Learn how dry layers, wind shelter and small food/drink help you stay warm while waiting for help. | `keep-warm-and-signal` | 10 min |
| `lesson-power-cut` | Power cut preparation | Check the household power-cut list: torch not candles, fridge closed, phone battery conserved, neighbours checked. | `power-cut-checklist` | 10 min |
| `lesson-signalling` | Signalling basics | Practise signalling at regular intervals (three whistle blasts or torch flashes, pause, repeat) and staying in place once help is coming. | `keep-warm-and-signal`, `lost-outdoors-stop-and-call` | 5 min |

---

## 6. Review checklist

### 6.1 Summary

| # | Record | Approve | Approve with changes | Reject |
|---|--------|:---:|:---:|:---:|
| 1 | `lost-outdoors-stop-and-call` | ☐ | ☐ | ☐ |
| 2 | `keep-warm-and-signal` | ☐ | ☐ | ☐ |
| 3 | `severe-bleeding-escalation` | ☐ | ☐ | ☐ |
| 4 | `bleeding-pressure-to-wound` | ☐ | ☐ | ☐ |
| 5 | `power-cut-checklist` | ☐ | ☐ | ☐ |
| Q | Assessment questions (§4) | ☐ | ☐ | ☐ |
| T | Training objectives (§5) | ☐ | ☐ | ☐ |

### 6.2 Per-item review forms

Copy one block per item. When commenting, quote the step number and the first few words so the
change is unambiguous.

```text
Item:                    [record id / questions / training]
Decision:                [ ] Approve   [ ] Approve with changes   [ ] Reject
Steps to change:         [step number + quoted text]
Replacement wording:     [verbatim text the app should show]
Warnings to change:      [...]
Contraindications:       [...]
Severity appropriate?:   [ ] Yes  [ ] No -> suggested severity
Reason / reference:      [guideline or source, e.g. NHS, Resuscitation Council UK, date]
Reviewer name:           
Qualification / reg no.: 
Date:                    
```

---

## 7. Questions for the reviewer

1. **Escalation-first ordering.** Record 1 puts "call 999 / 112" at step 3, after "stop" and a
   self-check; record 4 puts the call at step 1, but its "EMERGENCY ESCALATION FIRST" text sits in
   contraindications, which the app shows only on the **last** step. Should call-first wording be
   the first thing visible in every emergency record, regardless of severity?
2. **Raise the limb.** Record 3 step 5 says "Raise the injured limb if it is not suspected broken
   and pressure can be maintained." Please confirm this against current guidance or replace it.
3. **Contraindication completeness.** Are there groups or situations each procedure should explicitly
   name or exclude (for example children, pregnancy, older people, people on blood-thinning
   medication, embedded objects, crush or amputation injuries)? If so, please give the exact wording.
4. **"If you have mobile signal…"** Records 1 and 5 qualify calling with signal availability. What
   should the user be told when there is no signal, and should that appear in the same record?
5. **Hypothermia warning placement.** Record 2's warning about shivering that stops, confusion and
   slurred speech is shown as a warning at step 1. Is that the right place, or should it be a step of
   its own?
6. **Never-shown content.** Is there anything here that must **never** be shown without a live call
   to a handler, or conversely anything that must **always** stay available offline even if it is
   later removed from the reviewed set? Please list ids.
7. **Region.** Every record defaults to region UK and uses "999 / 112". Is that wording correct for
   the regions in scope?
8. **Readability under stress.** Are the steps short and unambiguous enough for someone to act on
   while panicking? Please flag anything vague ("if safe to do so", "reasonable", "if able").
9. **Anything missing.** Is there a life-threatening scenario you would expect among these five
   (for example choking, burns, cardiac arrest, anaphylaxis) that should exist before release?

---

## 8. Change control after review

- **Two copies must be updated together.** A change to any step, warning or contraindication must be
  made in `Knowledge.kt` (`SampleKnowledge.records`) **and** in the signed bundled pack
  (`android/app/src/main/assets/sample-knowledge.txt`, with `BundledPack.kt` digest/size/signature
  values regenerated). The pack is signed, so editing the asset without re-signing makes it fail to
  install. See `docs/PACK_SIGNING.md`.
- **Status change is also a code change.** Moving a record from `SAMPLE_UNREVIEWED` to `REVIEWED`
  also requires a 64-hex SHA-256 checksum on the record (a `REVIEWED` record without one fails
  validation) and a version bump matching the `x.y.z(-suffix)` pattern.
- **Approvals must be recorded.** Every approval must record **who approved** (name and
  qualification) and **when** (date), in §6.2 of this document and in the record's source/provenance
  field, so the app can honestly stop showing the SAMPLE watermark for that record.
- **Signing is not approval.** A verified pack signature only proves the content was not tampered
  with; it is not a medical review. The SAMPLE watermark stays until an expert approves.

---

## 9. Sources used to compile this package

| Content | Extracted from |
|---|---|
| Procedures (§3) | `android/app/src/main/java/com/manicpanic82/survivor/domain/Knowledge.kt` — `SampleKnowledge.records` |
| Assessment questions (§4) | `android/app/src/main/java/com/manicpanic82/survivor/ui/SurvivorApp.kt` — `lostOutdoorsQuestions` |
| Lessons (§5) | `android/app/src/main/java/com/manicpanic82/survivor/domain/training/Training.kt` — `LessonCatalog` |
| Presentation notes | `SurvivorApp.kt` `EmergencyScreen` / `InstructionStepper` |
| Pack/signing process (§8) | `docs/PACK_SIGNING.md` |
