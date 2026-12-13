package com.example.engine

import android.content.Context
import android.content.SharedPreferences
import com.example.engine.LanguageDetector.DetectedLanguage

/**
 * Advanced On-Device Multilingual Smart Typing Suggestion Engine.
 *
 * Capabilities:
 * - Supports English, Bengali Unicode, Romanized Bengali -> Bangla transliteration,
 *   Hindi (Devanagari), Mixed Bengali-English, Mixed Hindi-English, plus Arabic & Urdu starter packs.
 * - Real-time suggestions from the very first meaningful character through arbitrarily long sentences.
 * - Context-aware trigram, bigram, prefix completion, and fuzzy spell correction.
 * - Strictly 3 ranked word chips:
 *     1. Best contextual match (learned user preference / phrase / exact transliteration)
 *     2. Best spell correction or Roman-Bengali transliteration / completion
 *     3. Alternative completion or next-word prediction
 * - Dynamic personal learning persisted via SharedPreferences without ever auto-overwriting typed text.
 * - Contextual emoji suggestions across English, Bengali, Romanized Bengali, and Hindi.
 */
object MultilingualSuggestionEngine {

    private const val PREFS_NAME = "ai_keyboard_user_dictionary"
    private const val MAX_USER_WORDS_PER_LANG = 250
    private const val MAX_USER_BIGRAMS_PER_LANG = 180
    private const val MAX_SUGGESTIONS = 3
    private const val CONTEXT_TAIL_WINDOW = 180

    @Volatile
    private var appPrefs: SharedPreferences? = null

    private val userWordFreqs = mutableMapOf<String, MutableMap<String, Int>>()
    private val userBigrams = mutableMapOf<String, MutableMap<String, MutableMap<String, Int>>>()
    private val loadedLangs = mutableSetOf<String>()

    private const val MAX_CACHE_ENTRIES = 256
    private val cacheLock = Any()
    private val predictionCache = object : LinkedHashMap<String, EnginePrediction>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, EnginePrediction>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    @Volatile
    var learningRevision: Int = 0
        private set

    data class EnginePrediction(
        val suggestions: List<String>,
        val currentTokenLength: Int,
        val stickerPhrase: String,
        val banglaConvertSource: String = "",
        val banglaConvertPreview: String = "",
        val suggestedEmojis: List<String> = emptyList(),
        val detectedLanguage: DetectedLanguage = DetectedLanguage.ENGLISH
    )

    fun init(context: Context) {
        if (appPrefs == null) {
            synchronized(this) {
                if (appPrefs == null) {
                    appPrefs = runCatching {
                        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    }.getOrNull()
                }
            }
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            predictionCache.clear()
        }
    }

    internal fun resetInMemoryStateForTesting() {
        synchronized(this) {
            userWordFreqs.clear()
            userBigrams.clear()
            loadedLangs.clear()
            learningRevision = 0
        }
        clearCache()
    }

    /**
     * Records a tapped suggestion chip to boost future contextual ranking for this word and bigram.
     */
    fun recordSuggestionAccepted(
        context: Context?,
        textBeforeToken: String,
        acceptedWord: String,
        languageId: String
    ) {
        val cleanWord = acceptedWord.trim()
        if (cleanWord.isEmpty()) return
        if (context != null) {
            learnFromCompletedInput(
                context = context,
                textBeforeCursor = "${textBeforeToken.trimEnd()} $cleanWord",
                languageId = languageId,
                weightBoost = 2
            )
        } else {
            val lang = resolveStorageLang(languageId, cleanWord)
            val prevWord = extractLastCompletedWord(textBeforeToken)
            synchronized(this) {
                recordWordLocked(lang, cleanWord, prevWord, weightBoost = 2)
                learningRevision++
                clearCache()
            }
        }
    }

    fun learnFromCompletedInput(
        context: Context,
        textBeforeCursor: String,
        languageId: String,
        weightBoost: Int = 1
    ) {
        runCatching {
            init(context)
            val baseLang = normalizeLang(languageId)
            ensureLoaded(baseLang)

            val effectiveInput = if (baseLang == "bn_en" && BengaliTransliterator.containsBengaliScript(textBeforeCursor)) {
                BengaliTransliterator.transliterate(textBeforeCursor, capitalizeSentences = false)
            } else {
                textBeforeCursor
            }

            val tokens = effectiveInput
                .trim()
                .takeLast(CONTEXT_TAIL_WINDOW)
                .split(Regex("[\\s.,!?।;:\\n]+"))
                .map { it.trim() }
                .filter { it.length >= 2 && it.length <= 28 }

            if (tokens.isEmpty()) return
            val lastWord = tokens.last()
            val prevWord = if (tokens.size >= 2) tokens[tokens.size - 2] else null
            if (baseLang == "bn_en" && BengaliTransliterator.containsBengaliScript(lastWord)) return

            val storageLang = resolveStorageLang(baseLang, lastWord)
            ensureLoaded(storageLang)

            synchronized(this) {
                recordWordLocked(storageLang, lastWord, prevWord, weightBoost)
                persistUserDictionaryLocked(storageLang)
                learningRevision++
                clearCache()
            }
        }
    }

    fun predict(
        textBeforeCursor: String,
        languageId: String,
        context: Context? = null,
        systemSpellHints: List<String> = emptyList()
    ): EnginePrediction {
        return runCatching {
            if (context != null) init(context)
            val lang = normalizeLang(languageId)
            ensureLoaded(lang)

            val recentTail = if (textBeforeCursor.length > CONTEXT_TAIL_WINDOW) {
                textBeforeCursor.takeLast(CONTEXT_TAIL_WINDOW)
            } else {
                textBeforeCursor
            }

            val useCache = systemSpellHints.isEmpty()
            val cacheKey = if (useCache) "$lang|$learningRevision|$recentTail" else ""
            if (useCache) {
                synchronized(cacheLock) { predictionCache[cacheKey] }?.let { return@runCatching it }
            }

            val stickerPhrase = extractStickerPhrase(recentTail)
            val endedWithSpace = recentTail.isNotEmpty() && recentTail.last().isWhitespace()
            val endedWithBoundaryPunct = recentTail.isNotEmpty() &&
                !endedWithSpace &&
                isPunctuationBoundary(recentTail.last())
            val emojiHints = suggestContextualEmojis(recentTail)

            val banglaSource = if (lang == "bn_en") {
                BengaliTransliterator.extractConvertibleBengaliSegment(recentTail)
            } else {
                ""
            }
            val banglaPreview = if (banglaSource.isNotEmpty()) {
                BengaliTransliterator.transliterate(banglaSource, capitalizeSentences = true)
            } else {
                ""
            }

            if (recentTail.isBlank()) {
                val starterRes = EnginePrediction(
                    suggestions = mergedStarters(lang).take(MAX_SUGGESTIONS),
                    currentTokenLength = 0,
                    stickerPhrase = "",
                    banglaConvertSource = banglaSource,
                    banglaConvertPreview = banglaPreview,
                    suggestedEmojis = emptyList(),
                    detectedLanguage = languageFromId(lang)
                )
                if (useCache) synchronized(cacheLock) { predictionCache[cacheKey] = starterRes }
                return@runCatching starterRes
            }

            val currentWord = if (endedWithSpace || endedWithBoundaryPunct) {
                ""
            } else {
                extractCurrentTypingWord(recentTail)
            }
            val textBeforeToken = if (currentWord.isNotEmpty()) {
                recentTail.dropLast(currentWord.length)
            } else {
                recentTail
            }
            val previousTokens = tokenizeCompletedWords(textBeforeToken)
            val previousWord = previousTokens.lastOrNull().orEmpty()
            val previousTwoWords = if (previousTokens.size >= 2) {
                "${previousTokens[previousTokens.size - 2]} $previousWord"
            } else {
                ""
            }

            val detection = LanguageDetector.detect(
                recentText = recentTail,
                currentToken = currentWord,
                previousToken = previousWord,
                activeLanguageId = lang
            )

            // Space / punctuation or empty current token -> Next-word context predictions
            if (currentWord.isEmpty()) {
                val nextWords = computeNextWordRanked(
                    prevWord = previousWord,
                    prevTwoWords = previousTwoWords,
                    lang = lang,
                    detection = detection
                )
                val nextRes = EnginePrediction(
                    suggestions = nextWords.ifEmpty { mergedStarters(lang) }.take(MAX_SUGGESTIONS),
                    currentTokenLength = 0,
                    stickerPhrase = stickerPhrase,
                    banglaConvertSource = banglaSource,
                    banglaConvertPreview = banglaPreview,
                    suggestedEmojis = emojiHints,
                    detectedLanguage = detection.tokenLanguage
                )
                if (useCache) synchronized(cacheLock) { predictionCache[cacheKey] = nextRes }
                return@runCatching nextRes
            }

            val rankedSuggestions = computeTypingTokenRanked(
                currentWord = currentWord,
                prevWord = previousWord,
                prevTwoWords = previousTwoWords,
                textBeforeToken = textBeforeToken,
                lang = lang,
                detection = detection,
                systemSpellHints = systemSpellHints
            )

            val finalSuggestions = rankedSuggestions
                .ifEmpty { mergedStarters(lang) }
                .distinct()
                .take(MAX_SUGGESTIONS)

            val result = EnginePrediction(
                suggestions = finalSuggestions,
                currentTokenLength = currentWord.length,
                stickerPhrase = stickerPhrase,
                banglaConvertSource = banglaSource,
                banglaConvertPreview = banglaPreview,
                suggestedEmojis = emojiHints,
                detectedLanguage = detection.tokenLanguage
            )
            if (useCache) synchronized(cacheLock) { predictionCache[cacheKey] = result }
            result
        }.getOrElse {
            EnginePrediction(
                suggestions = MultilingualDictionaries.englishStarters.take(MAX_SUGGESTIONS),
                currentTokenLength = 0,
                stickerPhrase = ""
            )
        }
    }

    private fun computeNextWordRanked(
        prevWord: String,
        prevTwoWords: String,
        lang: String,
        detection: LanguageDetector.DetectionResult
    ): List<String> {
        if (lang == "bn_en") {
            return nextWordBanglish(prevWord).take(MAX_SUGGESTIONS)
        }

        val candidates = linkedSetOf<String>()
        val activeLang = when (detection.tokenLanguage) {
            DetectedLanguage.BENGALI, DetectedLanguage.ROMAN_BENGALI -> "bn"
            DetectedLanguage.HINDI -> "hi"
            DetectedLanguage.ARABIC -> "ar"
            DetectedLanguage.URDU -> "ur"
            else -> if (lang in setOf("bn", "hi", "ar", "ur")) lang else "en"
        }

        ensureLoaded(activeLang)

        // 1. User-learned bigram boost (highest priority when learned)
        val prevLookup = if (activeLang == "en") prevWord.lowercase() else prevWord
        synchronized(this) {
            userBigrams[activeLang]?.get(prevLookup)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.forEach { candidates.add(it) }
        }
        // Also check transliterated Roman Bengali user bigrams if previous word was Roman Bengali
        if (detection.tokenLanguage == DetectedLanguage.ROMAN_BENGALI) {
            val mappedBn = MultilingualDictionaries.romanBengaliToBangla[prevWord.lowercase()]
            if (!mappedBn.isNullOrBlank()) {
                synchronized(this) {
                    userBigrams["bn"]?.get(mappedBn)
                        ?.entries
                        ?.sortedByDescending { it.value }
                        ?.map { it.key }
                        ?.forEach { candidates.add(it) }
                }
            }
        }

        // 2. Trigram context match (e.g., "ami valo" -> "আছি", "how are" -> "you")
        val twoLower = prevTwoWords.lowercase()
        val prevLower = prevWord.lowercase()
        when (detection.tokenLanguage) {
            DetectedLanguage.ROMAN_BENGALI -> {
                MultilingualDictionaries.romanBengaliTrigrams[twoLower]?.forEach { candidates.add(it) }
                val mappedTwo = normalizeWordsToBangla(twoLower)
                MultilingualDictionaries.bengaliTrigrams[mappedTwo]?.forEach { candidates.add(it) }
                MultilingualDictionaries.romanBengaliBigrams[prevLower]?.forEach { candidates.add(it) }
                val mappedPrev = MultilingualDictionaries.romanBengaliToBangla[prevLower]
                if (!mappedPrev.isNullOrBlank()) {
                    MultilingualDictionaries.bengaliBigrams[mappedPrev]?.forEach { candidates.add(it) }
                }
            }
            DetectedLanguage.BENGALI -> {
                MultilingualDictionaries.bengaliTrigrams[prevTwoWords]?.forEach { candidates.add(it) }
                MultilingualDictionaries.bengaliBigrams[prevWord]?.forEach { candidates.add(it) }
            }
            DetectedLanguage.HINDI -> {
                val mappedPrev = if (LanguageDetector.isLatinToken(prevWord)) {
                    MultilingualDictionaries.romanHindiToDevanagari[prevLower] ?: prevWord
                } else prevWord
                MultilingualDictionaries.hindiTrigrams[prevTwoWords]?.forEach { candidates.add(it) }
                MultilingualDictionaries.hindiBigrams[mappedPrev]?.forEach { candidates.add(it) }
            }
            DetectedLanguage.ARABIC -> {
                MultilingualDictionaries.arabicBigrams[prevWord]?.forEach { candidates.add(it) }
            }
            DetectedLanguage.URDU -> {
                MultilingualDictionaries.urduBigrams[prevWord]?.forEach { candidates.add(it) }
            }
            else -> {
                MultilingualDictionaries.englishTrigrams[twoLower]?.forEach { candidates.add(it) }
                MultilingualDictionaries.englishBigrams[prevLower]?.forEach { candidates.add(it) }
            }
        }

        // 3. Fill remaining slots with natural language starters/high-frequency words
        if (candidates.size < MAX_SUGGESTIONS) {
            mergedStarters(activeLang).forEach { candidates.add(it) }
        }
        return candidates.take(MAX_SUGGESTIONS)
    }

    private fun computeTypingTokenRanked(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        textBeforeToken: String,
        lang: String,
        detection: LanguageDetector.DetectionResult,
        systemSpellHints: List<String>
    ): List<String> {
        if (lang == "bn_en") {
            return predictBanglishToken(currentWord, textBeforeToken).take(MAX_SUGGESTIONS)
        }

        return when (detection.tokenLanguage) {
            DetectedLanguage.ROMAN_BENGALI -> rankRomanBengaliToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords
            )
            DetectedLanguage.BENGALI -> rankBengaliToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords
            )
            DetectedLanguage.HINDI -> rankHindiToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords
            )
            DetectedLanguage.ARABIC -> rankScriptDictionaryToken(
                currentWord = currentWord,
                lang = "ar",
                dictionary = MultilingualDictionaries.arabicDictionary,
                bigrams = MultilingualDictionaries.arabicBigrams,
                prevWord = prevWord
            )
            DetectedLanguage.URDU -> rankScriptDictionaryToken(
                currentWord = currentWord,
                lang = "ur",
                dictionary = MultilingualDictionaries.urduDictionary,
                bigrams = MultilingualDictionaries.urduBigrams,
                prevWord = prevWord
            )
            else -> rankEnglishToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                systemSpellHints = systemSpellHints
            )
        }
    }

    private fun rankEnglishToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        systemSpellHints: List<String>
    ): List<String> {
        ensureLoaded("en")
        val lower = currentWord.lowercase()
        val prevLower = prevWord.lowercase()
        val twoLower = prevTwoWords.lowercase()

        // Gather contextual predictions from trigram + bigram + learned bigrams that match prefix or fit context
        val contextBoostSet = linkedSetOf<String>()
        synchronized(this) {
            userBigrams["en"]?.get(prevLower)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.forEach { contextBoostSet.add(it) }
        }
        MultilingualDictionaries.englishTrigrams[twoLower]?.forEach { contextBoostSet.add(it) }
        MultilingualDictionaries.englishBigrams[prevLower]?.forEach { contextBoostSet.add(it) }

        val contextPrefixMatches = contextBoostSet.filter {
            it.lowercase().startsWith(lower)
        }.map { matchCase(it, currentWord) }

        val learnedMatches = synchronized(this) {
            userWordFreqs["en"].orEmpty()
                .entries
                .filter { (w, _) -> w.startsWith(lower) }
                .sortedByDescending { it.value }
                .map { matchCase(it.key, currentWord) }
        }

        val isExactKnown = MultilingualDictionaries.englishDictionary.any { it.equals(lower, ignoreCase = true) }
        val spellCandidates = MultilingualSpellChecker.correctEnglish(currentWord, maxResults = 3)
        val exactTypoFix = spellCandidates.firstOrNull { it.isExactCorrectionRule }?.word
        val fuzzySpell = spellCandidates.filter { !it.isExactCorrectionRule }.map { it.word }

        val prefixMatches = MultilingualDictionaries.englishDictionary
            .withIndex()
            .filter { (_, word) -> word.startsWith(lower) }
            .sortedWith(
                compareBy<IndexedValue<String>>(
                    { !it.value.equals(lower, ignoreCase = true) },
                    { it.index }
                )
            )
            .map { matchCase(it.value, currentWord) }

        // Build strict 3-slot ranking:
        // Slot 1: Best contextual match (context prefix / exact known or typo fix / learned favorite)
        // Slot 2: Spell correction or top prefix completion
        // Slot 3: Alternative completion or next-word prediction
        val ordered = linkedSetOf<String>()

        if (exactTypoFix != null) {
            ordered.add(exactTypoFix)
        }
        contextPrefixMatches.firstOrNull()?.let { ordered.add(it) }
        learnedMatches.firstOrNull()?.let { ordered.add(it) }
        if (isExactKnown) {
            ordered.add(matchCase(lower, currentWord))
        }
        prefixMatches.firstOrNull { it.lowercase() != lower }?.let { ordered.add(it) }

        // Slot 2: correction or second completion
        fuzzySpell.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        systemSpellHints.forEach { hint ->
            if (ordered.size < MAX_SUGGESTIONS && LanguageDetector.isLatinToken(hint)) {
                ordered.add(matchCase(hint, currentWord))
            }
        }
        prefixMatches.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        learnedMatches.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }

        // Slot 3: contextual next-word continuation when word is already complete/close
        if (ordered.size < MAX_SUGGESTIONS && isExactKnown) {
            MultilingualDictionaries.englishBigrams[lower]?.forEach { nextW ->
                if (ordered.size < MAX_SUGGESTIONS) ordered.add(nextW)
            }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            contextBoostSet.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            MultilingualDictionaries.englishStarters.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }

        return ordered.take(MAX_SUGGESTIONS)
    }

    private fun rankRomanBengaliToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String
    ): List<String> {
        ensureLoaded("bn")
        val lower = currentWord.lowercase()
        val prevLower = prevWord.lowercase()
        val twoLower = prevTwoWords.lowercase()

        val ordered = linkedSetOf<String>()

        // 1. Contextual trigram/bigram candidates matching this Roman prefix or transliteration
        val contextWords = linkedSetOf<String>()
        MultilingualDictionaries.romanBengaliTrigrams[twoLower]?.forEach { contextWords.add(it) }
        val mappedTwo = normalizeWordsToBangla(twoLower)
        MultilingualDictionaries.bengaliTrigrams[mappedTwo]?.forEach { contextWords.add(it) }
        MultilingualDictionaries.romanBengaliBigrams[prevLower]?.forEach { contextWords.add(it) }
        val mappedPrev = MultilingualDictionaries.romanBengaliToBangla[prevLower] ?: prevWord
        if (LanguageDetector.containsBengali(mappedPrev)) {
            MultilingualDictionaries.bengaliBigrams[mappedPrev]?.forEach { contextWords.add(it) }
        }
        synchronized(this) {
            userBigrams["bn"]?.get(mappedPrev)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.forEach { contextWords.add(it) }
        }

        // Exact Roman Bengali mapping
        val exactBangla = MultilingualDictionaries.romanBengaliToBangla[lower]

        // Prefix matches across Roman-Bengali dictionary
        val romanPrefixTargets = MultilingualDictionaries.romanBengaliToBangla.entries
            .filter { (romanKey, _) -> romanKey.startsWith(lower) }
            .sortedBy { it.key.length }
            .map { it.value }

        // If any context prediction matches the exact transliteration or prefix target, put it in Slot 1!
        val candidatePool = buildSet {
            exactBangla?.let { add(it) }
            addAll(romanPrefixTargets)
        }
        contextWords.firstOrNull { it in candidatePool }?.let { ordered.add(it) }

        if (exactBangla != null) {
            ordered.add(exactBangla)
        }
        MultilingualDictionaries.romanBengaliAlternates[lower]?.forEach {
            if (ordered.size < MAX_SUGGESTIONS) ordered.add(it)
        }

        // Fuzzy Roman-Bengali spell correction + phonetic transliteration
        val spellFixes = MultilingualSpellChecker.correctRomanBengali(lower, maxResults = 3)
        spellFixes.forEach { cand ->
            if (ordered.size < MAX_SUGGESTIONS) ordered.add(cand.word)
        }

        romanPrefixTargets.forEach { target ->
            if (ordered.size < MAX_SUGGESTIONS) ordered.add(target)
        }

        // Contextual follow-up words if exact match was found
        if (ordered.size < MAX_SUGGESTIONS && exactBangla != null) {
            MultilingualDictionaries.bengaliBigrams[exactBangla]?.forEach { nextW ->
                if (ordered.size < MAX_SUGGESTIONS) ordered.add(nextW)
            }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            PowerfulBanglaEngine.buildBanglaSuggestions(lower).forEach {
                if (ordered.size < MAX_SUGGESTIONS) ordered.add(it)
            }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            contextWords.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }

        return ordered.take(MAX_SUGGESTIONS)
    }

    private fun rankBengaliToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String
    ): List<String> {
        ensureLoaded("bn")
        val ordered = linkedSetOf<String>()

        val contextWords = linkedSetOf<String>()
        synchronized(this) {
            userBigrams["bn"]?.get(prevWord)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.forEach { contextWords.add(it) }
        }
        MultilingualDictionaries.bengaliTrigrams[prevTwoWords]?.forEach { contextWords.add(it) }
        MultilingualDictionaries.bengaliBigrams[prevWord]?.forEach { contextWords.add(it) }

        // Typo / grammar normalization first when user made a known mistake (e.g., "ভাল" -> "ভালো", "কিবোট" -> "কিবোর্ড")
        val spellFixes = MultilingualSpellChecker.correctBengali(currentWord, maxResults = 3)
        spellFixes.firstOrNull { it.isExactCorrectionRule }?.let { ordered.add(it.word) }

        // Contextual prefix match
        contextWords.firstOrNull { it.startsWith(currentWord) }?.let { ordered.add(it) }

        if (currentWord in MultilingualDictionaries.bengaliDictionary) {
            ordered.add(currentWord)
        }

        // User-learned words matching prefix
        synchronized(this) {
            userWordFreqs["bn"].orEmpty()
                .entries
                .filter { (w, _) -> w.startsWith(currentWord) && w != currentWord }
                .sortedByDescending { it.value }
                .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.key) }
        }

        // Exact prefix dictionary matches
        MultilingualDictionaries.bengaliDictionary
            .filter { it.startsWith(currentWord) && it != currentWord }
            .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }

        // Fuzzy edit-distance corrections
        spellFixes.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.word) }

        // PowerfulBanglaEngine + contains fallback
        PowerfulBanglaEngine.buildBanglaSuggestions(currentWord).forEach {
            if (ordered.size < MAX_SUGGESTIONS) ordered.add(it)
        }

        // Keep next-word continuations if needed so bar never looks stuck
        if (ordered.size < MAX_SUGGESTIONS && currentWord in MultilingualDictionaries.bengaliDictionary) {
            MultilingualDictionaries.bengaliBigrams[currentWord]?.forEach {
                if (ordered.size < MAX_SUGGESTIONS) ordered.add(it)
            }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            contextWords.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            MultilingualDictionaries.bengaliStarters.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }

        return ordered.take(MAX_SUGGESTIONS)
    }

    private fun rankHindiToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String
    ): List<String> {
        ensureLoaded("hi")
        val ordered = linkedSetOf<String>()

        val contextWords = linkedSetOf<String>()
        synchronized(this) {
            userBigrams["hi"]?.get(prevWord)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.forEach { contextWords.add(it) }
        }
        MultilingualDictionaries.hindiTrigrams[prevTwoWords]?.forEach { contextWords.add(it) }
        MultilingualDictionaries.hindiBigrams[prevWord]?.forEach { contextWords.add(it) }

        val spellFixes = MultilingualSpellChecker.correctHindi(currentWord, maxResults = 3)
        spellFixes.firstOrNull { it.isExactCorrectionRule }?.let { ordered.add(it.word) }

        contextWords.firstOrNull { it.startsWith(currentWord) }?.let { ordered.add(it) }

        if (currentWord in MultilingualDictionaries.hindiDictionary) {
            ordered.add(currentWord)
        }

        synchronized(this) {
            userWordFreqs["hi"].orEmpty()
                .entries
                .filter { (w, _) -> w.startsWith(currentWord) && w != currentWord }
                .sortedByDescending { it.value }
                .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.key) }
        }

        MultilingualDictionaries.hindiDictionary
            .filter { it.startsWith(currentWord) && it != currentWord }
            .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }

        spellFixes.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.word) }

        if (ordered.size < MAX_SUGGESTIONS && currentWord in MultilingualDictionaries.hindiDictionary) {
            MultilingualDictionaries.hindiBigrams[currentWord]?.forEach {
                if (ordered.size < MAX_SUGGESTIONS) ordered.add(it)
            }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            contextWords.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            MultilingualDictionaries.hindiStarters.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }

        return ordered.take(MAX_SUGGESTIONS)
    }

    private fun rankScriptDictionaryToken(
        currentWord: String,
        lang: String,
        dictionary: List<String>,
        bigrams: Map<String, List<String>>,
        prevWord: String
    ): List<String> {
        ensureLoaded(lang)
        val ordered = linkedSetOf<String>()

        synchronized(this) {
            userBigrams[lang]?.get(prevWord)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.filter { it.startsWith(currentWord) }
                ?.forEach { ordered.add(it) }
            userWordFreqs[lang].orEmpty()
                .entries
                .filter { (w, _) -> w.startsWith(currentWord) && w != currentWord }
                .sortedByDescending { it.value }
                .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.key) }
        }

        dictionary.filter { it.startsWith(currentWord) && it != currentWord }
            .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }

        if (ordered.size < MAX_SUGGESTIONS) {
            val maxDist = if (currentWord.length <= 3) 1 else 2
            dictionary.filter { it != currentWord }
                .map { it to MultilingualSpellChecker.damerauLevenshtein(currentWord, it, maxDist) }
                .filter { it.second in 1..maxDist }
                .sortedBy { it.second }
                .forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it.first) }
        }

        if (ordered.size < MAX_SUGGESTIONS) {
            bigrams[prevWord]?.forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_SUGGESTIONS) {
            mergedStarters(lang).forEach { if (ordered.size < MAX_SUGGESTIONS) ordered.add(it) }
        }
        return ordered.take(MAX_SUGGESTIONS)
    }

    // ── VIP Banglish (BN-EN) Strictly Romanized Mode Preservation ───────────────
    private fun nextWordBanglish(prevWord: String): List<String> {
        if (prevWord.isEmpty()) return mergedStarters("bn_en")
        val lookupPrev = if (BengaliTransliterator.containsBengaliScript(prevWord)) {
            BengaliTransliterator.transliterateWord(prevWord).lowercase()
        } else {
            prevWord.lowercase()
        }
        val learnedNext = synchronized(this) {
            userBigrams["bn_en"]?.get(lookupPrev)
                ?.entries
                ?.sortedByDescending { it.value }
                ?.map { it.key }
                ?.filter { !BengaliTransliterator.containsBengaliScript(it) }
                .orEmpty()
        }
        val builtIn = banglishRomanizedBigrams[lookupPrev]
            ?: listOf("kemon", "valo", "ekhon")
        return (learnedNext + builtIn).distinct()
    }

    private fun predictBanglishToken(prefix: String, textBeforeToken: String): List<String> {
        val lower = prefix.lowercase()
        val shouldCap = prefix.firstOrNull()?.isUpperCase() == true
        val learnedMatches = synchronized(this) {
            userWordFreqs["bn_en"].orEmpty()
                .entries
                .filter { (w, _) ->
                    !BengaliTransliterator.containsBengaliScript(w) &&
                        w.startsWith(lower) && !w.equals(lower, ignoreCase = true)
                }
                .sortedByDescending { it.value }
                .map { w ->
                    if (shouldCap && w.key.firstOrNull()?.isLetter() == true && w.key.first().code < 128) {
                        w.key.replaceFirstChar { it.uppercase() }
                    } else w.key
                }
        }
        val romanized = BengaliTransliterator.suggestRomanizedBanglish(prefix, maxItems = 6)
        val englishFallback = if (!BengaliTransliterator.containsBengaliScript(prefix) && romanized.size < 3) {
            MultilingualDictionaries.englishDictionary
                .filter { it.startsWith(lower) && !it.equals(lower, ignoreCase = true) }
                .take(3)
                .map { w -> if (shouldCap) w.replaceFirstChar { it.uppercase() } else w }
        } else {
            emptyList()
        }
        val combined = (romanized + learnedMatches + englishFallback)
            .filter { !BengaliTransliterator.containsBengaliScript(it) }
            .distinct()
        return if (BengaliTransliterator.containsBengaliScript(prefix) &&
            BengaliTransliterator.isSentenceStartContext(textBeforeToken)
        ) {
            combined.map { w -> w.replaceFirstChar { if (it.isLowerCase()) it.uppercaseChar() else it } }
        } else {
            combined
        }
    }

    fun suggestContextualEmojis(textBeforeCursor: String): List<String> {
        if (textBeforeCursor.isBlank()) return emptyList()
        val recentSlice = textBeforeCursor.trimEnd().takeLast(72).lowercase()
        val words = recentSlice.split(Regex("[\\s.,!?।;:\\n]+")).filter { it.isNotBlank() }
        val lastWord = words.lastOrNull().orEmpty()
        val prevWord = if (words.size >= 2) words[words.size - 2] else ""
        val twoWordPhrase = if (prevWord.isNotEmpty()) "$prevWord $lastWord" else ""

        // Check Bengali / English multi-word phrase cues first (e.g., "শুভ জন্মদিন", "good morning")
        if (twoWordPhrase == "শুভ জন্মদিন" || twoWordPhrase == "happy birthday") {
            return MultilingualDictionaries.emojiKeywords["birthday"] ?: emptyList()
        }

        val candidates = listOf(lastWord, prevWord).filter { it.isNotBlank() }
        for (token in candidates) {
            MultilingualDictionaries.emojiKeywords[token]?.let { return it }
            if (token.length >= 3) {
                MultilingualDictionaries.emojiKeywords.entries
                    .firstOrNull { (k, _) -> k.startsWith(token) && k.length >= 4 }
                    ?.let { return it.value }
            }
        }
        return emptyList()
    }

    fun extractStickerPhrase(textBeforeCursor: String): String {
        val lastLine = textBeforeCursor.substringAfterLast('\n').trim()
        if (lastLine.isEmpty()) return ""
        return if (lastLine.length <= 48) lastLine else lastLine.takeLast(48).trimStart()
    }

    // ── Helpers & Persistence ────────────────────────────────────────────────────
    private fun normalizeLang(languageId: String): String = when (languageId) {
        "bn", "bn_en", "hi", "ar", "ur", "en" -> languageId
        else -> "en"
    }

    private fun resolveStorageLang(baseLang: String, word: String): String {
        return when {
            baseLang == "bn_en" -> "bn_en"
            LanguageDetector.containsBengali(word) -> "bn"
            LanguageDetector.containsDevanagari(word) -> "hi"
            LanguageDetector.containsArabicScript(word) -> if (baseLang == "ur") "ur" else "ar"
            else -> if (baseLang in setOf("bn", "hi", "ar", "ur")) "en" else baseLang
        }
    }

    private fun languageFromId(lang: String): DetectedLanguage = when (lang) {
        "bn" -> DetectedLanguage.BENGALI
        "hi" -> DetectedLanguage.HINDI
        "ar" -> DetectedLanguage.ARABIC
        "ur" -> DetectedLanguage.URDU
        else -> DetectedLanguage.ENGLISH
    }

    private fun mergedStarters(lang: String): List<String> {
        val learnedTop = synchronized(this) {
            userWordFreqs[lang].orEmpty()
                .entries
                .filter { it.value >= 2 }
                .sortedByDescending { it.value }
                .map { it.key }
                .filter { word ->
                    if (lang == "bn_en" || lang == "en") !BengaliTransliterator.containsBengaliScript(word) else true
                }
                .take(1)
        }
        val base = when (lang) {
            "bn_en" -> listOf("Tumi", "Ami", "Valo")
            "bn" -> MultilingualDictionaries.bengaliStarters
            "hi" -> MultilingualDictionaries.hindiStarters
            "ar" -> MultilingualDictionaries.arabicStarters
            "ur" -> MultilingualDictionaries.urduStarters
            else -> MultilingualDictionaries.englishStarters
        }
        return (learnedTop + base).distinct().take(MAX_SUGGESTIONS)
    }

    private fun normalizeWordsToBangla(phrase: String): String {
        return phrase.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { tok ->
                MultilingualDictionaries.romanBengaliToBangla[tok] ?: tok
            }
    }

    private fun recordWordLocked(lang: String, lastWord: String, prevWord: String?, weightBoost: Int) {
        val wordsMap = userWordFreqs.getOrPut(lang) { linkedMapOf() }
        val isLatinLang = lang == "en" || lang == "bn_en"
        val canonicalLast = if (isLatinLang) lastWord.lowercase() else lastWord
        wordsMap[canonicalLast] = (wordsMap[canonicalLast] ?: 0) + weightBoost
        trimWordMapIfNeeded(wordsMap)

        if (!prevWord.isNullOrBlank() && !(lang == "bn_en" && BengaliTransliterator.containsBengaliScript(prevWord))) {
            val canonicalPrev = if (isLatinLang) prevWord.lowercase() else prevWord
            val bigramMap = userBigrams.getOrPut(lang) { linkedMapOf() }
            val nexts = bigramMap.getOrPut(canonicalPrev) { linkedMapOf() }
            nexts[lastWord] = (nexts[lastWord] ?: 0) + weightBoost
            trimBigramMapIfNeeded(bigramMap)
        }
    }

    private fun ensureLoaded(lang: String) {
        val prefs = appPrefs ?: return
        synchronized(this) {
            if (lang in loadedLangs) return
            loadedLangs.add(lang)

            runCatching {
                val wordsRaw = prefs.getString("words_$lang", "").orEmpty()
                val wordsMap = linkedMapOf<String, Int>()
                if (wordsRaw.isNotBlank()) {
                    wordsRaw.split('|').forEach { entry ->
                        val idx = entry.lastIndexOf(':')
                        if (idx > 0) {
                            val word = entry.substring(0, idx)
                            val count = entry.substring(idx + 1).toIntOrNull() ?: 1
                            if (word.isNotBlank()) wordsMap[word] = count
                        }
                    }
                }
                userWordFreqs[lang] = wordsMap

                val bigramsRaw = prefs.getString("bigrams_$lang", "").orEmpty()
                val bigramMap = linkedMapOf<String, MutableMap<String, Int>>()
                if (bigramsRaw.isNotBlank()) {
                    bigramsRaw.split('|').forEach { entry ->
                        val arrow = entry.indexOf("->")
                        val colon = entry.lastIndexOf(':')
                        if (arrow > 0 && colon > arrow + 2) {
                            val prev = entry.substring(0, arrow)
                            val next = entry.substring(arrow + 2, colon)
                            val count = entry.substring(colon + 1).toIntOrNull() ?: 1
                            if (prev.isNotBlank() && next.isNotBlank()) {
                                bigramMap.getOrPut(prev) { linkedMapOf() }[next] = count
                            }
                        }
                    }
                }
                userBigrams[lang] = bigramMap
            }.onFailure {
                userWordFreqs.putIfAbsent(lang, linkedMapOf())
                userBigrams.putIfAbsent(lang, linkedMapOf())
            }
        }
    }

    private fun persistUserDictionaryLocked(lang: String) {
        val prefs = appPrefs ?: return
        runCatching {
            val wordsSerialized = userWordFreqs[lang].orEmpty()
                .entries
                .sortedByDescending { it.value }
                .take(MAX_USER_WORDS_PER_LANG)
                .joinToString("|") { "${it.key}:${it.value}" }

            val bigramsSerialized = userBigrams[lang].orEmpty()
                .entries
                .flatMap { (prev, nexts) ->
                    nexts.entries.map { (next, count) -> Triple(prev, next, count) }
                }
                .sortedByDescending { it.third }
                .take(MAX_USER_BIGRAMS_PER_LANG)
                .joinToString("|") { "${it.first}->${it.second}:${it.third}" }

            prefs.edit()
                .putString("words_$lang", wordsSerialized)
                .putString("bigrams_$lang", bigramsSerialized)
                .apply()
        }
    }

    private fun trimWordMapIfNeeded(map: MutableMap<String, Int>) {
        if (map.size > MAX_USER_WORDS_PER_LANG + 30) {
            val top = map.entries.sortedByDescending { it.value }.take(MAX_USER_WORDS_PER_LANG)
            map.clear()
            top.forEach { map[it.key] = it.value }
        }
    }

    private fun trimBigramMapIfNeeded(map: MutableMap<String, MutableMap<String, Int>>) {
        if (map.size > MAX_USER_BIGRAMS_PER_LANG) {
            val keepKeys = map.entries
                .sortedByDescending { entry -> entry.value.values.sum() }
                .take(MAX_USER_BIGRAMS_PER_LANG - 20)
                .map { it.key }
                .toSet()
            map.keys.retainAll(keepKeys)
        }
    }

    private fun tokenizeCompletedWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.trim()
            .split(Regex("[\\s.,!?।;:\\n\"'()\\[\\]{}]+"))
            .filter { it.isNotBlank() }
    }

    private fun extractCurrentTypingWord(text: String): String {
        var idx = text.length - 1
        while (idx >= 0 && !text[idx].isWhitespace() && !isPunctuationBoundary(text[idx])) {
            idx--
        }
        return text.substring(idx + 1)
    }

    private fun extractLastCompletedWord(text: String): String {
        val trimmed = text.trimEnd()
        if (trimmed.isEmpty()) return ""
        var idx = trimmed.length - 1
        while (idx >= 0 && !trimmed[idx].isWhitespace() && !isPunctuationBoundary(trimmed[idx])) {
            idx--
        }
        return trimmed.substring(idx + 1)
    }

    private fun isPunctuationBoundary(ch: Char): Boolean {
        return ch == '.' || ch == ',' || ch == '!' || ch == '?' || ch == '।' ||
            ch == ';' || ch == ':' || ch == '\n'
    }

    private fun matchCase(candidate: String, reference: String): String {
        if (reference.isEmpty() || candidate.isEmpty()) return candidate
        if (candidate.first().code >= 128) return candidate
        return when {
            reference.length > 1 && reference.all { !it.isLetter() || it.isUpperCase() } -> candidate.uppercase()
            reference.first().isUpperCase() -> candidate.replaceFirstChar {
                if (it.isLowerCase()) it.uppercase() else it.toString()
            }
            else -> candidate
        }
    }

    private val banglishRomanizedBigrams: Map<String, List<String>> = mapOf(
        "tumi" to listOf("kemon", "kothay", "ki"),
        "ami" to listOf("valo", "jacchi", "aschi"),
        "kemon" to listOf("acho", "achen", "lagche"),
        "valo" to listOf("achi", "theko", "lagche"),
        "ekhon" to listOf("ki", "kothay", "jacchi"),
        "ki" to listOf("korcho", "khobor", "hoyeche"),
        "thik" to listOf("ache", "bolecho", "hoyeche"),
        "kothay" to listOf("acho", "jaccho", "ekhon"),
        "pore" to listOf("kotha", "asbo", "call"),
        "bari" to listOf("jacchi", "achi", "ferbo"),
        "khub" to listOf("valo", "sundor", "khushi"),
        "accha" to listOf("thik", "pore", "bolchi")
    )
}
