package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ItemClaimState
import com.example.data.SectionCategory
import com.example.data.SpecialKeyManager
import com.example.data.StartupStatus
import java.util.concurrent.TimeUnit
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipSatinPrimaryButton
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.midnightNavyIndigoWallpaper

@Composable
fun ForcedNewAppIcon(
    logoResId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Image(
        painter = painterResource(id = logoResId),
        contentDescription = "Zara Keyboard Icon",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .testTag("forced_new_app_icon")
    )
}

@Composable
fun AppBrandLogoIcon(
    logoResId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    ForcedNewAppIcon(
        logoResId = logoResId,
        modifier = modifier,
        size = size
    )
}


fun isWithinInitialThreeDayTrial(context: Context, now: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE)
    val firstOpen = prefs.getLong("kb_m3_first_open", 0L)
    if (firstOpen <= 0L) return true
    return now < (firstOpen + TimeUnit.DAYS.toMillis(3L))
}

@Composable
fun ThreeDayFreeTrialBanner(
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color(0xFF082F49), RoundedCornerShape(12.dp))
            .border(1.dp, androidx.compose.ui.graphics.Color(0xFF38BDF8), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("three_day_free_trial_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "3-DAY FREE TRIAL ACTIVE",
                color = androidx.compose.ui.graphics.Color(0xFF7DD3FC),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Free trial touch response & banner enabled for first 3 days",
                color = androidx.compose.ui.graphics.Color(0xFFE0F2FE),
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "3d FREE",
            color = androidx.compose.ui.graphics.Color(0xFF4ADE80),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ZaraFreeBanner(
    isAdFreeActive: Boolean,
    onOpenSpecialKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "zara_free_banner_sheen")
    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_progress"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val bannerShape = RoundedCornerShape(18.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF38BDF8).copy(alpha = glowPulse),
            Color(0xFF1D4ED8).copy(alpha = 0.92f),
            Color(0xFF0EA5E9).copy(alpha = glowPulse)
        )
    )
    val bgBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF05070E),
            Color(0xFF08142B),
            Color(0xFF03050A)
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = bannerShape,
                ambientColor = Color(0xFF0EA5E9).copy(alpha = 0.45f),
                spotColor = Color(0xFF2563EB).copy(alpha = 0.55f)
            )
            .clip(bannerShape)
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                val sheenX = size.width * sheenProgress
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF38BDF8).copy(alpha = 0.14f),
                        Color(0xFFE0F2FE).copy(alpha = 0.22f),
                        Color(0xFF38BDF8).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    start = Offset(sheenX - size.width * 0.28f, 0f),
                    end = Offset(sheenX + size.width * 0.28f, size.height)
                )
                drawRect(brush = sheenBrush)
            }
            .border(BorderStroke(1.3.dp, borderBrush), bannerShape)
            .clickable(onClick = onOpenSpecialKey)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("zara_free_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = SpecialKeyManager.FREE_BANNER_TITLE,
                    fontFamily = SpaceGroteskFamily,
                    color = Color(0xFFF8FAFC),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    maxLines = 2
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isAdFreeActive) {
                                listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))
                            } else {
                                listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                            }
                        )
                    )
                    .border(
                        1.dp,
                        if (isAdFreeActive) Color(0xFF7DD3FC) else Color(0xFF38BDF8).copy(alpha = 0.85f),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isAdFreeActive) Icons.Filled.Verified else Icons.Filled.Key,
                    contentDescription = if (isAdFreeActive) "Ad-Free Active" else "Special Key",
                    tint = Color(0xFFBAE6FD),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (isAdFreeActive) "Ad-Free ✓" else "Special Key",
                    fontFamily = PlusJakartaSansFamily,
                    color = Color(0xFFE0F2FE),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Text(
            text = if (isAdFreeActive) {
                "Special Access Activated! Your device now has ad-free access."
            } else {
                SpecialKeyManager.FREE_BANNER_SUBTITLE
            },
            fontFamily = PlusJakartaSansFamily,
            color = Color(0xFFCBD5E1),
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8))
                )
                Text(
                    text = SpecialKeyManager.FREE_BANNER_DEVELOPER,
                    fontFamily = PlusJakartaSansFamily,
                    color = Color(0xFF7DD3FC),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = if (isAdFreeActive) "Manage Access ›" else "Have a Special Key? ›",
                fontFamily = PlusJakartaSansFamily,
                color = Color(0xFF93C5FD),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun AdClaimableItemCard(
    title: String,
    subtitle: String,
    claimState: ItemClaimState,
    onWatchAdOrApply: () -> Unit,
    modifier: Modifier = Modifier,
    previewSlot: (@Composable () -> Unit)? = null
) {
    val cardBorder = when {
        claimState.isSelected -> BorderStroke(1.5.dp, NeonCyan)
        claimState.isUnlocked -> BorderStroke(1.dp, GlassBorder)
        else -> BorderStroke(1.dp, NeonAmber.copy(alpha = 0.72f))
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassCardSurface)
            .border(cardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (claimState.isUnlocked) GlassCardInner else NeonAmberContainer)
                    .border(
                        width = 1.dp,
                        color = if (claimState.isUnlocked) GlassBorder else NeonAmber.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = claimState.statusChipText,
                    fontFamily = PlusJakartaSansFamily,
                    color = if (claimState.isUnlocked) NeonCyan else NeonAmber,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (previewSlot != null) {
            previewSlot()
        }

        Text(
            text = subtitle,
            fontFamily = PlusJakartaSansFamily,
            color = TextSecondary,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!claimState.isUnlocked) {
            VipSatinPrimaryButton(
                onClick = onWatchAdOrApply,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_claim_ad_item")
            ) {
                Text(
                    text = claimState.actionButtonText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else {
            RoyalIndigoActionButton(
                onClick = onWatchAdOrApply,
                emphasized = claimState.isSelected,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_apply_claimed_item")
            ) {
                Text(
                    text = claimState.actionButtonText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun StartupSecurityGate(
    status: StartupStatus,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    when (status) {
        is StartupStatus.Ready -> content()
        is StartupStatus.Blocked -> {
            val isOfflineMsg = status.reason.contains("internet", ignoreCase = true)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .midnightNavyIndigoWallpaper()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .luminousGlassCard(
                            shape = RoundedCornerShape(24.dp),
                            borderBrush = if (isOfflineMsg) FlagshipGoldAmberBrush else FlagshipEmeraldCyanBrush,
                            borderWidth = 1.5.dp,
                            glowColor = NeonAmber,
                            glowElevation = 14.dp,
                            surfaceColor = GlassCardSurface
                        )
                        .padding(24.dp)
                        .testTag("startup_security_gate_blocked"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.14f))
                            .border(1.5.dp, NeonAmber, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isOfflineMsg) Icons.Filled.WifiOff else Icons.Filled.Lock,
                            contentDescription = "Startup Security Gate",
                            tint = NeonAmber,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = if (isOfflineMsg) "Internet Connection Required" else "Access Restricted",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = status.reason,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("startup_security_blocked_reason")
                    )

                    RoyalIndigoActionButton(
                        onClick = onRetry,
                        emphasized = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_startup_security_retry")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Retry",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

fun defaultItemClaimState(
    category: SectionCategory,
    isSelected: Boolean,
    isVip: Boolean = false
): ItemClaimState {
    val unlocked = !category.requiresAd || isVip
    return ItemClaimState(
        isUnlocked = unlocked,
        isSelected = isSelected,
        showLiveAnimation = unlocked,
        showPreviewBannerOnly = false,
        watchedAds = 0,
        requiredAds = if (category.requiresAd) category.defaultAdsRequired else 0,
        durationDays = if (category.requiresAd) category.defaultUnlockDays else 0,
        remainingMillis = if (unlocked) Long.MAX_VALUE else 0L,
        actionButtonText = when {
            isSelected -> "Active ✓"
            unlocked -> "Apply"
            else -> "Watch Ad 0/${category.defaultAdsRequired} (${category.defaultUnlockDays}d)"
        },
        statusChipText = when {
            isVip -> "VIP"
            !category.requiresAd -> "Free"
            else -> "0/${category.defaultAdsRequired} Ads • ${category.defaultUnlockDays}d"
        }
    )
}

