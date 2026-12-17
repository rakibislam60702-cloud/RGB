package com.example.keyboard

import com.example.model.KeyboardHeightPreset
import kotlin.math.roundToInt

/**
 * Pure dp-based responsive sizing calculator shared across the IME service,
 * native canvas keyboard deck, and in-app Studio playground.
 *
 * Proportions follow a compact Gboard-like silhouette based on available display
 * dimensions in density-independent pixels (dp) rather than fixed device pixels.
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
        private const val REFERENCE_PORTRAIT_WIDTH_DP = 411f

        fun calculate(
            screenWidthDp: Float,
            screenHeightDp: Float,
            rowCount: Int,
            heightPreset: KeyboardHeightPreset,
            isNumberPad: Boolean = false
        ): ResponsiveKeyboardMetrics {
            val safeWidthDp = screenWidthDp.coerceAtLeast(280f)
            val safeHeightDp = screenHeightDp.coerceAtLeast(240f)
            val rows = rowCount.coerceIn(4, 6)
            val isFivePlusRows = !isNumberPad && rows >= 5
            val isLandscape = safeWidthDp > safeHeightDp * 1.05f

            val presetFactor = when (heightPreset) {
                KeyboardHeightPreset.COMPACT -> 0.91f
                KeyboardHeightPreset.STANDARD -> 1.00f
                KeyboardHeightPreset.TALL -> 1.11f
            }

            val toolbarHeightDp = when {
                isLandscape -> 36
                safeWidthDp < 350f -> 40
                else -> 42
            }
            val toolbarInnerMarginVerticalDp = if (isLandscape) 1 else 2

            val suggestionBarHeightDp = when {
                isLandscape -> 28
                safeWidthDp < 350f -> 30
                else -> 32
            }
            val suggestionChipHeightDp = when {
                isLandscape -> 24
                safeWidthDp < 350f -> 25
                else -> 26
            }
            val inlineActionBarHeightDp = if (isLandscape) 32 else 36
            val containerBottomPaddingDp = 2

            val keyGapYDp = when {
                isLandscape && isFivePlusRows -> 3.0f
                isLandscape -> 4.0f
                isNumberPad -> 5.0f
                isFivePlusRows -> 4.0f
                else -> 5.5f
            }
            val deckPadTopDp = if (isFivePlusRows || isLandscape) 2.0f else 2.5f
            val deckPadBottomDp = if (isFivePlusRows || isLandscape) 2.0f else 2.5f

            val chromeHeightDp = toolbarHeightDp + suggestionBarHeightDp + containerBottomPaddingDp

            val rawDeckDp = if (isLandscape) {
                val baseLandscapeFraction = if (isFivePlusRows) 0.37f else 0.34f
                val targetDeck = safeHeightDp * baseLandscapeFraction * presetFactor
                val minDeck = if (isFivePlusRows) 136f else 118f
                val maxDeck = (safeHeightDp * 0.54f - chromeHeightDp).coerceAtLeast(minDeck)
                targetDeck.coerceIn(minDeck, maxDeck)
            } else {
                val widthScale = (safeWidthDp / REFERENCE_PORTRAIT_WIDTH_DP).coerceIn(0.86f, 1.12f)
                val basePortraitDeck = when {
                    isNumberPad -> 204f
                    rows >= 6 -> 260f
                    isFivePlusRows -> 238f
                    else -> 204f
                }
                val scaledDeck = basePortraitDeck * widthScale * presetFactor
                val maxTotalHeightDp = safeHeightDp * 0.42f
                val minDeck = if (isFivePlusRows) 180f else 158f
                val maxDeck = (maxTotalHeightDp - chromeHeightDp).coerceAtLeast(minDeck)
                scaledDeck.coerceIn(minDeck, maxDeck)
            }

            val deckHeightDp = rawDeckDp.roundToInt()
            val aiHubHeightDp = if (isLandscape) {
                maxOf(deckHeightDp, 150)
            } else {
                maxOf(deckHeightDp, 236)
            }

            val totalGapsY = keyGapYDp * (rows - 1)
            val estimatedKeyHeightDp = ((deckHeightDp - deckPadTopDp - deckPadBottomDp - totalGapsY) / rows)
                .coerceAtLeast(20f)

            return ResponsiveKeyboardMetrics(
                toolbarHeightDp = toolbarHeightDp,
                toolbarInnerMarginVerticalDp = toolbarInnerMarginVerticalDp,
                suggestionBarHeightDp = suggestionBarHeightDp,
                suggestionChipHeightDp = suggestionChipHeightDp,
                inlineActionBarHeightDp = inlineActionBarHeightDp,
                deckHeightDp = deckHeightDp,
                aiHubHeightDp = aiHubHeightDp,
                keyGapYDp = keyGapYDp,
                deckPadTopDp = deckPadTopDp,
                deckPadBottomDp = deckPadBottomDp,
                containerBottomPaddingDp = containerBottomPaddingDp,
                estimatedKeyHeightDp = estimatedKeyHeightDp
            )
        }
    }
}
