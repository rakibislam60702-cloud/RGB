package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.LicenseUiState
import com.example.model.KeyboardSettings
import com.example.model.RgbEffect
import com.example.model.SwitchSoundProfile
import com.example.model.TouchTypingEffect
import com.example.ui.components.PureGlassyThemeConfig
import com.example.ui.components.buildCursorLoupeSnippet
import com.example.ui.components.buildSmartClipPopupCandidate
import com.example.ui.components.resolveKeyboardVisualState
import com.example.ui.theme.KeyboardThemesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardVisualStateTest {

    @Test
    fun vipIsGloballyUnlockedAndTouchResponseFollowsActiveMode() {
        val touchModeVisual = resolveKeyboardVisualState(
            hasLifetimeVip = false,
            isSevenDayTrialActive = false,
            requestedTouchAnimationEnabled = true
        )

        assertTrue(touchModeVisual.isVipUnlocked)
        assertFalse(touchModeVisual.isOnlyBlackForced)
        assertFalse(touchModeVisual.isTouchResponseBlocked)
        assertTrue(touchModeVisual.allowTouchResponseAnimation)
        assertTrue(touchModeVisual.isTopToolbarAlwaysVisible)
        assertTrue(touchModeVisual.isAllClearHiddenByDefault)
        assertTrue(touchModeVisual.isSpacebarCursorZoomGlowEnabled)
        assertEquals(Color(0xFF1F2024), touchModeVisual.boardBg)
        assertEquals(Color(0xFF36373B), touchModeVisual.keyBg)
        assertEquals(Color.Transparent, touchModeVisual.keyBorder)

        val vipRequested = KeyboardSettings(
            effect = RgbEffect.LIGHTNING_ARC,
            touchEffect = TouchTypingEffect.TOUCH_SHOCKWAVE_RING
        )
        val preservedTouch = touchModeVisual.toEffectiveSettings(vipRequested)
        assertEquals(RgbEffect.LIGHTNING_ARC, preservedTouch.effect)
        assertEquals(TouchTypingEffect.TOUCH_SHOCKWAVE_RING, preservedTouch.touchEffect)
    }

    @Test
    fun themeAndRgbMode_disableTouchResponseWhilePreservingThemeAndLifetimeVip() {
        val themeModeVisual = resolveKeyboardVisualState(
            hasLifetimeVip = true,
            isSevenDayTrialActive = false,
            requestedTouchAnimationEnabled = false
        )
        assertTrue(themeModeVisual.isVipUnlocked)
        assertFalse(themeModeVisual.isOnlyBlackForced)
        assertTrue(themeModeVisual.isTouchResponseBlocked)
        assertFalse(themeModeVisual.allowTouchResponseAnimation)
        assertTrue(themeModeVisual.isTopToolbarAlwaysVisible)
        assertTrue(themeModeVisual.isAllClearHiddenByDefault)
        assertTrue(themeModeVisual.isSpacebarCursorZoomGlowEnabled)

        val vipRequested = KeyboardSettings(
            effect = RgbEffect.LIGHTNING_ARC,
            touchEffect = TouchTypingEffect.TOUCH_MAGMA_EMBER
        )
        val themeEnforced = themeModeVisual.toEffectiveSettings(vipRequested)
        assertEquals(RgbEffect.LIGHTNING_ARC, themeEnforced.effect)
        assertEquals(TouchTypingEffect.NONE, themeEnforced.touchEffect)

        val expiredFreeLicense = LicenseUiState(
            isLifetimeUnlocked = false,
            isTrialExpired = true,
            remainingMillis = 0L,
            remainingSeconds = 0L
        )
        assertFalse(expiredFreeLicense.isLifetimeVip)
        assertFalse(expiredFreeLicense.hasVipAccess)
        assertFalse(expiredFreeLicense.isRgbThemesUnlocked)
        assertFalse(expiredFreeLicense.isAllUnlocked)
        assertTrue(expiredFreeLicense.isFreeStandardMode)
        assertFalse(expiredFreeLicense.isThemeItemUnlocked("kb_theme_1", isPermanentlyFree = false))
        assertTrue(expiredFreeLicense.isThemeItemUnlocked("custom_gallery", isPermanentlyFree = true))

        val verifiedVipLicense = LicenseUiState(
            isLifetimeUnlocked = true,
            isTrialExpired = false
        )
        assertTrue(verifiedVipLicense.isLifetimeVip)
        assertTrue(verifiedVipLicense.hasVipAccess)
        assertTrue(verifiedVipLicense.isRgbThemesUnlocked)
        assertTrue(verifiedVipLicense.isAllUnlocked)
        assertFalse(verifiedVipLicense.isFreeStandardMode)
        assertTrue(verifiedVipLicense.isThemeItemUnlocked("kb_theme_1", isPermanentlyFree = false))
    }

    @Test
    fun smartClipPopup_prioritizesNewestAndNeverRepeatsDismissedKeys() {
        val copyOlderShotNewer = buildSmartClipPopupCandidate(
            copiedText = "Hello Rakib",
            copiedAtMs = 1_000L,
            screenshotUri = "content://media/external/images/media/42",
            screenshotAtMs = 2_000L,
            dismissedKeys = emptySet()
        )
        assertNotNull(copyOlderShotNewer)
        assertTrue(copyOlderShotNewer!!.isScreenshot)
        assertEquals("SHOT:content://media/external/images/media/42", copyOlderShotNewer.key)

        val copyNewerShotOlder = buildSmartClipPopupCandidate(
            copiedText = "Latest copy",
            copiedAtMs = 3_000L,
            screenshotUri = "content://media/external/images/media/42",
            screenshotAtMs = 2_000L,
            dismissedKeys = emptySet()
        )
        assertNotNull(copyNewerShotOlder)
        assertFalse(copyNewerShotOlder!!.isScreenshot)
        assertEquals("Latest copy", copyNewerShotOlder.copiedText)

        // Once dismissed on typing or tap, the same clip key must never repeat
        val afterDismissBoth = buildSmartClipPopupCandidate(
            copiedText = "Latest copy",
            copiedAtMs = 3_000L,
            screenshotUri = "content://media/external/images/media/42",
            screenshotAtMs = 2_000L,
            dismissedKeys = setOf(
                "COPY:Latest copy",
                "SHOT:content://media/external/images/media/42"
            )
        )
        assertNull(afterDismissBoth)

        // Blank inputs produce no popup
        assertNull(
            buildSmartClipPopupCandidate(
                copiedText = "   ",
                copiedAtMs = 5_000L,
                screenshotUri = "",
                screenshotAtMs = 5_000L,
                dismissedKeys = emptySet()
            )
        )
    }

    @Test
    fun cursorLoupeSnippet_extractsWindowClampsBoundsAndNormalizesNewlines() {
        val sample = "0123456789ABCDEFGHIJabcdefghij"
        val middle = buildCursorLoupeSnippet(sample, cursorPos = 15, radiusChars = 7)
        assertEquals("89ABCDE", middle.beforeCursor)
        assertEquals("FGHIJab", middle.afterCursor)
        assertEquals("89ABCDEFGHIJab", middle.surroundingText)
        assertEquals(7, middle.cursorIndexInSnippet)

        val clampedLow = buildCursorLoupeSnippet("hello\nworld", cursorPos = -4, radiusChars = 7)
        assertEquals("", clampedLow.beforeCursor)
        assertEquals("hello w", clampedLow.afterCursor)

        val clampedHigh = buildCursorLoupeSnippet("hello\nworld", cursorPos = 999, radiusChars = 7)
        assertEquals("o world", clampedHigh.beforeCursor)
        assertEquals("", clampedHigh.afterCursor)

        val emptyText = buildCursorLoupeSnippet("", cursorPos = 0, radiusChars = 7)
        assertEquals("", emptyText.beforeCursor)
        assertEquals("Zara Keyboard", emptyText.afterCursor)
    }

    @Test
    fun defaultBrightnessBalanceIs63PercentAndGlassThemeUsesPureWhiteText() {
        assertEquals(
            0.63f,
            CustomBackgroundManager.dimAlphaToBrightness(CustomBackgroundManager.DEFAULT_DIM_ALPHA),
            0.005f
        )
        assertEquals(CustomBackgroundManager.DEFAULT_DIM_ALPHA, CustomPhotoTheme().dimAlpha, 0.0001f)
        assertEquals(63f, PureGlassyThemeConfig().brightnessPercent, 0.01f)

        val glass = KeyboardThemesCatalog.glassEffectTheme
        assertEquals(101, glass.id)
        assertTrue(glass.isGlassEffect)
        assertEquals(0xFFF8FAFC, glass.keyText)
        assertTrue(glass.keyBorder != 0L)
        assertTrue(KeyboardSettings().showKeyBorders)

        val borderlessSettings = KeyboardSettings(
            showKeyBorders = false,
            effect = RgbEffect.LIGHTNING_ARC,
            touchEffect = TouchTypingEffect.TOUCH_SPARK
        )
        val touchBorderless = resolveKeyboardVisualState(
            hasLifetimeVip = true,
            isSevenDayTrialActive = false,
            requestedTouchAnimationEnabled = true
        ).toEffectiveSettings(borderlessSettings)
        assertFalse(touchBorderless.showKeyBorders)

        val themeBorderless = resolveKeyboardVisualState(
            hasLifetimeVip = true,
            isSevenDayTrialActive = false,
            requestedTouchAnimationEnabled = false
        ).toEffectiveSettings(borderlessSettings)
        assertFalse(themeBorderless.showKeyBorders)
    }

    @Test
    fun typingSoundDefaultsToSilentOffAt75PercentVolumeWithSilentDelete() {
        val defaults = KeyboardSettings()
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.DEFAULT_PROFILE)
        assertEquals(SwitchSoundProfile.SILENT, defaults.switchSound)
        assertEquals(SwitchSoundProfile.MECHANICAL_BROWN, SwitchSoundProfile.DEFAULT_ENABLED_PROFILE)
        assertEquals(75f, defaults.soundVolumePercent, 0.01f)
        assertTrue(defaults.muteSoundOnDelete)
        assertTrue(SwitchSoundProfile.entries.contains(SwitchSoundProfile.MECHANICAL_BROWN))
        assertTrue(SwitchSoundProfile.playableEntries.contains(SwitchSoundProfile.MECHANICAL_BROWN))
        assertEquals(50, SwitchSoundProfile.playableEntries.size)
        assertEquals("Mute / Off", SwitchSoundProfile.SILENT.displayName)
        assertEquals("Mechanical Brown", SwitchSoundProfile.MECHANICAL_BROWN.displayName)
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.fromSavedName("COMPUTER_MECHANICAL"))
    }
}
