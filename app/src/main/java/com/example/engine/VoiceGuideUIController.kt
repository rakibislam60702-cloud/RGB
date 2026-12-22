package com.example.engine

import androidx.compose.runtime.Immutable
import com.example.model.ImeStatus
import com.example.ui.components.ExternalSettingsFlowType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Immutable
data class VoiceGuideUiModel(
    val isVisible: Boolean,
    val step: VoiceGuideStep,
    val stepNumber: Int,
    val totalSteps: Int,
    val progressFraction: Float,
    val title: String,
    val subtitle: String,
    val synchronizedInstructionText: String,
    val highlightTarget: VoiceGuideHighlightTarget,
    val playbackState: VoiceGuidePlaybackState,
    val isAudioPlaying: Boolean,
    val isAudioMissing: Boolean,
    val isContinueReady: Boolean,
    val replayLabel: String,
    val continueLabel: String,
    val statusHint: String
) {
    companion object {
        fun from(engineState: VoiceGuideEngineState): VoiceGuideUiModel {
            val step = engineState.currentStep
            val isPlaying = engineState.playbackState == VoiceGuidePlaybackState.PLAYING
            val continueLabel = when (step) {
                VoiceGuideStep.START_USING -> "Explore Effects"
                VoiceGuideStep.EFFECTS -> "Finish Guide"
                else -> "Continue"
            }
            val statusHint = when {
                engineState.isAudioMissing -> "Audio clip unavailable — follow written step and tap $continueLabel"
                engineState.playbackState == VoiceGuidePlaybackState.PLAYING -> "Playing voice guide…"
                engineState.playbackState == VoiceGuidePlaybackState.PAUSED -> "Voice paused — tap Replay or $continueLabel"
                engineState.playbackState == VoiceGuidePlaybackState.COMPLETED -> "Step audio finished — tap $continueLabel"
                engineState.playbackState == VoiceGuidePlaybackState.ERROR -> "Follow written step — tap $continueLabel"
                else -> "Ready"
            }
            return VoiceGuideUiModel(
                isVisible = engineState.isGuideOpen,
                step = step,
                stepNumber = step.stepNumber,
                totalSteps = engineState.totalSteps,
                progressFraction = engineState.progressFraction,
                title = step.title,
                subtitle = step.bengaliSubtitle,
                synchronizedInstructionText = step.instructionText,
                highlightTarget = step.highlightTarget,
                playbackState = engineState.playbackState,
                isAudioPlaying = isPlaying,
                isAudioMissing = engineState.isAudioMissing,
                isContinueReady = engineState.isContinueReady,
                replayLabel = if (isPlaying) "Replay Step" else "Replay",
                continueLabel = continueLabel,
                statusHint = statusHint
            )
        }
    }
}

/**
 * UI controller binding [VoiceGuideEngine] state directly to Compose screens so visual step,
 * progress indicator, highlighted target, Replay button, and Continue button remain strictly
 * synchronized with the active recorded audio clip.
 */
class VoiceGuideUIController(
    private val engine: VoiceGuideEngine,
    scope: CoroutineScope
) {
    val uiState: StateFlow<VoiceGuideUiModel> = engine.state
        .map(VoiceGuideUiModel::from)
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = VoiceGuideUiModel.from(engine.state.value)
        )

    fun startGuide(forceRestart: Boolean = false, imeStatus: ImeStatus? = null) {
        engine.openGuide(forceRestart = forceRestart, imeStatus = imeStatus)
    }

    fun startOnFirstLaunchIfNeeded(imeStatus: ImeStatus? = null) {
        engine.openGuideIfFirstLaunch(imeStatus = imeStatus)
    }

    fun onReplayClicked() {
        engine.replayCurrentStep()
    }

    fun onContinueClicked() {
        engine.continueToNextStep()
    }

    fun onSkipOrCloseClicked() {
        engine.skipOrCloseGuide()
    }

    fun onActionButtonClicked(
        onOpenImeSettings: () -> Unit,
        onShowImePicker: () -> Unit
    ) {
        when (engine.state.value.currentStep) {
            VoiceGuideStep.ENABLE_KEYBOARD -> {
                engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_SETTINGS)
                onOpenImeSettings()
            }
            VoiceGuideStep.ACTIVATE_KEYBOARD -> {
                engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_PICKER)
                onShowImePicker()
            }
            VoiceGuideStep.START_USING -> {
                engine.continueToNextStep()
            }
            VoiceGuideStep.EFFECTS -> {
                engine.continueToNextStep()
            }
            else -> Unit
        }
    }

    fun onImeStatusUpdated(imeStatus: ImeStatus) {
        engine.onImeStatusUpdated(imeStatus)
    }

    fun onExternalSystemSetupReturned(imeStatus: ImeStatus) {
        engine.onExternalSystemSetupReturned(imeStatus)
    }

    fun onLifecyclePaused() {
        engine.onLifecyclePaused()
    }

    fun onLifecycleResumed() {
        engine.onLifecycleResumed()
    }

    fun release() {
        engine.release()
    }
}
