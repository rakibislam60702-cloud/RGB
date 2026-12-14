package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.ClipboardHistoryManager

/**
 * Zero-permission translucent image picker Activity launched when the user manually picks an image
 * from the clipboard bar or when MediaStore auto screenshot detection permission is unavailable.
 * Preserves the original content URI without duplicating or compressing the image.
 */
class ManualImagePickerActivity : ComponentActivity() {

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val mimeType = runCatching { contentResolver.getType(uri) }
                .getOrNull()
                ?.takeIf { it.startsWith("image/") }
                ?: "image/png"
            ClipboardHistoryManager.getInstance(applicationContext)
                .setManualPickedImageClip(uri = uri, mimeType = mimeType)
        }
        finishQuietly()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            runCatching {
                pickImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                Toast.makeText(
                    applicationContext,
                    getString(R.string.manual_image_pick_failed),
                    Toast.LENGTH_SHORT
                ).show()
                finishQuietly()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun finishQuietly() {
        finish()
        overridePendingTransition(0, 0)
    }
}
