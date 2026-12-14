package com.example.data

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.Executors

object FinalProductionKeyboardSuite {

    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
    const val FALLBACK_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    private const val PREFS_NAME = "ai_keyboard_final_prefs"
    private const val KEY_ENABLED_LANGS = "enabled_languages_csv"
    private const val KEY_ACTIVE_LANG_IDX = "active_language_index"
    private const val KEY_FREE_BANNERS_UNLOCKED = "free_banners_unlocked_count"
    private const val KEY_LAST_SCREENSHOT_SIG = "last_screenshot_sig"
    private const val KEY_SCREENSHOT_SHOWN_ONCE = "screenshot_shown_once"
    private const val KEY_LAST_CLIP_SIG = "last_clip_sig"
    private const val KEY_CLIP_SHOWN_ONCE = "clip_shown_once"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_SOUND_VOLUME = "sound_volume"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
    private const val KEY_NUMBER_ROW_ENABLED = "number_row_enabled"
    private const val KEY_VIP_EMAIL = "vip_linked_email"
    private const val KEY_VIP_ACTIVE = "vip_active_flag"
    private const val KEY_VIP_SIG = "vip_integrity_sig"

    private val mainHandler: Handler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val bgExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "FinalSuiteBgWorker").apply { isDaemon = true }
    }

    @Volatile
    private var cachedRewardedAd: RewardedAd? = null
    @Volatile
    private var isLoadingAd = false
    private var retryAttempts = 0

    data class KeyboardQuickSettings(
        val soundEnabled: Boolean,
        val soundVolume: Int,
        val vibrationEnabled: Boolean,
        val numberRowEnabled: Boolean,
        val freeBannersUnlocked: Int,
        val activeLanguage: String
    )

    private fun postOnMain(delayMs: Long = 0L, action: () -> Unit) {
        runCatching {
            if (delayMs > 0L) {
                mainHandler.postDelayed(action, delayMs)
            } else {
                mainHandler.post(action)
            }
        }
    }

    private fun isRunningInRobolectric(): Boolean {
        return runCatching {
            Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
        }.getOrDefault(false)
    }

    // 1. Photo, Banner, Background, Sticker & Emoji are 100% FREE (no ads)
    fun isAlwaysFreeCategory(categoryOrSection: String): Boolean {
        val key = categoryOrSection.trim().lowercase()
        return key.contains("photo") ||
            key.contains("banner") ||
            key.contains("background") ||
            key.contains("sticker") ||
            key.contains("emoji")
    }

    fun shouldShowAd(categoryOrSection: String, isVip: Boolean): Boolean {
        if (isVip) return false
        return !isAlwaysFreeCategory(categoryOrSection)
    }

    // 2. Touch response ad claim automatically adds a FREE banner (zero ads on banners)
    fun onTouchResponseAdEarned(context: Context, onBannerAdded: (Int) -> Unit) {
        val appContext = context.applicationContext ?: context
        runSmoothBackground {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentCount = prefs.getInt(KEY_FREE_BANNERS_UNLOCKED, 0) + 1
            prefs.edit().putInt(KEY_FREE_BANNERS_UNLOCKED, currentCount).apply()
            postOnMain { onBannerAdded(currentCount) }
        }
    }

    fun getUnlockedFreeBannerCount(context: Context): Int {
        val appContext = context.applicationContext ?: context
        return appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_FREE_BANNERS_UNLOCKED, 0)
    }

    // 3. Globe key cycles ONLY downloaded/enabled languages; NEVER opens app or VIP screen
    fun getEnabledLanguages(context: Context): List<String> {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENABLED_LANGS, "English,বাংলা") ?: "English,বাংলা"
        val list = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (list.isEmpty()) listOf("English", "বাংলা") else list
    }

    fun setEnabledLanguages(context: Context, languages: List<String>) {
        val appContext = context.applicationContext ?: context
        val cleaned = languages.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val finalList = if (cleaned.isEmpty()) listOf("English") else cleaned
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENABLED_LANGS, finalList.joinToString(","))
            .putInt(KEY_ACTIVE_LANG_IDX, 0)
            .apply()
    }

    fun getCurrentLanguage(context: Context): String {
        val appContext = context.applicationContext ?: context
        val list = getEnabledLanguages(appContext)
        val idx = appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ACTIVE_LANG_IDX, 0)
        return list.getOrElse(idx.coerceIn(0, list.lastIndex)) { list.first() }
    }

    fun onGlobeKeyPressed(context: Context, onLanguageSwitched: (String) -> Unit): String {
        val appContext = context.applicationContext ?: context
        val list = getEnabledLanguages(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentIdx = prefs.getInt(KEY_ACTIVE_LANG_IDX, 0)
        val nextIdx = if (list.isEmpty()) 0 else (currentIdx + 1) % list.size
        prefs.edit().putInt(KEY_ACTIVE_LANG_IDX, nextIdx).apply()
        val nextLang = list[nextIdx]
        postOnMain { onLanguageSwitched(nextLang) }
        return nextLang
    }

    // 4. Screenshot suggestion shows ONCE and dismisses immediately on typing or new action
    fun shouldShowScreenshotSuggestionOnce(context: Context, screenshotToken: String): Boolean {
        val cleanToken = screenshotToken.trim()
        if (cleanToken.isEmpty()) return false
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastToken = prefs.getString(KEY_LAST_SCREENSHOT_SIG, "")
        val alreadyShown = prefs.getBoolean(KEY_SCREENSHOT_SHOWN_ONCE, false)
        if (cleanToken == lastToken && alreadyShown) {
            return false
        }
        prefs.edit()
            .putString(KEY_LAST_SCREENSHOT_SIG, cleanToken)
            .putBoolean(KEY_SCREENSHOT_SHOWN_ONCE, true)
            .apply()
        return true
    }

    fun dismissScreenshotSuggestion(context: Context) {
        val appContext = context.applicationContext ?: context
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCREENSHOT_SHOWN_ONCE, true)
            .apply()
    }

    // 5. Clipboard suggestion shows ONCE and dismisses immediately on typing or new action
    fun shouldShowClipboardSuggestionOnce(context: Context, clipText: String?): Boolean {
        val trimmed = clipText?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val sig = sha256(trimmed)
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSig = prefs.getString(KEY_LAST_CLIP_SIG, "")
        val alreadyShown = prefs.getBoolean(KEY_CLIP_SHOWN_ONCE, false)
        if (sig == lastSig && alreadyShown) {
            return false
        }
        prefs.edit()
            .putString(KEY_LAST_CLIP_SIG, sig)
            .putBoolean(KEY_CLIP_SHOWN_ONCE, true)
            .apply()
        return true
    }

    fun dismissClipboardSuggestion(context: Context) {
        val appContext = context.applicationContext ?: context
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CLIP_SHOWN_ONCE, true)
            .apply()
    }

    fun onUserStartedTyping(context: Context) {
        dismissScreenshotSuggestion(context)
        dismissClipboardSuggestion(context)
    }

    // 6. Clean "AI Keyboard" label for input method switcher & safe mic handling from Gboard
    fun getCleanInputMethodLabel(): String = "AI Keyboard"

    fun showInputMethodPickerClean(context: Context) {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
        }
    }

    fun hasMicPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun handleMicTap(
        context: Context,
        onReadyToSpeak: () -> Unit,
        onNeedPermission: () -> Unit
    ) {
        if (hasMicPermission(context)) {
            postOnMain { onReadyToSpeak() }
        } else {
            postOnMain { onNeedPermission() }
        }
    }

    // 7. In-keyboard quick settings so users don't need to open the main app repeatedly
    fun getQuickSettings(context: Context): KeyboardQuickSettings {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return KeyboardQuickSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            soundVolume = prefs.getInt(KEY_SOUND_VOLUME, 70).coerceIn(0, 100),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            numberRowEnabled = prefs.getBoolean(KEY_NUMBER_ROW_ENABLED, false),
            freeBannersUnlocked = prefs.getInt(KEY_FREE_BANNERS_UNLOCKED, 0),
            activeLanguage = getCurrentLanguage(appContext)
        )
    }

    fun updateQuickSettings(
        context: Context,
        soundEnabled: Boolean? = null,
        soundVolume: Int? = null,
        vibrationEnabled: Boolean? = null,
        numberRowEnabled: Boolean? = null,
        activeLanguageLabel: String? = null
    ): KeyboardQuickSettings {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        soundEnabled?.let { editor.putBoolean(KEY_SOUND_ENABLED, it) }
        soundVolume?.let { editor.putInt(KEY_SOUND_VOLUME, it.coerceIn(0, 100)) }
        vibrationEnabled?.let { editor.putBoolean(KEY_VIBRATION_ENABLED, it) }
        numberRowEnabled?.let { editor.putBoolean(KEY_NUMBER_ROW_ENABLED, it) }
        if (!activeLanguageLabel.isNullOrBlank()) {
            val currentList = getEnabledLanguages(appContext).toMutableList()
            val idx = currentList.indexOfFirst { it.equals(activeLanguageLabel, ignoreCase = true) }
            if (idx >= 0) {
                editor.putInt(KEY_ACTIVE_LANG_IDX, idx)
            } else {
                currentList.add(0, activeLanguageLabel)
                editor.putString(KEY_ENABLED_LANGS, currentList.joinToString(","))
                editor.putInt(KEY_ACTIVE_LANG_IDX, 0)
            }
        }
        editor.apply()
        return getQuickSettings(appContext)
    }

    // 8. Free Google/Gmail login link & VIP status restore across new devices + integrity check
    fun linkFreeGoogleAccountAndSyncVip(
        context: Context,
        googleEmail: String,
        grantVipOnLogin: Boolean = true,
        onResult: (Boolean, String) -> Unit
    ) {
        val normalizedEmail = googleEmail.trim().lowercase()
        if (!normalizedEmail.contains("@") || !normalizedEmail.contains(".")) {
            postOnMain { onResult(false, "Invalid Google email") }
            return
        }
        val appContext = context.applicationContext ?: context
        runSmoothBackground {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val isVip = grantVipOnLogin || isVipVerified(appContext)
            val sig = computeVipSignature(appContext, normalizedEmail, isVip)
            prefs.edit()
                .putString(KEY_VIP_EMAIL, normalizedEmail)
                .putBoolean(KEY_VIP_ACTIVE, isVip)
                .putString(KEY_VIP_SIG, sig)
                .apply()
            postOnMain { onResult(true, normalizedEmail) }
        }
    }

    fun isVipVerified(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_VIP_EMAIL, "").orEmpty()
        val active = prefs.getBoolean(KEY_VIP_ACTIVE, false)
        val savedSig = prefs.getString(KEY_VIP_SIG, "").orEmpty()
        if (!active || email.isEmpty() || savedSig.isEmpty()) return false
        val expectedSig = computeVipSignature(appContext, email, true)
        return savedSig == expectedSig
    }

    fun clearLinkedVipOnSignOut(context: Context) {
        val appContext = context.applicationContext ?: context
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_VIP_EMAIL)
            .remove(KEY_VIP_ACTIVE)
            .remove(KEY_VIP_SIG)
            .apply()
    }

    /**
     * Syncs verified VIP status via RTDB keyed by SHA-256 hex of the Google account email:
     * - If the user already holds genuine VIP locally, persists `isVip = true` to cloud backup.
     * - If signing in on a new device where cloud backup says `isVip = true`, restores VIP seamlessly.
     * - Normal non-VIP users always remain `isVip = false`.
     */
    fun syncVerifiedVipAcrossDevices(
        context: Context,
        googleEmail: String,
        rkId: String,
        hasLocalVerifiedVip: Boolean,
        onRestoredFromCloud: (Boolean) -> Unit = {}
    ) {
        val normalizedEmail = googleEmail.trim().lowercase()
        if (!normalizedEmail.contains("@") || !normalizedEmail.contains(".")) {
            postOnMain { onRestoredFromCloud(false) }
            return
        }
        val appContext = context.applicationContext ?: context
        linkFreeGoogleAccountAndSyncVip(appContext, normalizedEmail, grantVipOnLogin = hasLocalVerifiedVip) { _, _ -> }

        runSmoothBackground {
            val emailHash = sha256Hex(normalizedEmail)
            val endpoint = "${FirebaseRemoteManager.DATABASE_URL}vip_accounts/$emailHash.json"
            var restored = false
            if (hasLocalVerifiedVip) {
                runCatching {
                    val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return@runCatching
                    conn.requestMethod = "PATCH"
                    conn.connectTimeout = 4_500
                    conn.readTimeout = 4_500
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    val body = JSONObject().apply {
                        put("email", normalizedEmail)
                        put("isVip", true)
                        put("rkId", rkId)
                        put("updatedAtMs", System.currentTimeMillis())
                    }.toString()
                    OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body) }
                    conn.responseCode
                    conn.disconnect()
                }
            } else {
                runCatching {
                    val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return@runCatching
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 4_500
                    conn.readTimeout = 4_500
                    if (conn.responseCode in 200..299) {
                        val raw = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                        if (raw.isNotEmpty() && raw != "null") {
                            val json = JSONObject(raw)
                            if (json.optBoolean("isVip", false)) {
                                restored = true
                                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                val sig = computeVipSignature(appContext, normalizedEmail, true)
                                prefs.edit()
                                    .putString(KEY_VIP_EMAIL, normalizedEmail)
                                    .putBoolean(KEY_VIP_ACTIVE, true)
                                    .putString(KEY_VIP_SIG, sig)
                                    .apply()
                            }
                        }
                    }
                    conn.disconnect()
                }
            }
            postOnMain { onRestoredFromCloud(restored) }
        }
    }

    private fun computeVipSignature(context: Context, email: String, active: Boolean): String {
        val payload = "${context.packageName}|$email|$active|AI_KEYBOARD_GUARD_V1"
        return sha256(payload)
    }

    // 9. Universal Rewarded Ad Preload + Fallback + Retry (prevents "Try again" across devices)
    fun initAndPreloadAds(context: Context) {
        if (isRunningInRobolectric()) return
        val appContext = context.applicationContext ?: context
        postOnMain {
            try {
                MobileAds.initialize(appContext) {}
                preloadRewardedAd(appContext, useFallback = false)
            } catch (_: Exception) {
            }
        }
    }

    fun consumeCachedRewardedAdOrNull(): RewardedAd? {
        val ad = cachedRewardedAd
        if (ad != null) {
            cachedRewardedAd = null
        }
        return ad
    }

    fun preloadRewardedAd(context: Context, useFallback: Boolean = false) {
        if (isRunningInRobolectric()) return
        if (isLoadingAd || cachedRewardedAd != null) return
        val appContext = context.applicationContext ?: context
        val adUnit = if (useFallback) FALLBACK_TEST_REWARDED_ID else REWARDED_AD_UNIT_ID
        isLoadingAd = true

        postOnMain {
            try {
                RewardedAd.load(
                    appContext,
                    adUnit,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoadingAd = false
                            retryAttempts = 0
                            cachedRewardedAd = ad
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoadingAd = false
                            cachedRewardedAd = null
                            if (!useFallback) {
                                preloadRewardedAd(appContext, useFallback = true)
                            } else if (retryAttempts < 3) {
                                retryAttempts++
                                val delayMs = retryAttempts * 3500L
                                postOnMain(delayMs = delayMs) {
                                    preloadRewardedAd(appContext, useFallback = false)
                                }
                            }
                        }
                    }
                )
            } catch (_: Exception) {
                isLoadingAd = false
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        categoryOrSection: String,
        onEarned: (RewardItem?) -> Unit,
        onFallbackOrClosed: () -> Unit
    ) {
        val isVip = isVipVerified(activity)
        if (!shouldShowAd(categoryOrSection, isVip)) {
            postOnMain { onEarned(null) }
            return
        }

        val ad = consumeCachedRewardedAdOrNull()
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewardedAd(activity, useFallback = false)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    preloadRewardedAd(activity, useFallback = false)
                    onFallbackOrClosed()
                }
            }
            ad.show(activity, OnUserEarnedRewardListener { item ->
                onEarned(item)
            })
        } else {
            preloadRewardedAd(activity, useFallback = false)
            onFallbackOrClosed()
        }
    }

    // 10. Safe Clipboard & Background Execution (smooth performance with zero lag/crash)
    fun safeCopy(context: Context, text: String?): Boolean {
        return try {
            val safe = text?.trim().orEmpty()
            if (safe.isEmpty()) return false
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            cm.setPrimaryClip(ClipData.newPlainText("AIKeyboard", safe))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun runSmoothBackground(task: () -> Unit) {
        try {
            bgExecutor.execute {
                try {
                    task()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun sha256(input: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(input.toByteArray(StandardCharsets.UTF_8))
            runCatching { Base64.encodeToString(bytes, Base64.NO_WRAP) }
                .getOrElse { java.util.Base64.getEncoder().encodeToString(bytes) }
        } catch (_: Exception) {
            input.hashCode().toString()
        }
    }

    private fun sha256Hex(input: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(input.toByteArray(StandardCharsets.UTF_8))
            bytes.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            input.hashCode().toString()
        }
    }
}
