package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ImeStatus
import com.example.permissions.MicrophonePermissionManager
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.midnightNavyIndigoWallpaper

/**
 * Full Zara Keyboard Onboarding & Feature Guide experience:
 *  1. Intro Welcome Screen (animated dark-navy neon logo + Get Started & Skip)
 *  2. Keyboard Setup Guide (Illustrated Step 1 Enable, Step 2 Select + Voice Mic/Notifications)
 *  3. Feature Guide (8 separate neon cards covering genuine app features)
 *  4. Guide Completion Screen ("You're ready to use Zara Keyboard!" + Start Using / Interactive Tour)
 */
@Composable
fun StartupSetupStepper(
    imeStatus: ImeStatus,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onCompleteSetup: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: ZaraGuidePage = ZaraGuidePage.INTRO,
    isReplayMode: Boolean = false,
    onStartInteractiveTour: (() -> Unit)? = null,
    onOpenFeatureArea: ((ZaraFeatureAreaId) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    var currentPage by rememberSaveable(initialPage) { mutableStateOf(initialPage) }

    fun checkNotifGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    var micPermState by remember {
        mutableStateOf(
            MicrophonePermissionManager.evaluateState(
                context,
                context as? android.app.Activity
            )
        )
    }
    var notifGranted by remember { mutableStateOf(checkNotifGranted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micPermState = MicrophonePermissionManager.evaluateState(
                    context,
                    context as? android.app.Activity
                )
                notifGranted = checkNotifGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.containsKey(Manifest.permission.RECORD_AUDIO)) {
            (context as? android.app.Activity)?.let { act ->
                MicrophonePermissionManager.onPermissionResult(
                    act,
                    results[Manifest.permission.RECORD_AUDIO] == true
                )
            }
        }
        micPermState = MicrophonePermissionManager.evaluateState(
            context,
            context as? android.app.Activity
        )
        notifGranted = checkNotifGranted()
    }

    LaunchedEffect(currentPage) {
        scrollState.scrollTo(0)
    }

    // Sub-screen Back navigation: step backward cleanly or dismiss when in replay mode
    BackHandler(enabled = currentPage != ZaraGuidePage.INTRO || isReplayMode) {
        when (currentPage) {
            ZaraGuidePage.INTRO -> if (isReplayMode) onCompleteSetup()
            ZaraGuidePage.SETUP -> currentPage = ZaraGuidePage.INTRO
            ZaraGuidePage.FEATURES -> currentPage = ZaraGuidePage.SETUP
            ZaraGuidePage.COMPLETE -> currentPage = ZaraGuidePage.FEATURES
        }
    }

    val micGranted = micPermState == MicrophonePermissionManager.MicPermissionState.GRANTED
    val isMicPermDenied = micPermState == MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED

    val handleRequestPermissions = {
        val liveMicState = MicrophonePermissionManager.evaluateState(
            context,
            context as? android.app.Activity
        )
        if (liveMicState == MicrophonePermissionManager.MicPermissionState.PERMANENTLY_DENIED) {
            MicrophonePermissionManager.openAppSettings(context)
        } else {
            val permsToRequest = buildList {
                if (liveMicState != MicrophonePermissionManager.MicPermissionState.GRANTED) {
                    add(Manifest.permission.RECORD_AUDIO)
                }
                if (!checkNotifGranted() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            if (permsToRequest.isNotEmpty()) {
                if (Manifest.permission.RECORD_AUDIO in permsToRequest) {
                    MicrophonePermissionManager.onPromptStarted(context)
                }
                multiPermissionLauncher.launch(permsToRequest)
            } else {
                micPermState = liveMicState
                notifGranted = true
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .midnightNavyIndigoWallpaper()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("startup_setup_stepper"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top step bar + compact close/skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZaraGuidePage.entries.forEach { page ->
                    val isActive = currentPage == page
                    val isDone = page.stepIndex < currentPage.stepIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isActive) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            NeonCyan.copy(alpha = 0.22f),
                                            NeonViolet.copy(alpha = 0.22f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(GlassCardInner, GlassCardInner)
                                    )
                                }
                            )
                            .border(
                                width = if (isActive) 1.3.dp else 1.dp,
                                color = when {
                                    isActive -> NeonCyan
                                    isDone -> NeonMagenta.copy(alpha = 0.55f)
                                    else -> GlassBorder
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { currentPage = page }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("guide_step_tab_${page.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${page.stepIndex + 1}/4",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) NeonCyan else TextSecondary
                            )
                            Text(
                                text = page.badgeTitleEn,
                                fontSize = 10.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isActive) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = currentPage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "zara_guide_page_transition"
            ) { page ->
                when (page) {
                    ZaraGuidePage.INTRO -> ZaraIntroWelcomePage(
                        onGetStarted = { currentPage = ZaraGuidePage.SETUP },
                        onSkip = onCompleteSetup
                    )

                    ZaraGuidePage.SETUP -> ZaraKeyboardSetupPage(
                        imeStatus = imeStatus,
                        micGranted = micGranted,
                        notifGranted = notifGranted,
                        isMicPermDenied = isMicPermDenied,
                        onRequestPermissions = handleRequestPermissions,
                        onOpenImeSettings = onOpenImeSettings,
                        onShowImePicker = onShowImePicker,
                        onBack = { currentPage = ZaraGuidePage.INTRO },
                        onNextFeatureGuide = { currentPage = ZaraGuidePage.FEATURES }
                    )

                    ZaraGuidePage.FEATURES -> ZaraFeatureGuidePage(
                        onOpenFeatureArea = onOpenFeatureArea,
                        onBack = { currentPage = ZaraGuidePage.SETUP },
                        onNextComplete = { currentPage = ZaraGuidePage.COMPLETE }
                    )

                    ZaraGuidePage.COMPLETE -> ZaraGuideCompletionPage(
                        imeStatus = imeStatus,
                        micGranted = micGranted,
                        onStartUsingKeyboard = onCompleteSetup,
                        onStartInteractiveTour = {
                            onStartInteractiveTour?.invoke() ?: onCompleteSetup()
                        },
                        onBack = { currentPage = ZaraGuidePage.FEATURES }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
