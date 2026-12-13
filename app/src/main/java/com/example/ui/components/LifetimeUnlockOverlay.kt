package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FirebaseAppRules
import com.example.data.LicenseUiState
import com.example.data.RemoteAdminConfig
import com.example.data.TrialLicenseManager
import com.example.data.UpiVerificationResult
import com.example.ui.theme.ActionLavenderBorder
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.FlagshipGoldCyanBrush
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.PillMutedGoldBg
import com.example.ui.theme.PillMutedGoldBorder
import com.example.ui.theme.PillMutedGoldText
import com.example.ui.theme.PillVioletBg
import com.example.ui.theme.PillVioletBorder
import com.example.ui.theme.PillVioletText
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.RakibNeonThemeTokens
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipSatinPrimaryButton
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.midnightNavyIndigoWallpaper
import com.example.ui.theme.rememberNeonBorderBrush
import com.example.ui.theme.vipButtonPress
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun LifetimeUnlockScreen(
    licenseState: LicenseUiState,
    generateDiscountedAmount: (baseAmountInr: Int) -> String,
    registerPendingPayment: (planScope: String, baseAmountInr: Int, uniqueAmountFormatted: String, durationDays: Int) -> String,
    buildUpiQrPayload: (planScope: String, amountInr: Int, uniqueAmountFormatted: String, durationDays: Int) -> String,
    createUpiPaymentIntent: (planScope: String, amountInr: Int, uniqueAmountFormatted: String, durationDays: Int) -> Pair<String, Intent>,
    onVerifyUpiResult: (resultCode: Int, data: Intent?, expectedTxnRef: String?, planScope: String, purchasedDurationDays: Int?) -> UpiVerificationResult,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    appRules: FirebaseAppRules = FirebaseAppRules()
) {
    val context = LocalContext.current
    val adminConfig = licenseState.adminConfig
    val scrollState = rememberScrollState()

    val vipOfferAmountFormatted = remember(appRules.offerPriceInr) {
        "${appRules.offerPriceInr}.00"
    }

    var showVipQr by remember { mutableStateOf(false) }

    var pendingTxnRef by remember { mutableStateOf<String?>(null) }
    var pendingPlanScope by remember { mutableStateOf(TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES) }
    var pendingDurationDays by remember { mutableStateOf<Int?>(null) }
    var paymentStatusMessage by remember { mutableStateOf<String?>(null) }

    // Automatically close paywall when remote/UPI verification marks a pending payment as approved while open
    val initialApprovedTxnRef = remember {
        licenseState.pendingPayment?.takeIf { it.isApproved }?.txnRef
    }
    LaunchedEffect(licenseState.pendingPayment?.isApproved, licenseState.pendingPayment?.txnRef) {
        val approvedPayment = licenseState.pendingPayment?.takeIf { it.isApproved } ?: return@LaunchedEffect
        if (approvedPayment.txnRef.isNotBlank() && approvedPayment.txnRef != initialApprovedTxnRef) {
            Toast.makeText(context, "✅ পেমেন্ট সফল! প্ল্যান আনলক হয়েছে", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    val vipQrPayload = remember(appRules.offerPriceInr, licenseState.deviceId) {
        buildDynamicVipUpiUri(
            merchantUpiId = TrialLicenseManager.MERCHANT_UPI_ID,
            merchantName = TrialLicenseManager.MERCHANT_NAME,
            rules = appRules,
            deviceId = licenseState.deviceId
        )
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val verification = onVerifyUpiResult(
            activityResult.resultCode,
            activityResult.data,
            pendingTxnRef,
            pendingPlanScope,
            pendingDurationDays
        )
        pendingTxnRef = null
        pendingDurationDays = null
        when (verification) {
            is UpiVerificationResult.Success -> {
                paymentStatusMessage = null
                Toast.makeText(context, "✅ পেমেন্ট সফল! প্ল্যান আনলক হয়েছে", Toast.LENGTH_SHORT).show()
                onDismiss()
            }
            UpiVerificationResult.Cancelled -> {
                paymentStatusMessage = context.getString(R.string.bn_upi_cancelled)
            }
            UpiVerificationResult.PendingOrSubmitted -> {
                paymentStatusMessage = context.getString(R.string.bn_upi_pending)
            }
            is UpiVerificationResult.Failed -> {
                paymentStatusMessage = "⏳ পেমেন্ট সম্পন্ন হয়ে থাকলে কয়েক সেকেন্ডের মধ্যে অটো ভেরিফাই হয়ে যাবে — অথবা PhonePe/GPay দিয়ে আবার চেষ্টা করুন।"
            }
        }
    }

    val launchPlanUpiPayment: (String, Int, String, Int, String?) -> Unit = { scope, baseAmount, uniqueAmount, durationDays, targetPackage ->
        paymentStatusMessage = null
        val (txnRef, upiIntent) = createUpiPaymentIntent(scope, baseAmount, uniqueAmount, durationDays)
        pendingTxnRef = txnRef
        pendingPlanScope = scope
        pendingDurationDays = durationDays
        val chooserTitle = context.getString(R.string.bn_upi_chooser_title)
        val pm = context.packageManager

        val launched = runCatching {
            if (!targetPackage.isNullOrBlank()) {
                val targeted = Intent(upiIntent).setPackage(targetPackage)
                if (targeted.resolveActivity(pm) != null) {
                    upiLauncher.launch(targeted)
                    true
                } else {
                    val hasAnyUpi = pm.queryIntentActivities(upiIntent, 0).isNotEmpty()
                    if (hasAnyUpi) {
                        upiLauncher.launch(Intent.createChooser(upiIntent, chooserTitle))
                        true
                    } else {
                        false
                    }
                }
            } else {
                val hasAnyUpi = pm.queryIntentActivities(upiIntent, 0).isNotEmpty()
                if (hasAnyUpi) {
                    upiLauncher.launch(Intent.createChooser(upiIntent, chooserTitle))
                    true
                } else {
                    false
                }
            }
        }.getOrDefault(false)

        if (!launched) {
            pendingTxnRef = null
            pendingDurationDays = null
            showVipQr = true
            paymentStatusMessage = "কোনো UPI অ্যাপ সরাসরি পাওয়া যায়নি — নিচের QR কোড স্ক্যান করে ${appRules.formattedOfferPrice()} পেমেন্ট করুন।"
        }
    }

    val copyDeviceId: () -> Unit = {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Device ID", licenseState.deviceId))
        Toast.makeText(context, context.getString(R.string.bn_device_id_copied), Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .midnightNavyIndigoWallpaper()
            .statusBarsPadding()
            .testTag("lifetime_unlock_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row: "Rakib official" VIP Hub + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForcedNewAppIcon(
                            logoResId = R.drawable.app_logo_ai_keyboard,
                            size = 42.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.studio_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = OrbitronFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    brush = FlagshipHeroTitleBrush
                                )
                            )
                            Text(
                                text = "Unified Lifetime VIP Pass",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PillMutedGoldText
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(PillIceBlueBg)
                            .border(1.dp, ActionLavenderBorder, CircleShape)
                            .testTag("btn_close_optional_unlock")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.bn_btn_cancel),
                            tint = ActionTextSoftWhite
                        )
                    }
                }

                // Compact Hardware Device ID Pill (RK-XXXXXXXX)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .luminousGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            borderWidth = 1.dp,
                            glowElevation = 6.dp,
                            surfaceColor = GlassCardSurface
                        )
                        .clickable(onClick = copyDeviceId)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("unlock_device_id_box"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Device ID:",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = licenseState.deviceId,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = PillMutedGoldText,
                            modifier = Modifier.testTag("unlock_device_id_value")
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.bn_device_id_copied),
                        tint = PillIceBlueText,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Live Auto-Payment Status Banner (if user initiated a discounted unique-paisa payment)
                val pending = licenseState.pendingPayment
                if (pending != null && (pending.isPending || pending.isApproved)) {
                    val isApproved = pending.isApproved
                    val pendingAmountLabel = if (pending.uniqueAmount == vipOfferAmountFormatted) {
                        appRules.formattedOfferPrice()
                    } else {
                        "₹${pending.uniqueAmount}"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isApproved) NeonEmeraldContainer
                                else NeonCyanContainer
                            )
                            .border(
                                1.dp,
                                if (isApproved) NeonEmerald else NeonCyan.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("pending_payment_status_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isApproved) {
                                "✅ পেমেন্ট কনফার্ম ($pendingAmountLabel)! আপনার প্ল্যান অটো আনলক হয়েছে।"
                            } else {
                                "⏳ অটো-ভেরিফিকেশন চালু: $pendingAmountLabel পেমেন্ট সম্পন্ন হলেই সাথে সাথে অটো আনলক হবে।"
                            },
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                // Payment Error / Status Message
                if (!paymentStatusMessage.isNullOrBlank()) {
                    Text(
                        text = paymentStatusMessage.orEmpty(),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = PillMutedGoldText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PillMutedGoldBg)
                            .border(1.dp, PillMutedGoldBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Server-driven Offer Notice Card
                val hasOfferNotice = adminConfig.offerTitle.isNotBlank() ||
                    adminConfig.offerMessageBn.isNotBlank() ||
                    adminConfig.offerMessageEn.isNotBlank()
                if (hasOfferNotice) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .luminousGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                borderBrush = Brush.horizontalGradient(listOf(PillMutedGoldBorder, PillIceBlueBorder)),
                                borderWidth = 1.dp,
                                glowColor = PillMutedGoldText,
                                glowElevation = 6.dp,
                                surfaceColor = PillMutedGoldBg
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("server_offer_notice_card"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (adminConfig.offerTitle.isNotBlank()) {
                            Text(
                                text = adminConfig.offerTitle,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PillMutedGoldText
                            )
                        }
                        if (adminConfig.offerMessageBn.isNotBlank()) {
                            Text(
                                text = adminConfig.offerMessageBn,
                                fontFamily = NotoSansBengaliFamily,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = TextPrimary
                            )
                        }
                        if (adminConfig.offerMessageEn.isNotBlank()) {
                            Text(
                                text = adminConfig.offerMessageEn,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = PillIceBlueText
                            )
                        }
                    }
                }

                // Single Unified Lifetime VIP Card
                IndependentVipFeaturesCard(
                    licenseState = licenseState,
                    appRules = appRules,
                    durationDays = adminConfig.vipDurationDays,
                    isHighlighted = true,
                    showQr = showVipQr,
                    qrPayload = vipQrPayload,
                    onToggleQr = {
                        val nextShow = !showVipQr
                        showVipQr = nextShow
                        if (nextShow) {
                            registerPendingPayment(
                                TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
                                appRules.offerPriceInr,
                                vipOfferAmountFormatted,
                                adminConfig.vipDurationDays
                            )
                        }
                    },
                    onPayClick = {
                        launchPlanUpiPayment(
                            TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
                            appRules.offerPriceInr,
                            vipOfferAmountFormatted,
                            adminConfig.vipDurationDays,
                            null
                        )
                    },
                    onPayWithPackage = { pkg ->
                        launchPlanUpiPayment(
                            TrialLicenseManager.PLAN_SCOPE_VIP_FEATURES,
                            appRules.offerPriceInr,
                            vipOfferAmountFormatted,
                            adminConfig.vipDurationDays,
                            pkg
                        )
                    }
                )

                // Dismiss back to Forever Free Classic Mode
                RoyalIndigoActionButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_continue_free_standard")
                ) {
                    Text(
                        text = stringResource(R.string.bn_btn_cancel),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ActionTextSoftWhite
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun IndependentVipFeaturesCard(
    licenseState: LicenseUiState,
    appRules: FirebaseAppRules,
    durationDays: Int,
    isHighlighted: Boolean,
    showQr: Boolean,
    qrPayload: String,
    onToggleQr: () -> Unit,
    onPayClick: () -> Unit,
    onPayWithPackage: (String) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val isUnlocked = licenseState.isPaidOrAdminVip
    val durationTextBn = when {
        durationDays <= 0 -> "লাইফটাইম"
        durationDays == 1 -> "১ দিন"
        durationDays == 7 -> "৭ দিন"
        durationDays == 30 -> "৩০ দিন"
        else -> "${RemoteAdminConfig.toBengaliDigits(durationDays)} দিন"
    }

    val vipBorderBrush = if (isUnlocked) {
        FlagshipEmeraldCyanBrush
    } else {
        rememberNeonBorderBrush(
            isVipGold = true,
            minAlpha = 0.72f,
            maxAlpha = 1.0f,
            durationMillis = 1900
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .luminousGlassCard(
                shape = shape,
                borderBrush = vipBorderBrush,
                borderWidth = 1.7.dp,
                glowColor = if (isUnlocked) NeonEmerald else RakibNeonThemeTokens.VipGoldBright,
                glowElevation = if (isHighlighted) 18.dp else 14.dp,
                surfaceColor = RakibNeonThemeTokens.GlassCardTop
            )
            .padding(16.dp)
            .testTag("unlock_plan_all_vip"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1 Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "✨ Pro RGB Lifetime VIP",
                    fontFamily = OrbitronFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PillMutedGoldText
                )
                Text(
                    text = "Themes • RGB • Photos • Touch FX • Special FX • Fonts • AI • Banglish",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isUnlocked) PillIceBlueBg else PillMutedGoldBg)
                    .border(
                        1.dp,
                        if (isUnlocked) PillIceBlueBorder else PillMutedGoldBorder,
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isUnlocked) "✓ ACTIVE" else durationTextBn,
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) PillIceBlueText else PillMutedGoldText
                )
            }
        }

        // Dynamic Price Display (Struck-through Rs1999 & Offer Rs199 from FirebaseAppRules)
        DynamicVipPriceDisplay(rules = appRules)

        // Independent Pay Now + QR Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isAlreadyVip = licenseState.isLifetimeUnlocked || licenseState.isGlobalOrAdminAllFree
            VipSatinPrimaryButton(
                onClick = onPayClick,
                enabled = !isAlreadyVip,
                unlockedState = isAlreadyVip,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("btn_pay_vip_features")
            ) {
                if (isAlreadyVip) {
                    BlueVerifiedBadge(
                        size = 17.dp,
                        contentDescription = "VIP Verified"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VIP আনলকড",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "Pay ${appRules.formattedOfferPrice()} ($durationTextBn)",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isAlreadyVip) {
                RoyalIndigoActionButton(
                    onClick = onToggleQr,
                    shape = RoundedCornerShape(13.dp),
                    horizontalPadding = 12.dp,
                    verticalPadding = 10.dp,
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("btn_qr_vip_features")
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = "VIP QR Code",
                        tint = PillIceBlueText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showQr) "Hide" else "QR",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite
                    )
                }
            }
        }

        if (!licenseState.isLifetimeUnlocked && !licenseState.isGlobalOrAdminAllFree) {
            QuickUpiAppsRow(
                onPhonePeClick = { onPayWithPackage(PKG_PHONEPE) },
                onGPayClick = { onPayWithPackage(PKG_GPAY) }
            )
        }

        if (showQr && !licenseState.isLifetimeUnlocked && !licenseState.isGlobalOrAdminAllFree) {
            UpiQrCodeCard(
                upiPayload = qrPayload,
                offerAmountDisplay = appRules.formattedOfferPrice(),
                onPhonePeClick = { onPayWithPackage(PKG_PHONEPE) },
                onGPayClick = { onPayWithPackage(PKG_GPAY) }
            )
        }
    }
}

@Composable
private fun QuickUpiAppsRow(
    onPhonePeClick: () -> Unit,
    onGPayClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val phonePeInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .vipButtonPress(phonePeInteraction)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1F183D), Color(0xFF281E4F))))
                .border(1.dp, PillVioletBorder, RoundedCornerShape(12.dp))
                .clickable(interactionSource = phonePeInteraction, indication = null, onClick = onPhonePeClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "1-Tap PhonePe",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = ActionTextSoftWhite,
                maxLines = 1
            )
        }
        RoyalIndigoActionButton(
            onClick = onGPayClick,
            shape = RoundedCornerShape(12.dp),
            horizontalPadding = 10.dp,
            verticalPadding = 8.dp,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = "1-Tap GPay",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = ActionTextSoftWhite,
                maxLines = 1
            )
        }
    }
}

private const val PKG_PHONEPE = "com.phonepe.app"
private const val PKG_GPAY = "com.google.android.apps.nbu.paisa.user"

@Composable
private fun UpiQrCodeCard(
    upiPayload: String,
    offerAmountDisplay: String,
    onPhonePeClick: () -> Unit,
    onGPayClick: () -> Unit
) {
    val qrBitmap = remember(upiPayload) {
        generateQrBitmap(payload = upiPayload, sizePx = 420)
    }

    if (qrBitmap != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GlassCardInner)
                .border(1.dp, ActionLavenderBorder, RoundedCornerShape(16.dp))
                .padding(12.dp)
                .testTag("upi_qr_code_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Verified Merchant QR $offerAmountDisplay",
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = "Verified Merchant: QUALITY FOODS ✓",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PillIceBlueText,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("verified_merchant_label")
            )
            Text(
                text = "ঠিক $offerAmountDisplay পেমেন্ট করুন",
                fontFamily = NotoSansBengaliFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PillMutedGoldText,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("exact_payable_amount_label")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val phonePeInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .vipButtonPress(phonePeInteraction)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1F183D), Color(0xFF281E4F))))
                        .border(1.dp, PillVioletBorder, RoundedCornerShape(11.dp))
                        .clickable(interactionSource = phonePeInteraction, indication = null, onClick = onPhonePeClick)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("btn_pay_phonepe"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PhonePe",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite
                    )
                }
                RoyalIndigoActionButton(
                    onClick = onGPayClick,
                    shape = RoundedCornerShape(11.dp),
                    horizontalPadding = 10.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("btn_pay_gpay")
                ) {
                    Text(
                        text = "GPay",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite
                    )
                }
            }
        }
    }
}

private fun generateQrBitmap(payload: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }.getOrNull()
}
