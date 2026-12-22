package com.example.engine

import android.content.Context
import com.example.engine.prediction.InputPrivacyGuard
import com.example.engine.prediction.NgramLanguageModel
import com.example.engine.prediction.OfflineModelLoader
import com.example.engine.prediction.PersonalLearningDatabase
import com.example.engine.prediction.RomanizedBengaliEngine

/**
 * Advanced On-Device Multilingual Smart Typing Suggestion Engine (100% Offline).
 *
 * Architecture:
 * - Compiled binary dictionaries (`dictionaries/<lang>_words.bin`) & N-gram models (`language_models/<lang>_*.bin`)
 *   loaded via [OfflineModelLoader] with CRC32 validation and safe dictionary fallback.
 * - Unicode [PrefixTrie] prefix completion + interpolated [NgramLanguageModel]
 *   (trigram + bigram + unigram + sentence-start + recency + personal boost).
 * - [RomanizedBengaliEngine] with `bn_phonetic_rules.json` + spelling variations + ambiguity choice.
 * - Local SQLite [PersonalLearningDatabase] protected by [InputPrivacyGuard]
 *   (password/PIN/OTP/card/URL/`IME_FLAG_NO_PERSONALIZED_LEARNING` guard).
 * - Top 3 primary suggestions in `suggestions` + overflow candidates #4..#8 in `extraSuggestions`.
 */
object MultilingualSuggestionEngine {

    private const val PREFS_NAME = "ai_keyboard_user_dictionary"
    private const val MAX_PRIMARY_SUGGESTIONS = 3
    private const val MAX_TOTAL_SUGGESTIONS = 8
    private const val CONTEXT_TAIL_WINDOW = 180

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
        val detectedLanguage: LanguageDetector.DetectedLanguage = LanguageDetector.DetectedLanguage.ENGLISH,
        val extraSuggestions: List<String> = emptyList(),
        val isSensitiveContext: Boolean = false
    )

    fun init(context: Context) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            OfflineModelLoader.preloadAll(appCtx)
            PersonalLearningDatabase.init(appCtx)
        }
    }

    fun setPersonalLearningEnabled(enabled: Boolean) {
        if (PersonalLearningDatabase.learningEnabled != enabled) {
            PersonalLearningDatabase.learningEnabled = enabled
            learningRevision++
            clearCache()
        }
    }

    fun isPersonalLearningEnabled(): Boolean = PersonalLearningDatabase.learningEnabled

    fun getLearnedWordCount(): Int = PersonalLearningDatabase.getLearnedWordCount()

    fun clearLearnedWords(context: Context?) {
        PersonalLearningDatabase.clearAll(context)
        if (context != null) {
            runCatching {
                val appCtx = context.applicationContext ?: context
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
            }
        }
        learningRevision++
        clearCache()
    }

    fun clearCache() {
        synchronized(cacheLock) {
            predictionCache.clear()
        }
    }

    internal fun resetInMemoryStateForTesting() {
        PersonalLearningDatabase.resetInMemoryForTesting()
        OfflineModelLoader.resetForTesting()
        learningRevision = 0
        clearCache()
    }

    /**
     * Records a tapped suggestion chip to boost future contextual ranking for this word and N-gram.
     */
    fun recordSuggestionAccepted(
        context: Context?,
        textBeforeToken: String,
        acceptedWord: String,
        languageId: String,
        isSensitiveContext: Boolean = false
    ) {
        if (isSensitiveContext || !PersonalLearningDatabase.learningEnabled) return
        val cleanWord = acceptedWord.trim()
        if (cleanWord.isEmpty() || InputPrivacyGuard.isSensitiveToken(cleanWord)) return

        if (context != null) {
            learnFromCompletedInput(
                context = context,
                textBeforeCursor = "${textBeforeToken.trimEnd()} $cleanWord",
                languageId = languageId,
                weightBoost = 2,
                isSensitiveContext = false
            )
        } else {
            val baseLang = normalizeLang(languageId)
            val prevTokens = tokenizeCompletedWords(textBeforeToken)
            val prevWord = prevTokens.lastOrNull()
            val prevTwo = if (prevTokens.size >= 2) {
                "${prevTokens[prevTokens.size - 2]} ${prevTokens[prevTokens.size - 1]}"
            } else null
            val storageLang = resolveStorageLang(baseLang, cleanWord)
            if (PersonalLearningDatabase.recordLearnedSequence(
                    context = null,
                    languageId = storageLang,
                    word = cleanWord,
                    prevWord = prevWord,
                    prevTwoWords = prevTwo,
                    weightBoost = 2,
                    isSensitiveContext = false
                )
            ) {
                learningRevision++
                clearCache()
            }
        }
    }

    fun learnFromCompletedInput(
        context: Context?,
        textBeforeCursor: String,
        languageId: String,
        weightBoost: Int = 1,
        isSensitiveContext: Boolean = false
    ) {
        if (isSensitiveContext || !PersonalLearningDatabase.learningEnabled) return
        runCatching {
            if (context != null) init(context)
            val baseLang = normalizeLang(languageId)

            val effectiveInput = if (baseLang == "bn_en" && BengaliTransliterator.containsBengaliScript(textBeforeCursor)) {
                BengaliTransliterator.transliterate(textBeforeCursor, capitalizeSentences = false)
            } else {
                textBeforeCursor
            }

            val rawChunks = effectiveInput
                .trim()
                .takeLast(CONTEXT_TAIL_WINDOW)
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (rawChunks.isEmpty()) return
            val rawTail = rawChunks.last()
            if (InputPrivacyGuard.isSensitiveToken(rawTail) ||
                InputPrivacyGuard.isSensitiveToken(rawTail.trim('.', ',', '!', '?', '।', '؟', '،', '؛', '۔', ';', ':'))
            ) {
                return
            }

            val tokens = rawChunks
                .filter { !InputPrivacyGuard.isSensitiveToken(it) }
                .map { it.trim('.', ',', '!', '?', '।', '؟', '،', '؛', '۔', ';', ':') }
                .filter { it.isNotEmpty() && !InputPrivacyGuard.isSensitiveToken(it) }

            if (tokens.isEmpty()) return
            val lastWord = tokens.last()
            val prevWord = if (tokens.size >= 2) tokens[tokens.size - 2] else null
            val prevTwoWords = if (tokens.size >= 3) {
                "${tokens[tokens.size - 3]} ${tokens[tokens.size - 2]}"
            } else null

            if (baseLang == "bn_en" && BengaliTransliterator.containsBengaliScript(lastWord)) return

            val storageLang = resolveStorageLang(baseLang, lastWord)
            if (PersonalLearningDatabase.recordLearnedSequence(
                    context = context,
                    languageId = storageLang,
                    word = lastWord,
                    prevWord = prevWord,
                    prevTwoWords = prevTwoWords,
                    weightBoost = weightBoost,
                    isSensitiveContext = false
                )
            ) {
                learningRevision++
                clearCache()
            }
        }
    }

    fun predict(
        textBeforeCursor: String,
        languageId: String,
        context: Context? = null,
        systemSpellHints: List<String> = emptyList(),
        isSensitiveContext: Boolean = false,
        allowPersonalLearning: Boolean = PersonalLearningDatabase.learningEnabled
    ): EnginePrediction {
        return runCatching {
            if (context != null) init(context)
            val lang = normalizeLang(languageId)
            val effectiveSensitive = isSensitiveContext || !allowPersonalLearning

            val recentTail = if (textBeforeCursor.length > CONTEXT_TAIL_WINDOW) {
                textBeforeCursor.takeLast(CONTEXT_TAIL_WINDOW)
            } else {
                textBeforeCursor
            }

            val useCache = systemSpellHints.isEmpty()
            val cacheKey = if (useCache) "$lang|$learningRevision|$effectiveSensitive|$recentTail" else ""
            if (useCache) {
                synchronized(cacheLock) { predictionCache[cacheKey] }?.let { return@runCatching it }
            }

            val stickerPhrase = extractStickerPhrase(recentTail)
            val endedWithSpace = recentTail.isNotEmpty() && recentTail.last().isWhitespace()
            val endedWithBoundaryPunct = recentTail.isNotEmpty() &&
                !endedWithSpace &&
                isPunctuationBoundary(recentTail.last())
            val emojiHints = if (isSensitiveContext) emptyList() else suggestContextualEmojis(recentTail)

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
                val allStarters = mergedStarters(lang, effectiveSensitive)
                val primary = allStarters.take(MAX_PRIMARY_SUGGESTIONS)
                val extra = allStarters.drop(primary.size).take(MAX_TOTAL_SUGGESTIONS - MAX_PRIMARY_SUGGESTIONS)
                val starterRes = EnginePrediction(
                    suggestions = primary,
                    currentTokenLength = 0,
                    stickerPhrase = "",
                    banglaConvertSource = banglaSource,
                    banglaConvertPreview = banglaPreview,
                    suggestedEmojis = emptyList(),
                    detectedLanguage = languageFromId(lang),
                    extraSuggestions = extra,
                    isSensitiveContext = isSensitiveContext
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
            val previousThreeWords = if (previousTokens.size >= 3) {
                "${previousTokens[previousTokens.size - 3]} ${previousTokens[previousTokens.size - 2]} $previousWord"
            } else {
                ""
            }
            val suppressRecentWords = previousTokens.takeLast(2).map { it.lowercase() }.toSet()
            val isSentenceStart = previousTokens.isEmpty() || textBeforeToken.trimEnd().let { trimmed ->
                trimmed.isEmpty() || isPunctuationBoundary(trimmed.last())
            }

            val detection = LanguageDetector.detect(
                recentText = recentTail,
                currentToken = currentWord,
                previousToken = previousWord,
                activeLanguageId = lang
            )

            // Space / punctuation or empty current token -> Next-word context predictions
            if (currentWord.isEmpty()) {
                val allNext = computeNextWordRanked(
                    prevWord = previousWord,
                    prevTwoWords = previousTwoWords,
                    prevThreeWords = previousThreeWords,
                    suppressRecentWords = suppressRecentWords,
                    lang = lang,
                    detection = detection,
                    context = context,
                    isSentenceStart = isSentenceStart,
                    isSensitiveContext = effectiveSensitive
                ).ifEmpty { mergedStarters(lang, effectiveSensitive, suppressRecentWords) }
                    .let { deduplicateSuggestions(it, caseInsensitive = lang == "en" || lang == "bn_en") }
                    .take(MAX_TOTAL_SUGGESTIONS)

                val primary = allNext.take(MAX_PRIMARY_SUGGESTIONS)
                val extra = allNext.drop(primary.size)

                val nextRes = EnginePrediction(
                    suggestions = primary,
                    currentTokenLength = 0,
                    stickerPhrase = stickerPhrase,
                    banglaConvertSource = banglaSource,
                    banglaConvertPreview = banglaPreview,
                    suggestedEmojis = emojiHints,
                    detectedLanguage = detection.tokenLanguage,
                    extraSuggestions = extra,
                    isSensitiveContext = isSensitiveContext
                )
                if (useCache) synchronized(cacheLock) { predictionCache[cacheKey] = nextRes }
                return@runCatching nextRes
            }

            val rankedAll = computeTypingTokenRanked(
                currentWord = currentWord,
                prevWord = previousWord,
                prevTwoWords = previousTwoWords,
                prevThreeWords = previousThreeWords,
                suppressRecentWords = suppressRecentWords,
                textBeforeToken = textBeforeToken,
                lang = lang,
                detection = detection,
                context = context,
                systemSpellHints = systemSpellHints,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = effectiveSensitive
            ).ifEmpty { mergedStarters(lang, effectiveSensitive, suppressRecentWords) }
                .let { deduplicateSuggestions(it, caseInsensitive = lang == "en" || lang == "bn_en") }
                .take(MAX_TOTAL_SUGGESTIONS)

            val primary = rankedAll.take(MAX_PRIMARY_SUGGESTIONS)
            val extra = rankedAll.drop(primary.size)

            val result = EnginePrediction(
                suggestions = primary,
                currentTokenLength = currentWord.length,
                stickerPhrase = stickerPhrase,
                banglaConvertSource = banglaSource,
                banglaConvertPreview = banglaPreview,
                suggestedEmojis = emojiHints,
                detectedLanguage = detection.tokenLanguage,
                extraSuggestions = extra,
                isSensitiveContext = isSensitiveContext
            )
            if (useCache) synchronized(cacheLock) { predictionCache[cacheKey] = result }
            result
        }.getOrElse {
            EnginePrediction(
                suggestions = MultilingualDictionaries.englishStarters.take(MAX_PRIMARY_SUGGESTIONS),
                currentTokenLength = 0,
                stickerPhrase = "",
                isSensitiveContext = isSensitiveContext
            )
        }
    }

    private fun computeNextWordRanked(
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        lang: String,
        detection: LanguageDetector.DetectionResult,
        context: Context?,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        if (lang == "bn_en") {
            return nextWordBanglish(prevWord, isSensitiveContext).take(MAX_TOTAL_SUGGESTIONS)
        }

        val candidates = linkedSetOf<String>()
        val activeLang = when (detection.tokenLanguage) {
            LanguageDetector.DetectedLanguage.BENGALI,
            LanguageDetector.DetectedLanguage.ROMAN_BENGALI -> "bn"
            LanguageDetector.DetectedLanguage.HINDI -> "hi"
            LanguageDetector.DetectedLanguage.ARABIC -> "ar"
            LanguageDetector.DetectedLanguage.URDU -> "ur"
            else -> if (lang in setOf("bn", "hi", "ar", "ur")) lang else "en"
        }

        val personalSnapshot = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = activeLang,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSensitiveContext = isSensitiveContext
        )

        // Personal trigram/bigram priorities first when learned
        personalSnapshot.trigramFreqs.entries.sortedByDescending { it.value }.forEach { candidates.add(it.key) }
        personalSnapshot.bigramFreqs.entries.sortedByDescending { it.value }.forEach { candidates.add(it.key) }

        if (detection.tokenLanguage == LanguageDetector.DetectedLanguage.ROMAN_BENGALI) {
            val mappedPrev = RomanizedBengaliEngine.lookupExactBangla(prevWord, context)
            if (!mappedPrev.isNullOrBlank()) {
                val mappedTwo = prevTwoWords.split(' ')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { RomanizedBengaliEngine.lookupExactBangla(it, context) ?: it }
                val bnPersonal = PersonalLearningDatabase.getPersonalSnapshot(
                    languageId = "bn",
                    prevWord = mappedPrev,
                    prevTwoWords = mappedTwo,
                    isSensitiveContext = isSensitiveContext
                )
                bnPersonal.trigramFreqs.entries.sortedByDescending { it.value }.forEach { candidates.add(it.key) }
                bnPersonal.bigramFreqs.entries.sortedByDescending { it.value }.forEach { candidates.add(it.key) }
            }
            RomanizedBengaliEngine.predictNextAfterRomanContext(
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                context = context,
                limit = MAX_TOTAL_SUGGESTIONS
            ).forEach { candidates.add(it) }
        }

        when (activeLang) {
            "hi" -> {
                val bundle = OfflineModelLoader.getLanguageBundle("hi", context)
                val mappedPrev = if (LanguageDetector.isLatinToken(prevWord)) {
                    MultilingualDictionaries.romanHindiToDevanagari[prevWord.lowercase()] ?: prevWord
                } else prevWord
                bundle.model.predictNextWords(
                    prevWord = mappedPrev,
                    prevTwoWords = prevTwoWords,
                    isSentenceStart = isSentenceStart,
                    personal = personalSnapshot,
                    limit = MAX_TOTAL_SUGGESTIONS,
                    prevThreeWords = prevThreeWords,
                    suppressFallbackWords = suppressRecentWords
                ).forEach { candidates.add(it) }
            }
            "ar", "ur" -> {
                val bundle = OfflineModelLoader.getLanguageBundle(activeLang, context)
                val fourGrams = lookupFourGramContinuations(activeLang, prevThreeWords)
                bundle.model.predictNextWords(
                    prevWord = prevWord,
                    prevTwoWords = prevTwoWords,
                    isSentenceStart = isSentenceStart,
                    personal = personalSnapshot,
                    limit = MAX_TOTAL_SUGGESTIONS,
                    prevThreeWords = prevThreeWords,
                    fourGramContinuations = fourGrams,
                    suppressFallbackWords = suppressRecentWords
                ).forEach { candidates.add(it) }
            }
            else -> {
                val bundle = OfflineModelLoader.getLanguageBundle(activeLang, context)
                val normPrev = if (activeLang == "bn" && detection.tokenLanguage == LanguageDetector.DetectedLanguage.ROMAN_BENGALI) {
                    RomanizedBengaliEngine.lookupExactBangla(prevWord, context) ?: prevWord
                } else prevWord
                val normTwo = if (activeLang == "bn" && detection.tokenLanguage == LanguageDetector.DetectedLanguage.ROMAN_BENGALI) {
                    normalizeWordsToBangla(prevTwoWords.lowercase(), context)
                } else prevTwoWords
                val normThree = if (activeLang == "bn" && detection.tokenLanguage == LanguageDetector.DetectedLanguage.ROMAN_BENGALI) {
                    normalizeWordsToBangla(prevThreeWords.lowercase(), context)
                } else prevThreeWords
                val fourGrams = lookupFourGramContinuations(activeLang, normThree)

                bundle.model.predictNextWords(
                    prevWord = normPrev,
                    prevTwoWords = normTwo,
                    isSentenceStart = isSentenceStart,
                    personal = personalSnapshot,
                    limit = MAX_TOTAL_SUGGESTIONS,
                    prevThreeWords = normThree,
                    fourGramContinuations = fourGrams,
                    suppressFallbackWords = suppressRecentWords
                ).forEach { candidates.add(it) }
            }
        }

        if (candidates.size < MAX_TOTAL_SUGGESTIONS) {
            mergedStarters(activeLang, isSensitiveContext, suppressRecentWords).forEach {
                if (it.lowercase() !in suppressRecentWords) candidates.add(it)
            }
        }
        return candidates.take(MAX_TOTAL_SUGGESTIONS)
    }

    private fun computeTypingTokenRanked(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        textBeforeToken: String,
        lang: String,
        detection: LanguageDetector.DetectionResult,
        context: Context?,
        systemSpellHints: List<String>,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        if (lang == "bn_en") {
            return predictBanglishToken(currentWord, textBeforeToken, isSensitiveContext).take(MAX_TOTAL_SUGGESTIONS)
        }

        return when (detection.tokenLanguage) {
            LanguageDetector.DetectedLanguage.ROMAN_BENGALI -> {
                val mappedPrev = RomanizedBengaliEngine.lookupExactBangla(prevWord, context) ?: prevWord
                val mappedTwo = normalizeWordsToBangla(prevTwoWords.lowercase(), context)
                val bnPersonal = PersonalLearningDatabase.getPersonalSnapshot(
                    languageId = "bn",
                    prevWord = mappedPrev,
                    prevTwoWords = mappedTwo,
                    isSensitiveContext = isSensitiveContext
                )
                RomanizedBengaliEngine.rankRomanBengaliCandidates(
                    currentWord = currentWord,
                    prevWord = prevWord,
                    prevTwoWords = prevTwoWords,
                    context = context,
                    personalContextBn = bnPersonal,
                    limit = MAX_TOTAL_SUGGESTIONS
                )
            }
            LanguageDetector.DetectedLanguage.BENGALI -> rankBengaliToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                prevThreeWords = prevThreeWords,
                suppressRecentWords = suppressRecentWords,
                context = context,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = isSensitiveContext
            )
            LanguageDetector.DetectedLanguage.HINDI -> rankHindiToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                prevThreeWords = prevThreeWords,
                suppressRecentWords = suppressRecentWords,
                context = context,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = isSensitiveContext
            )
            LanguageDetector.DetectedLanguage.ARABIC -> rankArabicOrUrduToken(
                currentWord = currentWord,
                lang = "ar",
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                prevThreeWords = prevThreeWords,
                suppressRecentWords = suppressRecentWords,
                context = context,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = isSensitiveContext
            )
            LanguageDetector.DetectedLanguage.URDU -> rankArabicOrUrduToken(
                currentWord = currentWord,
                lang = "ur",
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                prevThreeWords = prevThreeWords,
                suppressRecentWords = suppressRecentWords,
                context = context,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = isSensitiveContext
            )
            else -> rankEnglishToken(
                currentWord = currentWord,
                prevWord = prevWord,
                prevTwoWords = prevTwoWords,
                prevThreeWords = prevThreeWords,
                suppressRecentWords = suppressRecentWords,
                context = context,
                systemSpellHints = systemSpellHints,
                isSentenceStart = isSentenceStart,
                isSensitiveContext = isSensitiveContext
            )
        }
    }

    private fun rankEnglishToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        context: Context?,
        systemSpellHints: List<String>,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        val bundle = OfflineModelLoader.getLanguageBundle("en", context)
        val lower = currentWord.lowercase()
        val prevLower = prevWord.lowercase()
        val twoLower = prevTwoWords.lowercase()
        val threeLower = prevThreeWords.lowercase()
        val fourGrams = lookupFourGramContinuations("en", threeLower)

        val personal = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = "en",
            prevWord = prevLower,
            prevTwoWords = twoLower,
            isSensitiveContext = isSensitiveContext
        )

        val contextCandidates = bundle.model.predictNextWords(
            prevWord = prevLower,
            prevTwoWords = twoLower,
            isSentenceStart = isSentenceStart,
            personal = personal,
            limit = 16,
            prevThreeWords = threeLower,
            fourGramContinuations = fourGrams,
            suppressFallbackWords = suppressRecentWords
        )
        val contextPrefixMatches = contextCandidates
            .filter { it.lowercase().startsWith(lower) }
            .map { matchCase(it, currentWord) }

        val learnedMatches = PersonalLearningDatabase.getPrefixMatches(
            languageId = "en",
            prefix = lower,
            isSensitiveContext = isSensitiveContext,
            limit = 6
        ).map { matchCase(it, currentWord) }

        val isExactKnown = bundle.trie.containsExact(lower)
        val isPreserved = MultilingualSpellChecker.isPreservedEnglishToken(currentWord, isSentenceStart)

        val spellCandidates = MultilingualSpellChecker.correctEnglish(
            token = currentWord,
            maxResults = 4,
            isSentenceStart = isSentenceStart
        )
        val exactTypoFix = spellCandidates.firstOrNull { it.isExactCorrectionRule }?.word
        val fuzzySpell = spellCandidates.filter { !it.isExactCorrectionRule }.map { it.word }

        val trieMatches = bundle.trie.searchPrefix(lower, limit = 16, includeExactFirst = true)
            .map { it.word }
        val scoredTrieMatches = bundle.model.scoreAndSort(
            candidates = trieMatches,
            prevWord = prevLower,
            prevTwoWords = twoLower,
            isSentenceStart = isSentenceStart,
            personal = personal,
            fourGramContinuations = fourGrams
        ).sortedWith(
            compareByDescending<NgramLanguageModel.ScoredWord> { it.word.equals(lower, ignoreCase = true) }
                .thenByDescending { it.score }
        ).map { matchCase(it.word, currentWord) }

        val ordered = linkedSetOf<String>()

        if (isPreserved) {
            // Preserve names, slang, abbreviations, and intentional spellings in primary slot #1
            ordered.add(currentWord)
        }
        if (exactTypoFix != null) {
            ordered.add(exactTypoFix)
        }
        if (isExactKnown) {
            val exactEntry = trieMatches.firstOrNull { it.equals(lower, ignoreCase = true) } ?: lower
            ordered.add(matchCase(exactEntry, currentWord))
        }
        contextPrefixMatches.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        learnedMatches.firstOrNull()?.let { ordered.add(it) }
        // Rank real prefix completions ahead of fuzzy edit-distance guesses so e.g. "rah" -> Rahul, Rahim, Rahman
        scoredTrieMatches.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        learnedMatches.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }

        fuzzySpell.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        if (!isPreserved && !isExactKnown && currentWord.length >= 2 && ordered.none { it.equals(currentWord, ignoreCase = true) }) {
            // Keep user's exact typed spelling selectable rather than forcing replacement
            if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(currentWord)
        }
        systemSpellHints.forEach { hint ->
            if (ordered.size < MAX_TOTAL_SUGGESTIONS && LanguageDetector.isLatinToken(hint)) {
                ordered.add(matchCase(hint, currentWord))
            }
        }

        if (ordered.size < MAX_TOTAL_SUGGESTIONS && isExactKnown) {
            bundle.model.predictNextWords(
                prevWord = lower,
                prevTwoWords = "$prevLower $lower",
                isSentenceStart = false,
                personal = personal,
                limit = 4,
                suppressFallbackWords = suppressRecentWords + lower
            ).forEach { nextW ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(nextW)
            }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            contextCandidates.forEach { cand ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && cand.lowercase() !in suppressRecentWords) {
                    ordered.add(cand)
                }
            }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS && isSentenceStart) {
            MultilingualDictionaries.englishStarters.forEach { starter ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && starter.lowercase() !in suppressRecentWords) {
                    ordered.add(starter)
                }
            }
        }

        return ordered
            .filter { !BengaliTransliterator.containsBengaliScript(it) }
            .take(MAX_TOTAL_SUGGESTIONS)
    }

    private fun rankBengaliToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        context: Context?,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        val bundle = OfflineModelLoader.getLanguageBundle("bn", context)
        val personal = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = "bn",
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSensitiveContext = isSensitiveContext
        )
        val fourGrams = lookupFourGramContinuations("bn", prevThreeWords)

        val ordered = linkedSetOf<String>()

        val spellFixes = MultilingualSpellChecker.correctBengali(currentWord, maxResults = 4)
        spellFixes.firstOrNull { it.isExactCorrectionRule }?.let { ordered.add(it.word) }

        val contextWords = bundle.model.predictNextWords(
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            limit = 12,
            prevThreeWords = prevThreeWords,
            fourGramContinuations = fourGrams,
            suppressFallbackWords = suppressRecentWords
        )
        contextWords.firstOrNull { it.startsWith(currentWord) }?.let { ordered.add(it) }

        val isExactKnown = bundle.trie.containsExact(currentWord) || currentWord in MultilingualDictionaries.bengaliDictionary
        if (isExactKnown) {
            ordered.add(currentWord)
        }

        PersonalLearningDatabase.getPrefixMatches(
            languageId = "bn",
            prefix = currentWord,
            isSensitiveContext = isSensitiveContext,
            limit = 6
        ).filter { it != currentWord }.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }

        val trieWords = bundle.trie.searchPrefix(currentWord, limit = 14, includeExactFirst = false)
            .map { it.word }
            .filter { it != currentWord }
        bundle.model.scoreAndSort(
            candidates = trieWords,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            fourGramContinuations = fourGrams
        ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        spellFixes.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        if (!isExactKnown && currentWord.length >= 2 && !ordered.contains(currentWord)) {
            if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(currentWord)
        }

        PowerfulBanglaEngine.buildBanglaSuggestions(currentWord).forEach {
            if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it)
        }

        if (ordered.size < MAX_TOTAL_SUGGESTIONS && isExactKnown) {
            bundle.model.predictNextWords(
                prevWord = currentWord,
                prevTwoWords = "$prevWord $currentWord",
                isSentenceStart = false,
                personal = personal,
                limit = 4,
                suppressFallbackWords = suppressRecentWords + currentWord.lowercase()
            ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            contextWords.forEach { cand ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && cand.lowercase() !in suppressRecentWords) {
                    ordered.add(cand)
                }
            }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS && isSentenceStart) {
            MultilingualDictionaries.bengaliStarters.forEach { starter ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && starter.lowercase() !in suppressRecentWords) {
                    ordered.add(starter)
                }
            }
        }

        return ordered.take(MAX_TOTAL_SUGGESTIONS)
    }

    private fun rankHindiToken(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        context: Context?,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        val bundle = OfflineModelLoader.getLanguageBundle("hi", context)
        val personal = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = "hi",
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSensitiveContext = isSensitiveContext
        )

        val ordered = linkedSetOf<String>()
        val contextWords = bundle.model.predictNextWords(
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            limit = 12,
            prevThreeWords = prevThreeWords,
            suppressFallbackWords = suppressRecentWords
        )

        val spellFixes = MultilingualSpellChecker.correctHindi(currentWord, maxResults = 4)
        spellFixes.firstOrNull { it.isExactCorrectionRule }?.let { ordered.add(it.word) }

        contextWords.firstOrNull { it.startsWith(currentWord) }?.let { ordered.add(it) }

        if (bundle.trie.containsExact(currentWord) || currentWord in MultilingualDictionaries.hindiDictionary) {
            ordered.add(currentWord)
        }

        PersonalLearningDatabase.getPrefixMatches(
            languageId = "hi",
            prefix = currentWord,
            isSensitiveContext = isSensitiveContext,
            limit = 6
        ).filter { it != currentWord }.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }

        val trieWords = bundle.trie.searchPrefix(currentWord, limit = 14, includeExactFirst = false)
            .map { it.word }
            .filter { it != currentWord }
        bundle.model.scoreAndSort(
            candidates = trieWords,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal
        ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        spellFixes.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        if (ordered.size < MAX_TOTAL_SUGGESTIONS && bundle.trie.containsExact(currentWord)) {
            bundle.model.predictNextWords(
                prevWord = currentWord,
                prevTwoWords = "$prevWord $currentWord",
                isSentenceStart = false,
                personal = personal,
                limit = 4,
                suppressFallbackWords = suppressRecentWords + currentWord.lowercase()
            ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            contextWords.forEach { cand ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && cand.lowercase() !in suppressRecentWords) {
                    ordered.add(cand)
                }
            }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            MultilingualDictionaries.hindiStarters.forEach { starter ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && starter.lowercase() !in suppressRecentWords) {
                    ordered.add(starter)
                }
            }
        }

        return ordered.take(MAX_TOTAL_SUGGESTIONS)
    }

    private fun rankArabicOrUrduToken(
        currentWord: String,
        lang: String,
        prevWord: String,
        prevTwoWords: String,
        prevThreeWords: String,
        suppressRecentWords: Set<String>,
        context: Context?,
        isSentenceStart: Boolean,
        isSensitiveContext: Boolean
    ): List<String> {
        val bundle = OfflineModelLoader.getLanguageBundle(lang, context)
        val personal = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = lang,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSensitiveContext = isSensitiveContext
        )
        val fourGrams = lookupFourGramContinuations(lang, prevThreeWords)

        val ordered = linkedSetOf<String>()
        val spellFixes = if (lang == "ur") {
            MultilingualSpellChecker.correctUrdu(currentWord, maxResults = 4)
        } else {
            MultilingualSpellChecker.correctArabic(currentWord, maxResults = 4)
        }
        spellFixes.firstOrNull { it.isExactCorrectionRule }?.let { ordered.add(it.word) }

        val contextWords = bundle.model.predictNextWords(
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            limit = 12,
            prevThreeWords = prevThreeWords,
            fourGramContinuations = fourGrams,
            suppressFallbackWords = suppressRecentWords
        )
        contextWords.firstOrNull { it.startsWith(currentWord) }?.let { ordered.add(it) }

        val baseDict = if (lang == "ur") {
            MultilingualDictionaries.urduDictionary
        } else {
            MultilingualDictionaries.arabicDictionary
        }
        val isExactKnown = bundle.trie.containsExact(currentWord) || currentWord in baseDict
        if (isExactKnown) {
            ordered.add(currentWord)
        }

        PersonalLearningDatabase.getPrefixMatches(
            languageId = lang,
            prefix = currentWord,
            isSensitiveContext = isSensitiveContext,
            limit = 6
        ).filter { it != currentWord }.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }

        val trieWords = bundle.trie.searchPrefix(currentWord, limit = 14, includeExactFirst = false)
            .map { it.word }
            .filter { it != currentWord }
        bundle.model.scoreAndSort(
            candidates = trieWords,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            fourGramContinuations = fourGrams
        ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        spellFixes.forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it.word) }

        if (!isExactKnown && currentWord.length >= 2 && !ordered.contains(currentWord)) {
            if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(currentWord)
        }

        if (ordered.size < MAX_TOTAL_SUGGESTIONS && isExactKnown) {
            bundle.model.predictNextWords(
                prevWord = currentWord,
                prevTwoWords = "$prevWord $currentWord",
                isSentenceStart = false,
                personal = personal,
                limit = 4,
                suppressFallbackWords = suppressRecentWords + currentWord.lowercase()
            ).forEach { if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it) }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            contextWords.forEach { cand ->
                if (ordered.size < MAX_TOTAL_SUGGESTIONS && cand.lowercase() !in suppressRecentWords) {
                    ordered.add(cand)
                }
            }
        }
        if (ordered.size < MAX_TOTAL_SUGGESTIONS) {
            mergedStarters(lang, isSensitiveContext, suppressRecentWords).forEach {
                if (ordered.size < MAX_TOTAL_SUGGESTIONS) ordered.add(it)
            }
        }
        return ordered.take(MAX_TOTAL_SUGGESTIONS)
    }

    // ── VIP Banglish (BN-EN) Strictly Romanized Mode Preservation ───────────────
    private fun nextWordBanglish(prevWord: String, isSensitiveContext: Boolean): List<String> {
        if (prevWord.isEmpty()) return mergedStarters("bn_en", isSensitiveContext)
        val lookupPrev = if (BengaliTransliterator.containsBengaliScript(prevWord)) {
            BengaliTransliterator.transliterateWord(prevWord).lowercase()
        } else {
            prevWord.lowercase()
        }
        val personal = PersonalLearningDatabase.getPersonalSnapshot(
            languageId = "bn_en",
            prevWord = lookupPrev,
            prevTwoWords = "",
            isSensitiveContext = isSensitiveContext
        )
        val learnedNext = personal.bigramFreqs.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .filter { !BengaliTransliterator.containsBengaliScript(it) }

        val builtIn = banglishRomanizedBigrams[lookupPrev]
            ?: listOf("kemon", "valo", "ekhon")
        return (learnedNext + builtIn).distinct()
    }

    private fun predictBanglishToken(
        prefix: String,
        textBeforeToken: String,
        isSensitiveContext: Boolean
    ): List<String> {
        val lower = prefix.lowercase()
        val shouldCap = prefix.firstOrNull()?.isUpperCase() == true
        val learnedMatches = PersonalLearningDatabase.getPrefixMatches(
            languageId = "bn_en",
            prefix = lower,
            isSensitiveContext = isSensitiveContext,
            limit = 6
        )
            .filter { !BengaliTransliterator.containsBengaliScript(it) && !it.equals(lower, ignoreCase = true) }
            .map { w ->
                if (shouldCap && w.firstOrNull()?.isLetter() == true && w.first().code < 128) {
                    w.replaceFirstChar { it.uppercase() }
                } else w
            }

        val romanized = BengaliTransliterator.suggestRomanizedBanglish(prefix, maxItems = 6)
        val englishFallback = if (!BengaliTransliterator.containsBengaliScript(prefix) && romanized.size < 3) {
            MultilingualDictionaries.englishDictionary
                .filter { it.startsWith(lower) && !it.equals(lower, ignoreCase = true) }
                .take(4)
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
        val words = recentSlice.split(Regex("[\\s.,!?।؟،؛۔;:\\n\"'()\\[\\]{}]+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        val lastWord = words.last()
        val prevWord = if (words.size >= 2) words[words.size - 2] else ""
        val prevTwoWord = if (words.size >= 3) words[words.size - 3] else ""
        val twoWordPhrase = if (prevWord.isNotEmpty()) "$prevWord $lastWord" else ""
        val threeWordPhrase = if (prevTwoWord.isNotEmpty()) "$prevTwoWord $prevWord $lastWord" else ""

        // 1. Multi-word phrase override (highest contextual specificity)
        if (threeWordPhrase.isNotEmpty()) {
            MultilingualDictionaries.emojiPhrases[threeWordPhrase]?.let { return it }
        }
        if (twoWordPhrase.isNotEmpty()) {
            MultilingualDictionaries.emojiPhrases[twoWordPhrase]?.let { return it }
        }

        // 2. Ranked scoring across recent tail words (lastWord > prevWord > prevTwoWord; exact > prefix)
        val emojiScores = linkedMapOf<String, Int>()
        val weightedTokens = listOf(lastWord to 100, prevWord to 60, prevTwoWord to 30)
            .filter { it.first.isNotBlank() }

        for ((token, weight) in weightedTokens) {
            val exactList = MultilingualDictionaries.emojiKeywords[token]
            if (exactList != null) {
                exactList.forEachIndexed { idx, emoji ->
                    emojiScores[emoji] = (emojiScores[emoji] ?: 0) + weight * 3 + (10 - idx)
                }
            } else if (token.length >= 3) {
                MultilingualDictionaries.emojiKeywords.entries
                    .firstOrNull { (k, _) -> k.startsWith(token) && k.length >= 4 }
                    ?.value
                    ?.forEachIndexed { idx, emoji ->
                        emojiScores[emoji] = (emojiScores[emoji] ?: 0) + weight + (5 - idx)
                    }
            }
        }

        if (emojiScores.isEmpty()) return emptyList()
        return emojiScores.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(3)
    }

    /**
     * Applies a selected suggestion cleanly at the cursor split (`textBeforeCursor` | `textAfterCursor`),
     * replacing `replaceTokenLength` characters before the cursor while preserving `textAfterCursor`
     * and avoiding duplicate spaces before existing whitespace or punctuation.
     */
    fun applySuggestionAtCursor(
        textBeforeCursor: String,
        textAfterCursor: String,
        suggestion: String,
        replaceTokenLength: Int
    ): Pair<String, String> {
        val trimmedBefore = if (replaceTokenLength > 0 && textBeforeCursor.length >= replaceTokenLength) {
            textBeforeCursor.dropLast(replaceTokenLength)
        } else {
            textBeforeCursor
        }
        val nextChar = textAfterCursor.firstOrNull()
        val needsTrailingSpace = nextChar == null || (!nextChar.isWhitespace() && !isPunctuationBoundary(nextChar))
        val newBefore = if (needsTrailingSpace) "$trimmedBefore$suggestion " else "$trimmedBefore$suggestion"
        return newBefore to textAfterCursor
    }

    fun extractStickerPhrase(textBeforeCursor: String): String {
        val lastLine = textBeforeCursor.substringAfterLast('\n').trim()
        if (lastLine.isEmpty()) return ""
        return if (lastLine.length <= 48) lastLine else lastLine.takeLast(48).trimStart()
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────
    private fun lookupFourGramContinuations(lang: String, prevThreeWords: String): List<String> {
        val clean = prevThreeWords.trim()
        if (clean.isEmpty()) return emptyList()
        return when (lang) {
            "en" -> MultilingualDictionaries.englishFourGrams[clean.lowercase()].orEmpty()
            "bn" -> MultilingualDictionaries.bengaliFourGrams[clean].orEmpty()
            "ar" -> MultilingualDictionaries.arabicFourGrams[clean].orEmpty()
            "ur" -> MultilingualDictionaries.urduFourGrams[clean].orEmpty()
            else -> emptyList()
        }
    }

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

    private fun languageFromId(lang: String): LanguageDetector.DetectedLanguage = when (lang) {
        "bn" -> LanguageDetector.DetectedLanguage.BENGALI
        "hi" -> LanguageDetector.DetectedLanguage.HINDI
        "ar" -> LanguageDetector.DetectedLanguage.ARABIC
        "ur" -> LanguageDetector.DetectedLanguage.URDU
        else -> LanguageDetector.DetectedLanguage.ENGLISH
    }

    private fun mergedStarters(
        lang: String,
        isSensitiveContext: Boolean,
        suppressWords: Set<String> = emptySet()
    ): List<String> {
        val learnedTop = if (!isSensitiveContext) {
            PersonalLearningDatabase.getPrefixMatches(
                languageId = lang,
                prefix = "",
                isSensitiveContext = false,
                limit = 2
            ).filter { word ->
                if (lang == "bn_en" || lang == "en") !BengaliTransliterator.containsBengaliScript(word) else true
            }
        } else {
            emptyList()
        }

        val base = when (lang) {
            "bn_en" -> listOf("Tumi", "Ami", "Valo", "Kemon", "Achi")
            "bn" -> MultilingualDictionaries.bengaliStarters + listOf("তোমাকে", "অনেক", "ধন্যবাদ")
            "hi" -> MultilingualDictionaries.hindiStarters + listOf("कैसे", "ठीक", "धन्यवाद")
            "ar" -> MultilingualDictionaries.arabicStarters
            "ur" -> MultilingualDictionaries.urduStarters
            else -> MultilingualDictionaries.englishStarters + listOf("Thanks", "Please", "Okay")
        }
        val filtered = (learnedTop + base)
            .distinct()
            .filter { it.lowercase() !in suppressWords }
        return filtered.ifEmpty { base }.take(MAX_TOTAL_SUGGESTIONS)
    }

    private fun normalizeWordsToBangla(phrase: String, context: Context?): String {
        return phrase.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { tok ->
                RomanizedBengaliEngine.lookupExactBangla(tok, context) ?: tok
            }
    }

    private fun tokenizeCompletedWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.trim()
            .split(Regex("[\\s.,!?।؟،؛۔;:\\n\"()\\[\\]{}]+"))
            .map { it.trim('\'', '’', '‘') }
            .filter { it.isNotBlank() }
    }

    private fun extractCurrentTypingWord(text: String): String {
        var idx = text.length - 1
        while (idx >= 0 && !text[idx].isWhitespace() && !isPunctuationBoundary(text[idx])) {
            idx--
        }
        return text.substring(idx + 1)
    }

    private fun isPunctuationBoundary(ch: Char): Boolean {
        return ch == '.' || ch == ',' || ch == '!' || ch == '?' || ch == '।' ||
            ch == '؟' || ch == '،' || ch == '؛' || ch == '۔' ||
            ch == ';' || ch == ':' || ch == '\n'
    }

    private fun deduplicateSuggestions(items: List<String>, caseInsensitive: Boolean): List<String> {
        if (items.size <= 1) return items
        val seen = HashSet<String>(items.size * 2)
        val out = ArrayList<String>(items.size)
        for (raw in items) {
            val clean = raw.trim()
            if (clean.isEmpty()) continue
            val key = if (caseInsensitive) clean.lowercase() else clean
            if (seen.add(key)) {
                out.add(clean)
            }
        }
        return out
    }

    private fun matchCase(candidate: String, reference: String): String {
        if (reference.isEmpty() || candidate.isEmpty()) return candidate
        if (candidate.first().code >= 128) return candidate
        return when {
            reference.length > 1 && reference.all { !it.isLetter() || it.isUpperCase() } -> candidate.uppercase()
            // Preserve intentional proper-noun capitalization stored in the dictionary (e.g., "Rahul", "Rakib", "Dhaka")
            candidate.first().isUpperCase() -> candidate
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
