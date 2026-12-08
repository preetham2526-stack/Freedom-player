@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.FolderIcon
import com.freedom.player.core.ui.components.StarIcon

@Composable
internal fun DropdownItemV2(text: String, isDestructive: Boolean = false, onClick: () -> Unit) {
    val colors = LocalFreedomColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        BasicText(
            text = text,
            style = TextStyle(color = if (isDestructive) FreedomPalette.DangerRed else colors.text, fontSize = 14.sp)
        )
    }
}

/**
 * Minimalist folder card:
 * - Sized compact silhouette in active theme accent.
 * - Circular checkmark when selected; vibrant red unplayed count badge otherwise.
 * - Title turns blue when it contains the last played video.
 * - Subtitle with video count + USB/SD tag if applicable.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderCardV2(
    folder: MediaFolder,
    unplayedCount: Int,
    isLastPlayed: Boolean,
    isFavorite: Boolean = false,
    isSelected: Boolean,
    selectionMode: Boolean,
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
        // Folder Silhouette + Badge / Checkmark (badge drawn AFTER FolderIcon so it always sits ON TOP)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 64.dp, height = 48.dp)
        ) {
            FolderIcon(
                color = colors.folderColor,
                modifier = Modifier.size(width = 58.dp, height = 42.dp),
                showOutline = isLastPlayed
            )

            // Network cloud badge or golden star inside folder icon
            if (folder.storageLabel?.startsWith("NET:") == true) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                    contentDescription = "Network Share",
                    colorFilter = ColorFilter.tint(colors.accent),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 2.dp)
                        .size(19.dp)
                )
            } else if (isFavorite) {
                StarIcon(
                    color = FreedomPalette.StarGold,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 2.dp)
                        .size(17.dp)
                )
            }

            // Selection Checkmark (top-right) or Uniform Solid Accent Pill ON TOP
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
                        val checkTint = contrastTextOn(colors.accent)
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(checkTint, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(checkTint, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (unplayedCount > 0) {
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

        // Folder Name (maximum 2 lines; blue when contains last played video)
        BasicText(
            text = cleanDisplayTitle(folder.name),
            style = TextStyle(
                color = if (isLastPlayed) colors.accent else colors.text,
                fontSize = 13.5.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                fontWeight = if (isLastPlayed) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Subtitle: Total video count + volume tag enclosed in capsule pill
        val isNetwork = folder.storageLabel?.startsWith("NET:") == true
        val countText = if (isNetwork) "Network Storage" else if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos"
        val displayTag = if (isNetwork) folder.storageLabel?.removePrefix("NET:") else folder.storageLabel
        val subtitle = if (displayTag != null) "$countText • $displayTag" else countText
        Box(
            modifier = Modifier
                .background(colors.surfaceContainerHigh.copy(alpha = 0.65f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = colors.textSecondary,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * List view row for folders.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderListRowV2(
    folder: MediaFolder,
    unplayedCount: Int,
    isLastPlayed: Boolean,
    isFavorite: Boolean = false,
    isSelected: Boolean,
    selectionMode: Boolean,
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
                modifier = Modifier.size(width = 50.dp, height = 36.dp),
                showOutline = isLastPlayed
            )

            // Network cloud badge or golden star inside folder icon
            if (folder.storageLabel?.startsWith("NET:") == true) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                    contentDescription = "Network Share",
                    colorFilter = ColorFilter.tint(colors.accent),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 2.dp)
                        .size(17.dp)
                )
            } else if (isFavorite) {
                StarIcon(
                    color = FreedomPalette.StarGold,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 2.dp)
                        .size(15.dp)
                )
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
            } else if (unplayedCount > 0) {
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
                        style = TextStyle(color = contrastTextOn(colors.badgeColor), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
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
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                    fontWeight = if (isLastPlayed) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val isNetwork = folder.storageLabel?.startsWith("NET:") == true
            val countText = if (isNetwork) "Network Storage" else if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos"
            val displayTag = if (isNetwork) folder.storageLabel?.removePrefix("NET:") else folder.storageLabel
            val sub = if (displayTag != null) "$countText • $displayTag" else countText
            BasicText(
                text = sub,
                style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
