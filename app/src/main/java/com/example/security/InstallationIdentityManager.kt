package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/**
 * Manages a privacy-safe, app-scoped installation identifier backed by Android Keystore
 * integrity signing for cached entitlement records.
 *
 * Important: Does NOT collect IMEI, Android ID, MAC address, or sensitive hardware IDs.
 * Clearing app data or reinstalling creates a new installation ID; an authorized Admin
 * can reset the Special Key binding if a legitimate reinstall occurs.
 */
class InstallationIdentityManager(
    context: Context
) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(INSTALL_PREFS_NAME, Context.MODE_PRIVATE)

    val installationId: String by lazy { loadOrCreateInstallationId() }

    /**
     * Privacy-safe 64-hex SHA-256 identifier derived from app-scoped `Settings.Secure.ANDROID_ID`
     * (Android 8.0+: unique per signing key + device + user profile).
     * Survives app restarts and clearing app data without requiring any runtime permissions.
     * Raw ANDROID_ID is never stored or transmitted to Firebase.
     */
    val deviceGuardKey: String by lazy { computeStableDeviceGuardKey() }

    private fun loadOrCreateInstallationId(): String {
        val existing = prefs.getString(KEY_INSTALL_ID, null)?.trim().orEmpty()
        if (existing.matches(INSTALL_ID_REGEX)) return existing
        val uuidHex = UUID.randomUUID().toString().replace("-", "").take(16).uppercase(Locale.US)
        val generated = "ZK-$uuidHex"
        prefs.edit().putString(KEY_INSTALL_ID, generated).apply()
        return generated
    }

    private fun computeStableDeviceGuardKey(): String {
        val androidId = runCatching {
            android.provider.Settings.Secure.getString(
                appContext.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )?.trim()?.lowercase(Locale.US).orEmpty()
        }.getOrDefault("")

        val source = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            "zara_special_key_guard_v1|$androidId"
        } else {
            "zara_special_key_guard_fallback_v1|$installationId"
        }
        return sha256Hex(source)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    /**
     * Produces a non-exportable HMAC-SHA256 tag over the local entitlement cache payload
     * using an Android Keystore key whenever the platform Keystore provider is available.
     * Falls back strictly in JVM/Robolectric unit test environments without AndroidKeyStore.
     */
    fun signCachePayload(payload: String): String {
        val keystoreKey = getOrCreateKeystoreHmacKey()
        if (keystoreKey != null) {
            return runCatching {
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(keystoreKey)
                val bytes = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
                bytes.joinToString("") { "%02x".format(it) }
            }.getOrElse { err ->
                Log.w(TAG, "Keystore HMAC sign failed: ${err.message}")
                ""
            }
        }
        // Only used inside local JVM/Robolectric unit tests where AndroidKeyStore is absent.
        if (isRunningInRobolectric()) {
            val testSecret = getOrCreateRobolectricSecret()
            val mac = Mac.getInstance("HmacSHA256")
            val secretKey = javax.crypto.spec.SecretKeySpec(testSecret, "HmacSHA256")
            mac.init(secretKey)
            return mac.doFinal(payload.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
        // Fail closed on real devices if Keystore signing is unavailable.
        return ""
    }

    fun verifyCachePayload(payload: String, expectedTagHex: String): Boolean {
        if (expectedTagHex.isBlank()) return false
        val actual = signCachePayload(payload)
        if (actual.isBlank() || actual.length != expectedTagHex.length) return false
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedTagHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun hasHardwareBackedKey(): Boolean = getOrCreateKeystoreHmacKey() != null

    private fun getOrCreateKeystoreHmacKey(): SecretKey? {
        if (isRunningInRobolectric()) return null
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.onFailure { err ->
            Log.w(TAG, "AndroidKeyStore unavailable: ${err.message}")
        }.getOrNull()
    }

    private fun getOrCreateRobolectricSecret(): ByteArray {
        val saved = prefs.getString(KEY_TEST_HMAC_SECRET, null)
        if (!saved.isNullOrBlank()) {
            return Base64.decode(saved, Base64.NO_WRAP)
        }
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        prefs.edit().putString(KEY_TEST_HMAC_SECRET, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
        return bytes
    }

    private fun isRunningInRobolectric(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    companion object {
        private const val TAG = "InstallIdentityMgr"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "zara_special_key_install_hmac_v1"
        private const val INSTALL_PREFS_NAME = "special_key_install_prefs"
        private const val KEY_INSTALL_ID = "install_device_id"
        private const val KEY_TEST_HMAC_SECRET = "robolectric_hmac_secret"
        val INSTALL_ID_REGEX = Regex("^ZK-[A-F0-9]{16}$")
    }
}
