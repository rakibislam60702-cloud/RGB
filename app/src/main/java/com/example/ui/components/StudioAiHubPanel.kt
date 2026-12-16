package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.BanglaRomanShayariCatalog
import com.example.engine.DualShayariEntry
import com.example.engine.FontLanguageMode
import com.example.engine.GeneratedShayariResult
import com.example.engine.KeyboardFontOption
import com.example.engine.PoetryQuotesCatalog
import com.example.engine.ShayariCategory
import com.example.engine.ShayariVariation
import com.example.engine.ShayariVault
import com.example.engine.StylishFontEngine
import com.example.model.LanguageCatalog
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.FlagshipVioletCyanBrush
import com.example.ui.theme.FlagshipVioletPinkBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonVioletContainer
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.PillIceBlueBg
import com.example.ui.theme.PillIceBlueBorder
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StudioAiHubPanel(
    height: Dp,
    activeLanguageId: String = "en",
    onInsertText: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var useRomanized by remember(activeLanguageId) {
        mutableStateOf(activeLanguageId == LanguageCatalog.BANGLISH_ID)
    }
    var usePoetryEnglish by remember(activeLanguageId) {
        mutableStateOf(activeLanguageId == LanguageCatalog.ENGLISH_ID)
    }
    var selectedPoetryCategoryId by remember {
        mutableStateOf<String?>(PoetryQuotesCatalog.categories.first().id)
    }
    var selectedSectionId by remember {
        mutableStateOf(BanglaRomanShayariCatalog.sections.first().id)
    }
    var useQuickReplyTab by remember { mutableStateOf(false) }
    var topicInput by remember { mutableStateOf("") }
    var generationCounter by remember { mutableIntStateOf(0) }
    var generatedResult by remember { mutableStateOf<GeneratedShayariResult?>(null) }
    var expandedCardKey by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(selectedPoetryCategoryId, selectedSectionId, useQuickReplyTab, generatedResult) {
        listState.scrollToItem(0)
    }

    val activePoetryCategory = remember(selectedPoetryCategoryId) {
        PoetryQuotesCatalog.categories.firstOrNull { it.id == selectedPoetryCategoryId }
    }
    val activeSection = remember(selectedSectionId) {
        BanglaRomanShayariCatalog.sections.firstOrNull { it.id == selectedSectionId }
            ?: BanglaRomanShayariCatalog.sections.first()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(264.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(GlassCardSurface)
            .border(
                width = 1.dp,
                brush = FlagshipVioletCyanBrush,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(8.dp)
            .testTag("studio_ai_hub_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Compact Topic Input Bar + "Generate ✨" button + Return to Keyboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GlassCardInner)
                    .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (topicInput.isEmpty()) {
                    Text(
                        text = stringResource(R.string.ai_hub_topic_hint),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = topicInput,
                    onValueChange = { if (it.length <= 28) topicInput = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.sp,
                        color = TextPrimary
                    ),
                    cursorBrush = SolidColor(NeonCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_ai_topic_input")
                )
            }

            RoyalIndigoActionButton(
                onClick = {
                    generationCounter += 1
                    generatedResult = ShayariVault.generatePoeticShayaris(topicInput, generationCounter)
                    expandedCardKey = null
                },
                emphasized = true,
                shape = RoundedCornerShape(10.dp),
                horizontalPadding = 10.dp,
                verticalPadding = 6.dp,
                modifier = Modifier
                    .height(34.dp)
                    .testTag("studio_ai_generate_btn")
            ) {
                Text(
                    text = stringResource(R.string.ai_hub_generate_btn),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PillIceBlueText,
                    maxLines = 1,
                    softWrap = false
                )
            }

            RoyalIndigoActionButton(
                onClick = onClose,
                shape = RoundedCornerShape(10.dp),
                horizontalPadding = 9.dp,
                verticalPadding = 6.dp,
                modifier = Modifier
                    .height(34.dp)
                    .testTag("studio_ai_hub_close")
            ) {
                Text(
                    text = "⌨",
                    fontSize = 14.sp,
                    color = ActionTextSoftWhite
                )
            }
        }

        // Row 2: 7 Curated Poetry & Quotes Categories + 7 Dual Shayari Sections + Quick Reply Tab
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(PoetryQuotesCatalog.categories, key = { "pq_${it.id}" }) { category ->
                val isSelected = generatedResult == null && !useQuickReplyTab && selectedPoetryCategoryId == category.id
                val accent = Color(category.accentHex)
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.18f) else GlassCardInner
                        )
                        .border(
                            width = if (isSelected) 1.3.dp else 1.dp,
                            color = if (isSelected) accent else GlassBorder,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            selectedPoetryCategoryId = category.id
                            useQuickReplyTab = false
                            generatedResult = null
                            expandedCardKey = null
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("studio_ai_poetry_tab_${category.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${category.emoji} ${category.englishTitle}",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            items(BanglaRomanShayariCatalog.sections, key = { it.id }) { section ->
                val isSelected = generatedResult == null && !useQuickReplyTab && selectedPoetryCategoryId == null && section.id == selectedSectionId
                val accent = Color(BanglaRomanShayariCatalog.sectionAccentHex(section.id))
                val emoji = BanglaRomanShayariCatalog.sectionEmoji(section.id)
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.16f) else GlassCardInner
                        )
                        .border(
                            width = if (isSelected) 1.25.dp else 1.dp,
                            color = if (isSelected) accent else GlassBorder,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            selectedPoetryCategoryId = null
                            selectedSectionId = section.id
                            useQuickReplyTab = false
                            generatedResult = null
                            expandedCardKey = null
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("studio_ai_tab_${section.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$emoji ${section.title} (${section.items.size})",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            item(key = ShayariCategory.QUICK_REPLY.id) {
                val quickCat = ShayariCategory.QUICK_REPLY
                val isSelected = generatedResult == null && useQuickReplyTab
                val accent = Color(quickCat.accentHex)
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.16f) else GlassCardInner
                        )
                        .border(
                            width = if (isSelected) 1.25.dp else 1.dp,
                            color = if (isSelected) accent else GlassBorder,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            selectedPoetryCategoryId = null
                            useQuickReplyTab = true
                            generatedResult = null
                            expandedCardKey = null
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("studio_ai_tab_${quickCat.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${quickCat.emoji} ${quickCat.tabTitle}",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Row 3: Dual Script Toggle (বাংলা / Romanized) + Quick Topic Pills OR Active Generated Banner
        val activeGen = generatedResult
        if (activeGen != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeonCyanContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (activeGen.usedFallbackTheme) {
                        "✨ কিউরেটেড থিম: ${activeGen.resolvedTopic}"
                    } else {
                        "✨ বিষয়: ${activeGen.resolvedTopic} (৪টি শায়ারি)"
                    },
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.ai_hub_back_to_vault),
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonMagenta,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable {
                            generatedResult = null
                            expandedCardKey = null
                        }
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!useQuickReplyTab) {
                    if (activePoetryCategory != null) {
                        item(key = "poetry_lang_mode_switcher") {
                            Row(
                                modifier = Modifier
                                    .height(25.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GlassCardInner)
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(999.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bnSelected = !usePoetryEnglish
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (bnSelected) NeonCyan else Color.Transparent)
                                        .clickable {
                                            usePoetryEnglish = false
                                            expandedCardKey = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("studio_ai_poetry_lang_bn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "বাংলা",
                                        fontFamily = NotoSansBengaliFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bnSelected) OnNeonCyan else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                val enSelected = usePoetryEnglish
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (enSelected) NeonCyan else Color.Transparent)
                                        .clickable {
                                            usePoetryEnglish = true
                                            expandedCardKey = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("studio_ai_poetry_lang_en"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "English",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (enSelected) OnNeonCyan else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "script_mode_switcher") {
                            Row(
                                modifier = Modifier
                                    .height(25.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GlassCardInner)
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(999.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bnSelected = !useRomanized
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (bnSelected) NeonCyan else Color.Transparent)
                                        .clickable {
                                            useRomanized = false
                                            expandedCardKey = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("studio_ai_mode_bangla"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "বাংলা",
                                        fontFamily = NotoSansBengaliFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bnSelected) OnNeonCyan else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                val rmSelected = useRomanized
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (rmSelected) NeonCyan else Color.Transparent)
                                        .clickable {
                                            useRomanized = true
                                            expandedCardKey = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("studio_ai_mode_roman"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Roman",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rmSelected) OnNeonCyan else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                items(ShayariVault.quickTopicSuggestions, key = { it }) { topic ->
                    Box(
                        modifier = Modifier
                            .height(25.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(PillIceBlueBg)
                            .border(1.dp, PillIceBlueBorder, RoundedCornerShape(999.dp))
                            .clickable {
                                topicInput = topic
                                generationCounter += 1
                                generatedResult = ShayariVault.generatePoeticShayaris(topic, generationCounter)
                                expandedCardKey = null
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("studio_ai_quick_topic_$topic"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✨ $topic",
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PillIceBlueText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Scrollable Shayari Cards (Generated, Quick Reply, or 1000-entry Dual Catalog)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (activeGen != null) {
                itemsIndexed(
                    items = activeGen.lines,
                    key = { idx, line -> "gen_${activeGen.resolvedTopic}_${idx}_${line.hashCode()}" }
                ) { idx, line ->
                    val cardKey = "gen_${activeGen.resolvedTopic}_$idx"
                    val isExpanded = expandedCardKey == cardKey
                    val variations = remember(line) {
                        ShayariVault.buildVariations(line, ShayariCategory.ROMANTIC)
                    }
                    StudioShayariCard(
                        primaryText = line,
                        secondaryHint = null,
                        accentColor = Color(ShayariCategory.ROMANTIC.accentHex),
                        isExpanded = isExpanded,
                        variations = variations,
                        cardTestTag = "studio_ai_card_$idx",
                        tagPrefix = "studio_ai_variation_${idx}",
                        onToggleExpand = {
                            expandedCardKey = if (isExpanded) null else cardKey
                        },
                        onInsertPrimary = {
                            onInsertText(line)
                            expandedCardKey = null
                        },
                        onSelectVariation = { out ->
                            onInsertText(out)
                            expandedCardKey = null
                        }
                    )
                }
            } else if (useQuickReplyTab) {
                val quickLines = ShayariVault.linesForCategory(ShayariCategory.QUICK_REPLY)
                itemsIndexed(
                    items = quickLines,
                    key = { idx, line -> "qr_${idx}_${line.hashCode()}" }
                ) { idx, line ->
                    val cardKey = "qr_$idx"
                    val isExpanded = expandedCardKey == cardKey
                    val variations = remember(line) {
                        ShayariVault.buildVariations(line, ShayariCategory.QUICK_REPLY)
                    }
                    StudioShayariCard(
                        primaryText = line,
                        secondaryHint = null,
                        accentColor = Color(ShayariCategory.QUICK_REPLY.accentHex),
                        isExpanded = isExpanded,
                        variations = variations,
                        cardTestTag = "studio_ai_card_$idx",
                        tagPrefix = "studio_ai_variation_${idx}",
                        onToggleExpand = {
                            expandedCardKey = if (isExpanded) null else cardKey
                        },
                        onInsertPrimary = {
                            onInsertText(line)
                            expandedCardKey = null
                        },
                        onSelectVariation = { out ->
                            onInsertText(out)
                            expandedCardKey = null
                        }
                    )
                }
            } else if (activePoetryCategory != null) {
                val accentColor = Color(activePoetryCategory.accentHex)
                itemsIndexed(
                    items = activePoetryCategory.items,
                    key = { _, entry -> "pq_${entry.id}" }
                ) { idx, entry ->
                    val cardKey = "pq_${entry.id}"
                    val isExpanded = expandedCardKey == cardKey
                    val primaryLine = remember(entry.id, usePoetryEnglish) {
                        entry.textForEnglish(usePoetryEnglish)
                    }
                    val alternateLine = remember(entry.id, usePoetryEnglish) {
                        entry.textForEnglish(!usePoetryEnglish)
                    }
                    val variations = remember(entry.id, usePoetryEnglish) {
                        listOf(
                            ShayariVariation("Insert বাংলা", entry.bengaliText),
                            ShayariVariation("Insert English", entry.englishText)
                        )
                    }
                    StudioShayariCard(
                        primaryText = primaryLine,
                        secondaryHint = alternateLine,
                        accentColor = accentColor,
                        isExpanded = isExpanded,
                        variations = variations,
                        cardTestTag = "studio_ai_card_$idx",
                        tagPrefix = "studio_ai_variation_${idx}",
                        onToggleExpand = {
                            expandedCardKey = if (isExpanded) null else cardKey
                        },
                        onInsertPrimary = {
                            onInsertText(primaryLine)
                            expandedCardKey = null
                        },
                        onSelectVariation = { out ->
                            onInsertText(out)
                            expandedCardKey = null
                        }
                    )
                }
            } else {
                val accentColor = Color(BanglaRomanShayariCatalog.sectionAccentHex(activeSection.id))
                val mappedCategory = BanglaRomanShayariCatalog.toShayariCategory(activeSection.id)
                itemsIndexed(
                    items = activeSection.items,
                    key = { _, entry -> "dual_${entry.id}" }
                ) { idx, entry ->
                    val cardKey = "dual_${entry.id}"
                    val isExpanded = expandedCardKey == cardKey
                    val primaryLine = remember(entry.id, useRomanized) {
                        entry.getTextByMode(useRomanized)
                    }
                    val alternateLine = remember(entry.id, useRomanized) {
                        entry.getTextByMode(!useRomanized)
                    }
                    val variations = remember(entry.id, useRomanized) {
                        buildDualVariations(
                            entry = entry,
                            useRomanized = useRomanized,
                            mappedCategory = mappedCategory
                        )
                    }
                    StudioShayariCard(
                        primaryText = primaryLine,
                        secondaryHint = alternateLine,
                        accentColor = accentColor,
                        isExpanded = isExpanded,
                        variations = variations,
                        cardTestTag = "studio_ai_card_$idx",
                        tagPrefix = "studio_ai_variation_${idx}",
                        onToggleExpand = {
                            expandedCardKey = if (isExpanded) null else cardKey
                        },
                        onInsertPrimary = {
                            onInsertText(primaryLine)
                            expandedCardKey = null
                        },
                        onSelectVariation = { out ->
                            onInsertText(out)
                            expandedCardKey = null
                        }
                    )
                }
            }
        }
    }
}

private fun buildDualVariations(
    entry: DualShayariEntry,
    useRomanized: Boolean,
    mappedCategory: ShayariCategory
): List<ShayariVariation> {
    val activeText = entry.getTextByMode(useRomanized)
    val alternateText = entry.getTextByMode(!useRomanized)
    val baseVariations = ShayariVault.buildVariations(activeText, mappedCategory)
    val shortChip = baseVariations.firstOrNull { it.chipLabel == "সংক্ষিপ্ত রূপ" }
        ?: ShayariVariation("সংক্ষিপ্ত রূপ", activeText)
    val emojiChip = baseVariations.firstOrNull { it.chipLabel == "ইমোজি স্টাইল" }
        ?: ShayariVariation("ইমোজি স্টাইল", activeText)
    val crossScriptLabel = if (useRomanized) "বাংলায় পাঠান" else "Roman পাঠান"
    return listOf(
        shortChip,
        emojiChip,
        ShayariVariation(crossScriptLabel, alternateText),
        ShayariVariation("সরাসরি পাঠান", activeText)
    )
}

@Composable
private fun StudioShayariCard(
    primaryText: String,
    secondaryHint: String?,
    accentColor: Color,
    isExpanded: Boolean,
    variations: List<ShayariVariation>,
    cardTestTag: String,
    tagPrefix: String,
    onToggleExpand: () -> Unit,
    onInsertPrimary: () -> Unit,
    onSelectVariation: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isExpanded) GlassCardSelected else GlassCardInner)
            .border(
                width = if (isExpanded) 1.25.dp else 1.dp,
                color = if (isExpanded) accentColor.copy(alpha = 0.75f) else GlassBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag(cardTestTag),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = primaryText,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(NeonCyanContainer, NeonVioletContainer)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(onClick = onInsertPrimary)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("${cardTestTag}_insert"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Insert",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (!secondaryHint.isNullOrBlank()) {
            Text(
                text = secondaryHint,
                fontFamily = NotoSansBengaliFamily,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                color = TextMuted,
                maxLines = if (isExpanded) 3 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                variations.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEachIndexed { colIdx, variation ->
                            val isDirectSend = variation.chipLabel == "সরাসরি পাঠান"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isDirectSend) {
                                            FlagshipVioletPinkBrush
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(NeonCyanContainer, NeonVioletContainer)
                                            )
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isDirectSend) Color.Transparent else NeonCyan.copy(alpha = 0.40f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectVariation(variation.text) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("${tagPrefix}_${colIdx}_${variation.chipLabel}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = variation.chipLabel,
                                    fontFamily = NotoSansBengaliFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDirectSend) Color.White else NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioStylishFontPanel(
    activeLanguageId: String,
    activeEnglishFontId: String,
    activeBengaliFontId: String,
    height: Dp,
    onSelectFont: (KeyboardFontOption) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabLang by remember(activeLanguageId) {
        mutableStateOf(
            if (activeLanguageId == "bn") FontLanguageMode.BENGALI else FontLanguageMode.ENGLISH
        )
    }
    val visibleFonts = remember(selectedTabLang) {
        if (selectedTabLang == FontLanguageMode.BENGALI) {
            StylishFontEngine.BENGALI_FONTS
        } else {
            StylishFontEngine.ENGLISH_FONTS
        }
    }
    val activeSelectedId = if (selectedTabLang == FontLanguageMode.BENGALI) {
        activeBengaliFontId
    } else {
        activeEnglishFontId
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(GlassCardSurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(10.dp)
            .testTag("studio_fonts_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (selectedTabLang == FontLanguageMode.BENGALI) "বাংলা ফন্ট (${visibleFonts.size})"
                    else "English Fonts (${visibleFonts.size})",
                    fontFamily = if (selectedTabLang == FontLanguageMode.BENGALI) NotoSansBengaliFamily else FontFamily.Default,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(GlassCardInner)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(999.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val enSelected = selectedTabLang == FontLanguageMode.ENGLISH
                    Text(
                        text = "EN (${StylishFontEngine.ENGLISH_FONTS.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enSelected) OnNeonCyan else TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (enSelected) NeonCyan else Color.Transparent)
                            .clickable { selectedTabLang = FontLanguageMode.ENGLISH }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("studio_fonts_tab_en")
                    )
                    val bnSelected = selectedTabLang == FontLanguageMode.BENGALI
                    Text(
                        text = "বাংলা (${StylishFontEngine.BENGALI_FONTS.size})",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (bnSelected) OnNeonCyan else TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (bnSelected) NeonCyan else Color.Transparent)
                            .clickable { selectedTabLang = FontLanguageMode.BENGALI }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("studio_fonts_tab_bn")
                    )
                }
            }
            Text(
                text = "⌨",
                fontSize = 14.sp,
                color = TextPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GlassCardInner)
                    .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("studio_fonts_close")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(visibleFonts.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    pair.forEach { option ->
                        val selected = option.id == activeSelectedId
                        val fontFamily = remember(option.id) {
                            StylishFontEngine.resolveComposeFontFamily(option)
                        }
                        val styledSample = remember(option.id) {
                            if (option.prefix.isNotEmpty() || option.suffix.isNotEmpty()) {
                                "${option.prefix}${option.previewSample}${option.suffix}"
                            } else {
                                option.previewSample
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) GlassCardSelected else GlassCardInner)
                                .border(
                                    width = if (selected) 1.3.dp else 1.dp,
                                    color = if (selected) NeonCyan else ObsidianBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectFont(option) }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                                .testTag("studio_font_${option.id}"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    fontFamily = if (option.languageMode == FontLanguageMode.BENGALI) NotoSansBengaliFamily else FontFamily.Default,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) NeonCyan else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = option.categoryBadge,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) NeonCyan else TextMuted,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = styledSample,
                                fontFamily = fontFamily,
                                fontWeight = if (option.isBoldWeight) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (option.skewX < -0.08f) FontStyle.Italic else FontStyle.Normal,
                                letterSpacing = if (option.letterSpacingEm > 0f) (option.letterSpacingEm * 13f).sp else 0.sp,
                                fontSize = 13.sp,
                                color = if (selected) NeonCyan else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
