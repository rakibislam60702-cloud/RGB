package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.CursorTextLayout
import com.example.keyboard.SpacebarPrecisionCursorEngine

/**
 * [CursorTextLayout] backed by Jetpack Compose [TextLayoutResult] so cursor tracking
 * uses real glyph metrics and [TextLayoutResult.getOffsetForPosition] hit-testing.
 */
class ComposeCursorTextLayout(
    private val text: String,
    private val layoutResult: TextLayoutResult
) : CursorTextLayout {

    override val textLength: Int = text.length

    override val maxHorizontalPx: Float = if (text.isEmpty() || layoutResult.lineCount <= 0) {
        0f
    } else {
        maxOf(
            layoutResult.getLineRight(0),
            layoutResult.getHorizontalPosition(text.length, usePrimaryDirection = true)
        ).coerceAtLeast(0f)
    }

    private val lineMidY: Float = if (layoutResult.lineCount > 0) {
        (layoutResult.getLineTop(0) + layoutResult.getLineBottom(0)) * 0.5f
    } else {
        0f
    }

    override fun getCursorHorizontalPx(offset: Int): Float {
        if (text.isEmpty() || layoutResult.lineCount <= 0) return 0f
        val safe = offset.coerceIn(0, text.length)
        return layoutResult.getHorizontalPosition(safe, usePrimaryDirection = true)
            .coerceIn(0f, maxHorizontalPx)
    }

    override fun getOffsetForHorizontalPx(horizontalPx: Float): Int {
        if (text.isEmpty() || layoutResult.lineCount <= 0) return 0
        val clampedX = horizontalPx.coerceIn(0f, maxHorizontalPx)
        return layoutResult.getOffsetForPosition(Offset(clampedX, lineMidY))
            .coerceIn(0, text.length)
    }
}

@Composable
fun SpacebarCursorLoupeController(
    text: String,
    cursorIndex: Int,
    onCursorChange: (Int) -> Unit,
    onLoupeVisibilityChange: (Boolean) -> Unit,
    isLoupeVisible: Boolean,
    spacebarLabel: String = "English",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val textMeasurer = rememberTextMeasurer()
    val engine = remember { SpacebarPrecisionCursorEngine() }
    val clampedCursor = cursorIndex.coerceIn(0, text.length)
    val latestText by rememberUpdatedState(text)
    val latestCursor by rememberUpdatedState(clampedCursor)
    val latestOnCursorChange by rememberUpdatedState(onCursorChange)
    val latestOnVisibilityChange by rememberUpdatedState(onLoupeVisibilityChange)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SpacebarZoomLoupeCard(
            text = text,
            cursorIndex = clampedCursor,
            isLoupeVisible = isLoupeVisible,
            modifier = Modifier.testTag("spacebar_cursor_loupe_panel")
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isLoupeVisible) Color(0xFF1A253A) else Color(0xFF141923))
                .border(
                    width = 1.dp,
                    color = if (isLoupeVisible) Color(0xFF38BDF8) else Color(0x26FFFFFF),
                    shape = RoundedCornerShape(12.dp)
                )
                .pointerInput(density) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val clean = latestText.replace('\n', ' ').replace('\r', ' ')
                        val layoutResult = textMeasurer.measure(
                            text = AnnotatedString(clean),
                            style = TextStyle(
                                fontSize = (19f * 1.32f).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (0.3f * 1.32f).sp
                            ),
                            softWrap = false,
                            maxLines = 1
                        )
                        val startCursor = engine.beginSession(
                            text = clean,
                            initialCursorOffset = latestCursor,
                            anchorTouchX = down.position.x,
                            density = density,
                            layout = ComposeCursorTextLayout(clean, layoutResult),
                            uptimeMs = down.uptimeMillis
                        )
                        var lastEmitted = startCursor
                        latestOnVisibilityChange(true)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                val finalPos = engine.finishSession(
                                    finalTouchX = change?.position?.x,
                                    viewWidthPx = size.width.toFloat(),
                                    uptimeMs = change?.uptimeMillis ?: 0L
                                )
                                if (finalPos != lastEmitted) {
                                    latestOnCursorChange(finalPos)
                                }
                                latestOnVisibilityChange(false)
                                break
                            }
                            change.consume()
                            val nextIdx = engine.updateDrag(
                                currentTouchX = change.position.x,
                                viewWidthPx = size.width.toFloat(),
                                uptimeMs = change.uptimeMillis
                            )
                            if (nextIdx != lastEmitted) {
                                lastEmitted = nextIdx
                                latestOnCursorChange(nextIdx)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
                .testTag("spacebar_cursor_drag_bar"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isLoupeVisible) "Pos: $clampedCursor / ${text.length}" else spacebarLabel,
                color = if (isLoupeVisible) Color(0xFF38BDF8) else Color(0xFFE2E8F0),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun SpacebarZoomLoupeCard(
    text: String,
    cursorIndex: Int,
    isLoupeVisible: Boolean,
    modifier: Modifier = Modifier
) {
    var cachedText by remember { mutableStateOf(text) }
    var cachedCursor by remember { mutableIntStateOf(cursorIndex) }

    LaunchedEffect(isLoupeVisible, text, cursorIndex) {
        if (isLoupeVisible) {
            cachedText = text
            cachedCursor = cursorIndex
        }
    }

    val activeText = if (isLoupeVisible) text else cachedText
    val normalizedText = remember(activeText) {
        activeText.replace('\n', ' ').replace('\r', ' ')
    }
    val rawCursor = if (isLoupeVisible) cursorIndex else cachedCursor
    val clampedCursor = rawCursor.coerceIn(0, normalizedText.length)

    var hasShownOnce by remember { mutableStateOf(false) }
    var exitingLeft by remember { mutableStateOf(false) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var hasPanInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(isLoupeVisible) {
        if (isLoupeVisible) {
            exitingLeft = false
            hasShownOnce = true
        } else if (hasShownOnce) {
            exitingLeft = true
            hasPanInitialized = false
        }
    }

    val visibilityProgress by animateFloatAsState(
        targetValue = if (isLoupeVisible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isLoupeVisible) 300 else 260,
            easing = FastOutSlowInEasing
        ),
        label = "loupeSlideAnim"
    )

    val targetPanX = remember(clampedCursor, normalizedText, textLayoutResult) {
        val layout = textLayoutResult
        if (layout != null && normalizedText.isNotEmpty() && layout.lineCount > 0) {
            val safeIdx = clampedCursor.coerceIn(0, normalizedText.length)
            val horiz = layout.getHorizontalPosition(safeIdx, usePrimaryDirection = true)
            -(horiz * 1.32f)
        } else {
            0f
        }
    }

    val smoothPanX = remember { Animatable(0f) }
    LaunchedEffect(targetPanX, isLoupeVisible, textLayoutResult) {
        if (!isLoupeVisible) return@LaunchedEffect
        if (!hasPanInitialized) {
            if (textLayoutResult != null || normalizedText.isEmpty()) {
                smoothPanX.snapTo(targetPanX)
                hasPanInitialized = true
            }
        } else {
            smoothPanX.animateTo(
                targetValue = targetPanX,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    if (visibilityProgress > 0.005f) {
        // Enter from right (+150px -> 0px), exit out to left (0px -> -150px)
        val slideOffsetPx = if (!exitingLeft) {
            (1f - visibilityProgress) * 150f
        } else {
            -(1f - visibilityProgress) * 150f
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = visibilityProgress
                    translationX = slideOffsetPx
                }
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E131D))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.45f),
                            Color(0xFFA855F7).copy(alpha = 0.45f),
                            Color(0xFFFF7A2F).copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SharpLoupeIcon(tint = Color(0xFF38BDF8))
                    Text(
                        text = "Zoom View",
                        color = Color(0xFFF8FAFC),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text(
                    text = "$clampedCursor / ${normalizedText.length}",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Read-only clean zoom view (never blocks touch tracking)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0D12))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                val isEmpty = normalizedText.isEmpty()
                val displayText = if (isEmpty) "Hold spacebar to move cursor" else normalizedText
                val splitIdx = clampedCursor.coerceIn(0, displayText.length)

                val crispAnnotated: AnnotatedString = remember(displayText, splitIdx, isEmpty) {
                    buildAnnotatedString {
                        if (isEmpty) {
                            withStyle(SpanStyle(color = Color(0xFF64748B))) {
                                append(displayText)
                            }
                        } else {
                            val leftPart = displayText.substring(0, splitIdx)
                            val rightPart = displayText.substring(splitIdx)
                            withStyle(
                                SpanStyle(
                                    color = Color(0xFFFFFFFF),
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(leftPart)
                            }
                            withStyle(
                                SpanStyle(
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(rightPart)
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = size.width * 0.5f + smoothPanX.value
                            scaleX = 1.32f
                            scaleY = 1.32f
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = crispAnnotated,
                        style = TextStyle(
                            fontSize = 19.sp,
                            letterSpacing = 0.3.sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        onTextLayout = { result -> textLayoutResult = result }
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerX = size.width * 0.5f
                    val cursorWidth = 3.dp.toPx()
                    val cursorTop = size.height * 0.16f
                    val cursorBottom = size.height * 0.84f

                    drawRoundRect(
                        color = Color(0xFF7AA2F7),
                        topLeft = Offset(centerX - cursorWidth * 0.5f, cursorTop),
                        size = Size(cursorWidth, cursorBottom - cursorTop),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun SharpLoupeIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val r = size.minDimension * 0.30f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(
            color = tint,
            radius = r,
            center = c,
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
