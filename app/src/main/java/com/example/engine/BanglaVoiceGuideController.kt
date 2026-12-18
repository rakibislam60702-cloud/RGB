package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BanglaGuideScript(
    val utteranceId: String,
    val rawResName: String,
    val bengaliText: String
) {
    WELCOME(
        utteranceId = "zara_guide_welcome",
        rawResName = "zara_voice_welcome",
        bengaliText = "চলো, তোমার Zara Keyboard-টা সেটআপ করে নিই। আমি তোমাকে একদম সহজ করে দেখিয়ে দিচ্ছি!"
    ),
    STEP_1(
        utteranceId = "zara_guide_step_1",
        rawResName = "zara_voice_keyboard_setup",
        bengaliText = "এবার তোমার Zara Keyboard-টাকে চালু করে নাও। আমি দেখিয়ে দিচ্ছি কীভাবে করতে হবে!"
    ),
    STEP_2(
        utteranceId = "zara_guide_step_2",
        rawResName = "zara_voice_keyboard_activate",
        bengaliText = "দারুণ! এবার Zara Keyboard-টা Active করে দাও। তাহলেই আমরা এগিয়ে যেতে পারব!"
    ),
    RETURN_FROM_SETTINGS(
        utteranceId = "zara_guide_return_settings",
        rawResName = "zara_voice_return_settings",
        bengaliText = "এই তো! ফিরে এসেছো? চলো, এবার পরের কাজটা করে ফেলি!"
    ),
    WRONG_CLICK_1(
        utteranceId = "zara_guide_wrong_1",
        rawResName = "zara_voice_wrong_1",
        bengaliText = "আরে আরে! এখানে নয়, একটু ভালো করে দেখো। ওই যে গোল করে দেখাচ্ছি, সেখানে ক্লিক করো!"
    ),
    WRONG_CLICK_2(
        utteranceId = "zara_guide_wrong_2",
        rawResName = "zara_voice_wrong_2",
        bengaliText = "উফ! একটু এদিকে দেখো তো! তোমাকে যে জায়গাটা দেখাচ্ছি, ওখানেই ক্লিক করতে হবে!"
    ),
    WRONG_CLICK_3(
        utteranceId = "zara_guide_wrong_3",
        rawResName = "zara_voice_wrong_3",
        bengaliText = "হিহি! ভুল হয়ে গেছে! আবার চেষ্টা করো, ঠিক জায়গাটা দেখিয়ে দিচ্ছি!"
    ),
    CORRECT_TARGET(
        utteranceId = "zara_guide_correct",
        rawResName = "zara_voice_correct",
        bengaliText = "এই তো! একদম ঠিক করেছো! এবার পরের ধাপে যাই!"
    ),
    TOUR_EFFECTS(
        utteranceId = "zara_guide_effects",
        rawResName = "zara_voice_effects",
        bengaliText = "এবার Effects-এ একটু দেখে নাও। বেশ মজার কিছু জিনিস আছে!"
    ),
    TOUR_THEMES(
        utteranceId = "zara_guide_themes",
        rawResName = "zara_voice_themes",
        bengaliText = "আর এবার Themes! নিজের পছন্দমতো সাজিয়ে নাও!"
    ),
    COMPLETE(
        utteranceId = "zara_guide_complete",
        rawResName = "zara_voice_completion",
        bengaliText = "ব্যস! সব হয়ে গেছে! এবার আরামে তোমার Zara Keyboard ব্যবহার করো!"
    );

    val isWrongClick: Boolean
        get() = this == WRONG_CLICK_1 || this == WRONG_CLICK_2 || this == WRONG_CLICK_3

    val speechSafeText: String
        get() = sanitizeBengaliTextForSpeech(bengaliText)

    companion object {
        val WRONG_CLICK_ROTATION: List<BanglaGuideScript> = listOf(
            WRONG_CLICK_1,
            WRONG_CLICK_2,
            WRONG_CLICK_3
        )
    }
}

internal fun sanitizeBengaliTextForSpeech(text: String): String {
    return text
        .replace("😄", "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

internal class WrongClickSpeechSelector(
    private val cooldownMs: Long = 2_800L
) {
    private var lastScript: BanglaGuideScript? = null
    private var nextRotationIndex: Int = 0
    private var lastTriggeredAtMs: Long = -1L

    fun nextScript(nowMs: Long, isWrongClickCurrentlyPlaying: Boolean): BanglaGuideScript? {
        if (isWrongClickCurrentlyPlaying) return null
        if (lastTriggeredAtMs >= 0L && (nowMs - lastTriggeredAtMs) in 0L until cooldownMs) {
            return null
        }
        val pool = BanglaGuideScript.WRONG_CLICK_ROTATION
        if (pool.isEmpty()) return null
        var candidate = pool[nextRotationIndex % pool.size]
        if (pool.size > 1 && candidate == lastScript) {
            nextRotationIndex = (nextRotationIndex + 1) % pool.size
            candidate = pool[nextRotationIndex]
        }
        nextRotationIndex = (nextRotationIndex + 1) % pool.size
        lastScript = candidate
        lastTriggeredAtMs = nowMs
        return candidate
    }

    fun reset() {
        lastTriggeredAtMs = -1L
        lastScript = null
    }
}

@Immutable
data class VoiceGuideState(
    val isReady: Boolean = true,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val activeScript: BanglaGuideScript? = null,
    val usingOnlineFallback: Boolean = false
)

/**
 * Legacy helper preserved for binary compatibility.
 * Google TTS and Android TextToSpeech are disabled — only local bundled audio assets
 * are permitted if invoked; otherwise stays silent without synthetic voice generation.
 */
class BanglaVoiceGuideController(
    context: Context
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wrongClickSelector = WrongClickSpeechSelector()

    private var mediaPlayer: MediaPlayer? = null
    private var queuedFollowUpScript: BanglaGuideScript? = null
    private var playbackGeneration: Int = 0

    private val _state = MutableStateFlow(
        VoiceGuideState(
            isReady = true,
            isSpeaking = false,
            isMuted = prefs.getBoolean(KEY_MUTED, false),
            activeScript = null,
            usingOnlineFallback = false
        )
    )
    val state: StateFlow<VoiceGuideState> = _state.asStateFlow()

    fun speak(
        script: BanglaGuideScript,
        forceUnmute: Boolean = false,
        followUp: BanglaGuideScript? = null
    ) {
        if (forceUnmute && _state.value.isMuted) {
            setMuted(false)
        }
        if (_state.value.isMuted) return
        if (!script.isWrongClick) {
            wrongClickSelector.reset()
        }
        stopInternal()
        queuedFollowUpScript = followUp
        if (!playBundledAssetAudio(script)) {
            queuedFollowUpScript = null
            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
        }
    }

    fun replay(script: BanglaGuideScript) {
        speak(script = script, forceUnmute = true, followUp = null)
    }

    fun speakWrongClickPrompt(): BanglaGuideScript? {
        if (_state.value.isMuted) return null
        val isWrongClickPlaying = _state.value.isSpeaking && _state.value.activeScript?.isWrongClick == true
        val chosen = wrongClickSelector.nextScript(
            nowMs = System.currentTimeMillis(),
            isWrongClickCurrentlyPlaying = isWrongClickPlaying
        ) ?: return null
        speak(chosen, forceUnmute = false, followUp = null)
        return chosen
    }

    fun resetWrongClickHistory() {
        wrongClickSelector.reset()
    }

    private fun playBundledAssetAudio(script: BanglaGuideScript): Boolean {
        for (ext in BUNDLED_AUDIO_EXTENSIONS) {
            val assetPath = "$VOICE_ASSET_DIR/${script.rawResName}.$ext"
            val afd = runCatching { appContext.assets.openFd(assetPath) }.getOrNull() ?: continue
            val gen = ++playbackGeneration
            val player = MediaPlayer()
            mediaPlayer = player
            val started = runCatching {
                afd.use { descriptor ->
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .build()
                    )
                    player.setDataSource(
                        descriptor.fileDescriptor,
                        descriptor.startOffset,
                        descriptor.length
                    )
                }
                player.setOnCompletionListener {
                    if (gen == playbackGeneration) {
                        releaseMediaPlayerInstance()
                        val next = queuedFollowUpScript
                        queuedFollowUpScript = null
                        if (next != null && !_state.value.isMuted) {
                            speak(next, forceUnmute = false, followUp = null)
                        } else {
                            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
                        }
                    }
                }
                player.setOnErrorListener { _, _, _ ->
                    if (gen == playbackGeneration) {
                        releaseMediaPlayerInstance()
                        queuedFollowUpScript = null
                        _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
                    }
                    true
                }
                player.prepare()
                _state.value = _state.value.copy(
                    isSpeaking = true,
                    activeScript = script,
                    usingOnlineFallback = false
                )
                player.start()
                true
            }.getOrDefault(false)

            if (started) return true
            releaseMediaPlayerInstance()
        }
        return false
    }

    fun stopSpeaking() {
        stopInternal()
        _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
    }

    private fun stopInternal() {
        queuedFollowUpScript = null
        playbackGeneration++
        releaseMediaPlayerInstance()
    }

    private fun releaseMediaPlayerInstance() {
        val existing = mediaPlayer
        mediaPlayer = null
        if (existing != null) {
            runCatching {
                if (existing.isPlaying) existing.stop()
                existing.reset()
                existing.release()
            }
        }
    }

    fun setMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, muted).apply()
        if (muted) stopSpeaking()
        _state.value = _state.value.copy(isMuted = muted)
    }

    fun release() {
        stopInternal()
        mainHandler.removeCallbacksAndMessages(null)
    }

    companion object {
        private const val PREFS_NAME = "rakib_bangla_voice_guide_prefs"
        private const val KEY_MUTED = "voice_guide_muted"
        private const val VOICE_ASSET_DIR = "voice_guide"
        private val BUNDLED_AUDIO_EXTENSIONS = listOf("mp3", "wav", "ogg", "m4a")
    }
}
