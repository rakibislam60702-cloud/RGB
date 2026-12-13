package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ProRgbDarkVipColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OnNeonCyan,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = RoyalViolet,
    onSecondary = Color.White,
    secondaryContainer = NeonVioletContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = LuxuryGold,
    onTertiary = Color(0xFF0A0814),
    tertiaryContainer = NeonAmberContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianNebulaTop,
    onBackground = TextPrimary,
    surface = GlassCardSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassCardSelected,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = GlassCardInner,
    surfaceContainerLow = GlassCardSurface,
    surfaceContainer = GlassCardSelected,
    surfaceContainerHigh = GlassCardHighlight,
    surfaceContainerHighest = GlassDialogSurface,
    outline = GlassBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = NeonError,
    onError = Color(0xFF18080A)
)

private val ProRgbShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// Luxury Futuristic Gradient Rim & Hero Text Brushes
val FlagshipHeroTitleBrush = Brush.horizontalGradient(
    colors = listOf(NeonCyan, ElectricBlue, RoyalViolet, NeonPink)
)

val FlagshipVioletCyanBrush = Brush.linearGradient(
    colors = listOf(NeonCyan, ElectricBlue, RoyalViolet, NeonPink)
)

val FlagshipGoldCyanBrush = Brush.linearGradient(
    colors = listOf(LuxuryGold, RoyalViolet, NeonPink, RoyalGoldAccent)
)

val FlagshipCyanMagentaBrush = Brush.linearGradient(
    colors = listOf(NeonCyan, ElectricBlue, RoyalViolet, NeonPink)
)

val FlagshipCyanIndigoBrush = Brush.linearGradient(
    colors = listOf(NeonCyan, ElectricBlue, RoyalViolet)
)

val FlagshipVioletPinkBrush = Brush.linearGradient(
    colors = listOf(RoyalViolet, ElectricPurple, NeonPink)
)

val FlagshipGoldAmberBrush = Brush.linearGradient(
    colors = listOf(LuxuryGold, RoyalGoldAccent, Color(0xFFB87914))
)

val FlagshipEmeraldCyanBrush = Brush.linearGradient(
    colors = listOf(NeonEmerald, NeonCyan)
)

val FlagshipGlassRimSubtle = Brush.linearGradient(
    colors = listOf(
        NeonCyan.copy(alpha = 0.85f),
        ElectricBlue.copy(alpha = 0.82f),
        RoyalViolet.copy(alpha = 0.88f),
        NeonPink.copy(alpha = 0.78f)
    )
)

val FlagshipGlassRimGoldSubtle = Brush.linearGradient(
    colors = listOf(
        LuxuryGold.copy(alpha = 0.92f),
        RoyalViolet.copy(alpha = 0.72f),
        NeonPink.copy(alpha = 0.65f),
        RoyalGoldAccent.copy(alpha = 0.88f)
    )
)

/**
 * Deep Obsidian / Void Navy Canvas (#02040A -> #070B1C) with rich radial
 * ambient glow in Electric Cyan (#00E5FF @ 18%) and Deep Neon Violet (#7C3AED @ 22%).
 */
fun Modifier.midnightNavyIndigoWallpaper(): Modifier = this
    .deepNeonAmbientBackdrop()

/**
 * Translucent Dark Glass Card Modifier (#0D132E / #10183B -> #070A1A / #070B1C):
 * Renders crisp 1.5dp-1.6dp 4-color glowing gradient borders with soft outer shadow and inner specular sheen.
 */
fun Modifier.luminousGlassCard(
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    borderBrush: Brush = FlagshipGlassRimSubtle,
    borderWidth: Dp = 1.5.dp,
    glowColor: Color = NeonCyan,
    glowElevation: Dp = 12.dp,
    surfaceColor: Color = TrueReferencePalette.CardTop
): Modifier = this
    .shadow(
        elevation = glowElevation.coerceAtLeast(6.dp),
        shape = shape,
        ambientColor = glowColor.copy(alpha = 0.28f),
        spotColor = RoyalViolet.copy(alpha = 0.30f)
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            colors = listOf(
                surfaceColor.copy(alpha = 0.96f),
                TrueReferencePalette.CardBottom.copy(alpha = 0.98f)
            )
        )
    )
    .drawBehind {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.14f),
                    RoyalViolet.copy(alpha = 0.07f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.86f, size.height * 0.14f),
                radius = size.maxDimension * 0.72f
            ),
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.01f),
                    Color(0xFF03050C).copy(alpha = 0.28f)
                )
            )
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.22f),
                    NeonCyan.copy(alpha = 0.24f),
                    Color.Transparent
                )
            ),
            start = Offset(14.dp.toPx(), 1.dp.toPx()),
            end = Offset((size.width - 14.dp.toPx()).coerceAtLeast(14.dp.toPx()), 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }
    .border(
        width = borderWidth,
        brush = borderBrush,
        shape = shape
    )

/**
 * Gentle press animation (0.96f scale) for glass cards and interactive tiles.
 */
fun Modifier.glassPressScale(interactionSource: InteractionSource): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glassPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Gentle, calm press feedback for VIP & action buttons (subtle scale + slight alpha shift, no flash).
 */
fun Modifier.vipButtonPress(interactionSource: InteractionSource): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "vipButtonScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "vipButtonAlpha"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

val VipChampagneGradientBrush = Brush.verticalGradient(
    colors = listOf(VipGlassObsidianTop, VipChampagneMid, VipGlassObsidianBottom)
)

val VipMetallicGoldBorderBrush = Brush.horizontalGradient(
    colors = listOf(VipMetallicGoldLight, VipMetallicGoldDark, VipMetallicGoldLight)
)

val ActionIndigoGlassBrush = Brush.linearGradient(
    colors = listOf(ActionIndigoStart, ActionSlateEnd)
)

val ActionIndigoGlassPressedBrush = Brush.linearGradient(
    colors = listOf(ActionIndigoPressedStart, ActionSlatePressedEnd)
)

/**
 * VIP Primary / Upgrade / Pay Button:
 * Dark obsidian-bronze glass fill (#231B16 -> #161321) with crisp 1.4dp metallic gold gradient border
 * (#F6D365 -> #C58B2A) and warm champagne-gold text/icons (#FFE082) — zero bright solid yellow blocks.
 */
@Composable
fun VipSatinPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    unlockedState: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = VipChampagneGoldText
    val bgBrush = if (unlockedState || !enabled) {
        Brush.verticalGradient(listOf(VipUnlockedSurfaceTop, VipUnlockedSurfaceBottom))
    } else {
        VipChampagneGradientBrush
    }
    val borderBrush = if (unlockedState || !enabled) {
        Brush.horizontalGradient(listOf(VipMetallicGoldDark.copy(alpha = 0.72f), ActionLavenderBorder))
    } else {
        VipMetallicGoldBorderBrush
    }

    Row(
        modifier = modifier
            .vipButtonPress(interactionSource)
            .shadow(
                elevation = if (unlockedState || !enabled) 6.dp else 10.dp,
                shape = shape,
                ambientColor = VipMetallicGoldDark.copy(alpha = 0.35f),
                spotColor = VipMetallicGoldLight.copy(alpha = 0.32f)
            )
            .clip(shape)
            .background(bgBrush)
            .drawBehind {
                val sheenAlpha = if (unlockedState || !enabled) 0.14f else 0.28f
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            VipMetallicGoldLight.copy(alpha = sheenAlpha),
                            VipMetallicGoldLight.copy(alpha = sheenAlpha),
                            Color.Transparent
                        )
                    ),
                    start = Offset(10.dp.toPx(), 1.dp.toPx()),
                    end = Offset((size.width - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(1.4.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Standard Action / Setup / Secondary Button:
 * Smooth dark royal-indigo & slate glass surface (#161E38 -> #1D2747) with delicate 1dp lavender-cyan border
 * (rgba(148, 163, 255, 0.28)) and clean soft-white text (#EEF2FF).
 */
@Composable
fun RoyalIndigoActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(13.dp),
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borderCol = when {
        emphasized || isPressed -> ActionLavenderBorderActive
        else -> ActionLavenderBorder
    }
    val contentCol = when {
        !enabled -> PillIceBlueText.copy(alpha = 0.65f)
        emphasized -> PillIceBlueText
        else -> ActionTextSoftWhite
    }

    Row(
        modifier = modifier
            .vipButtonPress(interactionSource)
            .clip(shape)
            .background(if (isPressed) ActionIndigoGlassPressedBrush else ActionIndigoGlassBrush)
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(10.dp.toPx(), 1.dp.toPx()),
                    end = Offset((size.width - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(1.dp, borderCol, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentCol) {
            content()
        }
    }
}

@Composable
fun ProRgbKeyboardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProRgbDarkVipColorScheme,
        typography = ProRgbTypography,
        shapes = ProRgbShapes,
        content = content
    )
}
