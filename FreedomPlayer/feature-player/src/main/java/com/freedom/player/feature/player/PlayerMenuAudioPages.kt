package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.AudioEqualizerPresets
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import java.io.File
import kotlin.math.roundToInt


// -------------------------------------------------------------------------------------------------
// CATEGORY 3: AUDIO & SUBTITLES
// -------------------------------------------------------------------------------------------------
@Composable
internal fun AudioSubtitlesCategoryPage(
    state: PlayerState,
    onNavigate: (PlaybackMenuPage) -> Unit,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    MenuOptionRow(
        icon = { AudioWaveIcon(color = Color(0xFF34D399)) },
        title = "Audio Tracks & Sync",
        badge = state.currentAudioTrackId?.let { "Track $it" } ?: "Disabled",
        onClick = { onNavigate(PlaybackMenuPage.AUDIO_TRACKS) }
    )
    MenuOptionRow(
        icon = { EqualizerSlidersIcon(color = Color(0xFFFBBF24)) },
        title = "Audio Equalizer",
        badge = state.equalizerPreset,
        onClick = { onNavigate(PlaybackMenuPage.AUDIO_EQUALIZER) }
    )
    MenuOptionRow(
        icon = { ClosedCaptionsIcon(color = Color(0xFF38BDF8)) },
        title = "Subtitles & Alignment",
        badge = if (state.subtitlesEnabled) (state.currentSubtitleTrackId?.let { "Track $it" } ?: "Active") else "Disabled",
        onClick = { onNavigate(PlaybackMenuPage.SUBTITLES) }
    )
    val isPersistentBgOn = appSettings.backgroundPlayDefault
    val bgSubtitle = when {
        isPersistentBgOn -> "Always On: Continues audio when app minimizes"
        state.backgroundPlay -> "Temporarily on for this session (turn on switch for Always On)"
        else -> "Continue audio with notification when app minimizes"
    }
    MenuSwitchRow(
        icon = { BackgroundAudioMiniIcon(color = Color(0xFFA78BFA)) },
        title = "Background Play",
        subtitle = bgSubtitle,
        checked = isPersistentBgOn,
        onCheckedChange = { enable ->
            if (enable && state.onCheckNotificationPermission?.invoke() == false) {
                state.pendingPersistentBackgroundPlayEnable = true
                state.onRequestNotificationPermission?.invoke()
                return@MenuSwitchRow
            }
            val updated = appSettings.copy(backgroundPlayDefault = enable)
            onUpdateSettings(updated)
            state.updateEffectiveSettings(updated)
            state.backgroundPlay = enable
            state.isSessionBackgroundPlayActive = false
            state.onBackgroundPlayChanged?.invoke(enable)
            state.showToast(if (enable) "Background Play: Always On" else "Background Play: Off")
        }
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: AUDIO TRACKS & SYNC (REACTIVE SELECTION & MUTE CHECK)
// -------------------------------------------------------------------------------------------------
@Composable
internal fun AudioTracksMenuPage(state: PlayerState) {
    // Re-evaluates reactively whenever state.trackListVersion, currentAudioTrackId, or YT audio track changes
    val audioTracks = remember(state.trackListVersion, state.currentAudioTrackId) {
        state.getAudioTracks()
    }
    val ytSession = remember(state.videoPath, state.youTubeAudioTrackVersion) {
        com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
    }
    val ytAudioTracks = ytSession?.resolved?.audioTracks.orEmpty()

    MenuSectionTitle("AUDIO TRACKS")
    if (ytSession != null && ytAudioTracks.isNotEmpty()) {
        val activeYtIdx = ytSession.activeAudioTrackIndex
        val isMuted = state.currentAudioTrackId == null
        ytAudioTracks.forEachIndexed { idx, ytTrack ->
            val subText = listOfNotNull(
                ytTrack.codecLabel.takeIf { it.isNotBlank() },
                ytTrack.languageCode.takeIf { it.isNotBlank() }?.uppercase(),
                if (ytTrack.isOriginal) "Default" else null
            ).joinToString(" • ").ifBlank { "YouTube Audio" }
            MenuRadioRow(
                label = ytTrack.label,
                subtitle = subText,
                selected = (!isMuted && idx == activeYtIdx),
                onSelect = { state.onSelectYouTubeAudioTrack?.invoke(idx) }
            )
        }
    } else if (audioTracks.isEmpty()) {
        MenuRadioRow(
            label = "Default Audio Track",
            selected = (state.currentAudioTrackId != null),
            onSelect = { state.selectAudioTrack(1) }
        )
    } else {
        audioTracks.forEach { track ->
            val label = buildString {
                append("Track ${track.id}")
                if (track.lang.isNotBlank()) append(" (${track.lang.uppercase()})")
                if (track.title.isNotBlank()) append(": ${track.title}")
            }
            val subtitle = "${track.codec.uppercase()} • ${track.channels} channels"
            val isSelected = (state.currentAudioTrackId == track.id)
            MenuRadioRow(
                label = label,
                subtitle = subtitle,
                selected = isSelected,
                onSelect = { state.selectAudioTrack(track.id) }
            )
        }
    }

    // Genuine Mute / Disable Audio radio check
    MenuRadioRow(
        label = "Mute / Disable Audio",
        selected = (state.currentAudioTrackId == null),
        onSelect = { state.selectAudioTrack(null) }
    )

    Spacer(Modifier.height(14.dp))
    MenuSectionTitle("AUDIO / VIDEO SYNC (DELAY)")

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.adjustAudioDelay(-0.05) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BasicText("-50ms", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.adjustAudioDelay(0.05) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BasicText("+50ms", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .touchTarget()
                .clip(RoundedCornerShape(6.dp))
                .clickable { state.resetAudioDelay() }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            BasicText("Reset to 0ms", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        }
    }

    Spacer(Modifier.height(14.dp))
    MenuSectionTitle("AUDIO ENHANCEMENTS")

    MenuSwitchRow(
        title = "Dynamic Range Compression (Night Mode)",
        subtitle = "Loudness normalization for clear dialogue and controlled action",
        checked = state.audioDrc,
        onCheckedChange = { state.toggleAudioDrc() }
    )

    MenuSwitchRow(
        title = "Audio Pitch Preservation",
        subtitle = "Preserves natural human vocal timbre at high speeds via scaletempo",
        checked = state.audioPitchCorrection,
        onCheckedChange = { state.toggleAudioPitchCorrection() }
    )

    MenuSwitchRow(
        title = "Volume Boost (>100%)",
        subtitle = "Allows swipe travel beyond hardware volume up to 200%",
        checked = state.enableVolumeBoost,
        onCheckedChange = { state.toggleVolumeBoost() }
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: 10-BAND GRAPHIC AUDIO EQUALIZER SUITE
// -------------------------------------------------------------------------------------------------
@Composable
internal fun AudioEqualizerMenuPage(state: PlayerState) {
    val colors = LocalFreedomColors.current

    // Action Header: Preset Chips & Reset EQ
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText("EQUALIZER PRESETS", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp, fontWeight = FontWeight.Bold))

        Box(
            modifier = Modifier
                .touchTarget()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.resetAudioEqualizer() }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            BasicText("Reset EQ", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
        }
    }

    // Preset Chips Row
    val presets = AudioEqualizerPresets.STANDARD_PRESETS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        presets.take(3).forEach { preset ->
            val isSelected = (state.equalizerPreset == preset)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.08f))
                    .clickable { state.applyEqualizerPreset(preset) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    preset,
                    style = TextStyle(
                        color = if (isSelected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                )
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        presets.drop(3).forEach { preset ->
            val isSelected = (state.equalizerPreset == preset)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.08f))
                    .clickable { state.applyEqualizerPreset(preset) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    preset,
                    style = TextStyle(
                        color = if (isSelected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                )
            }
        }
    }

    MenuSectionTitle("10-BAND GRAPHIC EQUALIZER (-12dB .. +12dB)")

    // 10 Band frequency sliders
    val freqLabels = AudioEqualizerPresets.FREQUENCY_LABELS
    freqLabels.forEachIndexed { index, label ->
        val gain = state.audioEqGains.getOrElse(index) { 0 }
        val sign = if (gain > 0) "+" else ""
        MenuSliderRow(
            label = label,
            valueText = "$sign$gain dB",
            value = gain.toFloat(),
            valueRange = -12f..12f,
            onValueChange = { state.setAudioBandGain(index, it.roundToInt()) },
            onStep = { delta -> state.setAudioBandGain(index, gain + delta) },
            onReset = { state.setAudioBandGain(index, 0) }
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: SUBTITLES & ALIGNMENT
// -------------------------------------------------------------------------------------------------
@Composable
internal fun SubtitlesMenuPage(
    state: PlayerState,
    onNavigate: (PlaybackMenuPage) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val subTracks = remember(state.trackListVersion, state.currentSubtitleTrackId, state.subtitlesEnabled) {
        state.getSubtitleTracks()
    }

    MenuSwitchRow(
        title = "Subtitles Enabled",
        checked = state.subtitlesEnabled,
        onCheckedChange = { enabled ->
            state.subtitlesEnabled = enabled
            if (enabled) {
                val first = subTracks.firstOrNull()
                state.selectSubtitleTrack(first?.id ?: 1)
            } else {
                state.selectSubtitleTrack(null)
            }
        }
    )

    Spacer(Modifier.height(8.dp))
    MenuSectionTitle("AVAILABLE TRACKS")

    if (subTracks.isEmpty()) {
        BasicText(
            "No embedded subtitles detected",
            style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.5.sp),
            modifier = Modifier.padding(vertical = 6.dp)
        )
    } else {
        subTracks.forEach { track ->
            val label = buildString {
                append("Track ${track.id}")
                if (track.lang.isNotBlank()) append(" (${track.lang.uppercase()})")
                if (track.title.isNotBlank()) append(": ${track.title}")
            }
            val isSelected = state.subtitlesEnabled && (state.currentSubtitleTrackId == track.id)
            MenuRadioRow(
                label = label,
                selected = isSelected,
                onSelect = { state.selectSubtitleTrack(track.id) }
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    MenuSectionTitle("EXTERNAL SUBTITLES")

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable {
                    state.requestExternalSubtitle = true
                    onDismiss()
                }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText("+ Add Local File", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.accent.copy(alpha = 0.18f))
                .clickable {
                    onNavigate(PlaybackMenuPage.SUBTITLES_ONLINE)
                }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText("🔍 Search Online", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }
    }

    Spacer(Modifier.height(10.dp))
    MenuSectionTitle("STYLE & APPEARANCE")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onNavigate(PlaybackMenuPage.SUBTITLES_CUSTOMIZATION) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText("Subtitle Styling & Fonts", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
            BasicText("Text color, font size, border & background styling", style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp))
        }
        BasicText("›", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 18.sp, fontWeight = FontWeight.Light))
    }

    Spacer(Modifier.height(12.dp))
    MenuSectionTitle("ALIGNMENT & TIMING")

    MenuSliderRow(
        label = "Vertical Position (0% Top - 100% Bottom)",
        valueText = "${state.subPosition}%",
        value = state.subPosition.toFloat(),
        valueRange = 0f..100f,
        onValueChange = { state.adjustSubPosition((it.roundToInt() - state.subPosition)) },
        onStep = { delta -> state.adjustSubPosition(delta) },
        onReset = { state.resetSubPosition() }
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.adjustSubDelay(-0.05) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BasicText("-50ms", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                "${(state.subDelaySec * 1000).toInt()} ms",
                style = TextStyle(color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
            BasicText("Subtitle Sync", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp))
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.adjustSubDelay(0.05) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BasicText("+50ms", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }
    }
}

