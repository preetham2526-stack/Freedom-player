package com.freedom.player.feature.player

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.Bookmark
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt


internal fun shareCurrentFile(context: Context, path: String?) {
    if (path == null) return
    val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(path)
    if (ytSession != null) {
        YouTubeLinkActions.shareLink(context, ytSession.resolved.title, ytSession.resolved.canonicalUrl)
        return
    }
    if (com.freedom.player.core.network.youtube.YouTubeUrlParser.isYouTubeUrl(path)) {
        YouTubeLinkActions.shareLink(context, "YouTube Video", path)
        return
    }
    val uri = androidx.core.content.FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", File(path)
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Share video")) }
}


// -------------------------------------------------------------------------------------------------
// CATEGORY 4: TOOLS & MORE
// -------------------------------------------------------------------------------------------------
@Composable
internal fun ToolsMoreCategoryPage(
    state: PlayerState,
    onNavigate: (PlaybackMenuPage) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val receiverManager = remember { FCastReceiverManager.getInstance(context) }
    val isListening = receiverManager.isListening

    val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
    val scope = rememberCoroutineScope()
    val libraryStore = remember { com.freedom.player.core.data.MediaLibraryStore(context) }
    var isYtFav by remember(ytSession?.resolved?.canonicalUrl) { mutableStateOf(false) }
    var showYtPlaylistDialog by remember { mutableStateOf(false) }
    var showYtDownloadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(ytSession?.resolved?.canonicalUrl) {
        val canonical = ytSession?.resolved?.canonicalUrl
        if (canonical != null) {
            isYtFav = libraryStore.getFavoriteFiles().contains(canonical)
        }
    }

    MenuOptionRow(
        icon = { HardwareChipIcon(color = Color(0xFFEF4444)) },
        title = "Video Quality",
        badge = ytSession?.activeQuality?.label ?: "N/A",
        onClick = { onNavigate(PlaybackMenuPage.YOUTUBE_QUALITY) }
    )
    if (ytSession != null) {
        MenuOptionRow(
            icon = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF38BDF8)),
                    modifier = Modifier.size(18.dp)
                )
            },
            title = "Copy Video Link",
            hasArrow = false,
            onClick = {
                YouTubeLinkActions.copyLink(context, ytSession.resolved.canonicalUrl)
            }
        )
        MenuOptionRow(
            icon = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(
                        if (isYtFav) com.freedom.player.core.ui.R.drawable.ic_m3_star
                        else com.freedom.player.core.ui.R.drawable.ic_m3_star_outline
                    ),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(FreedomPalette.StarGold),
                    modifier = Modifier.size(18.dp)
                )
            },
            title = if (isYtFav) "Remove from Favorites" else "Add to Favorites",
            badge = if (isYtFav) "★" else null,
            hasArrow = false,
            onClick = {
                scope.launch {
                    val nowFav = YouTubeLinkActions.toggleFavoriteWithTitle(
                        store = libraryStore,
                        canonicalUrl = ytSession.resolved.canonicalUrl,
                        title = ytSession.resolved.title,
                        durationMs = ytSession.resolved.durationMs
                    )
                    isYtFav = nowFav
                    state.showToast(if (nowFav) "Added to Favorites ★" else "Removed from Favorites")
                }
            }
        )
        MenuOptionRow(
            icon = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_add),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFA78BFA)),
                    modifier = Modifier.size(18.dp)
                )
            },
            title = "Add to Playlist",
            hasArrow = false,
            onClick = { showYtPlaylistDialog = true }
        )
        MenuOptionRow(
            icon = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_download),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF10B981)),
                    modifier = Modifier.size(18.dp)
                )
            },
            title = "Download Video / Audio",
            hasArrow = false,
            onClick = { showYtDownloadDialog = true }
        )
    }

    if (showYtPlaylistDialog && ytSession != null) {
        YouTubeAddToPlaylistDialog(
            libraryStore = libraryStore,
            videoTitle = ytSession.resolved.title,
            canonicalUrl = ytSession.resolved.canonicalUrl,
            durationMs = ytSession.resolved.durationMs,
            onDismiss = { showYtPlaylistDialog = false }
        )
    }

    if (showYtDownloadDialog && ytSession != null) {
        YouTubeDownloadQualityDialog(
            resolved = ytSession.resolved,
            onDismiss = { showYtDownloadDialog = false }
        )
    }
    MenuOptionRow(
        icon = { CastTvIcon(color = Color(0xFF38BDF8)) },
        title = "Cast to TV",
        badge = if (state.isCasting) (state.castingDeviceName ?: "Connected") else "Cast",
        onClick = { onNavigate(PlaybackMenuPage.CAST) }
    )
    MenuOptionRow(
        icon = { FCastIcon(color = Color(0xFF00E676), size = 18.dp) },
        title = "FCast Receiver",
        badge = if (isListening) "Listening" else "Off",
        onClick = { onNavigate(PlaybackMenuPage.FCAST_RECEIVER) }
    )
    if (state.orientationMode == PlayerOrientationMode.LANDSCAPE) {
        MenuOptionRow(
            icon = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.freedom.player.core.ui.R.drawable.ic_phosphor_list_bullets_regular),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF60A5FA)),
                    modifier = Modifier.size(18.dp)
                )
            },
            title = "Playlist & Folder",
            badge = "Queue",
            onClick = {
                state.threeDotMenuOpen = false
                state.quickHeaderPanelOpen = false
                state.openPanel("playlist")
            }
        )
    }
    MenuOptionRow(
        icon = { BookmarkRibbonIcon(color = Color(0xFFF472B6), size = 18.dp) },
        title = "Bookmarks & Chapters",
        badge = "${state.chapters.size} ch / ${state.bookmarks.size} bm",
        onClick = { onNavigate(PlaybackMenuPage.BOOKMARKS) }
    )
    MenuOptionRow(
        icon = { BookmarkRibbonIcon(color = Color(0xFF38BDF8), size = 18.dp) },
        title = "Add Bookmark",
        badge = formatClockShort(state.positionMs),
        onClick = {
            state.pauseForOverlay()
            onNavigate(PlaybackMenuPage.ADD_BOOKMARK)
        }
    )
    MenuOptionRow(
        icon = { InfoCircleIcon(color = Color(0xFFFBBF24)) },
        title = "Media Information",
        badge = "Details",
        onClick = { onNavigate(PlaybackMenuPage.MEDIA_INFO) }
    )
    MenuOptionRow(
        icon = { ShareNodesIcon(color = Color(0xFF34D399)) },
        title = "Share Video File",
        hasArrow = false,
        onClick = {
            shareCurrentFile(context, state.videoPath)
            onDismiss()
        }
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: FCAST RECEIVER PAIRING HUB (EMBEDDED SUITE: QR CODE, IP/PORT, RENAME, BACKGROUND LISTEN)
// -------------------------------------------------------------------------------------------------
@Composable
internal fun FCastReceiverMenuPage(
    state: PlayerState,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    FCastReceiverHubContent(
        privacyMode = appSettings.privacyMode,
        receiverEnabled = appSettings.fcastReceiverEnabled,
        backgroundListenEnabled = appSettings.fcastReceiverBackground,
        deviceName = appSettings.fcastDeviceName,
        onToggleReceiverEnabled = { enabled ->
            onUpdateSettings(appSettings.copy(fcastReceiverEnabled = enabled))
        },
        onToggleBackgroundListen = { enabled ->
            onUpdateSettings(appSettings.copy(fcastReceiverBackground = enabled))
        },
        onUpdateDeviceName = { newName ->
            onUpdateSettings(appSettings.copy(fcastDeviceName = newName))
        },
        isEmbeddedInSheet = true
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: CAST TO TV (EMBEDDED FULL SUITE: QR SCAN, MANUAL IP, VOLUME, DISCONNECT)
// -------------------------------------------------------------------------------------------------
@Composable
internal fun CastMenuPage(
    state: PlayerState,
    fcastController: FCastController?,
    onDisconnectCast: (() -> Unit)?
) {
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()
    var showManualAddDialog by remember { mutableStateOf(false) }

    val isPrivacyActive by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
    if (isPrivacyActive) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                BasicText("🔒", style = TextStyle(fontSize = 22.sp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            BasicText(
                "Privacy Mode Active",
                style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            BasicText(
                "Local network scanning and wireless media casting are disabled to maintain 100% offline privacy.",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                ),
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        return
    }

    fun startCasting(device: CastDevice) {
        val path = state.videoPath ?: return
        val controller = fcastController ?: return
        scope.launch {
            state.isCasting = true
            state.castingDeviceName = device.name
            state.castingProtocol = device.protocol
            MPVLib.command(arrayOf("set", "pause", "yes"))
            state.isPlaying = false
            controller.castFile(device, path, state.positionMs / 1000.0)
            if (controller.state == CastConnectionState.ERROR) {
                state.isCasting = false
                state.castingDeviceName = null
                state.castingProtocol = null
                state.showToast("Couldn't cast: ${controller.lastError ?: "connection failed"}")
                MPVLib.command(arrayOf("set", "pause", "no"))
                state.isPlaying = true
            } else {
                state.isPlaying = true
                state.showToast("Casting to ${device.name}")
            }
        }
    }

    // QR Scanner
    val qrScanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val rawContents = result.contents
        if (!rawContents.isNullOrBlank()) {
            val resolvedDevice = FCastQrParser.parse(rawContents)
            if (resolvedDevice != null) {
                startCasting(resolvedDevice)
            } else {
                state.showToast("Unrecognized FCast QR code")
            }
        }
    }

    if (showManualAddDialog) {
        ManualCastAddDialog(
            onDismiss = { showManualAddDialog = false },
            onConnect = { device ->
                showManualAddDialog = false
                startCasting(device)
            }
        )
    }

    if (state.isCasting) {
        // Active casting session card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CastTvIcon(color = colors.accent)
                    Column {
                        BasicText("Connected: ${state.castingDeviceName ?: "TV"}", style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        BasicText("${state.castingProtocol?.label ?: "FCast"} • Swipe gestures control TV", style = TextStyle(color = Color.Gray, fontSize = 11.sp))
                    }
                }

                // TV Volume Slider
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText("TV Volume", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                        BasicText("${state.tvVolumePercent}%", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val newVol = (frac * 100).roundToInt()
                                    state.tvVolumePercent = newVol
                                    scope.launch { fcastController?.setVolume(frac.toDouble()) }
                                }
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((state.tvVolumePercent / 100f).coerceIn(0f, 1f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.accent)
                        )
                    }
                }

                // Disconnect Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(FreedomPalette.DangerRed)
                        .clickable { onDisconnectCast?.invoke() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Disconnect Cast", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    } else {
        // Device discovery
        var discoveredList by remember { mutableStateOf<List<CastDevice>>(emptyList()) }

        LaunchedEffect(Unit) {
            fcastController?.discoverDevices()?.collect { found ->
                discoveredList = found
            }
        }

        // Action Row: Scan QR & Add Manual IP
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accent.copy(alpha = 0.16f))
                    .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .clickable {
                    val options = ScanOptions().apply {
                        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        setPrompt("Scan FCast Receiver QR code on your TV")
                        setOrientationLocked(false)
                        setBeepEnabled(false)
                    }
                    qrScanLauncher.launch(options)
                }
                .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("📷 Scan QR", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .clickable { showManualAddDialog = true }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("+ Add by IP", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }

        MenuSectionTitle("AVAILABLE RECEIVERS")

        if (discoveredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Scanning Wi-Fi for FCast, Chromecast & AirPlay...", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
            }
        } else {
            discoveredList.forEach { device ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                        .clickable { startCasting(device) }
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CastTvIcon(color = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(device.name, style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                            Spacer(Modifier.height(2.dp))
                            BasicText("${device.host}:${device.port}", style = TextStyle(color = Color.Gray, fontSize = 11.sp))
                        }
                        // Badge
                        val badgeColor = when (device.protocol) {
                            CastProtocol.FCAST -> Color(0xFF00E676)
                            CastProtocol.CHROMECAST -> Color(0xFF4285F4)
                            CastProtocol.AIRPLAY -> Color(0xFFFF9800)
                        }
                        Box(
                            modifier = Modifier
                                .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(0.5.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText(device.protocol.label, style = TextStyle(color = badgeColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: MEDIA INFORMATION
// -------------------------------------------------------------------------------------------------
@Composable
internal fun MediaInfoMenuPage(state: PlayerState) {
    val info = remember(state.videoPath, state.durationMs, state.videoAspectRatio) { state.getMediaInfo() }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoCard(
            title = "FILE DETAILS",
            items = listOf(
                "File Name" to info.fileName,
                "File Size" to info.fileSizeFormatted,
                "Duration" to info.durationFormatted,
                "Container" to info.containerFormat,
                "Path" to info.filePath
            )
        )

        InfoCard(
            title = "VIDEO STREAM",
            items = listOf(
                "Codec" to info.videoCodec,
                "Resolution" to info.resolution,
                "Dynamic Range" to info.hdrType,
                "Frame Rate" to info.fps,
                "Bitrate" to info.videoBitrate
            )
        )

        InfoCard(
            title = "AUDIO STREAM",
            items = listOf(
                "Codec" to info.audioCodec,
                "Channels" to info.audioChannels,
                "Sample Rate" to info.audioSampleRate
            )
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: BOOKMARKS & CHAPTERS
// -------------------------------------------------------------------------------------------------
@Composable
internal fun BookmarksMenuPage(
    state: PlayerState,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onNavigate: (PlaybackMenuPage) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onUpdateBookmark: (String, Long, String) -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Layout Mode Segmented Switcher: Overlay vs Squeeze
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("overlay" to "Floating Overlay", "squeeze" to "Squeeze Video").forEach { (layoutKey, label) ->
                val isSelected = (state.chaptersPanelLayout == layoutKey)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) colors.accent else Color.Transparent)
                        .clickable {
                            state.chaptersPanelLayout = layoutKey
                            onUpdateSettings(appSettings.copy(chaptersPanelLayout = layoutKey))
                            state.showToast(if (layoutKey == "squeeze") "Chapters: Squeeze Video" else "Chapters: Floating Overlay")
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        label,
                        style = TextStyle(
                            color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.7f),
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        // Canonical PanelTabs from PlayerPanel.kt
        PanelTabs(state = state)

        Spacer(Modifier.height(4.dp))

        // Canonical PanelCardList from PlayerPanel.kt
        PanelCardList(
            state = state,
            modifier = Modifier.weight(1f),
            onAddBookmarkClick = {
                state.pauseForOverlay()
                onNavigate(PlaybackMenuPage.ADD_BOOKMARK)
            },
            onDeleteBookmark = onDeleteBookmark,
            onUpdateBookmark = onUpdateBookmark
        )
    }
}

