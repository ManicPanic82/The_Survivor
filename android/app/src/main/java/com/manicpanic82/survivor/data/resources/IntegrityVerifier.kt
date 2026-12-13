package com.manicpanic82.survivor.data.resources

import java.io.File
import java.security.MessageDigest

object IntegrityVerifier {
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Constant-time-ish comparison (no early exit on content). */
    fun hashesEqual(expected: String?, actual: String?): Boolean {
        if (expected.isNullOrBlank() || actual.isNullOrBlank()) return false
        val a = expected.lowercase().toByteArray(Charsets.UTF_8)
        val b = actual.lowercase().toByteArray(Charsets.UTF_8)
        var diff = a.size xor b.size
        val max = maxOf(a.size, b.size)
        for (i in 0 until max) {
            val av = if (i < a.size) a[i].toInt() else 0
            val bv = if (i < b.size) b[i].toInt() else 0
            diff = diff or (av xor bv)
        }
        return diff == 0
    }

    fun verify(file: File, expectedSha256: String?): Boolean =
        file.exists() && expectedSha256 != null && hashesEqual(expectedSha256, sha256(file))
}
