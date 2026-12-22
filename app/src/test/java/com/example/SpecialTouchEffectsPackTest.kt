package com.example

import com.example.data.BannerPresetCatalog
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.model.KeyDeformMode
import com.example.model.KeyboardSettings
import com.example.model.SpecialEffectBehavior
import com.example.model.SpecialEffectCategory
import com.example.model.SpecialEffectsCatalog
import com.example.model.TouchEffectCategory
import com.example.model.TouchTypingEffect
import com.example.rgbkeyboard.SpecialTouchKeyTransform
import com.example.rgbkeyboard.SpecialTouchSlotPool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM verification for the 70 VIP Special Effects Pack.
 */
class SpecialTouchEffectsPackTest {

    @Test
    fun specialEffectsPack_hasExactly70VipEffects_across7CategoriesOf10() {
        val special = TouchTypingEffect.specialEffects
        assertEquals("Expected exactly 70 Special Effects", 70, special.size)
        assertEquals(70, TouchTypingEffect.byCategory(TouchEffectCategory.SPECIAL_EFFECTS).size)
        assertEquals(70, SpecialEffectsCatalog.specs.size)

        // Exact 7 categories x 10 unique effects
        assertEquals(7, SpecialEffectCategory.entries.size)
        for (cat in SpecialEffectCategory.entries) {
            val catEffects = SpecialEffectsCatalog.effectsForCategory(cat)
            assertEquals("Category ${cat.displayName} must contain exactly 10 effects", 10, catEffects.size)
        }

        // All 35 distinct behaviors are actively used across the 70 effects
        val usedBehaviors = SpecialEffectsCatalog.specs.map { it.behavior }.toSet()
        assertEquals("Expected all 35 distinct behaviors used", SpecialEffectBehavior.entries.size, usedBehaviors.size)

        // Unique IDs, unique display names, unique short labels
        assertEquals("Duplicate IDs found", 70, special.map { it.id }.toSet().size)
        assertEquals("Duplicate displayNames found", 70, special.map { it.displayName }.toSet().size)
        assertEquals("Duplicate shortLabels found", 70, special.map { it.shortLabel }.toSet().size)
    }

    @Test
    fun specialEffectsPack_zeroFree_allVipOrDoubleAdUnlock() {
        val special = TouchTypingEffect.specialEffects
        val expiredNonVip = LicenseUiState(isTrialExpired = true)

        for (fx in special) {
            assertTrue("Expected isSpecialEffect=true for ${fx.id}", fx.isSpecialEffect)
            assertTrue("Expected isVipEffect=true for ${fx.id}", fx.isVipEffect)
            assertEquals("Expected TouchEffectCategory.SPECIAL_EFFECTS for ${fx.id}", TouchEffectCategory.SPECIAL_EFFECTS, fx.category)
            assertEquals("Expected VIP badge for ${fx.id}", "VIP", fx.badge)
            assertFalse("Badge must not say Free for ${fx.id}", fx.badge.contains("Free", ignoreCase = true))

            // Double rewarded ad unlock (2 ads -> 15 days)
            val cat = MonetizationKeys.touchEffectCategory(fx)
            assertEquals("Special Effects must use SectionCategory.SPECIAL_EFFECT", SectionCategory.SPECIAL_EFFECT, cat)
            assertTrue("Special Effects must require rewarded ads for non-VIP", cat.requiresAd)
            assertEquals("Special Effects must require exactly 2 ads", 2, cat.defaultAdsRequired)
            assertEquals("Special Effects must unlock for 15 days", 15, cat.defaultUnlockDays)

            // Strictly locked for non-VIP expired users without ad completion
            assertFalse(
                "Expected ${fx.id} locked for non-VIP user",
                expiredNonVip.isThemeItemUnlocked(fx.id, isPermanentlyFree = !fx.isVipEffect)
            )

            // Every effect has a valid spec and a valid matching built-in banner preset
            val spec = SpecialEffectsCatalog.specFor(fx)
            assertEquals(fx.id, spec.effectId)
            val mappedPresetId = BannerPresetCatalog.defaultBannerForTouchEffect(fx)
            assertEquals(spec.matchingPresetId, mappedPresetId)
            assertNotNull(
                "Invalid matchingPresetId '$mappedPresetId' for ${fx.id}",
                BannerPresetCatalog.findById(mappedPresetId)
            )
        }
    }

    @Test
    fun standard208Effects_remainCompletelyUntouched() {
        val standard = TouchTypingEffect.activeEffects
        assertEquals("Standard Touch FX count must remain 208", 208, standard.size)
        assertTrue(standard.none { it.isSpecialEffect })
        assertEquals(208, TouchTypingEffect.byCategory(TouchEffectCategory.ALL).size)
    }

    @Test
    fun settingsPersistence_roundTripsAll70SpecialEffects() {
        for (fx in TouchTypingEffect.specialEffects) {
            assertEquals(fx, TouchTypingEffect.fromSavedName(fx.name))
            assertEquals(fx, TouchTypingEffect.fromSavedName(fx.id))
        }
        val sample = TouchTypingEffect.specialEffects.first()
        val settings = KeyboardSettings().copy(touchEffect = sample)
        assertEquals(sample, settings.touchEffect)
    }

    @Test
    fun slotPool_storesActualTouchCoordinates_supportsRapidMultiTouch_andStopsNaturally() {
        val pool = SpecialTouchSlotPool()
        val fx = TouchTypingEffect.VIP_SE_INFERNO_PLUME
        val duration = SpecialEffectsCatalog.specFor(fx).durationMs

        // Initially zero idle activity
        assertFalse(pool.hasActive(duration, nowMs = 0L))
        assertEquals(0, pool.activeCount())

        // Press with real touch offset (not center)
        pool.onKeyDown(keyId = "k_42", left = 100f, top = 200f, right = 180f, bottom = 260f, cornerRadius = 8f, rowIndex = 1, colIndex = 2, nowMs = 1000L, touchX = 112f, touchY = 248f)
        val slot = pool.findSlot("k_42")!!
        assertEquals(112f, slot.touchX, 0.01f)
        assertEquals(248f, slot.touchY, 0.01f)
        assertTrue(pool.hasActive(duration, nowMs = 1050L))

        // Release and verify expiration stops cleanly
        pool.onKeyRelease(keyId = "k_42", nowMs = 1100L)
        assertTrue(pool.hasActive(duration, nowMs = 1100L + duration - 50L))
        assertFalse(pool.hasActive(duration, nowMs = 1100L + duration + 10L))
        pool.pruneExpired(duration, nowMs = 1100L + duration + 10L)
        assertEquals(0, pool.activeCount())

        // Rapid multi-touch burst beyond capacity overwrites oldest cleanly
        for (k in 0 until 12) {
            pool.onKeyDown("k_$k", 0f, 0f, 50f, 50f, 6f, 0, k, nowMs = 2000L + k * 25L, touchX = k * 30f, touchY = 25f)
        }
        assertEquals(SpecialTouchSlotPool.MAX_ACTIVE_KEYS, pool.activeCount())
        pool.onCancelAll(nowMs = 2500L)
        pool.pruneExpired(duration, nowMs = 2500L + duration + 100L)
        assertEquals(0, pool.activeCount())
    }

    @Test
    fun keyDeformPhysics_produceDistinctMotionProfiles() {
        val out = SpecialTouchKeyTransform()

        // GLASS_DIP: uniform dip while held, settles cleanly to 1f
        SpecialTouchSlotPool.computeDeform(KeyDeformMode.GLASS_DIP, held = true, heldMs = 60L, releasedMs = 0L, out = out)
        assertEquals(out.scaleX, out.scaleY, 0.001f)
        assertTrue(out.scaleX < 0.96f)

        // JELLY_FLEX: squash-and-stretch (wider X, shorter Y, skew)
        SpecialTouchSlotPool.computeDeform(KeyDeformMode.JELLY_FLEX, held = true, heldMs = 80L, releasedMs = 0L, out = out)
        assertTrue(out.scaleX > 1.03f)
        assertTrue(out.scaleY < 0.92f)
        assertTrue(out.skewX != 0f)

        // SOFT_SPRING: damped rebound then settles to rest
        SpecialTouchSlotPool.computeDeform(KeyDeformMode.SOFT_SPRING, held = false, heldMs = 60L, releasedMs = 460L, out = out)
        assertTrue(kotlin.math.abs(out.scaleX - 1f) < 0.02f)

        // IMPACT_PUNCH: snappy compression while held
        SpecialTouchSlotPool.computeDeform(KeyDeformMode.IMPACT_PUNCH, held = true, heldMs = 50L, releasedMs = 0L, out = out)
        assertTrue(out.scaleX < 0.94f)
    }
}
