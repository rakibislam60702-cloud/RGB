package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.FinalProductionKeyboardSuite
import com.example.data.FullAndFinalKeyboardEngine
import com.example.data.KeyboardMonetizationEngine
import com.example.data.KeyboardPreferencesRepository
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.model.KeyboardSettings
import com.example.model.SwitchSoundProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SoundDefaultOffAndAdUnlockTest {

    @Test
    fun freshInstallHasTypingSoundOffAcrossAllEngines() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.DEFAULT_PROFILE)
        assertEquals(SwitchSoundProfile.SILENT, KeyboardSettings().switchSound)
        assertFalse(FinalProductionKeyboardSuite.getQuickSettings(context).soundEnabled)
        assertFalse(FullAndFinalKeyboardEngine.getQuickSettings(context).soundEnabled)

        val repo = KeyboardPreferencesRepository.getInstance(context)
        repo.ensureSoundDefaultMigrated()
        val settingsAfterMigration = repo.settingsFlow.first()
        assertEquals(SwitchSoundProfile.SILENT, settingsAfterMigration.switchSound)

        // Repeated restart / migration call must never turn sound back ON automatically
        repo.ensureSoundDefaultMigrated()
        assertEquals(SwitchSoundProfile.SILENT, repo.settingsFlow.first().switchSound)
    }

    @Test
    fun resetDefaultsKeepsTypingSoundOff() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KeyboardPreferencesRepository.getInstance(context)

        repo.updateSwitchSound(SwitchSoundProfile.MECHANICAL_BROWN)
        assertEquals(SwitchSoundProfile.MECHANICAL_BROWN, repo.settingsFlow.first().switchSound)

        repo.resetDefaults()
        assertEquals(SwitchSoundProfile.SILENT, repo.settingsFlow.first().switchSound)
        assertEquals(SwitchSoundProfile.SILENT, repo.getCachedSettingsSnapshot().switchSound)
    }

    @Test
    fun nonSilentSoundProfilesRequireRewardedAdForNonVipUsers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = KeyboardMonetizationEngine.getInstance(context)

        assertTrue(FinalKeyboardAndAdsFix.shouldShowAdForItem(SectionCategory.SOUND_EFFECT, isVip = false))
        assertFalse(FinalKeyboardAndAdsFix.shouldShowAdForItem(SectionCategory.SOUND_EFFECT, isVip = true))

        for (profile in listOf(
            SwitchSoundProfile.MECHANICAL_BLUE,
            SwitchSoundProfile.MECHANICAL_BROWN,
            SwitchSoundProfile.LAPTOP_PREMIUM,
            SwitchSoundProfile.ZARA_SIGNATURE
        )) {
            val state = engine.getItemClaimState(
                uniqueItemId = MonetizationKeys.soundProfileKey(profile),
                category = SectionCategory.SOUND_EFFECT,
                isSelected = false,
                isVip = false
            )
            assertFalse("Expected ${profile.name} to be locked on fresh install", state.isUnlocked)
        }
    }
}
