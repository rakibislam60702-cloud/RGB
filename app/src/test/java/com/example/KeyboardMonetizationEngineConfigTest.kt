package com.example

import com.example.data.AdMobProductionIds
import com.example.data.BannerPresetCatalog
import com.example.data.FirebaseAppRules
import com.example.data.ItemClaimState
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.data.StartupStatus
import com.example.model.LanguageCatalog
import com.example.model.TouchTypingEffect
import com.example.ui.components.defaultItemClaimState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardMonetizationEngineConfigTest {

    @Test
    fun adMobProductionIdsMatchExpectedValues() {
        assertEquals("ca-app-pub-4131072313382717~3918316167", AdMobProductionIds.APP_ID)
        assertEquals("ca-app-pub-4131072313382717/8308987310", AdMobProductionIds.REWARDED_AD_UNIT_ID)
    }

    @Test
    fun sectionCategoriesEnforceFreeVsAdRulesAndInitialTrialDays() {
        assertFalse(SectionCategory.STICKER.requiresAd)
        assertFalse(SectionCategory.EMOJI.requiresAd)
        assertFalse(SectionCategory.CUSTOM_BACKGROUND.requiresAd)

        assertTrue(SectionCategory.AI_FEATURE.requiresAd)
        assertEquals(3, SectionCategory.AI_FEATURE.defaultAdsRequired)
        assertEquals(3, SectionCategory.ROMANCE_BENGALI.defaultAdsRequired)
        assertEquals(3, SectionCategory.TRIAL_TOUCH_EFFECT.initialFreeDays)
        assertEquals(1, SectionCategory.TRIAL_TOUCH_EFFECT.defaultAdsRequired)
        assertEquals(1, SectionCategory.SOUND_EFFECT.defaultAdsRequired)
        assertEquals(15, SectionCategory.THEME.defaultUnlockDays)
    }

    @Test
    fun firebaseAppRulesFormatsStrikeOfferAndCategoryOverrides() {
        val defaultRules = FirebaseAppRules()
        assertEquals(1999, defaultRules.strikePriceInr)
        assertEquals(199, defaultRules.offerPriceInr)
        assertEquals("Rs1999", defaultRules.formattedStrikePrice())
        assertEquals("Rs199", defaultRules.formattedOfferPrice())

        val rules = FirebaseAppRules(
            appLocked = false,
            lockMessage = "Locked",
            strikePriceInr = 2499,
            offerPriceInr = 199,
            adsPerCategory = mapOf(SectionCategory.THEME.name to 2),
            daysPerCategory = mapOf(SectionCategory.THEME.name to 21)
        )
        assertEquals("Rs2499", rules.formattedStrikePrice())
        assertEquals("Rs199", rules.formattedOfferPrice())
        assertEquals(2, rules.requiredAds(SectionCategory.THEME))
        assertEquals(21, rules.unlockDays(SectionCategory.THEME))
        assertEquals(0, rules.requiredAds(SectionCategory.EMOJI))
        assertEquals(0, rules.unlockDays(SectionCategory.STICKER))
    }

    @Test
    fun monetizationKeysAndDefaultClaimStateMatchPolicy() {
        assertEquals("ai_hub", MonetizationKeys.AI_HUB_ITEM_ID)
        assertEquals(LanguageCatalog.BANGLISH_ID, MonetizationKeys.BANGLISH_ITEM_ID)
        assertEquals(
            SectionCategory.TRIAL_TOUCH_EFFECT,
            MonetizationKeys.touchEffectCategory(TouchTypingEffect.TOUCH_SHOCKWAVE_RING)
        )
        assertEquals(
            SectionCategory.TOUCH_EFFECT,
            MonetizationKeys.touchEffectCategory(TouchTypingEffect.TOUCH_MAGMA_EMBER)
        )
        assertEquals(
            SectionCategory.TRIAL_TOUCH_EFFECT,
            MonetizationKeys.bannerPresetCategory(BannerPresetCatalog.PRESET_CUTE_CARTOON)
        )
        assertEquals(
            SectionCategory.THEME,
            MonetizationKeys.bannerPresetCategory(BannerPresetCatalog.PRESET_CYBER_DRAGON_FIRE)
        )

        val lockedTheme = defaultItemClaimState(SectionCategory.THEME, isSelected = false, isVip = false)
        assertFalse(lockedTheme.isUnlocked)
        assertEquals("Watch Ad 0/1 (15d)", lockedTheme.actionButtonText)

        val vipTheme = defaultItemClaimState(SectionCategory.THEME, isSelected = false, isVip = true)
        assertTrue(vipTheme.isUnlocked)
        assertEquals("VIP", vipTheme.statusChipText)

        val freeBg = defaultItemClaimState(SectionCategory.CUSTOM_BACKGROUND, isSelected = true, isVip = false)
        assertTrue(freeBg.isUnlocked)
        assertEquals("Active ✓", freeBg.actionButtonText)
    }

    @Test
    fun startupStatusAndItemClaimStateHoldExpectedValues() {
        val blocked = StartupStatus.Blocked("No Internet. Please turn on internet.")
        assertEquals("No Internet. Please turn on internet.", blocked.reason)

        val claim = ItemClaimState(
            isUnlocked = false,
            isSelected = false,
            showLiveAnimation = false,
            showPreviewBannerOnly = true,
            watchedAds = 1,
            requiredAds = 3,
            durationDays = 15,
            remainingMillis = 0L,
            actionButtonText = "Watch Ad 1/3 (15d)",
            statusChipText = "1/3 Ads • 15d"
        )
        assertFalse(claim.isUnlocked)
        assertTrue(claim.showPreviewBannerOnly)
    }
}
