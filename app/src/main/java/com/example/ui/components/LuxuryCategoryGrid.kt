package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.FlagshipCyanIndigoBrush
import com.example.ui.theme.FlagshipEmeraldCyanBrush
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.FlagshipGoldAmberBrush
import com.example.ui.theme.FlagshipGoldCyanBrush
import com.example.ui.theme.FlagshipVioletPinkBrush
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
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
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.glassPressScale
import com.example.ui.theme.luminousGlassCard

enum class StudioEffectsCategory(
    val title: String,
    val subtitle: String,
    val testTag: String
) {
    PHOTOS(
        title = "Photos",
        subtitle = "Gallery & HD Photo Backgrounds",
        testTag = "category_card_photos"
    ),
    BANNERS(
        title = "Banners",
        subtitle = "Featured Banner Wallpapers",
        testTag = "category_card_banners"
    ),
    ANIMATIONS(
        title = "Animations",
        subtitle = "Live Ambient & Motion Effects",
        testTag = "category_card_animations"
    ),
    TOUCH_RESPONSES(
        title = "Touch Responses",
        subtitle = "100+ AI & Physics Key-Tap Effects",
        testTag = "category_card_touch_responses"
    ),
    THEMES(
        title = "Themes",
        subtitle = "Complete Luxury Keyboard Themes",
        testTag = "category_card_themes"
    ),
    SPECIAL_EFFECTS(
        title = "Special Effects",
        subtitle = "Curated Signature Touch FX Pack",
        testTag = "category_card_special_effects"
    )
}

@Composable
fun LuxuryStudioCategoryGrid(
    selectedCategory: StudioEffectsCategory?,
    photosBadge: String,
    bannersBadge: String,
    animationsBadge: String,
    touchResponsesBadge: String,
    themesBadge: String,
    onSelectCategory: (StudioEffectsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Photos (Cyan-Violet) & Banners (Luxury Gold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LuxuryCategoryCard(
                category = StudioEffectsCategory.PHOTOS,
                badge = photosBadge,
                icon = Icons.Filled.Collections,
                accentColor = NeonCyan,
                accentBrush = FlagshipCyanIndigoBrush,
                selected = selectedCategory == StudioEffectsCategory.PHOTOS,
                onClick = { onSelectCategory(StudioEffectsCategory.PHOTOS) },
                modifier = Modifier.weight(1f)
            )
            LuxuryCategoryCard(
                category = StudioEffectsCategory.BANNERS,
                badge = bannersBadge,
                icon = Icons.Filled.Wallpaper,
                accentColor = LuxuryGold,
                accentBrush = FlagshipGoldAmberBrush,
                selected = selectedCategory == StudioEffectsCategory.BANNERS,
                onClick = { onSelectCategory(StudioEffectsCategory.BANNERS) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Animations (Violet-Pink) & Touch Responses (Electric Purple-Cyan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LuxuryCategoryCard(
                category = StudioEffectsCategory.ANIMATIONS,
                badge = animationsBadge,
                icon = Icons.Filled.AutoAwesome,
                accentColor = NeonPink,
                accentBrush = FlagshipVioletPinkBrush,
                selected = selectedCategory == StudioEffectsCategory.ANIMATIONS,
                onClick = { onSelectCategory(StudioEffectsCategory.ANIMATIONS) },
                modifier = Modifier.weight(1f)
            )
            LuxuryCategoryCard(
                category = StudioEffectsCategory.TOUCH_RESPONSES,
                badge = touchResponsesBadge,
                icon = Icons.Filled.TouchApp,
                accentColor = ElectricPurple,
                accentBrush = FlagshipCyanIndigoBrush,
                selected = selectedCategory == StudioEffectsCategory.TOUCH_RESPONSES,
                onClick = { onSelectCategory(StudioEffectsCategory.TOUCH_RESPONSES) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: Themes (Full Width Luxury Pack Showcase — Gold + Violet + Cyan)
        LuxuryCategoryCard(
            category = StudioEffectsCategory.THEMES,
            badge = themesBadge,
            icon = Icons.Filled.Palette,
            accentColor = RoyalViolet,
            accentBrush = FlagshipGoldCyanBrush,
            selected = selectedCategory == StudioEffectsCategory.THEMES,
            onClick = { onSelectCategory(StudioEffectsCategory.THEMES) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LuxuryCategoryCard(
    category: StudioEffectsCategory,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    accentBrush: Brush,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 132.dp)
            .glassPressScale(interactionSource)
            .luminousGlassCard(
                shape = cardShape,
                borderBrush = if (selected) accentBrush else FlagshipGlassRimSubtle,
                borderWidth = if (selected) 1.5.dp else 1.dp,
                glowColor = accentColor,
                glowElevation = if (selected) 12.dp else 8.dp,
                surfaceColor = if (selected) GlassCardSelected else GlassCardSurface
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(14.dp)
            .testTag(category.testTag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            CategoryCountBadge(
                text = badge,
                accentColor = accentColor
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = category.title,
                fontFamily = SpaceGroteskFamily,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryCountBadge(
    text: String,
    accentColor: Color
) {
    val (bg, border, fg) = when (accentColor) {
        LuxuryGold -> Triple(PillMutedGoldBg, PillMutedGoldBorder, PillMutedGoldText)
        NeonCyan -> Triple(PillIceBlueBg, PillIceBlueBorder, PillIceBlueText)
        else -> Triple(PillVioletBg, PillVioletBorder, PillVioletText)
    }
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = fg,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(0.9.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
