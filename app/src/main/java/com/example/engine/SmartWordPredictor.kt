package com.example.engine

import android.content.Context

/**
 * Facade preserved for backward compatibility across the IME, Compose Studio playground,
 * and existing unit tests. All prediction, multilingual detection, spell correction,
 * user learning, privacy filtering, and contextual emoji suggestion run through [MultilingualSuggestionEngine].
 */
object SmartWordPredictor {

    data class PredictionResult(
        val suggestions: List<String>,
        val currentTokenLength: Int,
        val stickerPhrase: String,
        val banglaConvertSource: String = "",
        val banglaConvertPreview: String = "",
        val suggestedEmojis: List<String> = emptyList(),
        val detectedLanguage: LanguageDetector.DetectedLanguage = LanguageDetector.DetectedLanguage.ENGLISH,
        val extraSuggestions: List<String> = emptyList(),
        val isSensitiveContext: Boolean = false
    )

    fun init(context: Context) {
        MultilingualSuggestionEngine.init(context)
    }

    fun setPersonalLearningEnabled(enabled: Boolean) {
        MultilingualSuggestionEngine.setPersonalLearningEnabled(enabled)
    }

    fun clearLearnedWords(context: Context?) {
        MultilingualSuggestionEngine.clearLearnedWords(context)
    }

    fun getLearnedWordCount(): Int = MultilingualSuggestionEngine.getLearnedWordCount()

    fun learnFromCompletedInput(
        context: Context?,
        textBeforeCursor: String,
        languageId: String,
        isSensitiveContext: Boolean = false
    ) {
        MultilingualSuggestionEngine.learnFromCompletedInput(
            context = context,
            textBeforeCursor = textBeforeCursor,
            languageId = languageId,
            isSensitiveContext = isSensitiveContext
        )
    }

    fun recordSuggestionAccepted(
        context: Context?,
        textBeforeToken: String,
        acceptedWord: String,
        languageId: String,
        isSensitiveContext: Boolean = false
    ) {
        MultilingualSuggestionEngine.recordSuggestionAccepted(
            context = context,
            textBeforeToken = textBeforeToken,
            acceptedWord = acceptedWord,
            languageId = languageId,
            isSensitiveContext = isSensitiveContext
        )
    }

    fun predict(
        textBeforeCursor: String,
        languageId: String,
        context: Context? = null,
        systemSpellHints: List<String> = emptyList(),
        isSensitiveContext: Boolean = false,
        allowPersonalLearning: Boolean = MultilingualSuggestionEngine.isPersonalLearningEnabled()
    ): PredictionResult {
        val engineResult = MultilingualSuggestionEngine.predict(
            textBeforeCursor = textBeforeCursor,
            languageId = languageId,
            context = context,
            systemSpellHints = systemSpellHints,
            isSensitiveContext = isSensitiveContext,
            allowPersonalLearning = allowPersonalLearning
        )
        return PredictionResult(
            suggestions = engineResult.suggestions,
            currentTokenLength = engineResult.currentTokenLength,
            stickerPhrase = engineResult.stickerPhrase,
            banglaConvertSource = engineResult.banglaConvertSource,
            banglaConvertPreview = engineResult.banglaConvertPreview,
            suggestedEmojis = engineResult.suggestedEmojis,
            detectedLanguage = engineResult.detectedLanguage,
            extraSuggestions = engineResult.extraSuggestions,
            isSensitiveContext = engineResult.isSensitiveContext
        )
    }

    fun suggestContextualEmojis(textBeforeCursor: String): List<String> =
        MultilingualSuggestionEngine.suggestContextualEmojis(textBeforeCursor)

    fun extractStickerPhrase(textBeforeCursor: String): String =
        MultilingualSuggestionEngine.extractStickerPhrase(textBeforeCursor)

    fun applySuggestionAtCursor(
        textBeforeCursor: String,
        textAfterCursor: String,
        suggestion: String,
        replaceTokenLength: Int
    ): Pair<String, String> = MultilingualSuggestionEngine.applySuggestionAtCursor(
        textBeforeCursor = textBeforeCursor,
        textAfterCursor = textAfterCursor,
        suggestion = suggestion,
        replaceTokenLength = replaceTokenLength
    )
}
