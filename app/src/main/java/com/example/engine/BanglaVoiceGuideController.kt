package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Immutable
import java.net.URLEncoder
import java.util.Locale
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

internal fun selectBestFemaleBengaliVoice(voices: Collection<Voice>): Voice? {
    val bengaliVoices = voices.filter { voice ->
        voice.locale?.language.equals("bn", ignoreCase = true)
    }
    if (bengaliVoices.isEmpty()) return null

    fun scoreVoice(voice: Voice): Int {
        val name = voice.name.lowercase(Locale.US)
        var score = 0
        if (!voice.isNetworkConnectionRequired) score += 100
        if (voice.locale?.country.equals("IN", ignoreCase = true)) score += 35
        else if (voice.locale?.country.equals("BD", ignoreCase = true)) score += 25
        if ("female" in name || "woman" in name) score += 80
        // Common Google TTS Bengali female voice identifiers
        if ("-ban" in name || "-bna" in name || "-bnf" in name || "-bnd" in name || "-sfg" in name) {
            score += 45
        }
        if ("male" in name && "female" !in name) score -= 70
        score += (5 - voice.latency.coerceIn(1, 5))
        return score
    }

    return bengaliVoices.maxByOrNull(::scoreVoice)
}

@Immutable
data class VoiceGuideState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val activeScript: BanglaGuideScript? = null,
    val usingOnlineFallback: Boolean = false
)

/**
 * Natural Conversational Bengali Voice Guide Controller:
 * - Prefers pre-generated local audio assets in `res/raw/` if bundled.
 * - Falls back to Android offline Bengali TextToSpeech (selecting a warm female Bengali voice
 *   where available) and clean MediaPlayer fallback if device lacks Bengali TTS packs.
 * - Enforces strict single-channel playback (stops active audio before starting a new line)
 *   and optional sequential chaining for settings-return / step transitions.
 */
class BanglaVoiceGuideController(
    context: Context
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wrongClickSelector = WrongClickSpeechSelector()

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isInitialized: Boolean = false
    private var hasOfflineBengaliTts: Boolean = false
    private var pendingScript: BanglaGuideScript? = null
    private var pendingFollowUpScript: BanglaGuideScript? = null
    private var queuedFollowUpScript: BanglaGuideScript? = null
    private var onlineChunkQueue: ArrayDeque<String> = ArrayDeque()
    private var playbackGeneration: Int = 0

    private val _state = MutableStateFlow(
        VoiceGuideState(
            isReady = false,
            isSpeaking = false,
            isMuted = prefs.getBoolean(KEY_MUTED, false),
            activeScript = null,
            usingOnlineFallback = false
        )
    )
    val state: StateFlow<VoiceGuideState> = _state.asStateFlow()

    init {
        val created = runCatching {
            TextToSpeech(appContext, this)
        }.getOrNull()

        if (created != null) {
            tts = created
        } else {
            isInitialized = true
            hasOfflineBengaliTts = false
            _state.value = _state.value.copy(isReady = true, usingOnlineFallback = true)
        }
    }

    override fun onInit(status: Int) {
        isInitialized = true
        val engine = tts
        var bengaliAvailable = false

        if (status == TextToSpeech.SUCCESS && engine != null) {
            val localesToTry = listOf(
                Locale("bn", "IN"),
                Locale("bn", "BD"),
                Locale("bn")
            )
            for (locale in localesToTry) {
                val res = runCatching { engine.setLanguage(locale) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    bengaliAvailable = true
                    break
                }
            }

            if (bengaliAvailable) {
                runCatching {
                    val preferredVoice = engine.voices?.let(::selectBestFemaleBengaliVoice)
                    if (preferredVoice != null) {
                        engine.voice = preferredVoice
                    }
                }
                engine.setSpeechRate(0.92f)
                engine.setPitch(1.06f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val (baseId, gen) = parseUtteranceToken(utteranceId)
                        mainHandler.post {
                            if (gen != null && !generationMatches(gen)) return@post
                            val script = BanglaGuideScript.entries.firstOrNull { it.utteranceId == baseId }
                            if (script != null) {
                                _state.value = _state.value.copy(isSpeaking = true, activeScript = script)
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        val (baseId, gen) = parseUtteranceToken(utteranceId)
                        mainHandler.postDelayed({
                            if (gen != null && !generationMatches(gen)) return@postDelayed
                            handlePlaybackSegmentFinished(expectedUtteranceId = baseId)
                        }, 110L)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        val (baseId, gen) = parseUtteranceToken(utteranceId)
                        mainHandler.post {
                            if (gen != null && !generationMatches(gen)) return@post
                            val failedScript = BanglaGuideScript.entries.firstOrNull { it.utteranceId == baseId }
                            fallbackToOnlineIfPossible(failedScript)
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        val (baseId, gen) = parseUtteranceToken(utteranceId)
                        mainHandler.post {
                            if (gen != null && !generationMatches(gen)) return@post
                            val failedScript = BanglaGuideScript.entries.firstOrNull { it.utteranceId == baseId }
                            fallbackToOnlineIfPossible(failedScript)
                        }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (!interrupted) return
                        val (_, gen) = parseUtteranceToken(utteranceId)
                        mainHandler.post {
                            if (gen != null && !generationMatches(gen)) return@post
                            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
                        }
                    }
                })
            }
        }

        hasOfflineBengaliTts = bengaliAvailable
        _state.value = _state.value.copy(
            isReady = true,
            usingOnlineFallback = !bengaliAvailable
        )

        val queued = pendingScript
        val queuedFollowUp = pendingFollowUpScript
        pendingScript = null
        pendingFollowUpScript = null
        if (queued != null && !_state.value.isMuted) {
            speakNow(queued, followUp = queuedFollowUp)
        }
    }

    private fun handlePlaybackSegmentFinished(expectedUtteranceId: String?) {
        val currentActive = _state.value.activeScript
        if (expectedUtteranceId != null &&
            currentActive != null &&
            currentActive.utteranceId != expectedUtteranceId
        ) {
            return
        }
        val next = queuedFollowUpScript
        queuedFollowUpScript = null
        if (next != null && !_state.value.isMuted) {
            speakNow(next, followUp = null)
        } else {
            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
        }
    }

    private fun fallbackToOnlineIfPossible(script: BanglaGuideScript?) {
        mainHandler.post {
            hasOfflineBengaliTts = false
            _state.value = _state.value.copy(usingOnlineFallback = true)
            if (script != null && !_state.value.isMuted) {
                speakViaOnlineMediaPlayer(script, followUp = queuedFollowUpScript)
            } else {
                queuedFollowUpScript = null
                _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
            }
        }
    }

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

        if (!isInitialized) {
            pendingScript = script
            pendingFollowUpScript = followUp
            return
        }
        speakNow(script, followUp = followUp)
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

    private fun speakNow(script: BanglaGuideScript, followUp: BanglaGuideScript?) {
        stopInternal(clearPending = true)
        queuedFollowUpScript = followUp

        if (playBundledAssetAudio(script)) {
            return
        }

        val rawResId = runCatching {
            appContext.resources.getIdentifier(script.rawResName, "raw", appContext.packageName)
        }.getOrDefault(0)
        if (rawResId != 0 && playBundledRawAudio(script, rawResId)) {
            return
        }

        if (hasOfflineBengaliTts && tts != null) {
            val spokeOffline = speakOfflineInternal(script)
            if (!spokeOffline) {
                hasOfflineBengaliTts = false
                _state.value = _state.value.copy(usingOnlineFallback = true)
                speakViaOnlineMediaPlayer(script, followUp = followUp)
            }
        } else {
            speakViaOnlineMediaPlayer(script, followUp = followUp)
        }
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
                    if (generationMatches(gen)) {
                        releaseMediaPlayerInstance()
                        handlePlaybackSegmentFinished(expectedUtteranceId = script.utteranceId)
                    }
                }
                player.setOnErrorListener { _, _, _ ->
                    if (generationMatches(gen)) {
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

            if (started) {
                return true
            }
            releaseMediaPlayerInstance()
        }
        return false
    }

    private fun playBundledRawAudio(script: BanglaGuideScript, rawResId: Int): Boolean {
        val gen = ++playbackGeneration
        val player = runCatching { MediaPlayer.create(appContext, rawResId) }.getOrNull() ?: return false
        mediaPlayer = player
        val started = runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .build()
            )
            player.setOnCompletionListener {
                if (generationMatches(gen)) {
                    releaseMediaPlayerInstance()
                    handlePlaybackSegmentFinished(expectedUtteranceId = script.utteranceId)
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (generationMatches(gen)) {
                    releaseMediaPlayerInstance()
                    queuedFollowUpScript = null
                    _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
                }
                true
            }
            _state.value = _state.value.copy(
                isSpeaking = true,
                activeScript = script,
                usingOnlineFallback = false
            )
            player.start()
            true
        }.getOrDefault(false)

        if (!started) {
            releaseMediaPlayerInstance()
        }
        return started
    }

    private fun parseUtteranceToken(utteranceId: String?): Pair<String?, Int?> {
        if (utteranceId.isNullOrBlank()) return null to null
        val idx = utteranceId.lastIndexOf('#')
        if (idx < 0) return utteranceId to null
        val base = utteranceId.substring(0, idx)
        val gen = utteranceId.substring(idx + 1).toIntOrNull()
        return base to gen
    }

    private fun speakOfflineInternal(script: BanglaGuideScript): Boolean {
        val engine = tts ?: return false
        val gen = ++playbackGeneration
        val utteranceToken = "${script.utteranceId}#$gen"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceToken)
        }
        return runCatching {
            engine.stop()
            val textWithBreath = "${script.speechSafeText}।"
                .replace("।।", "।")
                .replace("!।", "!")
                .replace("?।", "?")
            val result = engine.speak(
                textWithBreath,
                TextToSpeech.QUEUE_FLUSH,
                params,
                utteranceToken
            )
            if (result == TextToSpeech.SUCCESS) {
                _state.value = _state.value.copy(isSpeaking = true, activeScript = script)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun speakViaOnlineMediaPlayer(
        script: BanglaGuideScript,
        followUp: BanglaGuideScript?
    ) {
        runCatching { tts?.stop() }
        stopOnlinePlayerOnly()
        queuedFollowUpScript = followUp

        val chunks = splitIntoTtsChunks(script.speechSafeText)
        if (chunks.isEmpty()) {
            handlePlaybackSegmentFinished(expectedUtteranceId = script.utteranceId)
            return
        }

        onlineChunkQueue = ArrayDeque(chunks)
        val gen = ++playbackGeneration
        _state.value = _state.value.copy(
            isSpeaking = true,
            activeScript = script,
            usingOnlineFallback = true
        )
        playNextOnlineChunk(gen, script)
    }

    private fun playNextOnlineChunk(generation: Int, script: BanglaGuideScript) {
        if (!generationMatches(generation) || _state.value.isMuted) {
            stopOnlinePlayerOnly()
            queuedFollowUpScript = null
            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
            return
        }

        val nextText = onlineChunkQueue.removeFirstOrNull()
        if (nextText == null) {
            handlePlaybackSegmentFinished(expectedUtteranceId = script.utteranceId)
            return
        }

        val encoded = runCatching { URLEncoder.encode(nextText, "UTF-8") }.getOrNull()
        if (encoded.isNullOrBlank()) {
            playNextOnlineChunk(generation, script)
            return
        }

        val ttsUrl = "https://translate.google.com/translate_tts?ie=UTF-8&tl=bn&client=tw-ob&q=$encoded"
        releaseMediaPlayerInstance()
        val player = MediaPlayer()
        mediaPlayer = player

        val started = runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .build()
            )
            player.setDataSource(
                appContext,
                Uri.parse(ttsUrl),
                mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            )
            player.setOnPreparedListener { mp ->
                if (generationMatches(generation) && !_state.value.isMuted) {
                    runCatching { mp.start() }
                } else {
                    releaseMediaPlayerInstance()
                }
            }
            player.setOnCompletionListener {
                if (generationMatches(generation)) {
                    playNextOnlineChunk(generation, script)
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (generationMatches(generation)) {
                    stopOnlinePlayerOnly()
                    queuedFollowUpScript = null
                    _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
                }
                true
            }
            player.prepareAsync()
            true
        }.getOrDefault(false)

        if (!started) {
            stopOnlinePlayerOnly()
            queuedFollowUpScript = null
            _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
        }
    }

    private fun generationMatches(generation: Int): Boolean = generation == playbackGeneration

    private fun splitIntoTtsChunks(text: String, maxLen: Int = 175): List<String> {
        val sentences = text.split("।", "!", "?")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<String>()
        for (sentence in sentences) {
            if (sentence.length <= maxLen) {
                result.add(sentence)
            } else {
                var current = StringBuilder()
                for (word in sentence.split(" ")) {
                    if (current.length + word.length + 1 > maxLen && current.isNotEmpty()) {
                        result.add(current.toString().trim())
                        current = StringBuilder()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
                if (current.isNotEmpty()) {
                    result.add(current.toString().trim())
                }
            }
        }
        return result
    }

    fun stopSpeaking() {
        stopInternal(clearPending = true)
        _state.value = _state.value.copy(isSpeaking = false, activeScript = null)
    }

    private fun stopInternal(clearPending: Boolean) {
        if (clearPending) {
            pendingScript = null
            pendingFollowUpScript = null
        }
        queuedFollowUpScript = null
        playbackGeneration++
        runCatching { tts?.stop() }
        stopOnlinePlayerOnly()
    }

    private fun stopOnlinePlayerOnly() {
        onlineChunkQueue.clear()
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
        if (muted) {
            stopSpeaking()
        }
        _state.value = _state.value.copy(isMuted = muted)
    }

    fun release() {
        stopInternal(clearPending = true)
        mainHandler.removeCallbacksAndMessages(null)
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    companion object {
        private const val PREFS_NAME = "rakib_bangla_voice_guide_prefs"
        private const val KEY_MUTED = "voice_guide_muted"
        private const val VOICE_ASSET_DIR = "voice_guide"
        private val BUNDLED_AUDIO_EXTENSIONS = listOf("mp3", "wav", "ogg", "m4a")
    }
}
