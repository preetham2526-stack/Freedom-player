package com.freedom.player.feature.browser

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.model.CustomPlaylist
import com.freedom.player.core.data.model.PlaylistItem
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddToPlaylistDialog(
    libraryStore: MediaLibraryStore,
    targetVideos: List<MediaFile>,
    onDismiss: () -> Unit,
    onSuccess: (playlistName: String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    var playlists by remember { mutableStateOf<List<CustomPlaylist>>(emptyList()) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        playlists = libraryStore.getUserPlaylists()
    }

    val playlistItems = remember(targetVideos) {
        targetVideos.map {
            PlaylistItem(
                title = it.name,
                path = it.path,
                mediaId = it.id,
                durationMs = it.durationMillis,
                sizeBytes = it.sizeBytes,
                dateModifiedMs = it.dateModifiedMs,
                isPortrait = it.isPortrait
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BasicText(
                    text = if (isCreatingNew) "New Playlist" else "Add to Playlist",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                BasicText(
                    text = "${playlistItems.size} ${if (playlistItems.size == 1) "video" else "videos"} selected",
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isCreatingNew) {
                    val focusRequester = remember { FocusRequester() }
                    LaunchedEffect(isCreatingNew) {
                        focusRequester.requestFocus()
                    }
                    val createAndAdd: () -> Unit = {
                        val trimmed = newPlaylistName.trim()
                        if (trimmed.isNotBlank()) {
                            scope.launch {
                                val newPl = CustomPlaylist(
                                    id = UUID.randomUUID().toString(),
                                    name = trimmed,
                                    items = playlistItems
                                )
                                libraryStore.saveUserPlaylist(newPl)
                                onSuccess(trimmed)
                                onDismiss()
                            }
                        }
                    }

                    BasicTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { createAndAdd() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.background)
                                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                                    .clickable { focusRequester.requestFocus() }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (newPlaylistName.isEmpty()) {
                                    BasicText(
                                        text = "Playlist name",
                                        style = TextStyle(
                                            color = colors.textSecondary.copy(alpha = 0.6f),
                                            fontSize = 15.sp
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .clickable { isCreatingNew = false }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            BasicText(
                                text = "Cancel",
                                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val canCreate = newPlaylistName.trim().isNotBlank()
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (canCreate) colors.accent else colors.accent.copy(alpha = 0.35f))
                                .clickable(enabled = canCreate, onClick = createAndAdd)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            BasicText(
                                text = "Create",
                                style = TextStyle(
                                    color = contrastTextOn(colors.accent),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                } else {
                    // Create New Playlist Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.12f))
                            .clickable { isCreatingNew = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "+ Create New Playlist",
                            style = TextStyle(
                                color = colors.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (playlists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "No playlists yet",
                                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.background)
                                        .clickable {
                                            scope.launch {
                                                libraryStore.addVideosToPlaylist(pl.id, playlistItems)
                                                onSuccess(pl.name)
                                                onDismiss()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(
                                            text = pl.name,
                                            style = TextStyle(
                                                color = colors.text,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        BasicText(
                                            text = "${pl.items.size} videos",
                                            style = TextStyle(
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onDismiss() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = "Cancel",
                                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}
