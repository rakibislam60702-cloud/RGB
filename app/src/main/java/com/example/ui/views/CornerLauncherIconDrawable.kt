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
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-JVM deterministic rotation state helper retained for compatibility with existing tests.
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
 * Pure-JVM deterministic state machine for the dual-state Popup Launcher button icon:
 * - State 1 (Closed, `transitionProgress = 0f`): ONLY 4 soft bright white rounded corner segments.
 *   No background gradient, no ring, no orb, completely static.
 * - State 2 (Open, `transitionProgress = 1f`): ONLY the Orbital Icon (center blue dot, inner ring,
 *   outer open circular orbit arc, and glowing cyan-blue outer orb revolving continuously).
 */
class LauncherDualIconState {
    var transitionProgress: Float = 0f
        private set

    var isOrbRotating: Boolean = false
        private set

    var orbAngleDegrees: Float = 0f
        private set

    val state1Alpha: Float
        get() {
            // Completely gone well before the capsule finishes opening so State 1 and 2 never blend in resting states.
            if (transitionProgress <= 0f) return 1f
            if (transitionProgress >= 0.30f) return 0f
            return 1f - smoothStep(0f, 0.30f, transitionProgress)
        }

    val state2Alpha: Float
        get() {
            // Strictly zero when closed so no orb, ring, or dark card is ever visible in State 1.
            if (transitionProgress <= 0.04f) return 0f
            if (transitionProgress >= 0.40f) return 1f
            return smoothStep(0.04f, 0.40f, transitionProgress)
        }

    fun setTransitionProgress(progress: Float): Boolean {
        val clamped = progress.coerceIn(0f, 1f)
        if (transitionProgress == clamped) return false
        transitionProgress = clamped
        return true
    }

    fun setOrbRotation(degrees: Float): Boolean {
        val wrapped = ((degrees % 360f) + 360f) % 360f
        if (isOrbRotating && orbAngleDegrees == wrapped) return false
        isOrbRotating = true
        orbAngleDegrees = wrapped
        return true
    }

    fun stopOrbRotation(): Boolean {
        if (!isOrbRotating && orbAngleDegrees == 0f) return false
        isOrbRotating = false
        orbAngleDegrees = 0f
        return true
    }

    fun resetToClosedStatic(): Boolean {
        val changed = transitionProgress != 0f || isOrbRotating || orbAngleDegrees != 0f
        transitionProgress = 0f
        isOrbRotating = false
        orbAngleDegrees = 0f
        return changed
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    companion object {
        const val ORB_ROTATION_DURATION_MS = 2400L
        const val ORB_INITIAL_ANGLE_DEG = -45f
        const val ORB_ARC_GAP_DEG = 64f
    }
}

/**
 * Hardware-accelerated dual-state Drawable rendering the left Popup Launcher button icon
 * strictly matching the two supplied reference images with zero mixing between resting states:
 *
 * - State 1 (Closed — First Reference Image):
 *   ONLY four clean, soft bright white rounded corner segments (`#F1F5F9`).
 *   No background gradient, no ring, no orb, no extra shapes, completely static.
 *
 * - State 2 (Open — Second Reference Image):
 *   Deep midnight-navy rounded square (`#020816`) hosting the full Orbital Icon:
 *   center blue dot, inner circular cyan-to-blue ring, outer open circular orbit arc,
 *   and glowing cyan-blue outer orb revolving continuously around the exact center.
 */
class CornerLauncherIconDrawable(
    private val cornerRadiusPx: Float = 0f
) : Drawable() {

    private val state = LauncherDualIconState()
    val transitionProgress: Float get() = state.transitionProgress
    val isOrbRotating: Boolean get() = state.isOrbRotating
    val orbAngleDegrees: Float get() = state.orbAngleDegrees
    val state1Alpha: Float get() = state.state1Alpha
    val state2Alpha: Float get() = state.state2Alpha

    private var _drawableAlpha: Int = 255
    private var lastBuiltSize: Float = -1f
    private var lastBgW: Float = -1f
    private var lastBgH: Float = -1f

    // --- State 1 geometry & paints (4 soft bright white rounded corner segments ONLY) ---
    private val cornerSegmentPath = Path()
    private var cornerStrokePx: Float = 0f
    private val state1WhiteColor = Color.parseColor("#EEF4FA")
    private val state1CorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // --- State 2 geometry & paints (Orbital Icon ONLY) ---
    private val orbitalBgRect = RectF()
    private val innerRingRect = RectF()
    private val outerOrbitRect = RectF()
    private var ringStrokePx: Float = 0f
    private var innerRadiusPx: Float = 0f
    private var outerRadiusPx: Float = 0f
    private var dotRadiusPx: Float = 0f
    private var orbRadiusPx: Float = 0f

    private val orbitalBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#020816")
    }
    private val orbitalAmbientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val innerRingGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val outerOrbitGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val outerOrbitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#3B82F6")
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val orbGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#22D3EE")
    }
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun setTransitionProgress(progress: Float) {
        if (state.setTransitionProgress(progress)) {
            invalidateSelf()
        }
    }

    fun setOrbRotation(degrees: Float) {
        if (state.setOrbRotation(degrees)) {
            invalidateSelf()
        }
    }

    fun stopOrbRotation() {
        if (state.stopOrbRotation()) {
            invalidateSelf()
        }
    }

    fun resetToClosedStatic() {
        if (state.resetToClosedStatic()) {
            invalidateSelf()
        }
    }

    private fun ensureGeometry(size: Float) {
        if (size == lastBuiltSize) return
        lastBuiltSize = size

        // State 1: Exact 4 rounded corner segments from first reference image
        val halfSpan = size * 0.27f
        cornerStrokePx = (size * 0.092f).coerceAtLeast(1.5f)
        val halfStroke = cornerStrokePx * 0.5f
        val outerEdge = halfSpan - halfStroke
        val endCap = size * 0.096f
        val armLen = (outerEdge - endCap).coerceAtLeast(0.5f)
        val arcRadius = (armLen * 0.72f).coerceAtLeast(0.5f)

        cornerSegmentPath.reset()
        cornerSegmentPath.moveTo(-outerEdge, -endCap)
        cornerSegmentPath.lineTo(-outerEdge, -(outerEdge - arcRadius))
        cornerSegmentPath.quadTo(-outerEdge, -outerEdge, -(outerEdge - arcRadius), -outerEdge)
        cornerSegmentPath.lineTo(-endCap, -outerEdge)

        // State 2: Exact Orbital Icon proportions from second reference image
        ringStrokePx = (size * 0.042f).coerceAtLeast(1.25f)
        innerRadiusPx = size * 0.174f
        outerRadiusPx = size * 0.312f
        dotRadiusPx = (size * 0.044f).coerceAtLeast(1.2f)
        orbRadiusPx = (size * 0.068f).coerceAtLeast(1.8f)

        innerRingRect.set(-innerRadiusPx, -innerRadiusPx, innerRadiusPx, innerRadiusPx)
        outerOrbitRect.set(-outerRadiusPx, -outerRadiusPx, outerRadiusPx, outerRadiusPx)

        val ringGradient = LinearGradient(
            -outerRadiusPx,
            0f,
            outerRadiusPx,
            0f,
            intArrayOf(
                Color.parseColor("#FF20F2FF"),
                Color.parseColor("#FF1EA8FF"),
                Color.parseColor("#FF2563EB")
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        innerRingPaint.shader = LinearGradient(
            -innerRadiusPx,
            -innerRadiusPx * 0.3f,
            innerRadiusPx,
            innerRadiusPx * 0.3f,
            intArrayOf(
                Color.parseColor("#FF20F2FF"),
                Color.parseColor("#FF22A0FF"),
                Color.parseColor("#FF2563EB")
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        innerRingGlowPaint.shader = innerRingPaint.shader
        outerOrbitPaint.shader = ringGradient
        outerOrbitGlowPaint.shader = ringGradient

        dotPaint.shader = RadialGradient(
            -dotRadiusPx * 0.28f,
            -dotRadiusPx * 0.28f,
            dotRadiusPx * 1.4f,
            intArrayOf(
                Color.parseColor("#FF74E0FF"),
                Color.parseColor("#FF2563EB"),
                Color.parseColor("#FF1E3A8A")
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )

        val orbAngleRad = Math.toRadians(LauncherDualIconState.ORB_INITIAL_ANGLE_DEG.toDouble())
        val orbX = (cos(orbAngleRad) * outerRadiusPx).toFloat()
        val orbY = (sin(orbAngleRad) * outerRadiusPx).toFloat()
        orbPaint.shader = RadialGradient(
            orbX - orbRadiusPx * 0.28f,
            orbY - orbRadiusPx * 0.28f,
            orbRadiusPx * 1.45f,
            intArrayOf(
                Color.parseColor("#FF7CF8FF"),
                Color.parseColor("#FF00B4FF"),
                Color.parseColor("#FF1D4ED8")
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )

        orbitalAmbientPaint.shader = RadialGradient(
            0f,
            0f,
            size * 0.48f,
            intArrayOf(
                Color.parseColor("#2B0EA5E9"),
                Color.parseColor("#141D4ED8"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val size = minOf(w, h)
        if (size <= 0f) return

        ensureGeometry(size)

        val cx = b.left + w * 0.5f
        val cy = b.top + h * 0.5f
        val alphaScale = _drawableAlpha / 255f

        val s1Alpha = state.state1Alpha * alphaScale
        val s2Alpha = state.state2Alpha * alphaScale

        // Draw State 2 (Open — Orbital Icon) when visible
        if (s2Alpha > 0.005f) {
            drawOrbitalState(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), cx, cy, size, s2Alpha)
        }

        // Draw State 1 (Closed — 4 soft bright white rounded corner segments ONLY) when visible
        if (s1Alpha > 0.005f) {
            drawCornerState(canvas, cx, cy, s1Alpha)
        }
    }

    private fun drawCornerState(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        alpha: Float
    ) {
        // Soft subtle scale during quick transition; strictly 1.0f in resting closed state.
        val scale = 0.88f + 0.12f * alpha
        state1CorePaint.strokeWidth = cornerStrokePx
        state1CorePaint.color = ColorUtils.setAlphaComponent(
            state1WhiteColor,
            (242f * alpha).toInt().coerceIn(0, 255)
        )

        canvas.save()
        canvas.translate(cx, cy)
        if (scale != 1f) {
            canvas.scale(scale, scale)
        }
        for (i in 0 until 4) {
            canvas.drawPath(cornerSegmentPath, state1CorePaint)
            canvas.rotate(90f)
        }
        canvas.restore()
    }

    private fun drawOrbitalState(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        cx: Float,
        cy: Float,
        size: Float,
        alpha: Float
    ) {
        val w = right - left
        val h = bottom - top
        if (w != lastBgW || h != lastBgH) {
            lastBgW = w
            lastBgH = h
            orbitalBgRect.set(left, top, right, bottom)
        }
        val bgRadius = if (cornerRadiusPx > 0f) cornerRadiusPx else size * 0.25f

        // Deep midnight-navy container strictly belonging to State 2 (never shown when closed)
        orbitalBasePaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawRoundRect(orbitalBgRect, bgRadius, bgRadius, orbitalBasePaint)

        val scale = 0.86f + 0.14f * alpha
        canvas.save()
        canvas.translate(cx, cy)
        if (scale != 1f) {
            canvas.scale(scale, scale)
        }

        // Subtle ambient center glow matching second reference image
        orbitalAmbientPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawCircle(0f, 0f, size * 0.48f, orbitalAmbientPaint)

        // 1. Center small blue dot (stationary)
        dotGlowPaint.alpha = (72f * alpha).toInt().coerceIn(0, 255)
        canvas.drawCircle(0f, 0f, dotRadiusPx * 1.65f, dotGlowPaint)
        dotPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawCircle(0f, 0f, dotRadiusPx, dotPaint)

        // 2. Inner circular cyan-to-blue ring (stationary)
        innerRingGlowPaint.strokeWidth = ringStrokePx * 2.1f
        innerRingGlowPaint.alpha = (56f * alpha).toInt().coerceIn(0, 255)
        canvas.drawArc(innerRingRect, 0f, 360f, false, innerRingGlowPaint)

        innerRingPaint.strokeWidth = ringStrokePx
        innerRingPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawArc(innerRingRect, 0f, 360f, false, innerRingPaint)

        // 3. Outer open circular orbit arc + glowing cyan-blue orb rotating continuously together
        val orbAngle = state.orbAngleDegrees
        val startAngle = LauncherDualIconState.ORB_INITIAL_ANGLE_DEG + LauncherDualIconState.ORB_ARC_GAP_DEG * 0.5f
        val sweepAngle = 360f - LauncherDualIconState.ORB_ARC_GAP_DEG

        val orbRad = Math.toRadians(LauncherDualIconState.ORB_INITIAL_ANGLE_DEG.toDouble())
        val orbX = (cos(orbRad) * outerRadiusPx).toFloat()
        val orbY = (sin(orbRad) * outerRadiusPx).toFloat()

        canvas.save()
        if (orbAngle != 0f) {
            canvas.rotate(orbAngle)
        }

        outerOrbitGlowPaint.strokeWidth = ringStrokePx * 2.2f
        outerOrbitGlowPaint.alpha = (56f * alpha).toInt().coerceIn(0, 255)
        canvas.drawArc(outerOrbitRect, startAngle, sweepAngle, false, outerOrbitGlowPaint)

        outerOrbitPaint.strokeWidth = ringStrokePx
        outerOrbitPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawArc(outerOrbitRect, startAngle, sweepAngle, false, outerOrbitPaint)

        // Glowing cyan-blue outer orb traveling along its circular orbit
        orbGlowPaint.alpha = (72f * alpha).toInt().coerceIn(0, 255)
        canvas.drawCircle(orbX, orbY, orbRadiusPx * 1.55f, orbGlowPaint)
        orbPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        canvas.drawCircle(orbX, orbY, orbRadiusPx, orbPaint)

        canvas.restore()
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
        // Ignored intentionally to preserve exact reference colors for both State 1 and State 2.
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
