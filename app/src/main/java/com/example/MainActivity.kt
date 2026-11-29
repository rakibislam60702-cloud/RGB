package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PermDeviceInformation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PermDeviceInformation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CustomPhotoTheme
import com.example.data.LicenseUiState
import com.example.model.AppUiLanguage
import com.example.model.AppUiStrings
import com.example.model.LanguagePackUiState
import com.example.model.LocalAppStrings
import com.example.model.appStringsFor
import com.example.ui.components.FeatureTourCoordinates
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.FinalLifetimeVipAutoBanner
import com.example.ui.components.LifetimeUnlockScreen
import com.example.ui.components.SilentFeatureTourOverlay
import com.example.ui.components.StartupSetupStepper
import com.example.ui.components.StudioEffectsCategory
import com.example.ui.components.UnlockPaywallFocus
import com.example.ui.screens.DeviceInfoScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.LanguagesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.GlassNavSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.luminousGlassCard
import androidx.compose.ui.graphics.Color as ComposeColor
import com.example.security.AntiTamperGuard
import com.example.security.StartupRecoveryTracker
import com.example.ui.theme.ProRgbKeyboardTheme
import com.example.ui.theme.midnightNavyIndigoWallpaper
import com.example.viewmodel.StudioViewModel

private enum class StudioTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    STUDIO(
        selectedIcon = Icons.Filled.Keyboard,
        unselectedIcon = Icons.Outlined.Keyboard,
        testTag = "nav_tab_studio"
    ),
    LANGUAGES(
        selectedIcon = Icons.Filled.Translate,
        unselectedIcon = Icons.Outlined.Translate,
        testTag = "nav_tab_languages"
    ),
    EFFECTS(
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_effects"
    ),
    HARDWARE(
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_hardware"
    ),
    SETTINGS(
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    ),
    DEVICE_INFO(
        selectedIcon = Icons.Filled.PermDeviceInformation,
        unselectedIcon = Icons.Outlined.PermDeviceInformation,
        testTag = "nav_tab_device_info"
    );

    fun label(strings: AppUiStrings): String = when (this) {
        STUDIO -> strings.navStudio
        LANGUAGES -> strings.navLanguages
        EFFECTS -> strings.navEffects
        HARDWARE -> strings.navFeel
        SETTINGS -> strings.navSettings
        DEVICE_INFO -> strings.navDeviceInfo
    }
}

class MainActivity : ComponentActivity() {

    private var windowFocusTick by mutableIntStateOf(0)
    private var openUnlockTrigger by mutableIntStateOf(0)
    private var openSettingsTrigger by mutableIntStateOf(0)
    private var openThemeCustomizerTrigger by mutableIntStateOf(0)

    // MainActivity extends ComponentActivity (does not host Fragments); transitive fragment 1.1.0 is unused.
    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result is automatically observed by RgbKeyboardService next time mic is tapped
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { AntiTamperGuard.verifyOrTerminate(this) }
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        }
        runCatching { handleIncomingIntent(intent) }.onFailure {
            StartupRecoveryTracker.recordRecovery(
                component = "Launch Action",
                userFriendlyReason = "Opened main keyboard studio safely."
            )
        }
        setContent {
            ProRgbKeyboardTheme {
                ProRgbKeyboardApp(
                    windowFocusTick = windowFocusTick,
                    openUnlockTrigger = openUnlockTrigger,
                    openSettingsTrigger = openSettingsTrigger,
                    openThemeCustomizerTrigger = openThemeCustomizerTrigger
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { handleIncomingIntent(intent) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            windowFocusTick++
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        runCatching {
            if (intent?.getBooleanExtra(EXTRA_REQUEST_AUDIO_PERMISSION, false) == true) {
                intent.removeExtra(EXTRA_REQUEST_AUDIO_PERMISSION)
                val granted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_MIC_PROMPTED_ONCE, true)
                        .apply()
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
            if (intent?.getBooleanExtra(EXTRA_OPEN_UNLOCK_SCREEN, false) == true) {
                intent.removeExtra(EXTRA_OPEN_UNLOCK_SCREEN)
                openUnlockTrigger++
            }
            if (intent?.getBooleanExtra(EXTRA_OPEN_KEYBOARD_SETTINGS, false) == true) {
                intent.removeExtra(EXTRA_OPEN_KEYBOARD_SETTINGS)
                openSettingsTrigger++
            }
            if (intent?.getBooleanExtra(EXTRA_OPEN_THEME_CUSTOMIZER, false) == true) {
                intent.removeExtra(EXTRA_OPEN_THEME_CUSTOMIZER)
                openThemeCustomizerTrigger++
            }
        }
    }

    companion object {
        const val EXTRA_REQUEST_AUDIO_PERMISSION = "extra_request_audio_permission"
        const val EXTRA_OPEN_UNLOCK_SCREEN = "extra_open_unlock_screen"
        const val EXTRA_OPEN_KEYBOARD_SETTINGS = "extra_open_keyboard_settings"
        const val EXTRA_OPEN_THEME_CUSTOMIZER = "extra_open_theme_customizer"
        private const val PREFS_PERMISSIONS = "rakib_permissions_prefs"
        private const val KEY_MIC_PROMPTED_ONCE = "mic_permission_prompted_once"
    }
}

@Composable
fun ProRgbKeyboardApp(
    windowFocusTick: Int = 0,
    openUnlockTrigger: Int = 0,
    openSettingsTrigger: Int = 0,
    openThemeCustomizerTrigger: Int = 0,
    viewModel: StudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val appUiLanguage by viewModel.appUiLanguage.collectAsStateWithLifecycle()
    val appStrings = remember(appUiLanguage) { appStringsFor(appUiLanguage) }
    val navLabelFont = FontFamily.Default
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customPhotoTheme by viewModel.customPhotoTheme.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val isFirebaseConnected by viewModel.isFirebaseConnected.collectAsStateWithLifecycle()
    val lastFirebaseSyncMs by viewModel.lastFirebaseSyncMs.collectAsStateWithLifecycle()
    val languagePacks by viewModel.languagePacks.collectAsStateWithLifecycle()
    val playgroundText by viewModel.playgroundText.collectAsStateWithLifecycle()
    val clipboardClips by viewModel.clipboardClips.collectAsStateWithLifecycle()
    val hasFreshTextClip by viewModel.hasFreshTextClip.collectAsStateWithLifecycle()
    val downloadedThemeIds by viewModel.downloadedThemeIds.collectAsStateWithLifecycle()
    val downloadingThemeIds by viewModel.downloadingThemeIds.collectAsStateWithLifecycle()
    val showStartupStepper by viewModel.showStartupStepper.collectAsStateWithLifecycle()
    val showFeatureTour by viewModel.showFeatureTour.collectAsStateWithLifecycle()
    val showFinalVipBanner by viewModel.showFinalVipBanner.collectAsStateWithLifecycle()
    val startupRecoveryMessage by viewModel.startupRecoveryMessage.collectAsStateWithLifecycle()
    val featureTourCoordinates = remember { FeatureTourCoordinates() }
    var activeTourTarget by remember { mutableStateOf<FeatureTourTarget?>(null) }

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.STUDIO) }
    var selectedEffectsCategory by rememberSaveable { mutableStateOf(StudioEffectsCategory.TOUCH_RESPONSES) }
    var effectsCategoryJumpTrigger by remember { mutableIntStateOf(0) }
    var showVipUnlockModal by rememberSaveable { mutableStateOf(false) }
    var unlockModalFocus by rememberSaveable { mutableStateOf(UnlockPaywallFocus.VIP_FEATURES) }

    val openVipModal: (UnlockPaywallFocus) -> Unit = { focus ->
        unlockModalFocus = focus
        showVipUnlockModal = true
    }

    LaunchedEffect(showFeatureTour) {
        if (showFeatureTour) {
            currentTab = StudioTab.STUDIO
        }
    }

    LaunchedEffect(openUnlockTrigger) {
        if (openUnlockTrigger > 0) {
            val freshState = viewModel.refreshAndGetLicenseState()
            if (!freshState.isAllUnlocked) {
                val targetFocus = if (freshState.isPaidOrAdminVip && !freshState.isBanglishUnlocked) {
                    UnlockPaywallFocus.BANGLISH
                } else {
                    UnlockPaywallFocus.VIP_FEATURES
                }
                openVipModal(targetFocus)
            }
        }
    }

    LaunchedEffect(openSettingsTrigger) {
        if (openSettingsTrigger > 0) {
            currentTab = StudioTab.SETTINGS
        }
    }

    LaunchedEffect(openThemeCustomizerTrigger) {
        if (openThemeCustomizerTrigger > 0) {
            currentTab = StudioTab.EFFECTS
        }
    }

    LaunchedEffect(licenseState.isAllUnlocked) {
        if (licenseState.isAllUnlocked) {
            showVipUnlockModal = false
        }
    }

    LaunchedEffect(currentTab) {
        if (currentTab == StudioTab.DEVICE_INFO) {
            viewModel.syncDeviceInfoOnResume()
        }
    }

    BackHandler(enabled = showFeatureTour) {
        viewModel.finishOrSkipFeatureTour()
    }

    BackHandler(enabled = showVipUnlockModal) {
        showVipUnlockModal = false
    }

    BackHandler(enabled = !showVipUnlockModal && !showFeatureTour && currentTab != StudioTab.STUDIO) {
        currentTab = StudioTab.STUDIO
    }

    // Re-check IME & license status immediately when system dialogs close
    LaunchedEffect(windowFocusTick) {
        if (windowFocusTick > 0) {
            viewModel.refreshImeStatus()
            viewModel.refreshLicenseState()
        }
    }

    // Automatically re-check Android IME enabled & default status, license, languages, and clipboard on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
                viewModel.syncDeviceInfoOnResume()
                viewModel.refreshClipboard()
                viewModel.refreshDownloadedLanguages()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openImeSettings: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val showImePicker: () -> Unit = {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        runCatching { imm?.showInputMethodPicker() }
        viewModel.refreshImeStatus()
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .midnightNavyIndigoWallpaper()
        ) {
            val useNavRail = maxWidth >= 600.dp

            if (useNavRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = GlassNavSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.label(appStrings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        fontFamily = navLabelFont,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ComposeColor.White,
                                    selectedTextColor = ComposeColor.White,
                                    indicatorColor = GlassCardSelected,
                                    unselectedIconColor = ComposeColor.White.copy(alpha = 0.72f),
                                    unselectedTextColor = ComposeColor.White.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        TabContent(
                            currentTab = currentTab,
                            appUiLanguage = appUiLanguage,
                            settings = settings,
                            customPhotoTheme = customPhotoTheme,
                            imeStatus = imeStatus,
                            licenseState = licenseState,
                            isFirebaseConnected = isFirebaseConnected,
                            lastFirebaseSyncMs = lastFirebaseSyncMs,
                            languagePacks = languagePacks,
                            playgroundText = playgroundText,
                            clipboardClips = clipboardClips,
                            hasFreshTextClip = hasFreshTextClip,
                            downloadedThemeIds = downloadedThemeIds,
                            downloadingThemeIds = downloadingThemeIds,
                            viewModel = viewModel,
                            onOpenImeSettings = openImeSettings,
                            onShowImePicker = showImePicker,
                            onOpenUnlockScreen = { openVipModal(UnlockPaywallFocus.VIP_FEATURES) },
                            onOpenBanglishVip = { openVipModal(UnlockPaywallFocus.BANGLISH) },
                            onOpenHardwareSettings = { currentTab = StudioTab.HARDWARE },
                            onOpenLanguagesTab = { currentTab = StudioTab.LANGUAGES },
                            onOpenThemeCustomizer = { currentTab = StudioTab.EFFECTS },
                            selectedEffectsCategory = selectedEffectsCategory,
                            effectsCategoryJumpTrigger = effectsCategoryJumpTrigger,
                            onSelectEffectsCategory = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                            },
                            onOpenEffectsCategoryFromHome = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                                currentTab = StudioTab.EFFECTS
                            },
                            isFeatureTourActive = showFeatureTour,
                            activeTourTarget = activeTourTarget,
                            featureTourCoordinates = featureTourCoordinates
                        )
                    }
                }
            } else {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = ComposeColor.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        Surface(
                            color = GlassNavSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    drawLine(
                                        brush = FlagshipCyanMagentaBrush,
                                        start = Offset(0f, 0f),
                                        end = Offset(size.width, 0f),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                                .navigationBarsPadding()
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val itemWidth = (maxWidth / StudioTab.entries.size.toFloat()).coerceAtLeast(66.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StudioTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val tabLabel = tab.label(appStrings)
                                        Column(
                                            modifier = Modifier
                                                .width(itemWidth)
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { currentTab = tab }
                                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                                .testTag(tab.testTag),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (selected) GlassCardSelected
                                                        else ComposeColor.Transparent
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel,
                                                    tint = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.72f),
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                            Text(
                                                text = tabLabel,
                                                fontFamily = navLabelFont,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        TabContent(
                            currentTab = currentTab,
                            appUiLanguage = appUiLanguage,
                            settings = settings,
                            customPhotoTheme = customPhotoTheme,
                            imeStatus = imeStatus,
                            licenseState = licenseState,
                            isFirebaseConnected = isFirebaseConnected,
                            lastFirebaseSyncMs = lastFirebaseSyncMs,
                            languagePacks = languagePacks,
                            playgroundText = playgroundText,
                            clipboardClips = clipboardClips,
                            hasFreshTextClip = hasFreshTextClip,
                            downloadedThemeIds = downloadedThemeIds,
                            downloadingThemeIds = downloadingThemeIds,
                            viewModel = viewModel,
                            onOpenImeSettings = openImeSettings,
                            onShowImePicker = showImePicker,
                            onOpenUnlockScreen = { openVipModal(UnlockPaywallFocus.VIP_FEATURES) },
                            onOpenBanglishVip = { openVipModal(UnlockPaywallFocus.BANGLISH) },
                            onOpenHardwareSettings = { currentTab = StudioTab.HARDWARE },
                            onOpenLanguagesTab = { currentTab = StudioTab.LANGUAGES },
                            onOpenThemeCustomizer = { currentTab = StudioTab.EFFECTS },
                            selectedEffectsCategory = selectedEffectsCategory,
                            effectsCategoryJumpTrigger = effectsCategoryJumpTrigger,
                            onSelectEffectsCategory = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                            },
                            onOpenEffectsCategoryFromHome = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                                currentTab = StudioTab.EFFECTS
                            },
                            isFeatureTourActive = showFeatureTour,
                            activeTourTarget = activeTourTarget,
                            featureTourCoordinates = featureTourCoordinates
                        )
                    }
                }
            }

            // Stage 0: Mandatory Internet & Server Verification Gate on First Launch / Clear Data
            if (!licenseState.isServerVerified) {
                ServerVerificationGateOverlay(
                    licenseState = licenseState,
                    onRetry = viewModel::retryServerVerification
                )
            } else {
                // Stage 1: Clean One-Time Startup Setup Stepper (requests Mic + Phone + Notifications once together & hides forever)
                if (showStartupStepper) {
                    StartupSetupStepper(
                        imeStatus = imeStatus,
                        onOpenImeSettings = openImeSettings,
                        onShowImePicker = showImePicker,
                        onCompleteSetup = viewModel::completeStartupStepper
                    )
                }

                // Stage 2: 100% Silent Bouncing Green/Red Arrow Feature Tour with fixed top-right "Skip ✕"
                if (!showStartupStepper && showFeatureTour && !showVipUnlockModal) {
                    SilentFeatureTourOverlay(
                        coordinates = featureTourCoordinates,
                        imeStatus = imeStatus,
                        onActiveTargetChanged = { activeTourTarget = it },
                        onFinishOrSkip = viewModel::finishOrSkipFeatureTour
                    )
                }

                // Stage 3: Auto-Disappearing Final Lifetime VIP Banner (fades out completely after 3 seconds, non-blocking)
                FinalLifetimeVipAutoBanner(
                    visible = showFinalVipBanner,
                    freeTrialDays = licenseState.adminConfig.freeTrialDays
                )

                // Dismissible 2-Card Dynamic Remote Pricing VIP Unlock Modal (Card 1 RGB/VIP + Card 2 Indian Romanized Bengali)
                if (showVipUnlockModal && !licenseState.isAllUnlocked) {
                    LifetimeUnlockScreen(
                        licenseState = licenseState,
                        initialFocus = unlockModalFocus,
                        generateDiscountedAmount = viewModel::generateDiscountedUniqueAmount,
                        registerPendingPayment = viewModel::registerPendingPayment,
                        buildUpiQrPayload = viewModel::buildUpiQrPayload,
                        createUpiPaymentIntent = viewModel::createOfficialUpiIntent,
                        onVerifyUpiResult = viewModel::verifyUpiPaymentResult,
                        onDismiss = { showVipUnlockModal = false }
                    )
                }
            }

            if (!startupRecoveryMessage.isNullOrBlank()) {
                StartupRecoveryBanner(
                    message = startupRecoveryMessage.orEmpty(),
                    onDismiss = viewModel::dismissStartupRecoveryMessage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun StartupRecoveryBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .luminousGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderBrush = FlagshipGoldAmberBrush,
                borderWidth = 1.2.dp,
                glowColor = NeonAmber,
                glowElevation = 10.dp,
                surfaceColor = GlassCardSurface
            )
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("startup_recovery_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = NeonAmber,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            color = ComposeColor.White,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .size(48.dp)
                .testTag("btn_dismiss_startup_recovery")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Dismiss recovery notice",
                tint = ComposeColor.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ServerVerificationGateOverlay(
    licenseState: LicenseUiState,
    onRetry: () -> Unit
) {
    val isConnecting = licenseState.isVerifyingServer
    val titleText = if (isConnecting) {
        "Connecting to Cloud Server..."
    } else {
        "Internet Connection Required"
    }
    val messageText = if (isConnecting) {
        "Verifying your device license and syncing trial status with cloud auto-sync."
    } else {
        licenseState.verificationErrorMessage ?: "Internet connection required to connect and start trial"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComposeColor(0xE8060914))
            .clickable(enabled = true, onClick = {})
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .luminousGlassCard(
                    shape = RoundedCornerShape(26.dp),
                    borderBrush = if (isConnecting) FlagshipEmeraldCyanBrush else FlagshipGoldAmberBrush,
                    borderWidth = 1.5.dp,
                    glowColor = if (isConnecting) NeonCyan else NeonAmber,
                    glowElevation = 18.dp,
                    surfaceColor = GlassCardSurface
                )
                .padding(24.dp)
                .testTag("server_verification_gate_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        if (isConnecting) NeonCyan.copy(alpha = 0.16f) else NeonAmber.copy(alpha = 0.16f)
                    )
                    .border(
                        1.5.dp,
                        if (isConnecting) NeonCyan else NeonAmber,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = NeonCyan,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = "Internet connection required",
                        tint = NeonAmber,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = titleText,
                fontFamily = SpaceGroteskFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ComposeColor.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = messageText,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                color = if (isConnecting) ComposeColor.White.copy(alpha = 0.85f) else NeonAmber,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("server_verification_gate_message")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassCardInner)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Device RK-ID",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = ComposeColor.White.copy(alpha = 0.75f)
                )
                Text(
                    text = licenseState.deviceId,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
            }

            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnecting) NeonEmerald else NeonCyan,
                    contentColor = ComposeColor(0xFF040914)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_retry_server_verification")
            ) {
                Icon(
                    imageVector = if (isConnecting) Icons.Filled.CloudSync else Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isConnecting) "Re-check Connection" else "Retry Connection",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = "Cloud Auto-Sync connects automatically once active internet is detected.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = ComposeColor.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TabContent(
    currentTab: StudioTab,
    appUiLanguage: AppUiLanguage,
    settings: com.example.model.KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    imeStatus: com.example.model.ImeStatus,
    licenseState: LicenseUiState,
    isFirebaseConnected: Boolean,
    lastFirebaseSyncMs: Long,
    languagePacks: List<LanguagePackUiState>,
    playgroundText: String,
    clipboardClips: List<String>,
    hasFreshTextClip: Boolean,
    downloadedThemeIds: Set<String>,
    downloadingThemeIds: Set<String>,
    viewModel: StudioViewModel,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onOpenUnlockScreen: () -> Unit,
    onOpenBanglishVip: () -> Unit,
    onOpenHardwareSettings: () -> Unit,
    onOpenLanguagesTab: () -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    selectedEffectsCategory: StudioEffectsCategory,
    effectsCategoryJumpTrigger: Int,
    onSelectEffectsCategory: (StudioEffectsCategory) -> Unit,
    onOpenEffectsCategoryFromHome: (StudioEffectsCategory) -> Unit,
    isFeatureTourActive: Boolean,
    activeTourTarget: FeatureTourTarget?,
    featureTourCoordinates: FeatureTourCoordinates
) {
    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
        when (tab) {
            StudioTab.STUDIO -> StudioScreen(
                settings = settings,
                customPhotoTheme = customPhotoTheme,
                imeStatus = imeStatus,
                licenseState = licenseState,
                languagePacks = languagePacks,
                playgroundText = playgroundText,
                clipboardClips = clipboardClips,
                hasFreshTextClip = hasFreshTextClip,
                onOpenImeSettings = onOpenImeSettings,
                onShowImePicker = onShowImePicker,
                onOpenUnlockScreen = onOpenUnlockScreen,
                onOpenBanglishVip = onOpenBanglishVip,
                onSelectLanguageById = { langId ->
                    if (!viewModel.selectLanguageById(langId)) {
                        if (langId == com.example.model.LanguageCatalog.BANGLISH_ID) {
                            onOpenBanglishVip()
                        } else {
                            onOpenUnlockScreen()
                        }
                    }
                },
                onToggleLanguage = {
                    viewModel.toggleLanguage(onVipLocked = onOpenBanglishVip)
                },
                onSelectEffect = viewModel::setEffect,
                onSelectPalette = viewModel::setPalette,
                onCycleEffect = viewModel::cycleEffect,
                onPlaygroundCommit = viewModel::onPlaygroundCommit,
                onPlaygroundApplySuggestion = viewModel::onPlaygroundApplySuggestion,
                onPlaygroundBackspace = viewModel::onPlaygroundBackspace,
                onPlaygroundDeleteWord = viewModel::onPlaygroundDeleteWord,
                onPlaygroundSpace = viewModel::onPlaygroundSpace,
                onPlaygroundEnter = viewModel::onPlaygroundEnter,
                onClearPlayground = viewModel::clearPlaygroundText,
                onCopyPlayground = viewModel::copyPlaygroundToClipboard,
                onRefreshClipboard = viewModel::refreshClipboard,
                onRemoveClipboardItem = viewModel::removeClipboardItem,
                onClearClipboard = viewModel::clearClipboard,
                onMarkClipboardPasted = viewModel::markClipboardPasted,
                onKeyFeedback = viewModel::triggerKeyFeedback,
                onOpenHardwareSettings = onOpenHardwareSettings,
                onOpenLanguagesTab = onOpenLanguagesTab,
                onOpenEffectsCategory = onOpenEffectsCategoryFromHome,
                downloadedThemeIds = downloadedThemeIds,
                downloadingThemeIds = downloadingThemeIds,
                onSelectTouchEffect = viewModel::setTouchEffect,
                onApplyDefaultBlack = viewModel::applyDefaultBlackBackdropPreservingTouch,
                onApplyComboTheme = viewModel::applyComboTheme,
                onDownloadComboTheme = { combo -> viewModel.downloadComboTheme(combo, applyAfterDownload = true) },
                onApplyBannerPhotoPreservingTouch = viewModel::applyBannerPhotoPreservingTouch,
                onSaveCroppedPhotoBitmap = viewModel::saveCroppedPhotoBitmap,
                onSelectKeyboardFont = viewModel::selectKeyboardFont,
                isFeatureTourActive = isFeatureTourActive,
                activeTourTarget = activeTourTarget,
                featureTourCoordinates = featureTourCoordinates
            )

            StudioTab.LANGUAGES -> LanguagesScreen(
                languagePacks = languagePacks,
                licenseState = licenseState,
                onDownloadAndEnable = { langId ->
                    viewModel.downloadAndEnableLanguage(langId, activateImmediately = true)
                },
                onToggleEnabled = viewModel::setLanguageEnabled,
                onSelectLanguage = { langId ->
                    if (!viewModel.selectLanguageById(langId)) {
                        onOpenBanglishVip()
                    }
                },
                onOpenUnlockScreen = onOpenUnlockScreen,
                onOpenBanglishVip = onOpenBanglishVip,
                onDeletePack = viewModel::deleteLanguagePack
            )

            StudioTab.EFFECTS -> EffectsScreen(
                settings = settings,
                customPhotoTheme = customPhotoTheme,
                licenseState = licenseState,
                downloadedThemeIds = downloadedThemeIds,
                downloadingThemeIds = downloadingThemeIds,
                selectedCategory = selectedEffectsCategory,
                categoryJumpTrigger = effectsCategoryJumpTrigger,
                onSelectCategory = onSelectEffectsCategory,
                onApplyVipToKeyboard = onOpenUnlockScreen,
                onApplyComboTheme = viewModel::applyComboTheme,
                onDownloadComboTheme = { combo -> viewModel.downloadComboTheme(combo, applyAfterDownload = true) },
                onApplyDefaultBlackPreservingTouch = viewModel::applyDefaultBlackBackdropPreservingTouch,
                onApplyBannerPhotoPreservingTouch = viewModel::applyBannerPhotoPreservingTouch,
                onApplyComboPhotoPreservingTouch = viewModel::applyComboPhotoPreservingTouch,
                onClearAnimationsPreservingBackdrop = viewModel::clearAnimationsPreservingBackdrop,
                onSelectTouchEffect = viewModel::setTouchEffect,
                onApplyCloudAnimation = viewModel::applyCloudAnimation,
                onApplyThemeCustomizerSelection = viewModel::applyThemeCustomizerSelection,
                onPickCustomPhoto = viewModel::saveCustomPhoto,
                onPhotoDimChange = viewModel::setCustomPhotoDim,
                onRemoveCustomPhoto = viewModel::clearCustomPhoto,
                onSelectEffect = viewModel::setEffect,
                onSelectPalette = viewModel::setPalette,
                onSelectKeycapStyle = viewModel::setKeycapStyle,
                onSpeedChange = viewModel::setAnimationSpeed,
                onGlowChange = viewModel::setGlowIntensity,
                onCornerRadiusChange = viewModel::setCornerRadius,
                onShowKeyBordersChange = viewModel::setShowKeyBorders,
                onIlluminatedLegendsChange = viewModel::setIlluminatedLegends,
                onChassisAuraChange = viewModel::setChassisAura
            )

            StudioTab.HARDWARE -> HardwareScreen(
                settings = settings,
                imeStatus = imeStatus,
                licenseState = licenseState,
                languagePacks = languagePacks,
                onSelectSwitchSound = viewModel::setSwitchSound,
                onAuditionSwitch = viewModel::auditionSwitch,
                onHapticEnabledChange = viewModel::setHapticEnabled,
                onHapticStrengthChange = viewModel::setHapticStrength,
                onSelectLanguageById = { langId ->
                    if (!viewModel.selectLanguageById(langId)) {
                        onOpenUnlockScreen()
                    }
                },
                onOpenUnlockScreen = onOpenUnlockScreen,
                onOpenLanguagesTab = onOpenLanguagesTab,
                onHeightPresetChange = viewModel::setHeightPreset,
                onShowToolbarChange = viewModel::setShowToolbar,
                onAutoCapsChange = viewModel::setAutoCapitalize,
                onDoubleSpacePeriodChange = viewModel::setDoubleSpacePeriod,
                onOpenImeSettings = onOpenImeSettings,
                onShowImePicker = onShowImePicker,
                onResetDefaults = viewModel::resetDefaults
            )

            StudioTab.SETTINGS -> SettingsScreen(
                appUiLanguage = appUiLanguage,
                settings = settings,
                licenseState = licenseState,
                onSelectAppUiLanguage = viewModel::setAppUiLanguage,
                onSelectSwitchSound = viewModel::setSwitchSound,
                onHapticEnabledChange = viewModel::setHapticEnabled,
                onSmartSuggestionsChange = viewModel::setSmartSuggestionsEnabled,
                onShowKeyBordersChange = viewModel::setShowKeyBorders,
                onOpenThemeCustomizer = onOpenThemeCustomizer,
                onReplayFeatureGuide = viewModel::replayFeatureTour,
                onOpenUnlockScreen = onOpenUnlockScreen
            )

            StudioTab.DEVICE_INFO -> DeviceInfoScreen(
                licenseState = licenseState,
                isFirebaseConnected = isFirebaseConnected,
                lastFirebaseSyncMs = lastFirebaseSyncMs,
                appVersionLabel = viewModel.appVersionLabel,
                onOpenUnlockScreen = onOpenUnlockScreen
            )
        }
    }
}
