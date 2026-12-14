package com.freedom.player.feature.networkstorage.download

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.PrivacyModeBlockedException
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

object RemoteMediaDownloader {

    private val downloadClient = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun downloadMediaFile(
        context: Context,
        item: RemoteMediaItem,
        storageManager: NetworkStorageManager,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("Remote Media Download")
            val streamRes = storageManager.resolveStreamUri(item)
            val streamUri = streamRes.getOrThrow()

            val downloadDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "FreedomPlayer"
            ).also { it.mkdirs() }

            val targetFile = getNonCollidingTargetFile(downloadDir, item.name)
            val tempFile = File(downloadDir, "${targetFile.name}.download")

            val reqBuilder = Request.Builder().get()
            val parsedUri = runCatching { URI(streamUri) }.getOrNull()
            val rawUserInfo = parsedUri?.rawUserInfo
            if (!rawUserInfo.isNullOrBlank()) {
                val user = URLDecoder.decode(rawUserInfo.substringBefore(':'), "UTF-8")
                val pass = URLDecoder.decode(rawUserInfo.substringAfter(':', ""), "UTF-8")
                val cleanUrl = URI(
                    parsedUri.scheme,
                    null,
                    parsedUri.host,
                    parsedUri.port,
                    parsedUri.rawPath,
                    parsedUri.rawQuery,
                    parsedUri.rawFragment
                ).toASCIIString()
                reqBuilder.url(cleanUrl).header("Authorization", Credentials.basic(user, pass))
            } else {
                reqBuilder.url(streamUri)
            }
            val request = reqBuilder.build()
            val response = downloadClient.newCall(request).execute()

            if (!response.isSuccessful) {
                response.close()
                throw IllegalStateException("Server returned HTTP ${response.code} when downloading ${item.name}")
            }

            val body = response.body ?: throw IllegalStateException("Empty response body from server")
            val totalBytes = if (item.sizeBytes > 0) item.sizeBytes else body.contentLength()

            var bytesCopied = 0L
            body.byteStream().use { input: InputStream ->
                FileOutputStream(tempFile).use { output: FileOutputStream ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var lastUpdate = System.currentTimeMillis()
                    while (input.read(buffer).also { read = it } != -1) {
                        if (!NetworkPrivacyGate.isAllowed()) {
                            runCatching { tempFile.delete() }
                            throw PrivacyModeBlockedException("Remote Media Download aborted: 100% Offline Privacy Mode activated")
                        }
                        output.write(buffer, 0, read)
                        bytesCopied += read
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 100) {
                            onProgress(bytesCopied, totalBytes)
                            lastUpdate = now
                        }
                    }
                    output.flush()
                }
            }
            response.close()

            // Rename .download to final file
            if (tempFile.exists()) {
                if (targetFile.exists()) targetFile.delete()
                tempFile.renameTo(targetFile)
            }

            onProgress(bytesCopied, bytesCopied)

            // Trigger Android Media Scanner so it appears in FreedomPlayer's Local Media tab immediately!
            MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(targetFile.absolutePath),
                null,
                null
            )

            targetFile
        }
    }

    private fun getNonCollidingTargetFile(destDir: File, originalName: String): File {
        val candidate = File(destDir, originalName)
        if (!candidate.exists()) return candidate

        val nameWithoutExt = originalName.substringBeforeLast(".")
        val ext = originalName.substringAfterLast(".", "")
        val extSuffix = if (ext.isNotEmpty()) ".$ext" else ""

        var counter = 1
        while (true) {
            val numberedFile = File(destDir, "$nameWithoutExt ($counter)$extSuffix")
            if (!numberedFile.exists()) return numberedFile
            counter++
        }
    }
}
