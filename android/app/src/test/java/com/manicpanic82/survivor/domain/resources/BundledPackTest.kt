package com.manicpanic82.survivor.domain.resources

import com.manicpanic82.survivor.data.resources.FakePackRepo
import com.manicpanic82.survivor.data.resources.IntegrityVerifier
import com.manicpanic82.survivor.data.resources.PackInstaller
import com.manicpanic82.survivor.domain.AppResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Cross-checks the committed bundled SAMPLE pack against its signed manifest and the
 * embedded trusted key. This is also the cross-implementation check for the canonical
 * form: the signature was produced by tools/pack-signing/PackSigning.java (Java) and is
 * verified here by the Kotlin implementation.
 */
class BundledPackTest {

    private fun asset(): File {
        val name = BundledPack.SAMPLE_PACK_ASSET
        val candidates = listOf("src/main/assets/$name", "app/src/main/assets/$name")
        return candidates.map(::File).firstOrNull { it.isFile }
            ?: error("Bundled asset $name not found from ${File(".").absolutePath}")
    }

    @Test
    fun `bundled asset matches the signed manifest size and digest`() {
        val bytes = asset().readBytes()
        assertEquals(BundledPack.SAMPLE_PACK_SIZE_BYTES, bytes.size.toLong())
        assertEquals(BundledPack.SAMPLE_PACK_SHA256, IntegrityVerifier.sha256(bytes))
    }

    @Test
    fun `bundled manifest signature verifies with the embedded trusted key`() {
        assertEquals(SignatureStatus.VERIFIED, PackSignatureVerifier.verify(BundledPack.SAMPLE_PACK_MANIFEST))
        assertEquals(
            SignatureStatus.VERIFIED,
            PackSignatureVerifier.verify(
                BundledPack.SAMPLE_PACK_MANIFEST,
                TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64,
            ),
        )
    }

    @Test
    fun `bundled manifest signature rejects a tampered asset digest`() {
        val tampered = BundledPack.SAMPLE_PACK_MANIFEST.copy(sha256 = "0".repeat(64))
        assertEquals(SignatureStatus.INVALID, PackSignatureVerifier.verify(tampered))
    }

    @Test
    fun `bundled manifest has no region-specific ambiguity`() {
        assertEquals("UK", BundledPack.SAMPLE_PACK_MANIFEST.region)
        assertEquals(PackType.KNOWLEDGE, BundledPack.SAMPLE_PACK_MANIFEST.type)
    }

    @Test
    fun `bundled sample pack installs through the real installer as VERIFIED`(): Unit = runBlocking {
        val root = File.createTempFile("survivor-pack", "").let { it.delete(); it.mkdirs(); it }
        try {
            val repo = FakePackRepo()
            val installer = PackInstaller(root, repo) // default embedded trusted key
            val bytes = asset().readBytes()
            val staging = installer.stagingDir(BundledPack.SAMPLE_PACK_ID, BundledPack.SAMPLE_PACK_VERSION)
            staging.mkdirs()
            File(staging, "payload.bin").writeBytes(bytes)
            val result = installer.installFromStaged(BundledPack.SAMPLE_PACK_MANIFEST)
            assertTrue("install failed: $result", result is AppResult.Success)
            assertEquals(
                SignatureStatus.VERIFIED,
                repo.active(BundledPack.SAMPLE_PACK_ID)?.signatureStatus,
            )
        } finally {
            root.deleteRecursively()
        }
    }
}
