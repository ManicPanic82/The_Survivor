package com.manicpanic82.survivor.data.resources

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.manicpanic82.survivor.SurvivorApplication
import com.manicpanic82.survivor.domain.resources.PackManifest
import com.manicpanic82.survivor.domain.resources.PackType
import java.io.File
import java.util.concurrent.TimeUnit

class PackDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as SurvivorApplication).container
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val packId = inputData.getString(KEY_PACK_ID) ?: return Result.failure()
        val version = inputData.getString(KEY_VERSION) ?: return Result.failure()
        val sha = inputData.getString(KEY_SHA)
        val staging = container.packInstaller.stagingDir(packId, version)
        staging.mkdirs()
        val dest = File(staging, "payload.bin")
        val already = if (dest.exists()) dest.length() else 0L
        return try {
            val etag = container.packDownloader.download(url, dest, resumeFromBytes = already, etag = inputData.getString(KEY_ETAG))
            val manifest = PackManifest(
                id = packId, version = version, type = PackType.KNOWLEDGE, region = inputData.getString(KEY_REGION),
                minAppVersion = inputData.getString(KEY_MIN_APP) ?: "0.1.0",
                sizeBytes = dest.length(), source = url, licence = inputData.getString(KEY_LICENCE) ?: "unknown",
                sha256 = sha, requiredStorageBytes = dest.length(), signature = inputData.getString(KEY_SIGNATURE),
            )
            when (container.packInstaller.installFromStaged(manifest)) {
                is com.manicpanic82.survivor.domain.AppResult.Success -> Result.success(
                    Data.Builder().putString(KEY_ETAG, etag).build())
                else -> Result.retry()
            }
        } catch (e: Exception) {
            if (isStopped) Result.failure() else Result.retry()
        }
    }

    companion object {
        const val KEY_URL = "url"; const val KEY_PACK_ID = "packId"; const val KEY_VERSION = "version"
        const val KEY_SHA = "sha256"; const val KEY_ETAG = "etag"; const val KEY_REGION = "region"
        const val KEY_MIN_APP = "minAppVersion"; const val KEY_LICENCE = "licence"; const val KEY_SIGNATURE = "signature"
        fun uniqueName(packId: String, version: String) = "pack-$packId-$version"
    }
}

fun enqueuePackDownload(
    context: Context, url: String, manifest: PackManifest, etag: String? = null, bytesDownloaded: Long = 0L,
) {
    val data = Data.Builder()
        .putString(PackDownloadWorker.KEY_URL, url)
        .putString(PackDownloadWorker.KEY_PACK_ID, manifest.id)
        .putString(PackDownloadWorker.KEY_VERSION, manifest.version)
        .putString(PackDownloadWorker.KEY_SHA, manifest.sha256)
        .putString(PackDownloadWorker.KEY_ETAG, etag)
        .putString(PackDownloadWorker.KEY_REGION, manifest.region)
        .putString(PackDownloadWorker.KEY_MIN_APP, manifest.minAppVersion)
        .putString(PackDownloadWorker.KEY_LICENCE, manifest.licence)
        .putString(PackDownloadWorker.KEY_SIGNATURE, manifest.signature)
        .build()
    val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val request = OneTimeWorkRequestBuilder<PackDownloadWorker>()
        .setInputData(data)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context.applicationContext)
        .enqueueUniqueWork(PackDownloadWorker.uniqueName(manifest.id, manifest.version), ExistingWorkPolicy.KEEP, request)
}
