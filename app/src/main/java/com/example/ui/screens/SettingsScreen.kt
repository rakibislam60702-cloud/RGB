package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import com.example.permissions.MicrophonePermissionManager
import com.example.R
import com.example.auth.AuthAccountSummary
import com.example.auth.findActivity
import com.example.data.FirebaseAppRules
import com.example.data.RemoteControlConfig
import com.example.data.RewardAdUiState
import com.example.ui.components.ForcedNewAppIcon
import com.example.ui.components.BlueVerifiedBadge
import com.example.ui.components.KeyboardSoundSelectorWithVolume
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ItemClaimState
import com.example.data.LicenseUiState
import com.example.data.SectionCategory
import com.example.model.AppUiLanguage
import com.example.model.KeyboardSettings
import com.example.model.LocalAppStrings
import com.example.model.SwitchSoundProfile
import com.example.ui.components.defaultItemClaimState
import com.example.ui.theme.BrandObsidianPill
import com.example.ui.theme.FlagshipCyanIndigoBrush
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.FlagshipGoldCyanBrush
import com.example.ui.theme.FlagshipVioletPinkBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryCyanStroke
import com.example.ui.theme.LuxuryPinkStroke
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMagentaContainer
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.OnNeonMagenta
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.PillMutedGoldBg
import com.example.ui.theme.PillMutedGoldBorder
import com.example.ui.theme.PillMutedGoldText
import com.example.ui.theme.PillVioletBg
import com.example.ui.theme.PillVioletBorder
import com.example.ui.theme.PillVioletText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldAccent
import com.example.ui.theme.RoyalGoldPillBg
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.rememberNeonBorderBrush
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    appUiLanguage: AppUiLanguage,
    settings: KeyboardSettings,
    licenseState: LicenseUiState,
    onSelectAppUiLanguage: (AppUiLanguage) -> Unit,
    onSelectSwitchSound: (SwitchSoundProfile) -> Unit,
    onSoundVolumeChange: (Float) -> Unit = {},
    onAuditionSoundVolume: (Float) -> Unit = {},
    onMuteSoundOnDeleteChange: (Boolean) -> Unit = {},
    onHapticEnabledChange: (Boolean) -> Unit,
    onSmartSuggestionsChange: (Boolean) -> Unit,
    onPersonalLearningChange: (Boolean) -> Unit = {},
    onClearLearnedWords: () -> Unit = {},
    onShowKeyBordersChange: (Boolean) -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    onReplayFeatureGuide: () -> Unit,
    onOpenFullGuide: () -> Unit = {},
    onOpenUnlockScreen: () -> Unit,
    accountSummary: AuthAccountSummary? = null,
    isSigningInGoogle: Boolean = false,
    googleSignInError: String? = null,
    remoteControlConfig: RemoteControlConfig = RemoteControlConfig(),
    appRules: FirebaseAppRules = FirebaseAppRules(),
    rewardAdUiState: RewardAdUiState = RewardAdUiState(),
    isCloudSyncing: Boolean = false,
    cloudSyncMessage: String? = null,
    cloudSyncError: String? = null,
    onSignInWithGoogle: () -> Unit = {},
    onSyncCloudNow: () -> Unit = {},
    onWatchRewardedAd: (Activity?) -> Unit = {},
    onSignOut: () -> Unit = {},
    isEffectiveVip: Boolean = false,
    claimRefreshTick: Int = 0,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked -> onUnlocked() },
    onPreloadRewardedAd: () -> Unit = {},
    micPermissionState: MicrophonePermissionManager.MicPermissionState = MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT,
    onRequestMicPermission: () -> Unit = {},
    onOpenAppSettingsForMic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val bodyFont = if (appUiLanguage == AppUiLanguage.BENGALI) NotoSansBengaliFamily else FontFamily.Default
    var copiedDeviceId by remember { mutableStateOf(false) }
    var learnedWordsCleared by remember { mutableStateOf(false) }
    val resolvedVip = isEffectiveVip || licenseState.isAllUnlocked || licenseState.isPaidOrAdminVip

    LaunchedEffect(resolvedVip) {
        if (!resolvedVip) {
            onPreloadRewardedAd()
        }
    }

    LaunchedEffect(copiedDeviceId) {
        if (copiedDeviceId) {
            delay(2_000L)
            copiedDeviceId = false
        }
    }

    LaunchedEffect(learnedWordsCleared) {
        if (learnedWordsCleared) {
            delay(2_500L)
            learnedWordsCleared = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ForcedNewAppIcon(
                    logoResId = R.drawable.zara_keyboard_logo,
                    size = 40.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.settingsTitle,
                        fontFamily = if (appUiLanguage == AppUiLanguage.ENGLISH) OrbitronFamily else bodyFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.headlineMedium.copy(brush = FlagshipHeroTitleBrush)
                    )
                    Text(
                        text = strings.settingsSubtitle,
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            // Quick Gboard-style Theme Customizer & Key Borders Card
            SettingsCard(
                icon = Icons.Filled.Palette,
                iconTint = NeonCyan,
                title = "Theme & Key Borders",
                bodyFont = bodyFont
            ) {
                ToggleSettingRow(
                    title = "Key borders",
                    subtitle = "Show crisp key outlines around letters & modifiers (Gboard style)",
                    checked = settings.showKeyBorders,
                    onCheckedChange = onShowKeyBordersChange,
                    testTag = "settings_switch_key_borders"
                )
                RoyalIndigoActionButton(
                    onClick = onOpenThemeCustomizer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_btn_theme_customizer")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "🎨 Open Theme Customizer (ব্যানার · টাইপিং · প্যাকেজ)",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 1. App Display Language (বাংলা / English / हिन्दी)
            SettingsCard(
                icon = Icons.Filled.Language,
                iconTint = NeonViolet,
                title = strings.settingsSectionLanguage,
                bodyFont = bodyFont
            ) {
                Text(
                    text = strings.settingsLanguageHint,
                    fontFamily = bodyFont,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppUiLanguage.entries.forEach { lang ->
                        val selected = lang == appUiLanguage
                        val pillFont = if (lang == AppUiLanguage.BENGALI) NotoSansBengaliFamily else FontFamily.Default
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) NeonCyanContainer else GlassCardInner)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) NeonCyan else GlassBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectAppUiLanguage(lang) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("settings_lang_${lang.code}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                fontFamily = pillFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) NeonCyan else TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 2. Keypress Sound (Soft Modern / Silent) & Key Vibration
            SettingsCard(
                icon = if (settings.switchSound == SwitchSoundProfile.SILENT) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                iconTint = LuxuryCyanStroke,
                title = strings.settingsSectionSoundHaptics,
                bodyFont = bodyFont
            ) {
                Text(
                    text = strings.settingsKeypressSoundLabel,
                    fontFamily = bodyFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )

                val isSilent = settings.switchSound == SwitchSoundProfile.SILENT
                Text(
                    text = if (isSilent) {
                        if (resolvedVip) {
                            "Sound OFF (default) · Select a sound profile below to enable"
                        } else {
                            "Sound OFF by default · Watch a rewarded ad to unlock typing sound"
                        }
                    } else {
                        "Active FX: ${settings.switchSound.displayName} · Volume ${settings.soundVolumePercent.toInt()}%"
                    },
                    fontFamily = bodyFont,
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
                KeyboardSoundSelectorWithVolume(
                    settings = settings,
                    onSelectProfile = onSelectSwitchSound,
                    onVolumeChange = onSoundVolumeChange,
                    onPreviewVolume = onAuditionSoundVolume,
                    onMuteOnDeleteChange = onMuteSoundOnDeleteChange,
                    showProfileList = true,
                    isEffectiveVip = resolvedVip,
                    claimRefreshTick = claimRefreshTick,
                    onGetItemClaimState = onGetItemClaimState,
                    onClaimAndApply = onClaimAndApply,
                    showAdControls = true,
                    allProfilesFree = false,
                    onLockedProfileClick = null
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardInner)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onHapticEnabledChange(!settings.hapticEnabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Vibration,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsKeyVibrationLabel,
                            fontFamily = bodyFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.settingsKeyVibrationDesc,
                            fontFamily = bodyFont,
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = settings.hapticEnabled,
                        onCheckedChange = onHapticEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = GlassCardSurface,
                            uncheckedBorderColor = GlassBorderStrong
                        ),
                        modifier = Modifier.testTag("settings_toggle_haptic")
                    )
                }
            }

            // 2b. Microphone Permission Management
            val micGranted = micPermissionState == MicrophonePermissionManager.MicPermissionState.GRANTED
            val micPermanentlyDenied = micPermissionState == MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
            val micStatusLabel = when (micPermissionState) {
                MicrophonePermissionManager.MicPermissionState.GRANTED -> "Allowed"
                MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED -> "Permanently Denied / Open Phone Settings"
                MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME,
                MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT -> "Not Allowed"
            }
            val micStatusColor = when {
                micGranted -> NeonEmerald
                micPermanentlyDenied -> NeonAmber
                else -> NeonCyan
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_mic_permission_card")
            ) {
            SettingsCard(
                icon = if (micGranted) Icons.Filled.Mic else Icons.Filled.MicOff,
                iconTint = micStatusColor,
                title = "Microphone Permission",
                bodyFont = bodyFont
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassCardInner)
                        .border(1.dp, micStatusColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Status",
                        fontFamily = bodyFont,
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = micStatusLabel,
                        fontFamily = bodyFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = micStatusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("settings_mic_permission_status")
                    )
                }
                Text(
                    text = when (micPermissionState) {
                        MicrophonePermissionManager.MicPermissionState.GRANTED ->
                            "Voice Typing can use your microphone only while active. It stops immediately when you stop."
                        MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                            "Microphone access is blocked in Android settings. Open Phone Settings and allow Microphone to use Voice Typing. Normal typing still works."
                        MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME ->
                            "Previous one-time microphone permission expired or was revoked. Tap Allow to enable Voice Typing again."
                        MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT ->
                            "Allow Microphone permission to use Voice Typing. Used only during active Voice Typing — no Files & Media permissions required."
                    },
                    fontFamily = bodyFont,
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
                if (micPermanentlyDenied) {
                    Button(
                        onClick = onOpenAppSettingsForMic,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_mic_open_settings_btn")
                    ) {
                        Text(
                            text = "Open Phone Settings",
                            fontFamily = bodyFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else if (!micGranted) {
                    Button(
                        onClick = onRequestMicPermission,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = OnNeonCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_mic_allow_btn")
                    ) {
                        Text(
                            text = "Allow",
                            fontFamily = bodyFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            }

            // 3. Smart Auto-Suggestions & Auto-Learn
            SettingsCard(
                icon = Icons.Filled.AutoAwesome,
                iconTint = NeonMagenta,
                title = strings.settingsSectionSmartTyping,
                bodyFont = bodyFont
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardInner)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onSmartSuggestionsChange(!settings.smartSuggestionsEnabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsSmartSuggestionsLabel,
                            fontFamily = bodyFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.settingsSmartSuggestionsDesc,
                            fontFamily = bodyFont,
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = settings.smartSuggestionsEnabled,
                        onCheckedChange = onSmartSuggestionsChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = GlassCardSurface,
                            uncheckedBorderColor = GlassBorderStrong
                        ),
                        modifier = Modifier.testTag("settings_toggle_smart_suggestions")
                    )
                }

                ToggleSettingRow(
                    title = "Personal Word Learning",
                    subtitle = "Learn your frequent phrases offline on-device (never in passwords/OTPs)",
                    checked = settings.personalLearningEnabled,
                    onCheckedChange = onPersonalLearningChange,
                    testTag = "settings_toggle_personal_learning"
                )

                OutlinedButton(
                    onClick = {
                        onClearLearnedWords()
                        learnedWordsCleared = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_btn_clear_learned_words")
                ) {
                    Text(
                        text = if (learnedWordsCleared) {
                            "Learned Words Cleared ✓"
                        } else {
                            "Clear Learned Words"
                        },
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (learnedWordsCleared) NeonEmerald else TextPrimary
                    )
                }
            }

            // 4. Intro, Feature Guide & Interactive Tour
            SettingsCard(
                icon = Icons.Filled.HelpOutline,
                iconTint = NeonEmerald,
                title = strings.settingsSectionGuide,
                bodyFont = bodyFont
            ) {
                Text(
                    text = strings.settingsReplayGuideDesc,
                    fontFamily = bodyFont,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                RoyalIndigoActionButton(
                    onClick = onOpenFullGuide,
                    emphasized = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("settings_btn_open_intro_feature_guide")
                ) {
                    Text(
                        text = if (appUiLanguage == AppUiLanguage.BENGALI) {
                            "✨ Zara Keyboard ইন্ট্রো ও ফিচার গাইড"
                        } else {
                            "✨ Open Intro & Feature Guide"
                        },
                        fontFamily = bodyFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RoyalIndigoActionButton(
                    onClick = onReplayFeatureGuide,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("settings_btn_replay_feature_guide")
                ) {
                    Text(
                        text = strings.settingsReplayGuideBtn,
                        fontFamily = bodyFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 5. License Status & True Hardware Device ID (RK-XXXXXXXX)
            val isVipOrAllFree = resolvedVip
            SettingsCard(
                icon = if (isVipOrAllFree) Icons.Filled.Verified else Icons.Filled.Timer,
                iconTint = if (isVipOrAllFree) RoyalGold else NeonCyan,
                title = strings.settingsSectionVip,
                bodyFont = bodyFont
            ) {
                val statusBg = if (isVipOrAllFree) PillMutedGoldBg else PillIceBlueBg
                val statusBorder = if (isVipOrAllFree) PillMutedGoldBorder else PillIceBlueBorder
                val statusTextColor = if (isVipOrAllFree) PillMutedGoldText else PillIceBlueText
                val statusLabel = if (isVipOrAllFree) {
                    if (licenseState.isPaidOrAdminVip) licenseState.formattedVipPillText else "👑 VIP Verified"
                } else {
                    "All Settings Free • Standard Mode"
                }

                // Status badge pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusBg)
                        .border(1.dp, statusBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isVipOrAllFree) {
                        BlueVerifiedBadge(
                            size = 17.dp,
                            contentDescription = "VIP Verified"
                        )
                    }
                    Text(
                        text = statusLabel,
                        fontFamily = FontFamily.Default,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusTextColor
                    )
                }

                // Device ID row with 1-tap copy
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassCardInner)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsDeviceIdLabel,
                            fontFamily = bodyFont,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = licenseState.deviceId,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = TextPrimary
                        )
                    }

                    RoyalIndigoActionButton(
                        onClick = {
                            if (com.example.data.FinalKeyboardAndAdsFix.safeCopyText(
                                    context,
                                    "Zara Keyboard Device ID",
                                    licenseState.deviceId
                                )
                            ) {
                                copiedDeviceId = true
                            }
                        },
                        emphasized = copiedDeviceId,
                        shape = RoundedCornerShape(10.dp),
                        horizontalPadding = 12.dp,
                        verticalPadding = 8.dp,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("settings_btn_copy_device_id")
                    ) {
                        Icon(
                            imageVector = if (copiedDeviceId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = strings.settingsCopyIdBtn,
                            tint = if (copiedDeviceId) com.example.ui.theme.PillIceBlueText else com.example.ui.theme.ActionTextSoftWhite,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (copiedDeviceId) strings.settingsCopiedIdLabel else strings.settingsCopyIdBtn,
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (copiedDeviceId) com.example.ui.theme.PillIceBlueText else com.example.ui.theme.ActionTextSoftWhite
                        )
                    }
                }

                Text(
                    text = strings.settingsAutoRestoreNote,
                    fontFamily = bodyFont,
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
            }

            SettingsCard(
                icon = Icons.Filled.AccountCircle,
                iconTint = NeonCyan,
                title = "Google Account & Cloud Sync",
                bodyFont = bodyFont
            ) {
                    if (accountSummary != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassCardInner)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = accountSummary.displayName,
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (accountSummary.email.isNotBlank()) {
                                    Text(
                                        text = accountSummary.email,
                                        fontFamily = bodyFont,
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val feedbackMsg = cloudSyncError ?: cloudSyncMessage
                        if (!feedbackMsg.isNullOrBlank()) {
                            val isError = cloudSyncError != null
                            Text(
                                text = feedbackMsg,
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                color = if (isError) NeonAmber else NeonEmerald
                            )
                        }

                        RoyalIndigoActionButton(
                            onClick = onSyncCloudNow,
                            enabled = !isCloudSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_btn_cloud_sync")
                        ) {
                            if (isCloudSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCloudSyncing) "Syncing Cloud Settings..." else "Sync Keyboard Settings Now",
                                fontFamily = bodyFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = "Optional: Connect your Google account to back up keyboard settings across devices.",
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )

                        if (!googleSignInError.isNullOrBlank()) {
                            Text(
                                text = googleSignInError,
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                color = NeonAmber
                            )
                        }

                        RoyalIndigoActionButton(
                            onClick = onSignInWithGoogle,
                            enabled = !isSigningInGoogle,
                            emphasized = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_btn_google_sign_in")
                        ) {
                            if (isSigningInGoogle) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSigningInGoogle) "Signing in..." else "Continue with Google",
                                fontFamily = bodyFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (accountSummary != null) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_btn_sign_out")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign Out",
                                fontFamily = bodyFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    bodyFont: FontFamily,
    content: @Composable () -> Unit
) {
    val badgeAccent = if (iconTint == Color.White) NeonCyan else iconTint
    val isVipCard = badgeAccent == RoyalGold || badgeAccent == NeonAmber
    val borderBrush = rememberNeonBorderBrush(
        isVipGold = isVipCard,
        minAlpha = 0.62f,
        maxAlpha = 0.96f,
        durationMillis = 2100
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .luminousGlassCard(
                shape = RoundedCornerShape(20.dp),
                borderBrush = borderBrush,
                borderWidth = 1.5.dp,
                glowColor = badgeAccent,
                glowElevation = 12.dp,
                surfaceColor = RakibNeonThemeTokens.GlassCardTop
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = badgeAccent.copy(alpha = 0.45f),
                        spotColor = badgeAccent.copy(alpha = 0.45f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                badgeAccent.copy(alpha = 0.28f),
                                RakibNeonThemeTokens.GlassChipBg
                            )
                        )
                    )
                    .border(1.3.dp, borderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = badgeAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                fontFamily = bodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        content()
    }
}
