package com.example.ui.views

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.util.AttributeSet
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import android.view.animation.PathInterpolator
import com.example.engine.OnlineVoiceTypingController.MicAnimationState
import com.example.ui.components.VoiceCapsuleWaveformMath
import kotlin.math.sin

/**
 * Native Android View equivalent of [com.example.ui.components.NeonVoiceCapsuleToolbarOverlay]
 * anchored directly inside the existing IME top toolbar overlay (`topBarContainer`) with zero
 * added keyboard height.
 *
 * Expands from the existing toolbar mic button [setMicAnchorCenterX] into a compact centered
 * deep-black (#020609) Electric Cyan Blue neon capsule (~78% width, 54dp height), with 31 white
 * audio-reactive bars on the LEFT and a glowing cyan neon microphone silhouette on the RIGHT.
 */
class NeonVoiceCapsuleOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onToggleVoiceClick: (() -> Unit)? = null
    var onExpansionProgressListener: ((Float) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val fastOutSlowIn = PathInterpolator(0.4f, 0f, 0.2f, 1f)

    private var currentState: MicAnimationState = MicAnimationState.MIC_OFF
    private var expansionProgress = 0f
    private var liveAmplitude = 0f
    private var elapsedSec = 0f
    private var lastFrameNanos = 0L
    private var isFrameLoopRunning = false
    private var micAnchorCenterXPx = -1f

    private val barHeights = FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { VoiceCapsuleWaveformMath.IDLE_REST_RATIO }
    private val rmsHistory = FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { 0f }

    private var visibilityAnimator: ValueAnimator? = null

    // Pre-allocated Paints and Geometry (zero allocations inside onDraw)
    private val blurGlowWidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7.5f * density
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            maskFilter = BlurMaskFilter(10f * density, BlurMaskFilter.Blur.NORMAL)
        }
    }
    private val blurGlowMidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * density
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            maskFilter = BlurMaskFilter(4.5f * density, BlurMaskFilter.Blur.NORMAL)
        }
    }
    private val capsuleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_BG_DEEP_BLACK
        style = Paint.Style.FILL
    }
    private val micHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val bottomInteriorReflectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val successWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val layer2HighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * density
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.3f * density
    }
    private val lowerReflectGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 3.0f * density
    }
    private val lowerReflectCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 1.15f * density
    }
    private val micGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5.0f * density
    }
    private val micOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 1.9f * density
    }
    private val micHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 0.8f * density
    }
    private val barGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val barCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val capsuleRect = RectF()
    private val capsuleClipPath = Path()
    private val waveClipRect = RectF()
    private val waveClipPath = Path()
    private val micHeadRect = RectF()
    private val micCradleRect = RectF()
    private val micBasePillRect = RectF()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isFrameLoopRunning || currentState == MicAnimationState.MIC_OFF || visibility != VISIBLE) {
                isFrameLoopRunning = false
                return
            }
            val dt = if (lastFrameNanos == 0L) {
                0.016f
            } else {
                ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
            }
            lastFrameNanos = frameTimeNanos
            elapsedSec += dt

            VoiceCapsuleWaveformMath.stepBars(
                bars = barHeights,
                rmsHistory = rmsHistory,
                liveAmplitude = liveAmplitude,
                state = currentState,
                dtSec = dt,
                elapsedSec = elapsedSec
            )
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        isClickable = true
        visibility = GONE
        elevation = 0f
    }

    fun setMicAnchorCenterX(anchorCenterX: Float) {
        if (anchorCenterX > 0f) {
            micAnchorCenterXPx = anchorCenterX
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

    fun updateAudioAmplitude(amplitude: Float) {
        liveAmplitude = amplitude.coerceIn(0f, 1f)
        if (isReducedMotionEnabled() && currentState != MicAnimationState.MIC_OFF && visibility == VISIBLE) {
            VoiceCapsuleWaveformMath.stepBars(
                bars = barHeights,
                rmsHistory = rmsHistory,
                liveAmplitude = liveAmplitude,
                state = currentState,
                dtSec = 0.04f,
                elapsedSec = elapsedSec
            )
            invalidate()
        }
    }

    fun setAnimationState(nextState: MicAnimationState) {
        if (currentState == nextState) return
        val prevState = currentState
        currentState = nextState

        when (nextState) {
            MicAnimationState.MIC_OFF -> {
                stopFrameLoop()
                visibilityAnimator?.cancel()
                expansionProgress = 0f
                liveAmplitude = 0f
                elapsedSec = 0f
                for (i in barHeights.indices) {
                    barHeights[i] = VoiceCapsuleWaveformMath.IDLE_REST_RATIO
                    rmsHistory[i] = 0f
                }
                onExpansionProgressListener?.invoke(0f)
                visibility = GONE
            }

            MicAnimationState.MIC_CLOSED -> {
                if (visibility == VISIBLE) {
                    animateExpansionTo(0f, durationMs = if (isReducedMotionEnabled()) 1L else 250L) {
                        if (currentState == MicAnimationState.MIC_CLOSED || currentState == MicAnimationState.MIC_OFF) {
                            stopFrameLoop()
                            visibility = GONE
                        }
                    }
                } else {
                    onExpansionProgressListener?.invoke(0f)
                    stopFrameLoop()
                }
            }

            MicAnimationState.MIC_IDLE,
            MicAnimationState.LISTENING,
            MicAnimationState.PROCESSING,
            MicAnimationState.SUCCESS -> {
                visibility = VISIBLE
                if (prevState == MicAnimationState.MIC_OFF || prevState == MicAnimationState.MIC_CLOSED) {
                    animateExpansionTo(1f, durationMs = if (isReducedMotionEnabled()) 1L else 290L)
                } else {
                    expansionProgress = 1f
                    onExpansionProgressListener?.invoke(1f)
                }
                if (isReducedMotionEnabled()) {
                    stopFrameLoop()
                    VoiceCapsuleWaveformMath.stepBars(
                        bars = barHeights,
                        rmsHistory = rmsHistory,
                        liveAmplitude = liveAmplitude,
                        state = currentState,
                        dtSec = 0.033f,
                        elapsedSec = 0f
                    )
                    invalidate()
                } else {
                    startFrameLoop()
                }
            }
        }
    }

    private fun animateExpansionTo(target: Float, durationMs: Long, onEnd: (() -> Unit)? = null) {
        visibilityAnimator?.cancel()
        visibilityAnimator = ValueAnimator.ofFloat(expansionProgress, target).apply {
            duration = durationMs
            interpolator = fastOutSlowIn
            addUpdateListener { anim ->
                expansionProgress = anim.animatedValue as Float
                onExpansionProgressListener?.invoke(expansionProgress)
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }

    private fun startFrameLoop() {
        if (isFrameLoopRunning || !isAttachedToWindow) return
        isFrameLoopRunning = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopFrameLoop() {
        if (!isFrameLoopRunning) return
        isFrameLoopRunning = false
        lastFrameNanos = 0L
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (currentState != MicAnimationState.MIC_OFF && visibility == VISIBLE && !isReducedMotionEnabled()) {
            startFrameLoop()
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != VISIBLE) {
            stopFrameLoop()
        } else if (currentState != MicAnimationState.MIC_OFF && !isReducedMotionEnabled()) {
            startFrameLoop()
        }
    }

    override fun onDetachedFromWindow() {
        visibilityAnimator?.cancel()
        stopFrameLoop()
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (currentState == MicAnimationState.MIC_OFF || expansionProgress <= 0.05f) return false
        if (event.action == MotionEvent.ACTION_UP) {
            onToggleVoiceClick?.invoke()
            return true
        }
        return event.action == MotionEvent.ACTION_DOWN
    }

    override fun onDraw(canvas: Canvas) {
        if (currentState == MicAnimationState.MIC_OFF || expansionProgress <= 0.005f) return
        val totalW = width.toFloat()
        val totalH = height.toFloat()
        if (totalW <= 0f || totalH <= 0f) return

        val p = expansionProgress.coerceIn(0f, 1f)
        val targetCapsuleW = (totalW * 0.78f).coerceIn((220f * density).coerceAtMost(totalW * 0.90f), 350f * density)
        val targetLeft = (totalW - targetCapsuleW) * 0.5f
        val targetRight = targetLeft + targetCapsuleW

        val anchorX = if (micAnchorCenterXPx > 0f) micAnchorCenterXPx else (totalW * 0.68f)
        val startHalfW = 20f * density
        val startLeft = (anchorX - startHalfW).coerceAtLeast(0f)
        val startRight = (anchorX + startHalfW).coerceAtMost(totalW)

        val capsuleLeft = startLeft + (targetLeft - startLeft) * p
        val capsuleRight = startRight + (targetRight - startRight) * p
        val capsuleW = (capsuleRight - capsuleLeft).coerceAtLeast(36f * density)

        val startH = (32f * density).coerceAtMost(totalH)
        val targetH = (44f * density).coerceAtMost(totalH)
        val capsuleH = startH + (targetH - startH) * p
        val capsuleTop = (totalH - capsuleH) * 0.5f
        val capsuleBottom = capsuleTop + capsuleH
        val corner = capsuleH * 0.5f

        capsuleRect.set(capsuleLeft, capsuleTop, capsuleRight, capsuleBottom)

        val alphaFactor = (p * 1.25f).coerceIn(0f, 1f)
        val reduced = isReducedMotionEnabled()
        val breath = if (reduced) 0.82f else (0.62f + 0.38f * (0.5f + 0.5f * sin(elapsedSec * 2.4f)))
        val successPulse = if (currentState == MicAnimationState.SUCCESS) {
            if (reduced) 1.0f else (0.72f + 0.28f * sin(elapsedSec * 8.0f))
        } else 0f

        val outerIntensity = when (currentState) {
            MicAnimationState.MIC_IDLE -> 0.82f * breath
            MicAnimationState.LISTENING -> (0.86f + liveAmplitude * 0.44f).coerceAtMost(1.25f)
            MicAnimationState.PROCESSING -> 0.95f
            MicAnimationState.SUCCESS -> 1.28f * successPulse
            else -> 0.72f
        } * alphaFactor

        // LAYER 3: Realistic deep-blue + soft cyan outer neon glow extending beyond capsule border
        blurGlowWidePaint.color = applyAlpha(COLOR_DEEP_BLUE_GLOW, (0.36f * outerIntensity).coerceAtMost(0.66f))
        canvas.drawRoundRect(capsuleRect, corner, corner, blurGlowWidePaint)

        blurGlowMidPaint.color = applyAlpha(COLOR_PRIMARY_NEON_CYAN, (0.44f * outerIntensity).coerceAtMost(0.76f))
        canvas.drawRoundRect(capsuleRect, corner, corner, blurGlowMidPaint)

        // Pure deep black capsule interior (#020609)
        capsuleFillPaint.alpha = (255f * alphaFactor).toInt()
        canvas.drawRoundRect(capsuleRect, corner, corner, capsuleFillPaint)

        val micCx = capsuleRight - corner * 0.90f
        val micCy = capsuleRect.centerY()

        capsuleClipPath.reset()
        capsuleClipPath.addRoundRect(capsuleRect, corner, corner, Path.Direction.CW)
        val saveClip = canvas.save()
        canvas.clipPath(capsuleClipPath)

        // LAYER 4: Subtle luminous halo concentrated around the RIGHT microphone icon
        val micHaloAlpha = if (currentState == MicAnimationState.SUCCESS) {
            0.34f * successPulse
        } else {
            (0.22f * outerIntensity).coerceAtMost(0.36f)
        }
        val haloRadius = capsuleH * 0.95f
        micHaloPaint.shader = RadialGradient(
            micCx, micCy, haloRadius,
            intArrayOf(
                applyAlpha(COLOR_PRIMARY_NEON_CYAN, micHaloAlpha),
                applyAlpha(COLOR_DEEP_BLUE_GLOW, 0.10f * outerIntensity),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(micCx, micCy, haloRadius, micHaloPaint)

        val reflectTop = capsuleBottom - 13f * density
        bottomInteriorReflectPaint.shader = LinearGradient(
            0f, reflectTop, 0f, capsuleBottom,
            Color.TRANSPARENT,
            applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.08f * outerIntensity),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(capsuleLeft, reflectTop, capsuleRight, capsuleBottom, bottomInteriorReflectPaint)

        // PROCESSING: Subtle cyan-blue traveling light sweep (zero purple/pink)
        if (currentState == MicAnimationState.PROCESSING && !reduced) {
            val sweepX = capsuleLeft + (((elapsedSec * 0.92f) % 1.35f - 0.17f) * capsuleW)
            val sweepHalf = capsuleW * 0.24f
            sweepPaint.shader = LinearGradient(
                sweepX - sweepHalf, 0f, sweepX + sweepHalf, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    applyAlpha(COLOR_DEEP_BLUE_GLOW, 0.16f * alphaFactor),
                    applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.24f * alphaFactor),
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.18f * alphaFactor),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(capsuleRect, sweepPaint)
        }

        // SUCCESS: Soft cyan confirmation glow wash
        if (currentState == MicAnimationState.SUCCESS) {
            successWashPaint.color = applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.14f * successPulse * alphaFactor)
            canvas.drawRect(capsuleRect, successWashPaint)
        }

        canvas.restoreToCount(saveClip)

        // LAYER 2: Brighter cyan highlight aura along border
        layer2HighlightPaint.shader = LinearGradient(
            capsuleLeft, 0f, capsuleRight, 0f,
            intArrayOf(
                applyAlpha(COLOR_DEEP_BLUE_GLOW, 0.24f * alphaFactor),
                applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.46f * alphaFactor),
                applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.68f * alphaFactor),
                applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.82f * alphaFactor)
            ),
            floatArrayOf(0f, 0.30f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(capsuleRect, corner, corner, layer2HighlightPaint)

        // LAYER 1: Thin, crisp Electric Cyan Blue capsule outline
        rimPaint.shader = when (currentState) {
            MicAnimationState.PROCESSING -> {
                val sweepStop = if (reduced) 0.5f else ((elapsedSec * 0.92f) % 1.35f - 0.17f).coerceIn(0.06f, 0.94f)
                LinearGradient(
                    capsuleLeft, 0f, capsuleRight, 0f,
                    intArrayOf(
                        applyAlpha(COLOR_DEEP_BLUE_GLOW, 0.40f * alphaFactor),
                        applyAlpha(COLOR_PRIMARY_NEON_CYAN, alphaFactor),
                        applyAlpha(COLOR_WAVEFORM_WHITE, alphaFactor),
                        applyAlpha(COLOR_BRIGHT_HIGHLIGHT, alphaFactor),
                        applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.72f * alphaFactor)
                    ),
                    floatArrayOf(
                        0f,
                        (sweepStop - 0.15f).coerceIn(0f, 1f),
                        sweepStop,
                        (sweepStop + 0.15f).coerceIn(0f, 1f),
                        1f
                    ),
                    Shader.TileMode.CLAMP
                )
            }
            MicAnimationState.SUCCESS -> LinearGradient(
                capsuleLeft, 0f, capsuleRight, 0f,
                intArrayOf(
                    applyAlpha(COLOR_PRIMARY_NEON_CYAN, alphaFactor),
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, alphaFactor),
                    applyAlpha(COLOR_WAVEFORM_WHITE, alphaFactor),
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, alphaFactor)
                ),
                null,
                Shader.TileMode.CLAMP
            )
            else -> LinearGradient(
                capsuleLeft, 0f, capsuleRight, 0f,
                intArrayOf(
                    applyAlpha(COLOR_DEEP_BLUE_GLOW, 0.40f * alphaFactor),
                    applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.78f * alphaFactor),
                    applyAlpha(COLOR_PRIMARY_NEON_CYAN, alphaFactor),
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, alphaFactor)
                ),
                floatArrayOf(0f, 0.28f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(capsuleRect, corner, corner, rimPaint)

        // LAYER 5: Slightly brighter cyan-blue lower edge reflection
        val lowerStart = capsuleLeft + corner * 0.48f
        val lowerEnd = capsuleRight - corner * 0.42f
        if (lowerEnd > lowerStart) {
            lowerReflectGlowPaint.shader = LinearGradient(
                lowerStart, 0f, lowerEnd, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.68f * alphaFactor),
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.94f * alphaFactor),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.18f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(lowerStart, capsuleBottom, lowerEnd, capsuleBottom, lowerReflectGlowPaint)

            lowerReflectCorePaint.shader = LinearGradient(
                lowerStart, 0f, lowerEnd, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.85f * alphaFactor),
                    applyAlpha(COLOR_WAVEFORM_WHITE, 0.95f * alphaFactor),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.24f, 0.74f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(lowerStart, capsuleBottom, lowerEnd, capsuleBottom, lowerReflectCorePaint)
        }

        // RIGHT: Reference-matched Neon Microphone Icon (permanently on RIGHT)
        val micScale = 0.76f + 0.24f * p
        val micVisualSize = (38f * density).coerceAtMost(capsuleH * 0.74f) * micScale
        val micHeadW = micVisualSize * 0.40f
        val micHeadH = micVisualSize * 0.54f
        micHeadRect.set(
            micCx - micHeadW * 0.5f,
            micCy - micHeadH * 0.76f,
            micCx + micHeadW * 0.5f,
            micCy - micHeadH * 0.76f + micHeadH
        )
        micCradleRect.set(
            micCx - micHeadW * 0.88f,
            micCy - micHeadH * 0.36f,
            micCx + micHeadW * 0.88f,
            micCy - micHeadH * 0.36f + micHeadH * 0.94f
        )
        val stemTopY = micCy + micHeadH * 0.58f
        val stemBottomY = micCy + micHeadH * 0.82f
        val basePillW = micHeadW * 1.46f
        val basePillH = 3.6f * density
        micBasePillRect.set(
            micCx - basePillW * 0.5f,
            stemBottomY,
            micCx + basePillW * 0.5f,
            stemBottomY + basePillH
        )

        val micGlowColor = applyAlpha(COLOR_DEEP_BLUE_GLOW, (0.50f * outerIntensity).coerceAtMost(0.75f))
        val micOutlineColor = applyAlpha(COLOR_PRIMARY_NEON_CYAN, alphaFactor)
        val micHighlightColor = applyAlpha(COLOR_BRIGHT_HIGHLIGHT, 0.82f * alphaFactor)

        micGlowPaint.color = micGlowColor
        canvas.drawRoundRect(micHeadRect, micHeadW * 0.5f, micHeadW * 0.5f, micGlowPaint)
        canvas.drawArc(micCradleRect, 10f, 160f, false, micGlowPaint)
        canvas.drawRoundRect(micBasePillRect, basePillH * 0.5f, basePillH * 0.5f, micGlowPaint)

        micOutlinePaint.color = micOutlineColor
        canvas.drawRoundRect(micHeadRect, micHeadW * 0.5f, micHeadW * 0.5f, micOutlinePaint)
        canvas.drawArc(micCradleRect, 10f, 160f, false, micOutlinePaint)
        canvas.drawLine(micCx, stemTopY, micCx, stemBottomY, micOutlinePaint)
        canvas.drawRoundRect(micBasePillRect, basePillH * 0.5f, basePillH * 0.5f, micOutlinePaint)

        micHighlightPaint.color = micHighlightColor
        canvas.drawRoundRect(micHeadRect, micHeadW * 0.5f, micHeadW * 0.5f, micHighlightPaint)
        canvas.drawRoundRect(micBasePillRect, basePillH * 0.5f, basePillH * 0.5f, micHighlightPaint)

        // LEFT: 31 Audio-Reactive Rounded White Vertical Bars (permanently on LEFT, revealed during expansion)
        val waveAlpha = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
        if (waveAlpha > 0.01f) {
            val waveStart = capsuleLeft + 16f * density
            val waveEnd = (micCx - micHeadW * 1.15f - 10f * density).coerceAtLeast(waveStart + 20f * density)
            val waveWidth = waveEnd - waveStart
            val maxHalfBarH = capsuleH * 0.34f
            val barCount = VoiceCapsuleWaveformMath.BAR_COUNT
            val step = waveWidth / barCount.toFloat()
            val barStrokeW = (step * 0.45f).coerceIn(1.5f * density, 2.7f * density)
            barGlowPaint.strokeWidth = barStrokeW * 1.95f
            barCorePaint.strokeWidth = barStrokeW

            waveClipRect.set(capsuleLeft + 6f * density, capsuleTop, micCx - micHeadW, capsuleBottom)
            waveClipPath.reset()
            waveClipPath.addRoundRect(waveClipRect, corner, corner, Path.Direction.CW)
            val saveWaveClip = canvas.save()
            canvas.clipPath(waveClipPath)

            for (i in 0 until barCount) {
                val ratio = barHeights[i].coerceIn(VoiceCapsuleWaveformMath.IDLE_REST_RATIO, 1f)
                val barHalfH = maxHalfBarH * ratio
                val bx = waveStart + i * step + step * 0.5f

                if (currentState == MicAnimationState.LISTENING && ratio > 0.16f) {
                    barGlowPaint.color = applyAlpha(COLOR_PRIMARY_NEON_CYAN, 0.42f * waveAlpha)
                    canvas.drawLine(bx, micCy - barHalfH, bx, micCy + barHalfH, barGlowPaint)
                }

                val barWhiteAlpha = when (currentState) {
                    MicAnimationState.MIC_IDLE -> (0.58f * breath + 0.16f) * waveAlpha
                    MicAnimationState.PROCESSING -> 0.72f * waveAlpha
                    MicAnimationState.SUCCESS -> 0.92f * waveAlpha
                    else -> if (ratio > 0.14f) waveAlpha else 0.75f * waveAlpha
                }
                barCorePaint.color = applyAlpha(COLOR_WAVEFORM_WHITE, barWhiteAlpha)
                canvas.drawLine(bx, micCy - barHalfH, bx, micCy + barHalfH, barCorePaint)
            }

            canvas.restoreToCount(saveWaveClip)
        }
    }

    private companion object {
        val COLOR_BG_DEEP_BLACK = Color.parseColor("#020609")
        val COLOR_PRIMARY_NEON_CYAN = Color.parseColor("#00DFFF")
        val COLOR_BRIGHT_HIGHLIGHT = Color.parseColor("#8CF5FF")
        val COLOR_DEEP_BLUE_GLOW = Color.parseColor("#007BFF")
        val COLOR_WAVEFORM_WHITE = Color.parseColor("#FFFFFF")

        fun applyAlpha(color: Int, alpha: Float): Int {
            val a = (Color.alpha(color) * alpha.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
            return (color and 0x00FFFFFF) or (a shl 24)
        }
    }
}
