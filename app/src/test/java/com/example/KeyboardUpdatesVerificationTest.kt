package com.example

import android.Manifest
import com.example.data.ClipboardHistoryManager
import com.example.engine.OnlineVoiceTypingController
import com.example.model.LanguageCatalog
import com.example.permissions.KeyboardPermissionHelper
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardUpdatesVerificationTest {

    @Test
    fun storagePermissionsMatchAndroidVersions12_13_14Plus() {
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            KeyboardPermissionHelper.requiredScreenshotPermissionsForApi(32)
        )
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
            KeyboardPermissionHelper.requiredScreenshotPermissionsForApi(33)
        )
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            KeyboardPermissionHelper.requiredScreenshotPermissionsForApi(34)
        )
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            KeyboardPermissionHelper.requiredScreenshotPermissionsForApi(35)
        )
    }

    @Test
    fun screenshotMetadataFilterAcceptsScreenshotsOnlyAndRejectsCameraPhotos() {
        assertTrue(
            ClipboardHistoryManager.isEligibleScreenshotMetadata(
                displayName = "Screenshot_20261214_0800.png",
                bucketName = "Screenshots",
                relativePath = "Pictures/Screenshots/",
                mimeType = "image/png"
            )
        )
        assertTrue(
            ClipboardHistoryManager.isEligibleScreenshotMetadata(
                displayName = "IMG_8892.jpg",
                bucketName = "Screenshots",
                relativePath = "DCIM/Screenshots/",
                mimeType = "image/jpeg"
            )
        )
        assertFalse(
            ClipboardHistoryManager.isEligibleScreenshotMetadata(
                displayName = "IMG_20261214_0800.jpg",
                bucketName = "Camera",
                relativePath = "DCIM/Camera/",
                mimeType = "image/jpeg"
            )
        )
        assertFalse(
            ClipboardHistoryManager.isEligibleScreenshotMetadata(
                displayName = "Screenshot_recording.mp4",
                bucketName = "Screenshots",
                relativePath = "Movies/Screenshots/",
                mimeType = "video/mp4"
            )
        )
    }

    @Test
    fun voiceLocalesPreserveAllBuiltInLanguages() {
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.ENGLISH_IN,
            OnlineVoiceTypingController.localeForLanguageId("en")
        )
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.BENGALI_IN,
            OnlineVoiceTypingController.localeForLanguageId("bn")
        )
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.BANGLISH_IN,
            OnlineVoiceTypingController.localeForLanguageId(LanguageCatalog.BANGLISH_ID)
        )
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.HINDI_IN,
            OnlineVoiceTypingController.localeForLanguageId("hi")
        )
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.ARABIC_SA,
            OnlineVoiceTypingController.localeForLanguageId("ar")
        )
        assertEquals(
            OnlineVoiceTypingController.VoiceLocale.URDU_PK,
            OnlineVoiceTypingController.localeForLanguageId("ur")
        )
    }
}
