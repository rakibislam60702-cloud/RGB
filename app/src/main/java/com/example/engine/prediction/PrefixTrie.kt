package com.example.engine.prediction

import java.util.PriorityQueue

/**
 * Memory-efficient Unicode Prefix Trie with subtree max-frequency pruning.
 *
 * Supports O(|prefix| + k log b) best-first retrieval of top-k frequency-ranked
 * completions for English, Bengali Unicode, Hindi Devanagari, and Romanized Bengali.
 */
class PrefixTrie(
    private val caseInsensitive: Boolean = true
) {
    data class TrieMatch(
        val word: String,
        val frequency: Int
    )

    private class Node {
        val children = HashMap<Char, Node>(4)
        var word: String? = null
        var frequency: Int = 0
        var maxSubtreeFreq: Int = 0
    }

    private val root = Node()
    private val orderedWords = ArrayList<TrieMatch>()

    val size: Int
        get() = orderedWords.size

    fun insert(word: String, frequency: Int) {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return
        val key = if (caseInsensitive) trimmed.lowercase() else trimmed
        val safeFreq = frequency.coerceAtLeast(1)

        var node = root
        if (safeFreq > node.maxSubtreeFreq) node.maxSubtreeFreq = safeFreq
        for (ch in key) {
            val child = node.children.getOrPut(ch) { Node() }
            if (safeFreq > child.maxSubtreeFreq) {
                child.maxSubtreeFreq = safeFreq
            }
            node = child
        }
        val wasNew = node.word == null
        if (wasNew || safeFreq > node.frequency) {
            node.word = trimmed
            node.frequency = safeFreq
            if (wasNew) {
                orderedWords.add(TrieMatch(trimmed, safeFreq))
            }
        }
    }

    fun containsExact(word: String): Boolean {
        return frequencyOf(word) > 0
    }

    fun frequencyOf(word: String): Int {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return 0
        val key = if (caseInsensitive) trimmed.lowercase() else trimmed
        var node = root
        for (ch in key) {
            node = node.children[ch] ?: return 0
        }
        return if (node.word != null) node.frequency else 0
    }

    /**
     * Returns up to [limit] completions matching [prefix], ranked by descending frequency
     * with exact match prioritized if [includeExactFirst] is true.
     */
    fun searchPrefix(
        prefix: String,
        limit: Int = 12,
        includeExactFirst: Boolean = true
    ): List<TrieMatch> {
        if (limit <= 0) return emptyList()
        val trimmed = prefix.trim()
        val key = if (caseInsensitive) trimmed.lowercase() else trimmed

        var startNode = root
        for (ch in key) {
            startNode = startNode.children[ch] ?: return emptyList()
        }

        val results = ArrayList<TrieMatch>(limit)
        val seen = HashSet<String>(limit * 2)

        val exactWord = startNode.word
        if (includeExactFirst && exactWord != null) {
            results.add(TrieMatch(exactWord, startNode.frequency))
            seen.add(if (caseInsensitive) exactWord.lowercase() else exactWord)
        }

        // Best-first search ordered by maxSubtreeFreq, then sort collected terminals by actual frequency
        val pq = PriorityQueue<Node>(32, compareByDescending { it.maxSubtreeFreq })
        startNode.children.values.forEach { pq.add(it) }

        val collected = ArrayList<TrieMatch>(limit * 3)
        val collectLimit = (limit * 4).coerceAtLeast(32)
        var visited = 0
        val maxVisits = (limit * 36).coerceAtLeast(180)
        while (pq.isNotEmpty() && collected.size < collectLimit && visited < maxVisits) {
            val current = pq.poll() ?: break
            visited++
            val terminal = current.word
            if (terminal != null) {
                val norm = if (caseInsensitive) terminal.lowercase() else terminal
                if (seen.add(norm)) {
                    collected.add(TrieMatch(terminal, current.frequency))
                }
            }
            if (current.children.isNotEmpty()) {
                current.children.values.forEach { child ->
                    pq.add(child)
                }
            }
        }
        collected.sortWith(compareByDescending<TrieMatch> { it.frequency }.thenBy { it.word.length })
        val remaining = (limit - results.size).coerceAtLeast(0)
        results.addAll(collected.take(remaining))
        return results
    }

    fun topWords(maxWords: Int = 2500): List<TrieMatch> {
        return orderedWords.take(maxWords)
    }
}
