package com.example

import com.example.engine.BengaliTransliterator
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.SmartWordPredictor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MultilingualSuggestionEngineTest {

    @Before
    fun setUp() {
        MultilingualSuggestionEngine.resetInMemoryStateForTesting()
    }

    @Test
    fun `english continuous predictions, bigrams, and spell correction return top 3`() {
        val firstChar = SmartWordPredictor.predict("h", "en")
        assertTrue(firstChar.suggestions.isNotEmpty())
        assertTrue(firstChar.suggestions.size <= 3)

        val hello = SmartWordPredictor.predict("hello", "en")
        assertTrue(hello.suggestions.contains("hello"))
        assertEquals(5, hello.currentTokenLength)

        val howAre = SmartWordPredictor.predict("how are ", "en")
        assertTrue(howAre.suggestions.isNotEmpty())
        assertTrue(howAre.suggestions.first().startsWith("you"))
        assertEquals(0, howAre.currentTokenLength)

        val good = SmartWordPredictor.predict("good ", "en")
        assertEquals("morning", good.suggestions.first())

        val typoHello = SmartWordPredictor.predict("helo", "en")
        assertEquals("hello", typoHello.suggestions.first())

        val typoMorning = SmartWordPredictor.predict("good mornig", "en")
        assertEquals("morning", typoMorning.suggestions.first())
    }

    @Test
    fun `bengali unicode continuous typing, next word bigrams, and typo fixes work`() {
        val step1 = SmartWordPredictor.predict("আমি ", "bn")
        assertTrue(step1.suggestions.contains("ভালো"))

        val step2 = SmartWordPredictor.predict("আমি ভালো ", "bn")
        assertEquals("আছি", step2.suggestions.first())

        val step3 = SmartWordPredictor.predict("তুমি কেমন ", "bn")
        assertTrue(step3.suggestions.any { it.startsWith("আছো") })

        val step4 = SmartWordPredictor.predict("আমার নাম ", "bn")
        assertEquals("রাকিব", step4.suggestions.first())

        val typoValo = SmartWordPredictor.predict("ভাল", "bn")
        assertEquals("ভালো", typoValo.suggestions.first())

        val typoKeyboard = SmartWordPredictor.predict("কিবোট", "bn")
        assertEquals("কিবোর্ড", typoKeyboard.suggestions.first())
    }

    @Test
    fun `romanized bengali transliteration handles spelling variations and full phrases`() {
        val ami = SmartWordPredictor.predict("ami", "en")
        assertEquals("আমি", ami.suggestions.first())
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, ami.detectedLanguage)

        val amiValoSpace = SmartWordPredictor.predict("ami valo ", "en")
        assertEquals("আছি", amiValoSpace.suggestions.first())

        val amiValoAchi = SmartWordPredictor.predict("ami valo achi", "en")
        assertEquals("আছি", amiValoAchi.suggestions.first())

        val bhaloVariant = SmartWordPredictor.predict("bhalo", "en")
        assertEquals("ভালো", bhaloVariant.suggestions.first())

        val tumiKemon = SmartWordPredictor.predict("tumi kemon ", "en")
        assertTrue(tumiKemon.suggestions.any { it.startsWith("আছো") })

        val tumiKemonAcho = SmartWordPredictor.predict("tumi kemon acho", "en")
        assertEquals("আছো", tumiKemonAcho.suggestions.first())

        val tomakeBhalobashi = SmartWordPredictor.predict("ami tomake bhalobashi", "en")
        assertEquals("ভালোবাসি", tomakeBhalobashi.suggestions.first())

        val amarNamRakib = SmartWordPredictor.predict("amar nam rakib", "en")
        assertEquals("রাকিব", amarNamRakib.suggestions.first())

        // VIP Banglish (`bn_en`) continues to enforce strictly Romanized output
        val vipBanglish = SmartWordPredictor.predict("ami", "bn_en")
        assertTrue(vipBanglish.suggestions.isNotEmpty())
        assertFalse(vipBanglish.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })
    }

    @Test
    fun `hindi devanagari predictions, phrases, and spelling corrections work`() {
        val namaste = SmartWordPredictor.predict("नमस्ते", "hi")
        assertTrue(namaste.suggestions.contains("नमस्ते"))
        assertTrue(namaste.suggestedEmojis.contains("🙏"))

        val aapKaise = SmartWordPredictor.predict("आप कैसे ", "hi")
        assertTrue(aapKaise.suggestions.any { it.startsWith("हैं") })

        val mujheAccha = SmartWordPredictor.predict("मुझे अच्छा ", "hi")
        assertTrue(mujheAccha.suggestions.any { it.startsWith("लगा") })

        val typoNamaste = SmartWordPredictor.predict("नमसते", "hi")
        assertEquals("नमस्ते", typoNamaste.suggestions.first())
    }

    @Test
    fun `mixed bengali english and roman bengali english switch dynamically per token`() {
        val amiPart = SmartWordPredictor.predict("ami", "en")
        assertEquals("আমি", amiPart.suggestions.first())

        val goodPart = SmartWordPredictor.predict("ami good", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, goodPart.detectedLanguage)
        assertTrue(goodPart.suggestions.any { it.equals("good", ignoreCase = true) })

        val achiPart = SmartWordPredictor.predict("ami good achi", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, achiPart.detectedLanguage)
        assertEquals("আছি", achiPart.suggestions.first())

        val tumiVery = SmartWordPredictor.predict("তুমি very", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, tumiVery.detectedLanguage)
        assertTrue(tumiVery.suggestions.contains("very"))

        val tumiVeryBhalo = SmartWordPredictor.predict("তুমি very ভালো", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, tumiVeryBhalo.detectedLanguage)
        assertTrue(tumiVeryBhalo.suggestions.contains("ভালো"))

        val helloKemon = SmartWordPredictor.predict("hello কেমন আছো", "en")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, helloKemon.detectedLanguage)
        assertTrue(helloKemon.suggestions.any { it.startsWith("আছো") })
    }

    @Test
    fun `long multi-word sentence never stops updating through typing, space, and deletion`() {
        val longSentence = "Today I woke up early in the morning and met my friend at the coffee shop near home and now "
        val afterLongSpace = SmartWordPredictor.predict(longSentence, "en")
        assertEquals(3, afterLongSpace.suggestions.size)

        val midWord = SmartWordPredictor.predict(longSentence + "morn", "en")
        assertTrue(midWord.suggestions.contains("morning"))
        assertEquals(4, midWord.currentTokenLength)

        // Simulating backspace to 1 char updates smoothly
        val backspaced = SmartWordPredictor.predict(longSentence + "m", "en")
        assertTrue(backspaced.suggestions.isNotEmpty())
        assertEquals(1, backspaced.currentTokenLength)

        // Simulating cursor moved mid-sentence (substring before cursor)
        val cursorMovedBefore = "Today I woke up good "
        val cursorPred = SmartWordPredictor.predict(cursorMovedBefore, "en")
        assertEquals("morning", cursorPred.suggestions.first())
    }

    @Test
    fun `contextual emoji suggestions cover prompt keywords in english and bengali`() {
        assertEquals(listOf("❤️", "🥰", "😍"), SmartWordPredictor.predict("I love", "en").suggestedEmojis)
        assertEquals(listOf("😊", "😄", "😁"), SmartWordPredictor.predict("happy ", "en").suggestedEmojis)
        assertEquals(listOf("😢", "😭", "💔"), SmartWordPredictor.predict("feeling sad", "en").suggestedEmojis)
        assertEquals(listOf("👍", "💯", "❤️"), SmartWordPredictor.predict("good ", "en").suggestedEmojis)
        assertEquals(listOf("🙏", "😊", "❤️"), SmartWordPredictor.predict("thanks ", "en").suggestedEmojis)
        assertEquals(listOf("🎂", "🎉", "🎁"), SmartWordPredictor.predict("happy birthday ", "en").suggestedEmojis)
        assertEquals(listOf("❤️", "🥰", "😍"), SmartWordPredictor.predict("অনেক ভালোবাসা", "bn").suggestedEmojis)
        assertEquals(listOf("🙏", "😊", "❤️"), SmartWordPredictor.predict("ধন্যবাদ ", "bn").suggestedEmojis)
    }

    @Test
    fun `tapping a suggestion trains personalized ranking without auto overwriting text`() {
        MultilingualSuggestionEngine.recordSuggestionAccepted(
            context = null,
            textBeforeToken = "Good ",
            acceptedWord = "evening",
            languageId = "en"
        )
        val afterLearning = SmartWordPredictor.predict("Good ", "en")
        assertEquals("evening", afterLearning.suggestions.first())
        assertEquals(3, afterLearning.suggestions.size)
    }
}
