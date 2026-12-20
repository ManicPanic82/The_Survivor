package com.manicpanic82.survivor.data.resources

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.PackRepositoryPort
import com.manicpanic82.survivor.domain.resources.PackManifest
import com.manicpanic82.survivor.domain.resources.PackSignatureVerifier
import com.manicpanic82.survivor.domain.resources.PackState
import com.manicpanic82.survivor.domain.resources.SignatureStatus
import com.manicpanic82.survivor.domain.resources.StorageBudgetPolicy
import com.manicpanic82.survivor.domain.resources.TrustedPackKeys
import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import java.io.File

/**
 * File-based pack installer: staged dir -> verify sha+size+signature+deps+storage -> atomic rename
 * to active dir -> previous ACTIVE retained as SUPERSEDED fallback (dirs kept).
 * On failure the new version is quarantined (record CORRUPT/INCOMPATIBLE); previous untouched.
 *
 * Signature policy (D6b): a manifest signature is checked against [trustedPackPublicKeyBase64]
 * (one project-controlled ECDSA P-256 key embedded in the app). A valid signature installs as
 * VERIFIED, an invalid one is rejected as INVALID, and an unsigned pack installs as UNVERIFIED
 * (checksum-only, pre-signing behaviour) so the bundled SAMPLE pack keeps working.
 */
class PackInstaller(
    private val packsRoot: File,
    private val packRepository: PackRepositoryPort? = null,
    private val freeBytesProvider: () -> Long = { packsRoot.usableSpace },
    private val installedCheck: (String) -> Boolean = { true },
    private val trustedPackPublicKeyBase64: String? = TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64,
) {
    fun activeDir(packId: String, version: String): File = File(File(packsRoot, safe(packId)), safe(version))
    fun stagingDir(packId: String, version: String): File = File(File(packsRoot, ".staging"), "${safe(packId)}-${safe(version)}")

    suspend fun installFromStaged(manifest: PackManifest, now: Long = System.currentTimeMillis()): AppResult<Unit> {
        val staged = stagingDir(manifest.id, manifest.version)
        if (!staged.exists()) {
            record(manifest, PackState.CORRUPT, null, now, "Staged pack missing", SignatureStatus.UNVERIFIED)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        // Storage budget first: refuse before touching anything.
        if (!StorageBudgetPolicy.canInstall(freeBytesProvider(), manifest.requiredStorageBytes, Long.MAX_VALUE)) {
            record(manifest, PackState.INCOMPATIBLE, null, now, "Insufficient free storage", SignatureStatus.UNVERIFIED)
            return AppResult.Failure(DomainError.StorageExhausted)
        }
        // Payload file at staging root: payload.bin preferred, else single file / dir marker.
        val payload = payloadFile(staged)
        if (payload == null) {
            record(manifest, PackState.CORRUPT, null, now, "No payload in staging", SignatureStatus.UNVERIFIED)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        if (manifest.sizeBytes > 0 && payload.length() != manifest.sizeBytes) {
            record(manifest, PackState.CORRUPT, payload.absolutePath, now, "Size mismatch expected ${manifest.sizeBytes} got ${payload.length()}", SignatureStatus.UNVERIFIED)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        if (manifest.sha256 != null && !IntegrityVerifier.verify(payload, manifest.sha256)) {
            record(manifest, PackState.CORRUPT, payload.absolutePath, now, "SHA-256 mismatch", SignatureStatus.UNVERIFIED)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        // Signature binds the manifest fields (id/version/type/sha256/region/minAppVersion/size),
        // so it is checked after the payload digest matches. Unsigned = UNVERIFIED, never rejected.
        val signatureStatus = PackSignatureVerifier.verify(manifest, trustedPackPublicKeyBase64)
        if (signatureStatus == SignatureStatus.INVALID) {
            record(manifest, PackState.CORRUPT, payload.absolutePath, now, "Pack signature INVALID", SignatureStatus.INVALID)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        val missing = manifest.dependencies.filterNot { installedCheck(it) }
        if (missing.isNotEmpty()) {
            record(manifest, PackState.INCOMPATIBLE, payload.absolutePath, now, "Missing dependencies: ${missing.joinToString(",")}", signatureStatus)
            return AppResult.Failure(DomainError.CorruptResource)
        }
        // Atomic-ish activation: rename staged dir to version dir, then flip records.
        val dest = activeDir(manifest.id, manifest.version)
        dest.parentFile?.mkdirs()
        if (dest.exists()) dest.deleteRecursively()
        val moved = staged.renameTo(dest)
        if (!moved) {
            // Fallback copy (cross-filesystem in tests is same fs, so rarely hit)
            dest.mkdirs()
            payload.copyTo(File(dest, payload.name), overwrite = true)
            staged.deleteRecursively()
        }
        // Demote previous ACTIVE versions of same pack to SUPERSEDED (dirs retained).
        packRepository?.all()?.filter { it.packId == manifest.id && it.state == PackState.ACTIVE && it.version != manifest.version }
            ?.forEach { prev -> packRepository.record(prev.copy(state = PackState.SUPERSEDED, updatedAt = now)) }
        record(manifest, PackState.ACTIVE, dest.absolutePath, now, null, signatureStatus)
        return AppResult.Success(Unit)
    }

    private fun payloadFile(staged: File): File? {
        val named = File(staged, "payload.bin")
        if (named.exists()) return named
        val files = staged.listFiles()?.filter { it.isFile } ?: return null
        return files.firstOrNull()
    }

    private suspend fun record(
        m: PackManifest,
        state: PackState,
        path: String?,
        now: Long,
        reason: String?,
        signatureStatus: SignatureStatus,
    ) {
        packRepository?.record(
            PackInstallRecord(
                packId = m.id, version = m.version, type = m.type, state = state, source = m.source,
                licence = m.licence, sha256 = m.sha256, sizeBytes = m.sizeBytes, region = m.region,
                minAppVersion = m.minAppVersion, installedPath = path, createdAt = now, updatedAt = now,
                lastValidatedAt = if (state == PackState.ACTIVE) now else null,
                signatureStatus = signatureStatus, failureReason = reason,
            )
        )
    }

    companion object { internal fun safe(s: String): String = s.replace(Regex("[^A-Za-z0-9._-]"), "_") }
}
