package com.manicpanic82.survivor.domain.resources

import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.KeyPair
import java.util.Base64

/** JVM-only (java.security) signature verification contract. */
class PackSignatureVerifierTest {

    private val keyPair: KeyPair = PackSigningTestSupport.keyPair()
    private val publicKey = PackSigningTestSupport.publicKeyBase64(keyPair)

    private fun manifest(
        sha256: String? = "a".repeat(64),
        signature: String? = null,
    ) = PackManifest(
        id = "test-pack", version = "1.0.0", type = PackType.KNOWLEDGE, region = "UK",
        minAppVersion = "0.1.0", sizeBytes = 42, source = "test", licence = "test",
        sha256 = sha256, requiredStorageBytes = 42, signature = signature,
    )

    private fun signed(manifest: PackManifest = manifest()): PackManifest =
        PackSigningTestSupport.signed(manifest, keyPair)

    @Test
    fun `valid signature is VERIFIED`() {
        val m = signed()
        assertEquals(SignatureStatus.VERIFIED, PackSignatureVerifier.verify(m, publicKey))
    }

    @Test
    fun `missing signature is UNVERIFIED`() {
        assertEquals(SignatureStatus.UNVERIFIED, PackSignatureVerifier.verify(manifest(), publicKey))
        assertEquals(SignatureStatus.UNVERIFIED, PackSignatureVerifier.verify(manifest(signature = "  "), publicKey))
    }

    @Test
    fun `tampered content digest is INVALID`() {
        val m = signed()
        assertEquals(
            SignatureStatus.INVALID,
            PackSignatureVerifier.verify(m.copy(sha256 = "b".repeat(64)), publicKey),
        )
    }

    @Test
    fun `tampered manifest field is INVALID`() {
        val m = signed()
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m.copy(sizeBytes = 43), publicKey))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m.copy(region = null), publicKey))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m.copy(version = "2.0.0"), publicKey))
    }

    @Test
    fun `tampered signature is INVALID`() {
        val m = signed()
        val bytes = Base64.getDecoder().decode(m.signature)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0xFF).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m.copy(signature = tampered), publicKey))
    }

    @Test
    fun `malformed signature or key is INVALID not a crash`() {
        val m = signed()
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m.copy(signature = "not-base64!!"), publicKey))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m, "not-a-key"))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m, null))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m, ""))
    }

    @Test
    fun `wrong key is INVALID`() {
        val otherKey = PackSigningTestSupport.publicKeyBase64(PackSigningTestSupport.keyPair())
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(signed(), otherKey))
    }

    @Test
    fun `signature without content digest is INVALID`() {
        val m = PackSigningTestSupport.signed(manifest(sha256 = null), keyPair)
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m, publicKey))
    }

    @Test
    fun `non P-256 key is rejected`() {
        val p384: KeyPair = PackSigningTestSupport.keyPair("secp384r1")
        val p384Public = PackSigningTestSupport.publicKeyBase64(p384)
        val m = PackSigningTestSupport.signed(manifest(), p384)
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(m, p384Public))
    }

    @Test
    fun `embedded trusted key is a valid P-256 public key`() {
        val key = PackSignatureVerifier.decodePublicKey(TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64)
        assertEquals(true, key != null)
        assertEquals(true, PackSignatureVerifier.isP256(key!!))
    }
}
