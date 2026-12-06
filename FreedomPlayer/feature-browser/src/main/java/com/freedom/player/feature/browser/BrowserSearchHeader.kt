@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.touchTarget

/**
 * Floating pill Search & Actions header in normal browsing mode.
 */
@Composable
internal fun SearchHeaderV2(
    query: String,
    onQueryChange: (String) -> Unit,
    currentFolder: MediaFolder?,
    searchBarStyle: String = "fossify",
    onBack: () -> Unit,
    onOpenHamburger: () -> Unit,
    onOpenViewType: () -> Unit,
    onOpenGroupBy: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenColumnCount: () -> Unit,
    onOpenFolderColor: (() -> Unit)? = null,
    onOpenBadgeColor: (() -> Unit)? = null,
    onRefresh: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    isSearchActiveInFolder: Boolean = false,
    onSearchActiveInFolderChange: (Boolean) -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val cornerShape = if (searchBarStyle == "capsule") CircleShape else RoundedCornerShape(22.dp)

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
                .shadow(4.dp, cornerShape, clip = false)
                .clip(cornerShape)
                .background(colors.chromeSurface)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentFolder != null) {
                // Left: Back button inside folder
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_back),
                        contentDescription = "Back",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))

                if (!isSearchActiveInFolder && query.isEmpty()) {
                    // Option B: Folder Title displayed clearly as header
                    BasicText(
                        text = currentFolder.name,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )

                    // Interactive Search Icon to expand search field
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onSearchActiveInFolderChange(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_search),
                            contentDescription = "Search",
                            colorFilter = ColorFilter.tint(colors.textSecondary),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                } else {
                    // Active search field inside folder
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_search),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.textSecondary),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .weight(1f)
                            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    )

                    Canvas(
                        modifier = Modifier
                            .touchTarget()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                onQueryChange("")
                                onSearchActiveInFolderChange(false)
                            }
                            .padding(8.dp)
                    ) {
                        val s = size.width
                        val stroke = 2f.dp.toPx()
                        drawLine(colors.textSecondary, Offset(s * 0.25f, s * 0.25f), Offset(s * 0.75f, s * 0.75f), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(colors.textSecondary, Offset(s * 0.75f, s * 0.25f), Offset(s * 0.25f, s * 0.75f), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                }
            } else {
                // Left: Hamburger icon at root
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenHamburger),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_menu),
                        contentDescription = "Menu",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))

                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_search),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.textSecondary),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        BasicText(
                            text = "Search",
                            style = TextStyle(
                                color = colors.textSecondary.copy(alpha = 0.65f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    )
                }

                if (query.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .touchTarget()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") }
                            .padding(8.dp)
                    ) {
                        val s = size.width
                        val stroke = 2f.dp.toPx()
                        drawLine(colors.textSecondary, Offset(s * 0.25f, s * 0.25f), Offset(s * 0.75f, s * 0.75f), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(colors.textSecondary, Offset(s * 0.75f, s * 0.25f), Offset(s * 0.25f, s * 0.75f), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Sort Icon (crisp M3 rounded vector)
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSort),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_sort),
                    contentDescription = "Sort",
                    colorFilter = ColorFilter.tint(colors.text),
                    modifier = Modifier.size(22.dp)
                )
            }

            // 3-dot overflow menu
            Box {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                        contentDescription = "More options",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(22.dp)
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
                                .padding(top = 42.dp, end = 6.dp)
                                .width(216.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.surfaceContainerHigh)
                                .padding(vertical = 8.dp)
                        ) {
                            DropdownItemV2(
                                text = "Refresh"
                            ) {
                                menuExpanded = false
                                onRefresh()
                            }

                            DropdownItemV2(
                                text = "Change view type"
                            ) {
                                menuExpanded = false
                                onOpenViewType()
                            }

                            DropdownItemV2(text = "Group by") {
                                menuExpanded = false
                                onOpenGroupBy()
                            }

                            DropdownItemV2(text = "Column count") {
                                menuExpanded = false
                                onOpenColumnCount()
                            }

                            if (currentFolder == null && onOpenFolderColor != null) {
                                DropdownItemV2(text = "Folder color") {
                                    menuExpanded = false
                                    onOpenFolderColor()
                                }
                            }

                            if (onOpenBadgeColor != null) {
                                DropdownItemV2(text = "Badge color") {
                                    menuExpanded = false
                                    onOpenBadgeColor()
                                }
                            }

                            DropdownItemV2(text = "Settings") {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        }
                    }
                }
            }
        }
    }
}
}
