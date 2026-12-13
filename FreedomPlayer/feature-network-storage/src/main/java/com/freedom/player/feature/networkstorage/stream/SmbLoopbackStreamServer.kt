package com.freedom.player.feature.networkstorage.stream

import com.freedom.player.core.network.NetworkPrivacyGate
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * High-performance, zero-overhead loopback HTTP stream proxy for SMB.
 * Binds strictly to 127.0.0.1. Handles HTTP Range requests and translates them
 * into random-access SMB file reads so MPV can seek instantaneously.
 */
class SmbLoopbackStreamServer {

    private var serverSocket: ServerSocket? = null
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeStreams = ConcurrentHashMap<String, ActiveSmbStream>()

    var boundPort: Int = -1
        private set

    data class ActiveSmbStream(
        val token: String,
        val diskShare: DiskShare,
        val relativePath: String,
        val fileSizeBytes: Long,
        val fileName: String
    )

    fun start(): Int {
        NetworkPrivacyGate.assertAllowed("SMB Loopback Streaming")
        if (serverSocket != null && !serverSocket!!.isClosed) {
            return boundPort
        }
        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        }

        val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        boundPort = socket.localPort

        scope.launch {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                scope.launch { handleClient(client) }
            }
        }
        return boundPort
    }

    fun registerStream(diskShare: DiskShare, relativePath: String, fileSizeBytes: Long, fileName: String): String {
        val token = UUID.randomUUID().toString()
        activeStreams[token] = ActiveSmbStream(token, diskShare, relativePath, fileSizeBytes, fileName)
        return "http://127.0.0.1:$boundPort/smb/$token/$fileName"
    }

    fun unregisterStream(token: String) {
        activeStreams.remove(token)
    }

    fun stop() {
        scope.cancel()
        activeStreams.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        boundPort = -1
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            runCatching {
                if (!NetworkPrivacyGate.isAllowed()) {
                    sock.getOutputStream().write("HTTP/1.1 403 Forbidden\r\n\r\n".toByteArray())
                    return
                }
                val input = sock.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                val requestLine = input.readLine() ?: return
                var rangeHeader: String? = null

                while (true) {
                    val line = input.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(":").trim()
                    }
                }

                if (!requestLine.startsWith("GET") && !requestLine.startsWith("HEAD")) {
                    sock.getOutputStream().write("HTTP/1.1 405 Method Not Allowed\r\n\r\n".toByteArray())
                    return
                }

                // Parse token from /smb/<token>/...
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val uriPath = parts[1]
                val token = uriPath.removePrefix("/smb/").substringBefore("/")
                val stream = activeStreams[token]
                if (stream == null) {
                    sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".toByteArray())
                    return
                }

                val totalLength = stream.fileSizeBytes
                var startOffset = 0L
                var endOffset = totalLength - 1L

                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    val rangeVal = rangeHeader.removePrefix("bytes=").trim()
                    val rangeParts = rangeVal.split("-")
                    val parsedStart = rangeParts[0].toLongOrNull()
                    val parsedEnd = if (rangeParts.size > 1) rangeParts[1].toLongOrNull() else null

                    if (parsedStart != null) {
                        startOffset = parsedStart
                        if (parsedEnd != null && parsedEnd >= parsedStart) {
                            endOffset = parsedEnd.coerceAtMost(totalLength - 1L)
                        }
                    } else if (parsedEnd != null) {
                        startOffset = (totalLength - parsedEnd).coerceAtLeast(0L)
                    }
                }

                val contentLength = (endOffset - startOffset + 1L).coerceAtLeast(0L)
                val out = sock.getOutputStream()

                val isPartial = rangeHeader != null
                val statusLine = if (isPartial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n"

                val ext = stream.fileName.substringAfterLast('.', "").lowercase()
                val mimeType = when (ext) {
                    "mkv" -> "video/x-matroska"
                    "mp4", "m4v" -> "video/mp4"
                    "webm" -> "video/webm"
                    "avi" -> "video/x-msvideo"
                    "mov" -> "video/quicktime"
                    "flv" -> "video/x-flv"
                    "ts", "m2ts", "mts" -> "video/mp2t"
                    else -> "video/*"
                }

                val headers = StringBuilder().apply {
                    append(statusLine)
                    append("Content-Type: $mimeType\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $contentLength\r\n")
                    if (isPartial) {
                        append("Content-Range: bytes $startOffset-$endOffset/$totalLength\r\n")
                    }
                    append("Connection: close\r\n\r\n")
                }.toString()

                out.write(headers.toByteArray(Charsets.ISO_8859_1))
                out.flush()

                if (requestLine.startsWith("HEAD")) return

                // Stream the SMB file slice
                val smbFile = stream.diskShare.openFile(
                    stream.relativePath,
                    setOf(AccessMask.GENERIC_READ),
                    setOf(FileAttributes.FILE_ATTRIBUTE_NORMAL),
                    setOf(SMB2ShareAccess.FILE_SHARE_READ),
                    SMB2CreateDisposition.FILE_OPEN,
                    setOf(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)
                )

                try {
                    val buffer = ByteArray(64 * 1024)
                    var bytesRemaining = contentLength
                    var currentOffset = startOffset

                    while (bytesRemaining > 0) {
                        if (!NetworkPrivacyGate.isAllowed()) break
                        val toRead = bytesRemaining.coerceAtMost(buffer.size.toLong()).toInt()
                        val bytesRead = smbFile.read(buffer, currentOffset, 0, toRead)
                        if (bytesRead <= 0) break
                        out.write(buffer, 0, bytesRead)
                        currentOffset += bytesRead
                        bytesRemaining -= bytesRead
                    }
                    out.flush()
                } finally {
                    runCatching { smbFile.close() }
                }
            }
        }
    }
}
