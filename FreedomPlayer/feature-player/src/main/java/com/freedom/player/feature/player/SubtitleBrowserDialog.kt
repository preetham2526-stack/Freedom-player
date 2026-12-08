package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette

import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import java.io.File


/**
 * Local Subtitle Directory Browser Dialog (Screenshot 2 Parity).
 */
@Composable
internal fun LocalSubtitleBrowserDialog(
    initialPath: String,
    onDismiss: () -> Unit,
    onSelectFile: (File) -> Unit,
    onBrowseSystem: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var currentDir by remember { mutableStateOf(File(initialPath).let { if (it.exists() && it.isDirectory) it else Environment.getExternalStorageDirectory() }) }
    val files = remember(currentDir) {
        currentDir.listFiles()?.filter { file ->
            file.isDirectory || file.extension.lowercase() in listOf("srt", "vtt", "ass", "ssa")
        }?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(0.95f)
                .heightIn(max = 330.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText("Open subtitle file", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    BasicText(
                        currentDir.absolutePath,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable { onBrowseSystem() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText("Browse System", style = TextStyle(color = colors.playerAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Folder up
                if (currentDir.parentFile != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { currentDir = currentDir.parentFile!! }
                                .padding(vertical = 7.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText("↩", style = TextStyle(color = FreedomPalette.SuccessGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                            BasicText("(Folder up)", style = TextStyle(color = FreedomPalette.SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }

                items(files) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (file.isDirectory) {
                                    currentDir = file
                                } else {
                                    onSelectFile(file)
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            if (file.isDirectory) "📁" else "📄",
                            style = TextStyle(fontSize = 13.sp)
                        )
                        BasicText(
                            file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = if (file.isDirectory) Color.White else colors.playerAccent,
                                fontSize = 12.5.sp,
                                fontWeight = if (file.isDirectory) FontWeight.Normal else FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .touchTarget()
                    .clickable { onDismiss() }
                    .padding(4.dp)
            ) {
                BasicText("CLOSE", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

