package com.manicpanic82.survivor.domain.camera

import java.io.File

/**
 * Local photo storage helper (ROADMAP Phase 10). Pure java.io only — deliberately
 * separate from the AndroidX capture class so it is JVM-testable with a temp dir.
 * Photos live under the app files dir and are never uploaded by this helper.
 */
class PhotoStore(
    val dir: File,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    /** Create the photos directory if needed and return it. */
    fun ensureDir(): File {
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * A fresh, unique photo file name for [atMs] (default: now). If
     * `photo-<ts>.jpg` already exists, suffixes `-1`, `-2`, ... are tried until
     * an unused name is found. The file itself is not created here — the
     * capture stack writes it.
     */
    fun newPhotoFile(atMs: Long = nowMs()): File {
        ensureDir()
        var candidate = File(dir, "photo-$atMs.jpg")
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(dir, "photo-$atMs-$suffix.jpg")
            suffix++
        }
        return candidate
    }

    /** All photo files currently stored, oldest name first (stable, testable order). */
    fun listPhotos(): List<File> {
        ensureDir()
        return dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
    }

    fun count(): Int = listPhotos().size

    fun totalBytes(): Long = listPhotos().sumOf { it.length() }
}
