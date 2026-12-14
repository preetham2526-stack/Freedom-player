package com.freedom.player.core.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.youtube.YouTubeDownloaderService
import com.freedom.player.core.network.youtube.YouTubeQualityOption
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.contrastTextOn
import kotlinx.coroutines.launch
import java.util.UUID

object YouTubeLinkActions {
    fun copyLink(context: Context, canonicalUrl: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("YouTube Video Link", canonicalUrl))
        Toast.makeText(context, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun shareLink(context: Context, title: String, canonicalUrl: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, if (title.isNotBlank()) "$title\n$canonicalUrl" else canonicalUrl)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share YouTube Video"))
        }.onFailure {
            Toast.makeText(context, "Unable to share link", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun toggleFavoriteWithTitle(
        store: MediaLibraryStore,
        canonicalUrl: String,
        title: String,
        durationMs: Long
    ): Boolean {
        store.setFavoriteTitle(canonicalUrl, title)
        return store.toggleFavoriteFile(canonicalUrl)
    }
}

/**
 * Material 3 Expressive Download Quality Picker Dialog for YouTube streams.
 * Supports Muxed MP4, DASH (on-device MediaMuxer MP4), and Audio-Only (.m4a).
 */
@Composable
fun YouTubeDownloadQualityDialog(
    resolved: YouTubeResolvedVideo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf<String?>(null) }

    fun startDownload(quality: YouTubeQualityOption?) {
        if (isDownloading) return
        if (NetworkPrivacyGate.isPrivacyMode.value) {
            Toast.makeText(context, "Blocked: Privacy Mode is active 🔒", Toast.LENGTH_SHORT).show()
            return
        }
        isDownloading = true
        progressPercent = 0
        statusText = "Starting download..."
        scope.launch {
            val res = YouTubeDownloaderService.downloadYouTubeMedia(
                context = context,
                resolved = resolved,
                quality = quality,
                onProgress = { pct, status ->
                    progressPercent = pct
                    statusText = status
                }
            )
            isDownloading = false
            res.onSuccess { file ->
                Toast.makeText(context, "Saved: ${file.name}", Toast.LENGTH_LONG).show()
                onDismiss()
            }.onFailure { err ->
                val msg = err.message ?: "Download failed"
                statusText = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // M3E Header with expressive rounded squircle icon container
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_download),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = "Download Video",
                        style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = resolved.title,
                        style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (statusText != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = statusText ?: "",
                            style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        BasicText(
                            text = "${progressPercent}%",
                            style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((progressPercent / 100f).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(resolved.qualities, key = { it.id }) { q ->
                    val modeBadge = if (q.isMuxed) "Direct MP4" else "Muxed MP4"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .clickable(enabled = !isDownloading) { startDownload(q) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                BasicText(
                                    text = q.label,
                                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1
                                )
                            }
                            BasicText(
                                text = modeBadge,
                                style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (q.codecLabel.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                BasicText(
                                    text = q.codecLabel,
                                    style = TextStyle(color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (!resolved.audioOnlyUrl.isNullOrBlank() || resolved.qualities.any { !it.audioUrl.isNullOrBlank() }) {
                    item(key = "audio_only_m4a") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surface)
                                .clickable(enabled = !isDownloading) { startDownload(null) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    BasicText(
                                        text = "AUDIO",
                                        style = TextStyle(color = Color(0xFF10B981), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1
                                    )
                                }
                                BasicText(
                                    text = "Audio Only (.m4a)",
                                    style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable(enabled = !isDownloading) { onDismiss() }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    BasicText(
                        text = if (isDownloading) "Downloading..." else "Close",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive "Add to Playlist" Dialog for YouTube videos.
 * Stores canonical URL so items stay playable even after CDN stream URLs expire.
 */
@Composable
fun YouTubeAddToPlaylistDialog(
    libraryStore: MediaLibraryStore,
    videoTitle: String,
    canonicalUrl: String,
    durationMs: Long = 0L,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var playlists by remember { mutableStateOf<List<CustomPlaylist>>(emptyList()) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        playlists = libraryStore.getUserPlaylists()
    }

    val item = remember(videoTitle, canonicalUrl, durationMs) {
        PlaylistItem(
            title = videoTitle,
            path = canonicalUrl,
            mediaId = -1L,
            durationMs = durationMs,
            sizeBytes = 0L,
            dateModifiedMs = System.currentTimeMillis(),
            isPortrait = true
        )
    }

    fun addToExisting(pl: CustomPlaylist) {
        scope.launch {
            libraryStore.addVideosToPlaylist(pl.id, listOf(item))
            Toast.makeText(context, "Added to \"${pl.name}\"", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    fun createAndAdd() {
        val trimmed = newName.trim().ifBlank { "YouTube Mix" }
        scope.launch {
            val newPl = CustomPlaylist(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                items = listOf(item)
            )
            libraryStore.saveUserPlaylist(newPl)
            Toast.makeText(context, "Added to \"$trimmed\"", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_add),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = if (isCreatingNew) "New Playlist" else "Add to Playlist",
                        style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    BasicText(
                        text = videoTitle,
                        style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCreatingNew) {
                LaunchedEffect(Unit) {
                    runCatching { focusRequester.requestFocus() }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { focusRequester.requestFocus() }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (newName.isEmpty()) {
                        BasicText(
                            text = "Playlist name...",
                            style = TextStyle(color = colors.textSecondary, fontSize = 14.sp),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { createAndAdd() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .clickable { isCreatingNew = false }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Back",
                            style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { createAndAdd() }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Create & Add",
                            style = TextStyle(
                                color = contrastTextOn(colors.accent),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .clickable { isCreatingNew = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_add),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(18.dp)
                    )
                    BasicText(
                        text = "Create New Playlist",
                        style = TextStyle(color = colors.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }

                if (playlists.isEmpty()) {
                    BasicText(
                        text = "No custom playlists yet.",
                        style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surface)
                                    .clickable { addToExisting(pl) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = pl.name,
                                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    BasicText(
                                        text = "${pl.items.size}",
                                        style = TextStyle(color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface)
                            .clickable { onDismiss() }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        BasicText(
                            text = "Cancel",
                            style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}
