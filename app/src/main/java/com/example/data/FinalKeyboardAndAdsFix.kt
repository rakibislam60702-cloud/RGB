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
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object FinalKeyboardAndAdsFix {

    // Live Rewarded Ad Unit ID configured for the app
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"

    // Google official test rewarded ID fallback for emulator/sandbox/new-app no-fill testing
    const val FALLBACK_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    const val MAX_CLIPBOARD_PREVIEW_CHARS = 180

    @Volatile
    private var cachedRewardedAd: RewardedAd? = null
    private val isLoading = AtomicBoolean(false)
    private val isAdsInitialized = AtomicBoolean(false)
    private val mainHandler: Handler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val backgroundExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "FinalKeyboardBgWorker").apply { isDaemon = true }
    }
    private var retryAttempts = 0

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

    // -------------------------------------------------------------------------
    // 1. PHOTO & BANNER SECTIONS -> 100% FREE (NO ADS, NO VIP LOCK)
    // -------------------------------------------------------------------------
    fun isItemFree(category: SectionCategory): Boolean {
        return !category.requiresAd || when (category) {
            SectionCategory.CUSTOM_BACKGROUND,
            SectionCategory.STICKER,
            SectionCategory.EMOJI,
            SectionCategory.AI_FEATURE -> true
            SectionCategory.ROMANCE_BENGALI,
            SectionCategory.TOUCH_EFFECT,
            SectionCategory.TRIAL_TOUCH_EFFECT,
            SectionCategory.SPECIAL_EFFECT,
            SectionCategory.THEME,
            SectionCategory.RGB_EFFECT,
            SectionCategory.SOUND_EFFECT -> false
        }
    }

    fun shouldShowAdForItem(category: SectionCategory, isVip: Boolean): Boolean {
        if (isVip) return false
        return !isItemFree(category)
    }

    // -------------------------------------------------------------------------
    // 2. UNIVERSAL REWARDED AD LOADER (WORKS ON ANY DEVICE + AUTO RETRY/FALLBACK)
    // -------------------------------------------------------------------------
    fun initAndPreloadAds(context: Context) {
        val appContext = context.applicationContext ?: context
        val isAdFree = runCatching { KeyboardMonetizationEngine.getInstance(appContext).hasActiveAdFreeAccess() }.getOrDefault(false)
        if (isAdFree || isRunningInRobolectric()) return
        if (isAdsInitialized.compareAndSet(false, true)) {
            runSmoothBackground {
                KeyboardMonetizationEngine.initializeMobileAdsOnce(appContext, isVip = false)
                postOnMain { preloadRewardedAd(appContext) }
            }
        } else {
            preloadRewardedAd(appContext)
        }
    }

    fun isAdReady(): Boolean = cachedRewardedAd != null

    fun consumePreloadedAdOrNull(): RewardedAd? {
        val ad = cachedRewardedAd
        if (ad != null) {
            cachedRewardedAd = null
        }
        return ad
    }

    fun preloadRewardedAd(context: Context, useTestFallback: Boolean = false) {
        val appContext = context.applicationContext ?: context
        val isAdFree = runCatching { KeyboardMonetizationEngine.getInstance(appContext).hasActiveAdFreeAccess() }.getOrDefault(false)
        if (isAdFree || isRunningInRobolectric()) return
        if (cachedRewardedAd != null || !isLoading.compareAndSet(false, true)) return

        val unitId = if (useTestFallback || com.example.BuildConfig.DEBUG) FALLBACK_TEST_REWARDED_ID else REWARDED_AD_UNIT_ID
        postOnMain {
            runCatching {
                RewardedAd.load(
                    appContext,
                    unitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            cachedRewardedAd = ad
                            retryAttempts = 0
                            isLoading.set(false)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            cachedRewardedAd = null
                            isLoading.set(false)
                            // If live unit has no fill on this device/network, fall back cleanly to Google test ad unit
                            if (!useTestFallback) {
                                preloadRewardedAd(appContext, useTestFallback = true)
                            } else if (retryAttempts < 3) {
                                retryAttempts++
                                postOnMain(delayMs = retryAttempts * 4_000L) {
                                    preloadRewardedAd(appContext, useTestFallback = false)
                                }
                            }
                        }
                    }
                )
            }.onFailure {
                cachedRewardedAd = null
                isLoading.set(false)
            }
        }
    }

    fun showRewardedAdSmooth(
        activity: Activity,
        category: SectionCategory,
        isVip: Boolean,
        onRewardUnlocked: () -> Unit,
        onLoadingOrFailed: (String) -> Unit
    ) {
        val effectiveAdFree = isVip || runCatching {
            KeyboardMonetizationEngine.getInstance(activity).hasActiveAdFreeAccess()
        }.getOrDefault(false)
        if (!shouldShowAdForItem(category, effectiveAdFree)) {
            onRewardUnlocked()
            return
        }

        val ad = consumePreloadedAdOrNull()
        if (ad == null) {
            preloadRewardedAd(activity)
            onLoadingOrFailed("Ad is loading, please tap again in 2 seconds.")
            return
        }

        var rewardGranted = false
        postOnMain {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewardedAd(activity)
                    if (rewardGranted) {
                        onRewardUnlocked()
                    } else {
                        onLoadingOrFailed("Watch the full ad to claim.")
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadRewardedAd(activity)
                    onLoadingOrFailed(error.message ?: "Unable to play ad")
                }
            }
            runCatching {
                ad.show(activity) { _ -> rewardGranted = true }
            }.onFailure { err ->
                preloadRewardedAd(activity)
                onLoadingOrFailed(err.localizedMessage ?: "Unable to play ad")
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. SAFE CLIPBOARD COPY WITHOUT CRASH & CLEAN PREVIEW WITHOUT SCREENSHOT CLUTTER
    // -------------------------------------------------------------------------
    fun safeCopyText(context: Context, label: String, text: String): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    fun sanitizePreviewText(raw: String?, maxChars: Int = MAX_CLIPBOARD_PREVIEW_CHARS): String {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return ""
        return if (text.length > maxChars) "${text.take(maxChars)}..." else text
    }

    fun getSanitizedClipboardPreview(context: Context): String {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return ""
            val clip = clipboard.primaryClip ?: return ""
            if (clip.itemCount == 0) return ""
            val item = clip.getItemAt(0) ?: return ""
            // Ignore image/screenshot URI items so no screenshot clutter appears on keyboard bar
            if (item.uri != null) return ""
            sanitizePreviewText(item.coerceToText(context)?.toString())
        }.getOrDefault("")
    }

    // -------------------------------------------------------------------------
    // 4. MIC PERMISSION CHECK AFTER SWITCHING FROM GBOARD (NO STUCK RE-PROMPTS)
    // -------------------------------------------------------------------------
    fun hasMicrophonePermission(context: Context): Boolean {
        return com.example.permissions.MicrophonePermissionManager.hasPermission(context)
    }

    fun handleMicTapAfterSwitch(
        context: Context,
        onPermissionGranted: () -> Unit,
        onNeedPermission: () -> Unit
    ) {
        if (com.example.permissions.MicrophonePermissionManager.hasPermission(context)) {
            onPermissionGranted()
        } else {
            onNeedPermission()
        }
    }

    fun openAppPermissionSettings(context: Context) {
        com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
    }

    // -------------------------------------------------------------------------
    // 5. BACKGROUND EXECUTION SO TYPING STAYS SMOOTH WHEN INTERNET IS ON
    // -------------------------------------------------------------------------
    fun runSmoothBackground(task: () -> Unit) {
        backgroundExecutor.execute {
            runCatching { task() }
        }
    }
}
