package com.example.keyboard

import com.example.model.DynamicKeyboardLayout
import com.example.model.KeyboardHeightPreset
import com.example.model.LanguageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class AdaptiveHeightEngineTest {

    private fun sampleDynamicLayout(id: String, rows: List<List<String>>, hasKarBar: Boolean = false): DynamicKeyboardLayout {
        return DynamicKeyboardLayout(
            id = id,
            locale = id,
            name = id,
            nativeName = id,
            spacebarLabel = id,
            shortBadge = id.uppercase(),
            isRtl = id == "ar" || id == "ur",
            symbolsKeyLabel = "?123",
            backToAlphaLabel = "ABC",
            sentenceEndPunct = ".",
            karBar = if (hasKarBar) listOf("া", "ি", "ী", "ু") else emptyList(),
            consonantStartCodePoint = null,
            consonantEndCodePoint = null,
            extraConsonants = emptySet(),
            rows = rows,
            shiftRows = rows,
            topRowHints = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            longPressMap = emptyMap()
        )
    }

    @Test
    fun differentLanguages_naturallyAdaptHeightByLayoutStructure() {
        val env = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411.4f,
            windowHeightDp = 891.4f,
            density = 2.625f
        )
        val enSpec = LanguageLayoutSpec.from(
            languageId = LanguageCatalog.ENGLISH_ID,
            dynamicLayout = null,
            showNumberRow = false
        )
        val arDyn = sampleDynamicLayout(
            id = "ar",
            rows = listOf(
                List(11) { "ا" },
                List(11) { "ب" },
                List(10) { "ت" },
                listOf("?123", "،", "GLOBE", "SPACE", ".", "ENTER")
            )
        )
        val arSpec = LanguageLayoutSpec.from(languageId = "ar", dynamicLayout = arDyn, showNumberRow = false)
        val bnDyn = sampleDynamicLayout(
            id = "bn",
            hasKarBar = true,
            rows = listOf(
                List(10) { "অ" },
                List(10) { "ক" },
                List(10) { "ট" },
                List(10) { "প" },
                listOf("?১২৩", ",", "GLOBE", "SPACE", "।", "ENTER")
            )
        )
        val bnSpec = LanguageLayoutSpec.from(languageId = "bn", dynamicLayout = bnDyn, showNumberRow = false)
        val bnWithNumberRowSpec = LanguageLayoutSpec.from(languageId = "bn", dynamicLayout = bnDyn, showNumberRow = true)

        val enMetrics = LanguageLayoutMeasurementEngine.measure(env, enSpec, KeyboardHeightPreset.STANDARD)
        val arMetrics = LanguageLayoutMeasurementEngine.measure(env, arSpec, KeyboardHeightPreset.STANDARD)
        val bnMetrics = LanguageLayoutMeasurementEngine.measure(env, bnSpec, KeyboardHeightPreset.STANDARD)
        val bnNumMetrics = LanguageLayoutMeasurementEngine.measure(env, bnWithNumberRowSpec, KeyboardHeightPreset.STANDARD)

        assertEquals(4, enSpec.rowCount)
        assertEquals(4, arSpec.rowCount)
        assertEquals(11, arSpec.maxKeysInRow)
        assertEquals(5, bnSpec.rowCount)
        assertTrue(bnSpec.hasKarOrMatraBar)
        assertEquals(6, bnWithNumberRowSpec.rowCount)

        assertTrue(
            "5-row Bengali (${bnMetrics.deckHeightDp}dp) should naturally be taller than 4-row English (${enMetrics.deckHeightDp}dp)",
            bnMetrics.deckHeightDp > enMetrics.deckHeightDp
        )
        assertTrue(
            "6-row Bengali + number row (${bnNumMetrics.deckHeightDp}dp) should expand proportionally above 5-row (${bnMetrics.deckHeightDp}dp)",
            bnNumMetrics.deckHeightDp > bnMetrics.deckHeightDp
        )
        assertTrue("11-col Arabic should use narrower horizontal gap than 10-col English", arMetrics.keyGapXDp < enMetrics.keyGapXDp)
        assertTrue("4-row EN key height >= 48dp", enMetrics.estimatedKeyHeightDp >= 48f)
        assertTrue("5-row BN key height >= 44dp", bnMetrics.estimatedKeyHeightDp >= 44f)
        assertTrue("6-row BN+num key height >= 36dp", bnNumMetrics.estimatedKeyHeightDp >= 36f)
    }

    @Test
    fun navigationInsets_doNotDoubleCountBottomPadding() {
        val density = 3.0f
        val noInsetEnv = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411f,
            windowHeightDp = 891f,
            density = density,
            navBarBottomDp = 0f
        )
        val gestureEnv = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411f,
            windowHeightDp = 891f,
            density = density,
            navBarBottomDp = 24f
        )
        val threeButtonEnv = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411f,
            windowHeightDp = 891f,
            density = density,
            navBarBottomDp = 48f,
            navBarLeftDp = 8f,
            navBarRightDp = 8f
        )

        val enSpec = LanguageLayoutSpec.from(LanguageCatalog.ENGLISH_ID, dynamicLayout = null)
        val noInsetMetrics = LanguageLayoutMeasurementEngine.measure(noInsetEnv, enSpec, KeyboardHeightPreset.STANDARD)
        val gestureMetrics = LanguageLayoutMeasurementEngine.measure(gestureEnv, enSpec, KeyboardHeightPreset.STANDARD)
        val threeBtnMetrics = LanguageLayoutMeasurementEngine.measure(threeButtonEnv, enSpec, KeyboardHeightPreset.STANDARD)

        assertFalse(noInsetEnv.isGestureNavigation)
        assertTrue(gestureEnv.isGestureNavigation)
        assertTrue(threeButtonEnv.isThreeButtonOrClassicNavigation)

        assertEquals((2f * density).roundToInt(), noInsetMetrics.desiredContainerBottomPaddingPx)
        assertEquals((24f * density).roundToInt(), gestureMetrics.desiredContainerBottomPaddingPx)
        assertEquals((48f * density).roundToInt(), threeBtnMetrics.desiredContainerBottomPaddingPx)
        assertEquals((8f * density).roundToInt(), threeBtnMetrics.desiredContainerLeftPaddingPx)
        assertEquals((8f * density).roundToInt(), threeBtnMetrics.desiredContainerRightPaddingPx)
    }

    @Test
    fun densitiesOrientationAndMultiWindowConstraints_stayProportional() {
        val bnSpec = LanguageLayoutSpec.from("bn", dynamicLayout = null)
        val mdpi = ImeEnvironmentMeasurement.fromDimensions(411f, 891f, density = 1.0f)
        val xxhdpi = ImeEnvironmentMeasurement.fromDimensions(411f, 891f, density = 3.0f)
        val xxxhdpi = ImeEnvironmentMeasurement.fromDimensions(411f, 891f, density = 4.0f)

        val m1 = LanguageLayoutMeasurementEngine.measure(mdpi, bnSpec, KeyboardHeightPreset.STANDARD)
        val m3 = LanguageLayoutMeasurementEngine.measure(xxhdpi, bnSpec, KeyboardHeightPreset.STANDARD)
        val m4 = LanguageLayoutMeasurementEngine.measure(xxxhdpi, bnSpec, KeyboardHeightPreset.STANDARD)

        assertEquals(m1.deckHeightDp, m3.deckHeightDp)
        assertEquals(m3.deckHeightDp, m4.deckHeightDp)

        val landscape = ImeEnvironmentMeasurement.fromDimensions(891f, 411f, density = 2.625f)
        assertTrue(landscape.isLandscape)
        val landscapeMetrics = LanguageLayoutMeasurementEngine.measure(landscape, bnSpec, KeyboardHeightPreset.STANDARD)
        assertTrue("Landscape deck (${landscapeMetrics.deckHeightDp}dp) should stay significantly shorter than portrait (${m1.deckHeightDp}dp)", landscapeMetrics.deckHeightDp < m1.deckHeightDp)

        val splitScreenEnv = ImeEnvironmentMeasurement.fromDimensions(
            windowWidthDp = 411f,
            windowHeightDp = 460f,
            maxWindowWidthDp = 411f,
            maxWindowHeightDp = 891f
        )
        assertTrue(splitScreenEnv.isInMultiWindowOrConstrained)
        val splitMetrics = LanguageLayoutMeasurementEngine.measure(splitScreenEnv, bnSpec, KeyboardHeightPreset.STANDARD)
        assertTrue(
            "Split-screen IME height (${splitMetrics.totalHeightDp}dp) must remain <= policy max (${splitMetrics.policy.maxImeTotalHeightDp}dp)",
            splitMetrics.totalHeightDp <= splitMetrics.policy.maxImeTotalHeightDp + 2f
        )
    }

    @Test
    fun compatibilityOverrideHook_andFingerprintDeduplicationWorkCorrectly() {
        val env = ImeEnvironmentMeasurement.fromDimensions(411f, 891f, density = 2.625f)
        val enSpec = LanguageLayoutSpec.from("en", dynamicLayout = null)
        val enWithNum = LanguageLayoutSpec.from("en", dynamicLayout = null, showNumberRow = true)
        val symSpec = LanguageLayoutSpec.from("en", dynamicLayout = null, isSymbols = true)
        val numPadSpec = LanguageLayoutSpec.from("en", dynamicLayout = null, isNumberPad = true)

        val mA = LanguageLayoutMeasurementEngine.measure(env, enSpec, KeyboardHeightPreset.STANDARD)
        val mB = LanguageLayoutMeasurementEngine.measure(env, enSpec, KeyboardHeightPreset.STANDARD)
        val mC = LanguageLayoutMeasurementEngine.measure(env, enWithNum, KeyboardHeightPreset.STANDARD)
        val mSym = LanguageLayoutMeasurementEngine.measure(env, symSpec, KeyboardHeightPreset.STANDARD)
        val mNumPad = LanguageLayoutMeasurementEngine.measure(env, numPadSpec, KeyboardHeightPreset.STANDARD)

        assertEquals(mA.layoutFingerprint, mB.layoutFingerprint)
        assertNotEquals(mA.layoutFingerprint, mC.layoutFingerprint)
        assertEquals(4, symSpec.rowCount)
        assertTrue(symSpec.isSymbols)
        assertTrue(numPadSpec.isNumberPad)
        assertTrue(mSym.deckHeightDp > 0 && mNumPad.deckHeightDp > 0)

        try {
            AdaptiveHeightPolicyEngine.compatibilityOverride = AdaptiveHeightCompatibilityOverride { _, base ->
                base.copy(toolbarHeightDp = base.toolbarHeightDp + 4)
            }
            val overridden = LanguageLayoutMeasurementEngine.measure(env, enSpec, KeyboardHeightPreset.STANDARD)
            assertEquals(mA.toolbarHeightDp + 4, overridden.toolbarHeightDp)
        } finally {
            AdaptiveHeightPolicyEngine.compatibilityOverride = null
        }
    }
}
