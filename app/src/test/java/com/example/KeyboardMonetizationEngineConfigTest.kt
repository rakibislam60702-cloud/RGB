package com.example

import com.example.data.AdMobProductionIds
import com.example.data.BannerPresetCatalog
import com.example.data.FinalKeyboardAndAdsFix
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

        assertFalse(SectionCategory.AI_FEATURE.requiresAd)
        assertEquals(0, SectionCategory.AI_FEATURE.defaultAdsRequired)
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
            SectionCategory.CUSTOM_BACKGROUND,
            MonetizationKeys.bannerPresetCategory(BannerPresetCatalog.PRESET_CUTE_CARTOON)
        )
        assertEquals(
            SectionCategory.CUSTOM_BACKGROUND,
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

    @Test
    fun finalKeyboardAndAdsFix_enforcesFreeCategoriesAdIdsAndPreviewSanitization() {
        assertEquals("ca-app-pub-4131072313382717/8308987310", FinalKeyboardAndAdsFix.REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", FinalKeyboardAndAdsFix.FALLBACK_TEST_REWARDED_ID)

        assertTrue(FinalKeyboardAndAdsFix.isItemFree(SectionCategory.CUSTOM_BACKGROUND))
        assertTrue(FinalKeyboardAndAdsFix.isItemFree(SectionCategory.STICKER))
        assertTrue(FinalKeyboardAndAdsFix.isItemFree(SectionCategory.EMOJI))
        assertFalse(FinalKeyboardAndAdsFix.isItemFree(SectionCategory.TOUCH_EFFECT))
        assertFalse(FinalKeyboardAndAdsFix.isItemFree(SectionCategory.THEME))

        assertFalse(FinalKeyboardAndAdsFix.shouldShowAdForItem(SectionCategory.CUSTOM_BACKGROUND, isVip = false))
        assertFalse(FinalKeyboardAndAdsFix.shouldShowAdForItem(SectionCategory.AI_FEATURE, isVip = false))
        assertFalse(FinalKeyboardAndAdsFix.shouldShowAdForItem(SectionCategory.AI_FEATURE, isVip = true))

        val longText = "A".repeat(250)
        val sanitized = FinalKeyboardAndAdsFix.sanitizePreviewText(longText)
        assertEquals(183, sanitized.length)
        assertTrue(sanitized.endsWith("..."))
        assertEquals("", FinalKeyboardAndAdsFix.sanitizePreviewText("   "))
    }

    @Test
    fun finalProductionKeyboardSuite_enforcesFreeCategoriesAdIdsAndCleanLabel() {
        assertEquals(
            "ca-app-pub-4131072313382717/8308987310",
            com.example.data.FinalProductionKeyboardSuite.REWARDED_AD_UNIT_ID
        )
        assertEquals(
            "ca-app-pub-3940256099942544/5224354917",
            com.example.data.FinalProductionKeyboardSuite.FALLBACK_TEST_REWARDED_ID
        )
        assertEquals("Zara Keyboard", com.example.data.FinalProductionKeyboardSuite.getCleanInputMethodLabel())

        assertTrue(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Photo"))
        assertTrue(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Banner"))
        assertTrue(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Custom Background"))
        assertTrue(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Sticker"))
        assertTrue(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Emoji"))
        assertFalse(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Touch FX"))
        assertFalse(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("Theme"))
        assertFalse(com.example.data.FinalProductionKeyboardSuite.isAlwaysFreeCategory("AI Feature"))

        assertFalse(com.example.data.FinalProductionKeyboardSuite.shouldShowAd("Banner", isVip = false))
        assertFalse(com.example.data.FinalProductionKeyboardSuite.shouldShowAd("Photo", isVip = false))
        assertTrue(com.example.data.FinalProductionKeyboardSuite.shouldShowAd("Touch FX", isVip = false))
        assertFalse(com.example.data.FinalProductionKeyboardSuite.shouldShowAd("Touch FX", isVip = true))
    }

    @Test
    fun fullAndFinalKeyboardEngine_enforcesFreeCategoriesAdIdsAndCleanLabel() {
        assertEquals(
            "ca-app-pub-4131072313382717/8308987310",
            com.example.data.FullAndFinalKeyboardEngine.REWARDED_AD_UNIT_ID
        )
        assertEquals(
            "ca-app-pub-3940256099942544/5224354917",
            com.example.data.FullAndFinalKeyboardEngine.FALLBACK_TEST_REWARDED_ID
        )
        assertEquals("Zara Keyboard", com.example.data.FullAndFinalKeyboardEngine.getInputMethodDisplayName())

        assertTrue(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Photo"))
        assertTrue(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Banner"))
        assertTrue(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Background"))
        assertTrue(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Sticker"))
        assertTrue(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Emoji"))
        assertFalse(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Touch FX"))
        assertFalse(com.example.data.FullAndFinalKeyboardEngine.isFreeCategory("Theme"))
    }

    @Test
    fun fullAndFinalVoiceAndKeyboardEngine_exposesCleanLabelAndIdleState() {
        assertEquals(
            "Zara Keyboard",
            com.example.data.FullAndFinalVoiceAndKeyboardEngine.getCleanInputMethodLabel()
        )
        assertFalse(
            com.example.data.FullAndFinalVoiceAndKeyboardEngine.isVoiceCurrentlyListening()
        )
    }
}
