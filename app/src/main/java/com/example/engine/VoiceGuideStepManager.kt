package com.example.engine

import androidx.compose.runtime.Immutable

enum class VoiceGuideHighlightTarget {
    WELCOME_LOGO,
    ENABLE_KEYBOARD_BUTTON,
    ACTIVATE_KEYBOARD_BUTTON,
    SETUP_CONFIRMATION,
    START_USING_BUTTON,
    EFFECTS_SECTION
}

enum class VoiceGuideStep(
    val stepNumber: Int,
    val audioFileName: String,
    val title: String,
    val bengaliSubtitle: String,
    val instructionText: String,
    val highlightTarget: VoiceGuideHighlightTarget,
    val primaryActionLabel: String? = null
) {
    WELCOME(
        stepNumber = 1,
        audioFileName = "welcome.mp3",
        title = "Welcome to Zara Keyboard",
        bengaliSubtitle = "জারা কিবোর্ডে স্বাগতম",
        instructionText = "Welcome to Zara Keyboard.",
        highlightTarget = VoiceGuideHighlightTarget.WELCOME_LOGO
    ),
    ENABLE_KEYBOARD(
        stepNumber = 2,
        audioFileName = "enable_keyboard.mp3",
        title = "Enable Zara Keyboard",
        bengaliSubtitle = "ধাপ ১ • Keyboard List & Default",
        instructionText = "প্রথমে Enable Zara Keyboard অপশনে ট্যাপ করো। এরপর Keyboard List & Default পেজ খুলবে। সেখানে Zara Keyboard-এর পাশের সুইচটি অন করে দাও।",
        highlightTarget = VoiceGuideHighlightTarget.ENABLE_KEYBOARD_BUTTON,
        primaryActionLabel = "Enable Zara Keyboard"
    ),
    ACTIVATE_KEYBOARD(
        stepNumber = 3,
        audioFileName = "activate_keyboard.mp3",
        title = "Activate Zara Keyboard",
        bengaliSubtitle = "ধাপ ২ • Default Keyboard নির্বাচন",
        instructionText = "এবার অ্যাপে ফিরে এসে Activate Zara Keyboard অপশনে ট্যাপ করো। Default Keyboard-এর তালিকা থেকে Zara Keyboard নির্বাচন করে দাও।",
        highlightTarget = VoiceGuideHighlightTarget.ACTIVATE_KEYBOARD_BUTTON,
        primaryActionLabel = "Activate Zara Keyboard"
    ),
    SETUP_COMPLETE(
        stepNumber = 4,
        audioFileName = "setup_complete.mp3",
        title = "Setup Complete",
        bengaliSubtitle = "ধাপ ৩ • সেটআপ সম্পন্ন",
        instructionText = "দারুন! তোমার Zara Keyboard এখন ব্যবহারের জন্য প্রস্তুত।",
        highlightTarget = VoiceGuideHighlightTarget.SETUP_CONFIRMATION
    ),
    START_USING(
        stepNumber = 5,
        audioFileName = "start_using.mp3",
        title = "Start Using Zara Keyboard",
        bengaliSubtitle = "ধাপ ৪ • ব্যবহার শুরু করো",
        instructionText = "Start Using Zara Keyboard বাটনে ট্যাপ করে কিবোর্ড ব্যবহার শুরু করো।",
        highlightTarget = VoiceGuideHighlightTarget.START_USING_BUTTON,
        primaryActionLabel = "Start Using Zara Keyboard"
    ),
    EFFECTS(
        stepNumber = 6,
        audioFileName = "effects.mp3",
        title = "Effects & Customization",
        bengaliSubtitle = "Effects সেকশন • আরও কাস্টমাইজেশন",
        instructionText = "Zara Keyboard-এর Effects সেকশনে আরও অনেক সুন্দর সুন্দর অপশন রয়েছে। সময় করে সেগুলোও ঘুরে দেখতে পারো।",
        highlightTarget = VoiceGuideHighlightTarget.EFFECTS_SECTION
    );

    val assetPath: String
        get() = "$VOICE_GUIDE_ASSET_DIR/$audioFileName"

    companion object {
        const val VOICE_GUIDE_ASSET_DIR = "voice_guide"
    }
}

@Immutable
data class VoiceGuideStepProgressInfo(
    val currentStep: VoiceGuideStep,
    val stepIndex: Int,
    val totalSteps: Int,
    val progressFraction: Float,
    val isFirstStep: Boolean,
    val isLastStep: Boolean
)

class VoiceGuideStepManager(
    val orderedSteps: List<VoiceGuideStep> = VoiceGuideStep.entries
) {
    val totalSteps: Int
        get() = orderedSteps.size

    fun stepAt(index: Int): VoiceGuideStep {
        val safeIdx = index.coerceIn(0, orderedSteps.lastIndex)
        return orderedSteps[safeIdx]
    }

    fun indexOf(step: VoiceGuideStep): Int {
        return orderedSteps.indexOf(step).coerceAtLeast(0)
    }

    fun nextStep(current: VoiceGuideStep): VoiceGuideStep? {
        val nextIdx = indexOf(current) + 1
        return orderedSteps.getOrNull(nextIdx)
    }

    fun nextLoopStep(current: VoiceGuideStep): VoiceGuideStep {
        val nextIdx = (indexOf(current) + 1) % orderedSteps.size
        return orderedSteps[nextIdx]
    }

    fun hasNext(current: VoiceGuideStep): Boolean {
        return indexOf(current) < orderedSteps.lastIndex
    }

    fun progressFraction(step: VoiceGuideStep): Float {
        if (orderedSteps.isEmpty()) return 0f
        return ((indexOf(step) + 1).toFloat() / orderedSteps.size.toFloat()).coerceIn(0f, 1f)
    }

    fun describe(step: VoiceGuideStep): VoiceGuideStepProgressInfo {
        val idx = indexOf(step)
        return VoiceGuideStepProgressInfo(
            currentStep = step,
            stepIndex = idx,
            totalSteps = totalSteps,
            progressFraction = progressFraction(step),
            isFirstStep = idx == 0,
            isLastStep = idx == orderedSteps.lastIndex
        )
    }
}
