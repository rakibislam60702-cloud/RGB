package com.example.keyboard

import com.example.model.KeyboardHeightPreset
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternalKeyboardHeightDistributionTest {

    private fun measureScenario(
        label: String,
        env: ImeEnvironmentSnapshot,
        spec: LanguageLayoutSpec,
        alreadyConsumedBottomInsetPx: Int,
        preset: KeyboardHeightPreset = KeyboardHeightPreset.STANDARD,
        visibleInlineBarHeightDp: Int = 0,
        isAiHubActive: Boolean = false
    ): Pair<AdaptiveKeyboardLayoutMetrics, InternalHeightDistributionPlan> {
        val adaptive = LanguageLayoutMeasurementEngine.measure(env, spec, preset)
        val inlineBarPx = (visibleInlineBarHeightDp * env.safeDensity).roundToInt()
        val plan = InternalKeyboardHeightDistributor.distribute(
            adaptive = adaptive,
            density = env.safeDensity,
            alreadyConsumedBottomInsetPx = alreadyConsumedBottomInsetPx,
            visibleInlineBarHeightPx = inlineBarPx,
            isAiHubActive = isAiHubActive
        )
        val gapYPx = adaptive.keyGapYDp * env.safeDensity
        val padTopPx = adaptive.deckPadTopDp * env.safeDensity
        val padBottomPx = adaptive.deckPadBottomDp * env.safeDensity
        val oldRowDp = ((adaptive.deckHeightDp - adaptive.deckPadTopDp - adaptive.deckPadBottomDp - adaptive.keyGapYDp * (spec.rowCount - 1)) / spec.rowCount)
        val newRowDp = plan.estimatedRowHeightPx(spec.rowCount, gapYPx, padTopPx, padBottomPx) / env.safeDensity
        val deckInternalPadPx = (padTopPx + padBottomPx).toInt()
        val keyRowsTotalPx = (plan.distributedDeckHeightPx - deckInternalPadPx).coerceAtLeast(0)
        val diag = InternalKeyboardHeightDistributor.buildDiagnosticSnapshot(
            languageId = spec.languageId,
            rowCount = spec.rowCount,
            density = env.safeDensity,
            plan = plan,
            measuredImeContainerHeightPx = plan.targetContainerHeightPx,
            measuredToolbarHeightPx = plan.toolbarHeightPx,
            measuredInlineBarHeightPx = plan.visibleInlineBarHeightPx,
            measuredDeckHeightPx = plan.distributedDeckHeightPx,
            measuredKeyRowsTotalHeightPx = keyRowsTotalPx,
            measuredBottomRowHeightPx = plan.estimatedRowHeightPx(spec.rowCount, gapYPx, padTopPx, padBottomPx).roundToInt(),
            decorHeightPx = env.windowHeightPx,
            deckInternalPaddingPx = deckInternalPadPx
        )
        println(
            "[$label] oldDeck=${adaptive.deckHeightDp}dp oldRow=${"%.1f".format(oldRowDp)}dp -> " +
                "newDeck=${(plan.distributedDeckHeightPx / env.safeDensity).roundToInt()}dp " +
                "newRow=${"%.1f".format(newRowDp)}dp | reclaimed=${(plan.reclaimedDeadBottomSpacePx / env.safeDensity).roundToInt()}dp | " +
                diag.toLogLine()
        )
        assertEquals(
            "Expected zero unused vertical space for $label",
            0,
            diag.remainingUnusedVerticalSpacePx
        )
        return adaptive to plan
    }

    @Test
    fun samsungM21_preConsumedNavBar_reclaimsDeadBottomSpaceWithoutChangingContainerHeight() {
        val env = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 360f,
            windowHeightDp = 780f,
            density = 3.0f,
            navBarBottomDp = 48f
        )
        val enSpec = LanguageLayoutSpec(
            languageId = "en",
            rowCount = 4,
            maxKeysInRow = 10,
            hasNumberRow = false,
            hasKarOrMatraBar = false,
            hasBottomFunctionRow = true,
            isNumberPad = false,
            isSymbols = false
        )
        val bnSpec = enSpec.copy(languageId = "bn", rowCount = 5, maxKeysInRow = 11)
        val bnNumSpec = bnSpec.copy(rowCount = 6, hasNumberRow = true)

        val (enAdaptive, enPlan) = measureScenario("M21_EN_4row", env, enSpec, env.effectiveBottomInsetPx)
        val (bnAdaptive, bnPlan) = measureScenario("M21_BN_5row", env, bnSpec, env.effectiveBottomInsetPx)
        val (bnNumAdaptive, bnNumPlan) = measureScenario("M21_BN_6row", env, bnNumSpec, env.effectiveBottomInsetPx)

        // Allocated container height must remain identical to original adaptive engine allocation
        assertEquals(
            (enAdaptive.toolbarHeightDp * 3f).roundToInt() +
                (enAdaptive.deckHeightDp * 3f).roundToInt() +
                enAdaptive.desiredContainerBottomPaddingPx,
            enPlan.targetContainerHeightPx
        )
        assertEquals(
            (bnAdaptive.toolbarHeightDp * 3f).roundToInt() +
                (bnAdaptive.deckHeightDp * 3f).roundToInt() +
                bnAdaptive.desiredContainerBottomPaddingPx,
            bnPlan.targetContainerHeightPx
        )
        assertEquals(
            (bnNumAdaptive.toolbarHeightDp * 3f).roundToInt() +
                (bnNumAdaptive.deckHeightDp * 3f).roundToInt() +
                bnNumAdaptive.desiredContainerBottomPaddingPx,
            bnNumPlan.targetContainerHeightPx
        )

        // Reclaimed dead space (48dp - 2dp = 46dp) flows directly into key deck
        assertEquals((46f * 3f).roundToInt(), enPlan.reclaimedDeadBottomSpacePx)
        assertEquals((2f * 3f).roundToInt(), enPlan.effectiveBottomPadPx)
        assertTrue(enPlan.distributedDeckHeightPx > (enAdaptive.deckHeightDp * 3f).roundToInt())
        assertTrue(bnPlan.distributedDeckHeightPx > enPlan.distributedDeckHeightPx)
        assertTrue(bnNumPlan.distributedDeckHeightPx >= bnPlan.distributedDeckHeightPx)
    }

    @Test
    fun edgeToEdge_unconsumedNavBar_preservesFullBottomInsetClearance() {
        val env = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411.4f,
            windowHeightDp = 891.4f,
            density = 2.625f,
            navBarBottomDp = 48f
        )
        val bnSpec = LanguageLayoutSpec(
            languageId = "bn",
            rowCount = 5,
            maxKeysInRow = 11,
            hasNumberRow = false,
            hasKarOrMatraBar = false,
            hasBottomFunctionRow = true,
            isNumberPad = false,
            isSymbols = false
        )
        val (adaptive, plan) = measureScenario("FHD+_EdgeToEdge_BN", env, bnSpec, alreadyConsumedBottomInsetPx = 0)
        assertEquals(env.effectiveBottomInsetPx, plan.effectiveBottomPadPx)
        assertEquals(0, plan.reclaimedDeadBottomSpacePx)
        assertEquals((adaptive.deckHeightDp * env.safeDensity).roundToInt(), plan.distributedDeckHeightPx)
    }

    @Test
    fun multiDeviceMatrix_landscapeTabletSmallPhoneAndInlineBar() {
        val enSpec = LanguageLayoutSpec("en", 4, 10, false, false, true, false, false)
        val bnSpec = LanguageLayoutSpec("bn", 5, 11, false, false, true, false, false)

        val gesturePhone = ImeEnvironmentMeasurement.fromDimensions(411.4f, 891.4f, 2.625f, navBarBottomDp = 16f)
        val (_, gesturePlan) = measureScenario("FHD+_Gesture_EN", gesturePhone, enSpec, gesturePhone.effectiveBottomInsetPx)
        assertEquals((14f * gesturePhone.safeDensity).roundToInt(), gesturePlan.reclaimedDeadBottomSpacePx)

        val noInsetPhone = ImeEnvironmentMeasurement.fromDimensions(411.4f, 891.4f, 2.625f, navBarBottomDp = 0f)
        val (_, noInsetPlan) = measureScenario("FHD+_NoInset_EN", noInsetPhone, enSpec, 0)
        assertEquals(0, noInsetPlan.reclaimedDeadBottomSpacePx)

        val smallPhone = ImeEnvironmentMeasurement.fromDimensions(340f, 640f, 2.0f, navBarBottomDp = 48f)
        val (_, smallPlan) = measureScenario("SmallPhone_BN", smallPhone, bnSpec, smallPhone.effectiveBottomInsetPx)
        assertTrue(smallPlan.distributedDeckHeightPx > 0)

        val tablet = ImeEnvironmentMeasurement.fromDimensions(900f, 1280f, 2.0f, navBarBottomDp = 24f)
        val (_, tabletPlan) = measureScenario("Tablet_BN", tablet, bnSpec, tablet.effectiveBottomInsetPx)
        assertEquals((22f * tablet.safeDensity).roundToInt(), tabletPlan.reclaimedDeadBottomSpacePx)

        val landscape = ImeEnvironmentMeasurement.fromDimensions(780f, 360f, 3.0f, navBarBottomDp = 0f)
        val (landAdapt, landPlan) = measureScenario("Landscape_EN", landscape, enSpec, 0)
        assertEquals((landAdapt.deckHeightDp * landscape.safeDensity).roundToInt(), landPlan.distributedDeckHeightPx)

        val m21 = ImeEnvironmentMeasurement.fromDimensions(360f, 780f, 3.0f, navBarBottomDp = 48f)
        val (_, noBarPlan) = measureScenario("M21_EN_NoBar", m21, enSpec, m21.effectiveBottomInsetPx, visibleInlineBarHeightDp = 0)
        val (_, withBarPlan) = measureScenario("M21_EN_InlineBar", m21, enSpec, m21.effectiveBottomInsetPx, visibleInlineBarHeightDp = 36)
        assertEquals(noBarPlan.targetContainerHeightPx, withBarPlan.targetContainerHeightPx)
        assertEquals((36f * 3f).roundToInt(), noBarPlan.distributedDeckHeightPx - withBarPlan.distributedDeckHeightPx)
    }

    @Test
    fun partialPreConsumedInset_deductsOnlyConsumedPortion() {
        val env = ImeEnvironmentMeasurement.fromDimensions(360f, 780f, 3.0f, navBarBottomDp = 48f)
        val enSpec = LanguageLayoutSpec("en", 4, 10, false, false, true, false, false)
        val (_, plan) = measureScenario("M21_PartialInset", env, enSpec, alreadyConsumedBottomInsetPx = 60)
        // Reported 144px, pre-consumed 60px -> unconsumed 84px preserved as bottom padding
        assertEquals(84, plan.unconsumedBottomInsetPx)
        assertEquals(84, plan.effectiveBottomPadPx)
        assertEquals(60, plan.reclaimedDeadBottomSpacePx)
    }
}
