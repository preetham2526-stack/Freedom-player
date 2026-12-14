package com.freedom.player.core.network.youtube

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.os.Environment
import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

/**
 * Privacy-gated YouTube downloader supporting muxed MP4, DASH 1080p+/4K (with on-device MediaMuxer),
 * and Audio-Only (.m4a) downloads into Downloads/FreedomPlayer/.
 */
object YouTubeDownloaderService {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun downloadYouTubeMedia(
        context: Context,
        resolved: YouTubeResolvedVideo,
        quality: YouTubeQualityOption?, // null = Audio Only (.m4a)
        onProgress: (percent: Int, status: String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("YouTube download")

            val downloadDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "FreedomPlayer"
            ).also { it.mkdirs() }

            val baseTitle = sanitizeFilename(resolved.title).ifBlank { "YouTube_${resolved.videoId}" }

            val targetFile: File = if (quality == null) {
                val audioUrl = resolved.audioOnlyUrl
                    ?: resolved.qualities.firstNotNullOfOrNull { it.audioUrl }
                    ?: throw IllegalStateException("No audio stream available for download")
                val out = nonCollidingFile(downloadDir, "${baseTitle}_Audio.m4a")
                val tmp = File(downloadDir, "${out.name}.part")
                try {
                    downloadUrlToFile(audioUrl, tmp) { pct ->
                        onProgress(pct, "Downloading audio ($pct%)")
                    }
                    if (!tmp.renameTo(out)) {
                        tmp.copyTo(out, overwrite = true)
                        tmp.delete()
                    }
                    out
                } catch (e: Throwable) {
                    tmp.delete()
                    throw e
                }
            } else if (quality.isMuxed || quality.audioUrl.isNullOrBlank()) {
                val out = nonCollidingFile(downloadDir, "${baseTitle}_${quality.label}.mp4")
                val tmp = File(downloadDir, "${out.name}.part")
                try {
                    downloadUrlToFile(quality.videoUrl, tmp) { pct ->
                        onProgress(pct, "Downloading ${quality.label} ($pct%)")
                    }
                    if (!tmp.renameTo(out)) {
                        tmp.copyTo(out, overwrite = true)
                        tmp.delete()
                    }
                    out
                } catch (e: Throwable) {
                    tmp.delete()
                    throw e
                }
            } else {
                // DASH high-resolution: download MP4-compatible video + M4A audio, then mux on-device
                val videoUrl = quality.mp4VideoUrl ?: quality.videoUrl
                val audioUrl = resolved.audioOnlyUrl ?: quality.audioUrl!!
                val out = nonCollidingFile(downloadDir, "${baseTitle}_${quality.label}.mp4")
                val tmpVideo = File(downloadDir, "${out.name}.vid.part")
                val tmpAudio = File(downloadDir, "${out.name}.aud.part")
                val tmpMuxed = File(downloadDir, "${out.name}.mux.part")
                try {
                    downloadUrlToFile(videoUrl, tmpVideo) { pct ->
                        onProgress((pct * 0.70f).toInt(), "Downloading video (${pct}%)")
                    }
                    downloadUrlToFile(audioUrl, tmpAudio) { pct ->
                        onProgress(70 + (pct * 0.20f).toInt(), "Downloading audio (${pct}%)")
                    }
                    onProgress(92, "Muxing ${quality.label} MP4...")
                    muxMp4VideoAndAudio(tmpVideo, tmpAudio, tmpMuxed)
                    if (!tmpMuxed.renameTo(out)) {
                        tmpMuxed.copyTo(out, overwrite = true)
                        tmpMuxed.delete()
                    }
                    out
                } catch (e: Throwable) {
                    tmpMuxed.delete()
                    throw e
                } finally {
                    tmpVideo.delete()
                    tmpAudio.delete()
                }
            }

            MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(targetFile.absolutePath),
                null,
                null
            )
            onProgress(100, "Saved to Downloads/FreedomPlayer/${targetFile.name}")
            targetFile
        }
    }

    private fun downloadUrlToFile(
        url: String,
        dest: File,
        onPercent: (Int) -> Unit
    ) {
        NetworkPrivacyGate.assertAllowed("YouTube download")
        val req = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Firefox/128.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Download failed with HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty stream body")
            val total = body.contentLength()
            var copied = 0L
            var lastReported = -1
            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        NetworkPrivacyGate.assertAllowed("YouTube download")
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        copied += read
                        if (total > 0) {
                            val pct = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onPercent(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }
    }

    private fun muxMp4VideoAndAudio(videoFile: File, audioFile: File, outputFile: File) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val vSrcIdx = findTrackIndex(videoExtractor, "video/")
                ?: throw IllegalStateException("No video track found in stream")
            val aSrcIdx = findTrackIndex(audioExtractor, "audio/")
                ?: throw IllegalStateException("No audio track found in stream")

            videoExtractor.selectTrack(vSrcIdx)
            audioExtractor.selectTrack(aSrcIdx)

            val vFormat = videoExtractor.getTrackFormat(vSrcIdx)
            val aFormat = audioExtractor.getTrackFormat(aSrcIdx)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val vDstIdx = muxer.addTrack(vFormat)
            val aDstIdx = muxer.addTrack(aFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()

            copySamples(videoExtractor, muxer, vDstIdx, buffer, info)
            copySamples(audioExtractor, muxer, aDstIdx, buffer, info)

            muxer.stop()
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun copySamples(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        dstTrackIdx: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo
    ) {
        while (true) {
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
            info.offset = 0
            info.size = sampleSize
            info.presentationTimeUs = extractor.sampleTime
            info.flags = extractor.sampleFlags
            muxer.writeSampleData(dstTrackIdx, buffer, info)
            extractor.advance()
        }
    }

    private fun sanitizeFilename(raw: String): String {
        return raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(80)
    }

    private fun nonCollidingFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "$stem ($counter)$ext")
            counter++
        }
        return candidate
    }
}
