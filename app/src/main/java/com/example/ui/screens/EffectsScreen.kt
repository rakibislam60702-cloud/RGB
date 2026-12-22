package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BannerPresetCatalog
import com.example.data.BannerThemePreset
import com.example.data.CloudAnimationConfig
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
import com.example.engine.RgbLightingEngine
import com.example.model.AppUiLanguage
import com.example.model.KeyboardSettings
import com.example.model.KeycapStyle
import com.example.model.LocalAppStrings
import com.example.model.RgbEffect
import com.example.model.RgbPalette
import com.example.model.TouchEffectCategory
import com.example.model.TouchTypingEffect
import com.example.ui.components.AdClaimableItemCard
import com.example.ui.components.BackdropBrightnessEditorDialog
import com.example.ui.components.BackdropEditTarget
import com.example.ui.components.CustomizerTarget
import com.example.ui.components.SpecialTouchEffectCard
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.ui.components.FeatureTourCoordinates
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.FullMiniKeyboardPreview
import com.example.ui.components.MiniKeyboardEffectPreview
import com.example.ui.components.StudioEffectsCategory
import com.example.ui.components.ThemeCustomizerModal
import com.example.ui.components.ThemePreviewDialog
import com.example.ui.components.ThreeDayFreeTrialBanner
import com.example.ui.components.ZaraFreeBanner
import com.example.ui.components.backgroundGalleryLuxuryItems
import com.example.ui.components.defaultItemClaimState
import com.example.ui.components.isWithinInitialThreeDayTrial
import com.example.ui.components.themeGalleryLuxuryItems
import com.example.ui.theme.FlagshipCyanIndigoBrush
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipGlassRimGoldSubtle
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
import com.example.ui.theme.KeyCapSurface
import com.example.ui.theme.KeyChassisDark
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.LuxuryCyanStroke
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMagentaContainer
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.OnNeonMagenta
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.PillMutedGoldBg
import com.example.ui.theme.PillMutedGoldBorder
import com.example.ui.theme.PillMutedGoldText
import com.example.ui.theme.PillVioletText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipSatinPrimaryButton
import com.example.ui.theme.luminousGlassCard
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val LegendaryNeonGlassBorder = Brush.linearGradient(
    listOf(
        Color(0xFF00E5FF),
        Color(0xFF1D63FF),
        Color(0xFF7C3AED),
        Color(0xFFF41E9C)
    )
)

private val SpecialEffectsCyanBluePurpleBorder = Brush.horizontalGradient(
    listOf(
        Color(0xFF00E5FF),
        Color(0xFF2563EB),
        Color(0xFF9333EA)
    )
)

private val SpecialEffectsCyanBluePurpleFill = Brush.horizontalGradient(
    listOf(
        Color(0xFF0B3B5C),
        Color(0xFF1A2D7A),
        Color(0xFF4C1D95)
    )
)

private val SpecialEffectsCyanBluePurpleSubtleFill = Brush.horizontalGradient(
    listOf(
        Color(0xFF091B33),
        Color(0xFF111C4A),
        Color(0xFF26124A)
    )
)

private val LegendarySatinGoldBorder = Brush.horizontalGradient(
    listOf(Color(0xFFF5C84C), Color(0xFFB87914))
)

private fun Modifier.legendaryNeonCard(
    selected: Boolean = false,
    glowA: Color = Color(0xFF00E5FF),
    glowB: Color = Color(0xFFF41E9C),
    shape: RoundedCornerShape = RoundedCornerShape(18.dp)
): Modifier = this
    .shadow(
        elevation = if (selected) 16.dp else 12.dp,
        shape = shape,
        ambientColor = glowA.copy(alpha = 0.42f),
        spotColor = glowB.copy(alpha = 0.40f)
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                if (selected) Color(0xFF17255C) else Color(0xFF0F183E),
                if (selected) Color(0xFF090F29) else Color(0xFF06091A)
            )
        )
    )
    .border(
        BorderStroke(
            width = if (selected) 1.8.dp else 1.6.dp,
            brush = LegendaryNeonGlassBorder
        ),
        shape
    )

@Composable
fun EffectsScreen(
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    licenseState: LicenseUiState,
    downloadedThemeIds: Set<String>,
    downloadingThemeIds: Set<String>,
    selectedCategory: StudioEffectsCategory,
    categoryJumpTrigger: Int,
    onSelectCategory: (StudioEffectsCategory) -> Unit,
    onApplyVipToKeyboard: () -> Unit,
    onShowVipRequiredPrompt: () -> Unit = onApplyVipToKeyboard,
    onApplyKeyboardTheme: (KeyboardThemeItem) -> Unit = {},
    onApplyComboTheme: (ComboThemePreset) -> Unit,
    onDownloadComboTheme: (ComboThemePreset) -> Unit,
    onApplyDefaultBlackPreservingTouch: () -> Unit,
    onApplyBannerPhotoPreservingTouch: (String) -> Unit,
    onApplyComboPhotoPreservingTouch: (ComboThemePreset) -> Unit,
    onClearAnimationsPreservingBackdrop: () -> Unit,
    onSelectTouchEffect: (TouchTypingEffect) -> Unit,
    onApplyCloudAnimation: (CloudAnimationConfig) -> Unit,
    onApplyThemeCustomizerSelection: (
        bannerPresetId: String?,
        combo: ComboThemePreset?,
        effect: RgbEffect,
        touchEffect: TouchTypingEffect,
        palette: RgbPalette,
        showKeyBorders: Boolean,
        clearPhotoToBlack: Boolean
    ) -> Unit,
    onPickCustomPhoto: (Uri) -> Unit,
    onPhotoDimChange: (Float) -> Unit,
    onRemoveCustomPhoto: () -> Unit,
    onSelectEffect: (RgbEffect) -> Unit,
    onSelectPalette: (RgbPalette) -> Unit,
    onSelectKeycapStyle: (KeycapStyle) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onGlowChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onShowKeyBordersChange: (Boolean) -> Unit,
    onIlluminatedLegendsChange: (Boolean) -> Unit,
    onChassisAuraChange: (Boolean) -> Unit,
    isEffectiveVip: Boolean = false,
    appRules: FirebaseAppRules = FirebaseAppRules(),
    claimRefreshTick: Int = 0,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked -> onUnlocked() },
    onPreloadRewardedAd: () -> Unit = {},
    isFeatureTourActive: Boolean = false,
    activeTourTarget: FeatureTourTarget? = null,
    featureTourCoordinates: FeatureTourCoordinates? = null,
    onTourTargetTapped: (FeatureTourTarget) -> Unit = {},
    hasPreviousThemeBackup: Boolean = false,
    onRestorePreviousTheme: () -> Unit = {},
    downloadedBackgroundIds: Set<String> = emptySet(),
    hasVisualFxSnapshot: Boolean = false,
    onTurnOffThemeAndRestoreFx: () -> Unit = {},
    onSaveCustomThemeBg: (themeId: Int, bitmap: android.graphics.Bitmap, dimAlpha: Float, showKeyBorders: Boolean) -> Unit = { _, _, _, _ -> },
    onResetThemeBg: (themeId: Int) -> Unit = {},
    onDownloadGalleryBackground: (bgId: String) -> Unit = {},
    onApplyGalleryBackground: (bgId: String, dimAlpha: Float, showKeyBorders: Boolean?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val resolvedVip = isEffectiveVip || licenseState.isAllUnlocked || licenseState.isPaidOrAdminVip
    var timeSec by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var selectedTouchCatName by rememberSaveable { mutableStateOf(TouchEffectCategory.ALL.name) }
    val selectedTouchCategory = remember(selectedTouchCatName) {
        TouchEffectCategory.entries.firstOrNull { it.name == selectedTouchCatName } ?: TouchEffectCategory.ALL
    }
    var previewedSpecialEffect by remember { mutableStateOf<TouchTypingEffect?>(null) }
    var specialPreviewTapTrigger by remember { mutableIntStateOf(0) }
    var specialCardPulseStarts by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var selectedSpecialCatName by rememberSaveable { mutableStateOf("ALL") }
    val selectedSpecialCategory = remember(selectedSpecialCatName) {
        com.example.model.SpecialEffectCategory.entries.firstOrNull { it.name == selectedSpecialCatName }
    }

    var selectedStudioThemeCat by rememberSaveable { mutableStateOf("All") }
    var themeSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedBgGalleryCat by rememberSaveable { mutableStateOf("All") }
    var bgSearchQuery by rememberSaveable { mutableStateOf("") }
    var previewedKeyboardTheme by remember { mutableStateOf<KeyboardThemeItem?>(null) }
    var pendingCustomBgThemeId by remember { mutableStateOf<Int?>(null) }
    var themeBgRefreshTick by remember { mutableIntStateOf(0) }

    var selectedComboCatName by rememberSaveable { mutableStateOf(ComboCategory.ALL.name) }
    val selectedComboCategory = remember(selectedComboCatName) {
        ComboCategory.entries.firstOrNull { it.name == selectedComboCatName } ?: ComboCategory.ALL
    }

    var customizerTarget by remember { mutableStateOf<CustomizerTarget?>(null) }
    var backdropEditTarget by remember { mutableStateOf<BackdropEditTarget?>(null) }
    var showAdvancedStudio by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val bgManager = remember(context) { CustomBackgroundManager.getInstance(context) }
    val isThreeDayTrialVisible = remember(claimRefreshTick, resolvedVip) {
        !resolvedVip && isWithinInitialThreeDayTrial(context)
    }

    val unifiedEngineCategories = remember {
        listOf(
            StudioEffectsCategory.TOUCH_RESPONSES,
            StudioEffectsCategory.THEMES,
            StudioEffectsCategory.ANIMATIONS,
            StudioEffectsCategory.PHOTOS,
            StudioEffectsCategory.SPECIAL_EFFECTS
        )
    }
    val topNavListState = rememberLazyListState()
    LaunchedEffect(selectedCategory) {
        val targetIdx = unifiedEngineCategories.indexOf(selectedCategory)
        if (targetIdx >= 0) {
            topNavListState.animateScrollToItem(targetIdx)
        }
    }
    val specialEffects = remember { TouchTypingEffect.specialEffects }
    val filteredSpecialEffects = remember(specialEffects, selectedSpecialCategory) {
        if (selectedSpecialCategory == null) specialEffects
        else com.example.model.SpecialEffectsCatalog.effectsForCategory(selectedSpecialCategory)
    }

    // Step-by-step hierarchical Back navigation inside EffectsScreen
    BackHandler(enabled = selectedCategory != StudioEffectsCategory.TOUCH_RESPONSES && !showAdvancedStudio && customizerTarget == null && backdropEditTarget == null) {
        onSelectCategory(StudioEffectsCategory.TOUCH_RESPONSES)
    }
    BackHandler(enabled = showAdvancedStudio && customizerTarget == null && backdropEditTarget == null) {
        showAdvancedStudio = false
    }
    BackHandler(enabled = customizerTarget != null) {
        customizerTarget = null
    }
    BackHandler(enabled = backdropEditTarget != null) {
        backdropEditTarget = null
    }

    val filteredTouchEffects = remember(selectedTouchCategory) {
        TouchTypingEffect.byCategory(selectedTouchCategory)
    }
    val allCombos = remember(licenseState.adminConfig.cloudThemes) {
        ComboThemeCatalog.byCategory(ComboCategory.ALL, licenseState.adminConfig.cloudThemes)
    }
    val filteredCombos = remember(selectedComboCategory, licenseState.adminConfig.cloudThemes) {
        ComboThemeCatalog.byCategory(selectedComboCategory, licenseState.adminConfig.cloudThemes)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        val themeTargetId = pendingCustomBgThemeId
        pendingCustomBgThemeId = null
        if (selectedUri != null) {
            backdropEditTarget = BackdropEditTarget.PhotoUri(selectedUri, forThemeId = themeTargetId)
        }
    }

    // Never auto-show ads; never auto-preload when Special Effects is open (load on user tap only).
    LaunchedEffect(selectedCategory, selectedTouchCategory, resolvedVip) {
        if (!resolvedVip && (
                selectedCategory == StudioEffectsCategory.THEMES ||
                    (selectedCategory == StudioEffectsCategory.TOUCH_RESPONSES &&
                        selectedTouchCategory != TouchEffectCategory.SPECIAL_EFFECTS) ||
                    selectedCategory == StudioEffectsCategory.ANIMATIONS
                )
        ) {
            onPreloadRewardedAd()
        }
    }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                timeSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    // Smoothly scroll to the top tabs + compact preview when triggered from Home or Guided Tour
    LaunchedEffect(categoryJumpTrigger, isFeatureTourActive, activeTourTarget) {
        if (categoryJumpTrigger > 0 || (isFeatureTourActive && activeTourTarget == FeatureTourTarget.EFFECTS_THEMES_TAB)) {
            listState.animateScrollToItem(0)
        }
    }

    val themesLocked = false

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Studio Header + Quick Customizer Trigger
            item(key = "studio_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Luxury Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = OrbitronFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                brush = FlagshipHeroTitleBrush
                            )
                        )
                        Text(
                            text = "Themes, live RGB motion, photos & ${TouchTypingEffect.byCategory(TouchEffectCategory.ALL).size} touch FX",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    RoyalIndigoActionButton(
                        onClick = {
                            val activeEffectCat = if (settings.effect == RgbEffect.NORMAL_DEFAULT) {
                                SectionCategory.CUSTOM_BACKGROUND
                            } else {
                                SectionCategory.RGB_EFFECT
                            }
                            val activeUnlocked = resolvedVip || onGetItemClaimState(
                                MonetizationKeys.rgbEffectKey(settings.effect),
                                activeEffectCat,
                                true
                            ).isUnlocked
                            customizerTarget = CustomizerTarget(
                                title = "Active Keyboard Theme",
                                subtitle = "Live full preview · Toggle Key borders & test keys",
                                badge = "CUSTOMIZE",
                                bannerPresetId = customPhotoTheme.presetId,
                                effect = settings.effect,
                                touchEffect = settings.touchEffect,
                                palette = settings.palette,
                                isLocked = !activeUnlocked
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_active_customizer")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.effects_header),
                            tint = PillIceBlueText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Customize",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ActionTextSoftWhite
                        )
                    }
                }
            }

            item(key = "effects_free_banner") {
                ZaraFreeBanner(
                    isAdFreeActive = resolvedVip,
                    onOpenSpecialKey = onApplyVipToKeyboard
                )
            }

            if (isThreeDayTrialVisible) {
                item(key = "effects_three_day_trial_banner") {
                    ThreeDayFreeTrialBanner(isVisible = true)
                }
            }

            // 2. Top Category Tabs (Touch FX | Themes | RGB Design | Photos | Special Effects)
            item(key = "unified_section_bar") {
                val unifiedLabels = listOf(
                    "Touch FX",
                    "Themes",
                    "RGB Design",
                    "Photos",
                    "Special Effects"
                )
                LazyRow(
                    state = topNavListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(unifiedLabels.size) { idx ->
                        val label = unifiedLabels[idx]
                        val tabCategory = unifiedEngineCategories[idx]
                        val isSpecialTab = tabCategory == StudioEffectsCategory.SPECIAL_EFFECTS
                        val isActiveTab = selectedCategory == tabCategory
                        val pillShape = RoundedCornerShape(12.dp)
                        val tabScale by animateFloatAsState(
                            targetValue = if (isActiveTab) 1.0f else 0.97f,
                            animationSpec = tween(durationMillis = 180),
                            label = "fx_top_tab_scale_$idx"
                        )
                        val borderWidth by animateDpAsState(
                            targetValue = if (isActiveTab) 1.7.dp else 1.dp,
                            animationSpec = tween(durationMillis = 180),
                            label = "fx_top_tab_border_$idx"
                        )
                        val elevation by animateDpAsState(
                            targetValue = when {
                                isActiveTab && isSpecialTab -> 12.dp
                                isActiveTab -> 10.dp
                                isSpecialTab -> 6.dp
                                else -> 4.dp
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "fx_top_tab_elev_$idx"
                        )
                        val textColor by animateColorAsState(
                            targetValue = when {
                                isActiveTab -> Color.White
                                isSpecialTab -> Color(0xFFD8E8FF)
                                else -> Color(0xFFA7B7DC)
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "fx_top_tab_text_$idx"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isActiveTab) Color(0xFF67E8F9) else Color(0xFF93C5FD),
                            animationSpec = tween(durationMillis = 180),
                            label = "fx_top_tab_icon_$idx"
                        )

                        Row(
                            modifier = Modifier
                                .scale(tabScale)
                                .heightIn(min = 48.dp)
                                .then(
                                    if (idx == 1) {
                                        Modifier.onGloballyPositioned { coords ->
                                            featureTourCoordinates?.register(
                                                FeatureTourTarget.EFFECTS_THEMES_TAB,
                                                coords.boundsInRoot()
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .shadow(
                                    elevation = elevation,
                                    shape = pillShape,
                                    ambientColor = if (isSpecialTab) Color(0xFF00E5FF).copy(alpha = 0.40f) else Color(0xFF00E5FF).copy(alpha = 0.30f),
                                    spotColor = if (isSpecialTab) Color(0xFF9333EA).copy(alpha = 0.38f) else Color(0xFFF41E9C).copy(alpha = 0.25f)
                                )
                                .clip(pillShape)
                                .background(
                                    when {
                                        isSpecialTab && isActiveTab -> SpecialEffectsCyanBluePurpleFill
                                        isSpecialTab -> SpecialEffectsCyanBluePurpleSubtleFill
                                        isActiveTab -> Brush.horizontalGradient(listOf(Color(0xFF182766), Color(0xFF0C1436)))
                                        else -> Brush.horizontalGradient(listOf(Color(0xFF0C122B), Color(0xFF070B1C)))
                                    }
                                )
                                .border(
                                    BorderStroke(
                                        width = borderWidth,
                                        brush = when {
                                            isSpecialTab -> SpecialEffectsCyanBluePurpleBorder
                                            isActiveTab -> LegendaryNeonGlassBorder
                                            else -> Brush.horizontalGradient(listOf(Color(0xFF273870), Color(0xFF182245)))
                                        }
                                    ),
                                    pillShape
                                )
                                .clickable {
                                    if (idx == 1) {
                                        onTourTargetTapped(FeatureTourTarget.EFFECTS_THEMES_TAB)
                                    }
                                    if (isSpecialTab) {
                                        selectedTouchCatName = TouchEffectCategory.SPECIAL_EFFECTS.name
                                    }
                                    onSelectCategory(tabCategory)
                                }
                                .padding(horizontal = if (isSpecialTab) 14.dp else 13.dp, vertical = 10.dp)
                                .testTag(if (isSpecialTab) "effects_unified_bar_special_effects" else "effects_unified_bar_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSpecialTab) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = label,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isActiveTab || isSpecialTab) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 3. Compact Live Interactive Keyboard Preview
            item(key = "live_preview") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                val isShowingSpecialEffects = selectedCategory == StudioEffectsCategory.SPECIAL_EFFECTS ||
                    (selectedCategory == StudioEffectsCategory.TOUCH_RESPONSES && selectedTouchCategory == TouchEffectCategory.SPECIAL_EFFECTS)
                val activePreviewTouchFx = when {
                    selectedCategory != StudioEffectsCategory.TOUCH_RESPONSES &&
                        selectedCategory != StudioEffectsCategory.SPECIAL_EFFECTS -> TouchTypingEffect.NONE
                    isShowingSpecialEffects && previewedSpecialEffect != null ->
                        previewedSpecialEffect!!
                    else -> settings.touchEffect
                }
                FullMiniKeyboardPreview(
                    settings = settings,
                    timeSec = timeSec,
                    customPhotoTheme = customPhotoTheme,
                    overrideTouchEffect = activePreviewTouchFx,
                    isInteractive = true,
                    compact = true,
                    externalTapTrigger = specialPreviewTapTrigger
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .luminousGlassCard(
                            shape = RoundedCornerShape(14.dp),
                            borderBrush = FlagshipGlassRimSubtle,
                            borderWidth = 1.dp,
                            glowColor = NeonCyan,
                            glowElevation = 5.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        val backdropLabel = when {
                            customPhotoTheme.resolvedKeyboardTheme != null -> customPhotoTheme.resolvedKeyboardTheme!!.name
                            customPhotoTheme.hasCustomGalleryPhoto -> "Custom Photo"
                            !customPhotoTheme.presetId.isNullOrBlank() ->
                                BannerPresetCatalog.findById(customPhotoTheme.presetId)?.title ?: "HD Photo"
                            !customPhotoTheme.downloadedThemeId.isNullOrBlank() ->
                                ComboThemeCatalog.findById(customPhotoTheme.downloadedThemeId)?.title ?: "Theme Artwork"
                            else -> "Default Black"
                        }
                        val engineLabel = when {
                            isShowingSpecialEffects &&
                                previewedSpecialEffect != null &&
                                previewedSpecialEffect != settings.touchEffect ->
                                "Previewing: ${previewedSpecialEffect!!.shortLabel}"
                            settings.effect != RgbEffect.NORMAL_DEFAULT && settings.touchEffect != TouchTypingEffect.NONE ->
                                "${settings.touchEffect.shortLabel} + ${settings.effect.shortLabel}"
                            settings.touchEffect != TouchTypingEffect.NONE -> settings.touchEffect.shortLabel
                            settings.effect != RgbEffect.NORMAL_DEFAULT -> settings.effect.shortLabel
                            else -> "Clean Keycaps"
                        }
                        Text(
                            text = "$backdropLabel  •  $engineLabel",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap any key above to test live feel & lighting",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onShowKeyBordersChange(!settings.showKeyBorders) }
                            .padding(horizontal = 8.dp)
                            .testTag("quick_toggle_key_borders")
                    ) {
                        Text(
                            text = "Key borders",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Switch(
                            checked = settings.showKeyBorders,
                            onCheckedChange = onShowKeyBordersChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonCyan,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = GlassCardInner,
                                uncheckedBorderColor = GlassBorderStrong
                            )
                        )
                    }
                }

                if (customPhotoTheme.hasPhoto) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassCardInner)
                            .border(1.dp, FlagshipGlassRimSubtle, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val brightnessFraction = CustomBackgroundManager.dimAlphaToBrightness(customPhotoTheme.dimAlpha)
                            TuningSliderRow(
                                label = "Adjust Brightness",
                                valueLabel = "${(brightnessFraction * 100f).roundToInt()}%",
                                value = brightnessFraction,
                                valueRange = 0f..1f,
                                onValueChange = { nextBrightness ->
                                    onPhotoDimChange(CustomBackgroundManager.brightnessToDimAlpha(nextBrightness))
                                },
                                testTag = "slider_top_photo_dim"
                            )
                        }
                        RoyalIndigoActionButton(
                            onClick = onRemoveCustomPhoto,
                            shape = RoundedCornerShape(12.dp),
                            horizontalPadding = 12.dp,
                            verticalPadding = 10.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_remove_custom_photo")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.action_remove_photo),
                                tint = PillVioletText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            }

            // VIP Expired Lock Notice + Unlock CTA
            if (themesLocked) {
                item(key = "vip_notice") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .luminousGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                borderBrush = FlagshipGoldCyanBrush,
                                borderWidth = 1.2.dp,
                                glowColor = RoyalGold,
                                glowElevation = 8.dp,
                                surfaceColor = PillMutedGoldBg
                            )
                            .padding(12.dp)
                            .testTag("effects_live_demo_banner"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "VIP Themes & Touch FX Preview — Unlock to save to your live system keyboard",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        VipSatinPrimaryButton(
                            onClick = onApplyVipToKeyboard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_unlock_vip_themes")
                        ) {
                            Text(
                                text = stringResource(R.string.bn_btn_apply_to_real_keyboard),
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            when (selectedCategory) {
                StudioEffectsCategory.TOUCH_RESPONSES -> {
                    touchResponsesLuxuryItems(
                        settings = settings,
                        resolvedVip = resolvedVip,
                        claimRefreshTick = claimRefreshTick,
                        onGetItemClaimState = onGetItemClaimState,
                        timeProvider = { timeSec },
                        selectedCategory = selectedTouchCategory,
                        filteredEffects = if (selectedTouchCategory == TouchEffectCategory.SPECIAL_EFFECTS) filteredSpecialEffects else filteredTouchEffects,
                        specialTotalCount = specialEffects.size,
                        selectedSpecialCategory = selectedSpecialCategory,
                        onSelectSpecialCategory = { cat -> selectedSpecialCatName = cat?.name ?: "ALL" },
                        hasPreviousThemeBackup = hasPreviousThemeBackup,
                        onRestorePreviousTheme = onRestorePreviousTheme,
                        specialCardPulseStarts = specialCardPulseStarts,
                        onSelectCategory = { cat ->
                            selectedTouchCatName = cat.name
                            if (cat != TouchEffectCategory.SPECIAL_EFFECTS) {
                                previewedSpecialEffect = null
                            }
                        },
                        onTurnOffTouch = {
                            previewedSpecialEffect = null
                            onClearAnimationsPreservingBackdrop()
                        },
                        onPreviewSpecialEffect = { fx ->
                            previewedSpecialEffect = fx
                            specialPreviewTapTrigger += 1
                            specialCardPulseStarts = specialCardPulseStarts + (fx.id to timeSec)
                        },
                        onApplySpecialEffect = { fx ->
                            val key = MonetizationKeys.touchEffectKey(fx)
                            val claimState = onGetItemClaimState(
                                key,
                                SectionCategory.SPECIAL_EFFECT,
                                settings.touchEffect == fx
                            )
                            if (resolvedVip || claimState.isUnlocked) {
                                previewedSpecialEffect = null
                                onSelectTouchEffect(fx)
                            } else {
                                onClaimAndApply(key, SectionCategory.SPECIAL_EFFECT) {
                                    previewedSpecialEffect = null
                                    onSelectTouchEffect(fx)
                                }
                            }
                        },
                        onQuickApplyTouchEffect = { fx ->
                            if (fx == TouchTypingEffect.NONE) {
                                onSelectTouchEffect(fx)
                            } else {
                                val cat = MonetizationKeys.touchEffectCategory(fx)
                                val key = MonetizationKeys.touchEffectKey(fx)
                                val claimState = onGetItemClaimState(key, cat, settings.touchEffect == fx)
                                if (claimState.isUnlocked || resolvedVip) {
                                    onSelectTouchEffect(fx)
                                } else {
                                    onClaimAndApply(key, cat) { onSelectTouchEffect(fx) }
                                }
                            }
                        },
                        onOpenTouchCustomizer = { fx ->
                            val cat = if (fx == TouchTypingEffect.NONE) {
                                SectionCategory.CUSTOM_BACKGROUND
                            } else {
                                MonetizationKeys.touchEffectCategory(fx)
                            }
                            val unlocked = fx == TouchTypingEffect.NONE ||
                                resolvedVip ||
                                onGetItemClaimState(MonetizationKeys.touchEffectKey(fx), cat, settings.touchEffect == fx).isUnlocked
                            customizerTarget = CustomizerTarget(
                                title = fx.displayName,
                                subtitle = fx.description,
                                badge = fx.badge,
                                bannerPresetId = customPhotoTheme.presetId,
                                effect = RgbEffect.NORMAL_DEFAULT,
                                touchEffect = fx,
                                palette = settings.palette,
                                allowBackdropSwitch = true,
                                forceDefaultBlackBackdrop = !customPhotoTheme.hasPhoto,
                                isLocked = !unlocked
                            )
                        }
                    )
                }

                StudioEffectsCategory.SPECIAL_EFFECTS -> {
                    specialEffectsLuxuryItems(
                        effects = filteredSpecialEffects,
                        totalCount = specialEffects.size,
                        selectedSpecialCategory = selectedSpecialCategory,
                        onSelectSpecialCategory = { cat -> selectedSpecialCatName = cat?.name ?: "ALL" },
                        isVipUnlocked = resolvedVip,
                        claimRefreshTick = claimRefreshTick,
                        onGetItemClaimState = onGetItemClaimState,
                        hasPreviousThemeBackup = hasPreviousThemeBackup,
                        onRestorePreviousTheme = onRestorePreviousTheme,
                        settings = settings,
                        timeProvider = { timeSec },
                        specialCardPulseStarts = specialCardPulseStarts,
                        onPreviewSpecialEffect = { fx ->
                            previewedSpecialEffect = fx
                            specialPreviewTapTrigger += 1
                            specialCardPulseStarts = specialCardPulseStarts + (fx.id to timeSec)
                        },
                        onApplySpecialEffect = { fx ->
                            val key = MonetizationKeys.touchEffectKey(fx)
                            val claimState = onGetItemClaimState(
                                key,
                                SectionCategory.SPECIAL_EFFECT,
                                settings.touchEffect == fx
                            )
                            if (resolvedVip || claimState.isUnlocked) {
                                previewedSpecialEffect = null
                                onSelectTouchEffect(fx)
                            } else {
                                onClaimAndApply(key, SectionCategory.SPECIAL_EFFECT) {
                                    previewedSpecialEffect = null
                                    onSelectTouchEffect(fx)
                                }
                            }
                        }
                    )
                }

                StudioEffectsCategory.THEMES -> {
                    themeGalleryLuxuryItems(
                        customPhotoTheme = customPhotoTheme,
                        showKeyBorders = settings.showKeyBorders,
                        selectedCategory = selectedStudioThemeCat,
                        searchQuery = themeSearchQuery,
                        hasVisualFxSnapshot = hasVisualFxSnapshot,
                        isVip = resolvedVip,
                        claimRefreshTick = claimRefreshTick,
                        onGetItemClaimState = onGetItemClaimState,
                        onSelectCategory = { selectedStudioThemeCat = it },
                        onSearchQueryChange = { themeSearchQuery = it },
                        onPreviewTheme = { previewedKeyboardTheme = it },
                        onApplyTheme = { kbTheme ->
                            val key = MonetizationKeys.studioThemeKey(kbTheme.id)
                            val isSel = customPhotoTheme.keyboardThemeId == kbTheme.id
                            val claimState = onGetItemClaimState(key, SectionCategory.THEME, isSel)
                            if (resolvedVip || claimState.isUnlocked) {
                                onApplyKeyboardTheme(kbTheme)
                            } else {
                                onClaimAndApply(key, SectionCategory.THEME) {
                                    onApplyKeyboardTheme(kbTheme)
                                }
                            }
                        },
                        onTurnOffTheme = {
                            onTurnOffThemeAndRestoreFx()
                        },
                        onPickCustomBgForTheme = { kbTheme ->
                            pendingCustomBgThemeId = kbTheme.id
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onResetThemeBg = { kbTheme ->
                            onResetThemeBg(kbTheme.id)
                            themeBgRefreshTick++
                        },
                        hasCustomBgForTheme = { themeId ->
                            val _tick = themeBgRefreshTick
                            bgManager.hasThemeCustomBackground(themeId)
                        }
                    )
                }

                StudioEffectsCategory.ANIMATIONS -> {
                    animationsLuxuryItems(
                        settings = settings,
                        licenseState = licenseState,
                        resolvedVip = resolvedVip,
                        claimRefreshTick = claimRefreshTick,
                        onGetItemClaimState = onGetItemClaimState,
                        timeProvider = { timeSec },
                        onSelectStaticClean = { onSelectEffect(RgbEffect.NORMAL_DEFAULT) },
                        onSelectAmbientEffect = { fx ->
                            if (fx == RgbEffect.NORMAL_DEFAULT) {
                                onSelectEffect(fx)
                            } else {
                                val key = MonetizationKeys.rgbEffectKey(fx)
                                val claimState = onGetItemClaimState(key, SectionCategory.RGB_EFFECT, settings.effect == fx)
                                if (claimState.isUnlocked || resolvedVip) {
                                    onSelectEffect(fx)
                                } else {
                                    onClaimAndApply(key, SectionCategory.RGB_EFFECT) { onSelectEffect(fx) }
                                }
                            }
                        },
                        onApplyCloudAnimation = { anim ->
                            val cat = if (anim.isFree) SectionCategory.CUSTOM_BACKGROUND else SectionCategory.RGB_EFFECT
                            val key = MonetizationKeys.cloudAnimKey(anim.id)
                            val claimState = onGetItemClaimState(key, cat, false)
                            if (claimState.isUnlocked || resolvedVip) {
                                onApplyCloudAnimation(anim)
                            } else {
                                onClaimAndApply(key, cat) { onApplyCloudAnimation(anim) }
                            }
                        }
                    )
                }

                StudioEffectsCategory.PHOTOS -> {
                    backgroundGalleryLuxuryItems(
                        customPhotoTheme = customPhotoTheme,
                        selectedCategory = selectedBgGalleryCat,
                        searchQuery = bgSearchQuery,
                        downloadedBackgroundIds = downloadedBackgroundIds,
                        onSelectCategory = { selectedBgGalleryCat = it },
                        onSearchQueryChange = { bgSearchQuery = it },
                        onSelectDefaultBlack = onApplyDefaultBlackPreservingTouch,
                        onPickPhotoClick = {
                            pendingCustomBgThemeId = null
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveCustomPhoto = onRemoveCustomPhoto,
                        onDownloadBackground = { bgItem ->
                            onDownloadGalleryBackground(bgItem.id)
                        },
                        onSelectBackground = { bgItem ->
                            backdropEditTarget = BackdropEditTarget.GalleryBackground(
                                item = bgItem,
                                forThemeId = KeyboardThemesCatalog.findById(customPhotoTheme.keyboardThemeId)?.id
                            )
                        }
                    )
                }

                StudioEffectsCategory.BANNERS -> {
                    bannersLuxuryItems(
                        settings = settings,
                        customPhotoTheme = customPhotoTheme,
                        licenseState = licenseState,
                        onOpenBannerCustomizer = { preset ->
                            val isLocked = !licenseState.isThemeItemUnlocked(preset.id, isPermanentlyFree = true)
                            if (isLocked) {
                                customizerTarget = CustomizerTarget(
                                    title = preset.title,
                                    subtitle = preset.subtitle.ifBlank { "Featured Banner Wallpaper" },
                                    badge = "BANNER",
                                    bannerPresetId = preset.id,
                                    effect = RgbEffect.NORMAL_DEFAULT,
                                    touchEffect = settings.touchEffect,
                                    palette = settings.palette,
                                    previewColors = preset.previewColors,
                                    isLocked = true
                                )
                            } else {
                                backdropEditTarget = BackdropEditTarget.BannerPreset(preset)
                            }
                        },
                        onQuickApplyBanner = { preset ->
                            val isLocked = !licenseState.isThemeItemUnlocked(preset.id, isPermanentlyFree = true)
                            if (isLocked) {
                                onShowVipRequiredPrompt()
                            } else {
                                onApplyBannerPhotoPreservingTouch(preset.id)
                            }
                        },
                        onOpenRemoteBannerCustomizer = { title, subtitle, url ->
                            if (themesLocked) {
                                onShowVipRequiredPrompt()
                            } else {
                                backdropEditTarget = BackdropEditTarget.RemoteBanner(
                                    title = title,
                                    subtitle = subtitle,
                                    imageSource = url
                                )
                            }
                        }
                    )
                }
            }

            // 5. Collapsible Color Palette, Keycap Style & Gboard Optical Tuning Studio
            item(key = "advanced_studio") {
                Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .luminousGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        borderBrush = FlagshipGlassRimGoldSubtle,
                        borderWidth = 1.2.dp,
                        glowColor = NeonAmber,
                        glowElevation = 10.dp
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showAdvancedStudio = !showAdvancedStudio }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Palette, Keycaps & Optical Tuning",
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Customize RGB palettes, keycap shapes, corner radius & glow",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showAdvancedStudio) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = TextPrimary
                    )
                }

                AnimatedVisibility(visible = showAdvancedStudio) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SectionTitle(title = "Color Palettes")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(RgbPalette.entries) { palette ->
                                val selected = settings.palette == palette
                                Column(
                                    modifier = Modifier
                                        .width(142.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) GlassCardSelected else GlassCardInner)
                                        .border(
                                            width = if (selected) 1.6.dp else 1.dp,
                                            brush = if (selected) FlagshipCyanMagentaBrush else FlagshipGlassRimSubtle,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectPalette(palette) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(palette.colors))
                                    )
                                    Text(
                                        text = palette.displayName,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        SectionTitle(title = "Keycap Style")
                        KeycapStyle.entries.forEach { style ->
                            val selected = settings.keycapStyle == style
                            val accentColor = RgbLightingEngine.samplePalette(settings.palette, timeSec * 0.2f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) GlassCardSelected else GlassCardInner)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        brush = if (selected) FlagshipCyanMagentaBrush else FlagshipGlassRimSubtle,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectKeycapStyle(style) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(width = 52.dp, height = 38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        when (style) {
                                            KeycapStyle.PUDDING -> {
                                                drawRoundRect(color = accentColor.copy(alpha = 0.85f), cornerRadius = cr)
                                                drawRoundRect(
                                                    color = Color(0xFF11152B),
                                                    topLeft = Offset(3.dp.toPx(), 2.dp.toPx()),
                                                    size = Size(size.width - 6.dp.toPx(), size.height - 7.dp.toPx()),
                                                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                                )
                                            }
                                            KeycapStyle.FLOATING_GLOW -> {
                                                drawRoundRect(color = KeyCapSurface, cornerRadius = cr)
                                                drawRoundRect(color = accentColor, cornerRadius = cr, style = Stroke(1.5.dp.toPx()))
                                            }
                                            KeycapStyle.NEON_WIREFRAME -> {
                                                drawRoundRect(color = KeyChassisDark, cornerRadius = cr)
                                                drawRoundRect(color = accentColor, cornerRadius = cr, style = Stroke(1.8.dp.toPx()))
                                            }
                                            KeycapStyle.SOLID_MECH -> {
                                                drawRoundRect(color = Color(0xFF1C2140), cornerRadius = cr)
                                                drawRoundRect(
                                                    color = accentColor,
                                                    topLeft = Offset(size.width * 0.25f, size.height - 5.dp.toPx()),
                                                    size = Size(size.width * 0.5f, 2.dp.toPx()),
                                                    cornerRadius = CornerRadius(2f, 2f)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "R",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = style.displayName,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = style.description,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        SectionTitle(title = "Optical Tuning")
                        ToggleSettingRow(
                            title = "Key borders",
                            subtitle = "Show crisp 0.8dp Gboard outlines around keys (default ON)",
                            checked = settings.showKeyBorders,
                            onCheckedChange = onShowKeyBordersChange,
                            testTag = "switch_key_borders"
                        )
                        TuningSliderRow(
                            label = stringResource(R.string.label_animation_speed),
                            valueLabel = "${String.format("%.1f", settings.animationSpeed)}x",
                            value = settings.animationSpeed,
                            valueRange = 0.3f..2.2f,
                            onValueChange = onSpeedChange,
                            testTag = "slider_speed"
                        )
                        TuningSliderRow(
                            label = stringResource(R.string.label_glow_intensity),
                            valueLabel = "${(settings.glowIntensity * 100).toInt()}%",
                            value = settings.glowIntensity,
                            valueRange = 0.25f..1.0f,
                            onValueChange = onGlowChange,
                            testTag = "slider_glow"
                        )
                        TuningSliderRow(
                            label = stringResource(R.string.label_corner_radius),
                            valueLabel = "${settings.keyCornerRadiusDp.toInt()} dp",
                            value = settings.keyCornerRadiusDp,
                            valueRange = 2f..15f,
                            onValueChange = onCornerRadiusChange,
                            testTag = "slider_corner_radius"
                        )
                        ToggleSettingRow(
                            title = stringResource(R.string.label_legend_glow),
                            subtitle = stringResource(R.string.label_legend_glow_desc),
                            checked = settings.illuminatedLegends,
                            onCheckedChange = onIlluminatedLegendsChange,
                            testTag = "switch_illuminated_legends"
                        )
                        ToggleSettingRow(
                            title = stringResource(R.string.label_underglow_bar),
                            subtitle = stringResource(R.string.label_underglow_bar_desc),
                            checked = settings.chassisAura,
                            onCheckedChange = onChassisAuraChange,
                            testTag = "switch_chassis_aura"
                        )
                    }
                }
            }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Gboard-Style Full Keyboard Theme Customizer Modal
    customizerTarget?.let { target ->
        ThemeCustomizerModal(
            target = target,
            settings = settings,
            customPhotoTheme = customPhotoTheme,
            timeSec = timeSec,
            onDismiss = { customizerTarget = null },
            onApply = { showBorders, useDefaultBlack ->
                onApplyThemeCustomizerSelection(
                    target.bannerPresetId,
                    target.combo,
                    target.effect,
                    target.touchEffect,
                    target.palette,
                    showBorders,
                    useDefaultBlack
                )
                customizerTarget = null
            },
            onOpenVipUnlock = {
                customizerTarget = null
                onApplyVipToKeyboard()
            }
        )
    }

    previewedKeyboardTheme?.let { theme ->
        val _tick = themeBgRefreshTick
        val _claimTick = claimRefreshTick
        val themeKey = MonetizationKeys.studioThemeKey(theme.id)
        val isSel = customPhotoTheme.keyboardThemeId == theme.id
        val claimState = remember(theme.id, isSel, resolvedVip, _claimTick) {
            onGetItemClaimState(themeKey, SectionCategory.THEME, isSel)
        }
        ThemePreviewDialog(
            theme = theme,
            isSelected = isSel && (resolvedVip || claimState.isUnlocked),
            hasCustomBg = bgManager.hasThemeCustomBackground(theme.id),
            showKeyBorders = settings.showKeyBorders,
            claimState = claimState,
            isVip = resolvedVip,
            onDismiss = { previewedKeyboardTheme = null },
            onApply = {
                previewedKeyboardTheme = null
                if (resolvedVip || claimState.isUnlocked) {
                    onApplyKeyboardTheme(theme)
                } else {
                    onClaimAndApply(themeKey, SectionCategory.THEME) {
                        onApplyKeyboardTheme(theme)
                    }
                }
            },
            onPickCustomBg = {
                pendingCustomBgThemeId = theme.id
                previewedKeyboardTheme = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetDefaultBg = {
                onResetThemeBg(theme.id)
                themeBgRefreshTick++
            }
        )
    }

    backdropEditTarget?.let { editTarget ->
        BackdropBrightnessEditorDialog(
            target = editTarget,
            settings = settings,
            customPhotoTheme = customPhotoTheme,
            timeSec = timeSec,
            onDismiss = { backdropEditTarget = null },
            onApplyCroppedPhoto = { bmp, dimAlpha, showBorders ->
                coroutineScope.launch {
                    bgManager.saveCroppedPhotoBitmap(bmp, dimAlpha)
                    onShowKeyBordersChange(showBorders)
                    if (settings.effect != RgbEffect.NORMAL_DEFAULT) {
                        onSelectEffect(RgbEffect.NORMAL_DEFAULT)
                    }
                    backdropEditTarget = null
                }
            },
            onApplyBannerPreset = { presetId, dimAlpha, showBorders ->
                bgManager.selectPresetWithDim(presetId, dimAlpha)
                onShowKeyBordersChange(showBorders)
                onApplyBannerPhotoPreservingTouch(presetId)
                backdropEditTarget = null
            },
            onApplyRemoteBanner = { imageSource, dimAlpha, showBorders ->
                coroutineScope.launch {
                    bgManager.saveRemoteBannerImage(imageSource, dimAlpha)
                    onShowKeyBordersChange(showBorders)
                    if (settings.effect != RgbEffect.NORMAL_DEFAULT) {
                        onSelectEffect(RgbEffect.NORMAL_DEFAULT)
                    }
                    backdropEditTarget = null
                }
            },
            onApplyGalleryBackground = { bgId, dimAlpha, showBorders ->
                onApplyGalleryBackground(bgId, dimAlpha, showBorders)
                backdropEditTarget = null
            },
            onApplyThemeCustomPhoto = { themeId, bmp, dimAlpha, showBorders ->
                onSaveCustomThemeBg(themeId, bmp, dimAlpha, showBorders)
                themeBgRefreshTick++
                backdropEditTarget = null
            }
        )
    }
}

private fun LazyListScope.photosLuxuryItems(
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    resolvedVip: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    onSelectDefaultBlack: () -> Unit,
    onPickPhotoClick: () -> Unit,
    onRemoveCustomPhoto: () -> Unit,
    onSelectHdPhoto: (BannerThemePreset) -> Unit
) {
    val photoLocked = false
    val isDefaultBlackActive = !customPhotoTheme.hasPhoto && settings.effect == RgbEffect.NORMAL_DEFAULT

    item(key = "photos_gallery_hero") {
        val customBitmap = remember(customPhotoTheme.cacheKey) {
            val path = customPhotoTheme.photoPath
            if (customPhotoTheme.hasCustomGalleryPhoto && !path.isNullOrBlank() && File(path).exists()) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                }.getOrNull()
            } else null
        }

        // Large Upload Custom Photo Hero Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 132.dp)
                .legendaryNeonCard(
                    selected = customPhotoTheme.hasCustomGalleryPhoto,
                    glowA = NeonCyan,
                    glowB = NeonPink,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (customBitmap != null) GlassCardSelected else GlassCardInner)
                    .border(1.dp, GlassBorderStrong, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (customBitmap != null) {
                    MiniKeyboardEffectPreview(
                        customBitmap = customBitmap,
                        dimAlpha = customPhotoTheme.dimAlpha,
                        showKeyBorders = settings.showKeyBorders,
                        showTopStrip = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Gallery",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom Gallery Photo",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (photoLocked) VipCornerPill(text = "VIP") else FreeCornerPill(text = "FREE")
                }
                Text(
                    text = "Set any personal portrait or wallpaper behind frosted Gboard keys",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoyalIndigoActionButton(
                        onClick = onPickPhotoClick,
                        emphasized = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_pick_custom_photo")
                    ) {
                        Text(
                            text = if (customPhotoTheme.hasCustomGalleryPhoto) "Change Photo" else "Pick Photo",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PillIceBlueText
                        )
                    }
                    if (customPhotoTheme.hasPhoto) {
                        RoyalIndigoActionButton(
                            onClick = onRemoveCustomPhoto,
                            shape = RoundedCornerShape(12.dp),
                            horizontalPadding = 12.dp,
                            verticalPadding = 10.dp,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.action_remove_photo),
                                tint = PillVioletText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "photos_classic_black") {
        // Large Default Black Card (Always Free)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp)
                .legendaryNeonCard(
                    selected = isDefaultBlackActive,
                    glowA = NeonCyan,
                    glowB = ElectricBlue,
                    shape = RoundedCornerShape(18.dp)
                )
                .clickable(onClick = onSelectDefaultBlack)
                .padding(14.dp)
                .testTag("card_classic_black_free"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MiniKeyboardEffectPreview(
                forceDefaultBlack = true,
                touchEffect = settings.touchEffect,
                palette = settings.palette,
                showKeyBorders = settings.showKeyBorders,
                showTopStrip = false,
                modifier = Modifier.size(width = 96.dp, height = 60.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Classic Black",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = "Sleek Gboard dark charcoal chassis — permanently FREE",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            FreeCornerPill(text = if (isDefaultBlackActive) "ACTIVE ✓" else "FREE")
        }
    }

    val photoRows = BannerPresetCatalog.staticBannerPresets.chunked(2)
    items(
        items = photoRows,
        key = { row -> "photo_row_${row.first().id}" }
    ) { rowPresets ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowPresets.forEach { preset ->
                val selected = customPhotoTheme.presetId == preset.id
                val key = MonetizationKeys.bannerPresetKey(preset.id)
                val claimState = remember(claimRefreshTick, selected, resolvedVip, preset.id) {
                    onGetItemClaimState(key, MonetizationKeys.bannerPresetCategory(preset.id), selected)
                }
                AdClaimableItemCard(
                    title = preset.title,
                    subtitle = preset.subtitle.ifBlank { "HD Wallpaper" },
                    claimState = claimState,
                    onWatchAdOrApply = { onSelectHdPhoto(preset) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("banner_card_${preset.id}"),
                    previewSlot = {
                        MiniKeyboardEffectPreview(
                            bannerPresetId = preset.id,
                            gradientColors = preset.previewColors,
                            showKeyBorders = settings.showKeyBorders,
                            showTopStrip = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                        )
                    }
                )
            }
            if (rowPresets.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.bannersLuxuryItems(
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    licenseState: LicenseUiState,
    onOpenBannerCustomizer: (BannerThemePreset) -> Unit,
    onQuickApplyBanner: (BannerThemePreset) -> Unit,
    onOpenRemoteBannerCustomizer: (title: String, subtitle: String, imageUrl: String) -> Unit
) {
    val bCfg = licenseState.adminConfig.banners
    val adminBanners = buildList {
        if (bCfg.resolvedBanner1Image.isNotBlank()) {
            add(Triple(bCfg.banner1Title, bCfg.banner1Subtitle, bCfg.resolvedBanner1Image))
        }
        if (bCfg.resolvedBanner2Image.isNotBlank()) {
            add(Triple(bCfg.banner2Title, bCfg.banner2Subtitle, bCfg.resolvedBanner2Image))
        }
    }

    items(
        items = adminBanners.mapIndexed { idx, triple -> idx to triple },
        key = { (idx, _) -> "admin_banner_$idx" }
    ) { (idx, itemData) ->
        val (title, subtitle, imageUrl) = itemData
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .legendaryNeonCard(
                    selected = false,
                    glowA = NeonCyan,
                    glowB = NeonPink,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { onOpenRemoteBannerCustomizer(title, subtitle, imageUrl) }
                .padding(14.dp)
                .testTag("featured_admin_banner_$idx"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
            ) {
                MiniKeyboardEffectPreview(
                    remoteImageUrl = imageUrl,
                    gradientColors = listOf(0xFF060713, 0xFF161B36),
                    showKeyBorders = settings.showKeyBorders,
                    showTopStrip = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    FreeCornerPill(text = "FEATURED")
                }
            }
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    items(
        items = BannerPresetCatalog.staticBannerPresets,
        key = { "banner_preset_card_${it.id}" }
    ) { preset ->
        val selected = customPhotoTheme.presetId == preset.id
        val isLocked = !licenseState.isThemeItemUnlocked(preset.id, isPermanentlyFree = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 184.dp)
                .legendaryNeonCard(
                    selected = selected,
                    glowA = NeonCyan,
                    glowB = NeonPink,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { onOpenBannerCustomizer(preset) }
                .padding(14.dp)
                .testTag("banner_card_${preset.id}"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                MiniKeyboardEffectPreview(
                    bannerPresetId = preset.id,
                    gradientColors = preset.previewColors,
                    showKeyBorders = settings.showKeyBorders,
                    showTopStrip = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    when {
                        isLocked -> VipCornerPill(text = "VIP")
                        selected -> FreeCornerPill(text = "ACTIVE ✓")
                        else -> FreeCornerPill(text = "HD BANNER")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = preset.title,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = preset.subtitle.ifBlank { "Featured Banner Wallpaper" },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                RoyalIndigoActionButton(
                    onClick = { onQuickApplyBanner(preset) },
                    emphasized = selected,
                    shape = RoundedCornerShape(12.dp),
                    horizontalPadding = 14.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Text(
                        text = if (selected) "Active ✓" else "Apply",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) PillIceBlueText else ActionTextSoftWhite
                    )
                }
            }
        }
    }
}

private fun LazyListScope.animationsLuxuryItems(
    settings: KeyboardSettings,
    licenseState: LicenseUiState,
    resolvedVip: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    timeProvider: () -> Float,
    onSelectStaticClean: () -> Unit,
    onSelectAmbientEffect: (RgbEffect) -> Unit,
    onApplyCloudAnimation: (CloudAnimationConfig) -> Unit
) {
    val staticSelected = settings.effect == RgbEffect.NORMAL_DEFAULT

    item(key = "animations_static_clean") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "ambient_none_pill") {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (staticSelected) listOf(Color(0xFF182766), Color(0xFF0C1436))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (staticSelected) 1.6.dp else 1.1.dp,
                            brush = if (staticSelected) LegendaryNeonGlassBorder else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = onSelectStaticClean)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("ambient_effect_none"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (staticSelected) "Off (Clean) ✓" else "Off (Clean)",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (staticSelected) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
        }
    }

    if (licenseState.adminConfig.cloudAnimations.isNotEmpty()) {
        item(key = "animations_cloud_header") {
            SectionTitle(title = "Cloud Motion Effects")
        }
        items(
            items = licenseState.adminConfig.cloudAnimations,
            key = { "cloud_anim_${it.id}" }
        ) { anim ->
            val cat = if (anim.isFree) SectionCategory.CUSTOM_BACKGROUND else SectionCategory.RGB_EFFECT
            val key = MonetizationKeys.cloudAnimKey(anim.id)
            val claimState = remember(claimRefreshTick, resolvedVip, anim.id) {
                onGetItemClaimState(key, cat, false)
            }
            AdClaimableItemCard(
                title = anim.title,
                subtitle = "Synced Cloud RGB Animation",
                claimState = claimState,
                onWatchAdOrApply = { onApplyCloudAnimation(anim) },
                modifier = Modifier.fillMaxWidth(),
                previewSlot = {
                    MiniKeyboardEffectPreview(
                        effect = RgbEffect.fromSavedName(anim.baseEffectId),
                        palette = settings.palette,
                        glowIntensity = settings.glowIntensity,
                        animationSpeed = settings.animationSpeed,
                        timeProvider = timeProvider,
                        showKeyBorders = settings.showKeyBorders,
                        showTopStrip = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )
                }
            )
        }
    }

    val animRows = RgbEffect.ambientPhysicsEffects.chunked(2)
    items(
        items = animRows,
        key = { row -> "anim_row_${row.first().id}" }
    ) { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            pair.forEach { effect ->
                val selected = settings.effect == effect
                val key = MonetizationKeys.rgbEffectKey(effect)
                val claimState = remember(claimRefreshTick, selected, resolvedVip, effect) {
                    onGetItemClaimState(key, SectionCategory.RGB_EFFECT, selected)
                }
                AdClaimableItemCard(
                    title = effect.shortLabel,
                    subtitle = effect.description,
                    claimState = claimState,
                    onWatchAdOrApply = { onSelectAmbientEffect(effect) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ambient_effect_card_${effect.id}"),
                    previewSlot = {
                        MiniKeyboardEffectPreview(
                            effect = effect,
                            palette = settings.palette,
                            keycapStyle = settings.keycapStyle,
                            glowIntensity = settings.glowIntensity,
                            animationSpeed = settings.animationSpeed,
                            timeProvider = timeProvider,
                            showKeyBorders = settings.showKeyBorders,
                            showTopStrip = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                        )
                    }
                )
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.touchResponsesLuxuryItems(
    settings: KeyboardSettings,
    resolvedVip: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    timeProvider: () -> Float,
    selectedCategory: TouchEffectCategory,
    filteredEffects: List<TouchTypingEffect>,
    specialTotalCount: Int,
    selectedSpecialCategory: com.example.model.SpecialEffectCategory?,
    onSelectSpecialCategory: (com.example.model.SpecialEffectCategory?) -> Unit,
    hasPreviousThemeBackup: Boolean,
    onRestorePreviousTheme: () -> Unit,
    specialCardPulseStarts: Map<String, Float>,
    onSelectCategory: (TouchEffectCategory) -> Unit,
    onTurnOffTouch: () -> Unit,
    onPreviewSpecialEffect: (TouchTypingEffect) -> Unit,
    onApplySpecialEffect: (TouchTypingEffect) -> Unit,
    onQuickApplyTouchEffect: (TouchTypingEffect) -> Unit,
    onOpenTouchCustomizer: (TouchTypingEffect) -> Unit
) {
    val offSelected = settings.touchEffect == TouchTypingEffect.NONE

    item(key = "touch_filter_pills") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "touch_off_pill") {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (offSelected) listOf(Color(0xFF182766), Color(0xFF0C1436))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (offSelected) 1.6.dp else 1.1.dp,
                            brush = if (offSelected) LegendaryNeonGlassBorder else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = onTurnOffTouch)
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                        .testTag("touch_effect_none"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (offSelected) "Off ✓" else "Off",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (offSelected) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
            items(TouchEffectCategory.entries) { cat ->
                val active = cat == selectedCategory
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (active) listOf(Color(0xFF182766), Color(0xFF0C1436))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (active) 1.6.dp else 1.1.dp,
                            brush = if (active) LegendaryNeonGlassBorder else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("touch_category_tab_${cat.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cat.label,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
        }
    }

    if (selectedCategory == TouchEffectCategory.SPECIAL_EFFECTS) {
        specialEffectsLuxuryItems(
            effects = filteredEffects,
            totalCount = specialTotalCount,
            selectedSpecialCategory = selectedSpecialCategory,
            onSelectSpecialCategory = onSelectSpecialCategory,
            isVipUnlocked = resolvedVip,
            claimRefreshTick = claimRefreshTick,
            onGetItemClaimState = onGetItemClaimState,
            hasPreviousThemeBackup = hasPreviousThemeBackup,
            onRestorePreviousTheme = onRestorePreviousTheme,
            settings = settings,
            timeProvider = timeProvider,
            specialCardPulseStarts = specialCardPulseStarts,
            onPreviewSpecialEffect = onPreviewSpecialEffect,
            onApplySpecialEffect = onApplySpecialEffect
        )
        return
    }

    val touchRows = filteredEffects.chunked(2)
    items(
        items = touchRows,
        key = { row -> "touch_row_${row.first().id}" }
    ) { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            pair.forEach { fx ->
                val selected = settings.touchEffect == fx
                val cat = if (fx == TouchTypingEffect.NONE) {
                    SectionCategory.CUSTOM_BACKGROUND
                } else {
                    MonetizationKeys.touchEffectCategory(fx)
                }
                val key = MonetizationKeys.touchEffectKey(fx)
                val claimState = remember(claimRefreshTick, selected, resolvedVip, fx) {
                    onGetItemClaimState(key, cat, selected)
                }
                AdClaimableItemCard(
                    title = fx.shortLabel,
                    subtitle = fx.description,
                    claimState = claimState,
                    onWatchAdOrApply = { onQuickApplyTouchEffect(fx) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("touch_effect_card_${fx.id}"),
                    previewSlot = {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            MiniKeyboardEffectPreview(
                                touchEffect = fx,
                                palette = settings.palette,
                                glowIntensity = settings.glowIntensity,
                                timeProvider = timeProvider,
                                showKeyBorders = settings.showKeyBorders,
                                bannerPresetId = BannerPresetCatalog.defaultBannerForTouchEffect(fx),
                                dimAlpha = CustomBackgroundManager.DEFAULT_DIM_ALPHA,
                                showTopStrip = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(NeonCyanContainer)
                                    .border(0.9.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                    .clickable { onOpenTouchCustomizer(fx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Customize ${fx.shortLabel}",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.themesLuxuryItems(
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    resolvedVip: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    downloadedThemeIds: Set<String>,
    downloadingThemeIds: Set<String>,
    timeProvider: () -> Float,
    selectedStudioThemeCat: String,
    onSelectStudioThemeCat: (String) -> Unit,
    onQuickApplyKeyboardTheme: (KeyboardThemeItem) -> Unit,
    selectedCategory: ComboCategory,
    filteredCombos: List<ComboThemePreset>,
    onSelectCategory: (ComboCategory) -> Unit,
    onOpenComboCustomizer: (ComboThemePreset) -> Unit,
    onQuickApplyCombo: (ComboThemePreset) -> Unit
) {
    item(key = "studio_51_header") {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SectionTitle(title = "Studio & Glass Themes (${KeyboardThemesCatalog.allThemes.size})")
            Text(
                text = "Glass Effect + Classic & Soft Light/Dark palettes with built-in backdrop art",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextSecondary
            )
        }
    }

    item(key = "studio_51_filter_pills") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(KeyboardThemesCatalog.categories) { cat ->
                val selected = cat == selectedStudioThemeCat
                val count = KeyboardThemesCatalog.byCategory(cat).size
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (selected) listOf(Color(0xFF182766), Color(0xFF0C1436))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (selected) 1.6.dp else 1.1.dp,
                            brush = if (selected) LegendaryNeonGlassBorder else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectStudioThemeCat(cat) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("kb_theme_filter_$cat"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$cat ($count)",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
        }
    }

    val studioThemes = KeyboardThemesCatalog.byCategory(selectedStudioThemeCat)
    items(
        items = studioThemes.chunked(2),
        key = { row -> "kb_theme_row_${row.first().id}" }
    ) { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            pair.forEach { kbTheme ->
                val isActive = customPhotoTheme.keyboardThemeId == kbTheme.id &&
                    settings.effect == RgbEffect.NORMAL_DEFAULT
                val key = MonetizationKeys.studioThemeKey(kbTheme.id)
                val claimState = remember(claimRefreshTick, isActive, resolvedVip, kbTheme.id) {
                    onGetItemClaimState(key, SectionCategory.THEME, isActive)
                }
                AdClaimableItemCard(
                    title = kbTheme.name,
                    subtitle = "${kbTheme.category} • #${kbTheme.id}",
                    claimState = claimState,
                    onWatchAdOrApply = { onQuickApplyKeyboardTheme(kbTheme) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kb_theme_card_${kbTheme.id}"),
                    previewSlot = {
                        MiniKeyboardEffectPreview(
                            keyboardTheme = kbTheme,
                            showKeyBorders = settings.showKeyBorders,
                            timeProvider = timeProvider,
                            showTopStrip = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                        )
                    }
                )
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    item(key = "combo_packs_section_header") {
        Column(
            modifier = Modifier.padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SectionTitle(title = "Animated Combo Packs")
            Text(
                text = "HD artwork paired with live RGB waves and optical keycap tuning",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextSecondary
            )
        }
    }

    item(key = "themes_filter_pills") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(ComboCategory.entries) { category ->
                val selected = category == selectedCategory
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (selected) listOf(Color(0xFF182766), Color(0xFF0C1436))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (selected) 1.6.dp else 1.1.dp,
                            brush = if (selected) LegendaryNeonGlassBorder else FlagshipGlassRimSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectCategory(category) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category.label,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
        }
    }

    val comboRows = filteredCombos.chunked(2)
    items(
        items = comboRows,
        key = { row -> "combo_row_${row.first().id}" }
    ) { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            pair.forEach { combo ->
                val isDownloading = combo.id in downloadingThemeIds
                val isActive = (customPhotoTheme.downloadedThemeId == combo.id ||
                    (!combo.bannerPresetId.isNullOrBlank() && customPhotoTheme.presetId == combo.bannerPresetId)) &&
                    settings.effect == combo.effect &&
                    settings.palette == combo.palette
                val cat = if (combo.isCloudFree) SectionCategory.CUSTOM_BACKGROUND else SectionCategory.THEME
                val key = MonetizationKeys.comboThemeKey(combo.id)
                val claimState = remember(claimRefreshTick, isActive, resolvedVip, combo.id) {
                    val base = onGetItemClaimState(key, cat, isActive)
                    if (isDownloading) base.copy(actionButtonText = "Applying…") else base
                }
                AdClaimableItemCard(
                    title = combo.title,
                    subtitle = combo.subtitle,
                    claimState = claimState,
                    onWatchAdOrApply = { onQuickApplyCombo(combo) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("combo_card_${combo.id}"),
                    previewSlot = {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            MiniKeyboardEffectPreview(
                                effect = combo.effect,
                                palette = combo.palette,
                                keycapStyle = settings.keycapStyle,
                                glowIntensity = settings.glowIntensity,
                                animationSpeed = settings.animationSpeed,
                                timeProvider = timeProvider,
                                showKeyBorders = settings.showKeyBorders,
                                bannerPresetId = combo.bannerPresetId,
                                remoteImageUrl = combo.remoteImageUrl,
                                gradientColors = combo.previewColors,
                                showTopStrip = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(NeonCyanContainer)
                                    .border(0.9.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                    .clickable { onOpenComboCustomizer(combo) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Customize ${combo.title}",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VipCornerPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(pillShape)
            .background(Color(0xFF241911).copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, LegendarySatinGoldBorder), pillShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WorkspacePremium,
            contentDescription = null,
            tint = Color(0xFFFFE58F),
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFE58F)
        )
    }
}

@Composable
private fun FreeCornerPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        color = PillIceBlueText,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(PillIceBlueBg)
            .border(0.9.dp, PillIceBlueBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
internal fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = NeonCyan
    )
}

@Composable
internal fun TuningSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Text(
                text = valueLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeonCyan
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NeonCyan,
                activeTrackColor = NeonCyan,
                inactiveTrackColor = GlassBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = GlassCardInner,
                uncheckedBorderColor = GlassBorderStrong
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun LazyListScope.specialEffectsLuxuryItems(
    effects: List<TouchTypingEffect>,
    totalCount: Int,
    selectedSpecialCategory: com.example.model.SpecialEffectCategory?,
    onSelectSpecialCategory: (com.example.model.SpecialEffectCategory?) -> Unit,
    isVipUnlocked: Boolean,
    claimRefreshTick: Int,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState,
    hasPreviousThemeBackup: Boolean,
    onRestorePreviousTheme: () -> Unit,
    settings: KeyboardSettings,
    timeProvider: () -> Float,
    specialCardPulseStarts: Map<String, Float>,
    onPreviewSpecialEffect: (TouchTypingEffect) -> Unit,
    onApplySpecialEffect: (TouchTypingEffect) -> Unit
) {
    item(key = "special_effects_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SectionTitle(title = "Special Effects ($totalCount)")
                    Text(
                        text = if (isVipUnlocked) {
                            "VIP Active — tap any effect to apply with its matching background."
                        } else {
                            "Watch 2 rewarded ads to unlock each effect for 15 days. Preview is always free."
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = TextSecondary
                    )
                }
            }
            if (hasPreviousThemeBackup) {
                OutlinedButton(
                    onClick = onRestorePreviousTheme,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.72f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0C1536),
                        contentColor = NeonCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_restore_previous_theme")
                ) {
                    Text(
                        text = "Restore Previous Theme",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    item(key = "special_effects_category_chips") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "se_cat_all") {
                val active = selectedSpecialCategory == null
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (active) listOf(Color(0xFF00B4D8), Color(0xFF7B2FFF))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) NeonCyan else FlagshipGlassRimSubtle.let { Color(0xFF334155) },
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectSpecialCategory(null) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("special_cat_chip_all"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All ($totalCount)",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
            items(
                items = com.example.model.SpecialEffectCategory.entries,
                key = { cat -> "se_cat_${cat.id}" }
            ) { cat ->
                val active = selectedSpecialCategory == cat
                val accent = Color(cat.accentHex)
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (active) listOf(accent.copy(alpha = 0.42f), Color(0xFF1E1B4B))
                                else listOf(Color(0xFF0F183E), Color(0xFF06091A))
                            )
                        )
                        .border(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) accent else Color(0xFF334155),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectSpecialCategory(cat) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("special_cat_chip_${cat.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${cat.displayName} (10)",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Color(0xFFA7B7DC)
                    )
                }
            }
        }
    }

    items(
        items = effects,
        key = { fx -> "special_fx_${fx.id}" }
    ) { fx ->
        val isApplied = settings.touchEffect == fx
        val claimState = remember(claimRefreshTick, isApplied, isVipUnlocked, fx) {
            onGetItemClaimState(
                MonetizationKeys.touchEffectKey(fx),
                SectionCategory.SPECIAL_EFFECT,
                isApplied
            )
        }
        SpecialTouchEffectCard(
            effect = fx,
            isApplied = isApplied,
            isVipUnlocked = isVipUnlocked,
            claimState = claimState,
            timeProvider = timeProvider,
            previewPulseStartSec = specialCardPulseStarts[fx.id],
            onPreview = { onPreviewSpecialEffect(fx) },
            onApply = { onApplySpecialEffect(fx) },
            modifier = Modifier.testTag("special_effect_card_${fx.id}")
        )
    }
}

