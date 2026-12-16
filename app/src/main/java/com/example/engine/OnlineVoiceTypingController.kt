package com.example.engine

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.LanguageCatalog
import com.example.permissions.MicrophonePermissionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * Direct same-language & Voice-to-Banglish controller backed by Android's `SpeechRecognizer`
 * with real microphone RMS audio reactivity and six discrete visualizer lifecycle states:
 * - [MicAnimationState.MIC_OFF]: Capsule hidden, zero background animation.
 * - [MicAnimationState.MIC_IDLE]: Black capsule with electric cyan icon & subtle breathing glow.
 * - [MicAnimationState.LISTENING]: Audio-reactive vertical rounded bars driven by real RMS input.
 * - [MicAnimationState.PROCESSING]: Subtle violet light sweep while speech finalizes.
 * - [MicAnimationState.SUCCESS]: Brief emerald glow pulse on completion before returning to idle/closed.
 * - [MicAnimationState.MIC_CLOSED]: Smooth slide-left and fade-out exit before returning to [MicAnimationState.MIC_OFF].
 */
class OnlineVoiceTypingController(
    private val context: Context,
    private val onStateChanged: (VoiceListeningState) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onAudioAmplitudeChanged: ((Float) -> Unit)? = null
) {
    enum class MicAnimationState {
        MIC_OFF,
        MIC_IDLE,
        LISTENING,
        PROCESSING,
        SUCCESS,
        MIC_CLOSED
    }

    enum class VoiceLocale(val tag: String, val badge: String, val displayLabel: String) {
        BANGLISH_IN("bn-IN", "বাংলিশ", "বাংলিশ (BN-EN)"),
        BENGALI_BD("bn-BD", "বাংলা", "বাংলা (BD)"),
        BENGALI_IN("bn-IN", "বাংলা", "বাংলা (IN)"),
        ENGLISH_IN("en-IN", "EN", "English"),
        HINDI_IN("hi-IN", "हिन्दी", "हिन्दी"),
        ARABIC_SA("ar-SA", "العربية", "العربية"),
        URDU_PK("ur-PK", "اردو", "اردو");

        val isBengali: Boolean
            get() = this == BENGALI_BD || this == BENGALI_IN || this == BANGLISH_IN

        val isBanglish: Boolean
            get() = this == BANGLISH_IN

        val isHindi: Boolean
            get() = this == HINDI_IN
    }

    data class VoiceListeningState(
        val isListening: Boolean = false,
        val isLockedContinuous: Boolean = false,
        val locale: VoiceLocale = VoiceLocale.ENGLISH_IN,
        val partialTranscript: String = "",
        val errorMessage: String? = null,
        val animationState: MicAnimationState = MicAnimationState.MIC_OFF
    ) {
        val isVisualizerActive: Boolean
            get() = animationState != MicAnimationState.MIC_OFF
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager: AudioManager? =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _audioAmplitudeFlow = MutableStateFlow(0f)
    val audioAmplitudeFlow: StateFlow<Float> = _audioAmplitudeFlow.asStateFlow()

    private val sessionLock = Any()
    private var speechRecognizer: SpeechRecognizer? = null
    private var currentLocale: VoiceLocale = VoiceLocale.ENGLISH_IN
    private var currentAnimationState: MicAnimationState = MicAnimationState.MIC_OFF
    @Volatile
    private var isListening = false
    @Volatile
    private var isLockedContinuous = false
    @Volatile
    private var isUserStopped = false
    private var triedBnFallback = false
    private var banglishRecognitionTag: String = "bn-IN"
    private var lastEmittedPartial = ""
    private var systemBeepMuted = false
    private var currentSmoothedAmplitude = 0f

    private val unmuteRunnable = Runnable { unmuteSystemBeepIfNeeded() }
    private val continuousRestartRunnable = Runnable {
        if (isLockedContinuous && !isUserStopped && hasAudioPermission()) {
            startSessionInternal(playChime = false)
        }
    }
    private val silenceDecayRunnable = object : Runnable {
        override fun run() {
            if (currentSmoothedAmplitude > 0.005f) {
                currentSmoothedAmplitude *= 0.52f
                if (currentSmoothedAmplitude < 0.01f) currentSmoothedAmplitude = 0f
                publishAmplitude(currentSmoothedAmplitude)
                if (currentSmoothedAmplitude > 0f && isListening) {
                    mainHandler.postDelayed(this, 60L)
                }
            }
        }
    }
    private val successAdvanceRunnable = Runnable {
        if (isUserStopped) return@Runnable
        if (isLockedContinuous) {
            scheduleContinuousRestart()
        } else {
            beginCloseTransition()
        }
    }
    private val closeFinishRunnable = Runnable {
        if (currentAnimationState == MicAnimationState.MIC_CLOSED) {
            currentAnimationState = MicAnimationState.MIC_OFF
            publishState(isListening = false, errorMessage = null)
        }
    }

    fun hasAudioPermission(): Boolean {
        return MicrophonePermissionManager.hasPermission(context)
    }

    fun isAvailable(): Boolean = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false)

    fun getCurrentLocale(): VoiceLocale = currentLocale

    fun isCurrentlyListening(): Boolean = isListening || isLockedContinuous

    fun isContinuousLocked(): Boolean = isLockedContinuous

    fun startListening(locale: VoiceLocale, lockedContinuous: Boolean = false) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { startListening(locale, lockedContinuous) }
            return
        }
        synchronized(sessionLock) {
            cancelLifecycleRunnables()
            val permState = MicrophonePermissionManager.evaluateState(context)
            if (permState != MicrophonePermissionManager.MicPermissionState.GRANTED) {
                stopInternal()
                isLockedContinuous = false
                isListening = false
                currentAnimationState = MicAnimationState.MIC_OFF
                resetAmplitude()
                unmuteSystemBeepIfNeeded()
                publishState(
                    isListening = false,
                    locale = locale,
                    errorMessage = MicrophonePermissionManager.getUserMessage(permState)
                )
                return
            }

            if (!isAvailable()) {
                isLockedContinuous = false
                isListening = false
                currentAnimationState = MicAnimationState.MIC_OFF
                resetAmplitude()
                unmuteSystemBeepIfNeeded()
                publishState(
                    isListening = false,
                    locale = locale,
                    errorMessage = "Google Speech Recognition service unavailable"
                )
                return
            }

            isUserStopped = false
            currentLocale = locale
            isLockedContinuous = lockedContinuous
            lastEmittedPartial = ""
            triedBnFallback = false
            banglishRecognitionTag = "bn-IN"
            resetAmplitude()

            currentAnimationState = MicAnimationState.MIC_IDLE
            startSessionInternal(playChime = true)
        }
    }

    /**
     * Upgrades an already-active listening session into Hands-Free Continuous Lock
     * without re-playing the start chime or dropping the active stream.
     */
    fun upgradeToContinuousLock() {
        if (!isListening || isUserStopped) return
        if (!isLockedContinuous) {
            isLockedContinuous = true
            publishState(isListening = true, partial = lastEmittedPartial)
        }
    }

    private fun startSessionInternal(playChime: Boolean) {
        stopInternal()

        muteSystemBeepBriefly(durationMs = 450L)
        if (playChime) {
            playSubtleStartChime()
        }

        val recognizer = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: SecurityException) {
            val revState = MicrophonePermissionManager.onSecurityExceptionOrRevoked(context)
            handleStartFailure(MicrophonePermissionManager.getUserMessage(revState))
            return
        } catch (_: Throwable) {
            null
        }
        if (recognizer == null) {
            handleStartFailure("Unable to initialize voice recognizer")
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isUserStopped) return
                isListening = true
                if (currentAnimationState == MicAnimationState.MIC_OFF ||
                    currentAnimationState == MicAnimationState.MIC_CLOSED ||
                    currentAnimationState == MicAnimationState.SUCCESS
                ) {
                    currentAnimationState = MicAnimationState.MIC_IDLE
                }
                publishState(isListening = true, partial = "")
            }

            override fun onBeginningOfSpeech() {
                if (isUserStopped) return
                if (currentAnimationState == MicAnimationState.MIC_IDLE) {
                    currentAnimationState = MicAnimationState.LISTENING
                    publishState(isListening = true, partial = lastEmittedPartial)
                }
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (isUserStopped || !isListening) return
                val rawNorm = normalizeRmsDb(rmsdB)
                currentSmoothedAmplitude = if (rawNorm >= currentSmoothedAmplitude) {
                    currentSmoothedAmplitude + (rawNorm - currentSmoothedAmplitude) * 0.62f
                } else {
                    currentSmoothedAmplitude + (rawNorm - currentSmoothedAmplitude) * 0.28f
                }
                if (currentSmoothedAmplitude < 0.01f) currentSmoothedAmplitude = 0f
                publishAmplitude(currentSmoothedAmplitude)

                mainHandler.removeCallbacks(silenceDecayRunnable)
                if (currentSmoothedAmplitude > 0f) {
                    mainHandler.postDelayed(silenceDecayRunnable, 220L)
                }

                if (rawNorm > 0.045f && currentAnimationState == MicAnimationState.MIC_IDLE) {
                    currentAnimationState = MicAnimationState.LISTENING
                    publishState(isListening = true, partial = lastEmittedPartial)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (isUserStopped) return
                muteSystemBeepBriefly(durationMs = 420L)
                resetAmplitude()
                if (!isLockedContinuous) {
                    isListening = false
                }
                if (currentAnimationState == MicAnimationState.LISTENING ||
                    currentAnimationState == MicAnimationState.MIC_IDLE
                ) {
                    currentAnimationState = MicAnimationState.PROCESSING
                    publishState(isListening = isLockedContinuous, partial = lastEmittedPartial)
                }
            }

            override fun onError(error: Int) {
                if (isUserStopped) return
                muteSystemBeepBriefly(durationMs = 360L)
                resetAmplitude()

                // Automatic bn-IN <-> bn-BD fallback if speech engine doesn't support one regional Bengali tag
                if ((currentLocale == VoiceLocale.BENGALI_IN ||
                        currentLocale == VoiceLocale.BENGALI_BD ||
                        currentLocale == VoiceLocale.BANGLISH_IN) &&
                    !triedBnFallback &&
                    (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
                ) {
                    triedBnFallback = true
                    if (currentLocale == VoiceLocale.BANGLISH_IN) {
                        banglishRecognitionTag = if (banglishRecognitionTag == "bn-IN") "bn-BD" else "bn-IN"
                    } else {
                        currentLocale = if (currentLocale == VoiceLocale.BENGALI_IN) {
                            VoiceLocale.BENGALI_BD
                        } else {
                            VoiceLocale.BENGALI_IN
                        }
                    }
                    startSessionInternal(playChime = false)
                    return
                }

                // Salvage accurate partial speech before timeout/no-match
                if (lastEmittedPartial.isNotBlank() &&
                    (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                ) {
                    val salvaged = lastEmittedPartial
                    lastEmittedPartial = ""
                    onFinalText(salvaged)
                    triggerSuccessState()
                    return
                }

                lastEmittedPartial = ""

                // In Hands-Free Continuous Lock mode, seamlessly keep listening across silences/pauses
                if (isLockedContinuous &&
                    error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                    error != SpeechRecognizer.ERROR_NETWORK &&
                    error != SpeechRecognizer.ERROR_NETWORK_TIMEOUT &&
                    hasAudioPermission()
                ) {
                    stopInternal()
                    scheduleContinuousRestart()
                    return
                }

                isListening = false
                isLockedContinuous = false
                stopInternal()
                unmuteSystemBeepIfNeeded()
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network required for online voice typing"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        val revState = MicrophonePermissionManager.onSecurityExceptionOrRevoked(context)
                        MicrophonePermissionManager.getUserMessage(revState)
                    }
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap mic to retry"
                    else -> "Voice typing paused — tap mic to retry"
                }
                if (currentAnimationState != MicAnimationState.MIC_OFF) {
                    currentAnimationState = MicAnimationState.MIC_CLOSED
                    publishState(isListening = false, partial = "", errorMessage = msg)
                    mainHandler.removeCallbacks(closeFinishRunnable)
                    mainHandler.postDelayed(closeFinishRunnable, 300L)
                } else {
                    publishState(isListening = false, partial = "", errorMessage = msg)
                }
            }

            override fun onResults(results: Bundle?) {
                if (isUserStopped) return
                muteSystemBeepBriefly(durationMs = 360L)
                resetAmplitude()

                val rawText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull { !it.isNullOrBlank() }
                    ?.trim()
                    .orEmpty()

                val finalFormatted = if (rawText.isNotEmpty()) {
                    transformTranscript(rawText)
                } else {
                    lastEmittedPartial
                }
                lastEmittedPartial = ""

                if (finalFormatted.isNotEmpty()) {
                    onFinalText(finalFormatted)
                    triggerSuccessState()
                } else if (isLockedContinuous) {
                    scheduleContinuousRestart()
                } else {
                    isListening = false
                    stopInternal()
                    beginCloseTransition()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isUserStopped) return
                val rawPartial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull { !it.isNullOrBlank() }
                    ?.trim()
                    .orEmpty()
                if (rawPartial.isNotEmpty()) {
                    val formatted = transformTranscript(rawPartial)
                    lastEmittedPartial = formatted
                    onPartialText(formatted)
                    currentAnimationState = MicAnimationState.LISTENING
                    publishState(isListening = true, partial = formatted)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val recognitionTag = if (currentLocale == VoiceLocale.BANGLISH_IN) {
            banglishRecognitionTag
        } else {
            currentLocale.tag
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, recognitionTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, recognitionTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("bn-IN", "en-IN"))
            if (isLockedContinuous) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 4000L)
            } else {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
            }
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        isListening = true
        currentAnimationState = MicAnimationState.MIC_IDLE
        publishState(isListening = true, partial = "")
        try {
            recognizer.startListening(intent)
        } catch (_: SecurityException) {
            stopInternal()
            val revState = MicrophonePermissionManager.onSecurityExceptionOrRevoked(context)
            handleStartFailure(MicrophonePermissionManager.getUserMessage(revState))
        } catch (_: Throwable) {
            stopInternal()
            handleStartFailure("Unable to start online voice recognition")
        }
    }

    private fun handleStartFailure(message: String) {
        isListening = false
        isLockedContinuous = false
        currentAnimationState = MicAnimationState.MIC_OFF
        resetAmplitude()
        unmuteSystemBeepIfNeeded()
        publishState(
            isListening = false,
            errorMessage = message
        )
    }

    private fun triggerSuccessState() {
        if (!isLockedContinuous) {
            isListening = false
            stopInternal()
        }
        currentAnimationState = MicAnimationState.SUCCESS
        publishState(isListening = isLockedContinuous, partial = "")
        mainHandler.removeCallbacks(successAdvanceRunnable)
        mainHandler.postDelayed(successAdvanceRunnable, 460L)
    }

    private fun beginCloseTransition() {
        if (currentAnimationState == MicAnimationState.MIC_OFF) return
        currentAnimationState = MicAnimationState.MIC_CLOSED
        publishState(isListening = false, partial = "")
        mainHandler.removeCallbacks(closeFinishRunnable)
        mainHandler.postDelayed(closeFinishRunnable, 300L)
    }

    private fun scheduleContinuousRestart() {
        if (!isLockedContinuous || isUserStopped) return
        isListening = true
        currentAnimationState = MicAnimationState.MIC_IDLE
        resetAmplitude()
        publishState(isListening = true, partial = "")
        mainHandler.removeCallbacks(continuousRestartRunnable)
        mainHandler.postDelayed(continuousRestartRunnable, 180L)
    }

    private fun transformTranscript(rawText: String): String {
        return transformTranscriptForLocale(rawText, currentLocale)
    }

    fun stopListening() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { stopListening() }
            return
        }
        isUserStopped = true
        isLockedContinuous = false
        lastEmittedPartial = ""
        cancelLifecycleRunnables()
        resetAmplitude()
        muteSystemBeepBriefly(durationMs = 320L)
        stopInternal()
        if (currentAnimationState != MicAnimationState.MIC_OFF) {
            beginCloseTransition()
        } else {
            publishState(isListening = false, partial = "")
        }
    }

    fun destroy() {
        isUserStopped = true
        isLockedContinuous = false
        lastEmittedPartial = ""
        cancelLifecycleRunnables()
        mainHandler.removeCallbacks(unmuteRunnable)
        resetAmplitude()
        currentAnimationState = MicAnimationState.MIC_OFF
        stopInternal()
        unmuteSystemBeepIfNeeded()
    }

    private fun cancelLifecycleRunnables() {
        mainHandler.removeCallbacks(continuousRestartRunnable)
        mainHandler.removeCallbacks(silenceDecayRunnable)
        mainHandler.removeCallbacks(successAdvanceRunnable)
        mainHandler.removeCallbacks(closeFinishRunnable)
    }

    private fun resetAmplitude() {
        mainHandler.removeCallbacks(silenceDecayRunnable)
        currentSmoothedAmplitude = 0f
        publishAmplitude(0f)
    }

    private fun publishAmplitude(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _audioAmplitudeFlow.value = clamped
        onAudioAmplitudeChanged?.invoke(clamped)
    }

    private fun publishState(
        isListening: Boolean,
        locale: VoiceLocale = currentLocale,
        partial: String = "",
        errorMessage: String? = null
    ) {
        onStateChanged(
            VoiceListeningState(
                isListening = isListening,
                isLockedContinuous = isLockedContinuous,
                locale = locale,
                partialTranscript = partial,
                errorMessage = errorMessage,
                animationState = currentAnimationState
            )
        )
    }

    private fun stopInternal() {
        synchronized(sessionLock) {
            isListening = false
            speechRecognizer?.let { rec ->
                runCatching { rec.cancel() }
                runCatching { rec.destroy() }
            }
            speechRecognizer = null
        }
    }

    private fun muteSystemBeepBriefly(durationMs: Long) {
        val am = audioManager ?: return
        mainHandler.removeCallbacks(unmuteRunnable)
        if (!systemBeepMuted) {
            runCatching {
                am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_MUTE, 0)
                am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0)
                systemBeepMuted = true
            }
        }
        mainHandler.postDelayed(unmuteRunnable, durationMs)
    }

    private fun unmuteSystemBeepIfNeeded() {
        val am = audioManager ?: return
        if (systemBeepMuted) {
            systemBeepMuted = false
            runCatching {
                am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_UNMUTE, 0)
                am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0)
            }
        }
    }

    private fun playSubtleStartChime() {
        Thread {
            runCatching {
                val sampleRate = 22050
                val durationMs = 55
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate.toDouble()
                    val progress = i.toDouble() / numSamples.toDouble()
                    val freq = 680.0 + 180.0 * progress
                    val env = sin(PI * progress)
                    val sample = (sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * (freq * 1.5) * t) * 0.28) * env
                    pcm[i] = (sample * Short.MAX_VALUE * 0.22).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(75L)
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }.start()
    }

    companion object {
        private const val RMS_NOISE_FLOOR_DB = 1.2f
        private const val RMS_MAX_DB = 10.5f

        /**
         * Maps raw Android `SpeechRecognizer.onRmsChanged(rmsdB)` values into `[0f, 1f]`.
         * Silence and room noise floors remain `0f` so idle bars never fake speech movement.
         */
        fun normalizeRmsDb(rmsdB: Float): Float {
            if (rmsdB.isNaN() || rmsdB <= RMS_NOISE_FLOOR_DB) return 0f
            val linear = ((rmsdB - RMS_NOISE_FLOOR_DB) / (RMS_MAX_DB - RMS_NOISE_FLOOR_DB)).coerceIn(0f, 1f)
            return linear.toDouble().pow(0.82).toFloat().coerceIn(0f, 1f)
        }

        fun transformTranscriptForLocale(rawText: String, locale: VoiceLocale): String {
            return when (locale) {
                VoiceLocale.BANGLISH_IN -> BengaliTransliterator
                    .transliterate(rawText, capitalizeSentences = true)
                    .replace("।", ".")
                    .replace("॥", ".")
                    .trim()
                VoiceLocale.BENGALI_BD,
                VoiceLocale.BENGALI_IN -> PowerfulBanglaEngine.normalizeBanglaGrammarAndSpelling(rawText)
                else -> rawText
            }
        }

        fun localeForLanguageId(langId: String): VoiceLocale = when (langId) {
            LanguageCatalog.BANGLISH_ID -> VoiceLocale.BANGLISH_IN
            "bn" -> VoiceLocale.BENGALI_IN
            "hi" -> VoiceLocale.HINDI_IN
            "ar" -> VoiceLocale.ARABIC_SA
            "ur" -> VoiceLocale.URDU_PK
            else -> VoiceLocale.ENGLISH_IN
        }
    }
}
