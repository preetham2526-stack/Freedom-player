package com.freedom.player.core.network.fcast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.ArrayDeque

/**
 * Discovers FCast, Chromecast, and AirPlay receivers on the local Wi-Fi via mDNS using NsdManager.
 */
class UnifiedCastDiscovery(private val context: Context) {

    private val serviceTypes = listOf(
        "_fcast._tcp." to CastProtocol.FCAST,
        "_googlecast._tcp." to CastProtocol.CHROMECAST,
        "_airplay._tcp." to CastProtocol.AIRPLAY
    )

    fun discover(): Flow<List<CastDevice>> = callbackFlow {
        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
        val devices = linkedMapOf<String, CastDevice>()
        val pendingResolves = ArrayDeque<Pair<NsdServiceInfo, CastProtocol>>()
        var resolving = false

        lateinit var resolveListener: NsdManager.ResolveListener

        fun resolveNext() {
            val next = pendingResolves.poll()
            if (next == null) {
                resolving = false
                return
            }
            resolving = true
            runCatching {
                nsdManager.resolveService(next.first, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        resolveNext()
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress
                        if (host != null) {
                            val cleanName = cleanServiceName(serviceInfo.serviceName, next.second)
                            val key = "$host:${serviceInfo.port}"
                            devices[key] = CastDevice(
                                name = cleanName,
                                host = host,
                                port = serviceInfo.port,
                                protocol = next.second
                            )
                            trySend(devices.values.toList())
                        }
                        resolveNext()
                    }
                })
            }.onFailure {
                resolveNext()
            }
        }

        val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

        serviceTypes.forEach { (type, protocol) ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    pendingResolves.add(serviceInfo to protocol)
                    if (!resolving) resolveNext()
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val lostName = cleanServiceName(serviceInfo.serviceName, protocol)
                    val keyToRemove = devices.entries.firstOrNull {
                        it.value.protocol == protocol && (it.value.name == lostName || it.value.name == serviceInfo.serviceName)
                    }?.key
                    if (keyToRemove != null) {
                        devices.remove(keyToRemove)
                        trySend(devices.values.toList())
                    }
                }
            }
            activeListeners.add(listener)
            runCatching {
                nsdManager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        }

        awaitClose {
            activeListeners.forEach { listener ->
                runCatching { nsdManager.stopServiceDiscovery(listener) }
            }
        }
    }

    private fun cleanServiceName(rawName: String, protocol: CastProtocol): String {
        return rawName.trim().removeSuffix("._fcast._tcp.local.")
            .removeSuffix("._googlecast._tcp.local.")
            .removeSuffix("._airplay._tcp.local.")
            .ifEmpty { protocol.label + " Receiver" }
    }
}
