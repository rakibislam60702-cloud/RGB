package com.example

import com.example.engine.BanglaRomanShayariCatalog
import com.example.engine.PoetryQuotesCatalog
import com.example.engine.ShayariCategory
import com.example.engine.ShayariVault
import com.example.model.ImeStatus
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.ZaraFeatureAreaId
import com.example.ui.components.ZaraFeatureGuideCatalog
import com.example.ui.components.ZaraGuidePage
import com.example.ui.components.buildInteractiveTourSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoetryQuotesAndGuideTest {

    @Test
    fun `poetry quotes catalog has all 7 required categories with bilingual entries`() {
        val expectedIds = listOf(
            "bengali_rhymes",
            "love_friendship",
            "romantic_poetry",
            "sad_poetry",
            "motivational_lines",
            "short_status",
            "attitude_quotes"
        )
        assertEquals(expectedIds, PoetryQuotesCatalog.categories.map { it.id })

        val seenEntryIds = mutableSetOf<String>()
        PoetryQuotesCatalog.categories.forEach { category ->
            assertTrue(category.englishTitle.isNotBlank())
            assertTrue(category.bengaliTitle.isNotBlank())
            assertTrue("Category ${category.id} should have >= 6 items", category.items.size >= 6)
            category.items.forEach { entry ->
                assertTrue("Duplicate entry id: ${entry.id}", seenEntryIds.add(entry.id))
                assertTrue(entry.bengaliText.isNotBlank())
                assertTrue(entry.englishText.isNotBlank())
                assertNotEquals(entry.bengaliText, entry.englishText)
                assertEquals(entry.bengaliText, entry.textForEnglish(false))
                assertEquals(entry.englishText, entry.textForEnglish(true))
            }
        }
    }

    @Test
    fun `existing shayari catalogs remain completely preserved`() {
        assertEquals(7, BanglaRomanShayariCatalog.sections.size)
        assertEquals(1000, BanglaRomanShayariCatalog.sections.sumOf { it.items.size })
        assertTrue(ShayariVault.linesForCategory(ShayariCategory.QUICK_REPLY).isNotEmpty())
        assertTrue(ShayariVault.generatePoeticShayaris("বৃষ্টি", 1).lines.isNotEmpty())
    }

    @Test
    fun `feature guide catalog covers all 8 real zara keyboard features`() {
        assertEquals(ZaraFeatureAreaId.entries, ZaraFeatureGuideCatalog.items.map { it.area })
        ZaraFeatureGuideCatalog.items.forEach { item ->
            assertTrue(item.englishTitle.isNotBlank())
            assertTrue(item.bengaliTitle.isNotBlank())
            assertTrue(item.englishSummary.isNotBlank())
            assertTrue(item.bengaliSummary.isNotBlank())
            assertTrue(item.highlightChip.isNotBlank())
        }
        assertEquals(4, ZaraGuidePage.entries.size)
    }

    @Test
    fun `interactive tour steps cover setup when needed and always highlight nav and feather hub`() {
        val incompleteSteps = buildInteractiveTourSteps(ImeStatus(isEnabled = false, isSelected = false))
        assertTrue(incompleteSteps.any { it.target == FeatureTourTarget.ENABLE_KEYBOARD })
        assertTrue(incompleteSteps.any { it.target == FeatureTourTarget.SELECT_KEYBOARD })

        val readySteps = buildInteractiveTourSteps(ImeStatus(isEnabled = true, isSelected = true))
        assertFalse(readySteps.any { it.target == FeatureTourTarget.ENABLE_KEYBOARD })
        assertFalse(readySteps.any { it.target == FeatureTourTarget.SELECT_KEYBOARD })

        val targets = readySteps.map { it.target }
        assertEquals(targets.distinct().size, targets.size)
        assertTrue(targets.contains(FeatureTourTarget.AI_HUB))
        assertTrue(targets.contains(FeatureTourTarget.NAV_LANGUAGES))
        assertTrue(targets.contains(FeatureTourTarget.NAV_EFFECTS))
        assertTrue(targets.contains(FeatureTourTarget.NAV_FEEL))
        assertTrue(targets.contains(FeatureTourTarget.NAV_SETTINGS))
        assertTrue(targets.contains(FeatureTourTarget.NAV_DEVICE_INFO))

        readySteps.forEach { step ->
            assertTrue(step.title.isNotBlank())
            assertTrue(step.bengaliDesc.isNotBlank())
            assertTrue(step.englishDesc.isNotBlank())
        }
    }
}
