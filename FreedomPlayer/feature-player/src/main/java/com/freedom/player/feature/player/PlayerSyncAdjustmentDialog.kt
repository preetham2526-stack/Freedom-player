package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.touchTarget


@Composable
fun SyncAdjustmentDialog(
    title: String,
    currentValueText: String,
    stepDownLabel: String,
    stepUpLabel: String,
    onStepDown: () -> Unit,
    onReset: () -> Unit,
    onStepUp: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(280.dp)
                .background(colors.surface, RoundedCornerShape(12.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BasicText(
                title,
                style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(16.dp))
            BasicText(
                currentValueText,
                style = TextStyle(color = colors.playerAccent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(colors.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStepDown() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    BasicText(stepDownLabel, style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(colors.surfaceContainerHigh.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onReset() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    BasicText("RESET", style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(colors.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStepUp() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    BasicText(stepUpLabel, style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .touchTarget()
                    .clickable { onDismiss() }
                    .padding(4.dp)
            ) {
                BasicText("DONE", style = TextStyle(color = colors.playerAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

