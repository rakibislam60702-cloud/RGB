package com.example.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import com.example.keyboard.CursorTextLayout
import kotlin.math.abs
import kotlin.math.exp

/**
 * [CursorTextLayout] backed by a real Android [Layout] ([StaticLayout]) so cursor movement
 * uses exact HarfBuzz/Minikin glyph metrics and hit-testing across English, Bengali, Hindi,
 * mixed-language text, spaces, punctuation, and emojis.
 */
class AndroidCursorTextLayout(
    private val text: String,
    private val layout: Layout
) : CursorTextLayout {

    override val textLength: Int = text.length

    override val maxHorizontalPx: Float = if (text.isEmpty() || layout.lineCount <= 0) {
        0f
    } else {
        maxOf(
            layout.getLineWidth(0),
            layout.getPrimaryHorizontal(text.length)
        ).coerceAtLeast(0f)
    }

    override fun getCursorHorizontalPx(offset: Int): Float {
        if (text.isEmpty() || layout.lineCount <= 0) return 0f
        val safe = offset.coerceIn(0, text.length)
        return layout.getPrimaryHorizontal(safe).coerceIn(0f, maxHorizontalPx)
    }

    override fun getOffsetForHorizontalPx(horizontalPx: Float): Int {
        if (text.isEmpty() || layout.lineCount <= 0) return 0
        val clampedX = horizontalPx.coerceIn(0f, maxHorizontalPx)
        return layout.getOffsetForHorizontal(0, clampedX).coerceIn(0, text.length)
    }
}

/**
 * Native IME implementation of the sliding "Zoom View" spacebar cursor loupe.
 * Uses a single-pass [StaticLayout] so Bengali/Hindi ligatures, emojis, and variable-width
 * characters remain aligned sub-pixel for pixel with [AndroidCursorTextLayout] hit-testing.
 */
class SpacebarZoomLoupeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    init {
        isClickable = false
        isFocusable = false
    }

    private val density = resources.displayMetrics.density
    private val fontScale = resources.configuration.fontScale

    private fun spToPx(sp: Float): Float = sp * density * fontScale

    private val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0E131D")
        style = Paint.Style.FILL
    }
    private val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val trackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0A0D12")
        style = Paint.Style.FILL
    }
    private val trackBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#26FFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val loupeIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        textSize = spToPx(11.5f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val counterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = spToPx(10.5f)
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val zoomMeasurePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFFFF")
        textSize = spToPx(19f * 1.32f)
        letterSpacing = 0.02f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = spToPx(19f * 1.32f)
        letterSpacing = 0.02f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val cursorBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7AA2F7")
        style = Paint.Style.FILL
    }

    private val cardRect = RectF()
    private val trackRect = RectF()
    private val trackClipPath = Path()
    private val cursorRect = RectF()
    private val fastOutSlowIn = PathInterpolator(0.4f, 0f, 0.2f, 1f)

    private var normalizedText: String = ""
    private var cachedZoomLayout: StaticLayout? = null
    private var clampedCursor: Int = 0
    private var emptyPlaceholder: String = "Hold spacebar to move cursor"

    private var currentPanX: Float = 0f
    private var targetPanX: Float = 0f
    private var hasPanInitialized: Boolean = false
    private var lastFrameTimeNs: Long = 0L

    fun createLayoutAdapter(fullText: String): CursorTextLayout {
        val clean = fullText.replace('\n', ' ').replace('\r', ' ')
        val layout = ensureZoomLayout(clean)
        return AndroidCursorTextLayout(clean, layout)
    }

    private fun ensureZoomLayout(cleanText: String): StaticLayout {
        val existing = cachedZoomLayout
        if (existing != null && cleanText == normalizedText) {
            return existing
        }
        val built = buildSingleLineLayout(cleanText)
        if (cleanText == normalizedText) {
            cachedZoomLayout = built
        }
        return built
    }

    private fun buildSingleLineLayout(cleanText: String): StaticLayout {
        return StaticLayout.Builder
            .obtain(cleanText, 0, cleanText.length, zoomMeasurePaint, LAYOUT_UNBOUNDED_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxSuggestedWidth = (360f * density).toInt()
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val desiredWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> minOf(widthSize, maxSuggestedWidth)
            else -> maxSuggestedWidth
        }
        // 8dp top + ~16dp header + 6dp spacer + 58dp track + 8dp bottom = 96dp
        val desiredHeight = (96f * density).toInt()
        setMeasuredDimension(desiredWidth, desiredHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val halfStroke = cardBorderPaint.strokeWidth * 0.5f
        cardRect.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke)
        cardBorderPaint.shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            0f,
            intArrayOf(
                Color.argb((255 * 0.45f).toInt(), 0x38, 0xBD, 0xF8),
                Color.argb((255 * 0.45f).toInt(), 0xA8, 0x55, 0xF7),
                Color.argb((255 * 0.55f).toInt(), 0xFF, 0x7A, 0x2F)
            ),
            null,
            Shader.TileMode.CLAMP
        )

        val padH = 10f * density
        val trackHeight = 58f * density
        val trackBottom = h - 8f * density
        val trackTop = trackBottom - trackHeight
        trackRect.set(padH, trackTop, w - padH, trackBottom)

        trackClipPath.reset()
        val trackCorner = 12f * density
        trackClipPath.addRoundRect(trackRect, trackCorner, trackCorner, Path.Direction.CW)

        recomputeTargetPan(snapImmediately = true)
    }

    fun updateCursorState(
        fullText: String,
        cursorPos: Int,
        emptyFallback: String = "Hold spacebar to move cursor"
    ) {
        val clean = fullText.replace('\n', ' ').replace('\r', ' ')
        val clamped = cursorPos.coerceIn(0, clean.length)
        val textChanged = clean != normalizedText
        val changed = textChanged || clamped != clampedCursor || emptyFallback != emptyPlaceholder
        if (textChanged || cachedZoomLayout == null) {
            normalizedText = clean
            cachedZoomLayout = buildSingleLineLayout(clean)
        }
        clampedCursor = clamped
        emptyPlaceholder = emptyFallback
        if (changed) {
            recomputeTargetPan(snapImmediately = !hasPanInitialized)
            invalidate()
        }
    }

    fun showWithSlideFromRight() {
        hasPanInitialized = false
        lastFrameTimeNs = 0L
        recomputeTargetPan(snapImmediately = true)
        animate().cancel()
        translationX = 150f
        alpha = 0f
        visibility = VISIBLE
        animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(300L)
            .setInterpolator(fastOutSlowIn)
            .start()
    }

    fun hideWithSlideToLeft(onHidden: () -> Unit) {
        animate().cancel()
        lastFrameTimeNs = 0L
        animate()
            .translationX(-150f)
            .alpha(0f)
            .setDuration(260L)
            .setInterpolator(fastOutSlowIn)
            .withEndAction { onHidden() }
            .start()
    }

    fun hideImmediately() {
        animate().cancel()
        visibility = GONE
        alpha = 1f
        translationX = 0f
        hasPanInitialized = false
        lastFrameTimeNs = 0L
    }

    private fun recomputeTargetPan(snapImmediately: Boolean) {
        if (trackRect.width() <= 0f) return
        val layout = cachedZoomLayout
        val beforeWidth = if (normalizedText.isEmpty() || layout == null || layout.lineCount <= 0) {
            0f
        } else {
            layout.getPrimaryHorizontal(clampedCursor.coerceIn(0, normalizedText.length))
        }
        targetPanX = trackRect.centerX() - beforeWidth
        if (snapImmediately || !hasPanInitialized) {
            currentPanX = targetPanX
            hasPanInitialized = true
            lastFrameTimeNs = 0L
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val cardCorner = 16f * density
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardFillPaint)
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardBorderPaint)

        // Header row: sharp loupe icon (16dp) + "Zoom View" + "cursor / length"
        val headerCenterY = 17f * density
        val iconSize = 16f * density
        val iconLeft = 10f * density
        val iconTop = headerCenterY - iconSize * 0.5f
        val lensRadius = iconSize * 0.30f
        val lensCenterX = iconLeft + iconSize * 0.42f
        val lensCenterY = iconTop + iconSize * 0.42f

        loupeIconPaint.strokeWidth = 1.8f * density
        canvas.drawCircle(lensCenterX, lensCenterY, lensRadius, loupeIconPaint)
        loupeIconPaint.strokeWidth = 2f * density
        canvas.drawLine(
            lensCenterX + lensRadius * 0.72f,
            lensCenterY + lensRadius * 0.72f,
            iconLeft + iconSize * 0.86f,
            iconTop + iconSize * 0.86f,
            loupeIconPaint
        )

        val titleFm = headerTitlePaint.fontMetrics
        val headerBaseline = headerCenterY - (titleFm.ascent + titleFm.descent) * 0.5f
        canvas.drawText("Zoom View", iconLeft + iconSize + 6f * density, headerBaseline, headerTitlePaint)

        val counterLabel = "$clampedCursor / ${normalizedText.length}"
        canvas.drawText(counterLabel, width - 10f * density, headerBaseline, counterPaint)

        // Inner dark read-only track
        val trackCorner = 12f * density
        canvas.drawRoundRect(trackRect, trackCorner, trackCorner, trackFillPaint)

        val nowNs = System.nanoTime()
        val dtSec = if (lastFrameTimeNs == 0L) {
            0.016f
        } else {
            ((nowNs - lastFrameTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        }
        val diff = targetPanX - currentPanX
        if (abs(diff) > 0.35f) {
            lastFrameTimeNs = nowNs
            val lerpAlpha = (1f - exp(-24f * dtSec)).coerceIn(0.16f, 1f)
            currentPanX += diff * lerpAlpha
            postInvalidateOnAnimation()
        } else {
            currentPanX = targetPanX
            lastFrameTimeNs = 0L
        }

        val saveCount = canvas.save()
        canvas.clipPath(trackClipPath)

        val centerX = trackRect.centerX()
        val zoomFm = zoomMeasurePaint.fontMetrics
        val textBaseline = trackRect.centerY() - (zoomFm.ascent + zoomFm.descent) * 0.5f
        val layout = cachedZoomLayout
        if (normalizedText.isEmpty() || layout == null || layout.lineCount <= 0) {
            canvas.drawText(emptyPlaceholder, centerX, textBaseline, placeholderPaint)
        } else {
            val layoutTopY = textBaseline - layout.getLineBaseline(0).toFloat()

            // Left of cursor (#FFFFFF) — clipped without splitting ligatures
            val leftSave = canvas.save()
            canvas.clipRect(trackRect.left, trackRect.top, centerX, trackRect.bottom)
            canvas.translate(currentPanX, layoutTopY)
            zoomMeasurePaint.color = Color.WHITE
            layout.draw(canvas)
            canvas.restoreToCount(leftSave)

            // Right of cursor (#E2E8F0) — clipped without splitting ligatures
            val rightSave = canvas.save()
            canvas.clipRect(centerX, trackRect.top, trackRect.right, trackRect.bottom)
            canvas.translate(currentPanX, layoutTopY)
            zoomMeasurePaint.color = COLOR_AFTER_CURSOR
            layout.draw(canvas)
            canvas.restoreToCount(rightSave)
        }

        // Centered 3dp #7AA2F7 cursor bar spanning 16%..84% of track height
        val cursorW = 3f * density
        val cursorTop = trackRect.top + trackRect.height() * 0.16f
        val cursorBottom = trackRect.top + trackRect.height() * 0.84f
        cursorRect.set(
            centerX - cursorW * 0.5f,
            cursorTop,
            centerX + cursorW * 0.5f,
            cursorBottom
        )
        canvas.drawRoundRect(cursorRect, 1.5f * density, 1.5f * density, cursorBarPaint)

        canvas.restoreToCount(saveCount)
        canvas.drawRoundRect(trackRect, trackCorner, trackCorner, trackBorderPaint)
    }

    companion object {
        private const val LAYOUT_UNBOUNDED_WIDTH = 1_000_000
        private val COLOR_AFTER_CURSOR = Color.parseColor("#E2E8F0")
    }
}
