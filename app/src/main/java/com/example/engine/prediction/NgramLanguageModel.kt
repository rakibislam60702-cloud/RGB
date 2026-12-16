package com.example.engine.prediction

import kotlin.math.ln
import kotlin.math.max

/**
 * On-device Interpolated N-Gram Language Model (Unigram + Bigram + Trigram + Sentence-Start + Recency).
 *
 * Uses interpolated probability smoothing:
 *   P(w | w_{i-2}, w_{i-1}) = λ3 * P_trigram(w | w_{i-2}, w_{i-1})
 *                            + λ2 * P_bigram(w | w_{i-1})
 *                            + λ1 * P_unigram(w)
 * augmented with personal-learning counts, exponential recency boost, and sentence-start prior.
 */
class NgramLanguageModel(
    val languageId: String,
    private val caseInsensitiveKeys: Boolean,
    private val unigrams: Map<String, Int>,
    private val bigrams: Map<String, List<Pair<String, Int>>>,
    private val trigrams: Map<String, List<Pair<String, Int>>>,
    val starters: List<String>
) {
    data class PersonalContextSnapshot(
        val unigramFreqs: Map<String, Int> = emptyMap(),
        val bigramFreqs: Map<String, Int> = emptyMap(),
        val trigramFreqs: Map<String, Int> = emptyMap(),
        val recencyMsByWord: Map<String, Long> = emptyMap()
    )

    data class ScoredWord(
        val word: String,
        val score: Double
    )

    private val totalUnigramMass: Double = unigrams.values.sumOf { it.toLong().coerceAtLeast(1L) }
        .toDouble()
        .coerceAtLeast(1.0)
    private val vocabSize: Double = unigrams.size.coerceAtLeast(1).toDouble()

    private val bigramTotals: Map<String, Double> = bigrams.mapValues { (_, list) ->
        list.sumOf { it.second.toLong().coerceAtLeast(1L) }.toDouble().coerceAtLeast(1.0)
    }
    private val trigramTotals: Map<String, Double> = trigrams.mapValues { (_, list) ->
        list.sumOf { it.second.toLong().coerceAtLeast(1L) }.toDouble().coerceAtLeast(1.0)
    }

    private fun normKey(value: String): String {
        val trimmed = value.trim()
        return if (caseInsensitiveKeys) trimmed.lowercase() else trimmed
    }

    fun unigramFrequency(word: String): Int {
        return unigrams[normKey(word)] ?: 0
    }

    fun predictNextWords(
        prevWord: String,
        prevTwoWords: String,
        isSentenceStart: Boolean,
        personal: PersonalContextSnapshot = PersonalContextSnapshot(),
        nowMs: Long = System.currentTimeMillis(),
        limit: Int = 8,
        prevThreeWords: String = "",
        fourGramContinuations: List<String> = emptyList(),
        suppressFallbackWords: Set<String> = emptySet()
    ): List<String> {
        val candidatePool = linkedSetOf<String>()
        val suppressedLower = suppressFallbackWords
            .map { normKey(it) }
            .filter { it.isNotEmpty() }
            .toSet()

        // 0. 3-word preceding context (4-gram phrase continuations)
        if (prevThreeWords.isNotBlank()) {
            fourGramContinuations.forEach { candidatePool.add(it) }
        }

        // 1. Personal trigram / bigram continuations
        personal.trigramFreqs.entries
            .sortedByDescending { it.value }
            .forEach { candidatePool.add(it.key) }
        personal.bigramFreqs.entries
            .sortedByDescending { it.value }
            .forEach { candidatePool.add(it.key) }

        // 2. Static trigram & bigram tables
        val twoKey = normKey(prevTwoWords)
        val prevKey = normKey(prevWord)
        if (twoKey.isNotEmpty()) {
            trigrams[twoKey]?.forEach { candidatePool.add(it.first) }
        }
        if (prevKey.isNotEmpty()) {
            bigrams[prevKey]?.forEach { candidatePool.add(it.first) }
        }

        // 3. Sentence starters / top unigrams if still sparse (excluding recent/repeated tokens to avoid irrelevant loops)
        if (isSentenceStart || candidatePool.size < limit) {
            starters.forEach { starter ->
                val sk = normKey(starter)
                if (sk != prevKey && sk !in suppressedLower) {
                    candidatePool.add(starter)
                }
            }
        }
        if (candidatePool.size < limit) {
            unigrams.entries
                .asSequence()
                .sortedByDescending { it.value }
                .take(limit * 3)
                .forEach { entry ->
                    val uk = normKey(entry.key)
                    if (uk != prevKey && uk !in suppressedLower) {
                        candidatePool.add(entry.key)
                    }
                }
        }

        return scoreAndSort(
            candidates = candidatePool,
            prevWord = prevWord,
            prevTwoWords = prevTwoWords,
            isSentenceStart = isSentenceStart,
            personal = personal,
            nowMs = nowMs,
            fourGramContinuations = if (prevThreeWords.isNotBlank()) fourGramContinuations else emptyList()
        ).take(limit).map { it.word }
    }

    fun scoreAndSort(
        candidates: Iterable<String>,
        prevWord: String,
        prevTwoWords: String,
        isSentenceStart: Boolean,
        personal: PersonalContextSnapshot = PersonalContextSnapshot(),
        nowMs: Long = System.currentTimeMillis(),
        fourGramContinuations: List<String> = emptyList()
    ): List<ScoredWord> {
        val twoKey = normKey(prevTwoWords)
        val prevKey = normKey(prevWord)

        val triList = if (twoKey.isNotEmpty()) trigrams[twoKey].orEmpty() else emptyList()
        val biList = if (prevKey.isNotEmpty()) bigrams[prevKey].orEmpty() else emptyList()
        val triDenom = trigramTotals[twoKey] ?: 1.0
        val biDenom = bigramTotals[prevKey] ?: 1.0

        val triLookup = if (triList.isNotEmpty()) {
            triList.associate { normKey(it.first) to it.second }
        } else emptyMap()
        val biLookup = if (biList.isNotEmpty()) {
            biList.associate { normKey(it.first) to it.second }
        } else emptyMap()
        val fourGramLookup = if (fourGramContinuations.isNotEmpty()) {
            fourGramContinuations.mapIndexed { idx, w -> normKey(w) to (fourGramContinuations.size - idx) }.toMap()
        } else emptyMap()

        val scored = ArrayList<ScoredWord>()
        val seen = HashSet<String>()

        for (raw in candidates) {
            val clean = raw.trim()
            if (clean.isEmpty()) continue
            val key = normKey(clean)
            if (!seen.add(key)) continue

            val uniCount = (unigrams[key] ?: 0).toDouble()
            val p1 = (uniCount + 1.0) / (totalUnigramMass + vocabSize)

            val biCount = (biLookup[key] ?: 0).toDouble()
            val p2 = if (biCount > 0.0) (biCount + 0.5 * p1) / (biDenom + 1.0) else 0.05 * p1

            val triCount = (triLookup[key] ?: 0).toDouble()
            val p3 = if (triCount > 0.0) (triCount + 0.5 * p2) / (triDenom + 1.0) else 0.05 * p2

            var totalScore = LAMBDA_3 * p3 + LAMBDA_2 * p2 + LAMBDA_1 * p1

            // 3-word preceding context (4-gram continuation boost)
            val fourRank = fourGramLookup[key] ?: 0
            if (fourRank > 0) {
                totalScore += 0.42 + fourRank * 0.04
            }

            // Sentence-start boost
            if (isSentenceStart && starters.any { normKey(it) == key }) {
                totalScore += 0.12
            }

            // Personal learning boosts (strongest for personal trigram/bigram context)
            val personalTri = personal.trigramFreqs[clean] ?: personal.trigramFreqs[key] ?: 0
            val personalBi = personal.bigramFreqs[clean] ?: personal.bigramFreqs[key] ?: 0
            val personalUni = personal.unigramFreqs[clean] ?: personal.unigramFreqs[key] ?: 0

            if (personalTri > 0) {
                totalScore += 0.85 + ln(1.0 + personalTri) * 0.25
            }
            if (personalBi > 0) {
                totalScore += 0.60 + ln(1.0 + personalBi) * 0.20
            }
            if (personalUni > 0) {
                totalScore += 0.14 + ln(1.0 + personalUni) * 0.06
            }

            // Exponential recency weight for recently accepted/typed words
            val lastUsedMs = personal.recencyMsByWord[clean] ?: personal.recencyMsByWord[key] ?: 0L
            if (lastUsedMs > 0L && nowMs >= lastUsedMs) {
                val ageHours = (nowMs - lastUsedMs).toDouble() / 3_600_000.0
                val recencyBoost = 0.08 / (1.0 + max(0.0, ageHours) / 24.0)
                totalScore += recencyBoost
            }

            scored.add(ScoredWord(clean, totalScore))
        }

        scored.sortByDescending { it.score }
        return scored
    }

    companion object {
        private const val LAMBDA_3 = 0.55
        private const val LAMBDA_2 = 0.30
        private const val LAMBDA_1 = 0.15
    }
}
