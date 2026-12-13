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

object LegendaryNeonColors {
    val DeepObsidian = TrueReferencePalette.BgTop
    val MidnightIndigo = TrueReferencePalette.BgBottom

    val GlassTop = TrueReferencePalette.CardTop
    val GlassMid = Color(0xFF0B112B)
    val GlassBottom = TrueReferencePalette.CardBottom
    val BadgeGlass = Color(0xFF141E46)

    val NeonCyan = TrueReferencePalette.NeonCyan
    val ElectricBlue = TrueReferencePalette.ElectricBlue
    val NeonViolet = TrueReferencePalette.NeonViolet
    val NeonPink = TrueReferencePalette.NeonPink

    val GoldBright = TrueReferencePalette.ChampagneGold
    val GoldAmber = TrueReferencePalette.GoldDark
    val GoldBronzeGlass = TrueReferencePalette.VipCardTop

    val TextLight = TrueReferencePalette.PureWhite
    val TextSubtle = TrueReferencePalette.SoftSubtext
}

@Composable
fun rememberLegendaryNeonBrush(
    vipMode: Boolean = false
): Brush {
    val transition = rememberInfiniteTransition(label = "legendary_neon_glow")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "legendary_gradient_shift"
    )

    return if (vipMode) {
        Brush.linearGradient(
            colors = listOf(
                LegendaryNeonColors.GoldBright,
                LegendaryNeonColors.NeonPink,
                LegendaryNeonColors.NeonViolet,
                LegendaryNeonColors.GoldAmber
            ),
            start = Offset(shift * 0.2f, 0f),
            end = Offset(shift + 420f, 420f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                LegendaryNeonColors.NeonCyan,
                LegendaryNeonColors.ElectricBlue,
                LegendaryNeonColors.NeonViolet,
                LegendaryNeonColors.NeonPink
            ),
            start = Offset(shift * 0.25f, 0f),
            end = Offset(shift + 460f, 460f)
        )
    }
}

@Composable
fun LegendaryNeonGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.7.dp,
    vipMode: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = rememberLegendaryNeonBrush(vipMode = vipMode)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "legendary_card_scale"
    )

    val cardFillBrush = if (vipMode) {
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

    val ambientColor = if (vipMode) LegendaryNeonColors.GoldBright else LegendaryNeonColors.NeonCyan
    val spotColor = if (vipMode) LegendaryNeonColors.NeonPink else LegendaryNeonColors.NeonViolet

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = ambientColor,
                spotColor = spotColor
            )
            .clip(shape)
            .background(cardFillBrush)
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
            .padding(paddingValues)
    ) {
        content()
    }
}

@Composable
fun LegendaryNeonActionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    buttonText: String,
    vipMode: Boolean = false,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionTestTag: String? = null
) {
    val borderBrush = rememberLegendaryNeonBrush(vipMode = vipMode)
    val btnShape = RoundedCornerShape(13.dp)

    val btnBrush = if (vipMode) {
        Brush.horizontalGradient(
            colors = listOf(
                LegendaryNeonColors.GoldAmber.copy(alpha = 0.35f),
                LegendaryNeonColors.NeonViolet.copy(alpha = 0.45f),
                LegendaryNeonColors.NeonPink.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                LegendaryNeonColors.NeonViolet,
                LegendaryNeonColors.ElectricBlue,
                LegendaryNeonColors.NeonCyan
            )
        )
    }

    val textColor = if (vipMode) LegendaryNeonColors.GoldBright else LegendaryNeonColors.TextLight

    LegendaryNeonGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp),
        cornerRadius = 18.dp,
        borderWidth = 1.6.dp,
        vipMode = vipMode,
        paddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onButtonClick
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
                        .background(LegendaryNeonColors.BadgeGlass)
                        .border(1.3.dp, borderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (vipMode) Icons.Rounded.WorkspacePremium else icon,
                        contentDescription = title,
                        tint = textColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = textColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = LegendaryNeonColors.TextSubtle,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .height(38.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = btnShape,
                        ambientColor = if (vipMode) LegendaryNeonColors.GoldBright else LegendaryNeonColors.NeonCyan,
                        spotColor = LegendaryNeonColors.NeonPink
                    )
                    .clip(btnShape)
                    .background(btnBrush)
                    .border(BorderStroke(1.1.dp, borderBrush), btnShape)
                    .clickable(onClick = onButtonClick)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = buttonText,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
