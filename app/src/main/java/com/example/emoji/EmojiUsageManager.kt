package com.example.emoji

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class EmojiUsageState(
    val recentEmojis: List<String> = emptyList(),
    val frequentEmojis: List<String> = emptyList(),
    val usageCounts: Map<String, Int> = emptyMap()
)

/**
 * Shared persistent storage for Recently Used and Frequently Used emojis across both
 * the companion keyboard preview and the Android system IME.
 */
class EmojiUsageManager private constructor(context: Context) {

    private val prefs = runCatching {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }.getOrNull()

    private val lock = Any()
    private val _usageState = MutableStateFlow(loadInitialState())
    val usageState: StateFlow<EmojiUsageState> = _usageState.asStateFlow()

    fun recordUsage(emoji: String) {
        val clean = emoji.trim()
        if (clean.isEmpty()) return
        synchronized(lock) {
            val current = _usageState.value
            val nextRecents = buildList {
                add(clean)
                current.recentEmojis.forEach { existing ->
                    if (existing != clean && size < MAX_RECENT_COUNT) {
                        add(existing)
                    }
                }
            }
            val nextCounts = current.usageCounts.toMutableMap()
            nextCounts[clean] = (nextCounts[clean] ?: 0) + 1
            val recencyRank = nextRecents.withIndex().associate { it.value to it.index }
            val nextFrequent = nextCounts.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { recencyRank[it.key] ?: Int.MAX_VALUE }
                )
                .take(MAX_FREQUENT_COUNT)
                .map { it.key }

            val nextState = EmojiUsageState(
                recentEmojis = nextRecents,
                frequentEmojis = nextFrequent,
                usageCounts = nextCounts
            )
            _usageState.value = nextState
            persistState(nextState)
        }
    }

    fun clearHistory() {
        synchronized(lock) {
            val empty = EmojiUsageState()
            _usageState.value = empty
            runCatching {
                prefs?.edit()
                    ?.remove(KEY_RECENTS_JSON)
                    ?.remove(KEY_COUNTS_JSON)
                    ?.apply()
            }
        }
    }

    private fun loadInitialState(): EmojiUsageState {
        val recents = parseRecents(prefs?.getString(KEY_RECENTS_JSON, null))
        val counts = parseCounts(prefs?.getString(KEY_COUNTS_JSON, null))
        val recencyRank = recents.withIndex().associate { it.value to it.index }
        val frequent = counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { recencyRank[it.key] ?: Int.MAX_VALUE }
            )
            .take(MAX_FREQUENT_COUNT)
            .map { it.key }
        return EmojiUsageState(
            recentEmojis = recents,
            frequentEmojis = frequent,
            usageCounts = counts
        )
    }

    private fun persistState(state: EmojiUsageState) {
        runCatching {
            val recentsArr = JSONArray().apply {
                state.recentEmojis.forEach { put(it) }
            }
            val countsObj = JSONObject().apply {
                state.usageCounts.forEach { (emoji, count) ->
                    put(emoji, count)
                }
            }
            prefs?.edit()
                ?.putString(KEY_RECENTS_JSON, recentsArr.toString())
                ?.putString(KEY_COUNTS_JSON, countsObj.toString())
                ?.apply()
        }
    }

    private fun parseRecents(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i).trim()
                    if (value.isNotEmpty() && !contains(value) && size < MAX_RECENT_COUNT) {
                        add(value)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next().trim()
                val count = obj.optInt(key, 0)
                if (key.isNotEmpty() && count > 0) {
                    result[key] = count
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val PREFS_NAME = "pro_rgb_emoji_usage_prefs"
        private const val KEY_RECENTS_JSON = "recent_emojis_json"
        private const val KEY_COUNTS_JSON = "frequent_emoji_counts_json"
        const val MAX_RECENT_COUNT = 24
        const val MAX_FREQUENT_COUNT = 24

        @Volatile
        private var instance: EmojiUsageManager? = null

        fun getInstance(context: Context): EmojiUsageManager {
            val safeContext = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: EmojiUsageManager(safeContext).also { instance = it }
            }
        }
    }
}
