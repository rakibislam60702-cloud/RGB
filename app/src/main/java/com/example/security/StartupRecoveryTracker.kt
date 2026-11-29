package com.example.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks non-fatal startup component fallbacks so the app recovers cleanly with safe defaults
 * instead of force-closing, while strictly sanitizing any technical or backend details before
 * surfacing a concise notice in the UI.
 */
object StartupRecoveryTracker {

    private const val DEFAULT_SAFE_MESSAGE =
        "Some settings were restored to safe defaults so the keyboard can start smoothly."

    private val FORBIDDEN_BACKEND_TOKENS = listOf(
        "firebase",
        "firebaseio",
        "firebaseapp",
        "rakib-ai-keyboard",
        "rtdb",
        "/devices",
        "/admin_config",
        "/pending_payments",
        "http://",
        "https://"
    )

    private val URL_REGEX = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    private val INTERNAL_PATH_REGEX = Regex("/(devices|admin_config|pending_payments)(/\\S*)?", RegexOption.IGNORE_CASE)

    private val _recoveryMessage = MutableStateFlow<String?>(null)
    val recoveryMessage: StateFlow<String?> = _recoveryMessage.asStateFlow()

    fun sanitizeStartupMessage(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return DEFAULT_SAFE_MESSAGE

        val lower = trimmed.lowercase()
        if (FORBIDDEN_BACKEND_TOKENS.any { lower.contains(it) } ||
            lower.contains("exception") ||
            lower.contains("stacktrace") ||
            lower.contains("com.google.") ||
            lower.contains("java.lang.")
        ) {
            return DEFAULT_SAFE_MESSAGE
        }

        val cleaned = trimmed
            .replace(URL_REGEX, "")
            .replace(INTERNAL_PATH_REGEX, "")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (cleaned.isEmpty()) return DEFAULT_SAFE_MESSAGE
        return if (cleaned.length > 160) cleaned.take(157).trimEnd() + "..." else cleaned
    }

    fun recordRecovery(component: String, userFriendlyReason: String? = null) {
        val safeComponent = sanitizeStartupMessage(component)
        val safeReason = sanitizeStartupMessage(userFriendlyReason)
        val combined = if (safeComponent == DEFAULT_SAFE_MESSAGE) {
            safeReason
        } else {
            "$safeComponent: $safeReason"
        }
        _recoveryMessage.value = sanitizeStartupMessage(combined)
    }

    fun dismiss() {
        _recoveryMessage.value = null
    }

    fun clear() {
        _recoveryMessage.value = null
    }
}
