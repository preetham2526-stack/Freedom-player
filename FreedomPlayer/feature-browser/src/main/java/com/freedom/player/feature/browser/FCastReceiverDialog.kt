package com.freedom.player.feature.browser

import androidx.compose.runtime.Composable
import com.freedom.player.core.ui.components.FCastReceiverModal

/**
 * Browser wrapper for the universal FCastReceiverModal.
 */
@Composable
internal fun FCastReceiverDialog(
    privacyMode: Boolean,
    receiverEnabled: Boolean,
    backgroundListenEnabled: Boolean,
    deviceName: String = "",
    onToggleReceiverEnabled: (Boolean) -> Unit,
    onToggleBackgroundListen: (Boolean) -> Unit,
    onUpdateDeviceName: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    FCastReceiverModal(
        privacyMode = privacyMode,
        receiverEnabled = receiverEnabled,
        backgroundListenEnabled = backgroundListenEnabled,
        deviceName = deviceName,
        onToggleReceiverEnabled = onToggleReceiverEnabled,
        onToggleBackgroundListen = onToggleBackgroundListen,
        onUpdateDeviceName = onUpdateDeviceName,
        onDismiss = onDismiss
    )
}
