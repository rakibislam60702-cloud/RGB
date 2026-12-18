package com.example

import com.example.data.BannerPresetCatalog
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.model.KeyboardSettings
import com.example.model.TouchEffectCategory
import com.example.model.TouchEffectVisualStyle
import com.example.model.TouchTypingEffect
import com.example.rgbkeyboard.SpecialTouchEffectsRenderer
import com.example.rgbkeyboard.SpecialTouchSlotPool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecialTouchEffectsPackTest {

    private val expectedSpecialEffects = listOf(
        TouchTypingEffect.SPECIAL_AURORA_RIPPLE,
        TouchTypingEffect.SPECIAL_LIQUID_GLASS_PRESS,
        TouchTypingEffect.SPECIAL_JELLY_FLEX,
        TouchTypingEffect.SPECIAL_ELECTRIC_TRACE,
        TouchTypingEffect.SPECIAL_INK_BLOOM,
        TouchTypingEffect.SPECIAL_HOLO_PRISM,
        TouchTypingEffect.SPECIAL_MAGNETIC_ORBIT,
        TouchTypingEffect.SPECIAL_EMBER_GLOW,
        TouchTypingEffect.SPECIAL_SOFT_SPRING,
        TouchTypingEffect.SPECIAL_PIXEL_BURST
    )

    @Test
    fun `special effects live strictly inside TouchEffectCategory SPECIAL_EFFECTS without altering existing 208 catalog`() {
        val specialList = TouchTypingEffect.byCategory(TouchEffectCategory.SPECIAL_EFFECTS)
        assertEquals(10, specialList.size)
        assertEquals(expectedSpecialEffects, specialList)
        assertEquals(10, specialList.map { it.id }.distinct().size)
        assertEquals(10, specialList.map { it.visualStyle }.distinct().size)

        // Existing 208 Touch Response effects & categories remain completely untouched
        val allStandardTouch = TouchTypingEffect.byCategory(TouchEffectCategory.ALL)
        assertEquals(208, allStandardTouch.size)
        assertEquals(208, TouchTypingEffect.activeEffects.size)

        val nonSpecialCategories = listOf(
            TouchEffectCategory.ALL,
            TouchEffectCategory.AI_NEURAL,
            TouchEffectCategory.QUANTUM_SPACE,
            TouchEffectCategory.CYBER_LASER,
            TouchEffectCategory.PLASMA_ELEMENTAL,
            TouchEffectCategory.PRISM_CHRONO
        )
        nonSpecialCategories.forEach { cat ->
            val items = TouchTypingEffect.byCategory(cat)
            specialList.forEach { specialFx ->
                assertFalse(
                    "Special effect ${specialFx.id} leaked into $cat",
                    items.contains(specialFx)
                )
            }
        }
    }

    @Test
    fun `all 10 special effects are strictly free with zero ads, zero VIP gate, and expired-trial immunity`() {
        val expiredState = LicenseUiState(
            isTrialExpired = true,
            remainingMillis = 0L,
            remainingSeconds = 0L,
            isLifetimeUnlocked = false
        )

        expectedSpecialEffects.forEach { fx ->
            assertTrue("Expected isSpecialEffect=true for ${fx.id}", fx.isSpecialEffect)
            assertFalse("Expected isVipEffect=false for ${fx.id}", fx.isVipEffect)

            val monetizationCat = MonetizationKeys.touchEffectCategory(fx)
            assertFalse("${fx.id} must not require any ad", monetizationCat.requiresAd)
            assertEquals(0, monetizationCat.defaultAdsRequired)
            assertEquals(0, monetizationCat.defaultUnlockDays)
            assertFalse(
                "${fx.id} must never trigger ad dialog",
                FinalKeyboardAndAdsFix.shouldShowAdForItem(monetizationCat, isVip = false)
            )
            assertTrue(
                "${fx.id} must remain unlocked even if trial expires",
                expiredState.isThemeItemUnlocked(fx.id, isPermanentlyFree = !fx.isVipEffect)
            )

            // Persistence & preset lookup safety
            assertEquals(fx, TouchTypingEffect.fromSavedName(fx.name))
            assertEquals(fx, TouchTypingEffect.fromSavedName(fx.id))
            assertNotNull(BannerPresetCatalog.defaultBannerForTouchEffect(fx))
        }
    }

    @Test
    fun `only a single touch effect can be active at a time in KeyboardSettings`() {
        var settings = KeyboardSettings()
        assertEquals(TouchTypingEffect.TOUCH_SHOCKWAVE_RING, settings.touchEffect)

        settings = settings.copy(touchEffect = TouchTypingEffect.SPECIAL_AURORA_RIPPLE)
        assertEquals(TouchTypingEffect.SPECIAL_AURORA_RIPPLE, settings.touchEffect)

        settings = settings.copy(touchEffect = TouchTypingEffect.SPECIAL_SOFT_SPRING)
        assertEquals(TouchTypingEffect.SPECIAL_SOFT_SPRING, settings.touchEffect)

        settings = settings.copy(touchEffect = TouchTypingEffect.NONE)
        assertEquals(TouchTypingEffect.NONE, settings.touchEffect)
    }

    @Test
    fun `slot pool enforces zero idle animation, non-restarting hold, and clean release or cancel decay`() {
        val pool = SpecialTouchSlotPool()
        val style = TouchEffectVisualStyle.AURORA_RIPPLE

        // 1. Zero idle animations before first press
        assertFalse(pool.hasActiveAnimations(style, 1000L))

        // 2. Press key -> starts animation cleanly
        pool.onKeyDown("a", 10f, 20f, 110f, 140f, 12f, 1, 0, 1000L)
        assertTrue(pool.hasActiveAnimations(style, 1010L))
        assertEquals(1000L, pool.findSlot("a")?.pressedAtMs)

        // 3. Re-sending key down while still held must NOT restart pressedAtMs
        pool.onKeyDown("a", 10f, 20f, 110f, 140f, 12f, 1, 0, 1050L)
        assertEquals(1000L, pool.findSlot("a")?.pressedAtMs)

        // 4. Holding beyond settle duration stops frame wakeups until released (no infinite hold loop)
        val settleMs = SpecialTouchEffectsRenderer.heldSettleDurationMs(style)
        assertFalse(pool.hasActiveAnimations(style, 1000L + settleMs + 25L))

        // 5. Releasing starts clean fade-out and expires after releaseDecayDurationMs
        val releaseAt = 1500L
        pool.onKeyRelease("a", releaseAt)
        assertTrue(pool.hasActiveAnimations(style, releaseAt + 20L))

        val decayMs = SpecialTouchEffectsRenderer.releaseDecayDurationMs(style)
        assertFalse(pool.hasActiveAnimations(style, releaseAt + decayMs + 5L))
        assertEquals(null, pool.findSlot("a"))

        // 6. ACTION_CANCEL releases held keys cleanly
        pool.onKeyDown("s", 120f, 20f, 220f, 140f, 12f, 1, 1, 2000L)
        assertTrue(pool.hasActiveAnimations(style, 2010L))
        pool.onCancelAll(2050L)
        assertEquals(2050L, pool.findSlot("s")?.releasedAtMs)
        assertFalse(pool.hasActiveAnimations(style, 2050L + decayMs + 5L))
    }

    @Test
    fun `deformation physics match each effect spec and stay disabled for non-deforming effects`() {
        val out = SpecialTouchEffectsRenderer.KeyVisualTransform()

        // 1. Soft Spring: pure proportional scale-down (~0.90) with zero skew, rebounds toward 1.0 on release
        SpecialTouchEffectsRenderer.computeTransformValues(
            style = TouchEffectVisualStyle.SOFT_SPRING,
            pressedAtMs = 1000L,
            releasedAtMs = null,
            nowMs = 1100L,
            out = out
        )
        assertTrue(out.hasTransform)
        assertEquals(out.scaleX, out.scaleY, 0.0001f)
        assertTrue("Expected press compression < 0.94, got ${out.scaleX}", out.scaleX < 0.94f)
        assertEquals(0f, out.skewX, 0.0001f)

        SpecialTouchEffectsRenderer.computeTransformValues(
            style = TouchEffectVisualStyle.SOFT_SPRING,
            pressedAtMs = 1000L,
            releasedAtMs = 1100L,
            nowMs = 1420L,
            out = out
        )
        assertTrue(kotlin.math.abs(out.scaleX - 1f) < 0.03f)

        // 2. Jelly Flex: asymmetric horizontal widen + vertical compress + subtle shear skew
        SpecialTouchEffectsRenderer.computeTransformValues(
            style = TouchEffectVisualStyle.JELLY_FLEX,
            pressedAtMs = 1000L,
            releasedAtMs = null,
            nowMs = 1160L,
            out = out
        )
        assertTrue(out.hasTransform)
        assertTrue("Expected Jelly scaleX > 1.0, got ${out.scaleX}", out.scaleX > 1.02f)
        assertTrue("Expected Jelly scaleY < 1.0, got ${out.scaleY}", out.scaleY < 0.92f)
        assertTrue("Expected subtle Jelly skew", out.skewX > 0.01f)

        // 3. Liquid Glass Press: gentle dip without shear
        SpecialTouchEffectsRenderer.computeTransformValues(
            style = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
            pressedAtMs = 1000L,
            releasedAtMs = null,
            nowMs = 1120L,
            out = out
        )
        assertTrue(out.hasTransform)
        assertEquals(out.scaleX, out.scaleY, 0.0001f)
        assertTrue(out.scaleX in 0.93f..0.96f)
        assertEquals(0f, out.skewX, 0.0001f)

        // 4. Remaining 7 Special Effects must NOT warp key geometry
        listOf(
            TouchEffectVisualStyle.AURORA_RIPPLE,
            TouchEffectVisualStyle.ELECTRIC_TRACE,
            TouchEffectVisualStyle.INK_BLOOM,
            TouchEffectVisualStyle.HOLO_PRISM,
            TouchEffectVisualStyle.MAGNETIC_ORBIT,
            TouchEffectVisualStyle.EMBER_GLOW,
            TouchEffectVisualStyle.PIXEL_BURST
        ).forEach { style ->
            SpecialTouchEffectsRenderer.computeTransformValues(
                style = style,
                pressedAtMs = 1000L,
                releasedAtMs = null,
                nowMs = 1040L,
                out = out
            )
            assertFalse("$style should not deform keycap", out.hasTransform)
            assertEquals(1f, out.scaleX, 0.0001f)
            assertEquals(1f, out.scaleY, 0.0001f)
        }
    }
}
