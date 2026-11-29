package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.example.engine.StylishFontEngine
import com.example.security.StartupRecoveryTracker
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartupRecoveryTest {

    @After
    fun tearDown() {
        StartupRecoveryTracker.clear()
    }

    @Test
    fun `sanitizeStartupMessage strips all backend urls and internal paths`() {
        val leakedInputs = listOf(
            "Failed connecting to https://rakib-ai-keyboard-default-rtdb.firebaseio.com/devices/RK-1234",
            "FirebaseDatabase /admin_config/freeTrialDays exception",
            "Error on https://rakib-ai-keyboard.firebaseapp.com/pending_payments",
            "java.lang.IllegalStateException: FirebaseApp not initialized",
            ""
        )

        leakedInputs.forEach { raw ->
            val sanitized = StartupRecoveryTracker.sanitizeStartupMessage(raw)
            val lower = sanitized.lowercase()
            assertFalse("Must not contain firebase: $sanitized", lower.contains("firebase"))
            assertFalse("Must not contain firebaseio: $sanitized", lower.contains("firebaseio"))
            assertFalse("Must not contain project id: $sanitized", lower.contains("rakib-ai-keyboard"))
            assertFalse("Must not contain /devices: $sanitized", lower.contains("/devices"))
            assertFalse("Must not contain /admin_config: $sanitized", lower.contains("/admin_config"))
            assertFalse("Must not contain URLs: $sanitized", lower.contains("http://") || lower.contains("https://"))
            assertTrue(sanitized.isNotBlank())
        }
    }

    @Test
    fun `recordRecovery and dismiss manage visible recovery message safely`() {
        StartupRecoveryTracker.clear()
        assertNull(StartupRecoveryTracker.recoveryMessage.value)

        StartupRecoveryTracker.recordRecovery(
            component = "Cloud Auto-Sync",
            userFriendlyReason = "Continuing safely with cached status."
        )
        val recorded = StartupRecoveryTracker.recoveryMessage.value
        assertNotNull(recorded)
        assertEquals("Cloud Auto-Sync: Continuing safely with cached status.", recorded)

        StartupRecoveryTracker.dismiss()
        assertNull(StartupRecoveryTracker.recoveryMessage.value)
    }

    @Test
    fun `font fallback handles unknown or blank ids without throwing`() {
        assertEquals("en_normal", StylishFontEngine.findFontById("").id)
        assertEquals("en_normal", StylishFontEngine.findFontById("unknown_missing_font").id)
        assertEquals("Hello", StylishFontEngine.transformKeyOutput("Hello", "unknown_missing_font"))
    }

    @Test
    fun `StudioViewModel construction never throws even when Application services are unavailable`() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stubApp = object : Application() {
                override fun getApplicationContext(): Context = this
                override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
                    throw IllegalStateException("Simulated corrupted prefs on boot")
                }
                override fun getSystemService(name: String): Any? = null
            }
            val vm = StudioViewModel(stubApp)
            assertNotNull(vm.settings.value)
            assertNotNull(vm.licenseState.value)
            assertNotNull(vm.languagePacks.value)
            assertFalse(vm.appVersionLabel.isBlank())
            val recovery = vm.startupRecoveryMessage.value
            assertNotNull(recovery)
            assertFalse(recovery!!.lowercase().contains("firebase"))
            assertFalse(recovery.lowercase().contains("exception"))
        } finally {
            Dispatchers.resetMain()
        }
    }
}
