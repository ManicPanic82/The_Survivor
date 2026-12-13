package com.manicpanic82.survivor.domain.backup

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Local backup files (pure java.io, JVM-testable with a temp dir like PhotoStore).
 * Files live under the app files dir `exports/` and are never uploaded by this
 * helper; sharing out of the app is an explicit user action (ACTION_SEND).
 */
class BackupFileStore(
    val dir: File,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    fun ensureDir(): File {
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /** `survivor-backup-<yyyyMMdd-HHmmss>.json` in UTC for [atEpochMs]. */
    fun fileNameFor(atEpochMs: Long): String {
        val format = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return "survivor-backup-${format.format(Date(atEpochMs))}.json"
    }

    /**
     * Write [text] as a new backup file for [atEpochMs] (default: now). If the
     * timestamped name already exists (two exports within the same second),
     * suffixes `-1`, `-2`, ... are tried until an unused name is found.
     */
    fun writeNew(text: String, atEpochMs: Long = nowMs()): File {
        ensureDir()
        val base = fileNameFor(atEpochMs)
        var candidate = File(dir, base)
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(dir, base.removeSuffix(".json") + "-$suffix.json")
            suffix++
        }
        candidate.writeText(text, Charsets.UTF_8)
        return candidate
    }

    /** All backup files currently stored, oldest name first (stable, testable order). */
    fun listBackups(): List<File> {
        ensureDir()
        return dir.listFiles()?.filter { it.isFile && it.name.startsWith("survivor-backup-") }?.sortedBy { it.name }
            ?: emptyList()
    }

    fun count(): Int = listBackups().size
}
