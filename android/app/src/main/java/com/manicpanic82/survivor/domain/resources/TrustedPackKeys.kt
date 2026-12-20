package com.manicpanic82.survivor.domain.resources

/**
 * Public keys trusted to sign The Survivor resource packs.
 *
 * Custody decision D6b (delegated, 2026-12-20): a single project-controlled pack-signing key.
 * Only the PUBLIC key lives in the repository. The matching private key is kept outside the
 * repository (by default `~/.survivor-pack-signing/pack-signing-private.pem`), must be backed
 * up securely and must never be committed. Generation, rotation and custody steps are in
 * `docs/PACK_SIGNING.md`.
 *
 * The key below is an ECDSA P-256 public key in X.509/SubjectPublicKeyInfo form, Base64.
 * Rotation: generate a new pair, replace this constant, re-sign the bundled pack manifest and
 * ship a release. Old packs signed with the previous key become INVALID, so rotate by
 * re-signing all distributed packs and keeping the old key available until every supported
 * pack version has been re-signed.
 */
object TrustedPackKeys {
    const val PACK_SIGNING_PUBLIC_KEY_BASE64: String =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEZ+cSuM4ac4qRxP/e/PpecPeRJnZb9kaJrVABSnKbRhoJ4DBSOJlv7351AiWyWaqTDZyM7D1OplETCw9RT9Wr3Q=="
}
