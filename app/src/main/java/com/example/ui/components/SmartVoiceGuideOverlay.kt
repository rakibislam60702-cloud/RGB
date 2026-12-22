package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.VoiceGuideStep
import com.example.engine.VoiceGuideUiModel
import com.example.model.ImeStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.rememberNeonBorderBrush
import kotlin.math.roundToInt

private val GuideFullScreenBackdrop = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF020105),
        Color(0xFF0B031C),
        Color(0xFF1D0A3E),
        Color(0xFF0D0420),
        Color(0xFF030108)
    )
)

/**
 * Synchronized 6-step Smart Voice Guide Overlay driven 1:1 by [VoiceGuideUiModel].
 *
 * Steps 1 (Welcome), 4 (Setup Complete), and 5 (Start Using) render focused full-screen stages
 * using Zara Keyboard's existing brand components; Steps 2 (Enable), 3 (Activate), and 6 (Effects)
 * spotlight the genuine live UI controls inside StudioTab.STUDIO / StudioTab.EFFECTS with subtle,
 * non-distracting progress & Replay / Continue controls.
 */
@Composable
fun SmartVoiceGuideOverlay(
    uiModel: VoiceGuideUiModel,
    imeStatus: ImeStatus,
    coordinates: FeatureTourCoordinates,
    onActiveTargetChanged: (FeatureTourTarget?) -> Unit,
    onReplayClick: () -> Unit,
    onContinueClick: () -> Unit,
    onStepPrimaryActionClick: () -> Unit,
    onSkipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiModel.isVisible) return

    BackHandler {
        onSkipClick()
    }

    val activeTarget: FeatureTourTarget? = when (uiModel.step) {
        VoiceGuideStep.ENABLE_KEYBOARD -> FeatureTourTarget.ENABLE_KEYBOARD
        VoiceGuideStep.ACTIVATE_KEYBOARD -> FeatureTourTarget.SELECT_KEYBOARD
        VoiceGuideStep.EFFECTS -> FeatureTourTarget.NAV_EFFECTS
        else -> null
    }

    LaunchedEffect(uiModel.step, activeTarget) {
        onActiveTargetChanged(activeTarget)
    }

    AnimatedContent(
        targetState = uiModel.step,
        transitionSpec = {
            fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
        },
        label = "smart_voice_guide_step_transition",
        modifier = modifier
            .fillMaxSize()
            .testTag("smart_voice_guide_overlay")
    ) { step ->
        when (step) {
            VoiceGuideStep.WELCOME,
            VoiceGuideStep.SETUP_COMPLETE,
            VoiceGuideStep.START_USING -> {
                FullScreenSynchronizedGuideStage(
                    uiModel = uiModel,
                    imeStatus = imeStatus,
                    onReplayClick = onReplayClick,
                    onContinueClick = onContinueClick,
                    onStartUsingClick = onStepPrimaryActionClick,
                    onSkipClick = onSkipClick
                )
            }

            VoiceGuideStep.ENABLE_KEYBOARD,
            VoiceGuideStep.ACTIVATE_KEYBOARD,
            VoiceGuideStep.EFFECTS -> {
                SpotlightSynchronizedGuideStage(
                    uiModel = uiModel,
                    target = when (step) {
                        VoiceGuideStep.ENABLE_KEYBOARD -> FeatureTourTarget.ENABLE_KEYBOARD
                        VoiceGuideStep.ACTIVATE_KEYBOARD -> FeatureTourTarget.SELECT_KEYBOARD
                        else -> FeatureTourTarget.NAV_EFFECTS
                    },
                    coordinates = coordinates,
                    onReplayClick = onReplayClick,
                    onContinueClick = onContinueClick,
                    onSkipClick = onSkipClick
                )
            }
        }
    }
}

@Composable
private fun FullScreenSynchronizedGuideStage(
    uiModel: VoiceGuideUiModel,
    imeStatus: ImeStatus,
    onReplayClick: () -> Unit,
    onContinueClick: () -> Unit,
    onStartUsingClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val subtlePulse = rememberInfiniteTransition(label = "guide_stage_glow")
    val glowAlpha by subtlePulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stage_glow_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GuideFullScreenBackdrop)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF5B21B6).copy(alpha = 0.30f * glowAlpha),
                            NeonCyan.copy(alpha = 0.10f * glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.40f),
                        radius = size.minDimension * 0.62f
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            VoiceGuideStepProgressHeader(
                stepNumber = uiModel.stepNumber,
                totalSteps = uiModel.totalSteps,
                progressFraction = uiModel.progressFraction,
                title = uiModel.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 42.dp)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(vertical = 18.dp)
            ) {
                when (uiModel.step) {
                    VoiceGuideStep.WELCOME -> {
                        ForcedNewAppIcon(
                            logoResId = R.drawable.zara_keyboard_logo,
                            size = 118.dp,
                            modifier = Modifier
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    ambientColor = NeonViolet,
                                    spotColor = NeonCyan
                                )
                                .border(
                                    width = 1.8.dp,
                                    brush = rememberNeonBorderBrush(minAlpha = 0.55f, maxAlpha = 0.95f),
                                    shape = RoundedCornerShape(28.dp)
                                )
                        )
                        Text(
                            text = "Zara Keyboard",
                            fontFamily = OrbitronFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Rakib Official",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }

                    VoiceGuideStep.SETUP_COMPLETE,
                    VoiceGuideStep.START_USING -> {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            NeonEmerald.copy(alpha = 0.28f),
                                            NeonViolet.copy(alpha = 0.14f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(listOf(NeonEmerald, NeonCyan)),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = uiModel.title,
                                tint = NeonEmerald,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xA6140A2B))
                                .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GuideStatusCircle(
                                icon = Icons.Filled.Keyboard,
                                label = "IME On",
                                done = imeStatus.isEnabled
                            )
                            GuideStatusCircle(
                                icon = Icons.Filled.TouchApp,
                                label = "IME Active",
                                done = imeStatus.isSelected
                            )
                        }
                    }

                    else -> Unit
                }

                // Synchronized single-step instruction card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xBF120926))
                        .border(1.2.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = uiModel.subtitle,
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = uiModel.synchronizedInstructionText,
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("voice_guide_instruction_text")
                    )
                }

                // Highlighted "Start Using Zara Keyboard" button in Step 5
                if (uiModel.step == VoiceGuideStep.START_USING) {
                    Button(
                        onClick = onStartUsingClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = NeonEmerald.copy(alpha = 0.45f),
                                spotColor = NeonCyan.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF059669),
                                        Color(0xFF0891B2),
                                        Color(0xFF6D28D9)
                                    )
                                )
                            )
                            .border(
                                width = 1.6.dp,
                                brush = Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan)),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("onboarding_completion_done_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Start Using Zara Keyboard",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start Using Zara Keyboard",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            VoiceGuideControlsRow(
                uiModel = uiModel,
                onReplayClick = onReplayClick,
                onContinueClick = onContinueClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }

        // Drawn LAST with high zIndex so the full-screen scrollable Column never blocks SKIP clicks.
        OnboardingTopRightSkipButton(
            onSkip = onSkipClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(top = 10.dp, end = 14.dp)
        )
    }
}

@Composable
private fun SpotlightSynchronizedGuideStage(
    uiModel: VoiceGuideUiModel,
    target: FeatureTourTarget,
    coordinates: FeatureTourCoordinates,
    onReplayClick: () -> Unit,
    onContinueClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val density = LocalDensity.current
    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val subtleTransition = rememberInfiniteTransition(label = "voice_spotlight_float")
    val floatDp by subtleTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_arrow_float"
    )
    val ringAlpha by subtleTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_ring_alpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayOriginInRoot = coords.positionInRoot()
            }
            .testTag("spotlight_voice_guide_stage")
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val rawRect = coordinates.rects[target]
        val localRect = rawRect?.let {
            Rect(
                left = it.left - overlayOriginInRoot.x,
                top = it.top - overlayOriginInRoot.y,
                right = it.right - overlayOriginInRoot.x,
                bottom = it.bottom - overlayOriginInRoot.y
            )
        }

        val targetRect = if (localRect != null && localRect.width > 2f && localRect.height > 2f) {
            localRect
        } else {
            val fallbackW = screenW * 0.62f
            val fallbackH = with(density) { 58.dp.toPx() }
            val left = (screenW - fallbackW) / 2f
            val top = when (target) {
                FeatureTourTarget.NAV_EFFECTS -> screenH - with(density) { 82.dp.toPx() }
                else -> screenH * 0.42f
            }
            Rect(left, top, left + fallbackW, top + fallbackH)
        }

        val spotlight = computeSpotlightGeometry(
            targetRect = targetRect,
            screenWidth = screenW,
            screenHeight = screenH,
            paddingPx = with(density) { 10.dp.toPx() },
            minRadiusPx = with(density) { 38.dp.toPx() },
            maxRadiusPx = with(density) { 64.dp.toPx() }
        )

        // Dim scrim with clear cutout over only the genuine button/section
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
            drawPath(path = scrimPath, color = Color(0xBA04010A))
            drawCircle(
                brush = Brush.linearGradient(listOf(NeonCyan, Color(0xFF4F46E5), NeonViolet)),
                radius = spotlight.circleRadius,
                center = spotlight.circleCenter,
                alpha = ringAlpha,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }

        // Touch blockers around the spotlight so wrong UI areas cannot be accidentally tapped
        val blockerRects = computeOverlayBlockerRects(screenW, screenH, targetRect)
        blockerRects.forEach { rect ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(
                        width = with(density) { rect.width.toDp() },
                        height = with(density) { rect.height.toDp() }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
        }

        // Curved pointer arrow toward highlighted real button/tab
        val placeAboveTarget = targetRect.center.y > screenH * 0.48f
        val arrowSizeDp = 46.dp
        val arrowPx = with(density) { arrowSizeDp.toPx() }
        val floatPx = with(density) { floatDp.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }
        val topSafePx = with(density) { 78.dp.toPx() }

        val pointFromRight = targetRect.center.x < screenW * 0.68f
        val arrowX = if (pointFromRight) {
            (targetRect.center.x + with(density) { 10.dp.toPx() } + floatPx * 0.5f)
                .coerceIn(marginPx, (screenW - arrowPx - marginPx).coerceAtLeast(marginPx))
        } else {
            (targetRect.center.x - arrowPx - with(density) { 10.dp.toPx() } - floatPx * 0.5f)
                .coerceIn(marginPx, (screenW - arrowPx - marginPx).coerceAtLeast(marginPx))
        }

        val arrowY = if (placeAboveTarget) {
            (spotlight.circleCenter.y - spotlight.circleRadius - arrowPx + with(density) { 4.dp.toPx() } - floatPx)
                .coerceAtLeast(topSafePx)
        } else {
            (spotlight.circleCenter.y + spotlight.circleRadius - with(density) { 4.dp.toPx() } + floatPx)
                .coerceAtMost((screenH - arrowPx - with(density) { 180.dp.toPx() }).coerceAtLeast(topSafePx))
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
        ) {
            CurvedGuideArrowCanvas(glowAlpha = ringAlpha, modifier = Modifier.fillMaxSize())
        }

        // Synchronized step card placed cleanly without blocking the target
        val cardMaxW = minOf(maxWidth - 24.dp, 380.dp)
        val cardAlign = if (placeAboveTarget) Alignment.TopCenter else Alignment.BottomCenter
        val cardPaddingModifier = if (placeAboveTarget) {
            Modifier
                .statusBarsPadding()
                .padding(top = 56.dp, start = 12.dp, end = 12.dp)
        } else {
            Modifier
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
        }

        Column(
            modifier = Modifier
                .align(cardAlign)
                .then(cardPaddingModifier)
                .widthIn(min = 260.dp, max = cardMaxW)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = NeonViolet.copy(alpha = 0.45f),
                    spotColor = NeonCyan.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF7140929), Color(0xF7080514))
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF4F46E5), NeonViolet)),
                    shape = RoundedCornerShape(22.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 15.dp, vertical = 14.dp)
                .testTag("guide_instruction_pill"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VoiceGuideStepProgressHeader(
                stepNumber = uiModel.stepNumber,
                totalSteps = uiModel.totalSteps,
                progressFraction = uiModel.progressFraction,
                title = uiModel.title,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = uiModel.synchronizedInstructionText,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.testTag("voice_guide_instruction_text")
            )

            VoiceGuideControlsRow(
                uiModel = uiModel,
                onReplayClick = onReplayClick,
                onContinueClick = onContinueClick,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OnboardingTopRightSkipButton(
            onSkip = onSkipClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 8.dp, end = 12.dp)
        )
    }
}

@Composable
private fun VoiceGuideStepProgressHeader(
    stepNumber: Int,
    totalSteps: Int,
    progressFraction: Float,
    title: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(NeonViolet.copy(alpha = 0.24f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "STEP $stepNumber OF $totalSteps",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan,
                    modifier = Modifier.testTag("voice_guide_progress_label")
                )
            }
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
        }

        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            color = NeonCyan,
            trackColor = Color(0xFF231845),
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("voice_guide_progress_bar")
        )
    }
}

@Composable
private fun VoiceGuideControlsRow(
    uiModel: VoiceGuideUiModel,
    onReplayClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (uiModel.isAudioPlaying) Icons.Filled.GraphicEq else Icons.Filled.AutoAwesome,
                contentDescription = uiModel.statusHint,
                tint = if (uiModel.isAudioPlaying) NeonCyan else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = uiModel.statusHint,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (uiModel.isAudioPlaying) NeonCyan else TextSecondary,
                modifier = Modifier.testTag("voice_guide_status_hint")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onReplayClick,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.2.dp,
                    NeonCyan.copy(alpha = 0.65f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF150E30),
                    contentColor = NeonCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voice_guide_replay_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Replay current step audio",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uiModel.replayLabel,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onContinueClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (uiModel.isContinueReady) {
                            Brush.horizontalGradient(
                                listOf(Color(0xFF059669), Color(0xFF0891B2), Color(0xFF6D28D9))
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(Color(0xFF28204B), Color(0xFF1F2B56))
                            )
                        }
                    )
                    .border(
                        width = if (uiModel.isContinueReady) 1.4.dp else 1.dp,
                        brush = Brush.horizontalGradient(
                            if (uiModel.isContinueReady) listOf(NeonEmerald, NeonCyan)
                            else listOf(NeonViolet.copy(alpha = 0.55f), NeonCyan.copy(alpha = 0.55f))
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("voice_guide_continue_btn")
            ) {
                Text(
                    text = uiModel.continueLabel,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = uiModel.continueLabel,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
