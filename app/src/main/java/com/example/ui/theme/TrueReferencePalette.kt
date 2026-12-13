package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.ArrowForward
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object DeepNeonLuxuryColors {
    val VoidBgTop = Color(0xFF02040A)
    val VoidBgBottom = Color(0xFF070B1C)

    val RichCardTop = Color(0xFF0E1638)
    val RichCardBottom = Color(0xFF060918)
    val DeepBadgeBg = Color(0xFF111C47)

    val DeepCyan = Color(0xFF00E5FF)
    val VividBlue = Color(0xFF1D63FF)
    val DeepViolet = Color(0xFF7C3AED)
    val RichPink = Color(0xFFF41E9C)

    val SatinGoldTop = Color(0xFF241911)
    val SatinGoldBottom = Color(0xFF0D0916)
    val GoldBorderBright = Color(0xFFF5C84C)
    val GoldBorderDeep = Color(0xFFB87914)
    val GoldTextRich = Color(0xFFFFE58F)

    val CrispWhite = Color(0xFFFFFFFF)
    val CoolSubText = Color(0xFFA7B7DC)
}

fun Modifier.deepNeonAmbientBackdrop(): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(DeepNeonLuxuryColors.VoidBgTop, DeepNeonLuxuryColors.VoidBgBottom)
        )
    )
    .drawBehind {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeepNeonLuxuryColors.DeepCyan.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.18f, size.height * 0.16f),
                radius = size.width * 0.68f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeepNeonLuxuryColors.DeepViolet.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.42f),
                radius = size.width * 0.72f
            )
        )
    }

@Composable
fun DeepNeonGradientText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Int = 15,
    fontWeight: FontWeight = FontWeight.Bold,
    maxLines: Int = 1
) {
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(
            DeepNeonLuxuryColors.DeepCyan,
            DeepNeonLuxuryColors.VividBlue,
            DeepNeonLuxuryColors.DeepViolet,
            DeepNeonLuxuryColors.RichPink
        )
    )
    Text(
        text = text,
        style = TextStyle(
            brush = gradientBrush,
            fontSize = fontSize.sp,
            fontWeight = fontWeight
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        softWrap = maxLines == 1,
        modifier = modifier
    )
}

@Composable
fun DeepNeonFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    useGradientTitle: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val neonBorder = Brush.linearGradient(
        colors = listOf(
            DeepNeonLuxuryColors.DeepCyan,
            DeepNeonLuxuryColors.VividBlue,
            DeepNeonLuxuryColors.DeepViolet,
            DeepNeonLuxuryColors.RichPink
        )
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "deep_neon_tile_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 82.dp)
            .shadow(
                elevation = if (selected) 20.dp else 16.dp,
                shape = shape,
                ambientColor = if (selected) iconTint else DeepNeonLuxuryColors.DeepCyan,
                spotColor = DeepNeonLuxuryColors.DeepViolet
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (selected) Color(0xFF152254) else DeepNeonLuxuryColors.RichCardTop,
                        DeepNeonLuxuryColors.RichCardBottom
                    )
                )
            )
            .border(BorderStroke(if (selected) 1.9.dp else 1.6.dp, neonBorder), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    .background(DeepNeonLuxuryColors.DeepBadgeBg)
                    .border(BorderStroke(1.3.dp, neonBorder), CircleShape),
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
                if (useGradientTitle) {
                    DeepNeonGradientText(
                        text = title,
                        fontSize = 14,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Text(
                        text = title,
                        color = DeepNeonLuxuryColors.CrispWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DeepNeonLuxuryColors.CoolSubText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(DeepNeonLuxuryColors.VividBlue, DeepNeonLuxuryColors.DeepCyan)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = DeepNeonLuxuryColors.CrispWhite,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun DeepNeonVipBannerCard(
    title: String = "VIP Member",
    subtitle: String = "Enjoy Premium Features",
    buttonText: String = "Upgrade",
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionTestTag: String? = null
) {
    val bannerShape = RoundedCornerShape(20.dp)
    val pillShape = RoundedCornerShape(12.dp)
    val goldBorder = Brush.horizontalGradient(
        listOf(
            DeepNeonLuxuryColors.GoldBorderBright,
            DeepNeonLuxuryColors.GoldBorderDeep,
            DeepNeonLuxuryColors.GoldBorderBright
        )
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "deep_vip_banner_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = 16.dp,
                shape = bannerShape,
                ambientColor = DeepNeonLuxuryColors.GoldBorderDeep,
                spotColor = DeepNeonLuxuryColors.GoldBorderBright
            )
            .clip(bannerShape)
            .background(
                Brush.horizontalGradient(
                    listOf(DeepNeonLuxuryColors.SatinGoldTop, DeepNeonLuxuryColors.SatinGoldBottom)
                )
            )
            .border(BorderStroke(1.5.dp, goldBorder), bannerShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onUpgradeClick
            )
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
                    .background(DeepNeonLuxuryColors.SatinGoldTop)
                    .border(BorderStroke(1.3.dp, goldBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = title,
                    tint = DeepNeonLuxuryColors.GoldTextRich,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = DeepNeonLuxuryColors.GoldTextRich,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DeepNeonLuxuryColors.CoolSubText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(pillShape)
                .background(DeepNeonLuxuryColors.SatinGoldTop)
                .border(BorderStroke(1.3.dp, goldBorder), pillShape)
                .clickable(enabled = enabled, onClick = onUpgradeClick)
                .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = DeepNeonLuxuryColors.GoldTextRich,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = buttonText,
                color = DeepNeonLuxuryColors.GoldTextRich,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Exact Reference Neon Glassmorphism Palette matching the target design.
 */
object TrueReferencePalette {
    val BgTop = DeepNeonLuxuryColors.VoidBgTop
    val BgBottom = DeepNeonLuxuryColors.VoidBgBottom

    val CardTop = DeepNeonLuxuryColors.RichCardTop
    val CardBottom = DeepNeonLuxuryColors.RichCardBottom
    val VipCardTop = DeepNeonLuxuryColors.SatinGoldTop
    val VipCardBottom = DeepNeonLuxuryColors.SatinGoldBottom

    val NeonCyan = DeepNeonLuxuryColors.DeepCyan
    val ElectricBlue = DeepNeonLuxuryColors.VividBlue
    val NeonViolet = DeepNeonLuxuryColors.DeepViolet
    val NeonPink = DeepNeonLuxuryColors.RichPink

    val GoldLight = DeepNeonLuxuryColors.GoldBorderBright
    val GoldDark = DeepNeonLuxuryColors.GoldBorderDeep
    val ChampagneGold = DeepNeonLuxuryColors.GoldTextRich

    val ArrowBlueStart = DeepNeonLuxuryColors.VividBlue
    val ArrowCyanEnd = DeepNeonLuxuryColors.DeepCyan

    val PureWhite = DeepNeonLuxuryColors.CrispWhite
    val SoftSubtext = DeepNeonLuxuryColors.CoolSubText

    val KeyTop = Color(0xFF0E1638)
    val KeyBottom = Color(0xFF060918)

    // Exact 4 home feature tile icon tints
    val TileIconKeyboardCyan = DeepNeonLuxuryColors.DeepCyan
    val TileIconThemesPink = DeepNeonLuxuryColors.RichPink
    val TileIconPhotosAmber = DeepNeonLuxuryColors.GoldBorderBright
    val TileIconSetupBlue = Color(0xFF38BDF8)
}

fun Modifier.referenceAmbientBackground(): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(TrueReferencePalette.BgTop, TrueReferencePalette.BgBottom)
        )
    )
    .drawBehind {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(TrueReferencePalette.NeonCyan.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.10f),
                radius = size.maxDimension * 0.50f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(TrueReferencePalette.NeonViolet.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.55f),
                radius = size.maxDimension * 0.55f
            )
        )
    }

@Composable
fun ReferenceFeatureGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = Brush.linearGradient(
        listOf(
            TrueReferencePalette.NeonCyan,
            TrueReferencePalette.ElectricBlue,
            TrueReferencePalette.NeonViolet,
            TrueReferencePalette.NeonPink
        )
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "ref_tile_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 78.dp)
            .shadow(
                elevation = if (selected) 16.dp else 12.dp,
                shape = shape,
                ambientColor = if (selected) iconTint.copy(alpha = 0.35f) else TrueReferencePalette.NeonCyan.copy(alpha = 0.25f),
                spotColor = TrueReferencePalette.NeonViolet.copy(alpha = 0.28f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (selected) Color(0xFF14204D) else TrueReferencePalette.CardTop,
                        TrueReferencePalette.CardBottom
                    )
                )
            )
            .border(if (selected) 1.8.dp else 1.5.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141E46))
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
                    color = TrueReferencePalette.PureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TrueReferencePalette.SoftSubtext,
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
                            TrueReferencePalette.ArrowBlueStart,
                            TrueReferencePalette.ArrowCyanEnd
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

@Composable
fun ReferenceVipBannerCard(
    title: String = "VIP Member",
    subtitle: String = "Unlock Lifetime VIP Access",
    buttonText: String = "Upgrade",
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionTestTag: String? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val goldBorder = Brush.horizontalGradient(
        listOf(
            TrueReferencePalette.GoldLight,
            TrueReferencePalette.GoldDark,
            TrueReferencePalette.GoldLight
        )
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "ref_vip_card_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .heightIn(min = 68.dp)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = TrueReferencePalette.GoldDark.copy(alpha = 0.25f),
                spotColor = TrueReferencePalette.GoldLight.copy(alpha = 0.22f)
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
            .border(1.5.dp, goldBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onUpgradeClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B2014), Color(0xFF15111B))
                        )
                    )
                    .border(1.3.dp, TrueReferencePalette.GoldLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = title,
                    tint = TrueReferencePalette.ChampagneGold,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TrueReferencePalette.ChampagneGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TrueReferencePalette.SoftSubtext,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF281F15), Color(0xFF14111D))
                    )
                )
                .border(1.3.dp, goldBorder, RoundedCornerShape(12.dp))
                .clickable(enabled = enabled, onClick = onUpgradeClick)
                .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = TrueReferencePalette.ChampagneGold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buttonText,
                    color = TrueReferencePalette.ChampagneGold,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Exact Reference Keyboard Color Palette matching 1000182945_5.png
 */
object ExactReferenceKeyboardColors {
    val BoardBgTop = Color(0xFF1F2024)
    val BoardBgBottom = Color(0xFF1F2024)

    val KeyGlassTop = Color(0xFF36373B)
    val KeyGlassBottom = Color(0xFF36373B)

    val ActionBlueTop = Color(0xFF2B2C30)
    val ActionBlueBottom = Color(0xFF2B2C30)

    val SpacebarGlassCenter = Color(0xFF36373B)
    val SpacebarGlassEdge = Color(0xFF36373B)

    val EnterCyanStart = Color(0xFFA8C7FA)
    val EnterBlueEnd = Color(0xFF7CACF8)

    val NeonCyan = Color(0xFF00F5FF)
    val ElectricBlue = Color(0xFF2979FF)
    val NeonViolet = Color(0xFF8B5CF6)
    val HotPink = Color(0xFFFF3CAC)

    val KeyLabelWhite = Color.White
}

enum class ReferenceKeyVariant {
    StandardLetter,
    ModifierBlue,   // Shift, ?123, Backspace
    SpacebarGlow,   // Spacebar
    PrimaryEnter    // Enter / Return
}

/**
 * Clean Gboard Material You Keyboard Container preserving the top branding bar & key deck cleanly.
 */
@Composable
fun ReferenceNeonKeyboardContainer(
    modifier: Modifier = Modifier,
    isOnlyBlackMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val boardShape = RoundedCornerShape(20.dp)
    val outerBorder = if (isOnlyBlackMode) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1E222D),
                Color(0xFF141821)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2C2D33),
                Color(0xFF222328)
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isOnlyBlackMode) 8.dp else 10.dp,
                shape = boardShape,
                ambientColor = Color.Black.copy(alpha = 0.50f),
                spotColor = Color.Black.copy(alpha = 0.50f)
            )
            .clip(boardShape)
            .background(
                if (isOnlyBlackMode) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF050609),
                            Color(0xFF050609)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            ExactReferenceKeyboardColors.BoardBgTop,
                            ExactReferenceKeyboardColors.BoardBgBottom
                        )
                    )
                }
            )
            .border(BorderStroke(0.75.dp, outerBorder), boardShape)
            .padding(bottom = 4.dp)
    ) {
        content()
    }
}

@Composable
fun ReferenceNeonKeyTile(
    label: String,
    variant: ReferenceKeyVariant = ReferenceKeyVariant.StandardLetter,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 46.dp,
    isTouchResponseBlocked: Boolean = true,
    onClick: () -> Unit
) {
    val shape = if (variant == ReferenceKeyVariant.PrimaryEnter) {
        RoundedCornerShape(percent = 50)
    } else {
        RoundedCornerShape(8.dp)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!isTouchResponseBlocked && isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 75),
        label = "ref_key_scale"
    )

    val fillBrush = when (variant) {
        ReferenceKeyVariant.StandardLetter,
        ReferenceKeyVariant.SpacebarGlow -> Brush.verticalGradient(
            listOf(
                ExactReferenceKeyboardColors.KeyGlassTop,
                ExactReferenceKeyboardColors.KeyGlassBottom
            )
        )
        ReferenceKeyVariant.ModifierBlue -> Brush.verticalGradient(
            listOf(
                ExactReferenceKeyboardColors.ActionBlueTop,
                ExactReferenceKeyboardColors.ActionBlueBottom
            )
        )
        ReferenceKeyVariant.PrimaryEnter -> Brush.horizontalGradient(
            listOf(
                ExactReferenceKeyboardColors.EnterCyanStart,
                ExactReferenceKeyboardColors.EnterBlueEnd
            )
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .height(keyHeight)
            .clip(shape)
            .background(fillBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (variant == ReferenceKeyVariant.PrimaryEnter) Color(0xFF062E6F) else ExactReferenceKeyboardColors.KeyLabelWhite,
            fontSize = if (variant == ReferenceKeyVariant.SpacebarGlow) 13.sp else 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

