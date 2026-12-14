package com.freedom.player.feature.player

import androidx.compose.runtime.*
import `is`.xyz.mpv.MPVLib
import java.io.File
import kotlin.math.roundToInt

/**
 * Audio/subtitle track querying, selection, subtitle sync, and media info metadata engine.
 */
@Stable
class PlayerTrackEngine(
    initialSubPosition: Int,
    initialSubOpacity: Int,
    initialSubAssOverride: String,
    initialSubtitlesEnabled: Boolean,
    private val showToast: (String) -> Unit
) {
    var subDelaySec by mutableDoubleStateOf(0.0)
    var subPosition by mutableIntStateOf(initialSubPosition)
    var subBackgroundOpacity by mutableIntStateOf(initialSubOpacity)
    var subAssOverride by mutableStateOf(initialSubAssOverride)
    var lastLoadedSubtitlePath by mutableStateOf<String?>(null)
    var subtitlesEnabled by mutableStateOf(initialSubtitlesEnabled)

    var currentAudioTrackId by mutableStateOf<Int?>(1)
    var currentSubtitleTrackId by mutableStateOf<Int?>(null)
    var trackListVersion by mutableIntStateOf(0)

    fun adjustSubDelay(deltaSec: Double) {
        subDelaySec = ((subDelaySec + deltaSec) * 1000.0).roundToInt() / 1000.0
        MPVLib.setPropertyDouble("sub-delay", subDelaySec)
        showToast("Sub Sync: ${(subDelaySec * 1000).toInt()}ms")
    }

    fun resetSubDelay() {
        subDelaySec = 0.0
        MPVLib.setPropertyDouble("sub-delay", 0.0)
        showToast("Sub Sync reset (0ms)")
    }

    fun adjustSubPosition(delta: Int) {
        subPosition = (subPosition + delta).coerceIn(0, 100)
        MPVLib.setPropertyInt("sub-pos", subPosition)
        showToast("Sub Position: $subPosition%")
    }

    fun resetSubPosition() {
        subPosition = 100
        MPVLib.setPropertyInt("sub-pos", 100)
        showToast("Sub Position reset (100%)")
    }

    fun setSubtitleBackgroundOpacity(opacity: Int) {
        subBackgroundOpacity = opacity.coerceIn(0, 100)
        if (subBackgroundOpacity > 0) {
            val alphaHex = String.format("%02X", ((subBackgroundOpacity / 100f) * 255).toInt().coerceIn(0, 255))
            MPVLib.setPropertyString("sub-border-style", "opaque-box")
            MPVLib.setPropertyInt("sub-shadow-offset", 4)
            // MPV hex format is #RRGGBBAA: Red=00, Green=00, Blue=00, Alpha=alphaHex
            MPVLib.setPropertyString("sub-back-color", "#000000$alphaHex")
            MPVLib.setPropertyString("sub-ass-override", "force")
        } else {
            // Option A: Studio Floating Outline & Soft Shadow (Eliminates harsh retro box)
            MPVLib.setPropertyString("sub-border-style", "outline-and-shadow")
            MPVLib.setPropertyDouble("sub-border-size", 2.8)
            MPVLib.setPropertyDouble("sub-shadow-offset", 1.5)
            MPVLib.setPropertyString("sub-shadow-color", "#000000B0")
            MPVLib.setPropertyString("sub-border-color", "#000000D0")
            MPVLib.setPropertyString("sub-back-color", "#00000000")
            MPVLib.setPropertyString("sub-ass-override", subAssOverride)
        }
    }

    fun setSubtitleAssOverride(mode: String) {
        subAssOverride = mode
        MPVLib.setPropertyString("sub-ass-override", mode)
    }

    fun getAudioTracks(): List<MpvTrack> {
        val aidStr = runCatching { MPVLib.getPropertyString("aid") }.getOrNull()
        if (aidStr == "no") {
            currentAudioTrackId = null
        }
        val count = MPVLib.getPropertyInt("track-list/count") ?: return emptyList()
        val list = mutableListOf<MpvTrack>()
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: ""
            if (type == "audio") {
                val id = MPVLib.getPropertyInt("track-list/$i/id") ?: (i + 1)
                val title = MPVLib.getPropertyString("track-list/$i/title") ?: ""
                val lang = MPVLib.getPropertyString("track-list/$i/lang") ?: ""
                val sel = MPVLib.getPropertyBoolean("track-list/$i/selected") ?: false
                if (sel && aidStr != "no") currentAudioTrackId = id
                val codec = MPVLib.getPropertyString("track-list/$i/codec") ?: ""
                val channels = MPVLib.getPropertyInt("track-list/$i/audio-channels") ?: 2
                list.add(MpvTrack(id, type, title, lang, sel, codec, channels))
            }
        }
        return list
    }

    fun selectAudioTrack(id: Int?) {
        currentAudioTrackId = id
        trackListVersion++
        if (id == null || id <= 0) {
            MPVLib.setPropertyString("aid", "no")
            showToast("Audio disabled")
        } else {
            MPVLib.setPropertyInt("aid", id)
            showToast("Audio track $id selected")
        }
    }

    fun getSubtitleTracks(): List<MpvTrack> {
        val sidStr = runCatching { MPVLib.getPropertyString("sid") }.getOrNull()
        if (sidStr == "no") {
            currentSubtitleTrackId = null
        }
        val count = MPVLib.getPropertyInt("track-list/count") ?: return emptyList()
        val list = mutableListOf<MpvTrack>()
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: ""
            if (type == "sub") {
                val id = MPVLib.getPropertyInt("track-list/$i/id") ?: (i + 1)
                val title = MPVLib.getPropertyString("track-list/$i/title") ?: ""
                val lang = MPVLib.getPropertyString("track-list/$i/lang") ?: ""
                val sel = MPVLib.getPropertyBoolean("track-list/$i/selected") ?: false
                if (sel && sidStr != "no") currentSubtitleTrackId = id
                val codec = MPVLib.getPropertyString("track-list/$i/codec") ?: ""
                list.add(MpvTrack(id, type, title, lang, sel, codec, 0))
            }
        }
        return list
    }

    fun toggleSubtitlesVisibility(notifyUser: Boolean = true): Boolean {
        val newState = !subtitlesEnabled
        setSubtitlesVisibility(newState, notifyUser = notifyUser)
        return newState
    }

    fun setSubtitlesVisibility(visible: Boolean, notifyUser: Boolean = false) {
        subtitlesEnabled = visible
        MPVLib.setPropertyString("sub-visibility", if (visible) "yes" else "no")
        if (visible) {
            val currentSid = runCatching { MPVLib.getPropertyString("sid") }.getOrNull()
            if (currentSid == "no" || currentSid == null) {
                val trackToSelect = currentSubtitleTrackId?.takeIf { it > 0 }
                    ?: getSubtitleTracks().firstOrNull()?.id
                if (trackToSelect != null) {
                    currentSubtitleTrackId = trackToSelect
                    MPVLib.setPropertyInt("sid", trackToSelect)
                } else {
                    MPVLib.setPropertyString("sid", "auto")
                }
            }
        }
        if (notifyUser) {
            showToast(if (visible) "Subtitles On" else "Subtitles Off")
        }
    }

    fun selectSubtitleTrack(id: Int?) {
        currentSubtitleTrackId = id
        trackListVersion++
        if (id == null || id <= 0) {
            MPVLib.setPropertyString("sid", "no")
            MPVLib.setPropertyString("sub-visibility", "no")
            subtitlesEnabled = false
            showToast("Subtitles disabled")
        } else {
            MPVLib.setPropertyInt("sid", id)
            MPVLib.setPropertyString("sub-visibility", "yes")
            subtitlesEnabled = true
            showToast("Subtitle track $id selected")
        }
    }

    fun getMediaInfo(videoPath: String?, videoTitle: String, durationMs: Long): MediaInfo {
        val file = videoPath?.let { File(it) }
        val name = file?.name ?: videoTitle
        val path = file?.absolutePath ?: (videoPath ?: "Unknown")
        val size = file?.let {
            val len = it.length()
            if (len > 1024L * 1024L * 1024L) "%.2f GB".format(len / (1024.0 * 1024 * 1024))
            else if (len > 1024L * 1024L) "%.1f MB".format(len / (1024.0 * 1024))
            else if (len > 0) "${len / 1024} KB"
            else "Unknown"
        } ?: "Unknown"

        val durSec = durationMs / 1000
        val durFmt = "%02d:%02d:%02d".format(durSec / 3600, (durSec % 3600) / 60, durSec % 60)

        val w = MPVLib.getPropertyInt("dwidth") ?: MPVLib.getPropertyInt("width") ?: 0
        val h = MPVLib.getPropertyInt("dheight") ?: MPVLib.getPropertyInt("height") ?: 0
        val res = if (w > 0 && h > 0) "${w}×${h}" else "Unknown"

        val fps = (MPVLib.getPropertyDouble("estimated-vf-fps")?.takeIf { it > 0 }
            ?: MPVLib.getPropertyDouble("container-fps"))?.let { "%.2f fps".format(it) } ?: "Unknown"
        val vCodec = MPVLib.getPropertyString("video-format")
            ?: MPVLib.getPropertyString("video-codec-name")
            ?: (runCatching {
                val count = MPVLib.getPropertyInt("track-list/count") ?: 0
                (0 until count).firstNotNullOfOrNull { i ->
                    if (MPVLib.getPropertyString("track-list/$i/type") == "video") {
                        MPVLib.getPropertyString("track-list/$i/codec")
                    } else null
                }
            }.getOrNull())
            ?: "Unknown"
        val aCodec = MPVLib.getPropertyString("audio-codec-name")
            ?: MPVLib.getPropertyString("audio-format")
            ?: (runCatching {
                val count = MPVLib.getPropertyInt("track-list/count") ?: 0
                (0 until count).firstNotNullOfOrNull { i ->
                    if (MPVLib.getPropertyString("track-list/$i/type") == "audio") {
                        MPVLib.getPropertyString("track-list/$i/codec")
                    } else null
                }
            }.getOrNull())
            ?: "Unknown"
        val aSample = MPVLib.getPropertyInt("audio-params/samplerate")?.let { "$it Hz" } ?: "Unknown"
        val aChannels = MPVLib.getPropertyInt("audio-params/channel-count")?.let {
            when (it) {
                1 -> "Mono (1ch)"
                2 -> "Stereo (2ch)"
                6 -> "5.1 Surround (6ch)"
                8 -> "7.1 Surround (8ch)"
                else -> "$it channels"
            }
        } ?: "Stereo"
        val vBitrate = MPVLib.getPropertyInt("video-bitrate")?.takeIf { it > 0 }
            ?: MPVLib.getPropertyInt("video-params/average-bitrate")?.takeIf { it > 0 }
            ?: MPVLib.getPropertyInt("packet-video-bitrate")?.takeIf { it > 0 }
        val vBitrateStr = vBitrate?.let { "${it / 1000} kbps" } ?: "Unknown"
        val container = MPVLib.getPropertyString("file-format") ?: file?.extension?.uppercase() ?: "Unknown"

        val hdrInfo = com.freedom.player.core.playback.DisplayHdrHelper.detectVideoHdr()
        val hdrType = hdrInfo.formatName

        return MediaInfo(name, path, size, durFmt, vCodec.uppercase(), res, fps, vBitrateStr, aCodec.uppercase(), aSample, aChannels, container, hdrType)
    }

    fun toSnapshot(): SubtitleSnapshot = SubtitleSnapshot(
        subDelaySec = subDelaySec,
        subPosition = subPosition,
        subOpacity = subBackgroundOpacity,
        subAssOverride = subAssOverride,
        currentSubTrackId = currentSubtitleTrackId,
        subtitlesEnabled = subtitlesEnabled
    )
}
