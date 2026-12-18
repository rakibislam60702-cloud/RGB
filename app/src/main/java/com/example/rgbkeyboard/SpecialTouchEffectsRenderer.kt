package com.example.rgbkeyboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.model.TouchEffectVisualStyle
import com.example.model.TouchTypingEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class KeyAnimSlot(
    var active: Boolean = false,
    var keyId: String = "",
    var left: Float = 0f,
    var top: Float = 0f,
    var right: Float = 0f,
    var bottom: Float = 0f,
    var cornerRadius: Float = 0f,
    var seed: Int = 0,
    var pressedAtMs: Long = 0L,
    var releasedAtMs: Long? = null
) {
    val cx: Float get() = (left + right) * 0.5f
    val cy: Float get() = (top + bottom) * 0.5f
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
}

/**
 * Pure-Kotlin fixed-capacity touch slot pool enforcing press-only triggering,
 * non-restarting holds, settle capping, clean release/cancel transitions, and zero idle work.
 */
internal class SpecialTouchSlotPool {
    val slots = Array(SpecialTouchEffectsRenderer.MAX_ACTIVE_KEYS) { KeyAnimSlot() }

    fun onKeyDown(
        keyId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        cornerRadius: Float,
        rowIndex: Int,
        colIndex: Int,
        nowMs: Long
    ) {
        // Never restart animation while the same key is still actively held down
        for (slot in slots) {
            if (slot.active && slot.keyId == keyId && slot.releasedAtMs == null) {
                return
            }
        }

        // Reuse matching released slot first, then any inactive slot, then oldest slot
        var target: KeyAnimSlot? = null
        var oldestSlot: KeyAnimSlot = slots[0]
        for (slot in slots) {
            if (slot.active && slot.keyId == keyId) {
                target = slot
                break
            }
            if (!slot.active && target == null) {
                target = slot
            }
            if (slot.pressedAtMs < oldestSlot.pressedAtMs) {
                oldestSlot = slot
            }
        }
        val chosen = target ?: oldestSlot
        chosen.active = true
        chosen.keyId = keyId
        chosen.left = left
        chosen.top = top
        chosen.right = right
        chosen.bottom = bottom
        chosen.cornerRadius = cornerRadius
        chosen.seed = (rowIndex * 31 + colIndex * 17 + keyId.hashCode()) and 0x7FFFFFFF
        chosen.pressedAtMs = nowMs
        chosen.releasedAtMs = null
    }

    fun onKeyRelease(keyId: String, nowMs: Long) {
        for (slot in slots) {
            if (slot.active && slot.keyId == keyId && slot.releasedAtMs == null) {
                slot.releasedAtMs = nowMs
            }
        }
    }

    fun onCancelAll(nowMs: Long) {
        for (slot in slots) {
            if (slot.active && slot.releasedAtMs == null) {
                slot.releasedAtMs = nowMs
            }
        }
    }

    fun clearAll() {
        for (slot in slots) {
            slot.active = false
            slot.releasedAtMs = null
        }
    }

    fun hasActiveAnimations(style: TouchEffectVisualStyle, nowMs: Long): Boolean {
        if (!SpecialTouchEffectsRenderer.isSpecialStyle(style)) return false
        var anyRunning = false
        val heldWindow = SpecialTouchEffectsRenderer.heldSettleDurationMs(style)
        val decayWindow = SpecialTouchEffectsRenderer.releaseDecayDurationMs(style)
        for (slot in slots) {
            if (!slot.active) continue
            val released = slot.releasedAtMs
            if (released != null) {
                val relElapsed = nowMs - released
                if (relElapsed >= decayWindow) {
                    slot.active = false
                } else {
                    anyRunning = true
                }
            } else {
                // If user holds a key past the press settle window, stop waking frames until release
                if (nowMs - slot.pressedAtMs < heldWindow) {
                    anyRunning = true
                }
            }
        }
        return anyRunning
    }

    fun pruneExpired(style: TouchEffectVisualStyle, nowMs: Long) {
        val decayWindow = SpecialTouchEffectsRenderer.releaseDecayDurationMs(style)
        for (slot in slots) {
            if (!slot.active) continue
            val released = slot.releasedAtMs ?: continue
            if (nowMs - released >= decayWindow) {
                slot.active = false
            }
        }
    }

    fun findSlot(keyId: String): KeyAnimSlot? {
        var latest: KeyAnimSlot? = null
        for (slot in slots) {
            if (slot.active && slot.keyId == keyId) {
                if (latest == null || slot.pressedAtMs > latest.pressedAtMs) {
                    latest = slot
                }
            }
        }
        return latest
    }
}

/**
 * Self-contained, allocation-free Special Touch Response Engine & Canvas Renderer.
 *
 * Design & performance guarantees:
 * - Zero object allocations inside [drawInsideKeycap] and [drawOverlays].
 * - Strict fixed pool of [MAX_ACTIVE_KEYS] active touch slots (low-end device safe).
 * - Triggered exclusively on key down; holding a key NEVER restarts an active animation.
 * - Handles ACTION_DOWN, ACTION_UP, and ACTION_CANCEL cleanly with zero idle animation at rest.
 * - Key deformation effects (Liquid Glass Press, Jelly Flex, Soft Spring) transform Canvas draw
 *   coordinates only without altering key hit-boxes, height, or layout bounds.
 */
class SpecialTouchEffectsRenderer(private val density: Float) {

    data class KeyVisualTransform(
        var scaleX: Float = 1f,
        var scaleY: Float = 1f,
        var skewX: Float = 0f,
        var hasTransform: Boolean = false
    ) {
        fun reset() {
            scaleX = 1f
            scaleY = 1f
            skewX = 0f
            hasTransform = false
        }
    }

    private val slotPool = SpecialTouchSlotPool()
    private val slots: Array<KeyAnimSlot> get() = slotPool.slots

    // Pre-allocated drawing primitives (zero GC churn on frame draw)
    private val clipPath = Path()
    private val tracePath = Path()
    private val workRect = RectF()
    private val pixelRect = RectF()
    private val shaderMatrix = Matrix()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pixelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val glassSpecGradient = LinearGradient(
        0f, 0f, 1f, 0.45f,
        intArrayOf(
            Color.argb(0, 255, 255, 255),
            Color.argb(145, 224, 242, 254),
            Color.argb(215, 255, 255, 255),
            Color.argb(115, 186, 230, 253),
            Color.argb(0, 255, 255, 255)
        ),
        floatArrayOf(0f, 0.25f, 0.50f, 0.72f, 1f),
        Shader.TileMode.CLAMP
    )

    private val holoPrismGradient = LinearGradient(
        0f, 0f, 1f, 0.38f,
        intArrayOf(
            Color.argb(165, 0, 245, 212),
            Color.argb(175, 56, 189, 248),
            Color.argb(185, 168, 85, 247),
            Color.argb(185, 244, 114, 182),
            Color.argb(175, 250, 204, 21),
            Color.argb(165, 0, 245, 212)
        ),
        null,
        Shader.TileMode.MIRROR
    )

    fun onKeyDown(
        keyId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        cornerRadius: Float,
        rowIndex: Int,
        colIndex: Int,
        nowMs: Long
    ) {
        slotPool.onKeyDown(keyId, left, top, right, bottom, cornerRadius, rowIndex, colIndex, nowMs)
    }

    fun onKeyRelease(keyId: String, nowMs: Long) {
        slotPool.onKeyRelease(keyId, nowMs)
    }

    fun onCancelAll(nowMs: Long) {
        slotPool.onCancelAll(nowMs)
    }

    fun clearAll() {
        slotPool.clearAll()
    }

    fun hasActiveAnimations(style: TouchEffectVisualStyle, nowMs: Long): Boolean =
        slotPool.hasActiveAnimations(style, nowMs)

    fun pruneExpired(style: TouchEffectVisualStyle, nowMs: Long) {
        slotPool.pruneExpired(style, nowMs)
    }

    fun computeKeyTransform(
        keyId: String,
        effect: TouchTypingEffect,
        nowMs: Long,
        out: KeyVisualTransform
    ) {
        out.reset()
        if (!effect.isSpecialEffect) return
        val style = effect.visualStyle
        if (style != TouchEffectVisualStyle.SOFT_SPRING &&
            style != TouchEffectVisualStyle.JELLY_FLEX &&
            style != TouchEffectVisualStyle.LIQUID_GLASS_PRESS
        ) {
            return
        }

        val slot = findSlot(keyId) ?: return
        computeTransformValues(
            style = style,
            pressedAtMs = slot.pressedAtMs,
            releasedAtMs = slot.releasedAtMs,
            nowMs = nowMs,
            out = out
        )
    }

    fun drawInsideKeycap(
        canvas: Canvas,
        rect: RectF,
        cornerRadius: Float,
        keyId: String,
        effect: TouchTypingEffect,
        glowIntensity: Float,
        nowMs: Long
    ) {
        if (!effect.isSpecialEffect) return
        val style = effect.visualStyle
        // Soft Spring is strictly pure scale animation — zero extra lighting or particles
        if (style == TouchEffectVisualStyle.SOFT_SPRING) return

        val slot = findSlot(keyId) ?: return
        val progress = computeNormalizedProgress(style, slot, nowMs)
        if (progress >= 1f) return
        val strength = computeStrengthEnvelope(style, slot, nowMs) * glowIntensity.coerceIn(0.35f, 1.15f)
        if (strength <= 0.01f) return

        when (style) {
            TouchEffectVisualStyle.AURORA_RIPPLE -> {
                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 72).toInt().coerceIn(0, 95), 99, 102, 241)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
                strokePaint.shader = null
                strokePaint.strokeWidth = 1.3f * density
                strokePaint.color = Color.argb((strength * 175).toInt().coerceIn(0, 200), 56, 189, 248)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
            }

            TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> {
                canvas.save()
                clipKeyRect(canvas, rect, cornerRadius)
                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 46).toInt().coerceIn(0, 62), 186, 230, 253)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)

                // Sweeping diagonal glass specular band using pre-allocated Matrix
                val w = rect.width().coerceAtLeast(1f)
                val sweep = (progress * 1.45f) - 0.25f
                shaderMatrix.reset()
                shaderMatrix.setScale(w * 0.72f, rect.height().coerceAtLeast(1f))
                shaderMatrix.postTranslate(rect.left + sweep * w, rect.top)
                glassSpecGradient.setLocalMatrix(shaderMatrix)
                fillPaint.shader = glassSpecGradient
                fillPaint.alpha = (strength * 235).toInt().coerceIn(0, 240)
                canvas.drawRect(rect, fillPaint)
                fillPaint.shader = null
                fillPaint.alpha = 255
                canvas.restore()

                // Crisp top glass refraction bevel
                strokePaint.shader = null
                strokePaint.strokeWidth = 1.25f * density
                strokePaint.color = Color.argb((strength * 210).toInt().coerceIn(0, 225), 224, 242, 254)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
            }

            TouchEffectVisualStyle.JELLY_FLEX -> {
                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 54).toInt().coerceIn(0, 72), 244, 114, 182)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
                strokePaint.shader = null
                strokePaint.strokeWidth = 1.2f * density
                strokePaint.color = Color.argb((strength * 155).toInt().coerceIn(0, 175), 56, 189, 248)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
            }

            TouchEffectVisualStyle.ELECTRIC_TRACE -> {
                canvas.save()
                clipKeyRect(canvas, rect, cornerRadius)
                val w = rect.width()
                val h = rect.height()
                val tracePhase = ((nowMs - slot.pressedAtMs).toFloat() / 220f).coerceIn(0f, 1f)
                val seedBit = slot.seed % 3

                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 42).toInt().coerceIn(0, 56), 0, 229, 255)
                canvas.drawRect(rect, fillPaint)

                tracePath.reset()
                when (seedBit) {
                    0 -> {
                        tracePath.moveTo(rect.left + w * 0.10f, rect.bottom - h * 0.22f)
                        tracePath.lineTo(rect.left + w * (0.10f + 0.34f * tracePhase), rect.top + h * 0.32f)
                        tracePath.lineTo(rect.left + w * (0.10f + 0.56f * tracePhase), rect.top + h * 0.56f)
                        tracePath.lineTo(rect.left + w * (0.10f + 0.80f * tracePhase), rect.top + h * 0.22f)
                    }
                    1 -> {
                        tracePath.moveTo(rect.right - w * 0.12f, rect.top + h * 0.24f)
                        tracePath.lineTo(rect.right - w * (0.12f + 0.36f * tracePhase), rect.top + h * 0.62f)
                        tracePath.lineTo(rect.right - w * (0.12f + 0.58f * tracePhase), rect.top + h * 0.38f)
                        tracePath.lineTo(rect.right - w * (0.12f + 0.78f * tracePhase), rect.bottom - h * 0.20f)
                    }
                    else -> {
                        tracePath.moveTo(rect.centerX() - w * 0.34f * tracePhase, rect.centerY() - h * 0.14f)
                        tracePath.lineTo(rect.centerX() - w * 0.08f * tracePhase, rect.centerY() + h * 0.18f)
                        tracePath.lineTo(rect.centerX() + w * 0.12f * tracePhase, rect.centerY() - h * 0.18f)
                        tracePath.lineTo(rect.centerX() + w * 0.36f * tracePhase, rect.centerY() + h * 0.12f)
                    }
                }

                // Outer cyan halo stroke + crisp bright core strictly inside key bounds
                strokePaint.shader = null
                strokePaint.strokeWidth = 3.1f * density
                strokePaint.color = Color.argb((strength * 155).toInt().coerceIn(0, 190), 0, 229, 255)
                canvas.drawPath(tracePath, strokePaint)
                strokePaint.strokeWidth = 1.25f * density
                strokePaint.color = Color.argb((strength * 245).toInt().coerceIn(0, 255), 224, 251, 252)
                canvas.drawPath(tracePath, strokePaint)

                // Clean perimeter inner spark border
                strokePaint.strokeWidth = 1.15f * density
                strokePaint.color = Color.argb((strength * 175).toInt().coerceIn(0, 195), 0, 229, 255)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
                canvas.restore()
            }

            TouchEffectVisualStyle.INK_BLOOM -> {
                canvas.save()
                clipKeyRect(canvas, rect, cornerRadius)
                val expand = 0.22f + 0.95f * easeOutQuad(progress)
                val baseR = max(rect.width(), rect.height()) * 0.44f
                fillPaint.shader = null

                // 3 soft overlapping organic ink blooms spreading inside the keycap
                fillPaint.color = Color.argb((strength * 135).toInt().coerceIn(0, 160), 255, 42, 133)
                canvas.drawCircle(rect.centerX() - rect.width() * 0.10f, rect.centerY(), baseR * expand, fillPaint)

                fillPaint.color = Color.argb((strength * 120).toInt().coerceIn(0, 145), 123, 47, 255)
                canvas.drawCircle(rect.centerX() + rect.width() * 0.13f, rect.centerY() - rect.height() * 0.08f, baseR * 0.85f * expand, fillPaint)

                fillPaint.color = Color.argb((strength * 95).toInt().coerceIn(0, 120), 0, 229, 255)
                canvas.drawCircle(rect.centerX(), rect.centerY() + rect.height() * 0.10f, baseR * 0.68f * expand, fillPaint)
                canvas.restore()
            }

            TouchEffectVisualStyle.HOLO_PRISM -> {
                canvas.save()
                clipKeyRect(canvas, rect, cornerRadius)
                val w = rect.width().coerceAtLeast(1f)
                val h = rect.height().coerceAtLeast(1f)
                val shift = progress * w * 1.35f
                shaderMatrix.reset()
                shaderMatrix.setScale(w * 1.15f, h)
                shaderMatrix.postTranslate(rect.left - w * 0.35f + shift, rect.top)
                holoPrismGradient.setLocalMatrix(shaderMatrix)
                fillPaint.shader = holoPrismGradient
                fillPaint.alpha = (strength * 170).toInt().coerceIn(0, 195)
                canvas.drawRect(rect, fillPaint)
                fillPaint.shader = null
                fillPaint.alpha = 255
                canvas.restore()

                strokePaint.shader = holoPrismGradient
                strokePaint.alpha = (strength * 225).toInt().coerceIn(0, 235)
                strokePaint.strokeWidth = 1.4f * density
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            TouchEffectVisualStyle.MAGNETIC_ORBIT -> {
                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 46).toInt().coerceIn(0, 62), 56, 189, 248)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
                strokePaint.shader = null
                strokePaint.strokeWidth = 1.1f * density
                strokePaint.color = Color.argb((strength * 160).toInt().coerceIn(0, 180), 192, 132, 252)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
            }

            TouchEffectVisualStyle.EMBER_GLOW -> {
                canvas.save()
                clipKeyRect(canvas, rect, cornerRadius)
                fillPaint.shader = null
                fillPaint.color = Color.argb((strength * 105).toInt().coerceIn(0, 130), 245, 158, 11)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)

                // Warm golden core inside key
                workRect.set(
                    rect.centerX() - rect.width() * 0.34f,
                    rect.centerY() - rect.height() * 0.32f,
                    rect.centerX() + rect.width() * 0.34f,
                    rect.centerY() + rect.height() * 0.32f
                )
                fillPaint.color = Color.argb((strength * 125).toInt().coerceIn(0, 145), 253, 224, 71)
                canvas.drawOval(workRect, fillPaint)
                canvas.restore()

                strokePaint.shader = null
                strokePaint.strokeWidth = 1.2f * density
                strokePaint.color = Color.argb((strength * 185).toInt().coerceIn(0, 200), 251, 191, 36)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
            }

            TouchEffectVisualStyle.PIXEL_BURST -> {
                fillPaint.shader = null
                val flash = (1f - progress * 2.2f).coerceIn(0f, 1f)
                if (flash > 0.01f) {
                    fillPaint.color = Color.argb((flash * glowIntensity * 86).toInt().coerceIn(0, 100), 0, 245, 212)
                    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
                }
            }

            else -> Unit
        }
    }

    fun drawOverlays(
        canvas: Canvas,
        effect: TouchTypingEffect,
        glowIntensity: Float,
        nowMs: Long
    ) {
        if (!effect.isSpecialEffect) return
        val style = effect.visualStyle
        if (style != TouchEffectVisualStyle.AURORA_RIPPLE &&
            style != TouchEffectVisualStyle.MAGNETIC_ORBIT &&
            style != TouchEffectVisualStyle.EMBER_GLOW &&
            style != TouchEffectVisualStyle.PIXEL_BURST
        ) {
            return
        }

        val glowScale = glowIntensity.coerceIn(0.4f, 1.15f)
        for (slot in slots) {
            if (!slot.active) continue
            val progress = computeNormalizedProgress(style, slot, nowMs)
            if (progress >= 1f) continue
            val strength = computeStrengthEnvelope(style, slot, nowMs) * glowScale
            if (strength <= 0.01f) continue

            when (style) {
                TouchEffectVisualStyle.AURORA_RIPPLE -> {
                    val cx = slot.cx
                    val cy = slot.cy
                    val maxRadius = max(slot.width, slot.height) * 1.38f
                    val ease1 = easeOutQuad(progress)
                    val r1 = 8f * density + ease1 * maxRadius
                    strokePaint.shader = null
                    strokePaint.strokeWidth = (3.4f * (1f - ease1 * 0.55f) + 1.1f) * density
                    strokePaint.color = Color.argb((strength * 195).toInt().coerceIn(0, 215), 56, 189, 248)
                    canvas.drawCircle(cx, cy, r1, strokePaint)

                    // Delayed secondary purple ring for aurora depth
                    val p2 = ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    if (p2 > 0.01f) {
                        val ease2 = easeOutQuad(p2)
                        val r2 = 6f * density + ease2 * (maxRadius * 0.85f)
                        strokePaint.strokeWidth = (2.6f * (1f - ease2 * 0.5f) + 0.9f) * density
                        strokePaint.color = Color.argb((strength * (1f - p2 * 0.5f) * 185).toInt().coerceIn(0, 200), 168, 85, 247)
                        canvas.drawCircle(cx, cy, r2, strokePaint)
                    }
                }

                TouchEffectVisualStyle.MAGNETIC_ORBIT -> {
                    val cx = slot.cx
                    val cy = slot.cy
                    val rx = slot.width * 0.62f
                    val ry = slot.height * 0.72f
                    val spin = (nowMs - slot.pressedAtMs).toFloat() * 0.0085f
                    fillPaint.shader = null
                    val count = 5
                    for (idx in 0 until count) {
                        val angle = spin + idx * ((2.0 * PI) / count).toFloat()
                        val px = cx + cos(angle) * rx
                        val py = cy + sin(angle) * ry
                        val rDot = (2.3f + (idx % 2) * 0.8f) * density * (0.45f + 0.55f * strength)
                        val isCyan = idx % 2 == 0
                        fillPaint.color = if (isCyan) {
                            Color.argb((strength * 230).toInt().coerceIn(0, 240), 56, 189, 248)
                        } else {
                            Color.argb((strength * 220).toInt().coerceIn(0, 230), 192, 132, 252)
                        }
                        canvas.drawCircle(px, py, rDot, fillPaint)
                    }
                }

                TouchEffectVisualStyle.EMBER_GLOW -> {
                    // Subtle 4 golden-amber motes drifting softly upward above the keycap
                    val cx = slot.cx
                    val topY = slot.top + slot.height * 0.20f
                    val travel = easeOutQuad(progress) * (slot.height * 0.85f)
                    fillPaint.shader = null
                    for (m in 0 until 4) {
                        val offsetRatio = (m - 1.5f) * 0.24f
                        val mx = cx + slot.width * offsetRatio + sin(progress * 5f + m) * 2.4f * density
                        val my = topY - travel * (0.65f + (m % 2) * 0.35f)
                        val dotR = (1.9f + (m % 2) * 0.7f) * density * (0.4f + 0.6f * (1f - progress))
                        fillPaint.color = if (m % 2 == 0) {
                            Color.argb((strength * 215).toInt().coerceIn(0, 225), 255, 209, 102)
                        } else {
                            Color.argb((strength * 195).toInt().coerceIn(0, 210), 255, 158, 0)
                        }
                        canvas.drawCircle(mx, my, dotR, fillPaint)
                    }
                }

                TouchEffectVisualStyle.PIXEL_BURST -> {
                    // 8 crisp digital square pixels scattering cleanly outward from the pressed key
                    val cx = slot.cx
                    val cy = slot.cy
                    val burst = easeOutQuad(progress)
                    val maxDist = max(slot.width, slot.height) * 0.85f
                    val alphaInt = ((1f - progress) * glowScale * 240).toInt().coerceIn(0, 245)
                    val boxSize = (3.3f * (1f - progress * 0.55f)).coerceAtLeast(1.1f) * density
                    for (p in 0 until 8) {
                        val angle = ((p * 45f) + (slot.seed % 23)) * (PI / 180.0)
                        val dist = (slot.width * 0.28f) + burst * maxDist * (0.72f + (p % 3) * 0.16f)
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat()
                        pixelPaint.color = when (p % 4) {
                            0 -> Color.argb(alphaInt, 0, 245, 212)
                            1 -> Color.argb(alphaInt, 56, 189, 248)
                            2 -> Color.argb(alphaInt, 244, 114, 182)
                            else -> Color.argb(alphaInt, 250, 204, 21)
                        }
                        pixelRect.set(px - boxSize, py - boxSize, px + boxSize, py + boxSize)
                        canvas.drawRect(pixelRect, pixelPaint)
                    }
                }

                else -> Unit
            }
        }
    }

    private fun findSlot(keyId: String): KeyAnimSlot? = slotPool.findSlot(keyId)

    private fun clipKeyRect(canvas: Canvas, rect: RectF, cornerRadius: Float) {
        clipPath.reset()
        clipPath.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        canvas.clipPath(clipPath)
    }

    private fun computeNormalizedProgress(style: TouchEffectVisualStyle, slot: KeyAnimSlot, nowMs: Long): Float {
        val released = slot.releasedAtMs
        return if (released == null) {
            val heldElapsed = (nowMs - slot.pressedAtMs).coerceAtLeast(0L).toFloat()
            val settle = heldSettleDurationMs(style).toFloat()
            (heldElapsed / settle).coerceIn(0f, 0.88f)
        } else {
            val relElapsed = (nowMs - released).coerceAtLeast(0L).toFloat()
            val decay = releaseDecayDurationMs(style).toFloat()
            (relElapsed / decay).coerceIn(0f, 1f)
        }
    }

    private fun computeStrengthEnvelope(style: TouchEffectVisualStyle, slot: KeyAnimSlot, nowMs: Long): Float {
        val released = slot.releasedAtMs
        return if (released == null) {
            // While held, fade gentle particle/glow motion down after press settle
            val heldMs = (nowMs - slot.pressedAtMs).coerceAtLeast(0L).toFloat()
            val settle = heldSettleDurationMs(style).toFloat()
            (1f - (heldMs / (settle * 1.15f))).coerceIn(0.18f, 1f)
        } else {
            val relElapsed = (nowMs - released).coerceAtLeast(0L).toFloat()
            val decay = releaseDecayDurationMs(style).toFloat()
            val lin = (1f - relElapsed / decay).coerceIn(0f, 1f)
            lin * lin * (2f - lin)
        }
    }

    companion object {
        const val MAX_ACTIVE_KEYS = 6

        fun isSpecialStyle(style: TouchEffectVisualStyle): Boolean = when (style) {
            TouchEffectVisualStyle.AURORA_RIPPLE,
            TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
            TouchEffectVisualStyle.JELLY_FLEX,
            TouchEffectVisualStyle.ELECTRIC_TRACE,
            TouchEffectVisualStyle.INK_BLOOM,
            TouchEffectVisualStyle.HOLO_PRISM,
            TouchEffectVisualStyle.MAGNETIC_ORBIT,
            TouchEffectVisualStyle.EMBER_GLOW,
            TouchEffectVisualStyle.SOFT_SPRING,
            TouchEffectVisualStyle.PIXEL_BURST -> true
            else -> false
        }

        fun heldSettleDurationMs(style: TouchEffectVisualStyle): Long = when (style) {
            TouchEffectVisualStyle.SOFT_SPRING -> 90L
            TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> 240L
            TouchEffectVisualStyle.JELLY_FLEX -> 160L
            TouchEffectVisualStyle.ELECTRIC_TRACE -> 260L
            TouchEffectVisualStyle.PIXEL_BURST -> 280L
            else -> 420L
        }

        fun releaseDecayDurationMs(style: TouchEffectVisualStyle): Long = when (style) {
            TouchEffectVisualStyle.SOFT_SPRING -> 320L
            TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> 280L
            TouchEffectVisualStyle.JELLY_FLEX -> 440L
            TouchEffectVisualStyle.ELECTRIC_TRACE -> 340L
            TouchEffectVisualStyle.INK_BLOOM -> 460L
            TouchEffectVisualStyle.HOLO_PRISM -> 420L
            TouchEffectVisualStyle.AURORA_RIPPLE -> 520L
            TouchEffectVisualStyle.MAGNETIC_ORBIT -> 540L
            TouchEffectVisualStyle.EMBER_GLOW -> 480L
            TouchEffectVisualStyle.PIXEL_BURST -> 400L
            else -> 0L
        }

        fun computeTransformValues(
            style: TouchEffectVisualStyle,
            pressedAtMs: Long,
            releasedAtMs: Long?,
            nowMs: Long,
            out: KeyVisualTransform
        ) {
            out.reset()
            when (style) {
                TouchEffectVisualStyle.SOFT_SPRING -> {
                    val pressT = ((nowMs - pressedAtMs).coerceAtLeast(0L) / 70f).coerceIn(0f, 1f)
                    if (releasedAtMs == null) {
                        val s = 1f - 0.10f * easeOutQuad(pressT)
                        out.scaleX = s
                        out.scaleY = s
                        out.hasTransform = true
                    } else {
                        val decay = releaseDecayDurationMs(style).toFloat()
                        val relMs = (nowMs - releasedAtMs).coerceAtLeast(0L).toFloat()
                        if (relMs >= decay) return
                        val t = (relMs / decay).coerceIn(0f, 1f)
                        val springOffset = -0.10f * exp(-6.2f * t) * cos(11.5f * t)
                        val s = (1f + springOffset).coerceIn(0.88f, 1.05f)
                        out.scaleX = s
                        out.scaleY = s
                        out.hasTransform = true
                    }
                }

                TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> {
                    val pressT = ((nowMs - pressedAtMs).coerceAtLeast(0L) / 75f).coerceIn(0f, 1f)
                    if (releasedAtMs == null) {
                        val s = 1f - 0.055f * easeOutQuad(pressT)
                        out.scaleX = s
                        out.scaleY = s
                        out.hasTransform = true
                    } else {
                        val decay = releaseDecayDurationMs(style).toFloat()
                        val relMs = (nowMs - releasedAtMs).coerceAtLeast(0L).toFloat()
                        if (relMs >= decay) return
                        val t = (relMs / decay).coerceIn(0f, 1f)
                        val s = 0.945f + 0.055f * easeOutQuad(t)
                        out.scaleX = s
                        out.scaleY = s
                        out.hasTransform = true
                    }
                }

                TouchEffectVisualStyle.JELLY_FLEX -> {
                    val pressT = ((nowMs - pressedAtMs).coerceAtLeast(0L) / 85f).coerceIn(0f, 1f)
                    if (releasedAtMs == null) {
                        val ease = easeOutQuad(pressT)
                        out.scaleX = 1f + 0.07f * ease
                        out.scaleY = 1f - 0.12f * ease
                        out.skewX = 0.03f * ease
                        out.hasTransform = true
                    } else {
                        val decay = releaseDecayDurationMs(style).toFloat()
                        val relMs = (nowMs - releasedAtMs).coerceAtLeast(0L).toFloat()
                        if (relMs >= decay) return
                        val t = (relMs / decay).coerceIn(0f, 1f)
                        val env = exp(-5.6f * t)
                        val wave = cos(14.5f * t)
                        out.scaleX = (1f + 0.07f * env * wave).coerceIn(0.90f, 1.10f)
                        out.scaleY = (1f - 0.12f * env * wave).coerceIn(0.85f, 1.10f)
                        out.skewX = (0.035f * env * sin(12f * t)).coerceIn(-0.06f, 0.06f)
                        out.hasTransform = true
                    }
                }

                else -> Unit
            }
        }

        private fun easeOutQuad(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            return 1f - (1f - c) * (1f - c)
        }
    }
}
