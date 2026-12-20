package com.manicpanic82.survivor.domain.resources

enum class PackType { KNOWLEDGE, MODEL, MAP, ROUTING, SPEECH, RESOURCE }
enum class SignatureStatus { UNVERIFIED, VERIFIED, INVALID }
enum class PackState { DOWNLOADING, VERIFYING, INSTALLED, ACTIVE, SUPERSEDED, CORRUPT, INCOMPATIBLE, STAGED }

/**
 * Manifest per ROADMAP §9 / plan §4.
 *
 * [signature] is the optional Base64 DER ECDSA P-256 (SHA256withECDSA) signature over
 * [PackSigning.canonicalBytes]. It is an input only: the effective [SignatureStatus] is
 * computed by `PackSignatureVerifier` at install time and persisted on [PackInstallRecord],
 * never trusted from the manifest itself. Unsigned manifests stay UNVERIFIED (checksum-only).
 */
data class PackManifest(
    val id: String,
    val version: String,
    val type: PackType,
    val region: String?,
    val minAppVersion: String,
    val sizeBytes: Long,
    val source: String,
    val licence: String,
    val sha256: String? = null,
    val requiredStorageBytes: Long = sizeBytes,
    val dependencies: List<String> = emptyList(),
    val signature: String? = null,
)

data class PackInstallRecord(
    val packId: String,
    val version: String,
    val type: PackType,
    val state: PackState,
    val source: String,
    val licence: String,
    val sha256: String?,
    val sizeBytes: Long,
    val region: String?,
    val minAppVersion: String,
    val installedPath: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val lastValidatedAt: Long? = null,
    val reviewedAt: Long? = null,
    val expiresAt: Long? = null,
    val signatureStatus: SignatureStatus = SignatureStatus.UNVERIFIED,
    val failureReason: String? = null,
)

/**
 * A missing ACTIVE record, or one with no sha256/installedPath, is only the DB seed (or nothing):
 * the bundled sample file pack still has to be installed and the seed row demoted.
 */
fun PackInstallRecord?.needsBundledSampleInstall(): Boolean =
    this == null || sha256 == null || installedPath == null

data class SyncItem(
    val idempotencyKey: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val baseVersion: Long,
    val isEmergencyData: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class ConflictDecision { APPLY_REMOTE, KEEP_LOCAL, DUPLICATE_IGNORED }

/**
 * Pure conflict policy (ROADMAP §4.3): local emergency data always wins;
 * remote-newer wins for non-emergency; duplicate idempotencyKey ignored.
 */
object SyncConflictPolicy {
    fun decide(local: SyncItem?, remote: SyncItem): ConflictDecision {
        if (local == null) return ConflictDecision.APPLY_REMOTE
        if (local.idempotencyKey == remote.idempotencyKey) return ConflictDecision.DUPLICATE_IGNORED
        if (local.isEmergencyData) return ConflictDecision.KEEP_LOCAL
        return if (remote.updatedAt > local.updatedAt) ConflictDecision.APPLY_REMOTE else ConflictDecision.KEEP_LOCAL
    }
    fun isDuplicate(existingKeys: Set<String>, candidateKey: String): Boolean = candidateKey in existingKeys
}

/** Pure storage budget check. */
object StorageBudgetPolicy {
    fun canInstall(freeBytes: Long, neededBytes: Long, budgetBytes: Long, alreadyUsedBytes: Long = 0L): Boolean =
        neededBytes >= 0 && freeBytes >= neededBytes && (alreadyUsedBytes + neededBytes) <= budgetBytes

    fun canInstallMb(freeBytes: Long, neededBytes: Long, budgetMb: Int, alreadyUsedBytes: Long = 0L): Boolean =
        canInstall(freeBytes, neededBytes, budgetMb.toLong() * 1024L * 1024L, alreadyUsedBytes)
}
