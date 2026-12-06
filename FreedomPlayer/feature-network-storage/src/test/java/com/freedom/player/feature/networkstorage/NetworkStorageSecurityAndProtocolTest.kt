package com.freedom.player.feature.networkstorage

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.client.WebDavStorageClient
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.security.NetworkCredentialVault
import com.freedom.player.feature.networkstorage.stream.WebDavLoopbackStreamServer
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], manifest = Config.NONE)
class NetworkStorageSecurityAndProtocolTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        NetworkPrivacyGate.setPrivacyMode(true)
    }

    @After
    fun tearDown() {
        NetworkPrivacyGate.setPrivacyMode(true)
    }

    @Test
    fun credentialVault_usesRandomIvGcmAndNeverStoresPlaintext() {
        val vault = NetworkCredentialVault(context)
        val c1 = vault.encrypt("super_secret_pw")
        val c2 = vault.encrypt("super_secret_pw")
        assertTrue(c1.startsWith("gcm_v3:"))
        assertTrue(c2.startsWith("gcm_v3:"))
        assertNotEquals("Each encryption must use a fresh random IV", c1, c2)
        assertFalse(c1.contains("super_secret_pw"))

        val (decrypted, needsMigration) = vault.decrypt(c1)
        assertEquals("super_secret_pw", decrypted)
        assertFalse(needsMigration)
    }

    @Test
    fun webDavLoopback_resolvesLocalhostUrlWithoutEmbeddingPassword() = runBlocking {
        NetworkPrivacyGate.setPrivacyMode(false)
        val loopback = WebDavLoopbackStreamServer()
        try {
            val client = WebDavStorageClient(loopback)
            val profile = NetworkServerProfile(
                id = "dav1",
                name = "NAS",
                type = ServerType.WEBDAV,
                host = "192.168.1.50",
                port = 5005,
                username = "alice",
                isAnonymous = false
            )
            val item = RemoteMediaItem(
                id = "dav1:/Movies/Demo.mkv",
                serverId = "dav1",
                serverType = ServerType.WEBDAV,
                name = "Demo.mkv",
                path = "/Movies/Demo.mkv"
            )
            val uri = client.resolveStreamUri(profile, "my_secret_pass", item).getOrThrow()
            assertTrue("Should use localhost loopback proxy", uri.startsWith("http://127.0.0.1:"))
            assertFalse("Must never embed username/password in stream URI", uri.contains("my_secret_pass"))
            assertFalse("Must never embed username@ in stream URI", uri.contains("alice@"))
        } finally {
            loopback.stop()
        }
    }

    @Test
    fun errorSanitizer_redactsBasicAuthTokensAndApiKeys() {
        val raw = "Failed GET https://alice:secret123@nas.local/video.mkv?api_key=abcdef123456 Token=\"tok999\""
        val clean = NetworkErrorSanitizer.sanitize(raw)
        assertFalse(clean.contains("secret123"))
        assertFalse(clean.contains("abcdef123456"))
        assertFalse(clean.contains("tok999"))
        assertTrue(clean.contains("[REDACTED]"))
    }
}
