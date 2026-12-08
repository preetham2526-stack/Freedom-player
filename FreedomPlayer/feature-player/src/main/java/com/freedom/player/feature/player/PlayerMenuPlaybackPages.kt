package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib


// -------------------------------------------------------------------------------------------------
// CATEGORY 1: PLAYBACK
// -------------------------------------------------------------------------------------------------
@Composable
internal fun PlaybackCategoryPage(
    state: PlayerState,
    onNavigate: (PlaybackMenuPage) -> Unit,
    appSettings: AppSettings? = null,
    onUpdateSettings: ((AppSettings) -> Unit)? = null
) {
    MenuOptionRow(
        icon = { SpeedGaugeIcon(color = Color(0xFF38BDF8)) },
        title = "Playback Speed",
        badge = "${state.playbackSpeed}x",
        onClick = { onNavigate(PlaybackMenuPage.SPEED) }
    )
    MenuOptionRow(
        icon = { LoopArrowsIcon(color = Color(0xFF818CF8)) },
        title = "Repeat Mode",
        badge = when (state.loopState) {
            LoopState.OFF -> "Off"
            LoopState.SINGLE -> "Repeat One"
            LoopState.PLAYLIST -> "Repeat All"
        },
        onClick = { onNavigate(PlaybackMenuPage.REPEAT) }
    )
    MenuOptionRow(
        icon = { SleepMoonIcon(color = Color(0xFFF472B6)) },
        title = "Sleep Timer",
        badge = state.sleepTimerRemainingSec?.let {
            "%d:%02d".format(it / 60, it % 60)
        } ?: state.sleepTimerOption.label,
        onClick = { onNavigate(PlaybackMenuPage.SLEEP_TIMER) }
    )

    if (appSettings != null && onUpdateSettings != null) {
        MenuOptionRow(
            icon = { AspectRatioIcon(color = Color(0xFFA78BFA)) },
            title = "Portrait Swipe-Down",
            badge = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") "Miniplayer" else "Collapse",
            onClick = {
                val next = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") "collapse_state_1" else "minimize_miniplayer"
                onUpdateSettings(appSettings.copy(portraitSwipeDownAction = next))
                state.showToast("Swipe-down: " + (if (next == "minimize_miniplayer") "Miniplayer" else "Collapse to State 1"))
            }
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: SPEED
// -------------------------------------------------------------------------------------------------
@Composable
internal fun SpeedMenuPage(state: PlayerState) {
    val speedOptions = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)

    speedOptions.forEach { speed ->
        val isSelected = (state.playbackSpeed == speed)
        MenuRadioRow(
            label = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
            selected = isSelected,
            onSelect = {
                state.playbackSpeed = speed
                MPVLib.setPropertyDouble("speed", speed.toDouble())
                state.showToast("Speed: ${speed}x")
            }
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: REPEAT / LOOP
// -------------------------------------------------------------------------------------------------
@Composable
internal fun RepeatMenuPage(state: PlayerState) {
    MenuRadioRow(
        label = "Off (Play Once)",
        selected = (state.loopState == LoopState.OFF),
        onSelect = {
            state.loopState = LoopState.OFF
            MPVLib.setPropertyString("loop-file", "no")
            state.showToast("Repeat: Off")
        }
    )
    MenuRadioRow(
        label = "Repeat Current Video",
        selected = (state.loopState == LoopState.SINGLE),
        onSelect = {
            state.loopState = LoopState.SINGLE
            MPVLib.setPropertyString("loop-file", "inf")
            state.showToast("Repeat: Single Video")
        }
    )
    MenuRadioRow(
        label = "Repeat Playlist / Folder",
        selected = (state.loopState == LoopState.PLAYLIST),
        onSelect = {
            state.loopState = LoopState.PLAYLIST
            MPVLib.setPropertyString("loop-file", "no")
            state.showToast("Repeat: Playlist")
        }
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: SLEEP TIMER
// -------------------------------------------------------------------------------------------------
@Composable
internal fun SleepTimerMenuPage(state: PlayerState) {
    SleepTimerOption.entries.forEach { option ->
        val isSelected = (state.sleepTimerOption == option)
        MenuRadioRow(
            label = option.label,
            selected = isSelected,
            onSelect = { state.setSleepTimer(option) }
        )
    }
}

