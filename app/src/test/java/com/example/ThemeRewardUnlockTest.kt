package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdMobProductionIds
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.KeyboardMonetizationEngine
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.data.ThemeUnlockRecord
import com.example.ui.theme.KeyboardThemesCatalog
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeRewardUnlockTest {

    private lateinit var context: Context
    private lateinit var engine: KeyboardMonetizationEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        KeyboardMonetizationEngine.resetMobileAdsInitFlagForTest()
        engine = KeyboardMonetizationEngine(context)
    }

    @Test
    fun all90ThemesStartLockedForNonVipWithWatchAdLabel() {
        val themes = KeyboardThemesCatalog.allThemes
        assertEquals(90, themes.size)
        val now = 1_760_000_000_000L
        for (theme in themes) {
            val key = MonetizationKeys.studioThemeKey(theme.id)
            val state = engine.getItemClaimState(
                uniqueItemId = key,
                category = SectionCategory.THEME,
                isSelected = false,
                isVip = false,
                now = now
            )
            assertFalse("Theme ${theme.id} should be locked by default", state.isUnlocked)
            assertEquals("Watch Ad to Unlock", state.actionButtonText)
            assertEquals("1 Ad • 15d", state.statusChipText)
            assertEquals(15, state.durationDays)
        }
    }

    @Test
    fun rewardUnlockPersistsStructuredJsonAcrossRestartAndDoesNotResetTimer() {
        val themeKey = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes.first().id)
        val unlockAt = 1_760_000_000_000L
        val expectedExpiry = unlockAt + TimeUnit.HOURS.toMillis(360L) // exact 15 days = 360 hours

        val saved = engine.saveThemeUnlockRecord(themeKey, unlockedAtMs = unlockAt, durationDays = 15)
        assertEquals(themeKey, saved.themeId)
        assertTrue(saved.rewardVerified)
        assertEquals(unlockAt, saved.unlockedAt)
        assertEquals(expectedExpiry, saved.expiresAt)

        // Simulate app restart with a fresh engine instance reading SharedPreferences
        val restartedEngine = KeyboardMonetizationEngine(context)
        val loaded = restartedEngine.getThemeUnlockRecord(themeKey)
        assertNotNull(loaded)
        assertEquals(themeKey, loaded!!.themeId)
        assertTrue(loaded.rewardVerified)
        assertEquals(unlockAt, loaded.unlockedAt)
        assertEquals(expectedExpiry, loaded.expiresAt)

        val checkTime = unlockAt + TimeUnit.DAYS.toMillis(2L)
        val stateAfterRestart = restartedEngine.getItemClaimState(
            uniqueItemId = themeKey,
            category = SectionCategory.THEME,
            isSelected = false,
            isVip = false,
            now = checkTime
        )
        assertTrue(stateAfterRestart.isUnlocked)
        assertEquals(TimeUnit.DAYS.toMillis(13L), stateAfterRestart.remainingMillis)
        assertEquals("13d left", stateAfterRestart.statusChipText)

        // Verify original timer was NOT reset by reading state
        assertEquals(expectedExpiry, restartedEngine.getThemeUnlockRecord(themeKey)?.expiresAt)
    }

    @Test
    fun independentTimersPerThemeAndAutoRelockAfter15Days() {
        val themeA = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[0].id)
        val themeB = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[1].id)
        val themeC = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[2].id)

        val t0 = 1_760_000_000_000L
        val tDay5 = t0 + TimeUnit.DAYS.toMillis(5L)
        val tDay16 = t0 + TimeUnit.DAYS.toMillis(16L)

        engine.saveThemeUnlockRecord(themeA, unlockedAtMs = t0, durationDays = 15)
        engine.saveThemeUnlockRecord(themeB, unlockedAtMs = tDay5, durationDays = 15)

        // At t0: A unlocked, B & C still locked
        assertTrue(engine.isThemeUnlockValid(themeA, isVip = false, now = t0))
        assertFalse(engine.isThemeUnlockValid(themeC, isVip = false, now = t0))

        // At day 16: A expired and auto-relocks; B still has 4 days remaining; C locked
        val relocked = engine.refreshAllThemeLocks(listOf(themeA, themeB, themeC), isVip = false, now = tDay16)
        assertEquals(1, relocked)
        assertFalse(engine.isThemeUnlockValid(themeA, isVip = false, now = tDay16))
        assertNull(engine.getThemeUnlockRecord(themeA))
        assertTrue(engine.isThemeUnlockValid(themeB, isVip = false, now = tDay16))
        assertFalse(engine.isThemeUnlockValid(themeC, isVip = false, now = tDay16))

        val expiredState = engine.getItemClaimState(
            uniqueItemId = themeA,
            category = SectionCategory.THEME,
            isSelected = false,
            isVip = false,
            now = tDay16
        )
        assertFalse(expiredState.isUnlocked)
        assertEquals("Watch Ad to Unlock", expiredState.actionButtonText)
    }

    @Test
    fun unverifiedOrTamperedRecordsStayLocked() {
        val prefs = context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE)
        val themeKey = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[3].id)
        val now = 1_760_000_000_000L
        val future = now + TimeUnit.DAYS.toMillis(30L)

        // Case 1: rewardVerified = false
        val unverifiedJson = JSONObject().apply {
            put("themeId", themeKey)
            put("rewardVerified", false)
            put("unlockedAt", now)
            put("expiresAt", future)
        }
        prefs.edit().putString(KeyboardMonetizationEngine.themeUnlockJsonKey(themeKey), unverifiedJson.toString()).commit()
        assertNull(engine.getThemeUnlockRecord(themeKey))
        assertFalse(engine.isThemeUnlockValid(themeKey, isVip = false, now = now))

        // Case 2: mismatched themeId copied from another theme
        val mismatchedJson = JSONObject().apply {
            put("themeId", "kb_theme_999")
            put("rewardVerified", true)
            put("unlockedAt", now)
            put("expiresAt", future)
        }
        prefs.edit().putString(KeyboardMonetizationEngine.themeUnlockJsonKey(themeKey), mismatchedJson.toString()).commit()
        assertFalse(engine.isThemeUnlockValid(themeKey, isVip = false, now = now))

        // Case 3: bare legacy item_until_ without verified JSON record
        prefs.edit()
            .remove(KeyboardMonetizationEngine.themeUnlockJsonKey(themeKey))
            .putLong("item_until_$themeKey", future)
            .commit()
        assertFalse(engine.isThemeUnlockValid(themeKey, isVip = false, now = now))
        assertTrue(engine.relockExpiredThemeIfNeeded(themeKey, now))
        assertEquals(0L, prefs.getLong("item_until_$themeKey", 0L))
    }

    @Test
    fun serverTimeMonotonicAnchorResistsDeviceClockRollback() {
        val themeKey = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[4].id)
        val serverT0 = 1_760_000_000_000L
        val elapsedT0 = 10_000L

        engine.recordTrustedServerTime(serverTimeMs = serverT0, elapsedRealtimeMs = elapsedT0, wallTimeMs = serverT0)
        engine.saveThemeUnlockRecord(themeKey, unlockedAtMs = serverT0, durationDays = 15)

        // Advance server-anchored monotonic clock by 16 days even though device wall clock rolled back 10 days
        val elapsedDay16 = elapsedT0 + TimeUnit.DAYS.toMillis(16L)
        val rolledBackWallClock = serverT0 - TimeUnit.DAYS.toMillis(10L)
        val trustedNow = engine.trustedNowMillis(wallTimeMs = rolledBackWallClock, elapsedRealtimeMs = elapsedDay16)
        assertTrue(trustedNow >= serverT0 + TimeUnit.DAYS.toMillis(16L))
        assertFalse(engine.isThemeUnlockValid(themeKey, isVip = false, now = trustedNow))
    }

    @Test
    fun verifiedVipUnlocksAllThemesAndIgnoresExpiredTimersWhileUnverifiedLocalVipIsRejected() {
        val prefs = context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE)
        val themeKey = MonetizationKeys.studioThemeKey(KeyboardThemesCatalog.allThemes[5].id)

        // Tamper raw local VIP boolean without verified source -> must be rejected
        prefs.edit()
            .putBoolean("kb_m3_vip_verified", true)
            .remove("kb_m3_vip_source")
            .commit()
        assertFalse(engine.isUserVip())
        assertFalse(engine.isThemeUnlockValid(themeKey, isVip = engine.isUserVip(), now = 1_760_000_000_000L))

        // Verified Firebase VIP -> unlocks all 90 themes even when individual timers expired
        val expiredTime = 1_760_000_000_000L
        engine.saveThemeUnlockRecord(themeKey, unlockedAtMs = expiredTime, durationDays = 15)
        val farFuture = expiredTime + TimeUnit.DAYS.toMillis(90L)
        engine.setUserVipVerified(true, KeyboardMonetizationEngine.VIP_SOURCE_FIREBASE)
        assertTrue(engine.isUserVip())

        for (theme in KeyboardThemesCatalog.allThemes) {
            val state = engine.getItemClaimState(
                uniqueItemId = MonetizationKeys.studioThemeKey(theme.id),
                category = SectionCategory.THEME,
                isSelected = false,
                isVip = true,
                now = farFuture
            )
            assertTrue(state.isUnlocked)
            assertEquals("VIP", state.statusChipText)
            assertEquals(Long.MAX_VALUE, state.remainingMillis)
        }
    }

    @Test
    fun mobileAdsInitGuardPreventsDuplicateAndVipInitialization() {
        KeyboardMonetizationEngine.resetMobileAdsInitFlagForTest()
        assertFalse(KeyboardMonetizationEngine.tryReserveMobileAdsInitForTest(isVip = true))
        assertFalse(KeyboardMonetizationEngine.isGlobalMobileAdsInitialized())

        assertTrue(KeyboardMonetizationEngine.tryReserveMobileAdsInitForTest(isVip = false))
        assertTrue(KeyboardMonetizationEngine.isGlobalMobileAdsInitialized())

        // Duplicate call rejected
        assertFalse(KeyboardMonetizationEngine.tryReserveMobileAdsInitForTest(isVip = false))
    }

    @Test
    fun adMobIdsAndDebugTestFallbackAreConfigured() {
        assertEquals("ca-app-pub-4131072313382717~3918316167", AdMobProductionIds.APP_ID)
        assertEquals("ca-app-pub-4131072313382717/8308987310", AdMobProductionIds.REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID)
        if (BuildConfig.DEBUG) {
            assertEquals(
                FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID,
                engine.resolveRewardedAdUnitId(AdMobProductionIds.REWARDED_AD_UNIT_ID, useTestFallback = false)
            )
        }
    }

    @Test
    fun themeUnlockRecordJsonRoundTripHandlesInvalidPayloads() {
        val original = ThemeUnlockRecord("kb_theme_101", true, 1000L, 2000L)
        val parsed = ThemeUnlockRecord.fromJson(original.toJson().toString())
        assertEquals(original, parsed)
        assertNull(ThemeUnlockRecord.fromJson(""))
        assertNull(ThemeUnlockRecord.fromJson("not-json"))
        assertNull(ThemeUnlockRecord.fromJson("""{"themeId":"kb_theme_101","rewardVerified":true,"unlockedAt":2000,"expiresAt":1000}"""))
    }
}
