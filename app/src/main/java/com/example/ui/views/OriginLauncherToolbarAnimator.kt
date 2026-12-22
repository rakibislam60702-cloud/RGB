package com.example.ui.views

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.LinearInterpolator
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import androidx.core.graphics.ColorUtils
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow

enum class LauncherAnimPhase {
    CLOSED,
    OPENING,
    OPEN,
    CLOSING
}

data class LauncherCapsuleFrame(
    val revealProgress: Float,
    val capsuleAlpha: Float,
    val launcherGlowProgress: Float,
    val launcherScale: Float
)

data class LauncherItemFrame(
    val alpha: Float,
    val scale: Float,
    val translationX: Float
)

/**
 * Pure, deterministic motion equations for Zara Keyboard's origin-based toolbar animation.
 *
 * Opening (progress 0f -> 1f):
 * - Launcher gains cyan glow immediately (0.00 -> 0.28)
 * - Glass capsule expands smoothly from the left launcher edge towards the right
 * - Toolbar items emerge sequentially LEFT -> RIGHT from the launcher origin with spring + scale + alpha
 *
 * Closing (progress 1f -> 0f):
 * - Toolbar items retract sequentially RIGHT -> LEFT back towards the launcher origin
 * - Glass capsule contracts smoothly towards the launcher
 * - Final item & glow merge cleanly back into the launcher button
 */
object OriginLauncherMotionMath {

    private const val STAGGER_SPAN = 0.42f
    private const val ITEM_WINDOW = 0.56f
    private const val SPRING_DECAY = 6.6f
    private const val SPRING_FREQ = 7.4f
    private val SPRING_ENDPOINT = 1f - exp(-SPRING_DECAY) * cos(SPRING_FREQ)

    fun computeCapsuleFrame(progress: Float): LauncherCapsuleFrame {
        val p = progress.coerceIn(0f, 1f)
        // Smooth cubic-quintic blend keeping capsule expansion bounded strictly inside [0, 1]
        val capsuleT = (p / 0.90f).coerceIn(0f, 1f)
        val reveal = 1f - (1f - capsuleT).pow(3.1f)
        val capsuleAlpha = (p / 0.16f).coerceIn(0f, 1f)

        // Launcher cyan glow ramps in early as tap initiates and persists softly while open
        val glowRamp = (p / 0.24f).coerceIn(0f, 1f)
        val glowEased = 1f - (1f - glowRamp).pow(2.2f)

        // Subtle tactile pulse near the origin: gentle micro-dip at touch start, subtle lift, then settle to 1f
        val launcherScale = when {
            p <= 0.001f || p >= 0.999f -> 1f
            p < 0.22f -> {
                val u = p / 0.22f
                1f + 0.055f * kotlin.math.sin(u * Math.PI).toFloat()
            }
            else -> 1f
        }

        return LauncherCapsuleFrame(
            revealProgress = reveal.coerceIn(0f, 1f),
            capsuleAlpha = capsuleAlpha,
            launcherGlowProgress = glowEased.coerceIn(0f, 1f),
            launcherScale = launcherScale
        )
    }

    fun computeItemFrame(
        progress: Float,
        itemIndex: Int,
        totalItems: Int,
        itemCenterXInViewport: Float,
        launcherOriginXInViewport: Float,
        isClosing: Boolean = false
    ): LauncherItemFrame {
        val p = progress.coerceIn(0f, 1f)
        val safeTotal = totalItems.coerceAtLeast(1)
        val safeIdx = itemIndex.coerceIn(0, safeTotal - 1)

        val staggerStep = if (safeTotal <= 1) 0f else STAGGER_SPAN / (safeTotal - 1).toFloat()
        val windowStart = safeIdx * staggerStep
        val rawU = ((p - windowStart) / ITEM_WINDOW).coerceIn(0f, 1f)

        if (rawU <= 0f) {
            return LauncherItemFrame(
                alpha = 0f,
                scale = 0.42f,
                translationX = launcherOriginXInViewport - itemCenterXInViewport
            )
        }
        if (rawU >= 1f) {
            return LauncherItemFrame(
                alpha = 1f,
                scale = 1f,
                translationX = 0f
            )
        }

        // Smooth monotonic ease-out along the exact path between launcher origin and resting slot
        val pathEase = 1f - (1f - rawU).pow(3.0f)
        val scaleEase = if (isClosing) {
            1f - (1f - rawU).pow(2.4f)
        } else {
            springCurve(rawU)
        }
        val alphaRaw = (rawU / 0.68f).coerceIn(0f, 1f)
        val alpha = 1f - (1f - alphaRaw).pow(2.4f)
        val scale = (0.42f + 0.58f * scaleEase).coerceIn(0.42f, 1.045f)
        val translationX = (launcherOriginXInViewport - itemCenterXInViewport) * (1f - pathEase)

        return LauncherItemFrame(
            alpha = alpha.coerceIn(0f, 1f),
            scale = scale,
            translationX = translationX
        )
    }

    private fun springCurve(t: Float): Float {
        val raw = 1f - exp(-SPRING_DECAY * t) * cos(SPRING_FREQ * t)
        return (raw / SPRING_ENDPOINT).coerceAtLeast(0f)
    }
}

/**
 * Lightweight horizontal glass-style capsule background whose rendered width contracts and
 * expands smoothly from the left launcher edge without reallocating drawables per frame.
 */
class LauncherGlassCapsuleDrawable(
    private val density: Float
) : Drawable() {

    var revealProgress: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    var capsuleAlpha: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    private val cornerRadiusPx = 12f * density
    private val capsuleRect = RectF()
    private var lastGradientWidth = -1f

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (1.1f * density).coerceAtLeast(1f)
    }
    private val topSpecularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (0.85f * density).coerceAtLeast(1f)
        strokeCap = Paint.Cap.ROUND
    }

    override fun draw(canvas: Canvas) {
        if (capsuleAlpha <= 0.005f || revealProgress <= 0.005f) return
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val minCapW = (cornerRadiusPx * 2f).coerceAtMost(w)
        val drawW = (minCapW + (w - minCapW) * revealProgress).coerceIn(minCapW, w)
        val inset = borderPaint.strokeWidth * 0.5f
        capsuleRect.set(
            bounds.left + inset,
            bounds.top + inset,
            bounds.left + drawW - inset,
            bounds.bottom - inset
        )

        val alphaScale = capsuleAlpha.coerceIn(0f, 1f)
        if (lastGradientWidth != drawW) {
            lastGradientWidth = drawW
            fillPaint.shader = LinearGradient(
                capsuleRect.left,
                capsuleRect.top,
                capsuleRect.left,
                capsuleRect.bottom,
                Color.parseColor("#E80E1629"),
                Color.parseColor("#EB090D18"),
                Shader.TileMode.CLAMP
            )
            sheenPaint.shader = LinearGradient(
                capsuleRect.left,
                0f,
                capsuleRect.right,
                0f,
                intArrayOf(
                    Color.parseColor("#2A00E5FF"),
                    Color.parseColor("#1438BDF8"),
                    Color.parseColor("#086366F1"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.25f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            borderPaint.shader = LinearGradient(
                capsuleRect.left,
                0f,
                capsuleRect.right,
                0f,
                intArrayOf(
                    Color.parseColor("#8C00E5FF"),
                    Color.parseColor("#5438BDF8"),
                    Color.parseColor("#44243B64")
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        fillPaint.alpha = (255 * alphaScale).toInt()
        canvas.drawRoundRect(capsuleRect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        sheenPaint.alpha = (255 * alphaScale).toInt()
        canvas.drawRoundRect(capsuleRect, cornerRadiusPx, cornerRadiusPx, sheenPaint)

        borderPaint.alpha = (255 * alphaScale).toInt()
        canvas.drawRoundRect(capsuleRect, cornerRadiusPx, cornerRadiusPx, borderPaint)

        val specStart = capsuleRect.left + cornerRadiusPx * 0.6f
        val specEnd = capsuleRect.right - cornerRadiusPx * 0.6f
        if (specEnd > specStart) {
            topSpecularPaint.color = Color.argb((46 * alphaScale).toInt(), 210, 245, 255)
            canvas.drawLine(specStart, capsuleRect.top + density, specEnd, capsuleRect.top + density, topSpecularPaint)
        }
    }

    override fun setAlpha(alpha: Int) {
        capsuleAlpha = (alpha / 255f).coerceIn(0f, 1f)
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        borderPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Centralized coordinator driving Zara Keyboard's origin-based launcher opening & closing animations
 * directly from [btnLauncher] on the left across [topBarScroll] / [topBar], without affecting
 * [btnMic] or keyboard height.
 */
class OriginLauncherToolbarAnimator(
    private val context: Context,
    private val btnLauncher: ImageButton?,
    private val topBarScroll: HorizontalScrollView?,
    private val topBar: ViewGroup?,
    private val dynamicCenterArea: View?,
    private val onClosedSettled: () -> Unit
) {
    private val density = context.resources.displayMetrics.density
    private val capsuleDrawable = LauncherGlassCapsuleDrawable(density)
    private val gridLoadingDrawable = GridLauncherLoadingDrawable()
    private val clipRect = Rect()
    private val linearInterpolator = LinearInterpolator()

    private val idleLauncherTint = Color.parseColor("#CBD5E1")
    private val activeLauncherCyan = Color.parseColor("#00E5FF")
    private val idleLauncherBg = Color.parseColor("#10141E")
    private val activeLauncherBg = Color.parseColor("#13294B")
    private val launcherStrokePx = (1.35f * density).toInt().coerceAtLeast(1)
    private val launcherCornerPx = 10f * density

    private val launcherBgDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = launcherCornerPx
        setColor(idleLauncherBg)
    }

    var phase: LauncherAnimPhase = LauncherAnimPhase.CLOSED
        private set

    var targetExpanded: Boolean = false
        private set

    private var currentProgress: Float = 0f
    private var animator: ValueAnimator? = null
    private var gridLoadingAnimator: ValueAnimator? = null
    private var pendingPreDrawListener: ViewTreeObserver.OnPreDrawListener? = null
    private var lastLauncherGlowApplied: Float = -1f

    val isGridLoadingRunning: Boolean
        get() = gridLoadingAnimator?.isRunning == true

    init {
        topBar?.setBackgroundColor(Color.TRANSPARENT)
        topBar?.alpha = 1f
        topBar?.elevation = 0f
        topBarScroll?.background = capsuleDrawable
        topBarScroll?.clipToOutline = true
        btnLauncher?.background = launcherBgDrawable
        btnLauncher?.clearColorFilter()
        btnLauncher?.setImageDrawable(gridLoadingDrawable)
        gridLoadingDrawable.resetToStatic()
        applyLauncherVisuals(glowProgress = 0f, scale = 1f)
    }

    fun isOpenOrOpening(): Boolean = targetExpanded

    fun currentGlowProgress(): Float = OriginLauncherMotionMath.computeCapsuleFrame(currentProgress).launcherGlowProgress

    fun setExpanded(open: Boolean, animated: Boolean) {
        if (targetExpanded == open &&
            ((open && phase == LauncherAnimPhase.OPEN) || (!open && phase == LauncherAnimPhase.CLOSED))
        ) {
            return
        }
        targetExpanded = open
        cancelPendingPreDraw()
        animator?.cancel()

        val scroll = topBarScroll
        val row = topBar
        if (scroll == null || row == null) {
            phase = if (open) LauncherAnimPhase.OPEN else LauncherAnimPhase.CLOSED
            currentProgress = if (open) 1f else 0f
            applyLauncherVisuals(if (open) 1f else 0f, 1f)
            if (open) startGridLoadingAnimation() else stopGridLoadingAnimation()
            return
        }

        if (!animated || isReducedMotionEnabled()) {
            currentProgress = if (open) 1f else 0f
            phase = if (open) LauncherAnimPhase.OPEN else LauncherAnimPhase.CLOSED
            if (open) {
                scroll.visibility = View.VISIBLE
                scroll.scrollTo(0, 0)
                applyFrame(1f)
                scroll.clipBounds = null
                startGridLoadingAnimation()
            } else {
                stopGridLoadingAnimation()
                applyFrame(0f)
                finishClosedVisuals()
            }
            return
        }

        if (open) {
            phase = LauncherAnimPhase.OPENING
            scroll.visibility = View.VISIBLE
            startGridLoadingAnimation()
            if (currentProgress <= 0.005f) {
                scroll.scrollTo(0, 0)
            }
            if (scroll.width == 0 || row.width == 0) {
                // Ensure zero-flicker start by waiting for initial layout before rendering frame 0 -> 1
                applyFrame(currentProgress)
                val observer = scroll.viewTreeObserver
                val listener = object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        if (pendingPreDrawListener !== this) return true
                        if (scroll.viewTreeObserver.isAlive) {
                            scroll.viewTreeObserver.removeOnPreDrawListener(this)
                        }
                        pendingPreDrawListener = null
                        if (!targetExpanded) return true
                        applyFrame(currentProgress)
                        startProgressAnimator(target = 1f, durationMs = OPEN_DURATION_MS)
                        return false
                    }
                }
                pendingPreDrawListener = listener
                if (observer.isAlive) {
                    observer.addOnPreDrawListener(listener)
                } else {
                    startProgressAnimator(target = 1f, durationMs = OPEN_DURATION_MS)
                }
            } else {
                applyFrame(currentProgress)
                startProgressAnimator(target = 1f, durationMs = OPEN_DURATION_MS)
            }
        } else {
            // Stop the 3x3 grid loading loop immediately on collapse and restore static icon
            stopGridLoadingAnimation()
            phase = LauncherAnimPhase.CLOSING
            if (scroll.visibility != View.VISIBLE || currentProgress <= 0.005f) {
                currentProgress = 0f
                phase = LauncherAnimPhase.CLOSED
                finishClosedVisuals()
                return
            }
            startProgressAnimator(target = 0f, durationMs = CLOSE_DURATION_MS)
        }
    }

    private fun startProgressAnimator(target: Float, durationMs: Long) {
        animator?.cancel()
        val start = currentProgress.coerceIn(0f, 1f)
        val distance = kotlin.math.abs(target - start).coerceIn(0.05f, 1f)
        val scaledDuration = (durationMs * distance).toLong().coerceAtLeast(90L)

        animator = ValueAnimator.ofFloat(start, target).apply {
            duration = scaledDuration
            interpolator = linearInterpolator
            addUpdateListener { anim ->
                val value = anim.animatedValue as Float
                currentProgress = value
                applyFrame(value)
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    currentProgress = target
                    if (target >= 0.999f) {
                        phase = LauncherAnimPhase.OPEN
                        applyFrame(1f)
                        topBarScroll?.clipBounds = null
                    } else {
                        phase = LauncherAnimPhase.CLOSED
                        finishClosedVisuals()
                        onClosedSettled()
                    }
                }
            })
            start()
        }
    }

    private fun applyFrame(progress: Float) {
        val scroll = topBarScroll ?: return
        val row = topBar ?: return

        val capsuleFrame = OriginLauncherMotionMath.computeCapsuleFrame(progress)
        capsuleDrawable.revealProgress = capsuleFrame.revealProgress
        capsuleDrawable.capsuleAlpha = capsuleFrame.capsuleAlpha
        applyLauncherVisuals(capsuleFrame.launcherGlowProgress, capsuleFrame.launcherScale)

        // Smoothly cross-fade center dynamic area (word suggestions / smart clip) when launcher opens/closes
        dynamicCenterArea?.let { center ->
            val centerAlpha = (1f - progress * 2.8f).coerceIn(0f, 1f)
            center.alpha = centerAlpha
            center.visibility = if (centerAlpha > 0.01f && !targetExpanded && phase == LauncherAnimPhase.CLOSED) {
                View.VISIBLE
            } else if (centerAlpha > 0.01f && phase != LauncherAnimPhase.OPEN) {
                View.VISIBLE
            } else {
                View.GONE
            }
        }

        val scrollW = scroll.width
        val scrollH = scroll.height
        if (scrollW > 0 && scrollH > 0) {
            if (progress >= 0.999f) {
                scroll.clipBounds = null
            } else {
                val minCapPx = (24f * density).toInt().coerceAtMost(scrollW)
                val revealW = (minCapPx + ((scrollW - minCapPx) * capsuleFrame.revealProgress).toInt())
                    .coerceIn(minCapPx, scrollW)
                clipRect.set(0, 0, revealW, scrollH)
                scroll.clipBounds = clipRect
            }
        }

        val launcherOriginInViewport = computeLauncherOriginInScroll(scroll)
        val scrollX = scroll.scrollX.toFloat()
        val count = row.childCount
        for (i in 0 until count) {
            val child = row.getChildAt(i) ?: continue
            if (progress >= 0.999f) {
                child.alpha = 1f
                child.scaleX = 1f
                child.scaleY = 1f
                child.translationX = 0f
            } else {
                val childWidth = child.width.takeIf { it > 0 }?.toFloat() ?: (34f * density)
                val childCenterInViewport = (child.left - scrollX) + childWidth * 0.5f
                val itemFrame = OriginLauncherMotionMath.computeItemFrame(
                    progress = progress,
                    itemIndex = i,
                    totalItems = count,
                    itemCenterXInViewport = childCenterInViewport,
                    launcherOriginXInViewport = launcherOriginInViewport,
                    isClosing = phase == LauncherAnimPhase.CLOSING
                )
                child.pivotX = childWidth * 0.5f
                child.pivotY = (child.height.takeIf { it > 0 }?.toFloat() ?: (34f * density)) * 0.5f
                child.alpha = itemFrame.alpha
                child.scaleX = itemFrame.scale
                child.scaleY = itemFrame.scale
                child.translationX = itemFrame.translationX
            }
        }
    }

    private fun finishClosedVisuals() {
        stopGridLoadingAnimation()
        val scroll = topBarScroll
        val row = topBar
        scroll?.clipBounds = null
        scroll?.visibility = View.GONE
        capsuleDrawable.revealProgress = 0f
        capsuleDrawable.capsuleAlpha = 0f
        applyLauncherVisuals(glowProgress = 0f, scale = 1f)
        dynamicCenterArea?.alpha = 1f
        dynamicCenterArea?.visibility = View.VISIBLE
        if (row != null) {
            for (i in 0 until row.childCount) {
                row.getChildAt(i)?.apply {
                    alpha = 1f
                    scaleX = 1f
                    scaleY = 1f
                    translationX = 0f
                }
            }
        }
    }

    private fun applyLauncherVisuals(glowProgress: Float, scale: Float) {
        val btn = btnLauncher ?: return
        btn.scaleX = scale
        btn.scaleY = scale

        val clampedGlow = glowProgress.coerceIn(0f, 1f)
        if (kotlin.math.abs(clampedGlow - lastLauncherGlowApplied) < 0.01f) return
        lastLauncherGlowApplied = clampedGlow

        // GridLauncherLoadingDrawable manages its own static vs. glowing cyan-blue-purple colors
        btn.clearColorFilter()

        val blendedBg = ColorUtils.blendARGB(idleLauncherBg, activeLauncherBg, clampedGlow)
        launcherBgDrawable.setColor(blendedBg)

        val strokeAlpha = (225f * clampedGlow).toInt().coerceIn(0, 225)
        if (strokeAlpha > 4) {
            launcherBgDrawable.setStroke(
                launcherStrokePx,
                ColorUtils.setAlphaComponent(activeLauncherCyan, strokeAlpha)
            )
        } else {
            launcherBgDrawable.setStroke(0, Color.TRANSPARENT)
        }
        btn.elevation = (4f * density) * clampedGlow
    }

    private fun computeLauncherOriginInScroll(scroll: HorizontalScrollView): Float {
        val launcher = btnLauncher ?: return -24f * density
        val centerParent = scroll.parent as? View ?: return -24f * density
        if (launcher.width <= 0) return -24f * density
        // Distance from topBarScroll left edge back into center of btnLauncher on the left
        val gapLeft = (centerParent.left + scroll.left) - (launcher.left + launcher.width * 0.5f)
        return -gapLeft.coerceAtLeast(16f * density)
    }

    private fun cancelPendingPreDraw() {
        val pending = pendingPreDrawListener ?: return
        pendingPreDrawListener = null
        val observer = topBarScroll?.viewTreeObserver
        if (observer != null && observer.isAlive) {
            observer.removeOnPreDrawListener(pending)
        }
    }

    private fun isReducedMotionEnabled(): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    private fun startGridLoadingAnimation() {
        if (!targetExpanded || isReducedMotionEnabled()) {
            stopGridLoadingAnimation()
            return
        }
        // Single reusable infinite animator — never create duplicate loops on rapid taps
        if (gridLoadingAnimator?.isRunning == true) return
        gridLoadingAnimator?.cancel()
        gridLoadingAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = GridLauncherMotionMath.CYCLE_DURATION_MS
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = linearInterpolator
            addUpdateListener { anim ->
                if (!targetExpanded) {
                    stopGridLoadingAnimation()
                    return@addUpdateListener
                }
                val phaseValue = anim.animatedValue as Float
                gridLoadingDrawable.setAnimatingPhase(phaseValue)
            }
            start()
        }
    }

    private fun stopGridLoadingAnimation() {
        gridLoadingAnimator?.removeAllUpdateListeners()
        gridLoadingAnimator?.cancel()
        gridLoadingAnimator = null
        gridLoadingDrawable.resetToStatic()
    }

    fun detach() {
        cancelPendingPreDraw()
        animator?.cancel()
        animator = null
        stopGridLoadingAnimation()
    }

    companion object {
        private const val OPEN_DURATION_MS = 370L
        private const val CLOSE_DURATION_MS = 320L
    }
}
