package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.KeyboardMonetizationEngine
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.model.AppUiLanguage
import com.example.model.SwitchSoundProfile
import com.example.model.TouchTypingEffect
import com.example.model.appStringsFor
import com.example.viewmodel.StudioViewModel
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpecialEffectsDoubleAdAndSettingsTest {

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
    fun all70SpecialEffectsStartLockedWithWatch2AdsLabel() {
        val special = TouchTypingEffect.specialEffects
        assertEquals(70, special.size)
        val now = 1_760_000_000_000L

        for (fx in special) {
            val key = MonetizationKeys.touchEffectKey(fx)
            val cat = MonetizationKeys.touchEffectCategory(fx)
            assertEquals(SectionCategory.SPECIAL_EFFECT, cat)
            val state = engine.getItemClaimState(
                uniqueItemId = key,
                category = cat,
                isSelected = false,
                isVip = false,
                now = now
            )
            assertFalse("Effect ${fx.id} must start locked", state.isUnlocked)
            assertEquals(0, state.watchedAds)
            assertEquals(2, state.requiredAds)
            assertEquals(15, state.durationDays)
            assertEquals("Watch 2 Ads", state.actionButtonText)
            assertEquals("Watch 2 Ads", state.statusChipText)
        }
    }

    @Test
    fun firstAdPersistsAcrossRestart_andDuplicateSessionIsIgnored() {
        val fx = TouchTypingEffect.specialEffects[0]
        val key = MonetizationKeys.touchEffectKey(fx)
        val t0 = 1_760_000_000_000L

        val (unlocked1, msg1) = engine.recordSpecialEffectAdReward(
            effectKey = key,
            showSessionId = "session-ad-1",
            nowMs = t0
        )
        assertFalse("1st ad must NOT unlock the effect", unlocked1)
        assertEquals("1/2 Ads Completed", msg1)

        // Duplicate callback with same showSessionId must NOT unlock or increment
        val (unlockedDup, msgDup) = engine.recordSpecialEffectAdReward(
            effectKey = key,
            showSessionId = "session-ad-1",
            nowMs = t0 + 1_000L
        )
        assertFalse("Duplicate reward callback must NOT count as 2nd ad", unlockedDup)
        assertEquals("1/2 Ads Completed", msgDup)

        // Simulate app restart
        val restarted = KeyboardMonetizationEngine(context)
        val stateAfterRestart = restarted.getItemClaimState(
            uniqueItemId = key,
            category = SectionCategory.SPECIAL_EFFECT,
            isSelected = false,
            isVip = false,
            now = t0 + TimeUnit.HOURS.toMillis(2L)
        )
        assertFalse(stateAfterRestart.isUnlocked)
        assertEquals(1, stateAfterRestart.watchedAds)
        assertEquals("1/2 Ads Completed", stateAfterRestart.statusChipText)
        assertEquals("1/2 Ads Completed", stateAfterRestart.actionButtonText)
        val record = restarted.getSpecialEffectUnlockRecord(key)
        assertNotNull(record)
        assertEquals(1, record!!.adsCompleted)
        assertFalse(record.rewardVerified)
        assertEquals(0L, record.expiresAt)
    }

    @Test
    fun secondAdUnlocksExact15DaysAndDoesNotAffectOtherEffects() {
        val fxA = TouchTypingEffect.specialEffects[0]
        val fxB = TouchTypingEffect.specialEffects[1]
        val keyA = MonetizationKeys.touchEffectKey(fxA)
        val keyB = MonetizationKeys.touchEffectKey(fxB)
        val t0 = 1_760_000_000_000L
        val tSecondAd = t0 + TimeUnit.MINUTES.toMillis(5L)
        val expectedExpiry = tSecondAd + TimeUnit.HOURS.toMillis(360L) // exact 15 days = 360 hours

        engine.recordSpecialEffectAdReward(keyA, showSessionId = "fxA-1", nowMs = t0)
        val (unlocked2, msg2) = engine.recordSpecialEffectAdReward(keyA, showSessionId = "fxA-2", nowMs = tSecondAd)
        assertTrue("2nd ad must unlock effect A", unlocked2)
        assertEquals("Unlocked – 15 Days Remaining", msg2)

        // Restart persistence check
        val restarted = KeyboardMonetizationEngine(context)
        val recordA = restarted.getSpecialEffectUnlockRecord(keyA)
        assertNotNull(recordA)
        assertTrue(recordA!!.rewardVerified)
        assertEquals(tSecondAd, recordA.unlockedAt)
        assertEquals(expectedExpiry, recordA.expiresAt)

        val stateA = restarted.getItemClaimState(
            uniqueItemId = keyA,
            category = SectionCategory.SPECIAL_EFFECT,
            isSelected = false,
            isVip = false,
            now = tSecondAd
        )
        assertTrue(stateA.isUnlocked)
        assertEquals(TimeUnit.HOURS.toMillis(360L), stateA.remainingMillis)
        assertEquals("Unlocked – 15 Days Remaining", stateA.statusChipText)
        assertEquals("Apply", stateA.actionButtonText)

        // Timer is anchored strictly to the 2nd ad and does not reset on later rewards/reads
        val tLater = tSecondAd + TimeUnit.DAYS.toMillis(3L)
        val stateALater = restarted.getItemClaimState(
            uniqueItemId = keyA,
            category = SectionCategory.SPECIAL_EFFECT,
            isSelected = false,
            isVip = false,
            now = tLater
        )
        assertTrue(stateALater.isUnlocked)
        assertEquals("Unlocked – 12 Days Remaining", stateALater.statusChipText)
        assertEquals(expectedExpiry, restarted.getSpecialEffectUnlockRecord(keyA)?.expiresAt)

        // Other effect remains completely locked
        val stateB = restarted.getItemClaimState(
            uniqueItemId = keyB,
            category = SectionCategory.SPECIAL_EFFECT,
            isSelected = false,
            isVip = false,
            now = tSecondAd
        )
        assertFalse("Effect B must remain locked independently of Effect A", stateB.isUnlocked)
        assertEquals(0, stateB.watchedAds)
        assertEquals("Watch 2 Ads", stateB.statusChipText)
    }

    @Test
    fun after15Days_effectAutoRelocksWithExpiredMessage_andRequires2NewAds() {
        val fx = TouchTypingEffect.specialEffects[2]
        val key = MonetizationKeys.touchEffectKey(fx)
        val t0 = 1_760_000_000_000L
        val tExpired = t0 + TimeUnit.HOURS.toMillis(360L) + 1_000L

        engine.recordSpecialEffectAdReward(key, showSessionId = "s1", nowMs = t0)
        engine.recordSpecialEffectAdReward(key, showSessionId = "s2", nowMs = t0)
        assertTrue(engine.isSpecialEffectUnlocked(key, isVip = false, now = t0))

        // Sweep locks after 15 days
        val relocked = engine.refreshAllSpecialEffectLocks(listOf(key), isVip = false, now = tExpired)
        assertEquals(1, relocked)
        assertFalse(engine.isSpecialEffectUnlocked(key, isVip = false, now = tExpired))

        val expiredState = engine.getItemClaimState(
            uniqueItemId = key,
            category = SectionCategory.SPECIAL_EFFECT,
            isSelected = false,
            isVip = false,
            now = tExpired
        )
        assertFalse(expiredState.isUnlocked)
        assertEquals(0, expiredState.watchedAds)
        assertEquals("Expired – Watch 2 Ads Again", expiredState.statusChipText)
        assertEquals("Expired – Watch 2 Ads Again", expiredState.actionButtonText)

        // Require 2 brand new completed ads to unlock again
        val (afterFirstNew, firstNewMsg) = engine.recordSpecialEffectAdReward(key, showSessionId = "s3", nowMs = tExpired)
        assertFalse(afterFirstNew)
        assertEquals("1/2 Ads Completed", firstNewMsg)

        val (afterSecondNew, secondNewMsg) = engine.recordSpecialEffectAdReward(key, showSessionId = "s4", nowMs = tExpired + 10_000L)
        assertTrue(afterSecondNew)
        assertEquals("Unlocked – 15 Days Remaining", secondNewMsg)
    }

    @Test
    fun adminVipUnlocksAll70SpecialEffectsWithoutAds() {
        val t0 = 1_760_000_000_000L
        for (fx in TouchTypingEffect.specialEffects) {
            val key = MonetizationKeys.touchEffectKey(fx)
            val state = engine.getItemClaimState(
                uniqueItemId = key,
                category = SectionCategory.SPECIAL_EFFECT,
                isSelected = false,
                isVip = true,
                now = t0
            )
            assertTrue("Admin VIP must unlock ${fx.id}", state.isUnlocked)
            assertEquals("VIP", state.statusChipText)
            assertEquals("Apply", state.actionButtonText)
        }
    }

    @Test
    fun settingsFreeSoundProfiles_includeAll5QuickProfiles_andStringsHaveNoVipUpsell() {
        val expected = setOf(
            SwitchSoundProfile.SILENT,
            SwitchSoundProfile.MECHANICAL_BLUE,
            SwitchSoundProfile.MECHANICAL_BROWN,
            SwitchSoundProfile.LAPTOP_PREMIUM,
            SwitchSoundProfile.ZARA_SIGNATURE
        )
        assertEquals(expected, StudioViewModel.SETTINGS_FREE_SOUND_PROFILES)

        for (lang in AppUiLanguage.entries) {
            val strings = appStringsFor(lang)
            assertFalse("settingsSubtitle for $lang must not mention VIP", strings.settingsSubtitle.contains("VIP", ignoreCase = true))
            assertFalse("settingsSectionVip for $lang must not mention VIP", strings.settingsSectionVip.contains("VIP", ignoreCase = true))
        }
    }
}
