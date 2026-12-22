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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KeyDeformMode
import com.example.model.SpecialEffectBehavior
import com.example.model.SpecialEffectSpec
import com.example.model.SpecialEffectsCatalog
import com.example.model.TouchTypingEffect
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Dedicated Special Effect Card for both the upper Special Effects tab and
 * Touch FX -> Special Effects. Preview is always free. Each effect unlocks
 * individually for 15 days after 2 completed rewarded ads (Admin VIP bypasses ads).
 */
@Composable
fun SpecialTouchEffectCard(
    effect: TouchTypingEffect,
    isApplied: Boolean,
    isVipUnlocked: Boolean,
    timeProvider: () -> Float,
    previewPulseStartSec: Float?,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    claimState: com.example.data.ItemClaimState? = null
) {
    val spec = remember(effect) { SpecialEffectsCatalog.specFor(effect) }
    val cardShape = RoundedCornerShape(18.dp)
    val accent = remember(effect) { Color(effect.primaryHex) }
    val isUnlockedByAd = !isVipUnlocked && claimState?.isUnlocked == true
    val isEffectUnlocked = isVipUnlocked || isUnlockedByAd
    val watchedAds = claimState?.watchedAds ?: 0
    val isExpiredState = !isEffectUnlocked && claimState?.statusChipText == "Expired – Watch 2 Ads Again"
    val statusText = when {
        isApplied -> "Applied ✓"
        isVipUnlocked -> "VIP"
        isUnlockedByAd -> claimState?.statusChipText?.takeIf { it.isNotBlank() } ?: "Unlocked – 15 Days Remaining"
        isExpiredState -> "Expired – Watch 2 Ads Again"
        watchedAds == 1 -> "1/2 Ads Completed"
        else -> "Watch 2 Ads"
    }
    val statusColor = when {
        isApplied -> NeonCyan
        isVipUnlocked -> RoyalGold
        isUnlockedByAd -> com.example.ui.theme.NeonEmerald
        isExpiredState || watchedAds == 1 -> com.example.ui.theme.NeonAmber
        else -> RoyalGold
    }
    val actionLabel = when {
        isApplied -> "Applied"
        isEffectUnlocked -> "Apply"
        isExpiredState -> "Watch Again"
        watchedAds == 1 -> "Watch Ad 2/2"
        else -> "Watch 2 Ads"
    }
    val cardBorder = when {
        isApplied -> BorderStroke(1.6.dp, NeonCyan)
        isUnlockedByAd -> BorderStroke(1.2.dp, com.example.ui.theme.NeonEmerald.copy(alpha = 0.65f))
        else -> BorderStroke(1.dp, FlagshipGlassRimSubtle)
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = effect.displayName,
                    fontFamily = SpaceGroteskFamily,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${spec.category.displayName} · ${spec.matchingBackgroundLabel}",
                    fontFamily = PlusJakartaSansFamily,
                    color = accent.copy(alpha = 0.9f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isApplied || isVipUnlocked) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = statusColor.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = statusText,
                        fontFamily = PlusJakartaSansFamily,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (!isApplied && !isVipUnlocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(
                        width = 1.dp,
                        color = statusColor.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUnlockedByAd) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = statusText,
                    fontFamily = PlusJakartaSansFamily,
                    color = statusColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("special_status_${effect.id}")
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
                    .width(136.dp)
                    .height(82.dp)
            )

            Text(
                text = effect.description,
                fontFamily = PlusJakartaSansFamily,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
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
                emphasized = isApplied || isEffectUnlocked,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_apply_special_${effect.id}")
            ) {
                when {
                    isApplied -> {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = actionLabel,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    isEffectUnlocked -> {
                        Text(
                            text = actionLabel,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = actionLabel,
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
    }
}

/**
 * Live animated mini keyboard preview driven by each effect's real [SpecialEffectSpec]
 * and [SpecialEffectBehavior], so every card visually matches what renders on the keyboard.
 */
@Composable
fun SpecialEffectSampleKeyPreview(
    effect: TouchTypingEffect,
    timeProvider: () -> Float,
    previewPulseStartSec: Float? = null,
    onTapPreview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spec = remember(effect) { SpecialEffectsCatalog.specFor(effect) }
    val c1 = remember(effect) { Color(effect.primaryHex) }
    val c2 = remember(effect) { Color(effect.secondaryHex) }
    val c3 = remember(spec) { Color(spec.tertiaryHex) }
    val boxShape = RoundedCornerShape(12.dp)
    val clipKeyPath = remember { Path() }
    val workPath = remember { Path() }

    Box(
        modifier = modifier
            .clip(boxShape)
            .background(Color(0xFF0D1020))
            .border(1.dp, GlassBorder, boxShape)
            .clickable(onClick = onTapPreview)
            .testTag("special_preview_canvas_${effect.id}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nowSec = timeProvider()
            val durSec = (spec.durationMs / 1000f).coerceIn(0.62f, 1.05f)
            val explicitElapsed = previewPulseStartSec?.let { start ->
                (nowSec - start).takeIf { it in 0f..durSec }
            }
            val cycleDur = durSec + 0.55f
            val cycleLocal = nowSec - floor(nowSec / cycleDur) * cycleDur
            val elapsedSec = explicitElapsed ?: cycleLocal.coerceAtMost(durSec)
            val p = ((elapsedSec * spec.speedScale) / durSec).coerceIn(0f, 1f)
            val fade = (1f - (elapsedSec / durSec)).coerceIn(0f, 1f)

            val w = size.width
            val h = size.height
            val ox = w * 0.5f
            val oy = h * 0.5f

            // Subtle ambient keyboard-grid backdrop
            val keyW = w * 0.28f
            val keyH = h * 0.34f
            val gap = 4.dp.toPx()
            val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            for (r in -1..1) {
                for (c in -1..1) {
                    val isCenter = r == 0 && c == 0
                    if (isCenter) continue
                    drawRoundRect(
                        color = Color(0xFF1E243B),
                        topLeft = Offset(ox + c * (keyW + gap) - keyW * 0.5f, oy + r * (keyH + gap) - keyH * 0.5f),
                        size = Size(keyW, keyH),
                        cornerRadius = radius
                    )
                }
            }

            // Center keycap deformation matching live renderer
            val deformScale = when (spec.deformMode) {
                KeyDeformMode.SOFT_SPRING -> 1f - 0.10f * exp(-5.5f * p) * cos(11f * p)
                KeyDeformMode.GLASS_DIP -> 0.94f + 0.06f * p
                KeyDeformMode.IMPACT_PUNCH -> 1f - 0.08f * (1f - p)
                KeyDeformMode.JELLY_FLEX -> 1f + 0.08f * exp(-5f * p) * cos(12f * p)
                KeyDeformMode.NONE -> 1f
            }
            val deformScaleY = if (spec.deformMode == KeyDeformMode.JELLY_FLEX) {
                1f - 0.11f * exp(-5f * p) * cos(12f * p)
            } else deformScale

            withTransform({
                scale(deformScale, deformScaleY, Offset(ox, oy))
            }) {
                val kx = ox - keyW * 0.5f
                val ky = oy - keyH * 0.5f
                clipKeyPath.reset()
                clipKeyPath.addRoundRect(
                    RoundRect(Rect(kx, ky, kx + keyW, ky + keyH), radius)
                )
                drawRoundRect(
                    color = Color(0xFF28304F),
                    topLeft = Offset(kx, ky),
                    size = Size(keyW, keyH),
                    cornerRadius = radius
                )
                clipPath(clipKeyPath) {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(c1.copy(alpha = 0.28f * fade), c2.copy(alpha = 0.18f * fade))
                        ),
                        topLeft = Offset(kx, ky),
                        size = Size(keyW, keyH)
                    )
                }
                drawRoundRect(
                    color = c2.copy(alpha = 0.72f * fade),
                    topLeft = Offset(kx, ky),
                    size = Size(keyW, keyH),
                    cornerRadius = radius,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Distinct live overlay behavior
            drawPreviewBehavior(spec, ox, oy, w, h, p, fade, c1, c2, c3, workPath)
        }
    }
}

private fun DrawScope.drawPreviewBehavior(
    spec: SpecialEffectSpec,
    ox: Float,
    oy: Float,
    w: Float,
    h: Float,
    p: Float,
    fade: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    workPath: Path
) {
    val maxR = w * 0.44f * spec.spreadRadiusFactor.coerceIn(0.6f, 1.0f)
    val phase = (spec.variantSeed % 360) * (PI.toFloat() / 180f)
    when (spec.behavior) {
        SpecialEffectBehavior.FLAME_PLUME,
        SpecialEffectBehavior.DRAGON_BREATH -> {
            val count = 8
            for (k in 0 until count) {
                val nx = (k.toFloat() / count - 0.5f) * w * 0.55f * (0.4f + p * 0.7f)
                val rise = p * h * 0.46f * (0.6f + (k % 3) * 0.22f)
                drawCircle(
                    color = (if (k % 2 == 0) c1 else c2).copy(alpha = 0.45f * fade),
                    radius = (6f + (1f - p) * 7f).dp.toPx(),
                    center = Offset(ox + nx, oy - rise + 6.dp.toPx())
                )
            }
        }
        SpecialEffectBehavior.EMBER_FOUNTAIN,
        SpecialEffectBehavior.STARBURST_NOVA,
        SpecialEffectBehavior.WATER_SPLASH,
        SpecialEffectBehavior.PETAL_DRIFT,
        SpecialEffectBehavior.LEAF_SWIRL -> {
            val count = 12
            for (k in 0 until count) {
                val ang = phase + (k.toFloat() / count) * (2f * PI.toFloat())
                val dist = maxR * p * (0.5f + ((k * 17 + spec.variantSeed) % 5) * 0.14f)
                val cx = ox + cos(ang) * dist
                val cy = oy + sin(ang) * dist * 0.75f
                drawCircle(
                    color = (if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1).copy(alpha = 0.85f * fade),
                    radius = (2.2f + (1f - p) * 2.0f).dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
        SpecialEffectBehavior.LIGHTNING_BOLT,
        SpecialEffectBehavior.CROSS_ARC,
        SpecialEffectBehavior.STORM_FLASH,
        SpecialEffectBehavior.CHAIN_SPARK -> {
            val rays = if (spec.behavior == SpecialEffectBehavior.CROSS_ARC) 4 else 5
            for (r in 0 until rays) {
                val ang = if (spec.behavior == SpecialEffectBehavior.CROSS_ARC) r * (PI.toFloat() * 0.5f) else phase + r * 1.25f
                val dist = maxR * (0.4f + 0.6f * p)
                workPath.reset()
                workPath.moveTo(ox, oy)
                workPath.lineTo(ox + cos(ang) * dist * 0.45f + sin(r * 3f + p * 8f) * 5.dp.toPx(), oy + sin(ang) * dist * 0.45f)
                workPath.lineTo(ox + cos(ang) * dist, oy + sin(ang) * dist)
                drawPath(workPath, color = c1.copy(alpha = 0.65f * fade), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(workPath, color = c3.copy(alpha = 0.9f * fade), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        SpecialEffectBehavior.AURORA_RIBBON,
        SpecialEffectBehavior.WAVE_CREST,
        SpecialEffectBehavior.BEAM_SWEEP,
        SpecialEffectBehavior.CAUSTIC_PRISM -> {
            workPath.reset()
            for (s in 0..14) {
                val t = s / 14f
                val x = t * w
                val y = oy + sin(t * 7f + p * 5f + phase) * 14.dp.toPx() * (1f - p * 0.3f)
                if (s == 0) workPath.moveTo(x, y) else workPath.lineTo(x, y)
            }
            drawPath(workPath, color = c1.copy(alpha = 0.48f * fade), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
            drawPath(workPath, color = c2.copy(alpha = 0.72f * fade), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        SpecialEffectBehavior.HEX_SHIELD,
        SpecialEffectBehavior.FROST_SHATTER -> {
            val sides = if (spec.behavior == SpecialEffectBehavior.HEX_SHIELD) 6 else 8
            val rad = maxR * p
            workPath.reset()
            for (s in 0 until sides) {
                val ang = phase + s * (2f * PI.toFloat() / sides)
                val px = ox + cos(ang) * rad
                val py = oy + sin(ang) * rad
                if (s == 0) workPath.moveTo(px, py) else workPath.lineTo(px, py)
            }
            workPath.close()
            drawPath(workPath, color = c1.copy(alpha = 0.85f * fade), style = Stroke(2.dp.toPx()))
            drawPath(workPath, color = c3.copy(alpha = 0.55f * fade), style = Stroke(1.dp.toPx()))
        }
        SpecialEffectBehavior.NEBULA_SWIRL,
        SpecialEffectBehavior.PLASMA_VORTEX,
        SpecialEffectBehavior.ORBIT_ATOM -> {
            for (k in 0..2) {
                val start = phase * 57.3f + k * 120f + p * 260f
                val rad = maxR * (0.35f + 0.6f * p) * (0.7f + k * 0.14f)
                drawArc(
                    color = (if (k == 0) c1 else if (k == 1) c2 else c3).copy(alpha = 0.82f * fade),
                    startAngle = start,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(ox - rad, oy - rad * 0.7f),
                    size = Size(rad * 2f, rad * 1.4f),
                    style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        SpecialEffectBehavior.METEOR_STREAK -> {
            for (m in 0..2) {
                val prog = (p * 1.2f - m * 0.12f).coerceIn(0f, 1f)
                val x = w * 0.1f + w * 0.8f * prog
                val y = h * 0.2f + h * 0.6f * prog + (m - 1) * 14.dp.toPx()
                drawLine(c1.copy(alpha = 0.7f * fade), Offset(x - 24.dp.toPx(), y - 12.dp.toPx()), Offset(x, y), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(c3.copy(alpha = 0.9f * fade), radius = 2.4.dp.toPx(), center = Offset(x, y))
            }
        }
        SpecialEffectBehavior.MATRIX_BURST,
        SpecialEffectBehavior.GLITCH_SLICE -> {
            for (k in 0..6) {
                if (spec.behavior == SpecialEffectBehavior.MATRIX_BURST) {
                    val cx = ox + (k - 3) * 14.dp.toPx()
                    val topY = h * 0.15f + p * h * 0.65f * (0.7f + (k % 3) * 0.2f)
                    drawRect(color = (if (k % 2 == 0) c1 else c2).copy(alpha = 0.85f * fade), topLeft = Offset(cx, topY - 12.dp.toPx()), size = Size(2.5.dp.toPx(), 12.dp.toPx()))
                } else {
                    val j = sin(p * 30f + k * 2f) * 12.dp.toPx()
                    drawRect(color = (if (k % 2 == 0) c1 else c2).copy(alpha = 0.72f * fade), topLeft = Offset(ox - 28.dp.toPx() + j, oy + (k - 3) * 8.dp.toPx()), size = Size(56.dp.toPx(), 2.5.dp.toPx()))
                }
            }
        }
        SpecialEffectBehavior.PIXEL_EXPLOSION -> {
            for (k in 0..9) {
                val ang = phase + k * 0.628f
                val dist = maxR * p
                val px = ox + cos(ang) * dist
                val py = oy + sin(ang) * dist * 0.75f
                val s = (4.5f + (1f - p) * 3f).dp.toPx()
                drawRect((if (k % 3 == 0) c3 else if (k % 2 == 0) c2 else c1).copy(alpha = 0.9f * fade), Offset(px - s * 0.5f, py - s * 0.5f), Size(s, s))
            }
        }
        SpecialEffectBehavior.RADAR_SWEEP -> {
            val rad = maxR * p
            drawCircle(c1.copy(alpha = 0.45f * fade), maxR * 0.75f, Offset(ox, oy), style = Stroke(1.dp.toPx()))
            rotate(degrees = p * 360f, pivot = Offset(ox, oy)) {
                drawArc(c2.copy(alpha = 0.4f * fade), -45f, 45f, true, Offset(ox - rad, oy - rad), Size(rad * 2f, rad * 2f))
                drawLine(c3.copy(alpha = 0.9f * fade), Offset(ox, oy), Offset(ox + rad, oy), strokeWidth = 2.dp.toPx())
            }
        }
        SpecialEffectBehavior.CROSSHAIR_LOCK -> {
            val b = maxR * (0.9f - 0.5f * p)
            val t = b * 0.42f
            val col = c1.copy(alpha = 0.9f * fade)
            drawLine(col, Offset(ox - b, oy - b), Offset(ox - b + t, oy - b), 2.dp.toPx())
            drawLine(col, Offset(ox - b, oy - b), Offset(ox - b, oy - b + t), 2.dp.toPx())
            drawLine(col, Offset(ox + b, oy - b), Offset(ox + b - t, oy - b), 2.dp.toPx())
            drawLine(col, Offset(ox + b, oy - b), Offset(ox + b, oy - b + t), 2.dp.toPx())
            drawLine(col, Offset(ox - b, oy + b), Offset(ox - b + t, oy + b), 2.dp.toPx())
            drawLine(col, Offset(ox - b, oy + b), Offset(ox - b, oy + b - t), 2.dp.toPx())
            drawLine(col, Offset(ox + b, oy + b), Offset(ox + b - t, oy + b), 2.dp.toPx())
            drawLine(col, Offset(ox + b, oy + b), Offset(ox + b, oy + b - t), 2.dp.toPx())
        }
        else -> {
            val rings = spec.ringCount.coerceIn(2, 4)
            for (r in 0 until rings) {
                val rp = (p - r * 0.14f).coerceIn(0f, 1f)
                if (rp <= 0f) continue
                drawCircle(
                    color = (if (r % 2 == 0) c1 else c2).copy(alpha = 0.78f * (1f - rp) * fade),
                    radius = maxR * rp,
                    center = Offset(ox, oy),
                    style = Stroke(width = (3.5f - rp * 2.2f).coerceAtLeast(1f).dp.toPx())
                )
            }
        }
    }
}
