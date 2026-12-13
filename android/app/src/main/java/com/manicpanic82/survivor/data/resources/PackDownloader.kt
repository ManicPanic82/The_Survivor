package com.manicpanic82.survivor.data.resources

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

interface PackDownloader {
    /** Download (resuming from [resumeFromBytes] via Range) into [dest]. Returns etag. */
    suspend fun download(url: String, dest: File, resumeFromBytes: Long = 0L, etag: String? = null): String?
}

class HttpPackDownloader : PackDownloader {
    override suspend fun download(url: String, dest: File, resumeFromBytes: Long, etag: String?): String? =
        withContext(Dispatchers.IO) {
            dest.parentFile?.mkdirs()
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 30_000
                if (resumeFromBytes > 0) setRequestProperty("Range", "bytes=$resumeFromBytes-")
                if (!etag.isNullOrBlank()) setRequestProperty("If-Range", etag)
            }
            try {
                val newEtag = conn.getHeaderField("ETag")
                val append = resumeFromBytes > 0 && conn.responseCode == HttpURLConnection.HTTP_PARTIAL
                conn.inputStream.use { input ->
                    java.io.FileOutputStream(dest, append).use { out ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                        }
                        out.flush()
                    }
                }
                newEtag
            } finally { conn.disconnect() }
        }
}
