package com.example.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Single source of truth for runtime permissions across Android 12, 13, 14+:
 * - Microphone (`RECORD_AUDIO`): checked before every voice session, requested only from foreground
 *   Activities, tracks permanent denial cleanly, and offers App Settings when permanently denied.
 * - Screenshot MediaStore detection: checks version-specific image permissions (`READ_EXTERNAL_STORAGE`
 *   on API <= 32, `READ_MEDIA_IMAGES` on API 33+, `READ_MEDIA_VISUAL_USER_SELECTED` partial access
 *   awareness on API 34+) and disables auto-detection gracefully when unavailable.
 */
object KeyboardPermissionHelper {

    private const val PREFS_PERMISSIONS = "rakib_permissions_prefs"
    private const val KEY_MIC_PROMPTED_ONCE = "mic_permission_prompted_once"
    private const val KEY_MIC_DIALOG_SHOWN_ONCE = "mic_dialog_shown_once"
    private const val KEY_MIC_PERMANENTLY_DENIED = "mic_permanently_denied"
    private const val KEY_STORAGE_DIALOG_SHOWN_ONCE = "storage_dialog_shown_once"
    private const val KEY_STORAGE_PERMANENTLY_DENIED = "storage_permanently_denied"

    enum class ScreenshotPermissionAccess {
        FULL_AUTO_DETECTION,
        PARTIAL_USER_SELECTED,
        DENIED
    }

    fun hasAudioPermission(context: Context): Boolean {
        val granted = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (granted) {
            markAudioGranted(context)
        }
        return granted
    }

    fun markAudioGranted(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MIC_PERMANENTLY_DENIED, false)
                .putBoolean(KEY_MIC_PROMPTED_ONCE, true)
                .putBoolean(KEY_MIC_DIALOG_SHOWN_ONCE, true)
                .apply()
        }
    }

    fun markAudioPromptStarted(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MIC_PROMPTED_ONCE, true)
                .apply()
        }
    }

    fun isMicPermanentlyDenied(context: Context): Boolean {
        if (hasAudioPermission(context)) return false
        return runCatching {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
            val flagged = prefs.getBoolean(KEY_MIC_PERMANENTLY_DENIED, false)
            if (!flagged) return@runCatching false
            if (context is Activity) {
                val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                    context,
                    Manifest.permission.RECORD_AUDIO
                )
                if (canShowRationale) {
                    prefs.edit().putBoolean(KEY_MIC_PERMANENTLY_DENIED, false).apply()
                    return@runCatching false
                }
            }
            true
        }.getOrDefault(false)
    }

    fun recordAudioPermissionResult(activity: Activity, granted: Boolean) {
        val permPrefs = activity.applicationContext
            .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
        if (granted || hasAudioPermission(activity)) {
            permPrefs.edit()
                .putBoolean(KEY_MIC_PERMANENTLY_DENIED, false)
                .putBoolean(KEY_MIC_PROMPTED_ONCE, true)
                .putBoolean(KEY_MIC_DIALOG_SHOWN_ONCE, true)
                .apply()
            return
        }
        val canShowRationale = runCatching {
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.RECORD_AUDIO
            )
        }.getOrDefault(false)
        // On Android 11+, denying twice sets shouldShowRequestPermissionRationale == false -> permanently denied.
        // Also if user checked "Don't ask again" on the very first prompt, canShowRationale is false after callback.
        val permanentlyDenied = !canShowRationale
        permPrefs.edit()
            .putBoolean(KEY_MIC_PROMPTED_ONCE, true)
            .putBoolean(KEY_MIC_DIALOG_SHOWN_ONCE, true)
            .putBoolean(KEY_MIC_PERMANENTLY_DENIED, permanentlyDenied)
            .apply()
    }

    fun getScreenshotPermissionAccess(context: Context): ScreenshotPermissionAccess {
        return runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                    val fullImages = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_IMAGES
                    ) == PackageManager.PERMISSION_GRANTED
                    if (fullImages) {
                        markStorageGranted(context)
                        ScreenshotPermissionAccess.FULL_AUTO_DETECTION
                    } else {
                        val partialSelected = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                        ) == PackageManager.PERMISSION_GRANTED
                        if (partialSelected) {
                            ScreenshotPermissionAccess.PARTIAL_USER_SELECTED
                        } else {
                            ScreenshotPermissionAccess.DENIED
                        }
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    val imagesGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_IMAGES
                    ) == PackageManager.PERMISSION_GRANTED
                    if (imagesGranted) {
                        markStorageGranted(context)
                        ScreenshotPermissionAccess.FULL_AUTO_DETECTION
                    } else {
                        ScreenshotPermissionAccess.DENIED
                    }
                }
                else -> {
                    val legacyGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                    if (legacyGranted) {
                        markStorageGranted(context)
                        ScreenshotPermissionAccess.FULL_AUTO_DETECTION
                    } else {
                        ScreenshotPermissionAccess.DENIED
                    }
                }
            }
        }.getOrDefault(ScreenshotPermissionAccess.DENIED)
    }

    fun hasScreenshotDetectionPermission(context: Context): Boolean {
        return getScreenshotPermissionAccess(context) == ScreenshotPermissionAccess.FULL_AUTO_DETECTION
    }

    fun requiredScreenshotPermissionsForApi(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> {
        return when {
            sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            sdkInt >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES
            )
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
    }

    fun markStorageGranted(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_STORAGE_PERMANENTLY_DENIED, false)
                .putBoolean(KEY_STORAGE_DIALOG_SHOWN_ONCE, true)
                .apply()
        }
    }

    fun isStoragePermanentlyDenied(context: Context): Boolean {
        if (hasScreenshotDetectionPermission(context)) return false
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
                .getBoolean(KEY_STORAGE_PERMANENTLY_DENIED, false)
        }.getOrDefault(false)
    }

    fun recordStoragePermissionResult(activity: Activity, permissionsResult: Map<String, Boolean>) {
        val prefs = activity.applicationContext
            .getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
        if (hasScreenshotDetectionPermission(activity)) {
            markStorageGranted(activity)
            return
        }
        val primaryPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val canShowRationale = runCatching {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, primaryPerm)
        }.getOrDefault(false)
        val grantedPartial = permissionsResult[Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED] == true
        prefs.edit()
            .putBoolean(KEY_STORAGE_DIALOG_SHOWN_ONCE, true)
            .putBoolean(KEY_STORAGE_PERMANENTLY_DENIED, !canShowRationale && !grantedPartial)
            .apply()
    }

    fun openAppSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }
    }
}
