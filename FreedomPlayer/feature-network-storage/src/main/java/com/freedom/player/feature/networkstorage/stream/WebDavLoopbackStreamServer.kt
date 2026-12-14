package com.freedom.player.feature.networkstorage.stream

import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Localhost-only HTTP proxy for authenticated WebDAV streams.
 * Keeps credentials out of MPV URLs, stream mappings, and logs by injecting
 * the Authorization header only on the outbound OkHttp request.
 */
class WebDavLoopbackStreamServer {

    private val client = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private var serverSocket: ServerSocket? = null
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeStreams = ConcurrentHashMap<String, ActiveWebDavStream>()

    var boundPort: Int = -1
        private set

    data class ActiveWebDavStream(
        val token: String,
        val serverId: String,
        val targetUrl: String,
        val authHeader: String?
    )

    @Synchronized
    fun start(): Int {
        NetworkPrivacyGate.assertAllowed("WebDAV Loopback Streaming")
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
                val clientSock = runCatching { socket.accept() }.getOrNull() ?: break
                scope.launch { handleClient(clientSock) }
            }
        }
        return boundPort
    }

    fun registerStream(serverId: String, targetUrl: String, authHeader: String?, fileName: String): String {
        val token = UUID.randomUUID().toString()
        activeStreams[token] = ActiveWebDavStream(token, serverId, targetUrl, authHeader)
        val safeName = android.net.Uri.encode(fileName)
        return "http://127.0.0.1:$boundPort/webdav/$token/$safeName"
    }

    fun unregisterServer(serverId: String) {
        activeStreams.entries.removeIf { it.value.serverId == serverId }
    }

    @Synchronized
    fun stop() {
        scope.cancel()
        activeStreams.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        boundPort = -1
    }

    private fun handleClient(sock: Socket) {
        try {
            sock.soTimeout = 30_000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            if (method != "GET" && method != "HEAD") {
                sock.getOutputStream().write("HTTP/1.1 405 Method Not Allowed\r\n\r\n".toByteArray())
                return
            }

            var rangeHeader: String? = null
            var line: String?
            while (reader.readLine().also { line = it } != null && line!!.isNotEmpty()) {
                val hdr = line!!
                if (hdr.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = hdr.substringAfter(":").trim()
                }
            }

            val pathParts = parts[1].trimStart('/').split("/")
            if (pathParts.size < 2 || pathParts[0] != "webdav") {
                sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".toByteArray())
                return
            }
            val stream = activeStreams[pathParts[1]] ?: run {
                sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".toByteArray())
                return
            }

            if (!NetworkPrivacyGate.isAllowed()) {
                sock.getOutputStream().write("HTTP/1.1 403 Forbidden\r\n\r\n".toByteArray())
                return
            }

            val reqBuilder = Request.Builder().url(stream.targetUrl)
            if (method == "HEAD") reqBuilder.head() else reqBuilder.get()
            if (!stream.authHeader.isNullOrBlank()) {
                reqBuilder.header("Authorization", stream.authHeader)
            }
            if (!rangeHeader.isNullOrBlank()) {
                reqBuilder.header("Range", rangeHeader)
            }

            val resp = client.newCall(reqBuilder.build()).execute()
            resp.use { r ->
                val out = sock.getOutputStream()
                val statusLine = "HTTP/1.1 ${r.code} ${r.message.ifBlank { "OK" }}\r\n"
                val headers = buildString {
                    append(statusLine)
                    r.header("Content-Type")?.let { append("Content-Type: $it\r\n") }
                    r.header("Content-Length")?.let { append("Content-Length: $it\r\n") }
                    r.header("Content-Range")?.let { append("Content-Range: $it\r\n") }
                    append("Accept-Ranges: bytes\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.ISO_8859_1))

                if (method == "GET" && r.body != null) {
                    r.body!!.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (!NetworkPrivacyGate.isAllowed()) break
                            out.write(buffer, 0, read)
                        }
                    }
                }
                out.flush()
            }
        } catch (_: Exception) {
        } finally {
            runCatching { sock.close() }
        }
    }
}
