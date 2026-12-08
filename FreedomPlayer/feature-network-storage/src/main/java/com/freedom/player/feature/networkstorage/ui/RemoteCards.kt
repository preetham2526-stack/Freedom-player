@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.freedom.player.feature.networkstorage.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.FolderIcon
import com.freedom.player.core.ui.components.cleanDisplayTitle
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.RemoteMediaFolder
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.RemoteWatchState
import com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader
import com.freedom.player.feature.networkstorage.thumbnail.rememberRemoteThumbnail
import java.util.Locale

@Composable
fun RemoteMediaFolderCard(
    folder: RemoteMediaFolder,
    isSelected: Boolean = false,
    isLastPlayed: Boolean = false,
    unplayedCount: Int = folder.videoCount,
    showUnplayedBadge: Boolean = true,
    isPinned: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                when {
                    isSelected -> colors.accent.copy(alpha = 0.16f)
                    isLastPlayed -> colors.accent.copy(alpha = 0.10f)
                    else -> colors.surface
                }
            )
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(22.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 64.dp, height = 48.dp)
        ) {
            FolderIcon(
                color = colors.folderColor,
                modifier = Modifier.size(width = 60.dp, height = 44.dp)
            )

            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 2.dp)
                    .size(19.dp)
            )

            // Pin badge on top-left
            if (isPinned && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-4).dp, y = (-2).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_floating_pin),
                        contentDescription = "Pinned",
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(Color.White, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (unplayedCount > 0 && showUnplayedBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (unplayedCount > 99) "99+" else "$unplayedCount",
                        style = TextStyle(
                            color = contrastTextOn(colors.badgeColor),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        BasicText(
            text = cleanDisplayTitle(folder.name),
            style = TextStyle(
                color = if (isLastPlayed) colors.accent else colors.text,
                fontSize = 14.sp,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(3.dp))

        val countText = if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos"
        Box(
            modifier = Modifier
                .background(colors.surfaceContainerHigh.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            BasicText(
                text = countText,
                style = TextStyle(
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 1:1 Parity with FreedomPlayer's FolderListRowV2 for Network Storage FolderScreen List View.
 */
@Composable
fun RemoteMediaFolderListRow(
    folder: RemoteMediaFolder,
    isSelected: Boolean = false,
    isLastPlayed: Boolean = false,
    unplayedCount: Int = folder.videoCount,
    showUnplayedBadge: Boolean = true,
    isPinned: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                when {
                    isSelected -> colors.accent.copy(alpha = 0.16f)
                    isLastPlayed -> colors.accent.copy(alpha = 0.08f)
                    else -> colors.surface
                }
            )
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(width = 54.dp, height = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            FolderIcon(
                color = colors.folderColor,
                modifier = Modifier.size(width = 50.dp, height = 36.dp)
            )

            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 2.dp)
                    .size(16.dp)
            )

            if (isPinned && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_floating_pin),
                        contentDescription = "Pinned",
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val checkTint = contrastTextOn(colors.accent)
                        Canvas(modifier = Modifier.size(9.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(checkTint, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(checkTint, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (unplayedCount > 0 && showUnplayedBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (unplayedCount > 99) "99+" else "$unplayedCount",
                        style = TextStyle(
                            color = contrastTextOn(colors.badgeColor),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = cleanDisplayTitle(folder.name),
                style = TextStyle(
                    color = if (isLastPlayed) colors.accent else colors.text,
                    fontSize = 14.5.sp,
                    fontFamily = FontFamily.Default,
                    fontWeight = if (isLastPlayed) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val countText = if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos"
            val sub = if (!folder.storageLabel.isNullOrBlank()) "$countText • ${folder.storageLabel}" else countText
            BasicText(
                text = sub,
                style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 1:1 Parity with FreedomPlayer's FolderCardV2:
 * - Compact folder silhouette (FolderIcon) in theme accent
 * - Centered network cloud badge
 * - Red count badge in top-right
 * - Centered title (max 2 lines, ellipsis)
 * - Capsule subtitle pill (X videos • Network)
 * - Long-press multi-select support
 */
@Composable
fun RemoteFolderCard(
    item: RemoteMediaItem,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (isSelected) {
                    Modifier
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Folder Silhouette + Badge / Checkmark
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 64.dp, height = 48.dp)
        ) {
            FolderIcon(
                color = colors.folderColor,
                modifier = Modifier.size(width = 60.dp, height = 44.dp)
            )

            // Centered cloud badge in accent blue
            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 2.dp)
                    .size(19.dp)
            )

            // Selection Checkmark (top-right) or Red Count Badge
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(Color.White, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (item.childCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .background(colors.badgeRed, shape = RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (item.childCount > 99) "99+" else "${item.childCount}",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Folder Name
        BasicText(
            text = cleanDisplayTitle(item.name),
            style = TextStyle(
                color = colors.text,
                fontSize = 14.sp,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(3.dp))

        // Subtitle capsule pill
        val countText = if (item.childCount > 0) "${item.childCount} videos" else "Folder"
        val subtitle = "$countText • ${item.serverType.name}"
        Box(
            modifier = Modifier
                .background(colors.surfaceContainerHigh.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 1:1 Parity with FreedomPlayer's VideoCardV2 (Image 2):
 * - Clean 16:9 aspect ratio thumbnail (never squashed or distorted)
 * - Red "NEW" badge on top-left of thumbnail
 * - Duration badge pill at bottom-right of thumbnail (HH:MM:SS)
 * - Title below thumbnail (max 2 lines)
 * - NO inline download buttons, NO format tags covering artwork
 * - Long-press multi-select support with selection checkmark
 */
@Composable
fun RemoteVideoCard(
    item: RemoteMediaItem,
    thumbnailLoader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager,
    watchState: RemoteWatchState? = null,
    isLastPlayed: Boolean = false,
    isSelected: Boolean = false,
    isFavorite: Boolean = false,
    selectionMode: Boolean = false,
    showNewBadge: Boolean = true,
    showWatchedBadge: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val thumbnailBitmap by rememberRemoteThumbnail(item, thumbnailLoader, storageManager)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(if (isSelected) colors.accent.copy(alpha = 0.16f) else colors.surface)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(22.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp)
    ) {
        // 16:9 Aspect Ratio Media Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val thumb = thumbnailBitmap
            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Subtle dark frosted container with center play icon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_play),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val isUnwatched = watchState == null || (watchState.lastPlayedAtMs == 0L && !watchState.isFinished)
            val isWatched = watchState != null && watchState.isFinished
            val hasProgress = watchState != null && watchState.positionMs > 0 && !watchState.isFinished

            // High-contrast badge "NEW" pill (only when unplayed) or "WATCHED" Badge
            if (isUnwatched && !selectionMode && showNewBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "NEW",
                        style = TextStyle(
                            color = contrastTextOn(colors.badgeColor),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        )
                    )
                }
            } else if (isWatched && !selectionMode && showWatchedBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "WATCHED",
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }

            val cachedDuration = remember(item.id) { storageManager.getItemDuration(item.id) }
            val effectiveDuration = if (item.durationMs > 0L) {
                item.durationMs
            } else if ((watchState?.durationMs ?: 0L) > 0L) {
                watchState!!.durationMs
            } else {
                cachedDuration
            }

            // Bottom Progress Bar (when partially watched)
            if (hasProgress && watchState != null) {
                val effDur = if (effectiveDuration > 0) effectiveDuration else watchState.durationMs
                if (effDur > 0) {
                    val progress = (watchState.positionMs.toFloat() / effDur.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(colors.accent)
                        )
                    }
                }
            }

            // Top-Right: Favorite Star Badge (when not in selection mode)
            if (isFavorite && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_star),
                        contentDescription = "Favorite",
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Top-Right: Selection Checkmark (in selection mode)
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(Color.White, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            }

            // Bottom-Right: Duration or Size Badge Pill matching FreedomPlayer local
            val badgeText = if (effectiveDuration > 0L) formatDuration(effectiveDuration) else if (item.sizeBytes > 0L) formatFileSize(item.sizeBytes) else ""
            if (badgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp)
                ) {
                    BasicText(
                        text = badgeText,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Title below thumbnail (left-aligned, blue when last played, clean display name with 21sp breathing room)
        BasicText(
            text = cleanDisplayTitle(item.name),
            style = TextStyle(
                color = if (isSelected || isLastPlayed) colors.accent else colors.text,
                fontSize = 14.sp,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Start,
                lineHeight = 21.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}

/**
 * List row for Remote Network Folders matching FolderListRowV2.
 */
@Composable
fun RemoteFolderListRow(
    item: RemoteMediaItem,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isSelected) {
                    Modifier
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 46.dp, height = 34.dp)
        ) {
            FolderIcon(
                color = colors.folderColor,
                modifier = Modifier.size(width = 42.dp, height = 30.dp)
            )
            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = Modifier.size(15.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = item.name,
                style = TextStyle(
                    color = colors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            val countText = if (item.childCount > 0) "${item.childCount} videos • ${item.serverType.name}" else "Folder • ${item.serverType.name}"
            BasicText(
                text = countText,
                style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val w = size.width
                        val h = size.height
                        val stroke = 2f.dp.toPx()
                        drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                }
            }
        } else {
            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_dropdown_chevron),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.textSecondary.copy(alpha = 0.5f)),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * List row for Remote Network Videos matching VideoListRowV2.
 */
@Composable
fun RemoteVideoListRow(
    item: RemoteMediaItem,
    thumbnailLoader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager,
    watchState: RemoteWatchState? = null,
    isLastPlayed: Boolean = false,
    isSelected: Boolean = false,
    isFavorite: Boolean = false,
    selectionMode: Boolean = false,
    showNewBadge: Boolean = true,
    showWatchedBadge: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val thumbnailBitmap by rememberRemoteThumbnail(item, thumbnailLoader, storageManager)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) colors.accent.copy(alpha = 0.16f) else colors.surface)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 16:9 Thumbnail (116dp x 65dp)
        Box(
            modifier = Modifier
                .width(116.dp)
                .height(65.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val thumb = thumbnailBitmap
            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_play),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(20.dp)
                )
            }

            val isUnwatched = watchState == null || (watchState.lastPlayedAtMs == 0L && !watchState.isFinished)
            val isWatched = watchState != null && watchState.isFinished
            val hasProgress = watchState != null && watchState.positionMs > 0 && !watchState.isFinished

            // Top-Left: High-contrast "NEW" Pill or "WATCHED" Badge
            if (isUnwatched && !selectionMode && showNewBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "NEW",
                        style = TextStyle(
                            color = contrastTextOn(colors.badgeColor),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            } else if (isWatched && !selectionMode && showWatchedBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "WATCHED",
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }

            val cachedDuration = remember(item.id) { storageManager.getItemDuration(item.id) }
            val effectiveDuration = if (item.durationMs > 0L) {
                item.durationMs
            } else if ((watchState?.durationMs ?: 0L) > 0L) {
                watchState!!.durationMs
            } else {
                cachedDuration
            }

            // Bottom Progress Bar
            if (hasProgress && watchState != null) {
                val effDur = if (effectiveDuration > 0) effectiveDuration else watchState.durationMs
                if (effDur > 0) {
                    val progress = (watchState.positionMs.toFloat() / effDur.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(colors.accent)
                        )
                    }
                }
            }

            if (isFavorite && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_star),
                        contentDescription = "Favorite",
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            if (effectiveDuration > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = formatDuration(effectiveDuration),
                        style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = cleanDisplayTitle(item.name),
                style = TextStyle(
                    color = if (isLastPlayed) colors.accent else colors.text,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 21.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (item.sizeBytes > 0L) {
                BasicText(
                    text = formatFileSize(item.sizeBytes),
                    style = TextStyle(color = colors.textSecondary, fontSize = 11.sp)
                )
            }
        }

        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val w = size.width
                        val h = size.height
                        val stroke = 2f.dp.toPx()
                        drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

fun formatDuration(durationMillis: Long): String {
    if (durationMillis <= 0) return ""
    val totalSeconds = durationMillis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
