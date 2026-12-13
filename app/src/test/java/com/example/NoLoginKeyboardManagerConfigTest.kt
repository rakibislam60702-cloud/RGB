package com.example

import com.example.data.AdMobConfig
import com.example.data.EntryState
import com.example.data.ItemLockState
import com.example.data.KeyboardFeatureType
import com.example.data.RemoteControlConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoLoginKeyboardManagerConfigTest {

    @Test
    fun adMobIdsMatchConfiguredUnit() {
        assertEquals("ca-app-pub-4131072313382717~3918316167", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-4131072313382717/8308987310", AdMobConfig.REWARDED_AD_UNIT_ID)
    }

    @Test
    fun nonAdFeaturesNeverRequireAdsAndMarkedAnimHasFreeDays() {
        assertFalse(KeyboardFeatureType.STICKER.adRequired)
        assertFalse(KeyboardFeatureType.EMOJI.adRequired)
        assertFalse(KeyboardFeatureType.CUSTOM_BACKGROUND.adRequired)

        assertTrue(KeyboardFeatureType.AI_FEATURE.adRequired)
        assertEquals(3, KeyboardFeatureType.AI_FEATURE.defaultAds)
        assertEquals(3, KeyboardFeatureType.ROMANCE_BENGALI.defaultAds)
        assertEquals(3, KeyboardFeatureType.MARKED_ANIMATION.freeDaysOnInstall)
    }

    @Test
    fun remoteControlConfigResolvesOverridesAndLifetimePrice() {
        val cfg = RemoteControlConfig(
            appLocked = false,
            lockMessage = "Locked",
            lifetimePriceRupees = 349,
            adsRequiredMap = mapOf(KeyboardFeatureType.THEME to 2),
            daysMap = mapOf(KeyboardFeatureType.THEME to 30)
        )
        assertEquals("Rs_349", cfg.lifetimePriceText())
        assertEquals(2, cfg.adsCountFor(KeyboardFeatureType.THEME))
        assertEquals(30, cfg.daysFor(KeyboardFeatureType.THEME))
        assertEquals(0, cfg.adsCountFor(KeyboardFeatureType.EMOJI))
        assertEquals(0, cfg.daysFor(KeyboardFeatureType.STICKER))
    }

    @Test
    fun entryStateAndItemLockStateConstructCleanly() {
        val blocked = EntryState.Blocked("No Internet. Please turn on internet.")
        assertTrue(blocked is EntryState.Blocked)
        val itemState = ItemLockState(
            unlocked = false,
            showAnimation = false,
            showPreviewBannerOnly = true,
            adsWatched = 1,
            adsNeeded = 3,
            remainingMillis = 0L,
            badgeLabel = "LOCKED (1/3)"
        )
        assertFalse(itemState.unlocked)
        assertTrue(itemState.showPreviewBannerOnly)
    }
}
