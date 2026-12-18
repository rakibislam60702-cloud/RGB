package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.model.LanguageCatalog
import com.example.model.RgbEffect
import com.example.model.SwitchSoundProfile
import com.example.model.TouchTypingEffect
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

object AdMobProductionIds {
    const val APP_ID = "ca-app-pub-4131072313382717~3918316167"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
}

enum class SectionCategory(
    val defaultAdsRequired: Int,
    val defaultUnlockDays: Int,
    val initialFreeDays: Int = 0,
    val requiresAd: Boolean = true
) {
    AI_FEATURE(defaultAdsRequired = 3, defaultUnlockDays = 15, requiresAd = true),
    ROMANCE_BENGALI(defaultAdsRequired = 3, defaultUnlockDays = 15, requiresAd = true),
    TOUCH_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, requiresAd = true),
    TRIAL_TOUCH_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, initialFreeDays = 3, requiresAd = true),
    THEME(defaultAdsRequired = 1, defaultUnlockDays = 15, requiresAd = true),
    RGB_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, requiresAd = true),
    SOUND_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, requiresAd = true),
    STICKER(defaultAdsRequired = 0, defaultUnlockDays = 0, requiresAd = false),
    EMOJI(defaultAdsRequired = 0, defaultUnlockDays = 0, requiresAd = false),
    CUSTOM_BACKGROUND(defaultAdsRequired = 0, defaultUnlockDays = 0, requiresAd = false)
}

object MonetizationKeys {
    const val AI_HUB_ITEM_ID = "ai_hub"
    const val BANGLISH_ITEM_ID = LanguageCatalog.BANGLISH_ID

    fun touchEffectCategory(fx: TouchTypingEffect): SectionCategory = when {
        fx.isSpecialEffect -> SectionCategory.CUSTOM_BACKGROUND
        fx == TouchTypingEffect.TOUCH_SHOCKWAVE_RING -> SectionCategory.TRIAL_TOUCH_EFFECT
        else -> SectionCategory.TOUCH_EFFECT
    }

    fun touchEffectKey(fx: TouchTypingEffect): String = fx.id
    fun studioThemeKey(themeId: Int): String = "kb_theme_$themeId"
    fun comboThemeKey(comboId: String): String = comboId
    fun bannerPresetKey(presetId: String): String = presetId
    fun bannerPresetCategory(presetId: String): SectionCategory = SectionCategory.CUSTOM_BACKGROUND
    fun rgbEffectKey(effect: RgbEffect): String = effect.id
    fun cloudAnimKey(animId: String): String = animId
    fun soundProfileKey(profile: SwitchSoundProfile): String = profile.name
}

@Immutable
data class FirebaseAppRules(
    val appLocked: Boolean = false,
    val lockMessage: String = "App is locked by admin.",
    val strikePriceInr: Int = 1999,
    val offerPriceInr: Int = 199,
    val adsPerCategory: Map<String, Int> = mapOf(
        SectionCategory.AI_FEATURE.name to 3,
        SectionCategory.ROMANCE_BENGALI.name to 3,
        SectionCategory.TOUCH_EFFECT.name to 1,
        SectionCategory.TRIAL_TOUCH_EFFECT.name to 1,
        SectionCategory.THEME.name to 1,
        SectionCategory.RGB_EFFECT.name to 1,
        SectionCategory.SOUND_EFFECT.name to 1
    ),
    val daysPerCategory: Map<String, Int> = mapOf(
        SectionCategory.AI_FEATURE.name to 15,
        SectionCategory.ROMANCE_BENGALI.name to 15,
        SectionCategory.TOUCH_EFFECT.name to 15,
        SectionCategory.TRIAL_TOUCH_EFFECT.name to 15,
        SectionCategory.THEME.name to 15,
        SectionCategory.RGB_EFFECT.name to 15,
        SectionCategory.SOUND_EFFECT.name to 15
    )
) {
    fun formattedStrikePrice(): String = "Rs$strikePriceInr"

    fun formattedOfferPrice(): String = "Rs$offerPriceInr"

    fun requiredAds(category: SectionCategory): Int =
        if (!category.requiresAd) 0 else max(1, adsPerCategory[category.name] ?: category.defaultAdsRequired)

    fun unlockDays(category: SectionCategory): Int =
        if (!category.requiresAd) 0 else max(1, daysPerCategory[category.name] ?: category.defaultUnlockDays)
}

sealed class StartupStatus {
    data object Ready : StartupStatus()
    data class Blocked(val reason: String) : StartupStatus()
}

@Immutable
data class ItemClaimState(
    val isUnlocked: Boolean,
    val isSelected: Boolean,
    val showLiveAnimation: Boolean,
    val showPreviewBannerOnly: Boolean,
    val watchedAds: Int,
    val requiredAds: Int,
    val durationDays: Int,
    val remainingMillis: Long,
    val actionButtonText: String,
    val statusChipText: String
)

class KeyboardMonetizationEngine(
    context: Context,
    private val injectedFirestore: FirebaseFirestore? = null
) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val databaseId: String = runCatching {
        appContext.getString(R.string.firestore_database_id)
    }.getOrDefault("(default)")

    private val firestore: FirebaseFirestore? by lazy {
        injectedFirestore ?: runCatching {
            FirebaseFirestore.getInstance(databaseId)
        }.getOrNull()
    }

    @Volatile
    private var rules = loadCachedRules()

    private val _rulesFlow = MutableStateFlow(rules)
    val rulesFlow: StateFlow<FirebaseAppRules> = _rulesFlow.asStateFlow()

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var isLoadingAd = false

    @Volatile
    private var adsInitialized = false

    val deviceId: String by lazy { resolveDeviceId() }

    @SuppressLint("HardwareIds")
    private fun resolveDeviceId(): String {
        val raw = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "fallback_device" }
        return sha256(raw)
    }

    val rkId: String by lazy {
        "RK-${deviceId.take(8).uppercase(Locale.US)}"
    }

    init {
        if (!prefs.contains(KEY_LANG)) {
            prefs.edit().putString(KEY_LANG, "en").apply()
        }
        if (!prefs.contains(KEY_FIRST_OPEN)) {
            prefs.edit().putLong(KEY_FIRST_OPEN, System.currentTimeMillis()).apply()
        }
        clearUnverifiedCachedVipFlag()
    }

    private fun isRunningInRobolectric(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    fun initializeMobileAds() {
        if (isRunningInRobolectric() || adsInitialized) return
        adsInitialized = true
        runCatching {
            MobileAds.initialize(appContext) {}
        }.onFailure { err ->
            adsInitialized = false
            Log.w(TAG, "MobileAds initialize deferred: ${err.message}")
        }
    }

    fun isNetworkConnected(): Boolean {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    fun getSelectedLanguage(): String = prefs.getString(KEY_LANG, "en") ?: "en"

    fun setSelectedLanguage(code: String) {
        prefs.edit().putString(KEY_LANG, code).apply()
    }

    fun isWithinInitialThreeDayTrial(now: Long = System.currentTimeMillis()): Boolean {
        val firstOpen = prefs.getLong(KEY_FIRST_OPEN, 0L)
        if (firstOpen <= 0L) return true
        return now < (firstOpen + TimeUnit.DAYS.toMillis(3L))
    }

    fun clearUnverifiedCachedVipFlag() {
        if (!prefs.getBoolean(KEY_VIP_RESET_V2, false)) {
            prefs.edit()
                .remove(KEY_VIP_VERIFIED)
                .remove(KEY_VIP_SOURCE)
                .putBoolean(KEY_VIP_RESET_V2, true)
                .apply()
            return
        }
        val source = prefs.getString(KEY_VIP_SOURCE, null)
        if (prefs.getBoolean(KEY_VIP_VERIFIED, false) &&
            source != VIP_SOURCE_FIREBASE &&
            source != VIP_SOURCE_PURCHASE
        ) {
            prefs.edit().remove(KEY_VIP_VERIFIED).apply()
        }
    }

    fun isUserVip(): Boolean {
        val source = prefs.getString(KEY_VIP_SOURCE, null)
        return prefs.getBoolean(KEY_VIP_VERIFIED, false) &&
            (source == VIP_SOURCE_FIREBASE || source == VIP_SOURCE_PURCHASE)
    }

    fun setUserVipVerified(vip: Boolean, source: String = VIP_SOURCE_PURCHASE) {
        prefs.edit().apply {
            putBoolean(KEY_VIP_VERIFIED, vip)
            if (vip) putString(KEY_VIP_SOURCE, source) else remove(KEY_VIP_SOURCE)
        }.apply()
        val email = runCatching { FirebaseAuth.getInstance().currentUser?.email.orEmpty() }.getOrDefault("")
        if (email.isNotBlank()) {
            FinalProductionKeyboardSuite.syncVerifiedVipAcrossDevices(
                context = appContext,
                googleEmail = email,
                rkId = rkId,
                hasLocalVerifiedVip = vip
            )
        }
    }

    fun getCurrentRules(): FirebaseAppRules = rules

    fun initializeAppSession(onComplete: (StartupStatus, FirebaseAppRules, Boolean) -> Unit) {
        val dispatch: (StartupStatus, FirebaseAppRules, Boolean) -> Unit = { status, appRules, isVip ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                onComplete(status, appRules, isVip)
            } else {
                mainHandler.post { onComplete(status, appRules, isVip) }
            }
        }

        val isFreshOrCleared = !prefs.getBoolean(KEY_INITIALIZED, false)
        if (isFreshOrCleared && !isNetworkConnected()) {
            dispatch(StartupStatus.Blocked("No Internet. Please turn on internet."), rules, false)
            return
        }
        if (!isNetworkConnected()) {
            if (prefs.getBoolean(KEY_TAMPERED, false)) {
                dispatch(StartupStatus.Blocked("Security check failed. App access denied."), rules, false)
                return
            }
            dispatch(StartupStatus.Ready, rules, isUserVip())
            return
        }

        val now = System.currentTimeMillis()
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val db = firestore

        if (currentUser != null && db != null) {
            verifyViaAuthenticatedFirestore(
                db = db,
                uid = currentUser.uid,
                now = now,
                isFreshOrCleared = isFreshOrCleared,
                onComplete = dispatch
            )
            return
        }

        // Direct login-free startup: query RTDB endpoints instead of unauthenticated Firestore reads
        // so strict Zero-Trust Firestore rules are never violated.
        networkExecutor.execute {
            runCatching {
                val adminJson = fetchJsonObject("${FirebaseRemoteManager.DATABASE_URL}admin_config.json?shallow=false")
                val deviceJson = fetchJsonObject("${FirebaseRemoteManager.DATABASE_URL}devices/$rkId.json")

                val parsedRules = parseRulesFromRtdb(adminJson)
                updateAndCacheRules(parsedRules)

                if (parsedRules.appLocked) {
                    dispatch(StartupStatus.Blocked(parsedRules.lockMessage), parsedRules, false)
                    return@execute
                }

                val overrides = deviceJson?.optJSONObject("overrides")
                val isBlocked = deviceJson?.optBoolean("isBlocked", false) == true ||
                    deviceJson?.optBoolean("blocked", false) == true ||
                    overrides?.optBoolean("isBlocked", false) == true ||
                    overrides?.optBoolean("blocked", false) == true

                if (isBlocked) {
                    dispatch(StartupStatus.Blocked("Access denied for this device."), parsedRules, false)
                    return@execute
                }

                val remoteFreeVip = overrides?.optBoolean("adminFreeVip", false) == true ||
                    overrides?.optBoolean("adminAllFree", false) == true
                val localPurchaseVip = prefs.getBoolean(KEY_VIP_VERIFIED, false) &&
                    prefs.getString(KEY_VIP_SOURCE, null) == VIP_SOURCE_PURCHASE
                val finalVip = remoteFreeVip || localPurchaseVip
                val nextVipSource = when {
                    remoteFreeVip -> VIP_SOURCE_FIREBASE
                    localPurchaseVip -> VIP_SOURCE_PURCHASE
                    else -> null
                }

                val remoteFirstOpen = deviceJson?.optLong("firstInstallTimestamp", 0L)?.takeIf { it > 0L } ?: now
                val localFirstOpen = prefs.getLong(KEY_FIRST_OPEN, 0L)
                val effectiveFirstOpen = localFirstOpen.takeIf { it > 0L } ?: remoteFirstOpen
                val expectedSig = computeSignature(deviceId, effectiveFirstOpen)
                val savedSig = prefs.getString(KEY_SIGNATURE, null)
                val tampered = (!isFreshOrCleared && savedSig != null && savedSig != expectedSig) ||
                    (localFirstOpen != 0L && localFirstOpen > now + 60_000L)

                if (tampered) {
                    prefs.edit().putBoolean(KEY_TAMPERED, true).apply()
                    dispatch(StartupStatus.Blocked("Tamper detected. Security check failed."), parsedRules, false)
                    return@execute
                }

                prefs.edit().apply {
                    putBoolean(KEY_INITIALIZED, true)
                    putBoolean(KEY_TAMPERED, false)
                    putLong(KEY_FIRST_OPEN, effectiveFirstOpen)
                    putString(KEY_SIGNATURE, expectedSig)
                    putBoolean(KEY_VIP_VERIFIED, finalVip)
                    if (nextVipSource != null) {
                        putString(KEY_VIP_SOURCE, nextVipSource)
                    } else {
                        remove(KEY_VIP_SOURCE)
                    }
                }.apply()

                dispatch(StartupStatus.Ready, parsedRules, finalVip)
            }.onFailure { err ->
                Log.w(TAG, "Direct startup remote verification fallback: ${err.message}")
                if (prefs.getBoolean(KEY_TAMPERED, false)) {
                    dispatch(StartupStatus.Blocked("Security check failed. App access denied."), rules, false)
                } else {
                    if (!prefs.contains(KEY_FIRST_OPEN)) {
                        val sig = computeSignature(deviceId, now)
                        prefs.edit()
                            .putBoolean(KEY_INITIALIZED, true)
                            .putLong(KEY_FIRST_OPEN, now)
                            .putString(KEY_SIGNATURE, sig)
                            .apply()
                    }
                    dispatch(StartupStatus.Ready, rules, isUserVip())
                }
            }
        }
    }

    private fun verifyViaAuthenticatedFirestore(
        db: FirebaseFirestore,
        uid: String,
        now: Long,
        isFreshOrCleared: Boolean,
        onComplete: (StartupStatus, FirebaseAppRules, Boolean) -> Unit
    ) {
        db.collection("app_control").document("global_config")
            .get()
            .addOnSuccessListener { doc ->
                val locked = doc.getBoolean("app_locked") ?: doc.getBoolean("appLocked") ?: false
                val lockMsg = doc.getString("lock_message") ?: doc.getString("lockMessage")
                    ?: "App is locked by admin."
                val strike = (doc.getLong("strike_price_inr") ?: 1999L).toInt()
                val offer = (doc.getLong("lifetime_price_inr") ?: doc.getLong("lifetimePriceRupees") ?: 199L).toInt()

                @Suppress("UNCHECKED_CAST")
                val remoteAds = (doc.get("ad_counts") as? Map<String, Any>)
                    ?.mapNotNull { (k, v) -> (v as? Number)?.toInt()?.let { k to it } }?.toMap()
                    ?: rules.adsPerCategory

                @Suppress("UNCHECKED_CAST")
                val remoteDays = (doc.get("duration_days") as? Map<String, Any>)
                    ?.mapNotNull { (k, v) -> (v as? Number)?.toInt()?.let { k to it } }?.toMap()
                    ?: rules.daysPerCategory

                val updated = FirebaseAppRules(
                    appLocked = locked,
                    lockMessage = lockMsg,
                    strikePriceInr = max(offer + 1, strike),
                    offerPriceInr = max(1, offer),
                    adsPerCategory = remoteAds,
                    daysPerCategory = remoteDays
                )
                updateAndCacheRules(updated)

                if (updated.appLocked) {
                    onComplete(StartupStatus.Blocked(updated.lockMessage), updated, false)
                    return@addOnSuccessListener
                }
                verifyAuthenticatedUserDoc(db, uid, now, isFreshOrCleared, onComplete)
            }
            .addOnFailureListener {
                if (isFreshOrCleared) {
                    onComplete(StartupStatus.Blocked("No Internet. Please turn on internet."), rules, false)
                } else {
                    onComplete(StartupStatus.Ready, rules, isUserVip())
                }
            }
    }

    private fun verifyAuthenticatedUserDoc(
        db: FirebaseFirestore,
        uid: String,
        now: Long,
        isFreshOrCleared: Boolean,
        onComplete: (StartupStatus, FirebaseAppRules, Boolean) -> Unit
    ) {
        val userDoc = db.collection("users").document(uid)
        userDoc.get()
            .addOnSuccessListener { snap ->
                if (snap.getBoolean("blocked") == true) {
                    onComplete(StartupStatus.Blocked("Access denied for this device."), rules, false)
                    return@addOnSuccessListener
                }

                val remoteFreeVip = snap.getBoolean("free_vip") ?: false
                val remoteTxn = snap.getString("vip_txn_id").orEmpty()
                val remotePaidVip = (snap.getBoolean("is_vip") == true) && remoteTxn.isNotBlank()
                val localPurchaseVip = prefs.getBoolean(KEY_VIP_VERIFIED, false) &&
                    prefs.getString(KEY_VIP_SOURCE, null) == VIP_SOURCE_PURCHASE
                val finalVip = remoteFreeVip || remotePaidVip || localPurchaseVip
                val nextVipSource = when {
                    remoteFreeVip || remotePaidVip -> VIP_SOURCE_FIREBASE
                    localPurchaseVip -> VIP_SOURCE_PURCHASE
                    else -> null
                }

                val firstOpen = snap.getLong("first_open_ms") ?: now
                val localFirstOpen = prefs.getLong(KEY_FIRST_OPEN, 0L)
                val expectedSig = computeSignature(deviceId, firstOpen)
                val savedSig = prefs.getString(KEY_SIGNATURE, null)
                val tampered = (!isFreshOrCleared && savedSig != null && savedSig != expectedSig) ||
                    (localFirstOpen != 0L && localFirstOpen > now + 60_000L)

                if (tampered) {
                    prefs.edit().putBoolean(KEY_TAMPERED, true).apply()
                    onComplete(StartupStatus.Blocked("Tamper detected. Firebase check failed."), rules, false)
                    return@addOnSuccessListener
                }

                val eventName = when {
                    !snap.exists() -> "fresh_install"
                    isFreshOrCleared -> "reinstall_or_clear_data"
                    else -> "app_open"
                }
                val lang = prefs.getString(KEY_LANG, "en") ?: "en"

                userDoc.set(
                    hashMapOf<String, Any>(
                        "uid" to uid,
                        "rkId" to rkId,
                        "device_id" to deviceId,
                        "first_open_ms" to firstOpen,
                        "last_open_ms" to now,
                        "last_event" to eventName,
                        "selected_language" to lang,
                        "is_vip" to (remotePaidVip || localPurchaseVip),
                        "free_vip" to remoteFreeVip
                    ),
                    SetOptions.merge()
                )

                prefs.edit().apply {
                    putBoolean(KEY_INITIALIZED, true)
                    putBoolean(KEY_TAMPERED, false)
                    putLong(KEY_FIRST_OPEN, firstOpen)
                    putString(KEY_SIGNATURE, expectedSig)
                    putBoolean(KEY_VIP_VERIFIED, finalVip)
                    if (nextVipSource != null) {
                        putString(KEY_VIP_SOURCE, nextVipSource)
                    } else {
                        remove(KEY_VIP_SOURCE)
                    }
                    putString(KEY_LANG, lang)
                }.apply()

                onComplete(StartupStatus.Ready, rules, finalVip)
            }
            .addOnFailureListener {
                onComplete(StartupStatus.Blocked("Firebase verification failed. Please retry."), rules, false)
            }
    }

    fun getItemClaimState(
        uniqueItemId: String,
        category: SectionCategory,
        isSelected: Boolean,
        isVip: Boolean = isUserVip(),
        now: Long = System.currentTimeMillis()
    ): ItemClaimState {
        if (!category.requiresAd) {
            return ItemClaimState(
                isUnlocked = true,
                isSelected = isSelected,
                showLiveAnimation = true,
                showPreviewBannerOnly = false,
                watchedAds = 0,
                requiredAds = 0,
                durationDays = 0,
                remainingMillis = Long.MAX_VALUE,
                actionButtonText = if (isSelected) "Active ✓" else "Apply",
                statusChipText = "Free"
            )
        }
        if (isVip) {
            return ItemClaimState(
                isUnlocked = true,
                isSelected = isSelected,
                showLiveAnimation = true,
                showPreviewBannerOnly = false,
                watchedAds = 0,
                requiredAds = 0,
                durationDays = 0,
                remainingMillis = Long.MAX_VALUE,
                actionButtonText = if (isSelected) "Active ✓" else "Apply",
                statusChipText = "VIP"
            )
        }
        val unlockUntil = prefs.getLong("item_until_$uniqueItemId", 0L)
        if (unlockUntil > now) {
            val rem = unlockUntil - now
            return ItemClaimState(
                isUnlocked = true,
                isSelected = isSelected,
                showLiveAnimation = true,
                showPreviewBannerOnly = false,
                watchedAds = 0,
                requiredAds = rules.requiredAds(category),
                durationDays = rules.unlockDays(category),
                remainingMillis = rem,
                actionButtonText = if (isSelected) "Active ✓" else "Apply",
                statusChipText = formatCountdown(rem)
            )
        }
        if (category.initialFreeDays > 0 && !prefs.getBoolean("trial_expired_$uniqueItemId", false)) {
            val firstOpen = prefs.getLong(KEY_FIRST_OPEN, now)
            val trialEnd = firstOpen + TimeUnit.DAYS.toMillis(category.initialFreeDays.toLong())
            if (now < trialEnd) {
                val rem = trialEnd - now
                return ItemClaimState(
                    isUnlocked = true,
                    isSelected = isSelected,
                    showLiveAnimation = true,
                    showPreviewBannerOnly = false,
                    watchedAds = 0,
                    requiredAds = rules.requiredAds(category),
                    durationDays = rules.unlockDays(category),
                    remainingMillis = rem,
                    actionButtonText = if (isSelected) "Active ✓" else "Apply",
                    statusChipText = "3d Free • ${formatCountdown(rem)}"
                )
            } else {
                prefs.edit().putBoolean("trial_expired_$uniqueItemId", true).apply()
            }
        }

        val totalAds = rules.requiredAds(category)
        val watched = prefs.getInt("item_ads_$uniqueItemId", 0).coerceIn(0, totalAds)
        val days = rules.unlockDays(category)
        val btnLabel = if (totalAds == 1) "Watch 1 Ad (${days}d)" else "Watch Ad $watched/$totalAds (${days}d)"
        val chipLabel = if (totalAds == 1) "1 Ad • ${days}d" else "$watched/$totalAds Ads • ${days}d"

        return ItemClaimState(
            isUnlocked = false,
            isSelected = false,
            showLiveAnimation = false,
            showPreviewBannerOnly = category == SectionCategory.TRIAL_TOUCH_EFFECT,
            watchedAds = watched,
            requiredAds = totalAds,
            durationDays = days,
            remainingMillis = 0L,
            actionButtonText = btnLabel,
            statusChipText = chipLabel
        )
    }

    fun isSectionItemUnlocked(
        uniqueItemId: String,
        category: SectionCategory,
        isVip: Boolean = isUserVip(),
        now: Long = System.currentTimeMillis()
    ): Boolean {
        return getItemClaimState(
            uniqueItemId = uniqueItemId,
            category = category,
            isSelected = false,
            isVip = isVip,
            now = now
        ).isUnlocked
    }

    private var adRetryAttempts = 0

    fun preloadRewardedAd(
        activity: Activity,
        adUnitId: String = AdMobProductionIds.REWARDED_AD_UNIT_ID,
        useTestFallback: Boolean = false
    ) {
        if (isRunningInRobolectric()) return
        FinalKeyboardAndAdsFix.initAndPreloadAds(activity.applicationContext)
        FinalProductionKeyboardSuite.preloadRewardedAd(activity.applicationContext)
        if (!isNetworkConnected() || isLoadingAd || rewardedAd != null) return
        isLoadingAd = true
        initializeMobileAds()

        val targetUnitId = if (useTestFallback) FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID else adUnitId
        mainHandler.post {
            runCatching {
                RewardedAd.load(
                    activity.applicationContext,
                    targetUnitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            rewardedAd = ad
                            adRetryAttempts = 0
                            isLoadingAd = false
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            rewardedAd = null
                            isLoadingAd = false
                            if (!useTestFallback) {
                                preloadRewardedAd(activity, adUnitId, useTestFallback = true)
                            } else if (adRetryAttempts < 3) {
                                adRetryAttempts++
                                val delayMs = adRetryAttempts * 4_000L
                                mainHandler.postDelayed(
                                    { preloadRewardedAd(activity, adUnitId, useTestFallback = false) },
                                    delayMs
                                )
                            }
                        }
                    }
                )
            }.onFailure {
                rewardedAd = null
                isLoadingAd = false
            }
        }
    }

    fun claimItemWithAd(
        activity: Activity,
        uniqueItemId: String,
        category: SectionCategory,
        isVip: Boolean = isUserVip(),
        adUnitId: String = AdMobProductionIds.REWARDED_AD_UNIT_ID,
        onResult: (unlocked: Boolean, feedbackMessage: String) -> Unit
    ) {
        val dispatchResult: (Boolean, String) -> Unit = { ok, msg ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                onResult(ok, msg)
            } else {
                mainHandler.post { onResult(ok, msg) }
            }
        }

        if (!FinalKeyboardAndAdsFix.shouldShowAdForItem(category, isVip)) {
            dispatchResult(true, "Unlocked")
            return
        }
        val ad = rewardedAd
            ?: FinalKeyboardAndAdsFix.consumePreloadedAdOrNull()
            ?: FinalProductionKeyboardSuite.consumeCachedRewardedAdOrNull()
            ?: FullAndFinalKeyboardEngine.consumeCachedRewardedAdOrNull()
        if (ad == null) {
            preloadRewardedAd(activity, adUnitId)
            dispatchResult(false, "Ad is loading, tap again...")
            return
        }

        var rewardEarned = false
        rewardedAd = null
        mainHandler.post {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewardedAd(activity, adUnitId)
                    if (!rewardEarned) {
                        dispatchResult(false, "Watch the full ad to claim.")
                        return
                    }
                    val needed = rules.requiredAds(category)
                    val updatedCount = prefs.getInt("item_ads_$uniqueItemId", 0) + 1
                    if (updatedCount >= needed) {
                        val days = rules.unlockDays(category)
                        val expiry = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.toLong())
                        prefs.edit()
                            .putInt("item_ads_$uniqueItemId", 0)
                            .putBoolean("trial_expired_$uniqueItemId", true)
                            .putLong("item_until_$uniqueItemId", expiry)
                            .apply()
                        syncClaimToCloudIfSignedIn(category)
                        if (category == SectionCategory.TOUCH_EFFECT || category == SectionCategory.TRIAL_TOUCH_EFFECT) {
                            FinalProductionKeyboardSuite.onTouchResponseAdEarned(appContext) {}
                            FullAndFinalKeyboardEngine.grantFreeBannerFromTouchAd(appContext) {}
                            dispatchResult(true, "Claimed for $days days! +1 Free Banner unlocked.")
                        } else {
                            dispatchResult(true, "Claimed for $days days!")
                        }
                    } else {
                        prefs.edit().putInt("item_ads_$uniqueItemId", updatedCount).apply()
                        syncClaimToCloudIfSignedIn(category)
                        dispatchResult(false, "Ad $updatedCount/$needed complete. Watch ${needed - updatedCount} more.")
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadRewardedAd(activity, adUnitId)
                    dispatchResult(false, error.message ?: "Unable to play ad")
                }
            }

            runCatching {
                ad.show(activity) { _ -> rewardEarned = true }
            }.onFailure { err ->
                dispatchResult(false, err.localizedMessage ?: "Unable to play ad")
                preloadRewardedAd(activity, adUnitId)
            }
        }
    }

    private fun syncClaimToCloudIfSignedIn(category: SectionCategory) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        val featureCategory = when (category) {
            SectionCategory.AI_FEATURE -> FeatureCategory.AI_FEATURE
            SectionCategory.ROMANCE_BENGALI -> FeatureCategory.ROMANCE_BENGALI
            SectionCategory.TOUCH_EFFECT -> FeatureCategory.TOUCH_EFFECT
            SectionCategory.TRIAL_TOUCH_EFFECT -> FeatureCategory.MARKED_ANIMATION
            SectionCategory.THEME -> FeatureCategory.THEME_COMBO
            SectionCategory.RGB_EFFECT -> FeatureCategory.CLOUD_ANIMATION
            SectionCategory.SOUND_EFFECT -> FeatureCategory.TOUCH_EFFECT
            else -> FeatureCategory.AI_FEATURE
        }
        val repo = runCatching { CloudFirestoreRepository.getInstance(appContext) }.getOrNull() ?: return
        ioScope.launch {
            runCatching {
                repo.recordRewardedAdWatch(
                    category = featureCategory,
                    adsRequired = rules.requiredAds(category),
                    durationDays = rules.unlockDays(category)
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

    private fun parseRulesFromRtdb(json: JSONObject?): FirebaseAppRules {
        if (json == null) return rules
        val locked = json.optBoolean("app_locked", json.optBoolean("appLocked", false))
        val lockMsg = json.optString("lock_message", "")
            .ifBlank { json.optString("lockMessage", "") }
            .takeIf { it.isNotBlank() && it != "null" }
            ?: "App is locked by admin."
        val offer = json.optInt("lifetime_price_inr", json.optInt("vipPrice", 199)).coerceAtLeast(1)
        val strike = json.optInt("strike_price_inr", 1999).coerceAtLeast(offer + 1)
        return rules.copy(
            appLocked = locked,
            lockMessage = lockMsg,
            strikePriceInr = strike,
            offerPriceInr = offer
        )
    }

    private fun updateAndCacheRules(updated: FirebaseAppRules) {
        rules = updated
        _rulesFlow.value = updated
        prefs.edit()
            .putBoolean(KEY_LOCKED, updated.appLocked)
            .putString(KEY_LOCK_MSG, updated.lockMessage)
            .putInt(KEY_STRIKE_INR, updated.strikePriceInr)
            .putInt(KEY_OFFER_INR, updated.offerPriceInr)
            .apply()
    }

    private fun loadCachedRules(): FirebaseAppRules {
        val offer = prefs.getInt(KEY_OFFER_INR, 199).coerceAtLeast(1)
        val strike = prefs.getInt(KEY_STRIKE_INR, 1999).coerceAtLeast(offer + 1)
        return FirebaseAppRules(
            appLocked = prefs.getBoolean(KEY_LOCKED, false),
            lockMessage = prefs.getString(KEY_LOCK_MSG, "App is locked by admin.") ?: "App is locked by admin.",
            strikePriceInr = strike,
            offerPriceInr = offer
        )
    }

    private fun formatCountdown(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis)
        return if (hours >= 24) "${max(1L, TimeUnit.HOURS.toDays(hours))}d left" else "${max(1L, hours)}h left"
    }

    private fun computeSignature(id: String, firstOpen: Long): String =
        sha256("$id|$firstOpen|kb_monetization_guard_v3")

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        private const val TAG = "KbMonetizationEngine"
        private const val PREFS_NAME = "kb_final_monetization_v3"
        private const val KEY_INITIALIZED = "kb_m3_init"
        private const val KEY_TAMPERED = "kb_m3_tamper"
        private const val KEY_FIRST_OPEN = "kb_m3_first_open"
        private const val KEY_SIGNATURE = "kb_m3_sig"
        private const val KEY_VIP_VERIFIED = "kb_m3_vip_verified"
        private const val KEY_VIP_SOURCE = "kb_m3_vip_source"
        private const val KEY_VIP_RESET_V2 = "kb_m3_vip_reset_v2"
        const val VIP_SOURCE_FIREBASE = "firebase"
        const val VIP_SOURCE_PURCHASE = "purchase"
        private const val KEY_LANG = "kb_m3_lang"
        private const val KEY_LOCKED = "kb_m3_locked"
        private const val KEY_LOCK_MSG = "kb_m3_lock_msg"
        private const val KEY_STRIKE_INR = "kb_m3_strike_inr"
        private const val KEY_OFFER_INR = "kb_m3_offer_inr"

        @Volatile
        private var instance: KeyboardMonetizationEngine? = null

        fun getInstance(context: Context): KeyboardMonetizationEngine {
            val safe = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: KeyboardMonetizationEngine(safe).also { instance = it }
            }
        }
    }
}
