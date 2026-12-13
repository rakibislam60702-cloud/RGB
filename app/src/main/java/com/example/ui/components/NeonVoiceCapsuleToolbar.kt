package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.OnlineVoiceTypingController.MicAnimationState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal object VoiceCapsuleColors {
    val BackgroundDeepBlack = Color(0xFF020609)
    val PrimaryNeonCyan = Color(0xFF00DFFF)
    val BrightCyanHighlight = Color(0xFF8CF5FF)
    val DeepBlueGlow = Color(0xFF007BFF)
    val WaveformWhite = Color(0xFFFFFFFF)
}

/**
 * Shared zero-allocation audio-reactive bar synthesizer for the 31 vertical rounded bars.
 */
internal object VoiceCapsuleWaveformMath {
    const val BAR_COUNT = 31
    const val IDLE_REST_RATIO = 0.085f

    private val envelopeShape = FloatArray(BAR_COUNT) { idx ->
        val t = idx.toFloat() / (BAR_COUNT - 1).toFloat()
        val baseBell = sin(t * PI).toFloat()
        val harmonic = 0.72f + 0.28f * abs(sin(t * PI.toFloat() * 3.0f))
        (0.28f + 0.72f * baseBell) * harmonic
    }

    fun stepBars(
        bars: FloatArray,
        rmsHistory: FloatArray,
        liveAmplitude: Float,
        state: MicAnimationState,
        dtSec: Float,
        elapsedSec: Float
    ) {
        val safeDt = dtSec.coerceIn(0.004f, 0.05f)
        val normalizedAmp = liveAmplitude.coerceIn(0f, 1f)

        for (i in rmsHistory.size - 1 downTo 1) {
            val blend = (safeDt * 18f).coerceIn(0.08f, 0.55f)
            rmsHistory[i] = rmsHistory[i] + (rmsHistory[i - 1] - rmsHistory[i]) * blend
        }
        rmsHistory[0] = normalizedAmp

        val smoothing = (safeDt * 14f).coerceIn(0.10f, 0.45f)
        val decaySmoothing = (safeDt * 9f).coerceIn(0.06f, 0.28f)

        for (i in 0 until BAR_COUNT) {
            val target = when (state) {
                MicAnimationState.MIC_IDLE -> IDLE_REST_RATIO
                MicAnimationState.LISTENING -> {
                    if (normalizedAmp <= 0.015f && rmsHistory[i] <= 0.015f) {
                        IDLE_REST_RATIO
                    } else {
                        val distFromCenter = abs(i - (BAR_COUNT - 1) * 0.5f)
                        val historyIdx = distFromCenter.toInt().coerceIn(0, rmsHistory.size - 1)
                        val localAmp = (normalizedAmp * 0.62f + rmsHistory[historyIdx] * 0.38f).coerceIn(0f, 1f)
                        val subtleVocalRipple = 0.82f + 0.18f * sin(elapsedSec * 7.2f + i * 0.62f)
                        (IDLE_REST_RATIO + localAmp * envelopeShape[i] * subtleVocalRipple * 0.91f)
                            .coerceIn(IDLE_REST_RATIO, 1.0f)
                    }
                }
                MicAnimationState.PROCESSING -> IDLE_REST_RATIO + 0.02f
                MicAnimationState.SUCCESS -> IDLE_REST_RATIO
                MicAnimationState.MIC_CLOSED,
                MicAnimationState.MIC_OFF -> IDLE_REST_RATIO
            }

            val current = bars[i]
            val rate = if (target > current) smoothing else decaySmoothing
            val next = current + (target - current) * rate
            bars[i] = if (abs(next - target) < 0.002f) target else next
        }
    }
}

/**
 * Toolbar-anchored Electric Cyan Neon Microphone Capsule overlay.
 * Occupies the exact existing toolbar height (56dp) with zero added keyboard height:
 * - MIC OFF: renders [toolbarContent] cleanly with zero animations/glow.
 * - MIC ON/IDLE/LISTENING/PROCESSING/SUCCESS: fades out other toolbar icons and smoothly
 *   expands from [micAnchorCenterXPx] into a compact centered capsule (~78% width, 54dp tall)
 *   with white audio-reactive bars on LEFT and neon cyan microphone icon on RIGHT.
 * - MIC CLOSED: smoothly collapses back into [micAnchorCenterXPx] and restores [toolbarContent].
 */
@Composable
fun NeonVoiceCapsuleToolbarOverlay(
    animationState: MicAnimationState,
    audioAmplitudeFlow: StateFlow<Float>,
    micAnchorCenterXPx: Float,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier,
    toolbarContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val isShown = animationState != MicAnimationState.MIC_OFF &&
        animationState != MicAnimationState.MIC_CLOSED
    val isActiveInTree = animationState != MicAnimationState.MIC_OFF

    val expansionProgress by animateFloatAsState(
        targetValue = if (isShown) 1f else 0f,
        animationSpec = tween(
            durationMillis = when {
                reducedMotion -> 1
                isShown -> 290
                else -> 250
            },
            easing = FastOutSlowInEasing
        ),
        label = "neon_capsule_anchor_expansion"
    )

    val liveAmplitude by audioAmplitudeFlow.collectAsState()
    val barHeights = remember {
        FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { VoiceCapsuleWaveformMath.IDLE_REST_RATIO }
    }
    val rmsHistory = remember { FloatArray(VoiceCapsuleWaveformMath.BAR_COUNT) { 0f } }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var frameCounter by remember { mutableIntStateOf(0) }
    var latestAmp by remember { mutableFloatStateOf(0f) }
    latestAmp = liveAmplitude

    var lastState by remember { mutableStateOf(animationState) }
    LaunchedEffect(animationState) {
        if (animationState == MicAnimationState.MIC_OFF) {
            for (i in barHeights.indices) {
                barHeights[i] = VoiceCapsuleWaveformMath.IDLE_REST_RATIO
                rmsHistory[i] = 0f
            }
            elapsedSec = 0f
        }
        lastState = animationState
    }

    val shouldAnimateFrames = (isActiveInTree || expansionProgress > 0.005f) && !reducedMotion
    LaunchedEffect(shouldAnimateFrames, animationState) {
        if (!shouldAnimateFrames) {
            if (isActiveInTree && reducedMotion) {
                VoiceCapsuleWaveformMath.stepBars(
                    bars = barHeights,
                    rmsHistory = rmsHistory,
                    liveAmplitude = latestAmp,
                    state = animationState,
                    dtSec = 0.033f,
                    elapsedSec = 0f
                )
                frameCounter++
            }
            return@LaunchedEffect
        }
        var prevNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (prevNanos == 0L) 0.016f else (frameNanos - prevNanos) / 1_000_000_000f
                prevNanos = frameNanos
                elapsedSec += dt.coerceIn(0.004f, 0.05f)
                VoiceCapsuleWaveformMath.stepBars(
                    bars = barHeights,
                    rmsHistory = rmsHistory,
                    liveAmplitude = latestAmp,
                    state = lastState,
                    dtSec = dt,
                    elapsedSec = elapsedSec
                )
                frameCounter++
            }
        }
    }

    LaunchedEffect(liveAmplitude, reducedMotion) {
        if (reducedMotion && isActiveInTree) {
            VoiceCapsuleWaveformMath.stepBars(
                bars = barHeights,
                rmsHistory = rmsHistory,
                liveAmplitude = liveAmplitude,
                state = animationState,
                dtSec = 0.04f,
                elapsedSec = elapsedSec
            )
            frameCounter++
        }
    }

    val voiceStopCd = stringResource(R.string.cd_voice_mic)
    val capsuleClipPath = remember { Path() }
    val waveClipPath = remember { Path() }
    val blurGlowPaint = remember {
        Paint().apply {
            isAntiAlias = true
            style = PaintingStyle.Stroke
        }
    }

    // Preserves existing toolbar slot height (56dp) with zero added keyboard height
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center
    ) {
        val toolbarAlpha = (1f - expansionProgress * 1.65f).coerceIn(0f, 1f)
        if (toolbarAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = toolbarAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                toolbarContent()
            }
        }

        if (isActiveInTree || expansionProgress > 0.005f) {
            var currentCapsuleRightPx by remember { mutableFloatStateOf(0f) }
            var currentCapsuleHeightPx by remember { mutableFloatStateOf(0f) }
            var currentTotalWidthPx by remember { mutableFloatStateOf(0f) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("voice_neon_capsule")
            ) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameCounter
                val totalW = size.width
                val totalH = size.height
                if (totalW <= 0f || totalH <= 0f) return@Canvas

                val p = expansionProgress.coerceIn(0f, 1f)
                val targetCapsuleW = (totalW * 0.78f).coerceIn(
                    minimumValue = (220.dp.toPx()).coerceAtMost(totalW * 0.90f),
                    maximumValue = 350.dp.toPx()
                )
                val targetLeft = (totalW - targetCapsuleW) * 0.5f
                val targetRight = targetLeft + targetCapsuleW

                val anchorX = if (micAnchorCenterXPx > 0f) micAnchorCenterXPx else (totalW * 0.68f)
                val startHalfW = 20.dp.toPx()
                val startLeft = (anchorX - startHalfW).coerceAtLeast(0f)
                val startRight = (anchorX + startHalfW).coerceAtMost(totalW)

                val capsuleLeft = startLeft + (targetLeft - startLeft) * p
                val capsuleRight = startRight + (targetRight - startRight) * p
                val capsuleW = (capsuleRight - capsuleLeft).coerceAtLeast(36.dp.toPx())

                val startH = 38.dp.toPx()
                val targetH = 54.dp.toPx().coerceAtMost(totalH)
                val capsuleH = startH + (targetH - startH) * p
                val capsuleTop = (totalH - capsuleH) * 0.5f
                val capsuleBottom = capsuleTop + capsuleH
                val corner = capsuleH * 0.5f

                currentCapsuleRightPx = capsuleRight
                currentCapsuleHeightPx = capsuleH
                currentTotalWidthPx = totalW

                val alphaFactor = (p * 1.25f).coerceIn(0f, 1f)
                val breath = if (reducedMotion) 0.82f else {
                    0.62f + 0.38f * (0.5f + 0.5f * sin(elapsedSec * 2.4f))
                }
                val successPulse = if (animationState == MicAnimationState.SUCCESS) {
                    if (reducedMotion) 1.0f else (0.72f + 0.28f * sin(elapsedSec * 8.0f))
                } else 0f

                val outerIntensity = when (animationState) {
                    MicAnimationState.MIC_IDLE -> 0.82f * breath
                    MicAnimationState.LISTENING -> (0.86f + latestAmp * 0.44f).coerceAtMost(1.25f)
                    MicAnimationState.PROCESSING -> 0.95f
                    MicAnimationState.SUCCESS -> 1.28f * successPulse
                    else -> 0.72f
                } * alphaFactor

                // LAYER 3: Realistic deep-blue + soft cyan outer neon glow extending beyond border
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    drawIntoCanvas { canvas ->
                        val fw = blurGlowPaint.asFrameworkPaint()
                        fw.strokeWidth = 7.5.dp.toPx()
                        fw.color = VoiceCapsuleColors.DeepBlueGlow.copy(
                            alpha = (0.36f * outerIntensity).coerceAtMost(0.66f)
                        ).toArgb()
                        fw.maskFilter = BlurMaskFilter(10.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                        canvas.nativeCanvas.drawRoundRect(
                            capsuleLeft, capsuleTop, capsuleRight, capsuleBottom,
                            corner, corner, fw
                        )
                        fw.strokeWidth = 3.2.dp.toPx()
                        fw.color = VoiceCapsuleColors.PrimaryNeonCyan.copy(
                            alpha = (0.44f * outerIntensity).coerceAtMost(0.76f)
                        ).toArgb()
                        fw.maskFilter = BlurMaskFilter(4.5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                        canvas.nativeCanvas.drawRoundRect(
                            capsuleLeft, capsuleTop, capsuleRight, capsuleBottom,
                            corner, corner, fw
                        )
                        fw.maskFilter = null
                    }
                } else {
                    drawRoundRect(
                        color = VoiceCapsuleColors.DeepBlueGlow.copy(alpha = (0.20f * outerIntensity).coerceAtMost(0.42f)),
                        topLeft = Offset(capsuleLeft, capsuleTop),
                        size = Size(capsuleW, capsuleH),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = (0.34f * outerIntensity).coerceAtMost(0.58f)),
                        topLeft = Offset(capsuleLeft, capsuleTop),
                        size = Size(capsuleW, capsuleH),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }

                // Pure deep black capsule interior (#020609)
                drawRoundRect(
                    color = VoiceCapsuleColors.BackgroundDeepBlack.copy(alpha = alphaFactor),
                    topLeft = Offset(capsuleLeft, capsuleTop),
                    size = Size(capsuleW, capsuleH),
                    cornerRadius = CornerRadius(corner, corner)
                )

                val micCx = capsuleRight - corner * 0.90f
                val micCy = capsuleTop + capsuleH * 0.5f

                capsuleClipPath.reset()
                capsuleClipPath.addRoundRect(
                    RoundRect(
                        rect = Rect(capsuleLeft, capsuleTop, capsuleRight, capsuleBottom),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                )

                clipPath(capsuleClipPath) {
                    // LAYER 4: Subtle luminous halo concentrated around the RIGHT microphone icon
                    val micHaloAlpha = if (animationState == MicAnimationState.SUCCESS) {
                        0.34f * successPulse
                    } else {
                        (0.22f * outerIntensity).coerceAtMost(0.36f)
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = micHaloAlpha),
                                VoiceCapsuleColors.DeepBlueGlow.copy(alpha = 0.10f * outerIntensity),
                                Color.Transparent
                            ),
                            center = Offset(micCx, micCy),
                            radius = capsuleH * 0.95f
                        ),
                        radius = capsuleH * 0.95f,
                        center = Offset(micCx, micCy)
                    )

                    // Subtle bottom inner cyan reflection
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.08f * outerIntensity)
                            ),
                            startY = capsuleBottom - 13.dp.toPx(),
                            endY = capsuleBottom
                        ),
                        topLeft = Offset(capsuleLeft, capsuleBottom - 13.dp.toPx()),
                        size = Size(capsuleW, 13.dp.toPx())
                    )

                    // PROCESSING: Subtle cyan-blue traveling light sweep (zero purple/pink)
                    if (animationState == MicAnimationState.PROCESSING && !reducedMotion) {
                        val sweepX = capsuleLeft + (((elapsedSec * 0.92f) % 1.35f - 0.17f) * capsuleW)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    VoiceCapsuleColors.DeepBlueGlow.copy(alpha = 0.16f * alphaFactor),
                                    VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.24f * alphaFactor),
                                    VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.18f * alphaFactor),
                                    Color.Transparent
                                ),
                                startX = sweepX - capsuleW * 0.24f,
                                endX = sweepX + capsuleW * 0.24f
                            ),
                            topLeft = Offset(capsuleLeft, capsuleTop),
                            size = Size(capsuleW, capsuleH)
                        )
                    }

                    // SUCCESS: Soft cyan confirmation glow wash across capsule
                    if (animationState == MicAnimationState.SUCCESS) {
                        drawRect(
                            color = VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.14f * successPulse * alphaFactor),
                            topLeft = Offset(capsuleLeft, capsuleTop),
                            size = Size(capsuleW, capsuleH)
                        )
                    }
                }

                // LAYER 2: Brighter cyan highlight aura along border
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to VoiceCapsuleColors.DeepBlueGlow.copy(alpha = 0.24f * alphaFactor),
                            0.30f to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.46f * alphaFactor),
                            0.78f to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.68f * alphaFactor),
                            1.0f to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.82f * alphaFactor)
                        ),
                        startX = capsuleLeft,
                        endX = capsuleRight
                    ),
                    topLeft = Offset(capsuleLeft, capsuleTop),
                    size = Size(capsuleW, capsuleH),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.4.dp.toPx())
                )

                // LAYER 1: Thin, crisp Electric Cyan Blue capsule outline
                val crispRimBrush = when (animationState) {
                    MicAnimationState.PROCESSING -> {
                        val sweepStop = if (reducedMotion) 0.5f else ((elapsedSec * 0.92f) % 1.35f - 0.17f).coerceIn(0.06f, 0.94f)
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to VoiceCapsuleColors.DeepBlueGlow.copy(alpha = 0.40f * alphaFactor),
                                (sweepStop - 0.15f).coerceIn(0f, 1f) to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = alphaFactor),
                                sweepStop to VoiceCapsuleColors.WaveformWhite.copy(alpha = alphaFactor),
                                (sweepStop + 0.15f).coerceIn(0f, 1f) to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = alphaFactor),
                                1.0f to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.72f * alphaFactor)
                            ),
                            startX = capsuleLeft,
                            endX = capsuleRight
                        )
                    }
                    MicAnimationState.SUCCESS -> Brush.horizontalGradient(
                        colors = listOf(
                            VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = alphaFactor),
                            VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = alphaFactor),
                            VoiceCapsuleColors.WaveformWhite.copy(alpha = alphaFactor),
                            VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = alphaFactor)
                        ),
                        startX = capsuleLeft,
                        endX = capsuleRight
                    )
                    else -> Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to VoiceCapsuleColors.DeepBlueGlow.copy(alpha = 0.40f * alphaFactor),
                            0.28f to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.78f * alphaFactor),
                            0.72f to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = alphaFactor),
                            1.0f to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = alphaFactor)
                        ),
                        startX = capsuleLeft,
                        endX = capsuleRight
                    )
                }
                drawRoundRect(
                    brush = crispRimBrush,
                    topLeft = Offset(capsuleLeft, capsuleTop),
                    size = Size(capsuleW, capsuleH),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.3.dp.toPx())
                )

                // LAYER 5: Slightly brighter cyan-blue lower edge reflection
                val lowerStart = capsuleLeft + corner * 0.48f
                val lowerEnd = capsuleRight - corner * 0.42f
                if (lowerEnd > lowerStart) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.18f to VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.68f * alphaFactor),
                                0.72f to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.94f * alphaFactor),
                                1.0f to Color.Transparent
                            ),
                            startX = lowerStart,
                            endX = lowerEnd
                        ),
                        start = Offset(lowerStart, capsuleBottom),
                        end = Offset(lowerEnd, capsuleBottom),
                        strokeWidth = 3.0.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.24f to VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.85f * alphaFactor),
                                0.74f to VoiceCapsuleColors.WaveformWhite.copy(alpha = 0.95f * alphaFactor),
                                1.0f to Color.Transparent
                            ),
                            startX = lowerStart,
                            endX = lowerEnd
                        ),
                        start = Offset(lowerStart, capsuleBottom),
                        end = Offset(lowerEnd, capsuleBottom),
                        strokeWidth = 1.15.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // RIGHT: Reference-matched Neon Microphone Icon (36-40dp visual height, permanently on RIGHT)
                val micScale = (0.76f + 0.24f * p)
                val micVisualSize = (38.dp.toPx().coerceAtMost(capsuleH * 0.74f)) * micScale
                val micHeadW = micVisualSize * 0.40f
                val micHeadH = micVisualSize * 0.54f
                val micTopLeft = Offset(micCx - micHeadW * 0.5f, micCy - micHeadH * 0.76f)
                val cradleLeft = micCx - micHeadW * 0.88f
                val cradleTop = micCy - micHeadH * 0.36f
                val cradleSize = Size(micHeadW * 1.76f, micHeadH * 0.94f)
                val stemTopY = micCy + micHeadH * 0.58f
                val stemBottomY = micCy + micHeadH * 0.82f
                val basePillW = micHeadW * 1.46f
                val basePillH = 3.6.dp.toPx()
                val baseTopLeft = Offset(micCx - basePillW * 0.5f, stemBottomY)

                val micGlowColor = VoiceCapsuleColors.DeepBlueGlow.copy(
                    alpha = (0.50f * outerIntensity).coerceAtMost(0.75f)
                )
                val micOutlineColor = VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = alphaFactor)
                val micHighlightColor = VoiceCapsuleColors.BrightCyanHighlight.copy(alpha = 0.82f * alphaFactor)

                // Soft cyan-blue aura behind mic line-art
                drawRoundRect(
                    color = micGlowColor,
                    topLeft = micTopLeft,
                    size = Size(micHeadW, micHeadH),
                    cornerRadius = CornerRadius(micHeadW * 0.5f, micHeadW * 0.5f),
                    style = Stroke(width = 5.0.dp.toPx())
                )
                drawArc(
                    color = micGlowColor,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cradleLeft, cradleTop),
                    size = cradleSize,
                    style = Stroke(width = 5.0.dp.toPx(), cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = micGlowColor,
                    topLeft = baseTopLeft,
                    size = Size(basePillW, basePillH),
                    cornerRadius = CornerRadius(basePillH * 0.5f, basePillH * 0.5f),
                    style = Stroke(width = 4.6.dp.toPx())
                )

                // Crisp cyan neon outline (head + U cradle + stem + rounded base pill)
                val micStrokeW = 1.9.dp.toPx()
                drawRoundRect(
                    color = micOutlineColor,
                    topLeft = micTopLeft,
                    size = Size(micHeadW, micHeadH),
                    cornerRadius = CornerRadius(micHeadW * 0.5f, micHeadW * 0.5f),
                    style = Stroke(width = micStrokeW)
                )
                drawArc(
                    color = micOutlineColor,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cradleLeft, cradleTop),
                    size = cradleSize,
                    style = Stroke(width = micStrokeW, cap = StrokeCap.Round)
                )
                drawLine(
                    color = micOutlineColor,
                    start = Offset(micCx, stemTopY),
                    end = Offset(micCx, stemBottomY),
                    strokeWidth = micStrokeW,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = micOutlineColor,
                    topLeft = baseTopLeft,
                    size = Size(basePillW, basePillH),
                    cornerRadius = CornerRadius(basePillH * 0.5f, basePillH * 0.5f),
                    style = Stroke(width = micStrokeW)
                )

                // Inner bright cyan highlight core
                val innerStrokeW = 0.8.dp.toPx()
                drawRoundRect(
                    color = micHighlightColor,
                    topLeft = micTopLeft,
                    size = Size(micHeadW, micHeadH),
                    cornerRadius = CornerRadius(micHeadW * 0.5f, micHeadW * 0.5f),
                    style = Stroke(width = innerStrokeW)
                )
                drawRoundRect(
                    color = micHighlightColor,
                    topLeft = baseTopLeft,
                    size = Size(basePillW, basePillH),
                    cornerRadius = CornerRadius(basePillH * 0.5f, basePillH * 0.5f),
                    style = Stroke(width = innerStrokeW)
                )

                // LEFT: 31 Audio-Reactive Rounded White Vertical Bars (permanently on LEFT, revealed as capsule expands)
                val waveAlpha = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
                if (waveAlpha > 0.01f) {
                    val waveStart = capsuleLeft + 16.dp.toPx()
                    val waveEnd = (micCx - micHeadW * 1.15f - 10.dp.toPx()).coerceAtLeast(waveStart + 20.dp.toPx())
                    val waveWidth = waveEnd - waveStart
                    val maxHalfBarH = capsuleH * 0.34f
                    val barCount = VoiceCapsuleWaveformMath.BAR_COUNT
                    val step = waveWidth / barCount.toFloat()
                    val barStrokeW = (step * 0.45f).coerceIn(1.5.dp.toPx(), 2.7.dp.toPx())

                    waveClipPath.reset()
                    waveClipPath.addRoundRect(
                        RoundRect(
                            rect = Rect(capsuleLeft + 6.dp.toPx(), capsuleTop, micCx - micHeadW, capsuleBottom),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                    )
                    clipPath(waveClipPath) {
                        for (i in 0 until barCount) {
                            val ratio = barHeights[i].coerceIn(VoiceCapsuleWaveformMath.IDLE_REST_RATIO, 1f)
                            val barHalfH = maxHalfBarH * ratio
                            val bx = waveStart + i * step + step * 0.5f

                            if (animationState == MicAnimationState.LISTENING && ratio > 0.16f) {
                                drawLine(
                                    color = VoiceCapsuleColors.PrimaryNeonCyan.copy(alpha = 0.42f * waveAlpha),
                                    start = Offset(bx, micCy - barHalfH),
                                    end = Offset(bx, micCy + barHalfH),
                                    strokeWidth = barStrokeW * 1.95f,
                                    cap = StrokeCap.Round
                                )
                            }

                            val barWhiteAlpha = when (animationState) {
                                MicAnimationState.MIC_IDLE -> (0.58f * breath + 0.16f) * waveAlpha
                                MicAnimationState.PROCESSING -> 0.72f * waveAlpha
                                MicAnimationState.SUCCESS -> 0.92f * waveAlpha
                                else -> if (ratio > 0.14f) waveAlpha else 0.75f * waveAlpha
                            }
                            drawLine(
                                color = VoiceCapsuleColors.WaveformWhite.copy(alpha = barWhiteAlpha),
                                start = Offset(bx, micCy - barHalfH),
                                end = Offset(bx, micCy + barHalfH),
                                strokeWidth = barStrokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Accessible 48dp tap target anchored over the RIGHT microphone icon
            if (currentTotalWidthPx > 0f && currentCapsuleRightPx > 0f) {
                val density = LocalDensity.current
                val micCenterOffsetFromCenterDp = with(density) {
                    val containerCenter = currentTotalWidthPx * 0.5f
                    val corner = currentCapsuleHeightPx * 0.5f
                    val micCx = currentCapsuleRightPx - corner * 0.90f
                    (micCx - containerCenter).toDp()
                }
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .offset(x = micCenterOffsetFromCenterDp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = voiceStopCd }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleVoice
                        )
                        .testTag("voice_wave_mic_toggle")
                )
            }
        }
    }
}
