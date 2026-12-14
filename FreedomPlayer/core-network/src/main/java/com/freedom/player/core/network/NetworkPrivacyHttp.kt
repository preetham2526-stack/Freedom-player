package com.freedom.player.core.network

import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import javax.net.SocketFactory

/**
 * IOException wrapper thrown at the OkHttp / DNS / Socket layer when [NetworkPrivacyGate] blocks
 * an outbound request while 100% Offline Privacy Mode is active.
 */
class PrivacyBlockedIOException(
    message: String,
    cause: PrivacyModeBlockedException = PrivacyModeBlockedException(message)
) : IOException(message, cause)

/**
 * Process-wide HTTP/Socket privacy chokepoint.
 *
 * Every OkHttpClient and HttpURLConnection in FreedomPlayer routes through this single gate,
 * sharing one connection pool and enforcing [NetworkPrivacyGate] before DNS lookup, TCP socket
 * creation, or HTTP request execution.
 */
object NetworkPrivacyHttp {

    private val privacyDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (!NetworkPrivacyGate.isAllowed()) {
                throw PrivacyBlockedIOException("DNS lookup blocked: 100% Offline Privacy Mode is active ($hostname)")
            }
            return Dns.SYSTEM.lookup(hostname)
        }
    }

    private val privacySocketFactory = object : SocketFactory() {
        private val delegate: SocketFactory = getDefault()

        private fun checkGate() {
            if (!NetworkPrivacyGate.isAllowed()) {
                throw PrivacyBlockedIOException("Socket blocked: 100% Offline Privacy Mode is active")
            }
        }

        override fun createSocket(): Socket {
            checkGate()
            return delegate.createSocket()
        }

        override fun createSocket(host: String?, port: Int): Socket {
            checkGate()
            return delegate.createSocket(host, port)
        }

        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket {
            checkGate()
            return delegate.createSocket(host, port, localHost, localPort)
        }

        override fun createSocket(host: InetAddress?, port: Int): Socket {
            checkGate()
            return delegate.createSocket(host, port)
        }

        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket {
            checkGate()
            return delegate.createSocket(address, port, localAddress, localPort)
        }
    }

    private val privacyInterceptor = Interceptor { chain ->
        if (!NetworkPrivacyGate.isAllowed()) {
            throw PrivacyBlockedIOException("HTTP request blocked: 100% Offline Privacy Mode is active")
        }
        chain.proceed(chain.request())
    }

    val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(privacyInterceptor)
            .dns(privacyDns)
            .socketFactory(privacySocketFactory)
            .build()
    }

    fun newClientBuilder(): OkHttpClient.Builder = sharedClient.newBuilder()

    fun openHttpConnection(url: URL): HttpURLConnection {
        NetworkPrivacyGate.assertAllowed("HTTP connection (${url.host})")
        return url.openConnection() as HttpURLConnection
    }

    fun probeHttpGet(url: String): Int {
        val request = Request.Builder().url(url).get().build()
        return sharedClient.newCall(request).execute().use { it.code }
    }
}

