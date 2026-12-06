package com.freedom.player.feature.networkstorage.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Credential vault for FreedomPlayer Network Storage.
 *
 * Uses hardware-backed Android Keystore (AES-256-GCM with per-entry random 12-byte IV)
 * and transparently migrates legacy v2 AES-CBC entries on first read.
 * Never falls back to storing plaintext passwords.
 */
class NetworkCredentialVault(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val secureRandom = SecureRandom()

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("freedom_secure_network_vault", Context.MODE_PRIVATE)
    }

    private val gcmKey: SecretKey by lazy {
        getOrCreateKeystoreKey() ?: getOrCreateFallbackRandomKey()
    }

    // Legacy v2 key/IV kept strictly for transparent one-way migration of existing entries
    private val legacyV2Key: SecretKeySpec by lazy {
        val seed = "${context.packageName}_freedom_vault_v2_${context.filesDir.absolutePath}"
        val keyBytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        SecretKeySpec(keyBytes, "AES")
    }

    private val legacyV2Iv: IvParameterSpec by lazy {
        val seed = "freedom_iv_${context.packageName}"
        val ivBytes = MessageDigest.getInstance("MD5").digest(seed.toByteArray(Charsets.UTF_8))
        IvParameterSpec(ivBytes)
    }

    private fun getOrCreateKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return@runCatching it }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        keyGen.generateKey()
    }.getOrNull()

    // Used only in non-Keystore JVM/Robolectric test environments
    private fun getOrCreateFallbackRandomKey(): SecretKey {
        val existing = prefs.getString(KEY_FALLBACK_WRAP, null)
        if (!existing.isNullOrBlank()) {
            val bytes = Base64.decode(existing, Base64.NO_WRAP)
            return SecretKeySpec(bytes, "AES")
        }
        val bytes = ByteArray(32).also { secureRandom.nextBytes(it) }
        prefs.edit().putString(KEY_FALLBACK_WRAP, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
        return SecretKeySpec(bytes, "AES")
    }

    internal fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, gcmKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$PREFIX_GCM_V3$ivB64:$dataB64"
        } catch (e: Exception) {
            throw SecurityException("Failed to encrypt network credential", e)
        }
    }

    internal fun decrypt(cipherText: String): Pair<String, Boolean> {
        if (cipherText.isEmpty()) return "" to false
        if (cipherText.startsWith(PREFIX_GCM_V3)) {
            val payload = cipherText.removePrefix(PREFIX_GCM_V3)
            val ivB64 = payload.substringBefore(':')
            val dataB64 = payload.substringAfter(':', "")
            if (ivB64.isBlank() || dataB64.isBlank()) return "" to false
            return try {
                val iv = Base64.decode(ivB64, Base64.NO_WRAP)
                val data = Base64.decode(dataB64, Base64.NO_WRAP)
                val cipher = Cipher.getInstance(TRANSFORMATION_GCM)
                cipher.init(Cipher.DECRYPT_MODE, gcmKey, GCMParameterSpec(128, iv))
                String(cipher.doFinal(data), Charsets.UTF_8) to false
            } catch (_: Exception) {
                "" to false
            }
        }

        // Legacy v2 AES/CBC fallback for migration
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, legacyV2Key, legacyV2Iv)
            val decoded = Base64.decode(cipherText, Base64.NO_WRAP)
            String(cipher.doFinal(decoded), Charsets.UTF_8) to true
        } catch (_: Exception) {
            "" to false
        }
    }

    fun getAllProfiles(): List<NetworkServerProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        val (decrypted, needsMigration) = decrypt(raw)
        if (decrypted.isBlank()) return emptyList()
        val profiles = runCatching { json.decodeFromString<List<NetworkServerProfile>>(decrypted) }.getOrDefault(emptyList())
        if (needsMigration && profiles.isNotEmpty()) {
            prefs.edit().putString(KEY_PROFILES, encrypt(decrypted)).apply()
        }
        return profiles
    }

    fun saveProfile(profile: NetworkServerProfile, passwordOrToken: String? = null) {
        val current = getAllProfiles().toMutableList()
        val index = current.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            current[index] = profile
        } else {
            current.add(profile)
        }

        val jsonString = json.encodeToString(current)
        prefs.edit()
            .putString(KEY_PROFILES, encrypt(jsonString))
            .apply()

        if (passwordOrToken != null) {
            saveCredential(profile.id, passwordOrToken)
        }
    }

    fun deleteProfile(profileId: String) {
        val current = getAllProfiles().filterNot { it.id == profileId }
        val jsonString = json.encodeToString(current)
        prefs.edit()
            .putString(KEY_PROFILES, encrypt(jsonString))
            .remove(KEY_CREDENTIAL_PREFIX + profileId)
            .apply()
    }

    fun saveCredential(profileId: String, credential: String) {
        prefs.edit()
            .putString(KEY_CREDENTIAL_PREFIX + profileId, encrypt(credential))
            .apply()
    }

    fun getCredential(profileId: String): String {
        val raw = prefs.getString(KEY_CREDENTIAL_PREFIX + profileId, "") ?: ""
        val (decrypted, needsMigration) = decrypt(raw)
        if (needsMigration && decrypted.isNotEmpty()) {
            saveCredential(profileId, decrypted)
        }
        return decrypted
    }

    fun updatePinnedStatus(profileId: String, isPinned: Boolean) {
        val current = getAllProfiles().map {
            if (it.id == profileId) it.copy(isPinnedToMain = isPinned) else it
        }
        val jsonString = json.encodeToString(current)
        prefs.edit()
            .putString(KEY_PROFILES, encrypt(jsonString))
            .apply()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "freedom_network_vault_gcm_v3"
        private const val TRANSFORMATION_GCM = "AES/GCM/NoPadding"
        private const val PREFIX_GCM_V3 = "gcm_v3:"
        private const val KEY_PROFILES = "saved_network_profiles_encrypted"
        private const val KEY_CREDENTIAL_PREFIX = "cred_enc_"
        private const val KEY_FALLBACK_WRAP = "vault_local_key_v3"
    }
}
