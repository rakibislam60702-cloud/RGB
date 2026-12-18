package com.example.engine

import com.example.model.ImeStatus
import com.example.ui.components.ExternalSettingsFlowType
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeVoiceGuidePlayerBackend(
    private val missingAssets: Set<String> = emptySet(),
    private val errorAssets: Set<String> = emptySet()
) : VoiceGuidePlayerBackend {

    val playCalls = mutableListOf<String>()
    var activeCount = 0
    var maxConcurrentActive = 0
    var stopCount = 0
    var pauseCount = 0
    var releaseCount = 0
    var isPaused = false

    private var currentAsset: String? = null
    private var currentToken: Long = -1L
    private var currentListener: VoiceGuidePlayerBackend.Listener? = null

    override fun playAsset(
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        if (activeCount > 0) {
            throw AssertionError("Attempted to start $assetPath while $currentAsset was still active!")
        }
        playCalls += assetPath
        if (assetPath in missingAssets) {
            listener.onAssetMissing(assetPath, token)
            return
        }
        if (assetPath in errorAssets) {
            listener.onPlaybackError(assetPath, token, "Decode failure")
            return
        }
        activeCount++
        maxConcurrentActive = maxOf(maxConcurrentActive, activeCount)
        isPaused = false
        currentAsset = assetPath
        currentToken = token
        currentListener = listener
        listener.onPlaybackStarted(assetPath, token)
    }

    override fun pause(): Boolean {
        pauseCount++
        return if (activeCount > 0 && !isPaused) {
            isPaused = true
            activeCount = 0
            true
        } else {
            false
        }
    }

    override fun stop() {
        stopCount++
        activeCount = 0
        isPaused = false
        currentAsset = null
        currentListener = null
        currentToken = -1L
    }

    override fun release() {
        releaseCount++
        stop()
    }

    fun simulateCompletion() {
        val asset = currentAsset ?: return
        val token = currentToken
        val listener = currentListener ?: return
        activeCount = 0
        isPaused = false
        currentAsset = null
        currentListener = null
        listener.onPlaybackCompleted(asset, token)
    }

    fun simulateAudioFocusLoss() {
        currentListener?.onExternalAudioFocusLost()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SmartVoiceGuideEngineTest {

    private fun createEngine(
        missingAssets: Set<String> = emptySet(),
        errorAssets: Set<String> = emptySet(),
        storage: InMemoryVoiceGuideProgressStorage = InMemoryVoiceGuideProgressStorage()
    ): Triple<VoiceGuideEngine, FakeVoiceGuidePlayerBackend, VoiceGuideProgressManager> {
        val backend = FakeVoiceGuidePlayerBackend(missingAssets = missingAssets, errorAssets = errorAssets)
        val audioManager = VoiceGuideAudioManager(backend)
        val progressManager = VoiceGuideProgressManager(storage)
        val engine = VoiceGuideEngine(VoiceGuideStepManager(), audioManager, progressManager)
        return Triple(engine, backend, progressManager)
    }

    @Test
    fun `all 6 required recorded mp3 clips exist under app assets voice_guide`() {
        val candidateDirs = listOf(
            File("app/src/main/assets/voice_guide"),
            File("src/main/assets/voice_guide")
        )
        val assetsDir = candidateDirs.firstOrNull { it.exists() && it.isDirectory }
            ?: throw AssertionError("Could not locate voice_guide asset directory from ${File(".").absolutePath}")

        val expectedFiles = listOf(
            "welcome.mp3",
            "enable_keyboard.mp3",
            "activate_keyboard.mp3",
            "setup_complete.mp3",
            "start_using.mp3",
            "effects.mp3"
        )
        expectedFiles.forEach { fileName ->
            val clip = File(assetsDir, fileName)
            assertTrue("Missing voice asset: ${clip.path}", clip.exists())
            assertTrue("Voice asset is empty: ${clip.path}", clip.length() > 1_000L)
        }
    }

    @Test
    fun `scenario 1 - open guide plays ONLY welcome mp3 and ignores duplicate open calls`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide()

        val state = engine.state.value
        assertTrue(state.isGuideOpen)
        assertEquals(VoiceGuideStep.WELCOME, state.currentStep)
        assertEquals(1, state.stepIndex + 1)
        assertEquals(6, state.totalSteps)
        assertEquals(VoiceGuidePlaybackState.PLAYING, state.playbackState)
        assertEquals(listOf("voice_guide/welcome.mp3"), backend.playCalls)
        assertEquals(1, backend.maxConcurrentActive)

        // Simulating recomposition / screen rotation / configuration recreation calling open again
        engine.openGuide()
        engine.openGuideIfFirstLaunch()

        assertEquals(listOf("voice_guide/welcome.mp3"), backend.playCalls)
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
    }

    @Test
    fun `scenario 2 - press Replay replays ONLY current step without restarting guide`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide()
        engine.continueToNextStep() // Step 2: ENABLE_KEYBOARD
        engine.continueToNextStep() // Step 3: ACTIVATE_KEYBOARD
        backend.simulateCompletion()

        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.COMPLETED, engine.state.value.playbackState)
        assertTrue(engine.state.value.isContinueReady)

        engine.replayCurrentStep()

        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals(
            listOf(
                "voice_guide/welcome.mp3",
                "voice_guide/enable_keyboard.mp3",
                "voice_guide/activate_keyboard.mp3",
                "voice_guide/activate_keyboard.mp3"
            ),
            backend.playCalls
        )
        assertEquals(1, backend.maxConcurrentActive)
    }

    @Test
    fun `scenario 3 - press Continue stops previous audio and advances 1-to-1 through all 6 steps without auto advance`() {
        val (engine, backend, _) = createEngine()
        val uiScope = TestScope(UnconfinedTestDispatcher())
        val uiController = VoiceGuideUIController(engine, uiScope)

        engine.openGuide()
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
        assertEquals("STEP 1 OF 6", "STEP ${uiController.uiState.value.stepNumber} OF ${uiController.uiState.value.totalSteps}")

        // Finishing audio marks completed and readies Continue, NEVER auto-advances
        backend.simulateCompletion()
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.COMPLETED, engine.state.value.playbackState)
        assertTrue(uiController.uiState.value.isContinueReady)

        val expectedSteps = listOf(
            VoiceGuideStep.ENABLE_KEYBOARD,
            VoiceGuideStep.ACTIVATE_KEYBOARD,
            VoiceGuideStep.SETUP_COMPLETE,
            VoiceGuideStep.START_USING,
            VoiceGuideStep.EFFECTS
        )

        expectedSteps.forEach { expected ->
            val stopsBefore = backend.stopCount
            uiController.onContinueClicked()
            assertTrue("Previous audio must be stopped before next step", backend.stopCount > stopsBefore)
            assertEquals(expected, engine.state.value.currentStep)
            assertEquals(expected.instructionText, uiController.uiState.value.synchronizedInstructionText)
            assertEquals(expected.highlightTarget, uiController.uiState.value.highlightTarget)
            assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        }

        assertEquals(
            listOf(
                "voice_guide/welcome.mp3",
                "voice_guide/enable_keyboard.mp3",
                "voice_guide/activate_keyboard.mp3",
                "voice_guide/setup_complete.mp3",
                "voice_guide/start_using.mp3",
                "voice_guide/effects.mp3"
            ),
            backend.playCalls
        )
        assertEquals(1, backend.maxConcurrentActive)
    }

    @Test
    fun `scenario 4 - rapid Replay and Continue taps never cause overlapping audio`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide()
        repeat(3) {
            engine.replayCurrentStep()
        }
        engine.continueToNextStep() // Step 2
        engine.replayCurrentStep()
        engine.continueToNextStep() // Step 3
        engine.replayCurrentStep()
        engine.replayCurrentStep()
        engine.continueToNextStep() // Step 4
        engine.continueToNextStep() // Step 5
        engine.replayCurrentStep()
        engine.continueToNextStep() // Step 6

        assertEquals(1, backend.maxConcurrentActive)
        assertEquals(VoiceGuideStep.EFFECTS, engine.state.value.currentStep)
        assertEquals("voice_guide/effects.mp3", backend.playCalls.last())
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
    }

    @Test
    fun `scenario 5 - minimize and reopen app causes zero unexpected audio playback`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide()
        engine.continueToNextStep() // Step 2 playing
        val playCountBeforeBackground = backend.playCalls.size

        engine.onLifecyclePaused()
        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)
        assertEquals(1, backend.pauseCount)

        // App reopened / resumed
        engine.onLifecycleResumed()
        engine.onExternalSystemSetupReturned(ImeStatus(isEnabled = false, isSelected = false))

        assertEquals(playCountBeforeBackground, backend.playCalls.size)
        assertEquals(VoiceGuideStep.ENABLE_KEYBOARD, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)
    }

    @Test
    fun `scenario 6 - finishing guide closes cleanly without restart and persists completion`() {
        val storage = InMemoryVoiceGuideProgressStorage()
        val (engine, backend, progressManager) = createEngine(storage = storage)

        engine.openGuide()
        repeat(5) {
            engine.continueToNextStep()
        }
        assertEquals(VoiceGuideStep.EFFECTS, engine.state.value.currentStep)

        val playCountBeforeFinish = backend.playCalls.size
        engine.continueToNextStep() // Finish Guide on Step 6

        assertFalse(engine.state.value.isGuideOpen)
        assertTrue(engine.state.value.hasCompletedGuideBefore)
        assertTrue(progressManager.isGuideCompleted())
        assertNull(engine.state.value.activeAudioFileName)
        assertEquals(playCountBeforeFinish, backend.playCalls.size)

        // Re-running first-launch check must stay closed and silent
        val (restartedEngine, restartedBackend, _) = createEngine(storage = storage)
        restartedEngine.openGuideIfFirstLaunch()
        assertFalse(restartedEngine.state.value.isGuideOpen)
        assertTrue(restartedBackend.playCalls.isEmpty())
    }

    @Test
    fun `scenario 7 - missing audio clip displays written instruction silently with no TTS fallback`() {
        val (engine, backend, _) = createEngine(
            missingAssets = setOf("voice_guide/activate_keyboard.mp3")
        )

        engine.openGuide()
        engine.continueToNextStep() // Step 2
        engine.continueToNextStep() // Step 3 (missing MP3)

        val state = engine.state.value
        assertTrue(state.isGuideOpen)
        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, state.currentStep)
        assertEquals(VoiceGuidePlaybackState.ERROR, state.playbackState)
        assertTrue(state.isAudioMissing)
        assertTrue(state.isContinueReady)
        assertTrue(state.currentStep.instructionText.isNotBlank())
        assertNull(state.activeAudioFileName)

        // Still allows user to Continue cleanly
        engine.continueToNextStep()
        assertEquals(VoiceGuideStep.SETUP_COMPLETE, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals("voice_guide/setup_complete.mp3", backend.playCalls.last())
    }

    @Test
    fun `external Android Settings and IME Picker return advances synchronized step cleanly`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide()
        engine.continueToNextStep() // Step 2: ENABLE_KEYBOARD

        engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_SETTINGS)
        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)

        // User enabled keyboard in Android Settings and returned
        engine.onExternalSystemSetupReturned(ImeStatus(isEnabled = true, isSelected = false))
        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, engine.state.value.currentStep)
        assertEquals("voice_guide/activate_keyboard.mp3", backend.playCalls.last())

        // User launches Default Keyboard Picker and picks Zara Keyboard
        engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_PICKER)
        engine.onExternalSystemSetupReturned(ImeStatus(isEnabled = true, isSelected = true))
        assertEquals(VoiceGuideStep.SETUP_COMPLETE, engine.state.value.currentStep)
        assertEquals("voice_guide/setup_complete.mp3", backend.playCalls.last())
    }

    @Test
    fun `external audio focus loss pauses step safely without restarting`() {
        val (engine, backend, _) = createEngine()
        engine.openGuide()
        backend.simulateAudioFocusLoss()

        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)
        assertTrue(engine.state.value.isContinueReady)
        assertEquals(1, backend.playCalls.size)
    }
}
