package com.example

import com.example.engine.CalculatorKeypadLayout
import com.example.model.LanguageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorKeypadLayoutTest {

    @Test
    fun `calculator keypad has clean 7-8-9 4-5-6 1-2-3 0 grid and all math operators`() {
        val rows = CalculatorKeypadLayout.buildRows(LanguageCatalog.ENGLISH_ID)
        assertEquals(4, rows.size)

        val flat = rows.flatten()
        val expectedDigits = listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")
        expectedDigits.forEach { digit ->
            assertTrue("Missing digit $digit", digit in flat)
            assertTrue("Expected digit key $digit", CalculatorKeypadLayout.isDigitKey(digit))
        }

        val expectedMath = listOf("+", "-", "*", "/", "%", "=", ".")
        expectedMath.forEach { sym ->
            assertTrue("Missing math/symbol key $sym", sym in flat)
        }

        assertTrue("DEL" in flat)
        assertTrue("ENTER" in flat)
        assertTrue(CalculatorKeypadLayout.KEY_TO_ALPHA in flat)
        assertTrue(CalculatorKeypadLayout.KEY_TO_SYMBOLS in flat)

        // Verify classic calculator top-to-bottom digit ordering: 7-8-9, 4-5-6, 1-2-3
        assertEquals(listOf("+", "7", "8", "9", "%"), rows[0])
        assertEquals(listOf("-", "4", "5", "6", "="), rows[1])
        assertEquals(listOf("*", "1", "2", "3", "DEL"), rows[2])
        assertEquals(
            listOf("/", CalculatorKeypadLayout.KEY_TO_ALPHA, CalculatorKeypadLayout.KEY_TO_SYMBOLS, "0", ".", "ENTER"),
            rows[3]
        )
    }

    @Test
    fun `banglish mode uses English 0-9 calculator digits while pure Bengali mode uses Bengali digits`() {
        val banglishFlat = CalculatorKeypadLayout.buildRows(LanguageCatalog.BANGLISH_ID).flatten()
        assertTrue("7" in banglishFlat && "0" in banglishFlat)
        assertFalse("৭" in banglishFlat)

        val bengaliFlat = CalculatorKeypadLayout.buildRows("bn").flatten()
        listOf("০", "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯").forEach { d ->
            assertTrue("Missing Bengali digit $d", d in bengaliFlat)
            assertTrue(CalculatorKeypadLayout.isDigitKey(d))
        }
    }

    @Test
    fun `every calculator keypad row has balanced 6_0f total key weight`() {
        val rows = CalculatorKeypadLayout.buildRows(LanguageCatalog.ENGLISH_ID)
        rows.forEachIndexed { idx, row ->
            val sum = row.sumOf { CalculatorKeypadLayout.keyWeight(it).toDouble() }.toFloat()
            assertEquals("Row $idx total weight mismatch", 6.0f, sum, 0.001f)
        }
    }

    @Test
    fun `math operator classification distinguishes operators from digits and switchers`() {
        listOf("+", "-", "*", "/", "%", "=").forEach { op ->
            assertTrue(CalculatorKeypadLayout.isMathOperatorKey(op))
        }
        listOf("0", "5", "9", ".", "DEL", "ENTER", CalculatorKeypadLayout.KEY_TO_ALPHA).forEach { key ->
            assertFalse(CalculatorKeypadLayout.isMathOperatorKey(key))
        }
        assertEquals("," to ",", CalculatorKeypadLayout.longPressPair("."))
        assertEquals("␣" to " ", CalculatorKeypadLayout.longPressPair("0"))
    }
}
