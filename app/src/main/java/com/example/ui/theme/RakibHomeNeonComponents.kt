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
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ForcedNewAppIcon

/**
 * রেফারেন্স ছবি অনুযায়ী নিখুঁত ডার্ক অবসিডিয়ান, নিয়ন ও স্যাটিন গোল্ড কালার
 */
object ExactReferenceNeonPalette {
    val DeepObsidianBg = TrueReferencePalette.BgTop
    val MidnightNavyBg = TrueReferencePalette.BgBottom

    val GlassCardFillTop = TrueReferencePalette.CardTop
    val GlassCardFillBottom = TrueReferencePalette.CardBottom
    val SecondaryCardTop = Color(0xFF141E46)
    val SecondaryCardBottom = Color(0xFF0A0F28)

    val NeonCyan = TrueReferencePalette.NeonCyan
    val ElectricBlue = TrueReferencePalette.ElectricBlue
    val NeonViolet = TrueReferencePalette.NeonViolet
    val NeonPink = TrueReferencePalette.NeonPink

    // Primary diagonal action gradient (#7C3AED -> #2563EB -> #00E5FF)
    val ActionViolet = Color(0xFF7C3AED)
    val ActionBlue = TrueReferencePalette.ArrowBlueStart
    val ActionCyan = TrueReferencePalette.ArrowCyanEnd

    // VIP Dark Obsidian-Bronze Glass (#211811 -> #0D0B17) + Satin Gold Border + Champagne Text
    val VipGlassTop = TrueReferencePalette.VipCardTop
    val VipGlassBottom = TrueReferencePalette.VipCardBottom
    val MetallicGoldLight = TrueReferencePalette.GoldLight
    val MetallicGoldDark = TrueReferencePalette.GoldDark
    val ChampagneGoldText = TrueReferencePalette.ChampagneGold

    val PureWhiteText = TrueReferencePalette.PureWhite
    val SoftBlueGrayText = TrueReferencePalette.SoftSubtext
}

/**
 * হোমস্ক্রিন ও ড্যাশবোর্ডের জন্য ডার্ক অবসিডিয়ান / নেভি + নিয়ন + VIP মেটালিক গোল্ড কালার
 */
object RakibHomeNeonColors {
    val BgTop = ExactReferenceNeonPalette.DeepObsidianBg
    val BgBottom = ExactReferenceNeonPalette.MidnightNavyBg

    val CardTop = ExactReferenceNeonPalette.GlassCardFillTop
    val CardBottom = ExactReferenceNeonPalette.GlassCardFillBottom
    val IconCircleBg = ExactReferenceNeonPalette.SecondaryCardTop

    val Cyan = ExactReferenceNeonPalette.NeonCyan
    val Blue = ExactReferenceNeonPalette.ElectricBlue
    val Violet = ExactReferenceNeonPalette.NeonViolet
    val Pink = ExactReferenceNeonPalette.NeonPink

    val VipGlassTop = ExactReferenceNeonPalette.VipGlassTop
    val VipGlassBottom = ExactReferenceNeonPalette.VipGlassBottom
    val GoldLight = ExactReferenceNeonPalette.MetallicGoldLight
    val GoldMid = ExactReferenceNeonPalette.MetallicGoldDark
    val ChampagneGold = ExactReferenceNeonPalette.ChampagneGoldText
    val GoldDark = Color(0xFF7D5008)

    val TextPrimary = ExactReferenceNeonPalette.PureWhiteText
    val TextSecondary = ExactReferenceNeonPalette.SoftBlueGrayText
}

@Composable
private fun rememberHomeNeonBrush(
    isGold: Boolean = false,
    minAlpha: Float = 0.72f,
    maxAlpha: Float = 1.0f
): Brush = rememberNeonBorderBrush(
    isVipGold = isGold,
    minAlpha = minAlpha,
    maxAlpha = maxAlpha,
    durationMillis = 2600
)

@Composable
fun ReferenceVipOutlinedGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCrown: Boolean = true,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    val goldBorderBrush = Brush.horizontalGradient(
        colors = listOf(
            ExactReferenceNeonPalette.MetallicGoldLight,
            ExactReferenceNeonPalette.MetallicGoldDark,
            ExactReferenceNeonPalette.MetallicGoldLight
        )
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "vip_glass_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 38.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = ExactReferenceNeonPalette.MetallicGoldDark,
                spotColor = ExactReferenceNeonPalette.MetallicGoldLight
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ExactReferenceNeonPalette.VipGlassTop,
                        ExactReferenceNeonPalette.VipGlassBottom
                    )
                )
            )
            .border(BorderStroke(1.4.dp, goldBorderBrush), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (showCrown) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = ExactReferenceNeonPalette.ChampagneGoldText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = ExactReferenceNeonPalette.ChampagneGoldText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun ReferenceNeonGradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "neon_gradient_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = ExactReferenceNeonPalette.ActionCyan,
                spotColor = ExactReferenceNeonPalette.ActionViolet
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ExactReferenceNeonPalette.ActionViolet,
                        ExactReferenceNeonPalette.ActionBlue,
                        ExactReferenceNeonPalette.ActionCyan
                    )
                )
            )
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = ExactReferenceNeonPalette.PureWhiteText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * ১. হোমস্ক্রিন হেডার কার্ড (Rakib official / রাকিব অফিশিয়াল ব্র্যান্ডিং ও অবসিডিয়ান-ব্রোঞ্জ VIP ব্যাজসহ)
 */
@Composable
fun RakibHomeHeaderNeonCard(
    brandTitle: String = "Rakib official",
    subtitleText: String = "Developer",
    badgeText: String = "VIP",
    onHeaderClick: () -> Unit = {},
    onBadgeClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    badgeEnabled: Boolean = true,
    brandTestTag: String? = null,
    badgeTestTag: String? = null
) {
    val shape = RoundedCornerShape(22.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            DeepNeonLuxuryColors.DeepCyan,
            DeepNeonLuxuryColors.VividBlue,
            DeepNeonLuxuryColors.DeepViolet,
            DeepNeonLuxuryColors.RichPink
        )
    )
    val goldBorderBrush = Brush.horizontalGradient(
        colors = listOf(
            DeepNeonLuxuryColors.GoldBorderBright,
            DeepNeonLuxuryColors.GoldBorderDeep,
            DeepNeonLuxuryColors.GoldBorderBright
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = DeepNeonLuxuryColors.DeepCyan,
                spotColor = DeepNeonLuxuryColors.DeepViolet
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        DeepNeonLuxuryColors.RichCardTop,
                        DeepNeonLuxuryColors.RichCardBottom
                    )
                )
            )
            .border(width = 1.6.dp, brush = borderBrush, shape = shape)
            .clickable(onClick = onHeaderClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .then(if (brandTestTag != null) Modifier.testTag(brandTestTag) else Modifier)
        ) {
            ForcedNewAppIcon(
                logoResId = R.drawable.app_logo_ai_keyboard,
                size = 44.dp,
                modifier = Modifier.border(1.2.dp, goldBorderBrush, RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = brandTitle,
                        color = DeepNeonLuxuryColors.CrispWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified Official Badge",
                        tint = DeepNeonLuxuryColors.DeepCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    color = Color(0xFF8CE8FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        ReferenceVipOutlinedGlassButton(
            text = badgeText,
            showCrown = true,
            enabled = badgeEnabled,
            onClick = onBadgeClick,
            modifier = if (badgeTestTag != null) Modifier.testTag(badgeTestTag) else Modifier
        )
    }
}

/**
 * কিবোর্ডের ঠিক উপরের টুলবারে একদম স্পষ্ট ও ঝকঝকে "Rakib official" ব্যাজ
 */
@Composable
fun CrystalClearKeyboardBrandPill(
    text: String = "Rakib official",
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(10.dp)
    val borderBrush = Brush.horizontalGradient(
        listOf(Color(0xFF00E5FF), Color(0xFF1D63FF), Color(0xFF7C3AED))
    )

    Box(
        modifier = modifier
            .height(30.dp)
            .shadow(6.dp, pillShape, ambientColor = Color(0xFF00E5FF), spotColor = Color(0xFF1D63FF))
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF131E4D), Color(0xFF0A102B))
                )
            )
            .border(BorderStroke(1.2.dp, borderBrush), pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFFFFFFFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * ২. VIP প্রিমিয়াম ব্যানার কার্ড (অবসিডিয়ান-ব্রোঞ্জ গ্লাস + মেটালিক গোল্ড বর্ডার ও স্মুথ বাটন)
 */
@Composable
fun RakibHomeVipBannerNeonCard(
    title: String = "VIP Member",
    subtitle: String = "Unlock Lifetime VIP Access",
    actionText: String = "Upgrade",
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionTestTag: String? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = rememberHomeNeonBrush(isGold = true)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = RakibHomeNeonColors.GoldMid,
                spotColor = RakibHomeNeonColors.GoldLight
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        TrueReferencePalette.VipCardTop,
                        TrueReferencePalette.VipCardBottom
                    )
                )
            )
            .border(width = 1.5.dp, brush = borderBrush, shape = shape)
            .clickable(enabled = enabled, onClick = onActionClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                    .background(
                        Brush.verticalGradient(
                            listOf(RakibHomeNeonColors.VipGlassTop, RakibHomeNeonColors.VipGlassBottom)
                        )
                    )
                    .border(1.3.dp, RakibHomeNeonColors.GoldLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = title,
                    tint = RakibHomeNeonColors.ChampagneGold,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RakibHomeNeonColors.ChampagneGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = RakibHomeNeonColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        ReferenceVipOutlinedGlassButton(
            text = actionText,
            showCrown = true,
            enabled = enabled,
            onClick = onActionClick,
            modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
        )
    }
}

/**
 * ৩. হোমস্ক্রিন ফিচার টাইল কার্ড (2-Column Grid কার্ড ও রাউন্ডেড অ্যারো ব্যাজ)
 */
@Composable
fun RakibHomeFeatureTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = RakibHomeNeonColors.Cyan,
    cardHeight: Dp = 84.dp,
    selected: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = rememberHomeNeonBrush(
        isGold = false,
        minAlpha = if (selected) 0.85f else 0.58f,
        maxAlpha = 1.0f
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "tile_press_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .height(cardHeight)
            .shadow(
                elevation = if (selected) 18.dp else 14.dp,
                shape = shape,
                ambientColor = if (selected) iconTint else RakibHomeNeonColors.Cyan,
                spotColor = RakibHomeNeonColors.Violet
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (selected) GlassCardSelected else LegendaryNeonColors.GlassTop,
                        LegendaryNeonColors.GlassMid,
                        LegendaryNeonColors.GlassBottom
                    )
                )
            )
            .border(width = if (selected) 1.8.dp else 1.5.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(RakibHomeNeonColors.IconCircleBg)
                    .border(1.2.dp, borderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RakibHomeNeonColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = RakibHomeNeonColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            ExactReferenceNeonPalette.ActionBlue,
                            ExactReferenceNeonPalette.ActionCyan
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
