package com.example.engine

import java.util.Locale

/**
 * শক্তিশালী রোমানাইজড বাংলা -> বাংলা কনভার্টার, ভয়েস/টাইপিং বানান সংশোধক ও গ্রামার নরমালাইজার।
 *
 * Used strictly in Bengali (`bn`) mode and Bengali voice recognition (`bn-BD` / `bn-IN`),
 * leaving one-way Banglish (`bn_en`) Romanized English output untouched.
 */
object PowerfulBanglaEngine {

    // সাধারণ ভুল বানান ও প্রচলিত শব্দের নির্ভুল ম্যাপ (যাতে কোনো অক্ষর/কার ভুল না হয়)
    private val exactWordMap: Map<String, String> = mapOf(
        "ami" to "আমি",
        "tumi" to "তুমি",
        "apni" to "আপনি",
        "tmi" to "তুমি",
        "amra" to "আমরা",
        "tomra" to "তোমরা",
        "tader" to "তাদের",
        "oder" to "ওদের",
        "amar" to "আমার",
        "tomar" to "তোমার",
        "apnar" to "আপনার",
        "kemon" to "কেমন",
        "kmn" to "কেমন",
        "koto" to "কতো",
        "kothay" to "কোথায়",
        "kotha" to "কথা",
        "kokhon" to "কখন",
        "keno" to "কেন",
        "ki" to "কি",
        "kii" to "কী",
        "kintu" to "কিন্তু",
        "korcho" to "করছো",
        "korchi" to "করছি",
        "korechi" to "করেছি",
        "korbo" to "করবো",
        "korte" to "করতে",
        "kor" to "কর",
        "koro" to "করো",
        "korun" to "করুন",
        "aso" to "আসো",
        "aschi" to "আসছি",
        "asbo" to "আসবো",
        "asche" to "আসছে",
        "acho" to "আছো",
        "achi" to "আছি",
        "achen" to "আছেন",
        "ache" to "আছে",
        "acche" to "আচ্ছে",
        "accha" to "আচ্ছা",
        "jabo" to "যাবো",
        "jacchi" to "যাচ্ছি",
        "jay" to "যায়",
        "jodi" to "যদি",
        "jekhane" to "যেখানে",
        "jokhon" to "যখন",
        "valo" to "ভালো",
        "bhalo" to "ভালো",
        "valobashi" to "ভালোবাসি",
        "bhalobashi" to "ভালোবাসি",
        "valobasha" to "ভালোবাসা",
        "bhalobasha" to "ভালোবাসা",
        "khabar" to "খাবার",
        "kheyecho" to "খেয়েছো",
        "kheyechi" to "খেয়েছি",
        "khaw" to "খাও",
        "khabo" to "খাবো",
        "pani" to "পানি",
        "jol" to "জল",
        "cha" to "চা",
        "bari" to "বাড়ি",
        "basha" to "বাসা",
        "ghor" to "ঘর",
        "ghume" to "ঘুমে",
        "ghum" to "ঘুম",
        "ekhon" to "এখন",
        "ektu" to "একটু",
        "ekta" to "একটা",
        "eta" to "এটা",
        "ota" to "ওটা",
        "seita" to "সেইটা",
        "taka" to "টাকা",
        "poisa" to "পয়সা",
        "shomoy" to "সময়",
        "somoy" to "সময়",
        "din" to "দিন",
        "rat" to "রাত",
        "raat" to "রাত",
        "shokal" to "সকাল",
        "sokal" to "সকাল",
        "bikal" to "বিকাল",
        "sondha" to "সন্ধ্যা",
        "aj" to "আজ",
        "ajke" to "আজকে",
        "kal" to "কাল",
        "kalke" to "কালকে",
        "porshu" to "পরশু",
        "dhonnobad" to "ধন্যবাদ",
        "shukriya" to "শুকরিয়া",
        "maaf" to "মাফ",
        "sorry" to "সরি",
        "bhai" to "ভাই",
        "vai" to "ভাই",
        "apu" to "আপু",
        "didi" to "দিদি",
        "dada" to "দাদা",
        "ma" to "মা",
        "maa" to "মা",
        "baba" to "বাবা",
        "bon" to "বোন",
        "bondhu" to "বন্ধু",
        "friends" to "বন্ধুরা",
        "bangla" to "বাংলা",
        "bangladesh" to "বাংলাদেশ",
        "bangali" to "বাঙালি",
        "desh" to "দেশ",
        "dhaka" to "ঢাকা",
        "chattogram" to "চট্টগ্রাম",
        "sylhet" to "সিলেট",
        "kolkata" to "কলকাতা",
        "assalamu" to "আসসালামু",
        "alaikum" to "আলাইকুম",
        "salam" to "সালাম",
        "khoda" to "খোদা",
        "hafez" to "হাফেজ",
        "inshallah" to "ইনশাআল্লাহ",
        "mashallah" to "মাশাআল্লাহ",
        "alhamdulillah" to "আলহামদুলিল্লাহ",
        "subhanallah" to "সুবহানাল্লাহ",
        "allah" to "আল্লাহ",
        "namaj" to "নামাজ",
        "roza" to "রোজা",
        "eid" to "ঈদ",
        "mobarak" to "মোবারক",
        "shuvo" to "শুভ",
        "shubho" to "শুভ",
        "jonmodin" to "জন্মদিন",
        "biye" to "বিয়ে",
        "khushi" to "খুশি",
        "anondo" to "আনন্দ",
        "kosto" to "কষ্ট",
        "dukkho" to "দুঃখ",
        "byatha" to "ব্যথা",
        "rag" to "রাগ",
        "bhoy" to "ভয়",
        "ashchorjo" to "আশ্চর্য",
        "sundor" to "সুন্দর",
        "shundor" to "সুন্দর",
        "baje" to "বাজে",
        "kharap" to "খারাপ",
        "thik" to "ঠিক",
        "thikai" to "ঠিকই",
        "hobe" to "হবে",
        "hocche" to "হচ্ছে",
        "hoyeche" to "হয়েছে",
        "hoy" to "হয়",
        "holo" to "হলো",
        "na" to "না",
        "nai" to "নাই",
        "nei" to "নেই",
        "ha" to "হ্যাঁ",
        "hae" to "হ্যাঁ",
        "hyan" to "হ্যাঁ",
        "ji" to "জি",
        "ok" to "ওকে",
        "okay" to "ওকে",
        "please" to "প্লিজ",
        "plz" to "প্লিজ",
        "help" to "হেল্প",
        "sahajjo" to "সাহায্য",
        "kaj" to "কাজ",
        "kaaj" to "কাজ",
        "office" to "অফিস",
        "school" to "স্কুল",
        "college" to "কলেজ",
        "university" to "ইউনিভার্সিটি",
        "porikkha" to "পরীক্ষা",
        "pora" to "পড়া",
        "lekhapora" to "লেখাপড়া",
        "lekha" to "লেখা",
        "boi" to "বই",
        "khata" to "খাতা",
        "kolom" to "কলম",
        "mobile" to "মোবাইল",
        "phone" to "ফোন",
        "kibord" to "কিবোর্ড",
        "keyboard" to "কিবোর্ড",
        "message" to "মেসেজ",
        "sms" to "এসএমএস",
        "call" to "কল",
        "photo" to "ফটো",
        "chobi" to "ছবি",
        "video" to "ভিডিও",
        "gaan" to "গান",
        "golpo" to "গল্প",
        "kobita" to "কবিতা",
        "bristi" to "বৃষ্টি",
        "brishti" to "বৃষ্টি",
        "rod" to "রোদ",
        "akash" to "আকাশ",
        "chad" to "চাঁদ",
        "tara" to "তারা",
        "ful" to "ফুল",
        "phul" to "ফুল",
        "gach" to "গাছ",
        "nodi" to "নদী",
        "pahar" to "পাহাড়",
        "somudro" to "সমুদ্র",
        "rakib" to "রাকিব",
        "official" to "অফিশিয়াল",
        "ai" to "এআই"
    )

    // ভয়েস টাইপিং এবং সাধারণ বাংলা লেখার ভুল বানান ও বিরামচিহ্ন সংশোধনের নিয়ম
    private val banglaCorrections: List<Pair<Regex, String>> = listOf(
        Regex("\\s+") to " ",
        Regex("([।,?!])(?=[^\\s।,?!\"')\\]])") to "$1 ",
        Regex("\\s+([।,?!])") to "$1",
        Regex("কি বোর্ড|কিবোট") to "কিবোর্ড",
        Regex("বাংংলা") to "বাংলা",
        Regex("অফিসিয়াল") to "অফিশিয়াল",
        Regex("(?<![\\u0980-\\u09FF])(?:ভাল|ভালোই)(?![\\u0980-\\u09FF])") to "ভালো",
        Regex("(?<![\\u0980-\\u09FF])হয়না(?![\\u0980-\\u09FF])") to "হয় না",
        Regex("(?<![\\u0980-\\u09FF])পারিনা(?![\\u0980-\\u09FF])") to "পারি না",
        Regex("(?<![\\u0980-\\u09FF])জানিনা(?![\\u0980-\\u09FF])") to "জানি না",
        Regex("(?<![\\u0980-\\u09FF])করিনা(?![\\u0980-\\u09FF])") to "করি না",
        Regex("(?<![\\u0980-\\u09FF])খাবোনা(?![\\u0980-\\u09FF])") to "খাবো না",
        Regex("(?<![\\u0980-\\u09FF])যাবোনা(?![\\u0980-\\u09FF])") to "যাবো না",
        Regex("(?<![\\u0980-\\u09FF])আসবোনা(?![\\u0980-\\u09FF])") to "আসবো না",
        Regex("(?<![\\u0980-\\u09FF])বলোনা(?![\\u0980-\\u09FF])") to "বলো না",
        Regex("(?<![\\u0980-\\u09FF])করোনা(?![\\u0980-\\u09FF])") to "করো না",
        Regex("(?<![\\u0980-\\u09FF])ঠিকআছে(?![\\u0980-\\u09FF])") to "ঠিক আছে",
        Regex("(?<![\\u0980-\\u09FF])কেমনআছো(?![\\u0980-\\u09FF])") to "কেমন আছো",
        Regex("(?<![\\u0980-\\u09FF])হয়েগেছে(?![\\u0980-\\u09FF])") to "হয়ে গেছে",
        Regex("(?<![\\u0980-\\u09FF])চলেগেছে(?![\\u0980-\\u09FF])") to "চলে গেছে",
        Regex("(?<![\\u0980-\\u09FF])ইনসাআল্লাহ|ইনশাল্লাহ(?![\\u0980-\\u09FF])") to "ইনশাআল্লাহ",
        Regex("(?<![\\u0980-\\u09FF])আসসালামুআলাইকুম(?![\\u0980-\\u09FF])") to "আসসালামু আলাইকুম"
    )

    private val phoneticMultiCharConsonants: List<Pair<String, String>> = listOf(
        "ksh" to "ক্ষ",
        "kkh" to "ক্ষ",
        "chh" to "ছ",
        "cch" to "চ্ছ",
        "ng" to "ং",
        "sh" to "শ",
        "kh" to "খ",
        "gh" to "ঘ",
        "ch" to "চ",
        "jh" to "ঝ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "rh" to "ঢ়",
        "nd" to "ন্দ",
        "nt" to "ন্ত",
        "st" to "স্ত",
        "kk" to "ক্ক",
        "tt" to "ত্ত",
        "dd" to "দ্দ",
        "nn" to "ন্ন",
        "mm" to "ম্ম",
        "ll" to "ল্ল",
        "ss" to "স্স"
    )

    private val phoneticSingleCharConsonants: Map<Char, String> = mapOf(
        'k' to "ক",
        'g' to "গ",
        'c' to "চ",
        'j' to "জ",
        't' to "ত",
        'd' to "দ",
        'n' to "ন",
        'p' to "প",
        'f' to "ফ",
        'b' to "ব",
        'v' to "ভ",
        'm' to "ম",
        'y' to "য়",
        'r' to "র",
        'l' to "ল",
        's' to "স",
        'h' to "হ",
        'w' to "ও",
        'z' to "জ",
        'q' to "ক",
        'x' to "ক্স"
    )

    private val vowelTokens: List<Triple<String, String, String>> = listOf(
        // token -> (independent vowel, post-consonant matra)
        Triple("oi", "ঐ", "ৈ"),
        Triple("ou", "ঔ", "ৌ"),
        Triple("ee", "ঈ", "ী"),
        Triple("oo", "ঊ", "ূ"),
        Triple("aa", "আ", "া"),
        Triple("a", "আ", "া"),
        Triple("i", "ই", "ি"),
        Triple("u", "উ", "ু"),
        Triple("e", "এ", "ে"),
        Triple("o", "ও", "ো")
    )

    private val bengaliDigits: Map<Char, Char> = mapOf(
        '0' to '০',
        '1' to '১',
        '2' to '২',
        '3' to '৩',
        '4' to '৪',
        '5' to '৫',
        '6' to '৬',
        '7' to '৭',
        '8' to '৮',
        '9' to '৯'
    )

    private val commonBanglaQuickStarters: List<String> = listOf(
        "আমি", "তুমি", "কেমন আছো?", "ভালো আছি", "হ্যাঁ", "ধন্যবাদ"
    )

    /**
     * Converts Romanized Bengali (words, sentences, digits, and periods) into clean Bengali Unicode.
     */
    fun romanizedToBangla(input: String): String {
        if (input.isBlank()) return ""
        val tokenRegex = Regex("[A-Za-z]+|[0-9]+|\\.|[^A-Za-z0-9.]+")
        val sb = StringBuilder(input.length * 2)
        val matches = tokenRegex.findAll(input).toList()

        for ((idx, match) in matches.withIndex()) {
            val token = match.value
            val prevToken = matches.getOrNull(idx - 1)?.value
            val nextToken = matches.getOrNull(idx + 1)?.value

            when {
                token == "." -> {
                    val isDecimal = prevToken?.all { it.isDigit() } == true &&
                        nextToken?.all { it.isDigit() } == true
                    sb.append(if (isDecimal) '.' else '।')
                }
                token.all { it.isDigit() } -> {
                    token.forEach { ch -> sb.append(bengaliDigits[ch] ?: ch) }
                }
                token.all { it in 'A'..'Z' || it in 'a'..'z' } -> {
                    sb.append(convertRomanizedWord(token))
                }
                else -> sb.append(token)
            }
        }

        return normalizeBanglaGrammarAndSpelling(sb.toString())
    }

    /**
     * Normalizes Bengali spelling mistakes, merged negative verbs, stray spaces, and punctuation spacing.
     */
    fun normalizeBanglaGrammarAndSpelling(input: String): String {
        if (input.isBlank()) return input.trim()
        var result = input.trim()
        for ((pattern, replacement) in banglaCorrections) {
            result = pattern.replace(result, replacement)
        }
        return result.trim()
    }

    /**
     * Builds smart Bengali suggestions for either Romanized prefixes (e.g., "ami", "val")
     * or Bengali prefixes / full words.
     */
    fun buildBanglaSuggestions(query: String, maxSuggestions: Int = 6): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return commonBanglaQuickStarters.take(maxSuggestions)

        val lastWord = trimmed.substringAfterLast(' ').trim()
        if (lastWord.isEmpty()) return commonBanglaQuickStarters.take(maxSuggestions)

        val isLatin = lastWord.any { it in 'A'..'Z' || it in 'a'..'z' }
        val results = linkedSetOf<String>()

        if (isLatin) {
            val lower = lastWord.lowercase(Locale.ROOT)
            exactWordMap[lower]?.let { results.add(it) }

            exactWordMap.entries
                .asSequence()
                .filter { (key, _) -> key.startsWith(lower) && key != lower }
                .sortedWith(compareBy<Map.Entry<String, String>> { it.key.length }.thenBy { it.key })
                .map { it.value }
                .forEach { results.add(it) }

            val phonetic = convertRomanizedWord(lower)
            if (phonetic.isNotBlank()) {
                results.add(phonetic)
            }
        } else {
            val normalized = normalizeBanglaGrammarAndSpelling(lastWord)
            if (normalized.isNotBlank() && normalized != lastWord) {
                results.add(normalized)
            }
            exactWordMap.values
                .asSequence()
                .filter { it.startsWith(lastWord) && it != lastWord }
                .distinct()
                .forEach { results.add(it) }
        }

        return results.take(maxSuggestions)
    }

    private fun convertRomanizedWord(rawWord: String): String {
        val lower = rawWord.lowercase(Locale.ROOT)
        exactWordMap[lower]?.let { return it }

        val out = StringBuilder(lower.length * 2)
        var i = 0
        var lastWasConsonant = false

        while (i < lower.length) {
            val remaining = lower.substring(i)

            val multiConsonant = phoneticMultiCharConsonants.firstOrNull { (roman, _) ->
                remaining.startsWith(roman)
            }
            if (multiConsonant != null) {
                out.append(multiConsonant.second)
                i += multiConsonant.first.length
                lastWasConsonant = multiConsonant.first != "ng"
                continue
            }

            val vowel = vowelTokens.firstOrNull { (roman, _, _) ->
                remaining.startsWith(roman)
            }
            if (vowel != null) {
                out.append(if (lastWasConsonant) vowel.third else vowel.second)
                i += vowel.first.length
                lastWasConsonant = false
                continue
            }

            val singleConsonant = phoneticSingleCharConsonants[lower[i]]
            if (singleConsonant != null) {
                out.append(singleConsonant)
                i++
                lastWasConsonant = true
                continue
            }

            out.append(lower[i])
            i++
            lastWasConsonant = false
        }

        return out.toString()
    }
}
