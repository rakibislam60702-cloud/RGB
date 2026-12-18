package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TouchEffectVisualStyle
import com.example.model.TouchTypingEffect
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * Dedicated Special Touch Effect Card for Effects -> Touch Response -> Special Effects.
 * Zero advertisements, zero unlock timers, and completely free to Preview & Apply.
 */
@Composable
fun SpecialTouchEffectCard(
    effect: TouchTypingEffect,
    isApplied: Boolean,
    timeProvider: () -> Float,
    previewPulseStartSec: Float?,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val cardBorder = if (isApplied) {
        BorderStroke(1.6.dp, NeonCyan)
    } else {
        BorderStroke(1.dp, FlagshipGlassRimSubtle)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(GlassCardSurface)
            .border(cardBorder, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = effect.displayName,
                fontFamily = SpaceGroteskFamily,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isApplied) NeonCyan.copy(alpha = 0.16f) else GlassCardInner)
                    .border(
                        width = 1.dp,
                        color = if (isApplied) NeonCyan.copy(alpha = 0.75f) else GlassBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isApplied) "Applied ✓" else "Free",
                    fontFamily = PlusJakartaSansFamily,
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecialEffectSampleKeyPreview(
                effect = effect,
                timeProvider = timeProvider,
                previewPulseStartSec = previewPulseStartSec,
                onTapPreview = onPreview,
                modifier = Modifier
                    .width(126.dp)
                    .height(78.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = effect.description,
                    fontFamily = PlusJakartaSansFamily,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPreview,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.1.dp, NeonCyan.copy(alpha = 0.68f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF0C1536),
                    contentColor = NeonCyan
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_preview_special_${effect.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Preview",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            RoyalIndigoActionButton(
                onClick = onApply,
                emphasized = isApplied,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_apply_special_${effect.id}")
            ) {
                if (isApplied) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = if (isApplied) "Applied" else "Apply",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Compact interactive sample-key preview rendered cleanly for each of the 10 Special Effects.
 * Plays an explicit tap pulse whenever Preview (or the sample box itself) is tapped, and loops
 * a gentle demo tap cycle in the card preview so users can compare all 10 motion styles at a glance.
 */
@Composable
fun SpecialEffectSampleKeyPreview(
    effect: TouchTypingEffect,
    timeProvider: () -> Float,
    previewPulseStartSec: Float? = null,
    onTapPreview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val boxShape = RoundedCornerShape(12.dp)
    val clipKeyPath = remember { Path() }
    val tracePath = remember { Path() }
    val skewMatrix = remember { Matrix() }

    Box(
        modifier = modifier
            .clip(boxShape)
            .background(Color(0xFF141722))
            .border(1.dp, GlassBorder, boxShape)
            .clickable(onClick = onTapPreview)
            .testTag("special_preview_canvas_${effect.id}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nowSec = timeProvider()
            val explicitElapsed = if (previewPulseStartSec != null) {
                (nowSec - previewPulseStartSec).takeIf { it in 0f..0.72f }
            } else {
                null
            }

            // Smooth periodic demo tap (1.55s period, 0.72s active press+release window) or instant tap on Preview
            val cycleDur = 1.55f
            val cycleLocal = nowSec - floor(nowSec / cycleDur) * cycleDur
            val elapsedSec = explicitElapsed ?: cycleLocal.coerceAtMost(0.72f)
            val progress = (elapsedSec / 0.72f).coerceIn(0f, 1f)
            val pressWindow = 0.16f
            val isHeldPhase = elapsedSec < pressWindow
            val releaseT = ((elapsedSec - pressWindow) / (0.72f - pressWindow)).coerceIn(0f, 1f)
            val strength = if (isHeldPhase) 1f else {
                val lin = (1f - releaseT).coerceIn(0f, 1f)
                lin * lin * (2f - lin)
            }

            // Draw dimmed flanking neighbor keycaps for authentic keyboard proportion context
            val keyW = size.width * 0.42f
            val keyH = size.height * 0.50f
            val keyX = (size.width - keyW) * 0.5f
            val keyY = (size.height - keyH) * 0.5f
            val neighborGap = 5.dp.toPx()
            val sideW = keyW * 0.62f
            val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())

            drawRoundRect(
                color = Color(0xFF262936),
                topLeft = Offset(keyX - neighborGap - sideW, keyY),
                size = Size(sideW, keyH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color(0xFF262936),
                topLeft = Offset(keyX + keyW + neighborGap, keyY),
                size = Size(sideW, keyH),
                cornerRadius = radius
            )

            // Compute keycap transform for transform-based Special Effects
            var scaleX = 1f
            var scaleY = 1f
            var skew = 0f
            when (effect.visualStyle) {
                TouchEffectVisualStyle.SOFT_SPRING -> {
                    if (isHeldPhase) {
                        val pt = (elapsedSec / pressWindow).coerceIn(0f, 1f)
                        val s = 1f - 0.11f * (1f - (1f - pt) * (1f - pt))
                        scaleX = s
                        scaleY = s
                    } else {
                        val spring = -0.11f * exp(-6.2f * releaseT) * cos(11.5f * releaseT)
                        val s = (1f + spring).coerceIn(0.87f, 1.05f)
                        scaleX = s
                        scaleY = s
                    }
                }
                TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> {
                    if (isHeldPhase) {
                        scaleX = 0.94f
                        scaleY = 0.94f
                    } else {
                        val ease = 1f - (1f - releaseT) * (1f - releaseT)
                        val s = 0.94f + 0.06f * ease
                        scaleX = s
                        scaleY = s
                    }
                }
                TouchEffectVisualStyle.JELLY_FLEX -> {
                    if (isHeldPhase) {
                        scaleX = 1.08f
                        scaleY = 0.86f
                        skew = 0.03f
                    } else {
                        val env = exp(-5.4f * releaseT)
                        val wave = cos(14f * releaseT)
                        scaleX = (1f + 0.08f * env * wave).coerceIn(0.90f, 1.11f)
                        scaleY = (1f - 0.12f * env * wave).coerceIn(0.84f, 1.11f)
                        skew = (0.035f * env * sin(12f * releaseT)).coerceIn(-0.06f, 0.06f)
                    }
                }
                else -> Unit
            }

            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            if (skew != 0f) {
                skewMatrix.reset()
                skewMatrix.values[Matrix.SkewX] = skew
            }

            withTransform({
                translate(left = cx, top = cy)
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
                if (skew != 0f) {
                    transform(skewMatrix)
                }
                translate(left = -cx, top = -cy)
            }) {
                // Base center sample keycap
                drawRoundRect(
                    color = Color(0xFF363949),
                    topLeft = Offset(keyX, keyY),
                    size = Size(keyW, keyH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Color(0x45E2E8F0),
                    topLeft = Offset(keyX, keyY),
                    size = Size(keyW, keyH),
                    cornerRadius = radius,
                    style = Stroke(width = 0.8.dp.toPx())
                )

                clipKeyPath.reset()
                clipKeyPath.addRoundRect(
                    RoundRect(
                        rect = Rect(keyX, keyY, keyX + keyW, keyY + keyH),
                        cornerRadius = radius
                    )
                )

                when (effect.visualStyle) {
                    TouchEffectVisualStyle.AURORA_RIPPLE -> {
                        drawRoundRect(
                            color = Color(0xFF6366F1).copy(alpha = 0.30f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius
                        )
                    }

                    TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> {
                        clipPath(clipKeyPath) {
                            drawRect(
                                color = Color(0xFFBAE6FD).copy(alpha = 0.20f * strength),
                                topLeft = Offset(keyX, keyY),
                                size = Size(keyW, keyH)
                            )
                            val sweepX = keyX + ((progress * 1.4f) - 0.25f) * keyW
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFFE0F2FE).copy(alpha = 0.65f * strength),
                                        Color.White.copy(alpha = 0.85f * strength),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - keyW * 0.28f, keyY),
                                    end = Offset(sweepX + keyW * 0.28f, keyY + keyH)
                                ),
                                topLeft = Offset(keyX, keyY),
                                size = Size(keyW, keyH)
                            )
                        }
                        drawRoundRect(
                            color = Color(0xFFE0F2FE).copy(alpha = 0.78f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    TouchEffectVisualStyle.JELLY_FLEX -> {
                        drawRoundRect(
                            color = Color(0xFFF472B6).copy(alpha = 0.22f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius
                        )
                        drawRoundRect(
                            color = Color(0xFF38BDF8).copy(alpha = 0.65f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius,
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                    }

                    TouchEffectVisualStyle.ELECTRIC_TRACE -> {
                        clipPath(clipKeyPath) {
                            drawRect(
                                color = Color(0xFF00E5FF).copy(alpha = 0.16f * strength),
                                topLeft = Offset(keyX, keyY),
                                size = Size(keyW, keyH)
                            )
                            val t = (progress * 1.8f).coerceIn(0f, 1f)
                            tracePath.reset()
                            tracePath.moveTo(keyX + keyW * 0.12f, keyY + keyH * 0.76f)
                            tracePath.lineTo(keyX + keyW * (0.12f + 0.34f * t), keyY + keyH * 0.30f)
                            tracePath.lineTo(keyX + keyW * (0.12f + 0.56f * t), keyY + keyH * 0.58f)
                            tracePath.lineTo(keyX + keyW * (0.12f + 0.78f * t), keyY + keyH * 0.22f)
                            drawPath(
                                path = tracePath,
                                color = Color(0xFF00E5FF).copy(alpha = 0.65f * strength),
                                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = tracePath,
                                color = Color(0xFFE0FBFC).copy(alpha = 0.95f * strength),
                                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        drawRoundRect(
                            color = Color(0xFF00E5FF).copy(alpha = 0.75f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius,
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                    }

                    TouchEffectVisualStyle.INK_BLOOM -> {
                        clipPath(clipKeyPath) {
                            val expand = 0.22f + 0.92f * (1f - (1f - progress) * (1f - progress))
                            val baseR = max(keyW, keyH) * 0.44f
                            drawCircle(
                                color = Color(0xFFFF2A85).copy(alpha = 0.52f * strength),
                                radius = baseR * expand,
                                center = Offset(cx - keyW * 0.10f, cy)
                            )
                            drawCircle(
                                color = Color(0xFF7B2FFF).copy(alpha = 0.48f * strength),
                                radius = baseR * 0.85f * expand,
                                center = Offset(cx + keyW * 0.12f, cy - keyH * 0.08f)
                            )
                            drawCircle(
                                color = Color(0xFF00E5FF).copy(alpha = 0.36f * strength),
                                radius = baseR * 0.65f * expand,
                                center = Offset(cx, cy + keyH * 0.10f)
                            )
                        }
                    }

                    TouchEffectVisualStyle.HOLO_PRISM -> {
                        clipPath(clipKeyPath) {
                            val shift = (progress * 1.4f - 0.2f) * keyW
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF00F5D4).copy(alpha = 0.68f * strength),
                                        Color(0xFF38BDF8).copy(alpha = 0.74f * strength),
                                        Color(0xFFA855F7).copy(alpha = 0.78f * strength),
                                        Color(0xFFF472B6).copy(alpha = 0.78f * strength),
                                        Color(0xFFFACC15).copy(alpha = 0.72f * strength)
                                    ),
                                    start = Offset(keyX + shift - keyW * 0.3f, keyY),
                                    end = Offset(keyX + shift + keyW * 0.9f, keyY + keyH)
                                ),
                                topLeft = Offset(keyX, keyY),
                                size = Size(keyW, keyH)
                            )
                        }
                        drawRoundRect(
                            color = Color(0xFFF472B6).copy(alpha = 0.80f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    TouchEffectVisualStyle.MAGNETIC_ORBIT -> {
                        drawRoundRect(
                            color = Color(0xFF38BDF8).copy(alpha = 0.22f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius
                        )
                    }

                    TouchEffectVisualStyle.EMBER_GLOW -> {
                        drawRoundRect(
                            color = Color(0xFFF59E0B).copy(alpha = 0.42f * strength),
                            topLeft = Offset(keyX, keyY),
                            size = Size(keyW, keyH),
                            cornerRadius = radius
                        )
                        drawOval(
                            color = Color(0xFFFDE047).copy(alpha = 0.50f * strength),
                            topLeft = Offset(cx - keyW * 0.30f, cy - keyH * 0.28f),
                            size = Size(keyW * 0.60f, keyH * 0.56f)
                        )
                    }

                    TouchEffectVisualStyle.SOFT_SPRING -> Unit // Strictly scale only, zero lighting!

                    TouchEffectVisualStyle.PIXEL_BURST -> {
                        val flash = (1f - progress * 2.1f).coerceIn(0f, 1f)
                        if (flash > 0.01f) {
                            drawRoundRect(
                                color = Color(0xFF00F5D4).copy(alpha = 0.34f * flash),
                                topLeft = Offset(keyX, keyY),
                                size = Size(keyW, keyH),
                                cornerRadius = radius
                            )
                        }
                    }

                    else -> Unit
                }
            }

            // External overlay renders outside the keycap bounds
            when (effect.visualStyle) {
                TouchEffectVisualStyle.AURORA_RIPPLE -> {
                    val ease1 = 1f - (1f - progress) * (1f - progress)
                    val maxR = max(keyW, keyH) * 0.85f
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = 0.78f * strength),
                        radius = 8.dp.toPx() + ease1 * maxR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    val p2 = ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    if (p2 > 0.01f) {
                        val ease2 = 1f - (1f - p2) * (1f - p2)
                        drawCircle(
                            color = Color(0xFFA855F7).copy(alpha = 0.72f * strength * (1f - p2 * 0.4f)),
                            radius = 6.dp.toPx() + ease2 * maxR * 0.78f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.0.dp.toPx())
                        )
                    }
                }

                TouchEffectVisualStyle.MAGNETIC_ORBIT -> {
                    val rx = keyW * 0.62f
                    val ry = keyH * 0.68f
                    val spin = elapsedSec * 7.5f
                    for (idx in 0 until 5) {
                        val a = spin + idx * ((2.0 * PI) / 5.0).toFloat()
                        val px = cx + cos(a) * rx
                        val py = cy + sin(a) * ry
                        drawCircle(
                            color = (if (idx % 2 == 0) Color(0xFF38BDF8) else Color(0xFFC084FC))
                                .copy(alpha = 0.90f * strength),
                            radius = (2.2f + (idx % 2) * 0.6f).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                TouchEffectVisualStyle.EMBER_GLOW -> {
                    val ease = 1f - (1f - progress) * (1f - progress)
                    val travel = ease * keyH * 0.72f
                    for (m in 0 until 4) {
                        val mx = cx + keyW * ((m - 1.5f) * 0.24f) + sin(progress * 5f + m) * 2.dp.toPx()
                        val my = keyY + keyH * 0.24f - travel * (0.65f + (m % 2) * 0.35f)
                        drawCircle(
                            color = (if (m % 2 == 0) Color(0xFFFFD166) else Color(0xFFFF9E00))
                                .copy(alpha = 0.88f * strength),
                            radius = (1.8f + (m % 2) * 0.6f).dp.toPx(),
                            center = Offset(mx, my)
                        )
                    }
                }

                TouchEffectVisualStyle.PIXEL_BURST -> {
                    val ease = 1f - (1f - progress) * (1f - progress)
                    val maxDist = max(keyW, keyH) * 0.76f
                    val boxSide = ((3.4f * (1f - progress * 0.5f)).coerceAtLeast(1.2f)).dp.toPx()
                    val cols = listOf(Color(0xFF00F5D4), Color(0xFF38BDF8), Color(0xFFF472B6), Color(0xFFFACC15))
                    for (p in 0 until 8) {
                        val ang = (p * 45.0) * (PI / 180.0)
                        val dist = keyW * 0.24f + ease * maxDist * (0.70f + (p % 3) * 0.14f)
                        val px = cx + (cos(ang) * dist).toFloat()
                        val py = cy + (sin(ang) * dist).toFloat()
                        drawRect(
                            color = cols[p % cols.size].copy(alpha = 0.92f * (1f - progress)),
                            topLeft = Offset(px - boxSide, py - boxSide),
                            size = Size(boxSide * 2f, boxSide * 2f)
                        )
                    }
                }

                else -> Unit
            }
        }

        // Crisp sample key letter "K" overlay
        Text(
            text = "K",
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.94f)
        )
    }
}
