package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.ImeStatus
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonActionPillButton
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGlassCardContainer
import com.example.ui.theme.NeonSetupPermissionRowCard
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.midnightNavyIndigoWallpaper
import com.example.ui.theme.rememberNeonBorderBrush

/**
 * Clean One-Time Startup Setup Stepper shown once on first launch (`setupCompleted == false`):
 *  - Step 1: Requests RECORD_AUDIO and POST_NOTIFICATIONS (API 33+) together in one tap.
 *  - Step 2: Guides enabling "AI Keyboard" in Android Language & Input settings.
 *  - Step 3: Guides selecting "AI Keyboard" as the active input method.
 * Once finished (or skipped), persists `setupCompleted = true` and never appears again.
 */
@Composable
fun StartupSetupStepper(
    imeStatus: ImeStatus,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onCompleteSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    fun checkPermissionsGranted(): Boolean {
        return requiredPermissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    val permPrefs = remember(context) {
        context.getSharedPreferences("rakib_permissions_prefs", android.content.Context.MODE_PRIVATE)
    }
    var permissionsGranted by remember { mutableStateOf(checkPermissionsGranted()) }
    var permissionsRequestedOnce by remember {
        mutableStateOf(permPrefs.getBoolean("mic_permission_prompted_once", false))
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionsRequestedOnce = true
        permPrefs.edit()
            .putBoolean("mic_permission_prompted_once", true)
            .putBoolean("mic_activity_prompted_once", true)
            .apply()
        if (results.containsKey(Manifest.permission.RECORD_AUDIO)) {
            (context as? android.app.Activity)?.let { act ->
                com.example.permissions.KeyboardPermissionHelper.recordAudioPermissionResult(
                    act,
                    results[Manifest.permission.RECORD_AUDIO] == true
                )
            }
        }
        permissionsGranted = results.values.all { it } || checkPermissionsGranted()
    }

    val micGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    val step1Done = permissionsGranted || micGranted

    Box(
        modifier = modifier
            .fillMaxSize()
            .midnightNavyIndigoWallpaper()
            .statusBarsPadding()
            .testTag("startup_setup_stepper"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Futuristic Neon Permission Header Card
            NeonGlassCardContainer(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderWidth = 1.6.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ForcedNewAppIcon(
                        logoResId = R.drawable.app_logo_ai_keyboard,
                        size = 64.dp,
                        modifier = Modifier.border(1.5.dp, rememberNeonBorderBrush(), RoundedCornerShape(12.dp))
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(RakibNeonThemeTokens.GlassChipBg)
                            .border(1.dp, RoyalGold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "⚡ ONE-TIME QUICK SETUP",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalGold
                        )
                    }

                    Text(
                        text = "AI Keyboard — Rakib official",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OrbitronFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            brush = FlagshipHeroTitleBrush
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "একবার সেটআপ করলেই ভয়েস টাইপিং ও RGB কীবোর্ড সবসময় স্মুথভাবে চলবে।",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniPermissionStatusCircle(
                            icon = Icons.Filled.Mic,
                            label = "Voice Mic",
                            done = step1Done
                        )
                        MiniPermissionStatusCircle(
                            icon = Icons.Filled.NotificationsActive,
                            label = "Alerts",
                            done = step1Done
                        )
                        MiniPermissionStatusCircle(
                            icon = Icons.Filled.Keyboard,
                            label = "Keyboard",
                            done = imeStatus.isEnabled && imeStatus.isSelected
                        )
                    }
                }
            }

            // STEP 1: One-Tap Permissions (Mic + Notifications)
            NeonSetupPermissionRowCard(
                title = "Microphone Permission",
                subtitle = "ভয়েস টাইপিং (Mic) ও দরকারি নোটিফিকেশন চালু করতে একবার Allow করুন।",
                icon = if (step1Done) Icons.Filled.CheckCircle else Icons.Filled.Mic,
                actionLabel = if (step1Done) "Granted ✓" else "Allow",
                isCompleted = step1Done,
                actionEnabled = !step1Done,
                actionTestTag = "stepper_btn_permissions",
                onActionClick = {
                    val alreadyPromptedMic = permPrefs.getBoolean("mic_permission_prompted_once", false)
                    val permissionsToRequest = if (alreadyPromptedMic) {
                        requiredPermissions.filterNot { it == Manifest.permission.RECORD_AUDIO }.toTypedArray()
                    } else {
                        requiredPermissions
                    }
                    if (!alreadyPromptedMic) {
                        permissionsRequestedOnce = true
                        permPrefs.edit()
                            .putBoolean("mic_permission_prompted_once", true)
                            .putBoolean("mic_activity_prompted_once", true)
                            .apply()
                    }
                    if (permissionsToRequest.isNotEmpty()) {
                        multiPermissionLauncher.launch(permissionsToRequest)
                    }
                }
            )

            // STEP 2: Enable AI Keyboard in Android Settings
            NeonSetupPermissionRowCard(
                title = "Enable AI Keyboard",
                subtitle = "ফোনের Keyboard Settings-এ গিয়ে \"AI Keyboard\" সুইচটি ON করে ফিরে আসুন।",
                icon = if (imeStatus.isEnabled) Icons.Filled.CheckCircle else Icons.Filled.Keyboard,
                actionLabel = if (imeStatus.isEnabled) "Enabled ✓" else "Enable",
                isCompleted = imeStatus.isEnabled,
                actionEnabled = !imeStatus.isEnabled,
                actionTestTag = "stepper_btn_enable_ime",
                onActionClick = onOpenImeSettings
            )

            // STEP 3: Select AI Keyboard as Default Input Method
            NeonSetupPermissionRowCard(
                title = "Select AI Keyboard",
                subtitle = "আপনার ডিফল্ট কীবোর্ড হিসেবে \"AI Keyboard\" বেছে নিন।",
                icon = if (imeStatus.isSelected) Icons.Filled.CheckCircle else Icons.Filled.TouchApp,
                actionLabel = if (imeStatus.isSelected) "Active ✓" else "Select",
                isCompleted = imeStatus.isSelected,
                actionEnabled = !imeStatus.isSelected,
                actionTestTag = "stepper_btn_select_ime",
                onActionClick = onShowImePicker
            )

            // Primary Continue / Finish CTA
            val allReady = step1Done && imeStatus.isEnabled && imeStatus.isSelected
            NeonActionPillButton(
                text = if (allReady) "🚀 সব প্রস্তুত! স্টুডিও শুরু করুন" else "সেটআপ সম্পন্ন / অ্যাপে প্রবেশ করুন",
                isVipGold = allReady,
                showArrow = true,
                onClick = onCompleteSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("stepper_btn_finish")
            )

            if (!allReady) {
                RoyalIndigoActionButton(
                    onClick = onCompleteSetup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("stepper_btn_skip")
                ) {
                    Text(
                        text = if (permissionsRequestedOnce) "পরে সেট করব (Skip)" else "এখন বাদ দিন (Skip)",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ActionTextSoftWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MiniPermissionStatusCircle(
    icon: ImageVector,
    label: String,
    done: Boolean
) {
    val accent = if (done) NeonEmerald else NeonCyan
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(RakibNeonThemeTokens.GlassChipBg)
                .border(1.3.dp, accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (done) NeonEmerald else TextPrimary
        )
    }
}

