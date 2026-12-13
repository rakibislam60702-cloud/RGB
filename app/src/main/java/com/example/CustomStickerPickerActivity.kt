package com.example

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.engine.RgbStickerGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lightweight zero-permission translucent Activity launched from the system IME Sticker Picker
 * when the user taps "Add Sticker". Opens the system Android Photo Picker (`PickVisualMedia.ImageOnly`),
 * imports & normalizes the chosen image to `filesDir/custom_stickers/`, and finishes cleanly back
 * into the active chat app without opening `MainActivity`.
 */
class CustomStickerPickerActivity : ComponentActivity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val pickStickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) {
            finishQuietly()
            return@registerForActivityResult
        }
        activityScope.launch {
            val imported = withContext(Dispatchers.IO) {
                RgbStickerGenerator.importCustomStickerFromUri(applicationContext, uri)
            }
            if (imported != null) {
                RgbStickerGenerator.markCustomStickerJustAdded(applicationContext)
                Toast.makeText(
                    applicationContext,
                    getString(R.string.sticker_added_toast),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    applicationContext,
                    getString(R.string.sticker_add_failed_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
            finishQuietly()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            runCatching {
                pickStickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                Toast.makeText(
                    applicationContext,
                    getString(R.string.sticker_add_failed_toast),
                    Toast.LENGTH_SHORT
                ).show()
                finishQuietly()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activityScope.cancel()
    }

    @Suppress("DEPRECATION")
    private fun finishQuietly() {
        finish()
        overridePendingTransition(0, 0)
    }
}
