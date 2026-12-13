package com.freedom.player.feature.browser

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import com.freedom.player.core.ui.FreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.CastIcon
import com.freedom.player.core.ui.components.MinimizeIcon
import com.freedom.player.core.ui.components.PauseIcon
import com.freedom.player.core.ui.components.PlayIcon
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.network.fcast.CastConnectionState
import com.freedom.player.core.network.fcast.FCastController
import com.freedom.player.core.data.WatchState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Floating Action Controls and Background Overlays for BrowserScreenV2:
 * 1. Resume Last Played FAB
 * 2. Floating Copy/Move Progress Window (minimized pill & expanded card)
 * 3. Floating Cast Mini-Bar when a session is active in the background
 */

@Composable
internal fun BoxScope.BrowserResumeFab(
    selectionMode: Boolean,
    currentFolderId: String?,
    folderVideos: List<MediaFile>,
    watchStates: Map<String, WatchState>,
    lastPlayedPath: String?,
    lastPlayedTitle: String?,
    displayFolders: List<MediaFolder>,
    colors: FreedomColors,
    context: Context,
    scope: CoroutineScope,
    repo: MediaStoreRepository,
    onPlayVideo: (title: String, path: String?, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    isBottomNavVisible: Boolean = true,
    isMiniPlayerVisible: Boolean = false
) {
    if (!selectionMode) {
        val miniPlayerClearance by animateDpAsState(
            targetValue = if (isMiniPlayerVisible) 68.dp else 0.dp,
            label = "fabMiniPlayerClearance"
        )
        val isInsideFolder = currentFolderId != null
        val folderLastPlayed = remember(currentFolderId, folderVideos, watchStates, lastPlayedPath) {
            if (currentFolderId == null) {
                null
            } else {
                folderVideos.firstOrNull { it.path == lastPlayedPath }
                    ?: folderVideos
                        .filter { (watchStates[it.path]?.lastPlayedAtMs ?: 0L) > 0L }
                        .maxByOrNull { watchStates[it.path]?.lastPlayedAtMs ?: 0L }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = (if (isBottomNavVisible) 72.dp else 24.dp) + miniPlayerClearance)
                .size(52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.accent)
                .clickable {
                    if (isInsideFolder) {
                        if (folderLastPlayed != null) {
                            onPlayVideo(folderLastPlayed.name, folderLastPlayed.path, folderLastPlayed.id, folderLastPlayed.dateModifiedMs, folderLastPlayed.isPortrait)
                        } else {
                            val firstVid = folderVideos.firstOrNull()
                            if (firstVid != null) {
                                onPlayVideo(firstVid.name, firstVid.path, firstVid.id, firstVid.dateModifiedMs, firstVid.isPortrait)
                            } else {
                                Toast.makeText(context, "No videos in this folder", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        val path = lastPlayedPath
                        val title = lastPlayedTitle ?: "Video"
                        if (path != null) {
                            onPlayVideo(title, path, -1L, 0L, false)
                        } else {
                            scope.launch(Dispatchers.IO) {
                                val firstFolder = displayFolders.firstOrNull { it.videoCount > 0 }
                                val fallbackVid = if (firstFolder != null) repo.getVideosInFolder(firstFolder.id).firstOrNull() else null
                                withContext(Dispatchers.Main) {
                                    if (fallbackVid != null) {
                                        onPlayVideo(fallbackVid.name, fallbackVid.path, fallbackVid.id, fallbackVid.dateModifiedMs, fallbackVid.isPortrait)
                                    } else {
                                        Toast.makeText(context, "No videos found to play", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            PlayIcon(color = contrastTextOn(colors.accent), size = 22.dp)
        }
    }
}

@Composable
internal fun BoxScope.BrowserCopyMoveOverlay(
    isCopyingInProgress: Boolean,
    isCopyMinimized: Boolean,
    onSetMinimized: (Boolean) -> Unit,
    isMoveOperation: Boolean,
    copyTitle: String,
    copyCurrentFileName: String,
    copyItemIndex: Int,
    copyTotalItems: Int,
    copyBytesCopied: Long,
    copyTotalBytes: Long,
    onCancel: () -> Unit,
    colors: FreedomColors,
    isBottomNavVisible: Boolean = true
) {
    if (isCopyingInProgress) {
        if (isCopyMinimized) {
            // Floating pill at the bottom-right corner just above the FAB
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = if (isBottomNavVisible) 130.dp else 80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.5.dp, colors.accent, RoundedCornerShape(20.dp))
                    .clickable { onSetMinimized(false) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val pct = if (copyTotalBytes > 0) ((copyBytesCopied * 100) / copyTotalBytes).toInt() else 0
                    BasicText(
                        text = "${if (isMoveOperation) "Moving" else "Copying"}... $pct%",
                        style = TextStyle(color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(colors.accent, CircleShape)
                    )
                }
            }
        } else {
            // Expanded floating progress card
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = copyTitle,
                            style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        // Minimize button
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onSetMinimized(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            MinimizeIcon(color = colors.textSecondary, size = 18.dp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        // Cancel button
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .clip(RoundedCornerShape(6.dp))
                                .background(FreedomPalette.DangerRed.copy(alpha = 0.2f))
                                .clickable { onCancel() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            BasicText(
                                text = "Cancel",
                                style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    BasicText(
                        text = copyCurrentFileName,
                        style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress bar
                    val progressFraction = if (copyTotalBytes > 0) {
                        (copyBytesCopied.toFloat() / copyTotalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.accent)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        val pct = (progressFraction * 100).toInt()
                        BasicText(
                            text = "$pct%",
                            style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        BasicText(
                            text = "${formatSize(copyBytesCopied)} / ${formatSize(copyTotalBytes)}  ($copyItemIndex/$copyTotalItems)",
                            style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.BrowserCastMiniBar(
    castController: FCastController?,
    onReturnToPlayer: (() -> Unit)?,
    colors: FreedomColors,
    scope: CoroutineScope
) {
    if (castController != null && castController.state == CastConnectionState.CASTING) {
        val playbackStatus by castController.playbackStatus.collectAsState()
        val deviceName = castController.connectedDeviceName ?: "TV"
        val videoTitle = castController.currentVideoTitle ?: "Casting Media"
        val isPlaying = playbackStatus?.isPlaying ?: true

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface.copy(alpha = 0.95f))
                .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .clickable { onReturnToPlayer?.invoke() }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CastIcon(color = colors.accent, size = 24.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = videoTitle,
                        style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Playing on $deviceName",
                        style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Normal),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .clickable {
                            scope.launch {
                                if (isPlaying) castController.pause() else castController.resume()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        PauseIcon(color = colors.text, size = 18.dp)
                    } else {
                        PlayIcon(color = colors.text, size = 18.dp)
                    }
                }
            }
        }
    }
}
