package com.manicpanic82.survivor.data.local

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DeterministicSearch
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.KnowledgeHit
import com.manicpanic82.survivor.domain.KnowledgeQuery
import com.manicpanic82.survivor.domain.KnowledgeRecord
import com.manicpanic82.survivor.domain.KnowledgeRepository
import com.manicpanic82.survivor.domain.ReviewStatus
import com.manicpanic82.survivor.domain.SampleKnowledge
import com.manicpanic82.survivor.domain.Severity
import com.manicpanic82.survivor.domain.computedChecksum
import com.manicpanic82.survivor.data.resources.IntegrityVerifier

/**
 * Stage-3 Room knowledge repository over the existing v1 `knowledge_entries` table (no schema bump,
 * no FTS — see docs/SPIKES.md S5). Search fetches rows, filters region/severity BEFORE scoring, then
 * reuses the pure domain [DeterministicSearch] scoring. Interim storage note: v1 has no
 * contraindications/keywords columns, so those lists are packed into `warningsJson` as a JSON object
 * (`{"warnings":[...],"contraindications":[...],"keywords":[...]}`); `stepsJson` is a JSON string array.
 * A v2 schema should promote them to real columns.
 */
class RoomKnowledgeRepositoryImpl(private val db: SurvivorDatabase) : KnowledgeRepository {

    override suspend fun search(query: KnowledgeQuery): AppResult<List<KnowledgeHit>> = try {
        val rows = db.knowledgeEntryDao().all()
        val records = rows.map { it.toRecord() }
            .filter { query.region == null || it.region.equals(query.region, ignoreCase = true) }
            .filter { query.maxSeverity == null || it.severity.ordinal <= query.maxSeverity.ordinal }
        AppResult.Success(DeterministicSearch.search(query.text, records).take(query.limit.coerceAtLeast(0)))
    } catch (e: Exception) {
        AppResult.Failure(DomainError.CorruptResource)
    }

    override suspend fun record(id: String, version: String): AppResult<KnowledgeRecord> = try {
        val row = db.knowledgeEntryDao().byIdVersion(id, version) ?: db.knowledgeEntryDao().byId(id)
            ?: return AppResult.Failure(DomainError.ValidationDenied)
        val record = row.toRecord()
        val expected = record.computedChecksum()
        if (!IntegrityVerifier.hashesEqual(expected, row.checksum)) {
            AppResult.Failure(DomainError.CorruptResource)
        } else {
            AppResult.Success(record)
        }
    } catch (e: Exception) {
        AppResult.Failure(DomainError.CorruptResource)
    }

    /** Idempotent seed: inserts the SAMPLE pack row only if absent (a REPLACE upsert every
     *  launch would flip a SUPERSEDED seeded row back to ACTIVE and fight the file-pack
     *  installer), and inserts entries only when the table is empty. */
    suspend fun ensureSeeded(now: Long = System.currentTimeMillis()): AppResult<Unit> = try {
        val dao = db.knowledgeEntryDao()
        if (db.packDao().knowledgeByIdVersion(SAMPLE_PACK_ID, SAMPLE_PACK_VERSION) == null) {
            db.packDao().upsertKnowledge(
                KnowledgePackEntity(
                    packId = SAMPLE_PACK_ID, version = SAMPLE_PACK_VERSION, state = "ACTIVE",
                    source = "bundled-seed:SampleKnowledge", licence = "SAMPLE — unreviewed, project-authored placeholder",
                    sha256 = null, sizeBytes = SampleKnowledge.records.sumOf { it.steps.sumOf { s -> s.length } }.toLong(),
                    region = "UK", minAppVersion = "0.1.0", createdAt = now, updatedAt = now,
                ),
            )
        }
        if (dao.count() == 0) {
            SampleKnowledge.records.forEach { rec -> dao.upsert(rec.toEntity(now)) }
        }
        AppResult.Success(Unit)
    } catch (e: Exception) {
        AppResult.Failure(DomainError.CorruptResource)
    }

    private fun KnowledgeRecord.toEntity(now: Long) = KnowledgeEntryEntity(
        entryId = id, packId = SAMPLE_PACK_ID, packVersion = SAMPLE_PACK_VERSION,
        title = title, domain = domain, severity = severity.name, region = region,
        sourceOrg = sourceOrg, reviewStatus = reviewStatus.name,
        stepsJson = KnowledgeEntryCodec.encodeArray(steps),
        warningsJson = KnowledgeEntryCodec.encodeWarnings(this),
        checksum = computedChecksum(), createdAt = now, updatedAt = now,
    )

    private fun KnowledgeEntryEntity.toRecord(): KnowledgeRecord {
        val decoded = KnowledgeEntryCodec.decodeWarnings(warningsJson)
        return KnowledgeRecord(
            id = entryId, version = packVersion, title = title, domain = domain,
            severity = runCatching { Severity.valueOf(severity) }.getOrDefault(Severity.MODERATE),
            sourceOrg = sourceOrg,
            reviewStatus = runCatching { ReviewStatus.valueOf(reviewStatus) }.getOrDefault(ReviewStatus.SAMPLE_UNREVIEWED),
            steps = KnowledgeEntryCodec.decodeArray(stepsJson),
            warnings = decoded.warnings,
            contraindications = decoded.contraindications,
            region = region, keywords = decoded.keywords,
            checksum = checksum,
        )
    }

    companion object {
        const val SAMPLE_PACK_ID = "sample-knowledge"
        const val SAMPLE_PACK_VERSION = "0.1.0"
    }
}

/** Minimal JSON string-array codec (no Android org.json, so it stays JVM-testable). */
internal object KnowledgeEntryCodec {

    data class DecodedWarnings(
        val warnings: List<String> = emptyList(),
        val contraindications: List<String> = emptyList(),
        val keywords: List<String> = emptyList(),
    )

    fun encodeArray(items: List<String>): String =
        items.joinToString(prefix = "[", postfix = "]", separator = ",") { "\"${escape(it)}\"" }

    fun encodeWarnings(record: KnowledgeRecord): String =
        "{\"warnings\":${encodeArray(record.warnings)}," +
            "\"contraindications\":${encodeArray(record.contraindications)}," +
            "\"keywords\":${encodeArray(record.keywords)}}"

    fun decodeArray(json: String): List<String> = extractStrings(json)

    fun decodeWarnings(json: String): DecodedWarnings {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) {
            // Legacy plain-array format: treat as warnings only.
            return DecodedWarnings(warnings = decodeArray(trimmed))
        }
        return DecodedWarnings(
            warnings = extractArrayAfterKey(trimmed, "warnings"),
            contraindications = extractArrayAfterKey(trimmed, "contraindications"),
            keywords = extractArrayAfterKey(trimmed, "keywords"),
        )
    }

    private fun escape(s: String): String = buildString {
        for (c in s) when (c) {
            '\\' -> append("\\\\"); '"' -> append("\\\""); '\n' -> append("\\n")
            '\r' -> append("\\r"); '\t' -> append("\\t"); else -> append(c)
        }
    }

    private fun extractArrayAfterKey(json: String, key: String): List<String> {
        val keyAt = json.indexOf("\"$key\"")
        if (keyAt < 0) return emptyList()
        val open = json.indexOf('[', keyAt)
        if (open < 0) return emptyList()
        var depth = 0
        var inString = false
        var escaped = false
        var i = open
        while (i < json.length) {
            val c = json[i]
            if (inString) {
                if (escaped) escaped = false else if (c == '\\') escaped = true else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '[' -> depth++
                ']' -> { depth--; if (depth == 0) return extractStrings(json.substring(open, i + 1)) }
            }
            i++
        }
        return extractStrings(json.substring(open))
    }

    private fun extractStrings(s: String): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            if (s[i] != '"') { i++; continue }
            val sb = StringBuilder()
            i++
            while (i < s.length) {
                val c = s[i]
                if (c == '\\' && i + 1 < s.length) {
                    when (s[i + 1]) {
                        'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                        '"' -> sb.append('"'); '\\' -> sb.append('\\')
                        else -> sb.append(s[i + 1])
                    }
                    i += 2
                } else if (c == '"') {
                    i++; break
                } else {
                    sb.append(c); i++
                }
            }
            out.add(sb.toString())
        }
        return out
    }
}
