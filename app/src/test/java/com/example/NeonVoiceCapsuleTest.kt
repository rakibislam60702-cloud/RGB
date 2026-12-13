package com.example

import com.example.engine.OnlineVoiceTypingController
import com.example.engine.OnlineVoiceTypingController.MicAnimationState
import com.example.ui.components.VoiceCapsuleWaveformMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeonVoiceCapsuleTest {

    @Test
    fun normalizeRmsDb_keepsSilenceAtZeroAndScalesSpeechMonotonically() {
        assertEquals(0f, OnlineVoiceTypingController.normalizeRmsDb(-2f), 0.0001f)
        assertEquals(0f, OnlineVoiceTypingController.normalizeRmsDb(0.8f), 0.0001f)
        assertEquals(0f, OnlineVoiceTypingController.normalizeRmsDb(1.2f), 0.0001f)
        assertEquals(0f, OnlineVoiceTypingController.normalizeRmsDb(Float.NaN), 0.0001f)

        val softSpeech = OnlineVoiceTypingController.normalizeRmsDb(3.2f)
        val mediumSpeech = OnlineVoiceTypingController.normalizeRmsDb(6.0f)
        val loudSpeech = OnlineVoiceTypingController.normalizeRmsDb(9.8f)
        val peakSpeech = OnlineVoiceTypingController.normalizeRmsDb(15.0f)

        assertTrue(softSpeech > 0.1f)
        assertTrue(mediumSpeech > softSpeech)
        assertTrue(loudSpeech > mediumSpeech)
        assertEquals(1f, peakSpeech, 0.0001f)
    }

    @Test
    fun waveformMath_hasExpectedBarCountAndSettlesDuringSilenceAndIdle() {
        assertTrue(VoiceCapsuleWaveformMath.BAR_COUNT in 29..35)

        val bars = FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { VoiceCapsuleWaveformMath.IDLE_REST_RATIO }
        val history = FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { 0f }

        // State 2: MIC_IDLE must never simulate speaking even after multiple frames
        repeat(20) { idx ->
            VoiceCapsuleWaveformMath.stepBars(
                bars = bars,
                rmsHistory = history,
                liveAmplitude = 0f,
                state = MicAnimationState.MIC_IDLE,
                dtSec = 0.016f,
                elapsedSec = idx * 0.016f
            )
        }
        assertTrue(bars.all { it <= VoiceCapsuleWaveformMath.IDLE_REST_RATIO + 0.005f })

        // State 3: LISTENING rises with real loud audio and is taller than quiet audio
        repeat(15) { idx ->
            VoiceCapsuleWaveformMath.stepBars(
                bars = bars,
                rmsHistory = history,
                liveAmplitude = 0.92f,
                state = MicAnimationState.LISTENING,
                dtSec = 0.016f,
                elapsedSec = idx * 0.016f
            )
        }
        val loudCenterBar = bars[VoiceCapsuleWaveformMath.BAR_COUNT / 2]
        assertTrue(loudCenterBar > 0.45f)

        // Silence during LISTENING settles bars smoothly back down to resting baseline
        repeat(60) { idx ->
            VoiceCapsuleWaveformMath.stepBars(
                bars = bars,
                rmsHistory = history,
                liveAmplitude = 0f,
                state = MicAnimationState.LISTENING,
                dtSec = 0.03f,
                elapsedSec = (15 + idx) * 0.03f
            )
        }
        assertTrue(bars.all { it <= VoiceCapsuleWaveformMath.IDLE_REST_RATIO + 0.02f })
    }

    @Test
    fun voiceListeningState_tracksAllSixMicAnimationStatesProperly() {
        val offState = OnlineVoiceTypingController.VoiceListeningState(animationState = MicAnimationState.MIC_OFF)
        assertFalse(offState.isVisualizerActive)

        val activeStates = listOf(
            MicAnimationState.MIC_IDLE,
            MicAnimationState.LISTENING,
            MicAnimationState.PROCESSING,
            MicAnimationState.SUCCESS,
            MicAnimationState.MIC_CLOSED
        )
        assertEquals(6, MicAnimationState.entries.size)
        activeStates.forEach { phase ->
            val state = OnlineVoiceTypingController.VoiceListeningState(animationState = phase)
            assertTrue(state.isVisualizerActive)
        }
    }
}
