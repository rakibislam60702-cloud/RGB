package com.example.keyboard

import java.text.BreakIterator
import kotlin.math.abs

/**
 * Abstraction over a real rendered text layout (Android [android.text.Layout] for IME
 * or Jetpack Compose [androidx.compose.ui.text.TextLayoutResult] for Studio preview)
 * so Spacebar cursor movement always uses actual glyph measurements and hit-testing
 * instead of a fixed characters-per-pixel formula.
 */
interface CursorTextLayout {
    val textLength: Int
    val maxHorizontalPx: Float
    fun getCursorHorizontalPx(offset: Int): Float
    fun getOffsetForHorizontalPx(horizontalPx: Float): Int
}

/**
 * Pixel-based, anchor-preserving cursor movement tracker for Spacebar long-press and drag.
 *
 * - Captures the initial touch X and initial cursor offset as a stable movement anchor.
 * - Ignores vertical finger drift completely.
 * - Maps density-normalized horizontal movement to layout coordinates and hit-tests the
 *   measured text layout for the nearest valid grapheme cluster offset.
 * - Applies anti-jitter dead-zone and directional reversal hysteresis to prevent flicker
 *   and accidental jumps on character boundaries.
 */
class SpacebarPrecisionCursorEngine {

    private var activeLayout: CursorTextLayout? = null
    private val clusterIterator: BreakIterator = BreakIterator.getCharacterInstance()

    var text: String = ""
        private set

    var anchorOffset: Int = 0
        private set

    var currentOffset: Int = 0
        private set

    var isActive: Boolean = false
        private set

    private var anchorTouchX: Float = 0f
    private var anchorLayoutX: Float = 0f
    private var maxLayoutX: Float = 0f
    private var density: Float = 1f

    private var hasMovedFromAnchor: Boolean = false
    private var lastDirection: Int = 0
    private var lastCommitTouchX: Float = 0f
    private var lastUpdateTimeMs: Long = 0L
    private var edgePanOffsetPx: Float = 0f

    fun beginSession(
        text: String,
        initialCursorOffset: Int,
        anchorTouchX: Float,
        density: Float,
        layout: CursorTextLayout,
        uptimeMs: Long = 0L
    ): Int {
        this.text = text
        this.activeLayout = layout
        this.density = density.coerceAtLeast(1f)
        this.anchorTouchX = anchorTouchX
        this.lastCommitTouchX = anchorTouchX
        this.lastUpdateTimeMs = uptimeMs
        this.hasMovedFromAnchor = false
        this.lastDirection = 0
        this.edgePanOffsetPx = 0f

        clusterIterator.setText(text)

        val safeAnchor = snapToValidClusterBoundary(initialCursorOffset.coerceIn(0, text.length))
        this.anchorOffset = safeAnchor
        this.currentOffset = safeAnchor
        this.maxLayoutX = layout.maxHorizontalPx.coerceAtLeast(0f)
        this.anchorLayoutX = if (text.isEmpty()) {
            0f
        } else {
            layout.getCursorHorizontalPx(safeAnchor).coerceIn(0f, this.maxLayoutX)
        }
        this.isActive = true
        return currentOffset
    }

    fun updateDrag(
        currentTouchX: Float,
        viewWidthPx: Float,
        uptimeMs: Long
    ): Int {
        val layout = activeLayout
        if (!isActive || layout == null || text.isEmpty()) {
            lastUpdateTimeMs = uptimeMs
            return 0
        }

        val safeDensity = density.coerceAtLeast(1f)
        val rawDeltaPx = currentTouchX - anchorTouchX
        val rawDeltaDp = rawDeltaPx / safeDensity
        val deadZoneDp = DEAD_ZONE_DP

        if (!hasMovedFromAnchor) {
            if (abs(rawDeltaDp) <= deadZoneDp) {
                lastUpdateTimeMs = uptimeMs
                return currentOffset
            }
            hasMovedFromAnchor = true
        }

        val effectiveDeltaDp = when {
            rawDeltaDp > deadZoneDp -> rawDeltaDp - deadZoneDp
            rawDeltaDp < -deadZoneDp -> rawDeltaDp + deadZoneDp
            else -> 0f
        }

        val absDp = abs(effectiveDeltaDp)
        val sign = if (effectiveDeltaDp >= 0f) 1f else -1f
        val mappedDp = if (absDp <= FINE_ZONE_DP) {
            absDp * BASE_SENSITIVITY
        } else {
            val excess = absDp - FINE_ZONE_DP
            val rampGain = (BASE_SENSITIVITY + excess / RAMP_DIVISOR_DP).coerceAtMost(MAX_RAMP_GAIN)
            FINE_ZONE_DP * BASE_SENSITIVITY + excess * rampGain
        }
        val deltaLayoutPx = sign * mappedDp * safeDensity

        val edgeZonePx = EDGE_AUTO_PAN_ZONE_DP * safeDensity
        val dtSec = if (lastUpdateTimeMs <= 0L || uptimeMs <= lastUpdateTimeMs) {
            0f
        } else {
            ((uptimeMs - lastUpdateTimeMs) / 1000f).coerceIn(0f, 0.05f)
        }
        lastUpdateTimeMs = uptimeMs

        if (viewWidthPx > edgeZonePx * 3f && dtSec > 0f) {
            val baseTarget = anchorLayoutX + deltaLayoutPx + edgePanOffsetPx
            if (currentTouchX <= edgeZonePx && baseTarget > 0f) {
                val intensity = ((edgeZonePx - currentTouchX.coerceAtLeast(0f)) / edgeZonePx)
                    .coerceIn(0.25f, 1f)
                edgePanOffsetPx -= EDGE_PAN_SPEED_DP_PER_SEC * safeDensity * intensity * dtSec
            } else if (currentTouchX >= viewWidthPx - edgeZonePx && baseTarget < maxLayoutX) {
                val clampedRight = currentTouchX.coerceAtMost(viewWidthPx)
                val intensity = ((clampedRight - (viewWidthPx - edgeZonePx)) / edgeZonePx)
                    .coerceIn(0.25f, 1f)
                edgePanOffsetPx += EDGE_PAN_SPEED_DP_PER_SEC * safeDensity * intensity * dtSec
            }
        }

        val unclampedLayoutX = anchorLayoutX + deltaLayoutPx + edgePanOffsetPx
        if (unclampedLayoutX < 0f && edgePanOffsetPx < 0f) {
            edgePanOffsetPx = (0f - anchorLayoutX - deltaLayoutPx).coerceAtMost(0f)
        } else if (unclampedLayoutX > maxLayoutX && edgePanOffsetPx > 0f) {
            edgePanOffsetPx = (maxLayoutX - anchorLayoutX - deltaLayoutPx).coerceAtLeast(0f)
        }

        val targetLayoutX = (anchorLayoutX + deltaLayoutPx + edgePanOffsetPx).coerceIn(0f, maxLayoutX)
        val rawOffset = layout.getOffsetForHorizontalPx(targetLayoutX).coerceIn(0, text.length)
        val candidateOffset = snapToValidClusterBoundary(rawOffset)

        if (candidateOffset != currentOffset) {
            val moveDir = if (candidateOffset > currentOffset) 1 else -1
            val reversed = lastDirection != 0 && moveDir != lastDirection
            val dragSinceCommitPx = abs(currentTouchX - lastCommitTouchX)
            val currentCursorLayoutX = layout.getCursorHorizontalPx(currentOffset)
            val layoutShiftPx = abs(targetLayoutX - currentCursorLayoutX)
            if (!reversed || dragSinceCommitPx >= REVERSAL_HYSTERESIS_DP * safeDensity ||
                layoutShiftPx >= REVERSAL_LAYOUT_SHIFT_DP * safeDensity
            ) {
                currentOffset = candidateOffset
                lastDirection = moveDir
                lastCommitTouchX = currentTouchX
            }
        }
        return currentOffset
    }

    fun finishSession(
        finalTouchX: Float? = null,
        viewWidthPx: Float = 0f,
        uptimeMs: Long = lastUpdateTimeMs
    ): Int {
        if (isActive && finalTouchX != null && hasMovedFromAnchor) {
            updateDrag(finalTouchX, viewWidthPx, uptimeMs)
        }
        val committed = currentOffset.coerceIn(0, text.length)
        reset()
        return committed
    }

    fun reset() {
        activeLayout = null
        isActive = false
        hasMovedFromAnchor = false
        lastDirection = 0
        edgePanOffsetPx = 0f
        lastUpdateTimeMs = 0L
    }

    fun isEdgeAutoPanActive(touchX: Float, viewWidthPx: Float): Boolean {
        if (!isActive || text.isEmpty() || viewWidthPx <= 0f) return false
        val edgeZonePx = EDGE_AUTO_PAN_ZONE_DP * density.coerceAtLeast(1f)
        if (viewWidthPx <= edgeZonePx * 3f) return false
        val atLeftEdge = touchX <= edgeZonePx && currentOffset > 0
        val atRightEdge = touchX >= viewWidthPx - edgeZonePx && currentOffset < text.length
        return atLeftEdge || atRightEdge
    }

    private fun snapToValidClusterBoundary(rawOffset: Int): Int {
        val len = text.length
        val clamped = rawOffset.coerceIn(0, len)
        if (clamped == 0 || clamped == len) return clamped

        // Never split UTF-16 surrogate pairs even before BreakIterator check
        val surrogateSafe = if (Character.isLowSurrogate(text[clamped])) {
            (clamped - 1).coerceAtLeast(0)
        } else {
            clamped
        }
        if (surrogateSafe == 0 || surrogateSafe == len) return surrogateSafe

        return if (clusterIterator.isBoundary(surrogateSafe)) {
            surrogateSafe
        } else {
            val prev = clusterIterator.preceding(surrogateSafe).let {
                if (it == BreakIterator.DONE) 0 else it
            }
            val next = clusterIterator.following(surrogateSafe).let {
                if (it == BreakIterator.DONE) len else it
            }
            if (surrogateSafe - prev <= next - surrogateSafe) prev else next
        }
    }

    companion object {
        private const val DEAD_ZONE_DP = 3.0f
        private const val FINE_ZONE_DP = 48.0f
        private const val BASE_SENSITIVITY = 1.25f
        private const val RAMP_DIVISOR_DP = 120.0f
        private const val MAX_RAMP_GAIN = 3.0f
        private const val EDGE_AUTO_PAN_ZONE_DP = 14.0f
        private const val EDGE_PAN_SPEED_DP_PER_SEC = 420.0f
        private const val REVERSAL_HYSTERESIS_DP = 1.8f
        private const val REVERSAL_LAYOUT_SHIFT_DP = 2.2f

        fun snapOffsetToTextBoundary(text: String, offset: Int): Int {
            val len = text.length
            val clamped = offset.coerceIn(0, len)
            if (clamped == 0 || clamped == len) return clamped
            val iter = BreakIterator.getCharacterInstance()
            iter.setText(text)
            if (iter.isBoundary(clamped)) return clamped
            val prev = iter.preceding(clamped).let { if (it == BreakIterator.DONE) 0 else it }
            val next = iter.following(clamped).let { if (it == BreakIterator.DONE) len else it }
            return if (clamped - prev <= next - clamped) prev else next
        }
    }
}
