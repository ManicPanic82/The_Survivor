package com.manicpanic82.survivor.data.resources

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.resources.PackManifest
import com.manicpanic82.survivor.domain.resources.PackSigningTestSupport
import com.manicpanic82.survivor.domain.resources.PackState
import com.manicpanic82.survivor.domain.resources.PackType
import com.manicpanic82.survivor.domain.resources.SignatureStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PackInstallerTest {
    private fun manifest(version: String, payload: ByteArray, sha: String? = IntegrityVerifier.sha256(payload), signature: String? = null) =
        PackManifest("test-pack", version, PackType.KNOWLEDGE, "UK", "0.1.0", payload.size.toLong(),
            "test", "test-licence", sha256 = sha, requiredStorageBytes = payload.size.toLong(), signature = signature)

    private fun stage(installer: PackInstaller, version: String, payload: ByteArray) {
        val dir = installer.stagingDir("test-pack", version); dir.mkdirs()
        File(dir, "payload.bin").writeBytes(payload)
    }

    @Test fun `success activates atomically and retains previous as superseded`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo(); val installer = PackInstaller(root, repo)
        stage(installer, "1", "v1".toByteArray())
        assertTrue(installer.installFromStaged(manifest("1", "v1".toByteArray())) is AppResult.Success)
        stage(installer, "2", "v2-longer".toByteArray())
        assertTrue(installer.installFromStaged(manifest("2", "v2-longer".toByteArray())) is AppResult.Success)
        assertEquals("2", repo.active("test-pack")?.version)
        assertEquals(PackState.SUPERSEDED, repo.all().first { it.version == "1" }.state)
        assertTrue(installer.activeDir("test-pack", "1").exists())
        assertTrue(installer.activeDir("test-pack", "2").exists())
        root.deleteRecursively()
    }

    @Test fun `corrupt sha quarantined and previous stays active`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo(); val installer = PackInstaller(root, repo)
        stage(installer, "1", "good".toByteArray())
        installer.installFromStaged(manifest("1", "good".toByteArray()))
        stage(installer, "2", "evil".toByteArray())
        val bad = manifest("2", "evil".toByteArray(), sha = "0".repeat(64))
        val result = installer.installFromStaged(bad)
        assertTrue(result is AppResult.Failure)
        assertEquals(PackState.CORRUPT, repo.all().first { it.version == "2" }.state)
        assertEquals("1", repo.active("test-pack")?.version)
        root.deleteRecursively()
    }

    @Test fun `fake downloader receives resume offset and downloads whole payload`(): Unit = runBlocking {
        val root = createTempDir()
        val dest = File(root, "payload.bin")
        var seenResume = -1L
        val fake = object : PackDownloader {
            override suspend fun download(url: String, destFile: File, resumeFromBytes: Long, etag: String?): String? {
                seenResume = resumeFromBytes
                val full = "full-payload".toByteArray()
                java.io.RandomAccessFile(destFile, "rw").use { it.seek(resumeFromBytes); it.write(full, resumeFromBytes.toInt(), full.size - resumeFromBytes.toInt()) }
                return "etag-1"
            }
        }
        dest.writeBytes("full".toByteArray()) // pretend first 4 bytes already downloaded
        val etag = fake.download("https://example.invalid/pack", dest, resumeFromBytes = 4L, etag = null)
        assertEquals(4L, seenResume); assertEquals("etag-1", etag)
        assertEquals("full-payload", dest.readText())
        root.deleteRecursively()
    }

    @Test fun `insufficient storage refused before activation`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo()
        val installer = PackInstaller(root, repo, freeBytesProvider = { 0L })
        stage(installer, "1", "data".toByteArray())
        val result = installer.installFromStaged(manifest("1", "data".toByteArray()))
        assertTrue(result is AppResult.Failure)
        assertEquals(null, repo.active("test-pack"))
        root.deleteRecursively()
    }

    @Test fun `unsigned pack still installs as UNVERIFIED`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo()
        val installer = PackInstaller(root, repo)
        val payload = "unsigned".toByteArray()
        stage(installer, "1", payload)
        assertTrue(installer.installFromStaged(manifest("1", payload)) is AppResult.Success)
        assertEquals(SignatureStatus.UNVERIFIED, repo.active("test-pack")?.signatureStatus)
        root.deleteRecursively()
    }

    @Test fun `validly signed pack installs as VERIFIED`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo()
        val pair = PackSigningTestSupport.keyPair()
        val installer = PackInstaller(
            root, repo,
            trustedPackPublicKeyBase64 = PackSigningTestSupport.publicKeyBase64(pair),
        )
        val payload = "signed-payload".toByteArray()
        stage(installer, "1", payload)
        val signed = PackSigningTestSupport.signed(manifest("1", payload), pair)
        assertTrue(installer.installFromStaged(signed) is AppResult.Success)
        assertEquals(SignatureStatus.VERIFIED, repo.active("test-pack")?.signatureStatus)
        root.deleteRecursively()
    }

    @Test fun `bad signature is rejected and recorded INVALID`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo()
        val signingPair = PackSigningTestSupport.keyPair()
        val otherPair = PackSigningTestSupport.keyPair()
        val installer = PackInstaller(
            root, repo,
            trustedPackPublicKeyBase64 = PackSigningTestSupport.publicKeyBase64(otherPair),
        )
        val payload = "signed-payload".toByteArray()
        stage(installer, "1", payload)
        val signed = PackSigningTestSupport.signed(manifest("1", payload), signingPair)
        val result = installer.installFromStaged(signed)
        assertTrue(result is AppResult.Failure)
        assertEquals(null, repo.active("test-pack"))
        val record = repo.all().first { it.version == "1" }
        assertEquals(PackState.CORRUPT, record.state)
        assertEquals(SignatureStatus.INVALID, record.signatureStatus)
        assertEquals("Pack signature INVALID", record.failureReason)
        assertTrue(!installer.activeDir("test-pack", "1").exists())
        root.deleteRecursively()
    }

    @Test fun `signature covering different content is rejected`(): Unit = runBlocking {
        val root = createTempDir(); val repo = FakePackRepo()
        val pair = PackSigningTestSupport.keyPair()
        val installer = PackInstaller(
            root, repo,
            trustedPackPublicKeyBase64 = PackSigningTestSupport.publicKeyBase64(pair),
        )
        val signedPayload = "signed".toByteArray()
        val swappedPayload = "swapped".toByteArray()
        val signed = PackSigningTestSupport.signed(manifest("1", signedPayload), pair)
        stage(installer, "1", swappedPayload)
        // Manifest digest matches the swapped payload, but the signature was made over another digest.
        val swapped = signed.copy(sha256 = IntegrityVerifier.sha256(swappedPayload), sizeBytes = swappedPayload.size.toLong())
        val result = installer.installFromStaged(swapped)
        assertTrue(result is AppResult.Failure)
        assertEquals(null, repo.active("test-pack"))
        assertEquals(SignatureStatus.INVALID, repo.all().first { it.version == "1" }.signatureStatus)
        root.deleteRecursively()
    }
}
