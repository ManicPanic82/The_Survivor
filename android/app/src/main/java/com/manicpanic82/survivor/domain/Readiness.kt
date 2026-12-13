package com.manicpanic82.survivor.domain

/**
 * Status of a single readiness resource check.
 */
enum class ReadinessStatus {
    PASS,
    WARN,
    FAIL,
    UNKNOWN
}

/**
 * Result row for a single readiness resource.
 *
 * @property resourceKey Stable identifier (e.g. "model", "knowledge", "maps")
 * @property displayName Human-readable name shown to the user
 * @property status Current status
 * @property detail Concrete detail string (never generic) e.g. "v12 · verified 3 Nov", "1.2 GB free", "±40 m"
 * @property lastCheckedAt Epoch millis of last successful check, null if never checked
 */
data class ReadinessRow(
    val resourceKey: String,
    val displayName: String,
    val status: ReadinessStatus,
    val detail: String,
    val lastCheckedAt: Long? = null
)

/**
 * Snapshot of all capability/resource states used to compute readiness.
 * This is a plain data holder; the calculator is pure and testable.
 */
data class CapabilitySnapshot(
    val modelInstalled: Boolean = false,
    val modelLoadable: Boolean = false,
    val modelVersion: String? = null,
    val modelCheckedAt: Long? = null,
    val knowledgePackPresent: Boolean = false,
    val knowledgePackValid: Boolean = false,
    val knowledgePackVersion: String? = null,
    val knowledgeCheckedAt: Long? = null,
    val mapsPresent: Boolean = false,
    val mapsRegion: String? = null,
    val mapsCheckedAt: Long? = null,
    val gpsCapable: Boolean? = null, // null = unknown
    val gpsDetail: String? = null,
    val gpsCheckedAt: Long? = null,
    val compassCapable: Boolean? = null,
    val compassDetail: String? = null,
    val compassCheckedAt: Long? = null,
    val storageFreeGb: Double? = null,
    val storageCheckedAt: Long? = null,
    val batteryPercent: Int? = null,
    val batteryCheckedAt: Long? = null,
    val lastSelfTestAt: Long? = null
)

/**
 * Output of the readiness calculation.
 *
 * @property rows One row per checked resource (7 rows for this stage)
 * @property summary Derived human summary, e.g. "2 of 7 ready — maps missing"
 */
data class ReadinessReport(
    val rows: List<ReadinessRow>,
    val summary: String
)

/**
 * Pure calculator that derives readiness rows from a [CapabilitySnapshot].
 *
 * The summary is never a generic "offline ready". It always reports
 * the count and names the missing essentials.
 */
object ReadinessCalculator {

    fun calculate(snapshot: CapabilitySnapshot): ReadinessReport {
        val rows = listOf(
            modelRow(snapshot),
            knowledgeRow(snapshot),
            mapsRow(snapshot),
            gpsRow(snapshot),
            storageRow(snapshot),
            batteryRow(snapshot),
            lastCheckRow(snapshot)
        )
        return ReadinessReport(
            rows = rows,
            summary = summarize(rows)
        )
    }

    private fun modelRow(s: CapabilitySnapshot): ReadinessRow = when {
        !s.modelInstalled -> ReadinessRow(
            resourceKey = "model",
            displayName = "AI model",
            status = ReadinessStatus.FAIL,
            detail = s.modelVersion?.let { "Not installed" } ?: "Not installed",
            lastCheckedAt = s.modelCheckedAt
        )
        !s.modelLoadable -> ReadinessRow(
            resourceKey = "model",
            displayName = "AI model",
            status = ReadinessStatus.FAIL,
            detail = "Installed${s.modelVersion?.let { " v$it" } ?: ""} but failed to load",
            lastCheckedAt = s.modelCheckedAt
        )
        else -> ReadinessRow(
            resourceKey = "model",
            displayName = "AI model",
            status = ReadinessStatus.PASS,
            detail = "Installed${s.modelVersion?.let { " v$it" } ?: ""} · loadable",
            lastCheckedAt = s.modelCheckedAt
        )
    }

    private fun knowledgeRow(s: CapabilitySnapshot): ReadinessRow = when {
        !s.knowledgePackPresent -> ReadinessRow(
            resourceKey = "knowledge",
            displayName = "Knowledge pack",
            status = ReadinessStatus.FAIL,
            detail = "Not installed",
            lastCheckedAt = s.knowledgeCheckedAt
        )
        !s.knowledgePackValid -> ReadinessRow(
            resourceKey = "knowledge",
            displayName = "Knowledge pack",
            status = ReadinessStatus.FAIL,
            detail = "Installed${s.knowledgePackVersion?.let { " v$it" } ?: ""} but failed validation",
            lastCheckedAt = s.knowledgeCheckedAt
        )
        else -> ReadinessRow(
            resourceKey = "knowledge",
            displayName = "Knowledge pack",
            status = ReadinessStatus.PASS,
            detail = "v${s.knowledgePackVersion ?: "?"} · verified",
            lastCheckedAt = s.knowledgeCheckedAt
        )
    }

    private fun mapsRow(s: CapabilitySnapshot): ReadinessRow = when {
        !s.mapsPresent -> ReadinessRow(
            resourceKey = "maps",
            displayName = "Offline maps",
            status = ReadinessStatus.FAIL,
            detail = "No map pack installed",
            lastCheckedAt = s.mapsCheckedAt
        )
        else -> ReadinessRow(
            resourceKey = "maps",
            displayName = "Offline maps",
            status = ReadinessStatus.PASS,
            detail = s.mapsRegion?.let { "Region: $it" } ?: "Map pack present",
            lastCheckedAt = s.mapsCheckedAt
        )
    }

    private fun gpsRow(s: CapabilitySnapshot): ReadinessRow = when (s.gpsCapable) {
        true -> ReadinessRow(
            resourceKey = "gps",
            displayName = "GPS",
            status = ReadinessStatus.PASS,
            detail = s.gpsDetail ?: "GPS capable",
            lastCheckedAt = s.gpsCheckedAt
        )
        false -> ReadinessRow(
            resourceKey = "gps",
            displayName = "GPS",
            status = ReadinessStatus.FAIL,
            detail = s.gpsDetail ?: "GPS unavailable",
            lastCheckedAt = s.gpsCheckedAt
        )
        null -> ReadinessRow(
            resourceKey = "gps",
            displayName = "GPS",
            status = ReadinessStatus.UNKNOWN,
            detail = s.gpsDetail ?: "Not checked",
            lastCheckedAt = s.gpsCheckedAt
        )
    }

    private fun storageRow(s: CapabilitySnapshot): ReadinessRow {
        val free = s.storageFreeGb
        return when {
            free == null -> ReadinessRow(
                resourceKey = "storage",
                displayName = "Storage",
                status = ReadinessStatus.UNKNOWN,
                detail = "Not checked",
                lastCheckedAt = s.storageCheckedAt
            )
            free < 0.5 -> ReadinessRow(
                resourceKey = "storage",
                displayName = "Storage",
                status = ReadinessStatus.FAIL,
                detail = "Only %.1f GB free".format(free),
                lastCheckedAt = s.storageCheckedAt
            )
            free < 2.0 -> ReadinessRow(
                resourceKey = "storage",
                displayName = "Storage",
                status = ReadinessStatus.WARN,
                detail = "%.1f GB free — low".format(free),
                lastCheckedAt = s.storageCheckedAt
            )
            else -> ReadinessRow(
                resourceKey = "storage",
                displayName = "Storage",
                status = ReadinessStatus.PASS,
                detail = "%.1f GB free".format(free),
                lastCheckedAt = s.storageCheckedAt
            )
        }
    }

    private fun batteryRow(s: CapabilitySnapshot): ReadinessRow {
        val pct = s.batteryPercent
        return when {
            pct == null -> ReadinessRow(
                resourceKey = "battery",
                displayName = "Battery",
                status = ReadinessStatus.UNKNOWN,
                detail = "Not checked",
                lastCheckedAt = s.batteryCheckedAt
            )
            pct < 10 -> ReadinessRow(
                resourceKey = "battery",
                displayName = "Battery",
                status = ReadinessStatus.FAIL,
                detail = "$pct% — critical",
                lastCheckedAt = s.batteryCheckedAt
            )
            pct < 20 -> ReadinessRow(
                resourceKey = "battery",
                displayName = "Battery",
                status = ReadinessStatus.WARN,
                detail = "$pct% — low",
                lastCheckedAt = s.batteryCheckedAt
            )
            else -> ReadinessRow(
                resourceKey = "battery",
                displayName = "Battery",
                status = ReadinessStatus.PASS,
                detail = "$pct%",
                lastCheckedAt = s.batteryCheckedAt
            )
        }
    }

    private fun lastCheckRow(s: CapabilitySnapshot): ReadinessRow {
        val at = s.lastSelfTestAt
        return if (at == null) {
            ReadinessRow(
                resourceKey = "lastcheck",
                displayName = "Last self-test",
                status = ReadinessStatus.UNKNOWN,
                detail = "Never run",
                lastCheckedAt = null
            )
        } else {
            ReadinessRow(
                resourceKey = "lastcheck",
                displayName = "Last self-test",
                status = ReadinessStatus.PASS,
                detail = "Completed",
                lastCheckedAt = at
            )
        }
    }

    private fun summarize(rows: List<ReadinessRow>): String {
        val ready = rows.count { it.status == ReadinessStatus.PASS }
        val total = rows.size
        val failedNames = rows
            .filter { it.status == ReadinessStatus.FAIL }
            .map { shortName(it.resourceKey) }
        val missing = when {
            failedNames.isEmpty() -> ""
            failedNames.size == 1 -> " — ${failedNames.single()} missing"
            else -> " — ${failedNames.joinToString(", ")} missing"
        }
        return "$ready of $total ready$missing"
    }

    private fun shortName(key: String): String = when (key) {
        "model" -> "model"
        "knowledge" -> "knowledge pack"
        "maps" -> "maps"
        "gps" -> "GPS"
        "compass" -> "compass"
        "storage" -> "storage"
        "battery" -> "battery"
        "lastcheck" -> "self-test"
        else -> key
    }
}
