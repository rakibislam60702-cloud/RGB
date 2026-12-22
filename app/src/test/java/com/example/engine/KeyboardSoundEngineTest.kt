package com.example.engine

import android.view.KeyEvent
import com.example.model.KeyboardSettings
import com.example.model.SoundCategory
import com.example.model.SwitchSoundProfile
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSoundEngineTest {

    private fun resolveAssetsRoot(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate src/main/assets from ${File(".").absolutePath}")
    }

    @Test
    fun catalogContainsExact50UniquePlayableProfilesAndFiveCategoriesOfTen() {
        val playable = SwitchSoundProfile.playableEntries
        assertEquals(50, playable.size)
        assertEquals(51, SwitchSoundProfile.entries.size)
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.entries.first())

        val uniqueIds = playable.map { it.id }.toSet()
        assertEquals(50, uniqueIds.size)

        val uniqueNames = playable.map { it.displayName }.toSet()
        assertEquals(50, uniqueNames.size)

        val nonAllCategories = SoundCategory.entries.filter { it != SoundCategory.ALL }
        assertEquals(5, nonAllCategories.size)
        nonAllCategories.forEach { category ->
            val count = playable.count { it.category == category }
            assertEquals("Category ${category.displayName} must contain 10 profiles", 10, count)
        }
    }

    @Test
    fun all200BundledWavAssetsAndManifestExistAndNormalWaveformsAreUnique() {
        val assetsRoot = resolveAssetsRoot()
        val manifestFile = File(assetsRoot, "sounds/sound_asset_manifest.json")
        assertTrue("Expected sound_asset_manifest.json to exist", manifestFile.isFile)
        val manifestText = manifestFile.readText()

        val md5 = MessageDigest.getInstance("MD5")
        val normalHashes = mutableSetOf<String>()

        SwitchSoundProfile.playableEntries.forEach { profile ->
            val assetPaths = listOf(
                profile.normalAssetPath,
                profile.spaceAssetPath,
                profile.enterAssetPath,
                profile.modifierAssetPath
            )
            assetPaths.forEach { relPath ->
                val wav = File(assetsRoot, relPath)
                assertTrue("Missing WAV asset: $relPath", wav.isFile)
                assertTrue("Empty WAV asset: $relPath", wav.length() > 44L)
                val header = wav.inputStream().use { input ->
                    ByteArray(12).also { input.read(it) }
                }
                assertEquals("RIFF", String(header, 0, 4))
                assertEquals("WAVE", String(header, 8, 4))
            }
            assertTrue("Manifest missing profile id ${profile.id}", manifestText.contains("\"${profile.id}\""))

            val normalBytes = File(assetsRoot, profile.normalAssetPath).readBytes()
            val hash = md5.digest(normalBytes).joinToString("") { "%02x".format(it) }
            assertTrue("Duplicate normal waveform detected for ${profile.id}", normalHashes.add(hash))
        }

        assertEquals(50, normalHashes.size)
        // Verify no delete sound asset exists anywhere in assets/sounds
        val soundsDir = File(assetsRoot, "sounds")
        val deleteFiles = soundsDir.listFiles()?.filter { it.name.contains("_del", ignoreCase = true) }.orEmpty()
        assertTrue("Delete sound assets must not exist: $deleteFiles", deleteFiles.isEmpty())
    }

    @Test
    fun deleteActionsAreUnconditionallySilentAcrossAll50Profiles() {
        val deleteRawTokens = listOf(
            "DEL",
            "del",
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
        val deleteKeyCodes = listOf(
            KeyEvent.KEYCODE_DEL,
            KeyEvent.KEYCODE_FORWARD_DEL,
            KeyEvent.KEYCODE_CLEAR
        )

        deleteRawTokens.forEach { token ->
            assertTrue("Expected deletion token $token to be detected", SoundEventFilter.isDeletionAction(rawKey = token))
            val eventType = SoundEventFilter.classifyEvent(rawKey = token)
            assertEquals("Expected DELETE classification for $token", KeySoundType.DELETE, eventType)
            SwitchSoundProfile.playableEntries.forEach { profile ->
                assertFalse(
                    "Delete token $token must never play sound on $profile",
                    SoundEventFilter.shouldPlaySound(eventType, profile, volumePercent = 100f)
                )
            }
        }

        deleteKeyCodes.forEach { code ->
            assertTrue("Expected keyCode $code to be detected", SoundEventFilter.isDeletionAction(keyCode = code))
            val eventType = SoundEventFilter.classifyEvent(keyCode = code)
            assertEquals(KeySoundType.DELETE, eventType)
            assertFalse(SoundEventFilter.shouldPlaySound(eventType, SwitchSoundProfile.MECHANICAL_BLUE, 100f))
        }

        // Even if caller mistakenly asks for NORMAL with isDeleteKey=true, DELETE wins.
        val forcedDelete = SoundEventFilter.classifyEvent(
            requestedType = KeySoundType.NORMAL,
            rawKey = "a",
            isDeleteKey = true
        )
        assertEquals(KeySoundType.DELETE, forcedDelete)
        assertEquals(0f, SoundEventFilter.computePlaybackGain(100f, KeySoundType.DELETE), 0.0001f)
    }

    @Test
    fun keyClassificationAndGainCurvesMatchAcousticRoles() {
        assertEquals(KeySoundType.NORMAL, SoundEventFilter.classifyEvent(rawKey = "a"))
        assertEquals(KeySoundType.SPACE, SoundEventFilter.classifyEvent(rawKey = "SPACE"))
        assertEquals(KeySoundType.SPACE, SoundEventFilter.classifyEvent(rawKey = " "))
        assertEquals(KeySoundType.ENTER, SoundEventFilter.classifyEvent(rawKey = "ENTER"))
        assertEquals(KeySoundType.ENTER, SoundEventFilter.classifyEvent(rawKey = "SEARCH"))
        assertEquals(KeySoundType.MODIFIER, SoundEventFilter.classifyEvent(rawKey = "SHIFT"))
        assertEquals(KeySoundType.MODIFIER, SoundEventFilter.classifyEvent(rawKey = "GLOBE", isModifier = true))

        assertFalse(SoundEventFilter.shouldPlaySound(KeySoundType.NORMAL, SwitchSoundProfile.SILENT, 100f))
        assertFalse(SoundEventFilter.shouldPlaySound(KeySoundType.NORMAL, SwitchSoundProfile.MECHANICAL_BLUE, 0f))
        assertTrue(SoundEventFilter.shouldPlaySound(KeySoundType.NORMAL, SwitchSoundProfile.MECHANICAL_BLUE, 75f))

        val enterGain = SoundEventFilter.computePlaybackGain(75f, KeySoundType.ENTER)
        val normalGain = SoundEventFilter.computePlaybackGain(75f, KeySoundType.NORMAL)
        val spaceGain = SoundEventFilter.computePlaybackGain(75f, KeySoundType.SPACE)
        val modGain = SoundEventFilter.computePlaybackGain(75f, KeySoundType.MODIFIER)
        assertTrue(enterGain > normalGain)
        assertTrue(normalGain > spaceGain)
        assertTrue(spaceGain > modGain)
        assertTrue(modGain > 0f)
    }

    @Test
    fun legacySavedProfileNamesMigrateSafelyToSilentDefaultOff() {
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.DEFAULT_PROFILE)
        assertEquals(SwitchSoundProfile.MECHANICAL_BROWN, SwitchSoundProfile.DEFAULT_ENABLED_PROFILE)
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.fromSavedName("COMPUTER_MECHANICAL"))
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.fromSavedName("HOLY_PANDA_THOCK"))
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.fromSavedName(null))
        assertEquals(SwitchSoundProfile.SILENT, SwitchSoundProfile.fromSavedName("SILENT"))
        assertEquals(SwitchSoundProfile.ZARA_SIGNATURE, SwitchSoundProfile.fromSavedName("zara_signature"))
        assertEquals(SwitchSoundProfile.SILENT, KeyboardSettings().switchSound)
        assertFalse(SoundEventFilter.shouldPlaySound(KeySoundType.NORMAL, KeyboardSettings().switchSound, KeyboardSettings().soundVolumePercent))
    }
}
