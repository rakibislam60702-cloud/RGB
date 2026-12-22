package com.example.ui.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure-JVM deterministic motion math for the 3×3 Grid Launcher loading sequence.
 * Drives a smooth staggered wave across all 9 squares with soft neon glow falloff.
 */
object GridLauncherMotionMath {
    const val GRID_SIZE = 3
    const val CELL_COUNT = GRID_SIZE * GRID_SIZE // 9 squares
    const val CYCLE_DURATION_MS = 1350L

    /**
     * Traversal sequence across the 3×3 matrix (indices 0..8, row-major).
     * Perimeter-to-center spiral produces a balanced, continuous motion matching
     * the premium glowing square aesthetic from the reference concept.
     */
    val SEQUENCE_ORDER = intArrayOf(0, 1, 2, 5, 8, 7, 6, 3, 4)

    /**
     * Computes normalized illumination intensity [0f..1f] for a single cell at [cyclePhase] in [0f..1f).
     * - 1.0f = peak bright cyan illumination + full neon halo
     * - 0.15f..0.85f = smooth fading electric-blue/violet tail
     * - 0.0f = resting hollow outline square
     */
    fun cellIntensity(cellIndex: Int, cyclePhase: Float): Float {
        if (cellIndex !in 0 until CELL_COUNT) return 0f
        val seqPos = sequencePositionOf(cellIndex)
        val wrappedPhase = ((cyclePhase % 1f) + 1f) % 1f
        val headPos = wrappedPhase * CELL_COUNT.toFloat()

        // Distance behind the moving head along the cyclic 9-cell loop [0..9)
        var lag = headPos - seqPos.toFloat()
        if (lag < 0f) lag += CELL_COUNT.toFloat()

        return when {
            // Smooth lead-in edge as illumination arrives at the next square
            lag < 0.35f -> {
                val u = (lag / 0.35f).coerceIn(0f, 1f)
                sin(u * PI * 0.5).toFloat()
            }
            // Bright peak plateau
            lag < 0.85f -> 1f
            // Soft staggered decay trail across ~3.3 trailing squares before dimming to outline
            lag < 4.15f -> {
                val decayU = ((lag - 0.85f) / 3.30f).coerceIn(0f, 1f)
                (1f - decayU).pow(1.9f)
            }
            else -> 0f
        }
    }

    /**
     * Computes subtle glow halo factor [0f..1f] strictly for currently illuminated squares.
     */
    fun cellGlowAlpha(intensity: Float): Float {
        val v = intensity.coerceIn(0f, 1f)
        return if (v <= 0.12f) 0f else ((v - 0.12f) / 0.88f).pow(1.35f)
    }

    /**
     * Computes micro scale bounce [1f..1.09f] so active squares gently lift as they light up.
     */
    fun cellScale(intensity: Float): Float {
        val v = intensity.coerceIn(0f, 1f)
        return 1f + 0.08f * v
    }

    private fun sequencePositionOf(cellIndex: Int): Int {
        for (i in SEQUENCE_ORDER.indices) {
            if (SEQUENCE_ORDER[i] == cellIndex) return i
        }
        return cellIndex
    }
}

/**
 * Pure-JVM state holder for the 3×3 Grid Launcher loading animation.
 * Enforces strictly static idle defaults and immediate zero-phase reset on collapse.
 */
class GridLauncherLoadingState {
    var isAnimating: Boolean = false
        private set

    var cyclePhase: Float = 0f
        private set

    fun setAnimatingPhase(phase: Float): Boolean {
        val wrapped = ((phase % 1f) + 1f) % 1f
        if (isAnimating && cyclePhase == wrapped) return false
        isAnimating = true
        cyclePhase = wrapped
        return true
    }

    fun resetToStatic(): Boolean {
        if (!isAnimating && cyclePhase == 0f) return false
        isAnimating = false
        cyclePhase = 0f
        return true
    }
}

/**
 * Zero-allocation native Android Drawable rendering the left toolbar button's 3×3 Grid icon.
 *
 * - Collapsed / static state (`isAnimating = false`): clean original static 3×3 rounded-square grid
 *   with zero glow, zero pulsing, and zero animation.
 * - Expanded / loading state (`isAnimating = true`): 9 rounded squares transition smoothly between
 *   subtle dark-cyan hollow outlines and glowing filled cyan → electric blue → violet accents
 *   with soft concentric neon halos (hardware-friendly on all devices including low-end phones).
 */
class GridLauncherLoadingDrawable : Drawable() {

    private val state = GridLauncherLoadingState()
    val isAnimating: Boolean get() = state.isAnimating
    val cyclePhase: Float get() = state.cyclePhase

    private var _drawableAlpha: Int = 255

    // Zara Keyboard theme palette (cyan -> electric blue -> subtle purple tail)
    private val staticFillColor = 0xFFCBD5E1.toInt()
    private val outlineInactiveColor = 0xFF4B647E.toInt()
    private val peakCyanColor = 0xFF00F5FF.toInt()
    private val midElectricBlueColor = 0xFF38BDF8.toInt()
    private val tailPurpleColor = 0xFF8B5CF6.toInt()

    // Pre-allocated drawing primitives (zero GC pressure per frame)
    private val cellRect = RectF()
    private val glowRect = RectF()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun setAnimatingPhase(phase: Float) {
        if (state.setAnimatingPhase(phase)) {
            invalidateSelf()
        }
    }

    fun resetToStatic() {
        if (state.resetToStatic()) {
            invalidateSelf()
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height()).toFloat()
        if (size <= 0f) return

        val startX = b.left + (b.width() - size) * 0.5f
        val startY = b.top + (b.height() - size) * 0.5f

        // Balanced 3×3 grid geometry with crisp spacing matching the reference silhouette
        val gap = size * 0.115f
        val cellSize = (size - gap * 2f) / 3f
        val cornerRadius = cellSize * 0.24f
        val alphaScale = _drawableAlpha / 255f

        if (!state.isAnimating) {
            // Static collapsed state: clean, crisp, unlit 3×3 rounded-square grid
            fillPaint.color = ColorUtils.setAlphaComponent(staticFillColor, (255f * alphaScale).toInt().coerceIn(0, 255))
            for (row in 0 until GridLauncherMotionMath.GRID_SIZE) {
                for (col in 0 until GridLauncherMotionMath.GRID_SIZE) {
                    val left = startX + col * (cellSize + gap)
                    val top = startY + row * (cellSize + gap)
                    cellRect.set(left, top, left + cellSize, top + cellSize)
                    canvas.drawRoundRect(cellRect, cornerRadius, cornerRadius, fillPaint)
                }
            }
            return
        }

        // Expanded active state: draw outlines/glows first, then crisp lit fills on top
        val strokeWidth = (size * 0.042f).coerceAtLeast(1f)
        outlinePaint.strokeWidth = strokeWidth

        for (index in 0 until GridLauncherMotionMath.CELL_COUNT) {
            val row = index / GridLauncherMotionMath.GRID_SIZE
            val col = index % GridLauncherMotionMath.GRID_SIZE
            val left = startX + col * (cellSize + gap)
            val top = startY + row * (cellSize + gap)
            val cx = left + cellSize * 0.5f
            val cy = top + cellSize * 0.5f

            val intensity = GridLauncherMotionMath.cellIntensity(index, state.cyclePhase)
            val glowFactor = GridLauncherMotionMath.cellGlowAlpha(intensity)
            val scale = GridLauncherMotionMath.cellScale(intensity)
            val halfW = (cellSize * 0.5f) * scale
            cellRect.set(cx - halfW, cy - halfW, cx + halfW, cy + halfW)

            // 1. Subtle neon glow halo behind currently illuminated squares (2 concentric passes, GPU-friendly)
            if (glowFactor > 0.01f) {
                val glowColor = if (intensity > 0.55f) peakCyanColor else midElectricBlueColor
                val outerPad = cellSize * 0.28f * glowFactor
                glowRect.set(cellRect.left - outerPad, cellRect.top - outerPad, cellRect.right + outerPad, cellRect.bottom + outerPad)
                glowPaint.color = ColorUtils.setAlphaComponent(glowColor, (44f * glowFactor * alphaScale).toInt().coerceIn(0, 255))
                canvas.drawRoundRect(glowRect, cornerRadius + outerPad * 0.6f, cornerRadius + outerPad * 0.6f, glowPaint)

                val innerPad = cellSize * 0.14f * glowFactor
                glowRect.set(cellRect.left - innerPad, cellRect.top - innerPad, cellRect.right + innerPad, cellRect.bottom + innerPad)
                glowPaint.color = ColorUtils.setAlphaComponent(peakCyanColor, (78f * glowFactor * alphaScale).toInt().coerceIn(0, 255))
                canvas.drawRoundRect(glowRect, cornerRadius + innerPad * 0.5f, cornerRadius + innerPad * 0.5f, glowPaint)
            }

            // 2. Dim hollow outline base (visible on unlit squares exactly like the reference image)
            val outlineAlpha = ((0.82f - 0.55f * intensity) * 255f * alphaScale).toInt().coerceIn(0, 255)
            if (outlineAlpha > 4) {
                val halfStroke = strokeWidth * 0.5f
                glowRect.set(cellRect.left + halfStroke, cellRect.top + halfStroke, cellRect.right - halfStroke, cellRect.bottom - halfStroke)
                outlinePaint.color = ColorUtils.setAlphaComponent(outlineInactiveColor, outlineAlpha)
                canvas.drawRoundRect(glowRect, cornerRadius, cornerRadius, outlinePaint)
            }

            // 3. Softly illuminated cyan -> electric blue -> subtle purple fill core
            if (intensity > 0.04f) {
                val blendedFill = when {
                    intensity >= 0.68f -> {
                        val t = ((intensity - 0.68f) / 0.32f).coerceIn(0f, 1f)
                        ColorUtils.blendARGB(midElectricBlueColor, peakCyanColor, t)
                    }
                    else -> {
                        val t = (intensity / 0.68f).coerceIn(0f, 1f)
                        ColorUtils.blendARGB(tailPurpleColor, midElectricBlueColor, t)
                    }
                }
                val fillAlpha = (intensity * 255f * alphaScale).toInt().coerceIn(0, 255)
                fillPaint.color = ColorUtils.setAlphaComponent(blendedFill, fillAlpha)
                canvas.drawRoundRect(cellRect, cornerRadius, cornerRadius, fillPaint)
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        val clamped = alpha.coerceIn(0, 255)
        if (_drawableAlpha != clamped) {
            _drawableAlpha = clamped
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        // Ignored intentionally so the cyan-blue-purple glow and hollow outlines remain crisp
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
