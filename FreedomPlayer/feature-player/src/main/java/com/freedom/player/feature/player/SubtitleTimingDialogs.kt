package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors


/**
 * Subtitle Synchronization Stepper Dialog.
 */
@Composable
internal fun SubtitleSyncDialog(
    currentDelaySec: Double,
    onAdjust: (Double) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val delayMs = (currentDelaySec * 1000.0).toInt()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(320.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BasicText("Subtitle Synchronization", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(12.dp))
            BasicText(
                "${if (delayMs > 0) "+$delayMs" else "$delayMs"} ms",
                style = TextStyle(color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SyncButton("-0.5s") { onAdjust(-0.5) }
                SyncButton("-50ms") { onAdjust(-0.05) }
                SyncButton("Reset") { onReset() }
                SyncButton("+50ms") { onAdjust(0.05) }
                SyncButton("+0.5s") { onAdjust(0.5) }
            }

            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.align(Alignment.End).touchTarget().clickable { onDismiss() }) {
                BasicText("DONE", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}


/**
 * Subtitle Speed Adjustment Dialog.
 */
@Composable
internal fun SubtitleSpeedDialog(
    currentSpeed: Double,
    onSpeedChange: (Double) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(300.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BasicText("Subtitle Speed", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(12.dp))
            BasicText(
                "${currentSpeed}x",
                style = TextStyle(color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SyncButton("-0.05x") { onSpeedChange(currentSpeed - 0.05) }
                SyncButton("1.0x") { onReset() }
                SyncButton("+0.05x") { onSpeedChange(currentSpeed + 0.05) }
            }

            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.align(Alignment.End).touchTarget().clickable { onDismiss() }) {
                BasicText("DONE", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

