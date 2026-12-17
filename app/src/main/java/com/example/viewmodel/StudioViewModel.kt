package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RgbKeyboardService
import com.example.data.BannerPresetCatalog
import com.example.data.ClipboardHistoryManager
import com.example.data.CloudAnimationConfig
import com.example.data.CloudFirestoreRepository
import com.example.data.ComboThemePreset
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.EntryState
import com.example.data.FeatureCategory
import com.example.data.FeatureUnlockRecord
import com.example.data.FinalAdAndSecurityManager
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.FinalProductionKeyboardSuite
import com.example.data.FirebaseAppRules
import com.example.data.FirestoreResource
import com.example.data.FullAndFinalKeyboardEngine
import com.example.data.GlobalAdConfig
import com.example.data.ItemClaimState
import com.example.data.ItemLockState
import com.example.data.KeyboardFeatureType
import com.example.data.KeyboardMonetizationEngine
import com.example.data.KeyboardPreferencesRepository
import com.example.data.LanguagePackManager
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.data.NoLoginKeyboardManager
import com.example.data.RemoteControlConfig
import com.example.data.RewardAdUiState
import com.example.data.ScreenshotClip
import com.example.data.SectionCategory
import com.example.data.StartupStatus
import com.example.data.TrialLicenseManager
import com.example.data.UpiVerificationResult
import com.example.data.UserCloudProfile
import com.example.data.resolveFirestoreUserMessage
import com.example.emoji.EmojiCompatHelper
import com.example.emoji.EmojiUsageManager
import com.example.emoji.EmojiUsageState
import com.example.engine.BengaliTransliterator
import com.example.engine.FontLanguageMode
import com.example.engine.KeyboardFontOption
import com.example.engine.MechanicalFeedbackEngine
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.SmartDeletionTracker
import com.example.engine.SmartWordPredictor
import com.example.engine.StylishFontEngine
import com.example.keyboard.ShiftState
import com.example.model.AppUiLanguage
import com.example.model.EmojiSkinTone
import com.example.model.ImeStatus
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardLanguage
import com.example.model.KeyboardSettings
import com.example.model.KeycapStyle
import com.example.model.LanguageCatalog
import com.example.model.LanguagePackUiState
import com.example.model.RgbEffect
import com.example.model.RgbPalette
import com.example.model.SwitchSoundProfile
import com.example.model.TouchTypingEffect
import com.example.engine.BanglaGuideScript
import com.example.security.StartupRecoveryTracker
import com.example.ui.components.ExternalReturnResolution
import com.example.ui.components.ExternalSettingsFlowType
import com.example.ui.components.FeatureTourTarget
import com.example.ui.components.ZaraOnboardingStage
import com.example.ui.components.buildInteractiveTourSteps
import com.example.ui.components.resolveExternalSettingsReturn
import com.example.ui.components.resolveTourTapOutcome
import com.example.ui.theme.KeyboardThemeItem
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: KeyboardPreferencesRepository? = runCatching {
        KeyboardPreferencesRepository.getInstance(application)
    }.onFailure {
        StartupRecoveryTracker.recordRecovery(
            component = "Preferences",
            userFriendlyReason = "Using default keyboard settings."
        )
    }.getOrNull()

    private val languagePackManager: LanguagePackManager? = runCatching {
        LanguagePackManager.getInstance(application)
    }.onFailure {
        StartupRecoveryTracker.recordRecovery(
            component = "Languages",
            userFriendlyReason = "Loaded built-in English layout."
        )
    }.getOrNull()

    private val customBackgroundManager: CustomBackgroundManager? = runCatching {
        CustomBackgroundManager.getInstance(application)
    }.onFailure {
        StartupRecoveryTracker.recordRecovery(
            component = "Themes",
            userFriendlyReason = "Restored clean default theme."
        )
    }.getOrNull()

    private val trialLicenseManager: TrialLicenseManager? = runCatching {
        TrialLicenseManager.getInstance(application)
    }.onFailure {
        StartupRecoveryTracker.recordRecovery(
            component = "License Sync",
            userFriendlyReason = "Restored safe default license state."
        )
    }.getOrNull()

    private val clipboardManager: ClipboardHistoryManager? = runCatching {
        ClipboardHistoryManager.getInstance(application)
    }.onFailure {
        StartupRecoveryTracker.recordRecovery(
            component = "Clipboard",
            userFriendlyReason = "Started with clean clipboard history."
        )
    }.getOrNull()

    private val feedbackEngine: MechanicalFeedbackEngine? = runCatching {
        MechanicalFeedbackEngine(application)
    }.getOrNull()

    private val emojiUsageManager: EmojiUsageManager? = runCatching {
        EmojiUsageManager.getInstance(application)
    }.getOrNull()

    private val cloudFirestoreRepository: CloudFirestoreRepository? = runCatching {
        CloudFirestoreRepository.getInstance(application)
    }.getOrNull()

    private val adSecurityManager: FinalAdAndSecurityManager? = runCatching {
        FinalAdAndSecurityManager.getInstance(application)
    }.getOrNull()

    private val noLoginKeyboardManager: NoLoginKeyboardManager? = runCatching {
        NoLoginKeyboardManager.getInstance(application)
    }.getOrNull()

    private val monetizationEngine: KeyboardMonetizationEngine? = runCatching {
        KeyboardMonetizationEngine.getInstance(application)
    }.getOrNull()

    private val _entryState = MutableStateFlow<EntryState>(EntryState.EnterDirectly)
    val entryState: StateFlow<EntryState> = _entryState.asStateFlow()

    private val _startupStatus = MutableStateFlow<StartupStatus>(StartupStatus.Ready)
    val startupStatus: StateFlow<StartupStatus> = _startupStatus.asStateFlow()

    val remoteControlConfig: StateFlow<RemoteControlConfig> = runCatching {
        noLoginKeyboardManager?.remoteConfigFlow
    }.getOrNull() ?: MutableStateFlow(RemoteControlConfig()).asStateFlow()

    val appRules: StateFlow<FirebaseAppRules> = runCatching {
        monetizationEngine?.rulesFlow
    }.getOrNull() ?: MutableStateFlow(FirebaseAppRules()).asStateFlow()

    private val _monetizationVip = MutableStateFlow(
        runCatching { monetizationEngine?.isUserVip() ?: false }.getOrDefault(false)
    )
    val monetizationVip: StateFlow<Boolean> = _monetizationVip.asStateFlow()

    private val _claimRefreshTick = MutableStateFlow(0)
    val claimRefreshTick: StateFlow<Int> = _claimRefreshTick.asStateFlow()

    private val _globalAdConfig = MutableStateFlow(GlobalAdConfig())
    val globalAdConfig: StateFlow<GlobalAdConfig> = _globalAdConfig.asStateFlow()

    private val _cloudProfile = MutableStateFlow<UserCloudProfile?>(null)
    val cloudProfile: StateFlow<UserCloudProfile?> = _cloudProfile.asStateFlow()

    private val _featureUnlocks = MutableStateFlow<FirestoreResource<List<FeatureUnlockRecord>>>(FirestoreResource.Loading)
    val featureUnlocks: StateFlow<FirestoreResource<List<FeatureUnlockRecord>>> = _featureUnlocks.asStateFlow()

    private val fallbackRewardAdState = MutableStateFlow(RewardAdUiState()).asStateFlow()
    val rewardAdUiState: StateFlow<RewardAdUiState> = runCatching {
        adSecurityManager?.adUiState
    }.getOrNull() ?: fallbackRewardAdState

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudSyncMessage = MutableStateFlow<String?>(null)
    val cloudSyncMessage: StateFlow<String?> = _cloudSyncMessage.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    private var featureUnlocksJob: Job? = null
    private var debouncedCloudPrefSyncJob: Job? = null
    private var activeAuthenticatedUid: String? = null

    val emojiUsageState: StateFlow<EmojiUsageState> = runCatching {
        emojiUsageManager?.usageState
    }.getOrNull() ?: MutableStateFlow(EmojiUsageState()).asStateFlow()

    val customPhotoTheme: StateFlow<CustomPhotoTheme> = runCatching {
        customBackgroundManager?.theme
    }.getOrNull() ?: MutableStateFlow(CustomPhotoTheme()).asStateFlow()

    val downloadedThemeIds: StateFlow<Set<String>> = runCatching {
        customBackgroundManager?.downloadedThemeIds
    }.getOrNull() ?: MutableStateFlow(emptySet<String>()).asStateFlow()

    val licenseState: StateFlow<LicenseUiState> = runCatching {
        trialLicenseManager?.licenseState
    }.getOrNull() ?: MutableStateFlow(LicenseUiState()).asStateFlow()

    val isEffectiveVip: StateFlow<Boolean> = combine(_monetizationVip, licenseState) { mVip, lic ->
        mVip || lic.isPaidOrAdminVip
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val isFirebaseConnected: StateFlow<Boolean> = runCatching {
        trialLicenseManager?.isFirebaseConnected
    }.getOrNull() ?: MutableStateFlow(false).asStateFlow()

    val lastFirebaseSyncMs: StateFlow<Long> = runCatching {
        trialLicenseManager?.lastFirebaseSyncTimestampMs
    }.getOrNull() ?: MutableStateFlow(0L).asStateFlow()

    val appVersionLabel: String = runCatching {
        trialLicenseManager?.getAppVersionLabel() ?: "1.0"
    }.getOrDefault("1.0")

    private val _downloadingThemeIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingThemeIds: StateFlow<Set<String>> = _downloadingThemeIds.asStateFlow()

    val startupRecoveryMessage: StateFlow<String?> = StartupRecoveryTracker.recoveryMessage

    fun dismissStartupRecoveryMessage() {
        StartupRecoveryTracker.dismiss()
    }

    private val fallbackSettings = KeyboardSettings()
    val settings: StateFlow<KeyboardSettings> = runCatching {
        val repo = repository ?: return@runCatching MutableStateFlow(fallbackSettings).asStateFlow()
        repo.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = runCatching { repo.getCachedSettingsSnapshot() }.getOrDefault(fallbackSettings)
        )
    }.getOrElse {
        StartupRecoveryTracker.recordRecovery(
            component = "Preferences",
            userFriendlyReason = "Using default keyboard settings."
        )
        MutableStateFlow(fallbackSettings).asStateFlow()
    }

    private val _downloadingIds = MutableStateFlow<Set<String>>(emptySet())

    private val fallbackLanguagePacks: List<LanguagePackUiState> = runCatching {
        LanguageCatalog.allItems.map { item ->
            LanguagePackUiState(
                catalog = item,
                isDownloaded = item.isBuiltIn,
                isEnabled = item.isBuiltIn,
                isActive = item.id == LanguageCatalog.ENGLISH_ID,
                isDownloading = false,
                fileSizeBytes = 0L
            )
        }
    }.getOrDefault(emptyList())

    val languagePacks: StateFlow<List<LanguagePackUiState>> = runCatching {
        val langMgr = languagePackManager
            ?: return@runCatching MutableStateFlow(fallbackLanguagePacks).asStateFlow()
        combine(
            settings,
            langMgr.downloadedFiles,
            _downloadingIds
        ) { currentSettings, downloadedMap, downloading ->
            LanguageCatalog.allItems.map { item ->
                val downloaded = item.isBuiltIn || downloadedMap.containsKey(item.id)
                val enabled = item.isBuiltIn || (downloaded && item.id in currentSettings.enabledLanguageIds)
                LanguagePackUiState(
                    catalog = item,
                    isDownloaded = downloaded,
                    isEnabled = enabled,
                    isActive = currentSettings.activeLanguageId == item.id,
                    isDownloading = item.id in downloading,
                    fileSizeBytes = downloadedMap[item.id] ?: 0L
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = fallbackLanguagePacks
        )
    }.getOrElse {
        MutableStateFlow(fallbackLanguagePacks).asStateFlow()
    }

    val clipboardClips: StateFlow<List<String>> = runCatching {
        clipboardManager?.clips
    }.getOrNull() ?: MutableStateFlow(emptyList<String>()).asStateFlow()

    val hasFreshTextClip: StateFlow<Boolean> = runCatching {
        clipboardManager?.hasFreshTextClip
    }.getOrNull() ?: MutableStateFlow(false).asStateFlow()

    val freshTextClipTimestampMs: StateFlow<Long> = runCatching {
        clipboardManager?.freshTextClipTimestampMs
    }.getOrNull() ?: MutableStateFlow(0L).asStateFlow()

    val latestScreenshotClip: StateFlow<ScreenshotClip?> = runCatching {
        clipboardManager?.latestScreenshotClip
    }.getOrNull() ?: MutableStateFlow<ScreenshotClip?>(null).asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _playgroundText = MutableStateFlow("")
    val playgroundText: StateFlow<String> = _playgroundText.asStateFlow()

    private val _playgroundCursorPos = MutableStateFlow(0)
    val playgroundCursorPos: StateFlow<Int> = _playgroundCursorPos.asStateFlow()

    private val _playgroundShift = MutableStateFlow(ShiftState.ONCE)
    val playgroundShift: StateFlow<ShiftState> = _playgroundShift.asStateFlow()

    private val onboardingPrefs = runCatching {
        application.getSharedPreferences(PREFS_ONBOARDING, Context.MODE_PRIVATE)
    }.getOrNull()
    private val uiLanguagePrefs = runCatching {
        application.getSharedPreferences(PREFS_UI_LANGUAGE, Context.MODE_PRIVATE)
    }.getOrNull()
    private val initialSetupCompleted: Boolean = runCatching {
        (onboardingPrefs?.getBoolean(KEY_SETUP_COMPLETED, false) ?: false) ||
            (onboardingPrefs?.getBoolean(KEY_HAS_COMPLETED_FEATURE_TOUR, false) ?: false)
    }.getOrDefault(false)

    private val _onboardingStage = MutableStateFlow(
        if (initialSetupCompleted) ZaraOnboardingStage.NONE else ZaraOnboardingStage.WELCOME
    )
    val onboardingStage: StateFlow<ZaraOnboardingStage> = _onboardingStage.asStateFlow()

    private val _isGuideReplayMode = MutableStateFlow(false)
    val isGuideReplayMode: StateFlow<Boolean> = _isGuideReplayMode.asStateFlow()

    private val _appUiLanguage = MutableStateFlow(
        runCatching {
            AppUiLanguage.fromCode(uiLanguagePrefs?.getString(KEY_APP_UI_LANGUAGE, AppUiLanguage.BENGALI.code))
        }.getOrDefault(AppUiLanguage.BENGALI)
    )
    val appUiLanguage: StateFlow<AppUiLanguage> = _appUiLanguage.asStateFlow()

    private val _tourStepIndex = MutableStateFlow(0)
    val tourStepIndex: StateFlow<Int> = _tourStepIndex.asStateFlow()

    private val _showFinalVipBanner = MutableStateFlow(false)
    val showFinalVipBanner: StateFlow<Boolean> = _showFinalVipBanner.asStateFlow()

    private var pendingExternalFlow: ExternalSettingsFlowType = ExternalSettingsFlowType.NONE
    private var externalFlowLaunchedAtMs: Long = 0L
    private var finalVipBannerJob: Job? = null

    private var hasInitializedImeStatus: Boolean = false
    private var lastShiftTapMs: Long = 0L
    private var lastSpaceTapMs: Long = 0L
    private val playgroundBanglishRawBuffer = StringBuilder()
    private var playgroundBanglishBaseText: String = ""
    private var playgroundBanglishAfterText: String = ""
    private val playgroundDeletionTracker = SmartDeletionTracker()
    private val _playgroundPendingUndoText = MutableStateFlow("")
    val playgroundPendingUndoText: StateFlow<String> = _playgroundPendingUndoText.asStateFlow()

    init {
        runCatching {
            EmojiCompatHelper.ensureInitialized(application)
            FinalKeyboardAndAdsFix.initAndPreloadAds(application)
            FinalProductionKeyboardSuite.initAndPreloadAds(application)
            FullAndFinalKeyboardEngine.initAds(application)
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    SmartWordPredictor.init(application)
                    SmartWordPredictor.setPersonalLearningEnabled(settings.value.personalLearningEnabled)
                }.onFailure {
                    StartupRecoveryTracker.recordRecovery(
                        component = "Word Engine",
                        userFriendlyReason = "Using built-in dictionary defaults."
                    )
                }
                runCatching { repository?.ensureSoundDefaultMigrated() }
                if (!isEffectiveVip.value && monetizationEngine?.isWithinInitialThreeDayTrial() == true) {
                    runCatching { repository?.seedInitialTrialTouchDefaultsIfNeeded() }
                    runCatching { customBackgroundManager?.seedTrialDefaultPresetIfUnset(BannerPresetCatalog.PRESET_CUTE_CARTOON) }
                }
                runCatching { trialLicenseManager?.syncNowOnLaunchOrServiceStart() }.onFailure {
                    StartupRecoveryTracker.recordRecovery(
                        component = "Cloud Auto-Sync",
                        userFriendlyReason = "Continuing safely with cached status."
                    )
                }
                runCatching { trialLicenseManager?.syncStorageInBackground(forcePersistToDocuments = false) }
            }
            runCatching { refreshImeStatus() }.onFailure {
                StartupRecoveryTracker.recordRecovery(
                    component = "Keyboard Status",
                    userFriendlyReason = "Refreshed default setup state."
                )
            }
            runCatching { refreshLicenseState() }.onFailure {
                StartupRecoveryTracker.recordRecovery(
                    component = "License Sync",
                    userFriendlyReason = "Restored safe default license state."
                )
            }
            runCatching {
                monetizationEngine?.clearUnverifiedCachedVipFlag()
                _monetizationVip.value = monetizationEngine?.isUserVip() ?: false
            }
            runCatching { runDirectEntryCheck() }
            runCatching { runStartupMonetizationCheck() }
            viewModelScope.launch {
                runCatching {
                    settings.collect { latest ->
                        SmartWordPredictor.setPersonalLearningEnabled(latest.personalLearningEnabled)
                    }
                }
            }
            viewModelScope.launch {
                runCatching {
                    trialLicenseManager?.licenseState?.collect { state ->
                        syncLicenseVisualLifecycle(state)
                    }
                }
            }
            viewModelScope.launch {
                runCatching {
                    settings.drop(1).collect { latest ->
                        if (activeAuthenticatedUid != null &&
                            runCatching { FirebaseAuth.getInstance().currentUser?.uid == activeAuthenticatedUid }.getOrDefault(false)
                        ) {
                            scheduleDebouncedCloudPrefSync(latest)
                        }
                    }
                }
            }
            startTrialCountdownTicker()
        }.onFailure {
            StartupRecoveryTracker.recordRecovery(
                component = "Studio",
                userFriendlyReason = "Loaded studio safely with default configuration."
            )
        }
    }

    fun onAuthenticatedUserReady(uid: String) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        if (uid.isBlank() || currentUser.uid != uid) return
        if (activeAuthenticatedUid == uid && featureUnlocksJob?.isActive == true) return
        activeAuthenticatedUid = uid

        val cloudRepo = cloudFirestoreRepository ?: return

        featureUnlocksJob?.cancel()
        featureUnlocksJob = viewModelScope.launch {
            cloudRepo.observeFeatureUnlocks(uid).collect { resource ->
                _featureUnlocks.value = resource
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            cloudRepo.fetchGlobalAdConfig().onSuccess { config ->
                _globalAdConfig.value = config
            }
            cloudRepo.upsertUserProfile(
                user = currentUser,
                rkId = licenseState.value.deviceId,
                appVersion = appVersionLabel
            ).onSuccess { profile ->
                _cloudProfile.value = profile
                _cloudSyncError.value = null
            }.onFailure { err ->
                _cloudSyncError.value = resolveFirestoreUserMessage(err, "Unable to sync account profile.")
            }
            cloudRepo.saveCloudKeyboardPreferences(settings.value)
            val userEmail = currentUser.email.orEmpty()
            if (userEmail.isNotBlank()) {
                val localVip = isEffectiveVip.value
                FinalProductionKeyboardSuite.syncVerifiedVipAcrossDevices(
                    context = getApplication(),
                    googleEmail = userEmail,
                    rkId = licenseState.value.deviceId,
                    hasLocalVerifiedVip = localVip
                ) { restoredFromCloud ->
                    if (restoredFromCloud) {
                        monetizationEngine?.setUserVipVerified(true, source = KeyboardMonetizationEngine.VIP_SOURCE_FIREBASE)
                        _monetizationVip.value = true
                        _claimRefreshTick.update { it + 1 }
                    }
                    FullAndFinalKeyboardEngine.signInWithGoogleFreeAndRestoreVip(
                        context = getApplication(),
                        emailInput = userEmail,
                        unlockVip = localVip || restoredFromCloud
                    ) { _, _ -> }
                }
            }
        }
    }

    private fun scheduleDebouncedCloudPrefSync(latestSettings: KeyboardSettings) {
        debouncedCloudPrefSyncJob?.cancel()
        debouncedCloudPrefSyncJob = viewModelScope.launch(Dispatchers.IO) {
            delay(800L)
            if (activeAuthenticatedUid == null) return@launch
            cloudFirestoreRepository?.saveCloudKeyboardPreferences(latestSettings)
        }
    }

    fun syncKeyboardSettingsToCloud() {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val cloudRepo = cloudFirestoreRepository
        if (user == null || cloudRepo == null) {
            _cloudSyncError.value = "Sign in with Google to sync settings to the cloud."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isCloudSyncing.value = true
            _cloudSyncError.value = null
            _cloudSyncMessage.value = null
            val profileResult = cloudRepo.upsertUserProfile(
                user = user,
                rkId = licenseState.value.deviceId,
                appVersion = appVersionLabel
            )
            profileResult.onSuccess { profile ->
                _cloudProfile.value = profile
            }
            val prefResult = cloudRepo.saveCloudKeyboardPreferences(settings.value)
            prefResult.onSuccess {
                _cloudSyncMessage.value = "Cloud profile and keyboard preferences synced."
            }.onFailure { err ->
                _cloudSyncError.value = resolveFirestoreUserMessage(err, "Cloud sync failed. Please try again.")
            }
            _isCloudSyncing.value = false
        }
    }

    fun runDirectEntryCheck() {
        val mgr = noLoginKeyboardManager ?: return
        runCatching {
            mgr.checkDirectEntry { state ->
                _entryState.value = state
            }
        }
    }

    fun runStartupMonetizationCheck() {
        val engine = monetizationEngine ?: return
        runCatching {
            engine.clearUnverifiedCachedVipFlag()
            _monetizationVip.value = engine.isUserVip()
            engine.initializeAppSession { status, _, isVip ->
                _startupStatus.value = status
                _monetizationVip.value = isVip
                _claimRefreshTick.update { it + 1 }
            }
        }
    }

    fun isAiHubUnlockedNow(state: LicenseUiState = licenseState.value): Boolean {
        return state.isAiHubUnlocked ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.AI_HUB_ITEM_ID,
                category = SectionCategory.AI_FEATURE,
                isVip = isEffectiveVip.value
            ) == true
    }

    fun isBanglishUnlockedNow(state: LicenseUiState = licenseState.value): Boolean {
        return state.isBanglishUnlocked ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.BANGLISH_ITEM_ID,
                category = SectionCategory.ROMANCE_BENGALI,
                isVip = isEffectiveVip.value
            ) == true
    }

    private fun isRgbEffectAllowed(effect: RgbEffect, state: LicenseUiState = licenseState.value): Boolean {
        if (effect == RgbEffect.NORMAL_DEFAULT) return true
        return state.isThemeItemUnlocked(effect.id, isPermanentlyFree = !effect.isVipEffect) ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.rgbEffectKey(effect),
                category = SectionCategory.RGB_EFFECT,
                isVip = isEffectiveVip.value
            ) == true
    }

    private fun isTouchEffectAllowed(fx: TouchTypingEffect, state: LicenseUiState = licenseState.value): Boolean {
        if (fx == TouchTypingEffect.NONE) return true
        return state.isThemeItemUnlocked(fx.id, isPermanentlyFree = !fx.isVipEffect) ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.touchEffectKey(fx),
                category = MonetizationKeys.touchEffectCategory(fx),
                isVip = isEffectiveVip.value
            ) == true
    }

    private fun isThemeOrBannerAllowed(
        itemId: String,
        isPermanentlyFree: Boolean = false,
        state: LicenseUiState = licenseState.value
    ): Boolean {
        if (BannerPresetCatalog.findById(itemId) != null) return true
        return state.isThemeItemUnlocked(itemId, isPermanentlyFree = isPermanentlyFree) ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = itemId,
                category = MonetizationKeys.bannerPresetCategory(itemId),
                isVip = isEffectiveVip.value
            ) == true
    }

    private fun isSoundAllowed(profile: SwitchSoundProfile): Boolean {
        if (profile == SwitchSoundProfile.SILENT) return true
        return isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(
                uniqueItemId = MonetizationKeys.soundProfileKey(profile),
                category = SectionCategory.SOUND_EFFECT,
                isVip = isEffectiveVip.value
            ) == true
    }

    fun getSectionItemClaimState(
        uniqueItemId: String,
        category: SectionCategory,
        isSelected: Boolean
    ): ItemClaimState {
        val isVip = isEffectiveVip.value
        val engine = monetizationEngine
        return engine?.getItemClaimState(
            uniqueItemId = uniqueItemId,
            category = category,
            isSelected = isSelected,
            isVip = isVip
        ) ?: ItemClaimState(
            isUnlocked = !category.requiresAd || isVip,
            isSelected = isSelected,
            showLiveAnimation = !category.requiresAd || isVip,
            showPreviewBannerOnly = false,
            watchedAds = 0,
            requiredAds = if (category.requiresAd) category.defaultAdsRequired else 0,
            durationDays = if (category.requiresAd) category.defaultUnlockDays else 0,
            remainingMillis = if (!category.requiresAd || isVip) Long.MAX_VALUE else 0L,
            actionButtonText = if (isSelected) "Active ✓" else "Apply",
            statusChipText = if (isVip) "VIP" else "Free"
        )
    }

    fun claimSectionItemWithAd(
        activity: Activity?,
        uniqueItemId: String,
        category: SectionCategory,
        onResult: (unlocked: Boolean, feedbackMessage: String) -> Unit
    ) {
        val isVip = isEffectiveVip.value
        if (!category.requiresAd || isVip) {
            _claimRefreshTick.update { it + 1 }
            onResult(true, "Unlocked")
            return
        }
        if (activity == null) {
            onResult(false, "Please reopen the app window to watch a rewarded ad.")
            return
        }
        val engine = monetizationEngine
        if (engine == null) {
            onResult(false, "Ad service unavailable.")
            return
        }
        engine.claimItemWithAd(
            activity = activity,
            uniqueItemId = uniqueItemId,
            category = category,
            isVip = false,
            onResult = { unlocked, feedback ->
                _claimRefreshTick.update { it + 1 }
                onResult(unlocked, feedback)
            }
        )
    }

    fun getItemLockState(
        itemId: String,
        type: KeyboardFeatureType
    ): ItemLockState {
        val mgr = noLoginKeyboardManager
        val isVip = licenseState.value.isAllUnlocked || licenseState.value.hasVipAccess
        return mgr?.getItemState(itemId = itemId, type = type, isVip = isVip) ?: ItemLockState(
            unlocked = true,
            showAnimation = true,
            showPreviewBannerOnly = false,
            adsWatched = 0,
            adsNeeded = 0,
            remainingMillis = Long.MAX_VALUE,
            badgeLabel = if (isVip) "VIP" else "FREE"
        )
    }

    fun preloadAdForActivity(activity: Activity?) {
        if (activity != null) {
            runCatching { FinalKeyboardAndAdsFix.initAndPreloadAds(activity) }
            runCatching { FinalProductionKeyboardSuite.preloadRewardedAd(activity) }
            runCatching { FullAndFinalKeyboardEngine.preloadRewarded(activity) }
            runCatching { noLoginKeyboardManager?.preloadAd(activity) }
            runCatching { monetizationEngine?.preloadRewardedAd(activity) }
        }
        runCatching { adSecurityManager?.preloadRewardedAd() }
    }

    fun watchAdForItem(
        activity: Activity?,
        itemId: String,
        type: KeyboardFeatureType,
        onDone: (Boolean, String, ItemLockState) -> Unit = { _, _, _ -> }
    ) {
        if (activity == null) {
            onDone(false, "Please reopen the app window to watch a rewarded ad.", getItemLockState(itemId, type))
            return
        }
        val mgr = noLoginKeyboardManager
        if (mgr == null) {
            onDone(false, "Ad service unavailable.", getItemLockState(itemId, type))
            return
        }
        mgr.watchAdForItem(
            activity = activity,
            itemId = itemId,
            type = type,
            isVip = licenseState.value.isAllUnlocked || licenseState.value.hasVipAccess,
            onDone = onDone
        )
    }

    fun watchRewardedAd(
        activity: Activity?,
        category: FeatureCategory = FeatureCategory.AI_FEATURE
    ) {
        val mgr = adSecurityManager ?: return
        mgr.initializeMobileAds()
        mgr.showRewardedAd(
            activity = activity,
            category = category,
            globalConfig = _globalAdConfig.value,
            rkId = licenseState.value.deviceId,
            appVersion = appVersionLabel
        ) {
            val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            if (user != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    cloudFirestoreRepository?.upsertUserProfile(
                        user = user,
                        rkId = licenseState.value.deviceId,
                        appVersion = appVersionLabel
                    )?.onSuccess { updatedProfile ->
                        _cloudProfile.value = updatedProfile
                    }
                }
            }
        }
    }

    fun clearCloudStateOnSignOut() {
        activeAuthenticatedUid = null
        featureUnlocksJob?.cancel()
        featureUnlocksJob = null
        debouncedCloudPrefSyncJob?.cancel()
        debouncedCloudPrefSyncJob = null
        cloudFirestoreRepository?.detachAllListeners()
        adSecurityManager?.resetOnSignOut()
        FinalProductionKeyboardSuite.clearLinkedVipOnSignOut(getApplication())
        FullAndFinalKeyboardEngine.clearSignedInVipOnSignOut(getApplication())
        _cloudProfile.value = null
        _featureUnlocks.value = FirestoreResource.Loading
        _cloudSyncMessage.value = null
        _cloudSyncError.value = null
        _isCloudSyncing.value = false
    }

    fun dismissCloudSyncStatus() {
        _cloudSyncMessage.value = null
        _cloudSyncError.value = null
        adSecurityManager?.clearStatusMessages()
    }

    private fun startTrialCountdownTicker() {
        runCatching {
            viewModelScope.launch {
                while (isActive) {
                    delay(15_000L)
                    runCatching {
                        val state = trialLicenseManager?.refreshState() ?: licenseState.value
                        syncLicenseVisualLifecycle(state)
                    }
                }
            }
        }
    }

    fun refreshLicenseState() {
        runCatching {
            val state = trialLicenseManager?.refreshState() ?: licenseState.value
            syncLicenseVisualLifecycle(state)
            _claimRefreshTick.update { it + 1 }
        }
    }

    fun refreshAndGetLicenseState(): LicenseUiState {
        return runCatching {
            val state = trialLicenseManager?.refreshState() ?: licenseState.value
            syncLicenseVisualLifecycle(state)
            state
        }.getOrElse { licenseState.value }
    }

    fun syncDeviceInfoOnResume() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = runCatching { trialLicenseManager?.syncNowOnLaunchOrServiceStart() }
                .getOrNull() ?: licenseState.value
            syncLicenseVisualLifecycle(state)
        }
    }

    fun retryServerVerification() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = runCatching { trialLicenseManager?.retryServerVerification() }
                .getOrNull() ?: licenseState.value
            syncLicenseVisualLifecycle(state)
        }
    }

    private fun syncLicenseVisualLifecycle(state: LicenseUiState) {
        runCatching {
            if (state.isPaidOrAdminVip && !_monetizationVip.value) {
                _monetizationVip.value = true
                val vipSource = if (state.unlockMethod?.startsWith("UPI_") == true) {
                    KeyboardMonetizationEngine.VIP_SOURCE_PURCHASE
                } else {
                    KeyboardMonetizationEngine.VIP_SOURCE_FIREBASE
                }
                monetizationEngine?.setUserVipVerified(true, source = vipSource)
                val email = runCatching { FirebaseAuth.getInstance().currentUser?.email.orEmpty() }.getOrDefault("")
                if (email.isNotBlank()) {
                    FinalProductionKeyboardSuite.syncVerifiedVipAcrossDevices(
                        context = getApplication(),
                        googleEmail = email,
                        rkId = state.deviceId,
                        hasLocalVerifiedVip = true
                    )
                }
            }
            enforceBanglishVipLockIfExpired(state)
            if (!state.isServerVerified) {
                return
            }
            val repo = repository
            val bgMgr = customBackgroundManager
            if (!state.isDeviceBlocked && (state.isPaidOrAdminVip || _monetizationVip.value)) {
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        repo?.resetPostTrialRevertFlag()
                        bgMgr?.resetPostTrialVisualRevertFlag()
                    }
                }
            } else if (state.isFreeStandardMode && !_monetizationVip.value && repo != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        val curSettings = repo.getCachedSettingsSnapshot()
                        if (curSettings.effect != RgbEffect.NORMAL_DEFAULT &&
                            !isRgbEffectAllowed(curSettings.effect, state)
                        ) {
                            repo.updateEffect(RgbEffect.NORMAL_DEFAULT)
                        }
                        if (curSettings.touchEffect != TouchTypingEffect.NONE &&
                            !isTouchEffectAllowed(curSettings.touchEffect, state)
                        ) {
                            repo.updateTouchEffect(TouchTypingEffect.NONE)
                        }
                        if (curSettings.switchSound != SwitchSoundProfile.SILENT &&
                            !isSoundAllowed(curSettings.switchSound)
                        ) {
                            repo.updateSwitchSound(SwitchSoundProfile.SILENT)
                        }
                        if (!state.isStylishFontsUnlocked) {
                            if (!StylishFontEngine.isDefaultFont(curSettings.englishFontId)) {
                                repo.updateEnglishFontId("en_normal")
                            }
                            if (!StylishFontEngine.isDefaultFont(curSettings.bengaliFontId)) {
                                repo.updateBengaliFontId("bn_normal")
                            }
                        }
                        val photo = bgMgr?.getCurrentTheme()
                        if (photo != null && !photo.hasCustomGalleryPhoto && photo.hasPhoto) {
                            val itemId = when {
                                photo.keyboardThemeId > 0 -> MonetizationKeys.studioThemeKey(photo.keyboardThemeId)
                                !photo.downloadedThemeId.isNullOrBlank() -> photo.downloadedThemeId
                                else -> photo.presetId.orEmpty()
                            }
                            if (itemId.isBlank() || !isThemeOrBannerAllowed(itemId, isPermanentlyFree = false, state = state)) {
                                bgMgr.clearBuiltInPresetOrComboPreservingGalleryPhoto()
                            }
                        }
                    }
                }
            }
            com.example.notifications.VipNotificationHelper.evaluateAndNotify(getApplication(), state)
        }
    }

    private fun enforceBanglishVipLockIfExpired(state: LicenseUiState) {
        if (!isBanglishUnlockedNow(state) && settings.value.activeLanguageId == LanguageCatalog.BANGLISH_ID) {
            viewModelScope.launch {
                runCatching { repository?.updateActiveLanguage(LanguageCatalog.ENGLISH_ID) }
            }
        }
    }

    fun generateDiscountedUniqueAmount(baseAmountInr: Int): String {
        return trialLicenseManager?.generateDiscountedUniqueAmount(baseAmountInr)
            ?: String.format(java.util.Locale.US, "%.2f", baseAmountInr.coerceAtLeast(1).toDouble())
    }

    fun registerPendingPayment(
        planScope: String,
        baseAmountInr: Int,
        uniqueAmountFormatted: String,
        durationDays: Int
    ): String {
        return trialLicenseManager?.registerPendingPayment(
            planScope = planScope,
            baseAmountInr = baseAmountInr,
            uniqueAmountFormatted = uniqueAmountFormatted,
            durationDays = durationDays
        ).orEmpty()
    }

    fun createOfficialUpiIntent(
        planScope: String = TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
        amountInr: Int? = null,
        uniqueAmountFormatted: String? = null,
        durationDays: Int? = null
    ): Pair<String, Intent> {
        return trialLicenseManager?.createOfficialUpiIntent(
            planScope = planScope,
            overrideAmountInr = amountInr,
            uniqueAmountFormatted = uniqueAmountFormatted,
            overrideDurationDays = durationDays
        ) ?: ("" to Intent(Intent.ACTION_VIEW))
    }

    fun verifyUpiPaymentResult(
        resultCode: Int,
        data: Intent?,
        expectedTxnRef: String?,
        planScope: String = TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
        purchasedDurationDays: Int? = null
    ): UpiVerificationResult {
        return trialLicenseManager?.verifyUpiIntentResult(
            resultCode = resultCode,
            data = data,
            expectedTxnRef = expectedTxnRef,
            planScope = planScope,
            purchasedDurationDays = purchasedDurationDays
        ) ?: UpiVerificationResult.Cancelled
    }

    fun buildUpiQrPayload(
        planScope: String = TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
        amountInr: Int? = null,
        uniqueAmountFormatted: String? = null,
        durationDays: Int? = null
    ): String {
        return trialLicenseManager?.buildUpiQrPayload(
            planScope = planScope,
            overrideAmountInr = amountInr,
            uniqueAmountFormatted = uniqueAmountFormatted,
            overrideDurationDays = durationDays
        ).orEmpty()
    }

    fun refreshImeStatus() {
        val context = getApplication<Application>()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val expectedComponent = ComponentName(context, RgbKeyboardService::class.java)
        val expectedId = expectedComponent.flattenToShortString()
        val expectedFullId = expectedComponent.flattenToString()

        val enabledList = runCatching { imm?.enabledInputMethodList.orEmpty() }.getOrDefault(emptyList())
        val isEnabled = enabledList.any { info ->
            info.packageName == context.packageName &&
                (info.serviceName.endsWith("RgbKeyboardService") ||
                    info.id == expectedId ||
                    info.id == expectedFullId)
        }

        val defaultIme = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()

        val isSelected = defaultIme == expectedId ||
            defaultIme == expectedFullId ||
            (defaultIme.startsWith(context.packageName) && defaultIme.contains("RgbKeyboardService"))

        val updated = ImeStatus(
            isEnabled = isEnabled,
            isSelected = isSelected
        )
        _imeStatus.value = updated

        hasInitializedImeStatus = true
    }

    private fun markOnboardingPersistedCompleted() {
        runCatching {
            onboardingPrefs?.edit()
                ?.putBoolean(KEY_SETUP_COMPLETED, true)
                ?.putBoolean(KEY_HAS_COMPLETED_FEATURE_TOUR, true)
                ?.apply()
        }
    }

    fun advanceFromWelcomeToGuidedSetup() {
        pendingExternalFlow = ExternalSettingsFlowType.NONE
        _tourStepIndex.value = 0
        _onboardingStage.value = ZaraOnboardingStage.GUIDED_SETUP
    }

    fun openFullOnboardingGuide() {
        finalVipBannerJob?.cancel()
        _showFinalVipBanner.value = false
        pendingExternalFlow = ExternalSettingsFlowType.NONE
        _tourStepIndex.value = 0
        _isGuideReplayMode.value = true
        _onboardingStage.value = ZaraOnboardingStage.WELCOME
    }

    fun replayFeatureTour() {
        finalVipBannerJob?.cancel()
        _showFinalVipBanner.value = false
        pendingExternalFlow = ExternalSettingsFlowType.NONE
        _tourStepIndex.value = 0
        _isGuideReplayMode.value = true
        _onboardingStage.value = ZaraOnboardingStage.GUIDED_SETUP
    }

    fun notifyLaunchingExternalSystemUi(flowType: ExternalSettingsFlowType) {
        if (_onboardingStage.value == ZaraOnboardingStage.GUIDED_SETUP) {
            pendingExternalFlow = flowType
            externalFlowLaunchedAtMs = System.currentTimeMillis()
        }
    }

    fun consumeExternalSystemUiReturn(
        isActivityResume: Boolean,
        windowHadLostFocus: Boolean
    ): ExternalReturnResolution? {
        if (_onboardingStage.value != ZaraOnboardingStage.GUIDED_SETUP) {
            pendingExternalFlow = ExternalSettingsFlowType.NONE
            return null
        }
        val activeFlow = pendingExternalFlow
        if (activeFlow == ExternalSettingsFlowType.NONE) return null

        val elapsedMs = System.currentTimeMillis() - externalFlowLaunchedAtMs
        val readyToResolve = when (activeFlow) {
            ExternalSettingsFlowType.IME_SETTINGS -> isActivityResume
            ExternalSettingsFlowType.IME_PICKER -> isActivityResume || windowHadLostFocus || elapsedMs >= 250L
            ExternalSettingsFlowType.NONE -> false
        }
        if (!readyToResolve) return null

        pendingExternalFlow = ExternalSettingsFlowType.NONE
        val resolution = resolveExternalSettingsReturn(
            currentStepIndex = _tourStepIndex.value,
            flowType = activeFlow,
            imeStatus = _imeStatus.value
        ) ?: return null
        _tourStepIndex.value = resolution.nextStepIndex
        return resolution
    }

    /**
     * Handles real target activation during GUIDED_SETUP.
     * Step 0 (ENABLE_KEYBOARD) and Step 1 (SELECT_KEYBOARD) await system UI return via
     * `consumeExternalSystemUiReturn` rather than advancing blindly on button tap.
     * Returns pair of (primary, optional followUp) voice script to play when advancing inline.
     */
    fun onTourTargetTapped(tappedTarget: FeatureTourTarget): Pair<BanglaGuideScript, BanglaGuideScript?>? {
        if (_onboardingStage.value != ZaraOnboardingStage.GUIDED_SETUP) return null
        val steps = buildInteractiveTourSteps(_imeStatus.value)
        val safeIdx = _tourStepIndex.value.coerceIn(0, steps.lastIndex)
        if (steps[safeIdx].target != tappedTarget) return null

        // Steps 0 & 1 wait for external Android Settings / IME Picker return
        if (tappedTarget == FeatureTourTarget.ENABLE_KEYBOARD ||
            tappedTarget == FeatureTourTarget.SELECT_KEYBOARD
        ) {
            return null
        }

        val outcome = resolveTourTapOutcome(
            steps = steps,
            currentStepIndex = safeIdx,
            tappedTarget = tappedTarget
        ) ?: return null

        return if (outcome.isCompleted) {
            markOnboardingPersistedCompleted()
            _tourStepIndex.value = 0
            _isGuideReplayMode.value = false
            _onboardingStage.value = ZaraOnboardingStage.COMPLETION
            null
        } else {
            _tourStepIndex.value = outcome.nextStepIndex
            val nextVoice = steps[outcome.nextStepIndex].voiceScript
            BanglaGuideScript.CORRECT_TARGET to nextVoice
        }
    }

    fun skipOrCloseFeatureTour() {
        pendingExternalFlow = ExternalSettingsFlowType.NONE
        markOnboardingPersistedCompleted()
        _tourStepIndex.value = 0
        _isGuideReplayMode.value = false
        _onboardingStage.value = ZaraOnboardingStage.NONE
    }

    fun completeGuidedCompletionScreen() {
        pendingExternalFlow = ExternalSettingsFlowType.NONE
        markOnboardingPersistedCompleted()
        _tourStepIndex.value = 0
        _isGuideReplayMode.value = false
        _onboardingStage.value = ZaraOnboardingStage.NONE
    }

    fun setAppUiLanguage(language: AppUiLanguage) {
        _appUiLanguage.value = language
        runCatching { uiLanguagePrefs?.edit()?.putString(KEY_APP_UI_LANGUAGE, language.code)?.apply() }
    }

    fun triggerKeyFeedback(isModifier: Boolean) {
        feedbackEngine?.triggerKeyFeedback(settings.value, isModifier)
    }

    fun triggerDeleteFeedback() {
        feedbackEngine?.triggerKeyFeedback(settings.value, isModifier = true, isDeleteKey = true)
    }

    fun auditionSwitch(profile: SwitchSoundProfile, volumePercent: Float = settings.value.soundVolumePercent) {
        val current = settings.value
        feedbackEngine?.triggerSwitchAudition(
            profile = profile,
            hapticEnabled = current.hapticEnabled,
            hapticStrength = current.hapticStrength,
            volumePercent = volumePercent
        )
    }

    private fun isBanglishVipActive(): Boolean {
        return settings.value.activeLanguageId == LanguageCatalog.BANGLISH_ID &&
            isBanglishUnlockedNow()
    }

    private fun resetPlaygroundBanglishBuffer() {
        playgroundBanglishRawBuffer.clear()
        playgroundBanglishBaseText = ""
        playgroundBanglishAfterText = ""
    }

    private fun autoTransliteratePlaygroundTail(beforeCursor: String): String {
        if (!isBanglishVipActive()) return beforeCursor
        if (playgroundBanglishRawBuffer.isNotEmpty()) {
            val rawWord = playgroundBanglishRawBuffer.toString()
            val romanized = BengaliTransliterator.transliterateWordWithContext(
                bengaliWord = rawWord,
                textBeforeWord = playgroundBanglishBaseText
            )
            val finalized = if (romanized.isNotEmpty()) "$playgroundBanglishBaseText$romanized" else beforeCursor
            resetPlaygroundBanglishBuffer()
            return finalized
        }
        val trailingBn = BengaliTransliterator.extractTrailingBengaliWord(beforeCursor)
        if (trailingBn.isEmpty()) return beforeCursor
        val prefix = beforeCursor.dropLast(trailingBn.length)
        val romanized = BengaliTransliterator.transliterateWordWithContext(trailingBn, prefix)
        return if (romanized.isEmpty()) beforeCursor else "$prefix$romanized"
    }

    private fun currentPlaygroundSplit(): Pair<String, String> {
        val current = _playgroundText.value
        val pos = _playgroundCursorPos.value.coerceIn(0, current.length)
        return current.substring(0, pos) to current.substring(pos)
    }

    private fun setPlaygroundTextWithCursor(beforeCursor: String, afterCursor: String) {
        _playgroundText.value = beforeCursor + afterCursor
        _playgroundCursorPos.value = beforeCursor.length
    }

    fun beginPlaygroundCursorSession(): Pair<String, Int> {
        dismissOneTimeClipsOnTyping()
        if (isBanglishVipActive() && playgroundBanglishRawBuffer.isNotEmpty()) {
            val (before, after) = currentPlaygroundSplit()
            val finalized = autoTransliteratePlaygroundTail(before)
            setPlaygroundTextWithCursor(finalized, after)
        } else {
            resetPlaygroundBanglishBuffer()
        }
        val current = _playgroundText.value
        val safePos = _playgroundCursorPos.value.coerceIn(0, current.length)
        _playgroundCursorPos.value = safePos
        return current to safePos
    }

    fun onPlaygroundCursorSet(targetIndex: Int) {
        val current = _playgroundText.value
        val clamped = targetIndex.coerceIn(0, current.length)
        if (_playgroundCursorPos.value != clamped) {
            _playgroundCursorPos.value = clamped
        }
    }

    fun onPlaygroundCursorMove(steps: Int) {
        if (steps == 0) return
        beginPlaygroundCursorSession()
        val current = _playgroundText.value
        var target = _playgroundCursorPos.value.coerceIn(0, current.length)
        val clampedSteps = steps.coerceIn(-12, 12)
        val dir = if (clampedSteps > 0) 1 else -1
        repeat(kotlin.math.abs(clampedSteps)) {
            if (dir < 0 && target > 0) {
                target = runCatching { current.offsetByCodePoints(target, -1) }
                    .getOrElse { (target - 1).coerceAtLeast(0) }
            } else if (dir > 0 && target < current.length) {
                target = runCatching { current.offsetByCodePoints(target, 1) }
                    .getOrElse { (target + 1).coerceAtMost(current.length) }
            }
        }
        _playgroundCursorPos.value = target
    }

    // Playground typing handlers (mirrors RgbKeyboardService behavior for live studio testing)
    fun onPlaygroundCommit(text: String) {
        dismissOneTimeClipsOnTyping()
        playgroundDeletionTracker.onTextCommitted()
        _playgroundPendingUndoText.value = ""
        val (before, after) = currentPlaygroundSplit()
        if (isBanglishVipActive()) {
            when {
                BengaliTransliterator.isBengaliWordText(text) -> {
                    if (playgroundBanglishRawBuffer.isEmpty()) {
                        playgroundBanglishBaseText = before
                        playgroundBanglishAfterText = after
                    }
                    playgroundBanglishRawBuffer.append(text)
                    val liveRomanized = BengaliTransliterator.transliterateWordWithContext(
                        bengaliWord = playgroundBanglishRawBuffer.toString(),
                        textBeforeWord = playgroundBanglishBaseText
                    )
                    if (liveRomanized.isNotEmpty()) {
                        setPlaygroundTextWithCursor(
                            playgroundBanglishBaseText + liveRomanized,
                            playgroundBanglishAfterText
                        )
                    }
                }
                BengaliTransliterator.isBengaliDigitText(text) -> {
                    val flushed = autoTransliteratePlaygroundTail(before)
                    val newBefore = flushed + BengaliTransliterator.convertBengaliDigits(text)
                    setPlaygroundTextWithCursor(newBefore, after)
                }
                BengaliTransliterator.isAutoTransliterateTriggerPunctuation(text) -> {
                    val normalizedPunct = BengaliTransliterator.normalizeBanglishPunctuation(text)
                    val converted = autoTransliteratePlaygroundTail(before)
                    if (settings.value.smartSuggestionsEnabled &&
                        settings.value.personalLearningEnabled &&
                        converted.isNotBlank()
                    ) {
                        SmartWordPredictor.learnFromCompletedInput(getApplication(), converted, LanguageCatalog.BANGLISH_ID)
                    }
                    setPlaygroundTextWithCursor(converted + normalizedPunct, after)
                }
                else -> {
                    val flushed = autoTransliteratePlaygroundTail(before)
                    val cleanText = if (BengaliTransliterator.containsBengaliScript(text)) {
                        BengaliTransliterator.transliterate(
                            text,
                            capitalizeSentences = BengaliTransliterator.isSentenceStartContext(flushed)
                        )
                    } else {
                        text
                    }
                    setPlaygroundTextWithCursor(flushed + cleanText, after)
                }
            }
        } else {
            resetPlaygroundBanglishBuffer()
            setPlaygroundTextWithCursor(before + text, after)
        }
        lastSpaceTapMs = 0L
        if (_playgroundShift.value == ShiftState.ONCE) {
            _playgroundShift.value = ShiftState.OFF
        }
    }

    fun onPlaygroundApplySuggestion(suggestion: String, replaceTokenLength: Int) {
        dismissOneTimeClipsOnTyping()
        playgroundDeletionTracker.onTextCommitted()
        _playgroundPendingUndoText.value = ""
        val (before, after) = currentPlaygroundSplit()
        val newBefore = if (playgroundBanglishRawBuffer.isNotEmpty()) {
            val base = playgroundBanglishBaseText
            val savedAfter = playgroundBanglishAfterText
            resetPlaygroundBanglishBuffer()
            val applied = "$base$suggestion "
            setPlaygroundTextWithCursor(applied, savedAfter)
            applied
        } else {
            val (applied, preservedAfter) = MultilingualSuggestionEngine.applySuggestionAtCursor(
                textBeforeCursor = before,
                textAfterCursor = after,
                suggestion = suggestion,
                replaceTokenLength = replaceTokenLength
            )
            setPlaygroundTextWithCursor(applied, preservedAfter)
            applied
        }
        if (settings.value.smartSuggestionsEnabled &&
            settings.value.personalLearningEnabled &&
            newBefore.isNotBlank()
        ) {
            val trimmedPrefix = if (replaceTokenLength > 0 && before.length >= replaceTokenLength) {
                before.dropLast(replaceTokenLength)
            } else {
                before
            }
            MultilingualSuggestionEngine.recordSuggestionAccepted(
                context = getApplication(),
                textBeforeToken = trimmedPrefix,
                acceptedWord = suggestion,
                languageId = settings.value.activeLanguageId
            )
        }
        lastSpaceTapMs = 0L
    }

    fun onPlaygroundBackspace() {
        dismissOneTimeClipsOnTyping()
        val (before, after) = currentPlaygroundSplit()
        if (isBanglishVipActive() && playgroundBanglishRawBuffer.isNotEmpty()) {
            val prevBefore = before
            val savedAfter = playgroundBanglishAfterText
            playgroundBanglishRawBuffer.deleteCharAt(playgroundBanglishRawBuffer.length - 1)
            val nextBefore = if (playgroundBanglishRawBuffer.isNotEmpty()) {
                val liveRomanized = BengaliTransliterator.transliterateWordWithContext(
                    bengaliWord = playgroundBanglishRawBuffer.toString(),
                    textBeforeWord = playgroundBanglishBaseText
                )
                playgroundBanglishBaseText + liveRomanized
            } else {
                val base = playgroundBanglishBaseText
                resetPlaygroundBanglishBuffer()
                base
            }
            setPlaygroundTextWithCursor(nextBefore, savedAfter)
            playgroundDeletionTracker.recordComposingBackspace(
                beforeCursorBefore = prevBefore,
                beforeCursorAfter = nextBefore,
                afterCursor = savedAfter
            )
            _playgroundPendingUndoText.value = playgroundDeletionTracker.pendingUndo?.textToRestore.orEmpty()
            lastSpaceTapMs = 0L
            return
        }
        resetPlaygroundBanglishBuffer()
        if (before.isNotEmpty()) {
            // Handle surrogate pairs (emojis) cleanly
            val lastCodePointIdx = before.offsetByCodePoints(before.length, -1)
            val deletedFragment = before.substring(lastCodePointIdx)
            val newBefore = before.substring(0, lastCodePointIdx)
            setPlaygroundTextWithCursor(newBefore, after)
            playgroundDeletionTracker.recordDeletion(
                beforeCursor = before,
                afterCursor = after,
                deletedFragment = deletedFragment,
                wasSelectionDelete = false
            )
            _playgroundPendingUndoText.value = playgroundDeletionTracker.pendingUndo?.textToRestore.orEmpty()
            if (newBefore.isEmpty() && after.isEmpty() &&
                settings.value.autoCapitalize &&
                _playgroundShift.value != ShiftState.CAPS_LOCK
            ) {
                _playgroundShift.value = ShiftState.ONCE
            }
        }
        lastSpaceTapMs = 0L
    }

    fun onPlaygroundDeleteWord() {
        dismissOneTimeClipsOnTyping()
        val (before, after) = currentPlaygroundSplit()
        if (isBanglishVipActive() && playgroundBanglishRawBuffer.isNotEmpty()) {
            val prevBefore = before
            val base = playgroundBanglishBaseText
            val savedAfter = playgroundBanglishAfterText
            setPlaygroundTextWithCursor(base, savedAfter)
            resetPlaygroundBanglishBuffer()
            playgroundDeletionTracker.recordComposingBackspace(
                beforeCursorBefore = prevBefore,
                beforeCursorAfter = base,
                afterCursor = savedAfter
            )
            _playgroundPendingUndoText.value = playgroundDeletionTracker.pendingUndo?.textToRestore.orEmpty()
            lastSpaceTapMs = 0L
            return
        }
        resetPlaygroundBanglishBuffer()
        if (before.isEmpty()) return
        var idx = before.length
        if (before[idx - 1] == '\n') {
            idx--
        } else {
            while (idx > 0 && before[idx - 1] != '\n' && before[idx - 1].isWhitespace()) {
                idx--
            }
            while (idx > 0 && !before[idx - 1].isWhitespace()) {
                idx--
            }
        }
        val deletedFragment = before.substring(idx)
        val newBefore = before.substring(0, idx)
        setPlaygroundTextWithCursor(newBefore, after)
        playgroundDeletionTracker.recordDeletion(
            beforeCursor = before,
            afterCursor = after,
            deletedFragment = deletedFragment,
            wasSelectionDelete = false
        )
        _playgroundPendingUndoText.value = playgroundDeletionTracker.pendingUndo?.textToRestore.orEmpty()
        if (newBefore.isEmpty() && after.isEmpty() &&
            settings.value.autoCapitalize &&
            _playgroundShift.value != ShiftState.CAPS_LOCK
        ) {
            _playgroundShift.value = ShiftState.ONCE
        }
        lastSpaceTapMs = 0L
    }

    fun undoPlaygroundDeletedLine() {
        val snapshot = playgroundDeletionTracker.consumePendingUndo() ?: return
        _playgroundPendingUndoText.value = ""
        resetPlaygroundBanglishBuffer()
        val (before, after) = currentPlaygroundSplit()
        setPlaygroundTextWithCursor(before + snapshot.textToRestore, after)
        lastSpaceTapMs = 0L
    }

    fun onPlaygroundSpace() {
        dismissOneTimeClipsOnTyping()
        playgroundDeletionTracker.onTextCommitted()
        _playgroundPendingUndoText.value = ""
        val now = System.currentTimeMillis()
        val (before, after) = currentPlaygroundSplit()
        val activeId = settings.value.activeLanguageId
        val isLatinBuiltIn = activeId == LanguageCatalog.ENGLISH_ID
        if (settings.value.doubleSpacePeriod &&
            (now - lastSpaceTapMs) in 40L..420L &&
            before.length >= 2 &&
            before.last() == ' ' &&
            !before[before.length - 2].isWhitespace()
        ) {
            val endPunct = if (activeId == LanguageCatalog.BANGLISH_ID) {
                "."
            } else {
                languagePackManager?.loadLayoutFromDisk(activeId)?.sentenceEndPunct ?: "."
            }
            setPlaygroundTextWithCursor(before.dropLast(1) + "$endPunct ", after)
            lastSpaceTapMs = 0L
            if (isLatinBuiltIn && settings.value.autoCapitalize && _playgroundShift.value == ShiftState.OFF) {
                _playgroundShift.value = ShiftState.ONCE
            }
            return
        }
        val converted = autoTransliteratePlaygroundTail(before)
        if (settings.value.smartSuggestionsEnabled &&
            settings.value.personalLearningEnabled &&
            converted.isNotBlank()
        ) {
            SmartWordPredictor.learnFromCompletedInput(getApplication(), converted, activeId)
        }
        setPlaygroundTextWithCursor("$converted ", after)
        lastSpaceTapMs = now
        if (isLatinBuiltIn &&
            settings.value.autoCapitalize &&
            _playgroundShift.value == ShiftState.OFF &&
            (converted.endsWith(".") || converted.endsWith("!") || converted.endsWith("?"))
        ) {
            _playgroundShift.value = ShiftState.ONCE
        }
    }

    fun onPlaygroundEnter() {
        dismissOneTimeClipsOnTyping()
        playgroundDeletionTracker.onTextCommitted()
        _playgroundPendingUndoText.value = ""
        val (before, after) = currentPlaygroundSplit()
        val converted = autoTransliteratePlaygroundTail(before)
        if (settings.value.smartSuggestionsEnabled &&
            settings.value.personalLearningEnabled &&
            converted.isNotBlank()
        ) {
            SmartWordPredictor.learnFromCompletedInput(getApplication(), converted, settings.value.activeLanguageId)
        }
        setPlaygroundTextWithCursor("$converted\n", after)
        lastSpaceTapMs = 0L
        if (settings.value.activeLanguageId == LanguageCatalog.ENGLISH_ID &&
            settings.value.autoCapitalize &&
            _playgroundShift.value == ShiftState.OFF
        ) {
            _playgroundShift.value = ShiftState.ONCE
        }
    }

    fun onPlaygroundShiftTap() {
        val now = System.currentTimeMillis()
        _playgroundShift.value = when (_playgroundShift.value) {
            ShiftState.OFF -> ShiftState.ONCE
            ShiftState.ONCE -> if (now - lastShiftTapMs < 380L) ShiftState.CAPS_LOCK else ShiftState.OFF
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
        lastShiftTapMs = now
    }

    fun clearPlaygroundText() {
        dismissOneTimeClipsOnTyping()
        resetPlaygroundBanglishBuffer()
        playgroundDeletionTracker.onFullClear()
        _playgroundPendingUndoText.value = ""
        _playgroundText.value = ""
        _playgroundCursorPos.value = 0
        if (settings.value.autoCapitalize && _playgroundShift.value != ShiftState.CAPS_LOCK) {
            _playgroundShift.value = ShiftState.ONCE
        }
    }

    fun refreshClipboard() {
        clipboardManager?.captureCurrentPrimaryClip()
    }

    fun copyPlaygroundToClipboard() {
        val text = _playgroundText.value.trim()
        if (text.isNotEmpty()) {
            clipboardManager?.copyAndSave(text)
        }
    }

    fun removeClipboardItem(snippet: String) {
        clipboardManager?.removeClip(snippet)
    }

    fun clearClipboard() {
        clipboardManager?.clearAll()
    }

    fun markClipboardPasted(text: String) {
        clipboardManager?.markClipboardPasted(text)
    }

    fun dismissFreshTextClip() {
        clipboardManager?.dismissFreshTextClip()
        FinalProductionKeyboardSuite.dismissClipboardSuggestion(getApplication())
        FullAndFinalKeyboardEngine.onTypingStartedDismissPopups(getApplication())
        com.example.data.FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(getApplication())
    }

    fun dismissScreenshotClip() {
        clipboardManager?.dismissScreenshotClip()
        FinalProductionKeyboardSuite.dismissScreenshotSuggestion(getApplication())
        FullAndFinalKeyboardEngine.onTypingStartedDismissPopups(getApplication())
        com.example.data.FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(getApplication())
    }

    private fun dismissOneTimeClipsOnTyping() {
        if (hasFreshTextClip.value) {
            clipboardManager?.dismissFreshTextClip()
        }
        if (latestScreenshotClip.value != null) {
            clipboardManager?.dismissScreenshotClip()
        }
        FinalProductionKeyboardSuite.onUserStartedTyping(getApplication())
        FullAndFinalKeyboardEngine.onTypingStartedDismissPopups(getApplication())
        com.example.data.FullAndFinalVoiceAndKeyboardEngine.onTypingDismissPopups(getApplication())
    }

    // Dynamic Language Pack & Switching Actions
    fun setLanguage(language: KeyboardLanguage) {
        val id = if (language == KeyboardLanguage.BENGALI) "bn" else LanguageCatalog.ENGLISH_ID
        selectLanguageById(id)
    }

    fun selectLanguageById(langId: String): Boolean {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        val isBanglishAllowed = isBanglishUnlockedNow(latest)
        if (langId == LanguageCatalog.BANGLISH_ID && !isBanglishAllowed) {
            enforceBanglishVipLockIfExpired(latest)
            return false
        }
        val langMgr = languagePackManager
        if (!LanguageCatalog.isBuiltInId(langId) && langMgr?.isDownloaded(langId) != true) {
            downloadAndEnableLanguage(langId, activateImmediately = true)
            return true
        }
        _playgroundShift.value = if (langId != LanguageCatalog.ENGLISH_ID) {
            ShiftState.OFF
        } else if (settings.value.autoCapitalize && _playgroundText.value.isEmpty()) {
            ShiftState.ONCE
        } else {
            ShiftState.OFF
        }
        viewModelScope.launch { repository?.updateActiveLanguage(langId) }
        return true
    }

    fun toggleLanguage(onVipLocked: () -> Unit = {}) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        val isBanglishAllowed = isBanglishUnlockedNow(latest)
        viewModelScope.launch {
            val repo = repository ?: return@launch
            val downloaded = languagePackManager?.getDownloadedLanguageIds().orEmpty()
            // Globe cycles only downloaded/enabled unlocked languages without opening VIP dialog
            val chosen = repo.cycleActiveLanguage(downloaded, includeVipLanguages = isBanglishAllowed)
            _playgroundShift.value = if (chosen == LanguageCatalog.ENGLISH_ID &&
                settings.value.autoCapitalize &&
                _playgroundText.value.isEmpty()
            ) {
                ShiftState.ONCE
            } else {
                ShiftState.OFF
            }
        }
    }

    fun downloadAndEnableLanguage(langId: String, activateImmediately: Boolean = true) {
        if (LanguageCatalog.isBuiltInId(langId)) return
        if (langId in _downloadingIds.value) return
        val langMgr = languagePackManager ?: return
        viewModelScope.launch {
            _downloadingIds.update { it + langId }
            val result = langMgr.downloadLanguagePack(langId)
            _downloadingIds.update { it - langId }
            if (result.isSuccess) {
                repository?.setLanguageEnabled(langId, true)
                val latest = trialLicenseManager?.refreshState() ?: licenseState.value
                val isBanglishAllowed = isBanglishUnlockedNow(latest)
                val canActivateNow = activateImmediately &&
                    (langId != LanguageCatalog.BANGLISH_ID || isBanglishAllowed)
                if (canActivateNow) {
                    repository?.updateActiveLanguage(langId)
                }
            }
        }
    }

    fun setLanguageEnabled(langId: String, enabled: Boolean) {
        if (LanguageCatalog.isBuiltInId(langId)) return
        viewModelScope.launch {
            if (enabled && languagePackManager?.isDownloaded(langId) != true) {
                downloadAndEnableLanguage(langId, activateImmediately = false)
            } else {
                repository?.setLanguageEnabled(langId, enabled)
            }
        }
    }

    fun deleteLanguagePack(langId: String) {
        if (LanguageCatalog.isBuiltInId(langId)) return
        viewModelScope.launch {
            languagePackManager?.deleteLanguagePack(langId)
            repository?.setLanguageEnabled(langId, false)
        }
    }

    fun refreshDownloadedLanguages() {
        languagePackManager?.refreshDownloadedPacks()
    }

    fun setEffect(effect: RgbEffect) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isRgbEffectAllowed(effect, latest)) return
        viewModelScope.launch {
            repository?.updateEffect(effect)
            if (effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
                customBackgroundManager?.clearCustomPhoto()
            }
        }
    }

    fun setTouchEffect(touchEffect: TouchTypingEffect) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isTouchEffectAllowed(touchEffect, latest)) return
        viewModelScope.launch {
            repository?.updateTouchEffect(touchEffect)
            if (touchEffect != TouchTypingEffect.NONE) {
                if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                }
                customBackgroundManager?.selectPreset(
                    BannerPresetCatalog.defaultBannerForTouchEffect(touchEffect)
                )
            }
        }
    }

    fun setPalette(palette: RgbPalette) {
        viewModelScope.launch { repository?.updatePalette(palette) }
    }

    fun cycleEffect() {
        viewModelScope.launch { repository?.cycleEffect() }
    }

    fun cyclePalette() {
        viewModelScope.launch { repository?.cyclePalette() }
    }

    fun setKeycapStyle(style: KeycapStyle) {
        viewModelScope.launch { repository?.updateKeycapStyle(style) }
    }

    fun setSwitchSound(profile: SwitchSoundProfile) {
        if (!isSoundAllowed(profile)) return
        viewModelScope.launch { repository?.updateSwitchSound(profile) }
        auditionSwitch(profile, settings.value.soundVolumePercent)
    }

    fun setSoundVolumePercent(volumePercent: Float) {
        viewModelScope.launch { repository?.updateSoundVolumePercent(volumePercent) }
    }

    fun setMuteSoundOnDelete(mute: Boolean) {
        viewModelScope.launch { repository?.updateMuteSoundOnDelete(mute) }
    }

    fun setAnimationSpeed(speed: Float) {
        viewModelScope.launch { repository?.updateAnimationSpeed(speed) }
    }

    fun setGlowIntensity(intensity: Float) {
        viewModelScope.launch { repository?.updateGlowIntensity(intensity) }
    }

    fun setCornerRadius(radiusDp: Float) {
        viewModelScope.launch { repository?.updateCornerRadius(radiusDp) }
    }

    fun setShowKeyBorders(show: Boolean) {
        viewModelScope.launch { repository?.updateShowKeyBorders(show) }
    }

    fun setIlluminatedLegends(enabled: Boolean) {
        viewModelScope.launch { repository?.updateIlluminatedLegends(enabled) }
    }

    fun setChassisAura(enabled: Boolean) {
        viewModelScope.launch { repository?.updateChassisAura(enabled) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { repository?.updateHapticEnabled(enabled) }
    }

    fun setHapticStrength(strength: Float) {
        viewModelScope.launch { repository?.updateHapticStrength(strength) }
    }

    fun setHeightPreset(preset: KeyboardHeightPreset) {
        viewModelScope.launch { repository?.updateHeightPreset(preset) }
    }

    fun setShowNumberRow(show: Boolean) {
        viewModelScope.launch { repository?.updateShowNumberRow(show) }
    }

    fun setShowToolbar(show: Boolean) {
        viewModelScope.launch { repository?.updateShowToolbar(show) }
    }

    fun setAutoCapitalize(enabled: Boolean) {
        viewModelScope.launch { repository?.updateAutoCapitalize(enabled) }
    }

    fun setDoubleSpacePeriod(enabled: Boolean) {
        viewModelScope.launch { repository?.updateDoubleSpacePeriod(enabled) }
    }

    fun setSmartSuggestionsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository?.updateSmartSuggestionsEnabled(enabled) }
    }

    fun setPersonalLearningEnabled(enabled: Boolean) {
        SmartWordPredictor.setPersonalLearningEnabled(enabled)
        viewModelScope.launch { repository?.updatePersonalLearningEnabled(enabled) }
    }

    fun clearLearnedWords() {
        viewModelScope.launch(Dispatchers.IO) {
            SmartWordPredictor.clearLearnedWords(getApplication())
        }
    }

    fun setEmojiSkinTone(tone: EmojiSkinTone) {
        viewModelScope.launch { repository?.updateEmojiSkinTone(tone) }
    }

    fun setShowEmojiRecents(show: Boolean) {
        viewModelScope.launch { repository?.updateShowEmojiRecents(show) }
    }

    fun setShowEmojiFrequent(show: Boolean) {
        viewModelScope.launch { repository?.updateShowEmojiFrequent(show) }
    }

    fun setVoiceAutoPunctuation(enabled: Boolean) {
        viewModelScope.launch { repository?.updateVoiceAutoPunctuation(enabled) }
    }

    fun setVoiceContinuousLockEnabled(enabled: Boolean) {
        viewModelScope.launch { repository?.updateVoiceContinuousLockEnabled(enabled) }
    }

    fun recordEmojiUsage(emoji: String) {
        emojiUsageManager?.recordUsage(emoji)
    }

    fun clearEmojiUsageHistory() {
        emojiUsageManager?.clearHistory()
    }

    fun selectBannerPreset(presetId: String) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(presetId, isPermanentlyFree = false, state = latest)) return
        customBackgroundManager?.selectPreset(presetId)
        viewModelScope.launch {
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    /**
     * On-demand download & apply for any of the Combos or remote Cloud Themes (`filesDir/themes/`).
     * Mutual Exclusion Rule: Themes turn OFF active Touch Response and clear prior standalone photos.
     */
    fun downloadComboTheme(combo: ComboThemePreset, applyAfterDownload: Boolean = true) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(combo.id, isPermanentlyFree = combo.isCloudFree, state = latest)) return
        val bgMgr = customBackgroundManager ?: return
        if (applyAfterDownload) {
            if (!combo.bannerPresetId.isNullOrBlank() && combo.remoteImageUrl.isNullOrBlank()) {
                bgMgr.selectPreset(combo.bannerPresetId)
            } else if (!bgMgr.isComboDownloaded(combo.id)) {
                bgMgr.clearCustomPhoto()
            }
            viewModelScope.launch {
                repository?.updateEffect(combo.effect)
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
                repository?.updatePalette(combo.palette)
            }
        }
        if (combo.id in _downloadingThemeIds.value) return
        viewModelScope.launch {
            _downloadingThemeIds.update { it + combo.id }
            val result = bgMgr.downloadComboTheme(combo)
            _downloadingThemeIds.update { it - combo.id }
            if (result.isSuccess && applyAfterDownload) {
                bgMgr.selectDownloadedCombo(combo.id)
                repository?.updateEffect(combo.effect)
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
                repository?.updatePalette(combo.palette)
            }
        }
    }

    /** 1-Tap Combo apply: activates live immediately and caches `filesDir/themes/` artwork cleanly. */
    fun applyComboTheme(combo: ComboThemePreset) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(combo.id, isPermanentlyFree = combo.isCloudFree, state = latest)) return
        if (customBackgroundManager?.selectDownloadedCombo(combo.id) == true) {
            viewModelScope.launch {
                repository?.updateEffect(combo.effect)
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
                repository?.updatePalette(combo.palette)
            }
        } else {
            downloadComboTheme(combo, applyAfterDownload = true)
        }
    }

    /** Applies any of the 51 built-in Studio & Glass themes cleanly across both preview and system IME. */
    fun applyKeyboardTheme(theme: KeyboardThemeItem) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        val key = MonetizationKeys.studioThemeKey(theme.id)
        if (!isThemeOrBannerAllowed(key, isPermanentlyFree = false, state = latest)) return
        if (customBackgroundManager?.selectKeyboardTheme(theme.id) == true) {
            viewModelScope.launch {
                if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                }
                if (settings.value.touchEffect != TouchTypingEffect.NONE) {
                    repository?.updateTouchEffect(TouchTypingEffect.NONE)
                }
            }
        }
    }

    /**
     * RGB Animation selector:
     * - Classic Black (`NORMAL_DEFAULT`) clears any background photo for clean Classic Black.
     * - Selecting any active RGB Design resets Touch Response and clears any active Banner/Photo.
     */
    fun applyAnimationOnly(effect: RgbEffect) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isRgbEffectAllowed(effect, latest)) return
        customBackgroundManager?.clearCustomPhoto()
        viewModelScope.launch {
            repository?.updateEffect(effect)
            if (effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
            }
        }
    }

    /** Applies a remote Cloud Animation synced from admin config and resets conflicting Touch/Banner layers. */
    fun applyCloudAnimation(anim: CloudAnimationConfig) {
        val state = trialLicenseManager?.refreshState() ?: licenseState.value
        val mappedEffect = RgbEffect.fromSavedName(anim.baseEffectId)
        val unlocked = state.isThemeItemUnlocked(anim.id, isPermanentlyFree = anim.isFree) ||
            isEffectiveVip.value ||
            monetizationEngine?.isSectionItemUnlocked(anim.id, SectionCategory.RGB_EFFECT, isVip = isEffectiveVip.value) == true ||
            (mappedEffect != RgbEffect.NORMAL_DEFAULT && isRgbEffectAllowed(mappedEffect, state))
        if (!unlocked) return
        val mappedPalette = RgbPalette.entries.find { it.name.equals(anim.paletteName, ignoreCase = true) }
            ?: settings.value.palette
        viewModelScope.launch {
            repository?.updateEffect(mappedEffect)
            repository?.updatePalette(mappedPalette)
            if (mappedEffect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateTouchEffect(TouchTypingEffect.NONE)
                customBackgroundManager?.clearCustomPhoto()
            }
        }
    }

    /** Static HD Photo Banner — applies static banner cleanly without unwanted overlapping touch effects. */
    fun applyStaticBannerOnly(presetId: String) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(presetId, isPermanentlyFree = false, state = latest)) return
        customBackgroundManager?.selectPreset(presetId)
        viewModelScope.launch {
            repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            repository?.updateTouchEffect(TouchTypingEffect.NONE)
        }
    }

    /** Switches Typing Effect backdrop to pure Default Black cleanly while ensuring an active Touch Response is ready. */
    fun applyTypingEffectDefaultBlack() {
        val state = trialLicenseManager?.refreshState() ?: licenseState.value
        customBackgroundManager?.clearCustomPhoto()
        viewModelScope.launch {
            repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            if (settings.value.touchEffect == TouchTypingEffect.NONE &&
                isTouchEffectAllowed(TouchTypingEffect.TOUCH_SHOCKWAVE_RING, state)
            ) {
                repository?.updateTouchEffect(TouchTypingEffect.TOUCH_SHOCKWAVE_RING)
            }
        }
    }

    // --- Side-by-Side Independent Layer Controls (Left Photos / Right Animations) ---

    /** Sets Default Black backdrop ONLY, preserving any active Touch Response or Ambient Animation. */
    fun applyDefaultBlackBackdropPreservingTouch() {
        customBackgroundManager?.clearCustomPhoto()
        viewModelScope.launch {
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    /** Sets HD Banner Photo backdrop ONLY, preserving the user's active Touch Response. */
    fun applyBannerPhotoPreservingTouch(presetId: String) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(presetId, isPermanentlyFree = false, state = latest)) return
        customBackgroundManager?.selectPreset(presetId)
        viewModelScope.launch {
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    /** Downloads & applies a Theme Pack artwork as background photo ONLY, preserving active Touch Response. */
    fun applyComboPhotoPreservingTouch(combo: ComboThemePreset) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(combo.id, isPermanentlyFree = combo.isCloudFree, state = latest)) return
        val bgMgr = customBackgroundManager ?: return
        if (bgMgr.selectDownloadedCombo(combo.id)) {
            viewModelScope.launch {
                repository?.updatePalette(combo.palette)
                if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                }
            }
            return
        }
        if (combo.id in _downloadingThemeIds.value) return
        viewModelScope.launch {
            _downloadingThemeIds.update { it + combo.id }
            val result = bgMgr.downloadComboTheme(combo)
            _downloadingThemeIds.update { it - combo.id }
            if (result.isSuccess) {
                bgMgr.selectDownloadedCombo(combo.id)
                repository?.updatePalette(combo.palette)
                if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                }
            }
        }
    }

    /** Turns OFF active Touch Response & Ambient RGB animations while preserving the active background photo. */
    fun clearAnimationsPreservingBackdrop() {
        viewModelScope.launch {
            repository?.updateTouchEffect(TouchTypingEffect.NONE)
            repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
        }
    }

    /** Turns OFF touch response effects when entering Theme or RGB mode while preserving the active theme/RGB/photo. */
    fun disableTouchEffectPreservingTheme() {
        if (settings.value.touchEffect == TouchTypingEffect.NONE) return
        viewModelScope.launch {
            repository?.updateTouchEffect(TouchTypingEffect.NONE)
        }
    }

    /** Atomic 1-tap Apply from the Full Keyboard Theme Customizer Sheet (supports Key Borders toggle). */
    fun applyThemeCustomizerSelection(
        bannerPresetId: String?,
        combo: ComboThemePreset?,
        effect: RgbEffect,
        touchEffect: TouchTypingEffect,
        palette: RgbPalette,
        showKeyBorders: Boolean,
        clearPhotoToBlack: Boolean
    ) {
        val state = trialLicenseManager?.refreshState() ?: licenseState.value
        val comboUnlocked = combo == null || isThemeOrBannerAllowed(combo.id, isPermanentlyFree = combo.isCloudFree, state = state)
        val bannerUnlocked = bannerPresetId.isNullOrBlank() || isThemeOrBannerAllowed(bannerPresetId, isPermanentlyFree = false, state = state)
        val effectUnlocked = isRgbEffectAllowed(effect, state)
        val touchUnlocked = isTouchEffectAllowed(touchEffect, state)
        if (!comboUnlocked || !bannerUnlocked || !effectUnlocked || !touchUnlocked) return

        viewModelScope.launch {
            repository?.updateShowKeyBorders(showKeyBorders)
            repository?.updatePalette(palette)
            when {
                combo != null -> {
                    repository?.updateTouchEffect(TouchTypingEffect.NONE)
                    if (customBackgroundManager?.selectDownloadedCombo(combo.id) == true) {
                        repository?.updateEffect(combo.effect)
                    } else {
                        downloadComboTheme(combo, applyAfterDownload = true)
                    }
                }
                !bannerPresetId.isNullOrBlank() -> {
                    customBackgroundManager?.selectPreset(bannerPresetId)
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                    repository?.updateTouchEffect(touchEffect)
                }
                effect != RgbEffect.NORMAL_DEFAULT -> {
                    customBackgroundManager?.clearCustomPhoto()
                    repository?.updateTouchEffect(TouchTypingEffect.NONE)
                    repository?.updateEffect(effect)
                }
                clearPhotoToBlack -> {
                    customBackgroundManager?.clearCustomPhoto()
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                    repository?.updateTouchEffect(touchEffect)
                }
                else -> {
                    repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
                    repository?.updateTouchEffect(touchEffect)
                }
            }
        }
    }

    fun saveCustomPhoto(uri: Uri) {
        viewModelScope.launch {
            customBackgroundManager?.savePhotoFromUri(uri)
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    fun saveCroppedPhotoBitmap(bitmap: android.graphics.Bitmap, dimAlpha: Float, showKeyBorders: Boolean) {
        viewModelScope.launch {
            customBackgroundManager?.saveCroppedPhotoBitmap(bitmap, dimAlpha)
            repository?.updateShowKeyBorders(showKeyBorders)
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    fun applyBannerWithDim(presetId: String, dimAlpha: Float, showKeyBorders: Boolean) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!isThemeOrBannerAllowed(presetId, isPermanentlyFree = false, state = latest)) return
        customBackgroundManager?.selectPresetWithDim(presetId, dimAlpha)
        viewModelScope.launch {
            repository?.updateShowKeyBorders(showKeyBorders)
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    fun applyRemoteBannerWithDim(imageSource: String, dimAlpha: Float, showKeyBorders: Boolean) {
        val latest = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!latest.isRgbThemesUnlocked && !isEffectiveVip.value) return
        viewModelScope.launch {
            customBackgroundManager?.saveRemoteBannerImage(imageSource, dimAlpha)
            repository?.updateShowKeyBorders(showKeyBorders)
            if (settings.value.effect != RgbEffect.NORMAL_DEFAULT) {
                repository?.updateEffect(RgbEffect.NORMAL_DEFAULT)
            }
        }
    }

    fun setCustomPhotoDim(dimAlpha: Float) {
        customBackgroundManager?.setDimAlpha(dimAlpha)
    }

    fun clearCustomPhoto() {
        customBackgroundManager?.clearCustomPhoto()
    }

    fun selectKeyboardFont(fontOption: KeyboardFontOption) {
        val state = trialLicenseManager?.refreshState() ?: licenseState.value
        if (!state.isStylishFontsUnlocked) return
        viewModelScope.launch {
            runCatching {
                when (fontOption.languageMode) {
                    FontLanguageMode.BENGALI -> repository?.updateBengaliFontId(fontOption.id)
                    FontLanguageMode.ENGLISH -> repository?.updateEnglishFontId(fontOption.id)
                }
            }
        }
    }

    fun resetDefaults() {
        emojiUsageManager?.clearHistory()
        viewModelScope.launch { repository?.resetDefaults() }
    }

    override fun onCleared() {
        super.onCleared()
        finalVipBannerJob?.cancel()
        featureUnlocksJob?.cancel()
        debouncedCloudPrefSyncJob?.cancel()
        cloudFirestoreRepository?.detachAllListeners()
        feedbackEngine?.release()
    }

    companion object {
        private const val PREFS_ONBOARDING = "ai_keyboard_onboarding_prefs"
        private const val KEY_HAS_COMPLETED_FEATURE_TOUR = "has_completed_feature_tour"
        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val PREFS_UI_LANGUAGE = "ai_keyboard_ui_lang_prefs"
        private const val KEY_APP_UI_LANGUAGE = "app_ui_language"
    }
}
