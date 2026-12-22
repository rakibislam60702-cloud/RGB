package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.ItemClaimState
import com.example.data.KeyboardBackgroundGallery
import com.example.data.KeyboardBackgroundItem
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.ThemeBuiltInPhotoBackdrop
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toDeckColor
import com.example.ui.theme.toKeyBottomColor
import com.example.ui.theme.toKeyTopColor
import com.example.ui.theme.toTextColor
import com.example.ui.theme.toToolbarBgColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Premium Theme Gallery (90 themes across 30 design families).
 * Preserves the exact existing card design while gating locked themes behind Rewarded Ads (15d) or Lifetime VIP.
 */
fun LazyListScope.themeGalleryLuxuryItems(
    customPhotoTheme: CustomPhotoTheme,
    showKeyBorders: Boolean,
    selectedCategory: String,
    searchQuery: String,
    hasVisualFxSnapshot: Boolean,
    isVip: Boolean = false,
    claimRefreshTick: Int = 0,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isVip)
    },
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPreviewTheme: (KeyboardThemeItem) -> Unit,
    onApplyTheme: (KeyboardThemeItem) -> Unit,
    onTurnOffTheme: () -> Unit,
    onPickCustomBgForTheme: (KeyboardThemeItem) -> Unit,
    onResetThemeBg: (KeyboardThemeItem) -> Unit,
    hasCustomBgForTheme: (Int) -> Boolean
) {
    val activeTheme = KeyboardThemesCatalog.findById(customPhotoTheme.keyboardThemeId)
    val allCategories = KeyboardThemesCatalog.categories
    val filteredThemes = KeyboardThemesCatalog.search(searchQuery, selectedCategory)
    val chunkedRows = filteredThemes.chunked(2)

    item(key = "theme_gallery_header") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Premium Themes (${KeyboardThemesCatalog.allThemes.size})",
                        color = Color(0xFFF8FAFC),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "30 distinct material families • Instant apply",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = Color(0xFF152238),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${filteredThemes.size} shown",
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (activeTheme != null) {
                ActiveThemeControlBanner(
                    theme = activeTheme,
                    hasCustomBg = hasCustomBgForTheme(activeTheme.id),
                    willRestoreFx = hasVisualFxSnapshot,
                    onPickCustomBg = { onPickCustomBgForTheme(activeTheme) },
                    onResetCustomBg = { onResetThemeBg(activeTheme) },
                    onTurnOff = onTurnOffTheme
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search 90 themes (Glass, Gold, Cyber, Ocean...)",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search themes",
                        tint = Color(0xFF7DD3FC)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF38BDF8),
                    unfocusedBorderColor = Color(0x28FFFFFF),
                    focusedContainerColor = Color(0xFF121826),
                    unfocusedContainerColor = Color(0xFF101521),
                    focusedTextColor = Color(0xFFF8FAFC),
                    unfocusedTextColor = Color(0xFFE2E8F0)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(allCategories, key = { "tcat_$it" }) { cat ->
                    val isSelected = selectedCategory == cat
                    val count = if (cat == "All") {
                        KeyboardThemesCatalog.allThemes.size
                    } else {
                        KeyboardThemesCatalog.byCategory(cat).size
                    }
                    FilterPillChip(
                        label = "$cat ($count)",
                        selected = isSelected,
                        accentColor = Color(0xFF38BDF8),
                        testTag = "theme_cat_${cat.lowercase().replace(" ", "_")}",
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }
    }

    if (chunkedRows.isEmpty()) {
        item(key = "theme_gallery_empty") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF121826))
                    .border(1.dp, Color(0x20FFFFFF), RoundedCornerShape(18.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "No themes match \"$searchQuery\"",
                    color = Color(0xFFE2E8F0),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = {
                        onSearchQueryChange("")
                        onSelectCategory("All")
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = "Show all 90 themes")
                }
            }
        }
    } else {
        items(chunkedRows.size, key = { idx -> "trow_${selectedCategory}_$idx" }) { rowIdx ->
            val rowThemes = chunkedRows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowThemes.forEach { theme ->
                    val isActive = customPhotoTheme.keyboardThemeId == theme.id
                    val _tick = claimRefreshTick
                    val claimState = remember(theme.id, isActive, isVip, _tick) {
                        onGetItemClaimState(
                            MonetizationKeys.studioThemeKey(theme.id),
                            SectionCategory.THEME,
                            isActive
                        )
                    }
                    PremiumThemeGridCard(
                        theme = theme,
                        isSelected = isActive && (isVip || claimState.isUnlocked),
                        claimState = claimState,
                        isVip = isVip,
                        showKeyBorders = showKeyBorders,
                        hasCustomBg = hasCustomBgForTheme(theme.id),
                        onPreview = { onPreviewTheme(theme) },
                        onApply = { onApplyTheme(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowThemes.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActiveThemeControlBanner(
    theme: KeyboardThemeItem,
    hasCustomBg: Boolean,
    willRestoreFx: Boolean,
    onPickCustomBg: () -> Unit,
    onResetCustomBg: () -> Unit,
    onTurnOff: () -> Unit
) {
    val accent = theme.toAccentColor()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF131D30), Color(0xFF0E1524))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ACTIVE • ${theme.name}",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (willRestoreFx) {
                        "RGB & Touch FX paused • Turning off restores them"
                    } else {
                        "Theme Mode ON • Sound settings unchanged"
                    },
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionChip(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = "Custom BG",
                accent = accent,
                testTag = "active_theme_custom_bg_btn",
                onClick = onPickCustomBg,
                modifier = Modifier.weight(1f)
            )
            if (hasCustomBg) {
                SmallActionChip(
                    icon = Icons.Rounded.Refresh,
                    label = "Reset BG",
                    accent = Color(0xFFFBBF24),
                    testTag = "active_theme_reset_bg_btn",
                    onClick = onResetCustomBg,
                    modifier = Modifier.weight(1f)
                )
            }
            SmallActionChip(
                icon = Icons.Rounded.PowerSettingsNew,
                label = "Turn Off",
                accent = Color(0xFFF87171),
                testTag = "active_theme_turn_off_btn",
                onClick = onTurnOff,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = label,
            color = Color(0xFFF1F5F9),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PremiumThemeGridCard(
    theme: KeyboardThemeItem,
    isSelected: Boolean,
    claimState: ItemClaimState,
    isVip: Boolean,
    showKeyBorders: Boolean,
    hasCustomBg: Boolean,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnlocked = isVip || claimState.isUnlocked
    val accent = theme.toAccentColor()
    val borderColor = if (isSelected) accent else Color(0x22FFFFFF)
    val context = LocalContext.current
    val customBgBitmap by produceState<ImageBitmap?>(initialValue = null, theme.id, hasCustomBg) {
        value = if (!hasCustomBg) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val mgr = CustomBackgroundManager.getInstance(context)
                val path = mgr.getThemeCustomBackgroundPath(theme.id)
                if (path != null) {
                    android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap()
                } else null
            }
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF121826))
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onPreview() }
            .padding(8.dp)
            .testTag("theme_card_${theme.id}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.62f)
        ) {
            MiniKeyboardEffectPreview(
                modifier = Modifier.fillMaxSize(),
                keyboardTheme = theme,
                customBitmap = customBgBitmap,
                showKeyBorders = showKeyBorders,
                showTopStrip = true
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected theme",
                        tint = Color(0xFF04101C),
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else if (!isUnlocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0F172A))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Theme locked",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            if (hasCustomBg) {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                ) {
                    Text(
                        text = "Custom BG",
                        color = Color(0xFF7DD3FC),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            if (claimState.statusChipText.isNotBlank()) {
                Surface(
                    color = if (isVip) Color(0xCC1E3A5F) else if (isUnlocked) Color(0xCC064E3B) else Color(0xCC1E293B),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    Text(
                        text = if (isVip) "VIP" else claimState.statusChipText,
                        color = if (isVip) Color(0xFF7DD3FC) else if (isUnlocked) Color(0xFF6EE7B7) else Color(0xFFFDE68A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = theme.name,
                color = Color(0xFFF8FAFC),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${theme.category} • ${theme.variantLabel}",
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            isSelected -> accent
                            !isUnlocked -> Color(0xFF1E293B)
                            else -> accent.copy(alpha = 0.16f)
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            isSelected -> accent
                            !isUnlocked -> Color(0xFFF59E0B).copy(alpha = 0.55f)
                            else -> accent.copy(alpha = 0.45f)
                        },
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onApply() }
                    .testTag("theme_apply_btn_${theme.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Watch ad to unlock",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = when {
                            isSelected -> "Selected"
                            !isUnlocked -> "Watch Ad to Unlock"
                            else -> "Apply"
                        },
                        color = when {
                            isSelected -> Color(0xFF061322)
                            !isUnlocked -> Color(0xFFFDE68A)
                            else -> Color(0xFFF1F5F9)
                        },
                        fontSize = if (!isUnlocked) 10.sp else 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Interactive Preview Dialog before applying a theme.
 * Supports EN / বাংলা key preview toggle, Custom Background picker, and Reset Default Background.
 */
@Composable
fun ThemePreviewDialog(
    theme: KeyboardThemeItem,
    isSelected: Boolean,
    hasCustomBg: Boolean,
    showKeyBorders: Boolean,
    claimState: ItemClaimState? = null,
    isVip: Boolean = false,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
    onPickCustomBg: () -> Unit,
    onResetDefaultBg: () -> Unit
) {
    val isUnlocked = isVip || (claimState?.isUnlocked ?: true)
    val context = LocalContext.current
    var previewBangla by remember { mutableStateOf(false) }
    val accent = theme.toAccentColor()
    val customBgBitmap by produceState<ImageBitmap?>(initialValue = null, theme.id, hasCustomBg) {
        value = if (!hasCustomBg) null else withContext(Dispatchers.IO) {
            val path = CustomBackgroundManager.getInstance(context).getThemeCustomBackgroundPath(theme.id)
            if (path != null) android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap() else null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF121826))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(18.dp)
                .testTag("theme_preview_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.name,
                        color = Color(0xFFF8FAFC),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${theme.category} • ${theme.variantLabel} • ${theme.surfaceStyle.name.replace('_', ' ')}")
                            if (claimState != null) {
                                append(" • ")
                                append(if (isVip) "VIP" else claimState.statusChipText)
                            }
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = Color(0xFFCBD5E1)
                    )
                }
            }

            // Live EN / বাংলা Preview Deck
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.55f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, theme.toBorderColor().copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            ) {
                if (customBgBitmap != null) {
                    Image(
                        bitmap = customBgBitmap!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ThemeBuiltInPhotoBackdrop(theme = theme, modifier = Modifier.fillMaxSize())
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(theme.toDeckColor())
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Mock Toolbar + Suggestion Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.toToolbarBgColor())
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (previewBangla) "ধন্যবাদ • বাংলা • শুভ" else "Hello • Zara • Typing",
                            color = Color(theme.suggestionText),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            text = if (previewBangla) "বাংলা" else "EN",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val row1 = if (previewBangla) listOf("ঙ", "য", "ড", "প", "ট", "চ", "জ", "হ", "গ", "ড়") else listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                    val row2 = if (previewBangla) listOf("া", "ি", "ু", "ে", "ো", "ক", "ত", "ন", "ম") else listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                    val row3 = if (previewBangla) listOf("্", "স", "ব", "ল", "র", "দ", "ধ") else listOf("z", "x", "c", "v", "b", "n", "m")

                    listOf(row1, row2, row3).forEachIndexed { rIdx, keys ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = (rIdx * 8).dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            keys.forEach { k ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(theme.keyCornerRadiusDp.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(theme.toKeyTopColor(), theme.toKeyBottomColor())
                                            )
                                        )
                                        .then(
                                            if (showKeyBorders && theme.toBorderColor().alpha > 0.02f) {
                                                Modifier.border(
                                                    theme.borderWidthDp.dp,
                                                    theme.toBorderColor(),
                                                    RoundedCornerShape(theme.keyCornerRadiusDp.dp)
                                                )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = k,
                                        color = theme.toTextColor(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(theme.keyCornerRadiusDp.dp))
                                .background(Color(theme.specialKeyTop)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("?123", color = Color(theme.specialKeyText), fontSize = 10.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(4.2f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(theme.keyCornerRadiusDp.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(theme.toKeyTopColor(), theme.toKeyBottomColor())
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (previewBangla) "বাংলা (অভ্র)" else "English",
                                color = theme.toTextColor(),
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("\u21B5", color = Color(theme.pressedKeyText), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (theme.description.isNotBlank()) {
                Text(
                    text = theme.description,
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.5.sp
                )
            }

            // Preview language switch + Per-theme Custom BG / Reset BG controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallActionChip(
                    icon = Icons.Rounded.Visibility,
                    label = if (previewBangla) "Show EN" else "বাংলা View",
                    accent = Color(0xFF38BDF8),
                    testTag = "preview_toggle_lang_btn",
                    onClick = { previewBangla = !previewBangla },
                    modifier = Modifier.weight(1f)
                )
                SmallActionChip(
                    icon = Icons.Rounded.AddPhotoAlternate,
                    label = "Custom BG",
                    accent = accent,
                    testTag = "preview_custom_bg_btn",
                    onClick = onPickCustomBg,
                    modifier = Modifier.weight(1f)
                )
                if (hasCustomBg) {
                    SmallActionChip(
                        icon = Icons.Rounded.Refresh,
                        label = "Reset BG",
                        accent = Color(0xFFFBBF24),
                        testTag = "preview_reset_bg_btn",
                        onClick = onResetDefaultBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("preview_cancel_btn"),
                    border = BorderStroke(1.dp, Color(0xFF475569))
                ) {
                    Text("Cancel", color = Color(0xFFE2E8F0))
                }
                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isUnlocked) Color(0xFFF59E0B) else accent,
                        contentColor = Color(0xFF061322)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("preview_apply_btn")
                ) {
                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked theme",
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                    }
                    Text(
                        text = when {
                            isSelected && isUnlocked -> "Applied"
                            !isUnlocked -> "Watch Ad to Unlock"
                            else -> "Apply Theme"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Ad-free 108-item Studio Background Gallery + Custom Photo Crop Editor entry point.
 */
fun LazyListScope.backgroundGalleryLuxuryItems(
    customPhotoTheme: CustomPhotoTheme,
    selectedCategory: String,
    searchQuery: String,
    downloadedBackgroundIds: Set<String>,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectDefaultBlack: () -> Unit,
    onPickPhotoClick: () -> Unit,
    onRemoveCustomPhoto: () -> Unit,
    onDownloadBackground: (KeyboardBackgroundItem) -> Unit,
    onSelectBackground: (KeyboardBackgroundItem) -> Unit
) {
    val allItems = KeyboardBackgroundGallery.search(searchQuery, selectedCategory)
    val chunked = allItems.chunked(2)

    item(key = "bg_gallery_header") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Background Gallery (${KeyboardBackgroundGallery.allBackgrounds.size})",
                        color = Color(0xFFF8FAFC),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Keyboard-only backdrops • Offline ready",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }

            // Hero action row: Pick & Crop Photo + Classic Black
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF172540), Color(0xFF12263A))
                            )
                        )
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { onPickPhotoClick() }
                        .padding(12.dp)
                        .testTag("bg_pick_custom_photo_card"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Choose photo",
                            tint = Color(0xFF7DD3FC),
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Custom Photo Crop",
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Zoom, rotate, fit/fill",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14161D))
                        .border(
                            1.dp,
                            if (!customPhotoTheme.hasPhoto && customPhotoTheme.keyboardThemeId <= 0) {
                                Color(0xFF38BDF8)
                            } else Color(0x28FFFFFF),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            if (customPhotoTheme.hasCustomGalleryPhoto) onRemoveCustomPhoto()
                            onSelectDefaultBlack()
                        }
                        .padding(12.dp)
                        .testTag("bg_classic_black_card"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = "Classic black",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Classic\nBlack",
                            color = Color(0xFFF1F5F9),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search ${KeyboardBackgroundGallery.allBackgrounds.size} backgrounds...",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search backgrounds",
                        tint = Color(0xFF7DD3FC)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF38BDF8),
                    unfocusedBorderColor = Color(0x28FFFFFF),
                    focusedContainerColor = Color(0xFF121826),
                    unfocusedContainerColor = Color(0xFF101521),
                    focusedTextColor = Color(0xFFF8FAFC),
                    unfocusedTextColor = Color(0xFFE2E8F0)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bg_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(KeyboardBackgroundGallery.categories, key = { "bgcat_$it" }) { cat ->
                    val count = if (cat == "All") {
                        KeyboardBackgroundGallery.allBackgrounds.size
                    } else {
                        KeyboardBackgroundGallery.byCategory(cat).size
                    }
                    FilterPillChip(
                        label = "$cat ($count)",
                        selected = selectedCategory == cat,
                        accentColor = Color(0xFF38BDF8),
                        testTag = "bg_cat_${cat.lowercase().replace(" ", "_")}",
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }
    }

    items(chunked.size, key = { idx -> "bgrow_${selectedCategory}_$idx" }) { rowIdx ->
        val pair = chunked[rowIdx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            pair.forEach { bgItem ->
                val isSelected = customPhotoTheme.galleryBackgroundId == bgItem.id
                val isDownloaded = bgItem.id in downloadedBackgroundIds
                GalleryBackgroundCard(
                    item = bgItem,
                    isSelected = isSelected,
                    isDownloaded = isDownloaded,
                    onDownload = { onDownloadBackground(bgItem) },
                    onSelect = { onSelectBackground(bgItem) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GalleryBackgroundCard(
    item: KeyboardBackgroundItem,
    isSelected: Boolean,
    isDownloaded: Boolean,
    onDownload: () -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewBmp by produceState<Bitmap?>(initialValue = null, item.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                CustomBackgroundManager.getInstance(context).renderProceduralPresetBitmap(
                    presetId = item.id,
                    w = 320,
                    h = 180
                )
            }.getOrNull()
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF121826))
            .border(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) Color(0xFF38BDF8) else Color(0x22FFFFFF),
                RoundedCornerShape(16.dp)
            )
            .clickable { onSelect() }
            .padding(7.dp)
            .testTag("bg_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.75f)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(item.primaryColor), Color(item.secondaryColor))
                    )
                )
        ) {
            if (previewBmp != null) {
                Image(
                    bitmap = previewBmp!!.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected background",
                        tint = Color(0xFF04101C),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color(0xFFF1F5F9),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.category,
                    color = Color(0xFF94A3B8),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDownload,
                modifier = Modifier.testTag("bg_download_${item.id}")
            ) {
                Icon(
                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    contentDescription = if (isDownloaded) "Saved offline" else "Download offline",
                    tint = if (isDownloaded) Color(0xFF34D399) else Color(0xFF7DD3FC),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accentColor else Color(0xFF131A29))
            .border(
                1.dp,
                if (selected) accentColor else Color(0x28FFFFFF),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF04101C) else Color(0xFFE2E8F0),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}
