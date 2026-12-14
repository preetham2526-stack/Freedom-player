package com.freedom.player.core.network.youtube

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext

/**
 * Receives Cancel button taps from active YouTube download notifications.
 */
class YouTubeDownloadCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == YouTubeDownloaderService.ACTION_CANCEL_DOWNLOAD) {
            val notifId = intent.getIntExtra(YouTubeDownloaderService.EXTRA_NOTIFICATION_ID, -1)
            if (notifId != -1) {
                YouTubeDownloaderService.cancelDownload(context, notifId)
            }
        }
    }
}

/**
 * Privacy-gated YouTube downloader supporting muxed MP4, DASH 1080p+/4K (with on-device MediaMuxer),
 * Audio-Only (.m4a), and background system-notification progress downloads into Downloads/FreedomPlayer/.
 */
object YouTubeDownloaderService {

    const val CHANNEL_ID = "freedom_youtube_downloads"
    const val ACTION_CANCEL_DOWNLOAD = "com.freedom.player.action.CANCEL_YT_DOWNLOAD"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Int, Job>()
    private val nextNotificationId = AtomicInteger(4200)
    private val privacyWatcherStarted = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client: OkHttpClient by lazy {
        com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun ensurePrivacyWatcher(appContext: Context) {
        if (privacyWatcherStarted.compareAndSet(false, true)) {
            downloadScope.launch {
                NetworkPrivacyGate.isPrivacyMode.collectLatest { privacyOn ->
                    if (privacyOn) {
                        cancelAllDownloads(appContext)
                    }
                }
            }
        }
    }

    /**
     * Enqueues a background download with an ongoing Android progress notification.
     * Strictly refuses to start if [NetworkPrivacyGate.isPrivacyMode] is active, and
     * automatically cancels mid-flight if Privacy Mode is turned ON.
     */
    fun enqueueBackgroundDownload(
        context: Context,
        resolved: YouTubeResolvedVideo,
        quality: YouTubeQualityOption?
    ): Result<Int> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(
                com.freedom.player.core.network.PrivacyModeBlockedException(
                    "YouTube download blocked: 100% Offline Privacy Mode is active"
                )
            )
        }

        val appContext = context.applicationContext
        ensurePrivacyWatcher(appContext)
        ensureNotificationChannel(appContext)

        val notifId = nextNotificationId.getAndIncrement()
        val label = quality?.label ?: "Audio"
        val displayTitle = "${resolved.title} ($label)"

        postProgressNotification(
            context = appContext,
            notificationId = notifId,
            title = displayTitle,
            status = "Starting download...",
            percent = 0,
            indeterminate = true
        )

        val job = downloadScope.launch {
            var lastNotifAtMs = 0L
            var lastNotifPct = -1
            try {
                NetworkPrivacyGate.assertAllowed("YouTube download")
                val res = downloadYouTubeMedia(
                    context = appContext,
                    resolved = resolved,
                    quality = quality,
                    onProgress = { pct, status ->
                        val now = System.currentTimeMillis()
                        if (pct == 100 || pct != lastNotifPct && (now - lastNotifAtMs >= 350L || pct - lastNotifPct >= 5)) {
                            lastNotifAtMs = now
                            lastNotifPct = pct
                            postProgressNotification(
                                context = appContext,
                                notificationId = notifId,
                                title = displayTitle,
                                status = status,
                                percent = pct,
                                indeterminate = false
                            )
                        }
                    }
                )
                res.onSuccess { file ->
                    postCompletedNotification(
                        context = appContext,
                        notificationId = notifId,
                        title = displayTitle,
                        text = "Saved to Downloads/FreedomPlayer/${file.name}"
                    )
                    mainHandler.post {
                        Toast.makeText(appContext, "Downloaded: ${file.name}", Toast.LENGTH_LONG).show()
                    }
                }.onFailure { err ->
                    if (err is CancellationException || !NetworkPrivacyGate.isAllowed()) {
                        cancelNotification(appContext, notifId)
                    } else {
                        postFailedNotification(
                            context = appContext,
                            notificationId = notifId,
                            title = displayTitle,
                            errorText = err.message ?: "Download failed"
                        )
                    }
                }
            } catch (_: CancellationException) {
                cancelNotification(appContext, notifId)
            } finally {
                activeJobs.remove(notifId)
            }
        }

        activeJobs[notifId] = job
        return Result.success(notifId)
    }

    fun cancelDownload(context: Context, notificationId: Int) {
        activeJobs.remove(notificationId)?.cancel()
        cancelNotification(context.applicationContext, notificationId)
    }

    fun cancelAllDownloads(context: Context) {
        val ids = activeJobs.keys.toList()
        ids.forEach { id ->
            activeJobs.remove(id)?.cancel()
            cancelNotification(context.applicationContext, id)
        }
    }

    fun activeDownloadCount(): Int = activeJobs.size

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "YouTube Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Background progress for privacy-gated YouTube downloads"
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotificationBuilder(context: Context): Notification.Builder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
    }

    private fun postProgressNotification(
        context: Context,
        notificationId: Int,
        title: String,
        status: String,
        percent: Int,
        indeterminate: Boolean
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val cancelIntent = Intent(context, YouTubeDownloadCancelReceiver::class.java).apply {
            action = ACTION_CANCEL_DOWNLOAD
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val cancelFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(context, notificationId, cancelIntent, cancelFlags)

        @Suppress("DEPRECATION")
        val cancelAction = Notification.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Cancel",
            cancelPendingIntent
        ).build()

        val notification = buildNotificationBuilder(context)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(status)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, percent.coerceIn(0, 100), indeterminate)
            .addAction(cancelAction)
            .build()

        runCatching { nm.notify(notificationId, notification) }
    }

    private fun postCompletedNotification(
        context: Context,
        notificationId: Int,
        title: String,
        text: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launchIntent?.let {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            PendingIntent.getActivity(context, notificationId, it, flags)
        }

        val builder = buildNotificationBuilder(context)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(false)
            .setAutoCancel(true)
            .setProgress(0, 0, false)
        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }
        runCatching { nm.notify(notificationId, builder.build()) }
    }

    private fun postFailedNotification(
        context: Context,
        notificationId: Int,
        title: String,
        errorText: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notification = buildNotificationBuilder(context)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Download failed: $title")
            .setContentText(errorText)
            .setOngoing(false)
            .setAutoCancel(true)
            .setProgress(0, 0, false)
            .build()
        runCatching { nm.notify(notificationId, notification) }
    }

    private fun cancelNotification(context: Context, notificationId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(notificationId) }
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
                    NetworkPrivacyGate.assertAllowed("YouTube download")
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

    private suspend fun downloadUrlToFile(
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
                    while (coroutineContext.isActive) {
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
                    if (!coroutineContext.isActive) {
                        throw CancellationException("Download cancelled")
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
