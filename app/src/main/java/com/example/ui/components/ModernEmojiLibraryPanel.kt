package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.emoji.EmojiCompatHelper
import com.example.emoji.EmojiUsageState
import com.example.model.EmojiCatalog
import com.example.model.EmojiSkinTone
import com.example.model.LanguageCatalog

private val NeonElectricCyan = Color(0xFF00DFFF)
private val NeonCyanHighlight = Color(0xFF66F5FF)
private val DeepPanelBg = Color(0xFF060B19)
private val CardSurfaceDark = Color(0xFF0B1328)
private val TabSelectedBg = Color(0xFF142848)

@Composable
fun ModernEmojiLibraryPanel(
    emojiUsageState: EmojiUsageState,
    selectedSkinTone: EmojiSkinTone,
    showRecents: Boolean,
    showFrequent: Boolean,
    panelHeight: Dp,
    activeLanguageId: String,
    onEmojiSelect: (String) -> Unit,
    onSelectSkinTone: (EmojiSkinTone) -> Unit,
    onBackToText: () -> Unit,
    onBackspace: () -> Unit,
    onFeedback: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glyphPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 36f }
    }
    var searchQuery by remember { mutableStateOf("") }
    // Tab 0 = Recent & Frequent History, Tab 1..9 = EmojiCatalog.categories[0..8]
    var selectedTabIndex by remember { mutableIntStateOf(1) }
    var showSkinToneBar by remember { mutableStateOf(false) }

    val categories = EmojiCatalog.categories
    val activeCategoryIndex = (selectedTabIndex - 1).coerceIn(0, categories.lastIndex)
    val activeCategory = categories[activeCategoryIndex]

    val filteredRecents = remember(emojiUsageState.recentEmojis, showRecents) {
        if (!showRecents) emptyList()
        else emojiUsageState.recentEmojis.filter { EmojiCompatHelper.isEmojiSupported(it, glyphPaint) }
    }
    val filteredFrequent = remember(emojiUsageState.frequentEmojis, showFrequent) {
        if (!showFrequent) emptyList()
        else emojiUsageState.frequentEmojis.filter { EmojiCompatHelper.isEmojiSupported(it, glyphPaint) }
    }

    val searchResults = remember(searchQuery, selectedSkinTone) {
        if (searchQuery.isBlank()) emptyList()
        else EmojiCatalog.search(searchQuery, selectedSkinTone, glyphPaint)
    }

    val categoryEmojis = remember(activeCategory.id, selectedSkinTone) {
        EmojiCatalog.filterSupportedEntries(activeCategory.entries, glyphPaint, selectedSkinTone)
    }

    val tabScrollState = rememberScrollState()
    val backspaceCd = stringResource(R.string.cd_backspace)
    val skinToneCd = stringResource(R.string.cd_emoji_skin_tone)
    val returnLabel = if (activeLanguageId == "bn" || activeLanguageId == LanguageCatalog.BANGLISH_ID) {
        "কখগ"
    } else {
        "ABC"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(panelHeight.coerceAtLeast(224.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(DeepPanelBg)
            .border(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        NeonElectricCyan.copy(alpha = 0.85f),
                        Color(0xFF38BDF8).copy(alpha = 0.70f),
                        Color(0xFFA855F7).copy(alpha = 0.70f)
                    )
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("studio_emoji_panel"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Search Bar + Skin Tone Trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardSurfaceDark)
                    .border(
                        width = 1.dp,
                        color = if (searchQuery.isNotEmpty()) NeonElectricCyan else Color(0xFF1F3054),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = NeonCyanHighlight,
                    modifier = Modifier.size(15.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.emoji_search_hint),
                            color = Color(0xFF7D8CAE),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color(0xFFF1F5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(NeonElectricCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_emoji_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable {
                                onFeedback(true)
                                searchQuery = ""
                            }
                            .testTag("studio_emoji_search_clear"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_text),
                            tint = Color(0xFFEC4899),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Skin Tone Picker Chip
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showSkinToneBar) TabSelectedBg else CardSurfaceDark)
                    .border(
                        width = 1.dp,
                        color = if (showSkinToneBar || selectedSkinTone != EmojiSkinTone.DEFAULT) {
                            NeonElectricCyan
                        } else {
                            Color(0xFF1F3054)
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .semantics { contentDescription = skinToneCd }
                    .clickable {
                        onFeedback(true)
                        showSkinToneBar = !showSkinToneBar
                    }
                    .padding(horizontal = 9.dp)
                    .testTag("studio_emoji_skin_tone_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = selectedSkinTone.sampleHand,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                    Text(
                        text = if (showSkinToneBar) "▴" else "▾",
                        color = NeonCyanHighlight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expandable 6-Tone Selector Strip
        AnimatedVisibility(visible = showSkinToneBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1124))
                    .border(1.dp, NeonElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiSkinTone.entries.forEach { tone ->
                    val isSelected = tone == selectedSkinTone
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) TabSelectedBg else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.2.dp else 0.dp,
                                color = if (isSelected) NeonElectricCyan else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                onFeedback(true)
                                onSelectSkinTone(tone)
                                showSkinToneBar = false
                            }
                            .testTag("studio_emoji_tone_${tone.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tone.sampleHand,
                            fontSize = 16.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 2: Category Navigation Strip (History + 9 Categories)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .horizontalScroll(tabScrollState),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 0: Recent & Frequent
            val isHistorySelected = searchQuery.isBlank() && selectedTabIndex == 0
            EmojiCategoryTabButton(
                icon = "\uD83D\uDD52",
                label = "Recent & Frequent",
                selected = isHistorySelected,
                tag = "studio_emoji_tab_history",
                onClick = {
                    onFeedback(true)
                    searchQuery = ""
                    selectedTabIndex = 0
                }
            )

            categories.forEachIndexed { index, category ->
                val tabIdx = index + 1
                val isSelected = searchQuery.isBlank() && selectedTabIndex == tabIdx
                EmojiCategoryTabButton(
                    icon = category.icon,
                    label = category.title,
                    selected = isSelected,
                    tag = "studio_emoji_tab_${category.id}",
                    onClick = {
                        onFeedback(true)
                        searchQuery = ""
                        selectedTabIndex = tabIdx
                    }
                )
            }
        }

        // Row 3: Responsive Scrollable Emoji Grid
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val columnCount = when {
                maxWidth >= 540.dp -> 10
                maxWidth < 290.dp -> 6
                else -> 8
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_emoji_grid"),
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (searchQuery.isNotBlank()) {
                    item(span = { GridItemSpan(columnCount) }) {
                        EmojiSectionLabel(
                            text = "Search (${searchResults.size})"
                        )
                    }
                    if (searchResults.isEmpty()) {
                        item(span = { GridItemSpan(columnCount) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.emoji_empty_search),
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(searchResults, key = { "search_$it" }) { emoji ->
                            EmojiGridTile(emoji = emoji, onSelect = {
                                onFeedback(false)
                                onEmojiSelect(emoji)
                            })
                        }
                    }
                } else if (selectedTabIndex == 0) {
                    if (filteredRecents.isNotEmpty()) {
                        item(span = { GridItemSpan(columnCount) }) {
                            EmojiSectionLabel(text = stringResource(R.string.emoji_recent_section))
                        }
                        items(filteredRecents, key = { "recent_$it" }) { emoji ->
                            EmojiGridTile(emoji = emoji, onSelect = {
                                onFeedback(false)
                                onEmojiSelect(emoji)
                            })
                        }
                    }
                    if (filteredFrequent.isNotEmpty()) {
                        item(span = { GridItemSpan(columnCount) }) {
                            EmojiSectionLabel(text = stringResource(R.string.emoji_frequent_section))
                        }
                        items(filteredFrequent, key = { "freq_$it" }) { emoji ->
                            EmojiGridTile(emoji = emoji, onSelect = {
                                onFeedback(false)
                                onEmojiSelect(emoji)
                            })
                        }
                    }
                    if (filteredRecents.isEmpty() && filteredFrequent.isEmpty()) {
                        item(span = { GridItemSpan(columnCount) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.emoji_empty_history),
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(categoryEmojis, key = { "cat_${activeCategory.id}_$it" }) { emoji ->
                        EmojiGridTile(emoji = emoji, onSelect = {
                            onFeedback(false)
                            onEmojiSelect(emoji)
                        })
                    }
                }
            }
        }

        // Row 4: Bottom Bar (ABC / কখগ | Active Section Title | Backspace)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(9.dp))
                    .clickable {
                        onFeedback(true)
                        onBackToText()
                    }
                    .padding(horizontal = 12.dp)
                    .testTag("studio_emoji_close"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = returnLabel,
                    color = NeonCyanHighlight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = when {
                    searchQuery.isNotBlank() -> "Search (${searchResults.size})"
                    selectedTabIndex == 0 -> "Recent & Frequent"
                    else -> "${activeCategory.title} (${categoryEmojis.size})"
                },
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(9.dp))
                    .semantics { contentDescription = backspaceCd }
                    .clickable { onBackspace() }
                    .padding(horizontal = 14.dp)
                    .testTag("studio_emoji_backspace"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\u232B",
                    color = Color(0xFFE2E8F0),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun EmojiCategoryTabButton(
    icon: String,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(31.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) TabSelectedBg else Color.Transparent)
            .border(
                width = if (selected) 1.3.dp else 0.dp,
                color = if (selected) NeonElectricCyan else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .semantics { contentDescription = label }
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon,
            fontSize = 16.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun EmojiSectionLabel(text: String) {
    Text(
        text = text,
        color = NeonCyanHighlight,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
    )
}

@Composable
private fun EmojiGridTile(
    emoji: String,
    onSelect: () -> Unit
) {
    val fontSize = when {
        emoji.length > 5 -> 16.sp
        emoji.length > 3 -> 18.sp
        else -> 21.sp
    }
    Box(
        modifier = Modifier
            .height(35.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onSelect),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = fontSize,
            maxLines = 1,
            softWrap = false
        )
    }
}
