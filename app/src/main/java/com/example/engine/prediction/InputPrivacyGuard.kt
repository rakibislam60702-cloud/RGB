package com.example.engine.prediction

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Enforces strict privacy rules for on-device personal learning and prediction:
 * - Never learns from or surfaces personal predictions inside password, PIN, OTP,
 *   payment/numeric, or `IME_FLAG_NO_PERSONALIZED_LEARNING` (incognito) fields.
 * - Filters out sensitive tokens (OTPs, PINs, card numbers, emails, URLs, secret-like tokens)
 *   before any word is recorded into SQLite.
 */
object InputPrivacyGuard {

    // Matches EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING (API 26+) safely on minSdk 24+
    const val FLAG_NO_PERSONALIZED_LEARNING = 0x1000000

    data class FieldPrivacyPolicy(
        val isPasswordField: Boolean = false,
        val isNoPersonalizedLearning: Boolean = false,
        val isNumericOrPhoneField: Boolean = false,
        val isEmailOrUriField: Boolean = false
    ) {
        val blockPersonalLearningWrite: Boolean
            get() = isPasswordField || isNoPersonalizedLearning || isNumericOrPhoneField || isEmailOrUriField

        val blockPersonalLearningRead: Boolean
            get() = isPasswordField || isNoPersonalizedLearning || isNumericOrPhoneField

        val isSensitiveContext: Boolean
            get() = blockPersonalLearningWrite || blockPersonalLearningRead
    }

    fun evaluateEditorInfo(info: EditorInfo?): FieldPrivacyPolicy {
        if (info == null) return FieldPrivacyPolicy()
        return evaluateFlags(info.inputType, info.imeOptions)
    }

    fun evaluateFlags(inputType: Int, imeOptions: Int): FieldPrivacyPolicy {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val noPersonalized = (imeOptions and FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isPassword = when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val isNumericOrPhone = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME

        val isEmailOrUri = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )

        return FieldPrivacyPolicy(
            isPasswordField = isPassword,
            isNoPersonalizedLearning = noPersonalized,
            isNumericOrPhoneField = isNumericOrPhone,
            isEmailOrUriField = isEmailOrUri
        )
    }

    fun isSensitiveToken(rawToken: String): Boolean {
        val token = rawToken.trim()
        if (token.length < 2 || token.length > 28) return true

        // Email address
        if (token.contains('@') && token.contains('.')) return true

        // URLs / web domains / file paths
        val lower = token.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("www.") || lower.startsWith("ftp://")
        ) {
            return true
        }
        if (lower.contains("://") || URL_DOMAIN_REGEX.containsMatchIn(lower)) return true

        // Digits: PINs, OTPs (4-8 digits), credit/debit cards (13-19 digits), phone numbers
        val digitCount = token.count { it.isDigit() }
        if (digitCount == token.length) return true // Pure number
        if (digitCount >= 4) return true // OTP / PIN / phone / card fragment / strong password

        val compactDigits = token.replace("-", "").replace(" ", "")
        if (compactDigits.length in 13..19 && compactDigits.all { it.isDigit() }) {
            return true
        }

        // Password-like tokens mixing symbols + letters/digits (allow standard apostrophe contractions like I'm/don't)
        val hasDisallowedSecretSymbol = token.any { ch ->
            ch in SECRET_SYMBOL_CHARS
        }
        if (hasDisallowedSecretSymbol) return true

        return false
    }

    private val SECRET_SYMBOL_CHARS = charArrayOf(
        '#', '$', '%', '^', '&', '*', '=', '+', '/', '\\', '|', '~', '`', '<', '>'
    )

    private val URL_DOMAIN_REGEX = Regex(
        "^[a-z0-9.-]+\\.(com|org|net|edu|gov|io|co|in|bd|xyz|app|dev|me|info)(/.*)?$"
    )
}
