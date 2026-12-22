package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.BanglaGuideScript
import com.example.model.ImeStatus
import com.example.ui.theme.GlassDialogSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class FeatureTourTarget {
    HOME_SETUP_TAB,
    HOME_KEYBOARD_TAB,
    AI_HUB,
    HOME_PHOTOS_THEMES,
    NAV_LANGUAGES,
    NAV_EFFECTS,
    NAV_FEEL,
    NAV_SETTINGS,
    NAV_DEVICE_INFO,
    NAV_STUDIO,
    ENABLE_KEYBOARD,
    SELECT_KEYBOARD,
    EFFECTS_THEMES_TAB,
    ADD_LANGUAGES,
    RGB_STICKER,
    FONTS_AND_CLIPBOARD,
    VOICE_AND_GLOBE,
    TOUCH_SPARK_DECK
}

class FeatureTourCoordinates {
    val rects = mutableStateMapOf<FeatureTourTarget, Rect>()
    private var clipboardRect: Rect? = null
    private var fontsRect: Rect? = null

    fun register(target: FeatureTourTarget, rect: Rect) {
        if (rect.width > 1f && rect.height > 1f) {
            rects[target] = rect
        }
    }

    fun registerClipboard(rect: Rect) {
        if (rect.width > 1f && rect.height > 1f) {
            clipboardRect = rect
            updateFontsAndClipboardUnion()
        }
    }

    fun registerFonts(rect: Rect) {
        if (rect.width > 1f && rect.height > 1f) {
            fontsRect = rect
            updateFontsAndClipboardUnion()
        }
    }

    private fun updateFontsAndClipboardUnion() {
        val c = clipboardRect
        val f = fontsRect
        val combined = when {
            c != null && f != null -> Rect(
                left = minOf(c.left, f.left),
                top = minOf(c.top, f.top),
                right = maxOf(c.right, f.right),
                bottom = maxOf(c.bottom, f.bottom)
            )
            c != null -> c
            f != null -> f
            else -> null
        }
        if (combined != null) {
            rects[FeatureTourTarget.FONTS_AND_CLIPBOARD] = combined
        }
    }
}

@Immutable
data class TourStepSpec(
    val target: FeatureTourTarget,
    val stepNumber: Int,
    val totalSteps: Int,
    val englishTitle: String,
    val bengaliInstruction: String,
    val voiceScript: BanglaGuideScript
)

@Immutable
data class TourTapOutcome(
    val nextStepIndex: Int,
    val isCompleted: Boolean
)

@Immutable
data class SpotlightGeometry(
    val holeRect: Rect,
    val circleCenter: Offset,
    val circleRadius: Float
)

internal fun buildInteractiveTourSteps(@Suppress("UNUSED_PARAMETER") imeStatus: ImeStatus): List<TourStepSpec> {
    val total = 4
    return listOf(
        TourStepSpec(
            target = FeatureTourTarget.ENABLE_KEYBOARD,
            stepNumber = 1,
            totalSteps = total,
            englishTitle = "Enable Zara Keyboard",
            bengaliInstruction = "এবার তোমার Zara Keyboard-টাকে চালু করে নাও। আমি দেখিয়ে দিচ্ছি কীভাবে করতে হবে!",
            voiceScript = BanglaGuideScript.STEP_1
        ),
        TourStepSpec(
            target = FeatureTourTarget.SELECT_KEYBOARD,
            stepNumber = 2,
            totalSteps = total,
            englishTitle = "Activate Zara Keyboard",
            bengaliInstruction = "দারুণ! এবার Zara Keyboard-টা Active করে দাও। তাহলেই আমরা এগিয়ে যেতে পারব!",
            voiceScript = BanglaGuideScript.STEP_2
        ),
        TourStepSpec(
            target = FeatureTourTarget.NAV_EFFECTS,
            stepNumber = 3,
            totalSteps = total,
            englishTitle = "Effects",
            bengaliInstruction = "এবার Effects-এ একটু দেখে নাও। বেশ মজার কিছু জিনিস আছে!",
            voiceScript = BanglaGuideScript.TOUR_EFFECTS
        ),
        TourStepSpec(
            target = FeatureTourTarget.EFFECTS_THEMES_TAB,
            stepNumber = 4,
            totalSteps = total,
            englishTitle = "Themes",
            bengaliInstruction = "আর এবার Themes! নিজের পছন্দমতো সাজিয়ে নাও!",
            voiceScript = BanglaGuideScript.TOUR_THEMES
        )
    )
}

internal fun resolveTourTapOutcome(
    steps: List<TourStepSpec>,
    currentStepIndex: Int,
    tappedTarget: FeatureTourTarget
): TourTapOutcome? {
    if (steps.isEmpty()) return null
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    if (steps[safeIndex].target != tappedTarget) return null
    return if (safeIndex < steps.lastIndex) {
        TourTapOutcome(nextStepIndex = safeIndex + 1, isCompleted = false)
    } else {
        TourTapOutcome(nextStepIndex = 0, isCompleted = true)
    }
}

internal fun computeSpotlightGeometry(
    targetRect: Rect,
    screenWidth: Float,
    screenHeight: Float,
    paddingPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float
): SpotlightGeometry {
    val safeW = screenWidth.coerceAtLeast(1f)
    val safeH = screenHeight.coerceAtLeast(1f)
    val clampedLeft = targetRect.left.coerceIn(0f, safeW)
    val clampedTop = targetRect.top.coerceIn(0f, safeH)
    val clampedRight = targetRect.right.coerceIn(clampedLeft, safeW)
    val clampedBottom = targetRect.bottom.coerceIn(clampedTop, safeH)
    val hole = Rect(clampedLeft, clampedTop, clampedRight, clampedBottom)

    val isWideCard = hole.width > hole.height * 2.2f
    val rawRadius = if (isWideCard) {
        hole.height * 0.5f + paddingPx
    } else {
        maxOf(hole.width, hole.height) * 0.5f + paddingPx
    }
    val radius = rawRadius.coerceIn(minRadiusPx, maxRadiusPx.coerceAtLeast(minRadiusPx))
    return SpotlightGeometry(
        holeRect = hole,
        circleCenter = hole.center,
        circleRadius = radius
    )
}

internal fun computeOverlayBlockerRects(
    screenWidth: Float,
    screenHeight: Float,
    holeRect: Rect
): List<Rect> {
    val safeW = screenWidth.coerceAtLeast(0f)
    val safeH = screenHeight.coerceAtLeast(0f)
    val left = holeRect.left.coerceIn(0f, safeW)
    val top = holeRect.top.coerceIn(0f, safeH)
    val right = holeRect.right.coerceIn(left, safeW)
    val bottom = holeRect.bottom.coerceIn(top, safeH)

    val blockers = mutableListOf<Rect>()
    if (top > 1f) {
        blockers.add(Rect(0f, 0f, safeW, top))
    }
    if (safeH - bottom > 1f) {
        blockers.add(Rect(0f, bottom, safeW, safeH))
    }
    if (left > 1f && bottom - top > 1f) {
        blockers.add(Rect(0f, top, left, bottom))
    }
    if (safeW - right > 1f && bottom - top > 1f) {
        blockers.add(Rect(right, top, safeW, bottom))
    }
    return blockers
}

internal fun isPointInsideTargetHole(point: Offset, holeRect: Rect): Boolean {
    return point.x in holeRect.left..holeRect.right && point.y in holeRect.top..holeRect.bottom
}

/**
 * Interactive Circular-Spotlight + Animated Curved-Arrow Guided Setup Overlay:
 * - Dimmed scrim with EvenOdd circular spotlight cutout over ONLY the active real UI control.
 * - Taps inside the spotlighted target pass straight through to the genuine underlying Compose view.
 * - Taps outside the spotlight target (excluding top-right SKIP and card Stop/Replay buttons) are
 *   intercepted cleanly, never advance or trigger wrong UI controls, and invoke `onWrongAreaTapped`.
 */
@Composable
fun MinimalCurvedArrowTourOverlay(
    coordinates: FeatureTourCoordinates,
    imeStatus: ImeStatus,
    currentStepIndex: Int,
    isVoiceSpeaking: Boolean,
    wrongHintBannerText: String?,
    wrongTapPulseTick: Int,
    onActiveTargetChanged: (FeatureTourTarget) -> Unit,
    onWrongAreaTapped: () -> Unit,
    onReplayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSkipOrClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(imeStatus.isEnabled, imeStatus.isSelected) {
        buildInteractiveTourSteps(imeStatus)
    }
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val density = LocalDensity.current
    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var showWrongBorderPulse by remember { mutableStateOf(false) }

    LaunchedEffect(safeIndex, step.target) {
        onActiveTargetChanged(step.target)
    }

    LaunchedEffect(wrongTapPulseTick) {
        if (wrongTapPulseTick > 0) {
            showWrongBorderPulse = true
            delay(900L)
            showWrongBorderPulse = false
        }
    }

    val floatTransition = rememberInfiniteTransition(label = "curved_arrow_float")
    val floatDp by floatTransition.animateFloat(
        initialValue = -3f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_float_offset"
    )
    val glowAlpha by floatTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_glow_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayOriginInRoot = coords.positionInRoot()
            }
            .testTag("minimal_curved_arrow_tour_overlay")
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val rawRectInRoot = coordinates.rects[step.target]
        val localMeasuredRect = rawRectInRoot?.let {
            Rect(
                left = it.left - overlayOriginInRoot.x,
                top = it.top - overlayOriginInRoot.y,
                right = it.right - overlayOriginInRoot.x,
                bottom = it.bottom - overlayOriginInRoot.y
            )
        }

        val targetRect = if (localMeasuredRect != null && localMeasuredRect.width > 2f && localMeasuredRect.height > 2f) {
            localMeasuredRect
        } else {
            val fallbackW = screenW * 0.52f
            val fallbackH = with(density) { 56.dp.toPx() }
            val left = (screenW - fallbackW) / 2f
            val top = when (step.target) {
                FeatureTourTarget.NAV_EFFECTS -> screenH - with(density) { 78.dp.toPx() }
                FeatureTourTarget.EFFECTS_THEMES_TAB -> screenH * 0.24f
                else -> screenH * 0.42f
            }
            Rect(left, top, left + fallbackW, top + fallbackH)
        }

        val animTargetCenterX by animateFloatAsState(
            targetValue = targetRect.center.x,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "target_cx"
        )
        val animTargetTop by animateFloatAsState(
            targetValue = targetRect.top,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "target_top"
        )
        val animTargetBottom by animateFloatAsState(
            targetValue = targetRect.bottom,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "target_bottom"
        )
        val animTargetWidth by animateFloatAsState(
            targetValue = targetRect.width,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "target_w"
        )
        val animTargetHeight by animateFloatAsState(
            targetValue = targetRect.height,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "target_h"
        )

        val liveRect = Rect(
            left = animTargetCenterX - animTargetWidth / 2f,
            top = animTargetTop,
            right = animTargetCenterX + animTargetWidth / 2f,
            bottom = animTargetBottom.coerceAtLeast(animTargetTop + animTargetHeight)
        )

        val spotlight = computeSpotlightGeometry(
            targetRect = liveRect,
            screenWidth = screenW,
            screenHeight = screenH,
            paddingPx = with(density) { 10.dp.toPx() },
            minRadiusPx = with(density) { 38.dp.toPx() },
            maxRadiusPx = with(density) { 64.dp.toPx() }
        )

        // 1. Visual Layer: Dimmed scrim with circular spotlight hole & glowing pulse halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val circleOval = Rect(
                left = spotlight.circleCenter.x - spotlight.circleRadius,
                top = spotlight.circleCenter.y - spotlight.circleRadius,
                right = spotlight.circleCenter.x + spotlight.circleRadius,
                bottom = spotlight.circleCenter.y + spotlight.circleRadius
            )
            val scrimPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addOval(circleOval)
            }
            drawPath(
                path = scrimPath,
                color = Color(0xBD04010A)
            )

            val ringBrush = if (showWrongBorderPulse) {
                Brush.linearGradient(listOf(NeonAmber, NeonMagenta, NeonCyan))
            } else {
                Brush.linearGradient(listOf(NeonCyan, Color(0xFF4F46E5), NeonViolet))
            }

            drawCircle(
                color = (if (showWrongBorderPulse) NeonAmber else NeonViolet).copy(alpha = 0.24f * glowAlpha),
                radius = spotlight.circleRadius + 8.dp.toPx(),
                center = spotlight.circleCenter,
                style = Stroke(width = 5.dp.toPx())
            )
            drawCircle(
                brush = ringBrush,
                radius = spotlight.circleRadius,
                center = spotlight.circleCenter,
                alpha = glowAlpha,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }

        // 2. Touch Blocker Layer: Blocks every tap outside spotlight hole & invokes wrong-click feedback
        val blockerRects = computeOverlayBlockerRects(
            screenWidth = screenW,
            screenHeight = screenH,
            holeRect = targetRect
        )
        blockerRects.forEachIndexed { idx, rect ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(
                        width = with(density) { rect.width.toDp() },
                        height = with(density) { rect.height.toDp() }
                    )
                    .pointerInput(step.target, idx) {
                        detectTapGestures {
                            onWrongAreaTapped()
                        }
                    }
                    .testTag("tour_blocker_$idx")
            )
        }

        // 3. Animated Curved Pointer Arrow pointing directly at the spotlighted target
        val placeAboveTarget = liveRect.center.y > screenH * 0.48f
        val arrowSizeDp = 50.dp
        val arrowPx = with(density) { arrowSizeDp.toPx() }
        val floatPx = with(density) { floatDp.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }

        val pointFromRight = liveRect.center.x < screenW * 0.68f
        val arrowX = if (pointFromRight) {
            (liveRect.center.x + with(density) { 10.dp.toPx() } + floatPx * 0.6f)
                .coerceIn(marginPx, (screenW - arrowPx - marginPx).coerceAtLeast(marginPx))
        } else {
            (liveRect.center.x - arrowPx - with(density) { 10.dp.toPx() } - floatPx * 0.6f)
                .coerceIn(marginPx, (screenW - arrowPx - marginPx).coerceAtLeast(marginPx))
        }

        val spotlightTopEdge = spotlight.circleCenter.y - spotlight.circleRadius
        val spotlightBottomEdge = spotlight.circleCenter.y + spotlight.circleRadius
        val topSafeForSkipPx = with(density) { 78.dp.toPx() }

        val arrowY = if (placeAboveTarget) {
            (spotlightTopEdge - arrowPx + with(density) { 4.dp.toPx() } - floatPx)
                .coerceAtLeast(topSafeForSkipPx)
        } else {
            (spotlightBottomEdge - with(density) { 4.dp.toPx() } + floatPx)
                .coerceAtMost((screenH - arrowPx - with(density) { 96.dp.toPx() }).coerceAtLeast(topSafeForSkipPx))
        }

        val rotationAngle = when {
            placeAboveTarget && pointFromRight -> -18f
            placeAboveTarget && !pointFromRight -> -105f
            !placeAboveTarget && pointFromRight -> 70f
            else -> 155f
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(arrowX.roundToInt(), arrowY.roundToInt()) }
                .size(arrowSizeDp)
                .graphicsLayer { rotationZ = rotationAngle }
                .testTag("guide_curved_arrow")
        ) {
            CurvedGuideArrowCanvas(
                glowAlpha = glowAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 4. Compact Instruction Card (positioned away from target and top-right SKIP button)
        val bubbleMaxW = minOf(maxWidth - 28.dp, 340.dp)
        val bubbleW = with(density) { bubbleMaxW.toPx() }
        val estimatedCardH = with(density) { 116.dp.toPx() }
        val bottomSafePx = with(density) { 24.dp.toPx() }
        val bubbleX = ((screenW - bubbleW) / 2f).coerceAtLeast(marginPx)

        val desiredBubbleY = if (placeAboveTarget) {
            (arrowY - estimatedCardH - with(density) { 10.dp.toPx() })
        } else {
            (arrowY + arrowPx + with(density) { 10.dp.toPx() })
        }
        val maxAllowedBubbleY = (screenH - estimatedCardH - bottomSafePx).coerceAtLeast(topSafeForSkipPx)
        val bubbleY = desiredBubbleY.coerceIn(topSafeForSkipPx, maxAllowedBubbleY)

        Column(
            modifier = Modifier
                .offset { IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt()) }
                .widthIn(min = 240.dp, max = bubbleMaxW)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = NeonViolet.copy(alpha = 0.45f),
                    spotColor = NeonCyan.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xF5140928),
                            Color(0xF5080514)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = if (showWrongBorderPulse) {
                        Brush.horizontalGradient(listOf(NeonAmber, NeonMagenta, NeonCyan))
                    } else {
                        Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF4F46E5), NeonViolet))
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 14.dp, vertical = 11.dp)
                .testTag("guide_instruction_pill"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(NeonViolet.copy(alpha = 0.24f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "STEP ${step.stepNumber} OF ${step.totalSteps}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonCyan,
                        modifier = Modifier.testTag("tour_step_progress_label")
                    )
                }

                Text(
                    text = step.englishTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )

                // Voice Replay control
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1238))
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), CircleShape)
                        .clickable(onClick = onReplayVoice)
                        .semantics { contentDescription = "Replay voice guidance" }
                        .testTag("tour_voice_replay_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVoiceSpeaking) Icons.Filled.VolumeUp else Icons.Filled.Refresh,
                        contentDescription = "Replay voice",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Voice Stop control
                if (isVoiceSpeaking) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF281034))
                            .border(1.dp, NeonMagenta.copy(alpha = 0.65f), CircleShape)
                            .clickable(onClick = onStopVoice)
                            .semantics { contentDescription = "Stop voice guidance" }
                            .testTag("tour_voice_stop_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop voice",
                            tint = NeonMagenta,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = wrongHintBannerText ?: step.bengaliInstruction,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (wrongHintBannerText != null) NeonAmber else TextPrimary,
                modifier = Modifier.testTag("tour_instruction_text")
            )
        }

        // 5. Top-Right SKIP Button (always unobstructed, respects Android status bar & cutouts)
        OnboardingTopRightSkipButton(
            onSkip = onSkipOrClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 8.dp, end = 12.dp)
        )
    }
}

@Composable
internal fun OnboardingTopRightSkipButton(
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .zIndex(10f)
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = NeonViolet.copy(alpha = 0.35f),
                spotColor = NeonCyan.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xB80E0720))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(NeonViolet.copy(alpha = 0.65f), NeonCyan.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onSkip)
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .semantics { contentDescription = "Skip onboarding guide" }
            .testTag("onboarding_skip_btn"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "SKIP",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = Color(0xFFE9E4FF)
        )
    }
}

@Composable
internal fun CurvedGuideArrowCanvas(
    glowAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF00E5FF).copy(alpha = 0.38f * glowAlpha),
                    Color(0xFF7C3AED).copy(alpha = 0.20f * glowAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.42f, h * 0.56f),
                radius = w * 0.56f
            )
        )

        val depthOffsetY = h * 0.055f
        val depthPath = Path().apply {
            moveTo(w * 0.92f, h * 0.18f + depthOffsetY)
            quadraticTo(w * 0.66f, h * 0.47f + depthOffsetY, w * 0.36f, h * 0.50f + depthOffsetY)
            lineTo(w * 0.40f, h * 0.36f + depthOffsetY)
            lineTo(w * 0.08f, h * 0.57f + depthOffsetY)
            lineTo(w * 0.38f, h * 0.77f + depthOffsetY)
            lineTo(w * 0.35f, h * 0.64f + depthOffsetY)
            quadraticTo(w * 0.70f, h * 0.59f + depthOffsetY, w * 0.92f, h * 0.18f + depthOffsetY)
            close()
        }
        drawPath(
            path = depthPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4F46E5), Color(0xFF1D4ED8), Color(0xFF00A3FF)),
                start = Offset(w * 0.1f, h * 0.6f),
                end = Offset(w * 0.9f, h * 0.2f)
            )
        )

        val mainPath = Path().apply {
            moveTo(w * 0.92f, h * 0.18f)
            quadraticTo(w * 0.66f, h * 0.47f, w * 0.36f, h * 0.50f)
            lineTo(w * 0.40f, h * 0.36f)
            lineTo(w * 0.08f, h * 0.57f)
            lineTo(w * 0.38f, h * 0.77f)
            lineTo(w * 0.35f, h * 0.64f)
            quadraticTo(w * 0.70f, h * 0.59f, w * 0.92f, h * 0.18f)
            close()
        }
        drawPath(
            path = mainPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF7C3AED),
                    Color(0xFF2563EB),
                    Color(0xFF00B7FF),
                    Color(0xFF00F0FF)
                ),
                start = Offset(w * 0.08f, h * 0.58f),
                end = Offset(w * 0.92f, h * 0.18f)
            )
        )

        val shinePath = Path().apply {
            moveTo(w * 0.90f, h * 0.19f)
            quadraticTo(w * 0.65f, h * 0.46f, w * 0.36f, h * 0.49f)
            lineTo(w * 0.39f, h * 0.37f)
            lineTo(w * 0.10f, h * 0.57f)
        }
        drawPath(
            path = shinePath,
            color = Color.White.copy(alpha = 0.48f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

@Composable
fun FinalLifetimeVipAutoBanner(
    visible: Boolean,
    @Suppress("UNUSED_PARAMETER") freeTrialDays: Int = 7,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(360)) + scaleOut(targetScale = 0.95f, animationSpec = tween(360))
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(GlassDialogSurface.copy(alpha = 0.96f))
                    .border(
                        width = 1.3.dp,
                        brush = Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan, NeonViolet)),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("final_vip_auto_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "সম্পন্ন",
                    tint = NeonEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "You're all set!",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
