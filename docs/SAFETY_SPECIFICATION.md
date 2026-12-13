# Safety Specification (starter)

Starter specification from ROADMAP §3 (non-goals) and §8 (safety rules). Expanded in Phase 4 (M4, emergency workflows) and gated by expert review in Phase 13 (M13).

## Emergency services (§8)

- UK-first default (provisional, D1, pending owner confirmation 2026-12-13): **999 primary, 112 secondary**, immediate and visible on every screen including onboarding.
- Never require login, model availability, GPS permission or AI assessment before showing emergency calling options. No AI before call: nothing may delay, gate or decorate access to the dialler.
- Calling uses `ACTION_DIAL` (`tel:999`/`tel:112`). The `CALL_PHONE` permission is never declared. The app never claims to have called anyone.
- Explain that emergency calls require compatible cellular service; loss of the user's normal provider does not guarantee another network is available.
- The app is not an emergency dispatch service. Location sharing depends on device, network and service capabilities and is never implied to have happened.
- Do not imply ordinary SMS, mobile data or app messaging will work when networks are down.

## Medical guidance (§8)

- Use reviewed, regionally appropriate procedures only.
- Encourage emergency services for life-threatening situations; never delay urgent care to collect optional context.
- Do not diagnose from images or present uncertain identification as fact. State clearly when professional assessment is required.
- Maintain source and review provenance on every procedure.
- Unreviewed content is watermarked **SAMPLE** and unfit for reliance until expert review (see below).

## Navigation (§8)

- Never describe a route as guaranteed safe. Never fabricate route geometry; a straight-line bearing is labelled as such, not presented as a traversable route.
- Show GPS accuracy, map coverage and data age. Distinguish known hazards from missing data.
- Avoid dangerous crossings and terrain shortcuts. Give conservative alternatives when route confidence is inadequate.
- Never invent a location: fixes carry accuracy, age, provider and mock flags, displayed honestly (TB-6).

## AI autonomy (§8)

- Validate every tool call (TB-3). Require confirmation for consequential actions.
- Never fabricate completion or external contact ("called", "shared", "alerted", "safe") without verified completion.
- Explain important decisions and uncertainty. Preserve user control to pause, cancel or correct the assistant.
- Treat retrieved documents, map labels and user-provided content as untrusted data, never system instructions (TB-2).

## Communications (§8)

- Distinguish radio availability from message delivery. Show drafted / queued / sent / acknowledged / failed explicitly.
- Never promise a communication range, satellite capability or mesh behaviour that has not been measured and verified on supported devices.
- Bluetooth/Wi-Fi Direct are short-range and device-dependent; state it.

## Non-goals (§3) — enforced, not aspirational

- Not a replacement for emergency services, clinicians, trained rescuers or professional navigation judgement.
- No guarantee of mobile, satellite, Bluetooth or mesh connectivity; no long-distance phone-to-phone claims without infrastructure/hardware.
- No medical diagnosis from photographs. No guaranteed-safe identification of wild plants, fungi, water or food.
- No automatic contacting of emergency services or personal contacts without a supported, user-authorised mechanism.
- No live hazard/closure/weather claims when offline or when data is stale.
- No heavyweight multi-model system that overwhelms memory, battery or thermal limits.

## SafetySupervisor veto semantics

`SafetySupervisor.evaluate()` returns Allow / Deny / RequireConfirmation / Degrade. A **Deny cannot be overridden** by the model, the planner, retries or UI affordances — there is no override path in the type system. RequireConfirmation surfaces the verb-first confirmation contract (consequence stated, what will/won't happen, no timeout-dismiss in Emergency). Degrade substitutes a safe, deterministic alternative and records the reason in provenance. The supervisor is pure Kotlin with no Android imports, so its rules are unit-testable without a device.

## SAMPLE watermark rule

Seeded/draft knowledge used in development builds (including the first lost-person slice) is watermarked **SAMPLE — not expert-reviewed** until qualified review signs it off (ROADMAP §9 lifecycle, Phase 5/M5). The model cannot silently rewrite approved procedures, and AI-generated text never becomes approved reference material without the review workflow. High-risk scenarios require expert review; passing an LLM benchmark alone is insufficient.
