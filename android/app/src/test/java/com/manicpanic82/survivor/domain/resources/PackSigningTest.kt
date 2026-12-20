package com.manicpanic82.survivor.domain.resources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Canonical-form stability: fixed field order/separators, UTF-8 byte lengths and explicit
 * null-region handling. Changing any expectation here is a canonical-format change and
 * requires a new header version plus re-signing every distributed pack.
 */
class PackSigningTest {

    private fun manifest(
        id: String = "sample-knowledge",
        version: String = "0.1.0-sample",
        type: PackType = PackType.KNOWLEDGE,
        region: String? = "UK",
        minAppVersion: String = "0.1.0",
        sizeBytes: Long = 1322,
        sha256: String? = "b2fff229ef56e12139b9e5bb53dde02822d4674bca99ca6ac9bd345bfdecc85c",
        source: String = "bundled-asset:sample-knowledge.txt",
        licence: String = "SAMPLE",
        dependencies: List<String> = emptyList(),
    ) = PackManifest(
        id = id, version = version, type = type, region = region, minAppVersion = minAppVersion,
        sizeBytes = sizeBytes, source = source, licence = licence, sha256 = sha256,
        requiredStorageBytes = sizeBytes, dependencies = dependencies,
    )

    @Test
    fun `canonical form has fixed field order and separators`() {
        val expected = "survivor-pack-manifest/v1\n" +
            "id:16:sample-knowledge\n" +
            "version:12:0.1.0-sample\n" +
            "type:9:KNOWLEDGE\n" +
            "sha256:64:b2fff229ef56e12139b9e5bb53dde02822d4674bca99ca6ac9bd345bfdecc85c\n" +
            "region:2:UK\n" +
            "minAppVersion:5:0.1.0\n" +
            "sizeBytes:4:1322\n"
        assertEquals(expected, PackSigning.canonicalString(manifest()))
    }

    @Test
    fun `null region is distinct from empty region`() {
        val nullRegion = PackSigning.canonicalString(manifest(region = null))
        val emptyRegion = PackSigning.canonicalString(manifest(region = ""))
        assertTrue(nullRegion.contains("region:-1:\n"))
        assertTrue(emptyRegion.contains("region:0:\n"))
        assertNotEquals(nullRegion, emptyRegion)
    }

    @Test
    fun `length prefix counts UTF-8 bytes not characters`() {
        // "é" is 2 UTF-8 bytes, "日本" is 6.
        assertTrue(PackSigning.canonicalString(manifest(region = "é")).contains("region:2:é\n"))
        assertTrue(PackSigning.canonicalString(manifest(region = "日本")).contains("region:6:日本\n"))
    }

    @Test
    fun `content is length-prefixed so separators inside values cannot shift fields`() {
        val crafted = PackSigning.canonicalString(manifest(id = "evil\nregion:2:UK"))
        // The id value is 16 UTF-8 bytes; a length-aware reader consumes the embedded newline
        // as part of the value, so the next field is still version and the real region is last.
        assertTrue(crafted.startsWith("survivor-pack-manifest/v1\nid:16:evil\nregion:2:UK\nversion:12:0.1.0-sample\n"))
        assertTrue(crafted.endsWith("region:2:UK\nminAppVersion:5:0.1.0\nsizeBytes:4:1322\n"))
    }

    @Test
    fun `sha256 is normalised to lower case`() {
        val upper = PackSigning.canonicalString(manifest(sha256 = "B2FFF229EF56E12139B9E5BB53DDE02822D4674BCA99CA6AC9BD345BFDECC85C"))
        val lower = PackSigning.canonicalString(manifest())
        assertEquals(lower, upper)
    }

    @Test
    fun `every signed field changes the canonical bytes`() {
        val base = PackSigning.canonicalString(manifest())
        val variants = listOf(
            manifest(id = "other-pack"),
            manifest(version = "0.1.1-sample"),
            manifest(type = PackType.MODEL),
            manifest(sha256 = "0".repeat(64)),
            manifest(region = null),
            manifest(region = "FR"),
            manifest(minAppVersion = "0.2.0"),
            manifest(sizeBytes = 1323),
        )
        variants.forEach { variant ->
            assertNotEquals("variant must change canonical bytes: $variant", base, PackSigning.canonicalString(variant))
        }
    }

    @Test
    fun `descriptive metadata is not signed`() {
        val base = PackSigning.canonicalString(manifest())
        assertEquals(base, PackSigning.canonicalString(manifest(source = "elsewhere", licence = "other")))
        assertEquals(base, PackSigning.canonicalString(manifest(dependencies = listOf("map-uk"))))
    }

    @Test
    fun `canonical bytes are UTF-8 of the canonical string`() {
        val m = manifest()
        assertEquals(
            PackSigning.canonicalString(m),
            String(PackSigning.canonicalBytes(m), Charsets.UTF_8),
        )
    }
}
