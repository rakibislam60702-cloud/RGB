package com.example.engine

/**
 * Pure-Kotlin layout & styling specification for the Calculator-Style Number & Math Symbol
 * keypad mode so digits (0-9), basic math operators (+, -, *, /, %, =, .), and layout
 * switchers (ABC, !?#) share exact alignment across the keyboard view and unit tests.
 */
object CalculatorKeypadLayout {

    const val KEY_TO_NUMPAD = "NUM_PAD"
    const val KEY_TO_ALPHA = "NUM_ALPHA"
    const val KEY_TO_SYMBOLS = "NUM_SYM"
    const val KEY_LEGACY_NUM_SPACE = "NUM_SPACE"

    private val mathOperatorSet = setOf("+", "-", "*", "/", "%", "=")

    fun buildRows(activeLanguageId: String): List<List<String>> {
        val useBengaliDigits = activeLanguageId == "bn"
        val d1 = if (useBengaliDigits) "১" else "1"
        val d2 = if (useBengaliDigits) "২" else "2"
        val d3 = if (useBengaliDigits) "৩" else "3"
        val d4 = if (useBengaliDigits) "৪" else "4"
        val d5 = if (useBengaliDigits) "৫" else "5"
        val d6 = if (useBengaliDigits) "৬" else "6"
        val d7 = if (useBengaliDigits) "৭" else "7"
        val d8 = if (useBengaliDigits) "৮" else "8"
        val d9 = if (useBengaliDigits) "৯" else "9"
        val d0 = if (useBengaliDigits) "০" else "0"

        return listOf(
            listOf("+", d7, d8, d9, "%"),
            listOf("-", d4, d5, d6, "="),
            listOf("*", d1, d2, d3, "DEL"),
            listOf("/", KEY_TO_ALPHA, KEY_TO_SYMBOLS, d0, ".", "ENTER")
        )
    }

    fun isDigitKey(key: String): Boolean {
        if (key.length != 1) return false
        val ch = key[0]
        return ch in '0'..'9' || ch in '০'..'৯'
    }

    fun isMathOperatorKey(key: String): Boolean = key in mathOperatorSet

    fun keyWeight(key: String): Float {
        return when (key) {
            "+", "-", "*", "/" -> 0.90f
            "%", "=", "DEL", "ENTER" -> 1.05f
            KEY_TO_ALPHA -> 0.98f
            KEY_TO_SYMBOLS -> 0.88f
            "0", "০" -> 1.32f
            "." -> 0.87f
            else -> if (isDigitKey(key)) 1.35f else 1.0f
        }
    }

    fun longPressPair(key: String): Pair<String, String>? {
        return when (key) {
            "." -> "," to ","
            "0", "০" -> "␣" to " "
            else -> null
        }
    }
}
