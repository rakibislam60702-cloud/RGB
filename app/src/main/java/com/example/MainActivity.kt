package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.key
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
import com.example.auth.AuthAccountSummary
import com.example.auth.AuthUiState
import com.example.auth.AuthViewModel
import com.example.auth.findActivity
import com.example.data.CustomPhotoTheme
import com.example.data.FirebaseAppRules
import com.example.data.ItemClaimState
import com.example.data.LicenseUiState
import com.example.data.RemoteControlConfig
import com.example.data.RewardAdUiState
import com.example.data.SectionCategory
import com.example.data.UserCloudProfile
import com.example.model.AppUiLanguage
import com.example.model.AppUiStrings
import com.example.model.LanguagePackUiState
import com.example.model.LocalAppStrings
import com.example.model.appStringsFor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.engine.VoiceGuideStep
import com.example.ui.components.DirectEntryGateScreen
import com.example.ui.components.ExternalSettingsFlowType
import com.example.ui.components.FeatureTourCoordinates
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.FinalLifetimeVipAutoBanner
import com.example.ui.components.ForcedNewAppIcon
import com.example.ui.components.SpecialKeyAccessScreen
import com.example.ui.components.RakibNeonPermissionDialog
import com.example.ui.components.SmartVoiceGuideOverlay
import com.example.ui.components.StartupSecurityGate
import com.example.ui.components.StudioEffectsCategory
import com.example.ui.components.defaultItemClaimState
import com.example.ui.screens.AdminSpecialKeyMakerScreen
import com.example.ui.screens.DeviceInfoScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.LanguagesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.LuxuryCyanStroke
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.RoyalViolet
import androidx.compose.ui.graphics.Color as ComposeColor
import com.example.security.AntiTamperGuard
import com.example.security.StartupRecoveryTracker
import com.example.ui.theme.DeepNeonLuxuryColors
import com.example.ui.theme.ProRgbKeyboardTheme
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.midnightNavyIndigoWallpaper
import com.example.ui.theme.rememberNeonBorderBrush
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

    fun accentColor(): ComposeColor = when (this) {
        STUDIO -> NeonCyan
        LANGUAGES -> ElectricPurple
        EFFECTS -> NeonPink
        HARDWARE -> RoyalViolet
        SETTINGS -> LuxuryGold
        DEVICE_INFO -> NeonEmerald
    }

    fun tourTarget(): FeatureTourTarget = when (this) {
        STUDIO -> FeatureTourTarget.NAV_STUDIO
        LANGUAGES -> FeatureTourTarget.NAV_LANGUAGES
        EFFECTS -> FeatureTourTarget.NAV_EFFECTS
        HARDWARE -> FeatureTourTarget.NAV_FEEL
        SETTINGS -> FeatureTourTarget.NAV_SETTINGS
        DEVICE_INFO -> FeatureTourTarget.NAV_DEVICE_INFO
    }
}

class MainActivity : ComponentActivity() {

    private var windowFocusTick by mutableIntStateOf(0)
    private var windowFocusLostTick by mutableIntStateOf(0)
    private var openUnlockTrigger by mutableIntStateOf(0)
    private var openSettingsTrigger by mutableIntStateOf(0)
    private var openThemeCustomizerTrigger by mutableIntStateOf(0)
    private var requestAudioPermissionTrigger by mutableIntStateOf(0)
    private var requestScreenshotPermissionTrigger by mutableIntStateOf(0)
    private var showMicDeniedSettingsTrigger by mutableIntStateOf(0)
    private var showScreenshotDeniedSettingsTrigger by mutableIntStateOf(0)
    private var micPermissionRefreshTick by mutableIntStateOf(0)

    // MainActivity extends ComponentActivity (does not host Fragments); transitive fragment 1.1.0 is unused.
    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val state = com.example.permissions.MicrophonePermissionManager.onPermissionResult(this, granted)
        micPermissionRefreshTick++
        if (state == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED) {
            showMicDeniedSettingsTrigger++
        }
    }

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val screenshotPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        com.example.permissions.KeyboardPermissionHelper.recordStoragePermissionResult(this, results)
        if (!com.example.permissions.KeyboardPermissionHelper.hasScreenshotDetectionPermission(this) &&
            com.example.permissions.KeyboardPermissionHelper.isStoragePermanentlyDenied(this)
        ) {
            showScreenshotDeniedSettingsTrigger++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { AntiTamperGuard.verifyOrTerminate(this) }
        runCatching { com.example.data.FinalKeyboardAndAdsFix.initAndPreloadAds(applicationContext) }
        runCatching { com.example.data.FinalProductionKeyboardSuite.initAndPreloadAds(applicationContext) }
        runCatching { com.example.data.FullAndFinalKeyboardEngine.initAds(applicationContext) }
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
                    windowFocusLostTick = windowFocusLostTick,
                    openUnlockTrigger = openUnlockTrigger,
                    openSettingsTrigger = openSettingsTrigger,
                    openThemeCustomizerTrigger = openThemeCustomizerTrigger,
                    requestAudioPermissionTrigger = requestAudioPermissionTrigger,
                    requestScreenshotPermissionTrigger = requestScreenshotPermissionTrigger,
                    showMicDeniedSettingsTrigger = showMicDeniedSettingsTrigger,
                    showScreenshotDeniedSettingsTrigger = showScreenshotDeniedSettingsTrigger,
                    micPermissionRefreshTick = micPermissionRefreshTick,
                    onRequestSystemAudioPermission = {
                        if (!com.example.permissions.MicrophonePermissionManager.hasPermission(this)) {
                            com.example.permissions.MicrophonePermissionManager.onPromptStarted(this)
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            micPermissionRefreshTick++
                        }
                    },
                    onRequestSystemScreenshotPermission = {
                        screenshotPermissionLauncher.launch(
                            com.example.permissions.KeyboardPermissionHelper.requiredScreenshotPermissionsForApi()
                        )
                    }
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
        } else {
            windowFocusLostTick++
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        runCatching {
            if (intent?.getBooleanExtra(EXTRA_REQUEST_AUDIO_PERMISSION, false) == true) {
                intent.removeExtra(EXTRA_REQUEST_AUDIO_PERMISSION)
                val micState = com.example.permissions.MicrophonePermissionManager.evaluateState(this, this)
                when (micState) {
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED -> Unit
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED -> {
                        showMicDeniedSettingsTrigger++
                    }
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT,
                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME -> {
                        requestAudioPermissionTrigger++
                    }
                }
            }
            if (intent?.getBooleanExtra(EXTRA_REQUEST_SCREENSHOT_PERMISSION, false) == true) {
                intent.removeExtra(EXTRA_REQUEST_SCREENSHOT_PERMISSION)
                if (!com.example.permissions.KeyboardPermissionHelper.hasScreenshotDetectionPermission(this)) {
                    if (com.example.permissions.KeyboardPermissionHelper.isStoragePermanentlyDenied(this)) {
                        showScreenshotDeniedSettingsTrigger++
                    } else {
                        requestScreenshotPermissionTrigger++
                    }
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
        const val EXTRA_REQUEST_SCREENSHOT_PERMISSION = "extra_request_screenshot_permission"
        const val EXTRA_OPEN_UNLOCK_SCREEN = "extra_open_unlock_screen"
        const val EXTRA_OPEN_KEYBOARD_SETTINGS = "extra_open_keyboard_settings"
        const val EXTRA_OPEN_THEME_CUSTOMIZER = "extra_open_theme_customizer"
    }
}

@Composable
fun ProRgbKeyboardApp(
    windowFocusTick: Int = 0,
    windowFocusLostTick: Int = 0,
    openUnlockTrigger: Int = 0,
    openSettingsTrigger: Int = 0,
    openThemeCustomizerTrigger: Int = 0,
    requestAudioPermissionTrigger: Int = 0,
    requestScreenshotPermissionTrigger: Int = 0,
    showMicDeniedSettingsTrigger: Int = 0,
    showScreenshotDeniedSettingsTrigger: Int = 0,
    micPermissionRefreshTick: Int = 0,
    onRequestSystemAudioPermission: () -> Unit = {},
    onRequestSystemScreenshotPermission: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
    studioViewModel: StudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val entryState by studioViewModel.entryState.collectAsStateWithLifecycle()
    val startupStatus by studioViewModel.startupStatus.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        studioViewModel.runDirectEntryCheck()
        studioViewModel.runStartupMonetizationCheck()
        authViewModel.attemptAutoSignInIfNeeded(context)
    }

    val accountSummary = (authState as? AuthUiState.Authenticated)?.account
    val isSigningInGoogle = (authState as? AuthUiState.SignedOut)?.isSigningIn == true
    val googleSignInError = (authState as? AuthUiState.SignedOut)?.errorMessage

    StartupSecurityGate(
        status = startupStatus,
        onRetry = {
            studioViewModel.runStartupMonetizationCheck()
            studioViewModel.runDirectEntryCheck()
        }
    ) {
        DirectEntryGateScreen(
            state = entryState,
            onRetry = { studioViewModel.runDirectEntryCheck() }
        ) {
            AuthenticatedStudioContent(
                accountSummary = accountSummary,
                isSigningInGoogle = isSigningInGoogle,
                googleSignInError = googleSignInError,
                onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
                onSignOut = {
                    authViewModel.signOut(context) {
                        studioViewModel.clearCloudStateOnSignOut()
                    }
                },
                windowFocusTick = windowFocusTick,
                windowFocusLostTick = windowFocusLostTick,
                openUnlockTrigger = openUnlockTrigger,
                openSettingsTrigger = openSettingsTrigger,
                openThemeCustomizerTrigger = openThemeCustomizerTrigger,
                requestAudioPermissionTrigger = requestAudioPermissionTrigger,
                requestScreenshotPermissionTrigger = requestScreenshotPermissionTrigger,
                showMicDeniedSettingsTrigger = showMicDeniedSettingsTrigger,
                showScreenshotDeniedSettingsTrigger = showScreenshotDeniedSettingsTrigger,
                micPermissionRefreshTick = micPermissionRefreshTick,
                onRequestSystemAudioPermission = onRequestSystemAudioPermission,
                onRequestSystemScreenshotPermission = onRequestSystemScreenshotPermission,
                viewModel = studioViewModel
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioContent(
    accountSummary: AuthAccountSummary?,
    isSigningInGoogle: Boolean,
    googleSignInError: String?,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    windowFocusTick: Int,
    windowFocusLostTick: Int,
    openUnlockTrigger: Int,
    openSettingsTrigger: Int,
    openThemeCustomizerTrigger: Int,
    requestAudioPermissionTrigger: Int,
    requestScreenshotPermissionTrigger: Int,
    showMicDeniedSettingsTrigger: Int,
    showScreenshotDeniedSettingsTrigger: Int,
    micPermissionRefreshTick: Int,
    onRequestSystemAudioPermission: () -> Unit,
    onRequestSystemScreenshotPermission: () -> Unit,
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(accountSummary?.uid) {
        val uid = accountSummary?.uid
        if (!uid.isNullOrBlank()) {
            viewModel.onAuthenticatedUserReady(uid)
            viewModel.runDirectEntryCheck()
            viewModel.runStartupMonetizationCheck()
        }
    }

    val appUiLanguage by viewModel.appUiLanguage.collectAsStateWithLifecycle()
    val appStrings = remember(appUiLanguage) { appStringsFor(appUiLanguage) }
    val navLabelFont = FontFamily.Default
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val emojiUsageState by viewModel.emojiUsageState.collectAsStateWithLifecycle()
    val customPhotoTheme by viewModel.customPhotoTheme.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val isEffectiveVip by viewModel.isEffectiveVip.collectAsStateWithLifecycle()
    val claimRefreshTick by viewModel.claimRefreshTick.collectAsStateWithLifecycle()
    val remoteControlConfig by viewModel.remoteControlConfig.collectAsStateWithLifecycle()
    val appRules by viewModel.appRules.collectAsStateWithLifecycle()
    val isFirebaseConnected by viewModel.isFirebaseConnected.collectAsStateWithLifecycle()
    val lastFirebaseSyncMs by viewModel.lastFirebaseSyncMs.collectAsStateWithLifecycle()
    val cloudProfile by viewModel.cloudProfile.collectAsStateWithLifecycle()
    val rewardAdUiState by viewModel.rewardAdUiState.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudSyncMessage by viewModel.cloudSyncMessage.collectAsStateWithLifecycle()
    val cloudSyncError by viewModel.cloudSyncError.collectAsStateWithLifecycle()
    val languagePacks by viewModel.languagePacks.collectAsStateWithLifecycle()
    val playgroundText by viewModel.playgroundText.collectAsStateWithLifecycle()
    val playgroundCursorPos by viewModel.playgroundCursorPos.collectAsStateWithLifecycle()
    val playgroundPendingUndoText by viewModel.playgroundPendingUndoText.collectAsStateWithLifecycle()
    val clipboardClips by viewModel.clipboardClips.collectAsStateWithLifecycle()
    val hasFreshTextClip by viewModel.hasFreshTextClip.collectAsStateWithLifecycle()
    val freshTextClipTimestampMs by viewModel.freshTextClipTimestampMs.collectAsStateWithLifecycle()
    val latestScreenshotClip by viewModel.latestScreenshotClip.collectAsStateWithLifecycle()
    val downloadedThemeIds by viewModel.downloadedThemeIds.collectAsStateWithLifecycle()
    val downloadingThemeIds by viewModel.downloadingThemeIds.collectAsStateWithLifecycle()
    val voiceGuideUiModel by viewModel.voiceGuideUiState.collectAsStateWithLifecycle()
    val showFeatureTour = voiceGuideUiModel.isVisible
    val showFinalVipBanner by viewModel.showFinalVipBanner.collectAsStateWithLifecycle()
    val startupRecoveryMessage by viewModel.startupRecoveryMessage.collectAsStateWithLifecycle()
    val featureTourCoordinates = remember { FeatureTourCoordinates() }
    var activeTourTarget by remember { mutableStateOf<FeatureTourTarget?>(null) }

    var sawFocusLossSinceExternalLaunch by remember { mutableStateOf(false) }

    LaunchedEffect(windowFocusLostTick) {
        if (windowFocusLostTick > 0) {
            sawFocusLossSinceExternalLaunch = true
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.STUDIO) }
    var selectedEffectsCategory by rememberSaveable { mutableStateOf(StudioEffectsCategory.TOUCH_RESPONSES) }
    var effectsCategoryJumpTrigger by remember { mutableIntStateOf(0) }
    val specialEntitlementState by viewModel.specialEntitlementState.collectAsStateWithLifecycle()
    val adminSpecialKeys by viewModel.adminSpecialKeys.collectAsStateWithLifecycle()
    val adminLastGeneratedKeys by viewModel.adminLastGeneratedKeys.collectAsStateWithLifecycle()
    val isAdminKeysBusy by viewModel.isAdminKeysBusy.collectAsStateWithLifecycle()
    val adminKeysStatusMessage by viewModel.adminKeysStatusMessage.collectAsStateWithLifecycle()
    val adminKeysErrorMessage by viewModel.adminKeysErrorMessage.collectAsStateWithLifecycle()

    var showVipUnlockModal by rememberSaveable { mutableStateOf(false) }
    var showAdminKeyMakerModal by rememberSaveable { mutableStateOf(false) }
    var showVipRequiredDialog by rememberSaveable { mutableStateOf(false) }
    var showMicPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var micPermissionRequiresSettings by rememberSaveable { mutableStateOf(false) }
    var localMicResumeTick by remember { mutableIntStateOf(0) }
    var showScreenshotPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var screenshotPermissionRequiresSettings by rememberSaveable { mutableStateOf(false) }

    val currentMicPermissionState = remember(micPermissionRefreshTick, localMicResumeTick, windowFocusTick, context) {
        com.example.permissions.MicrophonePermissionManager.evaluateState(
            context,
            context.findActivity()
        )
    }

    val claimAndApply: (String, SectionCategory, () -> Unit) -> Unit = remember(viewModel, context) {
        { itemId, category, onUnlocked ->
            val act = context.findActivity()
            val state = viewModel.getSectionItemClaimState(itemId, category, isSelected = false)
            if (state.isUnlocked) {
                onUnlocked()
            } else {
                viewModel.claimSectionItemWithAd(act, itemId, category) { unlocked, feedback ->
                    if (feedback.isNotBlank()) {
                        Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                    }
                    if (unlocked) {
                        onUnlocked()
                    }
                }
            }
        }
    }

    val preloadRewardedAd: () -> Unit = remember(viewModel, context, isEffectiveVip) {
        {
            if (!isEffectiveVip) {
                viewModel.preloadAdForActivity(context.findActivity())
            }
        }
    }

    LaunchedEffect(licenseState.isServerVerified) {
        if (licenseState.isServerVerified) {
            viewModel.startSmartVoiceGuideOnFirstLaunchIfNeeded()
        }
    }

    LaunchedEffect(voiceGuideUiModel.isVisible, voiceGuideUiModel.step) {
        if (!voiceGuideUiModel.isVisible) {
            activeTourTarget = null
            return@LaunchedEffect
        }
        when (voiceGuideUiModel.step) {
            VoiceGuideStep.ENABLE_KEYBOARD,
            VoiceGuideStep.ACTIVATE_KEYBOARD -> {
                if (currentTab != StudioTab.STUDIO) {
                    currentTab = StudioTab.STUDIO
                }
            }
            VoiceGuideStep.EFFECTS -> {
                if (currentTab != StudioTab.EFFECTS) {
                    currentTab = StudioTab.EFFECTS
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(openUnlockTrigger) {
        if (openUnlockTrigger > 0) {
            val freshState = viewModel.refreshAndGetLicenseState()
            if (!freshState.isAllUnlocked && !isEffectiveVip) {
                showVipUnlockModal = true
            }
        }
    }

    LaunchedEffect(requestAudioPermissionTrigger) {
        if (requestAudioPermissionTrigger > 0) {
            val micState = com.example.permissions.MicrophonePermissionManager.evaluateState(
                context,
                context.findActivity()
            )
            if (micState != com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED) {
                micPermissionRequiresSettings =
                    micState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
                showMicPermissionDialog = true
            }
        }
    }

    LaunchedEffect(showMicDeniedSettingsTrigger) {
        if (showMicDeniedSettingsTrigger > 0 &&
            !com.example.permissions.MicrophonePermissionManager.hasPermission(context)
        ) {
            micPermissionRequiresSettings = true
            showMicPermissionDialog = true
        }
    }

    LaunchedEffect(requestScreenshotPermissionTrigger) {
        if (requestScreenshotPermissionTrigger > 0 &&
            !com.example.permissions.KeyboardPermissionHelper.hasScreenshotDetectionPermission(context)
        ) {
            screenshotPermissionRequiresSettings =
                com.example.permissions.KeyboardPermissionHelper.isStoragePermanentlyDenied(context)
            showScreenshotPermissionDialog = true
        }
    }

    LaunchedEffect(showScreenshotDeniedSettingsTrigger) {
        if (showScreenshotDeniedSettingsTrigger > 0 &&
            !com.example.permissions.KeyboardPermissionHelper.hasScreenshotDetectionPermission(context)
        ) {
            screenshotPermissionRequiresSettings = true
            showScreenshotPermissionDialog = true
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

    LaunchedEffect(licenseState.isAllUnlocked, isEffectiveVip) {
        if (licenseState.isAllUnlocked || isEffectiveVip) {
            showVipRequiredDialog = false
        }
    }

    LaunchedEffect(currentTab) {
        if (currentTab == StudioTab.DEVICE_INFO) {
            viewModel.syncDeviceInfoOnResume()
        }
    }

    BackHandler(enabled = showFeatureTour) {
        viewModel.skipOrCloseSmartVoiceGuide()
    }

    BackHandler(enabled = showAdminKeyMakerModal) {
        showAdminKeyMakerModal = false
    }

    BackHandler(enabled = !showAdminKeyMakerModal && showVipUnlockModal) {
        showVipUnlockModal = false
    }

    BackHandler(enabled = !showAdminKeyMakerModal && !showVipUnlockModal && !showFeatureTour && currentTab != StudioTab.STUDIO) {
        currentTab = StudioTab.STUDIO
    }

    // Re-check IME & license status immediately when system dialogs (such as IME picker) close
    LaunchedEffect(windowFocusTick) {
        if (windowFocusTick > 0) {
            viewModel.refreshImeStatus()
            viewModel.refreshLicenseState()
            viewModel.onSmartVoiceGuideExternalReturn(
                isActivityResume = false,
                windowHadLostFocus = sawFocusLossSinceExternalLaunch
            )
            sawFocusLossSinceExternalLaunch = false
        }
    }

    // Automatically re-check Android IME status, license, languages, permissions, and Voice Guide lifecycle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    viewModel.voiceGuideUIController.onLifecyclePaused()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshImeStatus()
                    viewModel.refreshThemeEntitlementsOnResume()
                    viewModel.syncDeviceInfoOnResume()
                    viewModel.refreshClipboard()
                    viewModel.refreshDownloadedLanguages()
                    localMicResumeTick++
                    if (com.example.permissions.MicrophonePermissionManager.hasPermission(context)) {
                        showMicPermissionDialog = false
                    }
                    if (com.example.permissions.KeyboardPermissionHelper.hasScreenshotDetectionPermission(context)) {
                        showScreenshotPermissionDialog = false
                    }
                    viewModel.voiceGuideUIController.onLifecycleResumed()
                    viewModel.onSmartVoiceGuideExternalReturn(
                        isActivityResume = true,
                        windowHadLostFocus = sawFocusLossSinceExternalLaunch
                    )
                    sawFocusLossSinceExternalLaunch = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openImeSettings: () -> Unit = {
        sawFocusLossSinceExternalLaunch = false
        viewModel.onSmartVoiceGuideExternalLaunch(ExternalSettingsFlowType.IME_SETTINGS)
        runCatching {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val showImePicker: () -> Unit = {
        sawFocusLossSinceExternalLaunch = false
        viewModel.onSmartVoiceGuideExternalLaunch(ExternalSettingsFlowType.IME_PICKER)
        com.example.data.FullAndFinalKeyboardEngine.openInputMethodPicker(context)
        viewModel.refreshImeStatus()
    }

    val handleTourTargetTap: (FeatureTourTarget) -> Unit = { _ -> }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .midnightNavyIndigoWallpaper()
        ) {
            val useNavRail = maxWidth >= 600.dp
            val navGlowBorder = rememberNeonBorderBrush(
                isVipGold = false,
                minAlpha = 0.55f,
                maxAlpha = 0.90f,
                durationMillis = 2200
            )

            if (useNavRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = GlassNavSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .drawBehind {
                                drawLine(
                                    brush = navGlowBorder,
                                    start = Offset(size.width, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                            .statusBarsPadding()
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.label(appStrings)
                            val tabAccent = tab.accentColor()
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    handleTourTargetTap(tab.tourTarget())
                                    currentTab = tab
                                },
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
                                    selectedIconColor = tabAccent,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = GlassCardSelected,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        featureTourCoordinates.register(tab.tourTarget(), coords.boundsInRoot())
                                    }
                                    .testTag(tab.testTag)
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
                            emojiUsageState = emojiUsageState,
                            customPhotoTheme = customPhotoTheme,
                            imeStatus = imeStatus,
                            licenseState = licenseState,
                            isFirebaseConnected = isFirebaseConnected,
                            lastFirebaseSyncMs = lastFirebaseSyncMs,
                            languagePacks = languagePacks,
                            playgroundText = playgroundText,
                            playgroundCursorPos = playgroundCursorPos,
                            playgroundPendingUndoText = playgroundPendingUndoText,
                            clipboardClips = clipboardClips,
                            hasFreshTextClip = hasFreshTextClip,
                            freshTextClipTimestampMs = freshTextClipTimestampMs,
                            latestScreenshotClip = latestScreenshotClip,
                            downloadedThemeIds = downloadedThemeIds,
                            downloadingThemeIds = downloadingThemeIds,
                            viewModel = viewModel,
                            onOpenImeSettings = openImeSettings,
                            onShowImePicker = showImePicker,
                            onOpenUnlockScreen = { showVipUnlockModal = true },
                            onShowVipRequiredPrompt = { showVipRequiredDialog = true },
                            onOpenHardwareSettings = { currentTab = StudioTab.HARDWARE },
                            onOpenLanguagesTab = { currentTab = StudioTab.LANGUAGES },
                            onOpenThemeCustomizer = { currentTab = StudioTab.EFFECTS },
                            onOpenSettings = { currentTab = StudioTab.SETTINGS },
                            onOpenDeviceInfo = { currentTab = StudioTab.DEVICE_INFO },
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
                            featureTourCoordinates = featureTourCoordinates,
                            onTourTargetTapped = handleTourTargetTap,
                            accountSummary = accountSummary,
                            isSigningInGoogle = isSigningInGoogle,
                            googleSignInError = googleSignInError,
                            remoteControlConfig = remoteControlConfig,
                            appRules = appRules,
                            cloudProfile = cloudProfile,
                            rewardAdUiState = rewardAdUiState,
                            isCloudSyncing = isCloudSyncing,
                            cloudSyncMessage = cloudSyncMessage,
                            cloudSyncError = cloudSyncError,
                            onSignInWithGoogle = onSignInWithGoogle,
                            onSyncCloudNow = viewModel::syncKeyboardSettingsToCloud,
                            onWatchRewardedAd = { act -> viewModel.watchRewardedAd(act) },
                            onSignOut = onSignOut,
                            isEffectiveVip = isEffectiveVip,
                            claimRefreshTick = claimRefreshTick,
                            isAiHubUnlocked = viewModel.isAiHubUnlockedNow(licenseState),
                            isBanglishUnlocked = viewModel.isBanglishUnlockedNow(licenseState),
                            onGetItemClaimState = viewModel::getSectionItemClaimState,
                            onClaimAndApply = claimAndApply,
                            onPreloadRewardedAd = preloadRewardedAd,
                            onOpenIntroFeatureGuide = { viewModel.openFullOnboardingGuide() },
                            onStartInteractiveTour = viewModel::replayFeatureTour,
                            micPermissionState = currentMicPermissionState,
                            onRequestMicPermission = {
                                val live = com.example.permissions.MicrophonePermissionManager.evaluateState(
                                    context,
                                    context.findActivity()
                                )
                                when (live) {
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED ->
                                        localMicResumeTick++
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                                        com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT,
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME ->
                                        onRequestSystemAudioPermission()
                                }
                            },
                            onOpenAppSettingsForMic = {
                                com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                            }
                        )
                    }
                }
            } else {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = ComposeColor.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        val barShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        val neonBarBorder = Brush.horizontalGradient(
                            colors = listOf(
                                DeepNeonLuxuryColors.DeepCyan,
                                DeepNeonLuxuryColors.VividBlue,
                                DeepNeonLuxuryColors.DeepViolet,
                                DeepNeonLuxuryColors.RichPink
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 16.dp,
                                    shape = barShape,
                                    ambientColor = DeepNeonLuxuryColors.DeepCyan,
                                    spotColor = DeepNeonLuxuryColors.DeepViolet
                                )
                                .clip(barShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            DeepNeonLuxuryColors.RichCardTop,
                                            ComposeColor(0xFF050817)
                                        )
                                    )
                                )
                                .border(BorderStroke(1.4.dp, neonBarBorder), barShape)
                                .navigationBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val tabLabel = tab.label(appStrings)
                                    val tabAccent = tab.accentColor()
                                    val itemShape = RoundedCornerShape(14.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .clip(itemShape)
                                            .background(
                                                if (selected) {
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            ComposeColor(0xFF1A2966),
                                                            ComposeColor(0xFF0D1433)
                                                        )
                                                    )
                                                } else {
                                                    Brush.verticalGradient(
                                                        colors = listOf(ComposeColor.Transparent, ComposeColor.Transparent)
                                                    )
                                                }
                                            )
                                            .then(
                                                if (selected) {
                                                    Modifier.border(
                                                        BorderStroke(1.25.dp, neonBarBorder),
                                                        itemShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
                                                handleTourTargetTap(tab.tourTarget())
                                                currentTab = tab
                                            }
                                            .onGloballyPositioned { coords ->
                                                featureTourCoordinates.register(tab.tourTarget(), coords.boundsInRoot())
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp)
                                            .testTag(tab.testTag),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (selected) tabAccent.copy(alpha = 0.14f)
                                                    else ComposeColor.Transparent
                                                )
                                                .border(
                                                    width = if (selected) 1.dp else 0.dp,
                                                    brush = if (selected) neonBarBorder else Brush.horizontalGradient(
                                                        listOf(ComposeColor.Transparent, ComposeColor.Transparent)
                                                    ),
                                                    shape = RoundedCornerShape(999.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel,
                                                tint = if (selected) DeepNeonLuxuryColors.DeepCyan else DeepNeonLuxuryColors.CoolSubText,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Text(
                                            text = tabLabel,
                                            fontFamily = navLabelFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) DeepNeonLuxuryColors.CrispWhite else DeepNeonLuxuryColors.CoolSubText,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                            emojiUsageState = emojiUsageState,
                            customPhotoTheme = customPhotoTheme,
                            imeStatus = imeStatus,
                            licenseState = licenseState,
                            isFirebaseConnected = isFirebaseConnected,
                            lastFirebaseSyncMs = lastFirebaseSyncMs,
                            languagePacks = languagePacks,
                            playgroundText = playgroundText,
                            playgroundCursorPos = playgroundCursorPos,
                            playgroundPendingUndoText = playgroundPendingUndoText,
                            clipboardClips = clipboardClips,
                            hasFreshTextClip = hasFreshTextClip,
                            freshTextClipTimestampMs = freshTextClipTimestampMs,
                            latestScreenshotClip = latestScreenshotClip,
                            downloadedThemeIds = downloadedThemeIds,
                            downloadingThemeIds = downloadingThemeIds,
                            viewModel = viewModel,
                            onOpenImeSettings = openImeSettings,
                            onShowImePicker = showImePicker,
                            onOpenUnlockScreen = { showVipUnlockModal = true },
                            onShowVipRequiredPrompt = { showVipRequiredDialog = true },
                            onOpenHardwareSettings = { currentTab = StudioTab.HARDWARE },
                            onOpenLanguagesTab = { currentTab = StudioTab.LANGUAGES },
                            onOpenThemeCustomizer = { currentTab = StudioTab.EFFECTS },
                            onOpenSettings = { currentTab = StudioTab.SETTINGS },
                            onOpenDeviceInfo = { currentTab = StudioTab.DEVICE_INFO },
                            selectedEffectsCategory = selectedEffectsCategory,
                            effectsCategoryJumpTrigger = effectsCategoryJumpTrigger,
                            onSelectEffectsCategory = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                                if (cat == StudioEffectsCategory.ANIMATIONS) {
                                    viewModel.disableTouchEffectPreservingTheme()
                                }
                            },
                            onOpenEffectsCategoryFromHome = { cat ->
                                selectedEffectsCategory = cat
                                effectsCategoryJumpTrigger++
                                if (cat == StudioEffectsCategory.ANIMATIONS) {
                                    viewModel.disableTouchEffectPreservingTheme()
                                }
                                currentTab = StudioTab.EFFECTS
                            },
                            isFeatureTourActive = showFeatureTour,
                            activeTourTarget = activeTourTarget,
                            featureTourCoordinates = featureTourCoordinates,
                            onTourTargetTapped = handleTourTargetTap,
                            accountSummary = accountSummary,
                            isSigningInGoogle = isSigningInGoogle,
                            googleSignInError = googleSignInError,
                            remoteControlConfig = remoteControlConfig,
                            appRules = appRules,
                            cloudProfile = cloudProfile,
                            rewardAdUiState = rewardAdUiState,
                            isCloudSyncing = isCloudSyncing,
                            cloudSyncMessage = cloudSyncMessage,
                            cloudSyncError = cloudSyncError,
                            onSignInWithGoogle = onSignInWithGoogle,
                            onSyncCloudNow = viewModel::syncKeyboardSettingsToCloud,
                            onWatchRewardedAd = { act -> viewModel.watchRewardedAd(act) },
                            onSignOut = onSignOut,
                            isEffectiveVip = isEffectiveVip,
                            claimRefreshTick = claimRefreshTick,
                            isAiHubUnlocked = viewModel.isAiHubUnlockedNow(licenseState),
                            isBanglishUnlocked = viewModel.isBanglishUnlockedNow(licenseState),
                            onGetItemClaimState = viewModel::getSectionItemClaimState,
                            onClaimAndApply = claimAndApply,
                            onPreloadRewardedAd = preloadRewardedAd,
                            onOpenIntroFeatureGuide = { viewModel.openFullOnboardingGuide() },
                            onStartInteractiveTour = viewModel::replayFeatureTour,
                            micPermissionState = currentMicPermissionState,
                            onRequestMicPermission = {
                                val live = com.example.permissions.MicrophonePermissionManager.evaluateState(
                                    context,
                                    context.findActivity()
                                )
                                when (live) {
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.GRANTED ->
                                        localMicResumeTick++
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED ->
                                        com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT,
                                    com.example.permissions.MicrophonePermissionManager.MicPermissionState.REVOKED_ONE_TIME ->
                                        onRequestSystemAudioPermission()
                                }
                            },
                            onOpenAppSettingsForMic = {
                                com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                            }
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
                // Smart Voice Guide Engine 6-step synchronized flow (recorded MP3 voice only, zero TTS)
                if (voiceGuideUiModel.isVisible && !showVipUnlockModal) {
                    SmartVoiceGuideOverlay(
                        uiModel = voiceGuideUiModel,
                        imeStatus = imeStatus,
                        coordinates = featureTourCoordinates,
                        onActiveTargetChanged = { target ->
                            activeTourTarget = target
                        },
                        onReplayClick = {
                            viewModel.voiceGuideUIController.onReplayClicked()
                        },
                        onContinueClick = {
                            viewModel.continueSmartVoiceGuide()
                        },
                        onStepPrimaryActionClick = {
                            viewModel.voiceGuideUIController.onActionButtonClicked(
                                onOpenImeSettings = openImeSettings,
                                onShowImePicker = showImePicker
                            )
                        },
                        onSkipClick = {
                            viewModel.skipOrCloseSmartVoiceGuide()
                        }
                    )
                }

                // Stage 3: Auto-Disappearing Final Lifetime VIP Banner (fades out completely after 3 seconds, non-blocking)
                FinalLifetimeVipAutoBanner(
                    visible = showFinalVipBanner,
                    freeTrialDays = licenseState.adminConfig.freeTrialDays
                )

                // Dismissible Special Key Access Modal (replaces old payment checkout completely)
                if (showVipUnlockModal && !showAdminKeyMakerModal) {
                    SpecialKeyAccessScreen(
                        specialState = specialEntitlementState,
                        onActivateSpecialKey = viewModel::activateSpecialKey,
                        onOpenAdminKeyMaker = {
                            showVipUnlockModal = false
                            showAdminKeyMakerModal = true
                        },
                        onDismiss = { showVipUnlockModal = false },
                        onRefreshAttemptStatus = viewModel::refreshSpecialKeyAttemptStatus
                    )
                }

                // Authorized Admin-only Special Key Maker Modal
                if (showAdminKeyMakerModal) {
                    AdminSpecialKeyMakerScreen(
                        isAuthorizedAdmin = specialEntitlementState.isAuthorizedAdmin,
                        keys = adminSpecialKeys,
                        lastGeneratedKeys = adminLastGeneratedKeys,
                        isBusy = isAdminKeysBusy,
                        statusMessage = adminKeysStatusMessage,
                        errorMessage = adminKeysErrorMessage,
                        onRefresh = viewModel::refreshAdminSpecialKeys,
                        onGenerateKeys = viewModel::generateAdminSpecialKeys,
                        onRevokeOrBlock = viewModel::revokeOrBlockAdminKey,
                        onReplaceKey = viewModel::replaceAdminSpecialKey,
                        onDismiss = { showAdminKeyMakerModal = false }
                    )
                }

                if (showVipRequiredDialog && !licenseState.isAllUnlocked && !isEffectiveVip) {
                    RakibNeonPermissionDialog(
                        title = "Special Key Access",
                        description = "Watch a rewarded ad on the item card to unlock it, or enter a Special Key for ad-free access.",
                        isVipAccent = false,
                        primaryButtonText = "Enter Special Key",
                        secondaryButtonText = "Cancel",
                        primaryTestTag = "vip_dialog_upgrade_btn",
                        secondaryTestTag = "vip_dialog_cancel_btn",
                        dismissTestTag = "vip_dialog_close_btn",
                        onPrimaryClick = {
                            showVipRequiredDialog = false
                            showVipUnlockModal = true
                        },
                        onSecondaryClick = { showVipRequiredDialog = false },
                        onDismiss = { showVipRequiredDialog = false }
                    )
                }

                if (showMicPermissionDialog) {
                    val micState = com.example.permissions.MicrophonePermissionManager.evaluateState(
                        context,
                        context.findActivity()
                    )
                    val useAppSettings = micPermissionRequiresSettings ||
                        micState == com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
                    val dialogState = if (useAppSettings) {
                        com.example.permissions.MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED
                    } else {
                        micState
                    }
                    RakibNeonPermissionDialog(
                        title = "Microphone Permission",
                        description = com.example.permissions.MicrophonePermissionManager.getUserMessage(dialogState),
                        isVipAccent = false,
                        primaryButtonText = com.example.permissions.MicrophonePermissionManager.getPrimaryActionLabel(dialogState),
                        secondaryButtonText = "Not Now",
                        primaryTestTag = "mic_dialog_allow_btn",
                        secondaryTestTag = "mic_dialog_not_now_btn",
                        dismissTestTag = "mic_dialog_close_btn",
                        onPrimaryClick = {
                            showMicPermissionDialog = false
                            if (useAppSettings) {
                                com.example.permissions.MicrophonePermissionManager.openAppSettings(context)
                            } else {
                                onRequestSystemAudioPermission()
                            }
                        },
                        onSecondaryClick = { showMicPermissionDialog = false },
                        onDismiss = { showMicPermissionDialog = false }
                    )
                }

                if (showScreenshotPermissionDialog) {
                    val useStorageSettings = screenshotPermissionRequiresSettings ||
                        com.example.permissions.KeyboardPermissionHelper.isStoragePermanentlyDenied(context)
                    RakibNeonPermissionDialog(
                        title = "Screenshot Auto-Detection",
                        description = if (useStorageSettings) {
                            "Photo access is disabled in Android settings. Open App Settings to enable Photos/Images for automatic screenshot previews, or use Pick Image anytime."
                        } else {
                            "Allow image access so Zara Keyboard can show newly captured screenshots in the suggestion bar for 1-tap paste."
                        },
                        isVipAccent = false,
                        primaryButtonText = if (useStorageSettings) "Open App Settings" else "Allow",
                        secondaryButtonText = "Not Now",
                        primaryTestTag = "screenshot_dialog_allow_btn",
                        secondaryTestTag = "screenshot_dialog_not_now_btn",
                        dismissTestTag = "screenshot_dialog_close_btn",
                        onPrimaryClick = {
                            showScreenshotPermissionDialog = false
                            if (useStorageSettings) {
                                com.example.permissions.KeyboardPermissionHelper.openAppSettings(context)
                            } else {
                                onRequestSystemScreenshotPermission()
                            }
                        },
                        onSecondaryClick = { showScreenshotPermissionDialog = false },
                        onDismiss = { showScreenshotPermissionDialog = false }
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
            color = TextPrimary,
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
                tint = TextSecondary,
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
            .background(ComposeColor(0xF2060713))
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
                    glowElevation = 14.dp,
                    surfaceColor = GlassCardSurface
                )
                .padding(24.dp)
                .testTag("server_verification_gate_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isConnecting) {
                Box(contentAlignment = Alignment.Center) {
                    ForcedNewAppIcon(
                        logoResId = R.drawable.zara_keyboard_logo,
                        size = 64.dp,
                        modifier = Modifier.border(1.5.dp, FlagshipEmeraldCyanBrush, RoundedCornerShape(12.dp))
                    )
                }
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = NeonCyan,
                    strokeWidth = 2.5.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NeonAmber.copy(alpha = 0.14f))
                        .border(1.5.dp, NeonAmber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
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
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = messageText,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                color = if (isConnecting) TextSecondary else NeonAmber,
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
                    color = TextSecondary
                )
                Text(
                    text = licenseState.deviceId,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
            }

            com.example.ui.theme.RoyalIndigoActionButton(
                onClick = onRetry,
                emphasized = true,
                shape = RoundedCornerShape(14.dp),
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
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Cloud Auto-Sync connects automatically once active internet is detected.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextMuted,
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
    emojiUsageState: com.example.emoji.EmojiUsageState,
    customPhotoTheme: CustomPhotoTheme,
    imeStatus: com.example.model.ImeStatus,
    licenseState: LicenseUiState,
    isFirebaseConnected: Boolean,
    lastFirebaseSyncMs: Long,
    languagePacks: List<LanguagePackUiState>,
    playgroundText: String,
    playgroundCursorPos: Int,
    playgroundPendingUndoText: String,
    clipboardClips: List<String>,
    hasFreshTextClip: Boolean,
    freshTextClipTimestampMs: Long,
    latestScreenshotClip: com.example.data.ScreenshotClip?,
    downloadedThemeIds: Set<String>,
    downloadingThemeIds: Set<String>,
    viewModel: StudioViewModel,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onOpenUnlockScreen: () -> Unit,
    onShowVipRequiredPrompt: () -> Unit,
    onOpenHardwareSettings: () -> Unit,
    onOpenLanguagesTab: () -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    selectedEffectsCategory: StudioEffectsCategory,
    effectsCategoryJumpTrigger: Int,
    onSelectEffectsCategory: (StudioEffectsCategory) -> Unit,
    onOpenEffectsCategoryFromHome: (StudioEffectsCategory) -> Unit,
    isFeatureTourActive: Boolean,
    activeTourTarget: FeatureTourTarget?,
    featureTourCoordinates: FeatureTourCoordinates,
    onTourTargetTapped: (FeatureTourTarget) -> Unit = {},
    accountSummary: AuthAccountSummary?,
    isSigningInGoogle: Boolean,
    googleSignInError: String?,
    remoteControlConfig: RemoteControlConfig,
    appRules: FirebaseAppRules,
    cloudProfile: UserCloudProfile?,
    rewardAdUiState: RewardAdUiState,
    isCloudSyncing: Boolean,
    cloudSyncMessage: String?,
    cloudSyncError: String?,
    onSignInWithGoogle: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onWatchRewardedAd: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    isEffectiveVip: Boolean = false,
    claimRefreshTick: Int = 0,
    isAiHubUnlocked: Boolean = false,
    isBanglishUnlocked: Boolean = false,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked -> onUnlocked() },
    onPreloadRewardedAd: () -> Unit = {},
    onOpenIntroFeatureGuide: () -> Unit = {},
    onStartInteractiveTour: () -> Unit = {},
    micPermissionState: com.example.permissions.MicrophonePermissionManager.MicPermissionState =
        com.example.permissions.MicrophonePermissionManager.MicPermissionState.NEEDS_PROMPT,
    onRequestMicPermission: () -> Unit = {},
    onOpenAppSettingsForMic: () -> Unit = {}
) {
    val hasPreviousThemeBackup by viewModel.hasPreviousThemeBackup.collectAsStateWithLifecycle()
    val downloadedBackgroundIds by viewModel.downloadedBackgroundIds.collectAsStateWithLifecycle()
    val hasVisualFxSnapshot by viewModel.hasVisualFxSnapshot.collectAsStateWithLifecycle()
    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
        when (tab) {
            StudioTab.STUDIO -> StudioScreen(
                settings = settings,
                emojiUsageState = emojiUsageState,
                customPhotoTheme = customPhotoTheme,
                imeStatus = imeStatus,
                licenseState = licenseState,
                languagePacks = languagePacks,
                playgroundText = playgroundText,
                playgroundCursorPos = playgroundCursorPos,
                playgroundPendingUndoText = playgroundPendingUndoText,
                clipboardClips = clipboardClips,
                hasFreshTextClip = hasFreshTextClip,
                freshTextClipTimestampMs = freshTextClipTimestampMs,
                latestScreenshotClip = latestScreenshotClip,
                onOpenImeSettings = onOpenImeSettings,
                onShowImePicker = onShowImePicker,
                onOpenUnlockScreen = onOpenUnlockScreen,
                onShowVipRequiredPrompt = onShowVipRequiredPrompt,
                onSelectLanguageById = { langId ->
                    if (!viewModel.selectLanguageById(langId)) {
                        onShowVipRequiredPrompt()
                    }
                },
                onToggleLanguage = {
                    viewModel.toggleLanguage(onVipLocked = onShowVipRequiredPrompt)
                },
                onSelectEffect = viewModel::setEffect,
                onSelectPalette = viewModel::setPalette,
                onCycleEffect = viewModel::cycleEffect,
                onPlaygroundCommit = viewModel::onPlaygroundCommit,
                onPlaygroundApplySuggestion = viewModel::onPlaygroundApplySuggestion,
                onPlaygroundBackspace = viewModel::onPlaygroundBackspace,
                onPlaygroundDeleteWord = viewModel::onPlaygroundDeleteWord,
                onPlaygroundUndoDeletedLine = viewModel::undoPlaygroundDeletedLine,
                onPlaygroundCursorMove = viewModel::onPlaygroundCursorMove,
                onPlaygroundBeginCursorSession = viewModel::beginPlaygroundCursorSession,
                onPlaygroundCursorSet = viewModel::onPlaygroundCursorSet,
                onPlaygroundSpace = viewModel::onPlaygroundSpace,
                onPlaygroundEnter = viewModel::onPlaygroundEnter,
                onClearPlayground = viewModel::clearPlaygroundText,
                onCopyPlayground = viewModel::copyPlaygroundToClipboard,
                onRefreshClipboard = viewModel::refreshClipboard,
                onRemoveClipboardItem = viewModel::removeClipboardItem,
                onClearClipboard = viewModel::clearClipboard,
                onMarkClipboardPasted = viewModel::markClipboardPasted,
                onDismissFreshTextClip = viewModel::dismissFreshTextClip,
                onDismissScreenshotClip = viewModel::dismissScreenshotClip,
                onKeyFeedback = viewModel::triggerKeyFeedback,
                onDeleteKeyFeedback = viewModel::triggerDeleteFeedback,
                onOpenHardwareSettings = onOpenHardwareSettings,
                onOpenLanguagesTab = onOpenLanguagesTab,
                onOpenThemeCustomizer = onOpenThemeCustomizer,
                onOpenEffectsCategory = onOpenEffectsCategoryFromHome,
                onOpenSettings = onOpenSettings,
                onOpenDeviceInfo = onOpenDeviceInfo,
                downloadedThemeIds = downloadedThemeIds,
                downloadingThemeIds = downloadingThemeIds,
                onSelectTouchEffect = viewModel::setTouchEffect,
                onApplyDefaultBlack = viewModel::applyDefaultBlackBackdropPreservingTouch,
                onApplyKeyboardTheme = viewModel::applyKeyboardTheme,
                onApplyComboTheme = viewModel::applyComboTheme,
                onDownloadComboTheme = { combo -> viewModel.downloadComboTheme(combo, applyAfterDownload = true) },
                onApplyBannerPhotoPreservingTouch = viewModel::applyBannerPhotoPreservingTouch,
                onSaveCroppedPhotoBitmap = viewModel::saveCroppedPhotoBitmap,
                onSelectKeyboardFont = viewModel::selectKeyboardFont,
                onRecordEmojiUsage = viewModel::recordEmojiUsage,
                onClearEmojiUsageHistory = viewModel::clearEmojiUsageHistory,
                onSelectEmojiSkinTone = viewModel::setEmojiSkinTone,
                onShowEmojiRecentsChange = viewModel::setShowEmojiRecents,
                onShowEmojiFrequentChange = viewModel::setShowEmojiFrequent,
                onVoiceAutoPunctuationChange = viewModel::setVoiceAutoPunctuation,
                onVoiceContinuousLockChange = viewModel::setVoiceContinuousLockEnabled,
                onShowKeyBordersChange = viewModel::setShowKeyBorders,
                onChassisAuraChange = viewModel::setChassisAura,
                onSelectSwitchSound = viewModel::setSwitchSound,
                onSoundVolumeChange = viewModel::setSoundVolumePercent,
                onAuditionSoundVolume = { vol -> viewModel.auditionSwitch(settings.switchSound, vol) },
                onMuteSoundOnDeleteChange = viewModel::setMuteSoundOnDelete,
                onHapticEnabledChange = viewModel::setHapticEnabled,
                onHapticStrengthChange = viewModel::setHapticStrength,
                onAutoCapitalizeChange = viewModel::setAutoCapitalize,
                onDoubleSpacePeriodChange = viewModel::setDoubleSpacePeriod,
                onSmartSuggestionsChange = viewModel::setSmartSuggestionsEnabled,
                onPersonalLearningChange = viewModel::setPersonalLearningEnabled,
                onClearLearnedWords = viewModel::clearLearnedWords,
                onShowNumberRowChange = viewModel::setShowNumberRow,
                onHeightPresetChange = viewModel::setHeightPreset,
                onResetDefaults = viewModel::resetDefaults,
                isFeatureTourActive = isFeatureTourActive,
                activeTourTarget = activeTourTarget,
                featureTourCoordinates = featureTourCoordinates,
                onTourTargetTapped = onTourTargetTapped,
                isEffectiveVip = isEffectiveVip,
                appRules = appRules,
                claimRefreshTick = claimRefreshTick,
                isAiHubUnlocked = isAiHubUnlocked,
                isBanglishUnlocked = isBanglishUnlocked,
                onGetItemClaimState = onGetItemClaimState,
                onClaimAndApply = onClaimAndApply,
                onPreloadRewardedAd = onPreloadRewardedAd,
                onOpenIntroFeatureGuide = onOpenIntroFeatureGuide,
                onStartInteractiveTour = onStartInteractiveTour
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
                        onShowVipRequiredPrompt()
                    }
                },
                onOpenUnlockScreen = onOpenUnlockScreen,
                onShowVipRequiredPrompt = onShowVipRequiredPrompt,
                onDeletePack = viewModel::deleteLanguagePack,
                isEffectiveVip = isEffectiveVip,
                appRules = appRules,
                claimRefreshTick = claimRefreshTick,
                isBanglishUnlocked = isBanglishUnlocked,
                onGetItemClaimState = onGetItemClaimState,
                onClaimAndApply = onClaimAndApply,
                onPreloadRewardedAd = onPreloadRewardedAd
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
                onShowVipRequiredPrompt = onShowVipRequiredPrompt,
                onApplyKeyboardTheme = viewModel::applyKeyboardTheme,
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
                onChassisAuraChange = viewModel::setChassisAura,
                isEffectiveVip = isEffectiveVip,
                appRules = appRules,
                claimRefreshTick = claimRefreshTick,
                onGetItemClaimState = onGetItemClaimState,
                onClaimAndApply = onClaimAndApply,
                onPreloadRewardedAd = onPreloadRewardedAd,
                isFeatureTourActive = isFeatureTourActive,
                activeTourTarget = activeTourTarget,
                featureTourCoordinates = featureTourCoordinates,
                onTourTargetTapped = onTourTargetTapped,
                hasPreviousThemeBackup = hasPreviousThemeBackup,
                onRestorePreviousTheme = viewModel::restorePreviousTheme,
                downloadedBackgroundIds = downloadedBackgroundIds,
                hasVisualFxSnapshot = hasVisualFxSnapshot,
                onTurnOffThemeAndRestoreFx = viewModel::turnOffKeyboardThemeAndRestoreFx,
                onSaveCustomThemeBg = viewModel::saveCustomBackgroundForTheme,
                onResetThemeBg = viewModel::resetThemeBackgroundToDefault,
                onDownloadGalleryBackground = viewModel::downloadGalleryBackground,
                onApplyGalleryBackground = viewModel::applyGalleryBackground
            )

            StudioTab.HARDWARE -> HardwareScreen(
                settings = settings,
                imeStatus = imeStatus,
                licenseState = licenseState,
                languagePacks = languagePacks,
                onSelectSwitchSound = viewModel::setSwitchSound,
                onAuditionSwitch = viewModel::auditionSwitch,
                onSoundVolumeChange = viewModel::setSoundVolumePercent,
                onMuteSoundOnDeleteChange = viewModel::setMuteSoundOnDelete,
                onHapticEnabledChange = viewModel::setHapticEnabled,
                onHapticStrengthChange = viewModel::setHapticStrength,
                onSelectLanguageById = { langId ->
                    if (!viewModel.selectLanguageById(langId)) {
                        onShowVipRequiredPrompt()
                    }
                },
                onOpenUnlockScreen = onOpenUnlockScreen,
                onShowVipRequiredPrompt = onShowVipRequiredPrompt,
                onOpenLanguagesTab = onOpenLanguagesTab,
                onHeightPresetChange = viewModel::setHeightPreset,
                onShowToolbarChange = viewModel::setShowToolbar,
                onAutoCapsChange = viewModel::setAutoCapitalize,
                onDoubleSpacePeriodChange = viewModel::setDoubleSpacePeriod,
                onOpenImeSettings = onOpenImeSettings,
                onShowImePicker = onShowImePicker,
                onResetDefaults = viewModel::resetDefaults,
                isEffectiveVip = isEffectiveVip,
                appRules = appRules,
                claimRefreshTick = claimRefreshTick,
                isBanglishUnlocked = isBanglishUnlocked,
                onGetItemClaimState = onGetItemClaimState,
                onClaimAndApply = onClaimAndApply,
                onPreloadRewardedAd = onPreloadRewardedAd
            )

            StudioTab.SETTINGS -> SettingsScreen(
                appUiLanguage = appUiLanguage,
                settings = settings,
                licenseState = licenseState,
                onSelectAppUiLanguage = viewModel::setAppUiLanguage,
                onSelectSwitchSound = viewModel::setSwitchSound,
                onSoundVolumeChange = viewModel::setSoundVolumePercent,
                onAuditionSoundVolume = { vol -> viewModel.auditionSwitch(settings.switchSound, vol) },
                onMuteSoundOnDeleteChange = viewModel::setMuteSoundOnDelete,
                onHapticEnabledChange = viewModel::setHapticEnabled,
                onSmartSuggestionsChange = viewModel::setSmartSuggestionsEnabled,
                onPersonalLearningChange = viewModel::setPersonalLearningEnabled,
                onClearLearnedWords = viewModel::clearLearnedWords,
                onShowKeyBordersChange = viewModel::setShowKeyBorders,
                onOpenThemeCustomizer = onOpenThemeCustomizer,
                onReplayFeatureGuide = onStartInteractiveTour,
                onOpenFullGuide = onOpenIntroFeatureGuide,
                onOpenUnlockScreen = onOpenUnlockScreen,
                accountSummary = accountSummary,
                isSigningInGoogle = isSigningInGoogle,
                googleSignInError = googleSignInError,
                remoteControlConfig = remoteControlConfig,
                appRules = appRules,
                rewardAdUiState = rewardAdUiState,
                isCloudSyncing = isCloudSyncing,
                cloudSyncMessage = cloudSyncMessage,
                cloudSyncError = cloudSyncError,
                onSignInWithGoogle = onSignInWithGoogle,
                onSyncCloudNow = onSyncCloudNow,
                onWatchRewardedAd = onWatchRewardedAd,
                onSignOut = onSignOut,
                isEffectiveVip = isEffectiveVip,
                claimRefreshTick = claimRefreshTick,
                onGetItemClaimState = onGetItemClaimState,
                onClaimAndApply = onClaimAndApply,
                onPreloadRewardedAd = onPreloadRewardedAd,
                micPermissionState = micPermissionState,
                onRequestMicPermission = onRequestMicPermission,
                onOpenAppSettingsForMic = onOpenAppSettingsForMic
            )

            StudioTab.DEVICE_INFO -> DeviceInfoScreen(
                licenseState = licenseState,
                isFirebaseConnected = isFirebaseConnected,
                lastFirebaseSyncMs = lastFirebaseSyncMs,
                appVersionLabel = viewModel.appVersionLabel,
                onOpenUnlockScreen = onOpenUnlockScreen,
                accountSummary = accountSummary,
                isSigningInGoogle = isSigningInGoogle,
                googleSignInError = googleSignInError,
                remoteControlConfig = remoteControlConfig,
                appRules = appRules,
                cloudProfile = cloudProfile,
                rewardAdUiState = rewardAdUiState,
                isCloudSyncing = isCloudSyncing,
                cloudSyncMessage = cloudSyncMessage,
                cloudSyncError = cloudSyncError,
                onSignInWithGoogle = onSignInWithGoogle,
                onSyncCloudNow = onSyncCloudNow,
                onWatchRewardedAd = onWatchRewardedAd,
                onSignOut = onSignOut,
                isEffectiveVip = isEffectiveVip
            )
        }
    }
}
