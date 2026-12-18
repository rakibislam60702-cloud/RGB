package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.BannerPresetCatalog
import com.example.data.ComboThemePreset
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.engine.RgbLightingEngine
import com.example.model.KeyboardSettings
import com.example.model.KeycapStyle
import com.example.model.RgbEffect
import com.example.model.RgbPalette
import com.example.model.TouchTypingEffect
import com.example.ui.theme.FlagshipCyanMagentaBrush
import com.example.ui.theme.FlagshipGlassRimSubtle
import com.example.ui.theme.FlagshipGoldCyanBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassCardInner
import com.example.ui.theme.GlassCardSelected
import com.example.ui.theme.GlassDialogSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonAmberContainer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMagentaContainer
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ActionTextSoftWhite
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnNeonCyan
import com.example.ui.theme.PillIceBlueText
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigoActionButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeBuiltInPhotoBackdrop
import com.example.ui.theme.VipSatinPrimaryButton
import com.example.ui.theme.luminousGlassCard
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toDeckColor
import com.example.ui.theme.toKeyColor
import com.example.ui.theme.toSpecialKeyColor
import com.example.ui.theme.toSpecialTextColor
import com.example.ui.theme.toTextColor
import androidx.compose.ui.graphics.luminance
import java.io.File

@Immutable
data class CustomizerTarget(
    val title: String,
    val subtitle: String,
    val badge: String,
    val bannerPresetId: String? = null,
    val combo: ComboThemePreset? = null,
    val effect: RgbEffect,
    val touchEffect: TouchTypingEffect,
    val palette: RgbPalette,
    val previewColors: List<Long> = emptyList(),
    val remoteImageUrl: String? = null,
    val allowBackdropSwitch: Boolean = false,
    val forceDefaultBlackBackdrop: Boolean = false,
    val isLocked: Boolean = false
)

private val previewRow1 = listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P")
private val previewRow1Digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val previewRow2 = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L")
private val previewRow3 = listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫")

/**
 * Rich Gboard-style full mini-keyboard preview showing:
 * - Top Toolbar Strip (`Rakib official`, 😊, 📋, Aa, 🎙️, ⚙️, ✨ AI)
 * - 6dp rounded keycaps with 2dp soft drop shadow, 0.22f translucent frosted glass over photos,
 *   #22252A / #1A1D22 charcoal on Default Black, 0.8dp thin outline when Key borders ON,
 *   1-0 top-right micro-digits on QWERTY top row, and Gboard blue circle Enter key.
 */
@Composable
fun FullMiniKeyboardPreview(
    settings: KeyboardSettings,
    timeSec: Float,
    customPhotoTheme: CustomPhotoTheme? = null,
    overrideBannerPresetId: String? = null,
    overrideRemoteImageUrl: String? = null,
    overrideGradientColors: List<Long>? = null,
    overrideCustomBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    overrideDimAlpha: Float? = null,
    overrideEffect: RgbEffect = settings.effect,
    overrideTouchEffect: TouchTypingEffect = settings.touchEffect,
    overridePalette: RgbPalette = settings.palette,
    showKeyBorders: Boolean = settings.showKeyBorders,
    forceDefaultBlack: Boolean = false,
    isInteractive: Boolean = false,
    compact: Boolean = false,
    externalTapTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var lastTapRowCol by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastTapTimeSec by remember { mutableFloatStateOf(-10f) }
    LaunchedEffect(externalTapTrigger) {
        if (externalTapTrigger > 0) {
            lastTapRowCol = 1 to 4
            lastTapTimeSec = timeSec
        }
    }
    val tapAgeSec = if (lastTapRowCol != null) (timeSec - lastTapTimeSec).coerceAtLeast(0f) else null

    val effectiveSettings = remember(settings, overrideEffect, overrideTouchEffect, overridePalette, showKeyBorders) {
        settings.copy(
            effect = overrideEffect,
            touchEffect = overrideTouchEffect,
            palette = overridePalette,
            showKeyBorders = showKeyBorders
        )
    }

    val activeKbTheme = remember(customPhotoTheme?.keyboardThemeId, forceDefaultBlack) {
        if (forceDefaultBlack) null else KeyboardThemesCatalog.findById(customPhotoTheme?.keyboardThemeId)
    }

    val resolvedPresetId = when {
        forceDefaultBlack -> null
        activeKbTheme != null -> null
        overrideCustomBitmap != null -> null
        !overrideBannerPresetId.isNullOrBlank() -> overrideBannerPresetId
        customPhotoTheme?.hasPreset == true -> customPhotoTheme.presetId
        else -> null
    }
    val bannerPreset = remember(resolvedPresetId) { BannerPresetCatalog.findById(resolvedPresetId) }

    val customFileBitmap = remember(customPhotoTheme?.cacheKey, resolvedPresetId, forceDefaultBlack, overrideCustomBitmap, activeKbTheme) {
        when {
            forceDefaultBlack || resolvedPresetId != null || activeKbTheme != null -> null
            overrideCustomBitmap != null -> overrideCustomBitmap
            else -> {
                val path = customPhotoTheme?.photoPath
                if (!path.isNullOrBlank() && File(path).exists()) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                    }.getOrNull()
                } else null
            }
        }
    }

    val cornerShape = RoundedCornerShape(if (compact) 12.dp else 18.dp)
    val keyCornerDp = if (compact) 4.dp else 8.dp
    val keyCorner = RoundedCornerShape(keyCornerDp)
    val keyHeight: Dp = if (compact) 21.dp else 33.dp
    val rowGap: Dp = if (compact) 3.dp else 5.5.dp
    val keyGap: Dp = if (compact) 2.5.dp else 4.dp
    val fontSize = if (compact) 8.5.sp else 12.5.sp
    val topBarHeight: Dp = if (compact) 18.dp else 28.dp

    val hasAnyBackgroundArt = !forceDefaultBlack && (
        activeKbTheme != null ||
            bannerPreset != null ||
            customFileBitmap != null ||
            !overrideRemoteImageUrl.isNullOrBlank() ||
            !overrideGradientColors.isNullOrEmpty()
        )
    val dimAlpha = (overrideDimAlpha ?: customPhotoTheme?.dimAlpha ?: CustomBackgroundManager.DEFAULT_DIM_ALPHA)
        .coerceIn(CustomBackgroundManager.MIN_DIM_ALPHA, CustomBackgroundManager.MAX_DIM_ALPHA)

    val gradientBrush = remember(overrideGradientColors, bannerPreset) {
        val cols = overrideGradientColors?.takeIf { it.size >= 2 }
            ?: bannerPreset?.previewColors?.takeIf { it.size >= 2 }
            ?: listOf(0xFF101520, 0xFF0A0D14)
        Brush.linearGradient(cols.map { Color(it) })
    }

    val perimeterColors = remember(timeSec, effectiveSettings) {
        RgbLightingEngine.computeBarColors(timeSec, effectiveSettings, stops = 5)
    }

    val glassRimBrush = remember {
        Brush.verticalGradient(listOf(Color(0x78E2E8F0), Color(0x78E2E8F0)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .background(activeKbTheme?.toDeckColor() ?: Color(0xFF1F2024))
            .border(
                width = 0.85.dp,
                brush = when {
                    overrideEffect != RgbEffect.NORMAL_DEFAULT -> Brush.horizontalGradient(perimeterColors)
                    activeKbTheme != null -> {
                        val b = activeKbTheme.toBorderColor()
                        val col = if (b.alpha > 0.02f) b else activeKbTheme.toAccentColor().copy(alpha = 0.65f)
                        Brush.horizontalGradient(listOf(col, activeKbTheme.toAccentColor()))
                    }
                    else -> Brush.verticalGradient(listOf(Color(0xFF2D2E35), Color(0xFF232429)))
                },
                shape = cornerShape
            )
    ) {
            // Backdrop Layer: KeyboardThemeItem / Photo / Banner / Gradient / Material You Slate
        when {
            forceDefaultBlack -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF1F2024))
                )
            }
            activeKbTheme != null -> {
                ThemeBuiltInPhotoBackdrop(
                    theme = activeKbTheme,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(activeKbTheme.toDeckColor())
                )
            }
            customFileBitmap != null -> {
                Image(
                    bitmap = customFileBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF080A10).copy(alpha = dimAlpha))
                )
            }
            !overrideRemoteImageUrl.isNullOrBlank() -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(gradientBrush)
                )
                AsyncImage(
                    model = overrideRemoteImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF080A10).copy(alpha = dimAlpha))
                )
            }
            bannerPreset?.drawableRes != null -> {
                Image(
                    painter = painterResource(id = bannerPreset.drawableRes),
                    contentDescription = bannerPreset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF080A10).copy(alpha = dimAlpha))
                )
            }
            bannerPreset != null -> {
                val proceduralBitmap = remember(bannerPreset.id) {
                    CustomBackgroundManager.getInstance(context).renderProceduralPresetBitmap(
                        presetId = bannerPreset.id,
                        w = 480,
                        h = 240
                    )
                }
                Image(
                    bitmap = proceduralBitmap.asImageBitmap(),
                    contentDescription = bannerPreset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF080A10).copy(alpha = dimAlpha))
                )
            }
            !overrideGradientColors.isNullOrEmpty() -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(gradientBrush)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF080A10).copy(alpha = dimAlpha))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            // 1. Obsidian Glass Top Toolbar Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (hasAnyBackgroundArt) Color(0x550B0D21) else Color(0xFF0B0D21)
                    )
                    .padding(horizontal = if (compact) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rakib official",
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    maxLines = 1
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "😊", fontSize = if (compact) 8.sp else 11.sp)
                    Text(text = "🎭", fontSize = if (compact) 8.sp else 11.sp)
                    Text(text = "📋", fontSize = if (compact) 8.sp else 11.sp)
                    Text(text = "🎙️", fontSize = if (compact) 8.sp else 11.sp)
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(if (compact) 10.dp else 13.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFFEC4899))))
                            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlowingFeatherGlyphIcon(
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                    }
                }
            }

            // 2. Letter Rows 1..3 (Authentic Gboard keycaps + 2dp shadow + 1-0 micro-digits on Row 1)
            listOf(previewRow1, previewRow2, previewRow3).forEachIndexed { rowIdx, keys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    if (rowIdx == 1 && !compact) {
                        Spacer(modifier = Modifier.weight(0.35f))
                    }
                    keys.forEachIndexed { colIdx, label ->
                        val isWideMod = label == "⇧" || label == "⌫"
                        val nx = (colIdx + 0.5f) / keys.size.toFloat()
                        val ny = (rowIdx + 0.5f) / 4f
                        val ambientCol = if (overrideEffect != RgbEffect.NORMAL_DEFAULT) {
                            RgbLightingEngine.computeKeyColor(
                                nx = nx,
                                ny = ny,
                                keyHash = rowIdx * 31 + colIdx * 17,
                                timeSec = timeSec,
                                settings = effectiveSettings,
                                ripples = emptyList(),
                                isPressed = false,
                                keyLabel = label
                            )
                        } else Color.Transparent

                        val touchCol = RgbLightingEngine.computeTouchPreviewColor(
                            touchEffect = overrideTouchEffect,
                            nx = nx,
                            ny = ny,
                            row = rowIdx,
                            col = colIdx,
                            rows = 4,
                            cols = keys.size,
                            timeSec = timeSec,
                            palette = overridePalette,
                            glowIntensity = effectiveSettings.glowIntensity,
                            explicitTap = lastTapRowCol,
                            explicitTapAgeSec = tapAgeSec
                        )

                        val isKeyLit = touchCol.alpha > 0.08f
                        val hasAmbient = ambientCol.alpha > 0.05f
                        val isGlassTheme = activeKbTheme?.isGlassEffect == true
                        val useFrostedGlass = hasAnyBackgroundArt && (activeKbTheme == null || isGlassTheme)
                        val keyFillBrush = when {
                            isKeyLit -> Brush.verticalGradient(
                                listOf(
                                    touchCol.copy(alpha = (touchCol.alpha * 0.90f).coerceIn(0.42f, 0.96f)),
                                    touchCol.copy(alpha = (touchCol.alpha * 0.72f).coerceIn(0.32f, 0.86f))
                                )
                            )
                            hasAmbient && effectiveSettings.keycapStyle == KeycapStyle.PUDDING ->
                                Brush.verticalGradient(listOf(ambientCol.copy(alpha = 0.44f), Color(0x1CFFFFFF)))
                            hasAmbient -> Brush.verticalGradient(listOf(ambientCol.copy(alpha = 0.36f), Color(0x16FFFFFF)))
                            useFrostedGlass -> if (showKeyBorders) {
                                Brush.verticalGradient(listOf(Color(0x471E2235), Color(0x33141826)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0x2B1E2235), Color(0x1C141826)))
                            }
                            activeKbTheme != null && isWideMod -> {
                                val c = activeKbTheme.toSpecialKeyColor()
                                Brush.verticalGradient(listOf(c, c))
                            }
                            activeKbTheme != null -> {
                                val c = activeKbTheme.toKeyColor()
                                Brush.verticalGradient(listOf(c, c))
                            }
                            isWideMod -> Brush.verticalGradient(listOf(Color(0xFF2B2C30), Color(0xFF2B2C30)))
                            else -> Brush.verticalGradient(listOf(Color(0xFF36373B), Color(0xFF36373B)))
                        }
                        val customBorderBrush = when {
                            isKeyLit && showKeyBorders -> Brush.verticalGradient(listOf(touchCol, touchCol))
                            hasAmbient && showKeyBorders -> Brush.verticalGradient(listOf(ambientCol, ambientCol.copy(alpha = 0.72f)))
                            useFrostedGlass && showKeyBorders -> glassRimBrush
                            useFrostedGlass -> null
                            activeKbTheme != null && activeKbTheme.toBorderColor().alpha > 0.01f && showKeyBorders -> {
                                val b = activeKbTheme.toBorderColor()
                                Brush.verticalGradient(listOf(b, b))
                            }
                            activeKbTheme != null -> null
                            else -> null
                        }
                        val showDropShadow = isKeyLit
                        val keyForeground = when {
                            hasAmbient || isKeyLit || activeKbTheme == null || isGlassTheme -> Color.White
                            isWideMod -> activeKbTheme.toSpecialTextColor()
                            else -> activeKbTheme.toTextColor()
                        }
                        val subHintForeground = when {
                            activeKbTheme != null && !hasAmbient && !isGlassTheme -> activeKbTheme.toTextColor()
                            else -> Color(0xE6FFFFFF)
                        }

                        val isExplicitTappedKey = lastTapRowCol == (rowIdx to colIdx) && tapAgeSec != null && tapAgeSec in 0f..0.46f
                        val keyDeformModifier = if (isExplicitTappedKey && tapAgeSec != null) {
                            when (overrideTouchEffect.visualStyle) {
                                com.example.model.TouchEffectVisualStyle.SOFT_SPRING -> {
                                    val t = (tapAgeSec / 0.36f).coerceIn(0f, 1f)
                                    val s = (1f - 0.10f * kotlin.math.exp(-6.2f * t) * kotlin.math.cos(11.5f * t)).coerceIn(0.88f, 1.05f)
                                    Modifier.graphicsLayer(scaleX = s, scaleY = s)
                                }
                                com.example.model.TouchEffectVisualStyle.LIQUID_GLASS_PRESS -> {
                                    val t = (tapAgeSec / 0.28f).coerceIn(0f, 1f)
                                    val s = if (t < 0.25f) 0.94f else 0.94f + 0.06f * ((t - 0.25f) / 0.75f)
                                    Modifier.graphicsLayer(scaleX = s, scaleY = s)
                                }
                                com.example.model.TouchEffectVisualStyle.JELLY_FLEX -> {
                                    val t = (tapAgeSec / 0.44f).coerceIn(0f, 1f)
                                    val env = kotlin.math.exp(-5.4f * t)
                                    val wave = kotlin.math.cos(14f * t)
                                    Modifier.graphicsLayer(
                                        scaleX = (1f + 0.07f * env * wave).coerceIn(0.90f, 1.10f),
                                        scaleY = (1f - 0.12f * env * wave).coerceIn(0.85f, 1.10f)
                                    )
                                }
                                else -> Modifier
                            }
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .weight(if (isWideMod) 1.45f else 1f)
                                .height(keyHeight)
                                .then(keyDeformModifier)
                                .then(
                                    if (showDropShadow && !compact) {
                                        Modifier.shadow(
                                            elevation = 2.dp,
                                            shape = keyCorner,
                                            clip = false,
                                            ambientColor = Color(0x40000000),
                                            spotColor = Color(0x40000000)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(keyCorner)
                                .background(keyFillBrush)
                                .then(
                                    if (customBorderBrush != null) {
                                        Modifier.border(
                                            width = if (isKeyLit) 1.3.dp else 0.8.dp,
                                            brush = customBorderBrush,
                                            shape = keyCorner
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            lastTapRowCol = rowIdx to colIdx
                                            lastTapTimeSec = timeSec
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (rowIdx == 0 && colIdx < previewRow1Digits.size && !compact) {
                                Text(
                                    text = previewRow1Digits[colIdx],
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = TextStyle.Default,
                                    color = subHintForeground,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 3.dp, top = 1.dp),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = label,
                                fontFamily = FontFamily.Serif,
                                fontSize = fontSize,
                                fontStyle = if (!isWideMod) FontStyle.Italic else FontStyle.Normal,
                                fontWeight = if (isKeyLit || isWideMod) FontWeight.Bold else FontWeight.Medium,
                                style = TextStyle.Default,
                                color = keyForeground,
                                modifier = if (rowIdx == 0 && !compact) Modifier.padding(top = 3.dp) else Modifier,
                                maxLines = 1
                            )
                        }
                    }
                    if (rowIdx == 1 && !compact) {
                        Spacer(modifier = Modifier.weight(0.35f))
                    }
                }
            }

            // 3. Exact Gboard Bottom Bar (?123, comma, Globe, Spacebar, period, Blue Pill Enter)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bottomItems = listOf(
                    "?123" to 1.25f,
                    "," to 0.8f,
                    "🌐" to 0.85f,
                    "Rakib official" to 4.15f,
                    "." to 0.8f
                )
                bottomItems.forEachIndexed { idx, (label, w) ->
                    val touchCol = RgbLightingEngine.computeTouchPreviewColor(
                        touchEffect = overrideTouchEffect,
                        nx = (idx + 0.5f) / 6f,
                        ny = 0.88f,
                        row = 3,
                        col = idx,
                        rows = 4,
                        cols = 6,
                        timeSec = timeSec,
                        palette = overridePalette,
                        glowIntensity = effectiveSettings.glowIntensity,
                        explicitTap = lastTapRowCol,
                        explicitTapAgeSec = tapAgeSec
                    )
                    val isSpace = label == "Rakib official"
                    val isLit = touchCol.alpha > 0.08f
                    val isGlassTheme = activeKbTheme?.isGlassEffect == true
                    val useFrostedGlass = hasAnyBackgroundArt && (activeKbTheme == null || isGlassTheme)
                    val bgBrush = when {
                        isLit -> Brush.verticalGradient(listOf(touchCol.copy(alpha = 0.88f), touchCol.copy(alpha = 0.70f)))
                        useFrostedGlass -> if (showKeyBorders) {
                            Brush.verticalGradient(listOf(Color(0x471E2235), Color(0x33141826)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0x2B1E2235), Color(0x1C141826)))
                        }
                        activeKbTheme != null && isSpace -> {
                            val c = activeKbTheme.toKeyColor()
                            Brush.verticalGradient(listOf(c, c))
                        }
                        activeKbTheme != null -> {
                            val c = activeKbTheme.toSpecialKeyColor()
                            Brush.verticalGradient(listOf(c, c))
                        }
                        isSpace -> Brush.verticalGradient(listOf(Color(0xFF36373B), Color(0xFF36373B)))
                        else -> Brush.verticalGradient(listOf(Color(0xFF2B2C30), Color(0xFF2B2C30)))
                    }
                    val itemBorderBrush = when {
                        isLit && showKeyBorders -> Brush.verticalGradient(listOf(touchCol, touchCol))
                        useFrostedGlass && showKeyBorders -> glassRimBrush
                        useFrostedGlass -> null
                        activeKbTheme != null && activeKbTheme.toBorderColor().alpha > 0.01f && showKeyBorders -> {
                            val b = activeKbTheme.toBorderColor()
                            Brush.verticalGradient(listOf(b, b))
                        }
                        activeKbTheme != null -> null
                        else -> null
                    }
                    val itemForeground = when {
                        isLit || activeKbTheme == null || isGlassTheme -> Color.White
                        isSpace -> activeKbTheme.toTextColor()
                        else -> activeKbTheme.toSpecialTextColor()
                    }
                    val itemShape = keyCorner
                    Box(
                        modifier = Modifier
                            .weight(w)
                            .height(keyHeight)
                            .then(
                                if (isLit && !compact) {
                                    Modifier.shadow(
                                        elevation = 2.dp,
                                        shape = itemShape,
                                        clip = false,
                                        ambientColor = Color(0x40000000),
                                        spotColor = Color(0x40000000)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clip(itemShape)
                            .background(bgBrush)
                            .then(
                                if (itemBorderBrush != null) {
                                    Modifier.border(0.8.dp, itemBorderBrush, itemShape)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (isInteractive) {
                                    Modifier.clickable {
                                        lastTapRowCol = 3 to idx
                                        lastTapTimeSec = timeSec
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val isItalicBottom = label == "?123" || isSpace
                        Text(
                            text = label,
                            fontFamily = FontFamily.Serif,
                            fontSize = if (isSpace && compact) 7.sp else if (isSpace) 9.5.sp else fontSize,
                            fontStyle = if (isItalicBottom) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle.Default,
                            color = itemForeground,
                            maxLines = 1
                        )
                    }
                }

                // Vibrant blue circular Enter action button with crisp white icon
                val enterShape = CircleShape
                val enterAccent = activeKbTheme?.takeIf { !it.isGlassEffect }?.toAccentColor()
                val enterFg = if (enterAccent != null && enterAccent.luminance() >= 0.45f) {
                    Color(0xFF062E6F)
                } else {
                    Color.White
                }
                Box(
                    modifier = Modifier
                        .size(width = keyHeight * 1.25f, height = keyHeight)
                        .clip(enterShape)
                        .background(
                            if (enterAccent != null) {
                                Brush.horizontalGradient(listOf(enterAccent, enterAccent))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF5B9CF6), Color(0xFF4D90F2)))
                            }
                        )
                        .then(
                            if (isInteractive) {
                                Modifier.clickable {
                                    lastTapRowCol = 3 to 5
                                    lastTapTimeSec = timeSec
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↵",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = if (compact) 10.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = enterFg
                    )
                }
            }
        }
    }
}

/**
 * Gboard-Style Full Keyboard Theme Customizer Modal:
 * - Interactive FullMiniKeyboardPreview (auto-animates & bursts immediately on key tap)
 * - Optional Default Black vs Custom Photo backdrop toggle (for Typing Effect previews)
 * - Key borders toggle Switch
 * - Cancel & Apply actions
 */
@Composable
fun ThemeCustomizerModal(
    target: CustomizerTarget,
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    timeSec: Float,
    onDismiss: () -> Unit,
    onApply: (showKeyBorders: Boolean, useDefaultBlack: Boolean) -> Unit,
    onOpenVipUnlock: () -> Unit
) {
    var localKeyBorders by remember(target, settings.showKeyBorders) {
        mutableStateOf(settings.showKeyBorders)
    }
    var localDefaultBlack by remember(target) {
        mutableStateOf(target.forceDefaultBlackBackdrop)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 560.dp)
                .luminousGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    borderBrush = FlagshipCyanMagentaBrush,
                    borderWidth = 1.4.dp,
                    glowColor = NeonCyan,
                    glowElevation = 14.dp,
                    surfaceColor = GlassDialogSurface
                )
                .padding(18.dp)
                .testTag("theme_customizer_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = target.badge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(NeonCyanContainer)
                                .border(0.8.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = target.title,
                        fontFamily = NotoSansBengaliFamily,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = target.subtitle,
                        fontFamily = NotoSansBengaliFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel",
                        tint = TextPrimary
                    )
                }
            }

            // Interactive Full Keyboard Preview (tap any key to test live!)
            FullMiniKeyboardPreview(
                settings = settings,
                timeSec = timeSec,
                customPhotoTheme = customPhotoTheme,
                overrideBannerPresetId = target.bannerPresetId,
                overrideRemoteImageUrl = target.remoteImageUrl,
                overrideGradientColors = target.previewColors,
                overrideEffect = target.effect,
                overrideTouchEffect = target.touchEffect,
                overridePalette = target.palette,
                showKeyBorders = localKeyBorders,
                forceDefaultBlack = localDefaultBlack,
                isInteractive = true,
                compact = false
            )

            Text(
                text = "👆 উপরের কিবোর্ডে যেকোনো অক্ষরে ট্যাপ করে লাইভ টেস্ট করুন",
                fontFamily = NotoSansBengaliFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan
            )

            // Optional Default Black vs Custom Photo switch (for Typing Effects)
            if (target.allowBackdropSwitch && customPhotoTheme.hasPhoto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val blackSelected = localDefaultBlack
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (blackSelected) GlassCardSelected else GlassCardInner)
                            .border(
                                width = if (blackSelected) 1.4.dp else 1.dp,
                                color = if (blackSelected) NeonCyan else GlassBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { localDefaultBlack = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🖤 Default Black",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (blackSelected) NeonCyan else TextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (!blackSelected) NeonMagentaContainer else GlassCardInner)
                            .border(
                                width = if (!blackSelected) 1.4.dp else 1.dp,
                                color = if (!blackSelected) NeonMagenta else GlassBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { localDefaultBlack = false }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🖼️ Active Photo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!blackSelected) NeonMagenta else TextPrimary
                        )
                    }
                }
            }

            // Gboard-style "Key borders" toggle switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassCardInner)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .clickable { localKeyBorders = !localKeyBorders }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Key borders",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (localKeyBorders) "Keycap outlines ON" else "Borderless clean Gboard style",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = localKeyBorders,
                    onCheckedChange = { localKeyBorders = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NeonCyan,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = GlassCardInner,
                        uncheckedBorderColor = GlassBorderStrong
                    ),
                    modifier = Modifier.testTag("customizer_switch_key_borders")
                )
            }

            // Cancel & Apply Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoyalIndigoActionButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("customizer_btn_cancel")
                ) {
                    Text(
                        text = "Cancel",
                        fontWeight = FontWeight.Bold,
                        color = ActionTextSoftWhite
                    )
                }

                RoyalIndigoActionButton(
                    onClick = { onApply(localKeyBorders, localDefaultBlack) },
                    emphasized = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("customizer_btn_apply")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apply",
                        fontWeight = FontWeight.ExtraBold,
                        color = PillIceBlueText
                    )
                }
            }
        }
    }
}
