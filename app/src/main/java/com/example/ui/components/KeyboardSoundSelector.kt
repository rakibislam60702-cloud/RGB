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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ItemClaimState
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.model.KeyboardSettings
import com.example.model.SwitchSoundProfile
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.luminousGlassCard
import kotlin.math.roundToInt

private data class FeaturedSoundOption(
    val profile: SwitchSoundProfile,
    val label: String,
    val tag: String
)

private val FeaturedTypingSounds = listOf(
    FeaturedSoundOption(SwitchSoundProfile.SILENT, "Mute / Off", "settings_sound_silent"),
    FeaturedSoundOption(SwitchSoundProfile.COMPUTER_MECHANICAL, "Computer Mechanical", "settings_sound_pc_mechanical"),
    FeaturedSoundOption(SwitchSoundProfile.CLICKY_BLUE, "Gaming Blue Switch", "settings_sound_gaming_blue"),
    FeaturedSoundOption(SwitchSoundProfile.HOLY_PANDA_THOCK, "Tactile Thock", "settings_sound_tactile_thock"),
    FeaturedSoundOption(SwitchSoundProfile.CREAMY_PEBBLE_POP, "Soft Bubble", "settings_sound_soft_bubble")
)

/**
 * Reusable Typing Sound selector (Mute/Off, Computer Mechanical, Gaming Blue Switch,
 * Tactile Thock, Soft Bubble + full catalog status) with 0–100% Volume slider and
 * Silent-on-Delete toggle.
 */
@Composable
fun KeyboardSoundSelectorWithVolume(
    settings: KeyboardSettings,
    onSelectProfile: (SwitchSoundProfile) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPreviewVolume: (Float) -> Unit,
    onMuteOnDeleteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showProfileList: Boolean = true,
    isEffectiveVip: Boolean = false,
    claimRefreshTick: Int = 0,
    onGetItemClaimState: (String, SectionCategory, Boolean) -> ItemClaimState = { _, cat, sel ->
        defaultItemClaimState(cat, sel, isVip = isEffectiveVip)
    },
    onClaimAndApply: (String, SectionCategory, () -> Unit) -> Unit = { _, _, onUnlocked -> onUnlocked() }
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .luminousGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderBrush = FlagshipGlassRimSubtle,
                borderWidth = 1.dp,
                glowColor = NeonCyan,
                glowElevation = 8.dp,
                surfaceColor = ObsidianSurface
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showProfileList) {
            Text(
                text = "Typing Sound",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FeaturedTypingSounds.forEach { option ->
                    val isSelected = settings.switchSound == option.profile
                    val accent = Color(option.profile.accentHex)
                    if (option.profile == SwitchSoundProfile.SILENT) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) ObsidianSurfaceVariant else GlassCardInner)
                                .border(
                                    width = if (isSelected) 1.3.dp else 1.dp,
                                    brush = if (isSelected) FlagshipCyanMagentaBrush else FlagshipGlassRimSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectProfile(option.profile) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag(option.tag),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = if (isSelected) accent else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = option.label,
                                    color = if (isSelected) NeonCyan else TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = if (isSelected) "Active ✓" else "FREE",
                                color = if (isSelected) NeonEmerald else NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        val soundKey = MonetizationKeys.soundProfileKey(option.profile)
                        val claimState = remember(claimRefreshTick, isSelected, isEffectiveVip, option.profile) {
                            onGetItemClaimState(soundKey, SectionCategory.SOUND_EFFECT, isSelected)
                        }
                        AdClaimableItemCard(
                            title = option.label,
                            subtitle = option.profile.description,
                            claimState = claimState,
                            onWatchAdOrApply = {
                                if (claimState.isUnlocked) {
                                    onSelectProfile(option.profile)
                                } else {
                                    onClaimAndApply(soundKey, SectionCategory.SOUND_EFFECT) {
                                        onSelectProfile(option.profile)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(option.tag),
                            previewSlot = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = option.profile.actuationLabel,
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        SoundVolumeControlBlock(
            volumePercent = settings.soundVolumePercent,
            enabled = settings.switchSound != SwitchSoundProfile.SILENT,
            onVolumeChange = onVolumeChange,
            onPreviewVolume = onPreviewVolume
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GlassCardInner)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .clickable { onMuteOnDeleteChange(!settings.muteSoundOnDelete) }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("sound_toggle_mute_delete"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Silent Delete / Backspace",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Keep cross / delete key silent while typing",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = settings.muteSoundOnDelete,
                onCheckedChange = onMuteOnDeleteChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NeonCyan,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = GlassCardSurface,
                    uncheckedBorderColor = GlassBorderStrong
                )
            )
        }
    }
}

@Composable
fun SoundVolumeControlBlock(
    volumePercent: Float,
    enabled: Boolean,
    onVolumeChange: (Float) -> Unit,
    onPreviewVolume: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.VolumeUp,
                    contentDescription = null,
                    tint = if (enabled) NeonAmber else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sound Volume",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = "${volumePercent.roundToInt()}%",
                color = if (enabled) NeonAmber else TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("sound_volume_percent_label")
            )
        }

        Slider(
            value = volumePercent.coerceIn(0f, 100f),
            onValueChange = { newVal -> onVolumeChange(newVal.coerceIn(0f, 100f)) },
            onValueChangeFinished = {
                if (enabled) {
                    onPreviewVolume(volumePercent.coerceIn(0f, 100f))
                }
            },
            valueRange = 0f..100f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slider_sound_volume"),
            colors = SliderDefaults.colors(
                thumbColor = NeonAmber,
                activeTrackColor = NeonAmber,
                inactiveTrackColor = GlassBorderStrong
            )
        )
    }
}
