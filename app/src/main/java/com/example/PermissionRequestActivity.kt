package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.permissions.MicrophonePermissionManager

/**
 * Legacy helper Activity aligned with MicrophonePermissionManager so any permission result stays
 * synchronized with the unified foreground Activity permission tracker.
 */
class PermissionRequestActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val state = MicrophonePermissionManager.evaluateState(this, this)
        if (state == MicrophonePermissionManager.MicPermissionState.GRANTED) {
            finishQuietly()
            return
        }
        if (state == MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED) {
            MicrophonePermissionManager.openAppSettings(this)
            finishQuietly()
            return
        }

        MicrophonePermissionManager.onPromptStarted(this)
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQ_RECORD_AUDIO
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_RECORD_AUDIO) {
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            MicrophonePermissionManager.onPermissionResult(this, granted)
        }
        finishQuietly()
    }

    @Suppress("DEPRECATION")
    private fun finishQuietly() {
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val REQ_RECORD_AUDIO = 4091
    }
}
