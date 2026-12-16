package com.example.engine.prediction

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32

/**
 * Compact versioned binary asset format (`PRK1`) and pure-Kotlin JSON parser
 * for offline dictionaries, N-gram language models, and Bengali phonetic rules.
 */
object OfflineModelFormat {

    const val MAGIC = "PRK1"
    const val SUPPORTED_VERSION = 1

    const val KIND_DICTIONARY = 1
    const val KIND_UNIGRAM = 2
    const val KIND_BIGRAM = 3
    const val KIND_TRIGRAM = 4
    const val KIND_ROMANIZED_DICT = 5
    const val KIND_ROMANIZED_MODEL = 6

    data class Prk1Entry(
        val key: String,
        val value: String,
        val score: Int
    )

    data class Prk1Model(
        val version: Int,
        val kind: Int,
        val crc32: Long,
        val entries: List<Prk1Entry>
    )

    data class VowelRule(
        val roman: String,
        val independent: String,
        val matra: String
    )

    data class PhoneticRules(
        val version: Int = 1,
        val multiConsonants: List<Pair<String, String>> = emptyList(),
        val singleConsonants: Map<Char, String> = emptyMap(),
        val vowels: List<VowelRule> = emptyList(),
        val variationNormalizations: List<Pair<String, String>> = emptyList(),
        val variationGroups: Map<String, List<String>> = emptyMap(),
        val bengaliDigits: Map<Char, Char> = emptyMap(),
        val ambiguousEnglishCandidates: Set<String> = emptySet()
    )

    fun decodePrk1(bytes: ByteArray, expectedKind: Int? = null): Prk1Model {
        require(bytes.size >= 16) { "PRK1 asset too short: ${bytes.size} bytes" }
        val magic = String(bytes, 0, 4, StandardCharsets.US_ASCII)
        require(magic == MAGIC) { "Invalid PRK1 magic header: $magic" }

        val headerDis = DataInputStream(ByteArrayInputStream(bytes, 4, 8))
        val version = headerDis.readUnsignedShort()
        require(version == SUPPORTED_VERSION) { "Unsupported PRK1 version: $version" }
        val kind = headerDis.readUnsignedShort()
        if (expectedKind != null) {
            require(kind == expectedKind) { "Unexpected PRK1 kind: expected=$expectedKind actual=$kind" }
        }
        val expectedCrc = headerDis.readInt().toLong() and 0xFFFFFFFFL

        val payloadLen = bytes.size - 12
        val crc = CRC32().apply { update(bytes, 12, payloadLen) }.value
        require(crc == expectedCrc) {
            "PRK1 CRC32 mismatch: expected=$expectedCrc actual=$crc"
        }

        val payloadDis = DataInputStream(ByteArrayInputStream(bytes, 12, payloadLen))
        val count = payloadDis.readInt()
        require(count in 0..500_000) { "Invalid PRK1 entry count: $count" }

        val entries = ArrayList<Prk1Entry>(count)
        repeat(count) {
            val keyLen = payloadDis.readUnsignedShort()
            val keyBytes = ByteArray(keyLen)
            payloadDis.readFully(keyBytes)
            val valLen = payloadDis.readUnsignedShort()
            val valBytes = ByteArray(valLen)
            payloadDis.readFully(valBytes)
            val score = payloadDis.readInt()
            entries.add(
                Prk1Entry(
                    key = String(keyBytes, StandardCharsets.UTF_8),
                    value = String(valBytes, StandardCharsets.UTF_8),
                    score = score
                )
            )
        }
        return Prk1Model(version = version, kind = kind, crc32 = expectedCrc, entries = entries)
    }

    fun parsePhoneticRulesJson(jsonText: String): PhoneticRules {
        val root = PureJsonParser(jsonText).parseValue() as? Map<*, *>
            ?: throw IllegalArgumentException("Phonetic rules root must be a JSON object")

        val version = (root["version"] as? Number)?.toInt() ?: 1

        val multiConsonants = (root["multiConsonants"] as? List<*>)
            .orEmpty()
            .mapNotNull { item ->
                val pair = item as? List<*> ?: return@mapNotNull null
                val k = pair.getOrNull(0)?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val v = pair.getOrNull(1)?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                k to v
            }

        val singleConsonants = (root["singleConsonants"] as? Map<*, *>)
            .orEmpty()
            .entries
            .mapNotNull { (k, v) ->
                val ch = k?.toString()?.firstOrNull() ?: return@mapNotNull null
                val bn = v?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                ch to bn
            }
            .toMap()

        val vowels = (root["vowels"] as? List<*>)
            .orEmpty()
            .mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val roman = obj["roman"]?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val ind = obj["independent"]?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val matra = obj["matra"]?.toString()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                VowelRule(roman = roman, independent = ind, matra = matra)
            }

        val variationNormalizations = (root["variationNormalizations"] as? List<*>)
            .orEmpty()
            .mapNotNull { item ->
                val pair = item as? List<*> ?: return@mapNotNull null
                val from = pair.getOrNull(0)?.toString() ?: return@mapNotNull null
                val to = pair.getOrNull(1)?.toString() ?: return@mapNotNull null
                from to to
            }

        val variationGroups = (root["variationGroups"] as? Map<*, *>)
            .orEmpty()
            .entries
            .mapNotNull { (k, v) ->
                val key = k?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val values = (v as? List<*>)?.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
                    ?: return@mapNotNull null
                key to values
            }
            .toMap()

        val bengaliDigits = (root["bengaliDigits"] as? Map<*, *>)
            .orEmpty()
            .entries
            .mapNotNull { (k, v) ->
                val from = k?.toString()?.firstOrNull() ?: return@mapNotNull null
                val to = v?.toString()?.firstOrNull() ?: return@mapNotNull null
                from to to
            }
            .toMap()

        val ambiguousEnglish = (root["ambiguousEnglishCandidates"] as? List<*>)
            .orEmpty()
            .mapNotNull { it?.toString()?.lowercase()?.takeIf { s -> s.isNotBlank() } }
            .toSet()

        return PhoneticRules(
            version = version,
            multiConsonants = multiConsonants,
            singleConsonants = singleConsonants,
            vowels = vowels,
            variationNormalizations = variationNormalizations,
            variationGroups = variationGroups,
            bengaliDigits = bengaliDigits,
            ambiguousEnglishCandidates = ambiguousEnglish
        )
    }

    /**
     * Minimal dependency-free recursive-descent JSON parser that works identically on Android
     * and in pure JVM JUnit tests without Android framework JSONObject stubs.
     */
    private class PureJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                } else {
                    throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
            throw IllegalArgumentException("Unterminated JSON object")
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                } else {
                    throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
            throw IllegalArgumentException("Unterminated JSON array")
        }

        private fun parseString(): String {
            require(pos < src.length && src[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= src.length) { "Invalid unicode escape" }
                                val code = src.substring(pos, pos + 4).toInt(16)
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? {
            if (src.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw IllegalArgumentException("Invalid null at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isDouble = false
            if (pos < src.length && src[pos] == '.') {
                isDouble = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isDouble) token.toDouble() else token.toLong()
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
