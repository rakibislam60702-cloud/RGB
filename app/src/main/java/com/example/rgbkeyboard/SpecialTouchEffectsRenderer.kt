package com.example.rgbkeyboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.model.KeyDeformMode
import com.example.model.SpecialEffectBehavior
import com.example.model.SpecialEffectSpec
import com.example.model.SpecialEffectsCatalog
import com.example.model.TouchTypingEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Reusable keycap transform output — mutated in place to avoid per-frame allocations.
 */
data class SpecialTouchKeyTransform(
    var scaleX: Float = 1f,
    var scaleY: Float = 1f,
    var skewX: Float = 0f
) {
    val hasTransform: Boolean
        get() = scaleX != 1f || scaleY != 1f || skewX != 0f

    fun reset() {
        scaleX = 1f
        scaleY = 1f
        skewX = 0f
    }
}

/**
 * Fixed-capacity slot pool (pure JVM — unit-testable without Android dependencies).
 * Supports up to 8 concurrent rapid key presses, storing the exact touch coordinates
 * so animations always radiate from the user's real finger position across the keyboard.
 */
class SpecialTouchSlotPool(private val capacity: Int = MAX_ACTIVE_KEYS) {

    class KeyAnimSlot {
        var active: Boolean = false
        var keyId: String = ""
        var pressedAtMs: Long = 0L
        var releasedAtMs: Long = -1L
        var held: Boolean = false
        var left: Float = 0f
        var top: Float = 0f
        var right: Float = 0f
        var bottom: Float = 0f
        var touchX: Float = 0f
        var touchY: Float = 0f
        var cornerRadius: Float = 0f
        var rowIndex: Int = 0
        var colIndex: Int = 0
        var seed: Int = 0

        val centerX: Float get() = (left + right) * 0.5f
        val centerY: Float get() = (top + bottom) * 0.5f
        val width: Float get() = right - left
        val height: Float get() = bottom - top

        fun reset() {
            active = false
            keyId = ""
            pressedAtMs = 0L
            releasedAtMs = -1L
            held = false
            left = 0f
            top = 0f
            right = 0f
            bottom = 0f
            touchX = 0f
            touchY = 0f
            cornerRadius = 0f
            rowIndex = 0
            colIndex = 0
            seed = 0
        }
    }

    val slots: Array<KeyAnimSlot> = Array(capacity) { KeyAnimSlot() }
    private var nextSeed = 1

    fun onKeyDown(
        keyId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        cornerRadius: Float,
        rowIndex: Int,
        colIndex: Int,
        nowMs: Long,
        touchX: Float = (left + right) * 0.5f,
        touchY: Float = (top + bottom) * 0.5f
    ) {
        var target: KeyAnimSlot? = null
        for (i in slots.indices) {
            if (slots[i].active && slots[i].keyId == keyId) {
                target = slots[i]
                break
            }
        }
        if (target == null) {
            for (i in slots.indices) {
                if (!slots[i].active) {
                    target = slots[i]
                    break
                }
            }
        }
        if (target == null) {
            var oldest = slots[0]
            for (i in 1 until slots.size) {
                if (slots[i].pressedAtMs < oldest.pressedAtMs) {
                    oldest = slots[i]
                }
            }
            target = oldest
        }
        target.active = true
        target.keyId = keyId
        target.pressedAtMs = nowMs
        target.releasedAtMs = -1L
        target.held = true
        target.left = left
        target.top = top
        target.right = right
        target.bottom = bottom
        target.touchX = touchX
        target.touchY = touchY
        target.cornerRadius = cornerRadius
        target.rowIndex = rowIndex
        target.colIndex = colIndex
        target.seed = nextSeed++
    }

    fun onKeyRelease(keyId: String, nowMs: Long) {
        for (i in slots.indices) {
            val slot = slots[i]
            if (slot.active && slot.keyId == keyId && slot.held) {
                slot.held = false
                slot.releasedAtMs = nowMs
            }
        }
    }

    fun onCancelAll(nowMs: Long) {
        for (i in slots.indices) {
            val slot = slots[i]
            if (slot.active && slot.held) {
                slot.held = false
                slot.releasedAtMs = nowMs
            }
        }
    }

    fun clearAll() {
        for (i in slots.indices) {
            slots[i].reset()
        }
    }

    fun findSlot(keyId: String): KeyAnimSlot? {
        for (i in slots.indices) {
            val s = slots[i]
            if (s.active && s.keyId == keyId) return s
        }
        return null
    }

    fun activeCount(): Int {
        var count = 0
        for (i in slots.indices) {
            if (slots[i].active) count++
        }
        return count
    }

    fun hasActive(durationMs: Long, nowMs: Long): Boolean {
        for (i in slots.indices) {
            val s = slots[i]
            if (!s.active) continue
            if (s.held || (nowMs - s.releasedAtMs) < durationMs) {
                return true
            }
        }
        return false
    }

    fun pruneExpired(durationMs: Long, nowMs: Long) {
        for (i in slots.indices) {
            val s = slots[i]
            if (!s.active) continue
            if (!s.held && (nowMs - s.releasedAtMs) >= durationMs) {
                s.reset()
            }
        }
    }

    companion object {
        const val MAX_ACTIVE_KEYS = 8

        /**
         * Pure-JVM keycap deformation calculation shared with tests and the live keyboard renderer.
         */
        fun computeDeform(
            mode: KeyDeformMode,
            held: Boolean,
            heldMs: Long,
            releasedMs: Long,
            out: SpecialTouchKeyTransform
        ) {
            out.reset()
            when (mode) {
                KeyDeformMode.NONE -> Unit
                KeyDeformMode.SOFT_SPRING -> {
                    if (held) {
                        val pt = (heldMs / 65f).coerceIn(0f, 1f)
                        val s = 1f - 0.11f * (1f - (1f - pt) * (1f - pt))
                        out.scaleX = s
                        out.scaleY = s
                    } else {
                        val t = (releasedMs / 460f).coerceIn(0f, 1f)
                        val spring = -0.11f * exp(-6.2f * t) * cos(11.5f * t)
                        val s = (1f + spring).coerceIn(0.87f, 1.05f)
                        out.scaleX = s
                        out.scaleY = s
                    }
                }
                KeyDeformMode.GLASS_DIP -> {
                    if (held) {
                        val pt = (heldMs / 55f).coerceIn(0f, 1f)
                        val s = 1f - 0.06f * (1f - (1f - pt) * (1f - pt))
                        out.scaleX = s
                        out.scaleY = s
                    } else {
                        val t = (releasedMs / 360f).coerceIn(0f, 1f)
                        val ease = 1f - (1f - t) * (1f - t)
                        val s = (0.94f + 0.06f * ease).coerceIn(0.94f, 1.0f)
                        out.scaleX = s
                        out.scaleY = s
                    }
                }
                KeyDeformMode.JELLY_FLEX -> {
                    if (held) {
                        val pt = (heldMs / 75f).coerceIn(0f, 1f)
                        val e = 1f - (1f - pt) * (1f - pt)
                        out.scaleX = 1f + 0.08f * e
                        out.scaleY = 1f - 0.12f * e
                        out.skewX = 0.03f * e
                    } else {
                        val t = (releasedMs / 540f).coerceIn(0f, 1f)
                        val env = exp(-5.4f * t)
                        val wave = cos(14.0f * t)
                        out.scaleX = (1f + 0.08f * env * wave).coerceIn(0.90f, 1.11f)
                        out.scaleY = (1f - 0.12f * env * wave).coerceIn(0.84f, 1.11f)
                        out.skewX = (0.035f * env * sin(12.0f * t)).coerceIn(-0.06f, 0.06f)
                    }
                }
                KeyDeformMode.IMPACT_PUNCH -> {
                    if (held) {
                        val pt = (heldMs / 45f).coerceIn(0f, 1f)
                        val s = 1f - 0.09f * (1f - (1f - pt) * (1f - pt))
                        out.scaleX = s
                        out.scaleY = s
                    } else {
                        val t = (releasedMs / 320f).coerceIn(0f, 1f)
                        val env = exp(-7.5f * t)
                        val s = (1f + 0.06f * env * sin(12.0f * t)).coerceIn(0.91f, 1.06f)
                        out.scaleX = s
                        out.scaleY = s
                    }
                }
            }
        }
    }
}

/**
 * High-performance hardware-friendly canvas renderer for all 70 VIP Special Effects.
 *
 * Key design principles:
 * - Zero heap allocations in `drawInsideKeycap` / `drawOverlays` (all Paint/Path/RectF reused).
 * - Actual touch-point origin `(slot.touchX, slot.touchY)` across full keyboard `(surfaceWidth, surfaceHeight)`.
 * - 35 genuinely distinct animation behaviors parameterized per effect via [SpecialEffectsCatalog].
 * - Preserves crisp key label readability with restrained alpha and clean glow attenuation.
 * - Stops completely after each press expires (zero idle CPU/GPU cost).
 */
class SpecialTouchEffectsRenderer(private val density: Float) {

    class KeyVisualTransform(
        var scaleX: Float = 1f,
        var scaleY: Float = 1f,
        var skewX: Float = 0f
    ) {
        val hasTransform: Boolean
            get() = scaleX != 1f || scaleY != 1f || skewX != 0f

        fun reset() {
            scaleX = 1f
            scaleY = 1f
            skewX = 0f
        }
    }

    private val tempTransform = SpecialTouchKeyTransform()
    private val pool = SpecialTouchSlotPool(SpecialTouchSlotPool.MAX_ACTIVE_KEYS)

    // Pre-allocated reusable drawing primitives
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val workPath = Path()
    private val workPath2 = Path()
    private val workRect = RectF()
    private val workMatrix = Matrix()

    fun onKeyDown(
        keyId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        cornerRadius: Float,
        rowIndex: Int,
        colIndex: Int,
        nowMs: Long,
        touchX: Float = (left + right) * 0.5f,
        touchY: Float = (top + bottom) * 0.5f
    ) {
        pool.onKeyDown(keyId, left, top, right, bottom, cornerRadius, rowIndex, colIndex, nowMs, touchX, touchY)
    }

    fun onKeyRelease(keyId: String, nowMs: Long) {
        pool.onKeyRelease(keyId, nowMs)
    }

    fun onCancelAll(nowMs: Long) {
        pool.onCancelAll(nowMs)
    }

    fun clearAll() {
        pool.clearAll()
    }

    fun hasActiveAnimations(effect: TouchTypingEffect, nowMs: Long): Boolean {
        if (!effect.isSpecialEffect) return false
        return pool.hasActive(SpecialEffectsCatalog.specFor(effect).durationMs, nowMs)
    }

    fun pruneExpired(effect: TouchTypingEffect, nowMs: Long) {
        if (!effect.isSpecialEffect) {
            if (pool.activeCount() > 0) pool.clearAll()
            return
        }
        pool.pruneExpired(SpecialEffectsCatalog.specFor(effect).durationMs, nowMs)
    }

    fun computeKeyTransform(
        keyId: String,
        effect: TouchTypingEffect,
        nowMs: Long,
        out: KeyVisualTransform
    ) {
        out.reset()
        if (!effect.isSpecialEffect) return
        val slot = pool.findSlot(keyId) ?: return
        val spec = SpecialEffectsCatalog.specFor(effect)
        val heldMs = (nowMs - slot.pressedAtMs).coerceAtLeast(0L)
        val releasedMs = if (slot.held) 0L else (nowMs - slot.releasedAtMs).coerceAtLeast(0L)
        SpecialTouchSlotPool.computeDeform(spec.deformMode, slot.held, heldMs, releasedMs, tempTransform)
        out.scaleX = tempTransform.scaleX
        out.scaleY = tempTransform.scaleY
        out.skewX = tempTransform.skewX
    }

    /**
     * Subtle keycap-local illumination clipped inside the pressed key so text stays crisp.
     */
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
        val slot = pool.findSlot(keyId) ?: return
        val spec = SpecialEffectsCatalog.specFor(effect)
        val duration = spec.durationMs
        val elapsed = (nowMs - slot.pressedAtMs).coerceAtLeast(0L)
        val releaseElapsed = if (slot.held) 0L else (nowMs - slot.releasedAtMs).coerceAtLeast(0L)
        val strength = if (slot.held) 1f else {
            val t = (releaseElapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            (1f - t) * (1f - t)
        }
        if (strength <= 0.01f) return

        val intensity = glowIntensity.coerceIn(0.45f, 1.35f)
        val c1 = effect.primaryHex.toInt()
        val c2 = effect.secondaryHex.toInt()
        val c3 = spec.tertiaryHex.toInt()
        val progress = ((elapsed.toFloat() * spec.speedScale) / duration.toFloat()).coerceIn(0f, 1f)

        workPath.reset()
        workPath.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        val save = canvas.save()
        canvas.clipPath(workPath)
        try {
            // Soft inner wash tuned so legends remain 100% readable
            fillPaint.shader = null
            fillPaint.color = withAlpha(c1, (0.24f * strength * intensity).coerceIn(0f, 0.42f))
            canvas.drawRect(rect, fillPaint)

            // Crisp diagonal sheen for Liquid Glass / Prism / Aurora
            if (spec.deformMode == KeyDeformMode.GLASS_DIP || spec.deformMode == KeyDeformMode.JELLY_FLEX) {
                val band = rect.width() * 0.55f
                val sx = rect.left - band + (rect.width() + band * 2f) * progress
                workPath2.reset()
                workPath2.moveTo(sx, rect.top)
                workPath2.lineTo(sx + band * 0.55f, rect.top)
                workPath2.lineTo(sx + band * 0.15f, rect.bottom)
                workPath2.lineTo(sx - band * 0.40f, rect.bottom)
                workPath2.close()
                fillPaint.color = withAlpha(c3, (0.34f * strength * intensity).coerceIn(0f, 0.52f))
                canvas.drawPath(workPath2, fillPaint)
            }

            // Inner glowing border rim
            strokePaint.shader = null
            strokePaint.strokeWidth = 1.4f * density
            strokePaint.color = withAlpha(c2, (0.62f * strength * intensity).coerceIn(0f, 0.85f))
            workRect.set(rect)
            workRect.inset(0.8f * density, 0.8f * density)
            canvas.drawRoundRect(workRect, cornerRadius, cornerRadius, strokePaint)
        } finally {
            canvas.restoreToCount(save)
        }
    }

    /**
     * Renders keyboard-wide effects originating at each active touch point `(slot.touchX, slot.touchY)`.
     */
    fun drawOverlays(
        canvas: Canvas,
        effect: TouchTypingEffect,
        glowIntensity: Float,
        nowMs: Long,
        surfaceWidth: Float = 0f,
        surfaceHeight: Float = 0f
    ) {
        if (!effect.isSpecialEffect) return
        val spec = SpecialEffectsCatalog.specFor(effect)
        val duration = spec.durationMs
        val intensity = glowIntensity.coerceIn(0.45f, 1.35f)
        val c1 = effect.primaryHex.toInt()
        val c2 = effect.secondaryHex.toInt()
        val c3 = spec.tertiaryHex.toInt()

        val kbW = if (surfaceWidth > 1f) surfaceWidth else canvas.width.toFloat().coerceAtLeast(1f)
        val kbH = if (surfaceHeight > 1f) surfaceHeight else canvas.height.toFloat().coerceAtLeast(1f)
        val maxSpan = hypot(kbW, kbH) * 0.55f * spec.spreadRadiusFactor

        for (i in pool.slots.indices) {
            val slot = pool.slots[i]
            if (!slot.active) continue
            val releaseElapsed = if (slot.held) 0L else (nowMs - slot.releasedAtMs).coerceAtLeast(0L)
            if (!slot.held && releaseElapsed >= duration) continue

            val totalElapsed = (nowMs - slot.pressedAtMs).coerceAtLeast(0L)
            val p = ((totalElapsed.toFloat() * spec.speedScale) / duration.toFloat()).coerceIn(0f, 1f)
            val fade = if (slot.held) 1f else {
                val rt = (releaseElapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                (1f - rt) * (1f - rt * 0.45f)
            }
            val ox = slot.touchX
            val oy = slot.touchY
            val seedPhase = ((slot.seed * 73 + spec.variantSeed * 19) % 360) * (PI.toFloat() / 180f)

            drawBehavior(
                canvas = canvas,
                behavior = spec.behavior,
                spec = spec,
                ox = ox,
                oy = oy,
                kbW = kbW,
                kbH = kbH,
                maxSpan = maxSpan,
                p = p,
                fade = (fade * intensity).coerceIn(0f, 1.25f),
                seedPhase = seedPhase,
                c1 = c1,
                c2 = c2,
                c3 = c3
            )
        }
        fillPaint.shader = null
        strokePaint.shader = null
    }

    private fun drawBehavior(
        canvas: Canvas,
        behavior: SpecialEffectBehavior,
        spec: SpecialEffectSpec,
        ox: Float,
        oy: Float,
        kbW: Float,
        kbH: Float,
        maxSpan: Float,
        p: Float,
        fade: Float,
        seedPhase: Float,
        c1: Int,
        c2: Int,
        c3: Int
    ) {
        val alphaScale = fade.coerceIn(0f, 1f)
        when (behavior) {
            // 1. FIRE & FLAME
            SpecialEffectBehavior.FLAME_PLUME -> {
                val count = spec.particleCount.coerceIn(6, 20)
                for (k in 0 until count) {
                    val norm = (k.toFloat() / count) - 0.5f
                    val spreadX = norm * maxSpan * 0.42f * (0.4f + p * 0.8f)
                    val sway = sin(p * 9f + k * 1.4f + seedPhase) * 9f * density
                    val rise = (p * kbH * 0.82f) * (0.6f + hash01(k + spec.variantSeed) * 0.65f)
                    val bx = ox + spreadX + sway
                    val by = oy - rise
                    val r = (12f + (1f - p) * 18f) * density * (0.65f + hash01(k * 3 + spec.variantSeed) * 0.55f)
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.34f * alphaScale * (1f - p * 0.7f))
                    canvas.drawCircle(bx, by, r, fillPaint)
                    fillPaint.color = withAlpha(c3, 0.52f * alphaScale * (1f - p * 0.8f))
                    canvas.drawCircle(bx, by - r * 0.25f, r * 0.45f, fillPaint)
                }
            }
            SpecialEffectBehavior.EMBER_FOUNTAIN -> {
                val count = spec.particleCount.coerceIn(8, 28)
                for (k in 0 until count) {
                    val h1 = hash01(k + spec.variantSeed)
                    val h2 = hash01(k * 7 + spec.variantSeed)
                    val vx = (h1 - 0.5f) * kbW * 0.85f * spec.spreadRadiusFactor
                    val vy = -(kbH * (0.65f + h2 * 0.9f))
                    val t = p * 1.05f
                    val px = ox + vx * t
                    val py = oy + vy * t + 0.5f * kbH * 1.9f * t * t
                    val r = (2.2f + (1f - p) * 3.8f) * density
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.85f * alphaScale)
                    canvas.drawCircle(px, py, r, fillPaint)
                    strokePaint.strokeWidth = 1.6f * density
                    strokePaint.color = withAlpha(c2, 0.48f * alphaScale)
                    canvas.drawLine(px, py, px - vx * 0.06f, py - (vy + kbH * 1.9f * t) * 0.05f, strokePaint)
                }
            }
            SpecialEffectBehavior.MAGMA_RING -> {
                val rings = spec.ringCount.coerceIn(1, 5)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.14f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    val col = if (rIdx % 2 == 0) c1 else c2
                    strokePaint.strokeWidth = (5.5f - rp * 3.5f).coerceAtLeast(1.2f) * density
                    strokePaint.color = withAlpha(col, (1f - rp) * 0.78f * alphaScale)
                    canvas.drawCircle(ox, oy, rad, strokePaint)
                    // Jagged lava glow core
                    strokePaint.strokeWidth = 1.8f * density
                    strokePaint.color = withAlpha(c3, (1f - rp) * 0.65f * alphaScale)
                    drawJaggedCircle(canvas, ox, oy, rad, 18, 6f * density * (1f - rp * 0.5f), seedPhase + rIdx)
                }
            }
            SpecialEffectBehavior.DRAGON_BREATH -> {
                val reach = kbW * 0.92f * p * spec.spreadRadiusFactor
                val halfH = (18f + p * 44f) * density
                for (dir in -1..1 step 2) {
                    val endX = ox + dir * reach
                    workPath.reset()
                    workPath.moveTo(ox, oy - 6f * density)
                    workPath.quadTo(ox + dir * reach * 0.5f, oy - halfH * 0.9f, endX, oy - halfH * 0.25f)
                    workPath.lineTo(endX, oy + halfH * 0.25f)
                    workPath.quadTo(ox + dir * reach * 0.5f, oy + halfH * 0.9f, ox, oy + 6f * density)
                    workPath.close()
                    fillPaint.color = withAlpha(c1, 0.28f * alphaScale * (1f - p * 0.6f))
                    canvas.drawPath(workPath, fillPaint)
                    strokePaint.strokeWidth = 2.4f * density
                    strokePaint.color = withAlpha(c3, 0.62f * alphaScale * (1f - p * 0.5f))
                    canvas.drawLine(ox, oy, endX, oy, strokePaint)
                }
            }
            SpecialEffectBehavior.SOLAR_CORONA -> {
                val rays = 12
                val inner = 10f * density + maxSpan * 0.20f * p
                val outer = inner + maxSpan * 0.72f * (0.3f + 0.7f * p)
                for (k in 0 until rays) {
                    val angle = seedPhase + (k.toFloat() / rays) * (2f * PI.toFloat()) + p * 0.5f
                    val len = outer * (0.7f + 0.35f * sin(k * 2.1f + p * 6f))
                    strokePaint.strokeWidth = ((if (k % 2 == 0) 3.4f else 1.8f) * (1f - p * 0.5f)) * density
                    strokePaint.color = withAlpha(if (k % 2 == 0) c2 else c3, 0.72f * alphaScale * (1f - p * 0.45f))
                    canvas.drawLine(ox + cos(angle) * inner, oy + sin(angle) * inner, ox + cos(angle) * len, oy + sin(angle) * len, strokePaint)
                }
                strokePaint.strokeWidth = 2.5f * density
                strokePaint.color = withAlpha(c1, 0.58f * alphaScale * (1f - p))
                canvas.drawCircle(ox, oy, maxSpan * 0.55f * p, strokePaint)
            }

            // 2. LIGHTNING & THUNDER
            SpecialEffectBehavior.LIGHTNING_BOLT -> {
                val branches = 5
                for (b in 0 until branches) {
                    val angle = seedPhase + (b.toFloat() / branches) * (2f * PI.toFloat())
                    val dist = maxSpan * (0.55f + 0.45f * p) * (0.7f + hash01(b + spec.variantSeed) * 0.45f)
                    val ex = ox + cos(angle) * dist
                    val ey = oy + sin(angle) * dist
                    drawBolt(canvas, ox, oy, ex, ey, 6, 13f * density, spec.variantSeed + b * 17, c1, c3, alphaScale * (1f - p * 0.55f))
                }
            }
            SpecialEffectBehavior.CROSS_ARC -> {
                val horiz = kbW * 0.92f * min(1f, p * 1.4f)
                val vert = kbH * 0.95f * min(1f, p * 1.4f)
                val a = alphaScale * (1f - p * 0.5f)
                drawBolt(canvas, max(0f, ox - horiz * 0.55f), oy, min(kbW, ox + horiz * 0.55f), oy, 8, 9f * density, spec.variantSeed + 3, c1, c3, a)
                drawBolt(canvas, ox, max(0f, oy - vert * 0.65f), ox, min(kbH, oy + vert * 0.65f), 5, 8f * density, spec.variantSeed + 19, c2, c3, a)
            }
            SpecialEffectBehavior.TESLA_RING -> {
                val rings = spec.ringCount.coerceIn(2, 5)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.12f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    strokePaint.strokeWidth = 3.2f * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.50f * alphaScale * (1f - rp))
                    drawJaggedCircle(canvas, ox, oy, rad, 22, 10f * density * (1f - rp * 0.4f), seedPhase + rIdx * 1.7f + p * 8f)
                    strokePaint.strokeWidth = 1.2f * density
                    strokePaint.color = withAlpha(c3, 0.85f * alphaScale * (1f - rp))
                    drawJaggedCircle(canvas, ox, oy, rad, 22, 10f * density * (1f - rp * 0.4f), seedPhase + rIdx * 1.7f + p * 8f)
                }
            }
            SpecialEffectBehavior.STORM_FLASH -> {
                val flash = exp(-6.5f * p)
                fillPaint.color = withAlpha(c1, 0.22f * flash * alphaScale)
                canvas.drawRect(0f, 0f, kbW, kbH, fillPaint)
                drawBolt(canvas, ox, 0f, ox + (hash01(spec.variantSeed) - 0.5f) * 60f * density, kbH, 7, 15f * density, spec.variantSeed + 7, c2, c3, alphaScale * (1f - p * 0.45f))
                drawBolt(canvas, ox, oy, ox + maxSpan * 0.7f * p, oy - kbH * 0.35f, 5, 10f * density, spec.variantSeed + 29, c1, c3, alphaScale * (1f - p * 0.6f))
                drawBolt(canvas, ox, oy, ox - maxSpan * 0.7f * p, oy + kbH * 0.30f, 5, 10f * density, spec.variantSeed + 41, c1, c3, alphaScale * (1f - p * 0.6f))
            }
            SpecialEffectBehavior.CHAIN_SPARK -> {
                val nodes = 6
                val span = kbW * 0.48f * spec.spreadRadiusFactor * (0.4f + 0.6f * p)
                var prevX = ox - span
                var prevY = oy
                for (n in 1..nodes) {
                    val t = n.toFloat() / nodes
                    val nx = (ox - span) + t * (span * 2f)
                    val ny = oy + sin(t * PI.toFloat() * 3f + seedPhase + p * 12f) * (24f * density)
                    drawBolt(canvas, prevX, prevY, nx, ny, 3, 7f * density, spec.variantSeed + n * 13, c1, c3, alphaScale * (1f - p * 0.5f))
                    fillPaint.color = withAlpha(c2, 0.75f * alphaScale * (1f - p * 0.6f))
                    canvas.drawCircle(nx, ny, 3.2f * density, fillPaint)
                    prevX = nx
                    prevY = ny
                }
            }

            // 3. AURORA & COSMIC
            SpecialEffectBehavior.AURORA_RIBBON -> {
                val bands = 3
                val a = alphaScale * (1f - p * 0.65f)
                for (b in 0 until bands) {
                    workPath.reset()
                    val baseY = oy + (b - 1) * 26f * density
                    val steps = 16
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps
                        val x = t * kbW
                        val wave = sin(t * 7f + p * 5f + b * 1.4f + seedPhase) * 22f * density
                        val falloff = (1f - abs(x - ox) / (kbW * 0.85f)).coerceIn(0.15f, 1f)
                        val y = baseY + wave * falloff
                        if (s == 0) workPath.moveTo(x, y) else workPath.lineTo(x, y)
                    }
                    strokePaint.strokeWidth = (16f - b * 3f) * density * (1f - p * 0.3f)
                    strokePaint.color = withAlpha(if (b == 0) c1 else if (b == 1) c2 else c3, 0.24f * a)
                    canvas.drawPath(workPath, strokePaint)
                }
            }
            SpecialEffectBehavior.NEBULA_SWIRL -> {
                val arms = 4
                val pts = 14
                for (arm in 0 until arms) {
                    workPath.reset()
                    val baseA = seedPhase + arm * (2f * PI.toFloat() / arms) + p * 3.8f
                    for (k in 0..pts) {
                        val t = k.toFloat() / pts
                        val r = maxSpan * t * (0.35f + 0.65f * p)
                        val ang = baseA + t * 2.8f
                        val x = ox + cos(ang) * r
                        val y = oy + sin(ang) * r * 0.72f
                        if (k == 0) workPath.moveTo(x, y) else workPath.lineTo(x, y)
                    }
                    strokePaint.strokeWidth = (4.5f * (1f - p * 0.4f)) * density
                    strokePaint.color = withAlpha(if (arm % 2 == 0) c1 else c2, 0.56f * alphaScale * (1f - p * 0.5f))
                    canvas.drawPath(workPath, strokePaint)
                }
                val stars = spec.particleCount.coerceIn(8, 20)
                for (s in 0 until stars) {
                    val ang = seedPhase + s * 0.85f + p * 2.2f
                    val r = maxSpan * hash01(s + spec.variantSeed) * (0.3f + 0.7f * p)
                    fillPaint.color = withAlpha(c3, 0.72f * alphaScale * (1f - p * 0.6f))
                    canvas.drawCircle(ox + cos(ang) * r, oy + sin(ang) * r * 0.72f, 2.2f * density, fillPaint)
                }
            }
            SpecialEffectBehavior.METEOR_STREAK -> {
                val meteors = 4
                for (m in 0 until meteors) {
                    val offset = (m - 1.5f) * 34f * density
                    val progress = (p * 1.25f - m * 0.1f).coerceIn(0f, 1f)
                    if (progress <= 0f) continue
                    val travel = kbW * 0.85f * progress
                    val hx = ox - kbW * 0.35f + travel + offset * 0.4f
                    val hy = oy - kbH * 0.45f + travel * 0.42f + offset * 0.25f
                    val tx = hx - 68f * density
                    val ty = hy - 29f * density
                    strokePaint.strokeWidth = 3.2f * density
                    strokePaint.color = withAlpha(if (m % 2 == 0) c1 else c2, 0.68f * alphaScale * (1f - progress * 0.6f))
                    canvas.drawLine(tx, ty, hx, hy, strokePaint)
                    fillPaint.color = withAlpha(c3, 0.90f * alphaScale * (1f - progress * 0.5f))
                    canvas.drawCircle(hx, hy, 3.6f * density, fillPaint)
                }
            }
            SpecialEffectBehavior.GRAVITY_WELL -> {
                val rings = spec.ringCount.coerceIn(3, 5)
                for (rIdx in 0 until rings) {
                    val rp = (1f - ((p + rIdx * 0.22f) % 1f))
                    val rad = maxSpan * 0.85f * rp
                    strokePaint.strokeWidth = (2.6f + (1f - rp) * 2.2f) * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.62f * alphaScale * (1f - p * 0.6f))
                    canvas.drawCircle(ox, oy, rad, strokePaint)
                }
                fillPaint.color = withAlpha(c3, 0.28f * alphaScale * (1f - p * 0.7f))
                canvas.drawCircle(ox, oy, 16f * density * (1f - p * 0.4f), fillPaint)
            }
            SpecialEffectBehavior.STARBURST_NOVA -> {
                val stars = spec.particleCount.coerceIn(10, 24)
                strokePaint.strokeWidth = 2.2f * density
                strokePaint.color = withAlpha(c2, 0.55f * alphaScale * (1f - p * 0.7f))
                canvas.drawCircle(ox, oy, maxSpan * p, strokePaint)
                for (s in 0 until stars) {
                    val ang = seedPhase + (s.toFloat() / stars) * (2f * PI.toFloat())
                    val dist = maxSpan * (0.2f + 0.9f * p) * (0.5f + hash01(s + spec.variantSeed) * 0.65f)
                    val sx = ox + cos(ang) * dist
                    val sy = oy + sin(ang) * dist
                    val size = (4.5f + (1f - p) * 5.5f) * density
                    fillPaint.color = withAlpha(if (s % 3 == 0) c3 else if (s % 2 == 0) c2 else c1, 0.85f * alphaScale * (1f - p * 0.5f))
                    drawFourPointStar(canvas, sx, sy, size)
                }
            }

            // 4. LIQUID GLASS
            SpecialEffectBehavior.GLASS_REFRACTION -> {
                val rad = maxSpan * 0.82f * p
                strokePaint.strokeWidth = (4.2f * (1f - p * 0.65f)) * density
                strokePaint.color = withAlpha(c1, 0.58f * alphaScale * (1f - p * 0.5f))
                canvas.drawCircle(ox, oy, rad, strokePaint)
                strokePaint.strokeWidth = 1.6f * density
                strokePaint.color = withAlpha(c3, 0.78f * alphaScale * (1f - p * 0.6f))
                canvas.drawArc(ox - rad, oy - rad, ox + rad, oy + rad, -140f + p * 60f, 110f, false, strokePaint)
                canvas.drawArc(ox - rad, oy - rad, ox + rad, oy + rad, 40f + p * 60f, 80f, false, strokePaint)
            }
            SpecialEffectBehavior.MERCURY_RIPPLE -> {
                val rings = spec.ringCount.coerceIn(3, 5)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.14f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    strokePaint.strokeWidth = (6.5f - rp * 4.5f).coerceAtLeast(1.8f) * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c2 else c1, 0.52f * alphaScale * (1f - rp))
                    canvas.drawCircle(ox, oy, rad, strokePaint)
                    strokePaint.strokeWidth = 1.6f * density
                    strokePaint.color = withAlpha(c3, 0.78f * alphaScale * (1f - rp))
                    canvas.drawArc(ox - rad, oy - rad, ox + rad, oy + rad, -125f, 95f, false, strokePaint)
                }
            }
            SpecialEffectBehavior.CAUSTIC_PRISM -> {
                val band = kbW * 0.24f
                val x = ox - band * 0.5f + (kbW * 0.9f) * (p - 0.5f)
                val colors = intArrayOf(c1, c2, c3)
                for (k in 0..2) {
                    val offset = (k - 1) * 14f * density
                    workPath.reset()
                    workPath.moveTo(x + offset, 0f)
                    workPath.lineTo(x + offset + band * 0.35f, 0f)
                    workPath.lineTo(x + offset - band * 0.25f, kbH)
                    workPath.lineTo(x + offset - band * 0.60f, kbH)
                    workPath.close()
                    fillPaint.color = withAlpha(colors[k], 0.20f * alphaScale * (1f - p * 0.65f))
                    canvas.drawPath(workPath, fillPaint)
                }
            }
            SpecialEffectBehavior.JELLY_WAVE -> {
                val rings = spec.ringCount.coerceIn(2, 4)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.16f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    val wobble = sin(p * 18f + rIdx) * 8f * density * (1f - rp)
                    strokePaint.strokeWidth = 4.2f * density * (1f - rp * 0.5f)
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.62f * alphaScale * (1f - rp))
                    workRect.set(ox - rad - wobble, oy - rad + wobble, ox + rad + wobble, oy + rad - wobble)
                    canvas.drawOval(workRect, strokePaint)
                }
            }
            SpecialEffectBehavior.WATER_SPLASH -> {
                val rings = spec.ringCount.coerceIn(2, 4)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.16f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    strokePaint.strokeWidth = 2.0f * density
                    strokePaint.color = withAlpha(c1, 0.55f * alphaScale * (1f - rp))
                    canvas.drawCircle(ox, oy, maxSpan * rp, strokePaint)
                }
                val drops = spec.particleCount.coerceIn(10, 22)
                for (d in 0 until drops) {
                    val ang = seedPhase + (d.toFloat() / drops) * (2f * PI.toFloat())
                    val dist = maxSpan * 0.85f * p * (0.5f + hash01(d + spec.variantSeed) * 0.55f)
                    val dx = ox + cos(ang) * dist
                    val dy = oy + sin(ang) * dist * 0.8f + p * p * 18f * density
                    fillPaint.color = withAlpha(if (d % 2 == 0) c3 else c2, 0.72f * alphaScale * (1f - p * 0.5f))
                    canvas.drawCircle(dx, dy, (2.2f + (1f - p) * 2.5f) * density, fillPaint)
                }
            }

            // 5. ENERGY & PLASMA
            SpecialEffectBehavior.PLASMA_VORTEX -> {
                val arcs = 5
                for (k in 0 until arcs) {
                    val startA = seedPhase + k * 72f + p * 260f
                    val rad = maxSpan * (0.18f + 0.72f * p) * (0.65f + (k % 3) * 0.18f)
                    strokePaint.strokeWidth = (3.4f - p * 1.6f) * density
                    strokePaint.color = withAlpha(if (k % 2 == 0) c1 else c2, 0.72f * alphaScale * (1f - p * 0.5f))
                    canvas.drawArc(ox - rad, oy - rad, ox + rad, oy + rad, startA, 85f, false, strokePaint)
                }
            }
            SpecialEffectBehavior.HEX_SHIELD -> {
                val rings = spec.ringCount.coerceIn(2, 4)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.15f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    strokePaint.strokeWidth = (2.8f - rp * 1.2f) * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.74f * alphaScale * (1f - rp * 0.75f))
                    drawPolygon(canvas, ox, oy, rad, 6, seedPhase + rIdx * 0.25f)
                }
            }
            SpecialEffectBehavior.BEAM_SWEEP -> {
                val reach = kbW * min(1f, p * 1.5f)
                val bandH = (12f + (1f - p) * 18f) * density
                fillPaint.color = withAlpha(c1, 0.28f * alphaScale * (1f - p * 0.65f))
                canvas.drawRect(ox - reach, oy - bandH * 0.5f, ox + reach, oy + bandH * 0.5f, fillPaint)
                strokePaint.strokeWidth = 2.6f * density
                strokePaint.color = withAlpha(c3, 0.85f * alphaScale * (1f - p * 0.55f))
                canvas.drawLine(ox - reach, oy, ox + reach, oy, strokePaint)
                strokePaint.strokeWidth = 1.6f * density
                strokePaint.color = withAlpha(c2, 0.65f * alphaScale * (1f - p * 0.5f))
                canvas.drawLine(ox, max(0f, oy - kbH * p), ox, min(kbH, oy + kbH * p), strokePaint)
            }
            SpecialEffectBehavior.ORBIT_ATOM -> {
                val orbits = 3
                val radX = maxSpan * (0.35f + 0.55f * p)
                val radY = radX * 0.36f
                for (o in 0 until orbits) {
                    val rot = seedPhase * 57.3f + o * 60f + p * 40f
                    val save = canvas.save()
                    canvas.rotate(rot, ox, oy)
                    strokePaint.strokeWidth = 1.8f * density
                    strokePaint.color = withAlpha(if (o == 0) c1 else if (o == 1) c2 else c3, 0.62f * alphaScale * (1f - p * 0.55f))
                    workRect.set(ox - radX, oy - radY, ox + radX, oy + radY)
                    canvas.drawOval(workRect, strokePaint)
                    val dotA = p * 9f + o * 2.1f
                    fillPaint.color = withAlpha(c3, 0.9f * alphaScale * (1f - p * 0.5f))
                    canvas.drawCircle(ox + cos(dotA) * radX, oy + sin(dotA) * radY, 3.8f * density, fillPaint)
                    canvas.restoreToCount(save)
                }
            }
            SpecialEffectBehavior.SHOCK_PULSE -> {
                val rings = spec.ringCount.coerceIn(3, 5)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.11f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    strokePaint.strokeWidth = (6.5f * (1f - rp)).coerceAtLeast(1.2f) * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.72f * alphaScale * (1f - rp))
                    canvas.drawCircle(ox, oy, rad, strokePaint)
                }
            }

            // 6. NATURE & ELEMENTS
            SpecialEffectBehavior.PETAL_DRIFT -> {
                val count = spec.particleCount.coerceIn(10, 24)
                for (k in 0 until count) {
                    val ang = seedPhase + hash01(k + spec.variantSeed) * 2f * PI.toFloat()
                    val dist = maxSpan * p * (0.45f + hash01(k * 5 + spec.variantSeed) * 0.7f)
                    val px = ox + cos(ang) * dist + sin(p * 7f + k) * 14f * density
                    val py = oy + sin(ang) * dist * 0.7f + p * 22f * density
                    val save = canvas.save()
                    canvas.rotate(p * 240f + k * 42f, px, py)
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.78f * alphaScale * (1f - p * 0.45f))
                    workRect.set(px - 6f * density, py - 3.2f * density, px + 6f * density, py + 3.2f * density)
                    canvas.drawOval(workRect, fillPaint)
                    canvas.restoreToCount(save)
                }
            }
            SpecialEffectBehavior.FROST_SHATTER -> {
                val shards = 8
                val dist = maxSpan * (0.2f + 0.85f * p)
                for (s in 0 until shards) {
                    val ang = seedPhase + (s.toFloat() / shards) * (2f * PI.toFloat())
                    val r1 = dist * 0.35f
                    val r2 = dist * (0.85f + hash01(s + spec.variantSeed) * 0.25f)
                    val x1 = ox + cos(ang) * r1
                    val y1 = oy + sin(ang) * r1
                    val x2 = ox + cos(ang) * r2
                    val y2 = oy + sin(ang) * r2
                    strokePaint.strokeWidth = 2.6f * density * (1f - p * 0.4f)
                    strokePaint.color = withAlpha(if (s % 2 == 0) c1 else c3, 0.78f * alphaScale * (1f - p * 0.45f))
                    canvas.drawLine(x1, y1, x2, y2, strokePaint)
                    // Crystal side branches
                    val bx = (x1 + x2) * 0.55f
                    val by = (y1 + y2) * 0.55f
                    val bl = 9f * density * (1f - p * 0.35f)
                    canvas.drawLine(bx, by, bx + cos(ang + 0.65f) * bl, by + sin(ang + 0.65f) * bl, strokePaint)
                    canvas.drawLine(bx, by, bx + cos(ang - 0.65f) * bl, by + sin(ang - 0.65f) * bl, strokePaint)
                }
            }
            SpecialEffectBehavior.WAVE_CREST -> {
                val waves = spec.ringCount.coerceIn(2, 4)
                for (w in 0 until waves) {
                    val wp = (p - w * 0.14f).coerceIn(0f, 1f)
                    if (wp <= 0f) continue
                    val span = kbW * 0.55f * wp * spec.spreadRadiusFactor
                    for (dir in -1..1 step 2) {
                        val wx = ox + dir * span
                        workPath.reset()
                        val crestH = 38f * density * (1f - wp * 0.5f)
                        workPath.moveTo(wx, oy - crestH)
                        workPath.quadTo(wx + dir * 18f * density, oy, wx, oy + crestH)
                        strokePaint.strokeWidth = (4.0f - wp * 2.2f).coerceAtLeast(1.2f) * density
                        strokePaint.color = withAlpha(if (w % 2 == 0) c1 else c2, 0.68f * alphaScale * (1f - wp))
                        canvas.drawPath(workPath, strokePaint)
                    }
                }
            }
            SpecialEffectBehavior.RAINDROP_RING -> {
                val rings = spec.ringCount.coerceIn(3, 5)
                for (rIdx in 0 until rings) {
                    val rp = (p - rIdx * 0.16f).coerceIn(0f, 1f)
                    if (rp <= 0f) continue
                    val rad = maxSpan * rp
                    strokePaint.strokeWidth = (2.2f - rp * 1.1f).coerceAtLeast(0.9f) * density
                    strokePaint.color = withAlpha(if (rIdx % 2 == 0) c1 else c2, 0.60f * alphaScale * (1f - rp))
                    workRect.set(ox - rad, oy - rad * 0.72f, ox + rad, oy + rad * 0.72f)
                    canvas.drawOval(workRect, strokePaint)
                }
            }
            SpecialEffectBehavior.LEAF_SWIRL -> {
                val count = spec.particleCount.coerceIn(10, 22)
                for (k in 0 until count) {
                    val ang = seedPhase + k * 0.65f + p * 4.2f
                    val dist = maxSpan * p * (0.35f + hash01(k + spec.variantSeed) * 0.75f)
                    val lx = ox + cos(ang) * dist
                    val ly = oy + sin(ang) * dist * 0.75f
                    val save = canvas.save()
                    canvas.rotate(ang * 57.3f + 45f, lx, ly)
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.78f * alphaScale * (1f - p * 0.5f))
                    workPath.reset()
                    workPath.moveTo(lx - 7f * density, ly)
                    workPath.quadTo(lx, ly - 5f * density, lx + 7f * density, ly)
                    workPath.quadTo(lx, ly + 5f * density, lx - 7f * density, ly)
                    canvas.drawPath(workPath, fillPaint)
                    canvas.restoreToCount(save)
                }
            }

            // 7. GAMING & CYBER
            SpecialEffectBehavior.MATRIX_BURST -> {
                val cols = spec.particleCount.coerceIn(12, 26)
                for (k in 0 until cols) {
                    val cx = ox + ((hash01(k + spec.variantSeed) - 0.5f) * kbW * 0.85f * spec.spreadRadiusFactor)
                    val speed = 0.65f + hash01(k * 9 + spec.variantSeed) * 0.75f
                    val len = (14f + hash01(k * 3) * 20f) * density
                    val topY = (oy - kbH * 0.25f) + p * kbH * 1.1f * speed
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.76f * alphaScale * (1f - p * 0.55f))
                    canvas.drawRect(cx - 1.6f * density, topY - len, cx + 1.6f * density, topY, fillPaint)
                }
            }
            SpecialEffectBehavior.PIXEL_EXPLOSION -> {
                val cubes = spec.particleCount.coerceIn(12, 26)
                for (k in 0 until cubes) {
                    val ang = seedPhase + (k.toFloat() / cubes) * (2f * PI.toFloat())
                    val dist = maxSpan * 0.92f * p * (0.45f + hash01(k + spec.variantSeed) * 0.65f)
                    val px = ox + cos(ang) * dist
                    val py = oy + sin(ang) * dist
                    val s = (4.0f + (1f - p) * 5.0f) * density
                    fillPaint.color = withAlpha(if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1, 0.88f * alphaScale * (1f - p * 0.45f))
                    canvas.drawRect(px - s * 0.5f, py - s * 0.5f, px + s * 0.5f, py + s * 0.5f, fillPaint)
                }
            }
            SpecialEffectBehavior.GLITCH_SLICE -> {
                val slices = 7
                val a = alphaScale * (1f - p * 0.55f)
                for (s in 0 until slices) {
                    val jitter = sin(p * 34f + s * 2.5f + seedPhase) * 26f * density
                    val sy = oy + (s - 3) * 14f * density
                    val sw = kbW * (0.32f + hash01(s + spec.variantSeed) * 0.45f) * (1f - p * 0.25f)
                    val sh = (2.5f + hash01(s * 5) * 4.5f) * density
                    fillPaint.color = withAlpha(if (s % 3 == 0) c1 else if (s % 2 == 0) c2 else c3, 0.55f * a)
                    canvas.drawRect(ox - sw * 0.5f + jitter, sy - sh * 0.5f, ox + sw * 0.5f + jitter, sy + sh * 0.5f, fillPaint)
                }
            }
            SpecialEffectBehavior.RADAR_SWEEP -> {
                val maxR = maxSpan * 0.92f
                val rings = spec.ringCount.coerceIn(2, 4)
                for (rIdx in 1..rings) {
                    strokePaint.strokeWidth = 1.4f * density
                    strokePaint.color = withAlpha(c1, 0.34f * alphaScale * (1f - p * 0.5f))
                    canvas.drawCircle(ox, oy, maxR * (rIdx.toFloat() / rings), strokePaint)
                }
                val sweepA = seedPhase * 57.3f + p * 360f
                workRect.set(ox - maxR * p, oy - maxR * p, ox + maxR * p, oy + maxR * p)
                fillPaint.color = withAlpha(c2, 0.28f * alphaScale * (1f - p * 0.45f))
                canvas.drawArc(workRect, sweepA - 48f, 48f, true, fillPaint)
                val rad = sweepA * (PI.toFloat() / 180f)
                strokePaint.strokeWidth = 2.2f * density
                strokePaint.color = withAlpha(c3, 0.85f * alphaScale * (1f - p * 0.45f))
                canvas.drawLine(ox, oy, ox + cos(rad) * maxR * p, oy + sin(rad) * maxR * p, strokePaint)
            }
            SpecialEffectBehavior.CROSSHAIR_LOCK -> {
                val snap = (1f - p * 0.58f).coerceIn(0.32f, 1f)
                val box = maxSpan * 0.36f * snap
                val tick = box * 0.42f
                strokePaint.strokeWidth = 2.4f * density
                strokePaint.color = withAlpha(c1, 0.84f * alphaScale * (1f - p * 0.5f))
                // 4 corner brackets
                canvas.drawLine(ox - box, oy - box, ox - box + tick, oy - box, strokePaint)
                canvas.drawLine(ox - box, oy - box, ox - box, oy - box + tick, strokePaint)
                canvas.drawLine(ox + box, oy - box, ox + box - tick, oy - box, strokePaint)
                canvas.drawLine(ox + box, oy - box, ox + box, oy - box + tick, strokePaint)
                canvas.drawLine(ox - box, oy + box, ox - box + tick, oy + box, strokePaint)
                canvas.drawLine(ox - box, oy + box, ox - box, oy + box - tick, strokePaint)
                canvas.drawLine(ox + box, oy + box, ox + box - tick, oy + box, strokePaint)
                canvas.drawLine(ox + box, oy + box, ox + box, oy + box - tick, strokePaint)
                // Inner targeting ring
                strokePaint.strokeWidth = 1.4f * density
                strokePaint.color = withAlpha(c2, 0.72f * alphaScale * (1f - p * 0.5f))
                canvas.drawCircle(ox, oy, box * 0.55f, strokePaint)
            }
        }
    }

    private fun drawBolt(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        segments: Int,
        jitter: Float,
        seed: Int,
        glowColor: Int,
        coreColor: Int,
        alpha: Float
    ) {
        if (alpha <= 0.01f) return
        workPath.reset()
        workPath.moveTo(x1, y1)
        val dx = x2 - x1
        val dy = y2 - y1
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        for (s in 1 until segments) {
            val t = s.toFloat() / segments
            val j = (hash01(seed + s * 31) - 0.5f) * 2f * jitter
            workPath.lineTo(x1 + dx * t + nx * j, y1 + dy * t + ny * j)
        }
        workPath.lineTo(x2, y2)
        strokePaint.strokeWidth = 4.0f * density
        strokePaint.color = withAlpha(glowColor, 0.45f * alpha)
        canvas.drawPath(workPath, strokePaint)
        strokePaint.strokeWidth = 1.5f * density
        strokePaint.color = withAlpha(coreColor, 0.92f * alpha)
        canvas.drawPath(workPath, strokePaint)
    }

    private fun drawJaggedCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        steps: Int,
        amp: Float,
        phase: Float
    ) {
        workPath.reset()
        for (s in 0..steps) {
            val ang = (s.toFloat() / steps) * (2f * PI.toFloat())
            val r = radius + sin(ang * 7f + phase) * amp
            val x = cx + cos(ang) * r
            val y = cy + sin(ang) * r
            if (s == 0) workPath.moveTo(x, y) else workPath.lineTo(x, y)
        }
        workPath.close()
        canvas.drawPath(workPath, strokePaint)
    }

    private fun drawPolygon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        sides: Int,
        phase: Float
    ) {
        workPath.reset()
        for (s in 0 until sides) {
            val ang = phase + (s.toFloat() / sides) * (2f * PI.toFloat())
            val x = cx + cos(ang) * radius
            val y = cy + sin(ang) * radius
            if (s == 0) workPath.moveTo(x, y) else workPath.lineTo(x, y)
        }
        workPath.close()
        canvas.drawPath(workPath, strokePaint)
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        workPath.reset()
        workPath.moveTo(cx, cy - r)
        workPath.quadTo(cx, cy, cx + r, cy)
        workPath.quadTo(cx, cy, cx, cy + r)
        workPath.quadTo(cx, cy, cx - r, cy)
        workPath.quadTo(cx, cy, cx, cy - r)
        workPath.close()
        canvas.drawPath(workPath, fillPaint)
    }

    private fun hash01(n: Int): Float {
        var x = n * 374761393 + 668265263
        x = (x xor (x shr 13)) * 1274126177
        x = x xor (x shr 16)
        return ((x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
    }

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
