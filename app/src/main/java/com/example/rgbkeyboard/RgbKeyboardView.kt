package com.example.rgbkeyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.LanguagePackManager
import com.example.engine.BackspaceDoubleTapDetector
import com.example.engine.CalculatorKeypadLayout
import com.example.engine.KeySoundType
import com.example.engine.RgbLightingEngine
import com.example.engine.SoundEventFilter
import com.example.engine.StylishFontEngine
import com.example.keyboard.AdaptiveKeyboardLayoutMetrics
import com.example.keyboard.KeyboardLayoutData
import com.example.model.DynamicKeyboardLayout
import com.example.model.KeyboardSettings
import com.example.model.KeycapStyle
import com.example.model.LanguageCatalog
import com.example.model.RgbEffect
import com.example.model.TouchEffectVisualStyle
import com.example.model.TouchTypingEffect
import com.example.ui.theme.KeyBorderStyle
import com.example.ui.theme.KeySurfaceStyle
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Gboard-styled custom Canvas Keyboard View fused with Samsung Keys Cafe Touch Spark RGB,
 * persistent custom photo backgrounds, proper Shift/Caps Lock, and dynamic JSON language packs.
 */
class RgbKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onKeyAction: ((String) -> Unit)? = null
    var onDeleteWordAction: (() -> Unit)? = null
    var onBackspaceQuickDoubleTap: (() -> Unit)? = null
    var onNonBackspaceKeyDown: (() -> Unit)? = null
    var onKeyFeedback: ((Boolean) -> Unit)? = null
    var onKeySoundFeedback: ((KeySoundType, String?) -> Unit)? = null
    var onDeleteKeyFeedback: (() -> Unit)? = null
    var onEmojiModeChanged: ((Boolean) -> Unit)? = null
    var onEmojiOpenRequested: (() -> Unit)? = null
    var onLanguageToggleRequested: (() -> Unit)? = null
    var onCursorMove: ((Int) -> Unit)? = null
    var onSpaceCursorDragChanged: ((isDragging: Boolean, dragOffsetX: Float) -> Unit)? = null
    var onSpaceCursorSessionChanged: ((active: Boolean, touchX: Float, viewWidthPx: Float, density: Float) -> Unit)? = null
    var onSpaceCursorDragPosition: ((touchX: Float, viewWidthPx: Float, density: Float, uptimeMs: Long) -> Unit)? = null
    var onNumberPadChanged: ((Boolean) -> Unit)? = null
    var onSymbolsModeChanged: ((Boolean) -> Unit)? = null
    var allowTopOverflow: Boolean = true

    private var adaptiveKeyGapXDp: Float? = null
    private var adaptiveKeyGapYDp: Float? = null
    private var adaptiveDeckPadTopDp: Float? = null
    private var adaptiveDeckPadBottomDp: Float? = null

    private enum class ShiftMode { OFF, ONCE, CAPS_LOCK }

    private val languagePackManager: LanguagePackManager? = runCatching {
        LanguagePackManager.getInstance(context)
    }.getOrNull()
    private val customBgManager: CustomBackgroundManager? = runCatching {
        CustomBackgroundManager.getInstance(context)
    }.getOrNull()
    private var activeLanguageId: String = LanguageCatalog.ENGLISH_ID
    private var activeDynamicLayout: DynamicKeyboardLayout? = null
    private var isKarBarActive: Boolean = false

    private var shiftMode: ShiftMode = ShiftMode.OFF
    private var lastShiftTapMs: Long = 0L
    private var isSymbols = false
    private var isNumberPad = false
    private var isEmojiMode = false
    private var isSearchAction = false
    private var settings: KeyboardSettings = KeyboardSettings()
    /**
     * When true (24h VIP Trial, Lifetime VIP Unlocked, or in-app Live Demo Preview), renders full
     * Touch Spark / continuous RGB lighting and custom photo / banner backgrounds.
     * When false (Forever Free Standard Keyboard on real system IME after 24h), renders a clean,
     * fast standard matte-dark keyboard with RGB lighting and photo/banner themes turned OFF.
     */
    private var vipVisualsEnabled: Boolean = true
    @Volatile
    private var touchResponseBlocked: Boolean = false

    // Persistent Custom Photo & Built-in Banner Preset Background cache
    private var photoTheme: CustomPhotoTheme = runCatching {
        customBgManager?.getCurrentTheme()
    }.getOrNull() ?: CustomPhotoTheme()
    private var cachedPhotoBitmap: Bitmap? = null
    private var cachedPhotoKey: String = ""
    private val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val globeBitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val globeDstRect = RectF()
    private val neonGlobeBitmap: Bitmap? by lazy {
        runCatching { BitmapFactory.decodeResource(resources, R.drawable.ic_neon_globe) }.getOrNull()
    }
    private val photoDimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val photoSrcRect = Rect()
    private val photoDstRect = RectF()
    private val backdropBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val backdropGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val backdropWavePath = Path()
    private var cachedBackdropThemeId: Int = -1
    private var cachedBackdropW: Int = -1
    private var cachedBackdropH: Int = -1
    private var cachedBackdropBaseShader: LinearGradient? = null
    private var cachedBackdropOverlayShader: Shader? = null
    private val themeSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val themeAccentFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val themeFacetPath = Path()
    private val shiftArrowPath = Path()
    private val shiftFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private var rgbPhase = 0f
    private var pressedKeyBox: KeyBox? = null
    private var committedOnDown: Boolean = false
    private var longPressTriggered: Boolean = false
    private var pressedEmoji: String? = null
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var lastTouchX = 0f
    private var spaceDragAccum = 0f
    private var spaceCursorStartX = 0f
    private var spaceCursorPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var isSpaceDragging = false
    private var isSpaceCursorMode = false
    private var isSpaceEdgeAutoPanScheduled = false
    private var spaceCursorAnimProgress: Float = 0f
    private var spaceCursorTargetActive: Boolean = false
    private var spaceCursorAnimator: ValueAnimator? = null
    private val spaceCursorGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val spaceCursorFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val spaceCursorBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val spaceCursorRect = RectF()
    private val spaceCursorHaloRect = RectF()
    private var isGliding = false

    private val handler = Handler(Looper.getMainLooper())
    private val backspaceTapDetector = BackspaceDoubleTapDetector()
    private var isDeleting = false
    private var deleteHoldStartMs: Long = 0L
    private var lastInteractionMs: Long = SystemClock.uptimeMillis()
    private var isWindowPaused: Boolean = false

    private val spaceEdgePanRunnable = object : Runnable {
        override fun run() {
            if (!isSpaceCursorMode || !isAttachedToWindow || isWindowPaused) {
                isSpaceEdgeAutoPanScheduled = false
                return
            }
            val viewW = width.toFloat().coerceAtLeast(1f)
            val edgeZonePx = 14f * density
            if (lastTouchX <= edgeZonePx || lastTouchX >= viewW - edgeZonePx) {
                onSpaceCursorDragPosition?.invoke(lastTouchX, viewW, density, SystemClock.uptimeMillis())
                handler.postDelayed(this, 16L)
            } else {
                isSpaceEdgeAutoPanScheduled = false
            }
        }
    }

    private val particleScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val particleStateLock = Any()
    private data class ParticleSnapshot(
        val glows: List<ActiveKeyGlow> = emptyList(),
        val trails: List<TrailPoint> = emptyList(),
        val shockwaves: List<ShockwaveRing> = emptyList(),
        val embers: List<EmberSpark> = emptyList(),
        val cometPoints: List<CometKeyPoint> = emptyList()
    )
    private val particleSnapshotRef = AtomicReference(ParticleSnapshot())
    @Volatile
    private var lastParticlePruneMs: Long = 0L

    private data class KeyBox(
        val id: String,
        val rawKey: String,
        val displayLabel: String,
        val subLabel: String?,
        val longPressOutput: String?,
        val rect: RectF,
        val neonColor: Int,
        val rowIndex: Int,
        val colIndex: Int,
        val isKarBarKey: Boolean = false
    )

    private data class EmojiBox(val emoji: String, val rect: RectF)

    private data class ActiveKeyGlow(
        val keyId: String,
        var displayLabel: String,
        val rect: RectF,
        val neonColor: Int,
        val rowIndex: Int,
        val colIndex: Int,
        val pressedAtMs: Long,
        var releasedAtMs: Long? = null,
        val showPopup: Boolean
    )

    private data class TrailPoint(
        val x: Float,
        val y: Float,
        val timeMs: Long,
        val color: Int
    )

    private data class ShockwaveRing(
        val x: Float,
        val y: Float,
        val createdAtMs: Long,
        val color: Int
    )

    private data class EmberSpark(
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float,
        val sizePx: Float,
        val createdAtMs: Long,
        val color: Int
    )

    private data class CometKeyPoint(
        val x: Float,
        val y: Float,
        val createdAtMs: Long,
        val color: Int
    )

    // Built-in lightweight 4-Row Gboard English QWERTY layout (non-English layouts load dynamically from JSON)
    private val enRows = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("SHIFT", "Z", "X", "C", "V", "B", "N", "M", "DEL"),
        listOf("?123", ",", "GLOBE", "SPACE", ".", "ENTER")
    )
    private val enTopRowHints = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    private val symRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/"),
        listOf(CalculatorKeypadLayout.KEY_TO_NUMPAD, "*", "\"", "'", ":", ";", "!", "?", "DEL"),
        listOf("ABC", ",", "GLOBE", "SPACE", ".", "ENTER")
    )

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val keyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val keyShadowRect = RectF()
    private val keyTopHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val chassisBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private var cachedChassisW = 0
    private var cachedChassisH = 0
    private val puddingInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 14, 18, 27)
        style = Paint.Style.FILL
    }
    private val rgbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
    }
    private val rgbFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val sparkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val sparkBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.95f * density
    }
    private val keyGradientMatrix = Matrix()
    // Smoky-black translucent glass unit gradients matching Old-APK glassy keycap aesthetic
    private val defaultKeyUnitGradient = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(
            Color.argb(71, 30, 34, 53),
            Color.argb(51, 20, 24, 38)
        ),
        null,
        Shader.TileMode.CLAMP
    )
    private val defaultKeyBorderlessUnitGradient = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(
            Color.argb(43, 30, 34, 53),
            Color.argb(28, 20, 24, 38)
        ),
        null,
        Shader.TileMode.CLAMP
    )
    private val pressedKeyUnitGradient = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(Color.argb(122, 42, 48, 74), Color.argb(88, 26, 30, 48)),
        null,
        Shader.TileMode.CLAMP
    )
    // Uniform smoky glass for modifier keys so the entire deck matches cleanly
    private val actionBlueUnitGradient = defaultKeyUnitGradient
    private val actionBlueBorderlessUnitGradient = defaultKeyBorderlessUnitGradient
    private val actionBluePressedUnitGradient = pressedKeyUnitGradient
    private val spacebarFillUnitGradient = defaultKeyUnitGradient
    private val spacebarPressedFillUnitGradient = pressedKeyUnitGradient
    // Crisp thin frosted rim (0x78E2E8F0)
    private val glassRimUnitGradient = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(Color.argb(120, 226, 232, 240), Color.argb(120, 226, 232, 240)),
        null,
        Shader.TileMode.CLAMP
    )
    private val blueActionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(230, 37, 99, 235)
    }
    private var cachedActionLeft = -1f
    private var cachedActionTop = -1f
    private var cachedActionRight = -1f
    private var cachedActionBottom = -1f
    private var cachedActionShader: LinearGradient? = null
    private var cachedActionPressedShader: LinearGradient? = null
    private val vectorIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val normalTypeface: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val serifTypeface: Typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val italicTypeface: Typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    private val boldTypeface: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private var bengaliTypeface: Typeface = cachedBengaliTypeface ?: normalTypeface

    private val popupBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val popupHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }
    private val trailOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val trailCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = normalTypeface
    }
    private val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.RIGHT
        typeface = normalTypeface
        textSize = 9.5f * scaledDensity
    }

    private val shaderMatrix = Matrix()
    private var cachedShader: SweepGradient? = null
    private var cachedShaderW = 0
    private var cachedShaderH = 0
    private var cachedPaletteOrdinal = -1

    private val keyBoxes = mutableListOf<KeyBox>()
    private val emojiBoxes = mutableListOf<EmojiBox>()
    private val activeGlows = mutableListOf<ActiveKeyGlow>()
    private val trailPoints = mutableListOf<TrailPoint>()
    private val shockwaves = mutableListOf<ShockwaveRing>()
    private val embers = mutableListOf<EmberSpark>()
    private val cometPoints = mutableListOf<CometKeyPoint>()
    private var emojiBackRect = RectF()
    private var emojiDelRect = RectF()
    private val tempRect = RectF()
    private val bubbleRect = RectF()
    private val effectOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val diamondPath = Path()
    private val specialTouchRenderer = SpecialTouchEffectsRenderer(density)
    private val specialKeyTransform = SpecialTouchEffectsRenderer.KeyVisualTransform()

    init {
        if (!isInEditMode && cachedBengaliTypeface == null) {
            runCatching {
                ResourcesCompat.getFont(
                    context,
                    R.font.noto_sans_bengali,
                    object : ResourcesCompat.FontCallback() {
                        override fun onFontRetrieved(typeface: Typeface) {
                            cachedBengaliTypeface = typeface
                            bengaliTypeface = typeface
                            invalidate()
                        }

                        override fun onFontRetrievalFailed(reason: Int) = Unit
                    },
                    handler
                )
            }
        }
    }

    private val rgbAnimator: ValueAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 3500L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            val nowMs = SystemClock.uptimeMillis()
            if (isWindowPaused || !isAttachedToWindow) {
                if (isRunning) pause()
                return@addUpdateListener
            }
            val idleMs = nowMs - lastInteractionMs
            val activeTouchOrEffects = !touchResponseBlocked && (pressedKeyBox != null || isDeleting || hasActiveVisualEffects())
            val needsContinuousRgb = vipVisualsEnabled && settings.effect != RgbEffect.NORMAL_DEFAULT
            // Pause animation loop after idle timeout when no continuous ambient RGB or touch effect is running
            if (idleMs >= IDLE_PAUSE_MS && !activeTouchOrEffects && !needsContinuousRgb) {
                if (isRunning) pause()
                return@addUpdateListener
            }
            rgbPhase = it.animatedValue as Float
            if (activeTouchOrEffects && nowMs - lastParticlePruneMs >= 28L) {
                scheduleParticlePrune(nowMs)
            }
            if (needsContinuousRgb || activeTouchOrEffects) {
                postInvalidateOnAnimation()
            }
        }
    }

    private val deleteRunnable = object : Runnable {
        override fun run() {
            if (!isDeleting) return
            val nowMs = SystemClock.uptimeMillis()
            lastInteractionMs = nowMs
            backspaceTapDetector.onBackspaceHoldRepeat()
            val heldMs = nowMs - deleteHoldStartMs
            onDeleteKeyFeedback?.invoke()
            if (heldMs >= DELETE_WORD_ACCEL_MS && onDeleteWordAction != null) {
                onDeleteWordAction?.invoke()
                handler.postDelayed(this, DELETE_WORD_REPEAT_INTERVAL_MS)
            } else {
                onKeyAction?.invoke("DEL")
                handler.postDelayed(this, DELETE_CHAR_REPEAT_INTERVAL_MS)
            }
        }
    }

    private val longPressRunnable = Runnable {
        val active = pressedKeyBox ?: return@Runnable
        if (isGliding || isSpaceDragging) return@Runnable

        if (active.rawKey == "SHIFT") {
            // Long-press on Shift locks Caps Lock ON immediately
            longPressTriggered = true
            shiftMode = if (shiftMode == ShiftMode.CAPS_LOCK) ShiftMode.OFF else ShiftMode.CAPS_LOCK
            if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            dispatchKeySoundFeedback("SHIFT", isModifier = true)
            if (shiftMode != ShiftMode.OFF) isKarBarActive = false
            rebuildKeyBoxes()
            invalidate()
            return@Runnable
        }

        if (active.rawKey == "SPACE") {
            longPressTriggered = true
            isSpaceCursorMode = true
            isSpaceDragging = true
            spaceDragAccum = 0f
            spaceCursorStartX = lastTouchX
            setSpaceCursorActive(true)
            val viewW = width.toFloat().coerceAtLeast(1f)
            onSpaceCursorSessionChanged?.invoke(true, spaceCursorStartX, viewW, density)
            onSpaceCursorDragChanged?.invoke(true, 0f)
            if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            dispatchKeySoundFeedback("SHIFT", isModifier = true)
            invalidate()
            return@Runnable
        }

        if (active.rawKey == "," || active.rawKey == "،") {
            // Gboard Comma/Emoji long-press opens full categorized Emoji panel
            longPressTriggered = true
            if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            dispatchKeySoundFeedback(active.rawKey, isModifier = true)
            releaseCurrentGlow(SystemClock.uptimeMillis())
            pressedKeyBox = null
            if (onEmojiOpenRequested != null) {
                onEmojiOpenRequested?.invoke()
            } else {
                toggleEmojiMode()
            }
            return@Runnable
        }

        if (isSymbolSwitchKey(active.rawKey)) {
            // Long-pressing ?123 jumps straight into the Calculator Number Keypad
            longPressTriggered = true
            if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            dispatchKeySoundFeedback(active.rawKey, isModifier = true)
            setNumberPadMode(true)
            return@Runnable
        }

        val alt = active.longPressOutput ?: return@Runnable
        longPressTriggered = true
        if (settings.hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        // Because normal keys commit immediately on ACTION_DOWN for zero-lag typing,
        // swap the just-committed base character cleanly with its long-press alternate!
        if (committedOnDown) {
            onKeyAction?.invoke("DEL")
            onKeyAction?.invoke(alt)
        }
        updateGlowLabelAsync(active.id, if (alt == " ") "␣" else alt)
        postInvalidateOnAnimation()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isWindowPaused = false
        post {
            if (isAttachedToWindow && !isWindowPaused) {
                wakeAnimator()
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pauseAnimations()
        particleScope.coroutineContext.cancelChildren()
    }

    fun pauseAnimations() {
        isWindowPaused = true
        if (rgbAnimator.isStarted || rgbAnimator.isRunning) {
            rgbAnimator.cancel()
        }
        isDeleting = false
        committedOnDown = false
        val wasSpaceCursor = isSpaceCursorMode || isSpaceDragging
        isSpaceDragging = false
        isSpaceCursorMode = false
        isSpaceEdgeAutoPanScheduled = false
        spaceCursorPointerId = MotionEvent.INVALID_POINTER_ID
        if (wasSpaceCursor) {
            onSpaceCursorSessionChanged?.invoke(false, lastTouchX, width.toFloat().coerceAtLeast(1f), density)
            onSpaceCursorDragChanged?.invoke(false, 0f)
        }
        spaceCursorAnimator?.cancel()
        spaceCursorTargetActive = false
        spaceCursorAnimProgress = 0f
        pressedKeyBox = null
        pressedEmoji = null
        specialTouchRenderer.clearAll()
        backspaceTapDetector.reset()
        handler.removeCallbacks(deleteRunnable)
        handler.removeCallbacks(longPressRunnable)
        handler.removeCallbacks(spaceEdgePanRunnable)
    }

    private fun setSpaceCursorActive(active: Boolean) {
        if (spaceCursorTargetActive == active) return
        spaceCursorTargetActive = active
        spaceCursorAnimator?.cancel()
        val start = spaceCursorAnimProgress
        val end = if (active) 1f else 0f
        if (abs(end - start) < 0.001f) {
            spaceCursorAnimProgress = end
            invalidate()
            return
        }
        spaceCursorAnimator = ValueAnimator.ofFloat(start, end).apply {
            duration = if (active) 150L else 220L
            interpolator = if (active) {
                DecelerateInterpolator(1.6f)
            } else {
                OvershootInterpolator(1.25f)
            }
            addUpdateListener { anim ->
                spaceCursorAnimProgress = anim.animatedValue as Float
                postInvalidateOnAnimation()
            }
            start()
        }
    }

    fun resumeAnimations() {
        isWindowPaused = false
        wakeAnimator()
    }

    private fun wakeAnimator() {
        lastInteractionMs = SystemClock.uptimeMillis()
        if (!vipVisualsEnabled || isWindowPaused || !isAttachedToWindow) return
        if (!rgbAnimator.isStarted) {
            rgbAnimator.start()
        } else if (rgbAnimator.isPaused) {
            rgbAnimator.resume()
        }
    }

    fun setSearchAction(isSearch: Boolean) {
        if (isSearchAction != isSearch) {
            isSearchAction = isSearch
            invalidate()
        }
    }

    /**
     * Switches between the dedicated Calculator-Style Number & Math Keypad (auto-opened for
     * `TYPE_CLASS_NUMBER` / `TYPE_CLASS_PHONE` / `TYPE_CLASS_DATETIME` fields, or toggled manually
     * via the toolbar `123` button, Symbols `123` key, or `?123` long-press) and normal keyboard.
     */
    fun setNumberPadMode(enabled: Boolean) {
        val prevNumberPad = isNumberPad
        if (isNumberPad != enabled || (enabled && (isSymbols || isEmojiMode))) {
            isNumberPad = enabled
            if (enabled) {
                isSymbols = false
                isEmojiMode = false
                isKarBarActive = false
                onEmojiModeChanged?.invoke(false)
            }
            pressedKeyBox = null
            rebuildKeyBoxes()
            wakeAnimator()
            invalidate()
            if (prevNumberPad != isNumberPad) {
                onNumberPadChanged?.invoke(isNumberPad)
            }
        }
    }

    fun toggleNumberPad(): Boolean {
        setNumberPadMode(!isNumberPad)
        return isNumberPad
    }

    fun isNumberPadOpen(): Boolean = isNumberPad

    fun getBackspaceTopFromBottomPx(): Int {
        val delBox = keyBoxes.firstOrNull { it.rawKey == "DEL" }
        return if (delBox != null && height > 0) {
            (height - delBox.rect.top).toInt().coerceIn(0, height)
        } else {
            (height * 0.48f).toInt().coerceAtLeast(0)
        }
    }

    fun setVipVisualsEnabled(enabled: Boolean) {
        if (vipVisualsEnabled != enabled) {
            vipVisualsEnabled = enabled
            if (!enabled) {
                clearAllParticlesAsync()
                if (rgbAnimator.isStarted || rgbAnimator.isRunning) {
                    rgbAnimator.cancel()
                }
            } else {
                wakeAnimator()
            }
            rebuildKeyBoxes()
            invalidate()
        }
    }

    fun isVipVisualsEnabled(): Boolean = vipVisualsEnabled

    fun setTouchResponseBlocked(blocked: Boolean) {
        if (touchResponseBlocked != blocked) {
            touchResponseBlocked = blocked
            if (blocked) {
                clearAllParticlesAsync()
            }
            invalidate()
        }
    }

    fun isTouchResponseBlocked(): Boolean = touchResponseBlocked

    fun updatePhotoTheme(newTheme: CustomPhotoTheme) {
        photoTheme = newTheme
        reloadPhotoBitmapIfNeeded()
        invalidate()
    }

    private fun reloadPhotoBitmapIfNeeded() {
        val key = photoTheme.cacheKey
        if (key == cachedPhotoKey) return
        cachedPhotoKey = key
        val previous = cachedPhotoBitmap
        if (!photoTheme.hasPhoto) {
            cachedPhotoBitmap = null
            if (previous != null && !previous.isRecycled && customBgManager?.isSharedCachedBitmap(previous) != true) {
                runCatching { previous.recycle() }
            }
            return
        }

        val memCached = customBgManager?.getMemoryCachedBitmap(photoTheme)
        if (memCached != null) {
            cachedPhotoBitmap = memCached
            if (previous != null &&
                previous !== memCached &&
                !previous.isRecycled &&
                customBgManager?.isSharedCachedBitmap(previous) != true
            ) {
                runCatching { previous.recycle() }
            }
            return
        }

        // Decode/render off the main thread so SurfaceSyncGroup frame 1 commits immediately
        val targetTheme = photoTheme
        val mgr = customBgManager ?: return
        particleScope.launch(Dispatchers.IO) {
            val decoded = runCatching { mgr.decodeCachedBitmap(targetTheme) }.getOrNull()
            post {
                if (cachedPhotoKey == key && isAttachedToWindow) {
                    val prev = cachedPhotoBitmap
                    cachedPhotoBitmap = decoded
                    if (prev != null &&
                        prev !== decoded &&
                        !prev.isRecycled &&
                        mgr.isSharedCachedBitmap(prev) != true
                    ) {
                        runCatching { prev.recycle() }
                    }
                    invalidate()
                }
            }
        }
    }

    fun setActiveLanguage(langId: String) {
        val mgr = languagePackManager
        val loaded = when {
            mgr == null -> null
            langId == LanguageCatalog.BANGLISH_ID -> runCatching { mgr.loadLayoutFromDisk("bn") }.getOrNull()
            LanguageCatalog.isBuiltInId(langId) -> null
            else -> runCatching { mgr.loadLayoutFromDisk(langId) }.getOrNull()
        }
        val resolvedId = when {
            langId == LanguageCatalog.BANGLISH_ID -> LanguageCatalog.BANGLISH_ID
            loaded != null -> loaded.id
            else -> LanguageCatalog.ENGLISH_ID
        }
        val changed = resolvedId != activeLanguageId || loaded != activeDynamicLayout
        activeLanguageId = resolvedId
        activeDynamicLayout = loaded
        if (changed) {
            val prevNumberPad = isNumberPad
            isSymbols = false
            isNumberPad = false
            isEmojiMode = false
            shiftMode = ShiftMode.OFF
            isKarBarActive = false
            clearAllParticlesAsync()
            onEmojiModeChanged?.invoke(false)
            if (prevNumberPad) onNumberPadChanged?.invoke(false)
            rebuildKeyBoxes()
            wakeAnimator()
            invalidate()
        }
    }

    fun cycleDownloadedLanguage(allowVipLanguages: Boolean = vipVisualsEnabled): String {
        val downloaded = runCatching { languagePackManager?.getDownloadedLanguageIds() }.getOrNull().orEmpty()
        val cycleList = settings.enabledLanguageIds
            .filter {
                (LanguageCatalog.isBuiltInId(it) || it in downloaded) &&
                    (allowVipLanguages || it != LanguageCatalog.BANGLISH_ID)
            }
            .ifEmpty { listOf(LanguageCatalog.ENGLISH_ID) }
        val idx = cycleList.indexOf(activeLanguageId)
        val nextId = cycleList[(idx + 1) % cycleList.size]
        setActiveLanguage(nextId)
        return activeLanguageId
    }

    fun getActiveLanguageId(): String = activeLanguageId

    fun getActiveDynamicLayout(): DynamicKeyboardLayout? = activeDynamicLayout

    fun toggleEmojiMode() {
        isEmojiMode = !isEmojiMode
        pressedKeyBox = null
        pressedEmoji = null
        onEmojiModeChanged?.invoke(isEmojiMode)
        invalidate()
    }

    fun isEmojiModeOpen(): Boolean = isEmojiMode

    fun isSymbolsOpen(): Boolean = isSymbols

    fun applyAdaptiveLayoutMetrics(metrics: AdaptiveKeyboardLayoutMetrics) {
        val showNumChanged = metrics.layoutSpec.hasNumberRow != settings.showNumberRow
        val changed = adaptiveKeyGapXDp != metrics.keyGapXDp ||
            adaptiveKeyGapYDp != metrics.keyGapYDp ||
            adaptiveDeckPadTopDp != metrics.deckPadTopDp ||
            adaptiveDeckPadBottomDp != metrics.deckPadBottomDp ||
            showNumChanged
        adaptiveKeyGapXDp = metrics.keyGapXDp
        adaptiveKeyGapYDp = metrics.keyGapYDp
        adaptiveDeckPadTopDp = metrics.deckPadTopDp
        adaptiveDeckPadBottomDp = metrics.deckPadBottomDp
        if (changed) {
            rebuildKeyBoxes()
            invalidate()
        }
    }

    fun updateSettings(newSettings: KeyboardSettings) {
        val speedChanged = newSettings.animationSpeed != settings.animationSpeed
        val paletteChanged = newSettings.palette != settings.palette
        val fontChanged = newSettings.englishFontId != settings.englishFontId ||
            newSettings.bengaliFontId != settings.bengaliFontId
        val numberRowChanged = newSettings.showNumberRow != settings.showNumberRow
        val touchChanged = newSettings.touchEffect != settings.touchEffect
        settings = newSettings

        if (paletteChanged) cachedPaletteOrdinal = -1
        if (touchChanged) {
            specialTouchRenderer.clearAll()
        }
        if (speedChanged) {
            val targetDuration = (3500f / newSettings.animationSpeed.coerceIn(0.2f, 2.5f)).toLong()
            rgbAnimator.duration = targetDuration.coerceIn(900L, 14000L)
        }

        // Sync custom photo theme if updated in SharedPreferences
        photoTheme = runCatching { customBgManager?.getCurrentTheme() }.getOrNull() ?: photoTheme
        reloadPhotoBitmapIfNeeded()

        // Always verify dynamic JSON layout matches the requested activeLanguageId (handles fresh downloads too)
        val prevLangId = activeLanguageId
        setActiveLanguage(newSettings.activeLanguageId)
        if ((fontChanged || numberRowChanged) && prevLangId == activeLanguageId) {
            rebuildKeyBoxes()
        }
        post {
            if (isAttachedToWindow && !isWindowPaused) {
                wakeAnimator()
            }
        }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildKeyBoxes()
    }

    private fun hasActiveVisualEffects(): Boolean {
        if (touchResponseBlocked || !vipVisualsEnabled) return false
        if (settings.touchEffect.isSpecialEffect &&
            specialTouchRenderer.hasActiveAnimations(settings.touchEffect, SystemClock.uptimeMillis())
        ) {
            return true
        }
        val snap = particleSnapshotRef.get()
        return pressedKeyBox != null ||
            snap.glows.isNotEmpty() ||
            snap.trails.isNotEmpty() ||
            snap.shockwaves.isNotEmpty() ||
            snap.embers.isNotEmpty() ||
            snap.cometPoints.isNotEmpty()
    }

    private val isShifted: Boolean
        get() = shiftMode != ShiftMode.OFF

    private fun numberPadRows(): List<List<String>> {
        return CalculatorKeypadLayout.buildRows(activeLanguageId)
    }

    private fun currentNumberRow(): List<String>? {
        if (!settings.showNumberRow || isNumberPad || isSymbols) return null
        val dyn = activeDynamicLayout
        return if (dyn != null && dyn.topRowHints.isNotEmpty()) {
            if (activeLanguageId == LanguageCatalog.BANGLISH_ID) enTopRowHints else dyn.topRowHints
        } else {
            enTopRowHints
        }
    }

    private fun currentRows(): List<List<String>> {
        if (isNumberPad) return numberPadRows()
        if (isSymbols) return symRows
        val dyn = activeDynamicLayout
        val baseRows = if (dyn == null) {
            enRows
        } else {
            when {
                isShifted -> dyn.shiftRows
                isKarBarActive && dyn.karBar.isNotEmpty() && dyn.rows.isNotEmpty() -> {
                    // Dynamic Kar / Matra vowel-bar morphs Row 0 right after typing a consonant!
                    listOf(dyn.karBar) + dyn.rows.drop(1)
                }
                else -> dyn.rows
            }
        }
        val numRow = currentNumberRow() ?: return baseRows
        return listOf(numRow) + baseRows
    }

    private fun rebuildKeyBoxes() {
        keyBoxes.clear()
        if (width <= 0 || height <= 0 || isEmojiMode) return

        val rows = currentRows()
        if (rows.isEmpty()) return

        val hasDedicatedNumRow = currentNumberRow() != null
        val baseAlphaRowsCount = if (hasDedicatedNumRow) (rows.size - 1).coerceAtLeast(1) else rows.size
        val isFiveRow = !isNumberPad && rows.size >= 5
        val isCompactVertical = (height.toFloat() / density) < (if (isFiveRow) 175f else 155f)
        val gapX = (adaptiveKeyGapXDp ?: when {
            isNumberPad -> 5.2f
            isFiveRow -> 3.2f
            else -> 4.4f
        }) * density
        val gapY = (adaptiveKeyGapYDp ?: when {
            isCompactVertical && isFiveRow -> 3.0f
            isCompactVertical -> 4.0f
            isNumberPad -> 5.0f
            isFiveRow -> 4.0f
            else -> 5.5f
        }) * density
        val padTop = (adaptiveDeckPadTopDp ?: if (isFiveRow || isCompactVertical) 2.0f else 2.5f) * density
        val padBottom = (adaptiveDeckPadBottomDp ?: if (isFiveRow || isCompactVertical) 2.0f else 2.5f) * density
        val usableH = (height.toFloat() - padTop - padBottom - gapY * (rows.size - 1)).coerceAtLeast(1f)
        val rowH = usableH / rows.size

        val dyn = activeDynamicLayout
        val isEnglish = dyn == null
        val firstAlphaRowIndex = if (hasDedicatedNumRow) 1 else 0

        var curY = padTop
        rows.forEachIndexed { rIndex, row ->
            // Gboard symmetric inset for 9-key home rows (English ASDF or Urdu 9-key row)
            val useHomeRowInset = !isNumberPad && !isSymbols &&
                rIndex == firstAlphaRowIndex + 1 &&
                row.size == 9 &&
                baseAlphaRowsCount == 4
            val sideInset = if (useHomeRowInset) (width * 0.048f) else 0f

            val totalWeight = row.sumOf { keyWeight(it, isFiveRow, isNumberPad).toDouble() }.toFloat().coerceAtLeast(1f)
            val totalGapX = gapX * (row.size + 1) + sideInset * 2f
            val usableW = (width.toFloat() - totalGapX).coerceAtLeast(1f)

            val isRowKarBar = !isNumberPad && !isSymbols && !isShifted && isKarBarActive &&
                rIndex == firstAlphaRowIndex && dyn != null && dyn.karBar.isNotEmpty()

            var curX = gapX + sideInset
            val rowBottom = if (rIndex == rows.lastIndex) {
                (height.toFloat() - padBottom).coerceAtLeast(curY + 1f)
            } else {
                curY + rowH
            }
            row.forEachIndexed { cIndex, rawKey ->
                val weight = keyWeight(rawKey, isFiveRow, isNumberPad)
                val keyW = usableW * (weight / totalWeight)
                val rect = RectF(curX, curY, curX + keyW, rowBottom)
                val keyId = "${activeLanguageId}_${if (isNumberPad) "num" else "kb"}_${rIndex}_${cIndex}_$rawKey"

                val activeFontId = StylishFontEngine.defaultFontIdForLanguage(activeLanguageId)
                val displayLabel = when {
                    rawKey == "SPACE" -> when {
                        activeLanguageId == LanguageCatalog.BANGLISH_ID -> "বাংলিশ (BN-EN)"
                        else -> dyn?.spacebarLabel ?: "English"
                    }
                    rawKey == CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE -> "␣"
                    rawKey == CalculatorKeypadLayout.KEY_TO_NUMPAD -> "123"
                    rawKey == CalculatorKeypadLayout.KEY_TO_ALPHA -> if (activeLanguageId == "bn") "কখগ" else "ABC"
                    rawKey == CalculatorKeypadLayout.KEY_TO_SYMBOLS -> "!?#"
                    rawKey == "।" && activeLanguageId == LanguageCatalog.BANGLISH_ID -> "."
                    rawKey == "DEL" -> "⌫"
                    rawKey == "SHIFT" -> ""
                    rawKey == "ENTER" -> "↵"
                    rawKey == "GLOBE" -> ""
                    rawKey == "ABC" -> dyn?.backToAlphaLabel ?: "ABC"
                    isEnglish && !isSymbols && !isNumberPad && rawKey.length == 1 -> {
                        val baseCase = if (isShifted) rawKey.uppercase() else rawKey.lowercase()
                        StylishFontEngine.transformKeyOutput(baseCase, activeFontId)
                    }
                    else -> rawKey
                }

                // Gboard top-right sub-label hints & long-press characters from built-in English or dynamic JSON
                val subLabel: String?
                val longPressOut: String?
                when {
                    isNumberPad -> {
                        val numLp = CalculatorKeypadLayout.longPressPair(rawKey)
                        subLabel = numLp?.first
                        longPressOut = numLp?.second
                    }
                    isSymbolSwitchKey(rawKey) -> {
                        subLabel = "+="
                        longPressOut = CalculatorKeypadLayout.KEY_TO_NUMPAD
                    }
                    !hasDedicatedNumRow && !isSymbols && rIndex == firstAlphaRowIndex && isEnglish && cIndex < enTopRowHints.size -> {
                        subLabel = enTopRowHints[cIndex]
                        longPressOut = enTopRowHints[cIndex]
                    }
                    !hasDedicatedNumRow && !isSymbols && rIndex == firstAlphaRowIndex && !isShifted && !isRowKarBar && dyn != null && cIndex < dyn.topRowHints.size -> {
                        subLabel = dyn.topRowHints[cIndex]
                        longPressOut = dyn.topRowHints[cIndex]
                    }
                    !isSymbols && !isShifted && dyn != null && dyn.longPressMap.containsKey(rawKey) -> {
                        val alt = dyn.longPressMap[rawKey]
                        subLabel = alt
                        longPressOut = alt
                    }
                    rawKey == "," || rawKey == "،" -> {
                        subLabel = null
                        longPressOut = null
                    }
                    else -> {
                        subLabel = null
                        longPressOut = null
                    }
                }

                val neonArgb = RgbLightingEngine.distinctNeonColorForKey(
                    label = rawKey,
                    indexHint = rIndex * 13 + cIndex
                ).toArgb()

                keyBoxes.add(
                    KeyBox(
                        id = keyId,
                        rawKey = rawKey,
                        displayLabel = displayLabel,
                        subLabel = subLabel,
                        longPressOutput = longPressOut,
                        rect = rect,
                        neonColor = neonArgb,
                        rowIndex = rIndex,
                        colIndex = cIndex,
                        isKarBarKey = isRowKarBar
                    )
                )
                curX += keyW + gapX
            }
            curY = rowBottom + gapY
        }
    }

    data class KeyRowMeasurementReport(
        val rowCount: Int,
        val keyRowsTotalHeightPx: Int,
        val bottomRowHeightPx: Int,
        val unusedDeckVerticalSpacePx: Int
    )

    fun measureInternalRowsReport(): KeyRowMeasurementReport {
        if (keyBoxes.isEmpty() || height <= 0) {
            return KeyRowMeasurementReport(
                rowCount = currentRows().size,
                keyRowsTotalHeightPx = 0,
                bottomRowHeightPx = 0,
                unusedDeckVerticalSpacePx = height.coerceAtLeast(0)
            )
        }
        val minTop = keyBoxes.minOf { it.rect.top }
        val maxBottom = keyBoxes.maxOf { it.rect.bottom }
        val maxRowIdx = keyBoxes.maxOf { it.rowIndex }
        val bottomRowBoxes = keyBoxes.filter { it.rowIndex == maxRowIdx }
        val bottomRowH = if (bottomRowBoxes.isNotEmpty()) {
            (bottomRowBoxes.maxOf { it.rect.bottom } - bottomRowBoxes.minOf { it.rect.top }).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val totalSpan = (maxBottom - minTop).toInt().coerceAtLeast(0)
        val padBottomPx = ((adaptiveDeckPadBottomDp ?: 2.0f) * density).toInt()
        val padTopPx = ((adaptiveDeckPadTopDp ?: 2.0f) * density).toInt()
        val expectedSpan = (height - padTopPx - padBottomPx).coerceAtLeast(0)
        val unused = (expectedSpan - totalSpan).coerceAtLeast(0)
        return KeyRowMeasurementReport(
            rowCount = maxRowIdx + 1,
            keyRowsTotalHeightPx = totalSpan,
            bottomRowHeightPx = bottomRowH,
            unusedDeckVerticalSpacePx = unused
        )
    }

    private fun ensureSweepShader(): SweepGradient {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val existing = cachedShader
        if (existing != null && cachedShaderW == w && cachedShaderH == h && cachedPaletteOrdinal == settings.palette.ordinal) {
            return existing
        }

        val paletteInts = if (settings.palette.isFullSpectrum) {
            intArrayOf(
                Color.RED, Color.MAGENTA, Color.BLUE,
                Color.CYAN, Color.GREEN, Color.YELLOW, Color.RED
            )
        } else {
            val cols = settings.palette.colors
            IntArray(cols.size + 1) { idx -> cols[idx % cols.size].toArgb() }
        }

        val created = SweepGradient(w / 2f, h / 2f, paletteInts, null)
        cachedShader = created
        cachedShaderW = w
        cachedShaderH = h
        cachedPaletteOrdinal = settings.palette.ordinal
        return created
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val nowMs = SystemClock.uptimeMillis()
        val timeSec = nowMs / 1000f
        val snapshot = particleSnapshotRef.get()
        val renderGlows = snapshot.glows
        val renderTrails = snapshot.trails
        val renderShockwaves = snapshot.shockwaves
        val renderEmbers = snapshot.embers
        val renderCometPoints = snapshot.cometPoints

        if (isEmojiMode) {
            drawEmojiGrid(canvas)
            return
        }

        if (keyBoxes.isEmpty()) {
            rebuildKeyBoxes()
        }

        val activeKbTheme = KeyboardThemesCatalog.findById(photoTheme.keyboardThemeId)
        // Strict visual conflict prevention: while Theme Mode is ON, disable RGB & Touch/Special FX
        val hasAmbientRgb = activeKbTheme == null && vipVisualsEnabled && settings.effect != RgbEffect.NORMAL_DEFAULT
        val allowTouchLayer = activeKbTheme == null && !touchResponseBlocked && vipVisualsEnabled && settings.touchEffect != TouchTypingEffect.NONE
        val showKeyBorders = settings.showKeyBorders
        val cornerRadius = if (activeKbTheme != null) {
            (activeKbTheme.keyCornerRadiusDp * density).coerceIn(3f * density, 16f * density)
        } else {
            maxOf(7f * density, settings.keyCornerRadiusDp * density).coerceIn(7f * density, 10f * density)
        }

        // =========================================================================
        // LAYER 1A: Background Photo / Studio Theme Backdrop
        // =========================================================================
        val hasCustomPhoto = when {
            activeKbTheme != null && photoTheme.hasThemeCustomBg -> {
                reloadPhotoBitmapIfNeeded()
                val drewCustom = drawCustomPhotoBackground(canvas)
                if (!drewCustom) {
                    drawBuiltInKeyboardThemeBackdrop(canvas, activeKbTheme)
                } else {
                    photoDimPaint.color = activeKbTheme.deckBackground.toInt()
                    photoDstRect.set(0f, 0f, width.toFloat(), height.toFloat())
                    canvas.drawRect(photoDstRect, photoDimPaint)
                }
                true
            }
            activeKbTheme != null -> {
                drawBuiltInKeyboardThemeBackdrop(canvas, activeKbTheme)
                true
            }
            vipVisualsEnabled || photoTheme.hasCustomGalleryPhoto -> {
                reloadPhotoBitmapIfNeeded()
                drawCustomPhotoBackground(canvas)
            }
            else -> false
        }
        if (!hasCustomPhoto && !hasAmbientRgb) {
            canvas.drawColor(Color.parseColor("#1F2024"))
        } else if (!hasCustomPhoto) {
            canvas.drawColor(Color.parseColor("#141519"))
        }

        val continuousShader: SweepGradient? = if (hasAmbientRgb) {
            val shader = ensureSweepShader()
            shaderMatrix.setRotate(rgbPhase, width / 2f, height / 2f)
            shader.setLocalMatrix(shaderMatrix)
            shader
        } else {
            null
        }

        val useBengaliFont = activeLanguageId == "bn" || activeLanguageId == LanguageCatalog.BANGLISH_ID
        val baseLegendTypeface = if (useBengaliFont) bengaliTypeface else normalTypeface
        val activeFontId = StylishFontEngine.defaultFontIdForLanguage(activeLanguageId)
        val activeFontOption = StylishFontEngine.findFontById(activeFontId)
        val activeLegendTypeface = if (!StylishFontEngine.isDefaultFont(activeFontId) &&
            !isSymbols && !isNumberPad &&
            (activeLanguageId == "bn" || activeLanguageId == LanguageCatalog.ENGLISH_ID)
        ) {
            StylishFontEngine.resolveTypeface(context, activeFontId, baseLegendTypeface)
        } else {
            baseLegendTypeface
        }
        subLabelPaint.typeface = if (!isSymbols && !isNumberPad && activeLanguageId == LanguageCatalog.ENGLISH_ID) italicTypeface else baseLegendTypeface

        val invW = 1f / width.coerceAtLeast(1).toFloat()
        val invH = 1f / height.coerceAtLeast(1).toFloat()

        // =========================================================================
        // LAYER 1B + LAYER 2 PER-KEY: Exact Gboard Material You / Photo Glass Keycaps
        // =========================================================================
        for (i in keyBoxes.indices) {
            val box = keyBoxes[i]
            val rect = if (box.rawKey == "SPACE" && abs(spaceCursorAnimProgress) > 0.004f) {
                val scale = (1f - 0.06f * spaceCursorAnimProgress).coerceIn(0.90f, 1.04f)
                val hw = box.rect.width() * 0.5f * scale
                val hh = box.rect.height() * 0.5f * scale
                spaceCursorRect.set(
                    box.rect.centerX() - hw,
                    box.rect.centerY() - hh,
                    box.rect.centerX() + hw,
                    box.rect.centerY() + hh
                )
                spaceCursorRect
            } else {
                box.rect
            }
            if (allowTouchLayer && settings.touchEffect.isSpecialEffect) {
                specialTouchRenderer.computeKeyTransform(box.id, settings.touchEffect, nowMs, specialKeyTransform)
            } else {
                specialKeyTransform.reset()
            }
            val saveCount = if (specialKeyTransform.hasTransform) {
                val sc = canvas.save()
                canvas.translate(rect.centerX(), rect.centerY())
                canvas.scale(specialKeyTransform.scaleX, specialKeyTransform.scaleY)
                if (specialKeyTransform.skewX != 0f) {
                    canvas.skew(specialKeyTransform.skewX, 0f)
                }
                canvas.translate(-rect.centerX(), -rect.centerY())
                sc
            } else {
                -1
            }
            try {
            val isPressed = pressedKeyBox?.id == box.id
            val visualPressed = isPressed && !touchResponseBlocked
            var glowEntry: ActiveKeyGlow? = null
            if (!touchResponseBlocked) {
                for (gIdx in renderGlows.lastIndex downTo 0) {
                    val candidate = renderGlows[gIdx]
                    if (candidate.keyId == box.id) {
                        glowEntry = candidate
                        break
                    }
                }
            }
            val directGlow = when {
                !allowTouchLayer -> 0f
                visualPressed -> 1f
                else -> computeGlowFactor(glowEntry, nowMs)
            }
            val isShiftOnce = box.rawKey == "SHIFT" && shiftMode == ShiftMode.ONCE
            val isCapsLocked = box.rawKey == "SHIFT" && shiftMode == ShiftMode.CAPS_LOCK
            val isShiftLit = isShiftOnce || isCapsLocked

            if (box.rawKey == "ENTER") {
                drawGboardCircularActionKey(canvas, box, isPressed, directGlow, hasCustomPhoto, activeKbTheme)
                if (allowTouchLayer && settings.touchEffect.isSpecialEffect) {
                    specialTouchRenderer.drawInsideKeycap(
                        canvas = canvas,
                        rect = rect,
                        cornerRadius = min(rect.width(), rect.height()) * 0.5f,
                        keyId = box.id,
                        effect = settings.touchEffect,
                        glowIntensity = settings.glowIntensity,
                        nowMs = nowMs
                    )
                }
                continue
            }

            val isNumPadMath = isNumberPad && CalculatorKeypadLayout.isMathOperatorKey(box.rawKey)
            val isNumPadSwitcher = box.rawKey == CalculatorKeypadLayout.KEY_TO_NUMPAD ||
                box.rawKey == CalculatorKeypadLayout.KEY_TO_ALPHA ||
                box.rawKey == CalculatorKeypadLayout.KEY_TO_SYMBOLS
            val isNumberPadSideKey = isNumberPad && !isNumberPadDigit(box.rawKey)
            val isModifier = isNumberPadSideKey || isModifierKey(box.rawKey) || box.rawKey == "GLOBE" || isPunctuationKey(box.rawKey)
            val isSpecialActionKey = box.rawKey == "SHIFT" ||
                box.rawKey == "DEL" ||
                isSymbolSwitchKey(box.rawKey) ||
                box.rawKey == "ABC" ||
                box.rawKey == "=\\<" ||
                box.rawKey == CalculatorKeypadLayout.KEY_TO_NUMPAD ||
                box.rawKey == CalculatorKeypadLayout.KEY_TO_ALPHA ||
                box.rawKey == CalculatorKeypadLayout.KEY_TO_SYMBOLS
            val isFunctionGlassKey = isSpecialActionKey || box.rawKey == "GLOBE" || isModifier || isNumPadMath
            val keyRadius = cornerRadius

            if (!hasAmbientRgb) {
                keyBgPaint.shader = null
                if (activeKbTheme != null) {
                    drawPremiumThemedKeycap(
                        canvas = canvas,
                        rect = rect,
                        keyRadius = keyRadius,
                        theme = activeKbTheme,
                        isFunctionGlassKey = isFunctionGlassKey,
                        isPressed = isPressed,
                        isShiftLit = isShiftLit,
                        isKarBarKey = box.isKarBarKey,
                        showKeyBorders = showKeyBorders && directGlow <= 0.01f
                    )
                } else if (hasCustomPhoto) {
                    when {
                        isShiftLit -> {
                            keyBgPaint.color = Color.parseColor("#A8C7FA")
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
                        }
                        box.isKarBarKey -> {
                            keyBgPaint.color = Color.argb(56, 168, 199, 250)
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
                            if (showKeyBorders && directGlow <= 0.01f) {
                                sparkBorderPaint.shader = null
                                sparkBorderPaint.color = Color.argb(120, 226, 232, 240)
                                sparkBorderPaint.strokeWidth = 0.8f * density
                                canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                            }
                        }
                        else -> {
                            drawFrostedGlassKeycap(
                                canvas = canvas,
                                rect = rect,
                                keyRadius = keyRadius,
                                isFunctionGlassKey = isFunctionGlassKey,
                                isPressed = isPressed,
                                showKeyBorders = showKeyBorders,
                                drawBorder = showKeyBorders && directGlow <= 0.01f
                            )
                        }
                    }
                } else {
                    keyBgPaint.color = when {
                        isShiftLit -> Color.parseColor("#A8C7FA")
                        box.isKarBarKey -> Color.parseColor("#243B55")
                        isPressed && isFunctionGlassKey -> Color.parseColor("#404248")
                        isPressed -> Color.parseColor("#4E5056")
                        isFunctionGlassKey -> Color.parseColor("#2B2C30")
                        else -> Color.parseColor("#36373B")
                    }
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
                }
            } else {
                // Per-key live RGB physics blended beneath translucent frosted glass keycaps
                val nx = (rect.centerX() * invW).coerceIn(0f, 1f)
                val ny = (rect.centerY() * invH).coerceIn(0f, 1f)
                val physicsColor = RgbLightingEngine.computeKeyColor(
                    nx = nx,
                    ny = ny,
                    keyHash = box.rowIndex * 31 + box.colIndex * 17 + box.rawKey.hashCode(),
                    timeSec = timeSec,
                    settings = settings,
                    ripples = emptyList(),
                    isPressed = false,
                    keyLabel = box.rawKey,
                    touchGlowStrength = 0f
                )
                val argb = physicsColor.toArgb()
                val r = Color.red(argb)
                val g = Color.green(argb)
                val b = Color.blue(argb)
                val a = Color.alpha(argb).coerceIn(36, 255)

                rgbFillPaint.shader = null
                rgbBorderPaint.shader = null
                when (settings.keycapStyle) {
                    KeycapStyle.PUDDING -> {
                        rgbFillPaint.color = Color.argb((a * 0.78f).toInt().coerceIn(40, 225), r, g, b)
                        canvas.drawRoundRect(rect, keyRadius, keyRadius, rgbFillPaint)
                        if (showKeyBorders) {
                            puddingInnerPaint.color = if (hasCustomPhoto) Color.argb(38, 255, 255, 255) else Color.argb(105, 14, 18, 27)
                            tempRect.set(rect.left + 2.2f * density, rect.top + 1.5f * density, rect.right - 2.2f * density, rect.bottom - 4f * density)
                            val innerR = (keyRadius - 2f * density).coerceAtLeast(3f)
                            canvas.drawRoundRect(tempRect, innerR, innerR, puddingInnerPaint)
                        }
                    }
                    KeycapStyle.NEON_WIREFRAME -> {
                        if (showKeyBorders) {
                            keyBgPaint.shader = null
                            keyBgPaint.color = Color.argb(26, 255, 255, 255)
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
                            rgbBorderPaint.color = Color.argb(a, r, g, b)
                            rgbBorderPaint.strokeWidth = 1.4f * density
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, rgbBorderPaint)
                        } else {
                            rgbFillPaint.color = Color.argb((a * 0.46f).toInt().coerceIn(28, 138), r, g, b)
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, rgbFillPaint)
                        }
                    }
                    KeycapStyle.SOLID_MECH -> {
                        drawFrostedGlassKeycap(
                            canvas = canvas,
                            rect = rect,
                            keyRadius = keyRadius,
                            isFunctionGlassKey = isFunctionGlassKey,
                            isPressed = isPressed,
                            showKeyBorders = showKeyBorders,
                            drawBorder = false
                        )
                        rgbFillPaint.color = Color.argb(a, r, g, b)
                        tempRect.set(rect.centerX() - rect.width() * 0.30f, rect.bottom - 4.5f * density, rect.centerX() + rect.width() * 0.30f, rect.bottom - 1.8f * density)
                        canvas.drawRoundRect(tempRect, 3f * density, 3f * density, rgbFillPaint)
                    }
                    KeycapStyle.FLOATING_GLOW -> {
                        rgbFillPaint.color = Color.argb((a * if (showKeyBorders) 0.36f else 0.46f).toInt().coerceIn(24, 142), r, g, b)
                        canvas.drawRoundRect(rect, keyRadius, keyRadius, rgbFillPaint)
                        drawFrostedGlassKeycap(
                            canvas = canvas,
                            rect = rect,
                            keyRadius = keyRadius,
                            isFunctionGlassKey = isFunctionGlassKey,
                            isPressed = isPressed,
                            showKeyBorders = showKeyBorders,
                            drawBorder = false
                        )
                        if (showKeyBorders) {
                            rgbBorderPaint.color = Color.argb((a * 0.90f).toInt().coerceIn(56, 235), r, g, b)
                            rgbBorderPaint.strokeWidth = 1.05f * density
                            canvas.drawRoundRect(rect, keyRadius, keyRadius, rgbBorderPaint)
                        }
                    }
                }
            }

            // Spacebar horizontal cursor-drag zoom-out aura + glowing cyan/blue/gold rim
            if (box.rawKey == "SPACE" && spaceCursorAnimProgress > 0.01f) {
                val cursorFx = spaceCursorAnimProgress.coerceIn(0f, 1f)
                val auraPad = 3.5f * density * cursorFx
                spaceCursorHaloRect.set(
                    rect.left - auraPad,
                    rect.top - auraPad,
                    rect.right + auraPad,
                    rect.bottom + auraPad
                )
                spaceCursorGlowPaint.shader = LinearGradient(
                    spaceCursorHaloRect.left, spaceCursorHaloRect.top,
                    spaceCursorHaloRect.right, spaceCursorHaloRect.top,
                    intArrayOf(
                        Color.argb((84 * cursorFx).toInt().coerceIn(0, 105), 0, 229, 255),
                        Color.argb((78 * cursorFx).toInt().coerceIn(0, 105), 59, 130, 246),
                        Color.argb((84 * cursorFx).toInt().coerceIn(0, 105), 245, 200, 76)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(
                    spaceCursorHaloRect,
                    keyRadius + auraPad * 0.5f,
                    keyRadius + auraPad * 0.5f,
                    spaceCursorGlowPaint
                )
                spaceCursorGlowPaint.shader = null

                spaceCursorFillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.top,
                    intArrayOf(
                        Color.argb((112 * cursorFx).toInt().coerceIn(0, 128), 0, 229, 255),
                        Color.argb((112 * cursorFx).toInt().coerceIn(0, 128), 29, 78, 216),
                        Color.argb((112 * cursorFx).toInt().coerceIn(0, 128), 245, 200, 76)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, keyRadius, keyRadius, spaceCursorFillPaint)
                spaceCursorFillPaint.shader = null

                spaceCursorBorderPaint.strokeWidth = 1.6f * density
                spaceCursorBorderPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.top,
                    intArrayOf(
                        Color.argb((255 * cursorFx).toInt().coerceIn(0, 255), 0, 229, 255),
                        Color.argb((255 * cursorFx).toInt().coerceIn(0, 255), 59, 130, 246),
                        Color.argb((255 * cursorFx).toInt().coerceIn(0, 255), 245, 200, 76)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, keyRadius, keyRadius, spaceCursorBorderPaint)
                spaceCursorBorderPaint.shader = null
            }

            // --- LAYER 2: Simultaneous Touch-Reactive Typing Effect ON TOP of Layer 1 ---
            var effectiveTouchGlow = directGlow
            if (allowTouchLayer) {
                val effGlow = when {
                    isCapsLocked -> maxOf(directGlow, 0.92f)
                    isShiftOnce -> maxOf(directGlow, 0.56f)
                    else -> directGlow
                }
                val fxPrimary = androidx.compose.ui.graphics.Color(settings.touchEffect.primaryHex).toArgb()
                val fxSecondary = androidx.compose.ui.graphics.Color(settings.touchEffect.secondaryHex).toArgb()
                when (settings.touchEffect.visualStyle) {
                    TouchEffectVisualStyle.NONE -> Unit

                    TouchEffectVisualStyle.GLITCH_PULSE -> {
                        if (effGlow > 0.01f) {
                            val neon = when {
                                isCapsLocked -> Color.parseColor("#00E5FF")
                                settings.touchEffect == TouchTypingEffect.TOUCH_SPARK -> box.neonColor
                                else -> blendColor(fxPrimary, fxSecondary, ((sin(timeSec * 2.4f) + 1f) * 0.5f))
                            }
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, neon, effGlow, fillMaxAlpha = 115)
                        }
                    }

                    TouchEffectVisualStyle.NEURAL_SYNAPSE -> {
                        var synStrength = effGlow
                        var synColor = fxPrimary
                        for (gIdx in renderGlows.indices) {
                            val gItem = renderGlows[gIdx]
                            val gFade = computeGlowFactor(gItem, nowMs)
                            if (gFade <= 0.02f) continue
                            val d = abs(box.rowIndex - gItem.rowIndex) + abs(box.colIndex - gItem.colIndex)
                            if (d <= 2) {
                                val weight = when (d) {
                                    0 -> 1.0f
                                    1 -> 0.72f
                                    else -> 0.42f
                                }
                                val energy = gFade * weight
                                if (energy > synStrength) {
                                    synStrength = energy
                                    synColor = if (d <= 1) fxPrimary else fxSecondary
                                }
                            }
                        }
                        effectiveTouchGlow = maxOf(effectiveTouchGlow, synStrength)
                        if (synStrength > 0.02f) {
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, synColor, synStrength, fillMaxAlpha = 128)
                        }
                    }

                    TouchEffectVisualStyle.ELECTRIC_CROSS -> {
                        var crossStrength = effGlow
                        var crossColor = if (isCapsLocked) Color.parseColor("#38BDF8") else fxPrimary
                        for (gIdx in renderGlows.indices) {
                            val gItem = renderGlows[gIdx]
                            val gFade = computeGlowFactor(gItem, nowMs)
                            if (gFade <= 0.02f) continue
                            if (box.rowIndex == gItem.rowIndex || box.colIndex == gItem.colIndex) {
                                val dist = abs(box.rowIndex - gItem.rowIndex) + abs(box.colIndex - gItem.colIndex)
                                val falloff = if (dist == 0) 1f else (0.72f - dist * 0.09f).coerceAtLeast(0.20f)
                                val energy = gFade * falloff
                                if (energy > crossStrength) {
                                    crossStrength = energy
                                    crossColor = if (dist == 0) fxSecondary else fxPrimary
                                }
                            }
                        }
                        effectiveTouchGlow = maxOf(effectiveTouchGlow, crossStrength)
                        if (crossStrength > 0.02f) {
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, crossColor, crossStrength, fillMaxAlpha = 126)
                        }
                    }

                    TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
                    TouchEffectVisualStyle.GRAVITY_IMPLOSION -> {
                        if (effGlow > 0.01f) {
                            val col = blendColor(fxPrimary, fxSecondary, effGlow * 0.5f)
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, col, effGlow, fillMaxAlpha = 124)
                        }
                    }

                    TouchEffectVisualStyle.RISING_EMBER -> {
                        if (effGlow > 0.01f) {
                            val magmaCol = blendColor(fxPrimary, fxSecondary, (0.35f + 0.65f * effGlow).coerceIn(0f, 1f))
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, magmaCol, effGlow, fillMaxAlpha = 136)
                        }
                    }

                    TouchEffectVisualStyle.FROST_CRYSTAL -> {
                        var frostStrength = effGlow
                        var isFrostCenter = effGlow > 0.25f
                        for (gIdx in renderGlows.indices) {
                            val gItem = renderGlows[gIdx]
                            val gFade = computeGlowFactor(gItem, nowMs)
                            if (gFade <= 0.02f) continue
                            val dr = abs(box.rowIndex - gItem.rowIndex)
                            val dc = abs(box.colIndex - gItem.colIndex)
                            if (dr <= 1 && dc <= 1) {
                                val energy = if (dr == 0 && dc == 0) gFade else gFade * 0.68f
                                if (energy > frostStrength) {
                                    frostStrength = energy
                                    isFrostCenter = dr == 0 && dc == 0
                                }
                            }
                        }
                        effectiveTouchGlow = maxOf(effectiveTouchGlow, frostStrength)
                        if (frostStrength > 0.02f) {
                            val frostCol = if (isFrostCenter) fxPrimary else fxSecondary
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, frostCol, frostStrength, fillMaxAlpha = 130)
                            if (showKeyBorders) {
                                effectOverlayPaint.shader = null
                                effectOverlayPaint.style = Paint.Style.STROKE
                                effectOverlayPaint.strokeWidth = 1.3f * density
                                effectOverlayPaint.color = Color.argb((frostStrength * 185).toInt().coerceIn(0, 185), 224, 251, 252)
                                val tick = 5.2f * density
                                canvas.drawLine(rect.left + 3f * density, rect.top + tick, rect.left + tick, rect.top + 3f * density, effectOverlayPaint)
                                canvas.drawLine(rect.right - tick, rect.bottom - 3f * density, rect.right - 3f * density, rect.bottom - tick, effectOverlayPaint)
                            }
                        }
                    }

                    TouchEffectVisualStyle.COMET_STREAK -> {
                        if (effGlow > 0.01f) {
                            val streakCol = blendColor(fxPrimary, fxSecondary, effGlow)
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, streakCol, effGlow, fillMaxAlpha = 122)
                        }
                    }

                    TouchEffectVisualStyle.PRISM_SHATTER -> {
                        if (effGlow > 0.01f) {
                            val prismCol = blendColor(fxPrimary, fxSecondary, 0.45f)
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, prismCol, effGlow, fillMaxAlpha = 124)
                            drawDiamondStarGlint(canvas, rect, effGlow)
                        }
                    }

                    TouchEffectVisualStyle.CHRONO_ORBIT -> {
                        if (effGlow > 0.01f) {
                            val orbitCol = blendColor(fxPrimary, fxSecondary, ((sin(timeSec * 3.0f) + 1f) * 0.5f))
                            drawTouchKeyHighlight(canvas, rect, cornerRadius, orbitCol, effGlow, fillMaxAlpha = 126)
                            effectOverlayPaint.style = Paint.Style.FILL
                            val angle = timeSec * 4.5f + box.colIndex
                            val rOrbit = min(rect.width(), rect.height()) * 0.42f
                            val ox = rect.centerX() + cos(angle) * rOrbit
                            val oy = rect.centerY() + sin(angle) * rOrbit
                            effectOverlayPaint.color = Color.argb((effGlow * 210).toInt().coerceIn(0, 215), Color.red(fxSecondary), Color.green(fxSecondary), Color.blue(fxSecondary))
                            canvas.drawCircle(ox, oy, 2.6f * density, effectOverlayPaint)
                        }
                    }

                    else -> if (settings.touchEffect.isSpecialEffect) {
                        specialTouchRenderer.drawInsideKeycap(
                            canvas = canvas,
                            rect = rect,
                            cornerRadius = cornerRadius,
                            keyId = box.id,
                            effect = settings.touchEffect,
                            glowIntensity = settings.glowIntensity,
                            nowMs = nowMs
                        )
                    }
                }
            }

            val themeKeyText = activeKbTheme?.keyText?.toInt() ?: Color.WHITE
            val themeSpecialText = activeKbTheme?.specialKeyText?.toInt() ?: Color.WHITE
            val accentContrastTint = if (activeKbTheme != null) {
                activeKbTheme.pressedKeyText.toInt()
            } else {
                Color.parseColor("#062E6F")
            }

            // Draw crisp Shift / Caps Lock arrow icon
            if (box.rawKey == "SHIFT") {
                drawShiftArrowIcon(
                    canvas = canvas,
                    rect = rect,
                    mode = shiftMode,
                    glowIntensity = effectiveTouchGlow,
                    neonColor = box.neonColor,
                    isTouchSparkMode = !hasAmbientRgb,
                    offColor = if (hasAmbientRgb) Color.WHITE else themeSpecialText,
                    onColor = if (activeKbTheme != null && !hasAmbientRgb) accentContrastTint else Color.parseColor("#062E6F")
                )
                continue
            }

            // Draw crisp Gboard Backspace pentagon + X outline icon
            if (box.rawKey == "DEL") {
                drawBackspaceVectorIcon(canvas, rect, if (hasAmbientRgb) Color.WHITE else themeSpecialText)
                continue
            }

            // Draw Gboard Comma key with small smiley Emoji icon stacked above ","
            if ((box.rawKey == "," || box.rawKey == "،") && !isNumberPad) {
                drawCommaWithSmileyIcon(canvas, rect, box.displayLabel, if (hasAmbientRgb) Color.WHITE else themeSpecialText)
                continue
            }

            // Draw Globe icon cleanly for the language switch key
            if (box.rawKey == "GLOBE") {
                val baseGlobeColor = if (hasAmbientRgb) Color.WHITE else themeSpecialText
                val iconColor = if (effectiveTouchGlow > 0.08f) {
                    blendColor(baseGlobeColor, box.neonColor, effectiveTouchGlow)
                } else {
                    baseGlobeColor
                }
                drawGlobeIcon(canvas, rect.centerX(), rect.centerY(), min(rect.width(), rect.height()) * 0.27f, iconColor)
                continue
            }

            // Crisp top-right micro-digit / sub-label hint
            if (box.subLabel != null) {
                val baseHintColor = if (!hasAmbientRgb && activeKbTheme != null) {
                    ColorUtils.setAlphaComponent(
                        if (isFunctionGlassKey) themeSpecialText else themeKeyText,
                        205
                    )
                } else {
                    Color.argb(230, 255, 255, 255)
                }
                subLabelPaint.shader = null
                subLabelPaint.clearShadowLayer()
                subLabelPaint.color = when {
                    effectiveTouchGlow > 0.1f -> blendColor(baseHintColor, box.neonColor, effectiveTouchGlow)
                    else -> baseHintColor
                }
                val rowHForSub = rect.height()
                subLabelPaint.textSize = (rowHForSub * 0.215f).coerceIn(7.8f * scaledDensity, 9.5f * scaledDensity)
                val subBaselineOffset = (rowHForSub * 0.24f).coerceIn(8.0f * density, 10.2f * density)
                canvas.drawText(
                    box.subLabel,
                    rect.right - 4.0f * density,
                    rect.top + subBaselineOffset,
                    subLabelPaint
                )
            }

            // Crisp centered Serif / Serif-Italic keycap letter / label
            val rowH = rect.height()
            val isNumDigit = isNumberPad && isNumberPadDigit(box.rawKey)
            val applyCustomFontStyle = !isSymbols && !isNumberPad &&
                !isModifierKey(box.rawKey) &&
                box.rawKey != "SPACE" &&
                box.rawKey != CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE &&
                box.rawKey != CalculatorKeypadLayout.KEY_TO_ALPHA &&
                box.rawKey != CalculatorKeypadLayout.KEY_TO_SYMBOLS &&
                box.rawKey != CalculatorKeypadLayout.KEY_TO_NUMPAD &&
                box.rawKey != "GLOBE" &&
                !isNumDigit
            val isEnglishDefaultPunctuation = !isNumberPad &&
                activeLanguageId == LanguageCatalog.ENGLISH_ID &&
                StylishFontEngine.isDefaultFont(activeFontId) &&
                isPunctuationKey(box.rawKey)
            val isItalicDefaultKey = !isNumberPad &&
                activeLanguageId == LanguageCatalog.ENGLISH_ID &&
                StylishFontEngine.isDefaultFont(activeFontId) &&
                !isPunctuationKey(box.rawKey) &&
                (applyCustomFontStyle || box.rawKey == "SPACE" || isSymbolSwitchKey(box.rawKey) || box.rawKey == "ABC")
            textPaint.typeface = when {
                (isNumDigit || isNumPadMath || isNumPadSwitcher) && activeLanguageId != "bn" -> boldTypeface
                isItalicDefaultKey -> italicTypeface
                isEnglishDefaultPunctuation -> serifTypeface
                applyCustomFontStyle -> activeLegendTypeface
                else -> baseLegendTypeface
            }
            textPaint.textSkewX = if (applyCustomFontStyle) activeFontOption.skewX else 0f
            textPaint.letterSpacing = if (applyCustomFontStyle && activeFontOption.letterSpacingEm > 0f) {
                activeFontOption.letterSpacingEm
            } else {
                0f
            }
            textPaint.textSize = when {
                box.rawKey == "SPACE" -> (rowH * 0.28f).coerceIn(11f * scaledDensity, 13.5f * scaledDensity)
                isNumPadSwitcher -> (rowH * 0.29f).coerceIn(10f * scaledDensity, 13f * scaledDensity)
                box.rawKey == CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE -> (rowH * 0.44f).coerceIn(15f * scaledDensity, 21f * scaledDensity)
                isNumDigit -> (rowH * 0.49f).coerceIn(16f * scaledDensity, 24f * scaledDensity)
                isNumPadMath -> (rowH * 0.46f).coerceIn(15f * scaledDensity, 22f * scaledDensity)
                isNumberPad && box.rawKey == "." -> (rowH * 0.50f).coerceIn(16f * scaledDensity, 24f * scaledDensity)
                box.displayLabel.length > 2 -> (rowH * 0.29f).coerceIn(11f * scaledDensity, 14f * scaledDensity)
                box.isKarBarKey -> (rowH * 0.49f).coerceIn(14f * scaledDensity, 21f * scaledDensity)
                else -> (rowH * 0.44f).coerceIn(14f * scaledDensity, 20.5f * scaledDensity)
            }

            val spaceCursorShowing = box.rawKey == "SPACE" && (isSpaceCursorMode || spaceCursorAnimProgress > 0.30f)
            if (spaceCursorShowing) {
                textPaint.typeface = boldTypeface
            }
            if (!hasAmbientRgb) {
                textPaint.shader = null
                textPaint.color = if (activeKbTheme != null) {
                    val accentInt = activeKbTheme.accentColor.toInt()
                    val pressedTxtInt = activeKbTheme.pressedKeyText.toInt()
                    when {
                        spaceCursorShowing -> accentInt
                        isShiftLit -> pressedTxtInt
                        isPressed -> pressedTxtInt
                        effectiveTouchGlow > 0.08f -> blendColor(themeKeyText, box.neonColor, effectiveTouchGlow)
                        box.isKarBarKey || box.rawKey == "=" || box.rawKey == CalculatorKeypadLayout.KEY_TO_NUMPAD || isNumPadMath -> accentInt
                        isFunctionGlassKey || box.rawKey == "." -> themeSpecialText
                        else -> themeKeyText
                    }
                } else {
                    when {
                        spaceCursorShowing -> Color.WHITE
                        isPressed -> Color.WHITE
                        effectiveTouchGlow > 0.08f -> blendColor(Color.WHITE, box.neonColor, effectiveTouchGlow)
                        isShiftLit -> Color.parseColor("#062E6F")
                        box.isKarBarKey -> Color.parseColor("#A8C7FA")
                        box.rawKey == "=" || box.rawKey == CalculatorKeypadLayout.KEY_TO_NUMPAD -> Color.parseColor("#A8C7FA")
                        isNumPadMath -> Color.parseColor("#A8C7FA")
                        else -> Color.WHITE
                    }
                }
                textPaint.clearShadowLayer()
            } else {
                textPaint.clearShadowLayer()
                textPaint.shader = if (settings.illuminatedLegends && !visualPressed && !spaceCursorShowing && effectiveTouchGlow < 0.25f) continuousShader else null
                textPaint.color = Color.WHITE
            }

            val yShift = if (box.subLabel != null && box.rawKey != ",") (rowH * 0.045f).coerceIn(1.2f * density, 2.0f * density) else 0f
            val textY = rect.centerY() + yShift - (textPaint.descent() + textPaint.ascent()) / 2f
            val labelToDraw = if (spaceCursorShowing) "↔  Cursor" else box.displayLabel
            canvas.drawText(labelToDraw, rect.centerX(), textY, textPaint)
            } finally {
                if (saveCount >= 0) {
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        textPaint.textSkewX = 0f
        textPaint.letterSpacing = 0f
        textPaint.clearShadowLayer()
        textPaint.shader = null

        // Static Gboard-style floating key-preview bubble above pressed finger (no neon/glow/particle animations)
        pressedKeyBox?.let { activeBox ->
            val raw = activeBox.rawKey
            val shouldShowBubble = !isModifierKey(raw) &&
                raw != "SPACE" &&
                raw != "GLOBE" &&
                raw != CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE
            if (shouldShowBubble) {
                drawStaticGboardKeyPreviewBubble(
                    canvas = canvas,
                    box = activeBox,
                    useBengaliFont = useBengaliFont,
                    customLegendTypeface = activeLegendTypeface,
                    customSkewX = if (!isSymbols && !isNumberPad) activeFontOption.skewX else 0f,
                    activeKbTheme = activeKbTheme
                )
            }
        }

        // =========================================================================
        // LAYER 2 OVERLAYS: Simultaneous Canvas Touch Effects (Laser Cross, Shockwave Ring,
        // Magma Rising Embers, Comet Tail, Glide Trail, Rising Key Bubbles)
        // =========================================================================
        if (allowTouchLayer) {
            when (settings.touchEffect.visualStyle) {
                TouchEffectVisualStyle.ELECTRIC_CROSS -> drawElectricCrossBeams(canvas, renderGlows, nowMs)
                TouchEffectVisualStyle.RADIAL_SHOCKWAVE -> drawShockwaveRings(canvas, renderShockwaves, nowMs, implode = false)
                TouchEffectVisualStyle.GRAVITY_IMPLOSION -> drawShockwaveRings(canvas, renderShockwaves, nowMs, implode = true)
                TouchEffectVisualStyle.RISING_EMBER -> drawMagmaEmberSparks(canvas, renderEmbers, nowMs)
                TouchEffectVisualStyle.COMET_STREAK -> drawCometKeyTrail(canvas, renderCometPoints, nowMs)
                else -> if (settings.touchEffect.isSpecialEffect) {
                    specialTouchRenderer.drawOverlays(
                        canvas = canvas,
                        effect = settings.touchEffect,
                        glowIntensity = settings.glowIntensity,
                        nowMs = nowMs,
                        surfaceWidth = width.toFloat(),
                        surfaceHeight = height.toFloat()
                    )
                }
            }
            if (renderTrails.size >= 2) {
                drawGlideTrail(canvas, renderTrails, nowMs)
            }
        }

        if (!touchResponseBlocked &&
            renderGlows.isNotEmpty() &&
            (!settings.touchEffect.isSpecialEffect ||
                com.example.model.SpecialEffectsCatalog.specFor(settings.touchEffect).deformMode != com.example.model.KeyDeformMode.SOFT_SPRING)
        ) {
            drawRisingSparkBubbles(
                canvas = canvas,
                renderGlows = renderGlows,
                nowMs = nowMs,
                useBengaliFont = useBengaliFont,
                customLegendTypeface = activeLegendTypeface,
                customSkewX = if (!isSymbols && !isNumberPad) activeFontOption.skewX else 0f
            )
        }
    }

    private fun drawTouchKeyHighlight(
        canvas: Canvas,
        rect: RectF,
        cornerRadius: Float,
        colorInt: Int,
        strength: Float,
        fillMaxAlpha: Int
    ) {
        val r = Color.red(colorInt)
        val g = Color.green(colorInt)
        val b = Color.blue(colorInt)
        sparkFillPaint.color = Color.argb(
            (strength * (fillMaxAlpha + 36) * settings.glowIntensity).toInt().coerceIn(0, 210),
            r, g, b
        )
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, sparkFillPaint)

        if (settings.showKeyBorders) {
            sparkBorderPaint.shader = null
            sparkBorderPaint.color = Color.argb(
                (strength * 235 * settings.glowIntensity).toInt().coerceIn(0, 245),
                r, g, b
            )
            sparkBorderPaint.strokeWidth = (1.25f + strength * 1.1f) * density
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, sparkBorderPaint)
        }
    }

    private fun drawElectricCrossBeams(canvas: Canvas, renderGlows: List<ActiveKeyGlow>, nowMs: Long) {
        if (renderGlows.isEmpty()) return
        val fxPrimary = androidx.compose.ui.graphics.Color(settings.touchEffect.primaryHex).toArgb()
        val r = Color.red(fxPrimary)
        val gC = Color.green(fxPrimary)
        val b = Color.blue(fxPrimary)
        effectOverlayPaint.style = Paint.Style.STROKE
        effectOverlayPaint.strokeCap = Paint.Cap.ROUND
        for (i in renderGlows.indices) {
            val g = renderGlows[i]
            val fade = computeGlowFactor(g, nowMs)
            if (fade <= 0.04f) continue
            val cx = g.rect.centerX()
            val cy = g.rect.centerY()
            val alphaOuter = (fade * 105 * settings.glowIntensity).toInt().coerceIn(0, 140)
            val alphaCore = (fade * 235 * settings.glowIntensity).toInt().coerceIn(0, 255)
            effectOverlayPaint.color = Color.argb(alphaOuter, r, gC, b)
            effectOverlayPaint.strokeWidth = 6.5f * density * fade
            canvas.drawLine(0f, cy, width.toFloat(), cy, effectOverlayPaint)
            canvas.drawLine(cx, 0f, cx, height.toFloat(), effectOverlayPaint)

            effectOverlayPaint.color = Color.argb(alphaCore, 235, 252, 255)
            effectOverlayPaint.strokeWidth = 1.8f * density * fade
            canvas.drawLine(0f, cy, width.toFloat(), cy, effectOverlayPaint)
            canvas.drawLine(cx, 0f, cx, height.toFloat(), effectOverlayPaint)
        }
    }

    private fun drawShockwaveRings(
        canvas: Canvas,
        rings: List<ShockwaveRing>,
        nowMs: Long,
        implode: Boolean = false
    ) {
        if (rings.isEmpty()) return
        effectOverlayPaint.style = Paint.Style.STROKE
        val maxR = width.toFloat() * 0.44f
        for (i in rings.indices) {
            val ring = rings[i]
            val age = (nowMs - ring.createdAtMs).toFloat()
            val progress = (age / SHOCKWAVE_LIFETIME_MS).coerceIn(0f, 1f)
            if (progress >= 1f) continue
            val eased = 1f - (1f - progress) * (1f - progress)
            val radius = if (implode) {
                12f * density + (1f - eased) * (maxR * 0.72f)
            } else {
                14f * density + eased * maxR
            }
            val fade = (1f - progress)
            val r = Color.red(ring.color)
            val g = Color.green(ring.color)
            val b = Color.blue(ring.color)

            effectOverlayPaint.color = Color.argb((fade * 120 * settings.glowIntensity).toInt().coerceIn(0, 160), r, g, b)
            effectOverlayPaint.strokeWidth = (8.5f * fade + 2f) * density
            canvas.drawCircle(ring.x, ring.y, radius, effectOverlayPaint)

            effectOverlayPaint.color = Color.argb((fade * 240 * settings.glowIntensity).toInt().coerceIn(0, 255), minOf(255, r + 70), minOf(255, g + 70), minOf(255, b + 70))
            effectOverlayPaint.strokeWidth = (2.4f * fade + 0.8f) * density
            canvas.drawCircle(ring.x, ring.y, radius, effectOverlayPaint)
        }
    }

    private fun drawMagmaEmberSparks(canvas: Canvas, sparks: List<EmberSpark>, nowMs: Long) {
        if (sparks.isEmpty()) return
        effectOverlayPaint.style = Paint.Style.FILL
        for (i in sparks.indices) {
            val s = sparks[i]
            val ageSec = (nowMs - s.createdAtMs).toFloat() / 1000f
            val life = (1f - (nowMs - s.createdAtMs).toFloat() / EMBER_LIFETIME_MS).coerceIn(0f, 1f)
            if (life <= 0.02f) continue
            val smoothLife = life * life * (2.2f - 1.2f * life)
            val swayX = sin(ageSec * 6.5f + i * 1.1f) * 3.5f * density * (1f - life)
            val px = s.x + s.vx * ageSec * density + swayX
            val py = s.y + s.vy * ageSec * density
            val r = Color.red(s.color)
            val g = Color.green(s.color)
            val b = Color.blue(s.color)
            val flameW = s.sizePx * (0.95f + 0.7f * smoothLife)
            val flameH = flameW * 1.55f
            tempRect.set(px - flameW, py - flameH, px + flameW, py + flameW * 0.85f)
            effectOverlayPaint.color = Color.argb((smoothLife * 125 * settings.glowIntensity).toInt().coerceIn(0, 145), r, g, b)
            canvas.drawOval(tempRect, effectOverlayPaint)
            tempRect.set(px - flameW * 0.5f, py - flameH * 0.65f, px + flameW * 0.5f, py + flameW * 0.45f)
            effectOverlayPaint.color = Color.argb((smoothLife * 210 * settings.glowIntensity).toInt().coerceIn(0, 220), 255, 220, 145)
            canvas.drawOval(tempRect, effectOverlayPaint)
        }
    }

    private fun drawCometKeyTrail(canvas: Canvas, points: List<CometKeyPoint>, nowMs: Long) {
        if (points.size < 2) return
        for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val age = (nowMs - p1.createdAtMs).toFloat()
            val life = (1f - age / COMET_LIFETIME_MS).coerceIn(0f, 1f)
            if (life <= 0.03f) continue
            val ratio = i.toFloat() / (points.size - 1).coerceAtLeast(1)
            val r = Color.red(p1.color)
            val g = Color.green(p1.color)
            val b = Color.blue(p1.color)
            trailOuterPaint.color = Color.argb((life * ratio * 155 * settings.glowIntensity).toInt().coerceIn(0, 195), r, g, b)
            trailOuterPaint.strokeWidth = (4f + 10f * ratio) * life * density
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailOuterPaint)

            trailCorePaint.color = Color.argb((life * ratio * 255).toInt().coerceIn(0, 255), 255, 255, 255)
            trailCorePaint.strokeWidth = (1.6f + 3.2f * ratio) * life * density
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailCorePaint)
        }
    }

    private fun drawDiamondStarGlint(canvas: Canvas, rect: RectF, strength: Float) {
        val cx = rect.right - 6f * density
        val cy = rect.top + 6f * density
        val arm = (9f + 7f * strength) * density
        diamondPath.reset()
        diamondPath.moveTo(cx, cy - arm)
        diamondPath.quadTo(cx, cy, cx + arm, cy)
        diamondPath.quadTo(cx, cy, cx, cy + arm)
        diamondPath.quadTo(cx, cy, cx - arm, cy)
        diamondPath.quadTo(cx, cy, cx, cy - arm)
        diamondPath.close()

        effectOverlayPaint.style = Paint.Style.FILL
        effectOverlayPaint.color = Color.argb((strength * 210).toInt().coerceIn(0, 215), 255, 255, 255)
        canvas.drawPath(diamondPath, effectOverlayPaint)
    }

    private fun drawFrostedGlassKeycap(
        canvas: Canvas,
        rect: RectF,
        keyRadius: Float,
        isFunctionGlassKey: Boolean,
        isPressed: Boolean,
        showKeyBorders: Boolean,
        drawBorder: Boolean
    ) {
        // Smoky-black translucent glass fill so bright backgrounds & touch FX stay crisp & legible
        val glassGrad = when {
            isPressed && isFunctionGlassKey -> actionBluePressedUnitGradient
            isPressed -> pressedKeyUnitGradient
            isFunctionGlassKey && showKeyBorders -> actionBlueUnitGradient
            isFunctionGlassKey -> actionBlueBorderlessUnitGradient
            showKeyBorders -> defaultKeyUnitGradient
            else -> defaultKeyBorderlessUnitGradient
        }
        keyGradientMatrix.reset()
        keyGradientMatrix.setScale(1f, rect.height().coerceAtLeast(1f))
        keyGradientMatrix.postTranslate(0f, rect.top)
        glassGrad.setLocalMatrix(keyGradientMatrix)
        keyBgPaint.color = Color.WHITE
        keyBgPaint.shader = glassGrad
        canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
        keyBgPaint.shader = null

        // Crisp thin glass rim (0x78E2E8F0) ONLY when Key borders is ON; zero border when OFF
        if (drawBorder) {
            sparkBorderPaint.shader = null
            sparkBorderPaint.color = Color.argb(120, 226, 232, 240)
            sparkBorderPaint.strokeWidth = 0.8f * density
            canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
        }
    }

    private fun drawGboardCircularActionKey(
        canvas: Canvas,
        box: KeyBox,
        isPressed: Boolean,
        glowIntensity: Float,
        hasCustomPhoto: Boolean = false,
        activeKbTheme: KeyboardThemeItem? = null
    ) {
        val r = box.rect
        val pillRadius = min(r.width(), r.height()) * 0.5f
        val cx = r.centerX()
        val cy = r.centerY()
        val iconSize = min(r.width(), r.height()) * 0.46f

        val iconTint: Int
        if (activeKbTheme != null) {
            val accentInt = activeKbTheme.accentColor.toInt()
            val pressedInt = activeKbTheme.pressedKeyColor.toInt()
            val elev = activeKbTheme.keyElevationDp.coerceIn(0f, 6f) * density * 0.45f
            if (elev > 0.4f) {
                keyShadowRect.set(r.left, r.top + elev, r.right, r.bottom + elev)
                keyShadowPaint.color = activeKbTheme.shadowColor.toInt()
                canvas.drawRoundRect(keyShadowRect, pillRadius, pillRadius, keyShadowPaint)
            }
            blueActionPaint.shader = null
            blueActionPaint.color = if (isPressed) pressedInt else accentInt
            canvas.drawRoundRect(r, pillRadius, pillRadius, blueActionPaint)

            val borderInt = activeKbTheme.keyBorder.toInt()
            if (Color.alpha(borderInt) > 0 && settings.showKeyBorders && activeKbTheme.borderStyle != KeyBorderStyle.NONE) {
                sparkBorderPaint.shader = null
                sparkBorderPaint.color = borderInt
                sparkBorderPaint.strokeWidth = (activeKbTheme.borderWidthDp * density).coerceIn(0.6f * density, 1.8f * density)
                canvas.drawRoundRect(r, pillRadius, pillRadius, sparkBorderPaint)
            }
            iconTint = activeKbTheme.pressedKeyText.toInt()
        } else {
            if (cachedActionShader == null || cachedActionPressedShader == null ||
                cachedActionLeft != r.left || cachedActionTop != r.top ||
                cachedActionRight != r.right || cachedActionBottom != r.bottom
            ) {
                cachedActionLeft = r.left
                cachedActionTop = r.top
                cachedActionRight = r.right
                cachedActionBottom = r.bottom
                cachedActionShader = LinearGradient(
                    r.left, r.top, r.right, r.top,
                    intArrayOf(Color.parseColor("#5B9CF6"), Color.parseColor("#4D90F2")),
                    null,
                    Shader.TileMode.CLAMP
                )
                cachedActionPressedShader = LinearGradient(
                    r.left, r.top, r.right, r.top,
                    intArrayOf(Color.parseColor("#74AEF8"), Color.parseColor("#65A1F5")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            blueActionPaint.shader = if (isPressed) cachedActionPressedShader else cachedActionShader
            canvas.drawRoundRect(r, pillRadius, pillRadius, blueActionPaint)
            blueActionPaint.shader = null

            iconTint = Color.WHITE
        }

        vectorIconPaint.color = iconTint
        vectorIconPaint.strokeWidth = 2.2f * density
        if (isSearchAction) {
            val lensR = iconSize * 0.34f
            val lensCx = cx - iconSize * 0.08f
            val lensCy = cy - iconSize * 0.08f
            canvas.drawCircle(lensCx, lensCy, lensR, vectorIconPaint)
            val handleStart = lensR * 0.72f
            canvas.drawLine(
                lensCx + handleStart,
                lensCy + handleStart,
                cx + iconSize * 0.40f,
                cy + iconSize * 0.40f,
                vectorIconPaint
            )
        } else {
            val rightX = cx + iconSize * 0.34f
            val leftX = cx - iconSize * 0.36f
            val topY = cy - iconSize * 0.24f
            val midY = cy + iconSize * 0.10f
            canvas.drawLine(rightX, topY, rightX, midY, vectorIconPaint)
            canvas.drawLine(rightX, midY, leftX, midY, vectorIconPaint)
            val head = iconSize * 0.22f
            canvas.drawLine(leftX, midY, leftX + head, midY - head, vectorIconPaint)
            canvas.drawLine(leftX, midY, leftX + head, midY + head, vectorIconPaint)
        }
    }

    private fun drawPremiumThemedKeycap(
        canvas: Canvas,
        rect: RectF,
        keyRadius: Float,
        theme: KeyboardThemeItem,
        isFunctionGlassKey: Boolean,
        isPressed: Boolean,
        isShiftLit: Boolean,
        isKarBarKey: Boolean,
        showKeyBorders: Boolean
    ) {
        val shadowColor = theme.shadowColor.toInt()
        val elevOffset = (theme.keyElevationDp * 0.45f * density).coerceIn(0f, 3.2f * density)
        if (!isPressed && elevOffset > 0.35f && Color.alpha(shadowColor) > 0) {
            keyShadowRect.set(rect.left, rect.top + elevOffset, rect.right, rect.bottom + elevOffset)
            keyShadowPaint.color = shadowColor
            canvas.drawRoundRect(keyShadowRect, keyRadius, keyRadius, keyShadowPaint)
        }

        val accentInt = theme.accentColor.toInt()
        val highlightInt = theme.highlightColor.toInt()
        val borderInt = theme.keyBorder.toInt()
        val surfAlpha = theme.keySurfaceAlpha.coerceIn(0.18f, 1f)

        val topFill: Int
        val botFill: Int
        when {
            isShiftLit -> {
                topFill = accentInt
                botFill = blendColor(accentInt, Color.BLACK, 0.14f)
            }
            isPressed -> {
                topFill = theme.pressedKeyColor.toInt()
                botFill = blendColor(theme.pressedKeyColor.toInt(), Color.BLACK, 0.12f)
            }
            isKarBarKey -> {
                val baseTop = theme.specialKeyTop.toInt()
                val baseBot = theme.specialKeyBottom.toInt()
                topFill = blendColor(baseTop, accentInt, 0.24f)
                botFill = blendColor(baseBot, accentInt, 0.20f)
            }
            isFunctionGlassKey -> {
                topFill = theme.specialKeyTop.toInt()
                botFill = theme.specialKeyBottom.toInt()
            }
            else -> {
                topFill = theme.keyGradientTop.toInt()
                botFill = theme.keyGradientBottom.toInt()
            }
        }

        val adjTop = ColorUtils.setAlphaComponent(topFill, (Color.alpha(topFill) * surfAlpha).toInt().coerceIn(28, 255))
        val adjBot = ColorUtils.setAlphaComponent(botFill, (Color.alpha(botFill) * surfAlpha).toInt().coerceIn(28, 255))

        keyBgPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            adjTop, adjBot,
            Shader.TileMode.CLAMP
        )
        keyBgPaint.color = Color.WHITE
        canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBgPaint)
        keyBgPaint.shader = null

        // Subtle material texture overlays (never distracting, preserves crisp legends)
        if (!isPressed && !isShiftLit) {
            when (theme.surfaceStyle) {
                KeySurfaceStyle.FROSTED_GLASS,
                KeySurfaceStyle.LIQUID_PILL,
                KeySurfaceStyle.FROSTED_ARCTIC -> {
                    val glossH = rect.height() * 0.42f
                    tempRect.set(rect.left + 1f * density, rect.top + 0.8f * density, rect.right - 1f * density, rect.top + glossH)
                    themeAccentFillPaint.color = ColorUtils.setAlphaComponent(highlightInt, 42)
                    canvas.drawRoundRect(tempRect, keyRadius * 0.8f, keyRadius * 0.8f, themeAccentFillPaint)
                }
                KeySurfaceStyle.CHROME_MIRROR,
                KeySurfaceStyle.HOLO_SHEEN -> {
                    themeAccentFillPaint.shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        intArrayOf(
                            Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(highlightInt, 52),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0.15f, 0.50f, 0.85f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, themeAccentFillPaint)
                    themeAccentFillPaint.shader = null
                }
                KeySurfaceStyle.BRUSHED_METAL -> {
                    themeSurfacePaint.color = ColorUtils.setAlphaComponent(highlightInt, 24)
                    themeSurfacePaint.strokeWidth = 0.6f * density
                    val step = (rect.height() / 5f).coerceAtLeast(5f)
                    var yy = rect.top + step
                    while (yy < rect.bottom - 2f * density) {
                        canvas.drawLine(rect.left + 3f * density, yy, rect.right - 3f * density, yy, themeSurfacePaint)
                        yy += step
                    }
                }
                KeySurfaceStyle.CARBON_WEAVE -> {
                    themeSurfacePaint.color = Color.argb(26, 255, 255, 255)
                    themeSurfacePaint.strokeWidth = 0.7f * density
                    val step = 6f * density
                    var xx = rect.left + 2f * density
                    while (xx < rect.right - 2f * density) {
                        canvas.drawLine(xx, rect.top + 3f * density, (xx + 4f * density).coerceAtMost(rect.right - 2f * density), rect.bottom - 3f * density, themeSurfacePaint)
                        xx += step
                    }
                }
                KeySurfaceStyle.CRYSTAL_FACET -> {
                    themeFacetPath.reset()
                    themeFacetPath.moveTo(rect.left + keyRadius * 0.4f, rect.top + 1f * density)
                    themeFacetPath.lineTo(rect.left + rect.width() * 0.68f, rect.top + 1f * density)
                    themeFacetPath.lineTo(rect.left + rect.width() * 0.30f, rect.bottom - 1f * density)
                    themeFacetPath.lineTo(rect.left + 1f * density, rect.bottom - keyRadius * 0.4f)
                    themeFacetPath.close()
                    themeAccentFillPaint.color = ColorUtils.setAlphaComponent(highlightInt, 36)
                    canvas.drawPath(themeFacetPath, themeAccentFillPaint)
                }
                else -> Unit
            }
        }

        // Border styles
        if (!isShiftLit && showKeyBorders && Color.alpha(borderInt) > 0 && theme.borderStyle != KeyBorderStyle.NONE) {
            val bw = (theme.borderWidthDp * density).coerceIn(0.6f * density, 1.8f * density)
            sparkBorderPaint.shader = null
            sparkBorderPaint.strokeWidth = bw
            when (theme.borderStyle) {
                KeyBorderStyle.HAIRLINE, KeyBorderStyle.GLASS_EDGE -> {
                    sparkBorderPaint.color = borderInt
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                }
                KeyBorderStyle.DOUBLE_RIM -> {
                    sparkBorderPaint.color = borderInt
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                    tempRect.set(rect.left + 1.8f * density, rect.top + 1.8f * density, rect.right - 1.8f * density, rect.bottom - 1.8f * density)
                    sparkBorderPaint.color = ColorUtils.setAlphaComponent(highlightInt, 85)
                    sparkBorderPaint.strokeWidth = 0.6f * density
                    canvas.drawRoundRect(tempRect, (keyRadius - 1.6f * density).coerceAtLeast(2f), (keyRadius - 1.6f * density).coerceAtLeast(2f), sparkBorderPaint)
                }
                KeyBorderStyle.TOP_HIGHLIGHT -> {
                    sparkBorderPaint.color = ColorUtils.setAlphaComponent(borderInt, (Color.alpha(borderInt) * 0.45f).toInt())
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                    themeSurfacePaint.color = ColorUtils.setAlphaComponent(highlightInt, 130)
                    themeSurfacePaint.strokeWidth = 1.1f * density
                    canvas.drawLine(rect.left + keyRadius, rect.top + 0.8f * density, rect.right - keyRadius, rect.top + 0.8f * density, themeSurfacePaint)
                }
                KeyBorderStyle.BEVEL_3D -> {
                    sparkBorderPaint.color = borderInt
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                    themeSurfacePaint.color = ColorUtils.setAlphaComponent(shadowColor, 135)
                    themeSurfacePaint.strokeWidth = 1.4f * density
                    canvas.drawLine(rect.left + keyRadius * 0.7f, rect.bottom - 0.8f * density, rect.right - keyRadius * 0.7f, rect.bottom - 0.8f * density, themeSurfacePaint)
                }
                KeyBorderStyle.CORNER_ACCENT -> {
                    sparkBorderPaint.color = ColorUtils.setAlphaComponent(borderInt, (Color.alpha(borderInt) * 0.45f).toInt())
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                    themeSurfacePaint.color = ColorUtils.setAlphaComponent(accentInt, 170)
                    themeSurfacePaint.strokeWidth = 1.25f * density
                    val arm = 5f * density
                    canvas.drawLine(rect.left + 2f * density, rect.top + arm, rect.left + 2f * density, rect.top + 2f * density, themeSurfacePaint)
                    canvas.drawLine(rect.left + 2f * density, rect.top + 2f * density, rect.left + arm, rect.top + 2f * density, themeSurfacePaint)
                    canvas.drawLine(rect.right - arm, rect.bottom - 2f * density, rect.right - 2f * density, rect.bottom - 2f * density, themeSurfacePaint)
                    canvas.drawLine(rect.right - 2f * density, rect.bottom - 2f * density, rect.right - 2f * density, rect.bottom - arm, themeSurfacePaint)
                }
                KeyBorderStyle.SOFT_GLOW -> {
                    sparkBorderPaint.color = ColorUtils.setAlphaComponent(borderInt, 64)
                    sparkBorderPaint.strokeWidth = bw * 2.1f
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                    sparkBorderPaint.color = borderInt
                    sparkBorderPaint.strokeWidth = bw
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, sparkBorderPaint)
                }
                KeyBorderStyle.NONE -> Unit
            }
        }
    }

    private fun drawBuiltInKeyboardThemeBackdrop(canvas: Canvas, theme: KeyboardThemeItem) {
        val wf = width.toFloat().coerceAtLeast(1f)
        val hf = height.toFloat().coerceAtLeast(1f)
        val primary = theme.photoPrimaryColor.toInt()
        val secondary = theme.photoSecondaryColor.toInt()
        val glow = theme.photoGlowColor.toInt()

        if (cachedBackdropThemeId != theme.id || cachedBackdropW != width || cachedBackdropH != height) {
            cachedBackdropThemeId = theme.id
            cachedBackdropW = width
            cachedBackdropH = height
            cachedBackdropBaseShader = LinearGradient(
                0f, 0f, wf, hf,
                intArrayOf(primary, secondary, primary),
                null,
                Shader.TileMode.CLAMP
            )
            cachedBackdropOverlayShader = when (theme.backdropStyle % 12) {
                0, 4, 6 -> RadialGradient(
                    wf * if (theme.backdropStyle % 12 == 0) 0.24f else 0.50f,
                    hf * if (theme.backdropStyle % 12 == 6) 0.72f else 0.26f,
                    min(wf, hf) * 0.85f.coerceAtLeast(1f),
                    intArrayOf(glow, Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                2, 5, 9 -> RadialGradient(
                    wf * 0.78f,
                    hf * 0.30f,
                    min(wf, hf) * 0.80f.coerceAtLeast(1f),
                    intArrayOf(glow, Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                else -> LinearGradient(
                    0f, 0f, wf, hf,
                    intArrayOf(
                        ColorUtils.setAlphaComponent(glow, (Color.alpha(glow) * 0.42f).toInt()),
                        Color.TRANSPARENT,
                        ColorUtils.setAlphaComponent(glow, (Color.alpha(glow) * 0.30f).toInt())
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        }

        backdropBasePaint.shader = cachedBackdropBaseShader
        canvas.drawRect(0f, 0f, wf, hf, backdropBasePaint)

        when (theme.backdropStyle % 12) {
            0 -> {
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawCircle(wf * 0.24f, hf * 0.26f, min(wf, hf) * 0.80f, backdropGlowPaint)
                backdropGlowPaint.shader = null
            }
            1 -> {
                backdropWavePath.reset()
                backdropWavePath.moveTo(0f, hf * 0.62f)
                backdropWavePath.cubicTo(wf * 0.32f, hf * 0.40f, wf * 0.68f, hf * 0.86f, wf, hf * 0.50f)
                backdropWavePath.lineTo(wf, hf)
                backdropWavePath.lineTo(0f, hf)
                backdropWavePath.close()
                backdropGlowPaint.shader = null
                backdropGlowPaint.color = ColorUtils.setAlphaComponent(glow, (Color.alpha(glow) * 0.42f).toInt())
                canvas.drawPath(backdropWavePath, backdropGlowPaint)
            }
            2 -> {
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawCircle(wf * 0.78f, hf * 0.30f, min(wf, hf) * 0.76f, backdropGlowPaint)
                backdropGlowPaint.shader = null
            }
            3 -> {
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawRect(0f, 0f, wf, hf, backdropGlowPaint)
                backdropGlowPaint.shader = null
            }
            4 -> {
                // Aurora diagonal ribbons
                backdropGlowPaint.shader = null
                backdropGlowPaint.color = ColorUtils.setAlphaComponent(glow, 68)
                backdropWavePath.reset()
                backdropWavePath.moveTo(0f, hf * 0.28f)
                backdropWavePath.cubicTo(wf * 0.35f, hf * 0.08f, wf * 0.62f, hf * 0.56f, wf, hf * 0.20f)
                backdropWavePath.lineTo(wf, hf * 0.48f)
                backdropWavePath.cubicTo(wf * 0.65f, hf * 0.78f, wf * 0.35f, hf * 0.30f, 0f, hf * 0.56f)
                backdropWavePath.close()
                canvas.drawPath(backdropWavePath, backdropGlowPaint)
            }
            5 -> {
                // Nebula starfield + radial glow
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawRect(0f, 0f, wf, hf, backdropGlowPaint)
                backdropGlowPaint.shader = null
                themeAccentFillPaint.color = Color.argb(120, 255, 255, 255)
                for (i in 0 until 24) {
                    val sx = ((i * 197 + theme.id * 37) % 1000) / 1000f * wf
                    val sy = ((i * 313 + theme.id * 53) % 1000) / 1000f * hf
                    val sr = (0.9f + (i % 3) * 0.55f) * density
                    canvas.drawCircle(sx, sy, sr, themeAccentFillPaint)
                }
            }
            6 -> {
                // Horizon glow
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawRect(0f, 0f, wf, hf, backdropGlowPaint)
                backdropGlowPaint.shader = null
            }
            7 -> {
                // Brushed diagonal metallic bands
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawRect(0f, 0f, wf, hf, backdropGlowPaint)
                backdropGlowPaint.shader = null
                themeSurfacePaint.color = Color.argb(24, 255, 255, 255)
                themeSurfacePaint.strokeWidth = 1.2f * density
                var x = -hf
                while (x < wf + hf) {
                    canvas.drawLine(x, 0f, x + hf * 0.65f, hf, themeSurfacePaint)
                    x += 28f * density
                }
            }
            8 -> {
                // Carbon grid micro-mesh
                themeSurfacePaint.color = ColorUtils.setAlphaComponent(glow, 32)
                themeSurfacePaint.strokeWidth = 0.8f * density
                val step = 18f * density
                var gx = 0f
                while (gx < wf) {
                    canvas.drawLine(gx, 0f, gx, hf, themeSurfacePaint)
                    gx += step
                }
                var gy = 0f
                while (gy < hf) {
                    canvas.drawLine(0f, gy, wf, gy, themeSurfacePaint)
                    gy += step
                }
            }
            9 -> {
                // Faceted crystal planes
                backdropGlowPaint.shader = cachedBackdropOverlayShader
                canvas.drawRect(0f, 0f, wf, hf, backdropGlowPaint)
                backdropGlowPaint.shader = null
                themeFacetPath.reset()
                themeFacetPath.moveTo(wf * 0.10f, 0f)
                themeFacetPath.lineTo(wf * 0.58f, 0f)
                themeFacetPath.lineTo(wf * 0.34f, hf)
                themeFacetPath.lineTo(0f, hf * 0.72f)
                themeFacetPath.close()
                themeAccentFillPaint.color = ColorUtils.setAlphaComponent(glow, 34)
                canvas.drawPath(themeFacetPath, themeAccentFillPaint)
            }
            10 -> {
                // Mountain silhouette mist
                backdropWavePath.reset()
                backdropWavePath.moveTo(0f, hf * 0.78f)
                backdropWavePath.lineTo(wf * 0.22f, hf * 0.42f)
                backdropWavePath.lineTo(wf * 0.46f, hf * 0.66f)
                backdropWavePath.lineTo(wf * 0.72f, hf * 0.34f)
                backdropWavePath.lineTo(wf, hf * 0.62f)
                backdropWavePath.lineTo(wf, hf)
                backdropWavePath.lineTo(0f, hf)
                backdropWavePath.close()
                backdropGlowPaint.shader = null
                backdropGlowPaint.color = ColorUtils.setAlphaComponent(glow, 58)
                canvas.drawPath(backdropWavePath, backdropGlowPaint)
            }
            else -> {
                // Soft concentric caustic rings
                backdropGlowPaint.shader = null
                themeSurfacePaint.color = ColorUtils.setAlphaComponent(glow, 48)
                themeSurfacePaint.strokeWidth = 1.6f * density
                canvas.drawCircle(wf * 0.76f, hf * 0.34f, min(wf, hf) * 0.38f, themeSurfacePaint)
                canvas.drawCircle(wf * 0.76f, hf * 0.34f, min(wf, hf) * 0.62f, themeSurfacePaint)
                canvas.drawCircle(wf * 0.22f, hf * 0.76f, min(wf, hf) * 0.34f, themeSurfacePaint)
            }
        }

        photoDimPaint.color = theme.deckBackground.toInt()
        photoDstRect.set(0f, 0f, wf, hf)
        canvas.drawRect(photoDstRect, photoDimPaint)
    }

    private fun drawCustomPhotoBackground(canvas: Canvas): Boolean {
        val bmp = cachedPhotoBitmap ?: return false
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return false

        // CENTER_CROP source rect so any portrait/landscape gallery photo fills cleanly without stretching
        val viewAspect = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        val bmpAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        if (bmpAspect > viewAspect) {
            val scaledW = (bmp.height * viewAspect).toInt().coerceIn(1, bmp.width)
            val left = (bmp.width - scaledW) / 2
            photoSrcRect.set(left, 0, left + scaledW, bmp.height)
        } else {
            val scaledH = (bmp.width / viewAspect).toInt().coerceIn(1, bmp.height)
            val top = (bmp.height - scaledH) / 2
            photoSrcRect.set(0, top, bmp.width, top + scaledH)
        }
        photoDstRect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(bmp, photoSrcRect, photoDstRect, photoPaint)

        // Configurable dim overlay so background photos stay clear around 63% brightness beneath frosted glass keys
        val dimAlphaInt = (photoTheme.dimAlpha.coerceIn(
            CustomBackgroundManager.MIN_DIM_ALPHA,
            CustomBackgroundManager.MAX_DIM_ALPHA
        ) * 255f).toInt()
        photoDimPaint.color = Color.argb(dimAlphaInt, 8, 10, 16)
        canvas.drawRect(photoDstRect, photoDimPaint)
        return true
    }

    private fun drawShiftArrowIcon(
        canvas: Canvas,
        rect: RectF,
        mode: ShiftMode,
        glowIntensity: Float,
        neonColor: Int,
        isTouchSparkMode: Boolean,
        offColor: Int = Color.WHITE,
        onColor: Int = Color.parseColor("#062E6F")
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY() - if (mode == ShiftMode.CAPS_LOCK) 1.5f * density else 0f
        val size = min(rect.width(), rect.height()) * 0.26f

        shiftArrowPath.reset()
        shiftArrowPath.moveTo(cx, cy - size)
        shiftArrowPath.lineTo(cx + size, cy + size * 0.08f)
        shiftArrowPath.lineTo(cx + size * 0.42f, cy + size * 0.08f)
        shiftArrowPath.lineTo(cx + size * 0.42f, cy + size * 0.82f)
        shiftArrowPath.lineTo(cx - size * 0.42f, cy + size * 0.82f)
        shiftArrowPath.lineTo(cx - size * 0.42f, cy + size * 0.08f)
        shiftArrowPath.lineTo(cx - size, cy + size * 0.08f)
        shiftArrowPath.close()

        when (mode) {
            ShiftMode.OFF -> {
                vectorIconPaint.color = offColor
                vectorIconPaint.strokeWidth = 1.8f * density
                canvas.drawPath(shiftArrowPath, vectorIconPaint)
            }
            ShiftMode.ONCE -> {
                shiftFillPaint.color = onColor
                shiftFillPaint.strokeWidth = 1.2f * density
                canvas.drawPath(shiftArrowPath, shiftFillPaint)
            }
            ShiftMode.CAPS_LOCK -> {
                shiftFillPaint.color = onColor
                shiftFillPaint.strokeWidth = 1.2f * density
                canvas.drawPath(shiftArrowPath, shiftFillPaint)

                vectorIconPaint.color = onColor
                vectorIconPaint.strokeWidth = 2.3f * density
                val barY = cy + size * 1.22f
                canvas.drawLine(cx - size * 0.68f, barY, cx + size * 0.68f, barY, vectorIconPaint)
            }
        }
    }

    private fun drawBackspaceVectorIcon(canvas: Canvas, rect: RectF, color: Int) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val w = min(rect.width(), rect.height()) * 0.31f
        val h = w * 0.66f
        val tipX = cx - w * 0.92f
        val bodyLeft = cx - w * 0.34f
        val bodyRight = cx + w * 0.86f
        val corner = 2.2f * density

        shiftArrowPath.reset()
        shiftArrowPath.moveTo(tipX, cy)
        shiftArrowPath.lineTo(bodyLeft, cy - h)
        shiftArrowPath.lineTo(bodyRight - corner, cy - h)
        shiftArrowPath.quadTo(bodyRight, cy - h, bodyRight, cy - h + corner)
        shiftArrowPath.lineTo(bodyRight, cy + h - corner)
        shiftArrowPath.quadTo(bodyRight, cy + h, bodyRight - corner, cy + h)
        shiftArrowPath.lineTo(bodyLeft, cy + h)
        shiftArrowPath.close()

        vectorIconPaint.color = color
        vectorIconPaint.strokeWidth = 1.75f * density
        canvas.drawPath(shiftArrowPath, vectorIconPaint)

        val xCenter = (bodyLeft + bodyRight) * 0.5f + 0.5f * density
        val xHalf = h * 0.40f
        canvas.drawLine(xCenter - xHalf, cy - xHalf, xCenter + xHalf, cy + xHalf, vectorIconPaint)
        canvas.drawLine(xCenter + xHalf, cy - xHalf, xCenter - xHalf, cy + xHalf, vectorIconPaint)
    }

    private fun drawCommaWithSmileyIcon(
        canvas: Canvas,
        rect: RectF,
        commaLabel: String,
        tintColor: Int = Color.WHITE
    ) {
        val cx = rect.centerX()
        val keyH = rect.height()
        val verticalOffset = (keyH * 0.17f).coerceIn(4.5f * density, 7.2f * density)
        val smileY = rect.centerY() - verticalOffset
        val smileR = (keyH * 0.12f).coerceIn(3.8f * density, 5.2f * density)
        val subtleTint = ColorUtils.setAlphaComponent(tintColor, 204)
        vectorIconPaint.color = subtleTint
        vectorIconPaint.strokeWidth = 1.3f * density
        canvas.drawCircle(cx, smileY, smileR, vectorIconPaint)

        // Two crisp micro eyes & gentle smile arc
        val eyeY = smileY - smileR * 0.22f
        val eyeDx = smileR * 0.34f
        shiftFillPaint.color = subtleTint
        canvas.drawCircle(cx - eyeDx, eyeY, 0.85f * density, shiftFillPaint)
        canvas.drawCircle(cx + eyeDx, eyeY, 0.85f * density, shiftFillPaint)
        tempRect.set(cx - smileR * 0.52f, smileY - smileR * 0.36f, cx + smileR * 0.52f, smileY + smileR * 0.52f)
        canvas.drawArc(tempRect, 20f, 140f, false, vectorIconPaint)

        // Comma glyph cleanly centered below the smiley icon
        textPaint.shader = null
        textPaint.clearShadowLayer()
        textPaint.typeface = if (activeLanguageId == LanguageCatalog.ENGLISH_ID) serifTypeface else normalTypeface
        textPaint.textSize = (keyH * 0.34f).coerceIn(12.5f * scaledDensity, 15.5f * scaledDensity)
        textPaint.color = tintColor
        val commaCenterY = rect.centerY() + verticalOffset
        val textY = commaCenterY - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(commaLabel, cx, textY, textPaint)
    }

    private fun drawStaticGboardKeyPreviewBubble(
        canvas: Canvas,
        box: KeyBox,
        useBengaliFont: Boolean,
        customLegendTypeface: Typeface,
        customSkewX: Float,
        activeKbTheme: KeyboardThemeItem? = null
    ) {
        val bubbleW = maxOf(42f * density, box.rect.width() * 1.12f)
        val bubbleH = 48f * density
        val cx = box.rect.centerX().coerceIn(bubbleW / 2f + 4f * density, width - bubbleW / 2f - 4f * density)
        val minTop = if (allowTopOverflow) -38f * density else 2f * density
        val top = (box.rect.top - 4f * density - bubbleH).coerceAtLeast(minTop)
        bubbleRect.set(cx - bubbleW / 2f, top, cx + bubbleW / 2f, top + bubbleH)
        val bubbleCorner = 10f * density

        keyShadowRect.set(bubbleRect.left, bubbleRect.top + 1.5f * density, bubbleRect.right, bubbleRect.bottom + 3f * density)
        keyShadowPaint.color = Color.argb(95, 0, 0, 0)
        canvas.drawRoundRect(keyShadowRect, bubbleCorner, bubbleCorner, keyShadowPaint)

        if (activeKbTheme != null) {
            val bubbleBase = blendColor(
                activeKbTheme.photoPrimaryColor.toInt(),
                activeKbTheme.keyBackground.toInt(),
                0.78f
            )
            popupBgPaint.color = ColorUtils.setAlphaComponent(bubbleBase, 245)
            canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, popupBgPaint)
            val borderInt = activeKbTheme.keyBorder.toInt()
            if (Color.alpha(borderInt) > 0 && settings.showKeyBorders) {
                sparkBorderPaint.shader = null
                sparkBorderPaint.color = borderInt
                sparkBorderPaint.strokeWidth = 0.9f * density
                canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, sparkBorderPaint)
            }
            popupTextPaint.color = activeKbTheme.keyText.toInt()
        } else {
            popupBgPaint.color = Color.parseColor("#45474D")
            canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, popupBgPaint)
            popupTextPaint.color = Color.WHITE
        }

        popupTextPaint.typeface = if (useBengaliFont) customLegendTypeface else normalTypeface
        popupTextPaint.textSkewX = customSkewX
        popupTextPaint.textSize = 23f * scaledDensity
        val fm = popupTextPaint.fontMetrics
        val ty = bubbleRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(box.displayLabel, bubbleRect.centerX(), ty, popupTextPaint)
        popupTextPaint.textSkewX = 0f
    }

    private fun drawGlobeIcon(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val bmp = neonGlobeBitmap
        if (bmp != null && !bmp.isRecycled) {
            val halfSize = radius * 1.48f
            globeDstRect.set(cx - halfSize, cy - halfSize, cx + halfSize, cy + halfSize)
            canvas.drawBitmap(bmp, null, globeDstRect, globeBitmapPaint)
            return
        }
        vectorIconPaint.color = color
        vectorIconPaint.strokeWidth = 1.45f * density
        canvas.drawCircle(cx, cy, radius, vectorIconPaint)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, vectorIconPaint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, vectorIconPaint)
        tempRect.set(cx - radius * 0.52f, cy - radius, cx + radius * 0.52f, cy + radius)
        canvas.drawOval(tempRect, vectorIconPaint)
    }

    private fun computeGlowFactor(entry: ActiveKeyGlow?, nowMs: Long): Float {
        if (entry == null) return 0f
        val releasedAt = entry.releasedAtMs ?: return 1f
        val elapsed = (nowMs - releasedAt).toFloat()
        val linear = (1f - elapsed / SPARK_FADE_MS).coerceIn(0f, 1f)
        return (linear * linear * (2.2f - 1.2f * linear)).coerceIn(0f, 1f)
    }

    private fun drawRisingSparkBubbles(
        canvas: Canvas,
        renderGlows: List<ActiveKeyGlow>,
        nowMs: Long,
        useBengaliFont: Boolean,
        customLegendTypeface: Typeface = if (useBengaliFont) bengaliTypeface else boldTypeface,
        customSkewX: Float = 0f
    ) {
        popupTextPaint.typeface = customLegendTypeface
        popupTextPaint.textSkewX = customSkewX
        for (i in renderGlows.indices) {
            val glow = renderGlows[i]
            if (!glow.showPopup) continue

            // In Free / Expired-Trial Only Black Mode, show clean static popup only while pressed (no fade/neon)
            if (!vipVisualsEnabled) {
                if (glow.releasedAtMs != null) continue
                val bubbleW = maxOf(glow.rect.width() * 1.38f, 40f * density)
                val bubbleH = maxOf(glow.rect.height() * 1.12f, 44f * density)
                val cx = glow.rect.centerX().coerceIn(bubbleW / 2f + 4f * density, width - bubbleW / 2f - 4f * density)
                val minTop = if (allowTopOverflow) -30f * density else 3f * density
                val top = (glow.rect.top - 8f * density - bubbleH).coerceAtLeast(minTop)
                bubbleRect.set(cx - bubbleW / 2f, top, cx + bubbleW / 2f, top + bubbleH)
                val bubbleCorner = 12f * density

                popupBgPaint.color = Color.parseColor("#0E1118")
                canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, popupBgPaint)
                sparkBorderPaint.shader = null
                sparkBorderPaint.color = Color.parseColor("#2A3042")
                sparkBorderPaint.strokeWidth = 1.0f * density
                canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, sparkBorderPaint)

                popupTextPaint.textSize = 22f * scaledDensity
                popupTextPaint.color = Color.WHITE
                val fm = popupTextPaint.fontMetrics
                val ty = bubbleRect.centerY() - (fm.ascent + fm.descent) / 2f
                canvas.drawText(glow.displayLabel, bubbleRect.centerX(), ty, popupTextPaint)
                continue
            }

            val fade = computeGlowFactor(glow, nowMs)
            if (fade <= 0.02f) continue

            val pressProgress = ((nowMs - glow.pressedAtMs).toFloat() / 90f).coerceIn(0f, 1f)
            val easeOutRise = 1f - (1f - pressProgress) * (1f - pressProgress)
            val releaseLift = if (glow.releasedAtMs != null) (1f - fade) * 14f * density else 0f

            val bubbleW = maxOf(glow.rect.width() * 1.48f, 44f * density)
            val bubbleH = maxOf(glow.rect.height() * 1.20f, 48f * density)
            val cx = glow.rect.centerX().coerceIn(bubbleW / 2f + 4f * density, width - bubbleW / 2f - 4f * density)
            val baseBottom = glow.rect.top - 4f * density
            val risePx = (10f * density * easeOutRise) + releaseLift
            val minTop = if (allowTopOverflow) -36f * density else 3f * density
            val top = (baseBottom - risePx - bubbleH).coerceAtLeast(minTop)
            val bottom = top + bubbleH
            bubbleRect.set(cx - bubbleW / 2f, top, cx + bubbleW / 2f, bottom)

            val neon = glow.neonColor
            val r = Color.red(neon)
            val g = Color.green(neon)
            val b = Color.blue(neon)

            // Hardware-accelerated layered neon halo (zero RadialGradient/shadowLayer allocations!)
            val haloRadius = maxOf(bubbleW, bubbleH) * 0.78f
            popupHaloPaint.shader = null
            popupHaloPaint.color = Color.argb((fade * 52 * settings.glowIntensity).toInt().coerceIn(0, 95), r, g, b)
            canvas.drawCircle(bubbleRect.centerX(), bubbleRect.centerY(), haloRadius, popupHaloPaint)
            popupHaloPaint.color = Color.argb((fade * 92 * settings.glowIntensity).toInt().coerceIn(0, 140), r, g, b)
            canvas.drawCircle(bubbleRect.centerX(), bubbleRect.centerY(), haloRadius * 0.66f, popupHaloPaint)

            val bubbleCorner = 14f * density
            popupBgPaint.color = Color.argb((fade * 242).toInt().coerceIn(0, 245), 17, 21, 43)
            canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, popupBgPaint)

            popupBgPaint.color = Color.argb((fade * 80).toInt().coerceIn(0, 120), r, g, b)
            canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, popupBgPaint)

            sparkBorderPaint.color = Color.argb((fade * 255).toInt().coerceIn(0, 255), r, g, b)
            sparkBorderPaint.strokeWidth = 2.2f * density
            canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, sparkBorderPaint)

            popupTextPaint.textSize = (24f * scaledDensity) * (0.92f + 0.12f * easeOutRise)
            popupTextPaint.color = Color.argb((fade * 255).toInt().coerceIn(0, 255), 255, 255, 255)
            val fm = popupTextPaint.fontMetrics
            val ty = bubbleRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(glow.displayLabel, bubbleRect.centerX(), ty, popupTextPaint)
        }
        popupTextPaint.textSkewX = 0f
    }

    private fun drawGlideTrail(canvas: Canvas, renderTrails: List<TrailPoint>, nowMs: Long) {
        if (renderTrails.size < 2) return

        for (i in 1 until renderTrails.size) {
            val p0 = renderTrails[i - 1]
            val p1 = renderTrails[i]
            val age = (nowMs - p1.timeMs).toFloat()
            val life = (1f - age / TRAIL_LIFETIME_MS).coerceIn(0f, 1f)
            if (life <= 0.02f) continue

            val progress = i.toFloat() / renderTrails.size.toFloat()
            val widthFactor = life * (0.35f + 0.65f * progress)
            val c = p1.color
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)

            trailOuterPaint.color = Color.argb((life * 115 * settings.glowIntensity).toInt().coerceIn(0, 160), r, g, b)
            trailOuterPaint.strokeWidth = 14f * density * widthFactor
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailOuterPaint)

            trailCorePaint.color = Color.argb((life * 245).toInt().coerceIn(0, 255), minOf(255, r + 90), minOf(255, g + 90), minOf(255, b + 90))
            trailCorePaint.strokeWidth = 4.2f * density * widthFactor
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailCorePaint)
        }
    }

    private fun drawEmojiGrid(canvas: Canvas) {
        emojiBoxes.clear()
        val cols = 8
        val emojiRows = 4
        val pad = 5f * density
        val bottomBarH = 40f * density
        val gridH = (height - bottomBarH - pad * 2f).coerceAtLeast(1f)
        val cellW = (width - pad * (cols + 1)) / cols
        val cellH = (gridH - pad * (emojiRows - 1)) / emojiRows

        textPaint.shader = null
        textPaint.color = Color.WHITE
        textPaint.textSize = (cellH * 0.56f).coerceIn(18f * scaledDensity, 24f * scaledDensity)

        val emojis = KeyboardLayoutData.curatedEmojis
        var idx = 0
        for (r in 0 until emojiRows) {
            for (c in 0 until cols) {
                if (idx >= emojis.size) break
                val left = pad + c * (cellW + pad)
                val top = pad + r * (cellH + pad)
                val rect = RectF(left, top, left + cellW, top + cellH)
                val emoji = emojis[idx]
                emojiBoxes.add(EmojiBox(emoji, rect))

                keyBgPaint.color = Color.parseColor("#11152B")
                canvas.drawRoundRect(rect, 9f * density, 9f * density, keyBgPaint)
                if (pressedEmoji == emoji) {
                    sparkFillPaint.color = Color.argb(120, 139, 92, 246)
                    canvas.drawRoundRect(rect, 9f * density, 9f * density, sparkFillPaint)
                }
                val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(emoji, rect.centerX(), textY, textPaint)
                idx++
            }
        }

        val barTop = height - bottomBarH - pad
        val barBottom = height - pad
        emojiBackRect = RectF(pad, barTop, pad + 88f * density, barBottom)
        emojiDelRect = RectF(width - pad - 72f * density, barTop, width - pad, barBottom)

        keyBgPaint.color = Color.parseColor("#161B36")
        canvas.drawRoundRect(emojiBackRect, 10f * density, 10f * density, keyBgPaint)
        canvas.drawRoundRect(emojiDelRect, 10f * density, 10f * density, keyBgPaint)

        textPaint.textSize = 13f * scaledDensity
        textPaint.color = Color.parseColor("#00E5FF")
        val backText = activeDynamicLayout?.backToAlphaLabel ?: "ABC"
        val fm = textPaint.fontMetrics
        val yText = emojiBackRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(backText, emojiBackRect.centerX(), yText, textPaint)

        textPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawText("⌫", emojiDelRect.centerX(), yText, textPaint)
    }

    private fun isNumberPadDigit(key: String): Boolean = CalculatorKeypadLayout.isDigitKey(key)

    private fun keyWeight(key: String, isFiveRow: Boolean, isNumPad: Boolean = false): Float {
        if (isNumPad) {
            return CalculatorKeypadLayout.keyWeight(key)
        }
        return when (key) {
            "SPACE" -> 3.6f
            "?123", "?১২৩", "?१२३", "?١٢٣", "?۱۲۳", "ABC" -> 1.4f
            "ENTER" -> 1.45f
            "SHIFT", "DEL", "=\\<", CalculatorKeypadLayout.KEY_TO_NUMPAD -> if (isFiveRow) 1.25f else 1.38f
            "GLOBE", ",", "،" -> 0.95f
            ".", "।", "۔" -> 0.90f
            else -> 1.0f
        }
    }

    private fun isSymbolSwitchKey(key: String): Boolean =
        key == "?123" || key == "?১২৩" || key == "?१२३" || key == "?١٢٣" || key == "?۱۲۳"

    private fun isPunctuationKey(key: String): Boolean =
        key == "," || key == "،" || key == "." || key == "।" || key == "۔"

    private fun isModifierKey(key: String): Boolean =
        key == "SHIFT" ||
            key == "DEL" ||
            isSymbolSwitchKey(key) ||
            key == "ABC" ||
            key == "=\\<" ||
            key == "ENTER" ||
            key == CalculatorKeypadLayout.KEY_TO_NUMPAD ||
            key == CalculatorKeypadLayout.KEY_TO_ALPHA ||
            key == CalculatorKeypadLayout.KEY_TO_SYMBOLS ||
            key == CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE

    private fun shouldCommitImmediatelyOnDown(rawKey: String): Boolean {
        if (isNumberPad) {
            return rawKey != "DEL"
        }
        return rawKey != "DEL" &&
            rawKey != "SHIFT" &&
            rawKey != "SPACE" &&
            rawKey != "," &&
            rawKey != "،"
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isEmojiMode) {
            return handleEmojiTouch(event)
        }

        val x = event.x
        val y = event.y
        val nowMs = SystemClock.uptimeMillis()
        wakeAnimator()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                touchDownX = x
                touchDownY = y
                lastTouchX = x
                spaceCursorStartX = x
                spaceDragAccum = 0f
                spaceCursorPointerId = MotionEvent.INVALID_POINTER_ID
                isSpaceDragging = false
                isSpaceCursorMode = false
                isSpaceEdgeAutoPanScheduled = false
                handler.removeCallbacks(spaceEdgePanRunnable)
                setSpaceCursorActive(false)
                onSpaceCursorDragChanged?.invoke(false, 0f)
                isGliding = false
                longPressTriggered = false
                committedOnDown = false
                handler.removeCallbacks(longPressRunnable)

                val hit = findKeyAt(x, y)
                if (hit != null) {
                    pressedKeyBox = hit
                    activateKeyGlow(hit, nowMs)
                    if (settings.hapticEnabled) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    if (hit.rawKey == "DEL") {
                        committedOnDown = true
                        onDeleteKeyFeedback?.invoke()
                        if (isKarBarActive) {
                            isKarBarActive = false
                            rebuildKeyBoxes()
                        }
                        val isQuickDoubleTap = backspaceTapDetector.onBackspaceDown(nowMs)
                        onKeyAction?.invoke("DEL")
                        isDeleting = true
                        deleteHoldStartMs = nowMs
                        handler.removeCallbacks(deleteRunnable)
                        handler.postDelayed(deleteRunnable, DELETE_INITIAL_DELAY_MS)
                        if (isQuickDoubleTap) {
                            onBackspaceQuickDoubleTap?.invoke()
                        }
                    } else if (shouldCommitImmediatelyOnDown(hit.rawKey)) {
                        backspaceTapDetector.onNonBackspaceKey()
                        onNonBackspaceKeyDown?.invoke()
                        // Instant zero-lag commit directly on ACTION_DOWN!
                        committedOnDown = true
                        dispatchKeySoundFeedback(hit.rawKey, isModifier = isModifierKey(hit.rawKey) || hit.rawKey == "GLOBE")
                        handleKeyPress(hit.rawKey)
                        if (hit.longPressOutput != null) {
                            handler.postDelayed(longPressRunnable, LONG_PRESS_DELAY_MS)
                        }
                    } else {
                        backspaceTapDetector.onNonBackspaceKey()
                        onNonBackspaceKeyDown?.invoke()
                        // SHIFT, SPACE, comma wait for ACTION_UP (to support hold-for-cursor / glide / Caps Lock / Emoji)
                        if (hit.rawKey == "SPACE") {
                            spaceCursorPointerId = event.getPointerId(0)
                            handler.postDelayed(longPressRunnable, SPACE_CURSOR_HOLD_MS)
                        } else if (hit.rawKey == "SHIFT" || hit.rawKey == "," || hit.rawKey == "،") {
                            handler.postDelayed(longPressRunnable, LONG_PRESS_DELAY_MS)
                        }
                    }
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // While actively moving the Spacebar cursor, ignore secondary finger touches so cursor never jumps
                if (isSpaceCursorMode || isSpaceDragging) {
                    return true
                }

                // Multi-touch rollover for lightning-fast two-thumb typing!
                val pointerIndex = event.actionIndex
                val px = event.getX(pointerIndex)
                val py = event.getY(pointerIndex)
                val hit = findKeyAt(px, py) ?: return true

                handler.removeCallbacks(deleteRunnable)
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(spaceEdgePanRunnable)
                isDeleting = false

                // If previous deferred key (e.g. SPACE / SHIFT / comma) hasn't committed yet, flush it cleanly before the new thumb's key!
                val prev = pressedKeyBox
                if (prev != null && !committedOnDown && !longPressTriggered && !(prev.rawKey == "SPACE" && (isSpaceDragging || isSpaceCursorMode))) {
                    dispatchKeySoundFeedback(prev.rawKey, isModifier = isModifierKey(prev.rawKey) || prev.rawKey == "GLOBE")
                    handleKeyPress(prev.rawKey)
                }

                releaseCurrentGlow(nowMs)
                pressedKeyBox = hit
                touchDownX = px
                touchDownY = py
                lastTouchX = px
                spaceCursorStartX = px
                spaceDragAccum = 0f
                spaceCursorPointerId = if (hit.rawKey == "SPACE") event.getPointerId(pointerIndex) else MotionEvent.INVALID_POINTER_ID
                isSpaceDragging = false
                isSpaceCursorMode = false
                isSpaceEdgeAutoPanScheduled = false
                setSpaceCursorActive(false)
                onSpaceCursorDragChanged?.invoke(false, 0f)
                isGliding = false
                longPressTriggered = false
                committedOnDown = false

                activateKeyGlow(hit, nowMs)
                if (settings.hapticEnabled) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                if (hit.rawKey == "DEL") {
                    committedOnDown = true
                    onDeleteKeyFeedback?.invoke()
                    if (isKarBarActive) {
                        isKarBarActive = false
                        rebuildKeyBoxes()
                    }
                    val isQuickDoubleTap = backspaceTapDetector.onBackspaceDown(nowMs)
                    onKeyAction?.invoke("DEL")
                    isDeleting = true
                    deleteHoldStartMs = nowMs
                    handler.postDelayed(deleteRunnable, DELETE_INITIAL_DELAY_MS)
                    if (isQuickDoubleTap) {
                        onBackspaceQuickDoubleTap?.invoke()
                    }
                } else if (shouldCommitImmediatelyOnDown(hit.rawKey)) {
                    backspaceTapDetector.onNonBackspaceKey()
                    onNonBackspaceKeyDown?.invoke()
                    committedOnDown = true
                    dispatchKeySoundFeedback(hit.rawKey, isModifier = isModifierKey(hit.rawKey) || hit.rawKey == "GLOBE")
                    handleKeyPress(hit.rawKey)
                    if (hit.longPressOutput != null) {
                        handler.postDelayed(longPressRunnable, LONG_PRESS_DELAY_MS)
                    }
                } else if (hit.rawKey == "SPACE") {
                    backspaceTapDetector.onNonBackspaceKey()
                    onNonBackspaceKeyDown?.invoke()
                    handler.postDelayed(longPressRunnable, SPACE_CURSOR_HOLD_MS)
                } else if (hit.rawKey == "SHIFT" || hit.rawKey == "," || hit.rawKey == "،") {
                    backspaceTapDetector.onNonBackspaceKey()
                    onNonBackspaceKeyDown?.invoke()
                    handler.postDelayed(longPressRunnable, LONG_PRESS_DELAY_MS)
                } else {
                    backspaceTapDetector.onNonBackspaceKey()
                    onNonBackspaceKeyDown?.invoke()
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (isSpaceCursorMode || isSpaceDragging) {
                    val upIdx = event.actionIndex
                    val upId = event.getPointerId(upIdx)
                    if (upId == spaceCursorPointerId) {
                        val finalX = event.getX(upIdx)
                        lastTouchX = finalX
                        parent?.requestDisallowInterceptTouchEvent(false)
                        handler.removeCallbacks(longPressRunnable)
                        handler.removeCallbacks(spaceEdgePanRunnable)
                        isSpaceEdgeAutoPanScheduled = false
                        releaseCurrentGlow(nowMs)
                        pressedKeyBox = null
                        committedOnDown = false
                        longPressTriggered = false
                        isSpaceDragging = false
                        isSpaceCursorMode = false
                        spaceCursorPointerId = MotionEvent.INVALID_POINTER_ID
                        setSpaceCursorActive(false)
                        onSpaceCursorSessionChanged?.invoke(false, finalX, width.toFloat().coerceAtLeast(1f), density)
                        onSpaceCursorDragChanged?.invoke(false, 0f)
                        postInvalidateOnAnimation()
                    }
                    return true
                }
                return super.onTouchEvent(event)
            }

            MotionEvent.ACTION_MOVE -> {
                val active = pressedKeyBox
                if (active?.rawKey == "SPACE") {
                    val ptrIdx = if (spaceCursorPointerId != MotionEvent.INVALID_POINTER_ID) {
                        event.findPointerIndex(spaceCursorPointerId)
                    } else {
                        0
                    }
                    if (ptrIdx < 0) return true
                    val px = event.getX(ptrIdx)
                    val py = event.getY(ptrIdx)
                    val dx = px - lastTouchX
                    lastTouchX = px
                    val viewW = width.toFloat().coerceAtLeast(1f)
                    val totalMoveX = abs(px - touchDownX)
                    val totalMoveY = abs(py - touchDownY)

                    // Only enter cursor mode via swipe if clearly horizontal (> 20dp) to prevent conflicts with fast space typing
                    if (!isSpaceCursorMode && !isSpaceDragging &&
                        totalMoveX > 20f * density && totalMoveX > totalMoveY * 1.35f
                    ) {
                        handler.removeCallbacks(longPressRunnable)
                        longPressTriggered = true
                        isSpaceCursorMode = true
                        isSpaceDragging = true
                        spaceDragAccum = 0f
                        spaceCursorStartX = px
                        setSpaceCursorActive(true)
                        onSpaceCursorSessionChanged?.invoke(true, spaceCursorStartX, viewW, density)
                        onSpaceCursorDragChanged?.invoke(true, 0f)
                        if (settings.hapticEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        invalidate()
                    }

                    if (isSpaceCursorMode || isSpaceDragging) {
                        if (onSpaceCursorDragPosition != null) {
                            onSpaceCursorDragPosition?.invoke(px, viewW, density, nowMs)
                            val edgeZonePx = 14f * density
                            val inEdgeZone = px <= edgeZonePx || px >= viewW - edgeZonePx
                            if (inEdgeZone && !isSpaceEdgeAutoPanScheduled) {
                                isSpaceEdgeAutoPanScheduled = true
                                handler.postDelayed(spaceEdgePanRunnable, 16L)
                            } else if (!inEdgeZone && isSpaceEdgeAutoPanScheduled) {
                                isSpaceEdgeAutoPanScheduled = false
                                handler.removeCallbacks(spaceEdgePanRunnable)
                            }
                        } else {
                            spaceDragAccum += dx
                            val stepThreshold = 9f * density
                            if (abs(spaceDragAccum) >= stepThreshold) {
                                val steps = (spaceDragAccum / stepThreshold).toInt()
                                if (steps != 0) {
                                    onCursorMove?.invoke(steps)
                                    spaceDragAccum -= steps * stepThreshold
                                }
                            }
                        }
                        onSpaceCursorDragChanged?.invoke(true, px - spaceCursorStartX)
                    }
                    return true
                }

                val movedDist = hypot(x - touchDownX, y - touchDownY)
                if (movedDist > 18f * density && !longPressTriggered) {
                    isGliding = true
                    isDeleting = false
                    handler.removeCallbacks(deleteRunnable)
                    handler.removeCallbacks(longPressRunnable)

                    val hue = ((x / width.coerceAtLeast(1).toFloat()) * 320f + (nowMs % 3600L) * 0.1f) % 360f
                    val trailColor = RgbLightingEngine.hsvToColor(hue, 0.96f, 1.0f).toArgb()
                    appendTrailPointAsync(x, y, nowMs, trailColor)

                    val hovered = findKeyAt(x, y)
                    if (hovered != null && hovered.id != pressedKeyBox?.id) {
                        releaseCurrentGlow(nowMs)
                        pressedKeyBox = hovered
                        activateKeyGlow(hovered, nowMs)
                    }
                    postInvalidateOnAnimation()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                handler.removeCallbacks(deleteRunnable)
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(spaceEdgePanRunnable)
                isSpaceEdgeAutoPanScheduled = false
                isDeleting = false
                val ptrIdx = if (spaceCursorPointerId != MotionEvent.INVALID_POINTER_ID) {
                    event.findPointerIndex(spaceCursorPointerId)
                } else {
                    -1
                }
                val finalX = if (ptrIdx >= 0) event.getX(ptrIdx) else x
                val released = pressedKeyBox
                releaseCurrentGlow(nowMs)
                pressedKeyBox = null

                if (!committedOnDown && released != null && released.rawKey != "DEL") {
                    if (longPressTriggered && released.rawKey == "SHIFT") {
                        // Already locked Caps Lock on long-press
                    } else if (longPressTriggered && released.longPressOutput != null) {
                        dispatchKeySoundFeedback(released.longPressOutput, isModifier = false)
                        onKeyAction?.invoke(released.longPressOutput)
                    } else if (released.rawKey == "SPACE" && (isSpaceDragging || isSpaceCursorMode)) {
                        // Cursor hold/swipe mode — do not commit a space on release
                    } else if (!isGliding) {
                        dispatchKeySoundFeedback(released.rawKey, isModifier = isModifierKey(released.rawKey) || released.rawKey == "GLOBE")
                        handleKeyPress(released.rawKey)
                    }
                }
                committedOnDown = false
                longPressTriggered = false
                val wasSpaceCursor = isSpaceCursorMode || isSpaceDragging
                isSpaceDragging = false
                isSpaceCursorMode = false
                spaceCursorPointerId = MotionEvent.INVALID_POINTER_ID
                setSpaceCursorActive(false)
                if (wasSpaceCursor) {
                    onSpaceCursorSessionChanged?.invoke(false, finalX, width.toFloat().coerceAtLeast(1f), density)
                    onSpaceCursorDragChanged?.invoke(false, 0f)
                }
                isGliding = false
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                handler.removeCallbacks(deleteRunnable)
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(spaceEdgePanRunnable)
                isSpaceEdgeAutoPanScheduled = false
                isDeleting = false
                committedOnDown = false
                longPressTriggered = false
                releaseCurrentGlow(nowMs)
                specialTouchRenderer.onCancelAll(nowMs)
                pressedKeyBox = null
                val wasSpaceCursor = isSpaceCursorMode || isSpaceDragging
                isSpaceDragging = false
                isSpaceCursorMode = false
                spaceCursorPointerId = MotionEvent.INVALID_POINTER_ID
                setSpaceCursorActive(false)
                if (wasSpaceCursor) {
                    onSpaceCursorSessionChanged?.invoke(false, lastTouchX, width.toFloat().coerceAtLeast(1f), density)
                    onSpaceCursorDragChanged?.invoke(false, 0f)
                }
                isGliding = false
                postInvalidateOnAnimation()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun activateKeyGlow(box: KeyBox, nowMs: Long) {
        if (touchResponseBlocked) return
        val activeTouchMode = settings.touchEffect
        val allowTouchFx = vipVisualsEnabled && activeTouchMode != TouchTypingEffect.NONE
        if (allowTouchFx && activeTouchMode.isSpecialEffect) {
            val specialRadius = maxOf(7f * density, settings.keyCornerRadiusDp * density).coerceIn(7f * density, 10f * density)
            specialTouchRenderer.onKeyDown(
                keyId = box.id,
                left = box.rect.left,
                top = box.rect.top,
                right = box.rect.right,
                bottom = box.rect.bottom,
                cornerRadius = specialRadius,
                rowIndex = box.rowIndex,
                colIndex = box.colIndex,
                nowMs = nowMs,
                touchX = touchDownX.takeIf { it > 0f } ?: box.rect.centerX(),
                touchY = touchDownY.takeIf { it > 0f } ?: box.rect.centerY()
            )
        }
        val showPopup = !isModifierKey(box.rawKey) && box.rawKey != "SPACE" && box.rawKey != "GLOBE"
        val newGlow = ActiveKeyGlow(
            keyId = box.id,
            displayLabel = box.displayLabel,
            rect = RectF(box.rect),
            neonColor = box.neonColor,
            rowIndex = box.rowIndex,
            colIndex = box.colIndex,
            pressedAtMs = nowMs,
            releasedAtMs = null,
            showPopup = showPopup
        )
        val cx = box.rect.centerX()
        val cy = box.rect.centerY()
        val fxPrimary = androidx.compose.ui.graphics.Color(activeTouchMode.primaryHex).toArgb()
        val fxSecondary = androidx.compose.ui.graphics.Color(activeTouchMode.secondaryHex).toArgb()

        particleScope.launch {
            synchronized(particleStateLock) {
                for (i in activeGlows.lastIndex downTo 0) {
                    if (activeGlows[i].keyId == box.id) {
                        activeGlows.removeAt(i)
                    }
                }
                if ((vipVisualsEnabled || showPopup) &&
                    (!activeTouchMode.isSpecialEffect ||
                        com.example.model.SpecialEffectsCatalog.specFor(activeTouchMode).deformMode != com.example.model.KeyDeformMode.SOFT_SPRING)
                ) {
                    activeGlows.add(newGlow)
                }

                if (allowTouchFx) {
                    when (activeTouchMode.visualStyle) {
                        TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
                        TouchEffectVisualStyle.GRAVITY_IMPLOSION -> {
                            val ringCol = if (activeTouchMode == TouchTypingEffect.TOUCH_SHOCKWAVE_RING) box.neonColor else fxPrimary
                            shockwaves.add(ShockwaveRing(cx, cy, nowMs, ringCol))
                        }
                        TouchEffectVisualStyle.RISING_EMBER -> {
                            for (e in 0 until 6) {
                                val angle = (-Math.PI * 0.15) - (Math.PI * 0.70) * (e / 5.0)
                                val speed = 42f + (e % 3) * 26f
                                val col = if (e % 2 == 0) fxSecondary else fxPrimary
                                embers.add(
                                    EmberSpark(
                                        x = cx + ((e - 2.5f) * 4.5f * density),
                                        y = box.rect.top + 4f * density,
                                        vx = (cos(angle) * speed * 0.55).toFloat(),
                                        vy = (sin(angle) * speed * 1.45).toFloat(),
                                        sizePx = (2.4f + (e % 3) * 1.1f) * density,
                                        createdAtMs = nowMs,
                                        color = col
                                    )
                                )
                            }
                        }
                        TouchEffectVisualStyle.COMET_STREAK -> {
                            val cometCol = if (activeTouchMode == TouchTypingEffect.TOUCH_COMET_TRAIL) box.neonColor else fxPrimary
                            cometPoints.add(CometKeyPoint(cx, cy, nowMs, cometCol))
                            while (cometPoints.size > 4) {
                                cometPoints.removeAt(0)
                            }
                        }
                        else -> Unit
                    }
                }

                pruneAndCapLocked(nowMs)
                publishParticleSnapshotLocked()
            }
            postInvalidateOnAnimation()
        }
    }

    private fun appendTrailPointAsync(x: Float, y: Float, nowMs: Long, color: Int) {
        if (touchResponseBlocked || !vipVisualsEnabled) return
        particleScope.launch {
            synchronized(particleStateLock) {
                trailPoints.add(TrailPoint(x, y, nowMs, color))
                pruneAndCapLocked(nowMs)
                publishParticleSnapshotLocked()
            }
        }
    }

    private fun updateGlowLabelAsync(keyId: String, altLabel: String) {
        particleScope.launch {
            synchronized(particleStateLock) {
                for (i in activeGlows.lastIndex downTo 0) {
                    if (activeGlows[i].keyId == keyId) {
                        activeGlows[i].displayLabel = altLabel
                        break
                    }
                }
                publishParticleSnapshotLocked()
            }
            postInvalidateOnAnimation()
        }
    }

    private fun scheduleParticlePrune(nowMs: Long) {
        lastParticlePruneMs = nowMs
        specialTouchRenderer.pruneExpired(settings.touchEffect, nowMs)
        particleScope.launch {
            val changed: Boolean
            synchronized(particleStateLock) {
                changed = pruneAndCapLocked(nowMs)
                if (changed) {
                    publishParticleSnapshotLocked()
                }
            }
            if (changed) {
                postInvalidateOnAnimation()
            }
        }
    }

    private fun clearTrailPointsAsync() {
        particleScope.launch {
            synchronized(particleStateLock) {
                trailPoints.clear()
                cometPoints.clear()
                publishParticleSnapshotLocked()
            }
        }
    }

    private fun clearAllParticlesAsync() {
        specialTouchRenderer.clearAll()
        particleScope.launch {
            synchronized(particleStateLock) {
                activeGlows.clear()
                trailPoints.clear()
                shockwaves.clear()
                embers.clear()
                cometPoints.clear()
                publishParticleSnapshotLocked()
            }
        }
    }

    private fun pruneAndCapLocked(nowMs: Long): Boolean {
        var mutated = false
        for (i in activeGlows.lastIndex downTo 0) {
            val rel = activeGlows[i].releasedAtMs
            if (rel != null && (nowMs - rel) > SPARK_FADE_MS) {
                activeGlows.removeAt(i)
                mutated = true
            }
        }
        for (i in trailPoints.lastIndex downTo 0) {
            if (nowMs - trailPoints[i].timeMs > TRAIL_LIFETIME_MS) {
                trailPoints.removeAt(i)
                mutated = true
            }
        }
        for (i in shockwaves.lastIndex downTo 0) {
            if (nowMs - shockwaves[i].createdAtMs > SHOCKWAVE_LIFETIME_MS) {
                shockwaves.removeAt(i)
                mutated = true
            }
        }
        for (i in embers.lastIndex downTo 0) {
            if (nowMs - embers[i].createdAtMs > EMBER_LIFETIME_MS) {
                embers.removeAt(i)
                mutated = true
            }
        }
        for (i in cometPoints.lastIndex downTo 0) {
            if (nowMs - cometPoints[i].createdAtMs > COMET_LIFETIME_MS) {
                cometPoints.removeAt(i)
                mutated = true
            }
        }
        while (activeGlows.size > MAX_ACTIVE_GLOWS) {
            activeGlows.removeAt(0)
            mutated = true
        }
        while (trailPoints.size > MAX_TRAIL_POINTS) {
            trailPoints.removeAt(0)
            mutated = true
        }
        while (shockwaves.size > 6) {
            shockwaves.removeAt(0)
            mutated = true
        }
        while (embers.size > 24) {
            embers.removeAt(0)
            mutated = true
        }
        while (cometPoints.size > 4) {
            cometPoints.removeAt(0)
            mutated = true
        }
        return mutated
    }

    private fun publishParticleSnapshotLocked() {
        particleSnapshotRef.set(
            ParticleSnapshot(
                glows = ArrayList(activeGlows),
                trails = ArrayList(trailPoints),
                shockwaves = ArrayList(shockwaves),
                embers = ArrayList(embers),
                cometPoints = ArrayList(cometPoints)
            )
        )
    }

    private fun releaseCurrentGlow(nowMs: Long) {
        if (touchResponseBlocked) return
        val activeId = pressedKeyBox?.id ?: return
        specialTouchRenderer.onKeyRelease(activeId, nowMs)
        val allowFade = vipVisualsEnabled
        particleScope.launch {
            synchronized(particleStateLock) {
                if (!allowFade) {
                    activeGlows.removeAll { it.keyId == activeId }
                } else {
                    for (i in activeGlows.indices) {
                        val glow = activeGlows[i]
                        if (glow.keyId == activeId && glow.releasedAtMs == null) {
                            glow.releasedAtMs = nowMs
                        }
                    }
                }
                publishParticleSnapshotLocked()
            }
            postInvalidateOnAnimation()
        }
    }

    private fun findKeyAt(x: Float, y: Float): KeyBox? {
        keyBoxes.firstOrNull { it.rect.contains(x, y) }?.let { return it }
        return keyBoxes.minByOrNull { kb ->
            val dx = when {
                x < kb.rect.left -> kb.rect.left - x
                x > kb.rect.right -> x - kb.rect.right
                else -> 0f
            }
            val dy = when {
                y < kb.rect.top -> kb.rect.top - y
                y > kb.rect.bottom -> y - kb.rect.bottom
                else -> 0f
            }
            dx * dx + dy * dy
        }
    }

    private fun handleEmojiTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                when {
                    emojiBackRect.contains(event.x, event.y) -> {
                        if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        dispatchKeySoundFeedback("ABC", isModifier = true)
                        toggleEmojiMode()
                    }
                    emojiDelRect.contains(event.x, event.y) -> {
                        val nowDelMs = SystemClock.uptimeMillis()
                        if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onDeleteKeyFeedback?.invoke()
                        val isQuickDoubleTap = backspaceTapDetector.onBackspaceDown(nowDelMs)
                        onKeyAction?.invoke("DEL")
                        isDeleting = true
                        deleteHoldStartMs = nowDelMs
                        handler.removeCallbacks(deleteRunnable)
                        handler.postDelayed(deleteRunnable, DELETE_INITIAL_DELAY_MS)
                        if (isQuickDoubleTap) {
                            onBackspaceQuickDoubleTap?.invoke()
                        }
                    }
                    else -> {
                        val hit = emojiBoxes.find { it.rect.contains(event.x, event.y) }
                        if (hit != null) {
                            backspaceTapDetector.onNonBackspaceKey()
                            onNonBackspaceKeyDown?.invoke()
                            pressedEmoji = hit.emoji
                            if (settings.hapticEnabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            dispatchKeySoundFeedback(hit.emoji, isModifier = false)
                            onKeyAction?.invoke(hit.emoji)
                            invalidate()
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                pressedEmoji = null
                isDeleting = false
                handler.removeCallbacks(deleteRunnable)
                invalidate()
                return true
            }
        }
        return true
    }

    private fun dispatchKeySoundFeedback(rawKey: String?, isModifier: Boolean) {
        val soundType = SoundEventFilter.classifyEvent(
            rawKey = rawKey,
            isModifier = isModifier
        )
        if (soundType == KeySoundType.DELETE) {
            onDeleteKeyFeedback?.invoke()
            return
        }
        val typedCallback = onKeySoundFeedback
        if (typedCallback != null) {
            typedCallback.invoke(soundType, rawKey)
        } else {
            onKeyFeedback?.invoke(isModifier)
        }
    }

    private fun handleKeyPress(key: String) {
        when {
            key == "SHIFT" -> {
                val now = SystemClock.uptimeMillis()
                shiftMode = when (shiftMode) {
                    ShiftMode.OFF -> {
                        lastShiftTapMs = now
                        ShiftMode.ONCE
                    }
                    ShiftMode.ONCE -> {
                        if (now - lastShiftTapMs <= DOUBLE_TAP_SHIFT_MS) {
                            lastShiftTapMs = 0L
                            ShiftMode.CAPS_LOCK
                        } else {
                            lastShiftTapMs = 0L
                            ShiftMode.OFF
                        }
                    }
                    ShiftMode.CAPS_LOCK -> {
                        lastShiftTapMs = 0L
                        ShiftMode.OFF
                    }
                }
                if (shiftMode != ShiftMode.OFF) isKarBarActive = false
                rebuildKeyBoxes()
            }
            key == CalculatorKeypadLayout.KEY_TO_NUMPAD -> {
                setNumberPadMode(true)
            }
            key == CalculatorKeypadLayout.KEY_TO_ALPHA -> {
                val changed = isNumberPad
                val symChanged = isSymbols
                isNumberPad = false
                isSymbols = false
                isKarBarActive = false
                rebuildKeyBoxes()
                if (changed) onNumberPadChanged?.invoke(false)
                if (symChanged) onSymbolsModeChanged?.invoke(false)
            }
            key == CalculatorKeypadLayout.KEY_TO_SYMBOLS -> {
                val changed = isNumberPad
                val symChanged = !isSymbols
                isNumberPad = false
                isSymbols = true
                isKarBarActive = false
                rebuildKeyBoxes()
                if (changed) onNumberPadChanged?.invoke(false)
                if (symChanged) onSymbolsModeChanged?.invoke(true)
            }
            key == CalculatorKeypadLayout.KEY_LEGACY_NUM_SPACE -> {
                onKeyAction?.invoke(" ")
            }
            isSymbolSwitchKey(key) -> {
                val changed = isNumberPad
                val symChanged = !isSymbols
                isNumberPad = false
                isSymbols = true
                isKarBarActive = false
                rebuildKeyBoxes()
                if (changed) onNumberPadChanged?.invoke(false)
                if (symChanged) onSymbolsModeChanged?.invoke(true)
            }
            key == "ABC" || key == "=\\<" -> {
                val changed = isNumberPad
                val symChanged = isSymbols
                isNumberPad = false
                isSymbols = false
                isKarBarActive = false
                rebuildKeyBoxes()
                if (changed) onNumberPadChanged?.invoke(false)
                if (symChanged) onSymbolsModeChanged?.invoke(false)
            }
            key == "GLOBE" -> {
                isKarBarActive = false
                if (onLanguageToggleRequested != null) {
                    onLanguageToggleRequested?.invoke()
                } else {
                    cycleDownloadedLanguage()
                }
            }
            key == "SPACE" -> {
                if (isKarBarActive) {
                    isKarBarActive = false
                    rebuildKeyBoxes()
                }
                onKeyAction?.invoke(" ")
            }
            key == "DEL" || key == "ENTER" -> {
                if (isKarBarActive) {
                    isKarBarActive = false
                    rebuildKeyBoxes()
                }
                onKeyAction?.invoke(key)
            }
            else -> {
                val dyn = activeDynamicLayout
                val out = if (dyn == null && !isSymbols && !isNumberPad && !isShifted) key.lowercase() else key
                onKeyAction?.invoke(out)

                var needsRebuild = false
                // Only single-shot Shift (ONCE) resets to lowercase; CAPS_LOCK stays locked ON!
                if (shiftMode == ShiftMode.ONCE) {
                    shiftMode = ShiftMode.OFF
                    needsRebuild = true
                }

                // Dynamic Kar / Matra vowel-bar state transitions for Indic alphabetical layouts
                if (dyn != null && dyn.karBar.isNotEmpty() && !isSymbols) {
                    val nextKarState = when {
                        out == "্" || out == "्" -> false // Hasanta/Virama readies next consonant for conjunct
                        dyn.isConsonant(out) -> true      // Consonant triggers dynamic Kar vowel-bar on Row 0!
                        else -> false                     // Selecting a Kar/vowel/punctuation restores vowel row
                    }
                    if (nextKarState != isKarBarActive) {
                        isKarBarActive = nextKarState
                        needsRebuild = true
                    }
                }

                if (needsRebuild) {
                    rebuildKeyBoxes()
                }
            }
        }
    }

    private fun blendColor(from: Int, to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * t).toInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * t).toInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t).toInt()
        return Color.rgb(r, g, b)
    }

    companion object {
        @Volatile
        private var cachedBengaliTypeface: Typeface? = null

        private const val SPARK_FADE_MS = 520L
        private const val TRAIL_LIFETIME_MS = 420L
        private const val SHOCKWAVE_LIFETIME_MS = 560L
        private const val EMBER_LIFETIME_MS = 760L
        private const val COMET_LIFETIME_MS = 820L
        private const val LONG_PRESS_DELAY_MS = 350L
        private const val SPACE_CURSOR_HOLD_MS = 240L
        private const val DOUBLE_TAP_SHIFT_MS = 380L
        private const val IDLE_PAUSE_MS = 1500L
        private const val MAX_ACTIVE_GLOWS = 10
        private const val MAX_TRAIL_POINTS = 15
        private const val DELETE_INITIAL_DELAY_MS = 300L
        private const val DELETE_CHAR_REPEAT_INTERVAL_MS = 40L
        private const val DELETE_WORD_ACCEL_MS = 1200L
        private const val DELETE_WORD_REPEAT_INTERVAL_MS = 85L
    }
}
