package com.example.engine

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import com.example.model.KeyboardSettings
import com.example.model.SwitchSoundProfile

/**
 * Facade combining tactile haptic feedback with the centralized [KeyboardSoundEngine]
 * SoundPool audio pipeline.
 *
 * Deletion events (Backspace, Delete, Forward-Delete, Delete-Word, Clear-All) are
 * unconditionally silent regardless of any UI preference toggle.
 */
class MechanicalFeedbackEngine(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val soundEngine = KeyboardSoundEngine(appContext)
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun preloadProfile(profile: SwitchSoundProfile) {
        soundEngine.preloadProfile(profile)
    }

    fun stopAllSounds() {
        soundEngine.stopAllSounds()
    }

    fun triggerKeyFeedback(
        settings: KeyboardSettings,
        isModifier: Boolean = false,
        isDeleteKey: Boolean = false,
        soundType: KeySoundType? = null,
        rawKey: String? = null,
        keyCode: Int = KeyEvent.KEYCODE_UNKNOWN
    ) {
        val resolvedType = SoundEventFilter.classifyEvent(
            requestedType = soundType,
            rawKey = rawKey,
            keyCode = keyCode,
            isModifier = isModifier,
            isDeleteKey = isDeleteKey
        )
        if (settings.hapticEnabled) {
            triggerHaptic(settings.hapticStrength, isModifier || resolvedType == KeySoundType.DELETE)
        }
        // STRICT: Backspace/Delete and deletion-related actions NEVER play sound.
        if (resolvedType == KeySoundType.DELETE) {
            return
        }
        soundEngine.playKeySound(
            profile = settings.switchSound,
            volumePercent = settings.soundVolumePercent,
            requestedType = resolvedType,
            rawKey = rawKey,
            keyCode = keyCode,
            isModifier = isModifier,
            isDeleteKey = false
        )
    }

    fun triggerSwitchAudition(
        profile: SwitchSoundProfile,
        hapticEnabled: Boolean,
        hapticStrength: Float,
        volumePercent: Float = 75f,
        previewType: KeySoundType = KeySoundType.NORMAL
    ) {
        if (hapticEnabled) {
            triggerHaptic(hapticStrength, isModifier = false)
        }
        soundEngine.previewProfile(
            profile = profile,
            volumePercent = volumePercent,
            previewType = previewType
        )
    }

    private fun triggerHaptic(strength: Float, isModifier: Boolean) {
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && strength <= 0.55f && !isModifier) {
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                return
            }
            val durationMs = (7L + (strength * if (isModifier) 15f else 11f).toLong()).coerceIn(6L, 26L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitude = (38 + (strength * 185f).toInt()).coerceIn(1, 255)
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    fun release() {
        soundEngine.release()
    }
}
