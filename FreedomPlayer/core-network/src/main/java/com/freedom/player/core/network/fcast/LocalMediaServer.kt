package com.freedom.player.core.network.fcast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.io.RandomAccessFile
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * A minimal single-file HTTP server so a cast receiver can pull a local video over the
 * LAN. FCast's Play message takes a URL, not raw bytes — casting a local file means
 * serving it ourselves. Supports HTTP Range requests (single range) since receivers rely
 * on that to seek; deliberately not a general-purpose file server, only ever serves the
 * one file path it was started with.
 */
class LocalMediaServer(
    private val filePath: String,
    private val subtitlePath: String? = null
) {
    private var serverSocket: ServerSocket? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var boundPort: Int = -1
        private set

    fun start(): Int {
        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("Local HTTP Media Server")
        val socket = ServerSocket(0)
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

    fun stop() {
        scope.cancel()
        runCatching { serverSocket?.close() }
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            runCatching {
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
                if (!requestLine.startsWith("GET") && !requestLine.startsWith("OPTIONS")) {
                    sock.getOutputStream().write("HTTP/1.1 405 Method Not Allowed\r\n\r\n".toByteArray())
                    return
                }

                if (requestLine.startsWith("OPTIONS")) {
                    sock.getOutputStream().write(
                        ("HTTP/1.1 204 No Content\r\n" +
                         "Access-Control-Allow-Origin: *\r\n" +
                         "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                         "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                         "Connection: close\r\n\r\n").toByteArray()
                    )
                    return
                }

                // Handle Subtitle stream request
                if (requestLine.contains("/subtitles")) {
                    val subFile = subtitlePath?.let { File(it) }
                    if (subFile != null && subFile.exists()) {
                        val rawContent = runCatching { subFile.readText(Charsets.UTF_8) }.getOrNull() ?: ""
                        val vttContent = if (subFile.extension.equals("vtt", ignoreCase = true)) {
                            rawContent
                        } else {
                            srtToVtt(rawContent)
                        }
                        val vttBytes = vttContent.toByteArray(Charsets.UTF_8)
                        val out = sock.getOutputStream()
                        out.write(
                            buildString {
                                append("HTTP/1.1 200 OK\r\n")
                                append("Content-Type: text/vtt; charset=utf-8\r\n")
                                append("Access-Control-Allow-Origin: *\r\n")
                                append("Content-Length: ${vttBytes.size}\r\n")
                                append("Connection: close\r\n\r\n")
                            }.toByteArray(Charsets.ISO_8859_1)
                        )
                        out.write(vttBytes)
                        out.flush()
                        return
                    } else {
                        sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".toByteArray())
                        return
                    }
                }

                val file = File(filePath)
                if (!file.exists()) {
                    sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".toByteArray())
                    return
                }

                val fileLength = file.length()
                val contentType = guessContentType(file.name)
                val out = sock.getOutputStream()

                var start = 0L
                var end = fileLength - 1

                if (requestLine.startsWith("OPTIONS")) {
                    sock.getOutputStream().write(
                        ("HTTP/1.1 204 No Content\r\n" +
                         "Access-Control-Allow-Origin: *\r\n" +
                         "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                         "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                         "Connection: close\r\n\r\n").toByteArray()
                    )
                    return
                }

                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    val range = rangeHeader.removePrefix("bytes=").split("-")
                    start = range.getOrNull(0)?.toLongOrNull() ?: 0L
                    end = range.getOrNull(1)?.toLongOrNull() ?: (fileLength - 1)
                    val contentLength = end - start + 1
                    out.write(
                        buildString {
                            append("HTTP/1.1 206 Partial Content\r\n")
                            append("Content-Type: $contentType\r\n")
                            append("Accept-Ranges: bytes\r\n")
                            append("Access-Control-Allow-Origin: *\r\n")
                            append("Access-Control-Expose-Headers: Content-Range, Content-Length, Accept-Ranges\r\n")
                            append("Content-Range: bytes $start-$end/$fileLength\r\n")
                            append("Content-Length: $contentLength\r\n")
                            append("Connection: close\r\n\r\n")
                        }.toByteArray(Charsets.ISO_8859_1)
                    )
                } else {
                    out.write(
                        buildString {
                            append("HTTP/1.1 200 OK\r\n")
                            append("Content-Type: $contentType\r\n")
                            append("Accept-Ranges: bytes\r\n")
                            append("Access-Control-Allow-Origin: *\r\n")
                            append("Access-Control-Expose-Headers: Content-Length, Accept-Ranges\r\n")
                            append("Content-Length: $fileLength\r\n")
                            append("Connection: close\r\n\r\n")
                        }.toByteArray(Charsets.ISO_8859_1)
                    )
                }

                RandomAccessFile(file, "r").use { raf ->
                    raf.seek(start)
                    val buffer = ByteArray(64 * 1024)
                    var remaining = end - start + 1
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        val read = raf.read(buffer, 0, toRead)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        remaining -= read
                    }
                    out.flush()
                }
            }
        }
    }

    private fun guessContentType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        else -> "application/octet-stream"
    }
}

/** Finds this device's LAN IPv4 address (Wi-Fi/ethernet), avoiding the deprecated WifiManager APIs. */
fun findLocalIpAddress(): String? {
    return runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.asSequence() }
            .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }
            ?.hostAddress
    }.getOrNull()
}

fun srtToVtt(srtText: String): String {
    val lines = srtText.lines()
    val sb = StringBuilder("WEBVTT\n\n")
    for (line in lines) {
        if (line.contains("-->")) {
            sb.append(line.replace(',', '.')).append("\n")
        } else {
            sb.append(line).append("\n")
        }
    }
    return sb.toString()
}
