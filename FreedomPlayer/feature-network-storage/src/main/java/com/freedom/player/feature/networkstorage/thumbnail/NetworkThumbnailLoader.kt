package com.freedom.player.feature.networkstorage.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * High-performance remote thumbnail engine.
 *
 * 1. Process-wide memory LRU cache for 0ms frame-0 rendering.
 * 2. RGB_565 disk cache in context.cacheDir/thumbnails_v3.
 * 3. Jellyfin: Directly downloads server-rendered primary images without decoding video on device.
 * 4. SMB & WebDAV: Resolves stream URL and extracts user-configured (15% / 20%) keyframe via MediaMetadataRetriever / NativeThumbnailer.
 * 5. Concurrency Throttling: Dispatchers.IO.limitedParallelism(2) ensures maximum 2 concurrent network decoders.
 * 6. Anti-Black Frame Check: Rejects 0ms / dark intro frames and re-probes at alternative keyframe positions.
 */
class NetworkThumbnailLoader(private val context: Context) {

    companion object {
        @OptIn(ExperimentalCoroutinesApi::class)
        private val thumbnailDispatcher = Dispatchers.IO.limitedParallelism(2)

        private val okHttpClient = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        private val memoryCache: LruCache<String, Bitmap> by lazy {
            val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(16 * 1024)
            object : LruCache<String, Bitmap>(maxKb) {
                override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
            }
        }

        fun clearCache(context: Context) {
            memoryCache.evictAll()
            runCatching {
                File(context.cacheDir, "thumbnails_v3").deleteRecursively()
            }
        }

        fun evictItemsCache(context: Context, items: List<RemoteMediaItem>) {
            if (items.isEmpty()) return
            val dir = File(context.cacheDir, "thumbnails_v3")
            val md = MessageDigest.getInstance("MD5")
            for (item in items) {
                for (pct in 5..30 step 5) {
                    val raw = "${item.id}_${item.sizeBytes}_p${pct}"
                    val key = md.digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                    memoryCache.remove(key)
                    if (dir.exists()) {
                        runCatching { File(dir, "$key.jpg").delete() }
                    }
                }
            }
        }
    }

    private val cacheDir = File(context.cacheDir, "thumbnails_v3").also { it.mkdirs() }

    /**
     * Active sampling position as a percentage of total video duration (0.05f .. 0.30f).
     * Synchronized with AppSettings.thumbnailFramePosition from MediaLibraryStore (Default: 0.15f / 15%).
     */
    var framePositionPercent: Float = 0.15f

    private fun computeCacheKey(item: RemoteMediaItem): String {
        val pct = (framePositionPercent * 100).toInt()
        val raw = "${item.id}_${item.sizeBytes}_p${pct}"
        val md = MessageDigest.getInstance("MD5")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun loadDirectImageUrl(url: String): Bitmap? = withContext(thumbnailDispatcher) {
        if (url.isBlank() || !NetworkPrivacyGate.isAllowed()) return@withContext null
        val key = runCatching {
            val md = MessageDigest.getInstance("MD5")
            md.digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }.getOrElse { url.hashCode().toString() }

        memoryCache.get(key)?.let { return@withContext it }

        val diskFile = File(cacheDir, "$key.jpg")
        if (diskFile.exists() && diskFile.length() > 0L) {
            runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()?.let { bmp ->
                memoryCache.put(key, bmp)
                return@withContext bmp
            }
        }

        runCatching {
            NetworkPrivacyGate.assertAllowed("YouTube recent thumbnail")
            val req = Request.Builder().url(url).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                memoryCache.put(key, bmp)
                runCatching { FileOutputStream(diskFile).use { it.write(bytes) } }
                bmp
            }
        }.getOrNull()
    }

    /**
     * Instant 5-point sanity check (~0.001ms) identical to ThumbnailEngine.
     * Prevents saving or caching unrendered blank/black buffers produced when system decoders
     * sample black fade-ins, logos, or unsupported stream formats.
     */
    private fun isUnrenderedBlackFrame(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return true

        val samplePixels = intArrayOf(
            bitmap.getPixel(w / 2, h / 2),
            bitmap.getPixel(w / 3, h / 3),
            bitmap.getPixel((w * 2) / 3, (h * 2) / 3),
            bitmap.getPixel(w / 3, (h * 2) / 3),
            bitmap.getPixel((w * 2) / 3, h / 3)
        )
        return samplePixels.all { (it and 0x00FFFFFF) == 0 }
    }

    fun getMemoryCached(item: RemoteMediaItem): Bitmap? {
        val key = computeCacheKey(item)
        return memoryCache.get(key)
    }

    suspend fun loadThumbnail(
        item: RemoteMediaItem,
        storageManager: NetworkStorageManager
    ): Bitmap? = withContext(thumbnailDispatcher) {
        val key = computeCacheKey(item)

        // 1. Memory cache hit (0ms)
        memoryCache.get(key)?.let { return@withContext it }

        // 2. Disk cache hit (with self-healing anti-black-frame check)
        val diskFile = File(cacheDir, "$key.jpg")
        if (diskFile.exists() && diskFile.length() > 0) {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val cached = BitmapFactory.decodeFile(diskFile.absolutePath, opts)
            if (cached != null) {
                if (!isUnrenderedBlackFrame(cached)) {
                    memoryCache.put(key, cached)
                    return@withContext cached
                } else {
                    cached.recycle()
                    diskFile.delete() // Purge previously cached black frame from earlier builds
                }
            } else {
                diskFile.delete()
            }
        }

        // 3. Enforce Privacy Mode before any network request
        if (!NetworkPrivacyGate.isAllowed()) {
            return@withContext null
        }

        // 4. Jellyfin Server-Generated Image Fetch
        val thumbUri = item.thumbnailUri
        if (!thumbUri.isNullOrBlank()) {
            try {
                val req = Request.Builder().url(thumbUri).get().build()
                val resp = okHttpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    val bytes = resp.body?.bytes()
                    resp.close()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        if (decoded != null && !isUnrenderedBlackFrame(decoded)) {
                            saveToDiskAndMemory(key, decoded, diskFile)
                            return@withContext decoded
                        } else {
                            decoded?.recycle()
                        }
                    }
                } else {
                    resp.close()
                }
            } catch (_: Exception) {}
        }

        // 4. SMB & WebDAV On-Demand Keyframe Extraction (Wi-Fi or Loopback Stream)
        if (!item.isDirectory) {
            try {
                val streamRes = storageManager.resolveStreamUri(item)
                val streamUri = streamRes.getOrNull()
                if (!streamUri.isNullOrBlank()) {
                    val extracted = extractKeyframeFromStream(streamUri, item.durationMs) { dur ->
                        storageManager.saveItemDuration(item.id, dur)
                    }
                    if (extracted != null && !isUnrenderedBlackFrame(extracted)) {
                        saveToDiskAndMemory(key, extracted, diskFile)
                        return@withContext extracted
                    } else {
                        extracted?.recycle()
                    }
                }
            } catch (_: Exception) {}
        }

        null
    }

    private fun extractKeyframeFromStream(
        streamUri: String,
        durationMs: Long,
        onDurationExtracted: ((Long) -> Unit)? = null
    ): Bitmap? {
        val headers = mutableMapOf("User-Agent" to "FreedomPlayer/1.0")
        val cleanUrl = if (streamUri.contains("@")) {
            val userPart = streamUri.substringAfter("://").substringBefore("@")
            val auth = "Basic " + android.util.Base64.encodeToString(userPart.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
            headers["Authorization"] = auth
            streamUri.replace("$userPart@", "")
        } else {
            streamUri
        }

        // Try Tier 1: Native FFmpeg Thumbnailer with configured sampling percentage
        try {
            if (com.freedom.player.core.playback.NativeThumbnailer.isAvailable()) {
                val nativeBitmap = com.freedom.player.core.playback.NativeThumbnailer.extractFrame(cleanUrl, percent = framePositionPercent)
                if (nativeBitmap != null && !isUnrenderedBlackFrame(nativeBitmap)) {
                    val scaled = Bitmap.createScaledBitmap(nativeBitmap, 384, 216, true)
                    if (scaled != nativeBitmap) nativeBitmap.recycle()
                    return scaled
                } else {
                    nativeBitmap?.recycle()
                }
            }
        } catch (_: Exception) {}

        // Tier 2: System Stagefright MediaMetadataRetriever with clean headers & duration-aware seek
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(cleanUrl, headers)

            // Extract container duration if available
            val durationFromMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (durationFromMeta > 0L) {
                onDurationExtracted?.invoke(durationFromMeta)
            }
            val effectiveDuration = if (durationMs > 0L) durationMs else durationFromMeta

            // 1. Primary probe at user-configured position (e.g. 15% or 20% of duration; default to 3s if duration unknown)
            val targetUs = if (effectiveDuration > 0L) {
                val posMs = (effectiveDuration * framePositionPercent.toDouble()).toLong()
                posMs.coerceIn(1000L, (effectiveDuration - 1000L).coerceAtLeast(1000L)) * 1000L
            } else {
                3_000_000L // 3 seconds probe (skips black 0ms intro)
            }

            var frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)

            // 2. Anti-black-frame fallback 1: Probe alternative position (+10% duration or 5s)
            if (frame == null || isUnrenderedBlackFrame(frame)) {
                frame?.recycle()
                val altUs = if (effectiveDuration > 0L) {
                    val altPosMs = (effectiveDuration * (framePositionPercent + 0.10f).coerceAtMost(0.40f).toDouble()).toLong()
                    altPosMs * 1000L
                } else {
                    5_000_000L
                }
                frame = retriever.getFrameAtTime(altUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }

            // 3. Anti-black-frame fallback 2: Probe at 1.5s
            if (frame == null || isUnrenderedBlackFrame(frame)) {
                frame?.recycle()
                frame = retriever.getFrameAtTime(1_500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }

            if (frame != null && !isUnrenderedBlackFrame(frame)) {
                val scaled = Bitmap.createScaledBitmap(frame, 384, 216, true)
                if (scaled != frame) frame.recycle()
                scaled
            } else {
                frame?.recycle()
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    private fun saveToDiskAndMemory(key: String, bitmap: Bitmap, diskFile: File) {
        memoryCache.put(key, bitmap)
        try {
            FileOutputStream(diskFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
        } catch (_: Exception) {}
    }

    private fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

@Composable
fun rememberRemoteThumbnail(
    item: RemoteMediaItem,
    loader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager
): State<Bitmap?> {
    val bitmapState = remember(item.id) {
        mutableStateOf(loader.getMemoryCached(item))
    }

    LaunchedEffect(item.id, loader.framePositionPercent) {
        if (bitmapState.value == null) {
            val loaded = loader.loadThumbnail(item, storageManager)
            if (loaded != null) {
                bitmapState.value = loaded
            }
        }
    }

    return bitmapState
}
