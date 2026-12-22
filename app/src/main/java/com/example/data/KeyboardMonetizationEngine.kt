package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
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
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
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
    AI_FEATURE(defaultAdsRequired = 0, defaultUnlockDays = 0, requiresAd = false),
    ROMANCE_BENGALI(defaultAdsRequired = 3, defaultUnlockDays = 15, requiresAd = true),
    TOUCH_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, requiresAd = true),
    TRIAL_TOUCH_EFFECT(defaultAdsRequired = 1, defaultUnlockDays = 15, initialFreeDays = 3, requiresAd = true),
    SPECIAL_EFFECT(defaultAdsRequired = 2, defaultUnlockDays = 15, requiresAd = true),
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
        fx.isSpecialEffect -> SectionCategory.SPECIAL_EFFECT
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
        SectionCategory.AI_FEATURE.name to 0,
        SectionCategory.ROMANCE_BENGALI.name to 3,
        SectionCategory.TOUCH_EFFECT.name to 1,
        SectionCategory.TRIAL_TOUCH_EFFECT.name to 1,
        SectionCategory.SPECIAL_EFFECT.name to 2,
        SectionCategory.THEME.name to 1,
        SectionCategory.RGB_EFFECT.name to 1,
        SectionCategory.SOUND_EFFECT.name to 1
    ),
    val daysPerCategory: Map<String, Int> = mapOf(
        SectionCategory.AI_FEATURE.name to 0,
        SectionCategory.ROMANCE_BENGALI.name to 15,
        SectionCategory.TOUCH_EFFECT.name to 15,
        SectionCategory.TRIAL_TOUCH_EFFECT.name to 15,
        SectionCategory.SPECIAL_EFFECT.name to 15,
        SectionCategory.THEME.name to 15,
        SectionCategory.RGB_EFFECT.name to 15,
        SectionCategory.SOUND_EFFECT.name to 15
    )
) {
    fun formattedStrikePrice(): String = "Rs$strikePriceInr"

    fun formattedOfferPrice(): String = "Rs$offerPriceInr"

    fun requiredAds(category: SectionCategory): Int = when {
        !category.requiresAd -> 0
        category == SectionCategory.SPECIAL_EFFECT -> KeyboardMonetizationEngine.SPECIAL_EFFECT_REQUIRED_ADS
        else -> max(1, adsPerCategory[category.name] ?: category.defaultAdsRequired)
    }

    fun unlockDays(category: SectionCategory): Int = when {
        !category.requiresAd -> 0
        category == SectionCategory.SPECIAL_EFFECT -> KeyboardMonetizationEngine.SPECIAL_EFFECT_UNLOCK_DAYS
        else -> max(1, daysPerCategory[category.name] ?: category.defaultUnlockDays)
    }
}

sealed class StartupStatus {
    data object Ready : StartupStatus()
    data class Blocked(val reason: String) : StartupStatus()
}

@Immutable
data class ThemeUnlockRecord(
    val themeId: String,
    val rewardVerified: Boolean,
    val unlockedAt: Long,
    val expiresAt: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("themeId", themeId)
        put("rewardVerified", rewardVerified)
        put("unlockedAt", unlockedAt)
        put("expiresAt", expiresAt)
    }

    companion object {
        fun fromJson(raw: String?): ThemeUnlockRecord? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val id = obj.optString("themeId", "")
                val verified = obj.optBoolean("rewardVerified", false)
                val unlockedAt = obj.optLong("unlockedAt", 0L)
                val expiresAt = obj.optLong("expiresAt", 0L)
                if (id.isBlank() || unlockedAt <= 0L || expiresAt <= unlockedAt) {
                    null
                } else {
                    ThemeUnlockRecord(
                        themeId = id,
                        rewardVerified = verified,
                        unlockedAt = unlockedAt,
                        expiresAt = expiresAt
                    )
                }
            }.getOrNull()
        }
    }
}

@Immutable
data class SpecialEffectUnlockRecord(
    val effectId: String,
    val adsCompleted: Int,
    val rewardVerified: Boolean,
    val unlockedAt: Long,
    val expiresAt: Long,
    val expired: Boolean = false,
    val lastRewardSessionId: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("effectId", effectId)
        put("adsCompleted", adsCompleted)
        put("rewardVerified", rewardVerified)
        put("unlockedAt", unlockedAt)
        put("expiresAt", expiresAt)
        put("expired", expired)
        put("lastRewardSessionId", lastRewardSessionId)
    }

    companion object {
        fun fromJson(raw: String?): SpecialEffectUnlockRecord? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val id = obj.optString("effectId", "")
                if (id.isBlank()) return@runCatching null
                val adsCompleted = obj.optInt("adsCompleted", 0)
                    .coerceIn(0, KeyboardMonetizationEngine.SPECIAL_EFFECT_REQUIRED_ADS)
                val verified = obj.optBoolean("rewardVerified", false)
                val unlockedAt = obj.optLong("unlockedAt", 0L)
                val expiresAt = obj.optLong("expiresAt", 0L)
                val expired = obj.optBoolean("expired", false)
                val lastSession = obj.optString("lastRewardSessionId", "")
                if (verified && (unlockedAt <= 0L || expiresAt <= unlockedAt)) {
                    return@runCatching null
                }
                SpecialEffectUnlockRecord(
                    effectId = id,
                    adsCompleted = adsCompleted,
                    rewardVerified = verified,
                    unlockedAt = unlockedAt,
                    expiresAt = expiresAt,
                    expired = expired,
                    lastRewardSessionId = lastSession
                )
            }.getOrNull()
        }
    }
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

    @Volatile
    private var serverTimeAnchorMs: Long = 0L

    @Volatile
    private var elapsedAnchorMs: Long = 0L

    @Volatile
    private var serverClockOffsetMs: Long = 0L

    @Volatile
    private var maxSeenNowMs: Long = 0L

    private val consumedRewardSessions: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val isOnDemandSpecialAdBusy = AtomicBoolean(false)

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
        serverClockOffsetMs = prefs.getLong(KEY_SERVER_OFFSET_MS, 0L)
        maxSeenNowMs = prefs.getLong(KEY_MAX_SEEN_NOW_MS, 0L)
        clearUnverifiedCachedVipFlag()
    }

    private fun isRunningInRobolectric(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    fun initializeMobileAds(isVip: Boolean = isUserVip()) {
        if (isVip) return
        if (initializeMobileAdsOnce(appContext, isVip = false)) {
            adsInitialized = true
        }
    }

    fun recordTrustedServerTime(
        serverTimeMs: Long,
        elapsedRealtimeMs: Long = SystemClock.elapsedRealtime(),
        wallTimeMs: Long = System.currentTimeMillis()
    ) {
        if (serverTimeMs <= 0L) return
        serverTimeAnchorMs = serverTimeMs
        elapsedAnchorMs = elapsedRealtimeMs.coerceAtLeast(1L)
        serverClockOffsetMs = serverTimeMs - wallTimeMs
        val nextMax = max(maxSeenNowMs, serverTimeMs)
        maxSeenNowMs = nextMax
        prefs.edit()
            .putLong(KEY_SERVER_OFFSET_MS, serverClockOffsetMs)
            .putLong(KEY_MAX_SEEN_NOW_MS, nextMax)
            .apply()
    }

    fun trustedNowMillis(
        wallTimeMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = SystemClock.elapsedRealtime()
    ): Long {
        val candidate = if (serverTimeAnchorMs > 0L && elapsedAnchorMs > 0L && elapsedRealtimeMs >= elapsedAnchorMs) {
            serverTimeAnchorMs + (elapsedRealtimeMs - elapsedAnchorMs)
        } else {
            wallTimeMs + serverClockOffsetMs
        }
        val resolved = max(candidate, maxSeenNowMs)
        if (resolved > maxSeenNowMs + 60_000L) {
            maxSeenNowMs = resolved
            prefs.edit().putLong(KEY_MAX_SEEN_NOW_MS, resolved).apply()
        }
        return resolved
    }

    fun refreshServerClockInBackground() {
        if (isRunningInRobolectric() || !isNetworkConnected()) return
        networkExecutor.execute {
            runCatching {
                val conn = (URL("${FirebaseRemoteManager.DATABASE_URL}admin_config.json?shallow=true")
                    .openConnection() as? HttpURLConnection) ?: return@execute
                try {
                    conn.requestMethod = "HEAD"
                    conn.connectTimeout = 4_000
                    conn.readTimeout = 4_000
                    conn.connect()
                    val dateMs = conn.date
                    if (dateMs > 0L) {
                        recordTrustedServerTime(dateMs)
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    fun saveThemeUnlockRecord(
        themeKey: String,
        unlockedAtMs: Long = trustedNowMillis(),
        durationDays: Int = rules.unlockDays(SectionCategory.THEME).coerceAtLeast(THEME_UNLOCK_DAYS)
    ): ThemeUnlockRecord {
        val safeUnlockedAt = max(unlockedAtMs, maxSeenNowMs).coerceAtLeast(1L)
        val expiresAt = safeUnlockedAt + TimeUnit.DAYS.toMillis(durationDays.toLong())
        val record = ThemeUnlockRecord(
            themeId = themeKey,
            rewardVerified = true,
            unlockedAt = safeUnlockedAt,
            expiresAt = expiresAt
        )
        maxSeenNowMs = safeUnlockedAt
        prefs.edit()
            .putString(themeUnlockJsonKey(themeKey), record.toJson().toString())
            .putLong("item_until_$themeKey", expiresAt)
            .putInt("item_ads_$themeKey", 0)
            .putBoolean("trial_expired_$themeKey", true)
            .putLong(KEY_MAX_SEEN_NOW_MS, maxSeenNowMs)
            .apply()
        return record
    }

    fun getThemeUnlockRecord(themeKey: String): ThemeUnlockRecord? {
        val parsed = ThemeUnlockRecord.fromJson(prefs.getString(themeUnlockJsonKey(themeKey), null))
            ?: return null
        if (parsed.themeId != themeKey || !parsed.rewardVerified) return null
        return parsed
    }

    fun relockExpiredThemeIfNeeded(themeKey: String, now: Long = trustedNowMillis()): Boolean {
        val record = getThemeUnlockRecord(themeKey)
        val legacyUntil = prefs.getLong("item_until_$themeKey", 0L)
        val recordExpired = record != null && now >= record.expiresAt
        val legacyWithoutValidRecord = record == null && legacyUntil > 0L
        if (recordExpired || legacyWithoutValidRecord) {
            prefs.edit()
                .remove(themeUnlockJsonKey(themeKey))
                .remove("item_until_$themeKey")
                .apply()
            return true
        }
        return false
    }

    fun isThemeUnlockValid(
        themeKey: String,
        isVip: Boolean = isUserVip(),
        now: Long = trustedNowMillis()
    ): Boolean {
        if (isVip) return true
        val record = getThemeUnlockRecord(themeKey) ?: return false
        if (!record.rewardVerified) return false
        if (now >= record.expiresAt) {
            relockExpiredThemeIfNeeded(themeKey, now)
            return false
        }
        return true
    }

    fun refreshAllThemeLocks(
        themeKeys: Collection<String>,
        isVip: Boolean = isUserVip(),
        now: Long = trustedNowMillis()
    ): Int {
        if (isVip) return 0
        var relockedCount = 0
        for (key in themeKeys) {
            if (relockExpiredThemeIfNeeded(key, now)) {
                relockedCount++
            }
        }
        return relockedCount
    }

    fun resolveRewardedAdUnitId(
        requestedAdUnitId: String = AdMobProductionIds.REWARDED_AD_UNIT_ID,
        useTestFallback: Boolean = false
    ): String {
        return if (useTestFallback || BuildConfig.DEBUG) {
            FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID
        } else {
            requestedAdUnitId
        }
    }

    fun getSpecialEffectUnlockRecord(effectKey: String): SpecialEffectUnlockRecord? {
        val parsed = SpecialEffectUnlockRecord.fromJson(
            prefs.getString(specialEffectUnlockJsonKey(effectKey), null)
        ) ?: return null
        if (parsed.effectId != effectKey) return null
        return parsed
    }

    @Synchronized
    fun recordSpecialEffectAdReward(
        effectKey: String,
        showSessionId: String,
        nowMs: Long = trustedNowMillis()
    ): Pair<Boolean, String> {
        if (showSessionId.isBlank()) {
            return false to "Invalid ad session."
        }
        val sessionToken = "$effectKey|$showSessionId"
        if (!consumedRewardSessions.add(sessionToken)) {
            val current = getSpecialEffectUnlockRecord(effectKey)
            val alreadyUnlocked = current != null && current.rewardVerified && nowMs < current.expiresAt
            val msg = when {
                alreadyUnlocked -> formatSpecialEffectCountdown(current!!.expiresAt - nowMs)
                current?.adsCompleted == 1 -> "1/2 Ads Completed"
                else -> "Watch 2 Ads"
            }
            return alreadyUnlocked to msg
        }

        val existing = getSpecialEffectUnlockRecord(effectKey)
        if (existing != null && existing.lastRewardSessionId == showSessionId) {
            val alreadyUnlocked = existing.rewardVerified && nowMs < existing.expiresAt
            val msg = when {
                alreadyUnlocked -> formatSpecialEffectCountdown(existing.expiresAt - nowMs)
                existing.adsCompleted == 1 -> "1/2 Ads Completed"
                else -> "Watch 2 Ads"
            }
            return alreadyUnlocked to msg
        }

        // If already unlocked with active timer, preserve existing timer without resetting.
        if (existing != null && existing.rewardVerified && nowMs < existing.expiresAt) {
            return true to formatSpecialEffectCountdown(existing.expiresAt - nowMs)
        }

        val safeNow = max(nowMs, maxSeenNowMs).coerceAtLeast(1L)
        maxSeenNowMs = safeNow

        val baseCount = if (existing != null && !existing.expired && !existing.rewardVerified) {
            existing.adsCompleted.coerceIn(0, SPECIAL_EFFECT_REQUIRED_ADS - 1)
        } else {
            0
        }
        val nextCount = (baseCount + 1).coerceAtMost(SPECIAL_EFFECT_REQUIRED_ADS)

        return if (nextCount >= SPECIAL_EFFECT_REQUIRED_ADS) {
            val expiresAt = safeNow + TimeUnit.DAYS.toMillis(SPECIAL_EFFECT_UNLOCK_DAYS.toLong())
            val record = SpecialEffectUnlockRecord(
                effectId = effectKey,
                adsCompleted = SPECIAL_EFFECT_REQUIRED_ADS,
                rewardVerified = true,
                unlockedAt = safeNow,
                expiresAt = expiresAt,
                expired = false,
                lastRewardSessionId = showSessionId
            )
            prefs.edit()
                .putString(specialEffectUnlockJsonKey(effectKey), record.toJson().toString())
                .putInt("item_ads_$effectKey", 0)
                .putLong("item_until_$effectKey", expiresAt)
                .putLong(KEY_MAX_SEEN_NOW_MS, maxSeenNowMs)
                .apply()
            true to formatSpecialEffectCountdown(expiresAt - safeNow)
        } else {
            val record = SpecialEffectUnlockRecord(
                effectId = effectKey,
                adsCompleted = nextCount,
                rewardVerified = false,
                unlockedAt = 0L,
                expiresAt = 0L,
                expired = false,
                lastRewardSessionId = showSessionId
            )
            prefs.edit()
                .putString(specialEffectUnlockJsonKey(effectKey), record.toJson().toString())
                .putInt("item_ads_$effectKey", nextCount)
                .remove("item_until_$effectKey")
                .putLong(KEY_MAX_SEEN_NOW_MS, maxSeenNowMs)
                .apply()
            false to "$nextCount/$SPECIAL_EFFECT_REQUIRED_ADS Ads Completed"
        }
    }

    fun relockExpiredSpecialEffectIfNeeded(
        effectKey: String,
        now: Long = trustedNowMillis()
    ): Boolean {
        val record = getSpecialEffectUnlockRecord(effectKey)
        val legacyUntil = prefs.getLong("item_until_$effectKey", 0L)
        val recordExpired = record != null && record.rewardVerified && now >= record.expiresAt
        val legacyWithoutValidRecord = record == null && legacyUntil > 0L
        if (recordExpired || legacyWithoutValidRecord) {
            val expiredRecord = SpecialEffectUnlockRecord(
                effectId = effectKey,
                adsCompleted = 0,
                rewardVerified = false,
                unlockedAt = 0L,
                expiresAt = 0L,
                expired = true,
                lastRewardSessionId = record?.lastRewardSessionId.orEmpty()
            )
            prefs.edit()
                .putString(specialEffectUnlockJsonKey(effectKey), expiredRecord.toJson().toString())
                .putInt("item_ads_$effectKey", 0)
                .remove("item_until_$effectKey")
                .apply()
            return true
        }
        return false
    }

    fun isSpecialEffectUnlocked(
        effectKey: String,
        isVip: Boolean = isUserVip(),
        now: Long = trustedNowMillis()
    ): Boolean {
        if (isVip) return true
        val record = getSpecialEffectUnlockRecord(effectKey) ?: return false
        if (!record.rewardVerified) return false
        if (now >= record.expiresAt) {
            relockExpiredSpecialEffectIfNeeded(effectKey, now)
            return false
        }
        return true
    }

    fun refreshAllSpecialEffectLocks(
        effectKeys: Collection<String>,
        isVip: Boolean = isUserVip(),
        now: Long = trustedNowMillis()
    ): Int {
        if (isVip) return 0
        var relockedCount = 0
        for (key in effectKeys) {
            if (relockExpiredSpecialEffectIfNeeded(key, now)) {
                relockedCount++
            }
        }
        return relockedCount
    }

    fun formatSpecialEffectCountdown(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis.coerceAtLeast(0L))
        return if (hours >= 24L) {
            val days = max(1L, TimeUnit.HOURS.toDays(hours))
            "Unlocked – $days ${if (days == 1L) "Day" else "Days"} Remaining"
        } else {
            val h = max(1L, hours)
            "Unlocked – $h ${if (h == 1L) "Hour" else "Hours"} Remaining"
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

    fun hasActiveAdFreeAccess(): Boolean {
        val specialActive = runCatching {
            SpecialKeyManager.getInstance(appContext).isAdFreeActiveNow()
        }.getOrDefault(false)
        if (specialActive) return true
        val source = prefs.getString(KEY_VIP_SOURCE, null)
        return prefs.getBoolean(KEY_VIP_VERIFIED, false) && source == VIP_SOURCE_FIREBASE
    }

    fun isUserVip(): Boolean {
        return hasActiveAdFreeAccess()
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
        now: Long = trustedNowMillis()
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
        if (category == SectionCategory.THEME) {
            val record = getThemeUnlockRecord(uniqueItemId)
            if (record != null && record.rewardVerified && now < record.expiresAt) {
                val rem = record.expiresAt - now
                return ItemClaimState(
                    isUnlocked = true,
                    isSelected = isSelected,
                    showLiveAnimation = true,
                    showPreviewBannerOnly = false,
                    watchedAds = 0,
                    requiredAds = rules.requiredAds(category),
                    durationDays = rules.unlockDays(category),
                    remainingMillis = rem,
                    actionButtonText = if (isSelected) "Selected" else "Apply",
                    statusChipText = formatCountdown(rem)
                )
            }
            if (record != null || prefs.getLong("item_until_$uniqueItemId", 0L) > 0L) {
                relockExpiredThemeIfNeeded(uniqueItemId, now)
            }
            val totalAds = rules.requiredAds(category)
            val watched = prefs.getInt("item_ads_$uniqueItemId", 0).coerceIn(0, totalAds)
            val days = rules.unlockDays(category)
            val btnLabel = if (totalAds == 1) "Watch Ad to Unlock" else "Watch Ad $watched/$totalAds (${days}d)"
            val chipLabel = if (totalAds == 1) "1 Ad • ${days}d" else "$watched/$totalAds Ads • ${days}d"
            return ItemClaimState(
                isUnlocked = false,
                isSelected = false,
                showLiveAnimation = false,
                showPreviewBannerOnly = false,
                watchedAds = watched,
                requiredAds = totalAds,
                durationDays = days,
                remainingMillis = 0L,
                actionButtonText = btnLabel,
                statusChipText = chipLabel
            )
        }
        if (category == SectionCategory.SPECIAL_EFFECT) {
            val record = getSpecialEffectUnlockRecord(uniqueItemId)
            if (record != null && record.rewardVerified && now < record.expiresAt) {
                val rem = record.expiresAt - now
                return ItemClaimState(
                    isUnlocked = true,
                    isSelected = isSelected,
                    showLiveAnimation = true,
                    showPreviewBannerOnly = false,
                    watchedAds = SPECIAL_EFFECT_REQUIRED_ADS,
                    requiredAds = SPECIAL_EFFECT_REQUIRED_ADS,
                    durationDays = SPECIAL_EFFECT_UNLOCK_DAYS,
                    remainingMillis = rem,
                    actionButtonText = if (isSelected) "Applied" else "Apply",
                    statusChipText = formatSpecialEffectCountdown(rem)
                )
            }
            if (record != null && record.rewardVerified && now >= record.expiresAt) {
                relockExpiredSpecialEffectIfNeeded(uniqueItemId, now)
                return ItemClaimState(
                    isUnlocked = false,
                    isSelected = false,
                    showLiveAnimation = true,
                    showPreviewBannerOnly = false,
                    watchedAds = 0,
                    requiredAds = SPECIAL_EFFECT_REQUIRED_ADS,
                    durationDays = SPECIAL_EFFECT_UNLOCK_DAYS,
                    remainingMillis = 0L,
                    actionButtonText = "Expired – Watch 2 Ads Again",
                    statusChipText = "Expired – Watch 2 Ads Again"
                )
            }
            if (prefs.getLong("item_until_$uniqueItemId", 0L) > 0L) {
                relockExpiredSpecialEffectIfNeeded(uniqueItemId, now)
            }
            val latest = getSpecialEffectUnlockRecord(uniqueItemId)
            val isExpired = latest?.expired == true
            val watched = if (isExpired) 0 else (latest?.adsCompleted ?: 0).coerceIn(0, SPECIAL_EFFECT_REQUIRED_ADS - 1)
            val label = when {
                isExpired -> "Expired – Watch 2 Ads Again"
                watched == 1 -> "1/2 Ads Completed"
                else -> "Watch 2 Ads"
            }
            return ItemClaimState(
                isUnlocked = false,
                isSelected = false,
                showLiveAnimation = true,
                showPreviewBannerOnly = false,
                watchedAds = watched,
                requiredAds = SPECIAL_EFFECT_REQUIRED_ADS,
                durationDays = SPECIAL_EFFECT_UNLOCK_DAYS,
                remainingMillis = 0L,
                actionButtonText = label,
                statusChipText = label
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
        if (category == SectionCategory.TOUCH_EFFECT || category == SectionCategory.TRIAL_TOUCH_EFFECT) {
            val touchCatalogId = TouchTypingEffect.activeEffects.indexOfFirst { it.id == uniqueItemId } + 1
            if (touchCatalogId > 0 && UniqueTouchEffectsCatalog.isEffectUnlocked(appContext, touchCatalogId, now)) {
                val catalogExpiry = appContext
                    .getSharedPreferences("ai_keyboard_touch_effects_v1", Context.MODE_PRIVATE)
                    .getLong("effect_expiry_$touchCatalogId", 0L)
                val rem = (catalogExpiry - now).coerceAtLeast(0L)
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
        now: Long = trustedNowMillis()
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
        useTestFallback: Boolean = false,
        isVip: Boolean = isUserVip()
    ) {
        if (isVip || isUserVip() || isRunningInRobolectric()) return
        if (!isNetworkConnected() || isLoadingAd || rewardedAd != null) return
        isLoadingAd = true
        initializeMobileAds(isVip = false)

        val targetUnitId = resolveRewardedAdUnitId(adUnitId, useTestFallback)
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
                            if (!useTestFallback && !BuildConfig.DEBUG) {
                                preloadRewardedAd(activity, adUnitId, useTestFallback = true, isVip = isVip)
                            } else if (adRetryAttempts < 3) {
                                adRetryAttempts++
                                val delayMs = adRetryAttempts * 4_000L
                                mainHandler.postDelayed(
                                    { preloadRewardedAd(activity, adUnitId, useTestFallback = false, isVip = isUserVip()) },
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

        val effectiveVip = isVip || isUserVip()
        if (!FinalKeyboardAndAdsFix.shouldShowAdForItem(category, effectiveVip)) {
            dispatchResult(true, "Unlocked")
            return
        }

        if (category == SectionCategory.SPECIAL_EFFECT) {
            claimSpecialEffectWithOnDemandAd(
                activity = activity,
                effectKey = uniqueItemId,
                adUnitId = adUnitId,
                dispatchResult = dispatchResult
            )
            return
        }

        val ad = rewardedAd
            ?: FinalKeyboardAndAdsFix.consumePreloadedAdOrNull()
            ?: FinalProductionKeyboardSuite.consumeCachedRewardedAdOrNull()
            ?: FullAndFinalKeyboardEngine.consumeCachedRewardedAdOrNull()
        if (ad == null) {
            preloadRewardedAd(activity, adUnitId, isVip = false)
            dispatchResult(false, "Ad is loading, tap again...")
            return
        }

        val rewardEarned = AtomicBoolean(false)
        val rewardCredited = AtomicBoolean(false)
        val rewardHandled = AtomicBoolean(false)
        var creditedUnlocked = false
        var creditedMessage = "Watch the full ad to claim."

        fun creditRewardOnce(): Pair<Boolean, String> {
            val needed = rules.requiredAds(category)
            val updatedCount = prefs.getInt("item_ads_$uniqueItemId", 0) + 1
            return if (updatedCount >= needed) {
                val days = rules.unlockDays(category)
                val unlockedAt = trustedNowMillis()
                if (category == SectionCategory.THEME) {
                    saveThemeUnlockRecord(
                        themeKey = uniqueItemId,
                        unlockedAtMs = unlockedAt,
                        durationDays = days
                    )
                } else {
                    val expiry = unlockedAt + TimeUnit.DAYS.toMillis(days.toLong())
                    prefs.edit()
                        .putInt("item_ads_$uniqueItemId", 0)
                        .putBoolean("trial_expired_$uniqueItemId", true)
                        .putLong("item_until_$uniqueItemId", expiry)
                        .apply()
                }
                syncClaimToCloudIfSignedIn(category)
                when (category) {
                    SectionCategory.TOUCH_EFFECT, SectionCategory.TRIAL_TOUCH_EFFECT -> {
                        val touchCatalogId = TouchTypingEffect.activeEffects.indexOfFirst { it.id == uniqueItemId } + 1
                        if (touchCatalogId > 0) {
                            UniqueTouchEffectsCatalog.saveEffectUnlockAfterAd(appContext, touchCatalogId)
                        }
                        FinalProductionKeyboardSuite.onTouchResponseAdEarned(appContext) {}
                        FullAndFinalKeyboardEngine.grantFreeBannerFromTouchAd(appContext) {}
                        true to "Claimed for $days days! +1 Free Banner unlocked."
                    }
                    SectionCategory.THEME -> true to "Theme unlocked for $days days!"
                    SectionCategory.SOUND_EFFECT -> true to "Typing sound unlocked for $days days!"
                    else -> true to "Claimed for $days days!"
                }
            } else {
                prefs.edit().putInt("item_ads_$uniqueItemId", updatedCount).apply()
                syncClaimToCloudIfSignedIn(category)
                false to "Ad $updatedCount/$needed complete. Watch ${needed - updatedCount} more."
            }
        }

        rewardedAd = null
        mainHandler.post {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    if (!rewardHandled.compareAndSet(false, true)) return
                    preloadRewardedAd(activity, adUnitId, isVip = isUserVip())
                    if (!rewardEarned.get()) {
                        dispatchResult(false, "Watch the full ad to claim.")
                        return
                    }
                    if (rewardCredited.compareAndSet(false, true)) {
                        val (ok, msg) = creditRewardOnce()
                        creditedUnlocked = ok
                        creditedMessage = msg
                    }
                    dispatchResult(creditedUnlocked, creditedMessage)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (!rewardHandled.compareAndSet(false, true)) return
                    preloadRewardedAd(activity, adUnitId, isVip = isUserVip())
                    dispatchResult(false, error.message ?: "Unable to play ad")
                }
            }

            runCatching {
                ad.show(activity) { _ ->
                    rewardEarned.set(true)
                    if (category == SectionCategory.SOUND_EFFECT && rewardCredited.compareAndSet(false, true)) {
                        val (ok, msg) = creditRewardOnce()
                        creditedUnlocked = ok
                        creditedMessage = msg
                    }
                }
            }.onFailure { err ->
                if (rewardHandled.compareAndSet(false, true)) {
                    dispatchResult(false, err.localizedMessage ?: "Unable to play ad")
                    preloadRewardedAd(activity, adUnitId, isVip = isUserVip())
                }
            }
        }
    }

    private fun claimSpecialEffectWithOnDemandAd(
        activity: Activity,
        effectKey: String,
        adUnitId: String,
        dispatchResult: (Boolean, String) -> Unit
    ) {
        if (isRunningInRobolectric()) {
            dispatchResult(false, "Rewarded ads are unavailable in test environment.")
            return
        }
        if (!isNetworkConnected()) {
            dispatchResult(false, "No internet connection. Connect to watch rewarded ad.")
            return
        }
        if (!isOnDemandSpecialAdBusy.compareAndSet(false, true)) {
            dispatchResult(false, "Rewarded ad is loading, please wait...")
            return
        }

        val cached = rewardedAd
            ?: FinalKeyboardAndAdsFix.consumePreloadedAdOrNull()
            ?: FinalProductionKeyboardSuite.consumeCachedRewardedAdOrNull()
            ?: FullAndFinalKeyboardEngine.consumeCachedRewardedAdOrNull()
        rewardedAd = null

        if (cached != null) {
            showSpecialEffectRewardedAd(activity, cached, effectKey, dispatchResult)
            return
        }

        initializeMobileAds(isVip = false)
        val targetUnitId = resolveRewardedAdUnitId(adUnitId, useTestFallback = false)
        mainHandler.post {
            runCatching {
                RewardedAd.load(
                    activity.applicationContext,
                    targetUnitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            showSpecialEffectRewardedAd(activity, ad, effectKey, dispatchResult)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (!BuildConfig.DEBUG) {
                                // Fallback to Google official test rewarded ID only if live fill fails
                                val fallbackId = FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID
                                RewardedAd.load(
                                    activity.applicationContext,
                                    fallbackId,
                                    AdRequest.Builder().build(),
                                    object : RewardedAdLoadCallback() {
                                        override fun onAdLoaded(fallbackAd: RewardedAd) {
                                            showSpecialEffectRewardedAd(activity, fallbackAd, effectKey, dispatchResult)
                                        }

                                        override fun onAdFailedToLoad(fallbackError: LoadAdError) {
                                            isOnDemandSpecialAdBusy.set(false)
                                            dispatchResult(false, "Ad failed to load. Please try again.")
                                        }
                                    }
                                )
                            } else {
                                isOnDemandSpecialAdBusy.set(false)
                                dispatchResult(false, "Ad failed to load. Please try again.")
                            }
                        }
                    }
                )
            }.onFailure {
                isOnDemandSpecialAdBusy.set(false)
                dispatchResult(false, "Unable to load ad. Please try again.")
            }
        }
    }

    private fun showSpecialEffectRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        effectKey: String,
        dispatchResult: (Boolean, String) -> Unit
    ) {
        val showSessionId = UUID.randomUUID().toString()
        val rewardEarned = AtomicBoolean(false)
        val rewardRecorded = AtomicBoolean(false)
        val dismissHandled = AtomicBoolean(false)
        var rewardUnlockedNow = false
        var rewardMessage = "Watch the full ad to complete progress."

        mainHandler.post {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    if (!dismissHandled.compareAndSet(false, true)) return
                    isOnDemandSpecialAdBusy.set(false)
                    if (!rewardEarned.get()) {
                        dispatchResult(false, "Ad closed early. Progress not counted.")
                        return
                    }
                    if (rewardRecorded.compareAndSet(false, true)) {
                        val (unlocked, msg) = recordSpecialEffectAdReward(
                            effectKey = effectKey,
                            showSessionId = showSessionId,
                            nowMs = trustedNowMillis()
                        )
                        rewardUnlockedNow = unlocked
                        rewardMessage = msg
                        syncClaimToCloudIfSignedIn(SectionCategory.SPECIAL_EFFECT)
                    }
                    dispatchResult(rewardUnlockedNow, rewardMessage)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (!dismissHandled.compareAndSet(false, true)) return
                    isOnDemandSpecialAdBusy.set(false)
                    dispatchResult(false, error.message ?: "Unable to play ad")
                }
            }

            runCatching {
                ad.show(activity) { _ ->
                    rewardEarned.set(true)
                    // Start 15-day timer strictly on official onUserEarnedReward callback (guarded against duplicates)
                    if (rewardRecorded.compareAndSet(false, true)) {
                        val (unlocked, msg) = recordSpecialEffectAdReward(
                            effectKey = effectKey,
                            showSessionId = showSessionId,
                            nowMs = trustedNowMillis()
                        )
                        rewardUnlockedNow = unlocked
                        rewardMessage = msg
                        syncClaimToCloudIfSignedIn(SectionCategory.SPECIAL_EFFECT)
                    }
                }
            }.onFailure { err ->
                if (dismissHandled.compareAndSet(false, true)) {
                    isOnDemandSpecialAdBusy.set(false)
                    dispatchResult(false, err.localizedMessage ?: "Unable to play ad")
                }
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
            SectionCategory.SPECIAL_EFFECT -> FeatureCategory.TOUCH_EFFECT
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
            val serverDateMs = conn.date
            if (serverDateMs > 0L) {
                recordTrustedServerTime(serverDateMs)
            }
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
        const val THEME_UNLOCK_DAYS = 15
        const val SPECIAL_EFFECT_REQUIRED_ADS = 2
        const val SPECIAL_EFFECT_UNLOCK_DAYS = 15
        private const val KEY_LANG = "kb_m3_lang"
        private const val KEY_LOCKED = "kb_m3_locked"
        private const val KEY_LOCK_MSG = "kb_m3_lock_msg"
        private const val KEY_STRIKE_INR = "kb_m3_strike_inr"
        private const val KEY_OFFER_INR = "kb_m3_offer_inr"
        private const val KEY_SERVER_OFFSET_MS = "kb_m3_srv_offset_ms"
        private const val KEY_MAX_SEEN_NOW_MS = "kb_m3_max_seen_now_ms"

        private val globalMobileAdsInitialized = AtomicBoolean(false)

        fun themeUnlockJsonKey(themeKey: String): String = "theme_unlock_json_$themeKey"
        fun specialEffectUnlockJsonKey(effectKey: String): String = "special_fx_unlock_json_$effectKey"

        fun isGlobalMobileAdsInitialized(): Boolean = globalMobileAdsInitialized.get()

        fun initializeMobileAdsOnce(
            context: Context,
            isVip: Boolean = false,
            onInitialized: (() -> Unit)? = null
        ): Boolean {
            if (isVip) return false
            val isRobo = Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
                runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
            if (isRobo) return false
            val appCtx = context.applicationContext ?: context
            if (!globalMobileAdsInitialized.compareAndSet(false, true)) {
                onInitialized?.invoke()
                return true
            }
            return runCatching {
                MobileAds.initialize(appCtx) {
                    onInitialized?.invoke()
                }
                true
            }.onFailure { err ->
                globalMobileAdsInitialized.set(false)
                Log.w(TAG, "MobileAds initialize deferred: ${err.message}")
            }.getOrDefault(false)
        }

        internal fun tryReserveMobileAdsInitForTest(isVip: Boolean): Boolean {
            if (isVip) return false
            return globalMobileAdsInitialized.compareAndSet(false, true)
        }

        internal fun resetMobileAdsInitFlagForTest() {
            globalMobileAdsInitialized.set(false)
        }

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
