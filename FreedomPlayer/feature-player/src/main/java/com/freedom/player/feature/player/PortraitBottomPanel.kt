package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.ThreeDotsIcon
import com.freedom.player.core.ui.components.touchTarget

@Composable
fun PortraitBottomPanel(
    state: PlayerState,
    onAddBookmark: (String, Long) -> Unit = { _, _ -> },
    onDeleteBookmark: (String) -> Unit = {},
    onUpdateBookmark: (String, Long, String) -> Unit = { _, _, _ -> },
    onAddChapter: (String, Long) -> Unit = { _, _ -> },
    onDeleteChapter: (String) -> Unit = {},
    onUpdateChapter: (String, Long, String) -> Unit = { _, _, _ -> },
    onClearCustomChapters: () -> Unit = {},
    onRestoreOriginalChapters: () -> Unit = {},
    onConvertBookmarksToChapters: () -> Unit = {},
    onExportChapters: () -> Unit = {},
    latchedBars: PaddingValues
) {
    val colors = LocalFreedomColors.current
    var dragAccum by remember { mutableStateOf(0f) }
    // latchedBars passed down from PlayerScreen.kt rather than computed here — this
    // composable is gated by `if (isPortrait && panelOpen)` in PlayerScreen.kt, which
    // disposes it (and any local remember state) every time the panel closes. Only the
    // bottom component — this sheet's top edge is where the shrunk video ends, not the
    // screen's top, so status-bar clearance doesn't apply here, and (as elsewhere in
    // this file) start/end must not come from the landscape-shared latchedBars either.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .padding(bottom = latchedBars.calculateBottomPadding())
    ) {
        // 1. Centered drag handle bar: swipe down on drag handle to close State 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragEnd = {
                            if (dragAccum > 60f) state.panelOpen = false
                            dragAccum = 0f
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount.y
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
            )
        }

        // 2. Video Title bar: video title on left, three-dot popup on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                if (state.activePanelTab == "add_bookmark") "Add Bookmark" else if (state.activePanelTab == "add_chapter") "Add Chapter" else state.videoTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            )

            if (state.activePanelTab != "add_bookmark" && state.activePanelTab != "add_chapter") {
                var headerMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { headerMenuExpanded = !headerMenuExpanded },
                        contentAlignment = Alignment.Center
                    ) {
                        ThreeDotsIcon(color = Color.White, size = 18.dp)
                    }

                    if (headerMenuExpanded) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            offset = IntOffset(0, 38),
                            onDismissRequest = { headerMenuExpanded = false },
                            properties = PopupProperties(focusable = true)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(230.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF222222))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                    .padding(vertical = 4.dp)
                            ) {
                                if (state.activePanelTab == "chapters") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                state.activePanelTab = "add_chapter"
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("+ Add Chapter", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }

                                    if (state.bookmarks.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                onConvertBookmarksToChapters()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("⚡ Convert Bookmarks", style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }
                                }

                                if (state.chapters.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                onExportChapters()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("📤 Export (.chapters.txt)", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }
                                }

                                if (state.embeddedChapters.isNotEmpty() && state.overrideEmbeddedChapters) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                onRestoreOriginalChapters()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("↺ Restore Original Chapters", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }
                                }

                                if (state.customChapters.isNotEmpty()) {
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                onClearCustomChapters()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("Delete Custom Chapters", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            headerMenuExpanded = false
                                            state.activePanelTab = "add_bookmark"
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("+ Add Bookmark", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                }

                                if (state.bookmarks.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                headerMenuExpanded = false
                                                onConvertBookmarksToChapters()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText("⚡ Convert to Chapters", style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Panel Info Row: Active Chapter Name on left, Elapsed / Total time on right (matches portrait.html line 202)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            state.currentChapterTitle.ifBlank { "No chapters" },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            style = TextStyle(color = Color(0xFFCCCCCC), fontSize = 13.sp)
        )
        BasicText(
            "${formatClockShort(state.positionMs)} / ${formatClockShort(state.durationMs)}",
            style = TextStyle(color = Color(0xFFAAAAAA), fontSize = 13.sp)
        )
    }

    // 4. Mini Progress Bar (matches portrait.html line 206)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(1.5.dp))
    ) {
        val progressFrac = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progressFrac)
                .background(colors.playerAccent, RoundedCornerShape(1.5.dp))
        )
    }

    // 5. Chapters/bookmarks content: tabs + scrollable list, or AddBookmarkPanel / AddChapterPanel
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(top = 4.dp)
    ) {
            if (state.activePanelTab == "add_bookmark") {
                AddBookmarkPanel(
                    state = state,
                    modifier = Modifier.weight(1f),
                    onSave = { note, posMs ->
                        onAddBookmark(note, posMs)
                        state.activePanelTab = "bookmarks"
                        state.panelOpen = false
                    },
                    onClose = {
                        state.activePanelTab = "bookmarks"
                        state.panelOpen = false
                    }
                )
            } else if (state.activePanelTab == "add_chapter") {
                AddChapterPanel(
                    state = state,
                    modifier = Modifier.weight(1f),
                    onSave = { title, posMs ->
                        onAddChapter(title, posMs)
                        state.activePanelTab = "chapters"
                        state.panelOpen = false
                    },
                    onClose = {
                        state.activePanelTab = "chapters"
                        state.panelOpen = false
                    }
                )
            } else {
                PanelTabs(state = state)
                PanelCardList(
                    state = state,
                    modifier = Modifier.weight(1f),
                    onDeleteBookmark = onDeleteBookmark,
                    onUpdateBookmark = onUpdateBookmark,
                    onAddChapterClick = { state.activePanelTab = "add_chapter" },
                    onDeleteChapter = onDeleteChapter,
                    onUpdateChapter = onUpdateChapter,
                    onConvertBookmarksToChapters = onConvertBookmarksToChapters
                )
            }
        }
    }
}
