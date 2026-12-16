package com.example.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Unified, single-source-of-truth runtime microphone permission manager across
 * Samsung (Galaxy M21 / One UI), Xiaomi/MIUI, Vivo, OPPO/Realme, Motorola, Pixel,
 * and Android 12/13/14+ (including Android 11+ one-time "Only this time" permissions).
 *
 * Rules enforced:
 * 1. NEVER stores a permanent `granted = true` boolean. Always queries live
 *    `ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)`.
 * 2. When permission is granted, callers start voice immediately with zero dialogs,
 *    never calling `requestPermissions()` or opening Settings.
 * 3. Detects Android 11+ one-time ("Only this time") revocations cleanly via prior-grant
 *    observation without misclassifying them as permanently denied.
 * 4. Marks permanent denial only when an explicit prompt denial occurs with
 *    `shouldShowRequestPermissionRationale == false`, and clears it immediately if
 *    rationale becomes true or permission is granted in App Settings.
 * 5. Never triggers `requestPermissions()` from `InputMethodService`; background/IME callers
 *    route to a foreground `Activity` or App Settings.
 */
object MicrophonePermissionManager {

    private const val PREFS_NAME = "rakib_permissions_prefs"
    private const val KEY_PROMPTED_ONCE = "mic_permission_prompted_once"
    private const val KEY_DIALOG_SHOWN_ONCE = "mic_dialog_shown_once"
    private const val KEY_PERMANENTLY_DENIED = "mic_permanently_denied"
    private const val KEY_WAS_OBSERVED_GRANTED = "mic_was_observed_granted"

    enum class MicPermissionState {
        GRANTED,
        NEEDS_PROMPT,
        REVOKED_ONE_TIME,
        PERMANENTLY_DENIED
    }

    internal interface PlatformDelegate {
        fun isRecordAudioGranted(): Boolean
        fun shouldShowRationale(activity: Activity?): Boolean
        fun getBoolean(key: String, defaultValue: Boolean): Boolean
        fun editBooleans(block: (MutableMap<String, Boolean>) -> Unit)
    }

    private class AndroidPlatformDelegate(private val context: Context) : PlatformDelegate {
        private val appContext = context.applicationContext ?: context
        private val prefs: SharedPreferences? = runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()

        override fun isRecordAudioGranted(): Boolean {
            return runCatching {
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        }

        override fun shouldShowRationale(activity: Activity?): Boolean {
            if (activity == null) return false
            return runCatching {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECORD_AUDIO
                )
            }.getOrDefault(false)
        }

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
            return runCatching {
                prefs?.getBoolean(key, defaultValue) ?: defaultValue
            }.getOrDefault(defaultValue)
        }

        override fun editBooleans(block: (MutableMap<String, Boolean>) -> Unit) {
            runCatching {
                val p = prefs ?: return
                val updates = linkedMapOf<String, Boolean>()
                block(updates)
                if (updates.isEmpty()) return
                val editor = p.edit()
                updates.forEach { (k, v) -> editor.putBoolean(k, v) }
                editor.apply()
            }
        }
    }

    fun hasPermission(context: Context): Boolean {
        return evaluateState(context, context as? Activity) == MicPermissionState.GRANTED
    }

    fun evaluateState(context: Context, activity: Activity? = context as? Activity): MicPermissionState {
        return evaluateStateInternal(AndroidPlatformDelegate(context), activity)
    }

    internal fun evaluateStateInternal(
        delegate: PlatformDelegate,
        activity: Activity? = null
    ): MicPermissionState {
        // Live system check ALWAYS wins. Never trust a cached granted boolean.
        if (delegate.isRecordAudioGranted()) {
            val needsClear = delegate.getBoolean(KEY_PERMANENTLY_DENIED, false) ||
                !delegate.getBoolean(KEY_WAS_OBSERVED_GRANTED, false)
            if (needsClear) {
                delegate.editBooleans {
                    it[KEY_PERMANENTLY_DENIED] = false
                    it[KEY_WAS_OBSERVED_GRANTED] = true
                    it[KEY_PROMPTED_ONCE] = true
                    it[KEY_DIALOG_SHOWN_ONCE] = true
                }
            }
            return MicPermissionState.GRANTED
        }

        val wasObservedGranted = delegate.getBoolean(KEY_WAS_OBSERVED_GRANTED, false)
        if (wasObservedGranted) {
            // Permission was granted earlier (e.g., "Only this time" or toggled off in Settings)
            // and is no longer granted now -> treat as revoked so user can cleanly re-allow.
            delegate.editBooleans {
                it[KEY_PERMANENTLY_DENIED] = false
            }
            return MicPermissionState.REVOKED_ONE_TIME
        }

        val flaggedPermanent = delegate.getBoolean(KEY_PERMANENTLY_DENIED, false)
        if (flaggedPermanent) {
            if (activity != null && delegate.shouldShowRationale(activity)) {
                // User changed Settings from "Deny" to "Ask every time" -> can prompt again!
                delegate.editBooleans {
                    it[KEY_PERMANENTLY_DENIED] = false
                }
                return MicPermissionState.NEEDS_PROMPT
            }
            return MicPermissionState.PERMANENTLY_DENIED
        }

        return MicPermissionState.NEEDS_PROMPT
    }

    fun isPermanentlyDenied(context: Context): Boolean {
        return evaluateState(context, context as? Activity) == MicPermissionState.PERMANENTLY_DENIED
    }

    fun onPromptStarted(context: Context) {
        onPromptStartedInternal(AndroidPlatformDelegate(context))
    }

    internal fun onPromptStartedInternal(delegate: PlatformDelegate) {
        delegate.editBooleans {
            it[KEY_PROMPTED_ONCE] = true
        }
    }

    fun onPermissionResult(activity: Activity, granted: Boolean): MicPermissionState {
        return onPermissionResultInternal(AndroidPlatformDelegate(activity), activity, granted)
    }

    internal fun onPermissionResultInternal(
        delegate: PlatformDelegate,
        activity: Activity?,
        granted: Boolean
    ): MicPermissionState {
        val liveGranted = granted || delegate.isRecordAudioGranted()
        if (liveGranted) {
            delegate.editBooleans {
                it[KEY_PERMANENTLY_DENIED] = false
                it[KEY_WAS_OBSERVED_GRANTED] = true
                it[KEY_PROMPTED_ONCE] = true
                it[KEY_DIALOG_SHOWN_ONCE] = true
            }
            return MicPermissionState.GRANTED
        }

        val canShowRationale = delegate.shouldShowRationale(activity)
        val permanentlyDenied = !canShowRationale
        delegate.editBooleans {
            it[KEY_PROMPTED_ONCE] = true
            it[KEY_DIALOG_SHOWN_ONCE] = true
            it[KEY_WAS_OBSERVED_GRANTED] = false
            it[KEY_PERMANENTLY_DENIED] = permanentlyDenied
        }
        return if (permanentlyDenied) {
            MicPermissionState.PERMANENTLY_DENIED
        } else {
            MicPermissionState.NEEDS_PROMPT
        }
    }

    fun onObservedGranted(context: Context) {
        AndroidPlatformDelegate(context).editBooleans {
            it[KEY_PERMANENTLY_DENIED] = false
            it[KEY_WAS_OBSERVED_GRANTED] = true
            it[KEY_PROMPTED_ONCE] = true
            it[KEY_DIALOG_SHOWN_ONCE] = true
        }
    }

    /**
     * Called when `SpeechRecognizer` throws `SecurityException` or reports
     * `ERROR_INSUFFICIENT_PERMISSIONS` on OEM devices (e.g., Xiaomi/Vivo app-ops or
     * Android 11+ one-time auto-revocation mid-session).
     */
    fun onSecurityExceptionOrRevoked(context: Context): MicPermissionState {
        return onSecurityExceptionOrRevokedInternal(AndroidPlatformDelegate(context), context as? Activity)
    }

    internal fun onSecurityExceptionOrRevokedInternal(
        delegate: PlatformDelegate,
        activity: Activity? = null
    ): MicPermissionState {
        if (delegate.isRecordAudioGranted()) {
            // System permission shows granted, yet OEM blocked audio/app-ops; keep recoverable.
            return MicPermissionState.GRANTED
        }
        return evaluateStateInternal(delegate, activity)
    }

    fun handleMicRequest(
        context: Context,
        onGranted: () -> Unit,
        onRequestViaActivity: (MicPermissionState) -> Unit,
        onOpenAppSettings: () -> Unit
    ) {
        val state = evaluateState(context, context as? Activity)
        when (state) {
            MicPermissionState.GRANTED -> onGranted()
            MicPermissionState.PERMANENTLY_DENIED -> onOpenAppSettings()
            MicPermissionState.NEEDS_PROMPT,
            MicPermissionState.REVOKED_ONE_TIME -> onRequestViaActivity(state)
        }
    }

    fun getUserMessage(state: MicPermissionState): String = when (state) {
        MicPermissionState.GRANTED ->
            "Microphone permission granted"
        MicPermissionState.REVOKED_ONE_TIME ->
            "One-time microphone permission expired or was revoked. Tap Allow to re-enable voice typing."
        MicPermissionState.PERMANENTLY_DENIED ->
            "Microphone permission is blocked in Android settings. Open App Settings and enable Microphone to use voice typing."
        MicPermissionState.NEEDS_PROMPT ->
            "Please allow microphone permission to use voice input."
    }

    fun getPrimaryActionLabel(state: MicPermissionState): String = when (state) {
        MicPermissionState.GRANTED -> "Granted ✓"
        MicPermissionState.REVOKED_ONE_TIME -> "Allow Again"
        MicPermissionState.PERMANENTLY_DENIED -> "Open App Settings"
        MicPermissionState.NEEDS_PROMPT -> "Allow"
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
