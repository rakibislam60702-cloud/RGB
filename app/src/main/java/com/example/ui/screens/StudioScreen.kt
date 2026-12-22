package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import com.example.auth.findActivity
import com.example.emoji.EmojiUsageState
import com.example.model.EmojiSkinTone
import com.example.model.SwitchSoundProfile
import com.example.ui.components.BlueVerifiedBadge
import com.example.ui.components.ExactEmojiGlyphIcon
import com.example.ui.components.ExactStickerGlyphIcon
import com.example.ui.components.ExactVoiceGlyphIcon
import com.example.ui.components.GlowingFeatherGlyphIcon
import com.example.ui.components.KeyboardSettingsPanel
import com.example.ui.components.ModernEmojiLibraryPanel
import com.example.ui.components.Premium3DStickerTile
import com.example.ui.components.NeonVoiceCapsuleToolbarOverlay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BannerPresetCatalog
import com.example.data.BannerThemePreset
import com.example.data.ComboCategory
import com.example.data.ComboThemeCatalog
import com.example.data.ComboThemePreset
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.FirebaseAppRules
import com.example.data.ItemClaimState
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.engine.BackspaceDoubleTapDetector
import com.example.engine.BengaliTransliterator
import com.example.engine.KeyboardFontOption
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.OnlineVoiceTypingController
import com.example.engine.PremiumStickerCatalog
import com.example.engine.PremiumStickerItem
import com.example.engine.PremiumStickerPrefs
import com.example.engine.RgbStickerGenerator
import com.example.engine.RgbStickerStyle
import com.example.engine.SmartWordPredictor
import com.example.engine.SocialStickerCatalog
import com.example.engine.StickerGalleryFilter
import com.example.engine.StylishFontEngine
import com.example.model.AppUiLanguage
import com.example.model.ImeStatus
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.LanguageCatalog
import com.example.model.LanguagePackUiState
import com.example.model.LocalAppStrings
import com.example.model.RgbEffect
import com.example.model.RgbPalette
import com.example.model.TouchEffectCategory
import com.example.model.TouchTypingEffect
import com.example.rgbkeyboard.RgbKeyboardView as NativeRgbKeyboardView
import androidx.compose.ui.zIndex
import com.example.ui.components.AdClaimableItemCard
import com.example.ui.components.BackdropBrightnessEditorDialog
import com.example.ui.components.BackdropEditTarget
import com.example.ui.components.FeatureTourCoordinates
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.FinalSmartClipboardAndScreenshotPopup
import com.example.keyboard.ResponsiveKeyboardMetrics
import com.example.keyboard.SpacebarPrecisionCursorEngine
import com.example.ui.components.ComposeCursorTextLayout
import com.example.ui.components.SpacebarZoomLoupeCard
import com.example.ui.components.LegendaryElevatedAllClearButton
import com.example.ui.components.LuxuryStudioCategoryGrid
import com.example.ui.components.MiniKeyboardEffectPreview
import com.example.ui.components.NeonGlassActionButton
import com.example.ui.components.NeonGlassModalCard
import com.example.ui.components.NeonGlassPalette
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.components.RakibNeonPermissionDialog
import com.example.ui.components.StudioAiHubPanel
import com.example.ui.components.StudioEffectsCategory
import com.example.ui.components.ThreeDayFreeTrialBanner
import com.example.ui.components.buildSmartClipPopupCandidate
import com.example.ui.components.defaultItemClaimState
import com.example.ui.components.isWithinInitialThreeDayTrial
import com.example.ui.components.resolveKeyboardVisualState
import com.example.ui.theme.BrandObsidianPill
import com.example.ui.theme.FlagshipCyanIndigoBrush
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGlassRimGoldSubtle
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.FlagshipGoldCyanBrush
import com.example.ui.theme.FlagshipVioletPinkBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.GlassDialogSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryCyanStroke
import com.example.ui.theme.LuxuryPinkStroke
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMagentaContainer
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletContainer
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldAccent
import com.example.ui.theme.RoyalGoldPillBg
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.ui.theme.ActionLavenderBorder
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.FlagshipVioletCyanBrush
import com.example.ui.theme.GlassCardHighlight
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonActionPillButton
import com.example.ui.theme.NeonGlassCardContainer
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.PillMutedGoldBg
import com.example.ui.theme.PillMutedGoldBorder
import com.example.ui.theme.PillMutedGoldText
import com.example.ui.theme.PillVioletBg
import com.example.ui.theme.PillVioletBorder
import com.example.ui.theme.PillVioletText
import com.example.ui.theme.DeepNeonFeatureCard
import com.example.ui.theme.DeepNeonGradientText
import com.example.ui.theme.DeepNeonLuxuryColors
import com.example.ui.theme.ExactReferenceKeyboardColors
import com.example.ui.theme.ExactReferenceNeonPalette
import com.example.ui.theme.RakibHomeFeatureTileCard
import com.example.ui.theme.CrystalClearKeyboardBrandPill
import com.example.ui.theme.RakibHomeHeaderNeonCard
import com.example.ui.theme.RakibHomeVipBannerNeonCard
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.ReferenceFeatureGridCard
import com.example.ui.theme.ReferenceNeonKeyboardContainer
import com.example.ui.theme.ReferenceVipBannerCard
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrueReferencePalette
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.VipSatinPrimaryButton
import com.example.ui.theme.glassPressScale
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.rememberNeonBorderBrush

private enum class StudioOverlayMode { NONE, CLIPBOARD, EMOJI, STICKER_SELECTOR, AI_HUB, SETTINGS }

private enum class HomeTopSection(
    val title: String,
    val subtitle: String,
    val testTag: String
) {
    KEYBOARD("Keyboard", "Live Deck & Languages", "home_top_tab_keyboard"),
    THEMES_RGB("Themes & RGB", "Touch • Themes • RGB • Photos", "home_top_tab_themes_rgb"),
    STYLES("Photos & Art", "Photos • Banners • Packs", "home_top_tab_styles"),
    SETUP("Setup & Guide", "2-Step Setup & Tips", "home_top_tab_setup")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioScreen(
    settings: KeyboardSettings,
    emojiUsageState: EmojiUsageState = EmojiUsageState(),
    customPhotoTheme: CustomPhotoTheme,
    imeStatus: ImeStatus,
    licenseState: LicenseUiState,
    languagePacks: List<LanguagePackUiState>,
    playgroundText: String,
    playgroundCursorPos: Int = playgroundText.length,
    playgroundPendingUndoText: String = "",
    clipboardClips: List<String>,
    hasFreshTextClip: Boolean = false,
    freshTextClipTimestampMs: Long = 0L,
    latestScreenshotClip: com.example.data.ScreenshotClip? = null,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onOpenUnlockScreen: () -> Unit,
    onShowVipRequiredPrompt: () -> Unit = onOpenUnlockScreen,
    onSelectLanguageById: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectEffect: (RgbEffect) -> Unit,
    onSelectPalette: (RgbPalette) -> Unit,
    onCycleEffect: () -> Unit,
    onPlaygroundCommit: (String) -> Unit,
    onPlaygroundBackspace: () -> Unit,
    onPlaygroundApplySuggestion: (String, Int) -> Unit = { suggestion, len ->
        repeat(len) { onPlaygroundBackspace() }
        onPlaygroundCommit("$suggestion ")
    },
    onPlaygroundDeleteWord: () -> Unit = onPlaygroundBackspace,
    onPlaygroundUndoDeletedLine: () -> Unit = {},
    onPlaygroundCursorMove: (Int) -> Unit = {},
    onPlaygroundBeginCursorSession: () -> Pair<String, Int> = { playgroundText to playgroundCursorPos },
    onPlaygroundCursorSet: (Int) -> Unit = {},
    onPlaygroundSpace: () -> Unit,
    onPlaygroundEnter: () -> Unit,
    onClearPlayground: () -> Unit,
    onCopyPlayground: () -> Unit,
    onRefreshClipboard: () -> Unit,
    onRemoveClipboardItem: (String) -> Unit,
    onClearClipboard: () -> Unit,
    onMarkClipboardPasted: (String) -> Unit = {},
    onDismissFreshTextClip: () -> Unit = {},
    onDismissScreenshotClip: () -> Unit = {},
    onKeyFeedback: (Boolean) -> Unit,
    onDeleteKeyFeedback: () -> Unit = {},
    onOpenHardwareSettings: () -> Unit,
    onOpenLanguagesTab: () -> Unit,
    onOpenThemeCustomizer: () -> Unit = {},
    onOpenEffectsCategory: (StudioEffectsCategory) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenDeviceInfo: () -> Unit = {},
    downloadedThemeIds: Set<String> = emptySet(),
    downloadingThemeIds: Set<String> = emptySet(),
    onSelectTouchEffect: (TouchTypingEffect) -> Unit = {},
    onApplyDefaultBlack: () -> Unit = {},
    onApplyKeyboardTheme: (KeyboardThemeItem) -> Unit = {},
    onApplyComboTheme: (ComboThemePreset) -> Unit = {},
    onDownloadComboTheme: (ComboThemePreset) -> Unit = {},
    onApplyBannerPhotoPreservingTouch: (String) -> Unit = {},
    onSaveCroppedPhotoBitmap: (android.graphics.Bitmap, Float, Boolean) -> Unit = { _, _, _ -> },
    onSelectKeyboardFont: (KeyboardFontOption) -> Unit = {},
    onRecordEmojiUsage: (String) -> Unit = {},
    onClearEmojiUsageHistory: () -> Unit = {},
    onSelectEmojiSkinTone: (EmojiSkinTone) -> Unit = {},
    onShowEmojiRecentsChange: (Boolean) -> Unit = {},
    onShowEmojiFrequentChange: (Boolean) -> Unit = {},
    onVoiceAutoPunctuationChange: (Boolean) -> Unit = {},
    onVoiceContinuousLockChange: (Boolean) -> Unit = {},
    onShowKeyBordersChange: (Boolean) -> Unit = {},
    onChassisAuraChange: (Boolean) -> Unit = {},
    onSelectSwitchSound: (SwitchSoundProfile) -> Unit = {},
    onSoundVolumeChange: (Float) -> Unit = {},
    onAuditionSoundVolume: (Float) -> Unit = {},
    onMuteSoundOnDeleteChange: (Boolean) -> Unit = {},
    onHapticEnabledChange: (Boolean) -> Unit = {},
    onHapticStrengthChange: (Float) -> Unit = {},
    onAutoCapitalizeChange: (Boolean) -> Unit = {},
    onDoubleSpacePeriodChange: (Boolean) -> Unit = {},
    onSmartSuggestionsChange: (Boolean) -> Unit = {},
    onPersonalLearningChange: (Boolean) -> Unit = {},
    onClearLearnedWords: () -> Unit = {},
    onShowNumberRowChange: (Boolean) -> Unit = {},
    onHeightPresetChange: (KeyboardHeightPreset) -> Unit = {},
    onResetDefaults: () -> Unit = {},
    isFeatureTourActive: Boolean = false,
    activeTourTarget: FeatureTourTarget? = null,
    featureTourCoordinates: FeatureTourCoordinates? = null,
    onTourTargetTapped: (FeatureTourTarget) -> Unit = {},
    isEffectiveVip: Boolean = false,
    appRules: FirebaseAppRules = FirebaseAppRules(),
    claimRefreshTick: Int = 0,
    isAiHubUnlocked: Boolean = false,
    isBanglishUnlocked: Boolean = false,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked ->
        onUnlocked()
    },
    onPreloadRewardedAd: () -> Unit = {},
    onOpenIntroFeatureGuide: () -> Unit = {},
    onStartInteractiveTour: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedVip = isEffectiveVip || licenseState.isAllUnlocked || licenseState.isPaidOrAdminVip
    val resolvedAiUnlocked = true
    val resolvedBanglishUnlocked = isBanglishUnlocked || resolvedVip || licenseState.isBanglishUnlocked
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val aiHubBringIntoViewRequester = remember { BringIntoViewRequester() }
    var selectedHomeSectionName by rememberSaveable { mutableStateOf(HomeTopSection.KEYBOARD.name) }
    val selectedHomeSection = remember(selectedHomeSectionName) {
        HomeTopSection.entries.firstOrNull { it.name == selectedHomeSectionName } ?: HomeTopSection.KEYBOARD
    }
    val homeRgbPagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    var homeBackdropEditTarget by remember { mutableStateOf<BackdropEditTarget?>(null) }
    val homePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        if (selectedUri != null) {
            homeBackdropEditTarget = BackdropEditTarget.PhotoUri(selectedUri)
        }
    }
    var homeTimeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(selectedHomeSection) {
        if (selectedHomeSection == HomeTopSection.THEMES_RGB) {
            val startNanos = System.nanoTime()
            while (true) {
                withFrameNanos { frameTimeNanos ->
                    homeTimeSec = (frameTimeNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    var showSystemImeTester by remember { mutableStateOf(false) }
    var showEasyGuideDialog by remember { mutableStateOf(false) }
    var systemTestText by remember { mutableStateOf("") }
    var activeOverlay by remember { mutableStateOf(StudioOverlayMode.NONE) }
    var isNumberPadOpen by remember { mutableStateOf(false) }
    var playgroundNativeKeyboardView by remember { mutableStateOf<NativeRgbKeyboardView?>(null) }
    val activeFontId = StylishFontEngine.defaultFontIdForLanguage(settings.activeLanguageId)
    val activeFontOption = remember(activeFontId) { StylishFontEngine.findFontById(activeFontId) }
    var voiceState by remember { mutableStateOf(OnlineVoiceTypingController.VoiceListeningState()) }
    var showVoiceBanner by remember { mutableStateOf(false) }
    var pendingStickerPhrase by remember { mutableStateOf("") }
    var stickerOpenedFromToolbar by remember { mutableStateOf(false) }
    var previewSticker by remember { mutableStateOf<RgbStickerGenerator.StickerArtifact?>(null) }
    var showAllClearPopup by remember { mutableStateOf(false) }
    var dismissedSmartClipKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isSpaceCursorDragging by remember { mutableStateOf(false) }
    var spaceCursorDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val emojiBackspaceTapDetector = remember { BackspaceDoubleTapDetector() }
    var showMicPermissionDialog by remember { mutableStateOf(false) }
    var pendingVoiceLockRequested by remember { mutableStateOf(false) }

    LaunchedEffect(showAllClearPopup) {
        if (showAllClearPopup) {
            kotlinx.coroutines.delay(3800L)
            showAllClearPopup = false
        }
    }
    LaunchedEffect(playgroundText) {
        if (playgroundText.isEmpty() && showAllClearPopup) {
            showAllClearPopup = false
        }
    }

    // Step-by-step hierarchical Back navigation inside Home
    BackHandler(enabled = selectedHomeSection != HomeTopSection.KEYBOARD) {
        selectedHomeSectionName = HomeTopSection.KEYBOARD.name
    }
    BackHandler(enabled = selectedHomeSection == HomeTopSection.THEMES_RGB && homeRgbPagerState.currentPage != 0) {
        coroutineScope.launch { homeRgbPagerState.animateScrollToPage(0) }
    }
    BackHandler(enabled = selectedHomeSection == HomeTopSection.KEYBOARD && activeOverlay != StudioOverlayMode.NONE) {
        activeOverlay = StudioOverlayMode.NONE
    }
    BackHandler(enabled = showEasyGuideDialog || previewSticker != null) {
        showEasyGuideDialog = false
        previewSticker = null
    }

    LaunchedEffect(isFeatureTourActive, activeTourTarget, selectedHomeSection) {
        if (!isFeatureTourActive) return@LaunchedEffect
        when (activeTourTarget) {
            FeatureTourTarget.ENABLE_KEYBOARD,
            FeatureTourTarget.SELECT_KEYBOARD -> {
                if (selectedHomeSection != HomeTopSection.SETUP) {
                    selectedHomeSectionName = HomeTopSection.SETUP.name
                }
            }
            FeatureTourTarget.HOME_SETUP_TAB,
            FeatureTourTarget.HOME_KEYBOARD_TAB,
            FeatureTourTarget.HOME_PHOTOS_THEMES,
            FeatureTourTarget.ADD_LANGUAGES -> {
                scrollState.animateScrollTo(0)
            }
            FeatureTourTarget.AI_HUB -> {
                if (selectedHomeSection == HomeTopSection.KEYBOARD) {
                    kotlinx.coroutines.delay(180L)
                    runCatching { aiHubBringIntoViewRequester.bringIntoView() }
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(
        resolvedAiUnlocked,
        licenseState.isRgbStickerUnlocked
    ) {
        if (!resolvedAiUnlocked && activeOverlay == StudioOverlayMode.AI_HUB) {
            activeOverlay = StudioOverlayMode.NONE
        }
        if (!licenseState.isRgbStickerUnlocked &&
            !stickerOpenedFromToolbar &&
            activeOverlay == StudioOverlayMode.STICKER_SELECTOR
        ) {
            activeOverlay = StudioOverlayMode.NONE
        }
    }

    val latestCommit by rememberUpdatedState(onPlaygroundCommit)
    val latestBackspace by rememberUpdatedState(onPlaygroundBackspace)
    val latestDeleteWord by rememberUpdatedState(onPlaygroundDeleteWord)
    val latestCursorMove by rememberUpdatedState(onPlaygroundCursorMove)
    val latestBeginCursorSession by rememberUpdatedState(onPlaygroundBeginCursorSession)
    val latestCursorSet by rememberUpdatedState(onPlaygroundCursorSet)
    val latestSpace by rememberUpdatedState(onPlaygroundSpace)
    val latestEnter by rememberUpdatedState(onPlaygroundEnter)
    val latestFeedback by rememberUpdatedState(onKeyFeedback)
    val latestDeleteFeedback by rememberUpdatedState(onDeleteKeyFeedback)
    val latestToggleLanguage by rememberUpdatedState(onToggleLanguage)
    val latestActiveLangId by rememberUpdatedState(settings.activeLanguageId)
    val latestFontId by rememberUpdatedState(activeFontId)
    val latestPlaygroundText by rememberUpdatedState(playgroundText)
    val latestPlaygroundCursorPos by rememberUpdatedState(playgroundCursorPos)
    val studioCursorEngine = remember { SpacebarPrecisionCursorEngine() }
    val studioTextMeasurer = rememberTextMeasurer()
    DisposableEffect(studioCursorEngine) {
        onDispose { studioCursorEngine.reset() }
    }
    val latestClearPlayground by rememberUpdatedState(onClearPlayground)
    val latestVoiceAutoPunct by rememberUpdatedState(settings.voiceAutoPunctuation)
    val latestVoiceLockEnabled by rememberUpdatedState(settings.voiceContinuousLockEnabled)
    val haptic = LocalHapticFeedback.current
    var pendingLockedVoiceAfterPermission by remember { mutableStateOf(false) }

    val voiceController = remember(context) {
        OnlineVoiceTypingController(
            context = context,
            onStateChanged = { next ->
                voiceState = next
                if (next.isVisualizerActive || !next.errorMessage.isNullOrBlank()) {
                    showVoiceBanner = true
                } else {
                    showVoiceBanner = false
                }
            },
            onPartialText = { _ -> },
            onFinalText = { spoken ->
                val rawSpoken = if (latestActiveLangId == LanguageCatalog.BANGLISH_ID &&
                    BengaliTransliterator.containsBengaliScript(spoken)
                ) {
                    BengaliTransliterator.transliterate(spoken, capitalizeSentences = true)
                } else {
                    spoken
                }.trim()
                val cleanSpoken = if (latestVoiceAutoPunct && rawSpoken.isNotEmpty() &&
                    rawSpoken.last() !in charArrayOf('.', '!', '?', '।', ',', ';', ':')
                ) {
                    val punct = if (latestActiveLangId == "bn" || latestActiveLangId == "hi") "।" else "."
                    "$rawSpoken$punct"
                } else {
                    rawSpoken
                }
                if (cleanSpoken.isNotEmpty()) {
                    latestCommit("$cleanSpoken ")
                }
                if (!voiceState.isLockedContinuous && !voiceState.isVisualizerActive) {
                    showVoiceBanner = false
                }
            }
        )
    }

    DisposableEffect(voiceController) {
        onDispose { voiceController.destroy() }
    }

    val studioLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(studioLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                com.example.permissions.MicrophonePermissionManager.hasPermission(context)
            ) {
                showMicPermissionDialog = false
            }
        }
        studioLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { studioLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val act = context.findActivity()
        val permState = if (act != null) {
            com.example.permissions.MicrophonePermissionManager.onPermissionResult(act, granted)
        } else {
            com.example.permissions.MicrophonePermissionManager.evaluateState(context)
        }
        if (permState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED) {
            val locale = OnlineVoiceTypingController.localeForLanguageId(latestActiveLangId)
            showVoiceBanner = true
            voiceController.startListening(locale, lockedContinuous = pendingLockedVoiceAfterPermission)
            pendingLockedVoiceAfterPermission = false
        } else {
            pendingLockedVoiceAfterPermission = false
            showVoiceBanner = true
            val permDenied = permState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
            voiceState = OnlineVoiceTypingController.VoiceListeningState(
                isListening = false,
                locale = OnlineVoiceTypingController.localeForLanguageId(latestActiveLangId),
                errorMessage = context.getString(
                    if (permDenied) R.string.voice_permission_tap_settings else R.string.voice_permission_needed
                )
            )
        }
    }

    if (showMicPermissionDialog) {
        val micState = com.example.permissions.MicrophonePermissionManager.evaluateState(
            context,
            context.findActivity()
        )
        val micPermanentlyDenied =
            micState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
        RakibNeonPermissionDialog(
            title = "Microphone Permission",
            description = com.example.permissions.MicrophonePermissionManager.getUserMessage(micState),
            icon = Icons.Rounded.Mic,
            isVipAccent = false,
            primaryButtonText = com.example.permissions.MicrophonePermissionManager.getPrimaryActionLabel(micState),
            secondaryButtonText = "Not Now",
            primaryTestTag = "studio_mic_dialog_allow_btn",
            secondaryTestTag = "studio_mic_dialog_not_now_btn",
            dismissTestTag = "studio_mic_dialog_close_btn",
            onPrimaryClick = {
                showMicPermissionDialog = false
                if (micPermanentlyDenied) {
                    com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                } else {
                    pendingLockedVoiceAfterPermission = pendingVoiceLockRequested
                    com.example.permissions.MicrophonePermissionManager.onPromptStarted(context)
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onSecondaryClick = {
                showMicPermissionDialog = false
            },
            onDismiss = {
                showMicPermissionDialog = false
            }
        )
    }

    if (showEasyGuideDialog) {
        EasyBanglaGuideDialog(
            onDismiss = { showEasyGuideDialog = false }
        )
    }

    previewSticker?.let { artifact ->
        val favoriteIds by PremiumStickerPrefs.favoriteIds.collectAsStateWithLifecycle()
        val premiumId = artifact.premiumStickerId
        val isFav = premiumId != null && premiumId in favoriteIds

        Dialog(
            onDismissRequest = { previewSticker = null },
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
                NeonGlassModalCard(
                    title = if (premiumId != null) artifact.phrase else stringResource(R.string.sticker_preview_title),
                    subtitle = when {
                        artifact.isCustomGalleryImage -> "Custom Gallery Sticker • Ready to Share"
                        premiumId != null -> artifact.subtitleLabel ?: "3D Cartoon Sticker • Transparent PNG"
                        artifact.style.isTransparentTextOnly -> "Transparent RGB Text Sticker"
                        else -> "RGB Neon Sticker"
                    },
                    icon = Icons.Rounded.AutoAwesome,
                    onDismiss = { previewSticker = null },
                    isVipAccent = artifact.isCustomGalleryImage || premiumId != null,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(224.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF1A2246), Color(0xFF0A0D1E))
                                    )
                                )
                                .border(1.dp, NeonGlassPalette.NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = artifact.bitmap.asImageBitmap(),
                                contentDescription = artifact.phrase,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                            if (premiumId != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xD9070A16))
                                        .border(
                                            1.dp,
                                            if (isFav) Color(0xFFFF4D8D) else Color.White.copy(alpha = 0.3f),
                                            CircleShape
                                        )
                                        .clickable {
                                            val nowFav = PremiumStickerPrefs.toggleFavorite(context, premiumId)
                                            Toast.makeText(
                                                context,
                                                context.getString(
                                                    if (nowFav) R.string.sticker_favorite_added else R.string.sticker_favorite_removed
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .testTag("studio_preview_favorite_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = if (isFav) "Remove favorite" else "Add favorite",
                                        tint = if (isFav) Color(0xFFFF4D8D) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (artifact.isCustomGalleryImage) {
                            Text(
                                text = "⭐ Custom Gallery Sticker • Ready to Share",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoyalGold,
                                textAlign = TextAlign.Center
                            )
                        } else if (premiumId != null) {
                            Text(
                                text = artifact.subtitleLabel ?: "✨ Die-Cut 3D Cartoon Sticker • Transparent",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonCyan,
                                textAlign = TextAlign.Center
                            )
                        } else if (artifact.style.isTransparentTextOnly) {
                            Text(
                                text = "✨ শুধুমাত্র রঙিন লেখা • 100% Transparent (No Box)",
                                fontFamily = NotoSansBengaliFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonCyan,
                                textAlign = TextAlign.Center
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeonGlassActionButton(
                                text = stringResource(R.string.sticker_close_btn),
                                isPrimary = false,
                                isVipAccent = false,
                                onClick = { previewSticker = null },
                                modifier = Modifier.weight(1f)
                            )
                            NeonGlassActionButton(
                                text = stringResource(R.string.sticker_share_btn),
                                isPrimary = true,
                                isVipAccent = false,
                                onClick = {
                                    RgbStickerGenerator.shareStickerFallback(context, artifact)
                                    previewSticker = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Flagship Elevated Dark-Glassmorphic "Rakib official" + VIP Status Card
            HeroStatusCard(
                imeStatus = imeStatus,
                licenseState = licenseState,
                isEffectiveVip = resolvedVip,
                onOpenUnlockScreen = onOpenUnlockScreen
            )

            val isThreeDayTrialVisible = remember(claimRefreshTick, resolvedVip) {
                !resolvedVip && isWithinInitialThreeDayTrial(context)
            }
            ThreeDayFreeTrialBanner(isVisible = isThreeDayTrialVisible)

            // Large Top Selector Tabs (Tapping an option displays ONLY that selected section below)
            HomeTopSelectorBar(
                selectedSection = selectedHomeSection,
                imeReady = imeStatus.isEnabled && imeStatus.isSelected,
                featureTourCoordinates = featureTourCoordinates,
                onTourTargetTapped = onTourTargetTapped,
                onSelectSection = { nextSection ->
                    selectedHomeSectionName = nextSection.name
                }
            )
        }

        AnimatedContent(
            targetState = selectedHomeSection,
            label = "home_top_section_content",
            modifier = Modifier.fillMaxWidth()
        ) { activeSection ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (activeSection) {
                    HomeTopSection.KEYBOARD -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val appStrings = LocalAppStrings.current
                            val uiBodyFont = if (appStrings.language == AppUiLanguage.BENGALI) NotoSansBengaliFamily else FontFamily.Default

                            // Quick Active Language Strip (Built-in English + Downloaded JSON Packs + Download Shortcut)
                            val enabledLanguages = languagePacks.filter { it.isEnabled }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = appStrings.quickLanguageLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = uiBodyFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        brush = FlagshipHeroTitleBrush
                                    )
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(end = 8.dp)
                                ) {
                                    items(enabledLanguages, key = { it.catalog.id }) { pack ->
                                        val isVipLocked = pack.catalog.isVipOnly && !resolvedBanglishUnlocked
                                        val selected = pack.isActive && !isVipLocked
                                        val pillLabel = when (pack.catalog.id) {
                                            LanguageCatalog.ENGLISH_ID -> "EN"
                                            else -> pack.catalog.nativeName
                                        }
                                        val pillFont = when (pack.catalog.id) {
                                            LanguageCatalog.ENGLISH_ID -> JetBrainsMonoFamily
                                            "bn", LanguageCatalog.BANGLISH_ID -> NotoSansBengaliFamily
                                            else -> FontFamily.Default
                                        }
                                        val pillShape = RoundedCornerShape(16.dp)
                                        val pillBorderBrush = when {
                                            selected -> FlagshipCyanMagentaBrush
                                            isVipLocked -> FlagshipGoldAmberBrush
                                            else -> FlagshipGlassRimSubtle
                                        }
                                        val pillGlowColor = when {
                                            selected -> NeonCyan
                                            isVipLocked -> RoyalGold
                                            else -> NeonViolet
                                        }
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .shadow(
                                                    elevation = if (selected || isVipLocked) 8.dp else 5.dp,
                                                    shape = pillShape,
                                                    ambientColor = pillGlowColor.copy(alpha = 0.24f),
                                                    spotColor = pillGlowColor.copy(alpha = 0.24f)
                                                )
                                                .clip(pillShape)
                                                .background(
                                                    if (selected) GlassCardSelected else GlassCardSurface
                                                )
                                                .border(
                                                    width = if (selected || isVipLocked) 1.4.dp else 1.dp,
                                                    brush = pillBorderBrush,
                                                    shape = pillShape
                                                )
                                                .clickable {
                                                    if (isVipLocked) {
                                                        onPreloadRewardedAd()
                                                        onClaimAndApply(
                                                            MonetizationKeys.BANGLISH_ITEM_ID,
                                                            SectionCategory.ROMANCE_BENGALI
                                                        ) {
                                                            onSelectLanguageById(pack.catalog.id)
                                                        }
                                                    } else {
                                                        onSelectLanguageById(pack.catalog.id)
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("studio_lang_${pack.catalog.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = pillLabel,
                                                fontFamily = pillFont,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) NeonCyan else TextPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            if (isVipLocked) {
                                                val banglishClaim = remember(claimRefreshTick, resolvedBanglishUnlocked) {
                                                    onGetItemClaimState(
                                                        MonetizationKeys.BANGLISH_ITEM_ID,
                                                        SectionCategory.ROMANCE_BENGALI,
                                                        false
                                                    )
                                                }
                                                Text(
                                                    text = "🔒 ${banglishClaim.watchedAds}/${banglishClaim.requiredAds} Ads",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RoyalGold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(NeonAmberContainer)
                                                        .border(0.9.dp, RoyalGold.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    item(key = "add_more_languages") {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .onGloballyPositioned { coords ->
                                                    featureTourCoordinates?.register(FeatureTourTarget.ADD_LANGUAGES, coords.boundsInRoot())
                                                }
                                                .luminousGlassCard(
                                                    shape = RoundedCornerShape(16.dp),
                                                    borderBrush = FlagshipGlassRimGoldSubtle,
                                                    borderWidth = 1.dp,
                                                    glowColor = RoyalGold,
                                                    glowElevation = 6.dp
                                                )
                                                .clickable(onClick = onOpenLanguagesTab)
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("studio_btn_more_languages"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = appStrings.addLanguagesChip,
                                                fontFamily = uiBodyFont,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Live Playground OLED Output Display
                            PlaygroundReadoutCard(
                                playgroundText = playgroundText,
                                playgroundCursorPos = playgroundCursorPos,
                                activeFontOption = activeFontOption,
                                showSystemImeTester = showSystemImeTester,
                                systemTestText = systemTestText,
                                onSystemTestTextChange = { systemTestText = it },
                                onToggleSystemTester = { showSystemImeTester = !showSystemImeTester },
                                onCopyPlayground = onCopyPlayground,
                                onClearPlayground = onClearPlayground
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

        // Embedded Gboard-Layout Live Keyboard Deck with Touch Spark RGB, Custom Photo BG & Dynamic JSON Layouts
        val isFiveRowLayout = !isNumberPadOpen && (
            settings.activeLanguageId == "bn" ||
                settings.activeLanguageId == "hi" ||
                settings.activeLanguageId == LanguageCatalog.BANGLISH_ID
            )
        val previewRowCount = when {
            isNumberPadOpen -> 4
            else -> ((if (isFiveRowLayout) 5 else 4) + if (settings.showNumberRow) 1 else 0).coerceIn(4, 6)
        }
        val dm = context.resources.displayMetrics
        val screenDensity = dm.density.coerceAtLeast(1f)
        val screenWidthDp = dm.widthPixels / screenDensity
        val screenHeightDp = dm.heightPixels / screenDensity
        val playgroundMetrics = remember(
            screenWidthDp,
            screenHeightDp,
            previewRowCount,
            isNumberPadOpen,
            settings.heightPreset,
            settings.activeLanguageId,
            settings.showNumberRow
        ) {
            ResponsiveKeyboardMetrics.calculate(
                screenWidthDp = screenWidthDp,
                screenHeightDp = screenHeightDp,
                rowCount = previewRowCount,
                heightPreset = settings.heightPreset,
                isNumberPad = isNumberPadOpen,
                languageId = settings.activeLanguageId,
                hasNumberRow = settings.showNumberRow
            )
        }
        val deckHeightDp = playgroundMetrics.deckHeightDp.dp
        val aiHubHeightDp = playgroundMetrics.aiHubHeightDp.dp

        val visualState = resolveKeyboardVisualState(
            hasLifetimeVip = resolvedVip && (isEffectiveVip || licenseState.isRgbThemesUnlocked),
            isSevenDayTrialActive = licenseState.isVipActive && !licenseState.isTrialExpired && licenseState.isRgbThemesUnlocked,
            requestedTouchAnimationEnabled = settings.touchEffect != TouchTypingEffect.NONE
        )
        val effectivePlaygroundSettings = remember(settings, visualState) {
            visualState.toEffectiveSettings(settings)
        }
        val effectivePlaygroundPhoto = remember(customPhotoTheme, visualState.isVipUnlocked) {
            if (visualState.isVipUnlocked || customPhotoTheme.hasCustomGalleryPhoto) {
                customPhotoTheme
            } else {
                CustomPhotoTheme()
            }
        }

        ReferenceNeonKeyboardContainer(
            isOnlyBlackMode = false,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    var micAnchorCenterXPx by remember { mutableFloatStateOf(-1f) }
                    // Existing Top Toolbar slot (56dp): expands neon capsule from mic icon without adding keyboard height
                    NeonVoiceCapsuleToolbarOverlay(
                        animationState = voiceState.animationState,
                        audioAmplitudeFlow = voiceController.audioAmplitudeFlow,
                        micAnchorCenterXPx = micAnchorCenterXPx,
                        onToggleVoice = {
                            onKeyFeedback(true)
                            voiceController.stopListening()
                            showVoiceBanner = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(3f)
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactToolbar = maxWidth < 360.dp
                            val toolSlotSize = if (isCompactToolbar) 32.dp else 34.dp
                            val toolIconSize = if (isCompactToolbar) 30.dp else 32.dp
                            val toolbarMinContentWidth = (maxWidth - 20.dp).coerceAtLeast(0.dp)
                            val toolbarScroll = rememberScrollState()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(playgroundMetrics.toolbarHeightDp.dp)
                                    .padding(
                                        horizontal = 4.dp,
                                        vertical = playgroundMetrics.toolbarInnerMarginVerticalDp.dp
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF05070D)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(toolbarScroll)
                                    .widthIn(min = toolbarMinContentWidth)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                            // 1. Rakib Official branding — preserved
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF101736))
                                    .border(
                                        width = 1.2.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF00E5FF),
                                                Color(0xFF7C3AED),
                                                Color(0xFFF41E9C),
                                                Color(0xFFF5C84C)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .clickable { onKeyFeedback(true) }
                                    .padding(horizontal = if (isCompactToolbar) 8.dp else 10.dp, vertical = 5.dp)
                                    .testTag("studio_kb_brand_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.brand_header_title),
                                    color = Color.White,
                                    fontSize = if (isCompactToolbar) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // 2. Emoji Icon (Electric Cyan)
                            val emojiActive = activeOverlay == StudioOverlayMode.EMOJI
                            val emojiCd = stringResource(R.string.cd_emoji)
                            Box(
                                modifier = Modifier
                                    .size(toolSlotSize)
                                    .clip(RoundedCornerShape(9.dp))
                                    .semantics { contentDescription = emojiCd }
                                    .clickable {
                                        onKeyFeedback(true)
                                        activeOverlay = if (emojiActive) {
                                            StudioOverlayMode.NONE
                                        } else {
                                            StudioOverlayMode.EMOJI
                                        }
                                    }
                                    .testTag("studio_kb_emoji"),
                                contentAlignment = Alignment.Center
                            ) {
                                ExactEmojiGlyphIcon(
                                    tint = Color(0xFF00DFFF),
                                    modifier = Modifier
                                        .size(toolIconSize)
                                        .then(
                                            if (emojiActive) {
                                                Modifier.border(
                                                    width = 1.4.dp,
                                                    color = Color(0xFF00DFFF),
                                                    shape = RoundedCornerShape(8.5.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }

                            // 3. Sticker Icon (True Circular Peeling Sticker in Neon Pink/Purple — NOT a file icon)
                            val stickerActive = activeOverlay == StudioOverlayMode.STICKER_SELECTOR
                            val stickerCd = stringResource(R.string.cd_stickers)
                            Box(
                                modifier = Modifier
                                    .size(toolSlotSize)
                                    .onGloballyPositioned { coords ->
                                        featureTourCoordinates?.register(FeatureTourTarget.RGB_STICKER, coords.boundsInRoot())
                                    }
                                    .clip(RoundedCornerShape(9.dp))
                                    .semantics { contentDescription = stickerCd }
                                    .clickable {
                                        onKeyFeedback(true)
                                        if (stickerActive) {
                                            activeOverlay = StudioOverlayMode.NONE
                                        } else {
                                            val tail = playgroundText.substringAfterLast('\n').trim()
                                            pendingStickerPhrase = if (tail.isNotEmpty()) tail.takeLast(40).trim() else ""
                                            stickerOpenedFromToolbar = true
                                            activeOverlay = StudioOverlayMode.STICKER_SELECTOR
                                        }
                                    }
                                    .testTag("studio_kb_sticker"),
                                contentAlignment = Alignment.Center
                            ) {
                                ExactStickerGlyphIcon(
                                    tint = Color(0xFFFF5CA8),
                                    modifier = Modifier
                                        .size(toolIconSize)
                                        .then(
                                            if (stickerActive) {
                                                Modifier.border(
                                                    width = 1.4.dp,
                                                    color = Color(0xFFFF5CA8),
                                                    shape = RoundedCornerShape(8.5.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }

                            // 4. Clipboard Icon (Electric Blue Neon Tile)
                            val clipboardActive = activeOverlay == StudioOverlayMode.CLIPBOARD
                            Box(
                                modifier = Modifier
                                    .size(toolSlotSize)
                                    .onGloballyPositioned { coords ->
                                        featureTourCoordinates?.registerClipboard(coords.boundsInRoot())
                                    }
                                    .clickable {
                                        onKeyFeedback(true)
                                        onRefreshClipboard()
                                        activeOverlay = if (clipboardActive) {
                                            StudioOverlayMode.NONE
                                        } else {
                                            StudioOverlayMode.CLIPBOARD
                                        }
                                    }
                                    .testTag("studio_kb_menu"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(toolIconSize)
                                        .clip(RoundedCornerShape(8.5.dp))
                                        .background(if (clipboardActive) Color(0xFF162B54) else Color(0xFF0D1324))
                                        .border(
                                            width = if (clipboardActive) 1.4.dp else 1.05.dp,
                                            color = if (clipboardActive) Color(0xFF00DFFF) else Color(0x883B82F6),
                                            shape = RoundedCornerShape(8.5.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = stringResource(R.string.cd_clipboard),
                                        tint = if (clipboardActive) Color(0xFF00E5FF) else Color(0xFF60A5FA),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // 5. Microphone / Voice Icon (Neon Purple idle; Emerald/Gold ring when listening)
                            val micActiveColor = if (voiceState.isLockedContinuous) LuxuryGold else NeonEmerald
                            val micCd = stringResource(R.string.cd_voice_mic)
                            Box(
                                modifier = Modifier
                                    .size(toolSlotSize)
                                    .onGloballyPositioned { coords ->
                                        micAnchorCenterXPx = coords.positionInParent().x + coords.size.width * 0.5f
                                        featureTourCoordinates?.register(FeatureTourTarget.VOICE_AND_GLOBE, coords.boundsInRoot())
                                    }
                                    .clip(RoundedCornerShape(9.dp))
                                    .semantics { contentDescription = micCd }
                                    .pointerInput(voiceController) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            val wasListening = voiceController.isCurrentlyListening()
                                            if (wasListening) {
                                                val up = waitForUpOrCancellation()
                                                if (up != null) {
                                                    latestFeedback(true)
                                                    voiceController.stopListening()
                                                    showVoiceBanner = false
                                                }
                                                return@awaitEachGesture
                                            }
                                            val upBeforeLock = withTimeoutOrNull(600L) {
                                                waitForUpOrCancellation()
                                            }
                                            if (upBeforeLock != null) {
                                                latestFeedback(true)
                                                if (!voiceController.hasAudioPermission()) {
                                                    pendingVoiceLockRequested = false
                                                    showMicPermissionDialog = true
                                                } else {
                                                    val locale = OnlineVoiceTypingController.localeForLanguageId(latestActiveLangId)
                                                    showVoiceBanner = true
                                                    voiceController.startListening(locale, lockedContinuous = false)
                                                }
                                            } else {
                                                val continuousMode = latestVoiceLockEnabled
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                latestFeedback(true)
                                                if (!voiceController.hasAudioPermission()) {
                                                    pendingVoiceLockRequested = continuousMode
                                                    showMicPermissionDialog = true
                                                } else {
                                                    val locale = OnlineVoiceTypingController.localeForLanguageId(latestActiveLangId)
                                                    showVoiceBanner = true
                                                    voiceController.startListening(locale, lockedContinuous = continuousMode)
                                                }
                                                waitForUpOrCancellation()
                                            }
                                        }
                                    }
                                    .testTag("studio_kb_mic"),
                                contentAlignment = Alignment.Center
                            ) {
                                ExactVoiceGlyphIcon(
                                    tint = Color(0xFF00DFFF),
                                    modifier = Modifier
                                        .size(toolIconSize)
                                        .then(
                                            if (voiceState.isListening) {
                                                Modifier.border(
                                                    width = 1.4.dp,
                                                    color = micActiveColor,
                                                    shape = RoundedCornerShape(8.5.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }

                            // 6. Uniquely Highlighted AI Pill Button with Cloud Play Icon
                            val aiActive = activeOverlay == StudioOverlayMode.AI_HUB
                            val aiHubCd = stringResource(R.string.cd_ai_hub)
                            Box(
                                modifier = Modifier
                                    .bringIntoViewRequester(aiHubBringIntoViewRequester)
                                    .onGloballyPositioned { coords ->
                                        featureTourCoordinates?.register(FeatureTourTarget.AI_HUB, coords.boundsInRoot())
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            if (aiActive) {
                                                listOf(Color(0xFF3B1558), Color(0xFF11345C))
                                            } else {
                                                listOf(Color(0xFF28124B), Color(0xFF10254D))
                                            }
                                        )
                                    )
                                    .border(
                                        width = if (aiActive) 1.55.dp else 1.35.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(Color(0xFFFF5CA8), Color(0xFFA855F7), Color(0xFF00DFFF))
                                        ),
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = aiHubCd }
                                    .clickable {
                                        onKeyFeedback(true)
                                        onTourTargetTapped(FeatureTourTarget.AI_HUB)
                                        activeOverlay = if (aiActive) StudioOverlayMode.NONE else StudioOverlayMode.AI_HUB
                                    }
                                    .padding(horizontal = if (isCompactToolbar) 7.dp else 9.dp, vertical = 4.dp)
                                    .testTag("studio_kb_ai_hub"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (isCompactToolbar) 26.dp else 28.dp)
                                        .height(17.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GlowingFeatherGlyphIcon(
                                        isActive = aiActive,
                                        modifier = Modifier.size(if (isCompactToolbar) 16.dp else 17.dp)
                                    )
                                }
                            }

                            // 7. Settings Gear Icon (Cyan-Blue Neon Outline)
                            val settingsActive = activeOverlay == StudioOverlayMode.SETTINGS
                            Box(
                                modifier = Modifier
                                    .size(toolSlotSize)
                                    .clickable {
                                        onKeyFeedback(true)
                                        activeOverlay = if (settingsActive) {
                                            StudioOverlayMode.NONE
                                        } else {
                                            StudioOverlayMode.SETTINGS
                                        }
                                    }
                                    .testTag("studio_kb_settings"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(toolIconSize)
                                        .clip(RoundedCornerShape(8.5.dp))
                                        .background(if (settingsActive) Color(0xFF183254) else Color(0xFF0D1324))
                                        .border(
                                            width = if (settingsActive) 1.4.dp else 1.05.dp,
                                            brush = Brush.linearGradient(
                                                listOf(Color(0xFF00DFFF), Color(0xFF66F5FF))
                                            ),
                                            shape = RoundedCornerShape(8.5.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.cd_keyboard_settings),
                                        tint = if (settingsActive) Color(0xFF66F5FF) else Color(0xFF00DFFF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            }
                            }
                        }
                    }

                // Inline Direct Same-Language Voice Typing Error / Permission Banner (hidden while capsule visualizer is active)
                AnimatedVisibility(visible = showVoiceBanner && !voiceState.isVisualizerActive && !voiceState.errorMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassCardInner)
                            .border(
                                1.dp,
                                if (voiceState.isListening) NeonCyan.copy(alpha = 0.65f) else LuxuryGold.copy(alpha = 0.55f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = voiceState.locale.badge,
                            fontFamily = if (voiceState.locale.isBengali) NotoSansBengaliFamily else JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(GlassCardHighlight)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = when {
                                voiceState.isListening && voiceState.isLockedContinuous -> RoyalGoldAccent
                                voiceState.isListening -> NeonEmerald
                                else -> NeonAmber
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                voiceState.isListening && voiceState.isLockedContinuous && voiceState.partialTranscript.isNotBlank() ->
                                    "🔒 ${voiceState.partialTranscript}"
                                voiceState.isListening && voiceState.isLockedContinuous ->
                                    stringResource(R.string.voice_locked_continuous_bn)
                                voiceState.isListening && voiceState.partialTranscript.isNotBlank() ->
                                    "🎙️ শোনা যাচ্ছে... • ${voiceState.partialTranscript}"
                                voiceState.isListening ->
                                    stringResource(R.string.voice_listening_bn)
                                !voiceState.errorMessage.isNullOrBlank() ->
                                    voiceState.errorMessage.orEmpty()
                                else -> stringResource(R.string.voice_tap_to_speak)
                            },
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                voiceState.isListening && voiceState.isLockedContinuous -> RoyalGoldAccent
                                voiceState.isListening -> NeonCyan
                                else -> NeonAmber
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_text),
                            tint = NeonError,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable {
                                    voiceController.stopListening()
                                    showVoiceBanner = false
                                }
                                .padding(2.dp)
                                .testTag("studio_voice_stop")
                        )
                    }
                }

                // Scrollable Smart Word Prediction, "বাংলা → বাংলিশ" Converter & Glowing "✨ RGB Sticker" Strip inside Live Playground
                if (activeOverlay == StudioOverlayMode.NONE) {
                    val safeCursorPos = playgroundCursorPos.coerceIn(0, playgroundText.length)
                    val textBeforeCursor = playgroundText.substring(0, safeCursorPos)
                    val suggestionRowState = rememberLazyListState()
                    LaunchedEffect(playgroundPendingUndoText) {
                        if (playgroundPendingUndoText.isNotEmpty()) {
                            suggestionRowState.animateScrollToItem(0)
                        }
                    }
                    val learningRev = MultilingualSuggestionEngine.learningRevision
                    val prediction = remember(
                        textBeforeCursor,
                        settings.activeLanguageId,
                        settings.personalLearningEnabled,
                        learningRev
                    ) {
                        SmartWordPredictor.predict(
                            textBeforeCursor = textBeforeCursor,
                            languageId = settings.activeLanguageId,
                            context = context,
                            allowPersonalLearning = settings.personalLearningEnabled
                        )
                    }
                    val isBanglishMode = settings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
                        resolvedBanglishUnlocked
                    val topBanglaClip = remember(clipboardClips, isBanglishMode) {
                        if (isBanglishMode) {
                            clipboardClips.firstOrNull { BengaliTransliterator.containsBengaliScript(it) }.orEmpty()
                        } else {
                            ""
                        }
                    }
                    val clipBanglishPreview = remember(topBanglaClip) {
                        if (topBanglaClip.isNotEmpty()) {
                            BengaliTransliterator.transliterate(topBanglaClip, capitalizeSentences = true)
                        } else {
                            ""
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((if (playgroundMetrics.suggestionBarHeightDp > 0) playgroundMetrics.suggestionBarHeightDp else 32).dp)
                            .zIndex(2f)
                            .background(Color(0xFF17181C))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(
                            state = suggestionRowState,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_suggestion_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        if (playgroundPendingUndoText.isNotEmpty()) {
                            item(key = "line_delete_undo_chip") {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(GlassCardSelected, GlassCardHighlight)
                                            )
                                        )
                                        .border(1.3.dp, LuxuryGold, RoundedCornerShape(999.dp))
                                        .clickable {
                                            onKeyFeedback(true)
                                            showAllClearPopup = false
                                            onPlaygroundUndoDeletedLine()
                                        }
                                        .padding(horizontal = 11.dp, vertical = 3.dp)
                                        .testTag("studio_chip_line_undo"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "↩ ${stringResource(R.string.action_undo_line)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalGold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (isBanglishMode) {
                            item(key = "bangla_to_banglish_chip") {
                                val hasLiveConvert = prediction.banglaConvertPreview.isNotEmpty()
                                val hasClipConvert = !hasLiveConvert && clipBanglishPreview.isNotEmpty()
                                val chipLabel = when {
                                    hasLiveConvert -> {
                                        val shortPreview = if (prediction.banglaConvertPreview.length > 18) {
                                            prediction.banglaConvertPreview.take(18).trimEnd() + "…"
                                        } else {
                                            prediction.banglaConvertPreview
                                        }
                                        stringResource(R.string.chip_bangla_to_banglish_preview, shortPreview)
                                    }
                                    hasClipConvert -> stringResource(R.string.chip_bangla_to_banglish_paste)
                                    else -> stringResource(R.string.chip_bangla_to_banglish)
                                }
                                val isHighlighted = hasLiveConvert || hasClipConvert
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                if (isHighlighted) {
                                                    listOf(Color(0xFF0C2629), GlassCardSelected)
                                                } else {
                                                    listOf(GlassCardSurface, GlassCardHighlight)
                                                }
                                            )
                                        )
                                        .border(
                                            width = 1.25.dp,
                                            color = if (isHighlighted) NeonEmerald else NeonCyan,
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                        .clickable {
                                            onKeyFeedback(true)
                                            if (!resolvedBanglishUnlocked) {
                                                onPreloadRewardedAd()
                                                onClaimAndApply(
                                                    MonetizationKeys.BANGLISH_ITEM_ID,
                                                    SectionCategory.ROMANCE_BENGALI
                                                ) {
                                                    onSelectLanguageById(LanguageCatalog.BANGLISH_ID)
                                                }
                                                return@clickable
                                            }
                                            when {
                                                hasLiveConvert -> {
                                                    repeat(prediction.banglaConvertSource.length) {
                                                        onPlaygroundBackspace()
                                                    }
                                                    onPlaygroundCommit(prediction.banglaConvertPreview)
                                                }
                                                hasClipConvert -> {
                                                    onPlaygroundCommit("$clipBanglishPreview ")
                                                }
                                                else -> {
                                                    if (!voiceController.hasAudioPermission()) {
                                                        pendingVoiceLockRequested = false
                                                        showMicPermissionDialog = true
                                                    } else {
                                                        val locale = OnlineVoiceTypingController.localeForLanguageId(latestActiveLangId)
                                                        showVoiceBanner = true
                                                        voiceController.startListening(locale, lockedContinuous = false)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                        .testTag("studio_chip_bangla_to_banglish"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = chipLabel,
                                        fontFamily = NotoSansBengaliFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHighlighted) NeonEmerald else NeonCyan,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Smart clipboard & screenshot popup renders above as a floating legendary dual-side glowing pill (dismissed immediately on typing & never repeats)

                        if (prediction.suggestedEmojis.isNotEmpty()) {
                            itemsIndexed(
                                items = prediction.suggestedEmojis,
                                key = { idx, emoji -> "emoji_hint_${idx}_$emoji" }
                            ) { _, emoji ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFF0B1226))
                                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                        .clickable {
                                            onKeyFeedback(false)
                                            onPlaygroundCommit("$emoji ")
                                        }
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                        .testTag("studio_emoji_hint_$emoji"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (settings.smartSuggestionsEnabled) {
                            val allSuggestions = (prediction.suggestions.take(3) + prediction.extraSuggestions)
                                .distinct()
                                .take(8)
                            itemsIndexed(
                                items = allSuggestions,
                                key = { idx, suggestion -> "rank_${idx}_$suggestion" }
                            ) { rankIndex, suggestion ->
                                val isPrimary = rankIndex == 0
                                val isBengaliChip = LanguageDetector.containsBengali(suggestion) ||
                                    settings.activeLanguageId == "bn"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (isPrimary) Color(0xFF0B162E) else Color(0xFF111726)
                                        )
                                        .border(
                                            width = if (isPrimary) 1.3.dp else 1.dp,
                                            color = if (isPrimary) NeonCyan else Color(0xFF2A4166),
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable {
                                            onKeyFeedback(false)
                                            onPlaygroundApplySuggestion(suggestion, prediction.currentTokenLength)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                        .testTag("studio_suggestion_$suggestion"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = suggestion,
                                        fontFamily = if (isBengaliChip) {
                                            NotoSansBengaliFamily
                                        } else {
                                            FontFamily.Default
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isPrimary && !isBengaliChip) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isPrimary) Color(0xFFF8FAFC) else Color(0xFFD5E3F7),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showAllClearPopup && playgroundText.isNotEmpty()
                        ) {
                            LegendaryElevatedAllClearButton(
                                onAllClear = {
                                    latestFeedback(true)
                                    showAllClearPopup = false
                                    latestClearPlayground()
                                },
                                modifier = Modifier.testTag("studio_floating_all_clear")
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeOverlay,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.985f, animationSpec = tween(180)))
                            .togetherWith(fadeOut(tween(130)))
                    },
                    label = "studio_overlay_transition"
                ) { overlayMode ->
                when (overlayMode) {
                    StudioOverlayMode.CLIPBOARD -> {
                        StudioClipboardPanel(
                            clips = clipboardClips,
                            height = deckHeightDp,
                            onSelectClip = { clip ->
                                onKeyFeedback(false)
                                val outClip = if (settings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
                                    BengaliTransliterator.containsBengaliScript(clip)
                                ) {
                                    BengaliTransliterator.transliterate(clip, capitalizeSentences = true)
                                } else {
                                    clip
                                }
                                onPlaygroundCommit(outClip)
                                activeOverlay = StudioOverlayMode.NONE
                            },
                            onRemoveClip = onRemoveClipboardItem,
                            onClearAll = {
                                onKeyFeedback(true)
                                onClearClipboard()
                            },
                            onClose = {
                                onKeyFeedback(true)
                                activeOverlay = StudioOverlayMode.NONE
                            }
                        )
                    }

                    StudioOverlayMode.AI_HUB -> {
                        StudioAiHubPanel(
                            height = aiHubHeightDp,
                            activeLanguageId = settings.activeLanguageId,
                            onInsertText = { text ->
                                onKeyFeedback(false)
                                onPlaygroundCommit("$text ")
                            },
                            onClose = {
                                onKeyFeedback(true)
                                activeOverlay = StudioOverlayMode.NONE
                            }
                        )
                    }

                    StudioOverlayMode.EMOJI -> {
                        ModernEmojiLibraryPanel(
                            emojiUsageState = emojiUsageState,
                            selectedSkinTone = settings.emojiSkinTone,
                            showRecents = settings.showEmojiRecents,
                            showFrequent = settings.showEmojiFrequent,
                            panelHeight = deckHeightDp,
                            activeLanguageId = settings.activeLanguageId,
                            onEmojiSelect = { emoji ->
                                emojiBackspaceTapDetector.onNonBackspaceKey()
                                showAllClearPopup = false
                                onRecordEmojiUsage(emoji)
                                onPlaygroundCommit(emoji)
                            },
                            onSelectSkinTone = onSelectEmojiSkinTone,
                            onBackToText = {
                                emojiBackspaceTapDetector.reset()
                                activeOverlay = StudioOverlayMode.NONE
                            },
                            onBackspace = {
                                onDeleteKeyFeedback()
                                val isDoubleTap = emojiBackspaceTapDetector.onBackspaceDown(android.os.SystemClock.uptimeMillis())
                                onPlaygroundBackspace()
                                if (isDoubleTap && playgroundText.isNotEmpty()) {
                                    showAllClearPopup = true
                                }
                            },
                            onFeedback = onKeyFeedback
                        )
                    }

                    StudioOverlayMode.SETTINGS -> {
                        KeyboardSettingsPanel(
                            settings = settings,
                            imeStatus = imeStatus,
                            languagePacks = languagePacks,
                            emojiUsageState = emojiUsageState,
                            clipboardCount = clipboardClips.size,
                            panelHeight = deckHeightDp,
                            onClose = { activeOverlay = StudioOverlayMode.NONE },
                            onFeedback = onKeyFeedback,
                            onShowKeyBordersChange = onShowKeyBordersChange,
                            onChassisAuraChange = onChassisAuraChange,
                            onSelectEffect = onSelectEffect,
                            onOpenThemeCustomizer = onOpenThemeCustomizer,
                            onSelectSwitchSound = onSelectSwitchSound,
                            onSoundVolumeChange = onSoundVolumeChange,
                            onAuditionSoundVolume = onAuditionSoundVolume,
                            onMuteSoundOnDeleteChange = onMuteSoundOnDeleteChange,
                            onHapticEnabledChange = onHapticEnabledChange,
                            onHapticStrengthChange = onHapticStrengthChange,
                            onAutoCapitalizeChange = onAutoCapitalizeChange,
                            onDoubleSpacePeriodChange = onDoubleSpacePeriodChange,
                            onSmartSuggestionsChange = onSmartSuggestionsChange,
                            onPersonalLearningChange = onPersonalLearningChange,
                            onClearLearnedWords = onClearLearnedWords,
                            onShowNumberRowChange = onShowNumberRowChange,
                            onHeightPresetChange = onHeightPresetChange,
                            onSelectLanguageById = onSelectLanguageById,
                            onOpenLanguagesTab = onOpenLanguagesTab,
                            onSelectEmojiSkinTone = onSelectEmojiSkinTone,
                            onShowEmojiRecentsChange = onShowEmojiRecentsChange,
                            onShowEmojiFrequentChange = onShowEmojiFrequentChange,
                            onClearEmojiHistory = onClearEmojiUsageHistory,
                            onVoiceAutoPunctuationChange = onVoiceAutoPunctuationChange,
                            onVoiceContinuousLockChange = onVoiceContinuousLockChange,
                            onClearClipboard = onClearClipboard,
                            onOpenImeSettings = onOpenImeSettings,
                            onShowImePicker = onShowImePicker,
                            onResetDefaults = onResetDefaults
                        )
                    }

                    StudioOverlayMode.STICKER_SELECTOR -> {
                        StudioStickerSelectorPanel(
                            phrase = pendingStickerPhrase,
                            openedFromToolbar = stickerOpenedFromToolbar,
                            isVipStickersUnlocked = licenseState.isRgbStickerUnlocked,
                            height = deckHeightDp,
                            onOpenUnlockScreen = onShowVipRequiredPrompt,
                            onSelectPremiumSticker = { item ->
                                onKeyFeedback(false)
                                PremiumStickerPrefs.recordRecent(context, item.id)
                                coroutineScope.launch {
                                    val artifact = withContext(Dispatchers.IO) {
                                        RgbStickerGenerator.generatePremiumAssetSticker(
                                            context = context,
                                            item = item
                                        )
                                    }
                                    activeOverlay = StudioOverlayMode.NONE
                                    if (artifact != null) {
                                        previewSticker = artifact
                                    }
                                }
                            },
                            onSelectCustomSticker = { entry ->
                                onKeyFeedback(false)
                                coroutineScope.launch {
                                    val artifact = withContext(Dispatchers.IO) {
                                        RgbStickerGenerator.generateCustomImageSticker(
                                            context = context,
                                            entry = entry
                                        )
                                    }
                                    activeOverlay = StudioOverlayMode.NONE
                                    if (artifact != null) {
                                        previewSticker = artifact
                                    }
                                }
                            },
                            onSelectTextSticker = { chosenPhrase, style ->
                                onKeyFeedback(false)
                                coroutineScope.launch {
                                    val artifact = withContext(Dispatchers.Default) {
                                        RgbStickerGenerator.generateSticker(
                                            context = context,
                                            rawPhrase = chosenPhrase,
                                            style = style
                                        )
                                    }
                                    activeOverlay = StudioOverlayMode.NONE
                                    if (artifact != null) {
                                        previewSticker = artifact
                                    }
                                }
                            },
                            onClose = {
                                onKeyFeedback(true)
                                activeOverlay = StudioOverlayMode.NONE
                            }
                        )
                    }

                    StudioOverlayMode.NONE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(deckHeightDp)
                                .clipToBounds()
                        ) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onGloballyPositioned { coords ->
                                        featureTourCoordinates?.register(FeatureTourTarget.TOUCH_SPARK_DECK, coords.boundsInRoot())
                                    }
                                    .testTag("native_rgb_keyboard_preview"),
                                factory = { ctx ->
                                    NativeRgbKeyboardView(ctx).apply {
                                        playgroundNativeKeyboardView = this
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        allowTopOverflow = false
                                        onKeyAction = { key ->
                                            when (key) {
                                                "DEL" -> latestBackspace()
                                                "ENTER" -> latestEnter()
                                                " " -> latestSpace()
                                                else -> latestCommit(StylishFontEngine.transformKeyOutput(key, latestFontId))
                                            }
                                        }
                                        this.onDeleteWordAction = { latestDeleteWord() }
                                        this.onBackspaceQuickDoubleTap = {
                                            if (latestPlaygroundText.isNotEmpty()) {
                                                showAllClearPopup = true
                                            }
                                        }
                                        this.onNonBackspaceKeyDown = { showAllClearPopup = false }
                                        this.onCursorMove = { steps ->
                                            showAllClearPopup = false
                                            latestCursorMove(steps)
                                        }
                                        this.onSpaceCursorSessionChanged = { active, touchX, viewWidthPx, density ->
                                            showAllClearPopup = false
                                            if (active) {
                                                val (rawText, startCursor) = latestBeginCursorSession()
                                                val clean = rawText.replace('\n', ' ').replace('\r', ' ')
                                                val measured = studioTextMeasurer.measure(
                                                    text = AnnotatedString(clean),
                                                    style = TextStyle(
                                                        fontSize = (19f * 1.32f).sp,
                                                        fontWeight = FontWeight.Medium,
                                                        letterSpacing = (0.3f * 1.32f).sp
                                                    ),
                                                    softWrap = false,
                                                    maxLines = 1
                                                )
                                                val initial = studioCursorEngine.beginSession(
                                                    text = clean,
                                                    initialCursorOffset = startCursor,
                                                    anchorTouchX = touchX,
                                                    density = density,
                                                    layout = ComposeCursorTextLayout(clean, measured),
                                                    uptimeMs = android.os.SystemClock.uptimeMillis()
                                                )
                                                if (initial != latestPlaygroundCursorPos) {
                                                    latestCursorSet(initial)
                                                }
                                                isSpaceCursorDragging = true
                                                spaceCursorDragOffsetPx = 0f
                                            } else {
                                                if (studioCursorEngine.isActive) {
                                                    val finalCursor = studioCursorEngine.finishSession(
                                                        finalTouchX = touchX,
                                                        viewWidthPx = viewWidthPx,
                                                        uptimeMs = android.os.SystemClock.uptimeMillis()
                                                    )
                                                    if (finalCursor != latestPlaygroundCursorPos) {
                                                        latestCursorSet(finalCursor)
                                                    }
                                                }
                                                isSpaceCursorDragging = false
                                                spaceCursorDragOffsetPx = 0f
                                            }
                                        }
                                        this.onSpaceCursorDragPosition = { touchX, viewWidthPx, _, uptimeMs ->
                                            if (studioCursorEngine.isActive) {
                                                val next = studioCursorEngine.updateDrag(touchX, viewWidthPx, uptimeMs)
                                                if (next != latestPlaygroundCursorPos) {
                                                    latestCursorSet(next)
                                                }
                                            }
                                        }
                                        this.onSpaceCursorDragChanged = { dragging, offsetX ->
                                            if (!studioCursorEngine.isActive) {
                                                isSpaceCursorDragging = dragging
                                            }
                                            spaceCursorDragOffsetPx = offsetX
                                        }
                                        this.onKeyFeedback = { isMod -> latestFeedback(isMod) }
                                        this.onDeleteKeyFeedback = { latestDeleteFeedback() }
                                        this.onLanguageToggleRequested = { latestToggleLanguage() }
                                        this.onEmojiOpenRequested = { activeOverlay = StudioOverlayMode.EMOJI }
                                        this.onNumberPadChanged = { active -> isNumberPadOpen = active }
                                        // Enable live touch response effects in Touch FX mode and keep them off in Theme/RGB mode
                                        setVipVisualsEnabled(true)
                                        setTouchResponseBlocked(visualState.isTouchResponseBlocked)
                                        updateSettings(effectivePlaygroundSettings)
                                        setNumberPadMode(isNumberPadOpen)
                                        updatePhotoTheme(effectivePlaygroundPhoto)
                                    }
                                },
                                update = { view ->
                                    playgroundNativeKeyboardView = view
                                    view.setVipVisualsEnabled(true)
                                    view.setTouchResponseBlocked(visualState.isTouchResponseBlocked)
                                    view.updateSettings(effectivePlaygroundSettings)
                                    view.updatePhotoTheme(effectivePlaygroundPhoto)
                                }
                            )
                        }
                    }
                }
                }
                }

                // Floating Smart Clipboard & Screenshot Pill Popup (auto-hides on typing & never repeats dismissed keys)
                if (activeOverlay == StudioOverlayMode.NONE && !showVoiceBanner && !voiceState.isVisualizerActive) {
                    val smartPopupCandidate = remember(
                        hasFreshTextClip,
                        clipboardClips,
                        freshTextClipTimestampMs,
                        latestScreenshotClip,
                        dismissedSmartClipKeys
                    ) {
                        val freshCopy = if (hasFreshTextClip) clipboardClips.firstOrNull() else null
                        buildSmartClipPopupCandidate(
                            copiedText = freshCopy,
                            copiedAtMs = freshTextClipTimestampMs,
                            screenshotUri = latestScreenshotClip?.uri?.toString(),
                            screenshotAtMs = latestScreenshotClip?.timestampMs ?: 0L,
                            dismissedKeys = dismissedSmartClipKeys
                        )
                    }
                    FinalSmartClipboardAndScreenshotPopup(
                        candidate = smartPopupCandidate,
                        activeLanguageId = settings.activeLanguageId,
                        dismissedKeys = dismissedSmartClipKeys,
                        onDismissPopup = { dismissed ->
                            dismissedSmartClipKeys = dismissedSmartClipKeys + dismissed.key
                            if (dismissed.isScreenshot) {
                                onDismissScreenshotClip()
                            } else {
                                onDismissFreshTextClip()
                            }
                        },
                        onPasteText = { clipText ->
                            onKeyFeedback(false)
                            val isBanglish = settings.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
                                resolvedBanglishUnlocked
                            val outClip = if (isBanglish &&
                                BengaliTransliterator.containsBengaliScript(clipText)
                            ) {
                                BengaliTransliterator.transliterate(clipText, capitalizeSentences = true)
                            } else {
                                clipText
                            }
                            onMarkClipboardPasted(clipText)
                            onPlaygroundCommit(outClip)
                        },
                        onPasteScreenshot = { shotUriStr ->
                            onKeyFeedback(true)
                            onDismissScreenshotClip()
                            runCatching {
                                val shotUri = Uri.parse(shotUriStr)
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = latestScreenshotClip?.mimeType ?: "image/png"
                                    putExtra(android.content.Intent.EXTRA_STREAM, shotUri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    android.content.Intent.createChooser(shareIntent, "Share Screenshot")
                                )
                            }.onFailure {
                                Toast.makeText(context, "Screenshot ready in clipboard", Toast.LENGTH_SHORT).show()
                            }
                        },
                        typedTextLength = playgroundText.length,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 54.dp)
                            .zIndex(9f)
                    )
                }

                // Top Animated "Zoom View" Spacebar Cursor Loupe (slides in from right, pans text on #7AA2F7 cursor, exits left)
                val loupeVisible = isSpaceCursorDragging && activeOverlay == StudioOverlayMode.NONE
                SpacebarZoomLoupeCard(
                    text = playgroundText,
                    cursorIndex = playgroundCursorPos,
                    isLoupeVisible = loupeVisible,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 42.dp, start = 10.dp, end = 10.dp)
                        .widthIn(max = 360.dp)
                        .zIndex(12f)
                        .testTag("studio_cursor_zoom_loupe")
                )

                // Elevated Legendary "All Clear" Badge popup inside non-QWERTY overlays (e.g. Emoji Backspace double-tap)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showAllClearPopup && playgroundText.isNotEmpty() && activeOverlay != StudioOverlayMode.NONE,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = 50.dp,
                            end = 6.dp
                        )
                        .zIndex(8f)
                ) {
                    LegendaryElevatedAllClearButton(
                        onAllClear = {
                            latestFeedback(true)
                            showAllClearPopup = false
                            latestClearPlayground()
                        },
                        modifier = Modifier.testTag("studio_floating_all_clear_overlay")
                    )
                }
            }
        }
                    }

                    HomeTopSection.THEMES_RGB -> {
                        LaunchedEffect(homeRgbPagerState.currentPage) {
                            if (homeRgbPagerState.currentPage == 1 || homeRgbPagerState.currentPage == 2) {
                                onSelectTouchEffect(TouchTypingEffect.NONE)
                            }
                        }
                        HomeUnifiedRgbThemesTouchSection(
                            settings = settings,
                            customPhotoTheme = customPhotoTheme,
                            licenseState = licenseState,
                            isEffectiveVip = resolvedVip,
                            claimRefreshTick = claimRefreshTick,
                            onGetItemClaimState = onGetItemClaimState,
                            downloadedThemeIds = downloadedThemeIds,
                            downloadingThemeIds = downloadingThemeIds,
                            timeProvider = { homeTimeSec },
                            pagerState = homeRgbPagerState,
                            onSelectPage = { pageIdx ->
                                if (pageIdx == 1 || pageIdx == 2) {
                                    onSelectTouchEffect(TouchTypingEffect.NONE)
                                }
                                coroutineScope.launch { homeRgbPagerState.animateScrollToPage(pageIdx) }
                            },
                            onApplyDefaultBlack = onApplyDefaultBlack,
                            onApplyKeyboardTheme = { kbTheme ->
                                val key = MonetizationKeys.studioThemeKey(kbTheme.id)
                                val cs = onGetItemClaimState(key, SectionCategory.THEME, false)
                                if (cs.isUnlocked || resolvedVip) {
                                    onApplyKeyboardTheme(kbTheme)
                                } else {
                                    onClaimAndApply(key, SectionCategory.THEME) {
                                        onApplyKeyboardTheme(kbTheme)
                                    }
                                }
                            },
                            onSelectTouchEffect = { fx ->
                                if (fx == TouchTypingEffect.NONE) {
                                    onSelectTouchEffect(fx)
                                } else {
                                    val key = MonetizationKeys.touchEffectKey(fx)
                                    val cat = MonetizationKeys.touchEffectCategory(fx)
                                    val cs = onGetItemClaimState(key, cat, false)
                                    if (cs.isUnlocked || resolvedVip) {
                                        onSelectTouchEffect(fx)
                                    } else {
                                        onClaimAndApply(key, cat) {
                                            onSelectTouchEffect(fx)
                                        }
                                    }
                                }
                            },
                            onSelectEffect = { fx ->
                                val key = MonetizationKeys.rgbEffectKey(fx)
                                val cat = if (fx == RgbEffect.NORMAL_DEFAULT) {
                                    SectionCategory.CUSTOM_BACKGROUND
                                } else {
                                    SectionCategory.RGB_EFFECT
                                }
                                val cs = onGetItemClaimState(key, cat, false)
                                if (cs.isUnlocked || resolvedVip) {
                                    onSelectEffect(fx)
                                } else {
                                    onClaimAndApply(key, cat) {
                                        onSelectEffect(fx)
                                    }
                                }
                            },
                            onSelectPalette = onSelectPalette,
                            onQuickApplyCombo = { combo ->
                                val key = MonetizationKeys.comboThemeKey(combo.id)
                                val cat = if (combo.isCloudFree) {
                                    SectionCategory.CUSTOM_BACKGROUND
                                } else {
                                    SectionCategory.THEME
                                }
                                val cs = onGetItemClaimState(key, cat, false)
                                if (cs.isUnlocked || resolvedVip) {
                                    onApplyComboTheme(combo)
                                } else {
                                    onClaimAndApply(key, cat) {
                                        onApplyComboTheme(combo)
                                    }
                                }
                            },
                            onPickGalleryPhoto = {
                                homePhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onSelectHdPhoto = { preset ->
                                val key = MonetizationKeys.bannerPresetKey(preset.id)
                                val cat = MonetizationKeys.bannerPresetCategory(preset.id)
                                val cs = onGetItemClaimState(key, cat, false)
                                if (cs.isUnlocked || resolvedVip) {
                                    onApplyBannerPhotoPreservingTouch(preset.id)
                                } else {
                                    onClaimAndApply(key, cat) {
                                        onApplyBannerPhotoPreservingTouch(preset.id)
                                    }
                                }
                            },
                            onOpenFullStudio = { cat -> onOpenEffectsCategory(cat) }
                        )
                    }

                    HomeTopSection.STYLES -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PromoBannerCarousel(
                                banners = licenseState.adminConfig.banners,
                                onBannerClick = {
                                    if (!resolvedVip) {
                                        onShowVipRequiredPrompt()
                                    }
                                }
                            )

                            val homeBannersCount = com.example.data.BannerPresetCatalog.staticBannerPresets.size +
                                listOf(
                                    licenseState.adminConfig.banners.resolvedBanner1Image,
                                    licenseState.adminConfig.banners.resolvedBanner2Image
                                ).count { it.isNotBlank() }

                            LuxuryStudioCategoryGrid(
                                selectedCategory = null,
                                photosBadge = "Gallery + ${com.example.data.BannerPresetCatalog.staticBannerPresets.size} HD",
                                bannersBadge = "$homeBannersCount Featured",
                                animationsBadge = "${RgbEffect.ambientPhysicsEffects.size} Live RGB",
                                touchResponsesBadge = "${TouchTypingEffect.byCategory(TouchEffectCategory.ALL).size} AI FX",
                                themesBadge = "${KeyboardThemesCatalog.allThemes.size + ComboThemeCatalog.byCategory(ComboCategory.ALL, licenseState.adminConfig.cloudThemes).size} Themes",
                                onSelectCategory = onOpenEffectsCategory
                            )
                        }
                    }

                    HomeTopSection.SETUP -> {
                        HomeSetupAndGuideSection(
                            imeStatus = imeStatus,
                            onOpenImeSettings = onOpenImeSettings,
                            onShowImePicker = onShowImePicker,
                            onOpenIntroFeatureGuide = onOpenIntroFeatureGuide,
                            onStartInteractiveTour = onStartInteractiveTour,
                            isFeatureTourActive = isFeatureTourActive,
                            activeTourTarget = activeTourTarget,
                            featureTourCoordinates = featureTourCoordinates,
                            onTourTargetTapped = onTourTargetTapped
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    homeBackdropEditTarget?.let { editTarget ->
        BackdropBrightnessEditorDialog(
            target = editTarget,
            settings = settings,
            customPhotoTheme = customPhotoTheme,
            timeSec = homeTimeSec,
            onDismiss = { homeBackdropEditTarget = null },
            onApplyCroppedPhoto = { bmp, dimAlpha, showBorders ->
                onSaveCroppedPhotoBitmap(bmp, dimAlpha, showBorders)
                homeBackdropEditTarget = null
            },
            onApplyBannerPreset = { presetId, dimAlpha, showBorders ->
                CustomBackgroundManager.getInstance(context).selectPresetWithDim(presetId, dimAlpha)
                onShowKeyBordersChange(showBorders)
                onApplyBannerPhotoPreservingTouch(presetId)
                homeBackdropEditTarget = null
            },
            onApplyRemoteBanner = { imageSource, dimAlpha, showBorders ->
                coroutineScope.launch {
                    CustomBackgroundManager.getInstance(context).saveRemoteBannerImage(imageSource, dimAlpha)
                    onShowKeyBordersChange(showBorders)
                    homeBackdropEditTarget = null
                }
            }
        )
    }
}

@Composable
private fun StudioStickerSelectorPanel(
    phrase: String,
    openedFromToolbar: Boolean,
    isVipStickersUnlocked: Boolean,
    height: androidx.compose.ui.unit.Dp,
    onOpenUnlockScreen: () -> Unit,
    onSelectPremiumSticker: (PremiumStickerItem) -> Unit,
    onSelectCustomSticker: (RgbStickerGenerator.CustomStickerEntry) -> Unit,
    onSelectTextSticker: (String, RgbStickerStyle) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        PremiumStickerPrefs.ensureLoaded(context.applicationContext)
    }

    val customStickersVersion by RgbStickerGenerator.customStickersVersion.collectAsStateWithLifecycle()
    val favoriteIds by PremiumStickerPrefs.favoriteIds.collectAsStateWithLifecycle()
    val recentIds by PremiumStickerPrefs.recentIds.collectAsStateWithLifecycle()
    val myStickers = remember(customStickersVersion) {
        RgbStickerGenerator.listCustomStickers(context.applicationContext)
    }

    val isContextualChip = !openedFromToolbar && phrase.isNotBlank()
    var activeFilter by remember(openedFromToolbar, phrase) {
        mutableStateOf(if (isContextualChip) StickerGalleryFilter.RGB_TEXT else StickerGalleryFilter.ALL)
    }
    var searchQuery by remember { mutableStateOf("") }

    val addStickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri ->
        if (selectedUri != null) {
            scope.launch {
                val added = withContext(Dispatchers.IO) {
                    RgbStickerGenerator.importCustomStickerFromUri(context.applicationContext, selectedUri)
                }
                if (added != null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.sticker_added_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                    activeFilter = StickerGalleryFilter.ALL
                    searchQuery = ""
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.sticker_add_failed_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val launchGalleryStickerPicker: () -> Unit = {
        addStickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "sticker_style_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_pulse_alpha"
    )

    val filteredStickers = remember(searchQuery, activeFilter, favoriteIds, recentIds) {
        PremiumStickerCatalog.filterStickers(
            query = searchQuery,
            filter = activeFilter,
            favoriteIds = favoriteIds,
            recentIds = recentIds
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(GlassCardSurface)
            .border(1.dp, FlagshipGlassRimSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("studio_sticker_selector_panel"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Header row: Title + "+ Add Sticker" + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isContextualChip) {
                    "✨ \"$phrase\""
                } else {
                    stringResource(R.string.sticker_picker_title)
                },
                fontFamily = NotoSansBengaliFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = NeonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1D63FF), Color(0xFF00E5FF))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .clickable(onClick = launchGalleryStickerPicker)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("studio_sticker_add_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.sticker_add_btn),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(GlassCardInner)
                        .border(1.dp, GlassBorder, RoundedCornerShape(9.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                        .testTag("studio_sticker_selector_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⌨",
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                }
            }
        }

        if (!isContextualChip) {
            // Search bar (live filtering across all 50 stickers)
            if (activeFilter != StickerGalleryFilter.RGB_TEXT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0B1026))
                        .border(1.dp, Color(0xFF263569), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.sticker_search_hint),
                                fontSize = 10.5.sp,
                                color = Color(0xFF7D8BB0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(NeonCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_sticker_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A2246))
                                .clickable { searchQuery = "" }
                                .testTag("studio_sticker_search_clear"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            // Category Navigation Pills
            val filterTabs = remember(recentIds.size, favoriteIds.size) {
                listOf(
                    Triple(StickerGalleryFilter.ALL, "✨ All (${PremiumStickerCatalog.totalCount})", "all"),
                    Triple(StickerGalleryFilter.RECENT, "🕒 Recent${if (recentIds.isNotEmpty()) " (${recentIds.size})" else ""}", "recent"),
                    Triple(StickerGalleryFilter.FAVORITES, "❤️ Favorites${if (favoriteIds.isNotEmpty()) " (${favoriteIds.size})" else ""}", "favorites"),
                    Triple(StickerGalleryFilter.FUNNY_HAPPY, "😂 Funny & Happy", "funny_happy"),
                    Triple(StickerGalleryFilter.LOVE_ROMANTIC, "❤️ Love & Romantic", "love_romantic"),
                    Triple(StickerGalleryFilter.ANGRY_ATTITUDE, "😤 Angry & Attitude", "angry_attitude"),
                    Triple(StickerGalleryFilter.SAD_EMOTIONAL, "🥺 Sad & Emotional", "sad_emotional"),
                    Triple(StickerGalleryFilter.OMG_SURPRISE, "😱 OMG & Surprise", "omg_surprise"),
                    Triple(StickerGalleryFilter.FASHION_SPECIAL, "👑 Fashion & Special", "fashion_special"),
                    Triple(StickerGalleryFilter.SCHOOL_STUDY, "🎒 School & Study", "school_study"),
                    Triple(StickerGalleryFilter.DAILY_LIFE, "☕ Daily Life", "daily_life"),
                    Triple(StickerGalleryFilter.FRIENDSHIP_FUN, "🤝 Friendship & Fun", "friendship_fun"),
                    Triple(StickerGalleryFilter.RGB_TEXT, "🌈 RGB Text", "rgb_text")
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filterTabs, key = { it.third }) { (filter, label, tagSuffix) ->
                    val isSelected = activeFilter == filter
                    val isRgbText = filter == StickerGalleryFilter.RGB_TEXT
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                when {
                                    isSelected && isRgbText -> NeonVioletContainer
                                    isSelected -> Color(0xFF1A2966)
                                    else -> Color(0xFF0D1433)
                                }
                            )
                            .border(
                                width = if (isSelected) 1.3.dp else 1.dp,
                                color = when {
                                    isSelected && isRgbText -> NeonMagenta
                                    isSelected -> Color(0xFF00E5FF)
                                    else -> Color(0xFF263569)
                                },
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("studio_sticker_cat_$tagSuffix")
                    ) {
                        Text(
                            text = label,
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected && isRgbText -> LuxuryPinkStroke
                                isSelected -> Color.White
                                else -> Color(0xFFA7B7DC)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        val showRgbTextMode = isContextualChip || activeFilter == StickerGalleryFilter.RGB_TEXT
        AnimatedContent(
            targetState = showRgbTextMode,
            transitionSpec = {
                fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(140))
            },
            label = "sticker_panel_mode",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { rgbMode ->
            if (!rgbMode) {
                val showCustomInGrid = activeFilter == StickerGalleryFilter.ALL && searchQuery.isBlank() && myStickers.isNotEmpty()
                if (filteredStickers.isEmpty() && !showCustomInGrid) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> stringResource(R.string.sticker_empty_search)
                                activeFilter == StickerGalleryFilter.RECENT -> stringResource(R.string.sticker_empty_recent)
                                activeFilter == StickerGalleryFilter.FAVORITES -> stringResource(R.string.sticker_empty_favorites)
                                else -> stringResource(R.string.sticker_empty_search)
                            },
                            fontSize = 11.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        if (searchQuery.isNotBlank() || activeFilter != StickerGalleryFilter.ALL) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF1A2966))
                                    .border(1.dp, NeonCyan, RoundedCornerShape(999.dp))
                                    .clickable {
                                        searchQuery = ""
                                        activeFilter = StickerGalleryFilter.ALL
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Show All ${PremiumStickerCatalog.totalCount} Stickers",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showCustomInGrid) {
                            items(myStickers, key = { "custom_${it.id}" }) { entry ->
                                var customThumb by remember(entry.id, entry.createdAtMs) {
                                    mutableStateOf<android.graphics.Bitmap?>(null)
                                }
                                LaunchedEffect(entry.id, entry.createdAtMs) {
                                    customThumb = withContext(Dispatchers.IO) {
                                        RgbStickerGenerator.getCustomStickerThumbnail(context.applicationContext, entry)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .animateItem()
                                        .fillMaxWidth()
                                        .height(78.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(GlassCardInner)
                                        .border(1.dp, RoyalViolet.copy(alpha = 0.72f), RoundedCornerShape(13.dp))
                                        .clickable { onSelectCustomSticker(entry) }
                                        .padding(4.dp)
                                        .testTag("studio_my_sticker_${entry.id}")
                                ) {
                                    val bmp = customThumb
                                    if (bmp != null && !bmp.isRecycled) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = entry.id,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xD9060713))
                                            .border(0.9.dp, NeonMagenta.copy(alpha = 0.85f), CircleShape)
                                            .clickable {
                                                RgbStickerGenerator.deleteCustomSticker(context.applicationContext, entry)
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.sticker_deleted_toast),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            .testTag("studio_my_sticker_delete_${entry.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.cd_delete_sticker),
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredStickers, key = { it.id }) { item ->
                            val isFav = item.id in favoriteIds
                            Premium3DStickerTile(
                                item = item,
                                isFavorite = isFav,
                                onSelect = { onSelectPremiumSticker(item) },
                                onToggleFavorite = {
                                    val nowFav = PremiumStickerPrefs.toggleFavorite(context, item.id)
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            if (nowFav) R.string.sticker_favorite_added else R.string.sticker_favorite_removed
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            } else {
                // RGB Neon Text Sticker Styles
                val activePhrase = phrase.trim()
                val targetPhrase = activePhrase.ifBlank { SocialStickerCatalog.defaultQuickPhrase }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (activePhrase.isBlank()) {
                        item(key = "custom_hint_banner") {
                            Text(
                                text = stringResource(R.string.sticker_custom_mascot_hint),
                                fontFamily = NotoSansBengaliFamily,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassCardInner)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Default Box-Free Transparent RGB Text Sticker
                    item(key = "transparent_text_only_default") {
                        val style = RgbStickerStyle.TEXT_ONLY_TRANSPARENT
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GlassCardSelected, NeonVioletContainer)
                                    )
                                )
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            NeonCyan.copy(alpha = pulseAlpha),
                                            RoyalGold.copy(alpha = pulseAlpha),
                                            NeonMagenta.copy(alpha = pulseAlpha)
                                        )
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectTextSticker(targetPhrase, style) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("studio_sticker_style_${style.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${style.badgeIcon} ${style.displayName}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LuxuryCyanStroke,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (activePhrase.isNotBlank()) "\"$activePhrase\" • No Box" else style.subtitle,
                                    fontFamily = NotoSansBengaliFamily,
                                    fontSize = 10.5.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(NeonCyan, RoyalGold)))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SEND",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = OnNeonCyan
                                )
                            }
                        }
                    }

                    // Optional 6 Framed Neon Box Styles
                    val framedStyles = RgbStickerStyle.entries.filter { !it.isTransparentTextOnly }
                    items(framedStyles.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            pair.forEachIndexed { idx, style ->
                                val unlocked = isVipStickersUnlocked
                                val primaryColor = Color(style.accentPrimary)
                                val secondaryColor = Color(style.accentSecondary)
                                val borderAlpha = if (idx % 2 == 0) pulseAlpha else (1.72f - pulseAlpha).coerceIn(0.72f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(style.cardBgColors.first()),
                                                    Color(style.cardBgColors.last())
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.4.dp,
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    primaryColor.copy(alpha = borderAlpha),
                                                    secondaryColor.copy(alpha = borderAlpha)
                                                )
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (!unlocked) onOpenUnlockScreen() else onSelectTextSticker(targetPhrase, style)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("studio_sticker_style_${style.id}"),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${if (unlocked) "" else "🔒 "}${style.badgeIcon} ${style.displayName}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (unlocked) primaryColor else RoyalGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = style.subtitle,
                                        fontSize = 10.sp,
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GboardToolbarIcon(
    iconRes: Int,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    activeColor: Color = NeonCyan,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) GlassCardHighlight else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = if (active) activeColor else TextSecondary,
            modifier = Modifier.size(21.dp)
        )
    }
}


@Composable
private fun StudioClipboardPanel(
    clips: List<String>,
    height: androidx.compose.ui.unit.Dp,
    onSelectClip: (String) -> Unit,
    onRemoveClip: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(GlassCardSurface)
            .border(1.dp, FlagshipGlassRimSubtle, RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.clipboard_title),
                style = MaterialTheme.typography.titleSmall,
                color = LuxuryCyanStroke
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (clips.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.clipboard_clear_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonError,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassCardInner)
                            .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("studio_clipboard_clear")
                    )
                }
                Text(
                    text = "⌨",
                    fontSize = 14.sp,
                    color = TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GlassCardInner)
                        .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("studio_clipboard_close")
                )
            }
        }

        if (clips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.clipboard_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(clips, key = { it }) { snippet ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassCardInner)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelectClip(snippet) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRemoveClip(snippet) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.clipboard_clear_all),
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    imeStatus: ImeStatus,
    licenseState: LicenseUiState,
    isEffectiveVip: Boolean = false,
    onOpenUnlockScreen: () -> Unit
) {
    val isDeviceBlocked = licenseState.isDeviceBlocked
    val isTrueLifetimeDisplay = isEffectiveVip || licenseState.isTrueLifetimeDisplay
    val isAdminGrantedVip = !isDeviceBlocked && !isTrueLifetimeDisplay &&
        (licenseState.isAdminGrantedVip || licenseState.deviceOverrides.hasFullAdminFreeAccess)
    val isTimedVip = !isDeviceBlocked && !isTrueLifetimeDisplay && !isAdminGrantedVip &&
        (licenseState.isMonthlyActive || licenseState.isWeeklyActive)
    val isPaidOrAdminOrGlobalVip = isTrueLifetimeDisplay || isAdminGrantedVip || isTimedVip
    val isExpiredFreeMode = isDeviceBlocked || (!isPaidOrAdminOrGlobalVip && licenseState.isTrialExpired)

    val compactVipBadgeText = when {
        isDeviceBlocked -> "Blocked"
        isTrueLifetimeDisplay || isAdminGrantedVip -> "Ad-Free ✓"
        else -> "Special Key"
    }
    val badgeTag = when {
        isTrueLifetimeDisplay || isAdminGrantedVip -> "badge_lifetime_unlocked"
        isExpiredFreeMode -> "badge_free_standard_mode"
        else -> "badge_free_trial_timer"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Standalone Deep Neon Header Card ("Rakib official" + Verified Badge + "Developer" + VIP Badge)
        RakibHomeHeaderNeonCard(
            brandTitle = stringResource(R.string.studio_title),
            subtitleText = if (isDeviceBlocked) "🔒 ACCESS RESTRICTED BY ADMIN" else "Developer",
            badgeText = compactVipBadgeText,
            badgeEnabled = !isPaidOrAdminOrGlobalVip && !isDeviceBlocked,
            onHeaderClick = {
                if (!isPaidOrAdminOrGlobalVip && !isDeviceBlocked) {
                    onOpenUnlockScreen()
                }
            },
            onBadgeClick = onOpenUnlockScreen,
            brandTestTag = "hero_brand_pill",
            badgeTestTag = badgeTag
        )
    }
}

@Composable
private fun HomeTopSelectorBar(
    selectedSection: HomeTopSection,
    imeReady: Boolean,
    featureTourCoordinates: FeatureTourCoordinates?,
    onTourTargetTapped: (FeatureTourTarget) -> Unit,
    onSelectSection: (HomeTopSection) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeTopSelectorTile(
                section = HomeTopSection.KEYBOARD,
                icon = Icons.Filled.Keyboard,
                accentColor = TrueReferencePalette.TileIconKeyboardCyan,
                selected = selectedSection == HomeTopSection.KEYBOARD,
                onClick = {
                    onTourTargetTapped(FeatureTourTarget.HOME_KEYBOARD_TAB)
                    onSelectSection(HomeTopSection.KEYBOARD)
                },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        featureTourCoordinates?.register(FeatureTourTarget.HOME_KEYBOARD_TAB, coords.boundsInRoot())
                    }
            )
            HomeTopSelectorTile(
                section = HomeTopSection.THEMES_RGB,
                icon = Icons.Filled.AutoAwesome,
                accentColor = TrueReferencePalette.TileIconThemesPink,
                selected = selectedSection == HomeTopSection.THEMES_RGB,
                onClick = { onSelectSection(HomeTopSection.THEMES_RGB) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeTopSelectorTile(
                section = HomeTopSection.STYLES,
                icon = Icons.Filled.Collections,
                accentColor = TrueReferencePalette.TileIconPhotosAmber,
                selected = selectedSection == HomeTopSection.STYLES,
                onClick = {
                    onTourTargetTapped(FeatureTourTarget.HOME_PHOTOS_THEMES)
                    onSelectSection(HomeTopSection.STYLES)
                },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        featureTourCoordinates?.register(FeatureTourTarget.HOME_PHOTOS_THEMES, coords.boundsInRoot())
                    }
            )
            HomeTopSelectorTile(
                section = HomeTopSection.SETUP,
                icon = if (imeReady) Icons.Filled.CheckCircle else Icons.Filled.Settings,
                accentColor = TrueReferencePalette.TileIconSetupBlue,
                selected = selectedSection == HomeTopSection.SETUP,
                onClick = {
                    onTourTargetTapped(FeatureTourTarget.HOME_SETUP_TAB)
                    onSelectSection(HomeTopSection.SETUP)
                },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        featureTourCoordinates?.register(FeatureTourTarget.HOME_SETUP_TAB, coords.boundsInRoot())
                    }
            )
        }
    }
}

@Composable
private fun HomeTopSelectorTile(
    section: HomeTopSection,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DeepNeonFeatureCard(
        title = section.title,
        subtitle = section.subtitle,
        icon = icon,
        iconTint = accentColor,
        useGradientTitle = selected,
        selected = selected,
        onClick = onClick,
        modifier = modifier.testTag(section.testTag)
    )
}

@Composable
private fun HomeUnifiedRgbThemesTouchSection(
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    licenseState: LicenseUiState,
    isEffectiveVip: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    downloadedThemeIds: Set<String>,
    downloadingThemeIds: Set<String>,
    timeProvider: () -> Float,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onSelectPage: (Int) -> Unit,
    onApplyDefaultBlack: () -> Unit,
    onApplyKeyboardTheme: (KeyboardThemeItem) -> Unit,
    onSelectTouchEffect: (TouchTypingEffect) -> Unit,
    onSelectEffect: (RgbEffect) -> Unit,
    onSelectPalette: (RgbPalette) -> Unit,
    onQuickApplyCombo: (ComboThemePreset) -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onSelectHdPhoto: (BannerThemePreset) -> Unit,
    onOpenFullStudio: (StudioEffectsCategory) -> Unit
) {
    val touchEffects = remember { TouchTypingEffect.byCategory(TouchEffectCategory.ALL).take(16) }
    val featuredStudioThemes = remember { KeyboardThemesCatalog.allThemes.take(15) }
    val featuredCombos = remember(licenseState.adminConfig.cloudThemes) {
        ComboThemeCatalog.byCategory(ComboCategory.ALL, licenseState.adminConfig.cloudThemes).take(12)
    }
    val featuredPhotos = remember { BannerPresetCatalog.staticBannerPresets.take(12) }
    val activeKbTheme = customPhotoTheme.resolvedKeyboardTheme
    val isClassicBlack = !customPhotoTheme.hasPhoto && settings.effect == RgbEffect.NORMAL_DEFAULT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Look Summary + Classic Black Reset + Full Studio Jump
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .luminousGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    borderBrush = FlagshipGlassRimSubtle,
                    borderWidth = 1.dp,
                    glowColor = NeonCyan,
                    glowElevation = 7.dp
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        activeKbTheme != null -> "${activeKbTheme.name} • ${activeKbTheme.category}"
                        isClassicBlack -> "Classic Black • ${settings.touchEffect.shortLabel}"
                        else -> "${settings.effect.shortLabel} • ${settings.touchEffect.shortLabel}"
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Swipe or tap tabs below to customize live",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoyalIndigoActionButton(
                    onClick = onApplyDefaultBlack,
                    emphasized = isClassicBlack,
                    shape = RoundedCornerShape(10.dp),
                    horizontalPadding = 10.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("home_btn_classic_black")
                ) {
                    Text(
                        text = "Classic Black",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isClassicBlack) PillIceBlueText else ActionTextSoftWhite
                    )
                }
                RoyalIndigoActionButton(
                    onClick = {
                        val targetCat = when (pagerState.currentPage) {
                            1 -> StudioEffectsCategory.THEMES
                            2 -> StudioEffectsCategory.ANIMATIONS
                            3 -> StudioEffectsCategory.PHOTOS
                            else -> StudioEffectsCategory.TOUCH_RESPONSES
                        }
                        onOpenFullStudio(targetCat)
                    },
                    emphasized = true,
                    shape = RoundedCornerShape(10.dp),
                    horizontalPadding = 10.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("home_btn_open_full_studio")
                ) {
                    Text(
                        text = "All →",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PillIceBlueText
                    )
                }
            }
        }

        // Unified 4-Way Bar: Touch FX | Themes | RGB Design | Photos
        val tabTitles = listOf("Touch FX", "Themes", "RGB Design", "Photos")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GlassCardInner)
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabTitles.forEachIndexed { idx, label ->
                val selected = pagerState.currentPage == idx
                val tabAccent = when (idx) {
                    1 -> RoyalGold
                    2 -> NeonMagenta
                    3 -> LuxuryCyanStroke
                    else -> NeonCyan
                }
                val tabBrush = when (idx) {
                    1 -> FlagshipGoldAmberBrush
                    2 -> FlagshipVioletPinkBrush
                    else -> FlagshipCyanIndigoBrush
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) GlassCardSelected else Color.Transparent)
                        .border(
                            width = if (selected) 1.1.dp else 0.dp,
                            brush = if (selected) tabBrush else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectPage(idx) }
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("home_unified_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) tabAccent else TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Swipeable HorizontalPager for Touch FX / Themes / RGB Design / Photos
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            val shouldRender = page == pagerState.currentPage || pagerState.isScrollInProgress
            if (!shouldRender) {
                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
            } else {
                when (page) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            touchEffects.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { fx ->
                                        val selected = settings.touchEffect == fx
                                        val claimState = remember(claimRefreshTick, selected, isEffectiveVip, fx) {
                                            if (fx == TouchTypingEffect.NONE) {
                                                defaultItemClaimState(SectionCategory.CUSTOM_BACKGROUND, selected, isVip = isEffectiveVip)
                                            } else {
                                                onGetItemClaimState(
                                                    MonetizationKeys.touchEffectKey(fx),
                                                    MonetizationKeys.touchEffectCategory(fx),
                                                    selected
                                                )
                                            }
                                        }
                                        AdClaimableItemCard(
                                            title = fx.shortLabel,
                                            subtitle = fx.badge,
                                            claimState = claimState,
                                            onWatchAdOrApply = { onSelectTouchEffect(fx) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("touch_effect_card_${fx.id}"),
                                            previewSlot = {
                                                MiniKeyboardEffectPreview(
                                                    touchEffect = fx,
                                                    palette = settings.palette,
                                                    glowIntensity = settings.glowIntensity,
                                                    timeProvider = timeProvider,
                                                    showKeyBorders = settings.showKeyBorders,
                                                    bannerPresetId = BannerPresetCatalog.defaultBannerForTouchEffect(fx),
                                                    dimAlpha = CustomBackgroundManager.DEFAULT_DIM_ALPHA,
                                                    showTopStrip = false,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(54.dp)
                                                )
                                            }
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Premium Themes (${KeyboardThemesCatalog.allThemes.size})",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalGold
                                )
                                Text(
                                    text = "See all ${KeyboardThemesCatalog.allThemes.size} →",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenFullStudio(StudioEffectsCategory.THEMES) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("home_btn_see_all_premium_themes")
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(featuredStudioThemes, key = { "home_kb_theme_${it.id}" }) { kbTheme ->
                                    val isActive = customPhotoTheme.keyboardThemeId == kbTheme.id
                                    Column(
                                        modifier = Modifier
                                            .width(176.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF121826))
                                            .border(
                                                if (isActive) 1.5.dp else 1.dp,
                                                if (isActive) NeonCyan else Color(0x26FFFFFF),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onApplyKeyboardTheme(kbTheme) }
                                            .padding(8.dp)
                                            .testTag("home_kb_theme_${kbTheme.id}"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MiniKeyboardEffectPreview(
                                            keyboardTheme = kbTheme,
                                            showKeyBorders = settings.showKeyBorders,
                                            timeProvider = timeProvider,
                                            showTopStrip = false,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = kbTheme.name,
                                                    color = Color(0xFFF8FAFC),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = kbTheme.category,
                                                    color = TextSecondary,
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isActive) {
                                                Text(
                                                    text = "Active",
                                                    color = NeonCyan,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            KeyboardThemesCatalog.allThemes.drop(15).take(8).chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { kbTheme ->
                                        val isActive = customPhotoTheme.keyboardThemeId == kbTheme.id
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF121826))
                                                .border(
                                                    if (isActive) 1.5.dp else 1.dp,
                                                    if (isActive) NeonCyan else Color(0x26FFFFFF),
                                                    RoundedCornerShape(14.dp)
                                                )
                                                .clickable { onApplyKeyboardTheme(kbTheme) }
                                                .padding(8.dp)
                                                .testTag("home_kb_theme_grid_${kbTheme.id}"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MiniKeyboardEffectPreview(
                                                keyboardTheme = kbTheme,
                                                showKeyBorders = settings.showKeyBorders,
                                                timeProvider = timeProvider,
                                                showTopStrip = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                            )
                                            Text(
                                                text = kbTheme.name,
                                                color = Color(0xFFF8FAFC),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isActive) "Active" else kbTheme.category,
                                                color = if (isActive) NeonCyan else TextSecondary,
                                                fontSize = 9.5.sp,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(RgbPalette.entries) { palette ->
                                    val selected = settings.palette == palette
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) GlassCardSelected else GlassCardInner)
                                            .border(
                                                width = if (selected) 1.4.dp else 1.dp,
                                                brush = if (selected) FlagshipCyanMagentaBrush else FlagshipGlassRimSubtle,
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .clickable { onSelectPalette(palette) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(palette.colors))
                                        )
                                        Text(
                                            text = palette.displayName,
                                            fontFamily = SpaceGroteskFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) NeonCyan else TextPrimary
                                        )
                                    }
                                }
                            }

                            RgbEffect.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { effect ->
                                        val selected = settings.effect == effect
                                        val claimState = remember(claimRefreshTick, selected, isEffectiveVip, effect) {
                                            val cat = if (effect == RgbEffect.NORMAL_DEFAULT) {
                                                SectionCategory.CUSTOM_BACKGROUND
                                            } else {
                                                SectionCategory.RGB_EFFECT
                                            }
                                            onGetItemClaimState(
                                                MonetizationKeys.rgbEffectKey(effect),
                                                cat,
                                                selected
                                            )
                                        }
                                        AdClaimableItemCard(
                                            title = effect.shortLabel,
                                            subtitle = if (effect == RgbEffect.NORMAL_DEFAULT) "Classic Free" else "Ambient RGB",
                                            claimState = claimState,
                                            onWatchAdOrApply = { onSelectEffect(effect) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("quick_effect_${effect.name.lowercase()}"),
                                            previewSlot = {
                                                MiniKeyboardEffectPreview(
                                                    effect = effect,
                                                    palette = settings.palette,
                                                    keycapStyle = settings.keycapStyle,
                                                    glowIntensity = settings.glowIntensity,
                                                    animationSpeed = settings.animationSpeed,
                                                    timeProvider = timeProvider,
                                                    showKeyBorders = settings.showKeyBorders,
                                                    forceDefaultBlack = effect == RgbEffect.NORMAL_DEFAULT,
                                                    showTopStrip = false,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(54.dp)
                                                )
                                            }
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .luminousGlassCard(
                                            shape = RoundedCornerShape(16.dp),
                                            borderBrush = if (customPhotoTheme.hasCustomGalleryPhoto) FlagshipCyanMagentaBrush else FlagshipGlassRimSubtle,
                                            borderWidth = if (customPhotoTheme.hasCustomGalleryPhoto) 1.5.dp else 1.dp,
                                            glowColor = NeonCyan,
                                            glowElevation = 7.dp,
                                            surfaceColor = if (customPhotoTheme.hasCustomGalleryPhoto) GlassCardSelected else GlassCardSurface
                                        )
                                        .clickable(onClick = onPickGalleryPhoto)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("home_btn_pick_gallery_photo"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NeonCyanContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddPhotoAlternate,
                                            contentDescription = "Pick Gallery Photo",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (customPhotoTheme.hasCustomGalleryPhoto) "Change Photo" else "Pick Gallery Photo",
                                            fontFamily = SpaceGroteskFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "FREE • Works with Touch FX",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PillIceBlueText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            featuredPhotos.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        val selected = customPhotoTheme.presetId == preset.id
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF121826))
                                                .border(
                                                    if (selected) 1.5.dp else 1.dp,
                                                    if (selected) NeonCyan else Color(0x26FFFFFF),
                                                    RoundedCornerShape(14.dp)
                                                )
                                                .clickable { onSelectHdPhoto(preset) }
                                                .padding(8.dp)
                                                .testTag("home_photo_${preset.id}"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MiniKeyboardEffectPreview(
                                                bannerPresetId = preset.id,
                                                gradientColors = preset.previewColors,
                                                showKeyBorders = settings.showKeyBorders,
                                                showTopStrip = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                            )
                                            Text(
                                                text = preset.title,
                                                color = Color(0xFFF8FAFC),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (selected) "Active" else "HD Backdrop",
                                                color = if (selected) NeonCyan else TextSecondary,
                                                fontSize = 9.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeSetupAndGuideSection(
    imeStatus: ImeStatus,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onOpenIntroFeatureGuide: () -> Unit = {},
    onStartInteractiveTour: () -> Unit = {},
    isFeatureTourActive: Boolean = false,
    activeTourTarget: FeatureTourTarget? = null,
    featureTourCoordinates: FeatureTourCoordinates? = null,
    onTourTargetTapped: (FeatureTourTarget) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val enableCardRequester = remember { BringIntoViewRequester() }
    val selectCardRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFeatureTourActive, activeTourTarget) {
        if (!isFeatureTourActive) return@LaunchedEffect
        when (activeTourTarget) {
            FeatureTourTarget.ENABLE_KEYBOARD -> {
                kotlinx.coroutines.delay(140L)
                runCatching { enableCardRequester.bringIntoView() }
            }
            FeatureTourTarget.SELECT_KEYBOARD -> {
                kotlinx.coroutines.delay(140L)
                runCatching { selectCardRequester.bringIntoView() }
            }
            else -> Unit
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MinimalistStepCard(
            title = strings.setupStep1Title,
            subtitle = if (imeStatus.isEnabled) strings.setupStep1Done else strings.setupStep1Subtitle,
            isComplete = imeStatus.isEnabled,
            completeBadgeText = strings.badgeEnabledShort,
            completeColor = PillIceBlueText,
            completeContainer = PillIceBlueBg,
            idleAccent = PillIceBlueText,
            icon = Icons.Filled.Settings,
            onClick = {
                onTourTargetTapped(FeatureTourTarget.ENABLE_KEYBOARD)
                onOpenImeSettings()
            },
            testTag = "btn_enable_ime",
            modifier = Modifier
                .bringIntoViewRequester(enableCardRequester)
                .onGloballyPositioned { coords ->
                    featureTourCoordinates?.register(FeatureTourTarget.ENABLE_KEYBOARD, coords.boundsInRoot())
                }
        )

        MinimalistStepCard(
            title = strings.setupStep2Title,
            subtitle = if (imeStatus.isSelected) strings.setupStep2Done else strings.setupStep2Subtitle,
            isComplete = imeStatus.isSelected,
            completeBadgeText = strings.badgeActiveShort,
            completeColor = PillIceBlueText,
            completeContainer = PillIceBlueBg,
            idleAccent = PillMutedGoldText,
            icon = Icons.Filled.SwapHoriz,
            onClick = {
                onTourTargetTapped(FeatureTourTarget.SELECT_KEYBOARD)
                onShowImePicker()
            },
            testTag = "btn_select_ime",
            modifier = Modifier
                .bringIntoViewRequester(selectCardRequester)
                .onGloballyPositioned { coords ->
                    featureTourCoordinates?.register(FeatureTourTarget.SELECT_KEYBOARD, coords.boundsInRoot())
                }
        )

        MinimalistStepCard(
            title = "Zara Keyboard Intro & Feature Guide",
            subtitle = "ওয়েলকাম স্ক্রিন, বাংলা ভয়েস সেটআপ ও সম্পূর্ণ গাইড আবার দেখুন",
            isComplete = false,
            completeBadgeText = "",
            completeColor = PillIceBlueText,
            completeContainer = PillIceBlueBg,
            idleAccent = PillIceBlueText,
            icon = Icons.Filled.AutoAwesome,
            onClick = onOpenIntroFeatureGuide,
            testTag = "btn_open_intro_feature_guide"
        )

        MinimalistStepCard(
            title = "Interactive Feature Tour",
            subtitle = "অ্যাপের প্রতিটি বাটন ও ন্যাভিগেশন লাইভ স্পটলাইট ট্যুরের মাধ্যমে দেখুন",
            isComplete = false,
            completeBadgeText = "",
            completeColor = PillIceBlueText,
            completeContainer = PillIceBlueBg,
            idleAccent = PillMutedGoldText,
            icon = Icons.Filled.PlayArrow,
            onClick = onStartInteractiveTour,
            testTag = "btn_start_interactive_tour"
        )
    }
}

@Composable
private fun MinimalistStepCard(
    title: String,
    subtitle: String,
    isComplete: Boolean,
    completeBadgeText: String,
    completeColor: Color,
    completeContainer: Color,
    idleAccent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = if (isComplete) completeContainer else RakibNeonThemeTokens.GlassCardTop
    val cardShape = RoundedCornerShape(18.dp)
    val isGoldStyle = !isComplete && (idleAccent == RoyalGold || idleAccent == PillMutedGoldText)
    val borderBrush = rememberNeonBorderBrush(
        isVipGold = isGoldStyle,
        minAlpha = 0.65f,
        maxAlpha = 1.0f,
        durationMillis = 2000
    )
    val glowTint = if (isComplete) completeColor else idleAccent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .glassPressScale(interactionSource)
            .luminousGlassCard(
                shape = cardShape,
                borderBrush = borderBrush,
                borderWidth = 1.5.dp,
                glowColor = glowTint,
                glowElevation = 12.dp,
                surfaceColor = bgColor
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = glowTint.copy(alpha = 0.45f),
                    spotColor = glowTint.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            glowTint.copy(alpha = 0.28f),
                            RakibNeonThemeTokens.GlassChipBg
                        )
                    )
                )
                .border(1.3.dp, borderBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isComplete) Icons.Filled.CheckCircle else icon,
                contentDescription = title,
                tint = glowTint,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 11.5.sp,
                color = TextSecondary,
                maxLines = 2
            )
        }

        if (isComplete) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(PillIceBlueBg)
                    .border(1.dp, PillIceBlueBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = completeBadgeText,
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = completeColor
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isGoldStyle) {
                            Brush.verticalGradient(
                                listOf(
                                    ExactReferenceNeonPalette.VipGlassTop,
                                    ExactReferenceNeonPalette.VipGlassBottom
                                )
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    ExactReferenceNeonPalette.ActionViolet,
                                    ExactReferenceNeonPalette.ActionBlue,
                                    ExactReferenceNeonPalette.ActionCyan
                                )
                            )
                        }
                    )
                    .border(
                        width = if (isGoldStyle) 1.4.dp else 1.dp,
                        brush = if (isGoldStyle) {
                            Brush.horizontalGradient(
                                listOf(
                                    ExactReferenceNeonPalette.MetallicGoldLight,
                                    ExactReferenceNeonPalette.MetallicGoldDark,
                                    ExactReferenceNeonPalette.MetallicGoldLight
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.45f)
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = title,
                    tint = if (isGoldStyle) ExactReferenceNeonPalette.ChampagneGoldText else ExactReferenceNeonPalette.PureWhiteText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EasyBanglaGuideDialog(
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
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            NeonGlassModalCard(
                title = stringResource(R.string.bn_guide_dialog_title),
                subtitle = "Quick tips & typing shortcuts",
                icon = Icons.Rounded.HelpOutline,
                onDismiss = onDismiss,
                isVipAccent = false,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GuideTipCard(
                        title = stringResource(R.string.bn_guide_tip_globe_title),
                        desc = stringResource(R.string.bn_guide_tip_globe_desc)
                    )
                    GuideTipCard(
                        title = stringResource(R.string.bn_guide_tip_mic_title),
                        desc = stringResource(R.string.bn_guide_tip_mic_desc)
                    )
                    GuideTipCard(
                        title = stringResource(R.string.bn_guide_tip_caps_title),
                        desc = stringResource(R.string.bn_guide_tip_caps_desc)
                    )
                    GuideTipCard(
                        title = stringResource(R.string.bn_guide_tip_theme_title),
                        desc = stringResource(R.string.bn_guide_tip_theme_desc)
                    )
                }
                NeonGlassActionButton(
                    text = stringResource(R.string.bn_guide_close),
                    isPrimary = true,
                    isVipAccent = false,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GuideTipCard(
    title: String,
    desc: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GlassCardInner)
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            fontFamily = NotoSansBengaliFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = desc,
            fontFamily = NotoSansBengaliFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun PlaygroundReadoutCard(
    playgroundText: String,
    playgroundCursorPos: Int = playgroundText.length,
    activeFontOption: KeyboardFontOption? = null,
    showSystemImeTester: Boolean,
    systemTestText: String,
    onSystemTestTextChange: (String) -> Unit,
    onToggleSystemTester: () -> Unit,
    onCopyPlayground: () -> Unit,
    onClearPlayground: () -> Unit
) {
    val cursorTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .luminousGlassCard(
                shape = RoundedCornerShape(18.dp),
                borderBrush = FlagshipVioletCyanBrush,
                borderWidth = 1.6.dp,
                glowColor = DeepNeonLuxuryColors.DeepCyan,
                glowElevation = 10.dp,
                surfaceColor = DeepNeonLuxuryColors.RichCardTop
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val playgroundStrings = LocalAppStrings.current
            val playgroundBodyFont = if (playgroundStrings.language == AppUiLanguage.BENGALI) NotoSansBengaliFamily else FontFamily.Default
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = playgroundStrings.playgroundTitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = playgroundBodyFont,
                        fontWeight = FontWeight.ExtraBold,
                        brush = FlagshipHeroTitleBrush
                    )
                )
                if (playgroundText.isNotEmpty()) {
                    Text(
                        text = "· ${playgroundText.length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (playgroundText.isNotEmpty()) {
                    IconButton(
                        onClick = onCopyPlayground,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("btn_copy_playground")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.clipboard_add_sample),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (showSystemImeTester) GlassCardSelected
                            else GlassCardInner
                        )
                        .border(1.dp, if (showSystemImeTester) NeonCyan else GlassBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleSystemTester)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("toggle_system_ime_field"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = null,
                        tint = if (showSystemImeTester) NeonCyan else TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = playgroundStrings.playgroundSystemIme,
                        fontFamily = playgroundBodyFont,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (showSystemImeTester) NeonCyan else TextPrimary
                    )
                }

                if (playgroundText.isNotEmpty()) {
                    IconButton(
                        onClick = onClearPlayground,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("btn_clear_playground")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_text),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp, max = 92.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(GlassCardInner)
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (playgroundText.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(16.dp)
                            .background(NeonCyan.copy(alpha = cursorAlpha))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.playground_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                val hasNonLatinScript = playgroundText.any { it.code > 127 }
                val activeFontFamily = remember(activeFontOption?.id, hasNonLatinScript) {
                    if (activeFontOption != null && activeFontOption.fontResId != null) {
                        StylishFontEngine.resolveComposeFontFamily(activeFontOption)
                    } else if (hasNonLatinScript) {
                        FontFamily.Default
                    } else {
                        JetBrainsMonoFamily
                    }
                }
                val safeCursor = playgroundCursorPos.coerceIn(0, playgroundText.length)
                val beforeCursor = playgroundText.substring(0, safeCursor)
                val afterCursor = playgroundText.substring(safeCursor)
                val annotatedText = buildAnnotatedString {
                    append(beforeCursor)
                    withStyle(SpanStyle(color = NeonCyan.copy(alpha = cursorAlpha))) {
                        append("▎")
                    }
                    append(afterCursor)
                }
                Text(
                    text = annotatedText,
                    fontFamily = activeFontFamily,
                    fontWeight = if (activeFontOption?.isBoldWeight == true) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if ((activeFontOption?.skewX ?: 0f) < -0.08f) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                    letterSpacing = if ((activeFontOption?.letterSpacingEm ?: 0f) > 0f) ((activeFontOption?.letterSpacingEm ?: 0f) * 14f).sp else 0.sp,
                    fontSize = if (hasNonLatinScript) 16.sp else 14.5.sp,
                    lineHeight = 22.sp,
                    color = TextPrimary,
                    modifier = Modifier.testTag("playground_output_text")
                )
            }
        }

        AnimatedVisibility(visible = showSystemImeTester) {
            OutlinedTextField(
                value = systemTestText,
                onValueChange = onSystemTestTextChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.playground_system_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonCyan,
                    focusedContainerColor = ObsidianCanvas,
                    unfocusedContainerColor = ObsidianCanvas
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_ime_test_input")
            )
        }
    }
}
