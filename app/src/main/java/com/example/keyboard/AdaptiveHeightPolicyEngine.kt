package com.example.keyboard

import com.example.model.KeyboardHeightPreset
import kotlin.math.roundToInt

/**
 * Optional extension hook for verified OEM/platform edge-case overrides without hardcoding
 * a static list of phone models into the core engine.
 */
fun interface AdaptiveHeightCompatibilityOverride {
    fun adjustPolicy(
        env: ImeEnvironmentSnapshot,
        basePolicy: AdaptiveHeightPolicy
    ): AdaptiveHeightPolicy?
}

/**
 * Layer B — Zara Adaptive Height Policy.
 *
 * Holds device-agnostic proportional sizing rules computed from the live IME environment,
 * orientation, tablet/split-screen posture, and user [KeyboardHeightPreset].
 */
data class AdaptiveHeightPolicy(
    val toolbarHeightDp: Int,
    val toolbarInnerMarginVerticalDp: Int,
    val suggestionBarHeightDp: Int,
    val suggestionChipHeightDp: Int,
    val inlineActionBarHeightDp: Int,
    val baseContainerBottomPaddingDp: Int,
    val desiredContainerBottomPaddingPx: Int,
    val desiredContainerLeftPaddingPx: Int,
    val desiredContainerRightPaddingPx: Int,
    val presetFactor: Float,
    val widthScaleFactor: Float,
    val basePortraitRowHeightDp: Float,
    val maxImeTotalHeightDp: Float,
    val minComfortableRowHeightDp: Float,
    val maxComfortableRowHeightDp: Float,
    val aiHubMinHeightDp: Int
) {
    val chromeHeightDp: Int
        get() = toolbarHeightDp + suggestionBarHeightDp + baseContainerBottomPaddingDp
}

object AdaptiveHeightPolicyEngine {
    private const val REFERENCE_PORTRAIT_WIDTH_DP = 411f

    @Volatile
    var compatibilityOverride: AdaptiveHeightCompatibilityOverride? = null

    fun computePolicy(
        env: ImeEnvironmentSnapshot,
        heightPreset: KeyboardHeightPreset
    ): AdaptiveHeightPolicy {
        val safeW = env.availableWidthDp
        val safeH = env.availableHeightDp
        val isLandscape = env.isLandscape
        val isTablet = env.isTabletClass
        val isConstrained = env.isInMultiWindowOrConstrained

        val presetFactor = when (heightPreset) {
            KeyboardHeightPreset.COMPACT -> 0.91f
            KeyboardHeightPreset.STANDARD -> 1.00f
            KeyboardHeightPreset.TALL -> 1.11f
        }

        // Subtle bounded accessibility adjustment for large system font scales so legends remain legible
        val fontBoostFactor = when {
            env.fontScale <= 1.05f -> 1.00f
            else -> (1f + (env.fontScale - 1.05f) * 0.14f).coerceIn(1.00f, 1.06f)
        }

        val toolbarHeightDp = when {
            isLandscape -> if (safeH < 360f) 36 else 38
            safeW < 350f -> 44
            isTablet -> 48
            else -> 46
        }
        val toolbarInnerMarginVerticalDp = if (isLandscape) 1 else 2

        // Merged single-row Gboard-style toolbar keeps suggestionBarHeightDp = 0
        val suggestionBarHeightDp = 0
        val suggestionChipHeightDp = when {
            isLandscape -> 24
            safeW < 350f -> 26
            else -> 28
        }
        val inlineActionBarHeightDp = if (isLandscape) 32 else 36

        // Never double-count bottom WindowInsets with extra base padding:
        // when no/tiny system bottom inset is present, reserve 2dp breathing room;
        // when a full gesture pill / 3-button navbar inset is present, use exact inset without stacking.
        val baseBottomGapDp = 2
        val baseBottomGapPx = (baseBottomGapDp * env.safeDensity).roundToInt()
        val desiredBottomPx = if (env.effectiveBottomInsetPx > 0) {
            maxOf(baseBottomGapPx, env.effectiveBottomInsetPx)
        } else {
            baseBottomGapPx
        }
        // Only count the non-inset breathing room inside content metrics; system nav insets are external
        val containerBottomPaddingDp = if (env.effectiveBottomInsetPx >= baseBottomGapPx) 0 else baseBottomGapDp

        val widthScaleFactor = when {
            isTablet -> 1.08f
            else -> (safeW / REFERENCE_PORTRAIT_WIDTH_DP).coerceIn(0.86f, 1.12f)
        }

        // Maximum share of usable viewport height that the IME may occupy so editor remains usable
        val maxHeightShare = when {
            isLandscape && isConstrained -> 0.56f
            isLandscape -> 0.54f
            isConstrained -> 0.48f
            isTablet -> 0.34f
            else -> 0.42f
        }
        val maxImeTotalHeightDp = (safeH * maxHeightShare).coerceAtLeast(156f)

        val basePortraitRowHeightDp = (50.5f * widthScaleFactor * presetFactor * fontBoostFactor)
            .coerceIn(36f, 64f)

        val minComfortableRowHeightDp = when {
            isLandscape -> 27f
            safeH < 660f -> 30f
            else -> 34f
        }
        val maxComfortableRowHeightDp = when {
            isLandscape -> 48f
            isTablet -> 62f
            else -> 64f
        }

        val aiHubMinHeightDp = when {
            isLandscape -> 150
            isTablet -> 256
            else -> 240
        }

        val basePolicy = AdaptiveHeightPolicy(
            toolbarHeightDp = toolbarHeightDp,
            toolbarInnerMarginVerticalDp = toolbarInnerMarginVerticalDp,
            suggestionBarHeightDp = suggestionBarHeightDp,
            suggestionChipHeightDp = suggestionChipHeightDp,
            inlineActionBarHeightDp = inlineActionBarHeightDp,
            baseContainerBottomPaddingDp = if (containerBottomPaddingDp == 0 && env.effectiveBottomInsetPx == 0) {
                baseBottomGapDp
            } else if (env.effectiveBottomInsetPx == 0) {
                baseBottomGapDp
            } else {
                // Keep 2dp structural pad representation consistent in pure metrics when needed,
                // while desiredContainerBottomPaddingPx ensures exact inset without double counting.
                2
            },
            desiredContainerBottomPaddingPx = desiredBottomPx,
            desiredContainerLeftPaddingPx = env.effectiveLeftInsetPx,
            desiredContainerRightPaddingPx = env.effectiveRightInsetPx,
            presetFactor = presetFactor,
            widthScaleFactor = widthScaleFactor,
            basePortraitRowHeightDp = basePortraitRowHeightDp,
            maxImeTotalHeightDp = maxImeTotalHeightDp,
            minComfortableRowHeightDp = minComfortableRowHeightDp,
            maxComfortableRowHeightDp = maxComfortableRowHeightDp,
            aiHubMinHeightDp = aiHubMinHeightDp
        )

        return compatibilityOverride?.adjustPolicy(env, basePolicy) ?: basePolicy
    }
}
