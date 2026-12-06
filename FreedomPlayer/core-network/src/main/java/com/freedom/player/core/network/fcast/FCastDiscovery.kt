package com.freedom.player.core.network.fcast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.ArrayDeque

data class FCastDevice(val name: String, val host: String, val port: Int)

/**
 * Discovers FCast receivers on the LAN via mDNS (service type "_fcast._tcp"), using
 * Android's built-in NsdManager — no extra mDNS library dependency needed.
 */
class FCastDiscovery(private val context: Context) {

    fun discover(): Flow<List<FCastDevice>> = callbackFlow {
        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
        val devices = linkedMapOf<String, FCastDevice>()

        // NsdManager only allows one resolveService() in flight at a time — calling it
        // again before the previous resolve's callback fires throws/fails on real
        // devices. Multiple services can be found in quick succession, so queue them and
        // resolve strictly one at a time.
        val pendingResolves = ArrayDeque<NsdServiceInfo>()
        var resolving = false

        lateinit var resolveListener: NsdManager.ResolveListener
        fun resolveNext() {
            val next = pendingResolves.poll()
            if (next == null) {
                resolving = false
                return
            }
            resolving = true
            runCatching { nsdManager.resolveService(next, resolveListener) }
                .onFailure { resolveNext() }
        }
        resolveListener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                resolveNext()
            }
            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                val host = serviceInfo.host?.hostAddress
                if (host != null) {
                    devices[serviceInfo.serviceName] = FCastDevice(serviceInfo.serviceName, host, serviceInfo.port)
                    trySend(devices.values.toList())
                }
                resolveNext()
            }
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                pendingResolves.add(serviceInfo)
                if (!resolving) resolveNext()
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                devices.remove(serviceInfo.serviceName)
                trySend(devices.values.toList())
            }
        }

        runCatching { nsdManager.discoverServices(FCAST_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener) }

        awaitClose {
            runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
        }
    }
}
