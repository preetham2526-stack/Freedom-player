package com.freedom.player.feature.networkstorage.discovery

import android.content.Context
import android.net.wifi.WifiManager
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.model.ServerType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

class NetworkDiscoveryEngine(private val context: Context) {

    data class DiscoveredServer(
        val name: String,
        val type: ServerType,
        val host: String,
        val port: Int,
        val useSsl: Boolean = false
    )

    suspend fun scanLocalSubnet(onFound: (DiscoveredServer) -> Unit) = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("LAN Server Discovery")

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return@withContext
        val dhcp = wifiManager.dhcpInfo ?: return@withContext
        val ip = dhcp.ipAddress
        if (ip == 0) return@withContext

        // Get subnet prefix (e.g. 192.168.1.)
        val subnetPrefix = String.format(
            "%d.%d.%d.",
            ip and 0xff,
            ip shr 8 and 0xff,
            ip shr 16 and 0xff
        )

        // Scan ports in parallel with snappy 250ms timeouts
        coroutineScope {
            val tasks = (1..254).map { hostNum ->
                async {
                    val targetIp = "$subnetPrefix$hostNum"

                    // Check SMB (445)
                    if (isPortOpen(targetIp, 445, 250)) {
                        val hostName = runCatching { InetAddress.getByName(targetIp).hostName }.getOrDefault(targetIp)
                        onFound(
                            DiscoveredServer(
                                name = if (hostName != targetIp && hostName.isNotBlank()) hostName else "SMB Storage",
                                type = ServerType.SMB,
                                host = targetIp,
                                port = 445
                            )
                        )
                    }

                    // Check Jellyfin (8096 HTTP or 8920 HTTPS)
                    if (isPortOpen(targetIp, 8096, 250)) {
                        onFound(
                            DiscoveredServer(
                                name = "Jellyfin Server",
                                type = ServerType.JELLYFIN,
                                host = targetIp,
                                port = 8096,
                                useSsl = false
                            )
                        )
                    } else if (isPortOpen(targetIp, 8920, 250)) {
                        onFound(
                            DiscoveredServer(
                                name = "Jellyfin Server",
                                type = ServerType.JELLYFIN,
                                host = targetIp,
                                port = 8920,
                                useSsl = true
                            )
                        )
                    }

                    // Check WebDAV (5005 Synology HTTP, 5006 Synology HTTPS, 8080 Nextcloud/Docker)
                    if (isPortOpen(targetIp, 5005, 250)) {
                        onFound(
                            DiscoveredServer(
                                name = "WebDAV Server",
                                type = ServerType.WEBDAV,
                                host = targetIp,
                                port = 5005,
                                useSsl = false
                            )
                        )
                    } else if (isPortOpen(targetIp, 5006, 250)) {
                        onFound(
                            DiscoveredServer(
                                name = "WebDAV NAS ($targetIp:5006)",
                                type = ServerType.WEBDAV,
                                host = targetIp,
                                port = 5006,
                                useSsl = true
                            )
                        )
                    } else if (isPortOpen(targetIp, 8080, 250)) {
                        onFound(
                            DiscoveredServer(
                                name = "WebDAV / Cloud ($targetIp:8080)",
                                type = ServerType.WEBDAV,
                                host = targetIp,
                                port = 8080,
                                useSsl = false
                            )
                        )
                    }
                }
            }
            tasks.awaitAll()
        }
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
