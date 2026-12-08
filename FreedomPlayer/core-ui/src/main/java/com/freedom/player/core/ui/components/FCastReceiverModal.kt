package com.freedom.player.core.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.fcast.FCastReceiverManager
import com.freedom.player.core.network.fcast.findLocalIpAddress
import com.freedom.player.core.ui.LocalFreedomColors

/**
 * Reusable FCast Receiver Pairing Hub Content.
 * Usable inside standalone Dialogs (Browser & Settings) and embedded as a sub-page
 * in the Player 3-dot side-panel / bottom-sheet.
 */
@Composable
fun FCastReceiverHubContent(
    privacyMode: Boolean,
    receiverEnabled: Boolean,
    backgroundListenEnabled: Boolean,
    deviceName: String,
    onToggleReceiverEnabled: (Boolean) -> Unit,
    onToggleBackgroundListen: (Boolean) -> Unit,
    onUpdateDeviceName: (String) -> Unit,
    onDismiss: (() -> Unit)? = null,
    isEmbeddedInSheet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val receiverManager = remember { FCastReceiverManager.getInstance(context) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    val incomingRequest by receiverManager.incomingRequest.collectAsState()

    var qrPayload by remember { mutableStateOf("") }
    val localIp = remember { findLocalIpAddress() ?: "127.0.0.1" }
    var isEditingName by remember { mutableStateOf(false) }
    var tempName by remember(deviceName) {
        mutableStateOf(deviceName.ifBlank { "FreedomPlayer (${Build.MODEL})" })
    }

    LaunchedEffect(privacyMode, receiverEnabled, deviceName) {
        if (!privacyMode && NetworkPrivacyGate.isAllowed()) {
            receiverManager.setCustomDeviceName(deviceName)
            if (receiverEnabled) {
                receiverManager.startListening(deviceName)
                qrPayload = receiverManager.getQrPayloadString()
            } else {
                qrPayload = ""
            }
        } else {
            qrPayload = ""
        }
    }

    DisposableEffect(Unit) {
        receiverManager.setHubVisible(true)
        onDispose {
            receiverManager.setHubVisible(false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isEmbeddedInSheet) Modifier.widthIn(max = 340.dp) else Modifier)
    ) {
        // Header (only for Dialog mode; in-sheet pages use the sheet header)
        if (!isEmbeddedInSheet) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    BasicText(
                        text = "FCast Receiver Hub",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Wireless cast streaming & pairing",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Close Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onDismiss?.invoke() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "✕",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        if (privacyMode || !NetworkPrivacyGate.isAllowed()) {
            // Privacy Shield Active
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF2A2218))
                    .border(1.dp, Color(0xFF8D6E43), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(text = "🔒", style = TextStyle(fontSize = 16.sp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicText(
                            text = "Privacy Guard Active",
                            style = TextStyle(
                                color = Color(0xFFFFB74D),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = "Network receiving is disabled while Privacy Mode is active. Turn off Privacy Mode in Settings or Drawer to enable receiving casts.",
                        style = TextStyle(
                            color = Color(0xFFDDD3C7),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    )
                }
            }
        } else if (!receiverEnabled) {
            // Strict Opt-In Off State
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicText(
                            text = "FCast Receiver is Off",
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = "Your device is hidden from the local network and not listening for incoming casts.",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF00E676).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFF00E676).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable { onToggleReceiverEnabled(true) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Turn On Receiver",
                            style = TextStyle(
                                color = Color(0xFF00E676),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // Live Status Card & Device Name
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00E676))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            BasicText(
                                text = "Ready to Receive",
                                style = TextStyle(
                                    color = Color(0xFF00E676),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }

                        // Port badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF00E676).copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            BasicText(
                                text = "Port ${receiverManager.listeningPort}",
                                style = TextStyle(
                                    color = Color(0xFF00E676),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Device Name with Rename Affordance
                    if (isEditingName) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = tempName,
                                onValueChange = { tempName = it },
                                textStyle = TextStyle(
                                    color = colors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(colors.accent),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    isEditingName = false
                                    onUpdateDeviceName(tempName)
                                    receiverManager.setCustomDeviceName(tempName)
                                    qrPayload = receiverManager.getQrPayloadString()
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent)
                                    .clickable {
                                        isEditingName = false
                                        onUpdateDeviceName(tempName)
                                        receiverManager.setCustomDeviceName(tempName)
                                        qrPayload = receiverManager.getQrPayloadString()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                BasicText(
                                    text = "Save",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = onAccentColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "Device: ${receiverManager.deviceDisplayName}",
                                    style = TextStyle(
                                        color = colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                BasicText(
                                    text = "IP: $localIp : ${receiverManager.listeningPort}",
                                    style = TextStyle(
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Edit Pencil Button
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { isEditingName = true },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "✎",
                                    style = TextStyle(
                                        color = colors.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val currentRequest = incomingRequest
            if (currentRequest != null) {
                // Prominent Incoming Request Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14241B))
                        .border(1.5.dp, Color(0xFF00E676), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00E676).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                FCastIcon(
                                    color = Color(0xFF00E676),
                                    thickness = 1.6f,
                                    size = 20.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "Incoming Stream Request",
                                    style = TextStyle(
                                        color = Color(0xFF00E676),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                BasicText(
                                    text = "From: ${currentRequest.senderName}",
                                    style = TextStyle(
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Video Title Display
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = currentRequest.videoTitle.ifBlank { "Untitled Video Stream" },
                                style = TextStyle(
                                    color = colors.text,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Accept & Decline Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Decline Button
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        receiverManager.declineCast(currentRequest)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "Decline",
                                    style = TextStyle(
                                        color = Color(0xFFFF5252),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }

                            // Accept & Play Button
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF00E676))
                                    .clickable {
                                        receiverManager.acceptCast(currentRequest)
                                        onDismiss?.invoke()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "Accept & Play",
                                    style = TextStyle(
                                        color = Color.Black,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            } else if (qrPayload.isNotBlank()) {
                // QR Code Container (adaptive size: 130dp in sheet, 150dp in dialog)
                val qrSize = if (isEmbeddedInSheet) 130.dp else 150.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(if (isEmbeddedInSheet) 10.dp else 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    QrCodeImage(
                        content = qrPayload,
                        size = qrSize,
                        contentDescription = "FCast Pairing QR Code"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Scan with Grayjay or any FCast sender to pair",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Listen in Background Toggle Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable {
                        val next = !backgroundListenEnabled
                        if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onToggleBackgroundListen(next)
                    }
                .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "Listen in Background",
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = "Keep receiver active in recents or background",
                            style = TextStyle(
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        )
                    }

                    // Switch Pill
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (backgroundListenEnabled) Color(0xFF00E676) else Color.DarkGray.copy(alpha = 0.6f))
                            .padding(2.5.dp),
                        contentAlignment = if (backgroundListenEnabled) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Turn Off Receiver Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEF5350).copy(alpha = 0.14f))
                    .border(1.dp, Color(0xFFEF5350).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .clickable { onToggleReceiverEnabled(false) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Turn Off Receiver",
                    style = TextStyle(
                        color = Color(0xFFEF5350),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Done button (only for dialog mode)
        if (!isEmbeddedInSheet) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.accent.copy(alpha = 0.18f))
                        .clickable { onDismiss?.invoke() }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Done",
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Universal FCast Receiver Pairing Modal Hub.
 * Usable across both Browser (Drawer) and Settings Hub.
 */
@Composable
fun FCastReceiverModal(
    privacyMode: Boolean,
    receiverEnabled: Boolean,
    backgroundListenEnabled: Boolean,
    deviceName: String,
    onToggleReceiverEnabled: (Boolean) -> Unit,
    onToggleBackgroundListen: (Boolean) -> Unit,
    onUpdateDeviceName: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val receiverManager = remember { FCastReceiverManager.getInstance(context) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Dialog(
        onDismissRequest = {
            val req = receiverManager.incomingRequest.value
            if (req != null) {
                receiverManager.declineCast(req)
            }
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (receiverManager.incomingRequest.value == null) {
                            onDismiss()
                        }
                    }
                )
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume clicks */ }
                    .padding(20.dp)
            ) {
                FCastReceiverHubContent(
                    privacyMode = privacyMode,
                    receiverEnabled = receiverEnabled,
                    backgroundListenEnabled = backgroundListenEnabled,
                    deviceName = deviceName,
                    onToggleReceiverEnabled = onToggleReceiverEnabled,
                    onToggleBackgroundListen = onToggleBackgroundListen,
                    onUpdateDeviceName = onUpdateDeviceName,
                    onDismiss = onDismiss,
                    isEmbeddedInSheet = false
                )
            }
        }
    }
}
