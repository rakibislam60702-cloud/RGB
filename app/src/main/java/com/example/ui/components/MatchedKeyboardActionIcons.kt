package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

enum class ExactToolbarAction {
    EMOJI,
    STICKERS,
    VOICE
}

@Composable
fun ExactEmojiGlyphIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF00DFFF),
    tileColor: Color = Color(0xFF0D1324)
) {
    Canvas(modifier = modifier.size(44.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.07f

        drawRoundRect(
            color = tileColor,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f)
        )

        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.30f

        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        drawCircle(
            color = Color(0xFF66F5FF),
            radius = w * 0.042f,
            center = Offset(w * 0.395f, h * 0.432f)
        )
        drawCircle(
            color = Color(0xFF66F5FF),
            radius = w * 0.042f,
            center = Offset(w * 0.605f, h * 0.432f)
        )

        val smilePath = Path().apply {
            moveTo(cx - r * 0.52f, cy + r * 0.13f)
            quadraticTo(
                cx,
                cy + r * 0.65f,
                cx + r * 0.52f,
                cy + r * 0.13f
            )
        }
        drawPath(
            path = smilePath,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ExactStickerGlyphIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFFF5CA8),
    tileColor: Color = Color(0xFF0D1324)
) {
    Canvas(modifier = modifier.size(44.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.068f
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.30f

        drawRoundRect(
            color = tileColor,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f)
        )

        // Subtle dark violet sticker fill
        drawCircle(
            color = Color(0xFF1A102B),
            radius = r,
            center = Offset(cx, cy)
        )

        // Circular sticker outline with peeled bottom-right chord (NOT a document/file icon)
        drawArc(
            color = tint,
            startAngle = 72f,
            sweepAngle = 306f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val peelTop = Offset(w * 0.785f, h * 0.585f)
        val peelBottom = Offset(w * 0.585f, h * 0.785f)
        val peelFlapPath = Path().apply {
            moveTo(peelBottom.x, peelBottom.y)
            quadraticTo(w * 0.59f, h * 0.60f, peelTop.x, peelTop.y)
            lineTo(peelBottom.x, peelBottom.y)
            close()
        }
        drawPath(
            path = peelFlapPath,
            color = Color(0xFF3A1542)
        )
        drawPath(
            path = peelFlapPath,
            color = Color(0xFFC084FC),
            style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Happy sticker eyes & smile
        val eyeR = w * 0.040f
        drawCircle(color = tint, radius = eyeR, center = Offset(w * 0.405f, h * 0.445f))
        drawCircle(color = tint, radius = eyeR, center = Offset(w * 0.595f, h * 0.445f))

        val smilePath = Path().apply {
            moveTo(w * 0.415f, h * 0.555f)
            quadraticTo(w * 0.50f, h * 0.635f, w * 0.585f, h * 0.555f)
        }
        drawPath(
            path = smilePath,
            color = Color(0xFFFF85C2),
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ExactVoiceGlyphIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF00DFFF),
    tileColor: Color = Color(0xFF0D1324)
) {
    Canvas(modifier = modifier.size(44.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.072f
        val cx = w * 0.5f

        drawRoundRect(
            color = tileColor,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )

        val micW = w * 0.22f
        val micH = h * 0.34f
        val micTop = h * 0.21f

        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - micW * 0.5f, micTop),
            size = Size(micW, micH),
            cornerRadius = CornerRadius(micW * 0.5f, micW * 0.5f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        val cradleRadius = w * 0.21f
        val cradleTop = h * 0.33f
        drawArc(
            color = tint,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - cradleRadius, cradleTop),
            size = Size(cradleRadius * 2f, cradleRadius * 1.65f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        val stemTop = cradleTop + cradleRadius * 0.82f
        val stemBottom = h * 0.77f
        drawLine(
            color = tint,
            start = Offset(cx, stemTop),
            end = Offset(cx, stemBottom),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        drawLine(
            color = tint,
            start = Offset(cx - w * 0.12f, stemBottom),
            end = Offset(cx + w * 0.12f, stemBottom),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MatchedKeyboardActionRow(
    onActionClick: (ExactToolbarAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val emojiCd = stringResource(R.string.cd_emoji)
    val stickerCd = stringResource(R.string.cd_stickers)
    val voiceCd = stringResource(R.string.cd_voice_mic)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = emojiCd }
                .clickable { onActionClick(ExactToolbarAction.EMOJI) }
                .testTag("matched_action_emoji"),
            contentAlignment = Alignment.Center
        ) {
            ExactEmojiGlyphIcon()
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = stickerCd }
                .clickable { onActionClick(ExactToolbarAction.STICKERS) }
                .testTag("matched_action_stickers"),
            contentAlignment = Alignment.Center
        ) {
            ExactStickerGlyphIcon()
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = voiceCd }
                .clickable { onActionClick(ExactToolbarAction.VOICE) }
                .testTag("matched_action_voice"),
            contentAlignment = Alignment.Center
        ) {
            ExactVoiceGlyphIcon()
        }
    }
}

@Composable
fun GlowingFeatherGlyphIcon(
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        val ox = (w - unit) * 0.5f
        val oy = (h - unit) * 0.5f

        fun pt(x: Float, y: Float) = Offset(ox + unit * x, oy + unit * y)

        // Subtle purple + electric-blue/cyan aura behind the feather
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(if (isActive) 0x5CA855F7 else 0x458B5CF6),
                    Color(0x1E7C3AED),
                    Color.Transparent
                ),
                center = pt(0.45f, 0.56f),
                radius = unit * 0.48f
            ),
            radius = unit * 0.48f,
            center = pt(0.45f, 0.56f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(if (isActive) 0x7A00E5FF else 0x6000DFFF),
                    Color(0x2E2563EB),
                    Color.Transparent
                ),
                center = pt(0.55f, 0.43f),
                radius = unit * 0.46f
            ),
            radius = unit * 0.46f,
            center = pt(0.55f, 0.43f)
        )

        // Feather vane silhouette (diagonal bottom-left to top-right with crisp barb notches)
        val featherPath = Path().apply {
            val baseLeft = pt(0.32f, 0.63f)
            moveTo(baseLeft.x, baseLeft.y)
            // Upper-left edge sweeping toward upper-right tip with clean barb notch
            cubicTo(
                ox + unit * 0.30f, oy + unit * 0.47f,
                ox + unit * 0.37f, oy + unit * 0.35f,
                ox + unit * 0.47f, oy + unit * 0.27f
            )
            lineTo(ox + unit * 0.51f, oy + unit * 0.35f)
            lineTo(ox + unit * 0.53f, oy + unit * 0.23f)
            cubicTo(
                ox + unit * 0.62f, oy + unit * 0.17f,
                ox + unit * 0.72f, oy + unit * 0.14f,
                ox + unit * 0.81f, oy + unit * 0.14f
            )
            // Pointed plume tip curving down the lower-right edge with two crisp notches
            cubicTo(
                ox + unit * 0.80f, oy + unit * 0.25f,
                ox + unit * 0.75f, oy + unit * 0.35f,
                ox + unit * 0.69f, oy + unit * 0.42f
            )
            lineTo(ox + unit * 0.60f, oy + unit * 0.43f)
            lineTo(ox + unit * 0.65f, oy + unit * 0.47f)
            cubicTo(
                ox + unit * 0.61f, oy + unit * 0.52f,
                ox + unit * 0.58f, oy + unit * 0.55f,
                ox + unit * 0.55f, oy + unit * 0.57f
            )
            lineTo(ox + unit * 0.47f, oy + unit * 0.57f)
            lineTo(ox + unit * 0.51f, oy + unit * 0.61f)
            cubicTo(
                ox + unit * 0.45f, oy + unit * 0.66f,
                ox + unit * 0.39f, oy + unit * 0.68f,
                ox + unit * 0.35f, oy + unit * 0.67f
            )
            close()
        }

        // Outer neon cyan/blue bloom rim around feather
        drawPath(
            path = featherPath,
            color = Color(if (isActive) 0xAA66F5FF else 0x8000DFFF),
            style = Stroke(width = unit * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Luminous white -> cyan -> electric blue -> subtle violet feather fill
        drawPath(
            path = featherPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFA8F9FF),
                    Color(0xFF1ED8FF),
                    Color(0xFF3B82F6),
                    Color(0xFF8B5CF6)
                ),
                start = pt(0.79f, 0.16f),
                end = pt(0.28f, 0.72f)
            )
        )

        // Quill stem & central rachis spine
        val quillPath = Path().apply {
            moveTo(ox + unit * 0.20f, oy + unit * 0.85f)
            quadraticTo(
                ox + unit * 0.42f, oy + unit * 0.54f,
                ox + unit * 0.71f, oy + unit * 0.24f
            )
        }
        drawPath(
            path = quillPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF66F5FF),
                    Color(0xFFE6FFFF),
                    Color(0xFF00B8FF)
                ),
                start = pt(0.20f, 0.85f),
                end = pt(0.71f, 0.24f)
            ),
            style = Stroke(width = unit * 0.062f, cap = StrokeCap.Round)
        )

        // Three delicate 4-point cyan/white sparkles flanking the feather
        fun drawSparkle(cx: Float, cy: Float, r: Float, color: Color) {
            val sx = ox + unit * cx
            val sy = oy + unit * cy
            val sr = unit * r
            val sparkle = Path().apply {
                moveTo(sx, sy - sr)
                quadraticTo(sx, sy, sx + sr, sy)
                quadraticTo(sx, sy, sx, sy + sr)
                quadraticTo(sx, sy, sx - sr, sy)
                quadraticTo(sx, sy, sx, sy - sr)
                close()
            }
            drawCircle(
                color = Color(0x4500E5FF),
                radius = sr * 1.05f,
                center = Offset(sx, sy)
            )
            drawPath(path = sparkle, color = color)
        }

        drawSparkle(0.29f, 0.26f, 0.068f, Color(0xFFECFFFF))
        drawSparkle(0.20f, 0.43f, 0.048f, Color(0xFF66F5FF))
        drawSparkle(0.76f, 0.69f, 0.062f, Color(0xFF9DF8FF))
    }
}

