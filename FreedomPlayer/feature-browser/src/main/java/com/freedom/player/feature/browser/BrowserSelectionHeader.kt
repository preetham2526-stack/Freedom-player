@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.touchTarget

/**
 * Top Action Bar during Multi-Selection Mode.
 * Header displays counter formatted as "$selectedCount/$totalCount" (e.g. 3/15).
 * Directly exposes Rename and Properties icons in header when 1 item selected.
 */
@Composable
internal fun SelectionHeaderV2(
    selectedCount: Int,
    totalCount: Int,
    isFolderView: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onMarkAs: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onProperties: () -> Unit,
    onCopyTo: () -> Unit,
    onMoveTo: () -> Unit,
    onAddToFavorites: () -> Unit,
    onOpenWith: () -> Unit,
    onAddToPlaylist: () -> Unit = {},
    onPlaySelected: () -> Unit = {},
    isFavorite: Boolean
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(50.dp)
                .shadow(4.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(colors.chromeSurface)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Arrow Button to cancel selection
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_back),
                        contentDescription = "Cancel selection",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Counter Pill: "1 / 25"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "$selectedCount / $totalCount",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // 1. Delete Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_delete),
                        contentDescription = "Delete",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 2. Info / Properties Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onProperties),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_info),
                        contentDescription = "Properties",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 3. Rename Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRename),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_edit),
                        contentDescription = "Rename",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 4. Favorite Toggle Button (Star)
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAddToFavorites),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            if (isFavorite) CoreUiR.drawable.ic_m3_star else CoreUiR.drawable.ic_m3_star_outline
                        ),
                        contentDescription = "Favorite",
                        colorFilter = ColorFilter.tint(if (isFavorite) FreedomPalette.StarGold else colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 5. Three Dots Overflow Menu
                Box {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                            contentDescription = "More options",
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (menuExpanded) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            onDismissRequest = { menuExpanded = false },
                            properties = PopupProperties(focusable = true)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 48.dp, end = 6.dp)
                                    .width(220.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(colors.surfaceContainerHigh)
                                    .padding(vertical = 8.dp)
                            ) {
                            val isAllSelected = selectedCount == totalCount && totalCount > 0
                            DropdownItemV2(text = if (isAllSelected) "Deselect all" else "Select all") {
                                menuExpanded = false
                                if (isAllSelected) {
                                    onClose()
                                } else {
                                    onSelectAll()
                                }
                            }

                            if (!isFolderView && selectedCount > 0) {
                                DropdownItemV2(text = "Play selected") {
                                    menuExpanded = false
                                    onPlaySelected()
                                }

                                DropdownItemV2(text = "Add to playlist...") {
                                    menuExpanded = false
                                    onAddToPlaylist()
                                }
                            }

                            DropdownItemV2(text = "Share") {
                                menuExpanded = false
                                onShare()
                            }

                            // "Open with" when 1 video file is selected (Fossify parity: cab_open_with)
                            if (!isFolderView && selectedCount == 1) {
                                DropdownItemV2(text = "Open with") {
                                    menuExpanded = false
                                    onOpenWith()
                                }
                            }

                            // "Copy path" when 1 item is selected (Fossify parity: cab_copy_path)
                            if (selectedCount == 1) {
                                DropdownItemV2(text = "Copy path to clipboard") {
                                    menuExpanded = false
                                    onCopyPath()
                                }
                            }

                            DropdownItemV2(text = "Mark as...") {
                                menuExpanded = false
                                onMarkAs()
                            }

                            DropdownItemV2(text = "Copy to") {
                                menuExpanded = false
                                onCopyTo()
                            }

                            DropdownItemV2(text = "Move to") {
                                menuExpanded = false
                                onMoveTo()
                            }

                            DropdownItemV2(text = if (isFavorite) "Remove from Favorites" else "Add to Favorites") {
                                menuExpanded = false
                                onAddToFavorites()
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
