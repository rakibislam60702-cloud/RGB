package com.example

import android.text.InputType
import com.example.engine.BengaliTransliterator
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.SmartWordPredictor
import com.example.engine.prediction.InputPrivacyGuard
import com.example.engine.prediction.OfflineModelLoader
import com.example.engine.prediction.PersonalLearningDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SmartPredictiveEngineUpgradeTest {

    @Before
    fun setUp() {
        MultilingualSuggestionEngine.resetInMemoryStateForTesting()
    }

    @Test
    fun `all six language PRK1 binary assets load cleanly with zero fallbacks`() {
        OfflineModelLoader.preloadAll(null)
        val report = OfflineModelLoader.getLoadReport()
        assertTrue(
            "Unexpected fallback files: ${report.fallbackFiles}",
            report.fallbackFiles.isEmpty()
        )
        assertTrue(report.loadedAssetFiles.contains("dictionaries/en_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/bn_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/hi_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/ar_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/ur_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/bn_romanized.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/en_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/en_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_romanized_model.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/hi_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/hi_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/ar_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/ar_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/ur_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/ur_trigram.bin"))

        val enBundle = OfflineModelLoader.getLanguageBundle("en", null)
        val bnBundle = OfflineModelLoader.getLanguageBundle("bn", null)
        val hiBundle = OfflineModelLoader.getLanguageBundle("hi", null)
        val arBundle = OfflineModelLoader.getLanguageBundle("ar", null)
        val urBundle = OfflineModelLoader.getLanguageBundle("ur", null)
        val roBundle = OfflineModelLoader.getRomanizedBundle(null)

        assertTrue(enBundle.dictionaryCount >= 5500)
        assertTrue(enBundle.bigramCount >= 800)
        assertTrue(enBundle.trigramCount >= 300)
        assertTrue(bnBundle.dictionaryCount >= 1200)
        assertTrue(hiBundle.dictionaryCount >= 850)
        assertTrue(arBundle.dictionaryCount >= 250)
        assertTrue(urBundle.dictionaryCount >= 250)
        assertTrue(roBundle.romanToBangla.size >= 800)
        assertTrue(roBundle.contextNextBangla.isNotEmpty())
        assertTrue(roBundle.normalizedRomanKeys.size == roBundle.romanToBangla.size)
    }

    @Test
    fun `prefix autocomplete updates continuously after every character for names Rah and Rak`() {
        val r = SmartWordPredictor.predict("R", "en")
        assertTrue(r.suggestions.isNotEmpty())
        assertEquals(1, r.currentTokenLength)

        val ra = SmartWordPredictor.predict("Ra", "en")
        assertTrue(ra.suggestions.isNotEmpty())
        assertEquals(2, ra.currentTokenLength)

        val rah = SmartWordPredictor.predict("Rah", "en")
        val rahAll = rah.suggestions + rah.extraSuggestions
        assertEquals(3, rah.currentTokenLength)
        assertTrue("Expected Rahul in $rahAll", rah.suggestions.contains("Rahul"))
        assertTrue("Expected Rahim in $rahAll", rah.suggestions.contains("Rahim"))
        assertTrue("Expected Rahman in $rahAll", rah.suggestions.contains("Rahman"))
        assertFalse("English mode must not return Bengali script", rahAll.any { BengaliTransliterator.containsBengaliScript(it) })

        // Lowercase "rah" also surfaces proper-noun casing without duplicates
        val rahLower = SmartWordPredictor.predict("rah", "en")
        val rahLowerAll = rahLower.suggestions + rahLower.extraSuggestions
        assertEquals(listOf("Rahul", "Rahim", "Rahman"), rahLower.suggestions)
        assertEquals(rahLowerAll.map { it.lowercase() }.distinct().size, rahLowerAll.size)

        val rak = SmartWordPredictor.predict("Rak", "en")
        val rakAll = rak.suggestions + rak.extraSuggestions
        assertEquals(3, rak.currentTokenLength)
        assertTrue("Expected Rakib in $rakAll", rak.suggestions.contains("Rakib"))
        assertTrue("Expected Rakibul in $rakAll", rak.suggestions.contains("Rakibul"))
        assertTrue("Expected Rakesh in $rakAll", rak.suggestions.contains("Rakesh"))
        assertFalse("English mode must not return Bengali script", rakAll.any { BengaliTransliterator.containsBengaliScript(it) })
        assertEquals(rakAll.map { it.lowercase() }.distinct().size, rakAll.size)
    }

    @Test
    fun `proper nouns surnames and place names autocomplete accurately`() {
        val dhaka = SmartWordPredictor.predict("Dha", "en")
        assertTrue((dhaka.suggestions + dhaka.extraSuggestions).contains("Dhaka"))

        val bd = SmartWordPredictor.predict("Bangla", "en")
        assertTrue((bd.suggestions + bd.extraSuggestions).contains("Bangladesh"))

        val kol = SmartWordPredictor.predict("Kol", "en")
        assertTrue((kol.suggestions + kol.extraSuggestions).contains("Kolkata"))

        val dub = SmartWordPredictor.predict("Dub", "en")
        assertTrue((dub.suggestions + dub.extraSuggestions).contains("Dubai"))

        val shar = SmartWordPredictor.predict("Sharm", "en")
        assertTrue((shar.suggestions + shar.extraSuggestions).contains("Sharma"))

        val chow = SmartWordPredictor.predict("Chow", "en")
        assertTrue((chow.suggestions + chow.extraSuggestions).contains("Chowdhury"))
    }

    @Test
    fun `romanized bengali prefix autocomplete returns bengali names and everyday words in bengali mode`() {
        val ami = SmartWordPredictor.predict("ami", "bn")
        assertEquals("আমি", ami.suggestions.first())

        val bhalo = SmartWordPredictor.predict("bhalo", "bn")
        assertEquals("ভালো", bhalo.suggestions.first())

        val rahBn = SmartWordPredictor.predict("rah", "bn")
        val rahBnAll = rahBn.suggestions + rahBn.extraSuggestions
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, rahBn.detectedLanguage)
        assertTrue("Expected রাহুল in $rahBnAll", rahBnAll.contains("রাহুল"))
        assertTrue("Expected রহিম in $rahBnAll", rahBnAll.contains("রহিম"))
        assertTrue("Expected রহমান in $rahBnAll", rahBnAll.contains("রহমান"))

        val rakBn = SmartWordPredictor.predict("rak", "bn")
        val rakBnAll = rakBn.suggestions + rakBn.extraSuggestions
        assertTrue("Expected রাকিব in $rakBnAll", rakBnAll.contains("রাকিব"))
        assertTrue("Expected রাকিবুল in $rakBnAll", rakBnAll.contains("রাকিবুল"))
        assertTrue("Expected রাকেশ in $rakBnAll", rakBnAll.contains("রাকেশ"))

        // English mode MUST stay strictly Latin even for Bengali words like "tumi" and "ami"
        val tumiEn = SmartWordPredictor.predict("tumi", "en")
        assertFalse((tumiEn.suggestions + tumiEn.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })
        val amiEn = SmartWordPredictor.predict("ami", "en")
        assertFalse((amiEn.suggestions + amiEn.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })
    }

    @Test
    fun `bengali and hindi unicode prefix autocomplete and context predictions work`() {
        val bnPrefix = SmartWordPredictor.predict("রাক", "bn")
        val bnAll = bnPrefix.suggestions + bnPrefix.extraSuggestions
        assertTrue("Expected রাকিব in $bnAll", bnAll.contains("রাকিব"))
        assertTrue("Expected রাকিবুল in $bnAll", bnAll.contains("রাকিবুল"))
        assertTrue("Expected রাকেশ in $bnAll", bnAll.contains("রাকেশ"))

        val bnCtx = SmartWordPredictor.predict("আমি এখন ", "bn")
        assertTrue(bnCtx.suggestions.isNotEmpty())
        assertTrue(bnCtx.suggestions.any { it in setOf("ব্যস্ত", "ফ্রি", "যাচ্ছি", "আসছি", "বাসায়") })

        val hiPrefix = SmartWordPredictor.predict("राह", "hi")
        val hiAll = hiPrefix.suggestions + hiPrefix.extraSuggestions
        assertTrue("Expected राहुल in $hiAll", hiAll.contains("राहुल"))

        val hiRak = SmartWordPredictor.predict("राक", "hi")
        val hiRakAll = hiRak.suggestions + hiRak.extraSuggestions
        assertTrue("Expected राकेश in $hiRakAll", hiRakAll.contains("राकेश"))

        val hiCtx = SmartWordPredictor.predict("जन्मदिन की ", "hi")
        assertTrue(hiCtx.suggestions.isNotEmpty())
        assertTrue(hiCtx.suggestions.any { it.contains("शुभकामनाएं") || it.contains("बधाई") })
    }

    @Test
    fun `context aware next word prediction uses expanded bigrams and trigrams`() {
        val en1 = SmartWordPredictor.predict("let me ", "en")
        assertEquals("know", en1.suggestions.first())

        val en2 = SmartWordPredictor.predict("get well ", "en")
        assertEquals("soon", en2.suggestions.first())

        val en3 = SmartWordPredictor.predict("i don't ", "en")
        assertTrue(en3.suggestions.contains("know"))

        val en4 = SmartWordPredictor.predict("please send ", "en")
        assertTrue(en4.suggestions.contains("me"))

        val ro1 = SmartWordPredictor.predict("assalamu ", "bn")
        assertTrue(ro1.suggestions.contains("আলাইকুম"))
    }

    @Test
    fun `personal vocabulary learning boosts rank preserves casing blocks sensitive input and clears fully`() {
        PersonalLearningDatabase.learningEnabled = true

        // Learn a custom proper noun & bigram repeatedly
        repeat(3) {
            SmartWordPredictor.learnFromCompletedInput(null, "call Zara", "en")
        }
        assertTrue(PersonalLearningDatabase.getLearnedWordCount() >= 1)
        assertTrue(PersonalLearningDatabase.getLearnedContextEntryCount() >= 1)

        val afterLearn = SmartWordPredictor.predict("call ", "en")
        assertEquals("Zara", afterLearn.suggestions.first())

        val prefixLearned = SmartWordPredictor.predict("zar", "en")
        assertEquals("Zara", prefixLearned.suggestions.first())

        // Password field must NEVER learn
        val pwPolicy = InputPrivacyGuard.evaluateFlags(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = 0
        )
        val countBeforePw = PersonalLearningDatabase.getLearnedWordCount()
        SmartWordPredictor.learnFromCompletedInput(
            context = null,
            textBeforeCursor = "MySecretPassWordXYZ",
            languageId = "en",
            isSensitiveContext = pwPolicy.blockPersonalLearningWrite
        )
        assertEquals(countBeforePw, PersonalLearningDatabase.getLearnedWordCount())

        // Clearing learned vocabulary wipes unigrams AND bigrams/trigrams
        SmartWordPredictor.clearLearnedWords(null)
        assertEquals(0, PersonalLearningDatabase.getLearnedWordCount())
        assertEquals(0, PersonalLearningDatabase.getLearnedContextEntryCount())

        val afterClear = SmartWordPredictor.predict("call ", "en")
        assertFalse(afterClear.suggestions.contains("Zara"))
    }

    @Test
    fun `offline prediction engine completes 100 lookups rapidly without network`() {
        OfflineModelLoader.preloadAll(null)
        val probes = listOf(
            "R" to "en", "Ra" to "en", "Rah" to "en", "Rak" to "en",
            "how are " to "en", "let me " to "en", "ami" to "bn", "rah" to "bn",
            "rak" to "bn", "রাক" to "bn", "राह" to "hi", "السلام " to "ar", "آپ کیسے " to "ur"
        )
        val startMs = System.nanoTime()
        repeat(100) { idx ->
            val (text, lang) = probes[idx % probes.size]
            val res = SmartWordPredictor.predict(text, lang)
            assertTrue("Expected non-empty for '$text' ($lang)", res.suggestions.isNotEmpty())
        }
        val elapsedMs = (System.nanoTime() - startMs) / 1_000_000L
        assertTrue("100 offline predictions took too long: ${elapsedMs}ms", elapsedMs < 2000L)
    }
}
