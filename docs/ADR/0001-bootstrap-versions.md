# ADR-0001 — Bootstrap and pinned versions

- **Status:** Accepted (provisional items pending owner confirmation, 2026-12-13)
- **Date:** 2026-12-13
- **Context:** ROADMAP Phase 0 (greenfield rebuild). Remote `ManicPanic82/The_Survivor` at HEAD `d7ee83f139cb7e2cf3ca87b52cad472ea5894d8d` contained exactly one file, `ROADMAP.md` (51,839 bytes, blob `754ee138…`). Local `F:\WORK_IN_PROGRESS\The_Survivor` was an empty, non-git directory.

## Decision

### Repository bootstrap: clone, do not init

Bootstrap by cloning into the empty directory, **never** `git init` (would create divergent history against the remote):

```powershell
git clone https://github.com/ManicPanic82/The_Survivor.git .
git switch -c chore/m0-bootstrap
```

Verify HEAD `d7ee83f…` and `ROADMAP.md` size/blob before generating anything.

### Toolchain pins (verified 2026-12-13)

| Item | Pin |
|---|---|
| Gradle wrapper | **8.13** |
| Android Gradle Plugin | **8.13.2** |
| Kotlin | **2.2.21** |
| Compose BOM | **2025.12.01** |
| `compileSdk` / `targetSdk` | **36** |
| `minSdk` | **29** (ROADMAP-fixed, Android 10) |
| JDK | **17** (build and CI) |

**Rationale for not taking the newest AGP 9.5 / Kotlin 2.4 line yet:** the 8.13.x / 2.2.x set is the newest mutually compatible stable matrix verifiable against official docs today; AGP 9.5 + Kotlin 2.4 is a tracked upgrade once its plugin/Compose-compiler coupling and target/distribution implications (D1) are re-verified on scaffold day. Pin, record, and review — do not trial-and-error commit. Review `targetSdk` at least yearly (Play deadline if Play distribution is chosen).

Repositories: `google()` + `mavenCentral()` only. No dynamic versions; all versions in `gradle/libs.versions.toml`.

### Identity and DI

- `applicationId` ⚠ **provisional: `com.manicpanic82.survivor`** (pending owner confirmation, 2026-12-13; near-irreversible once published — lock before first public build). `namespace` follows the same value. Never `com.example.*`.
- **Manual DI** (`AppContainer` in `SurvivorApplication`) for M0–M2: constructor injection, zero codegen, trivially testable with fakes. Hilt (second KSP processor) is rejected for now and compulsorily revisited before M3 (trigger: >~25 bindings, second module needing a shared graph, worker-injection pain).

### Distribution

⚠ **Undecided (2026-12-13): Google Play AAB vs sideload APK.** Blocks final signing configuration only; debug keystore stays local and is never committed.

## Consequences

- One `:app` module at `android/` (modular-monolith-first; see ARCHITECTURE.md).
- `compileSdk 36` requires the SDK 36 platform installed locally and on CI runners (`ubuntu-latest` + `setup-java` temurin 17). If the runner image lacks platform 36, add an explicit `android-actions/setup-android` step in the same PR that lands the scaffold.
- Version bumps are ADR-tracked changes, not drive-bys.

## Appendix — build environment snapshot (2026-12-13)

Recorded before generating anything; re-verify on scaffold day.

- `JAVA_HOME` → `jdk-17.0.20` (JDK 17)
- `ANDROID_HOME` → `C:\Android\Sdk`; platforms installed: **34, 36, 37** (36 satisfies compile/target)
- Android Studio: **AI-261** build line
- Emulator / physical device present: **none on 2026-12-13** — physical-device gates (D9) are scheduled, never waived
- OS/shell for local commands: Windows / PowerShell (`.\gradlew.bat`)
