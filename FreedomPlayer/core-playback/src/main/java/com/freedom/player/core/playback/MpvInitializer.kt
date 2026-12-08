package com.freedom.player.core.playback

import android.content.Context
import android.util.Log
import `is`.xyz.mpv.MPVLib

object MpvInitializer {
    private const val TAG = "MpvInitializer"

    @Volatile
    private var isInitialized = false
    private val lock = Any()

    /**
     * Codec compatibility whitelist: Android MediaCodec reliably supports standard formats.
     * Formats without MediaCodec hardware decoders (e.g. Motion JPEG / mjpeg, ProRes)
     * automatically decode via FFmpeg software decoding without hanging or stalling on initial play.
     */
    const val MPV_HWDEC_CODECS_WHITELIST = "h264,hevc,vp8,vp9,av1,mpeg2video,mpeg4"

    /**
     * Thread-safe initialization of the native MPV engine.
     * Prevents multi-threaded double-initialization and allows lazy pre-warming
     * without blocking cold-start browser rendering.
     */
    fun ensureInitialized(context: Context) {
        if (isInitialized) return
        synchronized(lock) {
            if (!isInitialized) {
                try {
                    System.loadLibrary("mpv")
                    MPVLib.create(context.applicationContext)

                    // 1. Mobile Performance Optimization: profile=fast eliminates desktop 36-tap sinc scalers,
                    // enabling smooth 60/120fps hardware rendering on mobile chipsets without GPU starvation.
                    MPVLib.setOptionString("profile", "fast")
                    MPVLib.setOptionString("vo", "gpu")
                    MPVLib.setOptionString("gpu-context", "android")
                    MPVLib.setOptionString("opengl-es", "yes")

                    // 2. Display Refresh Rate Synchronization to eliminate micro-stutter
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager
                        val display = windowManager?.defaultDisplay
                        val refreshRate = display?.mode?.refreshRate ?: 60f
                        MPVLib.setOptionString("display-fps-override", refreshRate.toString())
                    }

                    // 3. Performance & Shader Caching to eliminate frame drop cascades
                    val cacheDir = context.cacheDir.absolutePath
                    MPVLib.setOptionString("gpu-shader-cache-dir", cacheDir)
                    MPVLib.setOptionString("icc-cache-dir", cacheDir)
                    MPVLib.setOptionString("vd-lavc-fast", "yes")

                    // 4. Audio Output & Low Latency
                    MPVLib.setOptionString("ao", "audiotrack,opensles")
                    MPVLib.setOptionString("audio-set-media-role", "yes")

                    // 5. Codec compatibility whitelist: Android MediaCodec reliably supports standard formats.
                    // Formats without MediaCodec hardware decoders (e.g. Motion JPEG / mjpeg, ProRes)
                    // automatically decode via FFmpeg software decoding without hanging or stalling on initial play.
                    MPVLib.setOptionString("hwdec-codecs", MPV_HWDEC_CODECS_WHITELIST)

                    MPVLib.init()
                    MPVLib.observeProperty("pause", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
                    isInitialized = true
                    Log.i(TAG, "Native libmpv initialized successfully with mobile optimizations")
                } catch (e: UnsatisfiedLinkError) {
                    Log.e(TAG, "Native libmpv binary library not found or ABI unsupported", e)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to initialize native libmpv", e)
                }
            }
        }
    }

    /**
     * Cleanly tears down native libmpv engine and resets initialized flag.
     * Prevents stale "libmpv is not initialized" crashes on subsequent activity launches
     * within the same cached application process.
     */
    fun destroy() {
        synchronized(lock) {
            if (isInitialized) {
                try {
                    MPVLib.destroy()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to destroy MPVLib", e)
                }
                isInitialized = false
                Log.i(TAG, "Native libmpv destroyed and lifecycle reset")
            }
        }
    }

    fun isReady(): Boolean = isInitialized
}
