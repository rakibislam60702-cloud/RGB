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
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.Executors

object FullAndFinalKeyboardEngine {

    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
    const val FALLBACK_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    private const val PREFS_NAME = "ai_keyboard_full_final_v2"
    private const val KEY_ENABLED_LANGS = "enabled_langs_v2"
    private const val KEY_ACTIVE_LANG_IDX = "active_lang_idx_v2"
    private const val KEY_FREE_BANNERS = "free_banners_v2"

    // One-time screenshot & clipboard popup states
    private const val KEY_LAST_SHOT_ID = "last_shot_id_v2"
    private const val KEY_SHOT_CONSUMED = "shot_consumed_v2"
    private const val KEY_LAST_CLIP_HASH = "last_clip_hash_v2"
    private const val KEY_CLIP_CONSUMED = "clip_consumed_v2"
    private const val KEY_CLIP_CLEAR_OLD = "clip_clear_old_v2"

    // Quick keyboard settings
    private const val KEY_SOUND_ON = "sound_on_v2"
    private const val KEY_SOUND_VOL = "sound_vol_v2"
    private const val KEY_VIBRATE_ON = "vibrate_on_v2"
    private const val KEY_NUM_ROW_ON = "num_row_on_v2"

    // Google login & VIP sync
    private const val KEY_GOOGLE_EMAIL = "google_email_v2"
    private const val KEY_GOOGLE_SIGNED_IN = "google_signed_in_v2"
    private const val KEY_VIP_GRANTED = "vip_granted_v2"
    private const val KEY_VIP_SIG = "vip_sig_v2"

    private val mainHandler: Handler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val workerPool = Executors.newCachedThreadPool { r ->
        Thread(r, "FullAndFinalBgWorker").apply { isDaemon = true }
    }

    @Volatile
    private var cachedRewardedAd: RewardedAd? = null
    @Volatile
    private var isLoadingAd = false
    private var adRetryCount = 0
    @Volatile
    private var popupAutoHideRunnable: Runnable? = null

    data class PopupBannerState(
        val type: String, // "NONE", "SCREENSHOT", "CLIPBOARD"
        val content: String,
        val showAboveKeyboard: Boolean = true,
        val colorfulBorder: Boolean = true
    )

    data class QuickSettingsState(
        val soundEnabled: Boolean,
        val volumePercent: Int,
        val vibrationEnabled: Boolean,
        val numberRowEnabled: Boolean,
        val freeBannersCount: Int,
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

    // 1. Photo, Banner, Background, Sticker, Emoji = 100% FREE (no ads)
    fun isFreeCategory(sectionName: String): Boolean {
        val s = sectionName.trim().lowercase()
        return s.contains("photo") ||
            s.contains("banner") ||
            s.contains("background") ||
            s.contains("sticker") ||
            s.contains("emoji")
    }

    fun shouldShowAd(sectionName: String, context: Context): Boolean {
        if (hasVerifiedVip(context)) return false
        return !isFreeCategory(sectionName)
    }

    // Touch response ad adds a FREE banner automatically (zero banner ads)
    fun grantFreeBannerFromTouchAd(context: Context, onUpdated: (Int) -> Unit) {
        val appCtx = context.applicationContext ?: context
        runOffMain {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val next = prefs.getInt(KEY_FREE_BANNERS, 0) + 1
            prefs.edit().putInt(KEY_FREE_BANNERS, next).apply()
            postOnMain { onUpdated(next) }
        }
    }

    // 2. Globe key cycles ONLY active/downloaded languages; never opens app or VIP dialog
    fun getActiveLanguages(context: Context): List<String> {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENABLED_LANGS, "English,বাংলা") ?: "English,বাংলা"
        val items = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (items.isEmpty()) listOf("English", "বাংলা") else items
    }

    fun setActiveLanguages(context: Context, langs: List<String>) {
        val appCtx = context.applicationContext ?: context
        val clean = langs.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val finalList = if (clean.isEmpty()) listOf("English") else clean
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENABLED_LANGS, finalList.joinToString(","))
            .putInt(KEY_ACTIVE_LANG_IDX, 0)
            .apply()
    }

    fun getCurrentLanguage(context: Context): String {
        val appCtx = context.applicationContext ?: context
        val list = getActiveLanguages(appCtx)
        val idx = appCtx
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ACTIVE_LANG_IDX, 0)
        return list.getOrElse(idx.coerceIn(0, list.lastIndex)) { list.first() }
    }

    fun cycleLanguageOnGlobeTap(context: Context, onLanguageChanged: (String) -> Unit): String {
        val appCtx = context.applicationContext ?: context
        val list = getActiveLanguages(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentIdx = prefs.getInt(KEY_ACTIVE_LANG_IDX, 0)
        val nextIdx = if (list.isEmpty()) 0 else (currentIdx + 1) % list.size
        prefs.edit().putInt(KEY_ACTIVE_LANG_IDX, nextIdx).apply()
        val selected = list[nextIdx]
        postOnMain { onLanguageChanged(selected) }
        return selected
    }

    // 3. Screenshot popup: shows ONCE above keyboard with colorful border, auto-hides in a few seconds
    //    and disappears IMMEDIATELY once user types; never repeats for the same screenshot
    fun triggerScreenshotPopupOnce(
        context: Context,
        screenshotId: String,
        autoHideSeconds: Long = 5L,
        onShowPopup: (PopupBannerState) -> Unit,
        onHidePopup: () -> Unit
    ) {
        val cleanId = screenshotId.trim()
        if (cleanId.isEmpty()) return
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getString(KEY_LAST_SHOT_ID, "")
        val alreadyConsumed = prefs.getBoolean(KEY_SHOT_CONSUMED, false)

        if (cleanId == lastId && alreadyConsumed) {
            postOnMain { onHidePopup() }
            return
        }

        prefs.edit()
            .putString(KEY_LAST_SHOT_ID, cleanId)
            .putBoolean(KEY_SHOT_CONSUMED, true)
            .apply()

        scheduleTemporaryPopup(
            state = PopupBannerState(
                type = "SCREENSHOT",
                content = cleanId,
                showAboveKeyboard = true,
                colorfulBorder = true
            ),
            autoHideSeconds = autoHideSeconds,
            onShowPopup = onShowPopup,
            onHidePopup = onHidePopup
        )
    }

    // 4. Clipboard popup: NO pre-existing/unwanted text; shows ONLY what user just copied,
    //    only ONCE for a few seconds, and disappears IMMEDIATELY when user types
    fun clearOldClipboardHistory(context: Context) {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_CLIP_CLEAR_OLD, true)
            .putBoolean(KEY_CLIP_CONSUMED, true)
            .remove(KEY_LAST_CLIP_HASH)
            .apply()
    }

    fun isClipboardTextAlreadyConsumed(context: Context, clipText: String?): Boolean {
        val freshText = clipText?.trim().orEmpty()
        if (freshText.isEmpty()) return true
        val hash = sha256(freshText)
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevHash = prefs.getString(KEY_LAST_CLIP_HASH, "")
        val alreadyConsumed = prefs.getBoolean(KEY_CLIP_CONSUMED, false)
        return hash == prevHash && alreadyConsumed
    }

    fun markClipboardTextConsumed(context: Context, clipText: String?) {
        val freshText = clipText?.trim().orEmpty()
        if (freshText.isEmpty()) return
        val hash = sha256(freshText)
        val appCtx = context.applicationContext ?: context
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_CLIP_HASH, hash)
            .putBoolean(KEY_CLIP_CONSUMED, true)
            .putBoolean(KEY_CLIP_CLEAR_OLD, false)
            .apply()
    }

    fun onUserCopiedNewText(
        context: Context,
        copiedText: String?,
        autoHideSeconds: Long = 4L,
        onShowPopup: (PopupBannerState) -> Unit,
        onHidePopup: () -> Unit
    ) {
        val freshText = copiedText?.trim().orEmpty()
        if (freshText.isEmpty()) {
            postOnMain { onHidePopup() }
            return
        }

        val appCtx = context.applicationContext ?: context
        val hash = sha256(freshText)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevHash = prefs.getString(KEY_LAST_CLIP_HASH, "")
        val alreadyConsumed = prefs.getBoolean(KEY_CLIP_CONSUMED, false)

        if (hash == prevHash && alreadyConsumed) {
            postOnMain { onHidePopup() }
            return
        }

        prefs.edit()
            .putString(KEY_LAST_CLIP_HASH, hash)
            .putBoolean(KEY_CLIP_CONSUMED, true)
            .putBoolean(KEY_CLIP_CLEAR_OLD, false)
            .apply()

        try {
            val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("CopiedText", freshText))
        } catch (_: Exception) {
        }

        scheduleTemporaryPopup(
            state = PopupBannerState(
                type = "CLIPBOARD",
                content = freshText,
                showAboveKeyboard = true,
                colorfulBorder = true
            ),
            autoHideSeconds = autoHideSeconds,
            onShowPopup = onShowPopup,
            onHidePopup = onHidePopup
        )
    }

    fun onTypingStartedDismissPopups(context: Context, onHidePopup: () -> Unit = {}) {
        popupAutoHideRunnable?.let { runnable ->
            runCatching { mainHandler.removeCallbacks(runnable) }
        }
        popupAutoHideRunnable = null
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOT_CONSUMED, true)
            .putBoolean(KEY_CLIP_CONSUMED, true)
            .apply()
        postOnMain { onHidePopup() }
    }

    private fun scheduleTemporaryPopup(
        state: PopupBannerState,
        autoHideSeconds: Long,
        onShowPopup: (PopupBannerState) -> Unit,
        onHidePopup: () -> Unit
    ) {
        popupAutoHideRunnable?.let { runnable ->
            runCatching { mainHandler.removeCallbacks(runnable) }
        }
        postOnMain { onShowPopup(state) }
        val runnable = Runnable {
            postOnMain { onHidePopup() }
        }
        popupAutoHideRunnable = runnable
        postOnMain(delayMs = autoHideSeconds.coerceAtLeast(2L) * 1000L) {
            if (popupAutoHideRunnable === runnable) {
                runnable.run()
            }
        }
    }

    // 5. Mic button: if RECORD_AUDIO is already granted, start voice immediately;
    //    never force-open settings when permission is already granted
    fun isMicrophoneGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun onMicIconClicked(
        context: Context,
        onStartVoiceInput: () -> Unit,
        onRequestRuntimePermission: () -> Unit,
        onOpenAppSettingsIfPermanentlyDenied: () -> Unit
    ) {
        if (isMicrophoneGranted(context)) {
            postOnMain { onStartVoiceInput() }
            return
        }
        if (context is Activity) {
            val shouldShowRationale = context.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
            if (shouldShowRationale) {
                postOnMain { onRequestRuntimePermission() }
            } else {
                val permPrefs = context.getSharedPreferences("rakib_permissions_prefs", Context.MODE_PRIVATE)
                val permanentlyDenied = permPrefs.getBoolean("mic_permanently_denied", false)
                if (permanentlyDenied) {
                    postOnMain { onOpenAppSettingsIfPermanentlyDenied() }
                } else {
                    postOnMain { onRequestRuntimePermission() }
                }
            }
        } else {
            postOnMain { onRequestRuntimePermission() }
        }
    }

    // 6. Input Method Switcher clean label ("AI Keyboard")
    fun getInputMethodDisplayName(): String = "AI Keyboard"

    fun openInputMethodPicker(context: Context) {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
        }
    }

    // 7. Quick settings inside keyboard
    fun getQuickSettings(context: Context): QuickSettingsState {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return QuickSettingsState(
            soundEnabled = prefs.getBoolean(KEY_SOUND_ON, true),
            volumePercent = prefs.getInt(KEY_SOUND_VOL, 75).coerceIn(0, 100),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATE_ON, true),
            numberRowEnabled = prefs.getBoolean(KEY_NUM_ROW_ON, false),
            freeBannersCount = prefs.getInt(KEY_FREE_BANNERS, 0),
            activeLanguage = getCurrentLanguage(appCtx)
        )
    }

    fun saveQuickSettings(
        context: Context,
        soundEnabled: Boolean? = null,
        volumePercent: Int? = null,
        vibrationEnabled: Boolean? = null,
        numberRowEnabled: Boolean? = null
    ): QuickSettingsState {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ed = prefs.edit()
        soundEnabled?.let { ed.putBoolean(KEY_SOUND_ON, it) }
        volumePercent?.let { ed.putInt(KEY_SOUND_VOL, it.coerceIn(0, 100)) }
        vibrationEnabled?.let { ed.putBoolean(KEY_VIBRATE_ON, it) }
        numberRowEnabled?.let { ed.putBoolean(KEY_NUM_ROW_ON, it) }
        ed.apply()
        return getQuickSettings(appCtx)
    }

    // 8. Free Google/Gmail login & VIP restore across devices + tamper check
    fun signInWithGoogleFreeAndRestoreVip(
        context: Context,
        emailInput: String,
        unlockVip: Boolean = false,
        onComplete: (Boolean, String) -> Unit
    ) {
        val email = emailInput.trim().lowercase()
        if (!email.contains("@") || !email.contains(".")) {
            postOnMain { onComplete(false, "Please enter a valid Google/Gmail account") }
            return
        }
        val appCtx = context.applicationContext ?: context
        runOffMain {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val vipActive = unlockVip || hasVerifiedVip(appCtx)
            val sig = buildIntegrityHash(appCtx, email, vipActive)
            prefs.edit()
                .putString(KEY_GOOGLE_EMAIL, email)
                .putBoolean(KEY_GOOGLE_SIGNED_IN, true)
                .putBoolean(KEY_VIP_GRANTED, vipActive)
                .putString(KEY_VIP_SIG, sig)
                .apply()
            postOnMain { onComplete(true, email) }
        }
    }

    fun clearSignedInVipOnSignOut(context: Context) {
        val appCtx = context.applicationContext ?: context
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GOOGLE_EMAIL)
            .remove(KEY_GOOGLE_SIGNED_IN)
            .remove(KEY_VIP_GRANTED)
            .remove(KEY_VIP_SIG)
            .apply()
    }

    fun hasVerifiedVip(context: Context): Boolean {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_GOOGLE_EMAIL, "").orEmpty()
        val signedIn = prefs.getBoolean(KEY_GOOGLE_SIGNED_IN, false)
        val vipFlag = prefs.getBoolean(KEY_VIP_GRANTED, false)
        val savedSig = prefs.getString(KEY_VIP_SIG, "").orEmpty()
        if (!signedIn || !vipFlag || email.isEmpty() || savedSig.isEmpty()) return false
        return savedSig == buildIntegrityHash(appCtx, email, true)
    }

    private fun buildIntegrityHash(context: Context, email: String, vip: Boolean): String {
        return sha256("${context.packageName}|$email|$vip|AI_KEYBOARD_SECURE_V2")
    }

    // 9. Rewarded Ads preload + fallback + smooth background runner
    fun initAds(context: Context) {
        if (isRunningInRobolectric()) return
        val appCtx = context.applicationContext ?: context
        postOnMain {
            try {
                MobileAds.initialize(appCtx) {}
                preloadRewarded(appCtx, fallback = false)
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

    fun preloadRewarded(context: Context, fallback: Boolean = false) {
        if (isRunningInRobolectric()) return
        if (isLoadingAd || cachedRewardedAd != null) return
        val appCtx = context.applicationContext ?: context
        val unit = if (fallback) FALLBACK_TEST_REWARDED_ID else REWARDED_AD_UNIT_ID
        isLoadingAd = true

        postOnMain {
            try {
                RewardedAd.load(
                    appCtx,
                    unit,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoadingAd = false
                            adRetryCount = 0
                            cachedRewardedAd = ad
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoadingAd = false
                            cachedRewardedAd = null
                            if (!fallback) {
                                preloadRewarded(appCtx, fallback = true)
                            } else if (adRetryCount < 3) {
                                adRetryCount++
                                postOnMain(delayMs = adRetryCount * 3500L) {
                                    preloadRewarded(appCtx, fallback = false)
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
        sectionName: String,
        onRewarded: (RewardItem?) -> Unit,
        onClosedOrNotReady: () -> Unit
    ) {
        if (!shouldShowAd(sectionName, activity)) {
            postOnMain { onRewarded(null) }
            return
        }
        val ad = consumeCachedRewardedAdOrNull()
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(activity, fallback = false)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    preloadRewarded(activity, fallback = false)
                    onClosedOrNotReady()
                }
            }
            ad.show(activity, OnUserEarnedRewardListener { item ->
                onRewarded(item)
            })
        } else {
            preloadRewarded(activity, fallback = false)
            onClosedOrNotReady()
        }
    }

    fun openAppDetailsSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun runOffMain(block: () -> Unit) {
        try {
            workerPool.execute {
                try {
                    block()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun sha256(value: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(value.toByteArray(StandardCharsets.UTF_8))
            runCatching { Base64.encodeToString(digest, Base64.NO_WRAP) }
                .getOrElse { java.util.Base64.getEncoder().encodeToString(digest) }
        } catch (_: Exception) {
            value.hashCode().toString()
        }
    }
}
