package com.example

import com.example.engine.FontLanguageMode
import com.example.engine.StylishFontEngine
import com.example.engine.StylishFontStyle
import com.example.model.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StylishFontEngineTest {

    @Test
    fun `provides 30+ distinct English and 30+ unique Bengali fonts with language-aware switching`() {
        val english = StylishFontEngine.ENGLISH_FONTS
        val bengali = StylishFontEngine.BENGALI_FONTS

        assertTrue("Expected >= 30 English fonts, got ${english.size}", english.size >= 30)
        assertTrue("Expected >= 30 Bengali fonts, got ${bengali.size}", bengali.size >= 30)
        assertEquals(english.size, english.map { it.id }.toSet().size)
        assertEquals(bengali.size, bengali.map { it.id }.toSet().size)
        assertTrue(english.all { it.languageMode == FontLanguageMode.ENGLISH && it.label.isNotBlank() })
        assertTrue(bengali.all { it.languageMode == FontLanguageMode.BENGALI && it.label.isNotBlank() })

        assertEquals(bengali, StylishFontEngine.fontsForLanguage("bn"))
        assertEquals(english, StylishFontEngine.fontsForLanguage("en"))
        assertEquals(english, StylishFontEngine.fontsForLanguage("bn_en"))

        val settings = KeyboardSettings(
            activeLanguageId = "bn",
            englishFontId = "en_orbitron",
            bengaliFontId = "bn_galada_calligraphy"
        )
        assertEquals("bn_galada_calligraphy", StylishFontEngine.activeFontId(settings, "bn"))
        assertEquals("en_orbitron", StylishFontEngine.activeFontId(settings, "en"))
        assertEquals("en_orbitron", StylishFontEngine.activeFontId(settings, "bn_en"))
        assertFalse(StylishFontEngine.isDefaultFont("bn_galada_calligraphy"))
        assertTrue(StylishFontEngine.isDefaultFont("bn_normal"))
        assertTrue(StylishFontEngine.isDefaultFont("en_normal"))
    }

    @Test
    fun `bengali script stays uncorrupted across all fonts and unicode styles`() {
        val sample = "আমি বাংলা ভালোবাসি"
        StylishFontEngine.BENGALI_FONTS.forEach { option ->
            assertEquals(sample, StylishFontEngine.transformKeyOutput(sample, option.id))
        }
        StylishFontStyle.entries.forEach { style ->
            assertEquals(sample, StylishFontEngine.transform(sample, style))
        }
        assertNotEquals("Hello", StylishFontEngine.transformKeyOutput("Hello", "en_unicode_bold"))
        assertEquals("❝ আমি ❞", StylishFontEngine.decoratePhraseIfNeeded("আমি", "bn_quote_galada"))
    }
}
