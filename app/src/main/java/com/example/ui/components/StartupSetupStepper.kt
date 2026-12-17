package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.model.ImeStatus

/**
 * Full-screen Onboarding host rendering either:
 *  - ZaraWelcomeScreen (black & deep-purple gradient + Zara logo + Rakib Official + NEXT + SKIP)
 *  - ZaraCompletionScreen ("You're all set!" animated completion + Done + SKIP)
 * Interactive Guided Setup runs directly over the live MainActivity UI via MinimalCurvedArrowTourOverlay.
 */
@Composable
fun StartupSetupStepper(
    stage: ZaraOnboardingStage,
    imeStatus: ImeStatus,
    isVoiceSpeaking: Boolean,
    onWelcomeNext: () -> Unit,
    onReplayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onDoneCompletion: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = stage == ZaraOnboardingStage.WELCOME || stage == ZaraOnboardingStage.COMPLETION) {
        onSkip()
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "zara_onboarding_stage_transition",
        modifier = modifier.fillMaxSize()
    ) { activeStage ->
        when (activeStage) {
            ZaraOnboardingStage.WELCOME -> ZaraWelcomeScreen(
                onNext = onWelcomeNext,
                onSkip = onSkip
            )

            ZaraOnboardingStage.COMPLETION -> ZaraCompletionScreen(
                imeStatus = imeStatus,
                isVoiceSpeaking = isVoiceSpeaking,
                onReplayVoice = onReplayVoice,
                onStopVoice = onStopVoice,
                onDone = onDoneCompletion,
                onSkip = onSkip
            )

            ZaraOnboardingStage.GUIDED_SETUP,
            ZaraOnboardingStage.NONE -> Unit
        }
    }
}
