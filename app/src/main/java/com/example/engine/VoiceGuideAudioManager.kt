package com.example.engine

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * Abstraction over Android's single-active-channel native audio player so production uses
 * Android MediaPlayer reading from local `assets/voice_guide/` with gapless preloading,
 * while unit tests can verify concurrency, looping, rapid replay/continue, missing-asset
 * handling, lifecycle pause/resume, and zero-TTS fallback.
 */
interface VoiceGuidePlayerBackend {
    interface Listener {
        fun onPlaybackStarted(assetPath: String, token: Long)
        fun onPlaybackCompleted(assetPath: String, token: Long)
        fun onAssetMissing(assetPath: String, token: Long)
        fun onPlaybackError(assetPath: String, token: Long, message: String)
        fun onExternalAudioFocusLost()

        /**
         * Optional callback fired when a pre-prepared next clip starts gaplessly right as
         * the previous clip completes inside the audio engine, avoiding any stop/prepare gap.
         */
        fun onGaplessTransition(
            completedAssetPath: String,
            completedToken: Long,
            startedAssetPath: String,
            startedToken: Long
        ) {}
    }

    fun playAsset(assetPath: String, token: Long, listener: Listener)
    fun pause(): Boolean
    fun resume(): Boolean = false
    fun preloadAsset(assetPath: String) {}
    fun queueNextAsset(assetPath: String, nextToken: Long, listener: Listener): Boolean = false
    fun stop()
    fun release()
}

/**
 * Production local-asset MediaPlayer backend featuring:
 * - `USAGE_MEDIA` + `CONTENT_TYPE_SPEECH` so device media volume controls playback cleanly.
 * - Background single-thread executor so preparing local MP3 files never stutters the UI thread.
 * - At most ONE actively playing MediaPlayer at any instant.
 * - Pre-prepared standby next MediaPlayer attached via `setNextMediaPlayer(...)` for smooth,
 *   gapless transitions across the full 6-clip sequence and seamless loop-back to `welcome.mp3`.
 * - Synchronous token invalidation and full release on stop/skip/completion/destroy so zero
 *   background voice or leaked players can ever remain.
 */
class AndroidMediaPlayerVoiceBackend(
    context: Context
) : VoiceGuidePlayerBackend {

    private val appContext = context.applicationContext
    private val audioManager = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "voice-guide-audio").apply { isDaemon = true }
    }

    private val lock = Any()
    private val generation = AtomicLong(0L)

    private var activePlayer: MediaPlayer? = null
    private var activeAssetPath: String? = null
    private var activeToken: Long = -1L
    private var activeListener: VoiceGuidePlayerBackend.Listener? = null
    private var isPaused: Boolean = false

    private var queuedPlayer: MediaPlayer? = null
    private var queuedAssetPath: String? = null
    private var queuedToken: Long = -1L
    private var queuedAttached: Boolean = false

    private var preloadedPlayer: MediaPlayer? = null
    private var preloadedAssetPath: String? = null

    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus: Boolean = false
    private var isReleased: Boolean = false

    private val audioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val listener = synchronized(lock) { activeListener }
                listener?.onExternalAudioFocusLost()
            }
            // Allow transient ducking (e.g., short notification chime) without killing the guide loop.
        }
    }

    override fun playAsset(
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        val gen: Long
        val reusedPlayer: MediaPlayer?
        synchronized(lock) {
            if (isReleased) return
            gen = generation.incrementAndGet()
            stopActiveAndQueuedLocked()
            activeListener = listener
            activeAssetPath = assetPath
            activeToken = token
            isPaused = false

            reusedPlayer = if (preloadedAssetPath == assetPath && preloadedPlayer != null) {
                val p = preloadedPlayer
                preloadedPlayer = null
                preloadedAssetPath = null
                p
            } else {
                releasePlayerSafely(preloadedPlayer)
                preloadedPlayer = null
                preloadedAssetPath = null
                null
            }
        }

        submitTask {
            if (reusedPlayer != null) {
                startPreparedPlayer(gen, reusedPlayer, assetPath, token, listener)
            } else {
                prepareAndStartAsset(gen, assetPath, token, listener)
            }
        }
    }

    override fun preloadAsset(assetPath: String) {
        val gen = synchronized(lock) {
            if (isReleased) return
            if (preloadedAssetPath == assetPath && preloadedPlayer != null) return
            if (queuedAssetPath == assetPath && queuedPlayer != null) return
            generation.get()
        }

        submitTask {
            if (!isGenerationValid(gen)) return@submitTask
            val afd = openAssetFd(assetPath) ?: return@submitTask
            val player = createPreparedPlayer(afd, assetPath = assetPath) ?: return@submitTask
            synchronized(lock) {
                if (isReleased || generation.get() != gen) {
                    releasePlayerSafely(player)
                    return@submitTask
                }
                if (queuedAssetPath == assetPath && queuedPlayer != null) {
                    releasePlayerSafely(player)
                    return@submitTask
                }
                releasePlayerSafely(preloadedPlayer)
                preloadedPlayer = player
                preloadedAssetPath = assetPath
            }
        }
    }

    override fun queueNextAsset(
        assetPath: String,
        nextToken: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ): Boolean {
        val gen: Long
        val alreadyPreloaded: MediaPlayer?
        synchronized(lock) {
            if (isReleased || activePlayer == null || activeToken < 0L || isPaused) {
                return false
            }
            if (queuedAssetPath == assetPath && queuedToken == nextToken && queuedPlayer != null) {
                return true
            }
            clearQueuedLocked(detachFromActive = true)
            gen = generation.get()
            alreadyPreloaded = if (preloadedAssetPath == assetPath && preloadedPlayer != null) {
                val p = preloadedPlayer
                preloadedPlayer = null
                preloadedAssetPath = null
                p
            } else {
                null
            }
        }

        submitTask {
            if (!isGenerationValid(gen)) {
                releasePlayerSafely(alreadyPreloaded)
                return@submitTask
            }
            val nextPlayer = alreadyPreloaded ?: run {
                val afd = openAssetFd(assetPath) ?: return@submitTask
                createPreparedPlayer(afd, assetPath = assetPath) ?: return@submitTask
            }

            synchronized(lock) {
                val current = activePlayer
                if (isReleased || generation.get() != gen || current == null || isPaused) {
                    releasePlayerSafely(nextPlayer)
                    return@submitTask
                }
                attachPlayerListeners(nextPlayer, assetPath, nextToken, listener)
                val attached = runCatching {
                    current.setNextMediaPlayer(nextPlayer)
                    true
                }.getOrDefault(false)

                queuedPlayer = nextPlayer
                queuedAssetPath = assetPath
                queuedToken = nextToken
                queuedAttached = attached
            }
        }
        return true
    }

    override fun pause(): Boolean {
        synchronized(lock) {
            val player = activePlayer ?: return false
            clearQueuedLocked(detachFromActive = true)
            return runCatching {
                if (player.isPlaying) {
                    player.pause()
                    isPaused = true
                    abandonAudioFocusLocked()
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    override fun resume(): Boolean {
        synchronized(lock) {
            val player = activePlayer ?: return false
            if (!isPaused || isReleased) return false
            return runCatching {
                requestAudioFocusLocked()
                player.start()
                isPaused = false
                true
            }.getOrElse {
                abandonAudioFocusLocked()
                false
            }
        }
    }

    override fun stop() {
        synchronized(lock) {
            generation.incrementAndGet()
            stopActiveAndQueuedLocked()
            activeListener = null
        }
    }

    override fun release() {
        synchronized(lock) {
            isReleased = true
            generation.incrementAndGet()
            stopActiveAndQueuedLocked()
            releasePlayerSafely(preloadedPlayer)
            preloadedPlayer = null
            preloadedAssetPath = null
            activeListener = null
        }
        runCatching { executor.shutdownNow() }
    }

    private fun prepareAndStartAsset(
        gen: Long,
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        if (!isGenerationValid(gen)) return
        val afd = openAssetFd(assetPath)
        if (afd == null) {
            if (isGenerationValid(gen)) {
                synchronized(lock) {
                    if (generation.get() == gen) {
                        stopActiveAndQueuedLocked()
                    }
                }
                listener.onAssetMissing(assetPath, token)
            }
            return
        }

        val player = createPreparedPlayer(afd, assetPath = assetPath)
        if (player == null) {
            if (isGenerationValid(gen)) {
                synchronized(lock) {
                    if (generation.get() == gen) {
                        stopActiveAndQueuedLocked()
                    }
                }
                listener.onPlaybackError(assetPath, token, "Unable to prepare voice asset")
            }
            return
        }

        startPreparedPlayer(gen, player, assetPath, token, listener)
    }

    private fun startPreparedPlayer(
        gen: Long,
        player: MediaPlayer,
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        val started = synchronized(lock) {
            if (isReleased || generation.get() != gen) {
                releasePlayerSafely(player)
                return
            }
            requestAudioFocusLocked()
            activePlayer = player
            activeAssetPath = assetPath
            activeToken = token
            activeListener = listener
            isPaused = false
            attachPlayerListeners(player, assetPath, token, listener)
            runCatching {
                player.start()
                true
            }.getOrElse { error ->
                stopActiveAndQueuedLocked()
                listener.onPlaybackError(assetPath, token, error.message ?: "Unable to start voice asset")
                false
            }
        }
        if (started && isGenerationValid(gen)) {
            listener.onPlaybackStarted(assetPath, token)
        }
    }

    private fun attachPlayerListeners(
        player: MediaPlayer,
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        player.setOnCompletionListener { completedPlayer ->
            val transitionEvent = synchronized(lock) {
                if (isReleased || activePlayer !== completedPlayer || activeToken != token) {
                    return@setOnCompletionListener
                }
                val next = queuedPlayer
                val nextAsset = queuedAssetPath
                val nextTok = queuedToken
                val wasAttached = queuedAttached

                queuedPlayer = null
                queuedAssetPath = null
                queuedToken = -1L
                queuedAttached = false

                // Clear active references before releasing completed player.
                activePlayer = null
                activeAssetPath = null
                activeToken = -1L
                isPaused = false

                if (next != null && nextAsset != null && nextTok >= 0L) {
                    val nextRunning = runCatching {
                        if (!wasAttached || !next.isPlaying) {
                            next.start()
                        }
                        true
                    }.getOrDefault(false)

                    if (nextRunning) {
                        activePlayer = next
                        activeAssetPath = nextAsset
                        activeToken = nextTok
                        activeListener = listener
                        releasePlayerSafely(completedPlayer)
                        Triple(nextAsset, nextTok, true)
                    } else {
                        releasePlayerSafely(next)
                        releasePlayerSafely(completedPlayer)
                        abandonAudioFocusLocked()
                        null
                    }
                } else {
                    releasePlayerSafely(completedPlayer)
                    abandonAudioFocusLocked()
                    null
                }
            }

            if (transitionEvent != null) {
                val (startedAsset, startedToken, _) = transitionEvent
                listener.onGaplessTransition(
                    completedAssetPath = assetPath,
                    completedToken = token,
                    startedAssetPath = startedAsset,
                    startedToken = startedToken
                )
            } else {
                listener.onPlaybackCompleted(assetPath, token)
            }
        }

        player.setOnErrorListener { erroredPlayer, what, extra ->
            val shouldNotify = synchronized(lock) {
                if (isReleased || activePlayer !== erroredPlayer || activeToken != token) {
                    if (queuedPlayer === erroredPlayer) {
                        clearQueuedLocked(detachFromActive = true)
                    }
                    return@setOnErrorListener true
                }
                stopActiveAndQueuedLocked()
                true
            }
            if (shouldNotify) {
                listener.onPlaybackError(assetPath, token, "MediaPlayer error ($what/$extra)")
            }
            true
        }
    }

    private fun createPreparedPlayer(
        afd: AssetFileDescriptor,
        assetPath: String
    ): MediaPlayer? {
        val player = MediaPlayer()
        return runCatching {
            afd.use { descriptor ->
                player.setAudioAttributes(audioAttributes)
                player.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
            }
            player.isLooping = false
            player.prepare()
            player
        }.getOrElse {
            releasePlayerSafely(player)
            null
        }
    }

    private fun openAssetFd(assetPath: String): AssetFileDescriptor? {
        return runCatching { appContext.assets.openFd(assetPath) }.getOrNull()
    }

    private fun isGenerationValid(gen: Long): Boolean {
        return synchronized(lock) { !isReleased && generation.get() == gen }
    }

    private fun submitTask(task: () -> Unit) {
        runCatching {
            if (!executor.isShutdown) {
                executor.execute(task)
            }
        }
    }

    private fun stopActiveAndQueuedLocked() {
        clearQueuedLocked(detachFromActive = true)
        val existing = activePlayer
        activePlayer = null
        activeAssetPath = null
        activeToken = -1L
        isPaused = false
        releasePlayerSafely(existing)
        abandonAudioFocusLocked()
    }

    private fun clearQueuedLocked(detachFromActive: Boolean) {
        if (detachFromActive && queuedAttached) {
            runCatching { activePlayer?.setNextMediaPlayer(null) }
        }
        val q = queuedPlayer
        queuedPlayer = null
        queuedAssetPath = null
        queuedToken = -1L
        queuedAttached = false
        releasePlayerSafely(q)
    }

    private fun releasePlayerSafely(player: MediaPlayer?) {
        if (player == null) return
        runCatching {
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.setNextMediaPlayer(null)
            if (player.isPlaying) {
                player.stop()
            }
            player.reset()
            player.release()
        }
    }

    private fun requestAudioFocusLocked() {
        if (hasAudioFocus) return
        val am = audioManager ?: return
        runCatching {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttributes)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .setWillPauseWhenDucked(false)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocusLocked() {
        if (!hasAudioFocus) return
        val am = audioManager ?: return
        hasAudioFocus = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
    }
}

/**
 * Single-channel recorded voice manager enforcing:
 * - Zero Google TTS or Android TextToSpeech usage or fallback
 * - Stopping prior audio synchronously before starting any new clip
 * - Gapless preloading of the next clip in the sequence (including loop-back to `welcome.mp3`)
 * - Safe missing-asset signaling
 * - Lifecycle interruption / background pause & clean resume handling
 */
class VoiceGuideAudioManager(
    private val backend: VoiceGuidePlayerBackend
) {
    constructor(context: Context) : this(AndroidMediaPlayerVoiceBackend(context))

    interface EventCallback {
        fun onAudioStarted(step: VoiceGuideStep)
        fun onAudioCompleted(step: VoiceGuideStep)
        fun onAudioTransitioned(completedStep: VoiceGuideStep, startedStep: VoiceGuideStep) {
            onAudioCompleted(completedStep)
            onAudioStarted(startedStep)
        }
        fun onAudioMissing(step: VoiceGuideStep)
        fun onAudioError(step: VoiceGuideStep, message: String)
        fun onAudioInterrupted(step: VoiceGuideStep)
    }

    private val playbackToken = AtomicLong(0L)
    private val commandLock = Any()

    @Volatile
    private var activeToken: Long = -1L

    @Volatile
    private var currentActiveStep: VoiceGuideStep? = null

    @Volatile
    private var queuedToken: Long = -1L

    @Volatile
    private var queuedStep: VoiceGuideStep? = null

    @Volatile
    private var queuedCallback: EventCallback? = null

    fun playStepAudio(step: VoiceGuideStep, callback: EventCallback) {
        synchronized(commandLock) {
            // Invalidate all older callbacks and synchronously halt any active or queued clip
            val token = playbackToken.incrementAndGet()
            activeToken = token
            currentActiveStep = step
            clearQueuedStateLocked()
            backend.stop()

            backend.playAsset(
                assetPath = step.assetPath,
                token = token,
                listener = createListener(initialStep = step, initialCallback = callback)
            )
        }
    }

    /**
     * Preloads and attaches [nextStep] for gapless playback immediately after the currently
     * active clip finishes. Falls back silently to plain preload if the backend does not
     * support seamless chaining.
     */
    fun queueNextStepAudio(nextStep: VoiceGuideStep, callback: EventCallback) {
        synchronized(commandLock) {
            val currentStep = currentActiveStep ?: return
            if (activeToken < 0L) return
            val nextTok = playbackToken.incrementAndGet()
            val listener = createListener(initialStep = currentStep, initialCallback = callback)
            val queued = backend.queueNextAsset(
                assetPath = nextStep.assetPath,
                nextToken = nextTok,
                listener = listener
            )
            if (queued) {
                queuedToken = nextTok
                queuedStep = nextStep
                queuedCallback = callback
            } else {
                backend.preloadAsset(nextStep.assetPath)
            }
        }
    }

    fun preloadStepAudio(step: VoiceGuideStep) {
        synchronized(commandLock) {
            backend.preloadAsset(step.assetPath)
        }
    }

    fun pauseCurrentAudio(): Boolean {
        synchronized(commandLock) {
            clearQueuedStateLocked()
            return backend.pause()
        }
    }

    fun resumeCurrentAudio(): Boolean {
        synchronized(commandLock) {
            if (currentActiveStep == null || activeToken < 0L) return false
            return backend.resume()
        }
    }

    fun stopCurrentAudio() {
        synchronized(commandLock) {
            playbackToken.incrementAndGet()
            activeToken = -1L
            currentActiveStep = null
            clearQueuedStateLocked()
            backend.stop()
        }
    }

    fun release() {
        synchronized(commandLock) {
            playbackToken.incrementAndGet()
            activeToken = -1L
            currentActiveStep = null
            clearQueuedStateLocked()
            backend.release()
        }
    }

    private fun clearQueuedStateLocked() {
        queuedToken = -1L
        queuedStep = null
        queuedCallback = null
    }

    private fun createListener(
        initialStep: VoiceGuideStep,
        initialCallback: EventCallback
    ): VoiceGuidePlayerBackend.Listener = object : VoiceGuidePlayerBackend.Listener {

        private fun resolveStep(token: Long): Pair<VoiceGuideStep, EventCallback>? {
            return synchronized(commandLock) {
                when (token) {
                    activeToken -> (currentActiveStep ?: initialStep) to initialCallback
                    else -> null
                }
            }
        }

        override fun onPlaybackStarted(assetPath: String, token: Long) {
            val (step, cb) = resolveStep(token) ?: return
            cb.onAudioStarted(step)
        }

        override fun onPlaybackCompleted(assetPath: String, token: Long) {
            val completed = synchronized(commandLock) {
                if (token != activeToken) return
                val step = currentActiveStep ?: initialStep
                activeToken = -1L
                currentActiveStep = null
                clearQueuedStateLocked()
                step to initialCallback
            }
            completed.second.onAudioCompleted(completed.first)
        }

        override fun onGaplessTransition(
            completedAssetPath: String,
            completedToken: Long,
            startedAssetPath: String,
            startedToken: Long
        ) {
            val transition = synchronized(commandLock) {
                if (completedToken != activeToken || startedToken != queuedToken) return
                val prevStep = currentActiveStep ?: initialStep
                val nextStep = queuedStep ?: return
                val nextCb = queuedCallback ?: initialCallback
                activeToken = startedToken
                currentActiveStep = nextStep
                clearQueuedStateLocked()
                Triple(prevStep, nextStep, nextCb)
            }
            // Notify engine atomically so it updates loop state and pre-queues the following clip
            // without stopping the already-playing gapless clip.
            transition.third.onAudioTransitioned(transition.first, transition.second)
        }

        override fun onAssetMissing(assetPath: String, token: Long) {
            val missing = synchronized(commandLock) {
                if (token != activeToken) return
                val step = currentActiveStep ?: initialStep
                activeToken = -1L
                currentActiveStep = null
                clearQueuedStateLocked()
                step to initialCallback
            }
            missing.second.onAudioMissing(missing.first)
        }

        override fun onPlaybackError(assetPath: String, token: Long, message: String) {
            val errored = synchronized(commandLock) {
                if (token != activeToken) return
                val step = currentActiveStep ?: initialStep
                activeToken = -1L
                currentActiveStep = null
                clearQueuedStateLocked()
                step to initialCallback
            }
            errored.second.onAudioError(errored.first, message)
        }

        override fun onExternalAudioFocusLost() {
            val interrupted = synchronized(commandLock) {
                val step = currentActiveStep ?: return
                clearQueuedStateLocked()
                if (backend.pause()) {
                    step to initialCallback
                } else {
                    null
                }
            }
            interrupted?.second?.onAudioInterrupted(interrupted.first)
        }
    }
}
