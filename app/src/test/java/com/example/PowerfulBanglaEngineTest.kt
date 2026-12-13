package com.example

import com.example.engine.BengaliTransliterator
import com.example.engine.OnlineVoiceTypingController
import com.example.engine.OnlineVoiceTypingController.VoiceLocale
import com.example.engine.PowerfulBanglaEngine
import com.example.engine.SmartWordPredictor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerfulBanglaEngineTest {

    @Test
    fun `romanizedToBangla converts exact words, phonetic fallback, digits, and danda`() {
        assertEquals("আমি তুমি ভালো কথা।", PowerfulBanglaEngine.romanizedToBangla("ami tumi valo kotha."))
        assertEquals("কেমন আছেন?", PowerfulBanglaEngine.romanizedToBangla("kmn achen?"))
        assertEquals("কিবোর্ড", PowerfulBanglaEngine.romanizedToBangla("kibord"))
        assertEquals("১২.৫ টাকা", PowerfulBanglaEngine.romanizedToBangla("12.5 taka"))
    }

    @Test
    fun `normalizeBanglaGrammarAndSpelling fixes common typos and spacing without corrupting valid words`() {
        assertEquals("কিবোর্ড", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("কিবোট"))
        assertEquals("বাংলা", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("বাংংলা"))
        assertEquals("হয় না", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("হয়না"))
        assertEquals("আমি ভালো আছি, তুমি?", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("আমি   ভাল আছি ,তুমি ?"))
        // Must not double-kar or corrupt "ভালো" or "ভালোবাসি"
        assertEquals("আমি তোমাকে ভালোবাসি।", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("আমি তোমাকে ভালোবাসি।"))
        assertEquals("সব ঠিক আছে ভালো", PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling("সব ঠিকআছে ভালো"))
    }

    @Test
    fun `buildBanglaSuggestions supports empty, Romanized prefix, and Bengali correction hints`() {
        val starters = PowerfulBanglaEngine.buildBanglaSuggestions("")
        assertTrue(starters.contains("আমি"))

        val valHints = PowerfulBanglaEngine.buildBanglaSuggestions("val")
        assertTrue(valHints.contains("ভালো"))
        assertTrue(valHints.contains("ভালোবাসি"))

        val typoHints = PowerfulBanglaEngine.buildBanglaSuggestions("কিবোট")
        assertTrue(typoHints.contains("কিবোর্ড"))
    }

    @Test
    fun `SmartWordPredictor uses PowerfulBanglaEngine in bn while keeping bn_en strictly Romanized`() {
        val bnRomanized = SmartWordPredictor.predict("ami", "bn")
        assertTrue(bnRomanized.suggestions.contains("আমি"))

        val bnTypo = SmartWordPredictor.predict("কিবোট", "bn")
        assertEquals("কিবোর্ড", bnTypo.suggestions.first())

        val banglish = SmartWordPredictor.predict("ami", "bn_en")
        assertTrue(banglish.suggestions.isNotEmpty())
        assertFalse(banglish.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })
    }

    @Test
    fun `voice transcript transformer normalizes Bengali voice and preserves Banglish Romanized output`() {
        val bnVoice = OnlineVoiceTypingController.transformTranscriptForLocale(
            rawText = "আমার কিবোট খুব ভাল কাজ করে ,হয়না ?",
            locale = VoiceLocale.BENGALI_BD
        )
        assertEquals("আমার কিবোর্ড খুব ভালো কাজ করে, হয় না?", bnVoice)

        val banglishVoice = OnlineVoiceTypingController.transformTranscriptForLocale(
            rawText = "আমি ভালো আছি।",
            locale = VoiceLocale.BANGLISH_IN
        )
        assertFalse(BengaliTransliterator.containsBengaliScript(banglishVoice))
        assertTrue(banglishVoice.endsWith("."))
    }
}
