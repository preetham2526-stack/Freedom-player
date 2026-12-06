package com.freedom.player.core.playback

import `is`.xyz.mpv.MPVLib

data class MpvChapter(val title: String, val timeMs: Long)

/**
 * Reads real embedded chapters from the currently loaded file via mpv's indexed
 * leaf properties (chapter-list/N/title, chapter-list/N/time) — these resolve to
 * plain scalars, so the existing getPropertyString/getPropertyDouble bindings in
 * MPVLib are enough; no new native export is required. Returns an empty list for
 * videos with no embedded chapters (the player then falls back to a single,
 * unsegmented progress bar, matching the HTML mockups' behavior).
 */
fun readMpvChapters(): List<MpvChapter> {
    val count = MPVLib.getPropertyInt("chapter-list/count") ?: 0
    if (count <= 0) return emptyList()
    return (0 until count).mapNotNull { i ->
        val timeSec = MPVLib.getPropertyDouble("chapter-list/$i/time") ?: return@mapNotNull null
        val title = MPVLib.getPropertyString("chapter-list/$i/title")?.takeIf { it.isNotBlank() } ?: "Chapter ${i + 1}"
        MpvChapter(title, (timeSec * 1000).toLong())
    }
}
