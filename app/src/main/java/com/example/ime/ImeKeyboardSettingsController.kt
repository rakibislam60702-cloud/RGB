package com.example.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.example.data.ClipboardHistoryManager
import com.example.data.FinalProductionKeyboardSuite
import com.example.data.KeyboardMonetizationEngine
import com.example.data.KeyboardPreferencesRepository
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.emoji.EmojiUsageManager
import com.example.engine.MechanicalFeedbackEngine
import com.example.engine.OnlineVoiceTypingController
import com.example.model.EmojiSkinTone
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.LanguageCatalog
import com.example.model.RgbEffect
import com.example.model.SwitchSoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Renders and wires all 9 interactive Keyboard Settings sections inside the system IME panel,
 * synchronized with DataStore preferences, EmojiUsageManager, ClipboardHistoryManager, and audio/haptics.
 */
class ImeKeyboardSettingsController(
    private val context: Context,
    private val container: LinearLayout,
    private val scope: CoroutineScope,
    private val preferencesRepository: KeyboardPreferencesRepository,
    private val emojiUsageManager: EmojiUsageManager,
    private val clipboardManager: ClipboardHistoryManager,
    private val feedbackEngine: MechanicalFeedbackEngine,
    private val onRequestThemeCustomizer: () -> Unit,
    private val onRequestLanguagesSetup: () -> Unit,
    private val onRequestMicPermission: () -> Unit,
    private val onRequestScreenshotPermission: () -> Unit = {},
    private val onSelectLanguageImmediate: (String) -> Unit,
    private val onRefreshEmojiPanel: () -> Unit,
    private val onClosePanel: () -> Unit
) {
    private val density = context.resources.displayMetrics.density
    private var confirmResetOpen = false
    private var statusResetDone = false
    private var statusEmojiCleared = false
    private var statusClipboardCleared = false
    private var statusLearnedWordsCleared = false
    private var statusSoundUnlockRequired = false
    private var latestSettings = KeyboardSettings()

    private fun isSoundProfileUnlocked(profile: SwitchSoundProfile): Boolean {
        if (profile == SwitchSoundProfile.SILENT) return true
        return runCatching {
            val engine = KeyboardMonetizationEngine.getInstance(context)
            engine.isUserVip() || engine.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.soundProfileKey(profile),
                category = SectionCategory.SOUND_EFFECT
            )
        }.getOrDefault(false)
    }

    private fun firstUnlockedSoundProfile(): SwitchSoundProfile? {
        val candidates = listOf(
            SwitchSoundProfile.DEFAULT_ENABLED_PROFILE,
            SwitchSoundProfile.MECHANICAL_BLUE,
            SwitchSoundProfile.LAPTOP_PREMIUM,
            SwitchSoundProfile.ZARA_SIGNATURE
        )
        return candidates.firstOrNull { isSoundProfileUnlocked(it) }
    }

    private val bgDeep = Color.parseColor("#050814")
    private val cardBg = Color.parseColor("#0B1226")
    private val cardBorder = Color.parseColor("#1A2D50")
    private val cyan = Color.parseColor("#00DFFF")
    private val cyanBright = Color.parseColor("#66F5FF")
    private val textPrimary = Color.parseColor("#F1F5FF")
    private val textSoft = Color.parseColor("#9FB0CE")
    private val dangerRose = Color.parseColor("#FB7185")

    fun render(settings: KeyboardSettings) {
        latestSettings = settings
        container.removeAllViews()

        val soundOnTop = settings.switchSound != SwitchSoundProfile.SILENT
        val activeLangName = LanguageCatalog.findById(settings.activeLanguageId)?.nativeName ?: settings.activeLanguageId
        val quickState = FinalProductionKeyboardSuite.updateQuickSettings(
            context = context,
            soundEnabled = soundOnTop,
            soundVolume = settings.soundVolumePercent.toInt().coerceIn(0, 100),
            vibrationEnabled = settings.hapticEnabled,
            numberRowEnabled = settings.showNumberRow,
            activeLanguageLabel = activeLangName
        )

        // 0. Instant Quick Controls (Sound, Vibration, Number Row, Active Language & Free Banner Bonus)
        addSectionCard("Quick Settings · ${quickState.activeLanguage}") { card ->
            addSubLabel(
                card,
                "Sound ${if (quickState.soundEnabled) "${quickState.soundVolume}%" else "Off"} • " +
                    "Vibration ${if (quickState.vibrationEnabled) "On" else "Off"} • " +
                    "Free Banners Bonus: ${quickState.freeBannersUnlocked}",
                color = cyanBright
            )
            addToggleRow(card, "Quick Sound", soundOnTop) { enabled ->
                if (!enabled) {
                    statusSoundUnlockRequired = false
                    FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = false)
                    persistAsync { preferencesRepository.updateSwitchSound(SwitchSoundProfile.SILENT) }
                } else {
                    val unlockedTarget = firstUnlockedSoundProfile()
                    if (unlockedTarget != null) {
                        statusSoundUnlockRequired = false
                        FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = true)
                        feedbackEngine.preloadProfile(unlockedTarget)
                        feedbackEngine.triggerSwitchAudition(
                            profile = unlockedTarget,
                            hapticEnabled = latestSettings.hapticEnabled,
                            hapticStrength = latestSettings.hapticStrength,
                            volumePercent = latestSettings.soundVolumePercent
                        )
                        persistAsync { preferencesRepository.updateSwitchSound(unlockedTarget) }
                    } else {
                        statusSoundUnlockRequired = true
                        FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = false)
                        onClosePanel()
                        onRequestLanguagesSetup()
                    }
                }
            }
            addToggleRow(card, "Quick Vibration", settings.hapticEnabled) { enabled ->
                FinalProductionKeyboardSuite.updateQuickSettings(context, vibrationEnabled = enabled)
                persistAsync { preferencesRepository.updateHapticEnabled(enabled) }
            }
            addToggleRow(card, "Quick Number Row", settings.showNumberRow) { next ->
                FinalProductionKeyboardSuite.updateQuickSettings(context, numberRowEnabled = next)
                persistAsync { preferencesRepository.updateShowNumberRow(next) }
            }
        }

        // 1. Keyboard Theme
        addSectionCard("Keyboard Theme") { card ->
            addToggleRow(card, "Key Borders", settings.showKeyBorders) { next ->
                persistAsync { preferencesRepository.updateShowKeyBorders(next) }
            }
            addToggleRow(card, "Chassis Neon Aura", settings.chassisAura) { next ->
                persistAsync { preferencesRepository.updateChassisAura(next) }
            }
            addChipStrip(
                card = card,
                items = listOf(
                    RgbEffect.NORMAL_DEFAULT to "Black",
                    RgbEffect.LIGHTNING_ARC to "Lightning",
                    RgbEffect.AURORA_FLOW to "Aurora",
                    RgbEffect.PLASMA_REACTOR to "Plasma"
                ),
                selected = settings.effect
            ) { chosen ->
                persistAsync { preferencesRepository.updateEffect(chosen) }
            }
            addActionRow(card, "Open Theme & RGB Studio →") {
                onClosePanel()
                onRequestThemeCustomizer()
            }
        }

        // 2. Key Sound
        addSectionCard("Key Sound") { card ->
            val soundOn = settings.switchSound != SwitchSoundProfile.SILENT
            addToggleRow(card, "Keypress Sound Effects", soundOn) { enabled ->
                if (!enabled) {
                    statusSoundUnlockRequired = false
                    FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = false)
                    persistAsync { preferencesRepository.updateSwitchSound(SwitchSoundProfile.SILENT) }
                } else {
                    val unlockedTarget = firstUnlockedSoundProfile()
                    if (unlockedTarget != null) {
                        statusSoundUnlockRequired = false
                        FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = true)
                        feedbackEngine.preloadProfile(unlockedTarget)
                        feedbackEngine.triggerSwitchAudition(
                            profile = unlockedTarget,
                            hapticEnabled = latestSettings.hapticEnabled,
                            hapticStrength = latestSettings.hapticStrength,
                            volumePercent = latestSettings.soundVolumePercent
                        )
                        persistAsync { preferencesRepository.updateSwitchSound(unlockedTarget) }
                    } else {
                        statusSoundUnlockRequired = true
                        FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = false)
                        onClosePanel()
                        onRequestLanguagesSetup()
                    }
                }
            }
            addChipStrip(
                card = card,
                items = listOf(
                    SwitchSoundProfile.SILENT to "Mute / Off",
                    SwitchSoundProfile.MECHANICAL_BLUE to "Mechanical Blue",
                    SwitchSoundProfile.MECHANICAL_BROWN to "Mechanical Brown",
                    SwitchSoundProfile.LAPTOP_PREMIUM to "Laptop Premium",
                    SwitchSoundProfile.ZARA_SIGNATURE to "Zara Signature"
                ),
                selected = settings.switchSound
            ) { profile ->
                if (profile != SwitchSoundProfile.SILENT && !isSoundProfileUnlocked(profile)) {
                    statusSoundUnlockRequired = true
                    FinalProductionKeyboardSuite.updateQuickSettings(context, soundEnabled = false)
                    onClosePanel()
                    onRequestLanguagesSetup()
                    return@addChipStrip
                }
                statusSoundUnlockRequired = false
                FinalProductionKeyboardSuite.updateQuickSettings(
                    context,
                    soundEnabled = profile != SwitchSoundProfile.SILENT
                )
                feedbackEngine.preloadProfile(profile)
                feedbackEngine.triggerSwitchAudition(
                    profile = profile,
                    hapticEnabled = latestSettings.hapticEnabled,
                    hapticStrength = latestSettings.hapticStrength,
                    volumePercent = latestSettings.soundVolumePercent
                )
                persistAsync { preferencesRepository.updateSwitchSound(profile) }
            }
            if (statusSoundUnlockRequired || (!soundOn && firstUnlockedSoundProfile() == null)) {
                addSubLabel(
                    card,
                    "Sound is OFF by default. Watch a rewarded ad in App Settings to unlock.",
                    color = Color.parseColor("#FFB300")
                )
            }
            addSoundVolumeRow(card, soundOn, settings.soundVolumePercent)
            addSubLabel(card, "Backspace / Delete is always silent in every profile.", color = Color.parseColor("#34D399"))
        }

        // 3. Vibration
        addSectionCard("Vibration") { card ->
            addToggleRow(card, "Tactile Key Vibration", settings.hapticEnabled) { enabled ->
                FinalProductionKeyboardSuite.updateQuickSettings(context, vibrationEnabled = enabled)
                persistAsync { preferencesRepository.updateHapticEnabled(enabled) }
                if (enabled) {
                    feedbackEngine.triggerSwitchAudition(SwitchSoundProfile.SILENT, true, latestSettings.hapticStrength)
                }
            }
            addHapticStrengthRow(card, settings.hapticEnabled, settings.hapticStrength)
        }

        // 4. Typing Preferences
        addSectionCard("Typing Preferences") { card ->
            addToggleRow(card, "Auto-Capitalize", settings.autoCapitalize) { next ->
                persistAsync { preferencesRepository.updateAutoCapitalize(next) }
            }
            addToggleRow(card, "Double-Space Period", settings.doubleSpacePeriod) { next ->
                persistAsync { preferencesRepository.updateDoubleSpacePeriod(next) }
            }
            addToggleRow(card, "Smart Suggestions", settings.smartSuggestionsEnabled) { next ->
                persistAsync { preferencesRepository.updateSmartSuggestionsEnabled(next) }
            }
            addToggleRow(card, "Personal Word Learning", settings.personalLearningEnabled) { next ->
                com.example.engine.SmartWordPredictor.setPersonalLearningEnabled(next)
                persistAsync { preferencesRepository.updatePersonalLearningEnabled(next) }
            }
            addToggleRow(card, "Dedicated Number Row", settings.showNumberRow) { next ->
                FinalProductionKeyboardSuite.updateQuickSettings(context, numberRowEnabled = next)
                persistAsync { preferencesRepository.updateShowNumberRow(next) }
            }
            addChipStrip(
                card = card,
                items = KeyboardHeightPreset.entries.map { it to it.displayName },
                selected = settings.heightPreset
            ) { preset ->
                persistAsync { preferencesRepository.updateHeightPreset(preset) }
            }
        }

        // 5. Language Preferences
        addSectionCard("Language Preferences") { card ->
            val langItems = settings.enabledLanguageIds.map { id ->
                val found = LanguageCatalog.allItems.firstOrNull { it.id == id }
                id to (found?.shortBadge ?: id.uppercase())
            }
            addChipStrip(
                card = card,
                items = langItems,
                selected = settings.activeLanguageId
            ) { langId ->
                onSelectLanguageImmediate(langId)
            }
            addActionRow(card, "Manage & Download Languages →") {
                onClosePanel()
                onRequestLanguagesSetup()
            }
        }

        // 6. Emoji Preferences
        addSectionCard("Emoji Preferences") { card ->
            addSubLabel(card, "Default Skin Tone")
            addChipStrip(
                card = card,
                items = EmojiSkinTone.entries.map { it to "${it.sampleHand} ${it.label}" },
                selected = settings.emojiSkinTone
            ) { tone ->
                persistAsync {
                    preferencesRepository.updateEmojiSkinTone(tone)
                    withContext(Dispatchers.Main) { onRefreshEmojiPanel() }
                }
            }
            addToggleRow(card, "Show Recently Used", settings.showEmojiRecents) { next ->
                persistAsync {
                    preferencesRepository.updateShowEmojiRecents(next)
                    withContext(Dispatchers.Main) { onRefreshEmojiPanel() }
                }
            }
            addToggleRow(card, "Show Frequently Used", settings.showEmojiFrequent) { next ->
                persistAsync {
                    preferencesRepository.updateShowEmojiFrequent(next)
                    withContext(Dispatchers.Main) { onRefreshEmojiPanel() }
                }
            }
            val recentCount = emojiUsageManager.usageState.value.recentEmojis.size
            val clearLabel = if (statusEmojiCleared) "Emoji History Cleared ✓" else "Clear Emoji History ($recentCount recent)"
            addActionRow(card, clearLabel) {
                emojiUsageManager.clearHistory()
                statusEmojiCleared = true
                onRefreshEmojiPanel()
                render(latestSettings)
            }
        }

        // 7. Voice Typing Settings
        addSectionCard("Voice Typing Settings") { card ->
            val locale = OnlineVoiceTypingController.localeForLanguageId(settings.activeLanguageId)
            addSubLabel(card, "Active Voice: ${locale.displayLabel} (${locale.tag})", color = cyanBright)
            addToggleRow(card, "Voice Auto-Punctuation", settings.voiceAutoPunctuation) { next ->
                persistAsync { preferencesRepository.updateVoiceAutoPunctuation(next) }
            }
            addToggleRow(card, "Hold Mic for Continuous Voice Lock", settings.voiceContinuousLockEnabled) { next ->
                persistAsync { preferencesRepository.updateVoiceContinuousLockEnabled(next) }
            }
        }

        // 8. Privacy and Permissions
        addSectionCard("Privacy and Permissions") { card ->
            val micState = com.example.permissions.MicrophonePermissionManager.evaluateState(context)
            val micGranted = micState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED
            val micPermanentlyDenied = micState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
            addSubLabel(
                card,
                when (micState) {
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED ->
                        "Microphone Permission: Allowed ✓"
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                        "Microphone Permission: Permanently Denied / Open Phone Settings"
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME,
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT ->
                        "Microphone Permission: Not Allowed"
                },
                color = when {
                    micGranted -> Color.parseColor("#34D399")
                    micPermanentlyDenied -> Color.parseColor("#FFB300")
                    else -> cyanBright
                }
            )
            if (!micGranted) {
                addActionRow(
                    card,
                    when (micState) {
                        com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                            "Open Phone Settings →"
                        com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME,
                        com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT ->
                            "Allow Microphone →"
                        else -> "Allow Microphone →"
                    }
                ) {
                    onRequestMicPermission()
                }
            }

            val shotAccess = com.example.permissions.KeyboardPermissionHelper.getScreenshotPermissionAccess(context)
            val shotPermanentlyDenied = shotAccess ==
                com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.DENIED &&
                com.example.permissions.KeyboardPermissionHelper.isStoragePermanentlyDenied(context)
            addSubLabel(
                card,
                when (shotAccess) {
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.FULL_AUTO_DETECTION ->
                        "Screenshot Auto-Detection: Active ✓"
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.PARTIAL_USER_SELECTED ->
                        "Screenshot Auto-Detection: Partial Access (Pick Image Ready)"
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.DENIED ->
                        "Screenshot Auto-Detection: Off (Manual Pick Image Ready)"
                },
                color = when (shotAccess) {
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.FULL_AUTO_DETECTION ->
                        Color.parseColor("#34D399")
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.PARTIAL_USER_SELECTED ->
                        Color.parseColor("#FFB300")
                    com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.DENIED ->
                        textSoft
                }
            )
            if (shotAccess != com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.FULL_AUTO_DETECTION) {
                addActionRow(
                    card,
                    when {
                        shotPermanentlyDenied -> "Open App Settings for Screenshots →"
                        shotAccess == com.example.permissions.KeyboardPermissionHelper.ScreenshotPermissionAccess.PARTIAL_USER_SELECTED ->
                            "Allow Full Screenshot Access →"
                        else -> "Enable Auto Screenshot Detection →"
                    }
                ) {
                    onRequestScreenshotPermission()
                }
            }

            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledList = runCatching { imm?.enabledInputMethodList.orEmpty() }.getOrDefault(emptyList())
            val isEnabled = enabledList.any { it.packageName == context.packageName }
            addSubLabel(
                card,
                if (isEnabled) "System Keyboard: Enabled & Ready ✓" else "System Keyboard: Check Setup",
                color = if (isEnabled) Color.parseColor("#34D399") else textSoft
            )
            val clipCount = clipboardManager.clips.value.size
            val clipLabel = if (statusClipboardCleared) "Clipboard History Cleared ✓" else "Clear Clipboard History ($clipCount clips)"
            addActionRow(card, clipLabel) {
                clipboardManager.clearAll()
                statusClipboardCleared = true
                render(latestSettings)
            }
            val learnedCount = com.example.engine.SmartWordPredictor.getLearnedWordCount()
            val learnedLabel = if (statusLearnedWordsCleared) {
                "Learned Words Cleared ✓"
            } else {
                "Clear Learned Words ($learnedCount saved)"
            }
            addActionRow(card, learnedLabel) {
                persistAsync {
                    com.example.engine.SmartWordPredictor.clearLearnedWords(context)
                    withContext(Dispatchers.Main) {
                        statusLearnedWordsCleared = true
                        render(latestSettings)
                    }
                }
            }
        }

        // 9. Reset Keyboard Settings
        addSectionCard("Reset Keyboard Settings") { card ->
            if (!confirmResetOpen) {
                val resetText = if (statusResetDone) "Keyboard Settings Reset ✓" else "Reset All Keyboard Settings"
                addActionRow(card, resetText, destructive = true) {
                    statusResetDone = false
                    confirmResetOpen = true
                    render(latestSettings)
                }
            } else {
                addSubLabel(card, "Restore all theme, sound, typing, voice, and emoji settings to defaults?")
                val btnRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = (6 * density).toInt() }
                }
                val cancelBtn = buildCompactPill("Cancel", selected = false, borderColor = cardBorder, textColor = textSoft) {
                    feedbackEngine.triggerKeyFeedback(latestSettings, isModifier = true)
                    confirmResetOpen = false
                    render(latestSettings)
                }
                val confirmBtn = buildCompactPill("Confirm Reset", selected = true, borderColor = dangerRose, textColor = dangerRose) {
                    feedbackEngine.triggerKeyFeedback(latestSettings, isModifier = true)
                    confirmResetOpen = false
                    statusResetDone = true
                    emojiUsageManager.clearHistory()
                    scope.launch(Dispatchers.IO) {
                        preferencesRepository.resetDefaults()
                        withContext(Dispatchers.Main) {
                            onRefreshEmojiPanel()
                        }
                    }
                }
                cancelBtn.layoutParams = LinearLayout.LayoutParams(0, (32 * density).toInt(), 1f).apply {
                    marginEnd = (6 * density).toInt()
                }
                confirmBtn.layoutParams = LinearLayout.LayoutParams(0, (32 * density).toInt(), 1f)
                btnRow.addView(cancelBtn)
                btnRow.addView(confirmBtn)
                card.addView(btnRow)
            }
        }
    }

    private fun persistAsync(block: suspend () -> Unit) {
        scope.launch(Dispatchers.IO) {
            runCatching { block() }
        }
    }

    private fun addSectionCard(title: String, builder: (LinearLayout) -> Unit) {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val padH = (10 * density).toInt()
            val padV = (8 * density).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(cardBg)
                cornerRadius = 12f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), cardBorder)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (7 * density).toInt()
            }
        }
        val headerTv = TextView(context).apply {
            text = title
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(cyanBright)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (4 * density).toInt()
            }
        }
        card.addView(headerTv)
        builder(card)
        container.addView(card)
    }

    private fun addSubLabel(card: LinearLayout, label: String, color: Int = textSoft) {
        card.addView(TextView(context).apply {
            text = label
            textSize = 10.5f
            setTextColor(color)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (4 * density).toInt()
            }
        })
    }

    private fun addToggleRow(
        card: LinearLayout,
        label: String,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (3 * density).toInt(), 0, (3 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                feedbackEngine.triggerKeyFeedback(latestSettings, isModifier = true)
                onToggle(!checked)
            }
        }
        val labelTv = TextView(context).apply {
            text = label
            textSize = 11.5f
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (8 * density).toInt()
            }
        }
        val pill = TextView(context).apply {
            text = if (checked) "ON" else "OFF"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (checked) bgDeep else textSoft)
            background = GradientDrawable().apply {
                setColor(if (checked) cyan else Color.parseColor("#16223D"))
                cornerRadius = 999f * density
                if (!checked) setStroke((1f * density).toInt().coerceAtLeast(1), cardBorder)
            }
            layoutParams = LinearLayout.LayoutParams((42 * density).toInt(), (22 * density).toInt())
        }
        row.addView(labelTv)
        row.addView(pill)
        card.addView(row)
    }

    private fun addHapticStrengthRow(card: LinearLayout, enabled: Boolean, strength: Float) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (3 * density).toInt() }
        }
        val labelTv = TextView(context).apply {
            text = "Strength (${(strength * 100).toInt()}%)"
            textSize = 10.5f
            setTextColor(if (enabled) textSoft else Color.parseColor("#52607D"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * density).toInt() }
        }
        val seekBar = SeekBar(context).apply {
            max = 85
            progress = ((strength - 0.15f) * 100f).toInt().coerceIn(0, 85)
            isEnabled = enabled
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val s = (0.15f + value / 100f).coerceIn(0.15f, 1.0f)
                        labelTv.text = "Strength (${(s * 100).toInt()}%)"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val value = sb?.progress ?: return
                    val s = (0.15f + value / 100f).coerceIn(0.15f, 1.0f)
                    persistAsync { preferencesRepository.updateHapticStrength(s) }
                }
            })
        }
        row.addView(labelTv)
        row.addView(seekBar)
        card.addView(row)
    }

    private fun addSoundVolumeRow(card: LinearLayout, enabled: Boolean, volumePercent: Float) {
        val clamped = volumePercent.toInt().coerceIn(0, 100)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (5 * density).toInt() }
        }
        val labelTv = TextView(context).apply {
            text = "Volume ($clamped%)"
            textSize = 10.5f
            setTextColor(if (enabled) textSoft else Color.parseColor("#52607D"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * density).toInt() }
        }
        val seekBar = SeekBar(context).apply {
            max = 100
            progress = clamped
            isEnabled = enabled
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) {
                        labelTv.text = "Volume (${value.coerceIn(0, 100)}%)"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val vol = (sb?.progress ?: return).coerceIn(0, 100).toFloat()
                    FinalProductionKeyboardSuite.updateQuickSettings(context, soundVolume = vol.toInt())
                    feedbackEngine.triggerSwitchAudition(
                        profile = latestSettings.switchSound,
                        hapticEnabled = latestSettings.hapticEnabled,
                        hapticStrength = latestSettings.hapticStrength,
                        volumePercent = vol
                    )
                    persistAsync { preferencesRepository.updateSoundVolumePercent(vol) }
                }
            })
        }
        row.addView(labelTv)
        row.addView(seekBar)
        card.addView(row)
    }

    private fun <T> addChipStrip(
        card: LinearLayout,
        items: List<Pair<T, String>>,
        selected: T,
        onSelect: (T) -> Unit
    ) {
        val scroll = android.widget.HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (4 * density).toInt() }
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        items.forEach { (value, label) ->
            val isSel = value == selected
            val chip = buildCompactPill(
                label = label,
                selected = isSel,
                borderColor = if (isSel) cyan else cardBorder,
                textColor = if (isSel) cyanBright else textSoft
            ) {
                feedbackEngine.triggerKeyFeedback(latestSettings, isModifier = true)
                onSelect(value)
            }
            chip.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (26 * density).toInt()
            ).apply {
                marginEnd = (6 * density).toInt()
            }
            row.addView(chip)
        }
        scroll.addView(row)
        card.addView(scroll)
    }

    private fun addActionRow(
        card: LinearLayout,
        label: String,
        destructive: Boolean = false,
        onClick: () -> Unit
    ) {
        val accent = if (destructive) dangerRose else cyan
        val tv = TextView(context).apply {
            text = label
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (destructive) dangerRose else cyanBright)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
            background = GradientDrawable().apply {
                setColor(if (destructive) Color.parseColor("#2A1220") else Color.parseColor("#0D1B36"))
                cornerRadius = 8f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), accent)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (5 * density).toInt() }
            setOnClickListener {
                feedbackEngine.triggerKeyFeedback(latestSettings, isModifier = true)
                onClick()
            }
        }
        card.addView(tv)
    }

    private fun buildCompactPill(
        label: String,
        selected: Boolean,
        borderColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        textSize = 10.5f
        typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        setTextColor(textColor)
        gravity = Gravity.CENTER
        maxLines = 1
        setPadding((9 * density).toInt(), 0, (9 * density).toInt(), 0)
        background = GradientDrawable().apply {
            setColor(if (selected) Color.parseColor("#122C4D") else Color.parseColor("#080E1E"))
            cornerRadius = 8f * density
            setStroke(((if (selected) 1.2f else 1f) * density).toInt().coerceAtLeast(1), borderColor)
        }
        setOnClickListener { onClick() }
    }
}
