package com.example.keyboard

import com.example.engine.CalculatorKeypadLayout
import com.example.model.DynamicKeyboardLayout
import com.example.model.KeyboardHeightPreset
import com.example.model.LanguageCatalog
import kotlin.math.roundToInt

/**
 * Layer C input descriptor extracted directly from the active language layout & mode
 * rather than guessing from language names alone.
 */
data class LanguageLayoutSpec(
    val languageId: String,
    val rowCount: Int,
    val maxKeysInRow: Int,
    val hasNumberRow: Boolean,
    val hasKarOrMatraBar: Boolean,
    val hasBottomFunctionRow: Boolean,
    val isNumberPad: Boolean,
    val isSymbols: Boolean
) {
    val isCompactFourRowAlpha: Boolean
        get() = !isNumberPad && rowCount <= 4

    val isDenseFivePlusRowAlpha: Boolean
        get() = !isNumberPad && rowCount >= 5

    companion object {
        fun from(
            languageId: String,
            dynamicLayout: DynamicKeyboardLayout?,
            showNumberRow: Boolean = false,
            isNumberPad: Boolean = false,
            isSymbols: Boolean = false
        ): LanguageLayoutSpec {
            if (isNumberPad) {
                val rows = CalculatorKeypadLayout.buildRows(languageId)
                return LanguageLayoutSpec(
                    languageId = languageId,
                    rowCount = rows.size.coerceIn(4, 6),
                    maxKeysInRow = rows.maxOfOrNull { it.size } ?: 5,
                    hasNumberRow = false,
                    hasKarOrMatraBar = false,
                    hasBottomFunctionRow = true,
                    isNumberPad = true,
                    isSymbols = false
                )
            }
            if (isSymbols) {
                return LanguageLayoutSpec(
                    languageId = languageId,
                    rowCount = 4,
                    maxKeysInRow = 10,
                    hasNumberRow = true,
                    hasKarOrMatraBar = false,
                    hasBottomFunctionRow = true,
                    isNumberPad = false,
                    isSymbols = true
                )
            }

            val baseRows: List<List<String>>? = dynamicLayout?.rows
            val baseRowCount = baseRows?.size ?: when (languageId) {
                "bn", "hi", LanguageCatalog.BANGLISH_ID -> 5
                else -> 4
            }
            val effectiveRows = (baseRowCount + if (showNumberRow) 1 else 0).coerceIn(4, 6)
            val maxCols = baseRows?.maxOfOrNull { it.size } ?: when (languageId) {
                "bn", "hi", "ar", LanguageCatalog.BANGLISH_ID -> 11
                else -> 10
            }
            return LanguageLayoutSpec(
                languageId = languageId,
                rowCount = effectiveRows,
                maxKeysInRow = maxCols,
                hasNumberRow = showNumberRow,
                hasKarOrMatraBar = dynamicLayout?.karBar?.isNotEmpty() == true,
                hasBottomFunctionRow = true,
                isNumberPad = false,
                isSymbols = false
            )
        }
    }
}

/**
 * Final immutable measurements produced by combining Layer A (Environment),
 * Layer B (Adaptive Policy), and Layer C (Language Layout Spec).
 */
data class AdaptiveKeyboardLayoutMetrics(
    val environment: ImeEnvironmentSnapshot,
    val policy: AdaptiveHeightPolicy,
    val layoutSpec: LanguageLayoutSpec,
    val toolbarHeightDp: Int,
    val toolbarInnerMarginVerticalDp: Int,
    val suggestionBarHeightDp: Int,
    val suggestionChipHeightDp: Int,
    val inlineActionBarHeightDp: Int,
    val deckHeightDp: Int,
    val aiHubHeightDp: Int,
    val keyGapXDp: Float,
    val keyGapYDp: Float,
    val deckPadTopDp: Float,
    val deckPadBottomDp: Float,
    val containerBottomPaddingDp: Int,
    val desiredContainerBottomPaddingPx: Int,
    val desiredContainerLeftPaddingPx: Int,
    val desiredContainerRightPaddingPx: Int,
    val estimatedKeyHeightDp: Float
) {
    val headerHeightDp: Int
        get() = toolbarHeightDp + suggestionBarHeightDp

    val totalHeightDp: Int
        get() = headerHeightDp + deckHeightDp + containerBottomPaddingDp

    /**
     * Deduplication fingerprint covering all visual dimensions & container insets.
     */
    val layoutFingerprint: Int
        get() {
            var res = toolbarHeightDp
            res = 31 * res + toolbarInnerMarginVerticalDp
            res = 31 * res + suggestionChipHeightDp
            res = 31 * res + inlineActionBarHeightDp
            res = 31 * res + deckHeightDp
            res = 31 * res + aiHubHeightDp
            res = 31 * res + (keyGapXDp * 10f).roundToInt()
            res = 31 * res + (keyGapYDp * 10f).roundToInt()
            res = 31 * res + (deckPadTopDp * 10f).roundToInt()
            res = 31 * res + (deckPadBottomDp * 10f).roundToInt()
            res = 31 * res + desiredContainerBottomPaddingPx
            res = 31 * res + desiredContainerLeftPaddingPx
            res = 31 * res + desiredContainerRightPaddingPx
            res = 31 * res + if (layoutSpec.hasNumberRow) 1 else 0
            res = 31 * res + layoutSpec.rowCount
            return res
        }

    fun toResponsiveMetrics(): ResponsiveKeyboardMetrics = ResponsiveKeyboardMetrics(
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

/**
 * Layer C — Language Layout Measurement Engine.
 *
 * Measures each language's natural deck height from its actual row count, key gaps,
 * number-row/number-pad presence, and touch ergonomics under Layer B's adaptive policy.
 * Different languages naturally receive proportional row-aware heights rather than
 * forcing every language into one fixed pixel height.
 */
object LanguageLayoutMeasurementEngine {

    fun measure(
        env: ImeEnvironmentSnapshot,
        layoutSpec: LanguageLayoutSpec,
        heightPreset: KeyboardHeightPreset,
        policy: AdaptiveHeightPolicy = AdaptiveHeightPolicyEngine.computePolicy(env, heightPreset)
    ): AdaptiveKeyboardLayoutMetrics {
        val rows = layoutSpec.rowCount.coerceIn(4, 6)
        val isLandscape = env.isLandscape
        val isNumberPad = layoutSpec.isNumberPad
        val isFivePlusRows = !isNumberPad && rows >= 5

        val keyGapXDp = when {
            isNumberPad -> 5.2f
            layoutSpec.maxKeysInRow >= 11 || isFivePlusRows -> 3.2f
            else -> 4.4f
        }
        val keyGapYDp = when {
            isLandscape && isFivePlusRows -> 3.0f
            isLandscape -> 4.0f
            isNumberPad -> 6.0f
            rows >= 6 -> 4.0f
            isFivePlusRows -> 4.5f
            else -> 6.0f
        }
        val deckPadTopDp = if (isFivePlusRows || isLandscape) 2.0f else 2.5f
        val deckPadBottomDp = if (isFivePlusRows || isLandscape) 2.0f else 2.5f

        val totalVerticalPaddingAndGapsDp =
            deckPadTopDp + deckPadBottomDp + keyGapYDp * (rows - 1)

        val desiredDeckDp = if (isLandscape) {
            val baseLandscapeFraction = when {
                rows >= 6 -> 0.40f
                isFivePlusRows -> 0.37f
                else -> 0.34f
            }
            val targetRowBasedDeck = env.availableHeightDp * baseLandscapeFraction * policy.presetFactor
            val baseMinDeck = when {
                rows >= 6 -> 144f
                isFivePlusRows -> 136f
                else -> 118f
            }
            val maxDeck = (policy.maxImeTotalHeightDp - policy.chromeHeightDp).coerceAtLeast(112f)
            val minDeck = minOf(baseMinDeck, maxDeck)
            targetRowBasedDeck.coerceIn(minDeck, maxDeck)
        } else {
            // Compute row height naturally per layout structure instead of forcing one height for all languages
            val perRowTargetDp = when {
                isNumberPad -> 49.5f * policy.widthScaleFactor * policy.presetFactor
                rows >= 6 -> 41.5f * policy.widthScaleFactor * policy.presetFactor
                isFivePlusRows -> 47.0f * policy.widthScaleFactor * policy.presetFactor
                else -> policy.basePortraitRowHeightDp
            }.coerceIn(policy.minComfortableRowHeightDp, policy.maxComfortableRowHeightDp)

            val rawDeck = (perRowTargetDp * rows) + totalVerticalPaddingAndGapsDp
            val baseMinDeck = when {
                rows >= 6 -> 196f
                isFivePlusRows -> 186f
                else -> 164f
            }
            val maxDeck = (policy.maxImeTotalHeightDp - policy.chromeHeightDp).coerceAtLeast(128f)
            val minDeck = minOf(baseMinDeck, maxDeck)
            rawDeck.coerceIn(minDeck, maxDeck)
        }

        val deckHeightDp = desiredDeckDp.roundToInt()
        val aiHubHeightDp = maxOf(deckHeightDp, policy.aiHubMinHeightDp)
        val estimatedKeyHeightDp =
            ((deckHeightDp - totalVerticalPaddingAndGapsDp) / rows).coerceAtLeast(20f)

        return AdaptiveKeyboardLayoutMetrics(
            environment = env,
            policy = policy,
            layoutSpec = layoutSpec,
            toolbarHeightDp = policy.toolbarHeightDp,
            toolbarInnerMarginVerticalDp = policy.toolbarInnerMarginVerticalDp,
            suggestionBarHeightDp = policy.suggestionBarHeightDp,
            suggestionChipHeightDp = policy.suggestionChipHeightDp,
            inlineActionBarHeightDp = policy.inlineActionBarHeightDp,
            deckHeightDp = deckHeightDp,
            aiHubHeightDp = aiHubHeightDp,
            keyGapXDp = keyGapXDp,
            keyGapYDp = keyGapYDp,
            deckPadTopDp = deckPadTopDp,
            deckPadBottomDp = deckPadBottomDp,
            containerBottomPaddingDp = policy.baseContainerBottomPaddingDp,
            desiredContainerBottomPaddingPx = policy.desiredContainerBottomPaddingPx,
            desiredContainerLeftPaddingPx = policy.desiredContainerLeftPaddingPx,
            desiredContainerRightPaddingPx = policy.desiredContainerRightPaddingPx,
            estimatedKeyHeightDp = estimatedKeyHeightDp
        )
    }
}
