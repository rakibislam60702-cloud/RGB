package com.example.data

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object AdMobIds {
    const val APP_ID = "ca-app-pub-4131072313382717~3918316167"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
}

enum class FeatureCategory(
    val displayTitle: String,
    val defaultAdsRequired: Int,
    val defaultDurationDays: Int,
    val defaultFreeDaysOnInstall: Int = 0,
    val isAdEligible: Boolean = true
) {
    AI_FEATURE(
        displayTitle = "AI Hub",
        defaultAdsRequired = 3,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    ROMANCE_BENGALI(
        displayTitle = "Special Features",
        defaultAdsRequired = 3,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    TOUCH_EFFECT(
        displayTitle = "Touch FX",
        defaultAdsRequired = 1,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    MARKED_ANIMATION(
        displayTitle = "Marked Animations",
        defaultAdsRequired = 1,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    THEME_COMBO(
        displayTitle = "Theme Combos",
        defaultAdsRequired = 1,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    STATIC_BANNER(
        displayTitle = "HD Banners",
        defaultAdsRequired = 1,
        defaultDurationDays = 15,
        isAdEligible = true
    ),
    CLOUD_ANIMATION(
        displayTitle = "Cloud RGB FX",
        defaultAdsRequired = 1,
        defaultDurationDays = 15,
        isAdEligible = true
    )
}

@Immutable
data class RewardAdUiState(
    val isSdkInitialized: Boolean = false,
    val isAdReady: Boolean = false,
    val isLoadingAd: Boolean = false,
    val isShowingAd: Boolean = false,
    val totalSessionAdsWatched: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class FinalAdAndSecurityManager private constructor(context: Context) {

    private val appContext: Context = context.applicationContext ?: context
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cloudRepo: CloudFirestoreRepository by lazy {
        CloudFirestoreRepository.getInstance(appContext)
    }

    private val _adUiState = MutableStateFlow(RewardAdUiState())
    val adUiState: StateFlow<RewardAdUiState> = _adUiState.asStateFlow()

    @Volatile
    private var loadedRewardedAd: RewardedAd? = null

    @Volatile
    private var isSdkInitializeStarted: Boolean = false

    fun initializeMobileAds() {
        val isAdFree = runCatching { KeyboardMonetizationEngine.getInstance(appContext).hasActiveAdFreeAccess() }.getOrDefault(false)
        if (isAdFree || isRunningInRobolectric() || isSdkInitializeStarted) return
        isSdkInitializeStarted = true
        val initialized = KeyboardMonetizationEngine.initializeMobileAdsOnce(
            context = appContext,
            isVip = false
        ) {
            _adUiState.update { it.copy(isSdkInitialized = true) }
            preloadRewardedAd()
        }
        if (!initialized) {
            isSdkInitializeStarted = false
        }
    }

    fun isOnline(): Boolean {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private var adRetryAttempts = 0
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun preloadRewardedAd(useTestFallback: Boolean = false) {
        val isAdFree = runCatching { KeyboardMonetizationEngine.getInstance(appContext).hasActiveAdFreeAccess() }.getOrDefault(false)
        if (isAdFree || isRunningInRobolectric()) return
        if (!isSdkInitializeStarted) {
            initializeMobileAds()
        }
        if (loadedRewardedAd != null || _adUiState.value.isLoadingAd) return
        if (!isOnline()) {
            _adUiState.update {
                it.copy(
                    isLoadingAd = false,
                    isAdReady = false,
                    errorMessage = null
                )
            }
            return
        }

        _adUiState.update { it.copy(isLoadingAd = true, errorMessage = null) }
        val adRequest = AdRequest.Builder().build()
        val targetUnitId = if (useTestFallback || com.example.BuildConfig.DEBUG) FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID else AdMobIds.REWARDED_AD_UNIT_ID
        runCatching {
            RewardedAd.load(
                appContext,
                targetUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadedRewardedAd = ad
                        adRetryAttempts = 0
                        _adUiState.update {
                            it.copy(
                                isSdkInitialized = true,
                                isLoadingAd = false,
                                isAdReady = true,
                                errorMessage = null
                            )
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        loadedRewardedAd = null
                        Log.w(TAG, "RewardedAd load failed (${loadAdError.code}): ${loadAdError.message}")
                        _adUiState.update {
                            it.copy(
                                isLoadingAd = false,
                                isAdReady = false
                            )
                        }
                        if (!useTestFallback) {
                            preloadRewardedAd(useTestFallback = true)
                        } else if (adRetryAttempts < 3) {
                            adRetryAttempts++
                            mainHandler.postDelayed(
                                { preloadRewardedAd(useTestFallback = false) },
                                adRetryAttempts * 4_000L
                            )
                        }
                    }
                }
            )
        }.onFailure { err ->
            loadedRewardedAd = null
            _adUiState.update {
                it.copy(
                    isLoadingAd = false,
                    isAdReady = false,
                    errorMessage = err.localizedMessage
                )
            }
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        category: FeatureCategory,
        globalConfig: GlobalAdConfig,
        rkId: String,
        appVersion: String,
        onCloudUnlockRecorded: (FeatureUnlockRecord) -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            _adUiState.update {
                it.copy(errorMessage = "Please reopen the app window to watch a rewarded ad.")
            }
            return
        }
        val isAdFree = runCatching { KeyboardMonetizationEngine.getInstance(appContext).hasActiveAdFreeAccess() }.getOrDefault(false)
        if (isAdFree) {
            _adUiState.update {
                it.copy(statusMessage = "Special Access Active • Ad-Free", errorMessage = null)
            }
            return
        }
        if (!globalConfig.adSupportEnabled) {
            _adUiState.update {
                it.copy(statusMessage = "Support ads are currently paused by remote configuration.", errorMessage = null)
            }
            return
        }
        if (!isOnline()) {
            _adUiState.update {
                it.copy(errorMessage = "Internet connection is required to load a rewarded ad.")
            }
            return
        }

        val ad = loadedRewardedAd ?: FinalKeyboardAndAdsFix.consumePreloadedAdOrNull()
        if (ad == null) {
            preloadRewardedAd()
            _adUiState.update {
                it.copy(
                    statusMessage = "Preparing rewarded ad. Tap again in a few seconds.",
                    errorMessage = null
                )
            }
            return
        }

        loadedRewardedAd = null
        _adUiState.update {
            it.copy(
                isAdReady = false,
                isShowingAd = true,
                statusMessage = null,
                errorMessage = null
            )
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _adUiState.update { it.copy(isShowingAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                _adUiState.update { it.copy(isShowingAd = false) }
                preloadRewardedAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "RewardedAd failed to show: ${adError.message}")
                _adUiState.update {
                    it.copy(
                        isShowingAd = false,
                        errorMessage = "Could not display rewarded ad. Loading a fresh ad."
                    )
                }
                preloadRewardedAd()
            }
        }

        runCatching {
            ad.show(activity) {
                recordRewardCompleted(
                    category = category,
                    globalConfig = globalConfig,
                    rkId = rkId,
                    appVersion = appVersion,
                    onCloudUnlockRecorded = onCloudUnlockRecorded
                )
            }
        }.onFailure { err ->
            _adUiState.update {
                it.copy(
                    isShowingAd = false,
                    errorMessage = err.localizedMessage ?: "Failed to launch rewarded ad."
                )
            }
            preloadRewardedAd()
        }
    }

    private fun recordRewardCompleted(
        category: FeatureCategory,
        globalConfig: GlobalAdConfig,
        rkId: String,
        appVersion: String,
        onCloudUnlockRecorded: (FeatureUnlockRecord) -> Unit
    ) {
        _adUiState.update {
            it.copy(
                totalSessionAdsWatched = it.totalSessionAdsWatched + 1,
                statusMessage = "Reward verified! Syncing progress to Cloud Firestore...",
                errorMessage = null
            )
        }

        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        val required = requiredAdsFor(category, globalConfig)
        val durationDays = durationDaysFor(category, globalConfig)

        ioScope.launch {
            val unlockRes = cloudRepo.recordRewardedAdWatch(
                category = category,
                adsRequired = required,
                durationDays = durationDays
            )
            cloudRepo.upsertUserProfile(
                user = currentUser,
                rkId = rkId,
                appVersion = appVersion,
                totalAdsWatchedDelta = 1
            )
            unlockRes.onSuccess { record ->
                _adUiState.update {
                    it.copy(
                        statusMessage = "Support reward synced (${record.adsWatched}/${record.adsRequired} for ${category.displayTitle}).",
                        errorMessage = null
                    )
                }
                onCloudUnlockRecorded(record)
            }.onFailure { err ->
                _adUiState.update {
                    it.copy(
                        errorMessage = resolveFirestoreUserMessage(err, "Reward watched, but cloud sync failed.")
                    )
                }
            }
        }
    }

    fun clearStatusMessages() {
        _adUiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun resetOnSignOut() {
        loadedRewardedAd = null
        cloudRepo.detachAllListeners()
        _adUiState.update {
            it.copy(
                isAdReady = false,
                isShowingAd = false,
                totalSessionAdsWatched = 0,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun requiredAdsFor(category: FeatureCategory, config: GlobalAdConfig): Int {
        return when (category) {
            FeatureCategory.AI_FEATURE -> config.aiFeatureAds
            FeatureCategory.ROMANCE_BENGALI -> config.romanceBengaliAds
            FeatureCategory.TOUCH_EFFECT -> config.touchEffectAds
            FeatureCategory.MARKED_ANIMATION -> config.markedAnimationAds
            else -> category.defaultAdsRequired
        }.coerceIn(1, 20)
    }

    fun durationDaysFor(category: FeatureCategory, config: GlobalAdConfig): Int {
        return when (category) {
            FeatureCategory.AI_FEATURE -> config.aiFeatureDays
            FeatureCategory.ROMANCE_BENGALI -> config.romanceBengaliDays
            FeatureCategory.TOUCH_EFFECT -> config.touchEffectDays
            FeatureCategory.MARKED_ANIMATION -> config.markedAnimationDays
            else -> category.defaultDurationDays
        }.coerceIn(1, 365)
    }

    private fun isRunningInRobolectric(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    companion object {
        private const val TAG = "FinalAdSecurityMgr"

        @Volatile
        private var instance: FinalAdAndSecurityManager? = null

        fun getInstance(context: Context): FinalAdAndSecurityManager {
            val safe = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: FinalAdAndSecurityManager(safe).also { instance = it }
            }
        }
    }
}
