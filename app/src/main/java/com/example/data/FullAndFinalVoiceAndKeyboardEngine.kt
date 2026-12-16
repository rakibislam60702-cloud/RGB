package com.example.data

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.Executors

object FullAndFinalVoiceAndKeyboardEngine {

    private const val PREFS_NAME = "ai_keyboard_full_final_v4"
    private const val KEY_LAST_SHOT_ID = "last_shot_id_v4"
    private const val KEY_SHOT_DISMISSED = "shot_dismissed_v4"
    private const val KEY_LAST_CLIP_HASH = "last_clip_hash_v4"
    private const val KEY_CLIP_DISMISSED = "clip_dismissed_v4"
    private const val KEY_ENABLED_LANGS = "enabled_langs_v4"
    private const val KEY_ACTIVE_LANG_IDX = "active_lang_idx_v4"

    private val uiHandler: Handler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val bgPool = Executors.newCachedThreadPool { r ->
        Thread(r, "FullFinalVoiceBgWorker").apply { isDaemon = true }
    }

    @Volatile
    private var speechRecognizer: SpeechRecognizer? = null
    @Volatile
    private var isVoiceListening = false

    data class TopSuggestionPopup(
        val visible: Boolean = false,
        val type: String = "NONE", // "NONE", "CLIPBOARD", "SCREENSHOT"
        val text: String = "",
        val aboveKeyboard: Boolean = true,
        val colorfulBorder: Boolean = true
    )

    data class VoiceTypingCallbacks(
        val onListeningStarted: () -> Unit,
        val onPartialSpokenText: (String) -> Unit,
        val onFinalSpokenText: (String) -> Unit,
        val onVoiceStoppedOrError: (String) -> Unit,
        val onNeedPermission: () -> Unit,
        val onOpenSettings: () -> Unit
    )

    private fun isRunningInRobolectric(): Boolean {
        return runCatching {
            Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
        }.getOrDefault(false)
    }

    // 1. Gboard-style real voice-to-text typing (supports Bengali & English smoothly)
    fun startGboardLikeVoiceTyping(
        context: Context,
        languageCode: String = "bn-BD", // Use "bn-BD" / "bn-IN" for Bengali or "en-IN" / "en-US" for English
        callbacks: VoiceTypingCallbacks
    ) {
        try {
            val permState = com.example.permissions.MicrophonePermissionManager.evaluateState(
                context = context,
                activity = context as? Activity
            )
            if (permState != com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED) {
                if (permState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED) {
                    postMain { runCatching { callbacks.onOpenSettings() } }
                } else {
                    postMain { runCatching { callbacks.onNeedPermission() } }
                }
                return
            }

            stopGboardLikeVoiceTyping()

            val appCtx = context.applicationContext ?: context
            if (isRunningInRobolectric() || !SpeechRecognizer.isRecognitionAvailable(appCtx)) {
                postMain {
                    try {
                        callbacks.onVoiceStoppedOrError("Speech recognition not available on this device")
                    } catch (_: Exception) {
                    }
                }
                return
            }

            postMain {
                try {
                    val recognizer = try {
                        SpeechRecognizer.createSpeechRecognizer(appCtx)
                    } catch (_: SecurityException) {
                        val rev = com.example.permissions.MicrophonePermissionManager.onSecurityExceptionOrRevoked(appCtx)
                        callbacks.onVoiceStoppedOrError(
                            com.example.permissions.MicrophonePermissionManager.getUserMessage(rev)
                        )
                        return@postMain
                    }
                    speechRecognizer = recognizer

                    val localeTag = when (languageCode.trim().lowercase()) {
                        "bn", "bengali", "বাংলা" -> "bn-IN"
                        "en", "english" -> "en-IN"
                        else -> languageCode.trim().ifEmpty { "bn-IN" }
                    }

                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                        putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("bn-IN", "en-IN"))
                    }

                    recognizer.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            isVoiceListening = true
                            try {
                                callbacks.onListeningStarted()
                            } catch (_: Exception) {
                            }
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {}

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            isVoiceListening = false
                        }

                        override fun onError(error: Int) {
                            isVoiceListening = false
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                SpeechRecognizer.ERROR_CLIENT -> "Voice client reset"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                    val rev = com.example.permissions.MicrophonePermissionManager.onSecurityExceptionOrRevoked(appCtx)
                                    com.example.permissions.MicrophonePermissionManager.getUserMessage(rev)
                                }
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Check internet for voice typing"
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech matched"
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice busy, try again"
                                SpeechRecognizer.ERROR_SERVER -> "Voice server error"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No voice detected"
                                else -> "Voice error ($error)"
                            }
                            try {
                                callbacks.onVoiceStoppedOrError(msg)
                            } catch (_: Exception) {
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            isVoiceListening = false
                            try {
                                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                val bestText = matches?.firstOrNull()?.trim().orEmpty()
                                if (bestText.isNotEmpty()) {
                                    callbacks.onFinalSpokenText(bestText)
                                }
                            } catch (_: Exception) {
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            try {
                                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                val liveText = partial?.firstOrNull()?.trim().orEmpty()
                                if (liveText.isNotEmpty()) {
                                    callbacks.onPartialSpokenText(liveText)
                                }
                            } catch (_: Exception) {
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    try {
                        recognizer.startListening(intent)
                    } catch (_: SecurityException) {
                        isVoiceListening = false
                        val rev = com.example.permissions.MicrophonePermissionManager.onSecurityExceptionOrRevoked(appCtx)
                        runCatching {
                            callbacks.onVoiceStoppedOrError(
                                com.example.permissions.MicrophonePermissionManager.getUserMessage(rev)
                            )
                        }
                    }
                } catch (_: Exception) {
                    isVoiceListening = false
                    try {
                        callbacks.onVoiceStoppedOrError("Could not start voice typing")
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun stopGboardLikeVoiceTyping() {
        isVoiceListening = false
        postMain {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            } finally {
                speechRecognizer = null
            }
        }
    }

    fun isVoiceCurrentlyListening(): Boolean = isVoiceListening

    // 2. Microphone permission check: always live via MicrophonePermissionManager
    fun hasAudioPermission(context: Context): Boolean {
        return com.example.permissions.MicrophonePermissionManager.hasPermission(context)
    }

    // 3. Clipboard popup: shows ONCE above keyboard with colorful border, no auto-vanish timer,
    //    vanishes IMMEDIATELY on typing, and never repeats for the same copied text
    fun isClipboardDismissedOrShown(context: Context, copiedText: String?): Boolean {
        val clean = copiedText?.trim().orEmpty()
        if (clean.isEmpty()) return true
        return try {
            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hash = sha256(clean)
            val prevHash = prefs.getString(KEY_LAST_CLIP_HASH, "")
            val dismissed = prefs.getBoolean(KEY_CLIP_DISMISSED, false)
            hash == prevHash && dismissed
        } catch (_: Exception) {
            false
        }
    }

    fun markClipboardConsumed(context: Context, copiedText: String?) {
        val clean = copiedText?.trim().orEmpty()
        if (clean.isEmpty()) return
        try {
            val appCtx = context.applicationContext ?: context
            val hash = sha256(clean)
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_CLIP_HASH, hash)
                .putBoolean(KEY_CLIP_DISMISSED, true)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun showClipboardPopupOnce(
        context: Context,
        copiedText: String?,
        onPopup: (TopSuggestionPopup) -> Unit
    ) {
        try {
            val clean = copiedText?.trim().orEmpty()
            if (clean.isEmpty()) {
                postMain { onPopup(TopSuggestionPopup(visible = false)) }
                return
            }

            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hash = sha256(clean)
            val prevHash = prefs.getString(KEY_LAST_CLIP_HASH, "")
            val dismissed = prefs.getBoolean(KEY_CLIP_DISMISSED, false)

            if (hash == prevHash && dismissed) {
                postMain { onPopup(TopSuggestionPopup(visible = false)) }
                return
            }

            prefs.edit()
                .putString(KEY_LAST_CLIP_HASH, hash)
                .putBoolean(KEY_CLIP_DISMISSED, false)
                .apply()

            try {
                val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val currentText = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim()
                if (currentText != clean) {
                    cm?.setPrimaryClip(ClipData.newPlainText("CopiedText", clean))
                }
            } catch (_: Exception) {
            }

            postMain {
                onPopup(
                    TopSuggestionPopup(
                        visible = true,
                        type = "CLIPBOARD",
                        text = clean.take(64),
                        aboveKeyboard = true,
                        colorfulBorder = true
                    )
                )
            }
        } catch (_: Exception) {
            postMain { onPopup(TopSuggestionPopup(visible = false)) }
        }
    }

    // 4. Screenshot popup: same colorful-bordered style right above keyboard (never high in chat),
    //    shows ONCE per screenshot, vanishes IMMEDIATELY on typing, and never comes back again
    fun isScreenshotDismissed(context: Context, screenshotId: String): Boolean {
        val id = screenshotId.trim()
        if (id.isEmpty()) return true
        return try {
            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevId = prefs.getString(KEY_LAST_SHOT_ID, "")
            val dismissed = prefs.getBoolean(KEY_SHOT_DISMISSED, false)
            id == prevId && dismissed
        } catch (_: Exception) {
            false
        }
    }

    fun showScreenshotPopupOnce(
        context: Context,
        screenshotId: String,
        onPopup: (TopSuggestionPopup) -> Unit
    ) {
        try {
            val id = screenshotId.trim()
            if (id.isEmpty()) return

            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevId = prefs.getString(KEY_LAST_SHOT_ID, "")
            val dismissed = prefs.getBoolean(KEY_SHOT_DISMISSED, false)

            if (id == prevId && dismissed) {
                postMain { onPopup(TopSuggestionPopup(visible = false)) }
                return
            }

            prefs.edit()
                .putString(KEY_LAST_SHOT_ID, id)
                .putBoolean(KEY_SHOT_DISMISSED, false)
                .apply()

            postMain {
                onPopup(
                    TopSuggestionPopup(
                        visible = true,
                        type = "SCREENSHOT",
                        text = "Screenshot",
                        aboveKeyboard = true,
                        colorfulBorder = true
                    )
                )
            }
        } catch (_: Exception) {
            postMain { onPopup(TopSuggestionPopup(visible = false)) }
        }
    }

    // 5. Call on typing/key input: immediately dismisses both copy & screenshot popups
    fun onTypingDismissPopups(
        context: Context,
        onPopup: (TopSuggestionPopup) -> Unit = {}
    ) {
        try {
            val appCtx = context.applicationContext ?: context
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SHOT_DISMISSED, true)
                .putBoolean(KEY_CLIP_DISMISSED, true)
                .apply()
        } catch (_: Exception) {
        }
        postMain {
            onPopup(TopSuggestionPopup(visible = false, type = "NONE", text = ""))
        }
    }

    // 6. Globe key cycles ONLY active/downloaded languages without opening app/VIP
    fun cycleActiveLanguage(context: Context, onChanged: (String) -> Unit): String {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENABLED_LANGS, "English,বাংলা") ?: "English,বাংলা"
        val langs = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .ifEmpty { listOf("English", "বাংলা") }
        val currIdx = prefs.getInt(KEY_ACTIVE_LANG_IDX, 0)
        val nextIdx = (currIdx + 1) % langs.size
        prefs.edit().putInt(KEY_ACTIVE_LANG_IDX, nextIdx).apply()
        val nextLang = langs[nextIdx]
        postMain { onChanged(nextLang) }
        return nextLang
    }

    // 7. Clean "Zara Keyboard" label & crash guards for typing/voice hold
    fun getCleanInputMethodLabel(): String = "Zara Keyboard"

    fun showInputPicker(context: Context) {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
        }
    }

    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun safeRunOnUi(block: () -> Unit) {
        postMain {
            try {
                block()
            } catch (_: Exception) {
            }
        }
    }

    fun safeRunBackground(block: () -> Unit) {
        try {
            bgPool.execute {
                try {
                    block()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun postMain(action: () -> Unit) {
        try {
            val mainLooper = Looper.getMainLooper()
            if (mainLooper != null && Looper.myLooper() == mainLooper) {
                action()
            } else {
                uiHandler.post(action)
            }
        } catch (_: Throwable) {
        }
    }

    private fun sha256(value: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(value.toByteArray(StandardCharsets.UTF_8))
            runCatching { Base64.encodeToString(digest, Base64.NO_WRAP) }
                .getOrElse { java.util.Base64.getEncoder().encodeToString(digest) }
        } catch (_: Exception) {
            value.hashCode().toString()
        }
    }
}
