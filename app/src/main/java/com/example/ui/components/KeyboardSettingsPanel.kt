package com.example.ui.components

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.auth.findActivity
import com.example.emoji.EmojiUsageState
import com.example.permissions.KeyboardPermissionHelper
import com.example.permissions.MicrophonePermissionManager
import com.example.engine.OnlineVoiceTypingController
import com.example.model.EmojiSkinTone
import com.example.model.ImeStatus
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.LanguageCatalog
import com.example.model.LanguagePackUiState
import com.example.model.RgbEffect
import com.example.model.SwitchSoundProfile

private val PanelDeepBg = Color(0xFF050814)
private val CardDarkBg = Color(0xFF0B1226)
private val NeonCyan = Color(0xFF00DFFF)
private val NeonCyanBright = Color(0xFF66F5FF)
private val CardBorderDark = Color(0xFF1A2D50)
private val TextWhite = Color(0xFFF1F5FF)
private val TextSoft = Color(0xFF9FB0CE)
private val DangerRose = Color(0xFFFB7185)

@Composable
fun KeyboardSettingsPanel(
    settings: KeyboardSettings,
    imeStatus: ImeStatus,
    languagePacks: List<LanguagePackUiState>,
    emojiUsageState: EmojiUsageState,
    clipboardCount: Int,
    panelHeight: Dp,
    onClose: () -> Unit,
    onFeedback: (Boolean) -> Unit,
    onShowKeyBordersChange: (Boolean) -> Unit,
    onChassisAuraChange: (Boolean) -> Unit,
    onSelectEffect: (RgbEffect) -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    onSelectSwitchSound: (SwitchSoundProfile) -> Unit,
    onSoundVolumeChange: (Float) -> Unit = {},
    onAuditionSoundVolume: (Float) -> Unit = {},
    onMuteSoundOnDeleteChange: (Boolean) -> Unit = {},
    onHapticEnabledChange: (Boolean) -> Unit,
    onHapticStrengthChange: (Float) -> Unit,
    onAutoCapitalizeChange: (Boolean) -> Unit,
    onDoubleSpacePeriodChange: (Boolean) -> Unit,
    onSmartSuggestionsChange: (Boolean) -> Unit,
    onPersonalLearningChange: (Boolean) -> Unit = {},
    onClearLearnedWords: () -> Unit = {},
    onShowNumberRowChange: (Boolean) -> Unit,
    onHeightPresetChange: (KeyboardHeightPreset) -> Unit,
    onSelectLanguageById: (String) -> Unit,
    onOpenLanguagesTab: () -> Unit,
    onSelectEmojiSkinTone: (EmojiSkinTone) -> Unit,
    onShowEmojiRecentsChange: (Boolean) -> Unit,
    onShowEmojiFrequentChange: (Boolean) -> Unit,
    onClearEmojiHistory: () -> Unit,
    onVoiceAutoPunctuationChange: (Boolean) -> Unit,
    onVoiceContinuousLockChange: (Boolean) -> Unit,
    onClearClipboard: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var micState by remember {
        mutableStateOf(MicrophonePermissionManager.evaluateState(context, context.findActivity()))
    }
    val micGranted = micState == MicrophonePermissionManager.MicPermissionState.GRANTED
    val micPermanentlyDenied = micState == MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
    var screenshotAccess by remember {
        mutableStateOf(KeyboardPermissionHelper.getScreenshotPermissionAccess(context))
    }
    var storagePermanentlyDenied by remember {
        mutableStateOf(KeyboardPermissionHelper.isStoragePermanentlyDenied(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micState = MicrophonePermissionManager.evaluateState(context, context.findActivity())
                screenshotAccess = KeyboardPermissionHelper.getScreenshotPermissionAccess(context)
                storagePermanentlyDenied = KeyboardPermissionHelper.isStoragePermanentlyDenied(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        context.findActivity()?.let { act ->
            MicrophonePermissionManager.onPermissionResult(act, granted)
        }
        micState = MicrophonePermissionManager.evaluateState(context, context.findActivity())
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        context.findActivity()?.let { act ->
            KeyboardPermissionHelper.recordStoragePermissionResult(act, results)
        }
        screenshotAccess = KeyboardPermissionHelper.getScreenshotPermissionAccess(context)
        storagePermanentlyDenied = KeyboardPermissionHelper.isStoragePermanentlyDenied(context)
    }
    var confirmResetOpen by remember { mutableStateOf(false) }
    var resetCompletedBadge by remember { mutableStateOf(false) }
    var clearedEmojiBadge by remember { mutableStateOf(false) }
    var clearedClipBadge by remember { mutableStateOf(false) }
    var clearedLearnedBadge by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    val boundedHeight = (panelHeight + 60.dp).coerceIn(260.dp, 360.dp)
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(boundedHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(PanelDeepBg)
            .border(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    listOf(NeonCyan.copy(alpha = 0.85f), Color(0xFF38BDF8).copy(alpha = 0.65f), NeonCyanBright.copy(alpha = 0.75f))
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("studio_kb_settings_panel")
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardDarkBg)
                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable {
                        onFeedback(true)
                        onClose()
                    }
                    .testTag("kb_settings_back"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_kb_settings_back),
                    tint = NeonCyanBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = stringResource(R.string.kb_settings_title),
                color = NeonCyanBright,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CardDarkBg)
                    .border(1.dp, CardBorderDark, CircleShape)
                    .clickable {
                        onFeedback(true)
                        onClose()
                    }
                    .testTag("kb_settings_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_kb_settings_close),
                    tint = TextSoft,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Scrollable 9-Section Settings Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Keyboard Theme
            SettingsSectionCard(
                title = "Keyboard Theme",
                icon = Icons.Outlined.Palette
            ) {
                SettingsToggleRow(
                    label = "Key Borders",
                    checked = settings.showKeyBorders,
                    onCheckedChange = {
                        onFeedback(true)
                        onShowKeyBordersChange(it)
                    },
                    testTag = "kb_set_key_borders"
                )
                SettingsToggleRow(
                    label = "Chassis Neon Aura",
                    checked = settings.chassisAura,
                    onCheckedChange = {
                        onFeedback(true)
                        onChassisAuraChange(it)
                    },
                    testTag = "kb_set_chassis_aura"
                )
                val quickEffects = remember {
                    listOf(
                        RgbEffect.NORMAL_DEFAULT to "Black",
                        RgbEffect.LIGHTNING_ARC to "Lightning",
                        RgbEffect.AURORA_FLOW to "Aurora",
                        RgbEffect.PLASMA_REACTOR to "Plasma"
                    )
                }
                SettingsChipStrip(
                    items = quickEffects,
                    selectedItem = settings.effect,
                    onSelect = { effect ->
                        onFeedback(true)
                        onSelectEffect(effect)
                    }
                )
                SettingsActionButton(
                    label = "Open Theme & RGB Studio →",
                    onClick = {
                        onFeedback(true)
                        onClose()
                        onOpenThemeCustomizer()
                    },
                    testTag = "kb_set_open_themes"
                )
            }

            // 2. Key Sound
            SettingsSectionCard(
                title = "Key Sound",
                icon = Icons.Outlined.VolumeUp
            ) {
                val isSoundOn = settings.switchSound != SwitchSoundProfile.SILENT
                SettingsToggleRow(
                    label = "Mechanical Key Sounds",
                    checked = isSoundOn,
                    onCheckedChange = { enabled ->
                        onSelectSwitchSound(
                            if (enabled) SwitchSoundProfile.COMPUTER_MECHANICAL else SwitchSoundProfile.SILENT
                        )
                    },
                    testTag = "kb_set_sound_toggle"
                )
                val soundProfiles = remember {
                    listOf(
                        SwitchSoundProfile.SILENT to "Mute / Off",
                        SwitchSoundProfile.COMPUTER_MECHANICAL to "Computer Mechanical",
                        SwitchSoundProfile.CLICKY_BLUE to "Gaming Blue Switch",
                        SwitchSoundProfile.HOLY_PANDA_THOCK to "Tactile Thock",
                        SwitchSoundProfile.CREAMY_PEBBLE_POP to "Soft Bubble"
                    )
                }
                SettingsChipStrip(
                    items = soundProfiles,
                    selectedItem = settings.switchSound,
                    onSelect = onSelectSwitchSound
                )
                SoundVolumeControlBlock(
                    volumePercent = settings.soundVolumePercent,
                    enabled = isSoundOn,
                    onVolumeChange = onSoundVolumeChange,
                    onPreviewVolume = onAuditionSoundVolume
                )
                SettingsToggleRow(
                    label = "Silent on Delete / Backspace",
                    checked = settings.muteSoundOnDelete,
                    onCheckedChange = onMuteSoundOnDeleteChange,
                    testTag = "kb_set_mute_delete_toggle"
                )
            }

            // 3. Vibration
            SettingsSectionCard(
                title = "Vibration",
                icon = Icons.Outlined.Vibration
            ) {
                SettingsToggleRow(
                    label = "Tactile Key Vibration",
                    checked = settings.hapticEnabled,
                    onCheckedChange = {
                        onHapticEnabledChange(it)
                    },
                    testTag = "kb_set_haptic_toggle"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Strength (${(settings.hapticStrength * 100).toInt()}%)",
                        color = if (settings.hapticEnabled) TextSoft else TextSoft.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(0.45f)
                    )
                    Slider(
                        value = settings.hapticStrength,
                        onValueChange = onHapticStrengthChange,
                        enabled = settings.hapticEnabled,
                        valueRange = 0.15f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyanBright,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = CardBorderDark
                        ),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(28.dp)
                    )
                }
            }

            // 4. Typing Preferences
            SettingsSectionCard(
                title = "Typing Preferences",
                icon = Icons.Outlined.Keyboard
            ) {
                SettingsToggleRow(
                    label = "Auto-Capitalize",
                    checked = settings.autoCapitalize,
                    onCheckedChange = {
                        onFeedback(true)
                        onAutoCapitalizeChange(it)
                    },
                    testTag = "kb_set_autocaps"
                )
                SettingsToggleRow(
                    label = "Double-Space Period",
                    checked = settings.doubleSpacePeriod,
                    onCheckedChange = {
                        onFeedback(true)
                        onDoubleSpacePeriodChange(it)
                    },
                    testTag = "kb_set_double_space"
                )
                SettingsToggleRow(
                    label = "Smart Suggestions",
                    checked = settings.smartSuggestionsEnabled,
                    onCheckedChange = {
                        onFeedback(true)
                        onSmartSuggestionsChange(it)
                    },
                    testTag = "kb_set_suggestions"
                )
                SettingsToggleRow(
                    label = "Personal Word Learning",
                    checked = settings.personalLearningEnabled,
                    onCheckedChange = {
                        onFeedback(true)
                        onPersonalLearningChange(it)
                    },
                    testTag = "kb_set_personal_learning"
                )
                SettingsToggleRow(
                    label = "Dedicated Number Row",
                    checked = settings.showNumberRow,
                    onCheckedChange = {
                        onFeedback(true)
                        onShowNumberRowChange(it)
                    },
                    testTag = "kb_set_number_row"
                )
                SettingsChipStrip(
                    items = KeyboardHeightPreset.entries.map { it to it.displayName },
                    selectedItem = settings.heightPreset,
                    onSelect = { preset ->
                        onFeedback(true)
                        onHeightPresetChange(preset)
                    }
                )
            }

            // 5. Language Preferences
            SettingsSectionCard(
                title = "Language Preferences",
                icon = Icons.Outlined.Translate
            ) {
                val enabledLangItems = remember(languagePacks, settings.enabledLanguageIds) {
                    settings.enabledLanguageIds.map { id ->
                        val pack = languagePacks.firstOrNull { it.catalog.id == id }
                        id to (pack?.catalog?.shortBadge ?: id.uppercase())
                    }
                }
                SettingsChipStrip(
                    items = enabledLangItems,
                    selectedItem = settings.activeLanguageId,
                    onSelect = { id ->
                        onFeedback(true)
                        onSelectLanguageById(id)
                    }
                )
                SettingsActionButton(
                    label = "Manage & Download Languages →",
                    onClick = {
                        onFeedback(true)
                        onClose()
                        onOpenLanguagesTab()
                    },
                    testTag = "kb_set_open_languages"
                )
            }

            // 6. Emoji Preferences
            SettingsSectionCard(
                title = "Emoji Preferences",
                icon = Icons.Outlined.EmojiEmotions
            ) {
                Text(
                    text = "Default Skin Tone",
                    color = TextSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                SettingsChipStrip(
                    items = EmojiSkinTone.entries.map { it to "${it.sampleHand} ${it.label}" },
                    selectedItem = settings.emojiSkinTone,
                    onSelect = { tone ->
                        onFeedback(true)
                        onSelectEmojiSkinTone(tone)
                    }
                )
                SettingsToggleRow(
                    label = "Show Recently Used",
                    checked = settings.showEmojiRecents,
                    onCheckedChange = {
                        onFeedback(true)
                        onShowEmojiRecentsChange(it)
                    },
                    testTag = "kb_set_emoji_recents"
                )
                SettingsToggleRow(
                    label = "Show Frequently Used",
                    checked = settings.showEmojiFrequent,
                    onCheckedChange = {
                        onFeedback(true)
                        onShowEmojiFrequentChange(it)
                    },
                    testTag = "kb_set_emoji_frequent"
                )
                SettingsActionButton(
                    label = if (clearedEmojiBadge) {
                        "Emoji History Cleared ✓"
                    } else {
                        "Clear Emoji History (${emojiUsageState.recentEmojis.size} recent)"
                    },
                    onClick = {
                        onFeedback(true)
                        onClearEmojiHistory()
                        clearedEmojiBadge = true
                    },
                    testTag = "kb_set_clear_emoji_history"
                )
            }

            // 7. Voice Typing Settings
            SettingsSectionCard(
                title = "Voice Typing Settings",
                icon = Icons.Outlined.Mic
            ) {
                val activeVoiceLocale = OnlineVoiceTypingController.localeForLanguageId(settings.activeLanguageId)
                Text(
                    text = "Active Voice Language: ${activeVoiceLocale.displayLabel} (${activeVoiceLocale.tag})",
                    color = NeonCyanBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                SettingsToggleRow(
                    label = "Voice Auto-Punctuation",
                    checked = settings.voiceAutoPunctuation,
                    onCheckedChange = {
                        onFeedback(true)
                        onVoiceAutoPunctuationChange(it)
                    },
                    testTag = "kb_set_voice_punct"
                )
                SettingsToggleRow(
                    label = "Hold Mic for Continuous Voice Lock",
                    checked = settings.voiceContinuousLockEnabled,
                    onCheckedChange = {
                        onFeedback(true)
                        onVoiceContinuousLockChange(it)
                    },
                    testTag = "kb_set_voice_lock"
                )
            }

            // 8. Privacy and Permissions
            SettingsSectionCard(
                title = "Privacy and Permissions",
                icon = Icons.Outlined.Security
            ) {
                val imeSummary = when {
                    imeStatus.isSelected -> "System Keyboard: Active & Ready ✓"
                    imeStatus.isEnabled -> "System Keyboard: Enabled (Tap to Select)"
                    else -> "System Keyboard: Not Enabled"
                }
                Text(
                    text = imeSummary,
                    color = if (imeStatus.isSelected) Color(0xFF34D399) else NeonCyanBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!imeStatus.isSelected) {
                    SettingsActionButton(
                        label = if (!imeStatus.isEnabled) "Enable Keyboard in Android Settings →" else "Select Active Keyboard →",
                        onClick = {
                            onFeedback(true)
                            if (!imeStatus.isEnabled) onOpenImeSettings() else onShowImePicker()
                        },
                        testTag = "kb_set_ime_setup"
                    )
                }
                SettingsActionButton(
                    label = when (micState) {
                        MicrophonePermissionManager.MicPermissionState.GRANTED ->
                            "Microphone Permission: Granted ✓"
                        MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                            "Microphone Denied — Open App Settings →"
                        MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME ->
                            "One-Time Mic Expired — Allow Again →"
                        MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT ->
                            "Grant Microphone Permission →"
                    },
                    onClick = {
                        onFeedback(true)
                        when (micState) {
                            MicrophonePermissionManager.MicPermissionState.GRANTED -> Unit
                            MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                                MicrophonePermissionManager.openAppSettings(context)
                            MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME,
                            MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT -> {
                                MicrophonePermissionManager.onPromptStarted(context)
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    testTag = "kb_set_mic_perm"
                )
                SettingsActionButton(
                    label = when (screenshotAccess) {
                        KeyboardPermissionHelper.ScreenshotPermissionAccess.FULL_AUTO_DETECTION ->
                            "Auto Screenshot Detection: Active ✓"
                        KeyboardPermissionHelper.ScreenshotPermissionAccess.PARTIAL_USER_SELECTED ->
                            "Screenshot Access: Partial · Allow All or Pick Image →"
                        KeyboardPermissionHelper.ScreenshotPermissionAccess.DENIED ->
                            if (storagePermanentlyDenied) {
                                "Screenshot Detection Off — Open App Settings →"
                            } else {
                                "Enable Auto Screenshot Detection →"
                            }
                    },
                    onClick = {
                        onFeedback(true)
                        when (screenshotAccess) {
                            KeyboardPermissionHelper.ScreenshotPermissionAccess.FULL_AUTO_DETECTION -> Unit
                            KeyboardPermissionHelper.ScreenshotPermissionAccess.PARTIAL_USER_SELECTED -> {
                                storagePermissionLauncher.launch(
                                    KeyboardPermissionHelper.requiredScreenshotPermissionsForApi()
                                )
                            }
                            KeyboardPermissionHelper.ScreenshotPermissionAccess.DENIED -> {
                                if (storagePermanentlyDenied) {
                                    KeyboardPermissionHelper.openAppSettings(context)
                                } else {
                                    storagePermissionLauncher.launch(
                                        KeyboardPermissionHelper.requiredScreenshotPermissionsForApi()
                                    )
                                }
                            }
                        }
                    },
                    testTag = "kb_set_screenshot_perm"
                )
                SettingsActionButton(
                    label = if (clearedClipBadge) "Clipboard History Cleared ✓" else "Clear Clipboard History ($clipboardCount clips)",
                    onClick = {
                        onFeedback(true)
                        onClearClipboard()
                        clearedClipBadge = true
                    },
                    testTag = "kb_set_clear_clipboard"
                )
                SettingsActionButton(
                    label = if (clearedLearnedBadge) "Learned Words Cleared ✓" else "Clear Learned Words",
                    onClick = {
                        onFeedback(true)
                        onClearLearnedWords()
                        clearedLearnedBadge = true
                    },
                    testTag = "kb_set_clear_learned"
                )
            }

            // 9. Reset Keyboard Settings
            SettingsSectionCard(
                title = "Reset Keyboard Settings",
                icon = Icons.Outlined.RestartAlt
            ) {
                if (!confirmResetOpen) {
                    SettingsActionButton(
                        label = if (resetCompletedBadge) "Keyboard Settings Reset ✓" else "Reset All Keyboard Settings",
                        isDestructive = true,
                        onClick = {
                            onFeedback(true)
                            resetCompletedBadge = false
                            confirmResetOpen = true
                        },
                        testTag = "kb_set_reset_trigger"
                    )
                } else {
                    Text(
                        text = "Restore theme, sound, typing, voice, and emoji preferences to factory defaults?",
                        color = TextSoft,
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardDarkBg)
                                .border(1.dp, CardBorderDark, RoundedCornerShape(10.dp))
                                .clickable {
                                    onFeedback(true)
                                    confirmResetOpen = false
                                }
                                .testTag("kb_set_reset_cancel"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancel", color = TextSoft, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DangerRose.copy(alpha = 0.20f))
                                .border(1.dp, DangerRose, RoundedCornerShape(10.dp))
                                .clickable {
                                    onFeedback(true)
                                    onResetDefaults()
                                    confirmResetOpen = false
                                    resetCompletedBadge = true
                                }
                                .testTag("kb_set_reset_confirm"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Confirm Reset", color = DangerRose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDarkBg)
            .border(1.dp, CardBorderDark, RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                color = NeonCyanBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = TextWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .scale(0.78f)
                .testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = PanelDeepBg,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = TextSoft,
                uncheckedTrackColor = Color(0xFF16223D),
                uncheckedBorderColor = CardBorderDark
            )
        )
    }
}

@Composable
private fun <T> SettingsChipStrip(
    items: List<Pair<T, String>>,
    selectedItem: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (value, label) ->
            val selected = value == selectedItem
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) Color(0xFF122C4D) else Color(0xFF080E1E))
                    .border(
                        width = if (selected) 1.2.dp else 1.dp,
                        color = if (selected) NeonCyan else CardBorderDark,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) NeonCyanBright else TextSoft,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SettingsActionButton(
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val accent = if (isDestructive) DangerRose else NeonCyan
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isDestructive) DangerRose.copy(alpha = 0.12f) else Color(0xFF0D1B36))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            color = if (isDestructive) DangerRose else NeonCyanBright,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
