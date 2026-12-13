package com.example.ui.components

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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.example.ui.theme.ExactReferenceNeonPalette
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.rememberNeonBorderBrush

object NeonGlassPalette {
    val ObsidianBg = ExactReferenceNeonPalette.DeepObsidianBg
    val GlassSurfaceTop = ExactReferenceNeonPalette.GlassCardFillTop
    val GlassSurfaceBottom = ExactReferenceNeonPalette.GlassCardFillBottom
    val NeonCyan = ExactReferenceNeonPalette.NeonCyan
    val ElectricBlue = ExactReferenceNeonPalette.ElectricBlue
    val NeonViolet = ExactReferenceNeonPalette.NeonViolet
    val NeonPink = ExactReferenceNeonPalette.NeonPink
    val VipGold = ExactReferenceNeonPalette.MetallicGoldLight
    val VipBronze = ExactReferenceNeonPalette.MetallicGoldDark
    val VipText = ExactReferenceNeonPalette.ChampagneGoldText
    val TextPrimary = ExactReferenceNeonPalette.PureWhiteText
    val TextSecondary = ExactReferenceNeonPalette.SoftBlueGrayText
}

@Composable
fun RakibNeonPermissionDialog(
    title: String = "Microphone Permission",
    description: String = "Please allow microphone permission to use voice input feature.",
    icon: ImageVector = Icons.Rounded.Mic,
    isVipAccent: Boolean = false,
    primaryButtonText: String = "Allow",
    secondaryButtonText: String = "Not Now",
    primaryTestTag: String = "neon_dialog_primary_btn",
    secondaryTestTag: String = "neon_dialog_secondary_btn",
    dismissTestTag: String = "neon_dialog_close_btn",
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            RakibNeonPermissionDialogCard(
                title = title,
                description = description,
                icon = icon,
                isVipAccent = isVipAccent,
                primaryButtonText = primaryButtonText,
                secondaryButtonText = secondaryButtonText,
                primaryTestTag = primaryTestTag,
                secondaryTestTag = secondaryTestTag,
                dismissTestTag = dismissTestTag,
                onPrimaryClick = onPrimaryClick,
                onSecondaryClick = onSecondaryClick,
                onDismiss = onDismiss,
                modifier = Modifier.widthIn(max = 420.dp)
            )
        }
    }
}

@Composable
fun RakibNeonPermissionDialogCard(
    title: String = "Microphone Permission",
    description: String = "Please allow microphone permission to use voice input feature.",
    icon: ImageVector = Icons.Rounded.Mic,
    isVipAccent: Boolean = false,
    primaryButtonText: String = "Allow",
    secondaryButtonText: String = "Not Now",
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    primaryTestTag: String = "neon_dialog_primary_btn",
    secondaryTestTag: String = "neon_dialog_secondary_btn",
    dismissTestTag: String = "neon_dialog_close_btn"
) {
    val outerGradient = rememberNeonBorderBrush(
        isVipGold = isVipAccent,
        minAlpha = 0.60f,
        maxAlpha = 1.0f,
        durationMillis = 1800
    )

    val cardShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = cardShape,
                ambientColor = if (isVipAccent) NeonGlassPalette.VipGold else NeonGlassPalette.NeonCyan,
                spotColor = if (isVipAccent) NeonGlassPalette.NeonPink else NeonGlassPalette.ElectricBlue
            )
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonGlassPalette.GlassSurfaceTop.copy(alpha = 0.96f),
                        NeonGlassPalette.GlassSurfaceBottom.copy(alpha = 0.98f)
                    )
                )
            )
            .drawBehind {
                // Subtle diagonal glass refraction sheen matching reference dialog aesthetic
                val sheenPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.56f, 0f)
                    lineTo(size.width * 0.14f, size.height * 0.62f)
                    lineTo(0f, size.height * 0.44f)
                    close()
                }
                drawPath(
                    path = sheenPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.06f),
                            NeonGlassPalette.ElectricBlue.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                )
            }
            .border(
                width = 1.6.dp,
                brush = outerGradient,
                shape = cardShape
            )
            .padding(20.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .testTag(dismissTestTag),
            contentAlignment = Alignment.TopEnd
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = NeonGlassPalette.TextSecondary,
                modifier = Modifier
                    .padding(2.dp)
                    .size(22.dp)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = if (isVipAccent) {
                                listOf(
                                    NeonGlassPalette.VipGold.copy(alpha = 0.35f),
                                    NeonGlassPalette.NeonViolet.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    NeonGlassPalette.NeonCyan.copy(alpha = 0.32f),
                                    NeonGlassPalette.NeonViolet.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            }
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = outerGradient,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVipAccent) Icons.Rounded.WorkspacePremium else icon,
                    contentDescription = title,
                    tint = if (isVipAccent) NeonGlassPalette.VipGold else NeonGlassPalette.TextPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                color = NeonGlassPalette.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                color = NeonGlassPalette.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGlassActionButton(
                    text = secondaryButtonText,
                    isPrimary = false,
                    isVipAccent = isVipAccent,
                    onClick = onSecondaryClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(secondaryTestTag)
                )

                NeonGlassActionButton(
                    text = primaryButtonText,
                    isPrimary = true,
                    isVipAccent = isVipAccent,
                    onClick = onPrimaryClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(primaryTestTag)
                )
            }
        }
    }
}

@Composable
fun NeonGlassModalCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isVipAccent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val outerGradient = rememberNeonBorderBrush(
        isVipGold = isVipAccent,
        minAlpha = 0.60f,
        maxAlpha = 0.95f,
        durationMillis = 1900
    )
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = cardShape,
                ambientColor = if (isVipAccent) NeonGlassPalette.VipGold else NeonGlassPalette.NeonCyan,
                spotColor = NeonGlassPalette.NeonViolet
            )
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonGlassPalette.GlassSurfaceTop.copy(alpha = 0.97f),
                        NeonGlassPalette.GlassSurfaceBottom.copy(alpha = 0.99f)
                    )
                )
            )
            .border(width = 1.6.dp, brush = outerGradient, shape = cardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    NeonGlassPalette.NeonViolet.copy(alpha = 0.35f),
                                    NeonGlassPalette.NeonCyan.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(1.2.dp, outerGradient, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isVipAccent) NeonGlassPalette.VipGold else NeonGlassPalette.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = NeonGlassPalette.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = NeonGlassPalette.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = NeonGlassPalette.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        content()
    }
}

@Composable
fun NeonGlassActionButton(
    text: String,
    isPrimary: Boolean,
    isVipAccent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "button_press_scale"
    )

    val buttonShape = RoundedCornerShape(14.dp)

    val bgBrush = when {
        isPrimary && isVipAccent -> Brush.verticalGradient(
            colors = listOf(
                ExactReferenceNeonPalette.VipGlassTop,
                ExactReferenceNeonPalette.VipGlassBottom
            )
        )
        isPrimary -> Brush.linearGradient(
            colors = listOf(
                ExactReferenceNeonPalette.ActionViolet,
                ExactReferenceNeonPalette.ActionBlue,
                ExactReferenceNeonPalette.ActionCyan
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                ExactReferenceNeonPalette.SecondaryCardTop,
                ExactReferenceNeonPalette.SecondaryCardBottom
            )
        )
    }

    val borderStroke = when {
        isPrimary && isVipAccent -> BorderStroke(
            1.4.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    ExactReferenceNeonPalette.MetallicGoldLight,
                    ExactReferenceNeonPalette.MetallicGoldDark,
                    ExactReferenceNeonPalette.MetallicGoldLight
                )
            )
        )
        isPrimary -> BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
        else -> BorderStroke(
            1.2.dp,
            Brush.horizontalGradient(
                colors = listOf(NeonGlassPalette.NeonViolet, NeonGlassPalette.NeonCyan.copy(alpha = 0.75f))
            )
        )
    }

    val contentColor = if (isPrimary && isVipAccent) {
        ExactReferenceNeonPalette.ChampagneGoldText
    } else {
        ExactReferenceNeonPalette.PureWhiteText
    }

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (isPrimary) 12.dp else 4.dp,
                shape = buttonShape,
                ambientColor = if (isPrimary && isVipAccent) NeonGlassPalette.VipBronze else if (isPrimary) NeonGlassPalette.NeonCyan else NeonGlassPalette.NeonViolet,
                spotColor = if (isPrimary && isVipAccent) NeonGlassPalette.VipGold else if (isPrimary) NeonGlassPalette.NeonViolet else NeonGlassPalette.NeonViolet
            )
            .clip(buttonShape)
            .background(brush = bgBrush)
            .border(border = borderStroke, shape = buttonShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isPrimary && isVipAccent) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
