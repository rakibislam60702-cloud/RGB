package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.permissions.KeyboardPermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class ScreenshotClip(
    val uri: Uri,
    val timestampMs: Long,
    val mimeType: String = "image/png"
)

private data class StoredClipRecord(
    val text: String,
    val timestampMs: Long
)

/**
 * Manages real system clipboard history and lifecycle-safe MediaStore screenshot detection:
 * - Filters out internal app URLs / RTDB endpoints / UPI payment intents.
 * - Auto-deletes saved clipboard items older than 1 hour ([ONE_HOUR_MS]).
 * - Registers a MediaStore [ContentObserver] only while the keyboard is visible and storage
 *   permission is granted, inspecting only the newest eligible screenshot row (never full gallery).
 * - Preserves original MediaStore / Photo Picker URIs without duplicating or compressing images.
 * - Keeps screenshot previews visible until the user starts typing, manually dismisses, or taps.
 */
class ClipboardHistoryManager private constructor(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val clipboardManager = runCatching {
        appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }.getOrNull()
    private val prefs = runCatching {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }.getOrNull()
    private val ioExecutor = runCatching { Executors.newSingleThreadExecutor() }.getOrNull()

    private var clipRecords: MutableList<StoredClipRecord> = runCatching {
        loadPersistedRecords().toMutableList()
    }.getOrDefault(mutableListOf())
    private val _clips = MutableStateFlow(clipRecords.map { it.text })
    val clips: StateFlow<List<String>> = _clips.asStateFlow()

    private val _hasFreshTextClip = MutableStateFlow(false)
    val hasFreshTextClip: StateFlow<Boolean> = _hasFreshTextClip.asStateFlow()

    private val _freshTextClipTimestampMs = MutableStateFlow(0L)
    val freshTextClipTimestampMs: StateFlow<Long> = _freshTextClipTimestampMs.asStateFlow()

    private val _latestScreenshotClip = MutableStateFlow<ScreenshotClip?>(null)
    val latestScreenshotClip: StateFlow<ScreenshotClip?> = _latestScreenshotClip.asStateFlow()

    private val _isScreenshotAutoDetectionEnabled = MutableStateFlow(
        KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)
    )
    val isScreenshotAutoDetectionEnabled: StateFlow<Boolean> = _isScreenshotAutoDetectionEnabled.asStateFlow()

    @Volatile
    private var pendingManualPickedImage: ScreenshotClip? = null

    private var lastPastedTextSignature: String? = null
    private var lastDismissedTextSignature: String? = null
    private var lastObservedTextSignature: String? = null
    private var lastDismissedScreenshotUri: String? = runCatching {
        prefs?.getString(KEY_LAST_HANDLED_SHOT_URI, null)
    }.getOrNull()
    private var lastDetectedMediaId: Long = -1L

    private val isObserverRegistered = AtomicBoolean(false)

    @Volatile
    private var observerSessionStartedSec: Long = 0L

    @Volatile
    private var lastChangedUri: Uri? = null

    private val pendingInspectRunnable = Runnable {
        val targetUri = lastChangedUri
        lastChangedUri = null
        if (isObserverRegistered.get() && KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)) {
            inspectNewestScreenshotOnly(targetUri)
        }
    }

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        runCatching {
            lastPastedTextSignature = null
            lastDismissedTextSignature = null
            captureCurrentPrimaryClip(fromClipChangedEvent = true)
        }
    }

    private val mediaObserver: ContentObserver? by lazy {
        runCatching {
            object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    runCatching {
                        super.onChange(selfChange, uri)
                        if (!isObserverRegistered.get()) return
                        if (!KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)) {
                            stopScreenshotObserver()
                            return
                        }
                        if (uri != null && uri.lastPathSegment?.toLongOrNull() != null) {
                            lastChangedUri = uri
                        }
                        // Debounce slightly so Android MediaStore clears IS_PENDING=1 -> 0 before query
                        mainHandler.removeCallbacks(pendingInspectRunnable)
                        mainHandler.postDelayed(pendingInspectRunnable, MEDIA_SETTLE_DELAY_MS)
                    }
                }
            }
        }.getOrNull()
    }

    init {
        mainHandler.post {
            runCatching {
                clipboardManager?.addPrimaryClipChangedListener(clipListener)
            }
            FinalKeyboardAndAdsFix.runSmoothBackground {
                pruneExpiredClips()
                captureCurrentPrimaryClip(fromClipChangedEvent = false, suppressInitialColdPopup = true)
            }
        }
    }

    /**
     * Registers MediaStore ContentObserver when the keyboard becomes visible, ONLY if the
     * version-appropriate image permission is granted. Otherwise disables auto-detection gracefully.
     */
    fun startScreenshotObserver() {
        val hasPerm = KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)
        _isScreenshotAutoDetectionEnabled.value = hasPerm
        if (!hasPerm) {
            stopScreenshotObserver()
            return
        }
        val observer = mediaObserver ?: return
        if (isObserverRegistered.compareAndSet(false, true)) {
            observerSessionStartedSec = System.currentTimeMillis() / 1000L
            runCatching {
                appContext.contentResolver.registerContentObserver(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    true,
                    observer
                )
            }.onFailure {
                isObserverRegistered.set(false)
            }
        }
    }

    /**
     * Unregisters MediaStore ContentObserver when the keyboard is hidden or destroyed.
     */
    fun stopScreenshotObserver() {
        mainHandler.removeCallbacks(pendingInspectRunnable)
        lastChangedUri = null
        if (isObserverRegistered.compareAndSet(true, false)) {
            mediaObserver?.let { observer ->
                runCatching {
                    appContext.contentResolver.unregisterContentObserver(observer)
                }
            }
        }
    }

    fun refreshScreenshotPermissionStatus(): Boolean {
        val granted = KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)
        _isScreenshotAutoDetectionEnabled.value = granted
        if (!granted) {
            stopScreenshotObserver()
        }
        return granted
    }

    fun pruneExpiredClips(nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            val fresh = clipRecords.filter { rec ->
                rec.text.isNotBlank() &&
                    !isBlockedInternalClip(rec.text) &&
                    (nowMs - rec.timestampMs) in 0L..ONE_HOUR_MS
            }
            if (fresh.size != clipRecords.size) {
                clipRecords = fresh.toMutableList()
                _clips.value = clipRecords.map { it.text }
                persistRecords(clipRecords)
                if (clipRecords.isEmpty()) {
                    _hasFreshTextClip.value = false
                }
            }
            // Note: never auto-remove an active screenshot preview while the keyboard is visible.
        }
    }

    fun captureCurrentPrimaryClip(
        fromClipChangedEvent: Boolean = false,
        suppressInitialColdPopup: Boolean = false
    ) {
        val nowMs = System.currentTimeMillis()
        pruneExpiredClips(nowMs)
        runCatching {
            val clipData = clipboardManager?.primaryClip ?: return
            if (clipData.itemCount <= 0) return
            val item = clipData.getItemAt(0) ?: return

            // Ignore rich/image URI clips so screenshot URIs never clutter the text preview
            if (item.uri != null) return

            // Capture sanitized text clip and expose 1-tap auto-paste chip ONLY for newly copied text
            val text = runCatching { item.coerceToText(appContext)?.toString()?.trim() }.getOrNull()
            if (!text.isNullOrEmpty() && !isBlockedInternalClip(text)) {
                val signature = text.take(MAX_CLIP_CHARS)
                val persistedSeen = runCatching { prefs?.getString(KEY_LAST_SEEN_CLIP_SIG, null) }.getOrNull()
                if (suppressInitialColdPopup || (!fromClipChangedEvent && persistedSeen == null)) {
                    lastObservedTextSignature = signature
                    runCatching {
                        prefs?.edit()?.putString(KEY_LAST_SEEN_CLIP_SIG, signature)?.apply()
                    }
                    FullAndFinalKeyboardEngine.markClipboardTextConsumed(appContext, signature)
                    FullAndFinalVoiceAndKeyboardEngine.markClipboardConsumed(appContext, signature)
                    return
                }
                val isBrandNewObservation = fromClipChangedEvent ||
                    (signature != persistedSeen && signature != lastObservedTextSignature)
                lastObservedTextSignature = signature
                runCatching {
                    prefs?.edit()?.putString(KEY_LAST_SEEN_CLIP_SIG, signature)?.apply()
                }
                addSnippetInternal(signature, nowMs)
                if (isBrandNewObservation &&
                    signature != lastPastedTextSignature &&
                    signature != lastDismissedTextSignature &&
                    !FullAndFinalKeyboardEngine.isClipboardTextAlreadyConsumed(appContext, signature) &&
                    !FullAndFinalVoiceAndKeyboardEngine.isClipboardDismissedOrShown(appContext, signature)
                ) {
                    _freshTextClipTimestampMs.value = nowMs
                    _hasFreshTextClip.value = true
                }
            }
        }
    }

    fun markClipboardPasted(pastedText: String) {
        val sig = pastedText.trim().take(MAX_CLIP_CHARS)
        lastPastedTextSignature = sig
        lastDismissedTextSignature = sig
        lastObservedTextSignature = sig
        runCatching { prefs?.edit()?.putString(KEY_LAST_SEEN_CLIP_SIG, sig)?.apply() }
        FullAndFinalKeyboardEngine.markClipboardTextConsumed(appContext, sig)
        FullAndFinalVoiceAndKeyboardEngine.markClipboardConsumed(appContext, sig)
        _hasFreshTextClip.value = false
    }

    /** Dismisses the one-time clipboard quick-paste suggestion chip as soon as user types or closes it. */
    fun dismissFreshTextClip() {
        val sig = lastObservedTextSignature ?: _clips.value.firstOrNull()
        if (!sig.isNullOrBlank()) {
            lastDismissedTextSignature = sig
            runCatching { prefs?.edit()?.putString(KEY_LAST_SEEN_CLIP_SIG, sig)?.apply() }
            FullAndFinalKeyboardEngine.markClipboardTextConsumed(appContext, sig)
            FullAndFinalVoiceAndKeyboardEngine.markClipboardConsumed(appContext, sig)
        }
        _hasFreshTextClip.value = false
    }

    fun dismissScreenshotClip() {
        _latestScreenshotClip.value?.uri?.toString()?.let { uriStr ->
            lastDismissedScreenshotUri = uriStr
            runCatching { prefs?.edit()?.putString(KEY_LAST_HANDLED_SHOT_URI, uriStr)?.apply() }
            FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(appContext)
        }
        _latestScreenshotClip.value = null
    }

    fun markScreenshotInserted(uri: Uri) {
        val uriStr = uri.toString()
        lastDismissedScreenshotUri = uriStr
        runCatching { prefs?.edit()?.putString(KEY_LAST_HANDLED_SHOT_URI, uriStr)?.apply() }
        _latestScreenshotClip.value = null
    }

    fun setManualPickedImageClip(uri: Uri, mimeType: String = "image/png") {
        val clip = ScreenshotClip(
            uri = uri,
            timestampMs = System.currentTimeMillis(),
            mimeType = mimeType.ifBlank { "image/png" }
        )
        pendingManualPickedImage = clip
        lastDismissedScreenshotUri = null
        _latestScreenshotClip.value = clip
    }

    fun consumePendingManualImageClip(): ScreenshotClip? {
        val picked = pendingManualPickedImage
        pendingManualPickedImage = null
        return picked
    }

    fun setScreenshotClipForTesting(uri: Uri, mimeType: String = "image/png") {
        lastDismissedScreenshotUri = null
        lastDetectedMediaId = -1L
        updateScreenshotClip(uri = uri, mimeType = mimeType, mediaId = -1L, forceNew = true)
    }

    private fun updateScreenshotClip(
        uri: Uri,
        mimeType: String,
        mediaId: Long = -1L,
        forceNew: Boolean = false
    ) {
        val uriStr = uri.toString()
        if (!forceNew && uriStr == lastDismissedScreenshotUri) {
            return
        }
        if (!forceNew && FullAndFinalVoiceAndKeyboardEngine.isScreenshotDismissed(appContext, uriStr)) {
            return
        }
        val current = _latestScreenshotClip.value
        if (!forceNew && current != null && current.uri == uri) {
            return
        }
        if (!forceNew && mediaId > 0L && mediaId == lastDetectedMediaId) {
            return
        }
        if (mediaId > 0L) {
            lastDetectedMediaId = mediaId
        }
        lastDismissedScreenshotUri = null
        _latestScreenshotClip.value = ScreenshotClip(
            uri = uri,
            timestampMs = System.currentTimeMillis(),
            mimeType = mimeType
        )
    }

    /**
     * Queries ONLY the single newest eligible screenshot from MediaStore (never the whole gallery).
     */
    private fun inspectNewestScreenshotOnly(candidateItemUri: Uri?) {
        ioExecutor?.execute {
            runCatching {
                if (!KeyboardPermissionHelper.hasScreenshotDetectionPermission(appContext)) {
                    return@runCatching
                }
                val columns = buildList {
                    add(MediaStore.Images.Media._ID)
                    add(MediaStore.Images.Media.DISPLAY_NAME)
                    add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                    add(MediaStore.Images.Media.MIME_TYPE)
                    add(MediaStore.Images.Media.DATE_ADDED)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.Images.Media.RELATIVE_PATH)
                        add(MediaStore.Images.Media.IS_PENDING)
                    }
                }.toTypedArray()

                val minAddedSec = maxOf(
                    (observerSessionStartedSec - 10L),
                    (System.currentTimeMillis() / 1000L) - 90L
                ).coerceAtLeast(0L)

                val useSpecificUri = candidateItemUri != null &&
                    candidateItemUri.lastPathSegment?.toLongOrNull() != null
                val queryUri = if (useSpecificUri) {
                    candidateItemUri!!
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

                querySingleNewestRow(queryUri, columns, minAddedSec, useSpecificUri)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use
                    val idIdx = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                    val nameIdx = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                    val bucketIdx = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                    val dateIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                    val relIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                    } else {
                        -1
                    }
                    val pendingIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Images.Media.IS_PENDING)
                    } else {
                        -1
                    }

                    val isPending = if (pendingIdx >= 0) cursor.getInt(pendingIdx) == 1 else false
                    if (isPending) return@use

                    val mediaId = if (idIdx >= 0) cursor.getLong(idIdx) else -1L
                    val displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val bucketName = if (bucketIdx >= 0) cursor.getString(bucketIdx).orEmpty() else ""
                    val relativePath = if (relIdx >= 0) cursor.getString(relIdx).orEmpty() else ""
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else "image/png"
                    val dateAddedSec = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                    val nowSec = System.currentTimeMillis() / 1000L

                    val isNewlyCapturedWhileVisible = dateAddedSec == 0L ||
                        (dateAddedSec >= minAddedSec && (nowSec - dateAddedSec) in -5..120)
                    val looksLikeScreenshot = isEligibleScreenshotMetadata(
                        displayName = displayName,
                        bucketName = bucketName,
                        relativePath = relativePath,
                        mimeType = mime
                    )

                    if (isNewlyCapturedWhileVisible && looksLikeScreenshot) {
                        val contentUri = if (mediaId > 0L) {
                            ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
                        } else {
                            queryUri
                        }
                        updateScreenshotClip(
                            uri = contentUri,
                            mimeType = mime.ifBlank { "image/png" },
                            mediaId = mediaId
                        )
                    }
                }
            }
        }
    }

    private fun querySingleNewestRow(
        queryUri: Uri,
        projection: Array<String>,
        minAddedSec: Long,
        isSpecificItemUri: Boolean
    ): Cursor? {
        val selection = if (isSpecificItemUri) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Images.Media.DATE_ADDED} >= ? AND ${MediaStore.Images.Media.IS_PENDING} = 0"
        } else {
            "${MediaStore.Images.Media.DATE_ADDED} >= ?"
        }
        val selectionArgs = if (isSpecificItemUri) null else arrayOf(minAddedSec.toString())

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val args = Bundle().apply {
                if (selection != null) {
                    putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                    putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
                }
                putStringArray(
                    ContentResolver.QUERY_ARG_SORT_COLUMNS,
                    arrayOf(MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media._ID)
                )
                putInt(
                    ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                )
                putInt(ContentResolver.QUERY_ARG_LIMIT, 1)
            }
            appContext.contentResolver.query(queryUri, projection, args, null)
        } else {
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media._ID} DESC"
            appContext.contentResolver.query(queryUri, projection, selection, selectionArgs, sortOrder)
        }
    }

    fun copyAndSave(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || isBlockedInternalClip(cleaned)) return
        val sig = cleaned.take(MAX_CLIP_CHARS)
        lastPastedTextSignature = null
        lastDismissedTextSignature = null
        lastObservedTextSignature = sig
        runCatching { prefs?.edit()?.putString(KEY_LAST_SEEN_CLIP_SIG, sig)?.apply() }
        FinalKeyboardAndAdsFix.safeCopyText(appContext, "Zara Keyboard", cleaned)
        val ts = System.currentTimeMillis()
        addSnippetInternal(cleaned, ts)
        _freshTextClipTimestampMs.value = ts
        _hasFreshTextClip.value = true
    }

    fun removeClip(text: String) {
        clipRecords = clipRecords.filterNot { it.text == text }.toMutableList()
        _clips.value = clipRecords.map { it.text }
        if (clipRecords.isEmpty()) _hasFreshTextClip.value = false
        persistRecords(clipRecords)
    }

    fun clearAll() {
        clipRecords.clear()
        _clips.value = emptyList()
        _hasFreshTextClip.value = false
        _latestScreenshotClip.value = null
        pendingManualPickedImage = null
        FullAndFinalKeyboardEngine.clearOldClipboardHistory(appContext)
        FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(appContext)
        persistRecords(emptyList())
    }

    private fun addSnippetInternal(snippet: String, timestampMs: Long) {
        if (isBlockedInternalClip(snippet)) return
        val truncated = if (snippet.length > MAX_CLIP_CHARS) {
            snippet.take(MAX_CLIP_CHARS)
        } else {
            snippet
        }
        val filtered = clipRecords.filter { rec ->
            rec.text != truncated &&
                !isBlockedInternalClip(rec.text) &&
                (timestampMs - rec.timestampMs) in 0L..ONE_HOUR_MS
        }.toMutableList()
        filtered.add(0, StoredClipRecord(text = truncated, timestampMs = timestampMs))
        clipRecords = filtered.take(MAX_CLIPS).toMutableList()
        _clips.value = clipRecords.map { it.text }
        persistRecords(clipRecords)
    }

    /** Seeds a clip record with an explicit timestamp (used by unit tests for 1-hour expiry). */
    internal fun seedClipRecordForTesting(text: String, timestampMs: Long) {
        if (isBlockedInternalClip(text)) return
        clipRecords.removeAll { it.text == text }
        clipRecords.add(0, StoredClipRecord(text = text.take(MAX_CLIP_CHARS), timestampMs = timestampMs))
        pruneExpiredClips(System.currentTimeMillis())
        _clips.value = clipRecords.map { it.text }
        persistRecords(clipRecords)
    }

    private fun loadPersistedRecords(): List<StoredClipRecord> {
        val raw = runCatching { prefs?.getString(KEY_CLIPS, null) }.getOrNull() ?: return emptyList()
        val nowMs = System.currentTimeMillis()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    if (obj != null) {
                        val txt = obj.optString("t").trim()
                        val ts = obj.optLong("ts", 0L)
                        if (txt.isNotEmpty() && !isBlockedInternalClip(txt) && ts > 0L && (nowMs - ts) in 0L..ONE_HOUR_MS) {
                            add(StoredClipRecord(text = txt, timestampMs = ts))
                        }
                    } else {
                        val legacy = arr.optString(i).trim()
                        if (legacy.isNotEmpty() && !isBlockedInternalClip(legacy)) {
                            add(StoredClipRecord(text = legacy, timestampMs = nowMs))
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistRecords(list: List<StoredClipRecord>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("t", rec.text)
                        put("ts", rec.timestampMs)
                    }
                )
            }
            prefs?.edit()?.putString(KEY_CLIPS, arr.toString())?.apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "pro_rgb_clipboard_history"
        private const val KEY_CLIPS = "clips_json"
        private const val KEY_LAST_SEEN_CLIP_SIG = "last_seen_system_clip_sig"
        private const val KEY_LAST_HANDLED_SHOT_URI = "last_handled_shot_uri"
        private const val MAX_CLIPS = 20
        private const val MAX_CLIP_CHARS = 500
        private const val MEDIA_SETTLE_DELAY_MS = 280L
        const val ONE_HOUR_MS = 3_600_000L
        const val SCREENSHOT_FRESH_WINDOW_MS = 180_000L

        fun isEligibleScreenshotMetadata(
            displayName: String,
            bucketName: String,
            relativePath: String,
            mimeType: String
        ): Boolean {
            if (!mimeType.startsWith("image/", ignoreCase = true)) return false
            return displayName.contains("screenshot", ignoreCase = true) ||
                bucketName.contains("screenshot", ignoreCase = true) ||
                relativePath.contains("screenshot", ignoreCase = true)
        }

        fun isBlockedInternalClip(text: String): Boolean {
            val lower = text.lowercase()
            return lower.contains("firebaseio.com") ||
                lower.contains("firebaseapp.com") ||
                lower.contains("rakib-ai-keyboard") ||
                lower.contains("/admin_config") ||
                lower.contains("/pending_payments") ||
                lower.contains("upi://pay") ||
                lower.contains("6296603748") ||
                lower.contains("aikb_enc_v2") ||
                lower.contains("aikb_trial_v1")
        }

        @Volatile
        private var instance: ClipboardHistoryManager? = null

        fun getInstance(context: Context): ClipboardHistoryManager {
            val safeContext = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: ClipboardHistoryManager(safeContext).also {
                    instance = it
                }
            }
        }
    }
}
