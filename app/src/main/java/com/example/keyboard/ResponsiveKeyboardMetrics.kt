package com.example.keyboard

import com.example.model.KeyboardHeightPreset

/**
 * Pure dp-based responsive sizing facade backed by the 3-layer Adaptive Keyboard Height
 * Measurement Engine ([ImeEnvironmentMeasurement], [AdaptiveHeightPolicyEngine], and
 * [LanguageLayoutMeasurementEngine]).
 */
data class ResponsiveKeyboardMetrics(
    val toolbarHeightDp: Int,
    val toolbarInnerMarginVerticalDp: Int,
    val suggestionBarHeightDp: Int,
    val suggestionChipHeightDp: Int,
    val inlineActionBarHeightDp: Int,
    val deckHeightDp: Int,
    val aiHubHeightDp: Int,
    val keyGapYDp: Float,
    val deckPadTopDp: Float,
    val deckPadBottomDp: Float,
    val containerBottomPaddingDp: Int,
    val estimatedKeyHeightDp: Float
) {
    val headerHeightDp: Int
        get() = toolbarHeightDp + suggestionBarHeightDp

    val totalHeightDp: Int
        get() = headerHeightDp + deckHeightDp + containerBottomPaddingDp

    companion object {
        fun calculate(
            screenWidthDp: Float,
            screenHeightDp: Float,
            rowCount: Int,
            heightPreset: KeyboardHeightPreset,
            isNumberPad: Boolean = false,
            languageId: String = "en",
            hasNumberRow: Boolean = false
        ): ResponsiveKeyboardMetrics {
            val env = ImeEnvironmentMeasurement.fromDimensions(
                windowWidthDp = screenWidthDp,
                windowHeightDp = screenHeightDp
            )
            val rows = rowCount.coerceIn(4, 6)
            val layoutSpec = LanguageLayoutSpec(
                languageId = languageId,
                rowCount = rows,
                maxKeysInRow = if (isNumberPad) 5 else if (rows >= 5) 11 else 10,
                hasNumberRow = hasNumberRow,
                hasKarOrMatraBar = !isNumberPad && rows >= 5,
                hasBottomFunctionRow = true,
                isNumberPad = isNumberPad,
                isSymbols = false
            )
            return LanguageLayoutMeasurementEngine.measure(
                env = env,
                layoutSpec = layoutSpec,
                heightPreset = heightPreset
            ).toResponsiveMetrics()
        }
    }
}
