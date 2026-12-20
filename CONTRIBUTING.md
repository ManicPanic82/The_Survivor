# Contributing

## Branch and pull-request flow

- `main` is the integration branch. Once collaborators exist, do not push to `main` directly; open a pull request instead.
- Work on a branch named `type/short-description`, e.g. `feat/emergency-shell`, `fix/readiness-cache`, `chore/m0-bootstrap`.
- Every PR must be green in CI (`assembleDebug`, `testDebugUnitTest`, `lintDebug`) before merge.
- Link the milestone/phase and acceptance criteria the change advances.
- Keep PRs reviewable: one concern per PR.

## The offline rule (ROADMAP §15 definition of done)

No feature ships without its offline states designed. A change is done only when:

- Intended behaviour is documented.
- Online, offline, degraded and unavailable states are designed (see [docs/OFFLINE_CONTRACT.md](docs/OFFLINE_CONTRACT.md)).
- There is no undocumented essential network dependency.
- Permissions and privacy are handled; logging stays content-free.
- Battery, storage and performance costs are understood.
- Unit and integration tests pass; relevant UI and physical-device tests pass.
- Safety implications are reviewed.
- Data provenance and freshness are visible where relevant.
- The user can tell what the system has and has not done.

Any screen that works online but silently breaks offline is a defect, not a follow-up. If a capability genuinely requires connectivity, state that in the PR and in the status/readiness UI — never hide it behind an indefinite spinner.

## Dependencies

- Any change to `android/gradle/libs.versions.toml` requires a dependency audit recorded in the PR: purpose, licence, and offline behaviour (does it work with radios off? does it phone home?).
- Prefer versions already pinned in the catalogue. No dynamic versions.
- Repositories are limited to `google()` and `mavenCentral()`.

## Never commit

- Secrets, signing keys or keystores (`local.properties`, `keystore.properties`, `*.keystore`, `*.jks`, pack-signing private keys such as `pack-signing-private.pem` / `.survivor-pack-signing/`) — CI has a guard step for this. Pack-signing custody is in [docs/PACK_SIGNING.md](docs/PACK_SIGNING.md).
- Model weights, map data or knowledge-pack binaries. Packs are downloadable, integrity-checked artifacts, never git blobs.

## Testing before merge

Follow [docs/TEST_STRATEGY.md](docs/TEST_STRATEGY.md). Mocks never substitute for the physical-device pass at a release gate.
