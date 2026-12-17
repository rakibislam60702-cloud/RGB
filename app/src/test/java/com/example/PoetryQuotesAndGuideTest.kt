package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.engine.BanglaGuideScript
import com.example.engine.BanglaRomanShayariCatalog
import com.example.engine.PoetryQuotesCatalog
import com.example.engine.ShayariCategory
import com.example.engine.ShayariVault
import com.example.engine.WrongClickSpeechSelector
import com.example.engine.sanitizeBengaliTextForSpeech
import com.example.model.ImeStatus
import com.example.ui.components.ExternalSettingsFlowType
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.ZaraOnboardingStage
import com.example.ui.components.buildInteractiveTourSteps
import com.example.ui.components.computeOverlayBlockerRects
import com.example.ui.components.computeSpotlightGeometry
import com.example.ui.components.isPointInsideTargetHole
import com.example.ui.components.resolveExternalSettingsReturn
import com.example.ui.components.resolveTourTapOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoetryQuotesAndGuideTest {

    @Test
    fun `poetry quotes catalog has all 7 required categories with bilingual entries`() {
        val expectedIds = listOf(
            "bengali_rhymes",
            "love_friendship",
            "romantic_poetry",
            "sad_poetry",
            "motivational_lines",
            "short_status",
            "attitude_quotes"
        )
        assertEquals(expectedIds, PoetryQuotesCatalog.categories.map { it.id })

        val seenEntryIds = mutableSetOf<String>()
        PoetryQuotesCatalog.categories.forEach { category ->
            assertTrue(category.englishTitle.isNotBlank())
            assertTrue(category.bengaliTitle.isNotBlank())
            assertTrue("Category ${category.id} should have >= 6 items", category.items.size >= 6)
            category.items.forEach { entry ->
                assertTrue("Duplicate entry id: ${entry.id}", seenEntryIds.add(entry.id))
                assertTrue(entry.bengaliText.isNotBlank())
                assertTrue(entry.englishText.isNotBlank())
                assertNotEquals(entry.bengaliText, entry.englishText)
                assertEquals(entry.bengaliText, entry.textForEnglish(false))
                assertEquals(entry.englishText, entry.textForEnglish(true))
            }
        }
    }

    @Test
    fun `existing shayari catalogs remain completely preserved`() {
        assertEquals(7, BanglaRomanShayariCatalog.sections.size)
        assertEquals(1000, BanglaRomanShayariCatalog.sections.sumOf { it.items.size })
        assertTrue(ShayariVault.linesForCategory(ShayariCategory.QUICK_REPLY).isNotEmpty())
        assertTrue(ShayariVault.generatePoeticShayaris("বৃষ্টি", 1).lines.isNotEmpty())
    }

    @Test
    fun `guided setup tour has exact 4 real steps and natural Bengali voice scripts`() {
        val expectedTargets = listOf(
            FeatureTourTarget.ENABLE_KEYBOARD,
            FeatureTourTarget.SELECT_KEYBOARD,
            FeatureTourTarget.NAV_EFFECTS,
            FeatureTourTarget.EFFECTS_THEMES_TAB
        )
        val expectedScripts = listOf(
            BanglaGuideScript.STEP_1,
            BanglaGuideScript.STEP_2,
            BanglaGuideScript.TOUR_EFFECTS,
            BanglaGuideScript.TOUR_THEMES
        )

        val stepsIncomplete = buildInteractiveTourSteps(ImeStatus(isEnabled = false, isSelected = false))
        val stepsReady = buildInteractiveTourSteps(ImeStatus(isEnabled = true, isSelected = true))

        assertEquals(expectedTargets, stepsIncomplete.map { it.target })
        assertEquals(expectedTargets, stepsReady.map { it.target })
        assertEquals(expectedScripts, stepsReady.map { it.voiceScript })
        assertEquals(listOf(1, 2, 3, 4), stepsReady.map { it.stepNumber })
        assertTrue(stepsReady.all { it.totalSteps == 4 && it.bengaliInstruction.isNotBlank() })
    }

    @Test
    fun `tour advances only when active target is tapped and ignores wrong targets`() {
        val steps = buildInteractiveTourSteps(ImeStatus(isEnabled = false, isSelected = false))

        assertNull(resolveTourTapOutcome(steps, 0, FeatureTourTarget.NAV_EFFECTS))
        assertNull(resolveTourTapOutcome(steps, 0, FeatureTourTarget.EFFECTS_THEMES_TAB))

        val afterStep0 = resolveTourTapOutcome(steps, 0, FeatureTourTarget.ENABLE_KEYBOARD)
        assertEquals(1, afterStep0?.nextStepIndex)
        assertFalse(afterStep0?.isCompleted == true)

        val afterStep2 = resolveTourTapOutcome(steps, 2, FeatureTourTarget.NAV_EFFECTS)
        assertEquals(3, afterStep2?.nextStepIndex)
        assertFalse(afterStep2?.isCompleted == true)

        val afterLast = resolveTourTapOutcome(steps, steps.lastIndex, FeatureTourTarget.EFFECTS_THEMES_TAB)
        assertEquals(0, afterLast?.nextStepIndex)
        assertTrue(afterLast?.isCompleted == true)
    }

    @Test
    fun `external settings return logic handles step progression and voice chaining properly`() {
        val enabledReturn = resolveExternalSettingsReturn(
            currentStepIndex = 0,
            flowType = ExternalSettingsFlowType.IME_SETTINGS,
            imeStatus = ImeStatus(isEnabled = true, isSelected = false)
        )
        assertNotNull(enabledReturn)
        assertEquals(1, enabledReturn?.nextStepIndex)
        assertEquals(BanglaGuideScript.RETURN_FROM_SETTINGS, enabledReturn?.primaryScript)
        assertEquals(BanglaGuideScript.STEP_2, enabledReturn?.followUpScript)

        val notEnabledReturn = resolveExternalSettingsReturn(
            currentStepIndex = 0,
            flowType = ExternalSettingsFlowType.IME_SETTINGS,
            imeStatus = ImeStatus(isEnabled = false, isSelected = false)
        )
        assertEquals(0, notEnabledReturn?.nextStepIndex)
        assertEquals(BanglaGuideScript.RETURN_FROM_SETTINGS, notEnabledReturn?.primaryScript)
        assertEquals(BanglaGuideScript.STEP_1, notEnabledReturn?.followUpScript)

        val selectedReturn = resolveExternalSettingsReturn(
            currentStepIndex = 1,
            flowType = ExternalSettingsFlowType.IME_PICKER,
            imeStatus = ImeStatus(isEnabled = true, isSelected = true)
        )
        assertEquals(2, selectedReturn?.nextStepIndex)
        assertEquals(BanglaGuideScript.CORRECT_TARGET, selectedReturn?.primaryScript)
        assertEquals(BanglaGuideScript.TOUR_EFFECTS, selectedReturn?.followUpScript)

        val pickerCancelledReturn = resolveExternalSettingsReturn(
            currentStepIndex = 1,
            flowType = ExternalSettingsFlowType.IME_PICKER,
            imeStatus = ImeStatus(isEnabled = true, isSelected = false)
        )
        assertEquals(1, pickerCancelledReturn?.nextStepIndex)
        assertEquals(BanglaGuideScript.STEP_2, pickerCancelledReturn?.primaryScript)
        assertNull(pickerCancelledReturn?.followUpScript)
    }

    @Test
    fun `wrong click selector rotates all 3 scripts without back to back repeats and obeys cooldown`() {
        val selector = WrongClickSpeechSelector(cooldownMs = 2_200L)

        val first = selector.nextScript(nowMs = 1_000L, isWrongClickCurrentlyPlaying = false)
        assertEquals(BanglaGuideScript.WRONG_CLICK_1, first)

        // Suppressed during cooldown or while wrong click is currently speaking
        assertNull(selector.nextScript(nowMs = 1_800L, isWrongClickCurrentlyPlaying = false))
        assertNull(selector.nextScript(nowMs = 5_000L, isWrongClickCurrentlyPlaying = true))

        val second = selector.nextScript(nowMs = 4_000L, isWrongClickCurrentlyPlaying = false)
        assertEquals(BanglaGuideScript.WRONG_CLICK_2, second)
        assertNotEquals(first, second)

        val third = selector.nextScript(nowMs = 7_000L, isWrongClickCurrentlyPlaying = false)
        assertEquals(BanglaGuideScript.WRONG_CLICK_3, third)
        assertNotEquals(second, third)

        val fourth = selector.nextScript(nowMs = 10_000L, isWrongClickCurrentlyPlaying = false)
        assertEquals(BanglaGuideScript.WRONG_CLICK_1, fourth)
    }

    @Test
    fun `bengali voice scripts and bundled asset ids match exact specification`() {
        assertEquals(
            "চলো, তোমার Zara Keyboard-টা সেটআপ করে নিই। আমি তোমাকে একদম সহজ করে দেখিয়ে দিচ্ছি!",
            BanglaGuideScript.WELCOME.bengaliText
        )
        assertEquals(
            "এবার তোমার Zara Keyboard-টাকে চালু করে নাও। আমি দেখিয়ে দিচ্ছি কীভাবে করতে হবে!",
            BanglaGuideScript.STEP_1.bengaliText
        )
        assertEquals(
            "দারুণ! এবার Zara Keyboard-টা Active করে দাও। তাহলেই আমরা এগিয়ে যেতে পারব!",
            BanglaGuideScript.STEP_2.bengaliText
        )
        assertEquals(
            "এই তো! ফিরে এসেছো? চলো, এবার পরের কাজটা করে ফেলি!",
            BanglaGuideScript.RETURN_FROM_SETTINGS.bengaliText
        )
        assertEquals(
            "আরে আরে! এখানে নয়, একটু ভালো করে দেখো। ওই যে গোল করে দেখাচ্ছি, সেখানে ক্লিক করো!",
            BanglaGuideScript.WRONG_CLICK_1.speechSafeText
        )
        assertEquals(
            "উফ! একটু এদিকে দেখো তো! তোমাকে যে জায়গাটা দেখাচ্ছি, ওখানেই ক্লিক করতে হবে!",
            BanglaGuideScript.WRONG_CLICK_2.speechSafeText
        )
        assertEquals(
            "হিহি! ভুল হয়ে গেছে! আবার চেষ্টা করো, ঠিক জায়গাটা দেখিয়ে দিচ্ছি!",
            BanglaGuideScript.WRONG_CLICK_3.speechSafeText
        )
        assertEquals(
            "এই তো! একদম ঠিক করেছো! এবার পরের ধাপে যাই!",
            BanglaGuideScript.CORRECT_TARGET.bengaliText
        )
        assertEquals(
            "এবার Effects-এ একটু দেখে নাও। বেশ মজার কিছু জিনিস আছে!",
            BanglaGuideScript.TOUR_EFFECTS.bengaliText
        )
        assertEquals(
            "আর এবার Themes! নিজের পছন্দমতো সাজিয়ে নাও!",
            BanglaGuideScript.TOUR_THEMES.bengaliText
        )
        assertEquals(
            "ব্যস! সব হয়ে গেছে! এবার আরামে তোমার Zara Keyboard ব্যবহার করো!",
            sanitizeBengaliTextForSpeech(BanglaGuideScript.COMPLETE.bengaliText)
        )
        assertEquals("zara_voice_welcome", BanglaGuideScript.WELCOME.rawResName)
        assertEquals("zara_voice_keyboard_setup", BanglaGuideScript.STEP_1.rawResName)
        assertEquals("zara_voice_keyboard_activate", BanglaGuideScript.STEP_2.rawResName)
        assertEquals("zara_voice_completion", BanglaGuideScript.COMPLETE.rawResName)
        assertEquals(
            listOf(
                ZaraOnboardingStage.NONE,
                ZaraOnboardingStage.WELCOME,
                ZaraOnboardingStage.GUIDED_SETUP,
                ZaraOnboardingStage.COMPLETION
            ),
            ZaraOnboardingStage.entries
        )
    }

    @Test
    fun `spotlight geometry and blocker rects leave target hole clickable and block outside area`() {
        val target = Rect(left = 100f, top = 400f, right = 300f, bottom = 520f)
        val spotlight = computeSpotlightGeometry(
            targetRect = target,
            screenWidth = 1080f,
            screenHeight = 2400f,
            paddingPx = 20f,
            minRadiusPx = 60f,
            maxRadiusPx = 150f
        )
        assertEquals(Offset(200f, 460f), spotlight.circleCenter)
        assertEquals(120f, spotlight.circleRadius, 0.1f)

        val blockers = computeOverlayBlockerRects(
            screenWidth = 1080f,
            screenHeight = 2400f,
            holeRect = target
        )
        assertEquals(4, blockers.size)

        val insidePoint = Offset(200f, 460f)
        assertTrue(isPointInsideTargetHole(insidePoint, target))
        assertTrue(blockers.none { it.contains(insidePoint) })

        val outsidePoint = Offset(50f, 50f)
        assertFalse(isPointInsideTargetHole(outsidePoint, target))
        assertTrue(blockers.any { it.contains(outsidePoint) })
    }
}
