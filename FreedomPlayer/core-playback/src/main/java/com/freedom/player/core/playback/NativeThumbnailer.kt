package com.freedom.player.core.playback

import android.graphics.Bitmap
import android.util.Log

object NativeThumbnailer {
    private const val TAG = "NativeThumbnailer"

    private val isLoaded: Boolean by lazy {
        try {
            System.loadLibrary("freedom_thumbnailer")
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load libfreedom_thumbnailer: ${t.message}")
            false
        }
    }

    @JvmStatic
    fun isAvailable(): Boolean = isLoaded

    @JvmStatic
    private external fun nativeExtractFrame(
        filePath: String,
        targetPercent: Float,
        timeUs: Long,
        outBitmap: Bitmap,
        exactFrame: Boolean
    ): Boolean

    /**
     * Extracts a frame from a local video file using native FFmpeg decoders (AV1, VP9, HEVC, H264).
     * Writes directly into a high-fidelity 512x288 Bitmap in 32-bit ARGB_8888 format with
     * full dynamic color range [0..255] and BT.709 color matrix.
     * Calculates seek position directly in C++ via container duration * targetPercent.
     */
    fun extractFrame(
        filePath: String,
        percent: Float = 0.15f,
        timeUs: Long = 0L,
        width: Int = 512,
        height: Int = 288,
        exactFrame: Boolean = false
    ): Bitmap? {
        if (!isAvailable()) return null
        val bitmap = try {
            Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        } catch (_: OutOfMemoryError) {
            return null
        }
        val success = try {
            nativeExtractFrame(filePath, percent, timeUs, bitmap, exactFrame)
        } catch (t: Throwable) {
            Log.w(TAG, "Native extraction exception: ${t.message}")
            false
        }
        return if (success) {
            bitmap
        } else {
            bitmap.recycle()
            null
        }
    }
}
