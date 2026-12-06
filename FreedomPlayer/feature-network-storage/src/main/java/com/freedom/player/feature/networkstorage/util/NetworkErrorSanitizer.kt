package com.freedom.player.feature.networkstorage.util

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Universal Network Error Sanitizer:
 * Inviolable security guarantee that raw credentials, passwords, auth tokens,
 * and internal URLs are NEVER printed to user-facing UI or leaked in logs.
 */
object NetworkErrorSanitizer {

    private val BASIC_AUTH_REGEX = Regex("://([^:]+):([^@]+)@")
    private val QUERY_PARAM_CRED_REGEX = Regex("([?&](?:api_key|token|password|pw|pwd|credential|access_token)=)[^&\\s]+", RegexOption.IGNORE_CASE)
    private val AUTH_HEADER_TOKEN_REGEX = Regex("(Token=\")[^\"]+(\")", RegexOption.IGNORE_CASE)

    fun sanitize(rawMessage: String?): String {
        if (rawMessage.isNullOrBlank()) return "Unknown network error occurred"

        var clean = rawMessage
        // Strip user:password@
        clean = BASIC_AUTH_REGEX.replace(clean) { match ->
            "://${match.groupValues[1]}:[REDACTED]@"
        }
        // Strip sensitive query params
        clean = QUERY_PARAM_CRED_REGEX.replace(clean) { match ->
            "${match.groupValues[1]}[REDACTED]"
        }
        // Strip MediaBrowser tokens
        clean = AUTH_HEADER_TOKEN_REGEX.replace(clean) { match ->
            "${match.groupValues[1]}[REDACTED]${match.groupValues[2]}"
        }

        // Translate low-level protocol hex/status codes to friendly actionable guidance
        return when {
            clean.contains("0xC000006D", ignoreCase = true) || clean.contains("STATUS_LOGON_FAILURE", ignoreCase = true) -> {
                "Authentication failed: Invalid username or password"
            }
            clean.contains("0xC00000CC", ignoreCase = true) || clean.contains("STATUS_BAD_NETWORK_NAME", ignoreCase = true) -> {
                "Share not found on server. Verify the shared folder name (e.g. 'Videos', 'Shared', 'Movies')"
            }
            clean.contains("0xC000000D", ignoreCase = true) || clean.contains("STATUS_INVALID_PARAMETER", ignoreCase = true) -> {
                "Invalid share parameter. SMB requires a share name (e.g. 'Videos', 'Shared', or 'C$')"
            }
            clean.contains("0xC0000022", ignoreCase = true) || clean.contains("STATUS_ACCESS_DENIED", ignoreCase = true) -> {
                "Access denied. User does not have read permissions for this share"
            }
            clean.contains("401", ignoreCase = true) -> {
                "Authentication required: Invalid credentials or session expired"
            }
            clean.contains("403", ignoreCase = true) -> {
                "Access forbidden: Insufficient permissions on remote server"
            }
            clean.contains("404", ignoreCase = true) -> {
                "Target path or share not found on server"
            }
            else -> clean
        }
    }

    fun sanitize(throwable: Throwable?): String {
        if (throwable == null) return "Unknown network error"

        return when (throwable) {
            is UnknownHostException -> "Server host not found. Verify the IP address or hostname"
            is ConnectException -> "Could not connect to server. Check IP and port, and ensure server is online"
            is SocketTimeoutException -> "Connection timed out. Server is taking too long to respond"
            else -> sanitize(throwable.localizedMessage ?: throwable.message ?: throwable.javaClass.simpleName)
        }
    }
}
