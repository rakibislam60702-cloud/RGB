package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Futuristic Neon Glassmorphism tokens matching the reference screens:
 * Deep Obsidian / Midnight Navy + Cyan-Blue-Violet-Pink + VIP Gold accents.
 */
object RakibNeonThemeTokens {
    val ScreenObsidianBg = TrueReferencePalette.BgTop
    val ScreenNavyBg = TrueReferencePalette.BgBottom

    val GlassCardTop = TrueReferencePalette.CardTop
    val GlassCardBottom = TrueReferencePalette.CardBottom
    val GlassChipBg = Color(0xFF141E46)

    val CyanGlow = TrueReferencePalette.NeonCyan
    val ElectricBlue = TrueReferencePalette.ElectricBlue
    val NeonViolet = TrueReferencePalette.NeonViolet
    val NeonMagentaPink = TrueReferencePalette.NeonPink

    // VIP Dark Obsidian-Bronze Glass + Satin Gold Border + Champagne Text
    val VipGlassTop = TrueReferencePalette.VipCardTop
    val VipGlassBottom = TrueReferencePalette.VipCardBottom
    val VipGoldBright = TrueReferencePalette.GoldLight
    val VipGoldMid = TrueReferencePalette.GoldDark
    val VipGoldText = TrueReferencePalette.ChampagneGold
    val VipGoldDark = Color(0xFF7D5008)

    val TextWhite = TrueReferencePalette.PureWhite
    val TextMuted = TrueReferencePalette.SoftSubtext
}

@Composable
fun rememberNeonBorderBrush(
    isVipGold: Boolean = false,
    minAlpha: Float = 0.72f,
    maxAlpha: Float = 1.0f,
    durationMillis: Int = 2600
): Brush {
    val transition = rememberInfiniteTransition(label = "rakib_neon_glow")
    val alpha by transition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rakib_neon_alpha"
    )
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rakib_neon_shift"
    )

    return if (isVipGold) {
        Brush.linearGradient(
            colors = listOf(
                LegendaryNeonColors.GoldBright.copy(alpha = alpha),
                LegendaryNeonColors.NeonPink.copy(alpha = alpha * 0.88f),
                LegendaryNeonColors.NeonViolet.copy(alpha = alpha * 0.92f),
                LegendaryNeonColors.GoldAmber.copy(alpha = alpha)
            ),
            start = Offset(shift * 0.2f, 0f),
            end = Offset(shift + 420f, 420f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                LegendaryNeonColors.NeonCyan.copy(alpha = alpha),
                LegendaryNeonColors.ElectricBlue.copy(alpha = alpha),
                LegendaryNeonColors.NeonViolet.copy(alpha = alpha),
                LegendaryNeonColors.NeonPink.copy(alpha = alpha)
            ),
            start = Offset(shift * 0.25f, 0f),
            end = Offset(shift + 460f, 460f)
        )
    }
}

@Composable
fun NeonGlassCardContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.6.dp,
    isVipGold: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = rememberNeonBorderBrush(isVipGold = isVipGold)
    val glowColor = if (isVipGold) RakibNeonThemeTokens.VipGoldBright else RakibNeonThemeTokens.CyanGlow
    val spotGlowColor = if (isVipGold) RakibNeonThemeTokens.NeonMagentaPink else RakibNeonThemeTokens.NeonViolet

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "card_press_scale"
    )
    val cardFillBrush = if (isVipGold) {
        Brush.linearGradient(
            colors = listOf(
                LegendaryNeonColors.GoldBronzeGlass,
                LegendaryNeonColors.GlassMid,
                LegendaryNeonColors.GlassBottom
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                LegendaryNeonColors.GlassTop,
                LegendaryNeonColors.GlassMid,
                LegendaryNeonColors.GlassBottom
            )
        )
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = glowColor,
                spotColor = spotGlowColor
            )
            .clip(shape)
            .background(brush = cardFillBrush)
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.18f),
                            glowColor.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(14.dp.toPx(), 1.dp.toPx()),
                    end = Offset((size.width - 14.dp.toPx()).coerceAtLeast(14.dp.toPx()), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun NeonActionPillButton(
    text: String,
    modifier: Modifier = Modifier,
    isVipGold: Boolean = false,
    showArrow: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "pill_button_scale"
    )

    val buttonGradient = when {
        !enabled -> Brush.horizontalGradient(
            colors = listOf(
                RakibNeonThemeTokens.GlassChipBg.copy(alpha = 0.85f),
                RakibNeonThemeTokens.GlassCardBottom.copy(alpha = 0.95f)
            )
        )
        isVipGold -> Brush.verticalGradient(
            colors = listOf(
                RakibNeonThemeTokens.VipGlassTop,
                RakibNeonThemeTokens.VipGlassBottom
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                PrimaryActionViolet,
                PrimaryActionBlue,
                PrimaryActionCyan
            )
        )
    }

    val shadowTint = if (isVipGold) RakibNeonThemeTokens.VipGoldMid else RakibNeonThemeTokens.CyanGlow
    val contentTint = when {
        !enabled -> RakibNeonThemeTokens.CyanGlow
        isVipGold -> RakibNeonThemeTokens.VipGoldText
        else -> RakibNeonThemeTokens.TextWhite
    }
    val borderBrush = when {
        !enabled -> Brush.horizontalGradient(
            listOf(
                RakibNeonThemeTokens.CyanGlow.copy(alpha = 0.4f),
                RakibNeonThemeTokens.NeonViolet.copy(alpha = 0.4f)
            )
        )
        isVipGold -> Brush.horizontalGradient(
            listOf(
                RakibNeonThemeTokens.VipGoldBright,
                RakibNeonThemeTokens.VipGoldMid,
                RakibNeonThemeTokens.VipGoldBright
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.45f),
                RakibNeonThemeTokens.CyanGlow.copy(alpha = 0.70f)
            )
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 4.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = if (isVipGold) RakibNeonThemeTokens.VipGoldBright else RakibNeonThemeTokens.NeonViolet
            )
            .clip(shape)
            .background(brush = buttonGradient)
            .border(
                width = if (isVipGold) 1.4.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isVipGold) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = contentTint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (showArrow && enabled) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun NeonSetupPermissionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionLabel: String,
    isVipRow: Boolean = false,
    isCompleted: Boolean = false,
    actionEnabled: Boolean = true,
    actionTestTag: String? = null,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonGlassCardContainer(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderWidth = 1.5.dp,
        isVipGold = isVipRow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(RakibNeonThemeTokens.GlassChipBg)
                        .border(
                            width = 1.2.dp,
                            brush = rememberNeonBorderBrush(isVipGold = isVipRow),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = when {
                            isCompleted -> NeonEmerald
                            isVipRow -> RakibNeonThemeTokens.VipGoldBright
                            else -> RakibNeonThemeTokens.CyanGlow
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = if (isVipRow) RakibNeonThemeTokens.VipGoldBright else RakibNeonThemeTokens.TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = RakibNeonThemeTokens.TextMuted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            NeonActionPillButton(
                text = actionLabel,
                isVipGold = isVipRow,
                showArrow = !isCompleted,
                enabled = actionEnabled,
                onClick = onActionClick,
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            )
        }
    }
}
