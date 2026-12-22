package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.max

object AdMobConfig {
    const val APP_ID = "ca-app-pub-4131072313382717~3918316167"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
}

enum class KeyboardFeatureType(
    val defaultAds: Int,
    val defaultDays: Int,
    val freeDaysOnInstall: Int = 0,
    val adRequired: Boolean = true
) {
    AI_FEATURE(3, 15, 0, true),
    ROMANCE_BENGALI(3, 15, 0, true),
    TOUCH_EFFECT(1, 15, 0, true),
    MARKED_ANIMATION(1, 15, 3, true),
    THEME(1, 15, 0, true),
    RGB_DESIGN(1, 15, 0, true),
    SOUND_PROFILE(1, 15, 0, true),
    STICKER(0, 0, 0, false),
    EMOJI(0, 0, 0, false),
    CUSTOM_BACKGROUND(0, 0, 0, false)
}

@Immutable
data class RemoteControlConfig(
    val appLocked: Boolean = false,
    val lockMessage: String = "Locked by admin.",
    val lifetimePriceRupees: Int = 299,
    val adsRequiredMap: Map<KeyboardFeatureType, Int> = emptyMap(),
    val daysMap: Map<KeyboardFeatureType, Int> = emptyMap()
) {
    fun adsCountFor(type: KeyboardFeatureType): Int {
        if (!type.adRequired) return 0
        return (adsRequiredMap[type] ?: type.defaultAds).coerceAtLeast(1)
    }

    fun daysFor(type: KeyboardFeatureType): Int {
        if (!type.adRequired) return 0
        return (daysMap[type] ?: type.defaultDays).coerceAtLeast(1)
    }

    fun lifetimePriceText(): String = "Rs_$lifetimePriceRupees"
}

sealed interface EntryState {
    data object EnterDirectly : EntryState
    data class Blocked(val message: String) : EntryState
}

@Immutable
data class ItemLockState(
    val unlocked: Boolean,
    val showAnimation: Boolean,
    val showPreviewBannerOnly: Boolean,
    val adsWatched: Int,
    val adsNeeded: Int,
    val remainingMillis: Long,
    val badgeLabel: String
)

class NoLoginKeyboardManager(context: Context) {

    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val databaseId: String = runCatching {
        appContext.getString(R.string.firestore_database_id)
    }.getOrDefault("(default)")

    private val firestoreDb: FirebaseFirestore? by lazy {
        runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
    }

    @Volatile
    private var loadedRewardedAd: RewardedAd? = null

    @Volatile
    private var loadingAd: Boolean = false

    @Volatile
    private var adsInitialized: Boolean = false

    @Volatile
    var remoteConfig: RemoteControlConfig = loadCachedRemoteConfig()
        private set

    private val _remoteConfigFlow = MutableStateFlow(remoteConfig)
    val remoteConfigFlow: StateFlow<RemoteControlConfig> = _remoteConfigFlow.asStateFlow()

    val deviceId: String by lazy { buildDeviceHash(appContext) }
    val rkId: String by lazy { "RK-${deviceId.take(8).uppercase(Locale.US)}" }

    private fun isRunningInRobolectric(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    fun initializeMobileAds() {
        val isVip = runCatching { KeyboardMonetizationEngine.getInstance(appContext).isUserVip() }.getOrDefault(false)
        if (isVip || isRunningInRobolectric() || adsInitialized) return
        if (KeyboardMonetizationEngine.initializeMobileAdsOnce(appContext, isVip = false)) {
            adsInitialized = true
        }
    }

    private fun ensureInstallTimestampInitialized(now: Long = System.currentTimeMillis()): Long {
        val current = prefs.getLong(KEY_INSTALL_MS, 0L)
        if (current > 0L) return current
        prefs.edit().putLong(KEY_INSTALL_MS, now).apply()
        return now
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

    fun getLanguage(): String = prefs.getString(KEY_LANG, "en") ?: "en"

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANG, lang).apply()
    }

    fun getLifetimePrice(): Int = remoteConfig.lifetimePriceRupees

    fun checkDirectEntry(onResult: (EntryState) -> Unit) {
        val dispatchResult: (EntryState) -> Unit = { state ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                onResult(state)
            } else {
                mainHandler.post { onResult(state) }
            }
        }

        val firstTimeOrCleared = !prefs.getBoolean(KEY_INIT, false)

        if (firstTimeOrCleared && !isOnline()) {
            dispatchResult(EntryState.Blocked("No Internet. Please turn on internet."))
            return
        }

        if (!isOnline()) {
            if (prefs.getBoolean(KEY_TAMPER, false)) {
                dispatchResult(EntryState.Blocked("App verification failed."))
            } else {
                dispatchResult(EntryState.EnterDirectly)
            }
            return
        }

        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val db = firestoreDb
        if (currentUser != null && db != null) {
            checkViaAuthenticatedFirestore(
                db = db,
                uid = currentUser.uid,
                onResult = dispatchResult
            )
            return
        }

        // Unauthenticated direct entry: query RTDB HTTPS endpoints without making unauthenticated Firestore calls.
        networkExecutor.execute {
            runCatching {
                val adminJson = fetchJsonObject("${FirebaseRemoteManager.DATABASE_URL}admin_config.json?shallow=false")
                val deviceJson = fetchJsonObject("${FirebaseRemoteManager.DATABASE_URL}devices/$rkId.json")

                val parsedConfig = parseRtdbConfig(adminJson)
                applyAndCacheRemoteConfig(parsedConfig)

                if (parsedConfig.appLocked) {
                    prefs.edit().putBoolean(KEY_ADMIN_LOCKED, true).apply()
                    dispatchResult(EntryState.Blocked(parsedConfig.lockMessage))
                    return@execute
                } else {
                    prefs.edit().putBoolean(KEY_ADMIN_LOCKED, false).apply()
                }

                val overrides = deviceJson?.optJSONObject("overrides")
                val isBlocked = deviceJson?.optBoolean("isBlocked", false) == true ||
                    deviceJson?.optBoolean("blocked", false) == true ||
                    overrides?.optBoolean("isBlocked", false) == true ||
                    overrides?.optBoolean("blocked", false) == true

                val existingInstall = prefs.getLong(KEY_INSTALL_MS, 0L)
                val now = System.currentTimeMillis()
                val remoteInstall = deviceJson?.optLong("firstInstallTimestamp", 0L) ?: 0L
                val finalInstall = when {
                    existingInstall > 0L -> existingInstall
                    remoteInstall > 0L -> remoteInstall
                    else -> now
                }
                val isFreeDayMarked = deviceJson?.optBoolean("markedAnimFree3d", true) ?: true

                if (!checkAndSaveInstallSig(finalInstall, isFreeDayMarked)) {
                    prefs.edit().putBoolean(KEY_TAMPER, true).apply()
                    dispatchResult(EntryState.Blocked("App integrity error."))
                    return@execute
                }

                prefs.edit()
                    .putBoolean(KEY_INIT, true)
                    .putBoolean(KEY_BLOCKED, isBlocked)
                    .apply()

                if (isBlocked) {
                    dispatchResult(EntryState.Blocked("Your device is blocked by admin."))
                } else {
                    dispatchResult(EntryState.EnterDirectly)
                }
            }.onFailure { err ->
                Log.w(TAG, "Direct entry remote check fallback: ${err.message}")
                if (prefs.getBoolean(KEY_TAMPER, false)) {
                    dispatchResult(EntryState.Blocked("App verification failed."))
                } else if (prefs.getBoolean(KEY_BLOCKED, false)) {
                    dispatchResult(EntryState.Blocked("Your device is blocked by admin."))
                } else {
                    ensureInstallTimestampInitialized()
                    prefs.edit().putBoolean(KEY_INIT, true).apply()
                    dispatchResult(EntryState.EnterDirectly)
                }
            }
        }
    }

    private fun checkViaAuthenticatedFirestore(
        db: FirebaseFirestore,
        uid: String,
        onResult: (EntryState) -> Unit
    ) {
        db.collection("app_control").document("global_config").get()
            .addOnSuccessListener { cfgSnap ->
                val data = cfgSnap.data.orEmpty()
                val parsed = RemoteControlConfig(
                    appLocked = data["appLocked"] as? Boolean ?: false,
                    lockMessage = (data["lockMessage"] as? String)?.takeIf { it.isNotBlank() }
                        ?: "Locked by admin.",
                    lifetimePriceRupees = (data["lifetimePriceRupees"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 299,
                    adsRequiredMap = mapOf(
                        KeyboardFeatureType.AI_FEATURE to ((data["aiFeatureAds"] as? Number)?.toInt() ?: 3),
                        KeyboardFeatureType.ROMANCE_BENGALI to ((data["romanceBengaliAds"] as? Number)?.toInt() ?: 3),
                        KeyboardFeatureType.TOUCH_EFFECT to ((data["touchEffectAds"] as? Number)?.toInt() ?: 1),
                        KeyboardFeatureType.MARKED_ANIMATION to ((data["markedAnimationAds"] as? Number)?.toInt() ?: 1),
                        KeyboardFeatureType.THEME to ((data["themeAds"] as? Number)?.toInt() ?: 1),
                        KeyboardFeatureType.RGB_DESIGN to ((data["rgbDesignAds"] as? Number)?.toInt() ?: 1),
                        KeyboardFeatureType.SOUND_PROFILE to ((data["soundAds"] as? Number)?.toInt() ?: 1)
                    ),
                    daysMap = mapOf(
                        KeyboardFeatureType.AI_FEATURE to ((data["aiFeatureDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.ROMANCE_BENGALI to ((data["romanceBengaliDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.TOUCH_EFFECT to ((data["touchEffectDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.MARKED_ANIMATION to ((data["markedAnimationDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.THEME to ((data["themeDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.RGB_DESIGN to ((data["rgbDesignDays"] as? Number)?.toInt() ?: 15),
                        KeyboardFeatureType.SOUND_PROFILE to ((data["soundDays"] as? Number)?.toInt() ?: 15)
                    )
                )
                applyAndCacheRemoteConfig(parsed)

                if (parsed.appLocked) {
                    prefs.edit().putBoolean(KEY_ADMIN_LOCKED, true).apply()
                    onResult(EntryState.Blocked(parsed.lockMessage))
                    return@addOnSuccessListener
                } else {
                    prefs.edit().putBoolean(KEY_ADMIN_LOCKED, false).apply()
                }

                db.collection("users").document(uid).get()
                    .addOnSuccessListener { doc ->
                        val existingInstall = prefs.getLong(KEY_INSTALL_MS, 0L)
                        val now = System.currentTimeMillis()
                        val serverInstall = doc.getLong("installAt") ?: existingInstall.takeIf { it > 0L } ?: now
                        val isBlocked = doc.getBoolean("blocked") == true
                        val isFreeDayMarked = doc.getBoolean("markedAnimFree3d") ?: true

                        val payload = hashMapOf<String, Any>(
                            "uid" to uid,
                            "rkId" to rkId,
                            "deviceHash" to deviceId,
                            "lastSeenAt" to now,
                            "installAt" to serverInstall,
                            "markedAnimFree3d" to isFreeDayMarked
                        )
                        db.collection("users").document(uid).set(payload, SetOptions.merge())

                        if (!checkAndSaveInstallSig(serverInstall, isFreeDayMarked)) {
                            prefs.edit().putBoolean(KEY_TAMPER, true).apply()
                            onResult(EntryState.Blocked("App integrity error."))
                            return@addOnSuccessListener
                        }

                        prefs.edit()
                            .putBoolean(KEY_INIT, true)
                            .putBoolean(KEY_BLOCKED, isBlocked)
                            .apply()

                        if (isBlocked) {
                            onResult(EntryState.Blocked("Your device is blocked by admin."))
                        } else {
                            onResult(EntryState.EnterDirectly)
                        }
                    }
                    .addOnFailureListener {
                        if (prefs.getBoolean(KEY_TAMPER, false)) {
                            onResult(EntryState.Blocked("App verification failed."))
                        } else {
                            ensureInstallTimestampInitialized()
                            prefs.edit().putBoolean(KEY_INIT, true).apply()
                            onResult(EntryState.EnterDirectly)
                        }
                    }
            }
            .addOnFailureListener {
                if (prefs.getBoolean(KEY_TAMPER, false)) {
                    onResult(EntryState.Blocked("App verification failed."))
                } else {
                    ensureInstallTimestampInitialized()
                    prefs.edit().putBoolean(KEY_INIT, true).apply()
                    onResult(EntryState.EnterDirectly)
                }
            }
    }

    fun getItemState(
        itemId: String,
        type: KeyboardFeatureType,
        isVip: Boolean,
        now: Long = System.currentTimeMillis()
    ): ItemLockState {
        if (!type.adRequired) {
            return ItemLockState(
                unlocked = true,
                showAnimation = true,
                showPreviewBannerOnly = false,
                adsWatched = 0,
                adsNeeded = 0,
                remainingMillis = Long.MAX_VALUE,
                badgeLabel = "FREE"
            )
        }

        if (isVip) {
            return ItemLockState(
                unlocked = true,
                showAnimation = true,
                showPreviewBannerOnly = false,
                adsWatched = 0,
                adsNeeded = 0,
                remainingMillis = Long.MAX_VALUE,
                badgeLabel = "VIP"
            )
        }

        if (type == KeyboardFeatureType.MARKED_ANIMATION) {
            val installMs = ensureInstallTimestampInitialized(now)
            val freeEnd = installMs + TimeUnit.DAYS.toMillis(type.freeDaysOnInstall.toLong())
            if (now < freeEnd) {
                return ItemLockState(
                    unlocked = true,
                    showAnimation = true,
                    showPreviewBannerOnly = false,
                    adsWatched = 0,
                    adsNeeded = remoteConfig.adsCountFor(type),
                    remainingMillis = freeEnd - now,
                    badgeLabel = "FREE_3D"
                )
            }
        }

        val expiry = prefs.getLong(expiryKey(type, itemId), 0L)
        if (expiry > now) {
            return ItemLockState(
                unlocked = true,
                showAnimation = true,
                showPreviewBannerOnly = false,
                adsWatched = 0,
                adsNeeded = remoteConfig.adsCountFor(type),
                remainingMillis = expiry - now,
                badgeLabel = "AD_15D"
            )
        }

        val watched = prefs.getInt(watchKey(type, itemId), 0)
        val needed = remoteConfig.adsCountFor(type)
        val isMarked = type == KeyboardFeatureType.MARKED_ANIMATION

        return ItemLockState(
            unlocked = false,
            showAnimation = !isMarked,
            showPreviewBannerOnly = isMarked,
            adsWatched = watched,
            adsNeeded = needed,
            remainingMillis = 0L,
            badgeLabel = "LOCKED ($watched/$needed)"
        )
    }

    private var adRetryAttempts = 0

    fun preloadAd(
        activity: Activity,
        adUnitId: String = AdMobConfig.REWARDED_AD_UNIT_ID,
        useTestFallback: Boolean = false
    ) {
        val isVip = runCatching { KeyboardMonetizationEngine.getInstance(appContext).isUserVip() }.getOrDefault(false)
        if (isVip || isRunningInRobolectric()) return
        if (!isOnline() || loadingAd || loadedRewardedAd != null) return
        loadingAd = true
        initializeMobileAds()

        val targetUnitId = if (useTestFallback || com.example.BuildConfig.DEBUG) FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID else adUnitId
        mainHandler.post {
            runCatching {
                RewardedAd.load(
                    activity,
                    targetUnitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            loadingAd = false
                            adRetryAttempts = 0
                            loadedRewardedAd = ad
                        }

                        override fun onAdFailedToLoad(err: LoadAdError) {
                            loadingAd = false
                            loadedRewardedAd = null
                            if (!useTestFallback) {
                                preloadAd(activity, adUnitId, useTestFallback = true)
                            } else if (adRetryAttempts < 3) {
                                adRetryAttempts++
                                mainHandler.postDelayed(
                                    { preloadAd(activity, adUnitId, useTestFallback = false) },
                                    adRetryAttempts * 4_000L
                                )
                            }
                        }
                    }
                )
            }.onFailure {
                loadingAd = false
                loadedRewardedAd = null
            }
        }
    }

    fun watchAdForItem(
        activity: Activity,
        itemId: String,
        type: KeyboardFeatureType,
        isVip: Boolean,
        adUnitId: String = AdMobConfig.REWARDED_AD_UNIT_ID,
        onDone: (Boolean, String, ItemLockState) -> Unit
    ) {
        val dispatchDone: (Boolean, String, ItemLockState) -> Unit = { ok, msg, state ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                onDone(ok, msg, state)
            } else {
                mainHandler.post { onDone(ok, msg, state) }
            }
        }

        if (!type.adRequired || isVip) {
            dispatchDone(true, "Already unlocked.", getItemState(itemId, type, isVip))
            return
        }

        if (!isOnline()) {
            dispatchDone(false, "Internet required to watch ad.", getItemState(itemId, type, false))
            return
        }

        val ad = loadedRewardedAd ?: FinalKeyboardAndAdsFix.consumePreloadedAdOrNull()
        if (ad == null) {
            preloadAd(activity, adUnitId)
            dispatchDone(false, "Ad loading... Please tap again in a few seconds.", getItemState(itemId, type, false))
            return
        }

        loadedRewardedAd = null
        mainHandler.post {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadAd(activity, adUnitId)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadAd(activity, adUnitId)
                }
            }

            runCatching {
                ad.show(activity) {
                    val now = System.currentTimeMillis()
                    val needed = remoteConfig.adsCountFor(type)
                    val newWatch = prefs.getInt(watchKey(type, itemId), 0) + 1

                    if (newWatch >= needed) {
                        val days = remoteConfig.daysFor(type)
                        val expiry = max(now, prefs.getLong(expiryKey(type, itemId), 0L)) +
                            TimeUnit.DAYS.toMillis(days.toLong())
                        prefs.edit()
                            .putInt(watchKey(type, itemId), 0)
                            .putLong(expiryKey(type, itemId), expiry)
                            .apply()

                        syncRewardedUnlockIfSignedIn(type)
                        dispatchDone(true, "Unlocked for $days days.", getItemState(itemId, type, false, now))
                    } else {
                        prefs.edit().putInt(watchKey(type, itemId), newWatch).apply()
                        syncRewardedUnlockIfSignedIn(type)
                        dispatchDone(true, "Progress: $newWatch/$needed ads.", getItemState(itemId, type, false, now))
                    }
                }
            }.onFailure { err ->
                dispatchDone(
                    false,
                    err.localizedMessage ?: "Failed to show rewarded ad.",
                    getItemState(itemId, type, false)
                )
                preloadAd(activity, adUnitId)
            }
        }
    }

    private fun syncRewardedUnlockIfSignedIn(type: KeyboardFeatureType) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        val category = when (type) {
            KeyboardFeatureType.AI_FEATURE -> FeatureCategory.AI_FEATURE
            KeyboardFeatureType.ROMANCE_BENGALI -> FeatureCategory.ROMANCE_BENGALI
            KeyboardFeatureType.TOUCH_EFFECT -> FeatureCategory.TOUCH_EFFECT
            KeyboardFeatureType.MARKED_ANIMATION -> FeatureCategory.MARKED_ANIMATION
            KeyboardFeatureType.THEME -> FeatureCategory.THEME_COMBO
            KeyboardFeatureType.RGB_DESIGN -> FeatureCategory.CLOUD_ANIMATION
            else -> FeatureCategory.AI_FEATURE
        }
        val repo = runCatching { CloudFirestoreRepository.getInstance(appContext) }.getOrNull() ?: return
        ioScope.launch {
            runCatching {
                repo.recordRewardedAdWatch(
                    category = category,
                    adsRequired = remoteConfig.adsCountFor(type),
                    durationDays = remoteConfig.daysFor(type)
                )
                repo.upsertUserProfile(
                    user = currentUser,
                    rkId = rkId,
                    appVersion = "1.0",
                    totalAdsWatchedDelta = 1
                )
            }
        }
    }

    private fun fetchJsonObject(urlString: String): JSONObject? {
        val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 4_500
            conn.readTimeout = 4_500
            val code = conn.responseCode
            if (code !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            if (body.isEmpty() || body == "null") null else JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun parseRtdbConfig(json: JSONObject?): RemoteControlConfig {
        if (json == null) return remoteConfig
        val locked = json.optBoolean("appLocked", false)
        val lockMsg = json.optString("lockMessage", "").takeIf { it.isNotBlank() && it != "null" }
            ?: "Locked by admin."
        val vipPrice = json.optInt("vipPrice", json.optInt("lifetimePriceRupees", 299)).coerceAtLeast(1)
        return RemoteControlConfig(
            appLocked = locked,
            lockMessage = lockMsg,
            lifetimePriceRupees = vipPrice,
            adsRequiredMap = mapOf(
                KeyboardFeatureType.AI_FEATURE to json.optInt("aiFeatureAds", 3).coerceAtLeast(1),
                KeyboardFeatureType.ROMANCE_BENGALI to json.optInt("romanceBengaliAds", 3).coerceAtLeast(1),
                KeyboardFeatureType.TOUCH_EFFECT to json.optInt("touchEffectAds", 1).coerceAtLeast(1),
                KeyboardFeatureType.MARKED_ANIMATION to json.optInt("markedAnimationAds", 1).coerceAtLeast(1),
                KeyboardFeatureType.THEME to json.optInt("themeAds", 1).coerceAtLeast(1),
                KeyboardFeatureType.RGB_DESIGN to json.optInt("rgbDesignAds", 1).coerceAtLeast(1),
                KeyboardFeatureType.SOUND_PROFILE to json.optInt("soundAds", 1).coerceAtLeast(1)
            ),
            daysMap = mapOf(
                KeyboardFeatureType.AI_FEATURE to json.optInt("aiFeatureDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.ROMANCE_BENGALI to json.optInt("romanceBengaliDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.TOUCH_EFFECT to json.optInt("touchEffectDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.MARKED_ANIMATION to json.optInt("markedAnimationDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.THEME to json.optInt("themeDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.RGB_DESIGN to json.optInt("rgbDesignDays", 15).coerceAtLeast(1),
                KeyboardFeatureType.SOUND_PROFILE to json.optInt("soundDays", 15).coerceAtLeast(1)
            )
        )
    }

    private fun applyAndCacheRemoteConfig(config: RemoteControlConfig) {
        remoteConfig = config
        _remoteConfigFlow.value = config
        prefs.edit()
            .putBoolean(KEY_ADMIN_LOCKED, config.appLocked)
            .putString(KEY_ADMIN_LOCK_MSG, config.lockMessage)
            .putInt(KEY_LIFETIME_PRICE_RS, config.lifetimePriceRupees)
            .apply()
    }

    private fun loadCachedRemoteConfig(): RemoteControlConfig {
        return RemoteControlConfig(
            appLocked = prefs.getBoolean(KEY_ADMIN_LOCKED, false),
            lockMessage = prefs.getString(KEY_ADMIN_LOCK_MSG, "Locked by admin.") ?: "Locked by admin.",
            lifetimePriceRupees = prefs.getInt(KEY_LIFETIME_PRICE_RS, 299).coerceAtLeast(1)
        )
    }

    private fun checkAndSaveInstallSig(installMs: Long, isFreeDayMarked: Boolean): Boolean {
        val sig = makeSig("$deviceId|$installMs|$isFreeDayMarked")
        val old = prefs.getString(KEY_SIG, null)
        if (old != null && old != sig && prefs.getLong(KEY_INSTALL_MS, 0L) != installMs) {
            return false
        }
        prefs.edit()
            .putLong(KEY_INSTALL_MS, installMs)
            .putString(KEY_SIG, sig)
            .apply()
        return true
    }

    private fun makeSig(raw: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest("$raw|RAKIB_PRO_KEY_V1".toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    private fun watchKey(type: KeyboardFeatureType, id: String) = "w_${type.name}_$id"

    private fun expiryKey(type: KeyboardFeatureType, id: String) = "e_${type.name}_$id"

    @SuppressLint("HardwareIds")
    private fun buildDeviceHash(ctx: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "fallback_device_id" }
        return MessageDigest.getInstance("SHA-256")
            .digest(androidId.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "NoLoginKeyboardMgr"
        private const val PREFS_NAME = "nologin_kbd_state"
        private const val KEY_INIT = "k_init"
        private const val KEY_TAMPER = "k_tamper"
        private const val KEY_BLOCKED = "k_blocked"
        private const val KEY_INSTALL_MS = "k_install_ms"
        private const val KEY_SIG = "k_sig"
        private const val KEY_LANG = "k_lang"
        private const val KEY_ADMIN_LOCKED = "k_admin_locked"
        private const val KEY_ADMIN_LOCK_MSG = "k_admin_lock_msg"
        private const val KEY_LIFETIME_PRICE_RS = "k_lifetime_price_rs"

        @Volatile
        private var instance: NoLoginKeyboardManager? = null

        fun getInstance(context: Context): NoLoginKeyboardManager {
            val safe = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: NoLoginKeyboardManager(safe).also { instance = it }
            }
        }
    }
}
