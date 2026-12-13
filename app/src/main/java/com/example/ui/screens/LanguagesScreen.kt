package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import com.example.R
import com.example.data.FirebaseAppRules
import com.example.data.ItemClaimState
import com.example.data.LicenseUiState
import com.example.data.MonetizationKeys
import com.example.data.RemoteAdminConfig
import com.example.data.SectionCategory
import com.example.model.LanguageCatalog
import com.example.model.LanguagePackUiState
import com.example.ui.components.AdClaimableItemCard
import com.example.ui.components.VipOfferOrActiveBanner
import com.example.ui.components.defaultItemClaimState
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.ActionLavenderBorder
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.PillMutedGoldBg
import com.example.ui.theme.PillMutedGoldBorder
import com.example.ui.theme.PillMutedGoldText
import com.example.ui.theme.PillVioletBg
import com.example.ui.theme.PillVioletBorder
import com.example.ui.theme.PillVioletText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.FlagshipHeroTitleBrush
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.luminousGlassCard
import java.util.Locale

@Composable
fun LanguagesScreen(
    languagePacks: List<LanguagePackUiState>,
    licenseState: LicenseUiState,
    onDownloadAndEnable: (String) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenUnlockScreen: () -> Unit,
    onShowVipRequiredPrompt: () -> Unit = onOpenUnlockScreen,
    onDeletePack: (String) -> Unit,
    isEffectiveVip: Boolean = false,
    appRules: FirebaseAppRules = FirebaseAppRules(),
    claimRefreshTick: Int = 0,
    isBanglishUnlocked: Boolean = false,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked -> onUnlocked() },
    onPreloadRewardedAd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolvedVip = isEffectiveVip || licenseState.isAllUnlocked || licenseState.isPaidOrAdminVip
    val resolvedBanglishUnlocked = isBanglishUnlocked || resolvedVip || licenseState.isBanglishUnlocked

    LaunchedEffect(Unit) {
        onPreloadRewardedAd()
    }

    val enabledPacks = languagePacks.filter { it.isEnabled }
    val downloadedBytes = languagePacks.filter { !it.catalog.isBuiltIn && it.isDownloaded }
        .sumOf { it.fileSizeBytes }
    val downloadedCount = languagePacks.count { !it.catalog.isBuiltIn && it.isDownloaded }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.languages_header),
                    style = MaterialTheme.typography.headlineMedium.copy(brush = FlagshipHeroTitleBrush)
                )
                Text(
                    text = stringResource(R.string.languages_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            VipOfferOrActiveBanner(
                isVip = resolvedVip,
                rules = appRules,
                onUpgradeClick = onOpenUnlockScreen
            )

            // Active Globe Key Cycle Card + Local JSON Storage Readout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .luminousGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        borderBrush = FlagshipCyanMagentaBrush,
                        borderWidth = 1.3.dp,
                        glowColor = NeonCyan,
                        glowElevation = 12.dp
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.section_active_languages),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(GlassCardInner)
                            .border(1.dp, GlassBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (downloadedCount == 0) {
                                "0 JSON packs"
                            } else {
                                val kb = String.format(Locale.US, "%.1f KB", downloadedBytes / 1024f)
                                "$downloadedCount saved · $kb"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(enabledPacks, key = { it.catalog.id }) { pack ->
                        val isVipLocked = pack.catalog.isVipOnly && !resolvedBanglishUnlocked
                        val isSelected = pack.isActive && !isVipLocked
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) NeonCyan.copy(alpha = 0.18f)
                                    else ObsidianSurfaceVariant
                                )
                                .border(
                                    width = if (isSelected) 1.3.dp else 1.dp,
                                    color = when {
                                        isSelected -> NeonCyan
                                        isVipLocked -> NeonAmber.copy(alpha = 0.72f)
                                        else -> ObsidianBorder
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (isVipLocked) {
                                        onClaimAndApply(
                                            MonetizationKeys.BANGLISH_ITEM_ID,
                                            SectionCategory.ROMANCE_BENGALI
                                        ) {
                                            onSelectLanguage(pack.catalog.id)
                                        }
                                    } else {
                                        onSelectLanguage(pack.catalog.id)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("globe_cycle_chip_${pack.catalog.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> NeonCyan
                                            isVipLocked -> NeonAmber
                                            else -> NeonEmerald
                                        }
                                    )
                            )
                            Text(
                                text = pack.catalog.nativeName,
                                fontFamily = FontFamily.Default,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                            if (isVipLocked) {
                                Text(
                                    text = "🔒 VIP",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonAmber
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.globe_cycle_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            // Built-in Cards (English + Indian Banglish BN-EN)
            val vipPriceMeta = RemoteAdminConfig.formatPlanBadgeEn(
                licenseState.adminConfig.vipPrice,
                licenseState.adminConfig.vipDurationDays
            )
            languagePacks.filter { it.catalog.isBuiltIn }.forEach { builtInPack ->
                if (builtInPack.catalog.isVipOnly) {
                    val claimState = remember(claimRefreshTick, builtInPack.isActive, resolvedVip) {
                        onGetItemClaimState(
                            MonetizationKeys.BANGLISH_ITEM_ID,
                            SectionCategory.ROMANCE_BENGALI,
                            builtInPack.isActive
                        )
                    }
                    AdClaimableItemCard(
                        title = "${builtInPack.catalog.englishName} (${builtInPack.catalog.nativeName})",
                        subtitle = builtInPack.catalog.layoutSummary,
                        claimState = claimState,
                        onWatchAdOrApply = {
                            if (claimState.isUnlocked) {
                                onSelectLanguage(builtInPack.catalog.id)
                            } else {
                                onClaimAndApply(
                                    MonetizationKeys.BANGLISH_ITEM_ID,
                                    SectionCategory.ROMANCE_BENGALI
                                ) {
                                    onSelectLanguage(builtInPack.catalog.id)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("language_pack_card_${builtInPack.catalog.id}"),
                        previewSlot = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassCardInner)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = builtInPack.catalog.shortBadge,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonAmber
                                )
                                Text(
                                    text = builtInPack.catalog.scriptPreview,
                                    fontFamily = NotoSansBengaliFamily,
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    )
                } else {
                    LanguagePackCard(
                        state = builtInPack,
                        isVipLocked = false,
                        vipPriceLabel = vipPriceMeta,
                        onDownloadAndEnable = {},
                        onToggleEnabled = {},
                        onSelectLanguage = { onSelectLanguage(builtInPack.catalog.id) },
                        onDeletePack = {}
                    )
                }
            }

            // Downloadable Dynamic JSON Packs Section (Bengali, Hindi, Arabic, Urdu)
            SectionTitle(title = stringResource(R.string.section_downloadable_languages))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                languagePacks.filter { !it.catalog.isBuiltIn }.forEach { pack ->
                    val isVipLocked = pack.catalog.isVipOnly && !resolvedBanglishUnlocked
                    LanguagePackCard(
                        state = pack,
                        isVipLocked = isVipLocked,
                        vipPriceLabel = vipPriceMeta,
                        onDownloadAndEnable = { onDownloadAndEnable(pack.catalog.id) },
                        onToggleEnabled = { enabled -> onToggleEnabled(pack.catalog.id, enabled) },
                        onSelectLanguage = {
                            if (isVipLocked) {
                                onClaimAndApply(
                                    MonetizationKeys.BANGLISH_ITEM_ID,
                                    SectionCategory.ROMANCE_BENGALI
                                ) {
                                    onSelectLanguage(pack.catalog.id)
                                }
                            } else {
                                onSelectLanguage(pack.catalog.id)
                            }
                        },
                        onDeletePack = { onDeletePack(pack.catalog.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LanguagePackCard(
    state: LanguagePackUiState,
    isVipLocked: Boolean = false,
    vipPriceLabel: String = "Lifetime VIP",
    onDownloadAndEnable: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectLanguage: () -> Unit,
    onDeletePack: () -> Unit
) {
    val item = state.catalog
    val borderBrush = when {
        isVipLocked -> FlagshipGoldAmberBrush
        state.isActive -> FlagshipCyanMagentaBrush
        state.isDownloaded && state.isEnabled -> FlagshipEmeraldCyanBrush
        else -> FlagshipGlassRimSubtle
    }
    val glowColor = when {
        isVipLocked -> RoyalGold
        state.isActive -> NeonCyan
        state.isDownloaded && state.isEnabled -> NeonEmerald
        else -> NeonMagenta
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .luminousGlassCard(
                shape = RoundedCornerShape(20.dp),
                borderBrush = borderBrush,
                borderWidth = if (state.isActive || isVipLocked) 1.5.dp else 1.1.dp,
                glowColor = glowColor,
                glowElevation = if (state.isActive) 14.dp else 8.dp,
                surfaceColor = if (state.isActive) ObsidianSurfaceVariant else ObsidianSurface
            )
            .padding(16.dp)
            .testTag("language_pack_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Luminous Native Script Badge
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            glowColor.copy(alpha = 0.16f),
                            GlassCardInner
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = borderBrush,
                    shape = RoundedCornerShape(13.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.shortBadge,
                fontFamily = if (item.id == LanguageCatalog.ENGLISH_ID) JetBrainsMonoFamily else FontFamily.Default,
                fontSize = if (item.shortBadge.length > 3) 12.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1
            )
        }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (item.id == LanguageCatalog.ENGLISH_ID) item.englishName else "${item.englishName} (${item.nativeName})",
                        fontFamily = if (item.id == "bn" || item.id == LanguageCatalog.BANGLISH_ID) NotoSansBengaliFamily else FontFamily.Default,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = item.layoutSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.isBuiltIn) {
                StatusPill(
                    label = when {
                        isVipLocked -> "🔒 VIP"
                        state.isActive -> stringResource(R.string.badge_active_layout)
                        else -> stringResource(R.string.badge_built_in)
                    },
                    accent = when {
                        isVipLocked -> NeonAmber
                        state.isActive -> NeonCyan
                        else -> TextSecondary
                    },
                    onClick = onSelectLanguage,
                    testTag = "btn_activate_${item.id}"
                )
            } else if (!state.isDownloaded) {
                RoyalIndigoActionButton(
                    onClick = onDownloadAndEnable,
                    enabled = !state.isDownloading,
                    emphasized = true,
                    shape = RoundedCornerShape(12.dp),
                    horizontalPadding = 14.dp,
                    verticalPadding = 10.dp,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("btn_download_lang_${item.id}")
                ) {
                    if (state.isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = PillIceBlueText
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_downloading),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_download_enable),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                Switch(
                    checked = state.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NeonCyan,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = GlassCardInner,
                        uncheckedBorderColor = GlassBorderStrong
                    ),
                    modifier = Modifier.testTag("switch_enable_lang_${item.id}")
                )
            }
        }

        // Script Keycap Preview Bar + File Size / Action Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(GlassCardInner)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.scriptPreview,
                    fontFamily = FontFamily.Default,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = when {
                    isVipLocked -> "${item.locale} · 🔒 VIP Feature ($vipPriceLabel)"
                    item.isBuiltIn && item.isVipOnly -> "${item.locale} · 👑 VIP Active"
                    item.isBuiltIn -> "${item.locale} · Built-in free layout"
                    state.isDownloaded -> {
                        val kb = String.format(Locale.US, "%.1f KB", state.fileSizeBytes.coerceAtLeast(100L) / 1024f)
                        "filesDir/layouts/${item.id}.json · $kb"
                    }
                    else -> "${item.locale} · ${item.approxSizeLabel}"
                }
                Text(
                    text = metaText,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isVipLocked -> NeonAmber
                        state.isDownloaded && !item.isBuiltIn -> NeonEmerald
                        else -> TextMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (state.isDownloaded && !item.isBuiltIn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = if (state.isActive) {
                            stringResource(R.string.badge_active_layout)
                        } else {
                            stringResource(R.string.action_use_layout)
                        },
                        accent = if (state.isActive) NeonEmerald else NeonCyan,
                        onClick = onSelectLanguage,
                        testTag = "btn_use_lang_${item.id}"
                    )

                    IconButton(
                        onClick = onDeletePack,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("btn_delete_lang_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_language),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = when (accent) {
        NeonEmerald -> PillIceBlueBg
        NeonAmber -> PillMutedGoldBg
        NeonCyan -> PillVioletBg
        else -> GlassCardInner
    }
    val fgColor = when (accent) {
        NeonEmerald -> PillIceBlueText
        NeonAmber -> PillMutedGoldText
        NeonCyan -> PillVioletText
        else -> TextPrimary
    }
    val borderColor = when (accent) {
        NeonEmerald -> PillIceBlueBorder
        NeonAmber -> PillMutedGoldBorder
        NeonCyan -> PillVioletBorder
        else -> ActionLavenderBorder
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                1.dp,
                borderColor,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (accent == NeonEmerald) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fgColor
        )
    }
}
