package com.example.engine.prediction

import android.content.Context
import com.example.engine.MultilingualDictionaries
import java.io.File

/**
 * Loads compiled binary dictionaries (`dictionaries/<lang>_words.bin`), N-gram language models
 * (`language_models/<lang>_*.bin`), and phonetic rules (`transliteration/bn_phonetic_rules.json`).
 *
 * Features:
 * - Zero network / API dependency (100% offline).
 * - CRC32 integrity validation on every `.bin` model asset.
 * - Safe automatic fallback to built-in [MultilingualDictionaries] if an asset is missing
 *   or corrupted on disk.
 * - Dual path resolution: Android [android.content.res.AssetManager] in production +
 *   filesystem lookup (`app/src/main/assets` / `src/main/assets`) for pure JVM unit tests.
 */
object OfflineModelLoader {

    data class LanguageBundle(
        val languageId: String,
        val trie: PrefixTrie,
        val model: NgramLanguageModel,
        val loadedFromAssets: Boolean,
        val dictionaryCount: Int,
        val bigramCount: Int,
        val trigramCount: Int
    )

    data class RomanizedBundle(
        val romanToBangla: Map<String, String>,
        val romanWeights: Map<String, Int>,
        val romanTrie: PrefixTrie,
        val contextNextBangla: Map<String, List<Pair<String, Int>>>,
        val phoneticRules: OfflineModelFormat.PhoneticRules,
        val loadedFromAssets: Boolean,
        val normalizedRomanKeys: Map<String, String> = emptyMap()
    )

    data class ModelLoadReport(
        val loadedAssetFiles: Set<String>,
        val fallbackFiles: Set<String>
    )

    private val lock = Any()
    private val languageBundles = HashMap<String, LanguageBundle>()

    @Volatile
    private var cachedRomanizedBundle: RomanizedBundle? = null

    private val loadedAssetFiles = linkedSetOf<String>()
    private val fallbackFiles = linkedSetOf<String>()

    fun preloadAll(context: Context?) {
        getLanguageBundle("en", context)
        getLanguageBundle("bn", context)
        getLanguageBundle("hi", context)
        getLanguageBundle("ar", context)
        getLanguageBundle("ur", context)
        getRomanizedBundle(context)
    }

    fun getLanguageBundle(languageId: String, context: Context?): LanguageBundle {
        val norm = when (languageId.lowercase()) {
            "bn" -> "bn"
            "hi" -> "hi"
            "ar" -> "ar"
            "ur" -> "ur"
            else -> "en"
        }
        synchronized(lock) {
            languageBundles[norm]?.let { return it }
            val loaded = loadLanguageBundleInternal(norm, context)
            languageBundles[norm] = loaded
            return loaded
        }
    }

    fun getRomanizedBundle(context: Context?): RomanizedBundle {
        cachedRomanizedBundle?.let { return it }
        synchronized(lock) {
            cachedRomanizedBundle?.let { return it }
            val loaded = loadRomanizedBundleInternal(context)
            cachedRomanizedBundle = loaded
            return loaded
        }
    }

    fun peekLanguageBundle(languageId: String): LanguageBundle? {
        val norm = when (languageId.lowercase()) {
            "bn" -> "bn"
            "hi" -> "hi"
            "ar" -> "ar"
            "ur" -> "ur"
            else -> "en"
        }
        return synchronized(lock) { languageBundles[norm] }
    }

    fun peekRomanizedBundle(): RomanizedBundle? = cachedRomanizedBundle

    fun getLoadReport(): ModelLoadReport = synchronized(lock) {
        ModelLoadReport(
            loadedAssetFiles = loadedAssetFiles.toSet(),
            fallbackFiles = fallbackFiles.toSet()
        )
    }

    internal fun resetForTesting() {
        synchronized(lock) {
            languageBundles.clear()
            cachedRomanizedBundle = null
            loadedAssetFiles.clear()
            fallbackFiles.clear()
        }
    }

    /**
     * Exposed for CRC32 corruption recovery testing: attempts to decode [bytes] and falls back
     * seamlessly to [fallbackEntries] if CRC/header validation fails.
     */
    internal fun decodePrk1OrFallback(
        assetName: String,
        bytes: ByteArray?,
        expectedKind: Int,
        fallbackEntries: () -> List<OfflineModelFormat.Prk1Entry>
    ): Pair<List<OfflineModelFormat.Prk1Entry>, Boolean> {
        if (bytes != null) {
            val decoded = runCatching {
                OfflineModelFormat.decodePrk1(bytes, expectedKind).entries
            }.getOrNull()
            if (decoded != null && decoded.isNotEmpty()) {
                synchronized(lock) { loadedAssetFiles.add(assetName) }
                return decoded to true
            }
        }
        synchronized(lock) { fallbackFiles.add(assetName) }
        return fallbackEntries() to false
    }

    private fun loadLanguageBundleInternal(lang: String, context: Context?): LanguageBundle {
        val caseInsensitive = lang == "en"
        val dictAsset = "dictionaries/${lang}_words.bin"
        val uniAsset = "language_models/${lang}_unigram.bin"
        val biAsset = "language_models/${lang}_bigram.bin"
        val triAsset = "language_models/${lang}_trigram.bin"

        val builtInDictEntries: () -> List<OfflineModelFormat.Prk1Entry> = {
            val list = when (lang) {
                "bn" -> MultilingualDictionaries.bengaliDictionary
                "hi" -> MultilingualDictionaries.hindiDictionary
                "ar" -> MultilingualDictionaries.arabicDictionary
                "ur" -> MultilingualDictionaries.urduDictionary
                else -> MultilingualDictionaries.englishDictionary
            }
            list.mapIndexed { idx, w -> OfflineModelFormat.Prk1Entry(w, "", 100_000 - idx * 40) }
        }
        val builtInBigramEntries: () -> List<OfflineModelFormat.Prk1Entry> = {
            val map = when (lang) {
                "bn" -> MultilingualDictionaries.bengaliBigrams
                "hi" -> MultilingualDictionaries.hindiBigrams
                "ar" -> MultilingualDictionaries.arabicBigrams
                "ur" -> MultilingualDictionaries.urduBigrams
                else -> MultilingualDictionaries.englishBigrams
            }
            flattenStaticNgrams(map)
        }
        val builtInTrigramEntries: () -> List<OfflineModelFormat.Prk1Entry> = {
            val map = when (lang) {
                "bn" -> MultilingualDictionaries.bengaliTrigrams
                "hi" -> MultilingualDictionaries.hindiTrigrams
                "ar" -> MultilingualDictionaries.arabicTrigrams
                "ur" -> MultilingualDictionaries.urduTrigrams
                else -> MultilingualDictionaries.englishTrigrams
            }
            flattenStaticNgrams(map)
        }

        val dictBytes = readAssetBytes(context, dictAsset)
        val useBuiltInInMemoryOnly = lang in setOf("ar", "ur") && dictBytes == null

        val (dictEntries, dictFromAsset) = if (useBuiltInInMemoryOnly) {
            builtInDictEntries() to false
        } else {
            decodePrk1OrFallback(
                assetName = dictAsset,
                bytes = dictBytes,
                expectedKind = OfflineModelFormat.KIND_DICTIONARY,
                fallbackEntries = builtInDictEntries
            )
        }

        val (uniEntries, uniFromAsset) = if (useBuiltInInMemoryOnly) {
            dictEntries to false
        } else {
            decodePrk1OrFallback(
                assetName = uniAsset,
                bytes = readAssetBytes(context, uniAsset),
                expectedKind = OfflineModelFormat.KIND_UNIGRAM
            ) {
                dictEntries
            }
        }

        val (biEntries, _) = if (useBuiltInInMemoryOnly) {
            builtInBigramEntries() to false
        } else {
            decodePrk1OrFallback(
                assetName = biAsset,
                bytes = readAssetBytes(context, biAsset),
                expectedKind = OfflineModelFormat.KIND_BIGRAM,
                fallbackEntries = builtInBigramEntries
            )
        }

        val (triEntries, _) = if (useBuiltInInMemoryOnly) {
            builtInTrigramEntries() to false
        } else {
            decodePrk1OrFallback(
                assetName = triAsset,
                bytes = readAssetBytes(context, triAsset),
                expectedKind = OfflineModelFormat.KIND_TRIGRAM,
                fallbackEntries = builtInTrigramEntries
            )
        }

        val trie = PrefixTrie(caseInsensitive = caseInsensitive)
        dictEntries.forEach { entry ->
            trie.insert(entry.key, entry.score)
        }

        val unigramMap = HashMap<String, Int>(uniEntries.size * 2)
        uniEntries.forEach { entry ->
            val key = if (caseInsensitive) entry.key.lowercase() else entry.key
            val prev = unigramMap[key] ?: 0
            if (entry.score > prev) unigramMap[key] = entry.score
        }

        val bigramMap = groupNgramEntries(biEntries, caseInsensitive)
        val trigramMap = groupNgramEntries(triEntries, caseInsensitive)

        val starters = when (lang) {
            "bn" -> MultilingualDictionaries.bengaliStarters
            "hi" -> MultilingualDictionaries.hindiStarters
            "ar" -> MultilingualDictionaries.arabicStarters
            "ur" -> MultilingualDictionaries.urduStarters
            else -> MultilingualDictionaries.englishStarters
        }

        val model = NgramLanguageModel(
            languageId = lang,
            caseInsensitiveKeys = caseInsensitive,
            unigrams = unigramMap,
            bigrams = bigramMap,
            trigrams = trigramMap,
            starters = starters
        )

        return LanguageBundle(
            languageId = lang,
            trie = trie,
            model = model,
            loadedFromAssets = dictFromAsset && uniFromAsset,
            dictionaryCount = trie.size,
            bigramCount = biEntries.size,
            trigramCount = triEntries.size
        )
    }

    private fun loadRomanizedBundleInternal(context: Context?): RomanizedBundle {
        val dictAsset = "dictionaries/bn_romanized.bin"
        val modelAsset = "language_models/bn_romanized_model.bin"
        val rulesAsset = "transliteration/bn_phonetic_rules.json"

        val (dictEntries, dictOk) = decodePrk1OrFallback(
            assetName = dictAsset,
            bytes = readAssetBytes(context, dictAsset),
            expectedKind = OfflineModelFormat.KIND_ROMANIZED_DICT
        ) {
            MultilingualDictionaries.romanBengaliToBangla.entries.mapIndexed { idx, (k, v) ->
                OfflineModelFormat.Prk1Entry(k, v, 100_000 - idx * 40)
            }
        }

        val (modelEntries, modelOk) = decodePrk1OrFallback(
            assetName = modelAsset,
            bytes = readAssetBytes(context, modelAsset),
            expectedKind = OfflineModelFormat.KIND_ROMANIZED_MODEL
        ) {
            buildList {
                MultilingualDictionaries.romanBengaliBigrams.forEach { (ctx, nexts) ->
                    nexts.forEachIndexed { idx, nxt ->
                        add(OfflineModelFormat.Prk1Entry(ctx, nxt, 120_000 - idx * 5_000))
                    }
                }
                MultilingualDictionaries.romanBengaliTrigrams.forEach { (ctx, nexts) ->
                    nexts.forEachIndexed { idx, nxt ->
                        add(OfflineModelFormat.Prk1Entry(ctx, nxt, 130_000 - idx * 5_000))
                    }
                }
            }
        }

        val rulesJson = readAssetBytes(context, rulesAsset)?.toString(Charsets.UTF_8)
        val phoneticRules = if (rulesJson != null) {
            runCatching {
                OfflineModelFormat.parsePhoneticRulesJson(rulesJson).also {
                    synchronized(lock) { loadedAssetFiles.add(rulesAsset) }
                }
            }.getOrElse {
                synchronized(lock) { fallbackFiles.add(rulesAsset) }
                OfflineModelFormat.PhoneticRules()
            }
        } else {
            synchronized(lock) { fallbackFiles.add(rulesAsset) }
            OfflineModelFormat.PhoneticRules()
        }

        val romanToBangla = LinkedHashMap<String, String>(dictEntries.size * 2)
        val romanWeights = HashMap<String, Int>(dictEntries.size * 2)
        val romanTrie = PrefixTrie(caseInsensitive = true)

        dictEntries.sortedByDescending { it.score }.forEach { entry ->
            val key = entry.key.trim().lowercase()
            val target = entry.value.trim()
            if (key.isNotEmpty() && target.isNotEmpty()) {
                if (!romanToBangla.containsKey(key) || entry.score > (romanWeights[key] ?: 0)) {
                    romanToBangla[key] = target
                    romanWeights[key] = entry.score
                }
                romanTrie.insert(key, entry.score)
            }
        }

        val contextNextBangla = HashMap<String, MutableList<Pair<String, Int>>>()
        modelEntries.forEach { entry ->
            val ctx = entry.key.trim().lowercase()
            val target = entry.value.trim()
            if (ctx.isNotEmpty() && target.isNotEmpty()) {
                contextNextBangla.getOrPut(ctx) { mutableListOf() }.add(target to entry.score)
            }
        }
        contextNextBangla.values.forEach { list -> list.sortByDescending { it.second } }

        val normalizedRomanKeys = HashMap<String, String>(romanToBangla.size * 2)
        romanToBangla.keys.forEach { rk ->
            var cur = rk
            if (phoneticRules.variationNormalizations.isNotEmpty()) {
                for ((from, to) in phoneticRules.variationNormalizations) {
                    cur = cur.replace(from, to)
                }
            }
            normalizedRomanKeys[rk] = cur
        }

        return RomanizedBundle(
            romanToBangla = romanToBangla,
            romanWeights = romanWeights,
            romanTrie = romanTrie,
            contextNextBangla = contextNextBangla,
            phoneticRules = phoneticRules,
            loadedFromAssets = dictOk && modelOk,
            normalizedRomanKeys = normalizedRomanKeys
        )
    }

    private fun flattenStaticNgrams(map: Map<String, List<String>>): List<OfflineModelFormat.Prk1Entry> {
        val out = mutableListOf<OfflineModelFormat.Prk1Entry>()
        map.forEach { (ctx, nexts) ->
            nexts.forEachIndexed { idx, nxt ->
                out.add(OfflineModelFormat.Prk1Entry("$ctx\t$nxt", "", 110_000 - idx * 5_000))
            }
        }
        return out
    }

    private fun groupNgramEntries(
        entries: List<OfflineModelFormat.Prk1Entry>,
        caseInsensitive: Boolean
    ): Map<String, List<Pair<String, Int>>> {
        val map = HashMap<String, MutableList<Pair<String, Int>>>()
        entries.forEach { entry ->
            val tabIdx = entry.key.lastIndexOf('\t')
            if (tabIdx > 0 && tabIdx < entry.key.length - 1) {
                val rawCtx = entry.key.substring(0, tabIdx)
                val ctx = if (caseInsensitive) rawCtx.lowercase() else rawCtx
                val nxt = entry.key.substring(tabIdx + 1)
                if (nxt.isNotBlank()) {
                    map.getOrPut(ctx) { mutableListOf() }.add(nxt to entry.score)
                }
            }
        }
        map.values.forEach { list -> list.sortByDescending { it.second } }
        return map
    }

    internal fun readAssetBytes(context: Context?, relativePath: String): ByteArray? {
        if (context != null) {
            runCatching {
                context.assets.open(relativePath).use { return it.readBytes() }
            }
        }
        // Pure JVM unit-test / Gradle classpath fallback reading the actual compiled asset files
        val candidateDirs = listOf(
            "app/src/main/assets",
            "src/main/assets",
            "../app/src/main/assets"
        )
        for (dir in candidateDirs) {
            val file = File(dir, relativePath)
            if (file.isFile && file.canRead()) {
                return runCatching { file.readBytes() }.getOrNull()
            }
        }
        return null
    }
}
