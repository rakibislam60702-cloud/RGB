package com.example.engine

import com.example.model.ImeStatus
import com.example.ui.components.ExternalSettingsFlowType
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeVoiceGuidePlayerBackend(
    private val missingAssets: Set<String> = emptySet(),
    private val errorAssets: Set<String> = emptySet(),
    private val supportGaplessQueue: Boolean = false
) : VoiceGuidePlayerBackend {

    val playCalls = mutableListOf<String>()
    val preloadCalls = mutableListOf<String>()
    val queuedCalls = mutableListOf<String>()
    var activeCount = 0
    var maxConcurrentActive = 0
    var stopCount = 0
    var pauseCount = 0
    var resumeCount = 0
    var releaseCount = 0
    var isPaused = false

    private var currentAsset: String? = null
    private var currentToken: Long = -1L
    private var currentListener: VoiceGuidePlayerBackend.Listener? = null

    private var queuedAsset: String? = null
    private var queuedToken: Long = -1L
    private var queuedListener: VoiceGuidePlayerBackend.Listener? = null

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

    override fun preloadAsset(assetPath: String) {
        preloadCalls += assetPath
    }

    override fun queueNextAsset(
        assetPath: String,
        nextToken: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ): Boolean {
        if (!supportGaplessQueue) return false
        if (currentAsset == null || isPaused) return false
        queuedCalls += assetPath
        queuedAsset = assetPath
        queuedToken = nextToken
        queuedListener = listener
        return true
    }

    override fun pause(): Boolean {
        pauseCount++
        queuedAsset = null
        queuedToken = -1L
        queuedListener = null
        return if (activeCount > 0 && !isPaused) {
            isPaused = true
            activeCount = 0
            true
        } else {
            false
        }
    }

    override fun resume(): Boolean {
        resumeCount++
        return if (currentAsset != null && isPaused) {
            isPaused = false
            activeCount = 1
            maxConcurrentActive = maxOf(maxConcurrentActive, activeCount)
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
        queuedAsset = null
        queuedToken = -1L
        queuedListener = null
    }

    override fun release() {
        releaseCount++
        stop()
    }

    fun simulateCompletion() {
        val asset = currentAsset ?: return
        val token = currentToken
        val listener = currentListener ?: return
        val nextAsset = queuedAsset
        val nextToken = queuedToken
        val nextListener = queuedListener

        if (supportGaplessQueue && nextAsset != null && nextListener != null && nextToken >= 0L) {
            // Gapless swap: activeCount stays 1 (never 2, never a gap!)
            activeCount = 1
            maxConcurrentActive = maxOf(maxConcurrentActive, activeCount)
            isPaused = false
            currentAsset = nextAsset
            currentToken = nextToken
            currentListener = nextListener
            queuedAsset = null
            queuedToken = -1L
            queuedListener = null
            playCalls += nextAsset
            listener.onGaplessTransition(asset, token, nextAsset, nextToken)
        } else {
            activeCount = 0
            isPaused = false
            currentAsset = null
            currentListener = null
            currentToken = -1L
            listener.onPlaybackCompleted(asset, token)
        }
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
        supportGaplessQueue: Boolean = false,
        storage: InMemoryVoiceGuideProgressStorage = InMemoryVoiceGuideProgressStorage()
    ): Triple<VoiceGuideEngine, FakeVoiceGuidePlayerBackend, VoiceGuideProgressManager> {
        val backend = FakeVoiceGuidePlayerBackend(
            missingAssets = missingAssets,
            errorAssets = errorAssets,
            supportGaplessQueue = supportGaplessQueue
        )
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
            assertTrue("Voice asset is empty: ${clip.path}", clip.length() > 10_000L)
        }
    }

    @Test
    fun `opening guide starts at welcome mp3, preloads next clip, and ignores duplicate open calls`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))

        val state = engine.state.value
        assertTrue(state.isGuideOpen)
        assertEquals(VoiceGuideStep.WELCOME, state.currentStep)
        assertEquals(1, state.stepIndex + 1)
        assertEquals(6, state.totalSteps)
        assertEquals(VoiceGuidePlaybackState.PLAYING, state.playbackState)
        assertEquals(listOf("voice_guide/welcome.mp3"), backend.playCalls)
        assertEquals(listOf("voice_guide/enable_keyboard.mp3"), backend.preloadCalls)
        assertEquals(1, backend.maxConcurrentActive)

        // Simulating recomposition / screen rotation / configuration recreation calling open again
        engine.openGuide()
        engine.openGuideIfFirstLaunch()

        assertEquals(listOf("voice_guide/welcome.mp3"), backend.playCalls)
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
    }

    @Test
    fun `full 6-clip voice sequence loops continuously back to welcome without mutating visual step`() {
        val (engine, backend, _) = createEngine(supportGaplessQueue = false)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)

        // Play 3 full loops (18 clips total)
        repeat(17) {
            backend.simulateCompletion()
        }

        val expectedSingleCycle = listOf(
            "voice_guide/welcome.mp3",
            "voice_guide/enable_keyboard.mp3",
            "voice_guide/activate_keyboard.mp3",
            "voice_guide/setup_complete.mp3",
            "voice_guide/start_using.mp3",
            "voice_guide/effects.mp3"
        )
        assertEquals(expectedSingleCycle + expectedSingleCycle + expectedSingleCycle, backend.playCalls)
        assertEquals(1, backend.maxConcurrentActive)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals("effects.mp3", engine.state.value.activeAudioFileName)
        // Visual step stays unchanged while voice loops
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
        assertTrue(engine.state.value.isContinueReady)
        // Preload queued welcome.mp3 right after effects.mp3
        assertEquals("voice_guide/welcome.mp3", backend.preloadCalls.last())
    }

    @Test
    fun `gapless queue mode transitions cleanly across multiple loops with max 1 active player`() {
        val (engine, backend, _) = createEngine(supportGaplessQueue = true)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        assertEquals(listOf("voice_guide/enable_keyboard.mp3"), backend.queuedCalls)

        // Loop through 2 full cycles + wrap back to welcome.mp3
        repeat(12) {
            backend.simulateCompletion()
        }

        assertEquals(13, backend.playCalls.size)
        assertEquals("voice_guide/welcome.mp3", backend.playCalls.first())
        assertEquals("voice_guide/effects.mp3", backend.playCalls[5])
        assertEquals("voice_guide/welcome.mp3", backend.playCalls[6])
        assertEquals("voice_guide/effects.mp3", backend.playCalls[11])
        assertEquals("voice_guide/welcome.mp3", backend.playCalls[12])
        assertEquals(1, backend.maxConcurrentActive)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals("welcome.mp3", engine.state.value.activeAudioFileName)
    }

    @Test
    fun `completing setup stops voice loop immediately and prevents further looping`() {
        val (engine, backend, _) = createEngine(supportGaplessQueue = true)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        backend.simulateCompletion() // Now playing enable_keyboard.mp3
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)

        val playsBeforeComplete = backend.playCalls.size
        val stopsBeforeComplete = backend.stopCount

        engine.onImeStatusUpdated(ImeStatus(isEnabled = true, isSelected = true))

        assertTrue(backend.stopCount > stopsBeforeComplete)
        assertEquals(0, backend.activeCount)
        assertEquals(VoiceGuidePlaybackState.COMPLETED, engine.state.value.playbackState)
        assertNull(engine.state.value.activeAudioFileName)
        assertTrue(engine.state.value.isContinueReady)

        // Even if a delayed completion callback arrived, no loop clip starts
        backend.simulateCompletion()
        assertEquals(playsBeforeComplete, backend.playCalls.size)
    }

    @Test
    fun `pressing Skip stops voice immediately and closes guide`() {
        val (engine, backend, progressManager) = createEngine(supportGaplessQueue = true)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        backend.simulateCompletion()
        val playsBeforeSkip = backend.playCalls.size
        val stopsBeforeSkip = backend.stopCount

        engine.skipOrCloseGuide()

        assertFalse(engine.state.value.isGuideOpen)
        assertTrue(progressManager.isGuideCompleted())
        assertTrue(backend.stopCount > stopsBeforeSkip)
        assertEquals(0, backend.activeCount)
        assertNull(engine.state.value.activeAudioFileName)

        backend.simulateCompletion()
        assertEquals(playsBeforeSkip, backend.playCalls.size)
    }

    @Test
    fun `press Replay replays current step cleanly and keeps looping from it`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        engine.continueToNextStep() // Step 2: ENABLE_KEYBOARD
        engine.continueToNextStep() // Step 3: ACTIVATE_KEYBOARD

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
    fun `press Continue stops previous audio and advances 1-to-1 through all 6 steps`() {
        val (engine, backend, _) = createEngine()
        val uiScope = TestScope(UnconfinedTestDispatcher())
        val uiController = VoiceGuideUIController(engine, uiScope)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
        assertEquals("STEP 1 OF 6", "STEP ${uiController.uiState.value.stepNumber} OF ${uiController.uiState.value.totalSteps}")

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
    fun `rapid Replay and Continue taps never cause overlapping audio`() {
        val (engine, backend, _) = createEngine(supportGaplessQueue = true)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        repeat(3) { engine.replayCurrentStep() }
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
    fun `app background pauses audio immediately and foreground resume restores incomplete loop without duplicating players`() {
        val (engine, backend, _) = createEngine(supportGaplessQueue = true)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        engine.continueToNextStep() // Step 2 playing
        val playCountBeforeBackground = backend.playCalls.size

        engine.onLifecyclePaused()
        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)
        assertEquals(1, backend.pauseCount)
        assertEquals(0, backend.activeCount)

        // Foreground resume while guide is open & setup incomplete resumes existing player
        engine.onLifecycleResumed()
        assertEquals(1, backend.resumeCount)
        assertEquals(playCountBeforeBackground, backend.playCalls.size)
        assertEquals(VoiceGuideStep.ENABLE_KEYBOARD, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals(1, backend.maxConcurrentActive)

        // Completing setup while paused in background keeps audio silent on resume
        engine.onLifecyclePaused()
        engine.onImeStatusUpdated(ImeStatus(isEnabled = true, isSelected = true))
        engine.onLifecycleResumed()
        assertEquals(VoiceGuidePlaybackState.COMPLETED, engine.state.value.playbackState)
        assertEquals(0, backend.activeCount)
    }

    @Test
    fun `finishing guide closes cleanly without restart and persists completion`() {
        val storage = InMemoryVoiceGuideProgressStorage()
        val (engine, backend, progressManager) = createEngine(storage = storage)

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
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

        val (restartedEngine, restartedBackend, _) = createEngine(storage = storage)
        restartedEngine.openGuideIfFirstLaunch()
        assertFalse(restartedEngine.state.value.isGuideOpen)
        assertTrue(restartedBackend.playCalls.isEmpty())
    }

    @Test
    fun `missing audio clip displays written instruction silently with no TTS fallback`() {
        val (engine, backend, _) = createEngine(
            missingAssets = setOf("voice_guide/activate_keyboard.mp3")
        )

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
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

        engine.continueToNextStep()
        assertEquals(VoiceGuideStep.SETUP_COMPLETE, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals("voice_guide/setup_complete.mp3", backend.playCalls.last())
    }

    @Test
    fun `external Android Settings and IME Picker return advances to setup complete and stops voice immediately`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        engine.continueToNextStep() // Step 2: ENABLE_KEYBOARD

        engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_SETTINGS)
        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)

        // User enabled keyboard in Android Settings and returned
        engine.onExternalSystemSetupReturned(ImeStatus(isEnabled = true, isSelected = false))
        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, engine.state.value.currentStep)
        assertEquals("voice_guide/activate_keyboard.mp3", backend.playCalls.last())
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)

        // User picks Zara Keyboard in Default Keyboard Picker -> Setup Complete -> voice stops immediately
        engine.notifyLaunchingExternalSystemSetup(ExternalSettingsFlowType.IME_PICKER)
        engine.onExternalSystemSetupReturned(ImeStatus(isEnabled = true, isSelected = true))
        assertEquals(VoiceGuideStep.SETUP_COMPLETE, engine.state.value.currentStep)
        assertEquals(VoiceGuidePlaybackState.COMPLETED, engine.state.value.playbackState)
        assertNull(engine.state.value.activeAudioFileName)
        assertEquals(0, backend.activeCount)
    }

    @Test
    fun `external audio focus loss pauses cleanly without restarting`() {
        val (engine, backend, _) = createEngine()
        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        backend.simulateAudioFocusLoss()

        assertEquals(VoiceGuidePlaybackState.PAUSED, engine.state.value.playbackState)
        assertTrue(engine.state.value.isContinueReady)
        assertEquals(1, backend.playCalls.size)
        assertEquals(0, backend.activeCount)
    }

    @Test
    fun `restart guide always starts from welcome mp3`() {
        val (engine, backend, _) = createEngine()

        engine.openGuide(imeStatus = ImeStatus(isEnabled = false, isSelected = false))
        engine.continueToNextStep()
        engine.continueToNextStep()
        assertEquals(VoiceGuideStep.ACTIVATE_KEYBOARD, engine.state.value.currentStep)

        engine.openGuide(forceRestart = true, imeStatus = ImeStatus(isEnabled = false, isSelected = false))

        assertEquals(VoiceGuideStep.WELCOME, engine.state.value.currentStep)
        assertEquals("voice_guide/welcome.mp3", backend.playCalls.last())
        assertEquals(VoiceGuidePlaybackState.PLAYING, engine.state.value.playbackState)
        assertEquals(1, backend.maxConcurrentActive)
    }
}
