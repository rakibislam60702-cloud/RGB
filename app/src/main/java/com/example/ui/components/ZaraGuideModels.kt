package com.example.ui.components

import com.example.engine.BanglaGuideScript
import com.example.model.ImeStatus

enum class ZaraOnboardingStage {
    NONE,
    WELCOME,
    GUIDED_SETUP,
    COMPLETION
}

enum class ExternalSettingsFlowType {
    NONE,
    IME_SETTINGS,
    IME_PICKER
}

data class ExternalReturnResolution(
    val nextStepIndex: Int,
    val primaryScript: BanglaGuideScript,
    val followUpScript: BanglaGuideScript? = null
)

internal fun resolveExternalSettingsReturn(
    currentStepIndex: Int,
    flowType: ExternalSettingsFlowType,
    imeStatus: ImeStatus
): ExternalReturnResolution? {
    return when (flowType) {
        ExternalSettingsFlowType.NONE -> null
        ExternalSettingsFlowType.IME_SETTINGS -> {
            if (currentStepIndex == 0) {
                if (imeStatus.isEnabled) {
                    ExternalReturnResolution(
                        nextStepIndex = 1,
                        primaryScript = BanglaGuideScript.RETURN_FROM_SETTINGS,
                        followUpScript = BanglaGuideScript.STEP_2
                    )
                } else {
                    ExternalReturnResolution(
                        nextStepIndex = 0,
                        primaryScript = BanglaGuideScript.RETURN_FROM_SETTINGS,
                        followUpScript = BanglaGuideScript.STEP_1
                    )
                }
            } else {
                ExternalReturnResolution(
                    nextStepIndex = currentStepIndex,
                    primaryScript = BanglaGuideScript.RETURN_FROM_SETTINGS,
                    followUpScript = null
                )
            }
        }
        ExternalSettingsFlowType.IME_PICKER -> {
            if (currentStepIndex == 1) {
                if (imeStatus.isSelected) {
                    ExternalReturnResolution(
                        nextStepIndex = 2,
                        primaryScript = BanglaGuideScript.CORRECT_TARGET,
                        followUpScript = BanglaGuideScript.TOUR_EFFECTS
                    )
                } else {
                    ExternalReturnResolution(
                        nextStepIndex = 1,
                        primaryScript = BanglaGuideScript.STEP_2,
                        followUpScript = null
                    )
                }
            } else {
                null
            }
        }
    }
}
