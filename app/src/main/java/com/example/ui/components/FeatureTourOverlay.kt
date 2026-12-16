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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ImeStatus
import com.example.ui.theme.GlassDialogSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMagentaContainer
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

enum class FeatureTourTarget {
    ENABLE_KEYBOARD,
    SELECT_KEYBOARD,
    ADD_LANGUAGES,
    AI_HUB,
    RGB_STICKER,
    FONTS_AND_CLIPBOARD,
    VOICE_AND_GLOBE,
    TOUCH_SPARK_DECK,
    NAV_STUDIO,
    NAV_LANGUAGES,
    NAV_EFFECTS,
    NAV_FEEL,
    NAV_SETTINGS,
    NAV_DEVICE_INFO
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
    val title: String,
    val bengaliDesc: String,
    val englishDesc: String,
    val accentColor: Color
)

private val NeonTourGreen = Color(0xFF00FF88)
private val NeonTourRed = Color(0xFFFF2E63)

internal fun buildInteractiveTourSteps(imeStatus: ImeStatus): List<TourStepSpec> {
    val list = mutableListOf<TourStepSpec>()
    if (!imeStatus.isEnabled) {
        list += TourStepSpec(
            target = FeatureTourTarget.ENABLE_KEYBOARD,
            title = "1. Enable Zara Keyboard",
            bengaliDesc = "এখান থেকে Android সেটিংসে গিয়ে Zara Keyboard অন করুন।",
            englishDesc = "Turn on Zara Keyboard inside Android Language & Input settings.",
            accentColor = NeonTourGreen
        )
    }
    if (!imeStatus.isSelected) {
        list += TourStepSpec(
            target = FeatureTourTarget.SELECT_KEYBOARD,
            title = "2. Select Active Keyboard",
            bengaliDesc = "তালিকা থেকে সক্রিয় কীবোর্ড হিসেবে Zara Keyboard বেছে নিন।",
            englishDesc = "Switch your default input method to Zara Keyboard.",
            accentColor = NeonCyan
        )
    }
    list += TourStepSpec(
        target = FeatureTourTarget.AI_HUB,
        title = "Feather Poetry & Quotes",
        bengaliDesc = "পালক আইকনে ট্যাপ করলে বাংলা ছড়া, কবিতা ও স্ট্যাটাস প্যানেল খুলবে (অটো পেস্ট হবে না)।",
        englishDesc = "Tap the Feather button to open Poetry & Quotes and press Insert on any card you want.",
        accentColor = NeonMagenta
    )
    list += TourStepSpec(
        target = FeatureTourTarget.VOICE_AND_GLOBE,
        title = "Voice Typing & 🌐 Switch",
        bengaliDesc = "🎙️ দিয়ে মুখে বলুন এবং 🌐 বাটনে EN, বাংলা ও বাংলিশ বদলান।",
        englishDesc = "Dictate effortlessly with Voice Mic or swap typing languages with the globe button.",
        accentColor = NeonTourGreen
    )
    list += TourStepSpec(
        target = FeatureTourTarget.TOUCH_SPARK_DECK,
        title = "Live RGB Keyboard Deck",
        bengaliDesc = "নিচের লাইভ কীবোর্ডে প্রতিটি ট্যাপেই আপনার নির্বাচিত RGB ও সাউন্ড প্রিভিউ দেখতে পাবেন।",
        englishDesc = "Test your active RGB effects, themes, and key sound profile right inside Studio.",
        accentColor = NeonCyan
    )
    list += TourStepSpec(
        target = FeatureTourTarget.NAV_LANGUAGES,
        title = "Language Packs",
        bengaliDesc = "English, বাংলা ও Banglish ডিকশনারি এবং অফলাইন প্যাক এখান থেকে ম্যানেজ করুন।",
        englishDesc = "Switch typing languages or download additional offline dictionaries.",
        accentColor = NeonViolet
    )
    list += TourStepSpec(
        target = FeatureTourTarget.NAV_EFFECTS,
        title = "Effects, Themes & Photos",
        bengaliDesc = "এখানে Touch FX, RGB অ্যানিমেশন, থিম, HD ব্যানার ও নিজের ছবি সেট করতে পারবেন।",
        englishDesc = "Customize Touch FX, RGB waves, designer themes, banners, and gallery photos.",
        accentColor = NeonMagenta
    )
    list += TourStepSpec(
        target = FeatureTourTarget.NAV_FEEL,
        title = "Feel • Sound & Haptics",
        bengaliDesc = "মেকানিক্যাল সুইচ সাউন্ড, ভাইব্রেশন ও কীবোর্ডের উচ্চতা (Compact/Standard/Tall) ঠিক করুন।",
        englishDesc = "Adjust switch sound profiles, haptic strength, number row, and keyboard height.",
        accentColor = NeonAmber
    )
    list += TourStepSpec(
        target = FeatureTourTarget.NAV_SETTINGS,
        title = "Settings & Replay Guide",
        bengaliDesc = "অ্যাপের ভাষা (বাংলা/English/हिन्दी), স্মার্ট সাজেশন, কী-বর্ডার এবং গাইড অপশন পাবেন এখানে।",
        englishDesc = "Manage app language, auto-suggestions, cloud sync, and reopen the guide anytime.",
        accentColor = NeonEmerald
    )
    list += TourStepSpec(
        target = FeatureTourTarget.NAV_DEVICE_INFO,
        title = "Device Info & VIP ID",
        bengaliDesc = "আপনার ডিভাইস স্পেক্স, RK Device ID ও VIP লাইসেন্স স্ট্যাটাস এখানে নিরাপদে থাকে।",
        englishDesc = "View your hardware info, RK Device ID, cloud sync health, and VIP activation status.",
        accentColor = NeonCyan
    )
    return list
}

private fun toBengaliStepBadge(current: Int, total: Int): String {
    val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    fun conv(n: Int) = n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    return "${conv(current)}/${conv(total)}"
}

/**
 * Interactive non-blocking spotlight walkthrough.
 * - Never blocks normal app navigation (background touches pass cleanly to the app UI).
 * - Smoothly animates spotlight ring & bouncing arrow between real UI & navigation targets.
 * - Provides explicit Back, Next/Finish, and Skip Guide controls.
 */
@Composable
fun SilentFeatureTourOverlay(
    coordinates: FeatureTourCoordinates,
    imeStatus: ImeStatus,
    onActiveTargetChanged: (FeatureTourTarget) -> Unit,
    onFinishOrSkip: (completedFullTour: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(imeStatus.isEnabled, imeStatus.isSelected) {
        buildInteractiveTourSteps(imeStatus)
    }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val isFirstStep = safeIndex == 0
    val isLastStep = safeIndex == steps.lastIndex
    val density = LocalDensity.current

    LaunchedEffect(step.target) {
        onActiveTargetChanged(step.target)
    }

    val bounceTransition = rememberInfiniteTransition(label = "tour_arrow_bounce")
    val bounceOffsetDp by bounceTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 540, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_bounce_y"
    )
    val ringPulseAlpha by bounceTransition.animateFloat(
        initialValue = 0.58f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_ring_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("silent_feature_tour_overlay")
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 6.dp.toPx() }
        val cornerPx = with(density) { 14.dp.toPx() }

        val rawRect = coordinates.rects[step.target]
        val targetRect = if (rawRect != null && rawRect.width > 4f && rawRect.height > 4f) {
            Rect(
                left = (rawRect.left - padPx).coerceIn(4f, screenWidthPx - 48f),
                top = (rawRect.top - padPx).coerceIn(4f, screenHeightPx - 48f),
                right = (rawRect.right + padPx).coerceIn(52f, screenWidthPx - 4f),
                bottom = (rawRect.bottom + padPx).coerceIn(52f, screenHeightPx - 4f)
            )
        } else {
            val fallbackW = screenWidthPx * 0.72f
            val fallbackH = with(density) { 58.dp.toPx() }
            val left = (screenWidthPx - fallbackW) / 2f
            val top = when {
                step.target.name.startsWith("NAV_") -> screenHeightPx - with(density) { 96.dp.toPx() }
                step.target == FeatureTourTarget.ENABLE_KEYBOARD ||
                    step.target == FeatureTourTarget.SELECT_KEYBOARD -> screenHeightPx * 0.30f
                else -> screenHeightPx * 0.56f
            }
            Rect(left, top, left + fallbackW, top + fallbackH)
        }

        // Smooth spotlight interpolation between targets
        val animLeft by animateFloatAsState(targetRect.left, tween(280), label = "spot_l")
        val animTop by animateFloatAsState(targetRect.top, tween(280), label = "spot_t")
        val animRight by animateFloatAsState(targetRect.right, tween(280), label = "spot_r")
        val animBottom by animateFloatAsState(targetRect.bottom, tween(280), label = "spot_b")
        val spotlightRect = Rect(animLeft, animTop, animRight, animBottom)

        // Visual-only vignette spotlight (no pointerInput blocker so navigation remains interactive)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.60f))

            val rectTopLeft = Offset(spotlightRect.left, spotlightRect.top)
            val rectSize = Size(spotlightRect.width.coerceAtLeast(16f), spotlightRect.height.coerceAtLeast(16f))

            drawRoundRect(
                color = Color.Transparent,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear
            )

            drawRoundRect(
                color = step.accentColor.copy(alpha = 0.36f * ringPulseAlpha),
                topLeft = Offset(rectTopLeft.x - 4f, rectTopLeft.y - 4f),
                size = Size(rectSize.width + 8f, rectSize.height + 8f),
                cornerRadius = CornerRadius(cornerPx + 4f, cornerPx + 4f),
                style = Stroke(width = 8f)
            )

            drawRoundRect(
                color = step.accentColor.copy(alpha = ringPulseAlpha),
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 3.5f)
            )
        }

        // Position bouncing arrow near the highlighted element
        val placeAbove = spotlightRect.top > with(density) { 215.dp.toPx() }
        val arrowSizeDp = 38.dp
        val arrowSizePx = with(density) { arrowSizeDp.toPx() }
        val bouncePx = with(density) { bounceOffsetDp.dp.toPx() }
        val gapPx = with(density) { 4.dp.toPx() }

        val arrowLeftPx = (spotlightRect.center.x - arrowSizePx / 2f)
            .coerceIn(with(density) { 12.dp.toPx() }, screenWidthPx - arrowSizePx - with(density) { 12.dp.toPx() })
        val arrowTopPx = if (placeAbove) {
            (spotlightRect.top - arrowSizePx - gapPx - bouncePx).coerceAtLeast(with(density) { 64.dp.toPx() })
        } else {
            (spotlightRect.bottom + gapPx + bouncePx).coerceAtMost(screenHeightPx - arrowSizePx - with(density) { 120.dp.toPx() })
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(arrowLeftPx.roundToInt(), arrowTopPx.roundToInt()) }
                .size(arrowSizeDp)
                .testTag("feature_tour_bouncing_arrow")
        ) {
            NeonBouncingArrowCanvas(
                color = step.accentColor,
                pointingDown = placeAbove,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Floating Guide Callout Card with Back / Next (Finish) / Skip Guide buttons
        val cardMaxW = minOf(maxWidth - 28.dp, 360.dp)
        val cardWidthPx = with(density) { cardMaxW.toPx() }
        val cardLeftPx = (spotlightRect.center.x - cardWidthPx / 2f)
            .coerceIn(
                with(density) { 14.dp.toPx() },
                (screenWidthPx - cardWidthPx - with(density) { 14.dp.toPx() }).coerceAtLeast(14f)
            )
        val estimatedCardHeightPx = with(density) { 168.dp.toPx() }
        val safeTopPx = with(density) { 68.dp.toPx() }
        val safeBottomMaxPx = (screenHeightPx - estimatedCardHeightPx - with(density) { 14.dp.toPx() })
            .coerceAtLeast(safeTopPx)
        val cardTopPx = if (placeAbove) {
            (arrowTopPx - estimatedCardHeightPx - with(density) { 8.dp.toPx() }).coerceIn(safeTopPx, safeBottomMaxPx)
        } else {
            (arrowTopPx + arrowSizePx + with(density) { 8.dp.toPx() }).coerceIn(safeTopPx, safeBottomMaxPx)
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(cardLeftPx.roundToInt(), cardTopPx.roundToInt()) }
                .width(cardMaxW)
                .clip(RoundedCornerShape(18.dp))
                .background(GlassDialogSurface.copy(alpha = 0.97f))
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        listOf(step.accentColor, NeonViolet, NeonMagenta)
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("feature_tour_label_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = step.title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = step.accentColor,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(step.accentColor.copy(alpha = 0.16f))
                        .border(1.dp, step.accentColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${safeIndex + 1}/${steps.size} • ${toBengaliStepBadge(safeIndex + 1, steps.size)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = step.accentColor
                    )
                }
            }

            Text(
                text = step.bengaliDesc,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = TextPrimary
            )

            Text(
                text = step.englishDesc,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                lineHeight = 15.5.sp,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF131936))
                        .border(
                            width = 1.dp,
                            color = if (isFirstStep) NeonMagenta.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            if (isFirstStep) {
                                onFinishOrSkip(false)
                            } else {
                                currentStepIndex = (safeIndex - 1).coerceAtLeast(0)
                            }
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFirstStep) "Skip Guide" else "← Back",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFirstStep) NeonMagenta else TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (!isFirstStep) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF131936))
                            .border(1.dp, NeonMagenta.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { onFinishOrSkip(false) }
                            .padding(horizontal = 10.dp)
                            .testTag("feature_tour_skip_inline_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonMagenta,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonCyan, NeonViolet)
                            )
                        )
                        .clickable {
                            if (isLastStep) {
                                onFinishOrSkip(true)
                            } else {
                                currentStepIndex = safeIndex + 1
                            }
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("feature_tour_next_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLastStep) "Finish ✓" else "Next →",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF050914),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Fixed Top-Right "Skip Guide ✕" Pill Button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 12.dp, end = 14.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(GlassDialogSurface.copy(alpha = 0.96f))
                .border(
                    width = 1.25.dp,
                    brush = Brush.horizontalGradient(listOf(NeonMagenta, NeonCyan)),
                    shape = RoundedCornerShape(999.dp)
                )
                .clickable { onFinishOrSkip(false) }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("feature_tour_skip_btn"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Skip Guide ✕",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun NeonBouncingArrowCanvas(
    color: Color,
    pointingDown: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val topY = size.height * 0.14f
        val bottomY = size.height * 0.88f
        val headWingX = size.width * 0.28f
        val headHeight = size.height * 0.30f

        val path = Path().apply {
            if (pointingDown) {
                moveTo(cx, topY)
                lineTo(cx, bottomY)
                moveTo(cx - headWingX, bottomY - headHeight)
                lineTo(cx, bottomY)
                lineTo(cx + headWingX, bottomY - headHeight)
            } else {
                moveTo(cx, bottomY)
                lineTo(cx, topY)
                moveTo(cx - headWingX, topY + headHeight)
                lineTo(cx, topY)
                lineTo(cx + headWingX, topY + headHeight)
            }
        }

        drawPath(
            path = path,
            color = color.copy(alpha = 0.34f),
            style = Stroke(
                width = size.width * 0.28f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = size.width * 0.13f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.8f),
            style = Stroke(
                width = size.width * 0.045f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun FinalLifetimeVipAutoBanner(
    visible: Boolean,
    freeTrialDays: Int = 7,
    modifier: Modifier = Modifier
) {
    val bnDays = remember(freeTrialDays) {
        val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        freeTrialDays.coerceAtLeast(0).toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(260)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
            exit = fadeOut(animationSpec = tween(420)) + scaleOut(targetScale = 0.95f, animationSpec = tween(420))
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                GlassDialogSurface,
                                NeonCyanContainer,
                                NeonMagentaContainer
                            )
                        )
                    )
                    .border(
                        width = 1.8.dp,
                        brush = Brush.horizontalGradient(listOf(NeonMagenta, NeonAmber, NeonCyan)),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag("final_vip_auto_banner"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.tour_final_vip_banner_text, bnDays),
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
