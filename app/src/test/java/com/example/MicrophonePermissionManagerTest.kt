package com.example

import android.app.Activity
import com.example.permissions.MicrophonePermissionManager
import com.example.permissions.MicrophonePermissionManager.MicPermissionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophonePermissionManagerTest {

    private class FakeMicDelegate(
        var liveGranted: Boolean = false,
        var rationale: Boolean = false
    ) : MicrophonePermissionManager.PlatformDelegate {
        val prefs = linkedMapOf<String, Boolean>()

        override fun isRecordAudioGranted(): Boolean = liveGranted

        override fun shouldShowRationale(activity: Activity?): Boolean = rationale

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            prefs[key] ?: defaultValue

        override fun editBooleans(block: (MutableMap<String, Boolean>) -> Unit) {
            val updates = linkedMapOf<String, Boolean>()
            block(updates)
            prefs.putAll(updates)
        }
    }

    @Test
    fun `fresh install asks for permission once without false permanent denial`() {
        val delegate = FakeMicDelegate(liveGranted = false, rationale = false)

        val initialState = MicrophonePermissionManager.evaluateStateInternal(delegate, null)
        assertEquals(MicPermissionState.NEEDS_PROMPT, initialState)
    }

    @Test
    fun `never trusts cached granted boolean when OS revokes permission`() {
        val delegate = FakeMicDelegate(liveGranted = true, rationale = false)

        // User grants permission -> observed granted recorded
        assertEquals(MicPermissionState.GRANTED, MicrophonePermissionManager.evaluateStateInternal(delegate, null))

        // Android 11+ "Only this time" expires or Samsung/MIUI Settings revokes permission
        delegate.liveGranted = false
        val afterRevoke = MicrophonePermissionManager.evaluateStateInternal(delegate, null)
        assertEquals(MicPermissionState.REVOKED_ONE_TIME, afterRevoke)

        // When granted again in Settings or prompt, immediately becomes GRANTED again
        delegate.liveGranted = true
        assertEquals(MicPermissionState.GRANTED, MicrophonePermissionManager.evaluateStateInternal(delegate, null))
    }

    @Test
    fun `distinguishes soft deny with rationale from permanent denial without rationale`() {
        val delegate = FakeMicDelegate(liveGranted = false, rationale = true)
        MicrophonePermissionManager.onPromptStartedInternal(delegate)

        val firstDeny = MicrophonePermissionManager.onPermissionResultInternal(delegate, null, granted = false)
        assertEquals(MicPermissionState.NEEDS_PROMPT, firstDeny)

        // User checks "Don't ask again" -> rationale becomes false on second deny
        delegate.rationale = false
        val secondDeny = MicrophonePermissionManager.onPermissionResultInternal(delegate, null, granted = false)
        assertEquals(MicPermissionState.PERMANENTLY_DENIED, secondDeny)
        assertEquals(MicPermissionState.PERMANENTLY_DENIED, MicrophonePermissionManager.evaluateStateInternal(delegate, null))
    }

    @Test
    fun `granting from App Settings clears permanent denial immediately`() {
        val delegate = FakeMicDelegate(liveGranted = false, rationale = false)
        MicrophonePermissionManager.onPromptStartedInternal(delegate)
        MicrophonePermissionManager.onPermissionResultInternal(delegate, null, granted = false)
        assertEquals(MicPermissionState.PERMANENTLY_DENIED, MicrophonePermissionManager.evaluateStateInternal(delegate, null))

        // User enables Microphone in Android App Settings
        delegate.liveGranted = true
        val resumedState = MicrophonePermissionManager.evaluateStateInternal(delegate, null)
        assertEquals(MicPermissionState.GRANTED, resumedState)
        assertFalse(delegate.prefs["mic_permanently_denied"] ?: true)
    }

    @Test
    fun `security exception handler marks revoked or stays recoverable cleanly`() {
        val delegate = FakeMicDelegate(liveGranted = true, rationale = false)
        assertEquals(MicPermissionState.GRANTED, MicrophonePermissionManager.evaluateStateInternal(delegate, null))

        // Mid-session OS revocation triggers SecurityException
        delegate.liveGranted = false
        val recovered = MicrophonePermissionManager.onSecurityExceptionOrRevokedInternal(delegate, null)
        assertEquals(MicPermissionState.REVOKED_ONE_TIME, recovered)
        assertTrue(MicrophonePermissionManager.getUserMessage(recovered).contains("revoked", ignoreCase = true))
    }
}
