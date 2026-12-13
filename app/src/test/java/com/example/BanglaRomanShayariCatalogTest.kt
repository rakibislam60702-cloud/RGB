package com.example

import com.example.engine.BanglaRomanShayariCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaRomanShayariCatalogTest {

    @Test
    fun catalog_hasExactly1000EntriesAcross7SectionsWithSequentialIds() {
        val sections = BanglaRomanShayariCatalog.sections
        assertEquals(7, sections.size)

        val expectedCounts = mapOf(
            "crush" to 160,
            "love" to 180,
            "missing" to 140,
            "attitude" to 140,
            "motivation" to 140,
            "friendship" to 120,
            "late_night" to 120
        )

        assertEquals(expectedCounts.keys.toList(), sections.map { it.id })
        sections.forEach { section ->
            assertEquals("Count mismatch for ${section.id}", expectedCounts[section.id], section.items.size)
            assertTrue(section.items.all { it.sectionId == section.id && it.sectionLabel == section.title })
        }

        val all = BanglaRomanShayariCatalog.allEntries
        assertEquals(1000, all.size)
        assertEquals(1000, BanglaRomanShayariCatalog.totalCount)
        assertEquals((1..1000).toList(), all.map { it.id })
    }

    @Test
    fun getTextByMode_switchesCleanlyBetweenBanglaAndRomanizedWithEmoji() {
        BanglaRomanShayariCatalog.allEntries.forEach { entry ->
            assertTrue(entry.banglaText.isNotBlank())
            assertTrue(entry.romanizedBanglaText.isNotBlank())
            assertTrue(entry.emoji.isNotBlank())

            val banglaMode = entry.getTextByMode(useRomanized = false)
            val romanMode = entry.getTextByMode(useRomanized = true)

            assertTrue(banglaMode.startsWith(entry.banglaText))
            assertTrue(banglaMode.endsWith(entry.emoji))
            assertTrue(romanMode.startsWith(entry.romanizedBanglaText))
            assertTrue(romanMode.endsWith(entry.emoji))
            assertFalse(banglaMode == romanMode)
        }
    }
}
