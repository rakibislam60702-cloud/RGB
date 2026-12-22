package com.example.engine.prediction

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.concurrent.Executors

/**
 * Local-only SQLite persistence (`personal_learning.db`) + thread-safe in-memory mirror
 * for learned user unigrams, bigrams, trigrams, and usage timestamps.
 *
 * - Never blocks keystrokes: reads come strictly from synchronized in-memory maps;
 *   SQLite writes run asynchronously on a dedicated single-thread background executor.
 * - Supports pure in-memory mode when `context == null` (JVM unit tests).
 * - Enforces [InputPrivacyGuard] and user [learningEnabled] toggle on every read and write.
 */
object PersonalLearningDatabase {

    private const val DB_NAME = "personal_learning.db"
    private const val DB_VERSION = 1

    private const val TABLE_UNIGRAMS = "learned_unigrams"
    private const val TABLE_BIGRAMS = "learned_bigrams"
    private const val TABLE_TRIGRAMS = "learned_trigrams"

    private const val MAX_UNIGRAMS_PER_LANG = 500
    private const val MAX_BIGRAMS_PER_LANG = 400
    private const val MAX_TRIGRAMS_PER_LANG = 300

    private data class WordStat(
        var freq: Int,
        var lastUsedMs: Long,
        var displayWord: String = ""
    )

    private val lock = Any()
    private val unigrams = HashMap<String, MutableMap<String, WordStat>>()
    private val bigrams = HashMap<String, MutableMap<String, MutableMap<String, WordStat>>>()
    private val trigrams = HashMap<String, MutableMap<String, MutableMap<String, WordStat>>>()

    private val dbExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "PersonalLearningDb").apply { isDaemon = true }
    }

    @Volatile
    private var dbHelper: LearningSqliteHelper? = null

    @Volatile
    private var initializedFromDisk = false

    @Volatile
    var learningEnabled: Boolean = true

    fun init(context: Context?) {
        if (context == null) return
        if (initializedFromDisk) return
        synchronized(lock) {
            if (initializedFromDisk) return
            initializedFromDisk = true
            val appCtx = context.applicationContext ?: context
            if (dbHelper == null) {
                dbHelper = runCatching { LearningSqliteHelper(appCtx) }.getOrNull()
            }
        }
        dbExecutor.execute {
            loadFromDisk()
        }
    }

    fun recordLearnedSequence(
        context: Context?,
        languageId: String,
        word: String,
        prevWord: String?,
        prevTwoWords: String?,
        weightBoost: Int = 1,
        isSensitiveContext: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!learningEnabled || isSensitiveContext) return false
        val cleanWord = word.trim()
        if (InputPrivacyGuard.isSensitiveToken(cleanWord)) return false

        if (context != null) init(context)

        val normLang = languageId.lowercase()
        val isLatin = normLang == "en" || normLang == "bn_en"
        val canonicalWord = if (isLatin) cleanWord.lowercase() else cleanWord
        val cleanPrev = prevWord?.trim()?.takeIf {
            it.isNotEmpty() && !InputPrivacyGuard.isSensitiveToken(it)
        }
        val cleanPrevTwo = prevTwoWords?.trim()?.takeIf { phrase ->
            val parts = phrase.split(' ').filter { it.isNotBlank() }
            parts.size == 2 && parts.none { InputPrivacyGuard.isSensitiveToken(it) }
        }

        val canonicalPrev = cleanPrev?.let { if (isLatin) it.lowercase() else it }
        val canonicalPrevTwo = cleanPrevTwo?.let { if (isLatin) it.lowercase() else it }

        var newUniFreq = 0
        var newBiFreq = 0
        var newTriFreq = 0

        synchronized(lock) {
            val langUni = unigrams.getOrPut(normLang) { linkedMapOf() }
            val existingUni = langUni[canonicalWord]
            newUniFreq = (existingUni?.freq ?: 0) + weightBoost
            val preferredDisplay = when {
                existingUni == null -> cleanWord
                cleanWord.firstOrNull()?.isUpperCase() == true -> cleanWord
                existingUni.displayWord.isNotEmpty() -> existingUni.displayWord
                else -> cleanWord
            }
            langUni[canonicalWord] = WordStat(newUniFreq, nowMs, preferredDisplay)
            trimMapIfNeeded(langUni, MAX_UNIGRAMS_PER_LANG)

            if (!canonicalPrev.isNullOrEmpty()) {
                val langBi = bigrams.getOrPut(normLang) { linkedMapOf() }
                val nextMap = langBi.getOrPut(canonicalPrev) { linkedMapOf() }
                val existingBi = nextMap[cleanWord]
                newBiFreq = (existingBi?.freq ?: 0) + weightBoost
                nextMap[cleanWord] = WordStat(newBiFreq, nowMs)
                trimNestedIfNeeded(langBi, MAX_BIGRAMS_PER_LANG)
            }

            if (!canonicalPrevTwo.isNullOrEmpty()) {
                val langTri = trigrams.getOrPut(normLang) { linkedMapOf() }
                val nextMap = langTri.getOrPut(canonicalPrevTwo) { linkedMapOf() }
                val existingTri = nextMap[cleanWord]
                newTriFreq = (existingTri?.freq ?: 0) + weightBoost
                nextMap[cleanWord] = WordStat(newTriFreq, nowMs)
                trimNestedIfNeeded(langTri, MAX_TRIGRAMS_PER_LANG)
            }
        }

        val helper = dbHelper
        if (helper != null) {
            dbExecutor.execute {
                persistToSqlite(
                    helper = helper,
                    lang = normLang,
                    canonicalWord = canonicalWord,
                    displayWord = cleanWord,
                    uniFreq = newUniFreq,
                    canonicalPrev = canonicalPrev,
                    biFreq = newBiFreq,
                    canonicalPrevTwo = canonicalPrevTwo,
                    triFreq = newTriFreq,
                    nowMs = nowMs
                )
            }
        }
        return true
    }

    fun getPersonalSnapshot(
        languageId: String,
        prevWord: String,
        prevTwoWords: String,
        isSensitiveContext: Boolean = false
    ): NgramLanguageModel.PersonalContextSnapshot {
        if (!learningEnabled || isSensitiveContext) {
            return NgramLanguageModel.PersonalContextSnapshot()
        }
        val normLang = languageId.lowercase()
        val isLatin = normLang == "en" || normLang == "bn_en"
        val prevKey = if (isLatin) prevWord.trim().lowercase() else prevWord.trim()
        val twoKey = if (isLatin) prevTwoWords.trim().lowercase() else prevTwoWords.trim()

        synchronized(lock) {
            val uniMap = unigrams[normLang].orEmpty()
            val uniFreqs = HashMap<String, Int>(uniMap.size)
            val recency = HashMap<String, Long>(uniMap.size)
            uniMap.forEach { (w, stat) ->
                uniFreqs[w] = stat.freq
                recency[w] = stat.lastUsedMs
            }

            val biFreqs = HashMap<String, Int>()
            if (prevKey.isNotEmpty()) {
                bigrams[normLang]?.get(prevKey)?.forEach { (nxt, stat) ->
                    biFreqs[nxt] = stat.freq
                    val existingRecency = recency[nxt] ?: 0L
                    if (stat.lastUsedMs > existingRecency) recency[nxt] = stat.lastUsedMs
                }
            }

            val triFreqs = HashMap<String, Int>()
            if (twoKey.isNotEmpty()) {
                trigrams[normLang]?.get(twoKey)?.forEach { (nxt, stat) ->
                    triFreqs[nxt] = stat.freq
                    val existingRecency = recency[nxt] ?: 0L
                    if (stat.lastUsedMs > existingRecency) recency[nxt] = stat.lastUsedMs
                }
            }

            return NgramLanguageModel.PersonalContextSnapshot(
                unigramFreqs = uniFreqs,
                bigramFreqs = biFreqs,
                trigramFreqs = triFreqs,
                recencyMsByWord = recency
            )
        }
    }

    fun getPrefixMatches(
        languageId: String,
        prefix: String,
        isSensitiveContext: Boolean = false,
        limit: Int = 6
    ): List<String> {
        if (!learningEnabled || isSensitiveContext) return emptyList()
        val normLang = languageId.lowercase()
        val isLatin = normLang == "en" || normLang == "bn_en"
        val cleanPrefix = if (isLatin) prefix.trim().lowercase() else prefix.trim()
        if (cleanPrefix.isEmpty()) return emptyList()

        synchronized(lock) {
            return unigrams[normLang].orEmpty()
                .entries
                .asSequence()
                .filter { (w, _) -> w.startsWith(cleanPrefix) }
                .sortedWith(compareByDescending<Map.Entry<String, WordStat>> { it.value.freq }
                    .thenByDescending { it.value.lastUsedMs })
                .take(limit)
                .map { (key, stat) -> stat.displayWord.ifEmpty { key } }
                .toList()
        }
    }

    fun getLearnedWordCount(): Int = synchronized(lock) {
        unigrams.values.sumOf { it.size }
    }

    fun getLearnedContextEntryCount(): Int = synchronized(lock) {
        bigrams.values.sumOf { ctxMap -> ctxMap.values.sumOf { it.size } } +
            trigrams.values.sumOf { ctxMap -> ctxMap.values.sumOf { it.size } }
    }

    fun clearAll(context: Context?) {
        synchronized(lock) {
            unigrams.clear()
            bigrams.clear()
            trigrams.clear()
        }
        val helper = dbHelper ?: context?.let { ctx ->
            runCatching { LearningSqliteHelper(ctx.applicationContext ?: ctx) }.getOrNull()?.also {
                dbHelper = it
            }
        }
        if (helper != null) {
            dbExecutor.execute {
                runCatching {
                    val db = helper.writableDatabase
                    db.delete(TABLE_UNIGRAMS, null, null)
                    db.delete(TABLE_BIGRAMS, null, null)
                    db.delete(TABLE_TRIGRAMS, null, null)
                }
            }
        }
    }

    internal fun resetInMemoryForTesting() {
        synchronized(lock) {
            unigrams.clear()
            bigrams.clear()
            trigrams.clear()
            learningEnabled = true
        }
    }

    private fun loadFromDisk() {
        val helper = dbHelper ?: return
        runCatching {
            val db = helper.readableDatabase
            val loadedUni = HashMap<String, MutableMap<String, WordStat>>()
            db.rawQuery("SELECT lang, word, freq, last_used_ms FROM $TABLE_UNIGRAMS", null).use { c ->
                while (c.moveToNext()) {
                    val lang = c.getString(0)
                    val word = c.getString(1)
                    val freq = c.getInt(2)
                    val ts = c.getLong(3)
                    loadedUni.getOrPut(lang) { linkedMapOf() }[word] = WordStat(freq, ts, word)
                }
            }
            val loadedBi = HashMap<String, MutableMap<String, MutableMap<String, WordStat>>>()
            db.rawQuery("SELECT lang, prev_word, next_word, freq, last_used_ms FROM $TABLE_BIGRAMS", null).use { c ->
                while (c.moveToNext()) {
                    val lang = c.getString(0)
                    val prev = c.getString(1)
                    val next = c.getString(2)
                    val freq = c.getInt(3)
                    val ts = c.getLong(4)
                    loadedBi.getOrPut(lang) { linkedMapOf() }
                        .getOrPut(prev) { linkedMapOf() }[next] = WordStat(freq, ts)
                }
            }
            val loadedTri = HashMap<String, MutableMap<String, MutableMap<String, WordStat>>>()
            db.rawQuery("SELECT lang, prev_two, next_word, freq, last_used_ms FROM $TABLE_TRIGRAMS", null).use { c ->
                while (c.moveToNext()) {
                    val lang = c.getString(0)
                    val prevTwo = c.getString(1)
                    val next = c.getString(2)
                    val freq = c.getInt(3)
                    val ts = c.getLong(4)
                    loadedTri.getOrPut(lang) { linkedMapOf() }
                        .getOrPut(prevTwo) { linkedMapOf() }[next] = WordStat(freq, ts)
                }
            }

            synchronized(lock) {
                loadedUni.forEach { (lang, map) ->
                    val target = unigrams.getOrPut(lang) { linkedMapOf() }
                    map.forEach { (w, st) ->
                        val cur = target[w]
                        if (cur == null || st.freq > cur.freq) target[w] = st
                    }
                }
                loadedBi.forEach { (lang, prevMap) ->
                    val targetLang = bigrams.getOrPut(lang) { linkedMapOf() }
                    prevMap.forEach { (prev, nexts) ->
                        val targetNexts = targetLang.getOrPut(prev) { linkedMapOf() }
                        nexts.forEach { (n, st) ->
                            val cur = targetNexts[n]
                            if (cur == null || st.freq > cur.freq) targetNexts[n] = st
                        }
                    }
                }
                loadedTri.forEach { (lang, twoMap) ->
                    val targetLang = trigrams.getOrPut(lang) { linkedMapOf() }
                    twoMap.forEach { (two, nexts) ->
                        val targetNexts = targetLang.getOrPut(two) { linkedMapOf() }
                        nexts.forEach { (n, st) ->
                            val cur = targetNexts[n]
                            if (cur == null || st.freq > cur.freq) targetNexts[n] = st
                        }
                    }
                }
            }
        }
    }

    private fun persistToSqlite(
        helper: LearningSqliteHelper,
        lang: String,
        canonicalWord: String,
        displayWord: String,
        uniFreq: Int,
        canonicalPrev: String?,
        biFreq: Int,
        canonicalPrevTwo: String?,
        triFreq: Int,
        nowMs: Long
    ) {
        runCatching {
            val db = helper.writableDatabase
            val uniCv = ContentValues().apply {
                put("lang", lang)
                put("word", canonicalWord)
                put("freq", uniFreq)
                put("last_used_ms", nowMs)
            }
            db.insertWithOnConflict(TABLE_UNIGRAMS, null, uniCv, SQLiteDatabase.CONFLICT_REPLACE)

            if (!canonicalPrev.isNullOrEmpty() && biFreq > 0) {
                val biCv = ContentValues().apply {
                    put("lang", lang)
                    put("prev_word", canonicalPrev)
                    put("next_word", displayWord)
                    put("freq", biFreq)
                    put("last_used_ms", nowMs)
                }
                db.insertWithOnConflict(TABLE_BIGRAMS, null, biCv, SQLiteDatabase.CONFLICT_REPLACE)
            }

            if (!canonicalPrevTwo.isNullOrEmpty() && triFreq > 0) {
                val triCv = ContentValues().apply {
                    put("lang", lang)
                    put("prev_two", canonicalPrevTwo)
                    put("next_word", displayWord)
                    put("freq", triFreq)
                    put("last_used_ms", nowMs)
                }
                db.insertWithOnConflict(TABLE_TRIGRAMS, null, triCv, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }

    private fun trimMapIfNeeded(map: MutableMap<String, WordStat>, maxEntries: Int) {
        if (map.size > maxEntries + 40) {
            val keep = map.entries
                .sortedWith(compareByDescending<Map.Entry<String, WordStat>> { it.value.freq }
                    .thenByDescending { it.value.lastUsedMs })
                .take(maxEntries)
            map.clear()
            keep.forEach { map[it.key] = it.value }
        }
    }

    private fun trimNestedIfNeeded(
        map: MutableMap<String, MutableMap<String, WordStat>>,
        maxKeys: Int
    ) {
        if (map.size > maxKeys + 30) {
            val keepKeys = map.entries
                .sortedByDescending { entry -> entry.value.values.sumOf { it.freq } }
                .take(maxKeys)
                .map { it.key }
                .toSet()
            map.keys.retainAll(keepKeys)
        }
    }

    private class LearningSqliteHelper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_UNIGRAMS (
                    lang TEXT NOT NULL,
                    word TEXT NOT NULL,
                    freq INTEGER NOT NULL,
                    last_used_ms INTEGER NOT NULL,
                    PRIMARY KEY (lang, word)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_BIGRAMS (
                    lang TEXT NOT NULL,
                    prev_word TEXT NOT NULL,
                    next_word TEXT NOT NULL,
                    freq INTEGER NOT NULL,
                    last_used_ms INTEGER NOT NULL,
                    PRIMARY KEY (lang, prev_word, next_word)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_TRIGRAMS (
                    lang TEXT NOT NULL,
                    prev_two TEXT NOT NULL,
                    next_word TEXT NOT NULL,
                    freq INTEGER NOT NULL,
                    last_used_ms INTEGER NOT NULL,
                    PRIMARY KEY (lang, prev_two, next_word)
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_UNIGRAMS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_BIGRAMS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_TRIGRAMS")
            onCreate(db)
        }
    }
}
