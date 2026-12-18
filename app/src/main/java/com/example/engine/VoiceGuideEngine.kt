package com.example.engine

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.model.ImeStatus
import com.example.ui.components.ExternalSettingsFlowType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceGuidePlaybackState {
    IDLE,
    PLAYING,
    PAUSED,
    COMPLETED,
    ERROR
}

@Immutable
data class VoiceGuideEngineState(
    val isGuideOpen: Boolean = false,
    val currentStep: VoiceGuideStep = VoiceGuideStep.WELCOME,
    val stepIndex: Int = 0,
    val totalSteps: Int = VoiceGuideStep.entries.size,
    val progressFraction: Float = 1f / VoiceGuideStep.entries.size,
    val playbackState: VoiceGuidePlaybackState = VoiceGuidePlaybackState.IDLE,
    val isAudioMissing: Boolean = false,
    val isContinueReady: Boolean = false,
    val hasCompletedGuideBefore: Boolean = false,
    val activeAudioFileName: String? = null,
    val errorMessage: String? = null
)

/**
 * Centralized Single-Source-of-Truth Smart Voice Guide Engine.
 *
 * Coordinates:
 * - [VoiceGuideStepManager] for exact 6-step sequential flow
 * - [VoiceGuideAudioManager] for single-channel recorded MP3 playback (zero TTS / zero fallback)
 * - [VoiceGuideProgressManager] for persisted completion tracking
 *
 * Prevents overlapping playback, duplicate playback on recomposition or Activity recreation,
 * automatic step advancement, and unexpected playback on app background/foreground resume.
 */
class VoiceGuideEngine(
    private val stepManager: VoiceGuideStepManager,
    private val audioManager: VoiceGuideAudioManager,
    private val progressManager: VoiceGuideProgressManager
) {
    constructor(context: Context) : this(
        stepManager = VoiceGuideStepManager(),
        audioManager = VoiceGuideAudioManager(context),
        progressManager = VoiceGuideProgressManager(context)
    )

    private val stateLock = Any()
    private var pendingExternalSetupFlow: ExternalSettingsFlowType = ExternalSettingsFlowType.NONE

    private val _state = MutableStateFlow(
        VoiceGuideEngineState(
            isGuideOpen = false,
            currentStep = stepManager.stepAt(0),
            stepIndex = 0,
            totalSteps = stepManager.totalSteps,
            progressFraction = stepManager.progressFraction(stepManager.stepAt(0)),
            playbackState = VoiceGuidePlaybackState.IDLE,
            hasCompletedGuideBefore = progressManager.isGuideCompleted()
        )
    )
    val state: StateFlow<VoiceGuideEngineState> = _state.asStateFlow()

    /**
     * Opens the guide starting at Step 1 (Welcome) and plays only `welcome.mp3`.
     * Calling again while the guide is already open (for instance across recomposition or
     * configuration change) is a strict no-op unless [forceRestart] is true.
     */
    fun openGuide(forceRestart: Boolean = false) {
        synchronized(stateLock) {
            if (_state.value.isGuideOpen && !forceRestart) {
                return
            }
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            progressManager.clearActiveSessionProgressForReplay()
            startStepLocked(stepManager.stepAt(0))
        }
    }

    /**
     * Opens the guide only on first launch when it has never been completed before.
     */
    fun openGuideIfFirstLaunch() {
        synchronized(stateLock) {
            if (_state.value.isGuideOpen || progressManager.isGuideCompleted()) {
                return
            }
            openGuide(forceRestart = true)
        }
    }

    /**
     * Replays ONLY the current step's audio without restarting the guide.
     */
    fun replayCurrentStep() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            val step = _state.value.currentStep
            startStepLocked(step)
        }
    }

    /**
     * Stops any currently playing audio synchronously, advances visually to the next step,
     * and plays ONLY the next step's audio. Never auto-advances on its own.
     */
    fun continueToNextStep() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            audioManager.stopCurrentAudio()

            val current = _state.value.currentStep
            progressManager.markStepCompleted(current)

            val next = stepManager.nextStep(current)
            if (next != null) {
                startStepLocked(next)
            } else {
                finishAndCloseGuideLocked(markCompleted = true)
            }
        }
    }

    /**
     * Jumps cleanly or closes on user skip without leaving any audio running.
     */
    fun skipOrCloseGuide() {
        synchronized(stateLock) {
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            finishAndCloseGuideLocked(markCompleted = true)
        }
    }

    fun notifyLaunchingExternalSystemSetup(flowType: ExternalSettingsFlowType) {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            pendingExternalSetupFlow = flowType
            if (audioManager.pauseCurrentAudio() || _state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                _state.value = _state.value.copy(
                    playbackState = VoiceGuidePlaybackState.PAUSED,
                    isContinueReady = true
                )
            } else {
                audioManager.stopCurrentAudio()
            }
        }
    }

    /**
     * Advances ONLY when the user genuinely returned from launching Enable/Activate Android
     * IME system UI and the requested IME status was fulfilled. Returning from a plain app
     * minimize/reopen never triggers audio playback.
     */
    fun onExternalSystemSetupReturned(imeStatus: ImeStatus) {
        synchronized(stateLock) {
            val flow = pendingExternalSetupFlow
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            if (!_state.value.isGuideOpen || flow == ExternalSettingsFlowType.NONE) {
                return
            }
            val current = _state.value.currentStep
            when {
                flow == ExternalSettingsFlowType.IME_SETTINGS &&
                    current == VoiceGuideStep.ENABLE_KEYBOARD &&
                    imeStatus.isEnabled -> {
                    progressManager.markStepCompleted(current)
                    startStepLocked(VoiceGuideStep.ACTIVATE_KEYBOARD)
                }
                flow == ExternalSettingsFlowType.IME_PICKER &&
                    current == VoiceGuideStep.ACTIVATE_KEYBOARD &&
                    imeStatus.isSelected -> {
                    progressManager.markStepCompleted(current)
                    startStepLocked(VoiceGuideStep.SETUP_COMPLETE)
                }
                else -> Unit
            }
        }
    }

    /**
     * Handles app backgrounding / screen pause cleanly without resetting the current step.
     */
    fun onLifecyclePaused() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) {
                audioManager.stopCurrentAudio()
                return
            }
            if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                audioManager.pauseCurrentAudio()
                _state.value = _state.value.copy(
                    playbackState = VoiceGuidePlaybackState.PAUSED,
                    isContinueReady = true
                )
            }
        }
    }

    /**
     * Intentionally does NOT replay or auto-start audio on app resume/reopen so minimizing
     * and reopening the app produces zero unexpected playback.
     */
    fun onLifecycleResumed() {
        // Explicit no-op: resume never restarts or replays audio automatically.
    }

    fun release() {
        synchronized(stateLock) {
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            audioManager.release()
            _state.value = _state.value.copy(
                playbackState = if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                    VoiceGuidePlaybackState.PAUSED
                } else {
                    _state.value.playbackState
                }
            )
        }
    }

    private fun startStepLocked(step: VoiceGuideStep) {
        audioManager.stopCurrentAudio()
        val info = stepManager.describe(step)
        progressManager.markStepVisited(step)

        _state.value = _state.value.copy(
            isGuideOpen = true,
            currentStep = info.currentStep,
            stepIndex = info.stepIndex,
            totalSteps = info.totalSteps,
            progressFraction = info.progressFraction,
            playbackState = VoiceGuidePlaybackState.IDLE,
            isAudioMissing = false,
            isContinueReady = false,
            activeAudioFileName = step.audioFileName,
            errorMessage = null
        )

        audioManager.playStepAudio(
            step = step,
            callback = object : VoiceGuideAudioManager.EventCallback {
                override fun onAudioStarted(step: VoiceGuideStep) {
                    synchronized(stateLock) {
                        if (!_state.value.isGuideOpen || _state.value.currentStep != step) return
                        _state.value = _state.value.copy(
                            playbackState = VoiceGuidePlaybackState.PLAYING,
                            isAudioMissing = false,
                            isContinueReady = false,
                            activeAudioFileName = step.audioFileName,
                            errorMessage = null
                        )
                    }
                }

                override fun onAudioCompleted(step: VoiceGuideStep) {
                    synchronized(stateLock) {
                        if (!_state.value.isGuideOpen || _state.value.currentStep != step) return
                        progressManager.markStepCompleted(step)
                        _state.value = _state.value.copy(
                            playbackState = VoiceGuidePlaybackState.COMPLETED,
                            isAudioMissing = false,
                            isContinueReady = true,
                            activeAudioFileName = null,
                            errorMessage = null
                        )
                    }
                }

                override fun onAudioMissing(step: VoiceGuideStep) {
                    synchronized(stateLock) {
                        if (!_state.value.isGuideOpen || _state.value.currentStep != step) return
                        _state.value = _state.value.copy(
                            playbackState = VoiceGuidePlaybackState.ERROR,
                            isAudioMissing = true,
                            isContinueReady = true,
                            activeAudioFileName = null,
                            errorMessage = null
                        )
                    }
                }

                override fun onAudioError(step: VoiceGuideStep, message: String) {
                    synchronized(stateLock) {
                        if (!_state.value.isGuideOpen || _state.value.currentStep != step) return
                        _state.value = _state.value.copy(
                            playbackState = VoiceGuidePlaybackState.ERROR,
                            isAudioMissing = false,
                            isContinueReady = true,
                            activeAudioFileName = null,
                            errorMessage = message
                        )
                    }
                }

                override fun onAudioInterrupted(step: VoiceGuideStep) {
                    synchronized(stateLock) {
                        if (!_state.value.isGuideOpen || _state.value.currentStep != step) return
                        if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                            _state.value = _state.value.copy(
                                playbackState = VoiceGuidePlaybackState.PAUSED,
                                isContinueReady = true
                            )
                        }
                    }
                }
            }
        )
    }

    private fun finishAndCloseGuideLocked(markCompleted: Boolean) {
        audioManager.stopCurrentAudio()
        if (markCompleted) {
            progressManager.markGuideCompleted()
        }
        _state.value = _state.value.copy(
            isGuideOpen = false,
            playbackState = VoiceGuidePlaybackState.COMPLETED,
            isContinueReady = false,
            hasCompletedGuideBefore = progressManager.isGuideCompleted(),
            activeAudioFileName = null,
            errorMessage = null
        )
    }
}
