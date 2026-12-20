package com.manicpanic82.survivor.domain.resources

import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Pure ECDSA P-256 / SHA256withECDSA pack-signature verifier (JVM-only crypto, no Android API).
 *
 * Result contract:
 * - [SignatureStatus.UNVERIFIED] - no signature supplied (today's checksum-only behaviour).
 * - [SignatureStatus.VERIFIED]   - signature matches the canonical manifest bytes and the trusted key.
 * - [SignatureStatus.INVALID]    - signature present but malformed, made with another key,
 *   tampered, or not backed by a content digest / P-256 trusted key.
 *
 * ECDSA P-256 (`secp256r1`) with SHA-256 is used deliberately instead of Ed25519: it is
 * universally supported by `java.security` on Android API 29+ and JDK 17.
 */
object PackSignatureVerifier {
    const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    const val KEY_ALGORITHM = "EC"
    const val P256_FIELD_SIZE_BITS = 256

    /** Verifies a signature over already-canonicalised bytes. */
    fun verify(canonicalBytes: ByteArray, signatureBase64: String?, publicKeyBase64: String?): SignatureStatus {
        if (signatureBase64.isNullOrBlank()) return SignatureStatus.UNVERIFIED
        if (publicKeyBase64.isNullOrBlank()) return SignatureStatus.INVALID
        return try {
            val publicKey = decodePublicKey(publicKeyBase64) ?: return SignatureStatus.INVALID
            if (!isP256(publicKey)) return SignatureStatus.INVALID
            val signatureBytes = Base64.getDecoder().decode(signatureBase64.trim())
            val verifier = Signature.getInstance(SIGNATURE_ALGORITHM)
            verifier.initVerify(publicKey)
            verifier.update(canonicalBytes)
            if (verifier.verify(signatureBytes)) SignatureStatus.VERIFIED else SignatureStatus.INVALID
        } catch (e: IllegalArgumentException) {
            SignatureStatus.INVALID // bad Base64
        } catch (e: java.security.GeneralSecurityException) {
            SignatureStatus.INVALID // malformed key/signature
        }
    }

    /**
     * Verifies a manifest signature. A signature without a content digest is INVALID: the
     * signature would not bind the payload the user is served.
     */
    fun verify(manifest: PackManifest, publicKeyBase64: String? = TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64): SignatureStatus {
        if (manifest.signature.isNullOrBlank()) return SignatureStatus.UNVERIFIED
        if (manifest.sha256.isNullOrBlank()) return SignatureStatus.INVALID
        return verify(PackSigning.canonicalBytes(manifest), manifest.signature, publicKeyBase64)
    }

    fun decodePublicKey(publicKeyBase64: String): PublicKey? = try {
        val keyBytes = Base64.getDecoder().decode(publicKeyBase64.trim())
        KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(X509EncodedKeySpec(keyBytes))
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: java.security.GeneralSecurityException) {
        null
    }

    /** True only for an EC key on the P-256 curve (`secp256r1`). */
    fun isP256(publicKey: PublicKey): Boolean =
        publicKey is ECPublicKey && publicKey.params.curve.field.fieldSize == P256_FIELD_SIZE_BITS
}
