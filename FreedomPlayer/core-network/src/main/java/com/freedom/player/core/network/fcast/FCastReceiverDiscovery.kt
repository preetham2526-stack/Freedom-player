package com.freedom.player.core.network.fcast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log

private const val TAG = "FCastReceiverDiscovery"

/**
 * Advertises this device as an FCast Receiver on the local network via mDNS (DNS-SD).
 * Service type: _fcast._tcp.
 */
class FCastReceiverDiscovery(private val context: Context) {
    private val nsdManager: NsdManager? by lazy {
        context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }
    private val wifiManager: android.net.wifi.WifiManager? by lazy {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
    }
    private var multicastLock: android.net.wifi.WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    @Volatile
    private var isRegistering: Boolean = false
    @Volatile
    private var pendingUnregister: Boolean = false
    var isRegistered: Boolean = false
        private set

    @Synchronized
    fun registerService(deviceName: String, port: Int) {
        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            Log.w(TAG, "Privacy Mode active: Refusing to register mDNS service")
            return
        }
        val manager = nsdManager ?: return
        pendingUnregister = false
        if (isRegistered || isRegistering) return

        // Acquire Wi-Fi MulticastLock so Android / Samsung One UI battery optimization
        // does not filter out mDNS broadcast packets on local network.
        if (multicastLock == null) {
            runCatching {
                multicastLock = wifiManager?.createMulticastLock("FreedomPlayer:FCastDiscovery")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
                Log.d(TAG, "Wi-Fi MulticastLock acquired for mDNS discovery")
            }
        }

        val cleanName = deviceName.ifBlank { "FreedomPlayer (${Build.MODEL})" }
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = cleanName
            serviceType = "_fcast._tcp."
            this.port = port
            setAttribute("v", "2")
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(registeredInfo: NsdServiceInfo) {
                isRegistering = false
                isRegistered = true
                Log.i(TAG, "mDNS Service successfully registered: ${registeredInfo.serviceName} on port ${registeredInfo.port}")
                if (pendingUnregister) {
                    pendingUnregister = false
                    unregisterService()
                }
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                isRegistering = false
                isRegistered = false
                pendingUnregister = false
                registrationListener = null
                Log.e(TAG, "mDNS Service registration failed with error code: $errorCode")
            }

            override fun onServiceUnregistered(arg0: NsdServiceInfo) {
                isRegistering = false
                isRegistered = false
                Log.i(TAG, "mDNS Service unregistered successfully")
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "mDNS Service unregistration failed with error code: $errorCode")
            }
        }

        registrationListener = listener
        isRegistering = true
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            Log.e(TAG, "Exception while registering mDNS service", it)
            isRegistering = false
            isRegistered = false
            registrationListener = null
        }
    }

    @Synchronized
    fun unregisterService() {
        if (isRegistering) {
            pendingUnregister = true
            return
        }
        val listener = registrationListener ?: return
        runCatching {
            nsdManager?.unregisterService(listener)
        }.onFailure {
            Log.w(TAG, "Failed to unregister mDNS service: ${it.message}")
        }
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
                Log.d(TAG, "Wi-Fi MulticastLock released")
            }
        }
        multicastLock = null
        registrationListener = null
        isRegistered = false
    }
}
