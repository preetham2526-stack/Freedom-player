package com.freedom.player.core.network.youtube

import com.freedom.player.core.network.NetworkPrivacyGate
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OkHttp-backed NewPipeExtractor Downloader strictly gated by [NetworkPrivacyGate].
 * Every outbound YouTube HTTP request is aborted immediately if 100% Offline Privacy Mode is active.
 */
class YouTubeDownloaderImpl private constructor() : Downloader() {

    private val client: OkHttpClient = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .readTimeout(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        NetworkPrivacyGate.assertAllowed("YouTube network request")

        val httpMethod = request.httpMethod()
        val url = request.url()
        val dataToSend = request.dataToSend()

        val body = if (dataToSend != null) {
            dataToSend.toRequestBody(null)
        } else if (httpMethod.equals("POST", ignoreCase = true) || httpMethod.equals("PUT", ignoreCase = true)) {
            ByteArray(0).toRequestBody(null)
        } else {
            null
        }

        val builder = okhttp3.Request.Builder()
            .method(httpMethod, body)
            .url(url)
            .addHeader("User-Agent", USER_AGENT)

        request.headers().forEach { (headerName, headerValues) ->
            builder.removeHeader(headerName)
            headerValues.forEach { value ->
                builder.addHeader(headerName, value)
            }
        }

        val response = client.newCall(builder.build()).execute()
        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("reCaptcha Challenge requested", url)
        }

        val responseBodyString = response.body?.string()
        val latestUrl = response.request.url.toString()

        return Response(
            response.code,
            response.message,
            response.headers.toMultimap(),
            responseBodyString,
            latestUrl
        )
    }

    companion object {
        internal const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"

        val instance: YouTubeDownloaderImpl by lazy { YouTubeDownloaderImpl() }
    }
}
