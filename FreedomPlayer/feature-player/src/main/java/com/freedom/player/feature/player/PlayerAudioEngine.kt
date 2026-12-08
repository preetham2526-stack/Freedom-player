package com.freedom.player.feature.player

import com.freedom.player.core.data.AudioEqualizerPresets
import androidx.compose.runtime.*
import `is`.xyz.mpv.MPVLib
import kotlin.math.roundToInt

/**
 * High-performance audio equalizer, sync, DRC night mode, and pitch preservation engine.
 */
@Stable
class PlayerAudioEngine(
    initialPreset: String,
    initialGains: List<Int>,
    initialPitchCorrection: Boolean,
    initialDrc: Boolean,
    initialVolumeBoost: Boolean,
    private val showToast: (String) -> Unit
) {
    var audioDelaySec by mutableDoubleStateOf(0.0)
    var equalizerPreset by mutableStateOf(initialPreset)
    var onEqualizerChanged: ((String) -> Unit)? = null
    var onEqualizerGainsChanged: ((List<Int>) -> Unit)? = null
    var onAudioDrcChanged: ((Boolean) -> Unit)? = null
    var onAudioPitchCorrectionChanged: ((Boolean) -> Unit)? = null
    var onVolumeBoostChanged: ((Boolean) -> Unit)? = null

    val audioEqFrequencies = AudioEqualizerPresets.FREQUENCIES_HZ
    val audioEqGains = mutableStateListOf<Int>().apply {
        if (initialGains.size == 10) {
            addAll(initialGains)
        } else {
            addAll(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        }
    }

    var audioPitchCorrection by mutableStateOf(initialPitchCorrection)
    var audioDrc by mutableStateOf(initialDrc)
    var enableVolumeBoost by mutableStateOf(initialVolumeBoost)
    var softwareBoostVolume by mutableIntStateOf(0) // 0..15 boost steps above 100%

    fun adjustAudioDelay(deltaSec: Double) {
        audioDelaySec = ((audioDelaySec + deltaSec) * 1000.0).roundToInt() / 1000.0
        MPVLib.setPropertyDouble("audio-delay", audioDelaySec)
        showToast("AV Sync: ${(audioDelaySec * 1000).toInt()}ms")
    }

    fun resetAudioDelay() {
        audioDelaySec = 0.0
        MPVLib.setPropertyDouble("audio-delay", 0.0)
        showToast("AV Sync reset (0ms)")
    }

    fun toggleAudioPitchCorrection() {
        audioPitchCorrection = !audioPitchCorrection
        MPVLib.setPropertyString("audio-pitch-correction", if (audioPitchCorrection) "yes" else "no")
        onAudioPitchCorrectionChanged?.invoke(audioPitchCorrection)
        showToast(if (audioPitchCorrection) "Pitch Preservation: ON (scaletempo)" else "Pitch Preservation: OFF")
    }

    fun toggleAudioDrc() {
        audioDrc = !audioDrc
        applyAudioEqFilter()
        onAudioDrcChanged?.invoke(audioDrc)
        showToast(if (audioDrc) "Night Mode (DRC): ON" else "Night Mode (DRC): OFF")
    }

    fun toggleVolumeBoost() {
        enableVolumeBoost = !enableVolumeBoost
        if (!enableVolumeBoost && softwareBoostVolume > 0) {
            softwareBoostVolume = 0
            MPVLib.setPropertyDouble("volume", 100.0)
        }
        onVolumeBoostChanged?.invoke(enableVolumeBoost)
        showToast(if (enableVolumeBoost) "Volume Boost (>100%): ON" else "Volume Boost (>100%): OFF")
    }

    fun applyAudioEqFilter() {
        val allZero = audioEqGains.all { it == 0 }
        val filters = mutableListOf<String>()

        if (!allZero) {
            val eqString = audioEqFrequencies.mapIndexed { idx, freq ->
                "equalizer=f=$freq:t=q:w=1:g=${audioEqGains[idx]}"
            }.joinToString(",")
            filters.add(eqString)
        }

        if (audioDrc) {
            // EBU R128 night mode compressor: reduces loud spikes and boosts quiet dialogue
            filters.add("acompressor=threshold=-21dB:ratio=9:attack=200:release=1000")
        }

        if (filters.isEmpty()) {
            MPVLib.command(arrayOf("af", "clr", ""))
        } else {
            val combined = filters.joinToString(",")
            MPVLib.command(arrayOf("af", "set", "lavfi=[$combined]"))
        }
    }

    fun setAudioBandGain(index: Int, gainDb: Int) {
        if (index in audioEqGains.indices) {
            audioEqGains[index] = gainDb.coerceIn(-12, 12)
            equalizerPreset = "Custom"
            applyAudioEqFilter()
            onEqualizerChanged?.invoke(equalizerPreset)
            onEqualizerGainsChanged?.invoke(audioEqGains.toList())
        }
    }

    fun resetAudioEqualizer() {
        for (i in audioEqGains.indices) {
            audioEqGains[i] = 0
        }
        equalizerPreset = "Flat"
        MPVLib.command(arrayOf("af", "clr", ""))
        onEqualizerChanged?.invoke(equalizerPreset)
        onEqualizerGainsChanged?.invoke(audioEqGains.toList())
    }

    fun applyEqualizerPreset(preset: String) {
        equalizerPreset = preset
        val gains = AudioEqualizerPresets.getGainsForPreset(preset, audioEqGains.toList())
        for (i in audioEqGains.indices) {
            audioEqGains[i] = gains.getOrElse(i) { 0 }
        }
        applyAudioEqFilter()
        onEqualizerChanged?.invoke(equalizerPreset)
        onEqualizerGainsChanged?.invoke(audioEqGains.toList())
    }

    fun cycleEqualizer() {
        val nextPreset = AudioEqualizerPresets.cyclePreset(equalizerPreset)
        applyEqualizerPreset(nextPreset)
        onEqualizerChanged?.invoke(equalizerPreset)
        showToast("Equalizer: $equalizerPreset")
    }

    fun toSnapshot(): AudioEqSnapshot = AudioEqSnapshot(
        preset = equalizerPreset,
        gains = audioEqGains.toList(),
        audioDelaySec = audioDelaySec,
        pitchCorrection = audioPitchCorrection,
        drc = audioDrc,
        volumeBoost = enableVolumeBoost
    )
}
