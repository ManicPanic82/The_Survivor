package com.manicpanic82.survivor.data.resources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IntegrityVerifierTest {
    @Test fun `known sha256 vectors`() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", IntegrityVerifier.sha256(ByteArray(0)))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", IntegrityVerifier.sha256("abc".toByteArray()))
    }
    @Test fun `verify file and reject corrupt truncated`() {
        val dir = createTempDir(); val f = File(dir, "payload.bin"); f.writeBytes("abc".toByteArray())
        assertTrue(IntegrityVerifier.verify(f, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"))
        assertFalse(IntegrityVerifier.verify(f, "0000000000000000000000000000000000000000000000000000000000000000"))
        f.writeBytes("ab".toByteArray())
        assertFalse(IntegrityVerifier.verify(f, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"))
        assertFalse(IntegrityVerifier.hashesEqual("abc", "abcd"))
        assertTrue(IntegrityVerifier.hashesEqual("ABC", "abc"))
        dir.deleteRecursively()
    }
}
