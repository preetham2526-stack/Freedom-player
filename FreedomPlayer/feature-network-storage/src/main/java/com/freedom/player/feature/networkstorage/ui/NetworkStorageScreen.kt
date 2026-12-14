package com.freedom.player.feature.networkstorage.ui

import android.widget.Toast
import androidx.compose.animation.core.*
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.discovery.NetworkDiscoveryEngine
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.ServerType
import kotlinx.coroutines.launch

@Composable
fun NetworkStorageScreen(
    storageManager: NetworkStorageManager,
    modifier: Modifier = Modifier,
    thumbnailFramePosition: Float = 0.15f,
    appSettings: AppSettings = remember { AppSettings() },
    isMiniPlayerVisible: Boolean = false,
    onUnlockPrivacy: () -> Unit = { NetworkPrivacyGate.setPrivacyMode(false) },
    onOpenNetworkStream: (() -> Unit)? = null,
    onSettingsUpdated: ((AppSettings) -> Unit)? = null,
    onPlayYouTubeVideo: ((YouTubeResolvedVideo) -> Unit)? = null,
    onPlayVideo: (title: String, streamUri: String, sizeBytes: Long) -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
    val profiles by storageManager.profiles.collectAsState()
    val lastPlayedNetworkVideo by storageManager.lastPlayedVideo.collectAsState()
    val savedServerId = remember { storageManager.getActiveServerId() }

    var activeBrowsingProfile by remember { mutableStateOf<NetworkServerProfile?>(null) }
    var showYouTubeHub by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<NetworkServerProfile?>(null) }

    var isScanning by remember { mutableStateOf(false) }
    var discoveredServers by remember { mutableStateOf<List<NetworkDiscoveryEngine.DiscoveredServer>>(emptyList()) }

    LaunchedEffect(profiles) {
        if (activeBrowsingProfile == null && savedServerId != null && profiles.isNotEmpty()) {
            val matching = profiles.find { it.id == savedServerId }
            if (matching != null) {
                activeBrowsingProfile = matching
            }
        }
    }

    LaunchedEffect(activeBrowsingProfile) {
        storageManager.setActiveServerId(activeBrowsingProfile?.id)
    }

    // If actively browsing YouTube Hub (privacy-gated)
    if (!isPrivacyMode && showYouTubeHub) {
        YouTubeHubScreen(
            isMiniPlayerVisible = isMiniPlayerVisible,
            onBack = { showYouTubeHub = false },
            onPlayResolvedVideo = { resolved ->
                if (onPlayYouTubeVideo != null) {
                    onPlayYouTubeVideo(resolved)
                } else {
                    val q = resolved.activeDefaultQuality ?: return@YouTubeHubScreen
                    onPlayVideo(resolved.title, q.videoUrl, 0L)
                }
            }
        )
        return
    }

    // If actively browsing a specific server's directory
    if (activeBrowsingProfile != null) {
        RemoteDirectoryViewer(
            profile = activeBrowsingProfile!!,
            storageManager = storageManager,
            thumbnailFramePosition = thumbnailFramePosition,
            appSettings = appSettings,
            isMiniPlayerVisible = isMiniPlayerVisible,
            onSettingsUpdated = onSettingsUpdated,
            onBack = {
                activeBrowsingProfile = null
                storageManager.setActiveServerId(null)
            },
            onPlayVideo = onPlayVideo
        )
        return
    }

    if (showAddDialog || editingProfile != null) {
        AddServerDialog(
            storageManager = storageManager,
            initialProfile = editingProfile,
            onDismiss = {
                showAddDialog = false
                editingProfile = null
            },
            onSaved = {
                showAddDialog = false
                editingProfile = null
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
        // Floating M3E Pill Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .statusBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceContainerHigh)
                            .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    BasicText(
                        text = "Network Storage",
                        style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!isPrivacyMode) {
                        // Scan LAN Action
                        val infiniteTransition = rememberInfiniteTransition()
                        val rotationAngle by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            )
                        )

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isScanning) {
                                    isScanning = true
                                    discoveredServers = emptyList()
                                    scope.launch {
                                        storageManager.discoveryEngine.scanLocalSubnet { found ->
                                            if (discoveredServers.none { it.host == found.host && it.port == found.port }) {
                                                discoveredServers = discoveredServers + found
                                            }
                                        }
                                        isScanning = false
                                        if (discoveredServers.isEmpty()) {
                                            Toast.makeText(context, "No network servers found on local subnet", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_sync),
                                contentDescription = "Scan LAN",
                                colorFilter = ColorFilter.tint(if (isScanning) colors.accent else colors.text),
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(if (isScanning) rotationAngle else 0f)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Add Server Button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent)
                                .clickable { showAddDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_add),
                                contentDescription = "Add Server",
                                colorFilter = ColorFilter.tint(contrastTextOn(colors.accent)),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Content Area
        if (isPrivacyMode) {
            PrivacyUnlockInterstitial(onUnlock = onUnlockPrivacy)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    BasicText(
                        text = "QUICK STREAM",
                        style = TextStyle(color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
                    )
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showYouTubeHub = true }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surfaceContainerHigh)
                                    .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(CoreUiR.drawable.ic_m3_play),
                                    contentDescription = "YouTube",
                                    colorFilter = ColorFilter.tint(colors.text),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "YouTube",
                                    style = TextStyle(color = colors.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    text = "Search videos or paste YouTube link",
                                    style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Image(
                                painter = painterResource(CoreUiR.drawable.yt_ic_chevron_right),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.textSecondary.copy(alpha = 0.6f)),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (onOpenNetworkStream != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.8.dp)
                                    .background(colors.outlineVariant)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenNetworkStream() }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(CoreUiR.drawable.ic_m3_lan),
                                        contentDescription = "Open Network URL",
                                        colorFilter = ColorFilter.tint(colors.text),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = "Play Network Stream / URL",
                                        style = TextStyle(color = colors.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    BasicText(
                                        text = "HTTP, HTTPS, RTSP, or direct media",
                                        style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Image(
                                    painter = painterResource(CoreUiR.drawable.yt_ic_chevron_right),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.textSecondary.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Discovered Servers section if any found
                if (discoveredServers.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_lan),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.accent),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            BasicText(
                                text = "DISCOVERED ON LOCAL NETWORK (${discoveredServers.size})",
                                style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    items(discoveredServers) { discovered ->
                        DiscoveredServerCard(
                            server = discovered,
                            onAdd = {
                                editingProfile = NetworkServerProfile(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = discovered.name,
                                    type = discovered.type,
                                    host = discovered.host,
                                    port = discovered.port,
                                    useSsl = discovered.useSsl,
                                    isAnonymous = (discovered.type == ServerType.SMB)
                                )
                            }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // Configured Servers Section Header
                item {
                    BasicText(
                        text = "SAVED STORAGE SOURCES",
                        style = TextStyle(color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }

                if (profiles.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surface)
                                .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(CoreUiR.drawable.ic_m3_cloud),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colors.textSecondary),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                BasicText(
                                    text = "No network storage added yet",
                                    style = TextStyle(color = colors.text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                BasicText(
                                    text = "Connect to SMB shares, WebDAV servers, or Jellyfin to stream video libraries seamlessly.",
                                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                val onAccent = contrastTextOn(colors.accent)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accent)
                                        .clickable { showAddDialog = true }
                                        .padding(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Image(
                                            painter = painterResource(CoreUiR.drawable.ic_m3_add),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(onAccent),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        BasicText(
                                            text = "Add Server",
                                            style = TextStyle(color = onAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(profiles, key = { it.id }) { profile ->
                        ServerProfileCard(
                            profile = profile,
                            onClick = { activeBrowsingProfile = profile },
                            onTogglePin = { storageManager.togglePinned(profile.id) },
                            onEdit = { editingProfile = profile },
                            onDelete = { storageManager.deleteServer(profile.id) }
                        )
                    }
                }
            }
        }
    }

        val lp = lastPlayedNetworkVideo
        if (!isPrivacyMode && lp != null) {
            val miniPlayerClearance by animateDpAsState(
                targetValue = if (isMiniPlayerVisible) 68.dp else 0.dp,
                label = "networkFabMiniPlayerClearance"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 16.dp + miniPlayerClearance)
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.accent)
                    .clickable {
                        if (lp.serverId == "youtube") {
                            onPlayVideo(lp.title, lp.remotePath, 0L)
                            return@clickable
                        }
                        val profile = profiles.find { it.id == lp.serverId }
                        if (profile != null) {
                            scope.launch {
                                val item = RemoteMediaItem(
                                    id = lp.remotePath,
                                    name = lp.title,
                                    path = lp.remotePath,
                                    sizeBytes = 0L,
                                    dateModifiedMs = 0L,
                                    serverId = profile.id,
                                    serverType = profile.type,
                                    durationMs = lp.durationMs
                                )
                                val uri = storageManager.resolveStreamUri(item).getOrNull()
                                if (uri != null) {
                                    storageManager.registerStreamMapping(uri, profile.id, lp.remotePath, lp.title)
                                    storageManager.recordPlaybackStarted(profile.id, lp.remotePath, lp.title, lp.durationMs)
                                    activeBrowsingProfile = profile
                                    val folder = lp.remotePath.substringBeforeLast('/', "")
                                    if (folder.isNotEmpty()) {
                                        storageManager.setActiveFolderPath(profile.id, folder)
                                    }
                                    onPlayVideo(lp.title, uri, 0L)
                                } else {
                                    Toast.makeText(context, "Cannot connect to server ${profile.name}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "Server no longer available", Toast.LENGTH_SHORT).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_play),
                    contentDescription = "Resume Last Played Network Video",
                    colorFilter = ColorFilter.tint(contrastTextOn(colors.accent)),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivacyUnlockInterstitial(
    onUnlock: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surfaceContainer)
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(FreedomPalette.DangerRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_lock),
                    contentDescription = "Privacy Locked",
                    colorFilter = ColorFilter.tint(FreedomPalette.DangerRed),
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            BasicText(
                text = "100% Offline Privacy Mode",
                style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(8.dp))

            BasicText(
                text = "FreedomPlayer is running in strict Offline Mode. Background connections, LAN discovery scans, and network media streaming are currently locked.",
                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
            )

            Spacer(modifier = Modifier.height(20.dp))

            val onAccentUnlock = contrastTextOn(colors.accent)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent)
                    .clickable { onUnlock() }
                    .padding(horizontal = 22.dp, vertical = 11.dp)
            ) {
                BasicText(
                    text = "Unlock Network Storage",
                    style = TextStyle(color = onAccentUnlock, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun ServerProfileCard(
    profile: NetworkServerProfile,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var showMenu by remember { mutableStateOf(false) }

    val badgeIcon = when (profile.type) {
        ServerType.SMB -> CoreUiR.drawable.ic_m3_lan
        ServerType.WEBDAV -> CoreUiR.drawable.ic_m3_cloud
        ServerType.JELLYFIN -> CoreUiR.drawable.ic_m3_movie
    }
    val badgeTint = colors.text
    val badgeBg = colors.surfaceContainerHigh

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Protocol Vector Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(badgeIcon),
                    contentDescription = profile.type.name,
                    colorFilter = ColorFilter.tint(badgeTint),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val cleanTitle = remember(profile.name, profile.username, profile.type, profile.host) {
                    val raw = profile.name.trim()
                    val isDefaultOrRawAddress = raw.isBlank() ||
                            raw.contains(profile.host) ||
                            raw.equals(profile.type.name, ignoreCase = true) ||
                            raw.startsWith("${profile.type.name} (", ignoreCase = true) ||
                            raw.equals("${profile.type.name} Server", ignoreCase = true) ||
                            raw.equals("${profile.type.name} Storage", ignoreCase = true)
                    if (isDefaultOrRawAddress) {
                        if (profile.username.isNotBlank()) profile.username else profile.type.name
                    } else {
                        raw
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = cleanTitle,
                        style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            text = profile.type.name,
                            style = TextStyle(color = badgeTint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                BasicText(
                    text = "${profile.displayAddress}${if (profile.pathOrShare.isNotBlank()) " / ${profile.pathOrShare}" else ""}",
                    style = TextStyle(color = colors.textSecondary, fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Pin to Folders Icon Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (profile.isPinnedToMain) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onTogglePin() },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_star),
                    contentDescription = if (profile.isPinnedToMain) "Unpin" else "Pin",
                    colorFilter = ColorFilter.tint(if (profile.isPinnedToMain) colors.accent else colors.textSecondary),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Options Overflow Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { showMenu = !showMenu },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                    contentDescription = "Options",
                    colorFilter = ColorFilter.tint(colors.textSecondary),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Inline Expandable Action Tray
        if (showMenu) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(colors.outlineVariant.copy(alpha = 0.25f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            showMenu = false
                            onEdit()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_edit),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        BasicText(
                            text = "Edit",
                            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            showMenu = false
                            onDelete()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_delete),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(FreedomPalette.DangerRed),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        BasicText(
                            text = "Delete",
                            style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveredServerCard(
    server: NetworkDiscoveryEngine.DiscoveredServer,
    onAdd: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val badgeIcon = when (server.type) {
        ServerType.SMB -> CoreUiR.drawable.ic_m3_lan
        ServerType.WEBDAV -> CoreUiR.drawable.ic_m3_cloud
        ServerType.JELLYFIN -> CoreUiR.drawable.ic_m3_movie
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onAdd)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHigh)
                .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(badgeIcon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.text),
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = server.name,
                style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            BasicText(
                text = "${server.type.name} • ${server.host}:${server.port}",
                style = TextStyle(color = colors.textSecondary, fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val onAccentConnect = contrastTextOn(colors.accent)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accent)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Connect",
                style = TextStyle(color = onAccentConnect, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}
