package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import android.view.KeyEvent
import com.example.model.SwitchSoundProfile
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow

/**
 * Classifies keyboard sound events so each key category receives its own acoustic asset
 * and Backspace / Delete actions are unconditionally excluded from audio playback.
 */
enum class KeySoundType {
    NORMAL,
    SPACE,
    ENTER,
    MODIFIER,
    DELETE
}

/**
 * Central sound-event filter enforced BEFORE any audio engine call.
 *
 * Guarantees Backspace, Delete, Forward-Delete, Clear, Delete-Word, and selection-delete
 * actions never trigger a keyboard sound under any profile or preference setting.
 */
object SoundEventFilter {
    private val deleteTokens = setOf(
        "DEL",
        "DELETE",
        "BACKSPACE",
        "FORWARD_DEL",
        "DELETE_WORD",
        "CLEAR_ALL",
        "CLEAR",
        "BKSP",
        "⌫",
        "⌦",
        "\b",
        "\u007F"
    )

    private val spaceTokens = setOf(
        " ",
        "SPACE",
        "SPACEBAR",
        "\u0020"
    )

    private val enterTokens = setOf(
        "ENTER",
        "RETURN",
        "DONE",
        "SEARCH",
        "SEND",
        "GO",
        "NEXT",
        "\n",
        "\r"
    )

    private val modifierTokens = setOf(
        "SHIFT",
        "CAPS",
        "CAPS_LOCK",
        "GLOBE",
        "?123",
        "?১২৩",
        "=\\<",
        "ABC",
        "SYM",
        "CTRL",
        "ALT",
        "TAB"
    )

    fun isDeletionAction(
        rawKey: String? = null,
        keyCode: Int = KeyEvent.KEYCODE_UNKNOWN,
        isDeleteKey: Boolean = false
    ): Boolean {
        if (isDeleteKey) return true
        if (keyCode == KeyEvent.KEYCODE_DEL ||
            keyCode == KeyEvent.KEYCODE_FORWARD_DEL ||
            keyCode == KeyEvent.KEYCODE_CLEAR
        ) {
            return true
        }
        val normalized = rawKey?.trim()?.uppercase()
        if (!normalized.isNullOrEmpty()) {
            if (normalized in deleteTokens) return true
            if (normalized == "KEY_DEL" || normalized == "BTN_BACKSPACE") return true
        }
        if (rawKey == "\b" || rawKey == "\u007F" || rawKey == "⌫" || rawKey == "⌦") {
            return true
        }
        return false
    }

    fun classifyEvent(
        requestedType: KeySoundType? = null,
        rawKey: String? = null,
        keyCode: Int = KeyEvent.KEYCODE_UNKNOWN,
        isModifier: Boolean = false,
        isDeleteKey: Boolean = false
    ): KeySoundType {
        // Delete ALWAYS wins regardless of requestedType or isModifier flags.
        if (requestedType == KeySoundType.DELETE || isDeletionAction(rawKey, keyCode, isDeleteKey)) {
            return KeySoundType.DELETE
        }
        if (requestedType != null) {
            return requestedType
        }
        val upper = rawKey?.trim()?.uppercase()
        return when {
            rawKey in spaceTokens || upper in spaceTokens || keyCode == KeyEvent.KEYCODE_SPACE -> KeySoundType.SPACE
            rawKey in enterTokens || upper in enterTokens || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER -> KeySoundType.ENTER
            isModifier || upper in modifierTokens -> KeySoundType.MODIFIER
            else -> KeySoundType.NORMAL
        }
    }

    fun shouldPlaySound(
        eventType: KeySoundType,
        profile: SwitchSoundProfile,
        volumePercent: Float
    ): Boolean {
        if (eventType == KeySoundType.DELETE) return false
        if (profile == SwitchSoundProfile.SILENT) return false
        if (!volumePercent.isFinite() || volumePercent <= 0.5f) return false
        return true
    }

    /**
     * Smooth perceptual volume mapping so low percentages remain softly audible and
     * 100% stays comfortable without distortion or harsh peaking.
     */
    fun computePlaybackGain(volumePercent: Float, eventType: KeySoundType): Float {
        val normalized = (volumePercent.coerceIn(0f, 100f) / 100f)
        if (normalized <= 0.005f) return 0f
        val curve = normalized.toDouble().pow(1.25).toFloat()
        val typeTrim = when (eventType) {
            KeySoundType.NORMAL -> 0.88f
            KeySoundType.SPACE -> 0.82f
            KeySoundType.ENTER -> 0.94f
            KeySoundType.MODIFIER -> 0.68f
            KeySoundType.DELETE -> 0f
        }
        return (curve * typeTrim).coerceIn(0f, 1f)
    }
}

/**
 * Centralized native Android low-latency SoundPool audio engine for Zara Keyboard's
 * 50-profile sound collection.
 *
 * - Uses a single reusable SoundPool (zero per-keypress MediaPlayer or AudioTrack).
 * - Preloads the active profile's normal, space, enter, and modifier WAV assets.
 * - Keeps a tiny bounded LRU cache of recent profiles for instant previews without leaks.
 * - Enforces SoundEventFilter unconditionally so Backspace / Delete is ALWAYS silent.
 * - Applies rate limiting and stream priority capping for clean rapid typing.
 */
class KeyboardSoundEngine(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val assetManager = appContext.assets

    private val poolLock = Any()
    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(MAX_CONCURRENT_STREAMS)
            .setAudioAttributes(attrs)
            .build()
    }.getOrNull()

    private class LoadedProfileSounds(
        val profile: SwitchSoundProfile,
        val soundIds: MutableMap<KeySoundType, Int> = ConcurrentHashMap(),
        val loadedIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    )

    // Bounded LRU cache of loaded profiles so active + recently previewed profiles respond instantly.
    private val profileCache = object : LinkedHashMap<SwitchSoundProfile, LoadedProfileSounds>(6, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<SwitchSoundProfile, LoadedProfileSounds>?): Boolean {
            if (size <= MAX_CACHED_PROFILES || eldest == null) return false
            if (eldest.key == activeProfile) return false
            unloadEntry(eldest.value)
            return true
        }
    }

    private val soundIdToProfile = ConcurrentHashMap<Int, SwitchSoundProfile>()
    private val activeStreamIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var activeProfile: SwitchSoundProfile = SwitchSoundProfile.SILENT

    @Volatile
    private var isReleased: Boolean = false

    @Volatile
    private var lastDispatchMs: Long = 0L

    @Volatile
    private var pendingPreviewSoundId: Int = 0

    @Volatile
    private var pendingPreviewGain: Float = 0f

    init {
        soundPool?.setOnLoadCompleteListener { pool, sampleId, status ->
            if (isReleased || status != 0) return@setOnLoadCompleteListener
            val profile = soundIdToProfile[sampleId] ?: return@setOnLoadCompleteListener
            synchronized(poolLock) {
                profileCache[profile]?.loadedIds?.add(sampleId)
            }
            if (sampleId == pendingPreviewSoundId) {
                val gain = pendingPreviewGain
                pendingPreviewSoundId = 0
                if (gain > 0.005f) {
                    val streamId = runCatching {
                        pool.play(sampleId, gain, gain, PRIORITY_PREVIEW, 0, 1.0f)
                    }.getOrDefault(0)
                    trackStream(streamId)
                }
            }
        }
    }

    fun preloadProfile(profile: SwitchSoundProfile) {
        if (isReleased) return
        activeProfile = profile
        if (profile == SwitchSoundProfile.SILENT) {
            stopAllSounds()
            return
        }
        ensureProfileLoaded(profile)
    }

    fun playKeySound(
        profile: SwitchSoundProfile,
        volumePercent: Float,
        requestedType: KeySoundType? = null,
        rawKey: String? = null,
        keyCode: Int = KeyEvent.KEYCODE_UNKNOWN,
        isModifier: Boolean = false,
        isDeleteKey: Boolean = false
    ): Boolean {
        if (isReleased) return false
        val eventType = SoundEventFilter.classifyEvent(
            requestedType = requestedType,
            rawKey = rawKey,
            keyCode = keyCode,
            isModifier = isModifier,
            isDeleteKey = isDeleteKey
        )
        if (!SoundEventFilter.shouldPlaySound(eventType, profile, volumePercent)) {
            if (profile == SwitchSoundProfile.SILENT) stopAllSounds()
            return false
        }

        activeProfile = profile
        val now = SystemClock.uptimeMillis()
        val minGapMs = when (eventType) {
            KeySoundType.SPACE, KeySoundType.ENTER -> 28L
            KeySoundType.MODIFIER -> 30L
            KeySoundType.NORMAL -> 22L
            KeySoundType.DELETE -> return false
        }
        val elapsed = now - lastDispatchMs
        if (elapsed < minGapMs) return false
        lastDispatchMs = now

        val gain = SoundEventFilter.computePlaybackGain(volumePercent, eventType)
        if (gain <= 0.005f) return false

        // Subtle comfort ducking during ultra-rapid bursts to prevent overlapping clipping
        val burstTrim = if (elapsed in minGapMs..55L) 0.90f else 1.0f
        val finalGain = (gain * burstTrim).coerceIn(0f, 1f)

        return playLoadedVariant(
            profile = profile,
            variant = eventType,
            gain = finalGain,
            priority = priorityFor(eventType),
            allowDeferredPreview = false
        )
    }

    /**
     * Previews a sound profile cleanly without replacing the user's active typing profile.
     */
    fun previewProfile(
        profile: SwitchSoundProfile,
        volumePercent: Float,
        previewType: KeySoundType = KeySoundType.NORMAL
    ): Boolean {
        if (isReleased) return false
        if (!SoundEventFilter.shouldPlaySound(previewType, profile, volumePercent)) {
            if (profile == SwitchSoundProfile.SILENT) stopAllSounds()
            return false
        }
        val gain = SoundEventFilter.computePlaybackGain(volumePercent, previewType)
        if (gain <= 0.005f) return false
        return playLoadedVariant(
            profile = profile,
            variant = previewType,
            gain = gain,
            priority = PRIORITY_PREVIEW,
            allowDeferredPreview = true
        )
    }

    fun stopAllSounds() {
        val pool = soundPool ?: return
        pendingPreviewSoundId = 0
        val toStop = activeStreamIds.toList()
        activeStreamIds.clear()
        toStop.forEach { streamId ->
            runCatching { pool.stop(streamId) }
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        pendingPreviewSoundId = 0
        stopAllSounds()
        synchronized(poolLock) {
            profileCache.values.forEach { unloadEntry(it) }
            profileCache.clear()
            soundIdToProfile.clear()
        }
        runCatching { soundPool?.release() }
    }

    private fun playLoadedVariant(
        profile: SwitchSoundProfile,
        variant: KeySoundType,
        gain: Float,
        priority: Int,
        allowDeferredPreview: Boolean
    ): Boolean {
        if (variant == KeySoundType.DELETE) return false
        val pool = soundPool ?: return false
        val entry = ensureProfileLoaded(profile) ?: return false
        val sampleId = entry.soundIds[variant] ?: entry.soundIds[KeySoundType.NORMAL] ?: return false
        if (sampleId <= 0) return false
        if (!entry.loadedIds.contains(sampleId)) {
            if (allowDeferredPreview) {
                pendingPreviewSoundId = sampleId
                pendingPreviewGain = gain
            }
            return true
        }
        // Gentle subtle micro-rate variation keeps continuous typing natural and non-robotic
        val playbackRate = if (variant == KeySoundType.NORMAL && !allowDeferredPreview) {
            0.985f + (((SystemClock.uptimeMillis() % 7L) - 3L) * 0.006f)
        } else {
            1.0f
        }
        val streamId = runCatching {
            pool.play(sampleId, gain, gain, priority, 0, playbackRate.coerceIn(0.95f, 1.05f))
        }.getOrDefault(0)
        trackStream(streamId)
        return streamId != 0
    }

    private fun ensureProfileLoaded(profile: SwitchSoundProfile): LoadedProfileSounds? {
        if (profile == SwitchSoundProfile.SILENT || isReleased) return null
        val pool = soundPool ?: return null
        synchronized(poolLock) {
            profileCache[profile]?.let { return it }
            val entry = LoadedProfileSounds(profile)
            val variantPaths = listOf(
                KeySoundType.NORMAL to profile.normalAssetPath,
                KeySoundType.SPACE to profile.spaceAssetPath,
                KeySoundType.ENTER to profile.enterAssetPath,
                KeySoundType.MODIFIER to profile.modifierAssetPath
            )
            variantPaths.forEach { (type, assetPath) ->
                val sampleId = runCatching {
                    assetManager.openFd(assetPath).use { afd ->
                        pool.load(afd, 1)
                    }
                }.getOrDefault(0)
                if (sampleId > 0) {
                    entry.soundIds[type] = sampleId
                    soundIdToProfile[sampleId] = profile
                }
            }
            if (entry.soundIds.isEmpty()) return null
            profileCache[profile] = entry
            return entry
        }
    }

    private fun unloadEntry(entry: LoadedProfileSounds) {
        val pool = soundPool ?: return
        entry.soundIds.values.forEach { sampleId ->
            soundIdToProfile.remove(sampleId)
            runCatching { pool.unload(sampleId) }
        }
        entry.soundIds.clear()
        entry.loadedIds.clear()
    }

    private fun trackStream(streamId: Int) {
        if (streamId == 0) return
        if (activeStreamIds.size > MAX_CONCURRENT_STREAMS * 2) {
            activeStreamIds.clear()
        }
        activeStreamIds.add(streamId)
    }

    private fun priorityFor(type: KeySoundType): Int = when (type) {
        KeySoundType.SPACE, KeySoundType.ENTER -> PRIORITY_ACTION
        KeySoundType.NORMAL -> PRIORITY_NORMAL
        KeySoundType.MODIFIER -> PRIORITY_MODIFIER
        KeySoundType.DELETE -> 0
    }

    companion object {
        private const val MAX_CONCURRENT_STREAMS = 6
        private const val MAX_CACHED_PROFILES = 5
        private const val PRIORITY_MODIFIER = 1
        private const val PRIORITY_NORMAL = 2
        private const val PRIORITY_ACTION = 3
        private const val PRIORITY_PREVIEW = 4
    }
}
