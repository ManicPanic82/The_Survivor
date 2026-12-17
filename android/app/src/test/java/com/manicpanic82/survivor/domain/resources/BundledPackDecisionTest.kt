package com.manicpanic82.survivor.domain.resources

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledPackDecisionTest {

    private fun record(version: String = "0.1.0", sha256: String? = null, installedPath: String? = null) =
        PackInstallRecord(
            packId = "sample-knowledge", version = version, type = PackType.KNOWLEDGE,
            state = PackState.ACTIVE, source = "test", licence = "test", sha256 = sha256,
            sizeBytes = 1322, region = "UK", minAppVersion = "0.1.0", installedPath = installedPath,
            createdAt = 1, updatedAt = 1,
        )

    @Test fun `no active record needs the bundled sample`() {
        assertTrue((null as PackInstallRecord?).needsBundledSampleInstall())
    }

    @Test fun `db seed without checksum or path needs the bundled sample`() {
        assertTrue(record().needsBundledSampleInstall())
    }

    @Test fun `record with only a checksum still needs the bundled sample`() {
        assertTrue(record(sha256 = "a".repeat(64)).needsBundledSampleInstall())
    }

    @Test fun `record with only a path still needs the bundled sample`() {
        assertTrue(record(installedPath = "/packs/sample-knowledge/0.1.0-sample").needsBundledSampleInstall())
    }

    @Test fun `verified file-backed record does not need the bundled sample`() {
        assertFalse(
            record(
                version = "0.1.0-sample",
                sha256 = "a".repeat(64),
                installedPath = "/packs/sample-knowledge/0.1.0-sample",
            ).needsBundledSampleInstall(),
        )
    }
}
