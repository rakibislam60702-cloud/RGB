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
 * - [VoiceGuideStepManager] for exact 6-step sequential flow (preserving visual navigation)
 * - [VoiceGuideAudioManager] for single-active-channel recorded MP3 playback with gapless
 *   preloading and zero TTS / zero fallback
 * - [VoiceGuideProgressManager] for persisted completion tracking
 *
 * Playback rules:
 * - Opening or restarting the guide always starts voice from `welcome.mp3`.
 * - The full 6-clip voice sequence loops continuously (`welcome` -> `enable` -> `activate` ->
 *   `setup_complete` -> `start_using` -> `effects` -> `welcome` -> ...) without forcibly changing
 *   the user's visual step card.
 * - Completing required keyboard setup (`isEnabled && isSelected` during an incomplete setup
 *   session), finishing the guide on Step 6, or pressing Skip stops voice playback immediately.
 * - Backgrounding pauses playback immediately (zero background voice); returning while the guide
 *   is still open and setup is incomplete resumes cleanly without spawning duplicate players.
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

    private var audioLoopStep: VoiceGuideStep = stepManager.stepAt(0)
    private var loopEnabled: Boolean = false
    private var sawIncompleteSetupInSession: Boolean = false
    private var setupCompletedDuringSession: Boolean = false
    private var pausedByLifecycle: Boolean = false
    private var pausedByAudioFocus: Boolean = false
    private var consecutiveErrorCount: Int = 0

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

    private val audioCallback = object : VoiceGuideAudioManager.EventCallback {
        override fun onAudioStarted(step: VoiceGuideStep) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                audioLoopStep = step
                consecutiveErrorCount = 0
                _state.value = _state.value.copy(
                    playbackState = VoiceGuidePlaybackState.PLAYING,
                    isAudioMissing = false,
                    activeAudioFileName = step.audioFileName,
                    errorMessage = null
                )
                queueNextLoopClipIfEligibleLocked(afterStep = step)
            }
        }

        override fun onAudioCompleted(step: VoiceGuideStep) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                val isCurrentVisualStep = _state.value.currentStep == step
                if (isCurrentVisualStep) {
                    progressManager.markStepCompleted(step)
                }

                if (canContinueLoopLocked()) {
                    val nextAudioStep = stepManager.nextLoopStep(step)
                    audioLoopStep = nextAudioStep
                    _state.value = _state.value.copy(
                        isContinueReady = _state.value.isContinueReady || isCurrentVisualStep,
                        isAudioMissing = false,
                        errorMessage = null
                    )
                    playAudioClipLocked(nextAudioStep)
                } else {
                    _state.value = _state.value.copy(
                        playbackState = VoiceGuidePlaybackState.COMPLETED,
                        isAudioMissing = false,
                        isContinueReady = true,
                        activeAudioFileName = null,
                        errorMessage = null
                    )
                }
            }
        }

        override fun onAudioTransitioned(completedStep: VoiceGuideStep, startedStep: VoiceGuideStep) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                val isCurrentVisualStep = _state.value.currentStep == completedStep
                if (isCurrentVisualStep) {
                    progressManager.markStepCompleted(completedStep)
                }
                if (!canContinueLoopLocked()) {
                    audioManager.stopCurrentAudio()
                    _state.value = _state.value.copy(
                        playbackState = VoiceGuidePlaybackState.COMPLETED,
                        isAudioMissing = false,
                        isContinueReady = true,
                        activeAudioFileName = null,
                        errorMessage = null
                    )
                    return
                }
                audioLoopStep = startedStep
                consecutiveErrorCount = 0
                _state.value = _state.value.copy(
                    playbackState = VoiceGuidePlaybackState.PLAYING,
                    isAudioMissing = false,
                    isContinueReady = _state.value.isContinueReady || isCurrentVisualStep,
                    activeAudioFileName = startedStep.audioFileName,
                    errorMessage = null
                )
                queueNextLoopClipIfEligibleLocked(afterStep = startedStep)
            }
        }

        override fun onAudioMissing(step: VoiceGuideStep) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                val isCurrentVisualStep = _state.value.currentStep == step
                consecutiveErrorCount++
                if (!isCurrentVisualStep &&
                    canContinueLoopLocked() &&
                    consecutiveErrorCount < stepManager.totalSteps
                ) {
                    val nextAudioStep = stepManager.nextLoopStep(step)
                    audioLoopStep = nextAudioStep
                    playAudioClipLocked(nextAudioStep)
                } else {
                    loopEnabled = false
                    _state.value = _state.value.copy(
                        playbackState = VoiceGuidePlaybackState.ERROR,
                        isAudioMissing = true,
                        isContinueReady = true,
                        activeAudioFileName = null,
                        errorMessage = null
                    )
                }
            }
        }

        override fun onAudioError(step: VoiceGuideStep, message: String) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                val isCurrentVisualStep = _state.value.currentStep == step
                consecutiveErrorCount++
                if (!isCurrentVisualStep &&
                    canContinueLoopLocked() &&
                    consecutiveErrorCount < stepManager.totalSteps
                ) {
                    val nextAudioStep = stepManager.nextLoopStep(step)
                    audioLoopStep = nextAudioStep
                    playAudioClipLocked(nextAudioStep)
                } else {
                    loopEnabled = false
                    _state.value = _state.value.copy(
                        playbackState = VoiceGuidePlaybackState.ERROR,
                        isAudioMissing = false,
                        isContinueReady = true,
                        activeAudioFileName = null,
                        errorMessage = message
                    )
                }
            }
        }

        override fun onAudioInterrupted(step: VoiceGuideStep) {
            synchronized(stateLock) {
                if (!_state.value.isGuideOpen) return
                if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                    pausedByAudioFocus = true
                    _state.value = _state.value.copy(
                        playbackState = VoiceGuidePlaybackState.PAUSED,
                        isContinueReady = true
                    )
                }
            }
        }
    }

    /**
     * Opens the guide starting at Step 1 (Welcome) and begins the continuous voice sequence from
     * `welcome.mp3`. Calling again while the guide is already open (for instance across
     * recomposition or configuration change) is a strict no-op unless [forceRestart] is true.
     */
    fun openGuide(
        forceRestart: Boolean = false,
        imeStatus: ImeStatus? = null
    ) {
        synchronized(stateLock) {
            if (_state.value.isGuideOpen && !forceRestart) {
                return
            }
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            pausedByLifecycle = false
            pausedByAudioFocus = false
            consecutiveErrorCount = 0
            setupCompletedDuringSession = false
            sawIncompleteSetupInSession = imeStatus == null || !(imeStatus.isEnabled && imeStatus.isSelected)
            loopEnabled = true
            progressManager.clearActiveSessionProgressForReplay()
            startVisualStepLocked(stepManager.stepAt(0), shouldPlayAudio = true)
        }
    }

    /**
     * Opens the guide only on first launch when it has never been completed before.
     */
    fun openGuideIfFirstLaunch(imeStatus: ImeStatus? = null) {
        synchronized(stateLock) {
            if (_state.value.isGuideOpen || progressManager.isGuideCompleted()) {
                return
            }
            openGuide(forceRestart = true, imeStatus = imeStatus)
        }
    }

    /**
     * Replays the current visual step's audio cleanly without restarting the guide.
     * If setup has not been completed during this session, looping continues from this step.
     */
    fun replayCurrentStep() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            pausedByLifecycle = false
            pausedByAudioFocus = false
            consecutiveErrorCount = 0
            val step = _state.value.currentStep
            loopEnabled = !setupCompletedDuringSession
            startVisualStepLocked(step, shouldPlayAudio = true)
        }
    }

    /**
     * Stops any currently playing audio synchronously and advances visually to the next step.
     * Never auto-advances visual steps on its own.
     */
    fun continueToNextStep() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            pausedByLifecycle = false
            pausedByAudioFocus = false
            audioManager.stopCurrentAudio()

            val current = _state.value.currentStep
            progressManager.markStepCompleted(current)

            val next = stepManager.nextStep(current)
            if (next != null) {
                val shouldPlay = !setupCompletedDuringSession
                loopEnabled = shouldPlay
                startVisualStepLocked(next, shouldPlayAudio = shouldPlay)
            } else {
                finishAndCloseGuideLocked(markCompleted = true)
            }
        }
    }

    /**
     * Immediately stops voice playback, cancels any queued loop clip, and closes the guide.
     */
    fun skipOrCloseGuide() {
        synchronized(stateLock) {
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            finishAndCloseGuideLocked(markCompleted = true)
        }
    }

    /**
     * Observes live IME setup state while the guide is open. The moment keyboard setup
     * transitions from incomplete to complete (`isEnabled && isSelected`), stops voice playback
     * immediately and disables further looping for this session.
     */
    fun onImeStatusUpdated(imeStatus: ImeStatus) {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            val isFullySetup = imeStatus.isEnabled && imeStatus.isSelected
            if (!isFullySetup) {
                sawIncompleteSetupInSession = true
                return
            }
            if (sawIncompleteSetupInSession && !setupCompletedDuringSession) {
                stopVoiceOnSetupCompleteLocked()
            }
        }
    }

    fun notifyLaunchingExternalSystemSetup(flowType: ExternalSettingsFlowType) {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            pendingExternalSetupFlow = flowType
            pausedByLifecycle = false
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
     * Handles returning from launching Enable/Activate Android IME system UI:
     * - When setup is complete (`isEnabled && isSelected` after incomplete setup), stops voice
     *   playback immediately and updates the visual confirmation step if applicable.
     * - When only Step 1 (Enable) succeeded, advances to Activate step and plays its audio.
     * - When the user backed out without finishing setup, resumes the voice loop cleanly.
     */
    fun onExternalSystemSetupReturned(imeStatus: ImeStatus) {
        synchronized(stateLock) {
            val flow = pendingExternalSetupFlow
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            if (!_state.value.isGuideOpen || flow == ExternalSettingsFlowType.NONE) {
                return
            }
            val current = _state.value.currentStep
            val isFullySetup = imeStatus.isEnabled && imeStatus.isSelected

            if (!isFullySetup) {
                sawIncompleteSetupInSession = true
            }

            when {
                isFullySetup && (sawIncompleteSetupInSession || flow == ExternalSettingsFlowType.IME_PICKER) -> {
                    if (current == VoiceGuideStep.ACTIVATE_KEYBOARD || current == VoiceGuideStep.ENABLE_KEYBOARD) {
                        progressManager.markStepCompleted(current)
                        val info = stepManager.describe(VoiceGuideStep.SETUP_COMPLETE)
                        _state.value = _state.value.copy(
                            currentStep = info.currentStep,
                            stepIndex = info.stepIndex,
                            totalSteps = info.totalSteps,
                            progressFraction = info.progressFraction
                        )
                    }
                    stopVoiceOnSetupCompleteLocked()
                }
                flow == ExternalSettingsFlowType.IME_SETTINGS &&
                    current == VoiceGuideStep.ENABLE_KEYBOARD &&
                    imeStatus.isEnabled -> {
                    progressManager.markStepCompleted(current)
                    pausedByLifecycle = false
                    pausedByAudioFocus = false
                    loopEnabled = true
                    startVisualStepLocked(VoiceGuideStep.ACTIVATE_KEYBOARD, shouldPlayAudio = true)
                }
                canContinueLoopLocked() && !pausedByAudioFocus -> {
                    pausedByLifecycle = false
                    resumeOrRestartLoopClipLocked()
                }
                else -> Unit
            }
        }
    }

    /**
     * Pauses playback immediately on app backgrounding / screen pause so zero background
     * voice ever plays when the user leaves the app.
     */
    fun onLifecyclePaused() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) {
                audioManager.stopCurrentAudio()
                return
            }
            if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                audioManager.pauseCurrentAudio()
                pausedByLifecycle = true
                _state.value = _state.value.copy(
                    playbackState = VoiceGuidePlaybackState.PAUSED,
                    isContinueReady = true
                )
            }
        }
    }

    /**
     * Resumes playback cleanly when returning to the foreground ONLY if the guide is still
     * open, setup is still incomplete, the user didn't pause via audio focus or external setup
     * flow, and the engine was previously paused by app backgrounding.
     */
    fun onLifecycleResumed() {
        synchronized(stateLock) {
            if (!_state.value.isGuideOpen) return
            if (!pausedByLifecycle) return
            if (pendingExternalSetupFlow != ExternalSettingsFlowType.NONE) return
            if (pausedByAudioFocus || !canContinueLoopLocked()) {
                pausedByLifecycle = false
                return
            }
            pausedByLifecycle = false
            resumeOrRestartLoopClipLocked()
        }
    }

    fun release() {
        synchronized(stateLock) {
            pendingExternalSetupFlow = ExternalSettingsFlowType.NONE
            pausedByLifecycle = false
            pausedByAudioFocus = false
            loopEnabled = false
            audioManager.release()
            _state.value = _state.value.copy(
                playbackState = if (_state.value.playbackState == VoiceGuidePlaybackState.PLAYING) {
                    VoiceGuidePlaybackState.PAUSED
                } else {
                    _state.value.playbackState
                },
                activeAudioFileName = null
            )
        }
    }

    private fun canContinueLoopLocked(): Boolean {
        return _state.value.isGuideOpen && loopEnabled && !setupCompletedDuringSession
    }

    private fun startVisualStepLocked(step: VoiceGuideStep, shouldPlayAudio: Boolean) {
        audioManager.stopCurrentAudio()
        audioLoopStep = step
        val info = stepManager.describe(step)
        progressManager.markStepVisited(step)

        _state.value = _state.value.copy(
            isGuideOpen = true,
            currentStep = info.currentStep,
            stepIndex = info.stepIndex,
            totalSteps = info.totalSteps,
            progressFraction = info.progressFraction,
            playbackState = if (shouldPlayAudio) VoiceGuidePlaybackState.IDLE else VoiceGuidePlaybackState.COMPLETED,
            isAudioMissing = false,
            isContinueReady = !shouldPlayAudio,
            activeAudioFileName = if (shouldPlayAudio) step.audioFileName else null,
            errorMessage = null
        )

        if (shouldPlayAudio) {
            playAudioClipLocked(step)
        }
    }

    private fun playAudioClipLocked(step: VoiceGuideStep) {
        audioLoopStep = step
        audioManager.playStepAudio(step = step, callback = audioCallback)
    }

    private fun queueNextLoopClipIfEligibleLocked(afterStep: VoiceGuideStep) {
        if (!canContinueLoopLocked()) return
        val nextStep = stepManager.nextLoopStep(afterStep)
        audioManager.queueNextStepAudio(nextStep = nextStep, callback = audioCallback)
    }

    private fun resumeOrRestartLoopClipLocked() {
        val resumed = audioManager.resumeCurrentAudio()
        if (resumed) {
            _state.value = _state.value.copy(
                playbackState = VoiceGuidePlaybackState.PLAYING,
                activeAudioFileName = audioLoopStep.audioFileName,
                errorMessage = null
            )
            queueNextLoopClipIfEligibleLocked(afterStep = audioLoopStep)
        } else {
            playAudioClipLocked(audioLoopStep)
        }
    }

    private fun stopVoiceOnSetupCompleteLocked() {
        setupCompletedDuringSession = true
        loopEnabled = false
        pausedByLifecycle = false
        pausedByAudioFocus = false
        audioManager.stopCurrentAudio()
        _state.value = _state.value.copy(
            playbackState = VoiceGuidePlaybackState.COMPLETED,
            isAudioMissing = false,
            isContinueReady = true,
            activeAudioFileName = null,
            errorMessage = null
        )
    }

    private fun finishAndCloseGuideLocked(markCompleted: Boolean) {
        loopEnabled = false
        pausedByLifecycle = false
        pausedByAudioFocus = false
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
