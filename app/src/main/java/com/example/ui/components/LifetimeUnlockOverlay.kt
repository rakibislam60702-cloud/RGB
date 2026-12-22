package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.SpecialEntitlementUiState
import com.example.data.SpecialKeyActivationResult
import com.example.data.SpecialKeyManager
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun SpecialKeyAccessScreen(
    specialState: SpecialEntitlementUiState,
    onActivateSpecialKey: (String, (SpecialKeyActivationResult) -> Unit) -> Unit,
    onOpenAdminKeyMaker: () -> Unit,
    onDismiss: () -> Unit,
    onRefreshAttemptStatus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    var keyInput by rememberSaveable { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackTitle by remember { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsSuccess by remember { mutableStateOf(false) }
    var copiedDeviceId by remember { mutableStateOf(false) }
    var lockoutRemainingMs by remember(specialState.lockedUntilServerMs, specialState.isLockedOut) {
        val estServerNow = System.currentTimeMillis() + specialState.serverClockOffsetMs
        mutableLongStateOf(
            if (specialState.isLockedOut && specialState.lockedUntilServerMs > 0L) {
                (specialState.lockedUntilServerMs - estServerNow).coerceAtLeast(0L)
            } else {
                0L
            }
        )
    }

    LaunchedEffect(Unit) {
        onRefreshAttemptStatus()
    }

    LaunchedEffect(specialState.isLockedOut, specialState.lockedUntilServerMs, specialState.serverClockOffsetMs) {
        if (!specialState.isLockedOut || specialState.lockedUntilServerMs <= 0L) {
            lockoutRemainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val estServerNow = System.currentTimeMillis() + specialState.serverClockOffsetMs
            val remaining = (specialState.lockedUntilServerMs - estServerNow).coerceAtLeast(0L)
            lockoutRemainingMs = remaining
            if (remaining <= 0L) {
                onRefreshAttemptStatus()
                break
            }
            delay(1_000L)
        }
    }

    val isCurrentlyLocked = specialState.isLockedOut && lockoutRemainingMs > 0L

    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF040710), Color(0xFF07132A), Color(0xFF020408))
    )
    val cardBorderBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8), Color(0xFF0EA5E9))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .clickable(enabled = false) {}
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(bgBrush)
                .border(BorderStroke(1.4.dp, cardBorderBrush), RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("special_key_access_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))
                                )
                            )
                            .border(1.dp, Color(0xFF7DD3FC), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (specialState.isAdFreeActive) Icons.Filled.Verified else Icons.Filled.Key,
                            contentDescription = SpecialKeyManager.TITLE_SPECIAL_KEY_ACCESS,
                            tint = Color(0xFFE0F2FE),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = SpecialKeyManager.TITLE_SPECIAL_KEY_ACCESS,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            text = SpecialKeyManager.FREE_BANNER_DEVELOPER,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF7DD3FC)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_close_special_key_screen")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFCBD5E1)
                    )
                }
            }

            // Description
            Text(
                text = SpecialKeyManager.DESC_SPECIAL_KEY_ACCESS,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = Color(0xFFCBD5E1)
            )

            // Active Ad-Free Status Card
            if (specialState.isAdFreeActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF082F49))
                        .border(1.2.dp, Color(0xFF38BDF8), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                        .testTag("special_key_active_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = SpecialKeyManager.SUCCESS_TITLE,
                        tint = Color(0xFF7DD3FC),
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = SpecialKeyManager.SUCCESS_TITLE,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF0F9FF)
                        )
                        Text(
                            text = SpecialKeyManager.SUCCESS_DESC,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFBAE6FD)
                        )
                        if (specialState.activeKeyHashPrefix.isNotBlank()) {
                            Text(
                                text = "Key Ref •••${specialState.activeKeyHashPrefix}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF7DD3FC)
                            )
                        }
                    }
                }
            }

            // Installation Device ID (non-editable UUID)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A1122))
                    .border(1.dp, Color(0xFF1E3A8A).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Installation Device ID",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = specialState.installDeviceId.ifBlank { "Generating..." },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.testTag("special_key_device_id")
                    )
                }
                IconButton(
                    onClick = {
                        if (FinalKeyboardAndAdsFix.safeCopyText(
                                context,
                                "Zara Device ID",
                                specialState.installDeviceId
                            )
                        ) {
                            copiedDeviceId = true
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_copy_special_key_device_id")
                ) {
                    Icon(
                        imageVector = if (copiedDeviceId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = "Copy Device ID",
                        tint = if (copiedDeviceId) Color(0xFF4ADE80) else Color(0xFF7DD3FC)
                    )
                }
            }

            // Anonymous verification session starts automatically — no Google/email login required.

            // Server-verified attempt counter & 24-hour lockout indicator
            if (!specialState.isAdFreeActive) {
                if (isCurrentlyLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF450A0A))
                            .border(1.2.dp, Color(0xFFEF4444), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .testTag("special_key_lockout_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Activation Locked",
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(26.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Activation Locked (24 Hours)",
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFEE2E2)
                            )
                            Text(
                                text = "2 failed attempts used. Try again in ${SpecialKeyManager.formatLockoutRemaining(lockoutRemainingMs)}.",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFECACA),
                                modifier = Modifier.testTag("special_key_lockout_countdown")
                            )
                            Text(
                                text = "Tracked on Firebase server time. Attempts restore automatically after 24 hours.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                color = Color(0xFFFCA5A5).copy(alpha = 0.9f)
                            )
                        }
                    }
                } else {
                    val isWarning = specialState.remainingAttempts <= 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isWarning) Color(0xFF451A03) else Color(0xFF0A1628))
                            .border(
                                1.dp,
                                if (isWarning) Color(0xFFF59E0B) else Color(0xFF1E3A8A),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("special_key_attempts_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Remaining Attempts",
                            tint = if (isWarning) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isWarning) {
                                "Warning: ${specialState.remainingAttempts}/${specialState.maxAttempts} attempt remaining before 24h lockout."
                            } else {
                                "Security limit: ${specialState.remainingAttempts}/${specialState.maxAttempts} attempts remaining (network errors never count)."
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isWarning) Color(0xFFFDE68A) else Color(0xFFBAE6FD)
                        )
                    }
                }

                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.uppercase() },
                    enabled = !isCurrentlyLocked && !isSubmitting,
                    placeholder = {
                        Text(
                            text = if (isCurrentlyLocked) {
                                "Locked for ${SpecialKeyManager.formatLockoutRemaining(lockoutRemainingMs)}"
                            } else {
                                SpecialKeyManager.PLACEHOLDER_ENTER_KEY
                            },
                            color = Color(0xFF64748B)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color(0xFF1E3A8A),
                        focusedTextColor = Color(0xFFF8FAFC),
                        unfocusedTextColor = Color(0xFFE2E8F0),
                        cursorColor = Color(0xFF38BDF8),
                        focusedContainerColor = Color(0xFF0A1122),
                        unfocusedContainerColor = Color(0xFF080E1C),
                        disabledBorderColor = Color(0xFF7F1D1D),
                        disabledTextColor = Color(0xFF94A3B8),
                        disabledContainerColor = Color(0xFF1A0A0A)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_special_key")
                )

                Button(
                    onClick = {
                        if (keyInput.isBlank() || isSubmitting || isCurrentlyLocked) return@Button
                        isSubmitting = true
                        feedbackTitle = null
                        feedbackMessage = null
                        onActivateSpecialKey(keyInput) { result ->
                            isSubmitting = false
                            when (result) {
                                is SpecialKeyActivationResult.Success -> {
                                    feedbackIsSuccess = true
                                    feedbackTitle = result.title
                                    feedbackMessage = result.message
                                    keyInput = ""
                                }
                                is SpecialKeyActivationResult.LockedOut -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Activation Locked (24 Hours)"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.AlreadyClaimedByAnother -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Already Activated"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.Revoked -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Key Revoked"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.Blocked -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Key Blocked"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.InvalidKey -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Invalid Key"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.AuthError -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Verification Unavailable"
                                    feedbackMessage = result.message
                                }
                                is SpecialKeyActivationResult.ServerError -> {
                                    feedbackIsSuccess = false
                                    feedbackTitle = "Verification Failed"
                                    feedbackMessage = result.message
                                }
                            }
                        }
                    },
                    enabled = keyInput.isNotBlank() && !isSubmitting && !isCurrentlyLocked,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0284C7),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF1E293B),
                        disabledContentColor = Color(0xFF64748B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("btn_activate_special_key")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isSubmitting) SpecialKeyManager.LOADING_VERIFYING_KEY else SpecialKeyManager.BTN_ACTIVATE_KEY,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Activation Feedback Banner
            AnimatedVisibility(visible = !feedbackMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (feedbackIsSuccess) Color(0xFF052E16) else Color(0xFF450A0A)
                        )
                        .border(
                            1.dp,
                            if (feedbackIsSuccess) Color(0xFF22C55E) else Color(0xFFF87171),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                        .testTag("special_key_feedback_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (feedbackIsSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = if (feedbackIsSuccess) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        if (!feedbackTitle.isNullOrBlank()) {
                            Text(
                                text = feedbackTitle.orEmpty(),
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = feedbackMessage.orEmpty(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = if (feedbackIsSuccess) Color(0xFFBBF7D0) else Color(0xFFFECACA)
                        )
                    }
                }
            }

            // Admin-Only Special Key Maker Entry
            if (specialState.isAuthorizedAdmin) {
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onOpenAdminKeyMaker,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Color(0xFF38BDF8)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0B1F3A),
                        contentColor = Color(0xFFE0F2FE)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_admin_special_key_maker")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = SpecialKeyManager.ADMIN_SECTION_TITLE,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = SpecialKeyManager.ADMIN_SECTION_TITLE,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "One Special Key binds to one Firebase Anonymous UID and installation ID. Clearing app data or reinstalling may change your UID; contact Admin for a replacement key if needed.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
