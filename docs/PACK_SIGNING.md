# Pack signing runbook (D6b)

Status: **implemented 2026-12-20** with a project-controlled key. D6b (pack signing-key
custody/rotation, ADR-0004) was delegated to the engineering workstream; the custody decision is
**one project-controlled ECDSA P-256 key pair**, with the private key kept outside this repository.

## What is signed

Knowledge/resource packs carry a manifest (`PackManifest`). An optional `signature` field holds a
Base64 DER ECDSA signature over the **canonical manifest bytes**, format
`survivor-pack-manifest/v1`:

```
survivor-pack-manifest/v1\n
id:<utf8-byte-length>:<value>\n
version:<utf8-byte-length>:<value>\n
type:<utf8-byte-length>:<value>\n
sha256:<utf8-byte-length>:<lower-case hex>\n
region:<utf8-byte-length>:<value>\n        (null region: region:-1:)
minAppVersion:<utf8-byte-length>:<value>\n
sizeBytes:<utf8-byte-length>:<value>\n
```

Field order and separators are fixed. Values are length-prefixed with their UTF-8 byte count, so a
crafted value containing `:` or a newline cannot shift a field boundary. Only fields that change
what the user is served are signed: `id`, `version`, `type`, `sha256` (content digest), `region`,
`minAppVersion`, `sizeBytes`. `source`, `licence` and `dependencies` are descriptive metadata and
are not signed.

The pure implementations are `PackSigning.kt` (Android app) and
`tools/pack-signing/PackSigning.java` (tooling). They must stay byte-identical; the bundled sample
pack test is the cross-implementation check (the tool signs, the app verifies).

## Algorithm

- **ECDSA P-256 (`secp256r1`) with SHA-256**, JCA name `SHA256withECDSA`, signature encoding DER,
  Base64 for transport.
- Deliberately **not Ed25519**: P-256/SHA-256 is universally supported by `java.security` on
  Android API 29+ (minSdk 29) and JDK 17, with no provider dependency.
- The app only accepts a P-256 public key; any other curve is `INVALID`.

## Verification result

`PackSignatureVerifier` returns one of:

| Result | Meaning | Installer behaviour |
|---|---|---|
| `VERIFIED` | Signature matches canonical bytes and the embedded trusted key | Installs, record marked VERIFIED |
| `INVALID` | Missing/bad key, wrong key, tampered fields/signature, malformed Base64, signature without `sha256`, non-P-256 key | **Rejected**: record CORRUPT + INVALID, nothing activated |
| `UNVERIFIED` | No signature supplied | Installs as before (checksum-only), record marked UNVERIFIED |

Checksum and size checks still run first; the signature is checked after the payload digest
matches. An invalid signature is never a warning: the pack is not installed.

## Generate a key pair

Requires JDK 17+ (no Gradle):

```powershell
java tools/pack-signing/PackSigning.java keygen
```

Defaults:

- Private key: `%USERPROFILE%\.survivor-pack-signing\pack-signing-private.pem` (**outside the repo**)
- Public key: `%USERPROFILE%\.survivor-pack-signing\pack-signing-public.pem`
- The public key is printed as Base64; embed it in
  `TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64`.

`keygen` refuses to overwrite an existing private key unless `--force` is passed.

### Custody requirements

- **Back up the private key** to at least two secure locations (e.g. a password manager attachment
  and an offline encrypted backup). If it is lost, existing packs can never be re-signed with the
  same identity and the app key must be rotated in a release.
- **Never commit the private key** or paste it into issues/chat. It is outside the repository by
  default; `.gitignore` also excludes `.survivor-pack-signing/` and `pack-signing-private.pem` as
  defence in depth.
- Access is restricted to the pack release owner(s). Do not check it into CI as a long-lived
  secret; if CI signing is ever needed, use a protected secret with restricted scope.
- On POSIX systems `keygen` sets `0600`; on Windows the file inherits the user-profile ACL.

## Embed the public key

`TrustedPackKeys.kt` holds exactly one trusted key. Replace the constant with the value printed by
`keygen`, rebuild, and run the tests.

## Sign a pack

1. Compute the payload digest and size:

   ```powershell
   java tools/pack-signing/PackSigning.java digest --file path\to\payload.bin
   ```

2. Sign the manifest (omit `--region` for a region-less pack):

   ```powershell
   java tools/pack-signing/PackSigning.java sign `
     --id sample-knowledge --version 0.1.0-sample --type KNOWLEDGE `
     --sha256 <hex> --region UK --min-app-version 0.1.0 --size-bytes <bytes>
   ```

   This prints the Base64 signature. Pass `--canonical-out canonical.txt` to inspect the exact
   signed bytes, or `--key <path>` to use a non-default private key.

3. Optionally verify with the public key:

   ```powershell
   java tools/pack-signing/PackSigning.java verify ...manifest args... `
     --public-key path\to\pack-signing-public.pem --signature <base64>
   ```

4. Attach the signature to the manifest (`PackManifest.signature`) that is delivered with the pack.
   The app does not sign on device: packs are signed off-device by the release owner.

## Rotate the key

1. Generate a new pair (`keygen --out <new dir>`), keeping the old private key until rotation is
   complete.
2. Re-sign **every** pack that supported app versions will still accept. A pack signed with the
   old key verifies as `INVALID` under the new embedded key.
3. Replace `TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64`, update `BundledPack` (below), and ship
   a release. Trust is pinned per app release, so there is no on-device key update or revocation.
4. Retire the old private key only after the old app versions are unsupported.

## Bundled SAMPLE pack

`BundledPack.kt` holds the bundled manifest (id `sample-knowledge`, version `0.1.0-sample`,
region `UK`, SHA-256, size, signature). `AppContainer.installBundledSamplePack()` checks the asset
against the manifest digest/size and installs it through `PackInstaller`, so a fresh install records
the SAMPLE pack as `VERIFIED` (SAMPLE content is still unreviewed by a medical expert - the
watermark is not a signature claim).

If `android/app/src/main/assets/sample-knowledge.txt` changes:

1. Recompute digest/size (`digest --file ...`).
2. Re-sign with the manifest values.
3. Update `SAMPLE_PACK_SHA256`, `SAMPLE_PACK_SIZE_BYTES` and `SAMPLE_PACK_SIGNATURE` in
   `BundledPack.kt`.
4. Run `.\gradlew.bat testDebugUnitTest` - `BundledPackTest` fails on any drift.

## Limits

- Signing protects pack content and manifest identity against tampering. It does not protect a
  user who installs a modified APK (the trusted key is inside the app), and offline devices cannot
  check revocation.
- Unsigned packs remain installable as `UNVERIFIED` for backward compatibility; a future decision
  can require signatures for downloaded packs while keeping the bundled pack signed.
- The DB persists the result (`knowledge_packs.signatureStatus`, Room v4) so the UI shows
  VERIFIED/UNVERIFIED/INVALID honestly after restarts.
