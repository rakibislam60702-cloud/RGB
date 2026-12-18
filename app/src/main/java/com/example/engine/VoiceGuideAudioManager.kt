package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import java.util.concurrent.atomic.AtomicLong

/**
 * Abstraction over Android's single-instance native audio player so production uses
 * Android MediaPlayer reading from `assets/voice_guide/` while unit tests can verify
 * concurrency, rapid replay/continue, missing-asset handling, and zero-TTS fallback.
 */
interface VoiceGuidePlayerBackend {
    interface Listener {
        fun onPlaybackStarted(assetPath: String, token: Long)
        fun onPlaybackCompleted(assetPath: String, token: Long)
        fun onAssetMissing(assetPath: String, token: Long)
        fun onPlaybackError(assetPath: String, token: Long, message: String)
        fun onExternalAudioFocusLost()
    }

    fun playAsset(assetPath: String, token: Long, listener: Listener)
    fun pause(): Boolean
    fun stop()
    fun release()
}

class AndroidMediaPlayerVoiceBackend(
    context: Context
) : VoiceGuidePlayerBackend {

    private val appContext = context.applicationContext
    private val audioManager = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private var mediaPlayer: MediaPlayer? = null
    private var activeListener: VoiceGuidePlayerBackend.Listener? = null
    private var focusRequest: AudioFocusRequest? = null
    private val lock = Any()

    private val audioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                activeListener?.onExternalAudioFocusLost()
            }
        }
    }

    override fun playAsset(
        assetPath: String,
        token: Long,
        listener: VoiceGuidePlayerBackend.Listener
    ) {
        synchronized(lock) {
            stopLocked()
            activeListener = listener

            val afd = runCatching { appContext.assets.openFd(assetPath) }.getOrNull()
            if (afd == null) {
                listener.onAssetMissing(assetPath, token)
                return
            }

            requestAudioFocusLocked()
            val player = MediaPlayer()
            mediaPlayer = player

            val started = runCatching {
                afd.use { descriptor ->
                    player.setAudioAttributes(audioAttributes)
                    player.setDataSource(
                        descriptor.fileDescriptor,
                        descriptor.startOffset,
                        descriptor.length
                    )
                }
                player.isLooping = false
                player.setOnCompletionListener {
                    synchronized(lock) {
                        releaseLocked()
                        abandonAudioFocusLocked()
                    }
                    listener.onPlaybackCompleted(assetPath, token)
                }
                player.setOnErrorListener { _, what, extra ->
                    synchronized(lock) {
                        releaseLocked()
                        abandonAudioFocusLocked()
                    }
                    listener.onPlaybackError(assetPath, token, "MediaPlayer error ($what/$extra)")
                    true
                }
                player.prepare()
                listener.onPlaybackStarted(assetPath, token)
                player.start()
                true
            }.getOrElse { error ->
                releaseLocked()
                abandonAudioFocusLocked()
                listener.onPlaybackError(assetPath, token, error.message ?: "Unable to play voice asset")
                false
            }

            if (!started) {
                releaseLocked()
            }
        }
    }

    override fun pause(): Boolean {
        synchronized(lock) {
            val player = mediaPlayer ?: return false
            return runCatching {
                if (player.isPlaying) {
                    player.pause()
                    abandonAudioFocusLocked()
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    override fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    override fun release() {
        synchronized(lock) {
            stopLocked()
            activeListener = null
        }
    }

    private fun stopLocked() {
        releaseLocked()
        abandonAudioFocusLocked()
    }

    private fun releaseLocked() {
        val existing = mediaPlayer
        mediaPlayer = null
        if (existing != null) {
            runCatching {
                existing.setOnCompletionListener(null)
                existing.setOnErrorListener(null)
                if (existing.isPlaying) {
                    existing.stop()
                }
                existing.reset()
                existing.release()
            }
        }
    }

    private fun requestAudioFocusLocked() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttributes)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .setWillPauseWhenDucked(true)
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
        }
    }

    private fun abandonAudioFocusLocked() {
        val am = audioManager ?: return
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
 * - Stopping prior audio before starting any new clip
 * - Safe missing-asset signaling
 * - Lifecycle interruption / background pause handling
 */
class VoiceGuideAudioManager(
    private val backend: VoiceGuidePlayerBackend
) {
    constructor(context: Context) : this(AndroidMediaPlayerVoiceBackend(context))

    interface EventCallback {
        fun onAudioStarted(step: VoiceGuideStep)
        fun onAudioCompleted(step: VoiceGuideStep)
        fun onAudioMissing(step: VoiceGuideStep)
        fun onAudioError(step: VoiceGuideStep, message: String)
        fun onAudioInterrupted(step: VoiceGuideStep)
    }

    private val playbackToken = AtomicLong(0L)
    private val commandLock = Any()
    @Volatile
    private var currentActiveStep: VoiceGuideStep? = null

    fun playStepAudio(step: VoiceGuideStep, callback: EventCallback) {
        synchronized(commandLock) {
            // Invalidate all older callbacks and synchronously halt any currently playing clip
            val token = playbackToken.incrementAndGet()
            backend.stop()
            currentActiveStep = step

            backend.playAsset(
                assetPath = step.assetPath,
                token = token,
                listener = object : VoiceGuidePlayerBackend.Listener {
                    override fun onPlaybackStarted(assetPath: String, token: Long) {
                        if (token == playbackToken.get()) {
                            callback.onAudioStarted(step)
                        }
                    }

                    override fun onPlaybackCompleted(assetPath: String, token: Long) {
                        if (token == playbackToken.get()) {
                            currentActiveStep = null
                            callback.onAudioCompleted(step)
                        }
                    }

                    override fun onAssetMissing(assetPath: String, token: Long) {
                        if (token == playbackToken.get()) {
                            currentActiveStep = null
                            callback.onAudioMissing(step)
                        }
                    }

                    override fun onPlaybackError(assetPath: String, token: Long, message: String) {
                        if (token == playbackToken.get()) {
                            currentActiveStep = null
                            callback.onAudioError(step, message)
                        }
                    }

                    override fun onExternalAudioFocusLost() {
                        val interruptedStep = currentActiveStep ?: return
                        if (pauseCurrentAudio()) {
                            callback.onAudioInterrupted(interruptedStep)
                        }
                    }
                }
            )
        }
    }

    fun pauseCurrentAudio(): Boolean {
        synchronized(commandLock) {
            return backend.pause()
        }
    }

    fun stopCurrentAudio() {
        synchronized(commandLock) {
            playbackToken.incrementAndGet()
            currentActiveStep = null
            backend.stop()
        }
    }

    fun release() {
        synchronized(commandLock) {
            playbackToken.incrementAndGet()
            currentActiveStep = null
            backend.release()
        }
    }
}
