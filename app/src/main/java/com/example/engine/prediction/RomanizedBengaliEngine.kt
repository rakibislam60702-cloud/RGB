package com.example.engine.prediction

import android.content.Context
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualDictionaries
import com.example.engine.MultilingualSpellChecker
import com.example.engine.PowerfulBanglaEngine
import kotlin.math.abs

/**
 * Romanized Bengali phonetic & variation suggestion engine backed by:
 * - `dictionaries/bn_romanized.bin`
 * - `language_models/bn_romanized_model.bin`
 * - `transliteration/bn_phonetic_rules.json`
 * - `PowerfulBanglaEngine` phonetic fallback for unseen words
 *
 * Also handles ambiguous Latin tokens (e.g., `mon`, `din`, `kal`, `aj`, `cha`, `tar`, `am`, `are`, `no`)
 * by surfacing both English and Bengali script candidates in the candidate strip so the user can choose cleanly,
 * while never altering VIP Banglish (`bn_en`) strict one-way Romanized output.
 */
object RomanizedBengaliEngine {

    fun isKnownRomanizedWord(word: String, context: Context?): Boolean {
        val lower = word.trim().lowercase()
        if (lower.isEmpty()) return false
        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        return bundle.romanToBangla.containsKey(lower) || bundle.contextNextBangla.containsKey(lower)
    }

    fun lookupExactBangla(word: String, context: Context?): String? {
        val lower = word.trim().lowercase()
        if (lower.isEmpty()) return null
        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        return bundle.romanToBangla[lower] ?: MultilingualDictionaries.romanBengaliToBangla[lower]
    }

    fun hasRomanizedPrefixMatch(prefix: String, context: Context?): Boolean {
        val lower = prefix.trim().lowercase()
        if (lower.isEmpty()) return false
        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        return bundle.romanTrie.searchPrefix(lower, limit = 1).isNotEmpty()
    }

    fun predictNextAfterRomanContext(
        prevWord: String,
        prevTwoWords: String,
        context: Context?,
        limit: Int = 8
    ): List<String> {
        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        val ordered = linkedSetOf<String>()

        val twoLower = prevTwoWords.trim().lowercase()
        val prevLower = prevWord.trim().lowercase()

        if (twoLower.isNotEmpty()) {
            bundle.contextNextBangla[twoLower]?.forEach { ordered.add(it.first) }
            MultilingualDictionaries.romanBengaliTrigrams[twoLower]?.forEach { ordered.add(it) }
            val mappedTwo = twoLower.split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { lookupExactBangla(it, context) ?: it }
            val bnBundle = OfflineModelLoader.getLanguageBundle("bn", context)
            bnBundle.model.predictNextWords(
                prevWord = lookupExactBangla(prevLower, context) ?: prevWord,
                prevTwoWords = mappedTwo,
                isSentenceStart = false,
                limit = limit
            ).forEach { ordered.add(it) }
        }

        if (prevLower.isNotEmpty()) {
            bundle.contextNextBangla[prevLower]?.forEach { ordered.add(it.first) }
            MultilingualDictionaries.romanBengaliBigrams[prevLower]?.forEach { ordered.add(it) }
        }

        return ordered.take(limit)
    }

    fun rankRomanBengaliCandidates(
        currentWord: String,
        prevWord: String,
        prevTwoWords: String,
        context: Context?,
        personalContextBn: NgramLanguageModel.PersonalContextSnapshot = NgramLanguageModel.PersonalContextSnapshot(),
        limit: Int = 8
    ): List<String> {
        val lower = currentWord.trim().lowercase()
        if (lower.isEmpty()) return emptyList()

        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        val bnBundle = OfflineModelLoader.getLanguageBundle("bn", context)
        val prevLower = prevWord.trim().lowercase()
        val twoLower = prevTwoWords.trim().lowercase()

        val contextWords = linkedSetOf<String>()
        if (twoLower.isNotEmpty()) {
            bundle.contextNextBangla[twoLower]?.forEach { contextWords.add(it.first) }
        }
        val mappedPrev = lookupExactBangla(prevLower, context) ?: prevWord
        val mappedTwo = twoLower.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { lookupExactBangla(it, context) ?: it }

        personalContextBn.trigramFreqs.entries.sortedByDescending { it.value }.forEach { contextWords.add(it.key) }
        personalContextBn.bigramFreqs.entries.sortedByDescending { it.value }.forEach { contextWords.add(it.key) }
        if (LanguageDetector.containsBengali(mappedPrev)) {
            bnBundle.model.predictNextWords(
                prevWord = mappedPrev,
                prevTwoWords = mappedTwo,
                isSentenceStart = false,
                personal = personalContextBn,
                limit = 8
            ).forEach { contextWords.add(it) }
        }
        if (prevLower.isNotEmpty()) {
            bundle.contextNextBangla[prevLower]?.forEach { contextWords.add(it.first) }
        }

        val exactBangla = lookupExactBangla(lower, context)
        val prefixKeys = bundle.romanTrie.searchPrefix(lower, limit = 14)
        val prefixTargets = prefixKeys.mapNotNull { match -> bundle.romanToBangla[match.word.lowercase()] }

        val candidatePool = buildSet {
            exactBangla?.let { add(it) }
            addAll(prefixTargets)
        }

        val ordered = linkedSetOf<String>()

        // 1. Contextual trigram/bigram winner matching the typed Roman prefix
        contextWords.firstOrNull { it in candidatePool }?.let { ordered.add(it) }

        // 2. Exact Romanized -> Bangla match
        if (exactBangla != null) {
            ordered.add(exactBangla)
        }

        // 3. Curated alternates (e.g., valo -> ভালো, ভালোবাসি, ভালোবাসা)
        MultilingualDictionaries.romanBengaliAlternates[lower]?.forEach {
            if (ordered.size < limit) ordered.add(it)
        }

        // 4. Direct prefix targets from bn_romanized.bin (ranked before fuzzy edit guesses)
        prefixTargets.forEach { if (ordered.size < limit) ordered.add(it) }

        // 5. Variation group & phonetic normalizations from bn_phonetic_rules.json (only if slots remain)
        if (ordered.size < limit) {
            val normalizedInput = normalizePhonetic(lower, bundle.phoneticRules)
            val variationMatches = findPhoneticAndFuzzyMatches(lower, normalizedInput, bundle, limit = limit - ordered.size)
            variationMatches.forEach { if (ordered.size < limit) ordered.add(it) }
        }

        // 6. Fuzzy MultilingualSpellChecker + PowerfulBanglaEngine phonetic transliteration fallback
        if (ordered.size < limit) {
            MultilingualSpellChecker.correctRomanBengali(lower, maxResults = 4).forEach {
                if (ordered.size < limit) ordered.add(it.word)
            }
        }
        if (ordered.size < limit) {
            PowerfulBanglaEngine.buildBanglaSuggestions(lower, maxSuggestions = 4).forEach {
                if (ordered.size < limit) ordered.add(it)
            }
        }

        // 7. Ambiguity option: if user typed an English word also present in bn_romanized (e.g., "mon", "din", "kal", "am"),
        // ensure top English alternative is offered in overflow / alternate slots so user has full choice!
        val enBundle = OfflineModelLoader.getLanguageBundle("en", context)
        if (enBundle.trie.containsExact(lower) && ordered.size < limit) {
            ordered.add(lower)
        } else {
            enBundle.trie.searchPrefix(lower, limit = 2).forEach { match ->
                if (ordered.size < limit) ordered.add(match.word)
            }
        }

        return ordered.take(limit)
    }

    /**
     * When English/Latin token is ranked primarily as English (e.g., "am", "no", "in", "good", "bar"),
     * returns optional Romanized Bengali Unicode candidate(s) if the token is a valid Romanized Bengali key
     * so ambiguous words offer both scripts cleanly in secondary/overflow chips.
     */
    fun getAmbiguousRomanizedCandidatesForEnglishToken(
        lowerToken: String,
        context: Context?,
        limit: Int = 2
    ): List<String> {
        if (lowerToken.length < 2) return emptyList()
        val bundle = OfflineModelLoader.getRomanizedBundle(context)
        val out = linkedSetOf<String>()
        bundle.romanToBangla[lowerToken]?.let { out.add(it) }
        if (out.size < limit) {
            bundle.romanTrie.searchPrefix(lowerToken, limit = limit).forEach { match ->
                bundle.romanToBangla[match.word.lowercase()]?.let { bn ->
                    if (out.size < limit) out.add(bn)
                }
            }
        }
        return out.take(limit)
    }

    private fun normalizePhonetic(
        input: String,
        rules: OfflineModelFormat.PhoneticRules
    ): String {
        var cur = input.lowercase()
        if (rules.variationNormalizations.isEmpty()) {
            return MultilingualSpellChecker.normalizeRomanPhonetic(cur)
        }
        for ((from, to) in rules.variationNormalizations) {
            cur = cur.replace(from, to)
        }
        return cur
    }

    private fun findPhoneticAndFuzzyMatches(
        lower: String,
        normalizedInput: String,
        bundle: OfflineModelLoader.RomanizedBundle,
        limit: Int
    ): List<String> {
        val scored = mutableListOf<Pair<String, Int>>()
        val maxDist = if (lower.length <= 4) 1 else 2

        bundle.romanToBangla.entries.forEach { (romanKey, banglaWord) ->
            if (romanKey == lower) return@forEach
            val weight = bundle.romanWeights[romanKey] ?: 10_000
            val phonKey = bundle.normalizedRomanKeys[romanKey] ?: normalizePhonetic(romanKey, bundle.phoneticRules)
            if (phonKey == normalizedInput) {
                scored.add(banglaWord to (200_000 + weight))
                return@forEach
            }
            if (abs(romanKey.length - lower.length) <= maxDist) {
                val rawDist = MultilingualSpellChecker.damerauLevenshtein(lower, romanKey, maxDist)
                val phonDist = MultilingualSpellChecker.damerauLevenshtein(normalizedInput, phonKey, maxDist)
                val bestDist = minOf(rawDist, phonDist)
                if (bestDist in 1..maxDist) {
                    val startMatch = if (phonKey.firstOrNull() == normalizedInput.firstOrNull()) 30_000 else 0
                    scored.add(banglaWord to (120_000 - bestDist * 40_000 + startMatch + weight / 10))
                }
            }
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(limit)
    }
}
