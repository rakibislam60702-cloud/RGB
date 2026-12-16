package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ImeStatus
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.DeepNeonLuxuryColors
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonActionPillButton
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGlassCardContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonSetupPermissionRowCard
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.rememberNeonBorderBrush

@Composable
internal fun ZaraIntroWelcomePage(
    onGetStarted: () -> Unit,
    onSkip: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "zara_intro_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_page_intro"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeonGlassCardContainer(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            borderWidth = 1.6.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(134.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        DeepNeonLuxuryColors.DeepCyan.copy(alpha = glowAlpha * 0.55f),
                                        DeepNeonLuxuryColors.DeepViolet.copy(alpha = glowAlpha * 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    ForcedNewAppIcon(
                        logoResId = R.drawable.zara_keyboard_logo,
                        size = 92.dp,
                        modifier = Modifier
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = NeonCyan,
                                spotColor = NeonViolet
                            )
                            .border(1.8.dp, rememberNeonBorderBrush(), RoundedCornerShape(22.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(RakibNeonThemeTokens.GlassChipBg)
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "RAKIB OFFICIAL • SMART EDITION",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                }

                Text(
                    text = "Welcome to Zara Keyboard",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OrbitronFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = FlagshipHeroTitleBrush
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "বাংলা, ইংরেজি ও বাংলিশ টাইপিং, RGB নিয়ন লাইটিং, কাস্টম ফটো ব্যাকগ্রাউন্ড এবং পালকের কবিতা প্যানেল—সব এক জায়গায়।",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Fast offline predictions, glowing RGB touch FX, voice typing & curated bilingual poetry crafted for effortless typing.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IntroHighlightPill(
                        label = "EN • বাংলা • বাংলিশ",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    IntroHighlightPill(
                        label = "RGB + Photos",
                        accent = NeonMagenta,
                        modifier = Modifier.weight(1f)
                    )
                    IntroHighlightPill(
                        label = "Poetry & Voice",
                        accent = NeonViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        NeonActionPillButton(
            text = "Get Started • শুরু করুন",
            isVipGold = false,
            showArrow = true,
            onClick = onGetStarted,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("guide_btn_get_started")
        )

        RoyalIndigoActionButton(
            onClick = onSkip,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("guide_btn_skip_intro")
        ) {
            Text(
                text = "Skip • এখন বাদ দিন",
                fontFamily = NotoSansBengaliFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ActionTextSoftWhite
            )
        }
    }
}

@Composable
private fun IntroHighlightPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GlassCardInner)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = NotoSansBengaliFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ZaraKeyboardSetupPage(
    imeStatus: ImeStatus,
    micGranted: Boolean,
    notifGranted: Boolean,
    isMicPermDenied: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onBack: () -> Unit,
    onNextFeatureGuide: () -> Unit
) {
    val step1Done = micGranted && notifGranted
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_page_setup"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeonGlassCardContainer(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            borderWidth = 1.5.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Keyboard Setup Guide",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OrbitronFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = FlagshipHeroTitleBrush
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "২টি সহজ ধাপে সিস্টেমে Zara Keyboard চালু ও সিলেক্ট করুন। চালু না হওয়া পর্যন্ত স্ট্যাটাস লাইভ আপডেট হবে।",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GuideStatusCircle(
                        icon = Icons.Filled.Keyboard,
                        label = "Step 1: On",
                        done = imeStatus.isEnabled
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.TouchApp,
                        label = "Step 2: Active",
                        done = imeStatus.isSelected
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.Mic,
                        label = "Voice Mic",
                        done = micGranted
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.NotificationsActive,
                        label = "Alerts",
                        done = notifGranted
                    )
                }
            }
        }

        // Illustrated Step 1: Enable Zara Keyboard
        IllustratedImeStepCard(
            stepBadge = "STEP 1 • ধাপ ১",
            title = "Enable Zara Keyboard",
            bengaliInstruction = "নিচের বাটনে ট্যাপ করে Android-এর Keyboard Settings খুলুন এবং 'Zara Keyboard' সুইচটি ON করুন।",
            actionLabel = if (imeStatus.isEnabled) "Enabled ✓" else "Open Settings",
            isCompleted = imeStatus.isEnabled,
            accentColor = NeonCyan,
            illustrationType = SetupIllustrationType.TOGGLE_SWITCH,
            testTag = "stepper_btn_enable_ime",
            onActionClick = onOpenImeSettings
        )

        // Illustrated Step 2: Select Zara Keyboard
        IllustratedImeStepCard(
            stepBadge = "STEP 2 • ধাপ ২",
            title = "Select Zara Keyboard",
            bengaliInstruction = "এবার ইনপুট তালিকা থেকে সক্রিয় কীবোর্ড হিসেবে 'Zara Keyboard' বেছে নিন।",
            actionLabel = if (imeStatus.isSelected) "Active ✓" else "Choose Keyboard",
            isCompleted = imeStatus.isSelected,
            accentColor = NeonViolet,
            illustrationType = SetupIllustrationType.INPUT_PICKER,
            testTag = "stepper_btn_select_ime",
            onActionClick = onShowImePicker
        )

        // Permissions Card (Mic + Notifications)
        NeonSetupPermissionRowCard(
            title = "Voice Mic & Notifications",
            subtitle = if (isMicPermDenied && !micGranted) {
                "Android সেটিংস থেকে Microphone বন্ধ আছে — Settings খুলে ভয়েস টাইপিং চালু করুন।"
            } else {
                "ভয়েস টাইপিং ও প্রয়োজনীয় নোটিফিকেশনের জন্য অনুমতি দিন।"
            },
            icon = if (step1Done) Icons.Filled.CheckCircle else Icons.Filled.Mic,
            actionLabel = when {
                step1Done -> "Granted ✓"
                !micGranted && isMicPermDenied -> "Settings"
                else -> "Allow"
            },
            isCompleted = step1Done,
            actionEnabled = !step1Done,
            actionTestTag = "stepper_btn_permissions",
            onActionClick = onRequestPermissions
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoyalIndigoActionButton(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guide_setup_back")
            ) {
                Text(
                    text = "← Back",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ActionTextSoftWhite
                )
            }
            NeonActionPillButton(
                text = "Feature Guide →",
                isVipGold = false,
                showArrow = false,
                onClick = onNextFeatureGuide,
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = 48.dp)
                    .testTag("guide_setup_next")
            )
        }
    }
}

private enum class SetupIllustrationType { TOGGLE_SWITCH, INPUT_PICKER }

@Composable
private fun IllustratedImeStepCard(
    stepBadge: String,
    title: String,
    bengaliInstruction: String,
    actionLabel: String,
    isCompleted: Boolean,
    accentColor: Color,
    illustrationType: SetupIllustrationType,
    testTag: String,
    onActionClick: () -> Unit
) {
    val activeAccent = if (isCompleted) NeonEmerald else accentColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RakibNeonThemeTokens.GlassCardTop)
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(
                    listOf(activeAccent.copy(alpha = 0.85f), NeonMagenta.copy(alpha = 0.45f))
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(activeAccent.copy(alpha = 0.14f))
                    .border(1.dp, activeAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stepBadge,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeAccent
                )
            }
            if (isCompleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = actionLabel,
                        tint = NeonEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Illustrated mini visual diagram
            MiniSetupDiagram(
                type = illustrationType,
                isCompleted = isCompleted,
                accentColor = activeAccent
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = bengaliInstruction,
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp,
                    color = TextSecondary
                )
            }
        }

        RoyalIndigoActionButton(
            onClick = onActionClick,
            emphasized = !isCompleted,
            enabled = !isCompleted,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.Settings,
                contentDescription = actionLabel,
                tint = if (isCompleted) NeonEmerald else NeonCyan,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionLabel,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCompleted) NeonEmerald else ActionTextSoftWhite
            )
        }
    }
}

@Composable
private fun MiniSetupDiagram(
    type: SetupIllustrationType,
    isCompleted: Boolean,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .size(width = 86.dp, height = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardInner)
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Zara",
            fontFamily = OrbitronFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        if (type == SetupIllustrationType.TOGGLE_SWITCH) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isCompleted) NeonEmerald.copy(alpha = 0.25f) else accentColor.copy(alpha = 0.2f))
                    .border(1.2.dp, accentColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 3.dp),
                contentAlignment = if (isCompleted) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RadioButtonChecked,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor.copy(alpha = 0.35f))
                )
            }
        }
        Text(
            text = if (isCompleted) "ON" else "TAP",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )
    }
}

@Composable
internal fun ZaraFeatureGuidePage(
    onOpenFeatureArea: ((ZaraFeatureAreaId) -> Unit)?,
    onBack: () -> Unit,
    onNextComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_page_features"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeonGlassCardContainer(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            borderWidth = 1.4.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Zara Keyboard Feature Guide",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OrbitronFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = FlagshipHeroTitleBrush
                    )
                )
                Text(
                    text = "নিচের ৮টি প্রধান ফিচার আপনার প্রতিদিনের টাইপিং অভিজ্ঞতাকে আরও স্মার্ট করে তুলবে।",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        ZaraFeatureGuideCatalog.items.forEach { item ->
            ZaraFeatureGuideCard(
                item = item,
                onExploreClick = onOpenFeatureArea?.let { handler -> { handler(item.area) } }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoyalIndigoActionButton(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guide_features_back")
            ) {
                Text(
                    text = "← Back",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ActionTextSoftWhite
                )
            }
            NeonActionPillButton(
                text = "Next • Finish Guide →",
                isVipGold = false,
                showArrow = false,
                onClick = onNextComplete,
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = 48.dp)
                    .testTag("guide_features_next")
            )
        }
    }
}

@Composable
private fun ZaraFeatureGuideCard(
    item: ZaraFeatureGuideItem,
    onExploreClick: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(RakibNeonThemeTokens.GlassCardTop)
            .border(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    listOf(item.accentColor.copy(alpha = 0.80f), NeonViolet.copy(alpha = 0.45f))
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .then(
                if (onExploreClick != null) {
                    Modifier.clickable(onClick = onExploreClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("guide_feature_card_${item.area.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(item.accentColor.copy(alpha = 0.16f))
                    .border(1.2.dp, item.accentColor.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.englishTitle,
                    tint = item.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.englishTitle} • ${item.bengaliTitle}",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.highlightChip,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = item.accentColor
                )
            }

            if (onExploreClick != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onExploreClick)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${item.englishTitle}",
                        tint = item.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Text(
            text = item.bengaliSummary,
            fontFamily = NotoSansBengaliFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = TextPrimary
        )
        Text(
            text = item.englishSummary,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.sp,
            lineHeight = 15.5.sp,
            color = TextSecondary
        )
    }
}

@Composable
internal fun ZaraGuideCompletionPage(
    imeStatus: ImeStatus,
    micGranted: Boolean,
    onStartUsingKeyboard: () -> Unit,
    onStartInteractiveTour: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_page_complete"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeonGlassCardContainer(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            borderWidth = 1.7.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(NeonEmerald.copy(alpha = 0.28f), GlassCardInner)
                            )
                        )
                        .border(1.8.dp, NeonEmerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Ready",
                        tint = NeonEmerald,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "You're ready to use Zara Keyboard!",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OrbitronFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = FlagshipHeroTitleBrush
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "অভিনন্দন! আপনি এখন বাংলা, ইংরেজি, বাংলিশ, RGB ইফেক্ট, ফটো ব্যাকগ্রাউন্ড ও পালকের কবিতা প্যানেলসহ Zara Keyboard ব্যবহারের জন্য সম্পূর্ণ প্রস্তুত।",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GuideStatusCircle(
                        icon = Icons.Filled.Keyboard,
                        label = "IME Enabled",
                        done = imeStatus.isEnabled
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.TouchApp,
                        label = "IME Active",
                        done = imeStatus.isSelected
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.Mic,
                        label = "Voice Mic",
                        done = micGranted
                    )
                }
            }
        }

        NeonActionPillButton(
            text = "Start Using Keyboard • শুরু করুন",
            isVipGold = true,
            showArrow = true,
            onClick = onStartUsingKeyboard,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("guide_btn_start_using")
        )

        RoyalIndigoActionButton(
            onClick = onStartInteractiveTour,
            emphasized = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("guide_btn_start_tour")
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Interactive Feature Tour",
                tint = NeonCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Start Interactive Feature Tour • লাইভ ট্যুর দেখুন",
                fontFamily = NotoSansBengaliFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = ActionTextSoftWhite
            )
        }

        RoyalIndigoActionButton(
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("guide_complete_back")
        ) {
            Text(
                text = "← Back to Feature Guide",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ActionTextSoftWhite
            )
        }
    }
}

@Composable
internal fun GuideStatusCircle(
    icon: ImageVector,
    label: String,
    done: Boolean
) {
    val accent = if (done) NeonEmerald else NeonCyan
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RakibNeonThemeTokens.GlassChipBg)
                .border(1.3.dp, accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (done) NeonEmerald else TextPrimary
        )
    }
}
