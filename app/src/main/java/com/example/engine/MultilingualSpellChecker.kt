package com.example.engine

import android.content.Context
import android.util.LruCache
import android.view.textservice.SentenceSuggestionsInfo
import android.view.textservice.SpellCheckerSession
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo
import android.view.textservice.TextServicesManager
import com.example.engine.prediction.OfflineModelLoader
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * On-device multilingual spell correction & optional Android SpellCheckerSession bridge.
 *
 * Uses bounded Damerau-Levenshtein distance (supporting character swaps, missing/extra chars,
 * and substitutions) plus phonetic Roman-Bengali normalization, with fast non-blocking fallback.
 */
object MultilingualSpellChecker {

    data class SpellCandidate(
        val word: String,
        val distance: Int,
        val isExactCorrectionRule: Boolean = false
    )

    fun isPreservedEnglishToken(token: String, isSentenceStart: Boolean = true): Boolean {
        val clean = token.trim()
        if (clean.length < 2) return false
        val lower = clean.lowercase()
        if (lower in MultilingualDictionaries.preservedEnglishSlangAndAbbr) return true
        if (lower in MultilingualDictionaries.preservedProperNames) return true
        // Capitalized proper noun mid-sentence (e.g. "Hello Tahmid", "my friend Sadia")
        if (!isSentenceStart && clean.first().isUpperCase() && clean.drop(1).any { it.isLowerCase() }) {
            return true
        }
        // Intentional expressive elongation (e.g., "hellooo", "yessss", "brooo")
        if (isExpressiveIntentionalSpelling(lower)) return true
        return false
    }

    private fun isExpressiveIntentionalSpelling(lower: String): Boolean {
        if (lower.length < 4) return false
        var run = 1
        for (i in 1 until lower.length) {
            if (lower[i] == lower[i - 1]) {
                run++
                if (run >= 3) return true
            } else {
                run = 1
            }
        }
        return false
    }

    fun correctEnglish(
        token: String,
        maxResults: Int = 3,
        isSentenceStart: Boolean = true
    ): List<SpellCandidate> {
        val clean = token.trim()
        if (clean.length < 2) return emptyList()
        val lower = clean.lowercase()
        val preserved = isPreservedEnglishToken(clean, isSentenceStart)

        val results = linkedMapOf<String, SpellCandidate>()
        MultilingualDictionaries.englishTypoCorrections[lower]?.let { exact ->
            results[exact.lowercase()] = SpellCandidate(
                word = matchCase(exact, clean),
                distance = if (preserved) 1 else 0,
                isExactCorrectionRule = !preserved
            )
        }

        // Preserve names, slang, abbreviations, and intentional expressive spellings without fuzzy edits
        if (preserved) {
            return results.values.take(maxResults)
        }

        val maxDist = if (lower.length <= 4) 1 else 2
        val candidates = mutableListOf<Pair<SpellCandidate, Int>>()
        val loadedWords = OfflineModelLoader.peekLanguageBundle("en")?.trie?.topWords(2500)?.map { it.word }
        val wordList = if (!loadedWords.isNullOrEmpty()) loadedWords else MultilingualDictionaries.englishDictionary
        wordList.forEachIndexed { freqIndex, dictWord ->
            val dictLower = dictWord.lowercase()
            if (dictLower == lower) return@forEachIndexed
            if (abs(dictLower.length - lower.length) > maxDist) return@forEachIndexed
            if (lower.length >= 3 && dictLower.first() != lower.first() && !dictLower.contains(lower.first())) {
                return@forEachIndexed
            }
            val dist = damerauLevenshtein(lower, dictLower, maxDist)
            if (dist in 1..maxDist) {
                val formatted = matchCase(dictWord, clean)
                val bonus = if (dictLower.first() == lower.first()) 0 else 25
                candidates.add(SpellCandidate(formatted, dist) to (dist * 100 + bonus + freqIndex / 25))
            }
        }

        candidates.sortedBy { it.second }.forEach { (cand, _) ->
            val key = cand.word.lowercase()
            if (!results.containsKey(key) && results.size < maxResults) {
                results[key] = cand
            }
        }
        return results.values.take(maxResults)
    }

    fun correctBengali(token: String, maxResults: Int = 3): List<SpellCandidate> {
        val clean = token.trim()
        if (clean.isEmpty()) return emptyList()

        val results = linkedMapOf<String, SpellCandidate>()
        MultilingualDictionaries.bengaliTypoCorrections[clean]?.let { fixed ->
            results[fixed] = SpellCandidate(fixed, distance = 0, isExactCorrectionRule = true)
        }
        val normalized = PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling(clean)
        if (normalized.isNotBlank() && normalized != clean && !results.containsKey(normalized)) {
            results[normalized] = SpellCandidate(normalized, distance = 0, isExactCorrectionRule = true)
        }

        val maxDist = if (clean.length <= 3) 1 else 2
        val scored = mutableListOf<Pair<SpellCandidate, Int>>()
        val loadedBn = OfflineModelLoader.peekLanguageBundle("bn")?.trie?.topWords(1800)?.map { it.word }
        val wordList = if (!loadedBn.isNullOrEmpty()) loadedBn else MultilingualDictionaries.bengaliDictionary
        wordList.forEachIndexed { freqIndex, dictWord ->
            if (dictWord == clean || results.containsKey(dictWord)) return@forEachIndexed
            if (abs(dictWord.length - clean.length) > maxDist) return@forEachIndexed
            val dist = damerauLevenshtein(clean, dictWord, maxDist)
            if (dist in 1..maxDist) {
                val sameStartBonus = if (dictWord.first() == clean.first()) 0 else 30
                scored.add(SpellCandidate(dictWord, dist) to (dist * 100 + sameStartBonus + freqIndex / 20))
            }
        }
        scored.sortedBy { it.second }.forEach { (cand, _) ->
            if (results.size < maxResults && !results.containsKey(cand.word)) {
                results[cand.word] = cand
            }
        }
        return results.values.take(maxResults)
    }

    fun correctRomanBengali(token: String, maxResults: Int = 3): List<SpellCandidate> {
        val clean = token.trim().lowercase()
        if (clean.isEmpty()) return emptyList()

        val results = linkedMapOf<String, SpellCandidate>()
        val loadedRoman = OfflineModelLoader.peekRomanizedBundle()?.romanToBangla
        val romanMap = if (!loadedRoman.isNullOrEmpty()) loadedRoman else MultilingualDictionaries.romanBengaliToBangla
        romanMap[clean]?.let { exactBn ->
            results[exactBn] = SpellCandidate(exactBn, distance = 0, isExactCorrectionRule = true)
        }

        val normalizedInput = normalizeRomanPhonetic(clean)
        val maxDist = if (clean.length <= 4) 1 else 2
        val scored = mutableListOf<Pair<SpellCandidate, Int>>()

        romanMap.entries.forEachIndexed { idx, (romanKey, banglaWord) ->
            if (results.containsKey(banglaWord)) return@forEachIndexed
            if (romanKey.startsWith(clean)) {
                scored.add(SpellCandidate(banglaWord, 0) to (10 + (romanKey.length - clean.length) * 5 + idx / 30))
                return@forEachIndexed
            }
            val phoneticKey = normalizeRomanPhonetic(romanKey)
            if (phoneticKey == normalizedInput) {
                scored.add(SpellCandidate(banglaWord, 0) to (15 + idx / 30))
                return@forEachIndexed
            }
            if (abs(romanKey.length - clean.length) <= maxDist) {
                val rawDist = damerauLevenshtein(clean, romanKey, maxDist)
                val phonDist = damerauLevenshtein(normalizedInput, phoneticKey, maxDist)
                val bestDist = min(rawDist, phonDist)
                if (bestDist in 1..maxDist) {
                    val startBonus = if (phoneticKey.firstOrNull() == normalizedInput.firstOrNull()) 0 else 25
                    scored.add(SpellCandidate(banglaWord, bestDist) to (50 + bestDist * 100 + startBonus + idx / 30))
                }
            }
        }

        scored.sortedBy { it.second }.forEach { (cand, _) ->
            if (results.size < maxResults && !results.containsKey(cand.word)) {
                results[cand.word] = cand
            }
        }

        // Phonetic transliteration fallback via PowerfulBanglaEngine for novel words
        if (results.size < maxResults && clean.length >= 2) {
            val phonetic = PowerfulBanglaEngine.romanizedToBangla(clean).trim()
            if (phonetic.isNotBlank() && LanguageDetector.containsBengali(phonetic) && !results.containsKey(phonetic)) {
                results[phonetic] = SpellCandidate(phonetic, distance = 1)
            }
        }

        return results.values.take(maxResults)
    }

    fun correctHindi(token: String, maxResults: Int = 3): List<SpellCandidate> {
        val clean = token.trim()
        if (clean.isEmpty()) return emptyList()

        val results = linkedMapOf<String, SpellCandidate>()
        if (LanguageDetector.isLatinToken(clean)) {
            val lower = clean.lowercase()
            MultilingualDictionaries.romanHindiToDevanagari[lower]?.let { exactHi ->
                results[exactHi] = SpellCandidate(exactHi, distance = 0, isExactCorrectionRule = true)
            }
            MultilingualDictionaries.romanHindiToDevanagari.entries.forEach { (roman, dev) ->
                if (results.size >= maxResults) return@forEach
                if (!results.containsKey(dev) && roman.startsWith(lower)) {
                    results[dev] = SpellCandidate(dev, distance = 0)
                }
            }
            if (results.isEmpty()) {
                val maxDist = if (lower.length <= 4) 1 else 2
                MultilingualDictionaries.romanHindiToDevanagari.entries.forEach { (roman, dev) ->
                    if (results.size >= maxResults || results.containsKey(dev)) return@forEach
                    val d = damerauLevenshtein(lower, roman, maxDist)
                    if (d in 1..maxDist) {
                        results[dev] = SpellCandidate(dev, d)
                    }
                }
            }
            return results.values.take(maxResults)
        }

        MultilingualDictionaries.hindiTypoCorrections[clean]?.let { exact ->
            results[exact] = SpellCandidate(exact, distance = 0, isExactCorrectionRule = true)
        }

        val maxDist = if (clean.length <= 3) 1 else 2
        val scored = mutableListOf<Pair<SpellCandidate, Int>>()
        val loadedHi = OfflineModelLoader.peekLanguageBundle("hi")?.trie?.topWords(1500)?.map { it.word }
        val wordList = if (!loadedHi.isNullOrEmpty()) loadedHi else MultilingualDictionaries.hindiDictionary
        wordList.forEachIndexed { idx, dictWord ->
            if (dictWord == clean || results.containsKey(dictWord)) return@forEachIndexed
            if (abs(dictWord.length - clean.length) > maxDist) return@forEachIndexed
            val dist = damerauLevenshtein(clean, dictWord, maxDist)
            if (dist in 1..maxDist) {
                val bonus = if (dictWord.first() == clean.first()) 0 else 25
                scored.add(SpellCandidate(dictWord, dist) to (dist * 100 + bonus + idx / 20))
            }
        }
        scored.sortedBy { it.second }.forEach { (cand, _) ->
            if (results.size < maxResults && !results.containsKey(cand.word)) {
                results[cand.word] = cand
            }
        }
        return results.values.take(maxResults)
    }

    fun correctArabic(token: String, maxResults: Int = 3): List<SpellCandidate> {
        val clean = token.trim()
        if (clean.isEmpty()) return emptyList()

        val results = linkedMapOf<String, SpellCandidate>()
        val normInput = normalizeArabicScript(clean)
        MultilingualDictionaries.arabicTypoCorrections[clean]?.let { exact ->
            results[exact] = SpellCandidate(exact, distance = 0, isExactCorrectionRule = true)
        }
        if (normInput != clean) {
            MultilingualDictionaries.arabicTypoCorrections[normInput]?.let { exact ->
                if (!results.containsKey(exact)) {
                    results[exact] = SpellCandidate(exact, distance = 0, isExactCorrectionRule = true)
                }
            }
        }

        val maxDist = if (clean.length <= 3) 1 else 2
        val scored = mutableListOf<Pair<SpellCandidate, Int>>()
        val loadedAr = OfflineModelLoader.peekLanguageBundle("ar")?.trie?.topWords(1500)?.map { it.word }
        val wordList = if (!loadedAr.isNullOrEmpty()) loadedAr else MultilingualDictionaries.arabicDictionary
        wordList.forEachIndexed { idx, dictWord ->
            if (dictWord == clean || results.containsKey(dictWord)) return@forEachIndexed
            val normDict = normalizeArabicScript(dictWord)
            if (normDict == normInput) {
                scored.add(SpellCandidate(dictWord, 0, isExactCorrectionRule = true) to (idx / 40))
                return@forEachIndexed
            }
            if (abs(normDict.length - normInput.length) > maxDist) return@forEachIndexed
            val rawDist = damerauLevenshtein(clean, dictWord, maxDist)
            val normDist = damerauLevenshtein(normInput, normDict, maxDist)
            val bestDist = min(rawDist, normDist)
            if (bestDist in 1..maxDist) {
                val bonus = if (normDict.firstOrNull() == normInput.firstOrNull()) 0 else 25
                scored.add(SpellCandidate(dictWord, bestDist) to (bestDist * 100 + bonus + idx / 20))
            }
        }
        scored.sortedBy { it.second }.forEach { (cand, _) ->
            if (results.size < maxResults && !results.containsKey(cand.word)) {
                results[cand.word] = cand
            }
        }
        return results.values.take(maxResults)
    }

    fun correctUrdu(token: String, maxResults: Int = 3): List<SpellCandidate> {
        val clean = token.trim()
        if (clean.isEmpty()) return emptyList()

        val results = linkedMapOf<String, SpellCandidate>()
        val normInput = normalizeUrduScript(clean)
        MultilingualDictionaries.urduTypoCorrections[clean]?.let { exact ->
            results[exact] = SpellCandidate(exact, distance = 0, isExactCorrectionRule = true)
        }
        if (normInput != clean) {
            MultilingualDictionaries.urduTypoCorrections[normInput]?.let { exact ->
                if (!results.containsKey(exact)) {
                    results[exact] = SpellCandidate(exact, distance = 0, isExactCorrectionRule = true)
                }
            }
        }

        val maxDist = if (clean.length <= 3) 1 else 2
        val scored = mutableListOf<Pair<SpellCandidate, Int>>()
        val loadedUr = OfflineModelLoader.peekLanguageBundle("ur")?.trie?.topWords(1500)?.map { it.word }
        val wordList = if (!loadedUr.isNullOrEmpty()) loadedUr else MultilingualDictionaries.urduDictionary
        wordList.forEachIndexed { idx, dictWord ->
            if (dictWord == clean || results.containsKey(dictWord)) return@forEachIndexed
            val normDict = normalizeUrduScript(dictWord)
            if (normDict == normInput) {
                scored.add(SpellCandidate(dictWord, 0, isExactCorrectionRule = true) to (idx / 40))
                return@forEachIndexed
            }
            if (abs(normDict.length - normInput.length) > maxDist) return@forEachIndexed
            val rawDist = damerauLevenshtein(clean, dictWord, maxDist)
            val normDist = damerauLevenshtein(normInput, normDict, maxDist)
            val bestDist = min(rawDist, normDist)
            if (bestDist in 1..maxDist) {
                val bonus = if (normDict.firstOrNull() == normInput.firstOrNull()) 0 else 25
                scored.add(SpellCandidate(dictWord, bestDist) to (bestDist * 100 + bonus + idx / 20))
            }
        }
        scored.sortedBy { it.second }.forEach { (cand, _) ->
            if (results.size < maxResults && !results.containsKey(cand.word)) {
                results[cand.word] = cand
            }
        }
        return results.values.take(maxResults)
    }

    fun normalizeArabicScript(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.trim()) {
            when (ch) {
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى', 'ی' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeUrduScript(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.trim()) {
            when (ch) {
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ي', 'ى', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ه', 'ة', 'ۀ' -> sb.append('ہ')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeRomanPhonetic(input: String): String {
        return input.lowercase()
            .replace("bh", "v")
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("chh", "c")
            .replace("ch", "c")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("ee", "i")
            .replace("oo", "u")
            .replace("aa", "a")
    }

    /**
     * Bounded Optimal String Alignment / Damerau-Levenshtein edit distance.
     */
    fun damerauLevenshtein(a: String, b: String, maxDistance: Int = 2): Int {
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > maxDistance) return maxDistance + 1
        if (lenA == 0) return lenB
        if (lenB == 0) return lenA

        val dp = Array(lenA + 1) { IntArray(lenB + 1) }
        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..lenB) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > maxDistance + 1) return maxDistance + 1
        }
        return dp[lenA][lenB]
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
}

/**
 * Optional, non-blocking Android SpellCheckerSession helper.
 * Safely queries system spell suggestions when available on device without blocking keystrokes
 * or crashing on devices without an active TextServicesManager spell checker service.
 */
class AndroidSpellCheckerBridge(
    context: Context,
    private val onSuggestionsUpdated: () -> Unit
) : SpellCheckerSession.SpellCheckerSessionListener {

    private val appContext = context.applicationContext
    private var session: SpellCheckerSession? = null
    private val cache = LruCache<String, List<String>>(96)
    @Volatile
    private var activeLocale: Locale = Locale.ENGLISH

    fun attach(locale: Locale = Locale.ENGLISH) {
        if (session != null && activeLocale == locale) return
        close()
        activeLocale = locale
        runCatching {
            val tsm = appContext.getSystemService(Context.TEXT_SERVICES_MANAGER_SERVICE) as? TextServicesManager
            session = tsm?.newSpellCheckerSession(null, locale, this, true)
        }
    }

    fun getCachedSuggestions(token: String): List<String> {
        val key = token.trim().lowercase()
        if (key.length < 2) return emptyList()
        return cache.get(key).orEmpty()
    }

    fun requestSuggestionsAsync(token: String) {
        val clean = token.trim()
        if (clean.length < 2 || !LanguageDetector.isLatinToken(clean)) return
        val key = clean.lowercase()
        if (cache.get(key) != null) return
        val activeSession = session ?: return
        runCatching {
            activeSession.getSuggestions(TextInfo(clean), 3)
        }
    }

    override fun onGetSuggestions(results: Array<out SuggestionsInfo>?) {
        // Handled via sentence listener below when supported; guard both callbacks
        val first = results?.firstOrNull() ?: return
        val count = first.suggestionsCount
        if (count <= 0) return
        val list = (0 until min(count, 3)).mapNotNull { idx ->
            first.getSuggestionAt(idx)?.takeIf { it.isNotBlank() }
        }
        if (list.isNotEmpty()) {
            onSuggestionsUpdated()
        }
    }

    override fun onGetSentenceSuggestions(results: Array<out SentenceSuggestionsInfo>?) {
        val info = results?.firstOrNull() ?: return
        var updated = false
        for (i in 0 until info.suggestionsCount) {
            val sInfo = info.getSuggestionsInfoAt(i) ?: continue
            val count = sInfo.suggestionsCount
            if (count > 0) {
                val list = (0 until min(count, 3)).mapNotNull { idx ->
                    sInfo.getSuggestionAt(idx)?.takeIf { it.isNotBlank() }
                }
                if (list.isNotEmpty()) {
                    // Cache under both normalized first candidate stem and raw cookie if needed
                    cache.put(list.first().lowercase(), list)
                    updated = true
                }
            }
        }
        if (updated) {
            onSuggestionsUpdated()
        }
    }

    fun close() {
        runCatching { session?.close() }
        session = null
    }
}
