package com.example

import android.text.InputType
import com.example.engine.BengaliTransliterator
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.SmartWordPredictor
import com.example.engine.prediction.InputPrivacyGuard
import com.example.engine.prediction.NgramLanguageModel
import com.example.engine.prediction.OfflineModelFormat
import com.example.engine.prediction.OfflineModelLoader
import com.example.engine.prediction.PersonalLearningDatabase
import com.example.engine.prediction.PrefixTrie
import com.example.engine.prediction.RomanizedBengaliEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OfflinePredictionAssetsAndEngineTest {

    @Before
    fun setUp() {
        MultilingualSuggestionEngine.resetInMemoryStateForTesting()
    }

    @Test
    fun `all offline PRK1 binary dictionaries and language models load with valid CRC32 checksums`() {
        OfflineModelLoader.preloadAll(null)
        val report = OfflineModelLoader.getLoadReport()

        assertTrue(
            "Expected all binary assets to load without fallback, fallbacks=${report.fallbackFiles}",
            report.fallbackFiles.isEmpty()
        )
        assertTrue(report.loadedAssetFiles.contains("dictionaries/en_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/bn_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/hi_words.bin"))
        assertTrue(report.loadedAssetFiles.contains("dictionaries/bn_romanized.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/en_unigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/en_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/en_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_unigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/hi_unigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/hi_bigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/hi_trigram.bin"))
        assertTrue(report.loadedAssetFiles.contains("language_models/bn_romanized_model.bin"))
        assertTrue(report.loadedAssetFiles.contains("transliteration/bn_phonetic_rules.json"))

        val enBundle = OfflineModelLoader.getLanguageBundle("en", null)
        val bnBundle = OfflineModelLoader.getLanguageBundle("bn", null)
        val hiBundle = OfflineModelLoader.getLanguageBundle("hi", null)
        val roBundle = OfflineModelLoader.getRomanizedBundle(null)

        assertTrue(enBundle.loadedFromAssets)
        assertTrue(bnBundle.loadedFromAssets)
        assertTrue(hiBundle.loadedFromAssets)
        assertTrue(roBundle.loadedFromAssets)
        assertTrue(enBundle.dictionaryCount >= 4000)
        assertTrue(bnBundle.dictionaryCount >= 1000)
        assertTrue(hiBundle.dictionaryCount >= 700)
        assertTrue(roBundle.romanToBangla.size >= 600)
    }

    @Test
    fun `corrupted PRK1 checksum gracefully falls back without crashing`() {
        val validBytes = OfflineModelLoader.readAssetBytes(null, "dictionaries/en_words.bin")!!
        val corrupted = validBytes.copyOf()
        corrupted[corrupted.lastIndex] = (corrupted[corrupted.lastIndex].toInt() xor 0xFF).toByte()

        val (entries, loadedFromAsset) = OfflineModelLoader.decodePrk1OrFallback(
            assetName = "corrupted_test.bin",
            bytes = corrupted,
            expectedKind = OfflineModelFormat.KIND_DICTIONARY
        ) {
            listOf(OfflineModelFormat.Prk1Entry("fallback", "", 100))
        }

        assertFalse(loadedFromAsset)
        assertEquals(listOf("fallback"), entries.map { it.key })
    }

    @Test
    fun `prefix trie ranks highest frequency completions rapidly across unicode scripts`() {
        val trie = PrefixTrie(caseInsensitive = true)
        trie.insert("keyboard", 50_000)
        trie.insert("key", 30_000)
        trie.insert("keypad", 15_000)
        trie.insert("keep", 45_000)

        val topKe = trie.searchPrefix("ke", limit = 4).map { it.word }
        assertEquals(listOf("keyboard", "keep", "key", "keypad"), topKe)

        val bnBundle = OfflineModelLoader.getLanguageBundle("bn", null)
        val bnMatches = bnBundle.trie.searchPrefix("ভা", limit = 5).map { it.word }
        assertTrue(bnMatches.contains("ভালো"))
    }

    @Test
    fun `ngram model interpolates trigram bigram unigram with recency boost`() {
        val enBundle = OfflineModelLoader.getLanguageBundle("en", null)
        val candidates = enBundle.model.predictNextWords(
            prevWord = "are",
            prevTwoWords = "how are",
            isSentenceStart = false,
            personal = NgramLanguageModel.PersonalContextSnapshot(),
            limit = 5
        )
        assertTrue(candidates.isNotEmpty())
        assertTrue(candidates.first().startsWith("you"))

        val overflow = SmartWordPredictor.predict("how are ", "en")
        assertEquals(3, overflow.suggestions.size)
        assertTrue(overflow.extraSuggestions.isNotEmpty())
    }

    @Test
    fun `ambiguous romanized vs english words surface both candidates cleanly`() {
        val banglaFromAmbiguous = RomanizedBengaliEngine.getAmbiguousRomanizedCandidatesForEnglishToken(
            lowerToken = "am",
            context = null
        )
        assertTrue(banglaFromAmbiguous.isNotEmpty())

        val rankedFromRoman = RomanizedBengaliEngine.rankRomanBengaliCandidates(
            currentWord = "mon",
            prevWord = "",
            prevTwoWords = "",
            context = null
        )
        assertTrue(rankedFromRoman.contains("মন"))

        // Context-aware disambiguation in English context keeps English first, while still offering option
        val mixed = SmartWordPredictor.predict("I am ", "en")
        assertTrue(mixed.suggestions.any { !BengaliTransliterator.containsBengaliScript(it) })
    }

    @Test
    fun `personal learning respects toggle, clears cleanly, and ignores sensitive tokens`() {
        PersonalLearningDatabase.learningEnabled = true
        SmartWordPredictor.learnFromCompletedInput(
            context = null,
            textBeforeCursor = "Good morning everyone",
            languageId = "en"
        )
        assertTrue(SmartWordPredictor.getLearnedWordCount() > 0)

        // Sensitive tokens (OTP, card, email, URL) must never enter personal storage
        val beforeSensitiveCount = SmartWordPredictor.getLearnedWordCount()
        SmartWordPredictor.learnFromCompletedInput(
            context = null,
            textBeforeCursor = "otp 482910 user@example.com https://secret.com/login 4111222233334444",
            languageId = "en"
        )
        assertEquals(beforeSensitiveCount, SmartWordPredictor.getLearnedWordCount())

        // Disabling personal learning prevents learning and suppresses personal boosts
        SmartWordPredictor.setPersonalLearningEnabled(false)
        assertFalse(
            PersonalLearningDatabase.recordLearnedSequence(
                context = null,
                languageId = "en",
                word = "customphraseword",
                prevWord = null,
                prevTwoWords = null
            )
        )

        // Re-enable and clear removes all learned entries cleanly
        SmartWordPredictor.setPersonalLearningEnabled(true)
        SmartWordPredictor.clearLearnedWords(null)
        assertEquals(0, SmartWordPredictor.getLearnedWordCount())
    }

    @Test
    fun `privacy guard blocks passwords, pins, and no-personalized-learning fields`() {
        val passwordPolicy = InputPrivacyGuard.evaluateFlags(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = 0
        )
        assertTrue(passwordPolicy.isPasswordField)
        assertTrue(passwordPolicy.blockPersonalLearningWrite)
        assertTrue(passwordPolicy.blockPersonalLearningRead)

        val incognitoPolicy = InputPrivacyGuard.evaluateFlags(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = InputPrivacyGuard.FLAG_NO_PERSONALIZED_LEARNING
        )
        assertTrue(incognitoPolicy.isNoPersonalizedLearning)
        assertTrue(incognitoPolicy.isSensitiveContext)

        val normalPolicy = InputPrivacyGuard.evaluateFlags(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = 0
        )
        assertFalse(normalPolicy.isSensitiveContext)

        // Sensitive context suppresses suggestions even for learned words
        MultilingualSuggestionEngine.recordSuggestionAccepted(
            context = null,
            textBeforeToken = "secret ",
            acceptedWord = "mycustomtoken",
            languageId = "en",
            isSensitiveContext = true
        )
        assertEquals(0, SmartWordPredictor.getLearnedWordCount())
        val predInSensitiveField = SmartWordPredictor.predict(
            textBeforeCursor = "good ",
            languageId = "en",
            isSensitiveContext = true
        )
        assertTrue(predInSensitiveField.isSensitiveContext)
    }

    @Test
    fun `language detector detects scripts accurately`() {
        assertTrue(LanguageDetector.containsBengali("ভালোবাসা"))
        assertTrue(LanguageDetector.containsDevanagari("नमस्ते"))
        assertTrue(LanguageDetector.isLatinToken("keyboard"))
        val detectedBnMode = LanguageDetector.detect(
            recentText = "ami valo",
            currentToken = "achi",
            previousToken = "valo",
            activeLanguageId = "bn"
        )
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, detectedBnMode.tokenLanguage)

        val detectedEnMode = LanguageDetector.detect(
            recentText = "ami valo",
            currentToken = "achi",
            previousToken = "valo",
            activeLanguageId = "en"
        )
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, detectedEnMode.tokenLanguage)
    }
}
