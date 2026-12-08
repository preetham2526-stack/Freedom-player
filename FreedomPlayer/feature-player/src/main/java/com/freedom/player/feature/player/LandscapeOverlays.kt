package com.freedom.player.feature.player

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.shape.CircleShape
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib

@Composable
fun CenteredOverlayCard(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(240.dp)
                .background(Color(0xFF141414), RoundedCornerShape(12.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(vertical = 8.dp),
            content = content
        )
    }
}

/**
 * Header HW/SW decode indicator's selector card — 4 explicit options per
 * design-choices.md. Not private: shared by both landscape's and portrait's header
 * (PlayerScreenPortrait.kt), which have the same HW icon and the same centered-card
 * behavior for it.
 */
@Composable
fun HwDecodeSelector(state: PlayerState) {
    val colors = LocalFreedomColors.current // [PATCH-UI-COLOR-AUDIT]
    Column {
        listOf("HW", "HW+", "SW").forEach { option ->
            val isSelected = (state.effectiveDecoderBadge == option)
            val isUnsupported = (option != "SW" && state.isHwDecoderUnsupported)
            val baseLabel = when (option) {
                "HW" -> "HW (Direct Surface - Recommended)"
                "HW+" -> "HW+ (Hardware Copy)"
                "SW" -> "SW (Software)"
                else -> option
            }
            val label = if (isUnsupported) "$baseLabel (Unsupported)" else baseLabel
            BasicText(
                label,
                modifier = Modifier
                    .clickable {
                        state.setDecoderMode(option)
                        state.showHwDecodeMenu = false
                        state.resumeFromOverlay()
                    }
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                style = TextStyle(
                    // [PATCH-UI-COLOR-AUDIT] Dynamic theme accent instead of hardcoded Color(0xFF4FC3F7)
                    color = if (isSelected) colors.accent else if (isUnsupported) Color(0xFFFFB74D) else Color.White,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            )
        }
    }
}



@Composable
internal fun BookmarkDialogOverlay(state: PlayerState, onSave: (String) -> Unit, onCancel: () -> Unit) {
    val colors = LocalFreedomColors.current // [PATCH-UI-COLOR-AUDIT]
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(state.positionMs) {
        val liveBmp = runCatching { `is`.xyz.mpv.MPVLib.grabThumbnail(384) }.getOrNull()
        thumb = liveBmp ?: state.videoPath?.let { FrameThumbnailer.frameAt(it, state.positionMs) }
    }
    fun save() {
        onSave(state.pendingBookmarkNote.ifBlank { "Bookmark" })
        state.pendingBookmarkNote = ""
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Was getting covered by the IME on a short landscape screen — the Save/
            // Cancel row could end up entirely hidden behind the keyboard, so a tap
            // meant for "Save" landed on this scrim instead and silently cancelled with
            // no feedback ("the window just vanishes"). imePadding() shifts this whole
            // overlay up as the keyboard opens so the buttons stay reachable...
            .imePadding()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCancel() },
        contentAlignment = Alignment.Center
    ) {
        // ...but on a short landscape screen the keyboard can still leave less room
        // above it than this card's natural height (title+thumbnail+field+buttons), so
        // centering alone still let Save/Cancel spill behind the keyboard. Capping the
        // card to the actual available height and making it scrollable guarantees they
        // stay reachable (via a scroll) instead of being silently clipped off no matter
        // how little vertical space the keyboard leaves.
        Column(
            modifier = Modifier
                .width(320.dp)
                .heightIn(max = maxHeight * 0.90f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BasicText("Add Bookmark", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF222530)),
                    contentAlignment = Alignment.Center
                ) {
                    thumb?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
            BasicTextField(
                value = state.pendingBookmarkNote,
                onValueChange = { state.pendingBookmarkNote = it },
                textStyle = TextStyle(color = Color(0xFFEEEEEE), fontSize = 13.sp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
            BasicText("Timestamp: ${formatClockShort(state.positionMs)}", style = TextStyle(color = Color.Gray, fontSize = 13.sp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BasicText(
                    "Cancel",
                    modifier = Modifier.clickable { onCancel() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = TextStyle(color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                BasicText(
                    "Save",
                    modifier = Modifier
                        // [PATCH-UI-COLOR-AUDIT] Dynamic theme accent instead of hardcoded Color(0xFF4FC3F7)
                        .background(colors.accent, RoundedCornerShape(6.dp))
                        .clickable { save() }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}



@Composable
fun ChaptersSidebar(
    state: PlayerState,
    onClose: () -> Unit,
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
    val panelBackground = Color(0xFF0D111A).copy(alpha = 0.75f)
    val panelBorder = Color.White.copy(alpha = 0.15f)
    val endNavPadding = latchedBars.calculateEndPadding(LocalLayoutDirection.current)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(panelBackground)
            .border(1.dp, panelBorder)
    ) {
        // Status bar clearance avoiding going under status bar
        val topPadding = minOf(latchedBars.calculateTopPadding(), 14.dp)
        if (topPadding > 0.dp) {
            Spacer(Modifier.height(topPadding))
        }

        if (state.activePanelTab == "add_bookmark") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp + endNavPadding, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        "Add Bookmark",
                        style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        formatClockShort(state.positionMs),
                        style = TextStyle(color = Color.Gray, fontSize = 12.5.sp)
                    )
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                state.activePanelTab = "bookmarks"
                                onClose()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CloseIcon(color = Color.White, size = 20.dp, onClick = {
                        state.activePanelTab = "bookmarks"
                        onClose()
                    })
                }
            }
            AddBookmarkPanel(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 8.dp),
                onSave = { note, posMs ->
                    onAddBookmark(note, posMs)
                    state.activePanelTab = "bookmarks"
                    onClose()
                },
                onClose = {
                    state.activePanelTab = "bookmarks"
                    onClose()
                }
            )
        } else if (state.activePanelTab == "add_chapter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp + endNavPadding, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        "Add Chapter",
                        style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        formatClockShort(state.positionMs),
                        style = TextStyle(color = Color.Gray, fontSize = 12.5.sp)
                    )
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                state.activePanelTab = "chapters"
                                onClose()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CloseIcon(color = Color.White, size = 20.dp, onClick = {
                        state.activePanelTab = "chapters"
                        onClose()
                    })
                }
            }
            AddChapterPanel(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 8.dp),
                onSave = { title, posMs ->
                    onAddChapter(title, posMs)
                    state.activePanelTab = "chapters"
                    onClose()
                },
                onClose = {
                    state.activePanelTab = "chapters"
                    onClose()
                }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp + endNavPadding, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        "In this video",
                        style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        if (state.activePanelTab == "bookmarks") "Bookmarks" else "Chapters",
                        style = TextStyle(color = Color.Gray, fontSize = 12.5.sp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    var headerMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { headerMenuExpanded = !headerMenuExpanded }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ThreeDotsIcon(color = Color.White, size = 18.dp)
                        }

                        if (headerMenuExpanded) {
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, 42),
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
                                                BasicText("⚡ Convert Bookmarks", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium))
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
                                                BasicText("⚡ Convert to Chapters", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(44.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onClose
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CloseIcon(color = Color.White, size = 20.dp, onClick = onClose)
                    }
                }
            }
            PanelTabs(state = state)
            Spacer(Modifier.height(4.dp))
            PanelCardList(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 8.dp),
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
