package com.freedom.player.feature.player

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.CastIcon
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.launch

import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.freedom.player.core.ui.components.FCastIcon
import com.freedom.player.core.ui.components.QrScanIcon

/**
 * Responsive modal overlay card container optimized for both Landscape (short height, ~360dp)
 * and Portrait (narrow width, ~360dp) phone screens. Prevents any clipping or overflow.
 */
@Composable
fun CastOverlayDialog(
    onDismiss: () -> Unit,
    maxWidth: Dp = 420.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(0.92f)
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D111A).copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(16.dp),
            content = content
        )
    }
}

/**
 * Header Cast button that shows active casting status (glowing accent) or opens discovery.
 * Uses official FCast receiver glyph and reliable 36dp touch target.
 */
@Composable
fun CastButton(
    state: PlayerState,
    size: Dp = 20.dp,
    thickness: Float = 2.0f,
    isGlassStyle: Boolean = false,
    buttonSize: Dp = 42.dp
) {
    val colors = LocalFreedomColors.current
    val isCasting = state.isCasting

    val infiniteTransition = rememberInfiniteTransition(label = "castPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val isPrivacyActive by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()

    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable {
                if (isPrivacyActive) {
                    state.showToast("Casting is disabled while Privacy Mode is active.")
                } else {
                    state.activeMenuPage = PlaybackMenuPage.CAST
                    state.threeDotMenuOpen = true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val contentAlpha = if (isPrivacyActive) 0.38f else 1f
        if (isGlassStyle) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCasting) colors.accent.copy(alpha = 0.25f * pulseAlpha) else Color.White.copy(alpha = 0.09f * contentAlpha)
                    )
                    .border(
                        0.75.dp,
                        if (isCasting) colors.accent.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.18f * contentAlpha),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                FCastIcon(
                    color = (if (isCasting) colors.accent else Color.White).copy(alpha = contentAlpha),
                    thickness = thickness,
                    size = size
                )
            }
        } else {
            if (isCasting) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(colors.accent.copy(alpha = 0.20f * pulseAlpha), CircleShape)
                )
                FCastIcon(color = colors.accent, thickness = thickness, size = size)
            } else {
                FCastIcon(color = Color.White.copy(alpha = contentAlpha), thickness = thickness, size = size)
            }
        }
    }
}

/**
 * Floating banner rendered over the grayed-out player surface during an active cast session.
 */
@Composable
fun CastingActiveBanner(
    state: PlayerState,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    showDisconnectButton: Boolean = false
) {
    val colors = LocalFreedomColors.current
    val deviceName = state.castingDeviceName ?: "TV"
    val protoLabel = state.castingProtocol?.label ?: "FCast"

    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
            .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(start = 16.dp, end = if (showDisconnectButton) 8.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CastIcon(color = colors.accent, size = 20.dp)
        Column {
            BasicText(
                "Casting to $deviceName",
                style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            )
            BasicText(
                "$protoLabel • Touch player gestures to control TV",
                style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 10.5.sp)
            )
        }
        if (showDisconnectButton) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .touchTarget()
                    .background(FreedomPalette.DangerRed, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onDisconnect() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "✕ Disconnect",
                    style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/**
 * Host component managing Grayjay-style Cast Discovery, QR Code Scanner, Manual Add, and Active Session dialogs.
 */
@Composable
fun CastDialogHost(
    state: PlayerState,
    controller: FCastController,
    onDisconnectCast: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showManualAdd by remember { mutableStateOf(false) }

    fun startCastingToDevice(device: CastDevice) {
        state.showCastMenu = false
        val path = state.videoPath ?: return
        scope.launch {
            state.isCasting = true
            state.castingDeviceName = device.name
            state.castingProtocol = device.protocol
            MPVLib.command(arrayOf("set", "pause", "yes"))
            state.isPlaying = false
            controller.castFile(device, path, state.positionMs / 1000.0, autoDetectSubtitles = state.fcastAutoServeSubtitles)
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

    // Official FCast QR Scanner launcher (matches Grayjay & FUTO FCast Sender)
    val qrScanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val rawContents = result.contents
        if (!rawContents.isNullOrBlank()) {
            val resolvedDevice = FCastQrParser.parse(rawContents)
            if (resolvedDevice != null) {
                startCastingToDevice(resolvedDevice)
            } else {
                state.showToast("Unrecognized FCast QR code")
            }
        }
    }

    fun launchQrScanner() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Scan FCast Receiver QR code on your TV / display")
            setOrientationLocked(false)
            setBeepEnabled(false)
            setBarcodeImageEnabled(false)
        }
        qrScanLauncher.launch(options)
    }

    // 1. Discovery Modal Dialog
    if (state.showCastMenu && !state.isCasting) {
        var devices by remember { mutableStateOf<List<CastDevice>>(emptyList()) }

        LaunchedEffect(Unit) {
            controller.discoverDevices().collect { found -> devices = found }
        }

        if (showManualAdd) {
            ManualCastAddDialog(
                onDismiss = { showManualAdd = false },
                onConnect = { manualDevice ->
                    showManualAdd = false
                    startCastingToDevice(manualDevice)
                }
            )
        } else {
            CastDiscoveryDialog(
                devices = devices,
                onSelectDevice = { device -> startCastingToDevice(device) },
                onScanQrClick = { launchQrScanner() },
                onManualAddClick = { showManualAdd = true },
                onDismiss = {
                    state.showCastMenu = false
                    state.resumeFromOverlay()
                }
            )
        }
    }

    // 2. Active Cast Session Modal Dialog
    if (state.showActiveCastDialog && state.isCasting) {
        ActiveCastSessionDialog(
            deviceName = state.castingDeviceName ?: "TV",
            protocol = state.castingProtocol ?: CastProtocol.FCAST,
            onDisconnect = {
                state.showActiveCastDialog = false
                onDisconnectCast()
            },
            onSwitchDevice = {
                state.showActiveCastDialog = false
                onDisconnectCast()
                state.showCastMenu = true
            },
            onDismiss = { state.showActiveCastDialog = false }
        )
    }
}

/**
 * Grayjay-style Discovered Devices Card. Optimized for Landscape and Portrait.
 */
@Composable
private fun CastDiscoveryDialog(
    devices: List<CastDevice>,
    onSelectDevice: (CastDevice) -> Unit,
    onScanQrClick: () -> Unit,
    onManualAddClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current

    val infiniteTransition = rememberInfiniteTransition(label = "scannerPulse")
    val scanDotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanDotAlpha"
    )

    CastOverlayDialog(onDismiss = onDismiss, maxWidth = 420.dp) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                BasicText(
                    "Cast to device",
                    style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color(0xFF00E676).copy(alpha = scanDotAlpha), CircleShape)
                    )
                    BasicText(
                        "Scanning Wi-Fi…",
                        style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .touchTarget()
                    .clip(CircleShape)
                    .clickable { onDismiss() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BasicText(
                    "Close",
                    style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Device List
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (devices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FCastIcon(color = Color.White.copy(alpha = 0.35f), size = 32.dp)
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            "Searching for FCast, Chromecast, or AirPlay…",
                            style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                        )
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            "Ensure TV is on Wi-Fi or scan its FCast QR code",
                            style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 10.5.sp)
                        )
                    }
                }
            } else {
                devices.forEach { device ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDevice(device) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (device.protocol == CastProtocol.FCAST) {
                            FCastIcon(color = colors.accent, size = 22.dp)
                        } else {
                            CastIcon(color = colors.accent, size = 22.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                device.name,
                                style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            )
                            BasicText(
                                "${device.host}:${device.port}",
                                style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 10.5.sp)
                            )
                        }

                        // Protocol Badge
                        val badgeColor = when (device.protocol) {
                            CastProtocol.FCAST -> Color(0xFF00E676)
                            CastProtocol.CHROMECAST -> Color(0xFF4285F4)
                            CastProtocol.AIRPLAY -> Color(0xFFFF9800)
                        }
                        Box(
                            modifier = Modifier
                                .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(0.5.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            BasicText(
                                device.protocol.label,
                                style = TextStyle(color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick Connect Action Row: Scan QR + Manual IP
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Scan QR Code (primary quick pairing button)
            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .background(colors.accent.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .border(1.dp, colors.accent.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onScanQrClick() }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QrScanIcon(color = colors.accent, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                BasicText(
                    "Scan QR Code",
                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                )
            }

            // Add manually by IP
            Row(
                modifier = Modifier
                    .weight(0.9f)
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onManualAddClick() }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    "+ Manual IP",
                    style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

/**
 * Grayjay-style Manual Device Addition Card.
 */
@Composable
internal fun ManualCastAddDialog(
    onDismiss: () -> Unit,
    onConnect: (CastDevice) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedProtocol by remember { mutableStateOf(CastProtocol.FCAST) }
    var nameInput by remember { mutableStateOf("") }
    var ipInput by remember { mutableStateOf("") }
    var portInput by remember { mutableStateOf("${selectedProtocol.defaultPort}") }
    var errorText by remember { mutableStateOf<String?>(null) }

    CastOverlayDialog(onDismiss = onDismiss, maxWidth = 420.dp) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            BasicText(
                "Add casting device manually",
                style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(10.dp))

            // Protocol Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CastProtocol.values().forEach { proto ->
                    val isSelected = proto == selectedProtocol
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) colors.accent else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedProtocol = proto
                                portInput = "${proto.defaultPort}"
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            proto.label,
                            style = TextStyle(
                                color = if (isSelected) colors.accent else Color.White.copy(alpha = 0.7f),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // IP Address Input
            Column {
                BasicText("IP Address", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp))
                Spacer(Modifier.height(4.dp))
                BasicTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it; errorText = null },
                    textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    decorationBox = { inner ->
                        if (ipInput.isEmpty()) {
                            BasicText("192.168.1.xxx", style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp))
                        }
                        inner()
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            // Port & Name Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(0.35f)) {
                    BasicText("Port", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp))
                    Spacer(Modifier.height(4.dp))
                    BasicTextField(
                        value = portInput,
                        onValueChange = { portInput = it; errorText = null },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                Column(modifier = Modifier.weight(0.65f)) {
                    BasicText("Device Name (optional)", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp))
                    Spacer(Modifier.height(4.dp))
                    BasicTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        decorationBox = { inner ->
                            if (nameInput.isEmpty()) {
                                BasicText("e.g. Living Room", style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp))
                            }
                            inner()
                        }
                    )
                }
            }

            if (errorText != null) {
                Spacer(Modifier.height(6.dp))
                BasicText(errorText!!, style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 11.sp))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onDismiss() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BasicText("Cancel", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp))
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .touchTarget()
                    .background(colors.accent, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val ip = ipInput.trim()
                        val port = portInput.trim().toIntOrNull()
                        if (ip.isEmpty()) {
                            errorText = "Please enter an IP address"
                            return@clickable
                        }
                        if (port == null || port !in 1..65535) {
                            errorText = "Invalid port number"
                            return@clickable
                        }
                        val devName = nameInput.trim().ifEmpty { "${selectedProtocol.label} TV" }
                        onConnect(CastDevice(name = devName, host = ip, port = port, protocol = selectedProtocol))
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                BasicText("Connect", style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Active Cast Session Card: Shown when tapping the glowing header Cast icon while casting.
 */
@Composable
private fun ActiveCastSessionDialog(
    deviceName: String,
    protocol: CastProtocol,
    onDisconnect: () -> Unit,
    onSwitchDevice: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current

    CastOverlayDialog(onDismiss = onDismiss, maxWidth = 420.dp) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CastIcon(color = colors.accent, size = 24.dp)
                Column {
                    BasicText(
                        "Connected to $deviceName",
                        style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        "${protocol.label} streaming session active",
                        style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            BasicText(
                "Video is streaming on your TV. Control volume, scrubbing, and play/pause directly using your phone's player gestures.",
                style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 12.5.sp, lineHeight = 17.sp)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSwitchDevice() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BasicText(
                    "Switch TV",
                    style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    BasicText("Close", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp))
                }

                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(FreedomPalette.DangerRed, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDisconnect() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        "Stop Casting & Play on Phone",
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Confirmation dialog shown when user presses Back while casting is active.
 */
@Composable
fun ExitWhileCastingDialog(
    deviceName: String,
    onKeepCastingAndBrowse: () -> Unit,
    onStopAndExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    CastOverlayDialog(onDismiss = onDismiss, maxWidth = 400.dp) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            BasicText(
                "Casting to $deviceName",
                style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(8.dp))
            BasicText(
                "Would you like to keep streaming on your TV while browsing folders, or disconnect completely?",
                style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 12.5.sp, lineHeight = 17.sp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onDismiss() }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                BasicText("Stay", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStopAndExit() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText("Stop & Exit", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .background(colors.accent, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onKeepCastingAndBrowse() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    BasicText("Keep Casting", style = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
