package com.manicpanic82.survivor.domain.resources

import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/** JVM-only (java.security) helpers for pack-signing tests. */
object PackSigningTestSupport {

    fun keyPair(curve: String = "secp256r1"): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec(curve)) }.generateKeyPair()

    fun publicKeyBase64(pair: KeyPair): String =
        Base64.getEncoder().encodeToString(pair.public.encoded)

    /** Signs the canonical manifest bytes; returns Base64 DER, exactly like the tools script. */
    fun sign(manifest: PackManifest, pair: KeyPair): String {
        val signer = Signature.getInstance(PackSignatureVerifier.SIGNATURE_ALGORITHM)
        signer.initSign(pair.private)
        signer.update(PackSigning.canonicalBytes(manifest))
        return Base64.getEncoder().encodeToString(signer.sign())
    }

    fun signed(manifest: PackManifest, pair: KeyPair): PackManifest =
        manifest.copy(signature = sign(manifest, pair))
}
