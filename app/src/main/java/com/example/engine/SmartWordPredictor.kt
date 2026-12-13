package com.example.engine

import android.content.Context

/**
 * Facade preserved for backward compatibility across the IME, Compose Studio playground,
 * and existing unit tests. All prediction, multilingual detection, spell correction,
 * user learning, and contextual emoji suggestion now run through [MultilingualSuggestionEngine].
 */
object SmartWordPredictor {

    data class PredictionResult(
        val suggestions: List<String>,
        val currentTokenLength: Int,
        val stickerPhrase: String,
        val banglaConvertSource: String = "",
        val banglaConvertPreview: String = "",
        val suggestedEmojis: List<String> = emptyList(),
        val detectedLanguage: LanguageDetector.DetectedLanguage = LanguageDetector.DetectedLanguage.ENGLISH
    )

    fun init(context: Context) {
        MultilingualSuggestionEngine.init(context)
    }

    fun learnFromCompletedInput(context: Context, textBeforeCursor: String, languageId: String) {
        MultilingualSuggestionEngine.learnFromCompletedInput(context, textBeforeCursor, languageId)
    }

    fun recordSuggestionAccepted(
        context: Context?,
        textBeforeToken: String,
        acceptedWord: String,
        languageId: String
    ) {
        MultilingualSuggestionEngine.recordSuggestionAccepted(
            context = context,
            textBeforeToken = textBeforeToken,
            acceptedWord = acceptedWord,
            languageId = languageId
        )
    }

    fun predict(
        textBeforeCursor: String,
        languageId: String,
        context: Context? = null,
        systemSpellHints: List<String> = emptyList()
    ): PredictionResult {
        val engineResult = MultilingualSuggestionEngine.predict(
            textBeforeCursor = textBeforeCursor,
            languageId = languageId,
            context = context,
            systemSpellHints = systemSpellHints
        )
        return PredictionResult(
            suggestions = engineResult.suggestions,
            currentTokenLength = engineResult.currentTokenLength,
            stickerPhrase = engineResult.stickerPhrase,
            banglaConvertSource = engineResult.banglaConvertSource,
            banglaConvertPreview = engineResult.banglaConvertPreview,
            suggestedEmojis = engineResult.suggestedEmojis,
            detectedLanguage = engineResult.detectedLanguage
        )
    }

    fun suggestContextualEmojis(textBeforeCursor: String): List<String> =
        MultilingualSuggestionEngine.suggestContextualEmojis(textBeforeCursor)

    fun extractStickerPhrase(textBeforeCursor: String): String =
        MultilingualSuggestionEngine.extractStickerPhrase(textBeforeCursor)
}
