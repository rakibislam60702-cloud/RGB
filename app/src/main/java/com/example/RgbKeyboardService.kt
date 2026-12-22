package com.example

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodSubtype
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.example.data.BannerPresetCatalog
import com.example.data.ClipboardHistoryManager
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.FinalProductionKeyboardSuite
import com.example.data.FullAndFinalKeyboardEngine
import com.example.data.FullAndFinalVoiceAndKeyboardEngine
import com.example.data.KeyboardMonetizationEngine
import com.example.data.KeyboardPreferencesRepository
import com.example.data.LanguagePackManager
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.data.ScreenshotClip
import com.example.data.SectionCategory
import com.example.data.TrialLicenseManager
import com.example.emoji.EmojiCompatHelper
import com.example.emoji.EmojiUsageManager
import com.example.engine.AndroidSpellCheckerBridge
import com.example.engine.BanglaRomanShayariCatalog
import com.example.engine.BengaliTransliterator
import com.example.engine.DualShayariEntry
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.GeneratedShayariResult
import com.example.engine.MechanicalFeedbackEngine
import com.example.engine.OnlineVoiceTypingController
import com.example.engine.PoetryQuotesCatalog
import com.example.engine.PremiumStickerCatalog
import com.example.engine.PremiumStickerCategory
import com.example.engine.PremiumStickerItem
import com.example.engine.PremiumStickerPrefs
import com.example.engine.RgbStickerGenerator
import com.example.engine.RgbStickerStyle
import com.example.engine.StickerGalleryFilter
import com.example.engine.ShayariCategory
import com.example.engine.ShayariVariation
import com.example.engine.ShayariVault
import com.example.engine.SocialStickerCatalog
import com.example.engine.SmartDeletionTracker
import com.example.engine.SmartWordPredictor
import com.example.engine.BackspaceDoubleTapDetector
import com.example.engine.StylishFontEngine
import com.example.engine.prediction.InputPrivacyGuard
import com.example.ime.ImeKeyboardSettingsController
import com.example.keyboard.AdaptiveKeyboardLayoutMetrics
import com.example.keyboard.ImeEnvironmentMeasurement
import com.example.keyboard.InternalHeightDistributionPlan
import com.example.keyboard.InternalKeyboardHeightDistributor
import com.example.keyboard.LanguageLayoutMeasurementEngine
import com.example.keyboard.LanguageLayoutSpec
import com.example.keyboard.ResponsiveKeyboardMetrics
import com.example.keyboard.SpacebarPrecisionCursorEngine
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.model.EmojiCatalog
import com.example.model.EmojiSkinTone
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.LanguageCatalog
import com.example.model.RgbEffect
import com.example.model.TouchTypingEffect
import com.example.permissions.KeyboardPermissionHelper
import com.example.rgbkeyboard.RgbKeyboardView
import com.example.security.AntiTamperGuard
import com.example.ui.components.SmartClipPopupCandidate
import com.example.ui.components.SmartToolbarContentMode
import com.example.ui.components.SmartToolbarStateResolver
import com.example.ui.components.buildSmartClipPopupCandidate
import com.example.ui.views.SpacebarZoomLoupeView
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full Android InputMethodService powering Rakib official (Pro RGB Keyboard) system-wide.
 * Supports:
 * - Dynamic JSON language layouts from `filesDir/layouts/` + Gboard 7-icon toolbar + Touch Spark RGB
 * - Persistent custom photo background theme synced live from SharedPreferences & `filesDir/custom_bg.jpg`
 * - Online Bengali (`bn-BD` / `bn-IN`) & English (`en-US`) SpeechRecognizer voice typing
 * - Unlimited 9-category scrollable Emoji GridView with hold-to-repeat Backspace
 */
class RgbKeyboardService : InputMethodService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val uiHandler = Handler(Looper.getMainLooper())

    private lateinit var preferencesRepository: KeyboardPreferencesRepository
    private lateinit var languagePackManager: LanguagePackManager
    private lateinit var customBackgroundManager: CustomBackgroundManager
    private lateinit var trialLicenseManager: TrialLicenseManager
    private lateinit var clipboardManager: ClipboardHistoryManager
    private lateinit var feedbackEngine: MechanicalFeedbackEngine
    private lateinit var voiceController: OnlineVoiceTypingController
    private val monetizationEngine: KeyboardMonetizationEngine by lazy {
        KeyboardMonetizationEngine.getInstance(applicationContext)
    }

    private fun isServiceEffectiveVip(state: LicenseUiState = currentLicenseState): Boolean {
        return state.isPaidOrAdminVip || monetizationEngine.isUserVip()
    }

    private fun isBanglishAllowed(state: LicenseUiState = currentLicenseState): Boolean {
        val vip = isServiceEffectiveVip(state)
        return state.isBanglishUnlocked ||
            vip ||
            monetizationEngine.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.BANGLISH_ITEM_ID,
                category = SectionCategory.ROMANCE_BENGALI,
                isVip = vip
            )
    }

    private fun isAiHubAllowed(state: LicenseUiState = currentLicenseState): Boolean {
        return true
    }

    private fun isRgbEffectAllowed(effect: RgbEffect, state: LicenseUiState = currentLicenseState): Boolean {
        if (effect == RgbEffect.NORMAL_DEFAULT) return true
        val vip = isServiceEffectiveVip(state)
        return state.isThemeItemUnlocked(effect.id, isPermanentlyFree = !effect.isVipEffect) ||
            vip ||
            monetizationEngine.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.rgbEffectKey(effect),
                category = SectionCategory.RGB_EFFECT,
                isVip = vip
            )
    }

    private fun isTouchEffectAllowed(fx: TouchTypingEffect, state: LicenseUiState = currentLicenseState): Boolean {
        if (fx == TouchTypingEffect.NONE) return true
        val vip = isServiceEffectiveVip(state)
        // All 70 Special Effects unlock via VIP or 2 completed Rewarded Ads (15 days per effect).
        if (fx.isSpecialEffect) {
            return vip || monetizationEngine.isSpecialEffectUnlocked(
                effectKey = MonetizationKeys.touchEffectKey(fx),
                isVip = false
            )
        }
        return state.isThemeItemUnlocked(fx.id, isPermanentlyFree = !fx.isVipEffect) ||
            vip ||
            monetizationEngine.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.touchEffectKey(fx),
                category = MonetizationKeys.touchEffectCategory(fx),
                isVip = vip
            )
    }

    private fun isThemeItemAllowed(itemId: String, state: LicenseUiState = currentLicenseState): Boolean {
        if (BannerPresetCatalog.findById(itemId) != null) return true
        val vip = isServiceEffectiveVip(state)
        return state.isThemeItemUnlocked(itemId, isPermanentlyFree = false) ||
            vip ||
            monetizationEngine.isSectionItemUnlocked(
                uniqueItemId = itemId,
                category = MonetizationKeys.bannerPresetCategory(itemId),
                isVip = vip
            )
    }

    private var imeKeyboardContainer: View? = null
    private var topBarContainer: View? = null
    private var minimalToolbarRow: View? = null
    private var dynamicCenterArea: View? = null
    private var micSlotContainer: View? = null
    private var topBarScroll: HorizontalScrollView? = null
    private var topBar: View? = null
    private var originLauncherAnimator: com.example.ui.views.OriginLauncherToolbarAnimator? = null
    private var voiceCapsuleOverlay: com.example.ui.views.NeonVoiceCapsuleOverlayView? = null
    private var tvBrandSignature: TextView? = null
    private var voiceBar: View? = null
    private var tvVoiceLangBadge: TextView? = null
    private var tvVoiceStatus: TextView? = null
    private var btnVoiceStop: Button? = null
    private var aiTopicTypingBar: View? = null
    private var tvAiTopicDraft: TextView? = null
    private var btnAiTopicGenerateNow: TextView? = null
    private var btnAiTopicCancel: TextView? = null
    private var stickerSearchTypingBar: View? = null
    private var tvStickerSearchDraft: TextView? = null
    private var btnStickerSearchDone: TextView? = null
    private var btnStickerSearchCancel: TextView? = null
    private var emojiSearchTypingBar: View? = null
    private var tvEmojiSearchDraft: TextView? = null
    private var btnEmojiSearchDone: TextView? = null
    private var btnEmojiSearchCancel: TextView? = null
    private var suggestionRowContainer: View? = null
    private var suggestionBar: HorizontalScrollView? = null
    private var suggestionContainer: LinearLayout? = null
    private var btnInlineAllClear: View? = null

    private var keyboardView: RgbKeyboardView? = null
    private var floatingAllClearPopup: View? = null
    private var trialLockPanel: View? = null
    private var tvImeLockDeviceId: TextView? = null
    private var clipboardPanel: View? = null
    private var clipboardContainer: LinearLayout? = null
    private var tvClipboardEmpty: TextView? = null
    private var tvClipboardAutoShotHint: TextView? = null
    private var btnClipboardPickImage: Button? = null
    private var aiHubPanel: View? = null
    private var tvAiTopicBox: TextView? = null
    private var btnAiGenerate: TextView? = null
    private var btnAiHubClose: TextView? = null
    private var aiCategoryTabs: LinearLayout? = null
    private var aiQuickTopicsContainer: LinearLayout? = null
    private var aiShayariScroll: ScrollView? = null
    private var aiShayariContainer: LinearLayout? = null

    private var stickerPanel: View? = null
    private var tvStickerPhrasePreview: TextView? = null
    private var stickerSearchTrigger: View? = null
    private var tvStickerSearchLabel: TextView? = null
    private var btnStickerSearchClear: TextView? = null
    private var btnStickerAdd: TextView? = null
    private var stickerCategoryTabs: LinearLayout? = null
    private var stickerGridView: GridView? = null
    private var tvStickerEmpty: TextView? = null
    private var stickerCustomScroll: View? = null
    private var stickerStyleGridContainer: LinearLayout? = null
    private var stickerPreviewOverlay: View? = null
    private var ivStickerPreview: ImageView? = null
    private var tvStickerPreviewTitle: TextView? = null
    private var tvStickerPreviewSubtitle: TextView? = null
    private var btnStickerPreviewFav: TextView? = null
    private var btnStickerPreviewSend: TextView? = null
    private var btnStickerPreviewClose: TextView? = null
    private var stickerGridAdapter: StickerPickerGridAdapter? = null
    private var stickerPulseAnimator: ValueAnimator? = null
    private val stickerCardViews = mutableListOf<View>()
    private var pendingStickerPhrase: String = ""
    private var activeStickerFilter: StickerGalleryFilter = StickerGalleryFilter.ALL
    private var stickerSearchQuery: String = ""
    private var isStickerSearchTypingMode: Boolean = false
    private var previewingStickerItem: PremiumStickerItem? = null
    private var selectedStickerStyle: RgbStickerStyle = RgbStickerStyle.TEXT_ONLY_TRANSPARENT
    private var stickerOpenedFromToolbar: Boolean = false
    private var stickerPhraseFromEditor: Boolean = false

    private var emojiPanel: View? = null
    private var emojiSearchTrigger: View? = null
    private var tvEmojiSearchLabel: TextView? = null
    private var btnEmojiSearchClear: TextView? = null
    private var btnEmojiSkinTone: TextView? = null
    private var emojiSkinToneBar: View? = null
    private var emojiSkinToneContainer: LinearLayout? = null
    private var emojiCategoryScroll: HorizontalScrollView? = null
    private var emojiCategoryTabs: LinearLayout? = null
    private var emojiGridScroll: ScrollView? = null
    private var emojiSectionsContainer: LinearLayout? = null
    private var tvEmojiEmpty: TextView? = null
    private var tvEmojiCategoryTitle: TextView? = null
    private var btnEmojiClose: Button? = null
    private var btnEmojiBackspace: Button? = null
    private var selectedEmojiTabIndex: Int = 1
    private var emojiSearchQuery: String = ""
    private var isEmojiSearchTypingMode: Boolean = false
    private var isEmojiSkinToneBarExpanded: Boolean = false
    private val emojiSupportPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 36f }
    private lateinit var emojiUsageManager: EmojiUsageManager
    private var isEmojiBackspaceRepeating: Boolean = false

    private var keyboardSettingsPanel: View? = null
    private var imeKbSettingsScroll: ScrollView? = null
    private var imeKbSettingsContainer: LinearLayout? = null
    private var imeKeyboardSettingsController: ImeKeyboardSettingsController? = null

    private var btnLauncher: ImageButton? = null
    private var btnEmoji: ImageButton? = null
    private var btnSticker: ImageButton? = null
    private var btnClipboard: ImageButton? = null
    private var btnLauncherCopy: ImageButton? = null
    private var btnMic: ImageButton? = null
    private var btnKeyboardSettings: ImageButton? = null
    private var btnAiHub: ImageButton? = null
    private var smartClipPopup: View? = null
    private var smartClipThumbContainer: View? = null
    private var ivSmartClipIcon: ImageView? = null
    private var tvSmartClipFallbackBadge: TextView? = null
    private var ivSmartClipTypeIcon: ImageView? = null
    private var tvSmartClipLabel: TextView? = null
    private var btnSmartClipClose: TextView? = null
    private var cursorZoomLoupe: SpacebarZoomLoupeView? = null
    private var isTypingWindowVisible: Boolean = false
    private var isNumberPadActive: Boolean = false
    private var baseImeBottomPadPx: Int = 0
    private var navBarBottomInsetPx: Int = 0
    private var lastKeyboardMetrics: ResponsiveKeyboardMetrics? = null
    private var imeRootView: View? = null
    private var latestRootWindowInsets: WindowInsetsCompat? = null
    private var lastAdaptiveMetrics: AdaptiveKeyboardLayoutMetrics? = null
    private var lastAdaptiveFingerprint: Int? = null
    private var lastHeightDistributionPlan: InternalHeightDistributionPlan? = null
    private var lastHeightDiagnosticSignature: String? = null
    private var isApplyingAdaptiveLayout: Boolean = false
    private val imeRootLayoutChangeListener = View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
        if (isApplyingAdaptiveLayout) return@OnLayoutChangeListener
        val widthChanged = (right - left) != (oldRight - oldLeft)
        val heightChanged = (bottom - top) != (oldBottom - oldTop)
        if (widthChanged || heightChanged) {
            imeRootView?.post {
                if (isTypingWindowVisible || imeRootView != null) {
                    updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
                    logKeyboardHeightDiagnosticsIfChanged()
                }
            }
        }
    }

    private var currentSettings: KeyboardSettings = KeyboardSettings()
    private var currentPhotoTheme: CustomPhotoTheme = CustomPhotoTheme()
    private var currentLicenseState: LicenseUiState = LicenseUiState()
    private var activeOverlay: OverlayMode = OverlayMode.NONE
    private var selectedAiCategory: ShayariCategory = ShayariCategory.ROMANTIC
    private var selectedPoetryCategoryId: String? = PoetryQuotesCatalog.categories.first().id
    private var usePoetryEnglish: Boolean = false
    private var selectedDualSectionId: String = BanglaRomanShayariCatalog.sections.first().id
    private var useQuickReplyTab: Boolean = false
    private var useRomanizedShayari: Boolean = false
    private var hasManualScriptToggle: Boolean = false
    private var dualShayariVisibleLimit: Int = 30
    private var generatedAiResult: GeneratedShayariResult? = null
    private var expandedShayariIndex: Int? = null
    private var aiTopicDraft: String = ""
    private var isAiTopicTypingMode: Boolean = false
    private var aiGenerationSeed: Int = 0

    private var lastSpaceTapTimeMs: Long = 0L
    private var emojiBackspaceHoldStartMs: Long = 0L
    private var micLockTriggeredDuringPress: Boolean = false
    private var micWasListeningOnDown: Boolean = false
    private var latestVoiceState = OnlineVoiceTypingController.VoiceListeningState()
    private var hasActiveVoiceComposing: Boolean = false
    private val banglishRawBengaliBuffer = StringBuilder()
    private var banglishWordPrefixContext: String = ""
    private var isGeneratingSticker: Boolean = false
    private var bengaliTypeface: Typeface? = null

    // Zero-lag typing caches & background jobs
    private var lastVipSyncMs: Long = 0L
    private var suggestionJob: Job? = null
    private val suggestionRequestSeq = AtomicLong(0L)
    @Volatile
    private var currentFieldPrivacyPolicy = InputPrivacyGuard.FieldPrivacyPolicy()
    private var spellCheckerBridge: AndroidSpellCheckerBridge? = null
    private var lastRenderedSuggestions: List<String> = emptyList()
    private var latestSuggestionTokenLength: Int = 0
    private var lastRenderedVipState: Boolean? = null
    private var lastRenderedSmartEnabled: Boolean? = null
    private var lastRenderedBanglaChipLabel: String = ""
    private var lastRenderedLangId: String = ""
    private var lastRenderedFontId: String = ""
    private var lastRenderedScreenshotUri: String = ""
    private var lastRenderedFreshPasteClip: String = ""
    private var lastRenderedSuggestedEmojis: List<String> = emptyList()
    private var lastRenderedUndoText: String = ""
    private var isLauncherOpen: Boolean = false
    private var hasActiveTypingInField: Boolean = false
    private var lastRenderedToolbarMode: SmartToolbarContentMode? = null
    private var activeSmartClipCandidate: SmartClipPopupCandidate? = null
    private val dismissedSmartClipKeys = linkedSetOf<String>()
    private var screenshotThumbCacheUri: String? = null
    private var screenshotThumbCacheBitmap: Bitmap? = null
    private var isSpaceCursorLoupeActive: Boolean = false
    private var isCursorLoupeShownOrEntering: Boolean = false
    private var lastSpaceCursorDragOffsetX: Float = 0f
    private val spaceCursorEngine = SpacebarPrecisionCursorEngine()
    private var spaceCursorWindowStart: Int = 0
    private var spaceCursorUsesExtractedSelection: Boolean = false
    private var spaceCursorLastAppliedWindowOffset: Int = 0
    private var spaceCursorFallbackLastOffset: Int = 0

    private val smartDeletionTracker = SmartDeletionTracker()
    private val emojiBackspaceTapDetector = BackspaceDoubleTapDetector()

    private val autoHideAllClearRunnable = Runnable {
        dismissAllClearPopup()
    }

    private fun activeFontId(): String {
        return StylishFontEngine.defaultFontIdForLanguage(currentSettings.activeLanguageId)
    }

    private enum class OverlayMode { NONE, CLIPBOARD, EMOJI, STICKER_SELECTOR, AI_HUB, SETTINGS }

    private val emojiBackspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isEmojiBackspaceRepeating) return
            val heldMs = SystemClock.uptimeMillis() - emojiBackspaceHoldStartMs
            emojiBackspaceTapDetector.onBackspaceHoldRepeat()
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "DEL"
            )
            if (heldMs >= BACKSPACE_WORD_ACCEL_MS) {
                handleDeletePreviousWord()
                uiHandler.postDelayed(this, BACKSPACE_WORD_INTERVAL_MS)
            } else {
                handleBackspace()
                uiHandler.postDelayed(this, BACKSPACE_CHAR_INTERVAL_MS)
            }
        }
    }

    private val micHoldLockRunnable = Runnable {
        FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
            if (!micWasListeningOnDown && isTypingWindowVisible) {
                micLockTriggeredDuringPress = true
                runCatching { btnMic?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                runCatching { feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true) }
                startVoiceTyping(lockedContinuous = true)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { AntiTamperGuard.verifyOrTerminate(this) }
        runCatching {
            preferencesRepository = KeyboardPreferencesRepository.getInstance(applicationContext)
            languagePackManager = LanguagePackManager.getInstance(applicationContext)
            customBackgroundManager = CustomBackgroundManager.getInstance(applicationContext)
            trialLicenseManager = TrialLicenseManager.getInstance(applicationContext)
            clipboardManager = ClipboardHistoryManager.getInstance(applicationContext)
            feedbackEngine = MechanicalFeedbackEngine(applicationContext)
            EmojiCompatHelper.ensureInitialized(applicationContext)
            emojiUsageManager = EmojiUsageManager.getInstance(applicationContext)
            currentSettings = runCatching { preferencesRepository.getCachedSettingsSnapshot() }.getOrElse { KeyboardSettings() }
            runCatching { feedbackEngine.preloadProfile(currentSettings.switchSound) }
            currentPhotoTheme = runCatching { customBackgroundManager.reloadFromPrefs() }.getOrElse { CustomPhotoTheme() }
            currentLicenseState = runCatching { trialLicenseManager.refreshState() }.getOrElse { LicenseUiState() }
            runCatching { PremiumStickerPrefs.ensureLoaded(applicationContext) }

            bengaliTypeface = runCatching {
                ResourcesCompat.getFont(applicationContext, R.font.noto_sans_bengali)
            }.getOrNull()
            runCatching {
                spellCheckerBridge = AndroidSpellCheckerBridge(applicationContext) {
                    uiHandler.post { refreshSuggestions() }
                }.apply { attach(java.util.Locale.ENGLISH) }
            }
        }.onFailure {
            com.example.security.StartupRecoveryTracker.recordRecovery(
                component = "Keyboard Service",
                userFriendlyReason = "Initialized keyboard engine with safe defaults."
            )
        }

        serviceScope.launch(Dispatchers.IO) {
            runCatching {
                SmartWordPredictor.init(applicationContext)
                SmartWordPredictor.setPersonalLearningEnabled(currentSettings.personalLearningEnabled)
            }
            runCatching {
                val synced = trialLicenseManager.syncNowOnLaunchOrServiceStart()
                withContext(Dispatchers.Main) {
                    currentLicenseState = synced
                    syncTrialVisualStateFromService(synced)
                    applyTrialLockState()
                }
            }
        }

        voiceController = OnlineVoiceTypingController(
            context = this,
            onStateChanged = { state ->
                latestVoiceState = state
                FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi { renderVoiceState(state) }
            },
            onPartialText = { partial ->
                FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
                    if (partial.isNotBlank()) {
                        hasActiveTypingInField = true
                        setLauncherOpenState(open = false, animated = false)
                        clearBanglishBuffer(finishComposing = false)
                        val cleanPartial = if (currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
                            BengaliTransliterator.containsBengaliScript(partial)
                        ) {
                            BengaliTransliterator.transliterate(partial, capitalizeSentences = true)
                        } else {
                            partial
                        }
                        withSafeInputConnection { ic ->
                            hasActiveVoiceComposing = true
                            ic.setComposingText(cleanPartial, 1)
                        }
                        refreshSuggestions()
                    }
                }
            },
            onFinalText = { spokenText ->
                FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
                    hasActiveVoiceComposing = false
                    clearBanglishBuffer(finishComposing = false)
                    val langId = currentSettings.activeLanguageId
                    val rawSpoken = if (langId == LanguageCatalog.BANGLISH_ID &&
                        BengaliTransliterator.containsBengaliScript(spokenText)
                    ) {
                        BengaliTransliterator.transliterate(spokenText, capitalizeSentences = true)
                    } else {
                        spokenText
                    }.trim()
                    val cleanSpoken = if (currentSettings.voiceAutoPunctuation) {
                        if (rawSpoken.isNotEmpty() && rawSpoken.last() !in charArrayOf('.', '!', '?', '।', ',', ';', ':')) {
                            val punct = if (langId == "bn" || langId == "hi") "।" else "."
                            "$rawSpoken$punct"
                        } else {
                            rawSpoken
                        }
                    } else {
                        rawSpoken.trimEnd('.', '।', ',', ';', ':')
                    }
                    if (cleanSpoken.isNotEmpty()) {
                        val privacy = currentFieldPrivacyPolicy
                        if (currentSettings.smartSuggestionsEnabled &&
                            currentSettings.personalLearningEnabled &&
                            !privacy.blockPersonalLearningWrite
                        ) {
                            FullAndFinalVoiceAndKeyboardEngine.safeRunBackground {
                                SmartWordPredictor.learnFromCompletedInput(
                                    context = applicationContext,
                                    textBeforeCursor = cleanSpoken,
                                    languageId = langId,
                                    isSensitiveContext = false
                                )
                            }
                        }
                        handleCommitText("$cleanSpoken ")
                    }
                }
            },
            onAudioAmplitudeChanged = { amplitude ->
                FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
                    voiceCapsuleOverlay?.updateAudioAmplitude(amplitude)
                }
            }
        )

        serviceScope.launch {
            runCatching { preferencesRepository.ensureSoundDefaultMigrated() }
        }

        serviceScope.launch {
            runCatching {
                preferencesRepository.settingsFlow.collect { latest ->
                    currentSettings = latest
                    SmartWordPredictor.setPersonalLearningEnabled(latest.personalLearningEnabled)
                    applySettingsToViews(latest)
                }
            }
        }

        if (::emojiUsageManager.isInitialized) {
            serviceScope.launch {
                runCatching {
                    emojiUsageManager.usageState.collect {
                        if (activeOverlay == OverlayMode.EMOJI && selectedEmojiTabIndex == 0 && emojiSearchQuery.isBlank()) {
                            renderEmojiSections(scrollToTop = false)
                        }
                        if (activeOverlay == OverlayMode.SETTINGS) {
                            imeKeyboardSettingsController?.render(currentSettings)
                        }
                    }
                }
            }
        }

        serviceScope.launch {
            runCatching {
                languagePackManager.downloadedFiles.collect {
                    applySettingsToViews(currentSettings)
                }
            }
        }

        serviceScope.launch {
            runCatching {
                customBackgroundManager.theme.collect { photoTheme ->
                    currentPhotoTheme = photoTheme
                    keyboardView?.updatePhotoTheme(photoTheme)
                }
            }
        }

        serviceScope.launch {
            runCatching {
                trialLicenseManager.licenseState.collect { state ->
                    currentLicenseState = state
                    syncTrialVisualStateFromService(state)
                    applyTrialLockState()
                }
            }
        }

        serviceScope.launch {
            runCatching {
                clipboardManager.clips.collect { snippets ->
                    renderClipboardSnippets(snippets)
                }
            }
        }

        serviceScope.launch {
            runCatching {
                clipboardManager.hasFreshTextClip.collect { isFresh ->
                    if (isFresh) {
                        hasActiveTypingInField = false
                        setLauncherOpenState(open = false, animated = false)
                    }
                    refreshSuggestions(immediate = true)
                }
            }
        }

        serviceScope.launch {
            runCatching {
                clipboardManager.latestScreenshotClip.collect { clip ->
                    if (clip != null) {
                        hasActiveTypingInField = false
                        setLauncherOpenState(open = false, animated = false)
                    }
                    refreshSuggestions(immediate = true)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        imeRootView = root
        lastAdaptiveFingerprint = null
        root.addOnLayoutChangeListener(imeRootLayoutChangeListener)

        imeKeyboardContainer = root.findViewById(R.id.imeKeyboardContainer)
        topBarContainer = root.findViewById(R.id.topBarContainer)
        minimalToolbarRow = root.findViewById(R.id.minimalToolbarRow)
        dynamicCenterArea = root.findViewById(R.id.dynamicCenterArea)
        micSlotContainer = root.findViewById(R.id.micSlotContainer)
        topBarScroll = root.findViewById(R.id.topBarScroll)
        topBar = root.findViewById(R.id.topBar)
        styleTopToolbar(topBar)
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        imeKeyboardContainer?.let { container ->
            ViewCompat.setOnApplyWindowInsetsListener(container) { _, windowInsets ->
                latestRootWindowInsets = windowInsets
                val navInsets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
                )
                navBarBottomInsetPx = navInsets.bottom
                updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
                windowInsets
            }
            ViewCompat.requestApplyInsets(container)
        }
        voiceCapsuleOverlay = root.findViewById(R.id.voiceCapsuleOverlay)
        voiceCapsuleOverlay?.onExpansionProgressListener = { progress ->
            minimalToolbarRow?.alpha = (1f - progress * 1.65f).coerceIn(0f, 1f)
            minimalToolbarRow?.translationX = 0f
        }
        voiceCapsuleOverlay?.onToggleVoiceClick = {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            stopVoiceTyping()
        }
        minimalToolbarRow?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            syncVoiceCapsuleMicAnchor()
        }
        tvBrandSignature = root.findViewById(R.id.tvBrandSignature)
        styleBrandSignatureBadge(tvBrandSignature)
        voiceBar = root.findViewById(R.id.voiceBar)
        tvVoiceLangBadge = root.findViewById(R.id.tvVoiceLangBadge)
        tvVoiceStatus = root.findViewById(R.id.tvVoiceStatus)
        btnVoiceStop = root.findViewById(R.id.btnVoiceStop)
        aiTopicTypingBar = root.findViewById(R.id.aiTopicTypingBar)
        tvAiTopicDraft = root.findViewById(R.id.tvAiTopicDraft)
        btnAiTopicGenerateNow = root.findViewById(R.id.btnAiTopicGenerateNow)
        btnAiTopicCancel = root.findViewById(R.id.btnAiTopicCancel)
        stickerSearchTypingBar = root.findViewById(R.id.stickerSearchTypingBar)
        tvStickerSearchDraft = root.findViewById(R.id.tvStickerSearchDraft)
        btnStickerSearchDone = root.findViewById(R.id.btnStickerSearchDone)
        btnStickerSearchCancel = root.findViewById(R.id.btnStickerSearchCancel)
        emojiSearchTypingBar = root.findViewById(R.id.emojiSearchTypingBar)
        tvEmojiSearchDraft = root.findViewById(R.id.tvEmojiSearchDraft)
        btnEmojiSearchDone = root.findViewById(R.id.btnEmojiSearchDone)
        btnEmojiSearchCancel = root.findViewById(R.id.btnEmojiSearchCancel)
        suggestionRowContainer = root.findViewById(R.id.suggestionRowContainer)
        suggestionBar = root.findViewById(R.id.suggestionBar)
        suggestionContainer = root.findViewById(R.id.suggestionContainer)
        btnInlineAllClear = root.findViewById(R.id.btnInlineAllClear)
        styleAllClearPill(btnInlineAllClear)
        btnInlineAllClear?.visibility = View.GONE
        btnInlineAllClear?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "CLEAR_ALL"
            )
            handleClearAllInputText()
        }
        styleVoiceStatusBar()
        styleAiTopicTypingBar()
        styleStickerSearchTypingBar()
        styleEmojiSearchTypingBar()

        btnLauncher = root.findViewById(R.id.btnLauncher)
        btnEmoji = root.findViewById(R.id.btnEmoji)
        btnSticker = root.findViewById(R.id.btnSticker)
        btnClipboard = root.findViewById(R.id.btnClipboard)
        btnLauncherCopy = root.findViewById(R.id.btnLauncherCopy)
        btnMic = root.findViewById(R.id.btnMic)
        btnKeyboardSettings = root.findViewById(R.id.btnKeyboardSettings)
        btnAiHub = root.findViewById(R.id.btnAiHub)

        originLauncherAnimator = com.example.ui.views.OriginLauncherToolbarAnimator(
            context = this,
            btnLauncher = btnLauncher,
            topBarScroll = topBarScroll,
            topBar = topBar as? ViewGroup,
            dynamicCenterArea = dynamicCenterArea,
            onClosedSettled = {
                refreshSuggestions(immediate = true)
            }
        )
        setLauncherOpenState(open = false, animated = false)

        btnLauncher?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            val currentlyOpenOrOpening = originLauncherAnimator?.isOpenOrOpening() ?: isLauncherOpen
            toggleLauncher(!currentlyOpenOrOpening, animated = true)
        }
        btnLauncherCopy?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = true)
            handleCopySelectionOrAll()
        }
        tvBrandSignature?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = true)
            handleOpenThemeCustomizer()
        }
        btnKeyboardSettings?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = false)
            isAiTopicTypingMode = false
            isStickerSearchTypingMode = false
            isEmojiSearchTypingMode = false
            setOverlay(if (activeOverlay == OverlayMode.SETTINGS) OverlayMode.NONE else OverlayMode.SETTINGS)
        }

        clipboardPanel = root.findViewById(R.id.clipboardPanel)
        clipboardContainer = root.findViewById(R.id.clipboardContainer)
        tvClipboardEmpty = root.findViewById(R.id.tvClipboardEmpty)
        tvClipboardAutoShotHint = root.findViewById(R.id.tvClipboardAutoShotHint)
        btnClipboardPickImage = root.findViewById(R.id.btnClipboardPickImage)
        val btnClipboardClear: Button? = root.findViewById(R.id.btnClipboardClear)
        val btnClipboardClose: Button? = root.findViewById(R.id.btnClipboardClose)

        aiHubPanel = root.findViewById(R.id.aiHubPanel)
        tvAiTopicBox = root.findViewById(R.id.tvAiTopicBox)
        btnAiGenerate = root.findViewById(R.id.btnAiGenerate)
        btnAiHubClose = root.findViewById(R.id.btnAiHubClose)
        aiCategoryTabs = root.findViewById(R.id.aiCategoryTabs)
        aiQuickTopicsContainer = root.findViewById(R.id.aiQuickTopicsContainer)
        aiShayariScroll = root.findViewById(R.id.aiShayariScroll)
        aiShayariContainer = root.findViewById(R.id.aiShayariContainer)
        styleAiHubChrome()

        stickerPanel = root.findViewById(R.id.stickerPanel)
        tvStickerPhrasePreview = root.findViewById(R.id.tvStickerPhrasePreview)
        stickerSearchTrigger = root.findViewById(R.id.stickerSearchTrigger)
        tvStickerSearchLabel = root.findViewById(R.id.tvStickerSearchLabel)
        btnStickerSearchClear = root.findViewById(R.id.btnStickerSearchClear)
        btnStickerAdd = root.findViewById(R.id.btnStickerAdd)
        stickerCategoryTabs = root.findViewById(R.id.stickerCategoryTabs)
        stickerGridView = root.findViewById(R.id.stickerGridView)
        tvStickerEmpty = root.findViewById(R.id.tvStickerEmpty)
        stickerCustomScroll = root.findViewById(R.id.stickerCustomScroll)
        stickerStyleGridContainer = root.findViewById(R.id.stickerStyleGridContainer)
        stickerPreviewOverlay = root.findViewById(R.id.stickerPreviewOverlay)
        ivStickerPreview = root.findViewById(R.id.ivStickerPreview)
        tvStickerPreviewTitle = root.findViewById(R.id.tvStickerPreviewTitle)
        tvStickerPreviewSubtitle = root.findViewById(R.id.tvStickerPreviewSubtitle)
        btnStickerPreviewFav = root.findViewById(R.id.btnStickerPreviewFav)
        btnStickerPreviewSend = root.findViewById(R.id.btnStickerPreviewSend)
        btnStickerPreviewClose = root.findViewById(R.id.btnStickerPreviewClose)
        styleStickerAddButton(btnStickerAdd)
        styleStickerSearchTrigger()
        styleStickerPreviewOverlay()
        stickerSearchTrigger?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            enterStickerSearchTypingMode()
        }
        btnStickerSearchClear?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "CLEAR"
            )
            stickerSearchQuery = ""
            refreshStickerSearchDraftViews()
            populateStickerStyleSelector(scrollToTop = true)
        }
        btnStickerSearchDone?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isStickerSearchTypingMode = false
            populateStickerStyleSelector(scrollToTop = true)
            setOverlay(OverlayMode.STICKER_SELECTOR)
        }
        btnStickerSearchCancel?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isStickerSearchTypingMode = false
            setOverlay(OverlayMode.STICKER_SELECTOR)
        }
        btnStickerAdd?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            launchCustomStickerPicker()
        }
        val btnStickerClose: Button? = root.findViewById(R.id.btnStickerClose)
        btnStickerClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            closeStickerPreviewOverlay()
            setOverlay(OverlayMode.NONE)
        }
        btnStickerPreviewClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            closeStickerPreviewOverlay()
        }
        btnStickerPreviewFav?.setOnClickListener {
            val target = previewingStickerItem ?: return@setOnClickListener
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            togglePremiumStickerFavorite(target)
            updateStickerPreviewOverlayFavoriteButton(target)
        }
        btnStickerPreviewSend?.setOnClickListener {
            val target = previewingStickerItem ?: return@setOnClickListener
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
            sendPremiumSticker(target)
        }

        emojiPanel = root.findViewById(R.id.emojiPanel)
        emojiSearchTrigger = root.findViewById(R.id.emojiSearchTrigger)
        tvEmojiSearchLabel = root.findViewById(R.id.tvEmojiSearchLabel)
        btnEmojiSearchClear = root.findViewById(R.id.btnEmojiSearchClear)
        btnEmojiSkinTone = root.findViewById(R.id.btnEmojiSkinTone)
        emojiSkinToneBar = root.findViewById(R.id.emojiSkinToneBar)
        emojiSkinToneContainer = root.findViewById(R.id.emojiSkinToneContainer)
        emojiCategoryScroll = root.findViewById(R.id.emojiCategoryScroll)
        emojiCategoryTabs = root.findViewById(R.id.emojiCategoryTabs)
        emojiGridScroll = root.findViewById(R.id.emojiGridScroll)
        emojiSectionsContainer = root.findViewById(R.id.emojiSectionsContainer)
        tvEmojiEmpty = root.findViewById(R.id.tvEmojiEmpty)
        tvEmojiCategoryTitle = root.findViewById(R.id.tvEmojiCategoryTitle)
        btnEmojiClose = root.findViewById(R.id.btnEmojiClose)
        btnEmojiBackspace = root.findViewById(R.id.btnEmojiBackspace)
        styleEmojiPanelChrome()

        emojiSearchTrigger?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            enterEmojiSearchTypingMode()
        }
        btnEmojiSearchClear?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "CLEAR"
            )
            emojiSearchQuery = ""
            refreshEmojiSearchViews()
            renderEmojiSections(scrollToTop = true)
        }
        btnEmojiSearchDone?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isEmojiSearchTypingMode = false
            setOverlay(OverlayMode.EMOJI)
        }
        btnEmojiSearchCancel?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isEmojiSearchTypingMode = false
            setOverlay(OverlayMode.EMOJI)
        }
        btnEmojiSkinTone?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isEmojiSkinToneBarExpanded = !isEmojiSkinToneBarExpanded
            emojiSkinToneBar?.visibility = if (isEmojiSkinToneBarExpanded) View.VISIBLE else View.GONE
            if (isEmojiSkinToneBarExpanded) {
                renderEmojiSkinToneStrip()
            }
        }

        keyboardSettingsPanel = root.findViewById(R.id.keyboardSettingsPanel)
        imeKbSettingsScroll = root.findViewById(R.id.imeKbSettingsScroll)
        imeKbSettingsContainer = root.findViewById(R.id.imeKbSettingsContainer)
        val btnImeKbSettingsBack: View? = root.findViewById(R.id.btnImeKbSettingsBack)
        val btnImeKbSettingsClose: View? = root.findViewById(R.id.btnImeKbSettingsClose)
        btnImeKbSettingsBack?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            setOverlay(OverlayMode.NONE)
        }
        btnImeKbSettingsClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            setOverlay(OverlayMode.NONE)
        }
        val settingsContainer = imeKbSettingsContainer
        if (settingsContainer != null && ::emojiUsageManager.isInitialized) {
            imeKeyboardSettingsController = ImeKeyboardSettingsController(
                context = this,
                container = settingsContainer,
                scope = serviceScope,
                preferencesRepository = preferencesRepository,
                emojiUsageManager = emojiUsageManager,
                clipboardManager = clipboardManager,
                feedbackEngine = feedbackEngine,
                onRequestThemeCustomizer = { handleOpenThemeCustomizer() },
                onRequestLanguagesSetup = { handleOpenSettings() },
                onRequestMicPermission = { launchAudioPermissionRequest() },
                onRequestScreenshotPermission = { handleRequestScreenshotPermission() },
                onSelectLanguageImmediate = { langId -> selectLanguageFromSettings(langId) },
                onRefreshEmojiPanel = { setupEmojiPanel() },
                onClosePanel = { setOverlay(OverlayMode.NONE) }
            )
        }

        val rgbView = root.findViewById<RgbKeyboardView>(R.id.rgbKeyboardView)
        keyboardView = rgbView
        rgbView.setTouchResponseBlocked(true)
        floatingAllClearPopup = root.findViewById(R.id.floatingAllClearPopup)
        styleAllClearPill(floatingAllClearPopup)
        floatingAllClearPopup?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "CLEAR_ALL"
            )
            handleClearAllInputText()
        }

        smartClipPopup = root.findViewById(R.id.smartClipPopup)
        smartClipThumbContainer = root.findViewById(R.id.smartClipThumbContainer)
        ivSmartClipIcon = root.findViewById(R.id.ivSmartClipIcon)
        tvSmartClipFallbackBadge = root.findViewById(R.id.tvSmartClipFallbackBadge)
        ivSmartClipTypeIcon = root.findViewById(R.id.ivSmartClipTypeIcon)
        tvSmartClipLabel = root.findViewById(R.id.tvSmartClipLabel)
        btnSmartClipClose = root.findViewById(R.id.btnSmartClipClose)
        styleSmartClipPopupViews()
        smartClipPopup?.setOnClickListener {
            handleSmartClipPopupTap()
        }
        btnSmartClipClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            dismissOneTimeClipChips()
            refreshSuggestions(immediate = true)
        }

        cursorZoomLoupe = root.findViewById(R.id.cursorZoomLoupe)

        trialLockPanel = root.findViewById(R.id.trialLockPanel)
        tvImeLockDeviceId = root.findViewById(R.id.tvImeLockDeviceId)
        val btnImeUnlockNow: Button? = root.findViewById(R.id.btnImeUnlockNow)
        tvImeLockDeviceId?.text = "Device ID: ${trialLicenseManager.deviceId}"
        btnImeUnlockNow?.setOnClickListener {
            handleOpenUnlockScreen()
        }

        rgbView.onKeyAction = { key ->
            when {
                isAiTopicTypingMode -> handleAiTopicKeyInput(key)
                isStickerSearchTypingMode -> handleStickerSearchKeyInput(key)
                isEmojiSearchTypingMode -> handleEmojiSearchKeyInput(key)
                else -> when (key) {
                    "DEL" -> handleBackspace()
                    "ENTER" -> handleEnter()
                    " " -> handleSpace()
                    else -> handleCommitText(StylishFontEngine.transformKeyOutput(key, activeFontId()))
                }
            }
        }
        rgbView.onDeleteWordAction = {
            when {
                isAiTopicTypingMode -> handleAiTopicKeyInput("DEL")
                isStickerSearchTypingMode -> handleStickerSearchKeyInput("DEL")
                isEmojiSearchTypingMode -> handleEmojiSearchKeyInput("DEL")
                else -> handleDeletePreviousWord()
            }
        }
        rgbView.onBackspaceQuickDoubleTap = {
            if (!isAiTopicTypingMode && !isStickerSearchTypingMode && !isEmojiSearchTypingMode) {
                showAllClearPopupIfTextExists(fromEmojiPanel = false)
            }
        }
        rgbView.onNonBackspaceKeyDown = {
            dismissAllClearPopup()
        }
        rgbView.onCursorMove = { steps ->
            dismissAllClearPopup()
            if (!isAiTopicTypingMode && !isStickerSearchTypingMode && !isEmojiSearchTypingMode) handleCursorMove(steps)
        }
        rgbView.onSpaceCursorSessionChanged = { active, touchX, viewWidthPx, density ->
            if (active) {
                startSpaceCursorSession(touchX, viewWidthPx, density)
            } else {
                finishSpaceCursorSession(touchX, viewWidthPx)
            }
        }
        rgbView.onSpaceCursorDragPosition = { touchX, viewWidthPx, density, uptimeMs ->
            updateSpaceCursorDrag(touchX, viewWidthPx, density, uptimeMs)
        }
        rgbView.onSpaceCursorDragChanged = { dragging, offsetX ->
            lastSpaceCursorDragOffsetX = offsetX
            if (!dragging && !spaceCursorEngine.isActive) {
                updateCursorZoomLoupe(false, 0f)
            }
        }
        rgbView.onKeyFeedback = { isModifier ->
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier)
        }
        rgbView.onKeySoundFeedback = { soundType, rawKey ->
            feedbackEngine.triggerKeyFeedback(
                settings = currentSettings,
                isModifier = soundType == com.example.engine.KeySoundType.MODIFIER,
                isDeleteKey = soundType == com.example.engine.KeySoundType.DELETE,
                soundType = soundType,
                rawKey = rawKey
            )
        }
        rgbView.onDeleteKeyFeedback = {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "DEL"
            )
        }
        rgbView.onLanguageToggleRequested = {
            handleToggleLanguage()
        }
        rgbView.onEmojiOpenRequested = {
            isAiTopicTypingMode = false
            isStickerSearchTypingMode = false
            isEmojiSearchTypingMode = false
            setOverlay(OverlayMode.EMOJI)
        }
        rgbView.onNumberPadChanged = { active ->
            isNumberPadActive = active
            updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
            updateToolbarTints()
        }
        rgbView.onSymbolsModeChanged = { _ ->
            updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
        }

        // 1. Emoji (😊) -> Complete Modern 9-Category Unicode Emoji Library
        btnEmoji?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = false)
            isAiTopicTypingMode = false
            isStickerSearchTypingMode = false
            if (isEmojiSearchTypingMode) {
                isEmojiSearchTypingMode = false
                setOverlay(OverlayMode.EMOJI)
            } else {
                setOverlay(if (activeOverlay == OverlayMode.EMOJI) OverlayMode.NONE else OverlayMode.EMOJI)
            }
        }

        // 1.5 Social Stickers -> Pick & Send Stickers to WhatsApp / Messenger / Telegram
        btnSticker?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = false)
            isAiTopicTypingMode = false
            isEmojiSearchTypingMode = false
            if (isStickerSearchTypingMode) {
                isStickerSearchTypingMode = false
                populateStickerStyleSelector(scrollToTop = true)
                setOverlay(OverlayMode.STICKER_SELECTOR)
            } else if (activeOverlay == OverlayMode.STICKER_SELECTOR) {
                setOverlay(OverlayMode.NONE)
            } else {
                openStickerPickerFromToolbar()
            }
        }

        // 2. Clipboard (📋) -> Clipboard History Manager
        btnClipboard?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = false)
            isAiTopicTypingMode = false
            isStickerSearchTypingMode = false
            isEmojiSearchTypingMode = false
            FinalKeyboardAndAdsFix.runSmoothBackground {
                clipboardManager.captureCurrentPrimaryClip()
            }
            setOverlay(if (activeOverlay == OverlayMode.CLIPBOARD) OverlayMode.NONE else OverlayMode.CLIPBOARD)
        }

        // 3. Voice Mic -> Tap (< 600ms) for single-sentence voice typing, Hold (>= 600ms) for Hands-Free Continuous Lock
        btnMic?.setOnTouchListener { v, event ->
            runCatching {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        if (isLauncherOpen) {
                            setLauncherOpenState(open = false, animated = false)
                            updateToolbarTints()
                        }
                        isAiTopicTypingMode = false
                        isStickerSearchTypingMode = false
                        isEmojiSearchTypingMode = false
                        micLockTriggeredDuringPress = false
                        micWasListeningOnDown = ::voiceController.isInitialized && voiceController.isCurrentlyListening()
                        uiHandler.removeCallbacks(micHoldLockRunnable)
                        if (!micWasListeningOnDown && currentSettings.voiceContinuousLockEnabled) {
                            uiHandler.postDelayed(micHoldLockRunnable, VOICE_LOCK_HOLD_MS)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                        uiHandler.removeCallbacks(micHoldLockRunnable)
                        v.performClick()
                        if (micWasListeningOnDown) {
                            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                            stopVoiceTyping()
                        } else if (!micLockTriggeredDuringPress) {
                            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                            startVoiceTyping(lockedContinuous = false)
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                        uiHandler.removeCallbacks(micHoldLockRunnable)
                        true
                    }
                    else -> false
                }
            }.getOrDefault(true)
        }

        // 5. Single Unified ✨ AI Hub Button (Respects remote aiHub free/device overrides)
        btnAiHub?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            toggleLauncher(false, animated = false)
            val latestLicense = trialLicenseManager.refreshState()
            currentLicenseState = latestLicense
            if (!isAiHubAllowed(latestLicense)) {
                handleOpenUnlockScreen()
                return@setOnClickListener
            }
            isStickerSearchTypingMode = false
            isEmojiSearchTypingMode = false
            if (isAiTopicTypingMode) {
                isAiTopicTypingMode = false
                setOverlay(OverlayMode.AI_HUB)
            } else {
                setOverlay(if (activeOverlay == OverlayMode.AI_HUB) OverlayMode.NONE else OverlayMode.AI_HUB)
            }
        }

        tvAiTopicBox?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            enterAiTopicTypingMode()
        }

        btnAiGenerate?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            triggerAiShayariGeneration()
        }

        btnAiHubClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isAiTopicTypingMode = false
            setOverlay(OverlayMode.NONE)
        }

        btnAiTopicGenerateNow?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isAiTopicTypingMode = false
            triggerAiShayariGeneration()
            setOverlay(OverlayMode.AI_HUB)
        }

        btnAiTopicCancel?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            isAiTopicTypingMode = false
            setOverlay(OverlayMode.AI_HUB)
        }

        btnVoiceStop?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            if (hasActiveVoiceComposing) {
                withSafeInputConnection { ic ->
                    ic.setComposingText("", 1)
                    ic.finishComposingText()
                }
                hasActiveVoiceComposing = false
            }
            stopVoiceTyping()
            refreshSuggestions()
        }

        btnClipboardPickImage?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            launchManualImagePicker()
        }
        tvClipboardAutoShotHint?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            launchManualImagePicker()
        }
        btnClipboardClear?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(
                currentSettings,
                isModifier = true,
                isDeleteKey = true,
                soundType = com.example.engine.KeySoundType.DELETE,
                rawKey = "CLEAR_ALL"
            )
            clipboardManager.clearAll()
        }
        btnClipboardClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            setOverlay(OverlayMode.NONE)
        }

        btnEmojiClose?.setOnClickListener {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            setOverlay(OverlayMode.NONE)
        }

        btnEmojiBackspace?.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val nowDelMs = SystemClock.uptimeMillis()
                    val isQuickDoubleTap = emojiBackspaceTapDetector.onBackspaceDown(nowDelMs)
                    handleBackspace()
                    feedbackEngine.triggerKeyFeedback(
                        currentSettings,
                        isModifier = true,
                        isDeleteKey = true,
                        soundType = com.example.engine.KeySoundType.DELETE,
                        rawKey = "DEL"
                    )
                    isEmojiBackspaceRepeating = true
                    emojiBackspaceHoldStartMs = nowDelMs
                    uiHandler.removeCallbacks(emojiBackspaceRepeatRunnable)
                    uiHandler.postDelayed(emojiBackspaceRepeatRunnable, BACKSPACE_INITIAL_DELAY_MS)
                    if (isQuickDoubleTap) {
                        showAllClearPopupIfTextExists(fromEmojiPanel = true)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isEmojiBackspaceRepeating = false
                    uiHandler.removeCallbacks(emojiBackspaceRepeatRunnable)
                    true
                }
                else -> false
            }
        }

        runCatching { setupEmojiPanel() }
        runCatching { setupStickerPanelGrid() }
        runCatching { populateStickerStyleSelector() }
        runCatching { renderAiHubPanel() }
        runCatching { applySettingsToViews(currentSettings) }
        runCatching { rgbView.updatePhotoTheme(currentPhotoTheme) }
        runCatching { renderClipboardSnippets(clipboardManager.clips.value) }
        currentLicenseState = runCatching { trialLicenseManager.refreshState() }.getOrElse { currentLicenseState }
        runCatching { applyTrialLockState() }
        runCatching { updateToolbarTints() }
        runCatching { refreshSuggestions() }

        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        runCatching {
            isTypingWindowVisible = true
            setLauncherOpenState(open = false, animated = false)
            hasActiveTypingInField = false
            lastRenderedToolbarMode = null
            currentFieldPrivacyPolicy = InputPrivacyGuard.evaluateEditorInfo(info)
            clearBanglishBuffer(finishComposing = false)
            smartDeletionTracker.reset()
            emojiBackspaceTapDetector.reset()
            dismissAllClearPopup()
            FinalKeyboardAndAdsFix.runSmoothBackground {
                clipboardManager.pruneExpiredClips()
                clipboardManager.captureCurrentPrimaryClip()
            }
            clipboardManager.startScreenshotObserver()
            clipboardManager.consumePendingManualImageClip()?.let { pickedClip ->
                if (currentInputConnection != null) {
                    handleScreenshotQuickPaste(pickedClip)
                }
            }
            if (com.example.permissions.MicrophonePermissionManager.hasPermission(this)) {
                if (!latestVoiceState.isVisualizerActive) {
                    voiceBar?.setOnClickListener(null)
                    voiceBar?.visibility = View.GONE
                }
            }
            // Fast cached read on main thread; background sync updates UI reactively
            currentLicenseState = trialLicenseManager.refreshState()
            if (!currentLicenseState.isServerVerified || !trialLicenseManager.isFirebaseConnected.value) {
                FinalKeyboardAndAdsFix.runSmoothBackground {
                    trialLicenseManager.syncNowOnLaunchOrServiceStart()
                }
            }
            currentSettings = preferencesRepository.getCachedSettingsSnapshot()
            currentPhotoTheme = customBackgroundManager.reloadFromPrefs()
            val rawInputType = info?.inputType ?: 0
            val inputClass = rawInputType and InputType.TYPE_MASK_CLASS
            val isNumericField = inputClass == InputType.TYPE_CLASS_NUMBER ||
                inputClass == InputType.TYPE_CLASS_PHONE ||
                inputClass == InputType.TYPE_CLASS_DATETIME
            isNumberPadActive = isNumericField
            lastAdaptiveFingerprint = null
            keyboardView?.setActiveLanguage(currentSettings.activeLanguageId)
            keyboardView?.setNumberPadMode(isNumericField)
            applySettingsToViews(currentSettings)
            if (isNumericField && activeOverlay != OverlayMode.NONE) {
                setOverlay(OverlayMode.NONE)
            }
            styleTopToolbar(topBar)
            styleBrandSignatureBadge(tvBrandSignature)
            updateToolbarTints()
            val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            keyboardView?.setSearchAction(actionId == EditorInfo.IME_ACTION_SEARCH)
            keyboardView?.updatePhotoTheme(currentPhotoTheme)
            keyboardView?.updateSettings(currentSettings)
            updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
            keyboardView?.resumeAnimations()
            lastVipSyncMs = SystemClock.uptimeMillis()
            syncTrialVisualStateFromService(currentLicenseState)
            val licenseSnapshot = currentLicenseState
            FinalKeyboardAndAdsFix.runSmoothBackground {
                com.example.notifications.VipNotificationHelper.evaluateAndNotify(applicationContext, licenseSnapshot)
            }
            applyTrialLockState()
            refreshSuggestions(immediate = true)
            if (RgbStickerGenerator.consumeCustomStickerJustAdded(applicationContext)) {
                stickerOpenedFromToolbar = true
                stickerPhraseFromEditor = false
                activeStickerFilter = StickerGalleryFilter.ALL
                stickerSearchQuery = ""
                populateStickerStyleSelector(scrollToTop = true)
                setOverlay(OverlayMode.STICKER_SELECTOR)
            } else if (activeOverlay == OverlayMode.STICKER_SELECTOR) {
                populateStickerStyleSelector()
            }
        }
    }

    private fun syncTrialVisualStateFromService(state: LicenseUiState) {
        if (!state.isDeviceBlocked && isServiceEffectiveVip(state)) {
            serviceScope.launch(Dispatchers.IO) {
                preferencesRepository.resetPostTrialRevertFlag()
                customBackgroundManager.resetPostTrialVisualRevertFlag()
            }
        } else if (state.isFreeStandardMode && !monetizationEngine.isUserVip()) {
            var revertedSettings = currentSettings
            var didModifySettings = false
            if (revertedSettings.effect != RgbEffect.NORMAL_DEFAULT &&
                !isRgbEffectAllowed(revertedSettings.effect, state)
            ) {
                revertedSettings = revertedSettings.copy(effect = RgbEffect.NORMAL_DEFAULT)
                didModifySettings = true
            }
            if (revertedSettings.touchEffect != TouchTypingEffect.NONE &&
                !isTouchEffectAllowed(revertedSettings.touchEffect, state)
            ) {
                revertedSettings = revertedSettings.copy(touchEffect = TouchTypingEffect.NONE)
                didModifySettings = true
            }
            if (didModifySettings) {
                currentSettings = revertedSettings
                keyboardView?.updateSettings(revertedSettings)
            }
            if (!currentPhotoTheme.hasCustomGalleryPhoto && currentPhotoTheme.hasPhoto && currentPhotoTheme.keyboardThemeId <= 0 && !currentPhotoTheme.hasGalleryBackground) {
                val itemId: String = when {
                    !currentPhotoTheme.downloadedThemeId.isNullOrBlank() -> currentPhotoTheme.downloadedThemeId.orEmpty()
                    else -> currentPhotoTheme.presetId.orEmpty()
                }
                if (itemId.isBlank() || !isThemeItemAllowed(itemId, state)) {
                    customBackgroundManager.clearBuiltInPresetOrComboPreservingGalleryPhoto()
                    currentPhotoTheme = customBackgroundManager.getCurrentTheme()
                    keyboardView?.updatePhotoTheme(currentPhotoTheme)
                }
            }
            if (didModifySettings) {
                serviceScope.launch(Dispatchers.IO) {
                    preferencesRepository.updateEffect(revertedSettings.effect)
                    preferencesRepository.updateTouchEffect(revertedSettings.touchEffect)
                }
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        isTypingWindowVisible = true
        setLauncherOpenState(open = false, animated = false)
        if (!latestVoiceState.isVisualizerActive) {
            minimalToolbarRow?.alpha = 1f
            minimalToolbarRow?.translationX = 0f
        }
        styleTopToolbar(topBar)
        styleBrandSignatureBadge(tvBrandSignature)
        updateToolbarTints()
        imeKeyboardContainer?.let { ViewCompat.requestApplyInsets(it) }
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
        keyboardView?.resumeAnimations()
        clipboardManager.startScreenshotObserver()
        if (com.example.permissions.MicrophonePermissionManager.hasPermission(this) && !latestVoiceState.isVisualizerActive) {
            voiceBar?.setOnClickListener(null)
            voiceBar?.visibility = View.GONE
        }
        if (activeOverlay == OverlayMode.SETTINGS) {
            imeKeyboardSettingsController?.render(currentSettings)
        }
        if (RgbStickerGenerator.consumeCustomStickerJustAdded(applicationContext)) {
            stickerOpenedFromToolbar = true
            stickerPhraseFromEditor = false
            activeStickerFilter = StickerGalleryFilter.ALL
            stickerSearchQuery = ""
            populateStickerStyleSelector(scrollToTop = true)
            setOverlay(OverlayMode.STICKER_SELECTOR)
        } else if (activeOverlay == OverlayMode.STICKER_SELECTOR) {
            populateStickerStyleSelector()
        }
        refreshSuggestions(immediate = true)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        isTypingWindowVisible = false
        setLauncherOpenState(open = false, animated = false)
        hasActiveTypingInField = false
        clipboardManager.stopScreenshotObserver()
        isStickerSearchTypingMode = false
        stickerSearchTypingBar?.visibility = View.GONE
        isEmojiSearchTypingMode = false
        emojiSearchTypingBar?.visibility = View.GONE
        closeStickerPreviewOverlay()
        keyboardView?.pauseAnimations()
        isEmojiBackspaceRepeating = false
        emojiBackspaceTapDetector.reset()
        dismissAllClearPopup()
        hideCursorZoomLoupeImmediately()
        voiceCapsuleOverlay?.setAnimationState(OnlineVoiceTypingController.MicAnimationState.MIC_OFF)
        minimalToolbarRow?.alpha = 1f
        minimalToolbarRow?.translationX = 0f
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        uiHandler.removeCallbacks(emojiBackspaceRepeatRunnable)
        uiHandler.removeCallbacks(micHoldLockRunnable)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        if (banglishRawBengaliBuffer.isNotEmpty() &&
            candidatesStart >= 0 &&
            (newSelStart < candidatesStart || newSelEnd > candidatesEnd)
        ) {
            clearBanglishBuffer(finishComposing = true)
        }
        if (isSpaceCursorLoupeActive) {
            return
        }
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        isTypingWindowVisible = false
        setLauncherOpenState(open = false, animated = false)
        hasActiveTypingInField = false
        clipboardManager.stopScreenshotObserver()
        isStickerSearchTypingMode = false
        stickerSearchTypingBar?.visibility = View.GONE
        isEmojiSearchTypingMode = false
        emojiSearchTypingBar?.visibility = View.GONE
        closeStickerPreviewOverlay()
        stopStickerPulseAnimation()
        keyboardView?.pauseAnimations()
        clearBanglishBuffer(finishComposing = true)
        smartDeletionTracker.reset()
        emojiBackspaceTapDetector.reset()
        dismissAllClearPopup()
        hideCursorZoomLoupeImmediately()
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        if (hasActiveVoiceComposing) {
            withSafeInputConnection { it.finishComposingText() }
            hasActiveVoiceComposing = false
        }
        if (::voiceController.isInitialized && voiceController.isCurrentlyListening()) {
            voiceController.stopListening()
        }
        voiceCapsuleOverlay?.setAnimationState(OnlineVoiceTypingController.MicAnimationState.MIC_OFF)
        voiceBar?.visibility = View.GONE
        isEmojiBackspaceRepeating = false
        uiHandler.removeCallbacks(emojiBackspaceRepeatRunnable)
        uiHandler.removeCallbacks(micHoldLockRunnable)
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        val locale = newSubtype?.locale
        if (!locale.isNullOrBlank()) {
            val langId = LanguageCatalog.idFromLocale(locale)
            // Only honor explicit non-English system subtype switches; never let default en_US overwrite Bangla/Banglish/Hindi
            if (langId != LanguageCatalog.ENGLISH_ID &&
                (LanguageCatalog.isBuiltInId(langId) || languagePackManager.isDownloaded(langId)) &&
                langId != currentSettings.activeLanguageId
            ) {
                currentSettings = currentSettings.copy(activeLanguageId = langId)
                keyboardView?.setActiveLanguage(langId)
                updateKeyboardHeightForLanguage(langId)
                serviceScope.launch(Dispatchers.IO) { preferencesRepository.updateActiveLanguage(langId) }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        runCatching {
            lastAdaptiveFingerprint = null
            imeKeyboardContainer?.let { ViewCompat.requestApplyInsets(it) }
            updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
            keyboardView?.requestLayout()
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (isFullscreenMode) {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME
            return
        }
        val container = imeKeyboardContainer ?: return
        if (container.height > 0 && container.isShown) {
            val loc = IntArray(2)
            container.getLocationInWindow(loc)
            val topY = loc[1].coerceAtLeast(0)
            outInsets.contentTopInsets = topY
            outInsets.visibleTopInsets = topY
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_VISIBLE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching {
            if (::clipboardManager.isInitialized) {
                clipboardManager.stopScreenshotObserver()
            }
        }
        stopStickerPulseAnimation()
        stickerCardViews.clear()
        isEmojiBackspaceRepeating = false
        uiHandler.removeCallbacksAndMessages(null)
        serviceScope.cancel()
        runCatching { spellCheckerBridge?.close() }
        spellCheckerBridge = null
        if (::voiceController.isInitialized) {
            voiceController.destroy()
        }
        if (::feedbackEngine.isInitialized) {
            feedbackEngine.release()
        }
        imeRootView?.removeOnLayoutChangeListener(imeRootLayoutChangeListener)
        imeKeyboardContainer?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) }
        imeRootView = null
        latestRootWindowInsets = null
        lastAdaptiveMetrics = null
        lastAdaptiveFingerprint = null
        lastHeightDistributionPlan = null
        lastHeightDiagnosticSignature = null
        imeKeyboardContainer = null
        topBarContainer = null
        minimalToolbarRow = null
        dynamicCenterArea = null
        micSlotContainer = null
        originLauncherAnimator?.detach()
        originLauncherAnimator = null
        topBarScroll = null
        topBar = null
        voiceCapsuleOverlay = null
        tvBrandSignature = null
        voiceBar = null
        tvVoiceLangBadge = null
        tvVoiceStatus = null
        btnVoiceStop = null
        aiTopicTypingBar = null
        tvAiTopicDraft = null
        btnAiTopicGenerateNow = null
        btnAiTopicCancel = null
        stickerSearchTypingBar = null
        tvStickerSearchDraft = null
        btnStickerSearchDone = null
        btnStickerSearchCancel = null
        emojiSearchTypingBar = null
        tvEmojiSearchDraft = null
        btnEmojiSearchDone = null
        btnEmojiSearchCancel = null
        suggestionRowContainer = null
        suggestionBar = null
        suggestionContainer = null
        btnInlineAllClear = null
        keyboardView = null
        floatingAllClearPopup = null
        trialLockPanel = null
        tvImeLockDeviceId = null
        clipboardPanel = null
        clipboardContainer = null
        tvClipboardEmpty = null
        tvClipboardAutoShotHint = null
        btnClipboardPickImage = null
        aiHubPanel = null
        tvAiTopicBox = null
        btnAiGenerate = null
        btnAiHubClose = null
        aiCategoryTabs = null
        aiQuickTopicsContainer = null
        aiShayariScroll = null
        aiShayariContainer = null
        stickerPanel = null
        tvStickerPhrasePreview = null
        stickerSearchTrigger = null
        tvStickerSearchLabel = null
        btnStickerSearchClear = null
        btnStickerAdd = null
        stickerCategoryTabs = null
        stickerGridView = null
        tvStickerEmpty = null
        stickerCustomScroll = null
        stickerStyleGridContainer = null
        stickerPreviewOverlay = null
        ivStickerPreview = null
        tvStickerPreviewTitle = null
        tvStickerPreviewSubtitle = null
        btnStickerPreviewFav = null
        btnStickerPreviewSend = null
        btnStickerPreviewClose = null
        stickerGridAdapter = null
        emojiPanel = null
        emojiSearchTrigger = null
        tvEmojiSearchLabel = null
        btnEmojiSearchClear = null
        btnEmojiSkinTone = null
        emojiSkinToneBar = null
        emojiSkinToneContainer = null
        emojiCategoryScroll = null
        emojiCategoryTabs = null
        emojiGridScroll = null
        emojiSectionsContainer = null
        tvEmojiEmpty = null
        tvEmojiCategoryTitle = null
        btnEmojiClose = null
        btnEmojiBackspace = null
        keyboardSettingsPanel = null
        imeKbSettingsScroll = null
        imeKbSettingsContainer = null
        imeKeyboardSettingsController = null
        btnLauncher = null
        btnEmoji = null
        btnSticker = null
        btnClipboard = null
        btnLauncherCopy = null
        btnMic = null
        btnKeyboardSettings = null
        btnAiHub = null
        smartClipPopup = null
        smartClipThumbContainer = null
        ivSmartClipIcon = null
        tvSmartClipFallbackBadge = null
        ivSmartClipTypeIcon = null
        tvSmartClipLabel = null
        btnSmartClipClose = null
        cursorZoomLoupe = null
    }

    /**
     * Never locks out basic typing! During the 7-day VIP trial or after ₹20 Lifetime VIP unlock,
     * enables Touch Spark RGB, continuous animations, custom photo/banner backgrounds, RGB Stickers,
     * and the unified ✨ AI Shayari & Smart Reply Hub.
     * The glowing "Rakib official" signature badge stays permanently visible and 100% free.
     */
    private fun applyTrialLockState() {
        runCatching {
            trialLockPanel?.visibility = View.GONE
            // Strictly lock Banglish (BN-EN) when not VIP & not ad-claimed: auto-revert to free English typing
            if (!isBanglishAllowed(currentLicenseState) &&
                currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID
            ) {
                currentSettings = currentSettings.copy(activeLanguageId = LanguageCatalog.ENGLISH_ID)
                keyboardView?.setActiveLanguage(LanguageCatalog.ENGLISH_ID)
                updateKeyboardHeightForLanguage(LanguageCatalog.ENGLISH_ID)
                serviceScope.launch(Dispatchers.IO) {
                    runCatching { preferencesRepository.updateActiveLanguage(LanguageCatalog.ENGLISH_ID) }
                }
            }
            if (!isAiHubAllowed(currentLicenseState) &&
                (activeOverlay == OverlayMode.AI_HUB || isAiTopicTypingMode)
            ) {
                isAiTopicTypingMode = false
                activeOverlay = OverlayMode.NONE
                aiHubPanel?.visibility = View.GONE
                aiTopicTypingBar?.visibility = View.GONE
                keyboardView?.visibility = View.VISIBLE
            }
            if (!currentLicenseState.isRgbStickerUnlocked &&
                !stickerOpenedFromToolbar &&
                activeOverlay == OverlayMode.STICKER_SELECTOR
            ) {
                activeOverlay = OverlayMode.NONE
                stickerPanel?.visibility = View.GONE
                keyboardView?.visibility = View.VISIBLE
            }
            val isVipVisuals = true
            val activeKbTheme = activeKbThemeOrNull()
            val boardBgColor = activeKbTheme?.photoPrimaryColor?.toInt() ?: Color.parseColor("#1F2024")
            imeKeyboardContainer?.setBackgroundColor(boardBgColor)
            suggestionRowContainer?.setBackgroundColor(Color.TRANSPARENT)
            suggestionBar?.setBackgroundColor(Color.TRANSPARENT)
            keyboardView?.setVipVisualsEnabled(isVipVisuals)
            keyboardView?.setTouchResponseBlocked(activeKbTheme != null || currentSettings.touchEffect == TouchTypingEffect.NONE)
            keyboardView?.updateSettings(currentSettings)
            styleTopToolbar(topBar)
            updateToolbarTints()
            refreshSuggestions(immediate = true)
        }
    }

    private fun activeKbThemeOrNull(): KeyboardThemeItem? {
        val id = currentPhotoTheme.keyboardThemeId
        if (id <= 0) return null
        val theme = KeyboardThemesCatalog.findById(id) ?: return null
        val vip = isServiceEffectiveVip()
        return if (vip || monetizationEngine.isThemeUnlockValid(MonetizationKeys.studioThemeKey(id), isVip = false)) {
            theme
        } else {
            null
        }
    }

    private fun setOverlay(mode: OverlayMode) {
        activeOverlay = mode
        if (mode != OverlayMode.NONE) {
            setLauncherOpenState(open = false, animated = false)
            isAiTopicTypingMode = false
            isStickerSearchTypingMode = false
            isEmojiSearchTypingMode = false
            hideCursorZoomLoupeImmediately()
            dismissOneTimeClipChips()
            applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        }
        if (mode != OverlayMode.STICKER_SELECTOR) {
            closeStickerPreviewOverlay()
        }
        if (mode != OverlayMode.EMOJI) {
            dismissAllClearPopup()
        }
        trialLockPanel?.visibility = View.GONE
        aiTopicTypingBar?.visibility = if (isAiTopicTypingMode && mode == OverlayMode.NONE) View.VISIBLE else View.GONE
        stickerSearchTypingBar?.visibility = if (isStickerSearchTypingMode && mode == OverlayMode.NONE) View.VISIBLE else View.GONE
        emojiSearchTypingBar?.visibility = if (isEmojiSearchTypingMode && mode == OverlayMode.NONE) View.VISIBLE else View.GONE
        clipboardPanel?.visibility = if (mode == OverlayMode.CLIPBOARD) View.VISIBLE else View.GONE
        if (mode == OverlayMode.CLIPBOARD) {
            clipboardManager.refreshScreenshotPermissionStatus()
            renderClipboardSnippets(clipboardManager.clips.value)
        }
        emojiPanel?.visibility = if (mode == OverlayMode.EMOJI) View.VISIBLE else View.GONE
        stickerPanel?.visibility = if (mode == OverlayMode.STICKER_SELECTOR) View.VISIBLE else View.GONE
        aiHubPanel?.visibility = if (mode == OverlayMode.AI_HUB) View.VISIBLE else View.GONE
        keyboardSettingsPanel?.visibility = if (mode == OverlayMode.SETTINGS) View.VISIBLE else View.GONE
        keyboardView?.visibility = if (mode == OverlayMode.NONE) View.VISIBLE else View.GONE
        if (mode == OverlayMode.EMOJI) {
            setupEmojiPanel()
        }
        if (mode == OverlayMode.SETTINGS) {
            imeKeyboardSettingsController?.render(currentSettings)
        }
        if (mode == OverlayMode.AI_HUB) {
            if (!hasManualScriptToggle) {
                useRomanizedShayari = currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID
            }
            renderAiHubPanel()
        }
        if (mode == OverlayMode.STICKER_SELECTOR) {
            startStickerPulseAnimation()
        } else {
            stopStickerPulseAnimation()
        }
        updateToolbarTints()
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
        if (mode == OverlayMode.NONE) {
            refreshSuggestions(immediate = true)
        }
    }

    private fun updateToolbarTints() {
        val density = resources.displayMetrics.density
        val emojiCyan = Color.parseColor("#00DFFF")
        val stickerPink = Color.parseColor("#FF5CA8")
        val clipElectricBlue = Color.parseColor("#60A5FA")
        val activeCyan = Color.parseColor("#00E5FF")
        val activeGold = Color.parseColor("#F5C84C")
        val activeVoice = Color.parseColor("#34D399")
        val neonPurple = Color.parseColor("#C084FC")
        val tileDarkBg = Color.parseColor("#0D1324")
        val tileRingRadius = 8.5f * density

        val activeKbTheme = activeKbThemeOrNull()
        val themeIconColor = activeKbTheme?.toolbarIconColor?.toInt()
        val themeAccent = activeKbTheme?.accentColor?.toInt()
        val themeTileBg = activeKbTheme?.suggestionBg?.toInt() ?: tileDarkBg
        val themeStroke = activeKbTheme?.keyBorder?.toInt()

        if (originLauncherAnimator == null) {
            btnLauncher?.setColorFilter(
                when {
                    isLauncherOpen -> themeAccent ?: activeCyan
                    themeIconColor != null -> themeIconColor
                    else -> Color.parseColor("#CBD5E1")
                },
                PorterDuff.Mode.SRC_IN
            )
            btnLauncher?.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * density
                setColor(
                    when {
                        isLauncherOpen && themeAccent != null -> androidx.core.graphics.ColorUtils.setAlphaComponent(themeAccent, 48)
                        isLauncherOpen -> Color.parseColor("#13294B")
                        activeKbTheme != null -> themeTileBg
                        else -> Color.parseColor("#10141E")
                    }
                )
                if (isLauncherOpen) {
                    setStroke((1.35f * density).toInt().coerceAtLeast(1), themeAccent ?: activeCyan)
                }
            }
        }

        val emojiActive = activeOverlay == OverlayMode.EMOJI
        if (themeIconColor != null && activeKbTheme != null) {
            btnEmoji?.setColorFilter(if (emojiActive) (themeAccent ?: emojiCyan) else themeIconColor, PorterDuff.Mode.SRC_IN)
        } else {
            btnEmoji?.clearColorFilter()
        }
        btnEmoji?.background = if (emojiActive) {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = tileRingRadius
                setColor(Color.TRANSPARENT)
                setStroke((1.5f * density).toInt().coerceAtLeast(1), themeAccent ?: emojiCyan)
            }
        } else {
            null
        }

        val stickerActive = activeOverlay == OverlayMode.STICKER_SELECTOR || isStickerSearchTypingMode
        if (themeIconColor != null && activeKbTheme != null) {
            btnSticker?.setColorFilter(if (stickerActive) (themeAccent ?: stickerPink) else themeIconColor, PorterDuff.Mode.SRC_IN)
        } else {
            btnSticker?.clearColorFilter()
        }
        btnSticker?.background = if (stickerActive) {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = tileRingRadius
                setColor(Color.TRANSPARENT)
                setStroke((1.5f * density).toInt().coerceAtLeast(1), themeAccent ?: stickerPink)
            }
        } else {
            null
        }

        val clipActive = activeOverlay == OverlayMode.CLIPBOARD
        btnClipboard?.setColorFilter(
            when {
                clipActive -> themeAccent ?: activeCyan
                themeIconColor != null -> themeIconColor
                else -> clipElectricBlue
            },
            PorterDuff.Mode.SRC_IN
        )
        btnClipboard?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = tileRingRadius
            setColor(
                when {
                    clipActive && themeAccent != null -> androidx.core.graphics.ColorUtils.setAlphaComponent(themeAccent, 48)
                    clipActive -> Color.parseColor("#162B54")
                    else -> themeTileBg
                }
            )
            setStroke(
                ((if (clipActive) 1.5f else 1.0f) * density).toInt().coerceAtLeast(1),
                when {
                    clipActive -> themeAccent ?: activeCyan
                    themeStroke != null -> themeStroke
                    else -> Color.parseColor("#883B82F6")
                }
            )
        }

        btnLauncherCopy?.setColorFilter(themeIconColor ?: Color.parseColor("#26F7FD"), PorterDuff.Mode.SRC_IN)
        btnLauncherCopy?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = tileRingRadius
            setColor(themeTileBg)
            setStroke((1.0f * density).toInt().coerceAtLeast(1), themeStroke ?: Color.parseColor("#8826F7FD"))
        }

        if (themeIconColor != null && !latestVoiceState.isListening) {
            btnMic?.setColorFilter(themeIconColor, PorterDuff.Mode.SRC_IN)
        } else {
            btnMic?.clearColorFilter()
        }
        btnMic?.background = if (latestVoiceState.isListening) {
            val micActiveStroke = if (latestVoiceState.isLockedContinuous) activeGold else activeVoice
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * density
                setColor(Color.parseColor("#10293E"))
                setStroke((1.5f * density).toInt().coerceAtLeast(1), micActiveStroke)
            }
        } else {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * density
                setColor(if (activeKbTheme != null) themeTileBg else Color.parseColor("#121726"))
            }
        }

        val settingsActive = activeOverlay == OverlayMode.SETTINGS
        val settingsCyan = Color.parseColor("#00DFFF")
        val settingsHighlight = Color.parseColor("#66F5FF")
        btnKeyboardSettings?.setColorFilter(
            when {
                settingsActive -> themeAccent ?: settingsHighlight
                themeIconColor != null -> themeIconColor
                else -> settingsCyan
            },
            PorterDuff.Mode.SRC_IN
        )
        btnKeyboardSettings?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = tileRingRadius
            setColor(
                when {
                    settingsActive && themeAccent != null -> androidx.core.graphics.ColorUtils.setAlphaComponent(themeAccent, 48)
                    settingsActive -> Color.parseColor("#183254")
                    else -> themeTileBg
                }
            )
            setStroke(
                ((if (settingsActive) 1.5f else 1.0f) * density).toInt().coerceAtLeast(1),
                when {
                    settingsActive -> themeAccent ?: settingsHighlight
                    themeStroke != null -> themeStroke
                    else -> Color.parseColor("#8800DFFF")
                }
            )
        }

        val aiActive = activeOverlay == OverlayMode.AI_HUB || isAiTopicTypingMode
        val aiRadiusPx = 999f * density
        val aiStrokePx = ((if (aiActive) 1.55f else 1.35f) * density).toInt().coerceAtLeast(1)
        val aiBorderRing = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            if (aiActive) {
                intArrayOf(activeCyan, neonPurple, stickerPink)
            } else {
                intArrayOf(stickerPink, neonPurple, activeCyan)
            }
        ).apply {
            cornerRadius = aiRadiusPx
        }
        val aiInnerFill = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            if (aiActive) {
                intArrayOf(Color.parseColor("#3B1558"), Color.parseColor("#11345C"))
            } else {
                intArrayOf(Color.parseColor("#28124B"), Color.parseColor("#10254D"))
            }
        ).apply {
            cornerRadius = (aiRadiusPx - aiStrokePx).coerceAtLeast(1f)
        }
        btnAiHub?.apply {
            clearColorFilter()
            imageTintList = null
            background = LayerDrawable(arrayOf(aiBorderRing, aiInnerFill)).apply {
                setLayerInset(1, aiStrokePx, aiStrokePx, aiStrokePx, aiStrokePx)
            }
        }
    }

    private fun styleEmojiPanelChrome() {
        val density = resources.displayMetrics.density
        emojiSearchTrigger?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#0B1226"))
            cornerRadius = 999f * density
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#1A2D50"))
        }
        btnEmojiSkinTone?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#0B1226"))
            cornerRadius = 9f * density
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#00DFFF"))
        }
    }

    private fun styleEmojiSearchTypingBar() {
        val density = resources.displayMetrics.density
        emojiSearchTypingBar?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#050814"), Color.parseColor("#0B142C"))
        ).apply {
            cornerRadius = 10f * density
            setStroke((1.2f * density).toInt().coerceAtLeast(1), Color.parseColor("#00DFFF"))
        }
        btnEmojiSearchDone?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#00DFFF"), Color.parseColor("#66F5FF"))
        ).apply {
            cornerRadius = 8f * density
        }
        btnEmojiSearchDone?.setTextColor(Color.parseColor("#050814"))
        btnEmojiSearchCancel?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#16223D"))
            cornerRadius = 8f * density
        }
        tvEmojiSearchDraft?.typeface = bengaliTypeface ?: Typeface.DEFAULT
    }

    private fun enterEmojiSearchTypingMode() {
        isEmojiSearchTypingMode = true
        isAiTopicTypingMode = false
        isStickerSearchTypingMode = false
        setLauncherOpenState(open = false, animated = false)
        activeOverlay = OverlayMode.NONE
        emojiPanel?.visibility = View.GONE
        stickerPanel?.visibility = View.GONE
        aiHubPanel?.visibility = View.GONE
        clipboardPanel?.visibility = View.GONE
        keyboardSettingsPanel?.visibility = View.GONE
        aiTopicTypingBar?.visibility = View.GONE
        stickerSearchTypingBar?.visibility = View.GONE
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        emojiSearchTypingBar?.visibility = View.VISIBLE
        keyboardView?.visibility = View.VISIBLE
        refreshEmojiSearchViews()
        updateToolbarTints()
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
    }

    private fun handleEmojiSearchKeyInput(key: String) {
        when (key) {
            "DEL" -> {
                if (emojiSearchQuery.isNotEmpty()) {
                    val lastCp = emojiSearchQuery.codePointBefore(emojiSearchQuery.length)
                    emojiSearchQuery = emojiSearchQuery.substring(0, emojiSearchQuery.length - Character.charCount(lastCp))
                }
            }
            "ENTER" -> {
                isEmojiSearchTypingMode = false
                setOverlay(OverlayMode.EMOJI)
                return
            }
            " " -> {
                if (emojiSearchQuery.isNotEmpty() && !emojiSearchQuery.endsWith(" ") && emojiSearchQuery.length < 28) {
                    emojiSearchQuery += " "
                }
            }
            else -> {
                if (emojiSearchQuery.length + key.length <= 28) {
                    emojiSearchQuery += key
                }
            }
        }
        refreshEmojiSearchViews()
    }

    private fun refreshEmojiSearchViews() {
        val hasQuery = emojiSearchQuery.isNotBlank()
        tvEmojiSearchDraft?.text = if (hasQuery) {
            emojiSearchQuery
        } else {
            getString(R.string.emoji_search_hint)
        }
        tvEmojiSearchDraft?.setTextColor(
            if (hasQuery) Color.parseColor("#F1F5FF") else Color.parseColor("#9FB0CE")
        )
        tvEmojiSearchLabel?.text = if (hasQuery) {
            "🔍 $emojiSearchQuery"
        } else {
            getString(R.string.emoji_search_pill_default)
        }
        tvEmojiSearchLabel?.setTextColor(
            if (hasQuery) Color.parseColor("#66F5FF") else Color.parseColor("#9FB0CE")
        )
        btnEmojiSearchClear?.visibility = if (hasQuery) View.VISIBLE else View.GONE
    }

    private fun setupEmojiPanel() {
        btnEmojiClose?.text = if (currentSettings.activeLanguageId == "bn" ||
            currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID
        ) "কখগ" else "ABC"
        btnEmojiSkinTone?.text = currentSettings.emojiSkinTone.sampleHand
        emojiSkinToneBar?.visibility = if (isEmojiSkinToneBarExpanded) View.VISIBLE else View.GONE
        if (isEmojiSkinToneBarExpanded) {
            renderEmojiSkinToneStrip()
        }
        refreshEmojiSearchViews()
        renderEmojiCategoryTabs()
        renderEmojiSections(scrollToTop = true)
    }

    private fun renderEmojiSkinToneStrip() {
        val container = emojiSkinToneContainer ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density
        EmojiSkinTone.entries.forEach { tone ->
            val isSelected = tone == currentSettings.emojiSkinTone
            val chip = TextView(this).apply {
                text = "${tone.sampleHand} ${tone.label}"
                textSize = 11f
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isSelected) Color.parseColor("#66F5FF") else Color.parseColor("#9FB0CE"))
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding((8 * density).toInt(), 0, (8 * density).toInt(), 0)
                background = GradientDrawable().apply {
                    setColor(if (isSelected) Color.parseColor("#122C4D") else Color.parseColor("#080E1E"))
                    cornerRadius = 8f * density
                    setStroke(
                        ((if (isSelected) 1.3f else 1f) * density).toInt().coerceAtLeast(1),
                        if (isSelected) Color.parseColor("#00DFFF") else Color.parseColor("#1A2D50")
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (26 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    currentSettings = currentSettings.copy(emojiSkinTone = tone)
                    isEmojiSkinToneBarExpanded = false
                    emojiSkinToneBar?.visibility = View.GONE
                    btnEmojiSkinTone?.text = tone.sampleHand
                    renderEmojiSections(scrollToTop = false)
                    serviceScope.launch(Dispatchers.IO) {
                        preferencesRepository.updateEmojiSkinTone(tone)
                    }
                }
            }
            container.addView(chip)
        }
    }

    private fun renderEmojiCategoryTabs() {
        val container = emojiCategoryTabs ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val allTabs = listOf("🕒" to getString(R.string.emoji_history_title)) +
            EmojiCatalog.categories.map { it.icon to it.title }

        allTabs.forEachIndexed { tabIndex, (icon, cd) ->
            val isSelected = emojiSearchQuery.isBlank() && tabIndex == selectedEmojiTabIndex
            val tab = TextView(this).apply {
                text = icon
                textSize = 16.5f
                gravity = Gravity.CENTER
                contentDescription = cd
                background = GradientDrawable().apply {
                    setColor(if (isSelected) Color.parseColor("#122C4D") else Color.TRANSPARENT)
                    cornerRadius = 9f * density
                    if (isSelected) {
                        setStroke((1.3f * density).toInt().coerceAtLeast(1), Color.parseColor("#00DFFF"))
                    }
                }
                layoutParams = LinearLayout.LayoutParams(
                    (34 * density).toInt(),
                    (28 * density).toInt()
                ).apply {
                    marginEnd = (4 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    emojiSearchQuery = ""
                    refreshEmojiSearchViews()
                    selectEmojiTab(tabIndex)
                }
            }
            container.addView(tab)
        }
    }

    private fun selectEmojiTab(tabIndex: Int) {
        selectedEmojiTabIndex = tabIndex.coerceIn(0, EmojiCatalog.categories.size)
        renderEmojiCategoryTabs()
        renderEmojiSections(scrollToTop = true)
    }

    private fun renderEmojiSections(scrollToTop: Boolean) {
        val container = emojiSectionsContainer ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val columns = if (resources.configuration.screenWidthDp >= 540) 10 else 8
        val tone = currentSettings.emojiSkinTone

        if (emojiSearchQuery.isNotBlank()) {
            val matches = EmojiCatalog.search(emojiSearchQuery, tone, emojiSupportPaint)
            tvEmojiCategoryTitle?.text = getString(R.string.emoji_search_results_count, matches.size)
            if (matches.isEmpty()) {
                tvEmojiEmpty?.text = getString(R.string.emoji_empty_search)
                tvEmojiEmpty?.visibility = View.VISIBLE
            } else {
                tvEmojiEmpty?.visibility = View.GONE
                addEmojiGridSection(container, null, matches, columns, density)
            }
        } else if (selectedEmojiTabIndex == 0) {
            tvEmojiCategoryTitle?.text = getString(R.string.emoji_history_title)
            val usage = if (::emojiUsageManager.isInitialized) emojiUsageManager.usageState.value else null
            val recents = if (currentSettings.showEmojiRecents) {
                usage?.recentEmojis.orEmpty().filter { EmojiCompatHelper.isEmojiSupported(it, emojiSupportPaint) }
            } else {
                emptyList()
            }
            val frequent = if (currentSettings.showEmojiFrequent) {
                usage?.frequentEmojis.orEmpty().filter { EmojiCompatHelper.isEmojiSupported(it, emojiSupportPaint) }
            } else {
                emptyList()
            }
            if (recents.isEmpty() && frequent.isEmpty()) {
                tvEmojiEmpty?.text = getString(R.string.emoji_empty_history)
                tvEmojiEmpty?.visibility = View.VISIBLE
            } else {
                tvEmojiEmpty?.visibility = View.GONE
                if (recents.isNotEmpty()) {
                    addEmojiGridSection(container, getString(R.string.emoji_recent_section), recents, columns, density)
                }
                if (frequent.isNotEmpty()) {
                    addEmojiGridSection(container, getString(R.string.emoji_frequent_section), frequent, columns, density)
                }
            }
        } else {
            val categoryIdx = (selectedEmojiTabIndex - 1).coerceIn(0, EmojiCatalog.categories.lastIndex)
            val category = EmojiCatalog.categories[categoryIdx]
            val items = EmojiCatalog.filterSupportedEntries(category.entries, emojiSupportPaint, tone)
            tvEmojiCategoryTitle?.text = "${category.title} (${items.size})"
            if (items.isEmpty()) {
                tvEmojiEmpty?.text = getString(R.string.emoji_empty_history)
                tvEmojiEmpty?.visibility = View.VISIBLE
            } else {
                tvEmojiEmpty?.visibility = View.GONE
                addEmojiGridSection(container, null, items, columns, density)
            }
        }

        if (scrollToTop) {
            emojiGridScroll?.post { emojiGridScroll?.scrollTo(0, 0) }
        }
    }

    private fun addEmojiGridSection(
        parent: LinearLayout,
        header: String?,
        emojis: List<String>,
        columns: Int,
        density: Float
    ) {
        if (!header.isNullOrBlank()) {
            val headerTv = TextView(this).apply {
                text = header
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#66F5FF"))
                setPadding((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (2 * density).toInt())
            }
            parent.addView(headerTv)
        }
        emojis.chunked(columns).forEach { rowItems ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            for (col in 0 until columns) {
                val emoji = rowItems.getOrNull(col)
                if (emoji != null) {
                    val cell = TextView(this).apply {
                        text = EmojiCompatHelper.formatForTextView(emoji)
                        textSize = when {
                            emoji.length > 5 -> 16f
                            emoji.length > 3 -> 18f
                            else -> 21.5f
                        }
                        gravity = Gravity.CENTER
                        maxLines = 1
                        setTextColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(0, (36 * density).toInt(), 1f)
                        setOnClickListener {
                            emojiBackspaceTapDetector.onNonBackspaceKey()
                            dismissAllClearPopup()
                            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                            if (::emojiUsageManager.isInitialized) {
                                emojiUsageManager.recordUsage(emoji)
                            }
                            handleCommitText(emoji)
                        }
                    }
                    row.addView(cell)
                } else {
                    val spacer = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(0, (36 * density).toInt(), 1f)
                    }
                    row.addView(spacer)
                }
            }
            parent.addView(row)
        }
    }

    private fun selectLanguageFromSettings(langId: String) {
        val latestLicense = trialLicenseManager.refreshState()
        currentLicenseState = latestLicense
        if (langId == LanguageCatalog.BANGLISH_ID && !isBanglishAllowed(latestLicense)) {
            handleOpenUnlockScreen()
            return
        }
        currentSettings = currentSettings.copy(activeLanguageId = langId)
        preferencesRepository.cacheActiveLanguageSync(langId)
        keyboardView?.setActiveLanguage(langId)
        updateKeyboardHeightForLanguage(langId)
        refreshSuggestions(immediate = true)
        imeKeyboardSettingsController?.render(currentSettings)
        serviceScope.launch(Dispatchers.IO) {
            preferencesRepository.updateActiveLanguage(langId)
        }
        val badge = LanguageCatalog.findById(langId)?.nativeName ?: langId
        FinalProductionKeyboardSuite.updateQuickSettings(this, activeLanguageLabel = badge)
    }

    private fun syncVoiceCapsuleMicAnchor() {
        val mic = btnMic ?: return
        val slot = micSlotContainer ?: (mic.parent as? View) ?: return
        val row = minimalToolbarRow ?: return
        if (mic.width > 0) {
            val anchorX = row.left + slot.left + mic.left + mic.width * 0.5f
            voiceCapsuleOverlay?.setMicAnchorCenterX(anchorX)
        }
    }

    private fun startVoiceTyping(lockedContinuous: Boolean) {
        FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
            dismissOneTimeClipChips()
            syncVipVisualsQuietly()
            val permState = com.example.permissions.MicrophonePermissionManager.evaluateState(this)
            if (permState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED) {
                val activeLocale = OnlineVoiceTypingController.localeForLanguageId(currentSettings.activeLanguageId)
                voiceBar?.setOnClickListener(null)
                voiceBar?.visibility = View.GONE
                syncVoiceCapsuleMicAnchor()
                voiceCapsuleOverlay?.setAnimationState(OnlineVoiceTypingController.MicAnimationState.MIC_IDLE)
                if (::voiceController.isInitialized) {
                    voiceController.startListening(activeLocale, lockedContinuous = lockedContinuous)
                }
            } else {
                showMissingAudioPermissionBanner()
            }
        }
    }

    private fun stopVoiceTyping() {
        FullAndFinalVoiceAndKeyboardEngine.safeRunOnUi {
            if (hasActiveVoiceComposing) {
                withSafeInputConnection { it.finishComposingText() }
                hasActiveVoiceComposing = false
            }
            if (::voiceController.isInitialized) {
                voiceController.stopListening()
            }
            voiceBar?.setOnClickListener(null)
            voiceBar?.visibility = View.GONE
            updateToolbarTints()
            updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
        }
    }

    private fun renderVoiceState(state: OnlineVoiceTypingController.VoiceListeningState) {
        updateToolbarTints()
        voiceCapsuleOverlay?.setAnimationState(state.animationState)
        tvVoiceLangBadge?.text = state.locale.badge
        tvVoiceStatus?.typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD

        when {
            state.isVisualizerActive -> {
                voiceBar?.setOnClickListener(null)
                voiceBar?.visibility = View.GONE
            }
            !state.errorMessage.isNullOrBlank() -> {
                if (hasActiveVoiceComposing) {
                    withSafeInputConnection { it.finishComposingText() }
                    hasActiveVoiceComposing = false
                }
                if (!com.example.permissions.MicrophonePermissionManager.hasPermission(this)) {
                    showMissingAudioPermissionBanner()
                } else {
                    voiceBar?.setOnClickListener(null)
                    voiceBar?.visibility = View.VISIBLE
                    tvVoiceStatus?.setTextColor(Color.parseColor("#FFB300"))
                    tvVoiceStatus?.text = state.errorMessage
                }
            }
            else -> {
                if (hasActiveVoiceComposing) {
                    withSafeInputConnection { it.finishComposingText() }
                    hasActiveVoiceComposing = false
                }
                voiceBar?.setOnClickListener(null)
                voiceBar?.visibility = View.GONE
            }
        }
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
    }

    /**
     * Checks live RECORD_AUDIO permission first. Never launches runtime permission dialogs directly
     * from InputMethodService; instead displays an inline banner inside the keyboard allowing the
     * user to open the foreground app Activity (MainActivity) or App Settings if permanently denied.
     */
    private fun showMissingAudioPermissionBanner() {
        val state = com.example.permissions.MicrophonePermissionManager.evaluateState(this)
        if (state == com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED) {
            voiceBar?.setOnClickListener(null)
            voiceBar?.visibility = View.GONE
            return
        }
        voiceBar?.visibility = View.VISIBLE
        tvVoiceStatus?.setTextColor(Color.parseColor("#FFB300"))
        when (state) {
            com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED -> {
                tvVoiceStatus?.text = getString(R.string.voice_permission_tap_settings)
                voiceBar?.setOnClickListener {
                    com.example.permissions.MicrophonePermissionManager.openAppSettings(this)
                }
            }
            com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME,
            com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT -> {
                tvVoiceStatus?.text = getString(R.string.voice_permission_tap_grant)
                voiceBar?.setOnClickListener {
                    openForegroundMicPermissionActivity()
                }
            }
            com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED -> Unit
        }
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
    }

    private fun launchAudioPermissionRequest() {
        com.example.permissions.MicrophonePermissionManager.handleMicRequest(
            context = this,
            onGranted = {
                voiceBar?.setOnClickListener(null)
                voiceBar?.visibility = View.GONE
            },
            onRequestViaActivity = {
                openForegroundMicPermissionActivity()
            },
            onOpenAppSettings = {
                com.example.permissions.MicrophonePermissionManager.openAppSettings(this)
            }
        )
    }

    private fun openForegroundMicPermissionActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_REQUEST_AUDIO_PERMISSION, true)
        }
        runCatching { startActivity(intent) }
    }

    private fun handleRequestScreenshotPermission() {
        if (KeyboardPermissionHelper.hasScreenshotDetectionPermission(this)) {
            if (activeOverlay == OverlayMode.SETTINGS) {
                imeKeyboardSettingsController?.render(currentSettings)
            }
            return
        }
        if (KeyboardPermissionHelper.isStoragePermanentlyDenied(this)) {
            KeyboardPermissionHelper.openAppSettings(this)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_REQUEST_SCREENSHOT_PERMISSION, true)
            }
            runCatching { startActivity(intent) }
        }
    }

    private fun launchManualImagePicker() {
        val intent = Intent(this, ManualImagePickerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        runCatching { startActivity(intent) }
    }

    private fun refreshSuggestions(immediate: Boolean = false) {
        if (suggestionContainer == null) return
        val beforeRaw = runCatching {
            currentInputConnection?.getTextBeforeCursor(140, 0)?.toString().orEmpty()
        }.getOrDefault("")
        val before = if (currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
            banglishRawBengaliBuffer.isNotEmpty()
        ) {
            banglishWordPrefixContext + banglishRawBengaliBuffer.toString()
        } else {
            beforeRaw
        }
        val selected = runCatching {
            currentInputConnection?.getSelectedText(0)?.toString().orEmpty()
        }.getOrDefault("")
        val langId = currentSettings.activeLanguageId
        val smartEnabled = currentSettings.smartSuggestionsEnabled
        val isVip = currentLicenseState.isRgbStickerUnlocked
        val topClip = if (langId == LanguageCatalog.BANGLISH_ID) {
            clipboardManager.clips.value.firstOrNull().orEmpty()
        } else {
            ""
        }
        val freshPasteClip = if (clipboardManager.hasFreshTextClip.value) {
            clipboardManager.clips.value.firstOrNull().orEmpty()
        } else {
            ""
        }
        val freshCopiedAtMs = clipboardManager.freshTextClipTimestampMs.value
        val activeScreenshot = clipboardManager.latestScreenshotClip.value

        val seq = suggestionRequestSeq.incrementAndGet()
        val privacyPolicy = currentFieldPrivacyPolicy
        val allowPersonal = currentSettings.personalLearningEnabled

        suggestionJob?.cancel()
        suggestionJob = serviceScope.launch(Dispatchers.Default) {
            if (!immediate) {
                delay(16L)
            }
            if (seq != suggestionRequestSeq.get()) return@launch
            val currentTailToken = before.takeLastWhile { !it.isWhitespace() }
            val systemSpellHints = if (!privacyPolicy.isSensitiveContext &&
                langId == LanguageCatalog.ENGLISH_ID &&
                currentTailToken.length >= 2 &&
                LanguageDetector.isLatinToken(currentTailToken)
            ) {
                spellCheckerBridge?.requestSuggestionsAsync(currentTailToken)
                spellCheckerBridge?.getCachedSuggestions(currentTailToken).orEmpty()
            } else {
                emptyList()
            }
            val prediction = SmartWordPredictor.predict(
                textBeforeCursor = before,
                languageId = langId,
                context = applicationContext,
                systemSpellHints = systemSpellHints,
                isSensitiveContext = privacyPolicy.blockPersonalLearningRead,
                allowPersonalLearning = allowPersonal
            )
            if (seq != suggestionRequestSeq.get()) return@launch
            val selectedConverted = if (langId == LanguageCatalog.BANGLISH_ID &&
                BengaliTransliterator.containsBengaliScript(selected)
            ) {
                BengaliTransliterator.transliterate(selected, capitalizeSentences = true)
            } else {
                ""
            }
            val clipConverted = if (langId == LanguageCatalog.BANGLISH_ID &&
                selectedConverted.isEmpty() &&
                prediction.banglaConvertPreview.isEmpty() &&
                BengaliTransliterator.containsBengaliScript(topClip)
            ) {
                BengaliTransliterator.transliterate(topClip, capitalizeSentences = true)
            } else {
                ""
            }
            val pendingUndoText = smartDeletionTracker.pendingUndo?.textToRestore.orEmpty()
            withContext(Dispatchers.Main) {
                if (seq != suggestionRequestSeq.get()) return@withContext
                renderSuggestionChips(
                    prediction = prediction,
                    langId = langId,
                    smartEnabled = smartEnabled,
                    isVip = isVip,
                    selectedBanglaConverted = selectedConverted,
                    clipBanglaConverted = clipConverted,
                    freshPasteClip = freshPasteClip,
                    freshCopiedAtMs = freshCopiedAtMs,
                    screenshotClip = activeScreenshot,
                    pendingUndoText = pendingUndoText
                )
            }
        }
    }

    private fun setLauncherOpenState(open: Boolean, animated: Boolean) {
        isLauncherOpen = open
        originLauncherAnimator?.setExpanded(open = open, animated = animated)
    }

    private fun toggleLauncher(open: Boolean, animated: Boolean = true) {
        val animatorMatches = (originLauncherAnimator?.targetExpanded == open) && (isLauncherOpen == open)
        if (animatorMatches) return
        if (open) {
            dismissAllClearPopup()
            topBarScroll?.post { topBarScroll?.scrollTo(0, 0) }
        }
        setLauncherOpenState(open = open, animated = animated)
        updateToolbarTints()
        refreshSuggestions(immediate = true)
    }

    private fun handleCopySelectionOrAll() {
        val ic = currentInputConnection ?: return
        val selected = runCatching { ic.getSelectedText(0)?.toString().orEmpty().trim() }.getOrDefault("")
        val textToCopy = if (selected.isNotEmpty()) {
            selected
        } else {
            val extracted = runCatching {
                ic.getExtractedText(ExtractedTextRequest().apply { hintMaxChars = 4000 }, 0)
                    ?.text?.toString().orEmpty().trim()
            }.getOrDefault("")
            if (extracted.isNotEmpty()) {
                extracted
            } else {
                val before = runCatching { ic.getTextBeforeCursor(2000, 0)?.toString().orEmpty() }.getOrDefault("")
                val after = runCatching { ic.getTextAfterCursor(2000, 0)?.toString().orEmpty() }.getOrDefault("")
                (before + after).trim()
            }
        }
        if (textToCopy.isNotEmpty()) {
            clipboardManager.copyAndSave(textToCopy)
            runCatching {
                android.widget.Toast.makeText(
                    this,
                    getString(R.string.toast_copied_selection),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun applyToolbarCenterMode(mode: SmartToolbarContentMode) {
        lastRenderedToolbarMode = mode
        val animPhase = originLauncherAnimator?.phase
        val isAnimatingLauncher = animPhase == com.example.ui.views.LauncherAnimPhase.OPENING ||
            animPhase == com.example.ui.views.LauncherAnimPhase.CLOSING
        when (mode) {
            SmartToolbarContentMode.LAUNCHER -> {
                if (originLauncherAnimator == null) {
                    topBarScroll?.visibility = View.VISIBLE
                    dynamicCenterArea?.visibility = View.GONE
                    suggestionRowContainer?.visibility = View.GONE
                    suggestionBar?.visibility = View.GONE
                    smartClipPopup?.visibility = View.GONE
                }
            }
            SmartToolbarContentMode.TYPING_SUGGESTIONS -> {
                if (!isAnimatingLauncher) {
                    topBarScroll?.visibility = View.GONE
                    dynamicCenterArea?.alpha = 1f
                }
                dynamicCenterArea?.visibility = View.VISIBLE
                suggestionRowContainer?.visibility = View.VISIBLE
                suggestionBar?.visibility = View.VISIBLE
                smartClipPopup?.visibility = View.GONE
            }
            SmartToolbarContentMode.SCREENSHOT_PREVIEW,
            SmartToolbarContentMode.CLIPBOARD_PREVIEW -> {
                if (!isAnimatingLauncher) {
                    topBarScroll?.visibility = View.GONE
                    dynamicCenterArea?.alpha = 1f
                }
                dynamicCenterArea?.visibility = View.VISIBLE
                suggestionRowContainer?.visibility = View.GONE
                suggestionBar?.visibility = View.GONE
            }
            SmartToolbarContentMode.IDLE_EMPTY -> {
                if (!isAnimatingLauncher) {
                    topBarScroll?.visibility = View.GONE
                    dynamicCenterArea?.alpha = 1f
                }
                dynamicCenterArea?.visibility = View.VISIBLE
                suggestionRowContainer?.visibility = View.GONE
                suggestionBar?.visibility = View.GONE
                smartClipPopup?.visibility = View.GONE
            }
        }
    }

    private fun renderSuggestionChips(
        prediction: SmartWordPredictor.PredictionResult,
        langId: String,
        smartEnabled: Boolean,
        isVip: Boolean,
        selectedBanglaConverted: String,
        clipBanglaConverted: String,
        freshPasteClip: String,
        freshCopiedAtMs: Long,
        screenshotClip: ScreenshotClip?,
        pendingUndoText: String
    ) {
        val container = suggestionContainer ?: return
        val combinedPredictions = (prediction.suggestions.take(3) + prediction.extraSuggestions)
            .distinct()
            .take(8)
        val effectiveSuggestions = if (smartEnabled) combinedPredictions else emptyList()
        val isBanglishMode = langId == LanguageCatalog.BANGLISH_ID && isBanglishAllowed(currentLicenseState)

        val activeConvertPreview = when {
            selectedBanglaConverted.isNotEmpty() -> selectedBanglaConverted
            prediction.banglaConvertPreview.isNotEmpty() -> prediction.banglaConvertPreview
            else -> ""
        }
        val banglaChipLabel = when {
            !isBanglishMode -> ""
            activeConvertPreview.isNotEmpty() -> {
                val shortPreview = if (activeConvertPreview.length > 18) {
                    activeConvertPreview.take(18).trimEnd() + "…"
                } else {
                    activeConvertPreview
                }
                getString(R.string.chip_bangla_to_banglish_preview, shortPreview)
            }
            clipBanglaConverted.isNotEmpty() -> getString(R.string.chip_bangla_to_banglish_paste)
            else -> getString(R.string.chip_bangla_to_banglish)
        }
        val screenshotUriStr = screenshotClip?.uri?.toString().orEmpty()
        val currentFontId = activeFontId()

        val cleanPreviewText = FinalKeyboardAndAdsFix.sanitizePreviewText(freshPasteClip)
        val clipCandidate = buildSmartClipPopupCandidate(
            copiedText = cleanPreviewText,
            copiedAtMs = freshCopiedAtMs,
            screenshotUri = screenshotClip?.uri?.toString(),
            screenshotAtMs = screenshotClip?.timestampMs ?: 0L,
            dismissedKeys = dismissedSmartClipKeys
        )?.takeIf { candidate ->
            if (candidate.isScreenshot) {
                !FullAndFinalVoiceAndKeyboardEngine.isScreenshotDismissed(this, candidate.screenshotUri)
            } else {
                !FullAndFinalKeyboardEngine.isClipboardTextAlreadyConsumed(this, candidate.copiedText) &&
                    !FullAndFinalVoiceAndKeyboardEngine.isClipboardDismissedOrShown(this, candidate.copiedText) &&
                    FinalProductionKeyboardSuite.shouldShowClipboardSuggestionOnce(this, candidate.copiedText)
            }
        }

        val hasContextualBanglaConvert = selectedBanglaConverted.isNotEmpty() || prediction.banglaConvertPreview.isNotEmpty()
        val hasSuggestionChips = (smartEnabled && effectiveSuggestions.isNotEmpty()) ||
            prediction.suggestedEmojis.isNotEmpty() ||
            (isBanglishMode && banglaChipLabel.isNotEmpty())
        val resolvedMode = SmartToolbarStateResolver.resolveSmartToolbarMode(
            isLauncherOpen = isLauncherOpen,
            isOverlayActive = activeOverlay != OverlayMode.NONE,
            isInlineSearchTyping = isAiTopicTypingMode || isStickerSearchTypingMode || isEmojiSearchTypingMode,
            isVoiceListening = latestVoiceState.isListening,
            hasActiveTypingInField = hasActiveTypingInField || hasContextualBanglaConvert,
            hasPendingUndo = pendingUndoText.isNotEmpty(),
            hasSuggestionChipsToShow = hasSuggestionChips,
            hasScreenshotCandidate = clipCandidate?.isScreenshot == true,
            hasClipboardCandidate = clipCandidate != null && !clipCandidate.isScreenshot
        )
        val previousToolbarMode = lastRenderedToolbarMode
        applyToolbarCenterMode(resolvedMode)
        if (resolvedMode == SmartToolbarContentMode.SCREENSHOT_PREVIEW ||
            resolvedMode == SmartToolbarContentMode.CLIPBOARD_PREVIEW
        ) {
            updateSmartClipPopup(clipCandidate, langId)
        } else {
            smartClipPopup?.visibility = View.GONE
            if (resolvedMode == SmartToolbarContentMode.TYPING_SUGGESTIONS ||
                resolvedMode == SmartToolbarContentMode.IDLE_EMPTY
            ) {
                activeSmartClipCandidate = null
            }
        }

        latestSuggestionTokenLength = prediction.currentTokenLength
        if (effectiveSuggestions == lastRenderedSuggestions &&
            isVip == lastRenderedVipState &&
            smartEnabled == lastRenderedSmartEnabled &&
            banglaChipLabel == lastRenderedBanglaChipLabel &&
            langId == lastRenderedLangId &&
            currentFontId == lastRenderedFontId &&
            screenshotUriStr == lastRenderedScreenshotUri &&
            freshPasteClip == lastRenderedFreshPasteClip &&
            prediction.suggestedEmojis == lastRenderedSuggestedEmojis &&
            pendingUndoText == lastRenderedUndoText &&
            resolvedMode == previousToolbarMode
        ) {
            return
        }
        lastRenderedSuggestions = effectiveSuggestions
        lastRenderedVipState = isVip
        lastRenderedSmartEnabled = smartEnabled
        lastRenderedBanglaChipLabel = banglaChipLabel
        lastRenderedLangId = langId
        lastRenderedFontId = currentFontId
        lastRenderedScreenshotUri = screenshotUriStr
        lastRenderedFreshPasteClip = freshPasteClip
        lastRenderedSuggestedEmojis = prediction.suggestedEmojis
        lastRenderedUndoText = pendingUndoText

        val density = resources.displayMetrics.density
        val chipHeightPx = ((lastKeyboardMetrics?.suggestionChipHeightDp ?: 26) * density).toInt()
        container.removeAllViews()

        // -3. One-Tap Full-Line Delete Undo Pill (ONLY visible when an entire line >= 3 chars was deleted)
        if (pendingUndoText.isNotEmpty()) {
            val undoChip = TextView(this).apply {
                text = "↩ ${getString(R.string.action_undo_line)}"
                contentDescription = getString(R.string.cd_undo_deleted_line)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#FBBF24"))
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(
                    (12 * density).toInt(),
                    (2 * density).toInt(),
                    (12 * density).toInt(),
                    (2 * density).toInt()
                )
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor("#1C2140"), Color.parseColor("#161B36"))
                ).apply {
                    cornerRadius = 999f * density
                    setStroke((1.4f * density).toInt(), Color.parseColor("#FBBF24"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    chipHeightPx
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    handleUndoDeletedLine()
                }
            }
            container.addView(undoChip)
            suggestionBar?.visibility = View.VISIBLE
            suggestionBar?.post { suggestionBar?.scrollTo(0, 0) }
        }

        // 0. Strict One-Way "বাংলা → বাংলিশ" Converter Chip (active in Banglish BN-EN mode)
        if (isBanglishMode && banglaChipLabel.isNotEmpty()) {
            val hasPendingConvert = activeConvertPreview.isNotEmpty() || clipBanglaConverted.isNotEmpty()
            val converterChip = TextView(this).apply {
                text = banglaChipLabel
                textSize = 11.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (hasPendingConvert) Color.parseColor("#00FF88") else Color.parseColor("#00E5FF"))
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(
                    (10 * density).toInt(),
                    (2 * density).toInt(),
                    (10 * density).toInt(),
                    (2 * density).toInt()
                )
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    if (hasPendingConvert) {
                        intArrayOf(Color.parseColor("#11152B"), Color.parseColor("#162E36"))
                    } else {
                        intArrayOf(Color.parseColor("#11152B"), Color.parseColor("#1C2140"))
                    }
                ).apply {
                    cornerRadius = 999f * density
                    setStroke(
                        (1.3f * density).toInt(),
                        if (hasPendingConvert) Color.parseColor("#00FF88") else Color.parseColor("#00E5FF")
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    chipHeightPx
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    handleBanglaToBanglishChipTap(
                        selectedConverted = selectedBanglaConverted,
                        cursorSource = prediction.banglaConvertSource,
                        cursorConverted = prediction.banglaConvertPreview,
                        clipConverted = clipBanglaConverted
                    )
                }
            }
            container.addView(converterChip)
        }

        // 1.5 Contextual Emoji Suggestion Chips
        if (prediction.suggestedEmojis.isNotEmpty()) {
            prediction.suggestedEmojis.forEach { emoji ->
                val emojiChip = TextView(this).apply {
                    text = emoji
                    textSize = 14.5f
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setPadding(
                        (9 * density).toInt(),
                        (1 * density).toInt(),
                        (9 * density).toInt(),
                        (1 * density).toInt()
                    )
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0B1226"))
                        cornerRadius = 999f * density
                        setStroke((1.1f * density).toInt().coerceAtLeast(1), Color.parseColor("#6600DFFF"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        chipHeightPx
                    ).apply {
                        marginEnd = (6 * density).toInt()
                    }
                    setOnClickListener {
                        feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                        handleCommitText("$emoji ")
                    }
                }
                container.addView(emojiChip)
            }
        }

        // 2. Top-3 Ranked Smart Multilingual Prediction & Spell Correction Chips + Scrollable Overflow
        if (smartEnabled) {
            val fontOption = StylishFontEngine.findFontById(currentFontId)
            val orderedCandidates = effectiveSuggestions
            orderedCandidates.forEachIndexed { rankIndex, suggestion ->
                val displaySuggestion = if (!StylishFontEngine.isDefaultFont(currentFontId)) {
                    StylishFontEngine.transformKeyOutput(suggestion, currentFontId)
                } else {
                    suggestion
                }
                val hasBengaliScript = LanguageDetector.containsBengali(displaySuggestion) || langId == "bn"
                val baseTypeface = if (hasBengaliScript) {
                    bengaliTypeface ?: Typeface.DEFAULT
                } else {
                    Typeface.DEFAULT
                }
                val resolvedTypeface = if (!hasBengaliScript && !StylishFontEngine.isDefaultFont(currentFontId)) {
                    StylishFontEngine.resolveTypeface(this, currentFontId, baseTypeface)
                } else {
                    baseTypeface
                }
                val activeKbThemeForChip = activeKbThemeOrNull()
                val isPrimaryRank = rankIndex == 0
                val wordChip = TextView(this).apply {
                    text = displaySuggestion
                    textSize = 13f
                    typeface = resolvedTypeface
                    if (isPrimaryRank && !hasBengaliScript) {
                        setTypeface(resolvedTypeface, Typeface.BOLD)
                    }
                    if (!hasBengaliScript && !StylishFontEngine.isDefaultFont(currentFontId) && fontOption.skewX != 0f) {
                        paint.textSkewX = fontOption.skewX
                    }
                    setTextColor(
                        when {
                            activeKbThemeForChip != null && isPrimaryRank -> activeKbThemeForChip.suggestionHighlight.toInt()
                            activeKbThemeForChip != null -> activeKbThemeForChip.suggestionText.toInt()
                            isPrimaryRank -> Color.parseColor("#F8FAFC")
                            else -> Color.parseColor("#D5E3F7")
                        }
                    )
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(
                        (10 * density).toInt(),
                        (2 * density).toInt(),
                        (10 * density).toInt(),
                        (2 * density).toInt()
                    )
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        when {
                            activeKbThemeForChip != null -> intArrayOf(
                                activeKbThemeForChip.suggestionBg.toInt(),
                                activeKbThemeForChip.suggestionBg.toInt()
                            )
                            isPrimaryRank -> intArrayOf(Color.parseColor("#0B162E"), Color.parseColor("#102242"))
                            else -> intArrayOf(Color.parseColor("#111726"), Color.parseColor("#151D30"))
                        }
                    ).apply {
                        cornerRadius = 8.5f * density
                        setStroke(
                            (if (isPrimaryRank) 1.35f * density else 1f * density).toInt().coerceAtLeast(1),
                            when {
                                activeKbThemeForChip != null && isPrimaryRank -> activeKbThemeForChip.suggestionHighlight.toInt()
                                activeKbThemeForChip != null -> activeKbThemeForChip.keyBorder.toInt()
                                isPrimaryRank -> Color.parseColor("#00DFFF")
                                else -> Color.parseColor("#2A4166")
                            }
                        )
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        chipHeightPx
                    ).apply {
                        marginEnd = (6 * density).toInt()
                    }
                    setOnClickListener {
                        feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                        applyWordSuggestion(suggestion, latestSuggestionTokenLength)
                    }
                }
                container.addView(wordChip)
            }
        }
    }

    private fun handleScreenshotQuickPaste(clip: ScreenshotClip) {
        val ic = currentInputConnection
        val editorInfo = currentInputEditorInfo
        val mimeTypes = if (editorInfo != null) {
            EditorInfoCompat.getContentMimeTypes(editorInfo)
        } else {
            emptyArray()
        }
        val resolvedMime = clip.mimeType.ifBlank { "image/png" }
        val acceptsImage = mimeTypes.any { acceptedMime ->
            ClipDescription.compareMimeTypes(resolvedMime, acceptedMime) ||
                ClipDescription.compareMimeTypes(acceptedMime, resolvedMime) ||
                ClipDescription.compareMimeTypes(acceptedMime, "image/*")
        }

        var committedDirectly = false
        if (acceptsImage && ic != null && editorInfo != null) {
            val targetPackage = editorInfo.packageName
            if (!targetPackage.isNullOrBlank()) {
                runCatching {
                    grantUriPermission(
                        targetPackage,
                        clip.uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val description = ClipDescription("Screenshot", arrayOf(resolvedMime))
            val contentInfo = InputContentInfoCompat(clip.uri, description, null)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            } else {
                0
            }
            committedDirectly = runCatching {
                InputConnectionCompat.commitContent(ic, editorInfo, contentInfo, flags, null)
            }.getOrDefault(false)
        }

        if (!committedDirectly) {
            runCatching {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = resolvedMime
                    putExtra(Intent.EXTRA_STREAM, clip.uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Screenshot").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(chooser)
            }
        }
        clipboardManager.markScreenshotInserted(clip.uri)
        refreshSuggestions(immediate = true)
    }

    /**
     * Strict one-way Bengali -> Romanized English converter action for "বাংলা → বাংলিশ" chip:
     * 1. Converts selected Bengali text in-place -> Romanized English
     * 2. Converts pasted/typed Bengali text before cursor -> Romanized English
     * 3. Converts latest copied Bengali clipboard text -> inserts Romanized English
     * 4. Otherwise launches direct Bengali (bn-IN) Voice-to-Banglish input!
     */
    private fun handleBanglaToBanglishChipTap(
        selectedConverted: String,
        cursorSource: String,
        cursorConverted: String,
        clipConverted: String
    ) {
        val latestLicense = trialLicenseManager.refreshState()
        currentLicenseState = latestLicense
        if (!isBanglishAllowed(latestLicense)) {
            handleOpenUnlockScreen()
            return
        }
        if (selectedConverted.isNotEmpty()) {
            withSafeInputConnection { ic ->
                ic.commitText(selectedConverted, 1)
            }
            refreshSuggestions(immediate = true)
            return
        }
        if (cursorSource.isNotEmpty() && cursorConverted.isNotEmpty()) {
            withSafeInputConnection { ic ->
                ic.beginBatchEdit()
                try {
                    ic.deleteSurroundingText(cursorSource.length, 0)
                    ic.commitText(cursorConverted, 1)
                } finally {
                    runCatching { ic.endBatchEdit() }
                }
            }
            refreshSuggestions(immediate = true)
            return
        }
        if (clipConverted.isNotEmpty()) {
            handleCommitText("$clipConverted ")
            return
        }
        clipboardManager.captureCurrentPrimaryClip()
        val freshClip = clipboardManager.clips.value.firstOrNull().orEmpty()
        if (BengaliTransliterator.containsBengaliScript(freshClip)) {
            val converted = BengaliTransliterator.transliterate(freshClip, capitalizeSentences = true)
            handleCommitText("$converted ")
            return
        }
        startVoiceTyping(lockedContinuous = false)
    }

    private fun applyWordSuggestion(word: String, replaceTokenLength: Int) {
        hasActiveTypingInField = true
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()
        smartDeletionTracker.onTextCommitted()
        val fontId = activeFontId()
        val outputWord = if (!StylishFontEngine.isDefaultFont(fontId)) {
            StylishFontEngine.decoratePhraseIfNeeded(word, fontId)
        } else {
            word
        }
        var before = ""
        val hadLiveBanglishComposing = banglishRawBengaliBuffer.isNotEmpty()
        val livePrefix = banglishWordPrefixContext
        withSafeInputConnection { ic ->
            before = runCatching {
                ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            }.getOrDefault("")
            val afterChar = runCatching {
                ic.getTextAfterCursor(1, 0)?.toString()?.firstOrNull()
            }.getOrNull()
            val needsSpace = afterChar == null ||
                (!afterChar.isWhitespace() && afterChar !in charArrayOf('.', ',', '!', '?', '।', ';', ':', '\n'))
            val committed = if (needsSpace) "$outputWord " else outputWord
            ic.beginBatchEdit()
            try {
                if (hadLiveBanglishComposing) {
                    banglishRawBengaliBuffer.clear()
                    banglishWordPrefixContext = ""
                    ic.commitText(committed, 1)
                } else {
                    if (replaceTokenLength > 0) {
                        ic.deleteSurroundingText(replaceTokenLength, 0)
                    }
                    ic.commitText(committed, 1)
                }
            } finally {
                runCatching { ic.endBatchEdit() }
            }
        }
        val prefixWithoutToken = if (hadLiveBanglishComposing) {
            livePrefix
        } else if (replaceTokenLength > 0 && before.length >= replaceTokenLength) {
            before.dropLast(replaceTokenLength)
        } else {
            before
        }
        val privacy = currentFieldPrivacyPolicy
        if (currentSettings.smartSuggestionsEnabled &&
            currentSettings.personalLearningEnabled &&
            !privacy.blockPersonalLearningWrite
        ) {
            val langId = currentSettings.activeLanguageId
            serviceScope.launch(Dispatchers.Default) {
                MultilingualSuggestionEngine.recordSuggestionAccepted(
                    context = applicationContext,
                    textBeforeToken = prefixWithoutToken,
                    acceptedWord = word,
                    languageId = langId,
                    isSensitiveContext = false
                )
            }
        }
        lastSpaceTapTimeMs = 0L
        refreshSuggestions(immediate = true)
    }

    private fun openStickerPickerFromToolbar() {
        val selected = runCatching {
            currentInputConnection?.getSelectedText(0)?.toString().orEmpty().trim()
        }.getOrDefault("")
        val before = runCatching {
            currentInputConnection?.getTextBeforeCursor(44, 0)?.toString().orEmpty()
        }.getOrDefault("")
        val lineTail = before.substringAfterLast('\n').trim()
        val captured = when {
            selected.isNotEmpty() -> selected.take(40)
            lineTail.isNotEmpty() -> lineTail.takeLast(40).trim()
            else -> ""
        }
        stickerOpenedFromToolbar = true
        stickerPhraseFromEditor = captured.isNotEmpty()
        pendingStickerPhrase = if (captured.isNotEmpty()) {
            captured
        } else {
            SocialStickerCatalog.defaultQuickPhrase
        }
        if (!currentLicenseState.isRgbStickerUnlocked && !selectedStickerStyle.isTransparentTextOnly) {
            selectedStickerStyle = RgbStickerStyle.TEXT_ONLY_TRANSPARENT
        }
        if (activeStickerFilter == StickerGalleryFilter.RGB_TEXT && stickerOpenedFromToolbar) {
            activeStickerFilter = StickerGalleryFilter.ALL
        }
        populateStickerStyleSelector()
        setOverlay(OverlayMode.STICKER_SELECTOR)
    }

    private fun styleTopToolbar(bar: View?) {
        val row = bar ?: return
        row.alpha = 1f
        row.elevation = 0f
        row.setBackgroundColor(Color.TRANSPARENT)

        if (originLauncherAnimator != null) return
        val shell = topBarScroll ?: return
        val density = resources.displayMetrics.density
        val radiusPx = 12f * density
        val activeKbTheme = activeKbThemeOrNull()
        shell.background = GradientDrawable().apply {
            setColor(activeKbTheme?.toolbarBg?.toInt() ?: Color.parseColor("#0B0E18"))
            cornerRadius = radiusPx
            setStroke(
                (1.0f * density).toInt().coerceAtLeast(1),
                activeKbTheme?.keyBorder?.toInt() ?: Color.parseColor("#243B64")
            )
        }
        shell.clipToOutline = true
    }

    private fun styleBrandSignatureBadge(view: TextView?) {
        val tv = view ?: return
        val density = resources.displayMetrics.density
        tv.paint.shader = null
        tv.setTextColor(Color.WHITE)
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        tv.elevation = 6f * density

        val radiusPx = 999f * density
        val strokePx = (1.2f * density).toInt().coerceAtLeast(1)
        val gradientRing = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#00E5FF"),
                Color.parseColor("#7C3AED"),
                Color.parseColor("#F41E9C"),
                Color.parseColor("#F5C84C")
            )
        ).apply {
            cornerRadius = radiusPx
        }
        val obsidianFill = GradientDrawable().apply {
            setColor(Color.parseColor("#101736"))
            cornerRadius = radiusPx
        }
        val pillDrawable = LayerDrawable(arrayOf(gradientRing, obsidianFill)).apply {
            setLayerInset(1, strokePx, strokePx, strokePx, strokePx)
        }
        tv.background = pillDrawable
    }

    private fun styleStickerAddButton(view: TextView?) {
        val tv = view ?: return
        val density = resources.displayMetrics.density
        tv.setTextColor(Color.WHITE)
        tv.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#1D63FF"), Color.parseColor("#00E5FF"))
        ).apply {
            cornerRadius = 999f * density
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#80FFFFFF"))
        }
    }

    private fun styleStickerSearchTrigger() {
        val density = resources.displayMetrics.density
        stickerSearchTrigger?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#111735"))
            cornerRadius = 999f * density
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#2A3B7A"))
        }
    }

    private fun styleStickerSearchTypingBar() {
        val density = resources.displayMetrics.density
        stickerSearchTypingBar?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#0B0D21"), Color.parseColor("#161B36"))
        ).apply {
            cornerRadius = 10f * density
            setStroke((1.2f * density).toInt().coerceAtLeast(1), Color.parseColor("#00E5FF"))
        }
        btnStickerSearchDone?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#00B4D8"), Color.parseColor("#8B5CF6"))
        ).apply {
            cornerRadius = 8f * density
        }
        btnStickerSearchDone?.setTextColor(Color.WHITE)
        btnStickerSearchCancel?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1C2140"))
            cornerRadius = 8f * density
        }
        tvStickerSearchDraft?.typeface = bengaliTypeface ?: Typeface.DEFAULT
    }

    private fun styleStickerPreviewOverlay() {
        val density = resources.displayMetrics.density
        ivStickerPreview?.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#182147"), Color.parseColor("#0A0F24"))
        ).apply {
            cornerRadius = 16f * density
            setStroke((1.3f * density).toInt().coerceAtLeast(1), Color.parseColor("#00E5FF"))
        }
        btnStickerPreviewClose?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1C2140"))
            shape = GradientDrawable.OVAL
        }
        btnStickerPreviewSend?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#8B5CF6"))
        ).apply {
            cornerRadius = 999f * density
        }
    }

    private fun styleVoiceStatusBar() {
        val density = resources.displayMetrics.density
        voiceBar?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#0B0D21"), Color.parseColor("#161B36"))
        ).apply {
            cornerRadius = 10f * density
            setStroke((1.15f * density).toInt(), Color.parseColor("#8B5CF6"))
        }
        tvVoiceLangBadge?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#161B36"))
            cornerRadius = 6f * density
            setStroke((1f * density).toInt(), Color.parseColor("#00E5FF"))
        }
    }

    private fun setupStickerPanelGrid() {
        stickerGridAdapter = StickerPickerGridAdapter(
            items = emptyList(),
            onPremiumStickerTap = { item ->
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                sendPremiumSticker(item)
            },
            onPremiumStickerLongPress = { item ->
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                openStickerPreviewOverlay(item)
            },
            onFavoriteToggle = { item ->
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                togglePremiumStickerFavorite(item)
            },
            onCustomStickerTap = { entry ->
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                sendCustomImageSticker(entry)
            },
            onCustomStickerDelete = { entry ->
                feedbackEngine.triggerKeyFeedback(
                    currentSettings,
                    isModifier = true,
                    isDeleteKey = true,
                    soundType = com.example.engine.KeySoundType.DELETE,
                    rawKey = "DELETE"
                )
                deleteCustomImageSticker(entry)
            }
        )
        stickerGridView?.adapter = stickerGridAdapter
    }

    private fun launchCustomStickerPicker() {
        val intent = Intent(this, CustomStickerPickerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun enterStickerSearchTypingMode() {
        isStickerSearchTypingMode = true
        isAiTopicTypingMode = false
        isEmojiSearchTypingMode = false
        setLauncherOpenState(open = false, animated = false)
        activeOverlay = OverlayMode.NONE
        closeStickerPreviewOverlay()
        stickerPanel?.visibility = View.GONE
        aiHubPanel?.visibility = View.GONE
        clipboardPanel?.visibility = View.GONE
        emojiPanel?.visibility = View.GONE
        keyboardSettingsPanel?.visibility = View.GONE
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        aiTopicTypingBar?.visibility = View.GONE
        emojiSearchTypingBar?.visibility = View.GONE
        stickerSearchTypingBar?.visibility = View.VISIBLE
        keyboardView?.visibility = View.VISIBLE
        refreshStickerSearchDraftViews()
        updateToolbarTints()
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
    }

    private fun handleStickerSearchKeyInput(key: String) {
        when (key) {
            "DEL" -> {
                if (stickerSearchQuery.isNotEmpty()) {
                    val lastCp = stickerSearchQuery.codePointBefore(stickerSearchQuery.length)
                    stickerSearchQuery = stickerSearchQuery.substring(0, stickerSearchQuery.length - Character.charCount(lastCp))
                }
            }
            "ENTER" -> {
                isStickerSearchTypingMode = false
                if (activeStickerFilter == StickerGalleryFilter.RGB_TEXT) {
                    activeStickerFilter = StickerGalleryFilter.ALL
                }
                populateStickerStyleSelector(scrollToTop = true)
                setOverlay(OverlayMode.STICKER_SELECTOR)
                return
            }
            " " -> {
                if (stickerSearchQuery.isNotEmpty() && !stickerSearchQuery.endsWith(" ") && stickerSearchQuery.length < 28) {
                    stickerSearchQuery += " "
                }
            }
            else -> {
                if (stickerSearchQuery.length + key.length <= 28) {
                    stickerSearchQuery += key
                }
            }
        }
        refreshStickerSearchDraftViews()
    }

    private fun refreshStickerSearchDraftViews() {
        val hasQuery = stickerSearchQuery.isNotBlank()
        tvStickerSearchDraft?.text = if (hasQuery) {
            stickerSearchQuery
        } else {
            getString(R.string.sticker_search_bar_hint)
        }
        tvStickerSearchDraft?.setTextColor(
            if (hasQuery) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8")
        )
        tvStickerSearchLabel?.text = if (hasQuery) {
            "🔍 $stickerSearchQuery"
        } else {
            getString(R.string.sticker_search_pill_default)
        }
        tvStickerSearchLabel?.setTextColor(
            if (hasQuery) Color.WHITE else Color.parseColor("#94A3B8")
        )
        btnStickerSearchClear?.visibility = if (hasQuery) View.VISIBLE else View.GONE
    }

    private fun openStickerPreviewOverlay(item: PremiumStickerItem) {
        previewingStickerItem = item
        tvStickerPreviewTitle?.text = item.title
        tvStickerPreviewSubtitle?.text = "${item.category.badge} ${item.category.title} • ${item.outfitDescription}"
        updateStickerPreviewOverlayFavoriteButton(item)
        ivStickerPreview?.setImageDrawable(null)
        ivStickerPreview?.tag = item.id
        stickerPreviewOverlay?.apply {
            alpha = 0f
            scaleX = 0.94f
            scaleY = 0.94f
            visibility = View.VISIBLE
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(150L).start()
        }
        serviceScope.launch(Dispatchers.Default) {
            val bmp = RgbStickerGenerator.getPremiumStickerPreviewBitmap(applicationContext, item)
                ?: RgbStickerGenerator.getPremiumStickerThumbnail(applicationContext, item)
            withContext(Dispatchers.Main) {
                if (ivStickerPreview?.tag == item.id && bmp != null && !bmp.isRecycled) {
                    ivStickerPreview?.setImageBitmap(bmp)
                }
            }
        }
    }

    private fun updateStickerPreviewOverlayFavoriteButton(item: PremiumStickerItem) {
        val density = resources.displayMetrics.density
        val isFav = PremiumStickerPrefs.isFavorite(applicationContext, item.id)
        btnStickerPreviewFav?.text = if (isFav) "❤️" else "♡"
        btnStickerPreviewFav?.background = GradientDrawable().apply {
            setColor(if (isFav) Color.parseColor("#3D1530") else Color.parseColor("#161D3D"))
            cornerRadius = 999f * density
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (isFav) Color.parseColor("#FF2A85") else Color.parseColor("#38498B")
            )
        }
    }

    private fun closeStickerPreviewOverlay() {
        previewingStickerItem = null
        stickerPreviewOverlay?.apply {
            animate().cancel()
            visibility = View.GONE
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
        }
    }

    private fun togglePremiumStickerFavorite(item: PremiumStickerItem) {
        val nowFav = PremiumStickerPrefs.toggleFavorite(applicationContext, item.id)
        android.widget.Toast.makeText(
            applicationContext,
            getString(if (nowFav) R.string.sticker_favorite_added else R.string.sticker_favorite_removed),
            android.widget.Toast.LENGTH_SHORT
        ).show()
        populateStickerStyleSelector()
    }

    private fun renderStickerCategoryTabs() {
        val tabContainer = stickerCategoryTabs ?: return
        tabContainer.removeAllViews()
        val density = resources.displayMetrics.density
        PremiumStickerPrefs.ensureLoaded(applicationContext)
        val favCount = PremiumStickerPrefs.favoriteIds.value.size
        val recentCount = PremiumStickerPrefs.recentIds.value.size

        val tabs: List<Pair<StickerGalleryFilter, String>> = listOf(
            StickerGalleryFilter.ALL to getString(R.string.sticker_all_tab),
            StickerGalleryFilter.RECENT to if (recentCount > 0) "🕒 ${getString(R.string.sticker_recent_tab)} ($recentCount)" else "🕒 ${getString(R.string.sticker_recent_tab)}",
            StickerGalleryFilter.FAVORITES to if (favCount > 0) "❤️ ${getString(R.string.sticker_favorites_tab)} ($favCount)" else "❤️ ${getString(R.string.sticker_favorites_tab)}",
            StickerGalleryFilter.FUNNY_HAPPY to "${PremiumStickerCategory.FUNNY_HAPPY.badge} ${PremiumStickerCategory.FUNNY_HAPPY.shortTitle}",
            StickerGalleryFilter.LOVE_ROMANTIC to "${PremiumStickerCategory.LOVE_ROMANTIC.badge} ${PremiumStickerCategory.LOVE_ROMANTIC.shortTitle}",
            StickerGalleryFilter.ANGRY_ATTITUDE to "${PremiumStickerCategory.ANGRY_ATTITUDE.badge} ${PremiumStickerCategory.ANGRY_ATTITUDE.shortTitle}",
            StickerGalleryFilter.SAD_EMOTIONAL to "${PremiumStickerCategory.SAD_EMOTIONAL.badge} ${PremiumStickerCategory.SAD_EMOTIONAL.shortTitle}",
            StickerGalleryFilter.OMG_SURPRISE to "${PremiumStickerCategory.OMG_SURPRISE.badge} ${PremiumStickerCategory.OMG_SURPRISE.shortTitle}",
            StickerGalleryFilter.FASHION_SPECIAL to "${PremiumStickerCategory.FASHION_SPECIAL.badge} ${PremiumStickerCategory.FASHION_SPECIAL.shortTitle}",
            StickerGalleryFilter.SCHOOL_STUDY to "${PremiumStickerCategory.SCHOOL_STUDY.badge} ${PremiumStickerCategory.SCHOOL_STUDY.shortTitle}",
            StickerGalleryFilter.DAILY_LIFE to "${PremiumStickerCategory.DAILY_LIFE.badge} ${PremiumStickerCategory.DAILY_LIFE.shortTitle}",
            StickerGalleryFilter.FRIENDSHIP_FUN to "${PremiumStickerCategory.FRIENDSHIP_FUN.badge} ${PremiumStickerCategory.FRIENDSHIP_FUN.shortTitle}",
            StickerGalleryFilter.RGB_TEXT to getString(R.string.sticker_custom_tab)
        )

        val selectedAccent = Color.parseColor("#00E5FF")
        val selectedBg = Color.parseColor("#1A2966")
        val unselectedBg = Color.parseColor("#0D1433")
        val unselectedBorder = Color.parseColor("#263569")

        tabs.forEach { (filter, label) ->
            val isSelected = activeStickerFilter == filter
            val tabView = TextView(this).apply {
                text = label
                textSize = 11f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                setTypeface(typeface, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#A7B7DC"))
                gravity = Gravity.CENTER
                setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(if (isSelected) selectedBg else unselectedBg)
                    cornerRadius = 10f * density
                    setStroke(
                        ((if (isSelected) 1.3f else 1f) * density).toInt().coerceAtLeast(1),
                        if (isSelected) selectedAccent else unselectedBorder
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (28 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    closeStickerPreviewOverlay()
                    activeStickerFilter = filter
                    populateStickerStyleSelector(scrollToTop = true)
                }
            }
            tabContainer.addView(tabView)
        }
    }

    private fun populateStickerStyleSelector(scrollToTop: Boolean = false) {
        val container = stickerStyleGridContainer ?: return
        container.removeAllViews()
        stickerCardViews.clear()
        PremiumStickerPrefs.ensureLoaded(applicationContext)

        val density = resources.displayMetrics.density
        val isVipStickers = currentLicenseState.isRgbStickerUnlocked
        if (!isVipStickers && !selectedStickerStyle.isTransparentTextOnly) {
            selectedStickerStyle = RgbStickerStyle.TEXT_ONLY_TRANSPARENT
        }

        val isContextualRgbChipMode = !stickerOpenedFromToolbar && stickerPhraseFromEditor && pendingStickerPhrase.isNotBlank()
        tvStickerPhrasePreview?.typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
        tvStickerPhrasePreview?.text = if (isContextualRgbChipMode) {
            "✨ \"$pendingStickerPhrase\""
        } else {
            getString(R.string.sticker_picker_title)
        }
        refreshStickerSearchDraftViews()

        val showCustomSection = isContextualRgbChipMode || activeStickerFilter == StickerGalleryFilter.RGB_TEXT

        if (isContextualRgbChipMode) {
            stickerCategoryTabs?.visibility = View.GONE
            stickerSearchTrigger?.visibility = View.GONE
        } else {
            stickerCategoryTabs?.visibility = View.VISIBLE
            stickerSearchTrigger?.visibility = View.VISIBLE
            renderStickerCategoryTabs()
        }

        if (!showCustomSection) {
            stickerCustomScroll?.visibility = View.GONE
            val favoriteIds = PremiumStickerPrefs.favoriteIds.value
            val recentIds = PremiumStickerPrefs.recentIds.value
            val filteredStickers = PremiumStickerCatalog.filterStickers(
                query = stickerSearchQuery,
                filter = activeStickerFilter,
                favoriteIds = favoriteIds,
                recentIds = recentIds
            )
            val unifiedItems = buildList {
                if (activeStickerFilter == StickerGalleryFilter.ALL && stickerSearchQuery.isBlank()) {
                    RgbStickerGenerator.listCustomStickers(applicationContext).forEach { entry ->
                        add(StickerGridItem.CustomImage(entry))
                    }
                }
                filteredStickers.forEach { item ->
                    add(StickerGridItem.PremiumSticker(item = item, isFavorite = item.id in favoriteIds))
                }
            }

            stickerGridView?.numColumns = 4
            if (unifiedItems.isEmpty()) {
                stickerGridView?.visibility = View.GONE
                tvStickerEmpty?.visibility = View.VISIBLE
                tvStickerEmpty?.text = when {
                    stickerSearchQuery.isNotBlank() -> getString(R.string.sticker_empty_search)
                    activeStickerFilter == StickerGalleryFilter.RECENT -> getString(R.string.sticker_empty_recent)
                    activeStickerFilter == StickerGalleryFilter.FAVORITES -> getString(R.string.sticker_empty_favorites)
                    else -> getString(R.string.sticker_empty_search)
                }
            } else {
                tvStickerEmpty?.visibility = View.GONE
                stickerGridView?.visibility = View.VISIBLE
                stickerGridAdapter?.updateItems(unifiedItems)
                if (stickerGridView?.adapter !== stickerGridAdapter) {
                    stickerGridView?.adapter = stickerGridAdapter
                }
                if (scrollToTop) {
                    stickerGridView?.setSelection(0)
                }
            }
            return
        }

        // Custom / Contextual RGB Neon Text Sticker Mode
        stickerGridView?.visibility = View.GONE
        tvStickerEmpty?.visibility = View.GONE
        stickerCustomScroll?.visibility = View.VISIBLE

        val activePhrase = if (stickerPhraseFromEditor && pendingStickerPhrase.isNotBlank()) {
            pendingStickerPhrase
        } else {
            ""
        }

        if (activePhrase.isBlank()) {
            val hintBanner = TextView(this).apply {
                text = getString(R.string.sticker_custom_mascot_hint)
                textSize = 11.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT
                setTextColor(Color.parseColor("#94A3B8"))
                setPadding((10 * density).toInt(), (7 * density).toInt(), (10 * density).toInt(), (7 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#11152B"))
                    cornerRadius = 10f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#2E2858"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (8 * density).toInt()
                }
            }
            container.addView(hintBanner)
        }

        // Box-Free & Framed RGB Neon Text Sticker Styles
        val targetPhrase = activePhrase.ifBlank { SocialStickerCatalog.defaultQuickPhrase }
        val transparentStyle = RgbStickerStyle.TEXT_ONLY_TRANSPARENT
        val featuredCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val padH = (12 * density).toInt()
            val padV = (9 * density).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#11152B"), Color.parseColor("#1C2140"))
            ).apply {
                cornerRadius = 12f * density
                setStroke((1.6f * density).toInt(), Color.parseColor("#8B5CF6"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (8 * density).toInt()
            }
            setOnClickListener {
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                sendStyledRgbSticker(transparentStyle, targetPhrase, consumeTypedPhrase = activePhrase.isNotBlank())
            }
        }
        val featuredTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        featuredTextCol.addView(TextView(this).apply {
            text = "${transparentStyle.badgeIcon} ${transparentStyle.displayName}"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#00E5FF"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        featuredTextCol.addView(TextView(this).apply {
            text = if (activePhrase.isNotBlank()) "\"$activePhrase\" • No Box" else transparentStyle.subtitle
            textSize = 11f
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            setTextColor(Color.parseColor("#E2E8F0"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        val defaultPill = TextView(this).apply {
            text = "SEND"
            textSize = 9.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding((9 * density).toInt(), (3 * density).toInt(), (9 * density).toInt(), (3 * density).toInt())
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#8B5CF6"), Color.parseColor("#EC4899"))
            ).apply {
                cornerRadius = 999f * density
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = (8 * density).toInt()
            }
        }
        featuredCard.addView(featuredTextCol)
        featuredCard.addView(defaultPill)
        stickerCardViews.add(featuredCard)
        container.addView(featuredCard)

        val framedStyles = RgbStickerStyle.entries.filter { !it.isTransparentTextOnly }
        framedStyles.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (7 * density).toInt()
                }
            }
            pair.forEachIndexed { idx, style ->
                val unlocked = isVipStickers
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                    val padH = (10 * density).toInt()
                    val padV = (9 * density).toInt()
                    setPadding(padH, padV, padH, padV)
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(style.cardBgColors.first(), style.cardBgColors.last())
                    ).apply {
                        cornerRadius = 12f * density
                        setStroke((1.6f * density).toInt(), style.accentPrimary)
                    }
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx == 0) marginEnd = (7 * density).toInt()
                    }
                    setOnClickListener {
                        feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                        if (!unlocked) {
                            handleOpenUnlockScreen()
                        } else {
                            sendStyledRgbSticker(style, targetPhrase, consumeTypedPhrase = activePhrase.isNotBlank())
                        }
                    }
                }
                card.addView(TextView(this).apply {
                    text = "${if (unlocked) "" else "🔒 "}${style.badgeIcon} ${style.displayName}"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(if (unlocked) style.accentPrimary else Color.parseColor("#FFCF70"))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                card.addView(TextView(this).apply {
                    text = style.subtitle
                    textSize = 10f
                    setTextColor(Color.parseColor("#CBD5E1"))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                stickerCardViews.add(card)
                row.addView(card)
            }
            if (pair.size == 1) {
                row.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
            }
            container.addView(row)
        }
    }

    private sealed interface StickerGridItem {
        data class CustomImage(val entry: RgbStickerGenerator.CustomStickerEntry) : StickerGridItem
        data class PremiumSticker(val item: PremiumStickerItem, val isFavorite: Boolean) : StickerGridItem
    }

    private inner class StickerPickerGridAdapter(
        private var items: List<StickerGridItem>,
        private val onPremiumStickerTap: (PremiumStickerItem) -> Unit,
        private val onPremiumStickerLongPress: (PremiumStickerItem) -> Unit,
        private val onFavoriteToggle: (PremiumStickerItem) -> Unit,
        private val onCustomStickerTap: (RgbStickerGenerator.CustomStickerEntry) -> Unit,
        private val onCustomStickerDelete: (RgbStickerGenerator.CustomStickerEntry) -> Unit
    ) : BaseAdapter() {
        private val density = resources.displayMetrics.density

        fun updateItems(newItems: List<StickerGridItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): StickerGridItem = items[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(position: Int): Int = when (items[position]) {
            is StickerGridItem.CustomImage -> 0
            is StickerGridItem.PremiumSticker -> 1
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val cellHeightPx = (78 * density).toInt()
            return when (val gridItem = items[position]) {
                is StickerGridItem.CustomImage -> {
                    val entry = gridItem.entry
                    val container = (convertView as? FrameLayout) ?: FrameLayout(this@RgbKeyboardService).apply {
                        layoutParams = android.widget.AbsListView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            cellHeightPx
                        )
                        val pad = (4 * density).toInt()
                        setPadding(pad, pad, pad, pad)
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#11152B"))
                            cornerRadius = 12f * density
                            setStroke((1.1f * density).toInt().coerceAtLeast(1), Color.parseColor("#8B5CF6"))
                        }
                        val img = ImageView(this@RgbKeyboardService).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        }
                        addView(img)
                        val deleteSize = (20 * density).toInt()
                        val deleteBadge = TextView(this@RgbKeyboardService).apply {
                            text = "✕"
                            textSize = 9.5f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.parseColor("#EC4899"))
                            gravity = Gravity.CENTER
                            contentDescription = getString(R.string.cd_delete_sticker)
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor("#E6060713"))
                                shape = GradientDrawable.OVAL
                                setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#EC4899"))
                            }
                            layoutParams = FrameLayout.LayoutParams(deleteSize, deleteSize, Gravity.TOP or Gravity.END)
                        }
                        addView(deleteBadge)
                    }

                    val img = container.getChildAt(0) as ImageView
                    val deleteBadge = container.getChildAt(1) as TextView
                    container.contentDescription = entry.id
                    container.setOnClickListener { onCustomStickerTap(entry) }
                    deleteBadge.setOnClickListener { onCustomStickerDelete(entry) }

                    img.setImageDrawable(null)
                    img.tag = entry.id
                    serviceScope.launch(Dispatchers.Default) {
                        val bmp = RgbStickerGenerator.getCustomStickerThumbnail(applicationContext, entry)
                        withContext(Dispatchers.Main) {
                            if (img.tag == entry.id && bmp != null && !bmp.isRecycled) {
                                img.setImageBitmap(bmp)
                            }
                        }
                    }
                    container
                }

                is StickerGridItem.PremiumSticker -> {
                    val sticker = gridItem.item
                    val isFav = gridItem.isFavorite
                    val container: FrameLayout
                    val img: ImageView
                    val favBadge: TextView
                    if (convertView is FrameLayout && convertView.childCount == 2 && convertView.getChildAt(0) is ImageView && convertView.getChildAt(1) is TextView) {
                        container = convertView
                        img = convertView.getChildAt(0) as ImageView
                        favBadge = convertView.getChildAt(1) as TextView
                    } else {
                        container = FrameLayout(this@RgbKeyboardService).apply {
                            layoutParams = android.widget.AbsListView.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                cellHeightPx
                            )
                            val pad = (4 * density).toInt()
                            setPadding(pad, pad, pad, pad)
                        }
                        img = ImageView(this@RgbKeyboardService).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        }
                        val favSize = (20 * density).toInt()
                        favBadge = TextView(this@RgbKeyboardService).apply {
                            textSize = 9.5f
                            gravity = Gravity.CENTER
                            contentDescription = getString(R.string.cd_favorite_sticker)
                            layoutParams = FrameLayout.LayoutParams(favSize, favSize, Gravity.TOP or Gravity.END)
                        }
                        container.addView(img)
                        container.addView(favBadge)
                    }

                    container.background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(Color.parseColor("#161F42"), Color.parseColor("#0A0E22"))
                    ).apply {
                        cornerRadius = 12f * density
                        setStroke(
                            ((if (isFav) 1.3f else 0.9f) * density).toInt().coerceAtLeast(1),
                            if (isFav) Color.parseColor("#FF2A85") else Color.parseColor("#2A3B7A")
                        )
                    }
                    favBadge.text = if (isFav) "❤️" else "♡"
                    favBadge.setTextColor(if (isFav) Color.parseColor("#FF2A85") else Color.parseColor("#CBD5E1"))
                    favBadge.background = GradientDrawable().apply {
                        setColor(Color.parseColor("#CC090D1F"))
                        shape = GradientDrawable.OVAL
                    }

                    container.contentDescription = sticker.title
                    container.setOnClickListener { onPremiumStickerTap(sticker) }
                    container.setOnLongClickListener {
                        onPremiumStickerLongPress(sticker)
                        true
                    }
                    favBadge.setOnClickListener { onFavoriteToggle(sticker) }

                    img.setImageDrawable(null)
                    img.tag = sticker.id
                    serviceScope.launch(Dispatchers.Default) {
                        val bmp = RgbStickerGenerator.getPremiumStickerThumbnail(applicationContext, sticker)
                        withContext(Dispatchers.Main) {
                            if (img.tag == sticker.id && bmp != null && !bmp.isRecycled) {
                                img.setImageBitmap(bmp)
                            }
                        }
                    }
                    container
                }
            }
        }
    }

    private fun startStickerPulseAnimation() {
        stopStickerPulseAnimation()
        if (stickerCardViews.isEmpty()) return
        stickerPulseAnimator = ValueAnimator.ofFloat(0.84f, 1.0f).apply {
            duration = 950L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { anim ->
                val value = anim.animatedValue as Float
                stickerCardViews.forEachIndexed { index, card ->
                    val phaseAlpha = if (index % 2 == 0) value else (1.84f - value).coerceIn(0.84f, 1f)
                    card.alpha = phaseAlpha
                }
            }
            start()
        }
    }

    private fun stopStickerPulseAnimation() {
        stickerPulseAnimator?.cancel()
        stickerPulseAnimator = null
        stickerCardViews.forEach { it.alpha = 1f }
    }

    private fun sendCustomImageSticker(entry: RgbStickerGenerator.CustomStickerEntry) {
        if (isGeneratingSticker) {
            setOverlay(OverlayMode.NONE)
            return
        }
        isGeneratingSticker = true
        setOverlay(OverlayMode.NONE)
        val editorInfoSnapshot = currentInputEditorInfo

        serviceScope.launch {
            try {
                val artifact = withContext(Dispatchers.Default) {
                    RgbStickerGenerator.generateCustomImageSticker(
                        context = applicationContext,
                        entry = entry,
                        editorInfo = editorInfoSnapshot
                    )
                }
                if (artifact != null) {
                    RgbStickerGenerator.sendStickerToActiveApp(
                        context = this@RgbKeyboardService,
                        inputConnection = currentInputConnection,
                        editorInfo = currentInputEditorInfo,
                        artifact = artifact
                    )
                    artifact.bitmap.recycle()
                }
            } finally {
                isGeneratingSticker = false
            }
        }
    }

    private fun deleteCustomImageSticker(entry: RgbStickerGenerator.CustomStickerEntry) {
        RgbStickerGenerator.deleteCustomSticker(applicationContext, entry)
        android.widget.Toast.makeText(
            applicationContext,
            getString(R.string.sticker_deleted_toast),
            android.widget.Toast.LENGTH_SHORT
        ).show()
        populateStickerStyleSelector()
    }

    private fun sendPremiumSticker(item: PremiumStickerItem) {
        if (isGeneratingSticker) {
            setOverlay(OverlayMode.NONE)
            return
        }
        PremiumStickerPrefs.recordRecent(applicationContext, item.id)
        isGeneratingSticker = true
        closeStickerPreviewOverlay()
        setOverlay(OverlayMode.NONE)
        val editorInfoSnapshot = currentInputEditorInfo

        serviceScope.launch {
            try {
                val artifact = withContext(Dispatchers.Default) {
                    RgbStickerGenerator.generatePremiumAssetSticker(
                        context = applicationContext,
                        item = item,
                        editorInfo = editorInfoSnapshot
                    )
                }
                if (artifact != null) {
                    RgbStickerGenerator.sendStickerToActiveApp(
                        context = this@RgbKeyboardService,
                        inputConnection = currentInputConnection,
                        editorInfo = currentInputEditorInfo,
                        artifact = artifact
                    )
                    artifact.bitmap.recycle()
                }
            } finally {
                isGeneratingSticker = false
            }
        }
    }

    private fun sendStyledRgbSticker(
        style: RgbStickerStyle,
        phraseOverride: String = pendingStickerPhrase,
        consumeTypedPhrase: Boolean = true
    ) {
        val phrase = phraseOverride.trim()
        if (phrase.isEmpty() || isGeneratingSticker) {
            setOverlay(OverlayMode.NONE)
            return
        }
        isGeneratingSticker = true
        setOverlay(OverlayMode.NONE)
        val editorInfoSnapshot = currentInputEditorInfo

        serviceScope.launch {
            try {
                val artifact = withContext(Dispatchers.Default) {
                    RgbStickerGenerator.generateSticker(
                        context = applicationContext,
                        rawPhrase = phrase,
                        style = style,
                        editorInfo = editorInfoSnapshot
                    )
                }
                if (artifact != null) {
                    val committedDirectly = RgbStickerGenerator.sendStickerToActiveApp(
                        context = this@RgbKeyboardService,
                        inputConnection = currentInputConnection,
                        editorInfo = currentInputEditorInfo,
                        artifact = artifact
                    )
                    if (committedDirectly && consumeTypedPhrase) {
                        withSafeInputConnection { ic ->
                            val before = ic.getTextBeforeCursor(phrase.length + 2, 0)?.toString().orEmpty()
                            if (before.trimEnd().endsWith(phrase)) {
                                val charsToDelete = before.length - before.lastIndexOf(phrase)
                                if (charsToDelete > 0) {
                                    ic.deleteSurroundingText(charsToDelete, 0)
                                }
                            }
                        }
                        refreshSuggestions(immediate = true)
                    }
                    artifact.bitmap.recycle()
                }
            } finally {
                isGeneratingSticker = false
            }
        }
    }

    private fun styleAiTopicTypingBar() {
        val density = resources.displayMetrics.density
        aiTopicTypingBar?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#0B0D21"), Color.parseColor("#161B36"))
        ).apply {
            cornerRadius = 10f * density
            setStroke((1.2f * density).toInt(), Color.parseColor("#8B5CF6"))
        }
        btnAiTopicGenerateNow?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#8B5CF6"), Color.parseColor("#EC4899"))
        ).apply {
            cornerRadius = 8f * density
        }
        btnAiTopicGenerateNow?.setTextColor(Color.WHITE)
        btnAiTopicCancel?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1C2140"))
            cornerRadius = 8f * density
        }
        tvAiTopicDraft?.typeface = bengaliTypeface ?: Typeface.DEFAULT
    }

    private fun styleAiHubChrome() {
        val density = resources.displayMetrics.density
        tvAiTopicBox?.apply {
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#11152B"))
                cornerRadius = 10f * density
                setStroke((1f * density).toInt(), Color.parseColor("#2E2858"))
            }
        }
        btnAiGenerate?.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#8B5CF6"), Color.parseColor("#EC4899"))
        ).apply {
            cornerRadius = 10f * density
        }
        btnAiGenerate?.setTextColor(Color.WHITE)
        btnAiHubClose?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#161B36"))
            cornerRadius = 10f * density
        }
    }

    private fun enterAiTopicTypingMode() {
        isAiTopicTypingMode = true
        isStickerSearchTypingMode = false
        isEmojiSearchTypingMode = false
        setLauncherOpenState(open = false, animated = false)
        activeOverlay = OverlayMode.NONE
        aiHubPanel?.visibility = View.GONE
        clipboardPanel?.visibility = View.GONE
        emojiPanel?.visibility = View.GONE
        stickerPanel?.visibility = View.GONE
        keyboardSettingsPanel?.visibility = View.GONE
        stickerSearchTypingBar?.visibility = View.GONE
        emojiSearchTypingBar?.visibility = View.GONE
        applyToolbarCenterMode(SmartToolbarContentMode.IDLE_EMPTY)
        aiTopicTypingBar?.visibility = View.VISIBLE
        keyboardView?.visibility = View.VISIBLE
        refreshAiTopicDraftViews()
        updateToolbarTints()
        updateKeyboardHeightForLanguage(currentSettings.activeLanguageId)
    }

    private fun handleAiTopicKeyInput(key: String) {
        when (key) {
            "DEL" -> {
                if (aiTopicDraft.isNotEmpty()) {
                    val lastCp = aiTopicDraft.codePointBefore(aiTopicDraft.length)
                    aiTopicDraft = aiTopicDraft.substring(0, aiTopicDraft.length - Character.charCount(lastCp))
                }
            }
            "ENTER" -> {
                isAiTopicTypingMode = false
                triggerAiShayariGeneration()
                setOverlay(OverlayMode.AI_HUB)
                return
            }
            " " -> {
                if (aiTopicDraft.isNotEmpty() && !aiTopicDraft.endsWith(" ") && aiTopicDraft.length < 28) {
                    aiTopicDraft += " "
                }
            }
            else -> {
                if (aiTopicDraft.length + key.length <= 28) {
                    aiTopicDraft += key
                }
            }
        }
        refreshAiTopicDraftViews()
    }

    private fun refreshAiTopicDraftViews() {
        val hint = getString(R.string.ai_hub_topic_hint)
        val hasDraft = aiTopicDraft.isNotBlank()
        tvAiTopicBox?.text = if (hasDraft) aiTopicDraft else hint
        tvAiTopicBox?.setTextColor(
            if (hasDraft) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8")
        )
        tvAiTopicDraft?.text = if (hasDraft) {
            "${getString(R.string.ai_hub_topic_mode_label)} $aiTopicDraft|"
        } else {
            "${getString(R.string.ai_hub_topic_mode_label)} $hint"
        }
    }

    private fun triggerAiShayariGeneration() {
        aiGenerationSeed += 1
        generatedAiResult = ShayariVault.generatePoeticShayaris(aiTopicDraft, aiGenerationSeed)
        expandedShayariIndex = null
        renderAiHubPanel()
        aiShayariScroll?.scrollTo(0, 0)
    }

    private fun renderAiHubPanel() {
        refreshAiTopicDraftViews()
        renderAiCategoryTabs()
        renderAiQuickTopicsOrBanner()
        renderAiShayariCards()
    }

    private fun renderAiCategoryTabs() {
        val container = aiCategoryTabs ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density

        PoetryQuotesCatalog.categories.forEach { category ->
            val isSelected = generatedAiResult == null && !useQuickReplyTab && selectedPoetryCategoryId == category.id
            val accentColor = category.accentHex
            val tab = TextView(this).apply {
                text = "${category.emoji} ${category.englishTitle}"
                textSize = 11.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                if (isSelected) setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isSelected) accentColor else Color.parseColor("#CBD5E1"))
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding((10 * density).toInt(), (3 * density).toInt(), (10 * density).toInt(), (3 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(
                        if (isSelected) Color.argb(
                            54,
                            Color.red(accentColor),
                            Color.green(accentColor),
                            Color.blue(accentColor)
                        ) else Color.parseColor("#11152B")
                    )
                    cornerRadius = 999f * density
                    setStroke(
                        (1.2f * density).toInt(),
                        if (isSelected) accentColor else Color.parseColor("#2E2858")
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (28 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    selectedPoetryCategoryId = category.id
                    useQuickReplyTab = false
                    generatedAiResult = null
                    expandedShayariIndex = null
                    renderAiHubPanel()
                    aiShayariScroll?.scrollTo(0, 0)
                }
            }
            container.addView(tab)
        }

        BanglaRomanShayariCatalog.sections.forEach { section ->
            val isSelected = generatedAiResult == null && !useQuickReplyTab && selectedPoetryCategoryId == null && section.id == selectedDualSectionId
            val accentColor = BanglaRomanShayariCatalog.sectionAccentHex(section.id)
            val emoji = BanglaRomanShayariCatalog.sectionEmoji(section.id)
            val tab = TextView(this).apply {
                text = "$emoji ${section.title} (${section.items.size})"
                textSize = 11.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                if (isSelected) setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isSelected) accentColor else Color.parseColor("#CBD5E1"))
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding((10 * density).toInt(), (3 * density).toInt(), (10 * density).toInt(), (3 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(
                        if (isSelected) Color.argb(
                            54,
                            Color.red(accentColor),
                            Color.green(accentColor),
                            Color.blue(accentColor)
                        ) else Color.parseColor("#11152B")
                    )
                    cornerRadius = 999f * density
                    setStroke(
                        (1.2f * density).toInt(),
                        if (isSelected) accentColor else Color.parseColor("#2E2858")
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (28 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    selectedPoetryCategoryId = null
                    selectedDualSectionId = section.id
                    useQuickReplyTab = false
                    dualShayariVisibleLimit = 30
                    generatedAiResult = null
                    expandedShayariIndex = null
                    renderAiHubPanel()
                    aiShayariScroll?.scrollTo(0, 0)
                }
            }
            container.addView(tab)
        }

        val quickCat = ShayariCategory.QUICK_REPLY
        val isQuickSelected = generatedAiResult == null && useQuickReplyTab
        val quickTab = TextView(this).apply {
            text = "${quickCat.emoji} ${quickCat.tabTitle}"
            textSize = 11.5f
            typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
            if (isQuickSelected) setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (isQuickSelected) quickCat.accentHex else Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding((10 * density).toInt(), (3 * density).toInt(), (10 * density).toInt(), (3 * density).toInt())
            background = GradientDrawable().apply {
                setColor(
                    if (isQuickSelected) Color.argb(
                        54,
                        Color.red(quickCat.accentHex),
                        Color.green(quickCat.accentHex),
                        Color.blue(quickCat.accentHex)
                    ) else Color.parseColor("#11152B")
                )
                cornerRadius = 999f * density
                setStroke(
                    (1.2f * density).toInt(),
                    if (isQuickSelected) quickCat.accentHex else Color.parseColor("#2E2858")
                )
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (28 * density).toInt()
            ).apply {
                marginEnd = (6 * density).toInt()
            }
            setOnClickListener {
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                selectedPoetryCategoryId = null
                useQuickReplyTab = true
                generatedAiResult = null
                expandedShayariIndex = null
                renderAiHubPanel()
                aiShayariScroll?.scrollTo(0, 0)
            }
        }
        container.addView(quickTab)
    }

    private fun renderAiQuickTopicsOrBanner() {
        val container = aiQuickTopicsContainer ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density

        val gen = generatedAiResult
        if (gen != null) {
            val backChip = TextView(this).apply {
                text = getString(R.string.ai_hub_back_to_vault)
                textSize = 10.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#FBBF24"))
                gravity = Gravity.CENTER
                setPadding((9 * density).toInt(), (2 * density).toInt(), (9 * density).toInt(), (2 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1C2140"))
                    cornerRadius = 999f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#FBBF24"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (24 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    generatedAiResult = null
                    expandedShayariIndex = null
                    renderAiHubPanel()
                }
            }
            container.addView(backChip)

            val labelChip = TextView(this).apply {
                text = if (gen.usedFallbackTheme) {
                    "✨ কিউরেটেড থিম: ${gen.resolvedTopic}"
                } else {
                    "✨ বিষয়: ${gen.resolvedTopic} (৪টি শায়ারি)"
                }
                textSize = 11f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#00E5FF"))
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (24 * density).toInt()
                )
            }
            container.addView(labelChip)
            return
        }

        if (!useQuickReplyTab) {
            val switcher = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((2 * density).toInt(), (2 * density).toInt(), (2 * density).toInt(), (2 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#11152B"))
                    cornerRadius = 999f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#2E2858"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (24 * density).toInt()
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
            }

            if (selectedPoetryCategoryId != null) {
                fun addPoetryLangPill(label: String, isEnglishMode: Boolean) {
                    val selected = usePoetryEnglish == isEnglishMode
                    val pill = TextView(this).apply {
                        text = label
                        textSize = 10f
                        typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(if (selected) Color.parseColor("#04151F") else Color.parseColor("#CBD5E1"))
                        gravity = Gravity.CENTER
                        setPadding((8 * density).toInt(), 0, (8 * density).toInt(), 0)
                        background = GradientDrawable().apply {
                            setColor(if (selected) Color.parseColor("#00E5FF") else Color.TRANSPARENT)
                            cornerRadius = 999f * density
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.MATCH_PARENT
                        )
                        setOnClickListener {
                            if (usePoetryEnglish != isEnglishMode) {
                                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                                usePoetryEnglish = isEnglishMode
                                expandedShayariIndex = null
                                renderAiQuickTopicsOrBanner()
                                renderAiShayariCards()
                            }
                        }
                    }
                    switcher.addView(pill)
                }

                addPoetryLangPill("বাংলা", false)
                addPoetryLangPill("English", true)
            } else {
                fun addModePill(label: String, isRomanMode: Boolean) {
                    val selected = useRomanizedShayari == isRomanMode
                    val pill = TextView(this).apply {
                        text = label
                        textSize = 10f
                        typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(if (selected) Color.parseColor("#04151F") else Color.parseColor("#CBD5E1"))
                        gravity = Gravity.CENTER
                        setPadding((8 * density).toInt(), 0, (8 * density).toInt(), 0)
                        background = GradientDrawable().apply {
                            setColor(if (selected) Color.parseColor("#00E5FF") else Color.TRANSPARENT)
                            cornerRadius = 999f * density
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.MATCH_PARENT
                        )
                        setOnClickListener {
                            if (useRomanizedShayari != isRomanMode) {
                                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                                useRomanizedShayari = isRomanMode
                                hasManualScriptToggle = true
                                expandedShayariIndex = null
                                renderAiQuickTopicsOrBanner()
                                renderAiShayariCards()
                            }
                        }
                    }
                    switcher.addView(pill)
                }

                addModePill("বাংলা", false)
                addModePill("Roman", true)
            }
            container.addView(switcher)
        }

        ShayariVault.quickTopicSuggestions.forEach { topic ->
            val chip = TextView(this).apply {
                text = "✨ $topic"
                textSize = 10.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT
                setTextColor(Color.parseColor("#C4B5FD"))
                gravity = Gravity.CENTER
                setPadding((9 * density).toInt(), (2 * density).toInt(), (9 * density).toInt(), (2 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#11152B"))
                    cornerRadius = 999f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#2E2858"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (24 * density).toInt()
                ).apply {
                    marginEnd = (5 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    aiTopicDraft = topic
                    triggerAiShayariGeneration()
                }
            }
            container.addView(chip)
        }
    }

    private fun renderAiShayariCards() {
        val container = aiShayariContainer ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density

        val gen = generatedAiResult
        if (gen != null || useQuickReplyTab) {
            val effectiveCategory = if (gen != null) ShayariCategory.ROMANTIC else ShayariCategory.QUICK_REPLY
            val lines = gen?.lines ?: ShayariVault.linesForCategory(ShayariCategory.QUICK_REPLY)
            lines.forEachIndexed { idx, line ->
                val isExpanded = expandedShayariIndex == idx
                val variations = ShayariVault.buildVariations(line, effectiveCategory)
                addShayariCardView(
                    container = container,
                    density = density,
                    primaryText = line,
                    secondaryHint = null,
                    accentColor = effectiveCategory.accentHex,
                    isExpanded = isExpanded,
                    variations = variations,
                    onToggleExpand = {
                        feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                        expandedShayariIndex = if (isExpanded) null else idx
                        renderAiShayariCards()
                    }
                )
            }
            return
        }

        val poetryCategory = selectedPoetryCategoryId?.let { id ->
            PoetryQuotesCatalog.categories.firstOrNull { it.id == id }
        }
        if (poetryCategory != null) {
            poetryCategory.items.forEachIndexed { idx, entry ->
                val isExpanded = expandedShayariIndex == idx
                val primaryText = entry.textForEnglish(usePoetryEnglish)
                val alternateText = entry.textForEnglish(!usePoetryEnglish)
                val variations = listOf(
                    ShayariVariation("Insert বাংলা", entry.bengaliText),
                    ShayariVariation("Insert English", entry.englishText)
                )
                addShayariCardView(
                    container = container,
                    density = density,
                    primaryText = primaryText,
                    secondaryHint = alternateText,
                    accentColor = poetryCategory.accentHex,
                    isExpanded = isExpanded,
                    variations = variations,
                    onToggleExpand = {
                        feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                        expandedShayariIndex = if (isExpanded) null else idx
                        renderAiShayariCards()
                    }
                )
            }
            return
        }

        val activeSection = BanglaRomanShayariCatalog.sections.firstOrNull { it.id == selectedDualSectionId }
            ?: BanglaRomanShayariCatalog.sections.first()
        val accentColor = BanglaRomanShayariCatalog.sectionAccentHex(activeSection.id)
        val mappedCategory = BanglaRomanShayariCatalog.toShayariCategory(activeSection.id)
        val visibleItems = activeSection.items.take(dualShayariVisibleLimit)

        visibleItems.forEachIndexed { idx, entry ->
            val isExpanded = expandedShayariIndex == idx
            val primaryText = entry.getTextByMode(useRomanizedShayari)
            val alternateText = entry.getTextByMode(!useRomanizedShayari)
            val baseVariations = ShayariVault.buildVariations(primaryText, mappedCategory)
            val shortChip = baseVariations.firstOrNull { it.chipLabel == "সংক্ষিপ্ত রূপ" }
                ?: ShayariVariation("সংক্ষিপ্ত রূপ", primaryText)
            val emojiChip = baseVariations.firstOrNull { it.chipLabel == "ইমোজি স্টাইল" }
                ?: ShayariVariation("ইমোজি স্টাইল", primaryText)
            val crossLabel = if (useRomanizedShayari) "বাংলায় পাঠান" else "Roman পাঠান"
            val variations = listOf(
                shortChip,
                emojiChip,
                ShayariVariation(crossLabel, alternateText),
                ShayariVariation("সরাসরি পাঠান", primaryText)
            )
            addShayariCardView(
                container = container,
                density = density,
                primaryText = primaryText,
                secondaryHint = alternateText,
                accentColor = accentColor,
                isExpanded = isExpanded,
                variations = variations,
                onToggleExpand = {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                    expandedShayariIndex = if (isExpanded) null else idx
                    renderAiShayariCards()
                }
            )
        }

        val remaining = activeSection.items.size - visibleItems.size
        if (remaining > 0) {
            val nextBatch = minOf(30, remaining)
            val loadMoreBtn = TextView(this).apply {
                text = "আরও ${nextBatch}টি দেখুন (${visibleItems.size}/${activeSection.items.size})"
                textSize = 11.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#00E5FF"))
                gravity = Gravity.CENTER
                setPadding((12 * density).toInt(), (8 * density).toInt(), (12 * density).toInt(), (8 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#161B36"))
                    cornerRadius = 11f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#00E5FF"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
                    dualShayariVisibleLimit += 30
                    renderAiShayariCards()
                }
            }
            container.addView(loadMoreBtn)
        }
    }

    private fun addShayariCardView(
        container: LinearLayout,
        density: Float,
        primaryText: String,
        secondaryHint: String?,
        accentColor: Int,
        isExpanded: Boolean,
        variations: List<ShayariVariation>,
        onToggleExpand: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padH = (11 * density).toInt()
            val padV = (8 * density).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(if (isExpanded) Color.parseColor("#161B36") else Color.parseColor("#11152B"))
                cornerRadius = 11f * density
                setStroke(
                    ((if (isExpanded) 1.3f else 1f) * density).toInt().coerceAtLeast(1),
                    if (isExpanded) accentColor else Color.parseColor("#2E2858")
                )
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (6 * density).toInt()
            }
            setOnClickListener { onToggleExpand() }
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val lineTv = TextView(this).apply {
            text = primaryText
            textSize = 12.5f
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            setTextColor(Color.parseColor("#F8FAFC"))
            setLineSpacing(2f * density, 1f)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginEnd = (8 * density).toInt()
            }
        }
        topRow.addView(lineTv)

        val insertBtn = TextView(this).apply {
            text = "Insert"
            textSize = 11f
            typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
            minHeight = (34 * density).toInt()
            setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#13274A"), Color.parseColor("#251646"))
            ).apply {
                cornerRadius = 9f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), accentColor)
            }
            setOnClickListener {
                feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                handleCommitText("$primaryText ")
                expandedShayariIndex = null
                renderAiShayariCards()
            }
        }
        topRow.addView(insertBtn)
        card.addView(topRow)

        if (!secondaryHint.isNullOrBlank()) {
            val hintTv = TextView(this).apply {
                text = secondaryHint
                textSize = 10.5f
                typeface = bengaliTypeface ?: Typeface.DEFAULT
                setTextColor(Color.parseColor("#94A3B8"))
                maxLines = if (isExpanded) 3 else 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (3 * density).toInt()
                }
            }
            card.addView(hintTv)
        }

        if (isExpanded) {
            val gridWrapper = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (7 * density).toInt()
                }
            }
            variations.chunked(2).forEachIndexed { rowIdx, pair ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        if (rowIdx == 0) bottomMargin = (5 * density).toInt()
                    }
                }
                pair.forEachIndexed { colIdx, variation ->
                    val isDirect = variation.chipLabel == "সরাসরি পাঠান"
                    val chipTv = TextView(this).apply {
                        text = variation.chipLabel
                        textSize = 11f
                        typeface = bengaliTypeface ?: Typeface.DEFAULT_BOLD
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(if (isDirect) Color.WHITE else Color.parseColor("#00E5FF"))
                        gravity = Gravity.CENTER
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(
                            (8 * density).toInt(),
                            (6 * density).toInt(),
                            (8 * density).toInt(),
                            (6 * density).toInt()
                        )
                        background = GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            if (isDirect) {
                                intArrayOf(Color.parseColor("#8B5CF6"), Color.parseColor("#EC4899"))
                            } else {
                                intArrayOf(Color.parseColor("#11152B"), Color.parseColor("#161B36"))
                            }
                        ).apply {
                            cornerRadius = 8f * density
                            if (!isDirect) {
                                setStroke((1f * density).toInt(), Color.parseColor("#8B5CF6"))
                            }
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply {
                            if (colIdx == 0) marginEnd = (6 * density).toInt()
                        }
                        setOnClickListener {
                            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                            handleCommitText("${variation.text} ")
                            expandedShayariIndex = null
                            renderAiShayariCards()
                        }
                    }
                    row.addView(chipTv)
                }
                gridWrapper.addView(row)
            }
            card.addView(gridWrapper)
        }

        container.addView(card)
    }

    private fun renderClipboardSnippets(snippets: List<String>) {
        val container = clipboardContainer ?: return
        val emptyView = tvClipboardEmpty
        val autoShotDisabled = !clipboardManager.isScreenshotAutoDetectionEnabled.value
        tvClipboardAutoShotHint?.apply {
            visibility = if (autoShotDisabled) View.VISIBLE else View.GONE
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111B33"))
                cornerRadius = 8f * resources.displayMetrics.density
                setStroke((1f * resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.parseColor("#4400E5FF"))
            }
        }
        container.removeAllViews()

        if (snippets.isEmpty()) {
            emptyView?.visibility = View.VISIBLE
            return
        }
        emptyView?.visibility = View.GONE

        val density = resources.displayMetrics.density
        snippets.forEach { clip ->
            val card = TextView(this).apply {
                text = clip
                setTextColor(Color.parseColor("#F8FAFC"))
                textSize = 13f
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                val padH = (12 * density).toInt()
                val padV = (10 * density).toInt()
                setPadding(padH, padV, padH, padV)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#11152B"))
                    cornerRadius = 10f * density
                    setStroke((1f * density).toInt(), Color.parseColor("#2E2858"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (6 * density).toInt()
                }
                setOnClickListener {
                    feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
                    val outText = if (currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
                        BengaliTransliterator.containsBengaliScript(clip)
                    ) {
                        BengaliTransliterator.transliterate(clip, capitalizeSentences = true)
                    } else {
                        clip
                    }
                    handleCommitText(outText)
                    setOverlay(OverlayMode.NONE)
                }
            }
            container.addView(card)
        }
    }

    private fun resolveAdaptiveLayoutMetrics(
        langId: String = currentSettings.activeLanguageId
    ): AdaptiveKeyboardLayoutMetrics {
        val layoutLookupId = if (langId == LanguageCatalog.BANGLISH_ID) "bn" else langId
        val activeDyn = languagePackManager.loadLayoutFromDisk(layoutLookupId)
        val symbolsActive = keyboardView?.isSymbolsOpen() == true
        val layoutSpec = LanguageLayoutSpec.from(
            languageId = langId,
            dynamicLayout = activeDyn,
            showNumberRow = currentSettings.showNumberRow,
            isNumberPad = isNumberPadActive,
            isSymbols = symbolsActive
        )
        val env = ImeEnvironmentMeasurement.collect(
            context = this,
            imeContainerView = imeKeyboardContainer,
            rootView = imeRootView,
            latestWindowInsets = latestRootWindowInsets
        )
        return LanguageLayoutMeasurementEngine.measure(
            env = env,
            layoutSpec = layoutSpec,
            heightPreset = currentSettings.heightPreset
        )
    }

    private fun resolveResponsiveMetrics(langId: String = currentSettings.activeLanguageId): ResponsiveKeyboardMetrics {
        return resolveAdaptiveLayoutMetrics(langId).toResponsiveMetrics()
    }

    private fun resolveAlreadyConsumedBottomInsetPx(
        container: View?,
        reportedBottomInsetPx: Int
    ): Int {
        if (reportedBottomInsetPx <= 0) return 0
        val decor = window?.window?.decorView
        if (container != null && decor != null && decor.height > 0 && container.height > 0 && container.isShown) {
            val containerLoc = IntArray(2)
            container.getLocationInWindow(containerLoc)
            val containerBottomInWindow = containerLoc[1] + container.height
            val spaceBelowInWindow = (decor.height - containerBottomInWindow).coerceAtLeast(0)

            var ancestorBottomReservedPx = 0
            var cur = container.parent as? View
            while (cur != null && cur !== decor) {
                ancestorBottomReservedPx += cur.paddingBottom.coerceAtLeast(0)
                cur = cur.parent as? View
            }
            ancestorBottomReservedPx += decor.paddingBottom.coerceAtLeast(0)

            val totalConsumed = maxOf(spaceBelowInWindow, ancestorBottomReservedPx)
            return totalConsumed.coerceIn(0, reportedBottomInsetPx)
        }
        // Pre-layout: on API < 35 this IME does not disable decorFitsSystemWindows, so SoftInputWindow
        // positions the input frame above the navigation bar and already consumes the bottom inset.
        return if (Build.VERSION.SDK_INT < 35) reportedBottomInsetPx else 0
    }

    private fun resolveVisibleInlineBarHeightPx(inlineBarPx: Int): Int {
        val hasVisibleInlineBar = listOf(voiceBar, aiTopicTypingBar, stickerSearchTypingBar, emojiSearchTypingBar)
            .any { it?.visibility == View.VISIBLE }
        return if (hasVisibleInlineBar) inlineBarPx else 0
    }

    private fun updateKeyboardHeightForLanguage(langId: String) {
        val adaptive = resolveAdaptiveLayoutMetrics(langId)
        val metrics = adaptive.toResponsiveMetrics()
        lastAdaptiveMetrics = adaptive
        lastKeyboardMetrics = metrics

        val density = resources.displayMetrics.density
        val container = imeKeyboardContainer
        val inlineBarPx = (metrics.inlineActionBarHeightDp * density).toInt()
        val visibleInlineBarPx = resolveVisibleInlineBarHeightPx(inlineBarPx)
        val alreadyConsumedInsetPx = resolveAlreadyConsumedBottomInsetPx(
            container = container,
            reportedBottomInsetPx = adaptive.environment.effectiveBottomInsetPx
        )
        val isAiHubActive = activeOverlay == OverlayMode.AI_HUB
        val plan = InternalKeyboardHeightDistributor.distribute(
            adaptive = adaptive,
            density = density,
            alreadyConsumedBottomInsetPx = alreadyConsumedInsetPx,
            visibleInlineBarHeightPx = visibleInlineBarPx,
            isAiHubActive = isAiHubActive
        )
        lastHeightDistributionPlan = plan
        baseImeBottomPadPx = plan.effectiveBottomPadPx

        val desiredLeft = adaptive.desiredContainerLeftPaddingPx
        val desiredRight = adaptive.desiredContainerRightPaddingPx
        val desiredBottom = plan.effectiveBottomPadPx

        val containerPaddingMatches = container == null || (
            container.paddingLeft == desiredLeft &&
                container.paddingRight == desiredRight &&
                container.paddingBottom == desiredBottom
            )
        val containerHeightMatches = container == null || container.layoutParams?.height == plan.targetContainerHeightPx
        val kbLp = keyboardView?.layoutParams as? LinearLayout.LayoutParams
        val keyboardFlexMatches = kbLp != null && kbLp.height == 0 && kbLp.weight == 1f

        var combinedFingerprint = adaptive.layoutFingerprint
        combinedFingerprint = 31 * combinedFingerprint + plan.targetContainerHeightPx
        combinedFingerprint = 31 * combinedFingerprint + plan.distributedDeckHeightPx
        combinedFingerprint = 31 * combinedFingerprint + plan.effectiveBottomPadPx
        combinedFingerprint = 31 * combinedFingerprint + plan.visibleInlineBarHeightPx
        combinedFingerprint = 31 * combinedFingerprint + plan.alreadyConsumedBottomInsetPx
        combinedFingerprint = 31 * combinedFingerprint + if (isAiHubActive) 1 else 0

        if (lastAdaptiveFingerprint == combinedFingerprint &&
            containerPaddingMatches &&
            containerHeightMatches &&
            keyboardFlexMatches
        ) {
            keyboardView?.applyAdaptiveLayoutMetrics(adaptive)
            return
        }
        lastAdaptiveFingerprint = combinedFingerprint

        isApplyingAdaptiveLayout = true
        try {
            if (container != null && !containerPaddingMatches) {
                container.setPadding(desiredLeft, 0, desiredRight, desiredBottom)
            }
            if (container != null && !containerHeightMatches) {
                container.layoutParams?.let { lp ->
                    lp.height = plan.targetContainerHeightPx
                    container.layoutParams = lp
                }
            }

            val toolbarPx = plan.toolbarHeightPx
            topBarContainer?.layoutParams?.let { lp ->
                if (lp.height != toolbarPx) {
                    lp.height = toolbarPx
                    topBarContainer?.layoutParams = lp
                }
            }
            val toolbarMarginVPx = (metrics.toolbarInnerMarginVerticalDp * density).toInt()
            (topBarScroll?.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                if (lp.topMargin != toolbarMarginVPx || lp.bottomMargin != toolbarMarginVPx) {
                    lp.topMargin = toolbarMarginVPx
                    lp.bottomMargin = toolbarMarginVPx
                    topBarScroll?.layoutParams = lp
                }
            }

            val chipPx = (metrics.suggestionChipHeightDp * density).toInt()
            btnInlineAllClear?.layoutParams?.let { lp ->
                if (lp.height != chipPx) {
                    lp.height = chipPx
                    btnInlineAllClear?.layoutParams = lp
                }
            }

            listOf(voiceBar, aiTopicTypingBar, stickerSearchTypingBar, emojiSearchTypingBar).forEach { bar ->
                bar?.layoutParams?.let { lp ->
                    if (lp.height != inlineBarPx) {
                        lp.height = inlineBarPx
                        bar.layoutParams = lp
                    }
                }
            }

            (smartClipPopup?.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                val targetPopupH = ((metrics.suggestionChipHeightDp + 6) * density).toInt()
                if (lp.topMargin != 0 || lp.height != targetPopupH) {
                    lp.topMargin = 0
                    lp.height = targetPopupH
                    smartClipPopup?.layoutParams = lp
                }
            }
            (cursorZoomLoupe?.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                val targetLoupeTop = ((metrics.toolbarHeightDp - 4).coerceAtLeast(30) * density).toInt()
                if (lp.topMargin != targetLoupeTop) {
                    lp.topMargin = targetLoupeTop
                    cursorZoomLoupe?.layoutParams = lp
                }
            }

            listOf(
                keyboardView,
                clipboardPanel,
                emojiPanel,
                stickerPanel,
                keyboardSettingsPanel,
                trialLockPanel,
                aiHubPanel
            ).forEach { view ->
                val lp = view?.layoutParams as? LinearLayout.LayoutParams
                if (lp != null && (lp.height != 0 || lp.weight != 1f)) {
                    lp.height = 0
                    lp.weight = 1f
                    view.layoutParams = lp
                }
            }

            keyboardView?.applyAdaptiveLayoutMetrics(adaptive)
            container?.post { logKeyboardHeightDiagnosticsIfChanged() }
        } finally {
            isApplyingAdaptiveLayout = false
        }
    }

    private fun logKeyboardHeightDiagnosticsIfChanged() {
        val adaptive = lastAdaptiveMetrics ?: return
        val plan = lastHeightDistributionPlan ?: return
        val container = imeKeyboardContainer ?: return
        val kb = keyboardView ?: return
        val rowReport = kb.measureInternalRowsReport()
        val measuredInlineBarH = listOfNotNull(voiceBar, aiTopicTypingBar, stickerSearchTypingBar, emojiSearchTypingBar)
            .filter { it.visibility == View.VISIBLE }
            .sumOf { it.height.coerceAtLeast(0) }
        val internalDeckPadPx = ((adaptive.deckPadTopDp + adaptive.deckPadBottomDp) * resources.displayMetrics.density).toInt()
        val snapshot = InternalKeyboardHeightDistributor.buildDiagnosticSnapshot(
            languageId = currentSettings.activeLanguageId,
            rowCount = rowReport.rowCount,
            density = resources.displayMetrics.density,
            plan = plan,
            measuredImeContainerHeightPx = container.height,
            measuredToolbarHeightPx = topBarContainer?.height ?: 0,
            measuredInlineBarHeightPx = measuredInlineBarH,
            measuredDeckHeightPx = kb.height,
            measuredKeyRowsTotalHeightPx = rowReport.keyRowsTotalHeightPx,
            measuredBottomRowHeightPx = rowReport.bottomRowHeightPx,
            decorHeightPx = window?.window?.decorView?.height ?: 0,
            deckInternalPaddingPx = internalDeckPadPx
        )
        val logLine = snapshot.toLogLine()
        if (logLine != lastHeightDiagnosticSignature) {
            lastHeightDiagnosticSignature = logLine
            Log.i("ZaraKeyboardHeightDiag", logLine)
        }
    }

    private fun applySettingsToViews(settings: KeyboardSettings) {
        val effectiveSettings = if (!isBanglishAllowed(currentLicenseState) &&
            settings.activeLanguageId == LanguageCatalog.BANGLISH_ID
        ) {
            settings.copy(activeLanguageId = LanguageCatalog.ENGLISH_ID)
        } else {
            settings
        }
        currentSettings = effectiveSettings
        if (::feedbackEngine.isInitialized) {
            feedbackEngine.preloadProfile(effectiveSettings.switchSound)
        }
        updateKeyboardHeightForLanguage(effectiveSettings.activeLanguageId)
        keyboardView?.setVipVisualsEnabled(true)
        keyboardView?.setTouchResponseBlocked(effectiveSettings.touchEffect == TouchTypingEffect.NONE)
        keyboardView?.updateSettings(effectiveSettings)
        applyTrialLockState()
        updateToolbarTints()
        if (activeOverlay == OverlayMode.SETTINGS) {
            imeKeyboardSettingsController?.render(effectiveSettings)
        }
        if (activeOverlay == OverlayMode.EMOJI) {
            btnEmojiSkinTone?.text = effectiveSettings.emojiSkinTone.sampleHand
            renderEmojiSections(scrollToTop = false)
        }
        refreshSuggestions(immediate = true)
    }

    private fun syncVipVisualsQuietly() {
        val now = SystemClock.uptimeMillis()
        if (now - lastVipSyncMs < VIP_SYNC_INTERVAL_MS) return
        lastVipSyncMs = now
        serviceScope.launch(Dispatchers.Default) {
            val state = trialLicenseManager.refreshState()
            withContext(Dispatchers.Main) {
                val changed = state.isRgbThemesUnlocked != currentLicenseState.isRgbThemesUnlocked ||
                    state.isBanglishUnlocked != currentLicenseState.isBanglishUnlocked ||
                    state.isAiHubUnlocked != currentLicenseState.isAiHubUnlocked ||
                    state.isRgbStickerUnlocked != currentLicenseState.isRgbStickerUnlocked
                currentLicenseState = state
                if (changed) {
                    syncTrialVisualStateFromService(state)
                    applyTrialLockState()
                }
            }
        }
    }

    private fun styleSmartClipPopupViews() {
        val density = resources.displayMetrics.density
        val pillRadiusPx = 999f * density
        val strokePx = (1.4f * density).toInt().coerceAtLeast(1)
        val glowRing = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#00E5FF"),
                Color.parseColor("#7C3AED"),
                Color.parseColor("#F41E9C"),
                Color.parseColor("#F5C84C")
            )
        ).apply {
            cornerRadius = pillRadiusPx
        }
        val innerFill = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#EB0F172A"),
                Color.parseColor("#EB1B1E2E"),
                Color.parseColor("#EB221433")
            )
        ).apply {
            cornerRadius = (pillRadiusPx - strokePx).coerceAtLeast(1f)
        }
        smartClipPopup?.background = LayerDrawable(arrayOf(glowRing, innerFill)).apply {
            setLayerInset(1, strokePx, strokePx, strokePx, strokePx)
        }

        smartClipThumbContainer?.apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111318"))
                cornerRadius = 7f * density
                setStroke((0.8f * density).toInt().coerceAtLeast(1), Color.parseColor("#55FFFFFF"))
            }
            clipToOutline = true
        }

        btnSmartClipClose?.background = GradientDrawable().apply {
            setColor(Color.parseColor("#33FFFFFF"))
            cornerRadius = 999f * density
        }
    }

    private fun updateSmartClipPopup(
        candidate: SmartClipPopupCandidate?,
        langId: String
    ) {
        val popup = smartClipPopup ?: return
        if (candidate == null ||
            isLauncherOpen ||
            activeOverlay != OverlayMode.NONE ||
            isAiTopicTypingMode ||
            isStickerSearchTypingMode ||
            isEmojiSearchTypingMode ||
            latestVoiceState.isListening
        ) {
            popup.visibility = View.GONE
            return
        }
        val isBanglaOrBanglish = langId == "bn" || langId == LanguageCatalog.BANGLISH_ID
        val alreadyRenderedSame = activeSmartClipCandidate == candidate && popup.visibility == View.VISIBLE
        if (alreadyRenderedSame) {
            if (candidate.isScreenshot) {
                tvSmartClipLabel?.text = if (isBanglaOrBanglish) {
                    getString(R.string.smart_shot_tap_label_bn)
                } else {
                    getString(R.string.smart_shot_tap_label)
                }
            }
            return
        }
        activeSmartClipCandidate = candidate

        val density = resources.displayMetrics.density
        if (candidate.isScreenshot) {
            ivSmartClipTypeIcon?.visibility = View.VISIBLE
            ivSmartClipTypeIcon?.setImageResource(R.drawable.ic_kb_image)
            tvSmartClipLabel?.text = if (isBanglaOrBanglish) {
                getString(R.string.smart_shot_tap_label_bn)
            } else {
                getString(R.string.smart_shot_tap_label)
            }
            val cached = if (screenshotThumbCacheUri == candidate.screenshotUri) {
                screenshotThumbCacheBitmap?.takeIf { !it.isRecycled }
            } else {
                null
            }
            if (cached != null) {
                tvSmartClipFallbackBadge?.visibility = View.GONE
                ivSmartClipIcon?.apply {
                    visibility = View.VISIBLE
                    setPadding(0, 0, 0, 0)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    clearColorFilter()
                    setImageBitmap(cached)
                }
            } else {
                ivSmartClipIcon?.visibility = View.GONE
                tvSmartClipFallbackBadge?.apply {
                    text = if (isBanglaOrBanglish) "ছ" else "IMG"
                    visibility = View.VISIBLE
                }
                val uriStr = candidate.screenshotUri
                serviceScope.launch(Dispatchers.IO) {
                    val bmp = runCatching {
                        contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeStream(stream, null, opts)
                        }
                    }.getOrNull()
                    if (bmp != null) {
                        withContext(Dispatchers.Main) {
                            screenshotThumbCacheUri = uriStr
                            screenshotThumbCacheBitmap = bmp
                            if (activeSmartClipCandidate?.screenshotUri == uriStr &&
                                smartClipPopup?.visibility == View.VISIBLE
                            ) {
                                tvSmartClipFallbackBadge?.visibility = View.GONE
                                ivSmartClipIcon?.apply {
                                    visibility = View.VISIBLE
                                    setPadding(0, 0, 0, 0)
                                    scaleType = ImageView.ScaleType.CENTER_CROP
                                    clearColorFilter()
                                    setImageBitmap(bmp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            ivSmartClipTypeIcon?.visibility = View.GONE
            tvSmartClipFallbackBadge?.visibility = View.GONE
            val padPx = (6 * density).toInt()
            ivSmartClipIcon?.apply {
                visibility = View.VISIBLE
                setPadding(padPx, padPx, padPx, padPx)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(Color.parseColor("#26F7FD"), PorterDuff.Mode.SRC_IN)
                setImageResource(R.drawable.ic_kb_copy)
            }
            tvSmartClipLabel?.text = candidate.copiedText
        }

        if (popup.visibility != View.VISIBLE) {
            popup.alpha = 0f
            popup.scaleX = 0.94f
            popup.scaleY = 0.94f
            popup.visibility = View.VISIBLE
            popup.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140L).start()
        }
    }

    private fun handleSmartClipPopupTap() {
        val candidate = activeSmartClipCandidate ?: return
        if (candidate.isScreenshot) {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = true)
            val clipToPaste = clipboardManager.latestScreenshotClip.value ?: ScreenshotClip(
                uri = Uri.parse(candidate.screenshotUri),
                timestampMs = System.currentTimeMillis()
            )
            dismissOneTimeClipChips()
            handleScreenshotQuickPaste(clipToPaste)
        } else {
            feedbackEngine.triggerKeyFeedback(currentSettings, isModifier = false)
            val isBanglishMode = isBanglishVipActive()
            val outClip = if (isBanglishMode &&
                BengaliTransliterator.containsBengaliScript(candidate.copiedText)
            ) {
                BengaliTransliterator.transliterate(candidate.copiedText, capitalizeSentences = true)
            } else {
                candidate.copiedText
            }
            clipboardManager.markClipboardPasted(candidate.copiedText)
            dismissOneTimeClipChips()
            handleCommitText(outClip)
        }
    }

    private fun hideCursorZoomLoupeImmediately() {
        isSpaceCursorLoupeActive = false
        isCursorLoupeShownOrEntering = false
        spaceCursorEngine.reset()
        cursorZoomLoupe?.hideImmediately()
    }

    private fun startSpaceCursorSession(anchorTouchX: Float, viewWidthPx: Float, density: Float) {
        lastSpaceCursorDragOffsetX = 0f
        if (isAiTopicTypingMode || isStickerSearchTypingMode || isEmojiSearchTypingMode || activeOverlay != OverlayMode.NONE) {
            hideCursorZoomLoupeImmediately()
            return
        }
        val loupe = cursorZoomLoupe ?: return
        val ic = currentInputConnection
        if (ic == null) {
            hideCursorZoomLoupeImmediately()
            return
        }
        isSpaceCursorLoupeActive = true
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()

        if (isBanglishVipActive() && banglishRawBengaliBuffer.isNotEmpty()) {
            flushBanglishBuffer(ic, trailingText = "")
        }
        runCatching { ic.finishComposingText() }

        val request = ExtractedTextRequest().apply {
            hintMaxChars = 4000
            hintMaxLines = 120
        }
        val extracted = runCatching { ic.getExtractedText(request, 0) }.getOrNull()
        val sessionText: String
        val anchorInWindow: Int
        if (extracted?.text != null && extracted.selectionStart >= 0) {
            val fullText = extracted.text.toString()
            val sel = extracted.selectionEnd.coerceIn(0, fullText.length)
            if (fullText.length > 2000) {
                val rawStart = (sel - 950).coerceAtLeast(0)
                val safeStart = SpacebarPrecisionCursorEngine.snapOffsetToTextBoundary(fullText, rawStart)
                val rawEnd = (sel + 950).coerceAtMost(fullText.length)
                val safeEnd = SpacebarPrecisionCursorEngine.snapOffsetToTextBoundary(fullText, rawEnd)
                spaceCursorWindowStart = safeStart
                sessionText = fullText.substring(safeStart, safeEnd)
                anchorInWindow = (sel - safeStart).coerceIn(0, sessionText.length)
            } else {
                spaceCursorWindowStart = 0
                sessionText = fullText
                anchorInWindow = sel
            }
            spaceCursorUsesExtractedSelection = true
        } else {
            val before = runCatching { ic.getTextBeforeCursor(400, 0)?.toString().orEmpty() }.getOrDefault("")
            val after = runCatching { ic.getTextAfterCursor(400, 0)?.toString().orEmpty() }.getOrDefault("")
            spaceCursorWindowStart = 0
            sessionText = before + after
            anchorInWindow = before.length
            spaceCursorUsesExtractedSelection = false
            spaceCursorFallbackLastOffset = anchorInWindow
        }

        val cleanText = sessionText.replace('\n', ' ').replace('\r', ' ')
        val layoutAdapter = loupe.createLayoutAdapter(cleanText)
        val initialOffset = spaceCursorEngine.beginSession(
            text = cleanText,
            initialCursorOffset = anchorInWindow,
            anchorTouchX = anchorTouchX,
            density = density,
            layout = layoutAdapter,
            uptimeMs = android.os.SystemClock.uptimeMillis()
        )
        spaceCursorLastAppliedWindowOffset = initialOffset

        loupe.updateCursorState(
            fullText = cleanText,
            cursorPos = initialOffset,
            emptyFallback = "Hold spacebar to move cursor"
        )
        if (!isCursorLoupeShownOrEntering) {
            isCursorLoupeShownOrEntering = true
            loupe.showWithSlideFromRight()
        }
    }

    private fun updateSpaceCursorDrag(touchX: Float, viewWidthPx: Float, density: Float, uptimeMs: Long) {
        if (!isSpaceCursorLoupeActive || isAiTopicTypingMode || isStickerSearchTypingMode ||
            isEmojiSearchTypingMode || activeOverlay != OverlayMode.NONE
        ) {
            return
        }
        if (!spaceCursorEngine.isActive) return
        val nextOffset = spaceCursorEngine.updateDrag(touchX, viewWidthPx, uptimeMs)
        if (nextOffset != spaceCursorLastAppliedWindowOffset) {
            applySpaceCursorOffsetToEditor(nextOffset)
            spaceCursorLastAppliedWindowOffset = nextOffset
            cursorZoomLoupe?.updateCursorState(
                fullText = spaceCursorEngine.text,
                cursorPos = nextOffset,
                emptyFallback = "Hold spacebar to move cursor"
            )
        }
    }

    private fun finishSpaceCursorSession(finalTouchX: Float, viewWidthPx: Float) {
        if (spaceCursorEngine.isActive) {
            val finalOffset = spaceCursorEngine.finishSession(
                finalTouchX = finalTouchX,
                viewWidthPx = viewWidthPx,
                uptimeMs = android.os.SystemClock.uptimeMillis()
            )
            if (finalOffset != spaceCursorLastAppliedWindowOffset) {
                applySpaceCursorOffsetToEditor(finalOffset)
                spaceCursorLastAppliedWindowOffset = finalOffset
                cursorZoomLoupe?.updateCursorState(
                    fullText = spaceCursorEngine.text,
                    cursorPos = finalOffset,
                    emptyFallback = "Hold spacebar to move cursor"
                )
            } else if (spaceCursorUsesExtractedSelection) {
                val absTarget = (spaceCursorWindowStart + finalOffset)
                    .coerceIn(0, spaceCursorWindowStart + spaceCursorEngine.text.length)
                withSafeInputConnection { ic ->
                    ic.setSelection(absTarget, absTarget)
                }
            }
        }
        isSpaceCursorLoupeActive = false
        val loupe = cursorZoomLoupe
        if (loupe != null && (isCursorLoupeShownOrEntering || loupe.visibility == View.VISIBLE)) {
            isCursorLoupeShownOrEntering = false
            loupe.hideWithSlideToLeft {
                if (!isCursorLoupeShownOrEntering) {
                    loupe.visibility = View.GONE
                    loupe.alpha = 1f
                    loupe.translationX = 0f
                }
            }
        }
        refreshSuggestions(immediate = true)
    }

    private fun applySpaceCursorOffsetToEditor(windowOffset: Int) {
        withSafeInputConnection { ic ->
            if (spaceCursorUsesExtractedSelection) {
                val absTarget = (spaceCursorWindowStart + windowOffset)
                    .coerceIn(0, spaceCursorWindowStart + spaceCursorEngine.text.length)
                if (ic.setSelection(absTarget, absTarget)) {
                    return@withSafeInputConnection
                }
            }
            val text = spaceCursorEngine.text
            val from = spaceCursorFallbackLastOffset.coerceIn(0, text.length)
            val to = windowOffset.coerceIn(0, text.length)
            if (from != to) {
                val start = minOf(from, to)
                val end = maxOf(from, to)
                val iter = java.text.BreakIterator.getCharacterInstance()
                iter.setText(text.substring(start, end))
                var clusters = 0
                while (iter.next() != java.text.BreakIterator.DONE) {
                    clusters++
                }
                val keyCode = if (to > from) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                repeat(clusters.coerceAtMost(24)) {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                }
                spaceCursorFallbackLastOffset = to
            }
        }
    }

    private fun updateCursorZoomLoupe(isDragging: Boolean, dragOffsetX: Float) {
        isSpaceCursorLoupeActive = isDragging
        lastSpaceCursorDragOffsetX = dragOffsetX
        val loupe = cursorZoomLoupe ?: return

        if (!isDragging || isAiTopicTypingMode || isStickerSearchTypingMode || isEmojiSearchTypingMode || activeOverlay != OverlayMode.NONE) {
            if (isCursorLoupeShownOrEntering || loupe.visibility == View.VISIBLE) {
                isCursorLoupeShownOrEntering = false
                loupe.hideWithSlideToLeft {
                    if (!isCursorLoupeShownOrEntering) {
                        loupe.visibility = View.GONE
                        loupe.alpha = 1f
                        loupe.translationX = 0f
                    }
                }
            }
            return
        }

        val ic = currentInputConnection
        if (ic == null) {
            hideCursorZoomLoupeImmediately()
            return
        }
        val extracted = runCatching {
            ic.getExtractedText(ExtractedTextRequest(), 0)
        }.getOrNull()
        val fullText: String
        val cursorPos: Int
        if (extracted?.text != null && extracted.selectionStart >= 0) {
            fullText = extracted.text.toString()
            cursorPos = extracted.selectionEnd.coerceIn(0, fullText.length)
        } else {
            val before = runCatching { ic.getTextBeforeCursor(180, 0)?.toString().orEmpty() }.getOrDefault("")
            val after = runCatching { ic.getTextAfterCursor(180, 0)?.toString().orEmpty() }.getOrDefault("")
            fullText = before + after
            cursorPos = before.length
        }

        loupe.updateCursorState(
            fullText = fullText,
            cursorPos = cursorPos,
            emptyFallback = "Hold spacebar to move cursor"
        )

        if (!isCursorLoupeShownOrEntering) {
            isCursorLoupeShownOrEntering = true
            loupe.showWithSlideFromRight()
        }
    }

    private fun dismissOneTimeClipChips() {
        activeSmartClipCandidate?.let { cand ->
            if (dismissedSmartClipKeys.size >= 50) {
                val oldest = dismissedSmartClipKeys.firstOrNull()
                if (oldest != null) dismissedSmartClipKeys.remove(oldest)
            }
            dismissedSmartClipKeys.add(cand.key)
        }
        activeSmartClipCandidate = null
        smartClipPopup?.animate()?.cancel()
        smartClipPopup?.visibility = View.GONE
        if (clipboardManager.hasFreshTextClip.value) {
            clipboardManager.dismissFreshTextClip()
        }
        if (clipboardManager.latestScreenshotClip.value != null) {
            clipboardManager.dismissScreenshotClip()
        }
        FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(this)
        FullAndFinalKeyboardEngine.onTypingStartedDismissPopups(this)
        FinalProductionKeyboardSuite.onUserStartedTyping(this)
    }

    private fun handleToggleLanguage() {
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        dismissOneTimeClipChips()
        val latestLicense = trialLicenseManager.refreshState()
        currentLicenseState = latestLicense
        val downloaded = languagePackManager.getDownloadedLanguageIds()
        val banglishAllowed = isBanglishAllowed(latestLicense)
        // Globe key cycles ONLY downloaded/enabled & unlocked languages; NEVER opens app or VIP screen
        val cycleList = currentSettings.enabledLanguageIds
            .filter { id ->
                (LanguageCatalog.isBuiltInId(id) || id in downloaded) &&
                    (id != LanguageCatalog.BANGLISH_ID || banglishAllowed)
            }
            .ifEmpty { listOf(LanguageCatalog.ENGLISH_ID) }
        val idx = cycleList.indexOf(currentSettings.activeLanguageId)
        val nextLangId = if (idx >= 0) {
            cycleList[(idx + 1) % cycleList.size]
        } else {
            cycleList.first()
        }

        // Switch active keyboard layout synchronously on the spot (zero lag waiting for DataStore disk I/O)
        currentSettings = currentSettings.copy(activeLanguageId = nextLangId)
        preferencesRepository.cacheActiveLanguageSync(nextLangId)
        keyboardView?.setActiveLanguage(nextLangId)
        updateKeyboardHeightForLanguage(nextLangId)
        refreshSuggestions(immediate = true)

        val displayNames = cycleList.map { id ->
            LanguageCatalog.findById(id)?.nativeName ?: id
        }
        val activeDisplay = LanguageCatalog.findById(nextLangId)?.nativeName ?: nextLangId
        FinalProductionKeyboardSuite.setEnabledLanguages(this, displayNames)
        FinalProductionKeyboardSuite.updateQuickSettings(this, activeLanguageLabel = activeDisplay)

        serviceScope.launch(Dispatchers.IO) {
            preferencesRepository.updateActiveLanguage(nextLangId)
        }
    }

    /**
     * Safely executes any InputConnection IPC call inside a null-checked try-catch guard
     * so dead/detached editor connections can NEVER crash or auto-close the keyboard.
     */
    private inline fun withSafeInputConnection(block: (InputConnection) -> Unit) {
        val ic = currentInputConnection ?: return
        try {
            block(ic)
        } catch (_: Throwable) {
            // Gracefully ignore detached InputConnection IPC failures
        }
    }

    private fun isBanglishVipActive(): Boolean {
        return currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
            isBanglishAllowed(currentLicenseState)
    }

    private fun clearBanglishBuffer(finishComposing: Boolean = false) {
        val hadBuffer = banglishRawBengaliBuffer.isNotEmpty()
        banglishRawBengaliBuffer.clear()
        banglishWordPrefixContext = ""
        if (finishComposing && hadBuffer) {
            withSafeInputConnection { it.finishComposingText() }
        }
    }

    /**
     * Flushes the live Bengali composing buffer (or any raw Bengali word right before the cursor)
     * into final natural Indian Romanized English (e.g., `তুমি` -> `Tumi`, `কেমন` -> `kemon`,
     * `আছো` -> `acho`) + optional [trailingText] (Space or normalized punctuation).
     * Guarantees raw Bengali script is NEVER left behind in Banglish (BN-EN) mode.
     */
    private fun flushBanglishBuffer(
        ic: InputConnection,
        trailingText: String = ""
    ): String? {
        if (!isBanglishVipActive()) {
            banglishRawBengaliBuffer.clear()
            banglishWordPrefixContext = ""
            return null
        }
        if (banglishRawBengaliBuffer.isNotEmpty()) {
            val rawBengali = banglishRawBengaliBuffer.toString()
            val prefix = banglishWordPrefixContext
            banglishRawBengaliBuffer.clear()
            banglishWordPrefixContext = ""

            val romanized = BengaliTransliterator.transliterateWordWithContext(
                bengaliWord = rawBengali,
                textBeforeWord = prefix
            )
            if (romanized.isNotEmpty()) {
                ic.commitText(romanized + trailingText, 1)
                return "$prefix$romanized"
            } else {
                ic.commitText(trailingText, 1)
                return null
            }
        }
        return autoTransliteratePendingBanglishWord(ic, trailingText)
    }

    /**
     * Fallback safety net: if any contiguous Bengali word sits right before the cursor
     * (e.g., pasted or pre-existing Bengali text), atomically replaces it with Romanized English.
     */
    private fun autoTransliteratePendingBanglishWord(
        ic: InputConnection,
        trailingText: String = ""
    ): String? {
        if (!isBanglishVipActive()) {
            return null
        }
        val before = runCatching {
            ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        }.getOrDefault("")
        val trailingBengali = BengaliTransliterator.extractTrailingBengaliWord(before)
        if (trailingBengali.isEmpty()) return null

        val prefixBeforeWord = before.dropLast(trailingBengali.length)
        val romanized = BengaliTransliterator.transliterateWordWithContext(
            bengaliWord = trailingBengali,
            textBeforeWord = prefixBeforeWord
        )
        if (romanized.isEmpty()) return null

        ic.beginBatchEdit()
        try {
            ic.deleteSurroundingText(trailingBengali.length, 0)
            ic.commitText(romanized + trailingText, 1)
        } finally {
            runCatching { ic.endBatchEdit() }
        }
        return "$prefixBeforeWord$romanized"
    }

    private fun handleCommitText(text: String) {
        hasActiveTypingInField = true
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()
        smartDeletionTracker.onTextCommitted()
        val isBanglishVip = isBanglishVipActive()
        var learnInput: String? = null

        withSafeInputConnection { ic ->
            if (isBanglishVip) {
                when {
                    BengaliTransliterator.isBengaliWordText(text) -> {
                        if (banglishRawBengaliBuffer.isEmpty()) {
                            banglishWordPrefixContext = runCatching {
                                ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                            }.getOrDefault("")
                        }
                        banglishRawBengaliBuffer.append(text)
                        val liveRomanized = BengaliTransliterator.transliterateWordWithContext(
                            bengaliWord = banglishRawBengaliBuffer.toString(),
                            textBeforeWord = banglishWordPrefixContext
                        )
                        if (liveRomanized.isNotEmpty()) {
                            ic.setComposingText(liveRomanized, 1)
                        }
                    }
                    BengaliTransliterator.isBengaliDigitText(text) -> {
                        flushBanglishBuffer(ic, trailingText = "")
                        ic.commitText(BengaliTransliterator.convertBengaliDigits(text), 1)
                    }
                    BengaliTransliterator.isAutoTransliterateTriggerPunctuation(text) -> {
                        val normalizedPunct = BengaliTransliterator.normalizeBanglishPunctuation(text)
                        val convertedContext = flushBanglishBuffer(ic, trailingText = normalizedPunct)
                        if (convertedContext != null) {
                            learnInput = convertedContext
                        } else {
                            ic.commitText(normalizedPunct, 1)
                        }
                    }
                    else -> {
                        flushBanglishBuffer(ic, trailingText = "")
                        val cleanText = if (BengaliTransliterator.containsBengaliScript(text)) {
                            val before = runCatching {
                                ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                            }.getOrDefault("")
                            BengaliTransliterator.transliterate(
                                text,
                                capitalizeSentences = BengaliTransliterator.isSentenceStartContext(before)
                            )
                        } else {
                            text
                        }
                        ic.commitText(cleanText, 1)
                    }
                }
            } else {
                clearBanglishBuffer(finishComposing = false)
                ic.commitText(text, 1)
            }
        }
        learnInput?.let { textToLearn ->
            val privacy = currentFieldPrivacyPolicy
            if (currentSettings.smartSuggestionsEnabled &&
                currentSettings.personalLearningEnabled &&
                !privacy.blockPersonalLearningWrite
            ) {
                serviceScope.launch(Dispatchers.Default) {
                    SmartWordPredictor.learnFromCompletedInput(
                        context = applicationContext,
                        textBeforeCursor = textToLearn,
                        languageId = LanguageCatalog.BANGLISH_ID,
                        isSensitiveContext = false
                    )
                }
            }
        }
        lastSpaceTapTimeMs = 0L
        refreshSuggestions()
    }

    private fun handleBackspace() {
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        syncVipVisualsQuietly()
        dismissOneTimeClipChips()
        withSafeInputConnection { ic ->
            val beforeFull = runCatching {
                ic.getTextBeforeCursor(1500, 0)?.toString().orEmpty()
            }.getOrDefault("")
            val afterFull = runCatching {
                ic.getTextAfterCursor(500, 0)?.toString().orEmpty()
            }.getOrDefault("")

            if (isBanglishVipActive() && banglishRawBengaliBuffer.isNotEmpty()) {
                val prevLive = BengaliTransliterator.transliterateWordWithContext(
                    bengaliWord = banglishRawBengaliBuffer.toString(),
                    textBeforeWord = banglishWordPrefixContext
                )
                val prevVisible = banglishWordPrefixContext + prevLive
                banglishRawBengaliBuffer.deleteCharAt(banglishRawBengaliBuffer.length - 1)
                val nextVisible = if (banglishRawBengaliBuffer.isNotEmpty()) {
                    val liveRomanized = BengaliTransliterator.transliterateWordWithContext(
                        bengaliWord = banglishRawBengaliBuffer.toString(),
                        textBeforeWord = banglishWordPrefixContext
                    )
                    ic.setComposingText(liveRomanized, 1)
                    banglishWordPrefixContext + liveRomanized
                } else {
                    val base = banglishWordPrefixContext
                    banglishWordPrefixContext = ""
                    ic.commitText("", 1)
                    base
                }
                smartDeletionTracker.recordComposingBackspace(
                    beforeCursorBefore = prevVisible,
                    beforeCursorAfter = nextVisible,
                    afterCursor = afterFull
                )
                return@withSafeInputConnection
            }
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
                smartDeletionTracker.recordDeletion(
                    beforeCursor = beforeFull,
                    afterCursor = afterFull,
                    deletedFragment = selected.toString(),
                    wasSelectionDelete = true
                )
            } else if (beforeFull.isNotEmpty()) {
                val charsToDelete = if (beforeFull.length >= 2 &&
                    Character.isSurrogatePair(beforeFull[beforeFull.length - 2], beforeFull[beforeFull.length - 1])
                ) {
                    2
                } else {
                    1
                }
                val deletedFragment = beforeFull.takeLast(charsToDelete)
                ic.deleteSurroundingText(charsToDelete, 0)
                smartDeletionTracker.recordDeletion(
                    beforeCursor = beforeFull,
                    afterCursor = afterFull,
                    deletedFragment = deletedFragment,
                    wasSelectionDelete = false
                )
            }
        }
        lastSpaceTapTimeMs = 0L
        hasActiveTypingInField = smartDeletionTracker.pendingUndo != null || hasAnyEditorText()
        refreshSuggestions(immediate = smartDeletionTracker.pendingUndo != null)
    }

    /**
     * Whole-word accelerated backspace triggered when holding `⌫` for >= 1.2s.
     * Deletes trailing whitespace plus the previous word in one clean batch,
     * respecting line boundaries so Full-Line Delete Undo activates cleanly.
     */
    private fun handleDeletePreviousWord() {
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        syncVipVisualsQuietly()
        dismissOneTimeClipChips()
        withSafeInputConnection { ic ->
            val beforeFull = runCatching {
                ic.getTextBeforeCursor(1500, 0)?.toString().orEmpty()
            }.getOrDefault("")
            val afterFull = runCatching {
                ic.getTextAfterCursor(500, 0)?.toString().orEmpty()
            }.getOrDefault("")

            if (isBanglishVipActive() && banglishRawBengaliBuffer.isNotEmpty()) {
                val prevLive = BengaliTransliterator.transliterateWordWithContext(
                    bengaliWord = banglishRawBengaliBuffer.toString(),
                    textBeforeWord = banglishWordPrefixContext
                )
                val prevVisible = banglishWordPrefixContext + prevLive
                val base = banglishWordPrefixContext
                banglishRawBengaliBuffer.clear()
                banglishWordPrefixContext = ""
                ic.commitText("", 1)
                smartDeletionTracker.recordComposingBackspace(
                    beforeCursorBefore = prevVisible,
                    beforeCursorAfter = base,
                    afterCursor = afterFull
                )
                return@withSafeInputConnection
            }
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
                smartDeletionTracker.recordDeletion(
                    beforeCursor = beforeFull,
                    afterCursor = afterFull,
                    deletedFragment = selected.toString(),
                    wasSelectionDelete = true
                )
            } else {
                if (beforeFull.isEmpty()) return@withSafeInputConnection
                var idx = beforeFull.length
                if (beforeFull[idx - 1] == '\n') {
                    idx--
                } else {
                    // Skip trailing horizontal spaces on the current line first
                    while (idx > 0 && beforeFull[idx - 1] != '\n' && beforeFull[idx - 1].isWhitespace()) {
                        idx--
                    }
                    // Then consume the preceding word characters without crossing '\n'
                    while (idx > 0 && !beforeFull[idx - 1].isWhitespace()) {
                        idx--
                    }
                }
                val countToDelete = (beforeFull.length - idx).coerceAtLeast(1)
                val deletedFragment = beforeFull.takeLast(countToDelete)
                ic.deleteSurroundingText(countToDelete, 0)
                smartDeletionTracker.recordDeletion(
                    beforeCursor = beforeFull,
                    afterCursor = afterFull,
                    deletedFragment = deletedFragment,
                    wasSelectionDelete = false
                )
            }
        }
        lastSpaceTapTimeMs = 0L
        hasActiveTypingInField = smartDeletionTracker.pendingUndo != null || hasAnyEditorText()
        refreshSuggestions(immediate = smartDeletionTracker.pendingUndo != null)
    }

    private fun styleAllClearPill(target: View?) {
        val pill = target ?: return
        val density = resources.displayMetrics.density
        val radiusPx = 12f * density
        val strokePx = (1.4f * density).toInt().coerceAtLeast(1)
        val neonRing = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#00E5FF"),
                Color.parseColor("#7C3AED"),
                Color.parseColor("#F41E9C"),
                Color.parseColor("#F5C84C")
            )
        ).apply {
            cornerRadius = radiusPx
        }
        val glassFill = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#1A245C"),
                Color.parseColor("#2A144D"),
                Color.parseColor("#0A0F28")
            )
        ).apply {
            cornerRadius = (radiusPx - strokePx).coerceAtLeast(1f)
        }
        pill.background = LayerDrawable(arrayOf(neonRing, glassFill)).apply {
            setLayerInset(1, strokePx, strokePx, strokePx, strokePx)
        }
    }

    private fun hasAnyEditorText(): Boolean {
        if (banglishRawBengaliBuffer.isNotEmpty()) return true
        val ic = currentInputConnection ?: return false
        val before = runCatching { ic.getTextBeforeCursor(64, 0)?.toString().orEmpty() }.getOrDefault("")
        if (before.isNotEmpty()) return true
        val after = runCatching { ic.getTextAfterCursor(64, 0)?.toString().orEmpty() }.getOrDefault("")
        if (after.isNotEmpty()) return true
        val selected = runCatching { ic.getSelectedText(0)?.toString().orEmpty() }.getOrDefault("")
        if (selected.isNotEmpty()) return true
        val extracted = runCatching {
            ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString().orEmpty()
        }.getOrDefault("")
        return extracted.isNotEmpty()
    }

    private fun showAllClearPopupIfTextExists(fromEmojiPanel: Boolean = false) {
        if (!hasAnyEditorText()) {
            dismissAllClearPopup()
            return
        }
        val showInlineInSuggestionRow = !fromEmojiPanel &&
            activeOverlay == OverlayMode.NONE &&
            !isAiTopicTypingMode &&
            !isStickerSearchTypingMode &&
            !isEmojiSearchTypingMode &&
            suggestionRowContainer?.visibility == View.VISIBLE &&
            btnInlineAllClear != null

        val targetView = if (showInlineInSuggestionRow) {
            floatingAllClearPopup?.animate()?.cancel()
            floatingAllClearPopup?.visibility = View.GONE
            btnInlineAllClear!!
        } else {
            btnInlineAllClear?.animate()?.cancel()
            btnInlineAllClear?.visibility = View.GONE
            val popup = floatingAllClearPopup ?: return
            val density = resources.displayMetrics.density
            val lp = popup.layoutParams as? FrameLayout.LayoutParams
            if (lp != null) {
                // Place "All Clear" cleanly in the TOP area above the keyboard keys / active panel (never over middle keys)
                val deckHeightPx = listOfNotNull(
                    emojiPanel,
                    clipboardPanel,
                    aiHubPanel,
                    stickerPanel,
                    keyboardSettingsPanel,
                    trialLockPanel,
                    keyboardView
                ).firstOrNull { it.visibility == View.VISIBLE && it.height > 0 }?.height
                    ?: keyboardView?.height?.takeIf { it > 0 }
                    ?: ((lastKeyboardMetrics?.deckHeightDp ?: 194) * density).toInt()
                val imeBottomPad = imeKeyboardContainer?.paddingBottom ?: baseImeBottomPadPx
                val suggestionBarH = suggestionRowContainer?.height?.takeIf { it > 0 }
                    ?: ((lastKeyboardMetrics?.toolbarHeightDp ?: 46) * density).toInt()
                val popupH = lp.height.takeIf { it > 0 } ?: (26 * density).toInt()
                val anchorBottomPx = imeBottomPad + deckHeightPx + ((suggestionBarH - popupH) / 2).coerceAtLeast((2 * density).toInt())
                lp.bottomMargin = anchorBottomPx
                lp.marginEnd = (8 * density).toInt()
                popup.layoutParams = lp
            }
            popup
        }

        uiHandler.removeCallbacks(autoHideAllClearRunnable)
        targetView.animate().cancel()
        if (targetView.visibility != View.VISIBLE) {
            targetView.alpha = 0f
            targetView.scaleX = 0.88f
            targetView.scaleY = 0.88f
            targetView.visibility = View.VISIBLE
            targetView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(140L)
                .start()
        } else {
            targetView.alpha = 1f
            targetView.scaleX = 1f
            targetView.scaleY = 1f
        }
        uiHandler.postDelayed(autoHideAllClearRunnable, ALL_CLEAR_POPUP_TIMEOUT_MS)
    }

    private fun dismissAllClearPopup() {
        uiHandler.removeCallbacks(autoHideAllClearRunnable)
        btnInlineAllClear?.let { inlineBtn ->
            if (inlineBtn.visibility == View.VISIBLE) {
                inlineBtn.animate().cancel()
                inlineBtn.visibility = View.GONE
            }
        }
        val popup = floatingAllClearPopup ?: return
        if (popup.visibility == View.VISIBLE) {
            popup.animate().cancel()
            popup.visibility = View.GONE
        }
    }

    private fun handleClearAllInputText() {
        hasActiveTypingInField = false
        setLauncherOpenState(open = false, animated = false)
        dismissAllClearPopup()
        clearBanglishBuffer(finishComposing = false)
        smartDeletionTracker.onFullClear()
        withSafeInputConnection { ic ->
            ic.beginBatchEdit()
            try {
                ic.finishComposingText()
                val selected = runCatching { ic.getSelectedText(0)?.toString().orEmpty() }.getOrDefault("")
                if (selected.isNotEmpty()) {
                    ic.commitText("", 1)
                }
                var deletedSurroundingAny = false
                repeat(5) {
                    val before = runCatching { ic.getTextBeforeCursor(50_000, 0)?.toString().orEmpty() }.getOrDefault("")
                    val after = runCatching { ic.getTextAfterCursor(50_000, 0)?.toString().orEmpty() }.getOrDefault("")
                    if (before.isEmpty() && after.isEmpty()) return@repeat
                    deletedSurroundingAny = true
                    ic.deleteSurroundingText(before.length, after.length)
                }
                if (!deletedSurroundingAny) {
                    val extracted = runCatching {
                        ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString().orEmpty()
                    }.getOrDefault("")
                    if (extracted.isNotEmpty()) {
                        ic.performContextMenuAction(android.R.id.selectAll)
                        ic.commitText("", 1)
                    }
                }
            } finally {
                runCatching { ic.endBatchEdit() }
            }
        }
        lastSpaceTapTimeMs = 0L
        updateToolbarTints()
        refreshSuggestions(immediate = true)
    }

    private fun handleUndoDeletedLine() {
        val snapshot = smartDeletionTracker.consumePendingUndo() ?: return
        hasActiveTypingInField = true
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        dismissAllClearPopup()
        clearBanglishBuffer(finishComposing = false)
        withSafeInputConnection { ic ->
            ic.finishComposingText()
            ic.commitText(snapshot.textToRestore, 1)
        }
        lastSpaceTapTimeMs = 0L
        refreshSuggestions(immediate = true)
    }

    private fun handleSpace() {
        hasActiveTypingInField = true
        if (isLauncherOpen) {
            setLauncherOpenState(open = false, animated = false)
            updateToolbarTints()
        }
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()
        smartDeletionTracker.onTextCommitted()
        var learnInput: String? = null
        withSafeInputConnection { ic ->
            val now = System.currentTimeMillis()
            if (currentSettings.doubleSpacePeriod &&
                banglishRawBengaliBuffer.isEmpty() &&
                (now - lastSpaceTapTimeMs) in 40L..420L
            ) {
                val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                if (before.length >= 2 && before.last() == ' ' && !before[before.length - 2].isWhitespace()) {
                    val punct = if (currentSettings.activeLanguageId == LanguageCatalog.BANGLISH_ID) {
                        "."
                    } else {
                        keyboardView?.getActiveDynamicLayout()?.sentenceEndPunct ?: "."
                    }
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText("$punct ", 1)
                    lastSpaceTapTimeMs = 0L
                    refreshSuggestions()
                    return@withSafeInputConnection
                }
            }

            // In Banglish (BN-EN) mode, commit live Romanized English word + Space (NEVER leaves raw Bengali behind)
            val convertedContext = flushBanglishBuffer(ic, trailingText = " ")
            if (convertedContext != null) {
                if (currentSettings.smartSuggestionsEnabled) {
                    learnInput = convertedContext
                }
                lastSpaceTapTimeMs = now
                return@withSafeInputConnection
            }

            val beforeContext = runCatching {
                ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            }.getOrDefault("")
            if (currentSettings.smartSuggestionsEnabled && beforeContext.isNotBlank() && !beforeContext.last().isWhitespace()) {
                learnInput = beforeContext
            }
            ic.commitText(" ", 1)
            lastSpaceTapTimeMs = now
        }
        learnInput?.let { textToLearn ->
            val privacy = currentFieldPrivacyPolicy
            if (currentSettings.smartSuggestionsEnabled &&
                currentSettings.personalLearningEnabled &&
                !privacy.blockPersonalLearningWrite
            ) {
                val langId = currentSettings.activeLanguageId
                serviceScope.launch(Dispatchers.Default) {
                    SmartWordPredictor.learnFromCompletedInput(
                        context = applicationContext,
                        textBeforeCursor = textToLearn,
                        languageId = langId,
                        isSensitiveContext = false
                    )
                }
            }
        }
        refreshSuggestions()
    }

    private fun handleEnter() {
        hasActiveTypingInField = false
        if (isLauncherOpen) setLauncherOpenState(open = false, animated = false)
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()
        smartDeletionTracker.onTextCommitted()
        var learnInput: String? = null
        withSafeInputConnection { ic ->
            // Flush & transliterate any live or pending Bengali word in Banglish (BN-EN) mode before Enter/Send
            val convertedContext = flushBanglishBuffer(ic, trailingText = "")
            val beforeContext = convertedContext ?: runCatching {
                ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            }.getOrDefault("")
            if (currentSettings.smartSuggestionsEnabled && beforeContext.isNotBlank()) {
                learnInput = beforeContext
            }
            val info = currentInputEditorInfo
            val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            val isNoEnterAction = (info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0

            if (!isNoEnterAction && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(actionId)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }
        learnInput?.let { textToLearn ->
            val privacy = currentFieldPrivacyPolicy
            if (currentSettings.smartSuggestionsEnabled &&
                currentSettings.personalLearningEnabled &&
                !privacy.blockPersonalLearningWrite
            ) {
                val langId = currentSettings.activeLanguageId
                serviceScope.launch(Dispatchers.Default) {
                    SmartWordPredictor.learnFromCompletedInput(
                        context = applicationContext,
                        textBeforeCursor = textToLearn,
                        languageId = langId,
                        isSensitiveContext = false
                    )
                }
            }
        }
        lastSpaceTapTimeMs = 0L
        updateToolbarTints()
        refreshSuggestions()
    }

    private fun handleCursorMove(steps: Int) {
        if (steps == 0) return
        syncVipVisualsQuietly()
        dismissAllClearPopup()
        dismissOneTimeClipChips()
        withSafeInputConnection { ic ->
            if (isBanglishVipActive() && banglishRawBengaliBuffer.isNotEmpty()) {
                flushBanglishBuffer(ic, trailingText = "")
            }
            val clampedSteps = steps.coerceIn(-12, 12)
            val extracted = runCatching {
                ic.getExtractedText(ExtractedTextRequest(), 0)
            }.getOrNull()
            val fullText = extracted?.text?.toString()
            val selStart = extracted?.selectionStart ?: -1
            val selEnd = extracted?.selectionEnd ?: -1
            if (fullText != null && selStart >= 0 && selEnd >= 0) {
                val anchor = if (clampedSteps > 0) maxOf(selStart, selEnd) else minOf(selStart, selEnd)
                var target = anchor.coerceIn(0, fullText.length)
                val stepDir = if (clampedSteps > 0) 1 else -1
                repeat(kotlin.math.abs(clampedSteps)) {
                    if (stepDir < 0 && target > 0) {
                        target = runCatching {
                            Character.offsetByCodePoints(fullText, target, -1)
                        }.getOrElse { (target - 1).coerceAtLeast(0) }
                    } else if (stepDir > 0 && target < fullText.length) {
                        target = runCatching {
                            Character.offsetByCodePoints(fullText, target, 1)
                        }.getOrElse { (target + 1).coerceAtMost(fullText.length) }
                    }
                }
                if (ic.setSelection(target, target)) {
                    return@withSafeInputConnection
                }
            }
            val keyCode = if (clampedSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            repeat(kotlin.math.abs(clampedSteps).coerceAtMost(6)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }
        if (isSpaceCursorLoupeActive) {
            updateCursorZoomLoupe(true, lastSpaceCursorDragOffsetX)
        }
    }

    private fun handleOpenSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_KEYBOARD_SETTINGS, true)
        }
        runCatching { startActivity(intent) }
    }

    private fun handleOpenThemeCustomizer() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_THEME_CUSTOMIZER, true)
        }
        runCatching { startActivity(intent) }
    }

    private fun handleOpenUnlockScreen() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_UNLOCK_SCREEN, true)
        }
        runCatching { startActivity(intent) }
    }

    companion object {
        private const val VOICE_LOCK_HOLD_MS = 600L
        private const val VIP_SYNC_INTERVAL_MS = 30_000L
        private const val BACKSPACE_INITIAL_DELAY_MS = 300L
        private const val BACKSPACE_CHAR_INTERVAL_MS = 40L
        private const val BACKSPACE_WORD_ACCEL_MS = 1200L
        private const val BACKSPACE_WORD_INTERVAL_MS = 85L
        private const val ALL_CLEAR_POPUP_TIMEOUT_MS = 3800L
    }
}
