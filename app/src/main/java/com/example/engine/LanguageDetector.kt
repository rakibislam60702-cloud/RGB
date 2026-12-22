package com.example.engine

import com.example.engine.prediction.OfflineModelLoader

/**
 * Automatic script, token, and sentence-context language detector.
 *
 * Distinguishes:
 * - English (`ENGLISH`)
 * - Bengali Unicode (`BENGALI`)
 * - Romanized Bengali (`ROMAN_BENGALI`) — detects Banglish-to-Bangla words like `ami`, `valo`, `achi`, `tumi`, `kemon`
 *   without misclassifying them as English, even when active keyboard mode is English!
 * - Hindi Devanagari (`HINDI`)
 * - Arabic (`ARABIC`) & Urdu (`URDU`)
 * - Mixed Bengali-English (`MIXED_BN_EN`) & Mixed Hindi-English (`MIXED_HI_EN`)
 */
object LanguageDetector {

    enum class DetectedLanguage {
        ENGLISH,
        BENGALI,
        ROMAN_BENGALI,
        HINDI,
        ARABIC,
        URDU,
        MIXED_BN_EN,
        MIXED_HI_EN
    }

    data class DetectionResult(
        val tokenLanguage: DetectedLanguage,
        val sentenceLanguage: DetectedLanguage,
        val hasBengaliContext: Boolean,
        val hasHindiContext: Boolean,
        val hasEnglishContext: Boolean
    )

    private val romanBengaliKeysLower: Set<String> by lazy {
        MultilingualDictionaries.romanBengaliToBangla.keys +
            MultilingualDictionaries.romanBengaliBigrams.keys
    }

    private val englishSetLower: Set<String> by lazy {
        MultilingualDictionaries.englishDictionary.mapTo(HashSet()) { it.lowercase() } +
            MultilingualDictionaries.englishTypoCorrections.keys +
            MultilingualDictionaries.englishBigrams.keys
    }

    private fun isKnownEnglishWord(lower: String): Boolean {
        if (lower in englishSetLower) return true
        return OfflineModelLoader.peekLanguageBundle("en")?.trie?.containsExact(lower) == true
    }

    private fun isKnownRomanBengaliKey(lower: String): Boolean {
        if (lower in romanBengaliKeysLower) return true
        val rb = OfflineModelLoader.peekRomanizedBundle() ?: return false
        return rb.romanToBangla.containsKey(lower) || rb.contextNextBangla.containsKey(lower)
    }

    private fun hasEnglishPrefix(lower: String): Boolean {
        if (englishSetLower.any { it.startsWith(lower) }) return true
        return OfflineModelLoader.peekLanguageBundle("en")?.trie?.searchPrefix(lower, limit = 1)?.isNotEmpty() == true
    }

    private fun hasRomanBengaliPrefix(lower: String): Boolean {
        if (romanBengaliKeysLower.any { it.startsWith(lower) }) return true
        val rb = OfflineModelLoader.peekRomanizedBundle() ?: return false
        return rb.romanTrie.searchPrefix(lower, limit = 1).isNotEmpty()
    }

    private val romanBengaliSuffixPattern = Regex(
        "^[a-z]+(chi|cho|chen|chho|chhi|bo|te|ke|der|gulo|ta|ti|ai|oy|ye|lam|len|ben|ish|si|so)$"
    )

    fun containsBengali(text: String): Boolean =
        text.any { it in '\u0980'..'\u09FF' }

    fun containsDevanagari(text: String): Boolean =
        text.any { it in '\u0900'..'\u097F' }

    fun containsArabicScript(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }

    fun isLatinToken(text: String): Boolean =
        text.any { it in 'a'..'z' || it in 'A'..'Z' }

    fun isUrduSpecificChar(ch: Char): Boolean =
        ch == 'پ' || ch == 'چ' || ch == 'ژ' || ch == 'گ' || ch == 'ے' ||
            ch == 'ہ' || ch == 'ں' || ch == 'ڈ' || ch == 'ڑ' || ch == 'ٹ' ||
            ch == 'ک' || ch == 'ی' || ch == 'ھ'

    fun detect(
        recentText: String,
        currentToken: String,
        previousToken: String,
        activeLanguageId: String
    ): DetectionResult {
        val active = activeLanguageId.lowercase()
        // VIP Banglish (`bn_en`) intentionally keeps strict one-way Romanized output
        if (active == "bn_en") {
            return DetectionResult(
                tokenLanguage = DetectedLanguage.ENGLISH,
                sentenceLanguage = DetectedLanguage.ENGLISH,
                hasBengaliContext = false,
                hasHindiContext = false,
                hasEnglishContext = true
            )
        }

        val tokens = tokenizeRecentWords(recentText)
        var sawBengali = containsBengali(recentText)
        var sawHindi = containsDevanagari(recentText)
        var sawArabic = false
        var sawUrdu = false
        var sawEnglish = false
        var sawRomanBengali = false

        val allowRomanBengali = active == "bn"

        for (tok in tokens) {
            when {
                containsBengali(tok) -> sawBengali = true
                containsDevanagari(tok) -> sawHindi = true
                containsArabicScript(tok) -> {
                    if (active == "ur" || tok.any { isUrduSpecificChar(it) }) {
                        sawUrdu = true
                    } else {
                        sawArabic = true
                    }
                }
                isLatinToken(tok) -> {
                    val lower = tok.lowercase()
                    when {
                        allowRomanBengali && isStrongRomanBengaliToken(lower, previousIsBengali = sawBengali || sawRomanBengali) -> {
                            sawRomanBengali = true
                        }
                        isKnownEnglishWord(lower) -> {
                            sawEnglish = true
                        }
                    }
                }
            }
        }

        val tokenLang = detectSingleToken(
            token = currentToken,
            previousToken = previousToken,
            activeLanguageId = active,
            hasBengaliSentenceContext = sawBengali || sawRomanBengali,
            hasHindiSentenceContext = sawHindi
        )

        val sentenceLang = when {
            (sawBengali || sawRomanBengali) && sawEnglish -> DetectedLanguage.MIXED_BN_EN
            sawHindi && sawEnglish -> DetectedLanguage.MIXED_HI_EN
            tokenLang == DetectedLanguage.BENGALI || sawBengali -> DetectedLanguage.BENGALI
            tokenLang == DetectedLanguage.ROMAN_BENGALI || sawRomanBengali -> DetectedLanguage.ROMAN_BENGALI
            tokenLang == DetectedLanguage.HINDI || sawHindi -> DetectedLanguage.HINDI
            tokenLang == DetectedLanguage.URDU || sawUrdu -> DetectedLanguage.URDU
            tokenLang == DetectedLanguage.ARABIC || sawArabic -> DetectedLanguage.ARABIC
            else -> defaultLanguageForId(active)
        }

        return DetectionResult(
            tokenLanguage = tokenLang,
            sentenceLanguage = sentenceLang,
            hasBengaliContext = sawBengali || sawRomanBengali,
            hasHindiContext = sawHindi,
            hasEnglishContext = sawEnglish
        )
    }

    fun isStrongRomanBengaliToken(
        lowerToken: String,
        previousIsBengali: Boolean = false
    ): Boolean {
        if (lowerToken.isEmpty() || !isLatinToken(lowerToken)) return false
        // Common English words like "hello", "good", "very", "happy" remain English
        if (lowerToken in MultilingualDictionaries.ambiguousEnglishOverRoman) {
            return false
        }
        // Exact Roman-Bengali dictionary hit (not in English dictionary, or explicit Bengali preference)
        if (isKnownRomanBengaliKey(lowerToken) && !isKnownEnglishWord(lowerToken)) {
            return true
        }
        // Known Roman-Bengali words that shouldn't be treated as English unless clearly English
        if (lowerToken in setOf("ami", "amar", "tumi", "tomar", "tomake", "kemon", "kmn", "valo", "bhalo",
                "achi", "acho", "achen", "korchi", "korcho", "bhalobashi", "valobashi", "bhalobasha",
                "valobasha", "nam", "rakib", "rakibul", "rakesh", "rakhi", "rahul", "rahim", "rahman",
                "rahat", "assalamu", "alaikum", "walaikum", "alhamdulillah", "inshallah", "mashallah",
                "bismillah", "dhonnobad", "kothay", "ekhon", "accha", "khub", "onek", "jacchi",
                "aschi", "bolchi", "parbo", "khabar", "ghum", "bondhu", "bhai", "vai", "bari")
        ) {
            return true
        }
        if (previousIsBengali && lowerToken.length >= 2) {
            if (hasRomanBengaliPrefix(lowerToken) && !isKnownEnglishWord(lowerToken)) {
                return true
            }
            if (romanBengaliSuffixPattern.matches(lowerToken) && !isKnownEnglishWord(lowerToken)) {
                return true
            }
        }
        return false
    }

    private fun detectSingleToken(
        token: String,
        previousToken: String,
        activeLanguageId: String,
        hasBengaliSentenceContext: Boolean,
        hasHindiSentenceContext: Boolean
    ): DetectedLanguage {
        if (token.isNotEmpty()) {
            if (containsBengali(token)) return DetectedLanguage.BENGALI
            if (containsDevanagari(token)) return DetectedLanguage.HINDI
            if (containsArabicScript(token)) {
                return if (activeLanguageId == "ur" || token.any { isUrduSpecificChar(it) }) {
                    DetectedLanguage.URDU
                } else {
                    DetectedLanguage.ARABIC
                }
            }
            val lower = token.lowercase()
            if (isLatinToken(lower)) {
                val allowRomanBengali = activeLanguageId == "bn"
                val prevLower = previousToken.lowercase()
                val prevIsBn = containsBengali(previousToken) ||
                    (allowRomanBengali && isStrongRomanBengaliToken(prevLower, hasBengaliSentenceContext))

                // Explicit Hindi mode with Roman-Hindi cue
                if (activeLanguageId == "hi" &&
                    (lower in MultilingualDictionaries.romanHindiToDevanagari ||
                        MultilingualDictionaries.romanHindiToDevanagari.keys.any { it.startsWith(lower) && lower.length >= 2 }) &&
                    lower !in MultilingualDictionaries.ambiguousEnglishOverRoman
                ) {
                    return DetectedLanguage.HINDI
                }

                // Strong unambiguous English word or English typo -> English even in mixed sentence
                if (lower in MultilingualDictionaries.ambiguousEnglishOverRoman ||
                    lower in MultilingualDictionaries.englishTypoCorrections ||
                    (isKnownEnglishWord(lower) && !isKnownRomanBengaliKey(lower))
                ) {
                    return DetectedLanguage.ENGLISH
                }

                // Strong Roman-Bengali match (only in Bengali mode so English mode stays strictly Latin/English)
                if (allowRomanBengali && isStrongRomanBengaliToken(lower, previousIsBengali = prevIsBn || hasBengaliSentenceContext)) {
                    return DetectedLanguage.ROMAN_BENGALI
                }

                // When active keyboard tab is Bengali (`bn`) and user types Latin prefix
                if (activeLanguageId == "bn") {
                    return if (hasRomanBengaliPrefix(lower) || lower.length <= 4) {
                        DetectedLanguage.ROMAN_BENGALI
                    } else if (hasEnglishPrefix(lower)) {
                        DetectedLanguage.ENGLISH
                    } else {
                        DetectedLanguage.ROMAN_BENGALI
                    }
                }

                // In Bengali mode: check if prefix uniquely begins a Roman-Bengali word after BN context
                if (allowRomanBengali &&
                    (prevIsBn || hasBengaliSentenceContext) &&
                    lower.length >= 2 &&
                    hasRomanBengaliPrefix(lower) &&
                    !isKnownEnglishWord(lower)
                ) {
                    return DetectedLanguage.ROMAN_BENGALI
                }

                return DetectedLanguage.ENGLISH
            }
        }

        // Trailing space or empty token: decide from previousToken / sentence context / activeLanguageId
        if (previousToken.isNotEmpty()) {
            if (containsBengali(previousToken)) return DetectedLanguage.BENGALI
            if (containsDevanagari(previousToken)) return DetectedLanguage.HINDI
            if (containsArabicScript(previousToken)) {
                return if (activeLanguageId == "ur" || previousToken.any { isUrduSpecificChar(it) }) {
                    DetectedLanguage.URDU
                } else {
                    DetectedLanguage.ARABIC
                }
            }
            val prevLower = previousToken.lowercase()
            if (activeLanguageId == "hi" && prevLower in MultilingualDictionaries.romanHindiToDevanagari) {
                return DetectedLanguage.HINDI
            }
            if (activeLanguageId == "bn" && isStrongRomanBengaliToken(prevLower, hasBengaliSentenceContext)) {
                return DetectedLanguage.ROMAN_BENGALI
            }
            if (isKnownEnglishWord(prevLower)) {
                return DetectedLanguage.ENGLISH
            }
        }

        return when {
            activeLanguageId == "bn" -> DetectedLanguage.BENGALI
            activeLanguageId == "hi" -> DetectedLanguage.HINDI
            activeLanguageId == "ar" -> DetectedLanguage.ARABIC
            activeLanguageId == "ur" -> DetectedLanguage.URDU
            activeLanguageId == "bn" && hasBengaliSentenceContext -> DetectedLanguage.ROMAN_BENGALI
            hasHindiSentenceContext -> DetectedLanguage.HINDI
            else -> defaultLanguageForId(activeLanguageId)
        }
    }

    private fun defaultLanguageForId(activeLanguageId: String): DetectedLanguage = when (activeLanguageId) {
        "bn" -> DetectedLanguage.BENGALI
        "hi" -> DetectedLanguage.HINDI
        "ar" -> DetectedLanguage.ARABIC
        "ur" -> DetectedLanguage.URDU
        else -> DetectedLanguage.ENGLISH
    }

    private fun tokenizeRecentWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.trim()
            .takeLast(140)
            .split(Regex("[\\s.,!?।؟،؛۔;:\\n\"'()\\[\\]{}]+"))
            .filter { it.isNotBlank() }
    }
}
