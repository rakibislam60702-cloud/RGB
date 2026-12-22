package com.example

import com.example.data.UniqueTouchEffectsCatalog
import com.example.model.TouchTypingEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniqueTouchEffectsCatalogTest {

    @Test
    fun uniqueTouchEffectsCatalogGeneratesExactly208UniqueItems() {
        val effects = UniqueTouchEffectsCatalog.buildUnique208Effects()
        assertEquals(UniqueTouchEffectsCatalog.TARGET_EFFECT_COUNT, effects.size)
        assertEquals(208, effects.map { it.id }.toSet().size)
        assertEquals(208, effects.map { it.uniqueKey }.toSet().size)
        assertEquals(208, effects.map { it.title }.toSet().size)
        assertTrue(effects.all { it.adCost == 1 && it.validityDays == UniqueTouchEffectsCatalog.UNLOCK_DAYS })
    }

    @Test
    fun deduplicateEffectsRemovesDuplicatesAndPadsTo208() {
        val base = UniqueTouchEffectsCatalog.buildUnique208Effects().take(5)
        val duplicatedInput = base + base + base
        val deduped = UniqueTouchEffectsCatalog.deduplicateEffects(duplicatedInput)
        assertEquals(208, deduped.size)
        assertEquals(208, deduped.map { it.uniqueKey }.toSet().size)
    }

    @Test
    fun adIdsAndValidityMatchExistingMonetizationSystem() {
        assertEquals("ca-app-pub-4131072313382717/8308987310", UniqueTouchEffectsCatalog.REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", UniqueTouchEffectsCatalog.FALLBACK_TEST_REWARDED_ID)
        assertEquals(15, UniqueTouchEffectsCatalog.UNLOCK_DAYS)
        val item = UniqueTouchEffectsCatalog.getEffectById(1)
        assertEquals(1, item.id)
    }

    @Test
    fun activeTouchTypingEffectsAreExactly208WithZeroDuplicatesAnd70SpecialIntact() {
        val active = TouchTypingEffect.activeEffects
        assertEquals(208, active.size)
        assertEquals(208, active.map { it.id }.toSet().size)
        assertEquals(208, active.map { it.displayName }.toSet().size)
        assertEquals(208, active.map { it.shortLabel }.toSet().size)
        assertEquals(
            208,
            active.map { Triple(it.visualStyle, it.primaryHex, it.secondaryHex) }.toSet().size
        )
        assertEquals(70, TouchTypingEffect.specialEffects.size)
    }
}
