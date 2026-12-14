package com.freedom.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import java.io.File

/**
 * Handles intent parsing, URI resolution, title/subtitle extraction,
 * and playback result Intent formatting across Android media providers (mpv, VLC, MX Player, Jellyfin).
 */
object MediaIntentResolver {

    private const val TAG = "MediaIntentResolver"

    fun extractShareUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
        return com.freedom.player.core.network.youtube.YouTubeUrlParser.extractYouTubeUrlFromText(text)
    }

    /**
     * Resolves incoming media URI (file://, http(s)://, or content://) to a readable file path or URL string.
     */
    fun resolveMediaUri(context: Context, uri: Uri): String {
        val scheme = uri.scheme
        if (scheme == "file") {
            return uri.path ?: uri.toString()
        }
        if (scheme == "http" || scheme == "https") {
            return uri.toString()
        }
        if (scheme == "content") {
            // 1. First attempt to resolve via MediaStore DATA column for local media provider URIs
            try {
                val projection = arrayOf(MediaStore.Video.Media.DATA)
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    val col = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    if (col != -1 && cursor.moveToFirst()) {
                        val path = cursor.getString(col)
                        if (!path.isNullOrBlank() && File(path).canRead()) {
                            return path
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to resolve content URI via MediaStore DATA column: $uri", e)
            }

            // 2. Try file descriptor canonical path via /proc/self/fd
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val realPath = try {
                        File("/proc/self/fd/${pfd.fd}").canonicalPath
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to resolve canonical path for /proc/self/fd/${pfd.fd}", e)
                        null
                    }
                    if (realPath != null && !realPath.startsWith("/proc") && File(realPath).canRead()) {
                        return realPath
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not resolve content URI to real path: $uri", e)
            }
        }
        return uri.toString()
    }

    /**
     * Extracts playback start position in milliseconds from supported Intent extras.
     */
    fun extractStartPosition(intent: Intent?): Long {
        if (intent == null) return 0L
        val intPos = intent.getIntExtra("position", -1)
        if (intPos > 0) return intPos.toLong()
        val longPos = intent.getLongExtra("position", -1L)
        if (longPos > 0L) return longPos
        val extraPos = intent.getLongExtra("extra_position", -1L)
        if (extraPos > 0L) return extraPos
        val startPos = intent.getIntExtra("startPosition", -1)
        if (startPos > 0) return startPos.toLong()
        val fromPos = intent.getIntExtra("from_position", -1)
        if (fromPos > 0) return fromPos.toLong()
        val resumePos = intent.getLongExtra("resume_position", -1L)
        if (resumePos > 0L) return resumePos
        return 0L
    }

    /**
     * Extracts external subtitle URLs passed via intent extras (VLC and MX Player formats).
     */
    @Suppress("DEPRECATION")
    fun extractSubtitleUrls(intent: Intent?): List<String> {
        if (intent == null) return emptyList()
        val list = mutableListOf<String>()

        // 1. VLC standard: subtitles_location (used by Jellyfin)
        intent.getStringExtra("subtitles_location")?.let {
            if (it.isNotBlank()) list.add(it)
        }

        // 2. MX Player standard: subs.enable (used by Jellyfin)
        val enabledSubs = intent.getParcelableArrayExtra("subs.enable")
        if (enabledSubs != null) {
            for (item in enabledSubs) {
                val s = item?.toString()
                if (!s.isNullOrBlank() && !list.contains(s)) list.add(s)
            }
        }

        // 3. MX Player standard: subs array
        val subs = intent.getParcelableArrayExtra("subs")
        if (subs != null) {
            for (item in subs) {
                val s = item?.toString()
                if (!s.isNullOrBlank() && !list.contains(s)) list.add(s)
            }
        }
        return list
    }

    /**
     * Extracts human-readable video title from intent extras, content resolver, or URI path.
     */
    fun extractVideoTitle(context: Context, intent: Intent?): String {
        if (intent == null) return "Video"

        // 1. Check intent extras (common in Jellyfin, MX Player, VLC, etc.)
        val extraTitle = intent.getStringExtra(Intent.EXTRA_TITLE)
            ?: intent.getStringExtra("title")
            ?: intent.getStringExtra("display_name")
            ?: intent.getStringExtra("name")
        if (!extraTitle.isNullOrBlank()) {
            return extraTitle
        }

        val uri = intent.data ?: return "Video"

        // 2. Query ContentResolver for content:// URIs
        if (uri.scheme == "content") {
            try {
                val projection = arrayOf(
                    OpenableColumns.DISPLAY_NAME,
                    MediaStore.Video.Media.TITLE
                )
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val titleIndex = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) {
                            val name = cursor.getString(nameIndex)
                            if (!name.isNullOrBlank()) return name
                        }
                        if (titleIndex != -1) {
                            val title = cursor.getString(titleIndex)
                            if (!title.isNullOrBlank()) return title
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "ContentResolver title query failed for: $uri", e)
            }
        }

        // 3. Extract filename from Uri path or lastPathSegment
        val rawName = uri.lastPathSegment ?: uri.path
        if (!rawName.isNullOrBlank()) {
            val decoded = try {
                Uri.decode(rawName)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to decode rawName: $rawName", e)
                rawName
            }
            val cleanName = decoded.substringAfterLast('/').substringAfterLast('\\')
            if (cleanName.isNotBlank() && cleanName != "stream" && cleanName != "video") {
                return cleanName
            }
        }

        return "Video"
    }

    /**
     * Build a playback-result Intent matching the mpv-android format.
     *
     * Keys returned (superset of mpv-android, VLC, and MX Player conventions):
     *   "position"       – Int, milliseconds  (mpv-android / MX Player)
     *   "duration"       – Int, milliseconds  (MX Player)
     *   "extra_position" – Long, milliseconds  (VLC)
     *   "extra_duration" – Long, milliseconds  (VLC)
     *   "end_by"         – String, "playback_completion" | "user"  (MX Player / VLC)
     */
    fun buildPlaybackResultIntent(
        positionMs: Long,
        durationMs: Long,
        endedNaturally: Boolean
    ): Intent = Intent().apply {
        // mpv-android compatible: position as Int (ms)
        putExtra("position", positionMs.toInt())
        // MX Player compatible: duration as Int (ms)
        putExtra("duration", durationMs.toInt())
        // VLC compatible: Long variants
        putExtra("extra_position", positionMs)
        putExtra("extra_duration", durationMs)
        // MX Player / VLC: how playback ended
        putExtra("end_by", if (endedNaturally) "playback_completion" else "user")
    }
}
