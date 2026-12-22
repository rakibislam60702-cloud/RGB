package com.example.ui.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils

/**
 * Pure-JVM deterministic rotation state for the 4-corner popup launcher icon.
 * Guarantees:
 * - Normal / collapsed state is strictly static at 0 degrees.
 * - Expanded / active state rotates smoothly and continuously [0f..360f).
 * - Closing resets immediately to 0 degrees with zero lingering angle.
 */
class CornerLauncherRotationState {
    var isRotating: Boolean = false
        private set

    var rotationDegrees: Float = 0f
        private set

    fun setActiveRotation(degrees: Float): Boolean {
        val wrapped = ((degrees % 360f) + 360f) % 360f
        if (isRotating && rotationDegrees == wrapped) return false
        isRotating = true
        rotationDegrees = wrapped
        return true
    }

    fun resetToStatic(): Boolean {
        if (!isRotating && rotationDegrees == 0f) return false
        isRotating = false
        rotationDegrees = 0f
        return true
    }

    companion object {
        const val FULL_ROTATION_DURATION_MS = 2600L
    }
}

/**
 * Stationary rounded-square background for the left Popup Launcher button matching the
 * reference palette: obsidian dark black base, luminous top-left cyan glow, rich bottom-right
 * deep electric blue glow, and a subtle premium cyan-blue outer rim.
 *
 * This drawable never rotates; only [CornerLauncherIconDrawable]'s 4 white corner segments rotate.
 */
class CornerLauncherBgDrawable(
    private val cornerRadiusPx: Float,
    density: Float
) : Drawable() {

    private val rect = RectF()
    private val borderRect = RectF()
    private val borderStrokePx = (1.15f * density).coerceAtLeast(1f)

    private var lastW = -1f
    private var lastH = -1f
    private var glowProgress: Float = 0f

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#02060D")
    }
    private val cyanGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val blueGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderStrokePx
    }

    fun setGlowProgress(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        if (kotlin.math.abs(glowProgress - clamped) < 0.005f) return
        glowProgress = clamped
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return

        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        val inset = borderStrokePx * 0.5f
        borderRect.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)

        if (w != lastW || h != lastH) {
            lastW = w
            lastH = h
            val maxDim = maxOf(w, h)
            cyanGlowPaint.shader = RadialGradient(
                rect.left + w * 0.03f,
                rect.top + h * 0.03f,
                maxDim * 0.92f,
                intArrayOf(
                    Color.parseColor("#FF00BDD6"),
                    Color.parseColor("#CC0083A3"),
                    Color.parseColor("#44004462"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.30f, 0.62f, 0.92f),
                Shader.TileMode.CLAMP
            )
            blueGlowPaint.shader = RadialGradient(
                rect.right - w * 0.03f,
                rect.bottom - h * 0.03f,
                maxDim * 0.95f,
                intArrayOf(
                    Color.parseColor("#FF0047D9"),
                    Color.parseColor("#CC002B96"),
                    Color.parseColor("#4400144D"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.30f, 0.62f, 0.92f),
                Shader.TileMode.CLAMP
            )
            borderPaint.shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.parseColor("#38DDF8"),
                    Color.parseColor("#133050"),
                    Color.parseColor("#2E6BFF")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        // 1. Deep dark obsidian base
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, basePaint)
        // 2. Top-left vibrant cyan gradient lobe
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, cyanGlowPaint)
        // 3. Bottom-right deep electric blue gradient lobe
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, blueGlowPaint)
        // 4. Subtle cyan-blue premium rim glow (calm when closed, slightly stronger while open)
        val borderAlpha = (68f + 162f * glowProgress).toInt().coerceIn(0, 230)
        borderPaint.alpha = borderAlpha
        canvas.drawRoundRect(borderRect, cornerRadiusPx - inset, cornerRadiusPx - inset, borderPaint)
    }

    override fun setAlpha(alpha: Int) {
        val clamped = alpha.coerceIn(0, 255)
        basePaint.alpha = clamped
        cyanGlowPaint.alpha = clamped
        blueGlowPaint.alpha = clamped
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        // Ignored intentionally to preserve exact reference dark black / cyan / deep blue gradient
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Hardware-accelerated, zero-allocation Drawable rendering ONLY the 4 symmetric white rounded
 * corner segments from the reference icon, with a soft premium cyan-blue & white glow halo.
 *
 * - Normal state (`isRotating = false`, `rotationDegrees = 0f`): completely static.
 * - Active state (`isRotating = true`): all 4 corner segments rotate smoothly together around
 *   the exact button center while the background gradient stays stationary.
 * - No extra dots, symbols, text, or spinners.
 */
class CornerLauncherIconDrawable : Drawable() {

    private val state = CornerLauncherRotationState()
    val isRotating: Boolean get() = state.isRotating
    val rotationDegrees: Float get() = state.rotationDegrees

    private var _drawableAlpha: Int = 255
    private var lastBuiltSize: Float = -1f
    private var strokeWidthPx: Float = 0f

    // Single top-left corner segment Path rotated 0 / 90 / 180 / 270 degrees for exact symmetry
    private val cornerSegmentPath = Path()

    private val outerCyanGlowColor = Color.parseColor("#22D3EE")
    private val midIceGlowColor = Color.parseColor("#BAE6FD")
    private val innerSoftWhiteColor = Color.parseColor("#E6F8FF")
    private val pureWhiteColor = Color.WHITE

    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val midGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val coreWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun setActiveRotation(degrees: Float) {
        if (state.setActiveRotation(degrees)) {
            invalidateSelf()
        }
    }

    fun resetToStatic() {
        if (state.resetToStatic()) {
            invalidateSelf()
        }
    }

    private fun ensureGeometry(size: Float) {
        if (size == lastBuiltSize) return
        lastBuiltSize = size

        // Exact reference proportions inside the full square button bounds:
        // - Total outer span ≈ 54% of button width (fits cleanly at 45° rotation with wide margin)
        // - Chunky smooth stroke thickness ≈ 9.2% of button width
        // - Clean balanced open gap between adjacent corners
        val halfSpan = size * 0.27f
        strokeWidthPx = (size * 0.092f).coerceAtLeast(1.5f)
        val halfStroke = strokeWidthPx * 0.5f
        val outerEdge = halfSpan - halfStroke
        val endCap = size * 0.096f
        val armLen = (outerEdge - endCap).coerceAtLeast(0.5f)
        val arcRadius = (armLen * 0.72f).coerceAtLeast(0.5f)

        cornerSegmentPath.reset()
        cornerSegmentPath.moveTo(-outerEdge, -endCap)
        cornerSegmentPath.lineTo(-outerEdge, -(outerEdge - arcRadius))
        cornerSegmentPath.quadTo(-outerEdge, -outerEdge, -(outerEdge - arcRadius), -outerEdge)
        cornerSegmentPath.lineTo(-endCap, -outerEdge)
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height()).toFloat()
        if (size <= 0f) return

        ensureGeometry(size)

        val cx = b.left + b.width() * 0.5f
        val cy = b.top + b.height() * 0.5f
        val alphaScale = _drawableAlpha / 255f
        val activeBoost = if (state.isRotating) 1f else 0f

        outerGlowPaint.strokeWidth = strokeWidthPx * 2.15f
        outerGlowPaint.color = ColorUtils.setAlphaComponent(
            outerCyanGlowColor,
            ((38f + 26f * activeBoost) * alphaScale).toInt().coerceIn(0, 255)
        )
        midGlowPaint.strokeWidth = strokeWidthPx * 1.56f
        midGlowPaint.color = ColorUtils.setAlphaComponent(
            midIceGlowColor,
            ((64f + 28f * activeBoost) * alphaScale).toInt().coerceIn(0, 255)
        )
        innerGlowPaint.strokeWidth = strokeWidthPx * 1.22f
        innerGlowPaint.color = ColorUtils.setAlphaComponent(
            innerSoftWhiteColor,
            ((102f + 24f * activeBoost) * alphaScale).toInt().coerceIn(0, 255)
        )
        coreWhitePaint.strokeWidth = strokeWidthPx
        coreWhitePaint.color = ColorUtils.setAlphaComponent(
            pureWhiteColor,
            (255f * alphaScale).toInt().coerceIn(0, 255)
        )

        canvas.save()
        canvas.translate(cx, cy)
        if (state.rotationDegrees != 0f) {
            canvas.rotate(state.rotationDegrees)
        }

        // 1. Soft cyan-blue & white glow passes behind all 4 corner segments
        for (i in 0 until 4) {
            canvas.drawPath(cornerSegmentPath, outerGlowPaint)
            canvas.drawPath(cornerSegmentPath, midGlowPaint)
            canvas.drawPath(cornerSegmentPath, innerGlowPaint)
            canvas.rotate(90f)
        }

        // 2. Crisp pure-white rounded corner segments on top
        for (i in 0 until 4) {
            canvas.drawPath(cornerSegmentPath, coreWhitePaint)
            canvas.rotate(90f)
        }

        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {
        val clamped = alpha.coerceIn(0, 255)
        if (_drawableAlpha != clamped) {
            _drawableAlpha = clamped
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        // Ignored intentionally so the 4 white corner segments and cyan-blue glow stay exact
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
