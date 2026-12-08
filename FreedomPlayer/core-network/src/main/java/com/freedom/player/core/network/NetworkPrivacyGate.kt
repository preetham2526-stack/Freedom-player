package com.freedom.player.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central thread-safe gatekeeper for all network operations across FreedomPlayer.
 * Governs in-app HTTP/HTTPS requests, mDNS/SSDP cast discovery, local media streaming,
 * and remote stream protocol permissions.
 */
object NetworkPrivacyGate {
    private val _isPrivacyMode = MutableStateFlow(true) // Default ON for 100% offline privacy
    val isPrivacyMode: StateFlow<Boolean> = _isPrivacyMode.asStateFlow()

    fun setPrivacyMode(enabled: Boolean) {
        _isPrivacyMode.value = enabled
    }

    fun isAllowed(): Boolean = !_isPrivacyMode.value

    fun assertAllowed(operation: String = "Network operation") {
        if (_isPrivacyMode.value) {
            throw PrivacyModeBlockedException("$operation blocked: 100% Offline Privacy Mode is active")
        }
    }

    fun isRemoteUri(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val lower = uriString.lowercase().trim()
        return lower.startsWith("http://") ||
                lower.startsWith("https://") ||
                lower.startsWith("rtsp://") ||
                lower.startsWith("rtmp://") ||
                lower.startsWith("ftp://") ||
                lower.startsWith("smb://") ||
                lower.startsWith("sftp://") ||
                lower.startsWith("m3u8") ||
                (lower.contains("://") && !lower.startsWith("file://") && !lower.startsWith("content://"))
    }
}

class PrivacyModeBlockedException(msg: String) : SecurityException(msg)
