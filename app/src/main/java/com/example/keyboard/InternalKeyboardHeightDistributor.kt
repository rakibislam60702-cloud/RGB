package com.example.keyboard

import kotlin.math.roundToInt

/**
 * Result of distributing allocated IME window height across internal content regions
 * (toolbar, optional inline bar, key/overlay deck, and unconsumed bottom inset).
 */
data class InternalHeightDistributionPlan(
    val targetContainerHeightPx: Int,
    val toolbarHeightPx: Int,
    val visibleInlineBarHeightPx: Int,
    val distributedDeckHeightPx: Int,
    val distributedAiHubHeightPx: Int,
    val baseBottomPadPx: Int,
    val reportedBottomInsetPx: Int,
    val alreadyConsumedBottomInsetPx: Int,
    val unconsumedBottomInsetPx: Int,
    val effectiveBottomPadPx: Int,
    val reclaimedDeadBottomSpacePx: Int
) {
    val estimatedRowHeightPx: Float
        get() = estimatedRowHeightPx(rowCount = 4, keyGapYPx = 0f, padTopPx = 0f, padBottomPx = 0f)

    fun estimatedRowHeightPx(
        rowCount: Int,
        keyGapYPx: Float,
        padTopPx: Float,
        padBottomPx: Float
    ): Float {
        val safeRows = rowCount.coerceAtLeast(1)
        val usable = (distributedDeckHeightPx.toFloat() - padTopPx - padBottomPx - keyGapYPx * (safeRows - 1))
            .coerceAtLeast(1f)
        return usable / safeRows
    }
}

/**
 * Complete diagnostic snapshot covering all 7 vertical sizing regions in the live IME hierarchy.
 */
data class KeyboardHeightDiagnosticSnapshot(
    val languageId: String,
    val rowCount: Int,
    val density: Float,
    val actualImeWindowHeightPx: Int,
    val availableImeContentHeightAfterInsetsPx: Int,
    val rootKeyboardViewMeasuredHeightPx: Int,
    val toolbarAndSuggestionAreaHeightPx: Int,
    val actualKeyRowsTotalHeightPx: Int,
    val bottomRowHeightPx: Int,
    val remainingUnusedVerticalSpacePx: Int,
    val effectiveContainerBottomPadPx: Int,
    val reportedBottomInsetPx: Int,
    val alreadyConsumedBottomInsetPx: Int
) {
    fun toLogLine(): String {
        val d = density.coerceAtLeast(0.75f)
        fun fmt(px: Int): String = "${px}px/${(px / d).roundToInt()}dp"
        return buildString {
            append("lang=").append(languageId)
            append(" rows=").append(rowCount)
            append(" imeWindowH=").append(fmt(actualImeWindowHeightPx))
            append(" availContentAfterInsetsH=").append(fmt(availableImeContentHeightAfterInsetsPx))
            append(" rootContainerMeasuredH=").append(fmt(rootKeyboardViewMeasuredHeightPx))
            append(" toolbarSuggestionH=").append(fmt(toolbarAndSuggestionAreaHeightPx))
            append(" keyRowsTotalH=").append(fmt(actualKeyRowsTotalHeightPx))
            append(" bottomRowH=").append(fmt(bottomRowHeightPx))
            append(" unusedVerticalSpace=").append(fmt(remainingUnusedVerticalSpacePx))
            append(" bottomPad=").append(fmt(effectiveContainerBottomPadPx))
            append(" reportedNavInset=").append(fmt(reportedBottomInsetPx))
            append(" preConsumedNavInset=").append(fmt(alreadyConsumedBottomInsetPx))
        }
    }
}

/**
 * Pure distribution calculator that preserves the Adaptive Height Measurement Engine's
 * allocated IME window height while ensuring internal content fills the full usable height
 * and never double-counts system bottom insets already consumed by Android's IME window.
 */
object InternalKeyboardHeightDistributor {

    fun distribute(
        adaptive: AdaptiveKeyboardLayoutMetrics,
        density: Float,
        alreadyConsumedBottomInsetPx: Int,
        visibleInlineBarHeightPx: Int = 0,
        isAiHubActive: Boolean = false,
        maxAllowedContainerHeightPx: Int = 0
    ): InternalHeightDistributionPlan {
        val safeDensity = density.coerceAtLeast(0.75f)
        val toolbarPx = (adaptive.toolbarHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
        val baseDeckPx = (adaptive.deckHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
        val aiHubBasePx = (adaptive.aiHubHeightDp * safeDensity).roundToInt().coerceAtLeast(baseDeckPx)
        val baseBottomPadPx = (adaptive.containerBottomPaddingDp * safeDensity).roundToInt().coerceAtLeast(0)
        val reportedBottomInsetPx = adaptive.environment.effectiveBottomInsetPx.coerceAtLeast(0)
        val preConsumedPx = alreadyConsumedBottomInsetPx.coerceIn(0, reportedBottomInsetPx)
        val unconsumedInsetPx = (reportedBottomInsetPx - preConsumedPx).coerceAtLeast(0)

        // Preserve the Adaptive Engine's allocated IME container height (already excludes
        // the nav bar on standard SoftInputWindow, or includes it when edge-to-edge).
        val legacyAppliedBottomPadPx = adaptive.desiredContainerBottomPaddingPx.coerceAtLeast(baseBottomPadPx)
        val rawAllocatedContainerPx = toolbarPx + baseDeckPx + legacyAppliedBottomPadPx

        val targetContainerPx = if (maxAllowedContainerHeightPx > 0) {
            minOf(rawAllocatedContainerPx, maxAllowedContainerHeightPx)
        } else {
            rawAllocatedContainerPx
        }.coerceAtLeast(toolbarPx + baseBottomPadPx + 1)

        // Inside imeKeyboardContainer, apply ONLY genuine unconsumed inset (or the small structural bottom gap).
        val effectiveBottomPadPx = maxOf(baseBottomPadPx, unconsumedInsetPx)
        val reclaimedPx = (legacyAppliedBottomPadPx - effectiveBottomPadPx).coerceAtLeast(0)

        val inlineBarPx = visibleInlineBarHeightPx.coerceIn(0, (targetContainerPx - toolbarPx - effectiveBottomPadPx).coerceAtLeast(0))
        val distributedDeckPx = (targetContainerPx - toolbarPx - inlineBarPx - effectiveBottomPadPx)
            .coerceAtLeast(1)

        val aiHubHeightPx = if (isAiHubActive) {
            maxOf(distributedDeckPx, aiHubBasePx)
        } else {
            distributedDeckPx
        }
        val finalContainerPx = if (isAiHubActive) {
            toolbarPx + inlineBarPx + aiHubHeightPx + effectiveBottomPadPx
        } else {
            targetContainerPx
        }

        return InternalHeightDistributionPlan(
            targetContainerHeightPx = finalContainerPx,
            toolbarHeightPx = toolbarPx,
            visibleInlineBarHeightPx = inlineBarPx,
            distributedDeckHeightPx = distributedDeckPx,
            distributedAiHubHeightPx = aiHubHeightPx,
            baseBottomPadPx = baseBottomPadPx,
            reportedBottomInsetPx = reportedBottomInsetPx,
            alreadyConsumedBottomInsetPx = preConsumedPx,
            unconsumedBottomInsetPx = unconsumedInsetPx,
            effectiveBottomPadPx = effectiveBottomPadPx,
            reclaimedDeadBottomSpacePx = reclaimedPx
        )
    }

    fun buildDiagnosticSnapshot(
        languageId: String,
        rowCount: Int,
        density: Float,
        plan: InternalHeightDistributionPlan,
        measuredImeContainerHeightPx: Int,
        measuredToolbarHeightPx: Int,
        measuredInlineBarHeightPx: Int,
        measuredDeckHeightPx: Int,
        measuredKeyRowsTotalHeightPx: Int,
        measuredBottomRowHeightPx: Int,
        decorHeightPx: Int = 0,
        deckInternalPaddingPx: Int = 0
    ): KeyboardHeightDiagnosticSnapshot {
        val actualWindowH = when {
            decorHeightPx > 0 -> decorHeightPx
            measuredImeContainerHeightPx > 0 -> measuredImeContainerHeightPx
            else -> plan.targetContainerHeightPx
        }
        val rootH = if (measuredImeContainerHeightPx > 0) measuredImeContainerHeightPx else plan.targetContainerHeightPx
        val toolbarTotalH = (if (measuredToolbarHeightPx > 0) measuredToolbarHeightPx else plan.toolbarHeightPx) +
            measuredInlineBarHeightPx.coerceAtLeast(0)
        val availContentAfterInsetsH = (rootH - plan.unconsumedBottomInsetPx).coerceAtLeast(0)
        val effectiveDeckH = if (measuredDeckHeightPx > 0) measuredDeckHeightPx else plan.distributedDeckHeightPx
        val keyRowsTotalH = if (measuredKeyRowsTotalHeightPx > 0) measuredKeyRowsTotalHeightPx else effectiveDeckH
        val internalPad = deckInternalPaddingPx.coerceAtLeast(0)
        val unusedSpacePx = (availContentAfterInsetsH - toolbarTotalH - keyRowsTotalH - internalPad - plan.baseBottomPadPx)
            .coerceAtLeast(0)

        return KeyboardHeightDiagnosticSnapshot(
            languageId = languageId,
            rowCount = rowCount,
            density = density.coerceAtLeast(0.75f),
            actualImeWindowHeightPx = actualWindowH,
            availableImeContentHeightAfterInsetsPx = availContentAfterInsetsH,
            rootKeyboardViewMeasuredHeightPx = rootH,
            toolbarAndSuggestionAreaHeightPx = toolbarTotalH,
            actualKeyRowsTotalHeightPx = keyRowsTotalH,
            bottomRowHeightPx = measuredBottomRowHeightPx,
            remainingUnusedVerticalSpacePx = unusedSpacePx,
            effectiveContainerBottomPadPx = plan.effectiveBottomPadPx,
            reportedBottomInsetPx = plan.reportedBottomInsetPx,
            alreadyConsumedBottomInsetPx = plan.alreadyConsumedBottomInsetPx
        )
    }
}
