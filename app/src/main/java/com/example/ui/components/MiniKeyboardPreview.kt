package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BannerPresetCatalog
import com.example.data.CustomBackgroundManager
import com.example.data.KeyboardBackgroundGallery
import com.example.model.KeyboardSettings
import com.example.model.KeycapStyle
import com.example.model.RgbEffect
import com.example.model.RgbPalette
import com.example.model.TouchTypingEffect
import com.example.engine.RgbLightingEngine
import com.example.ui.theme.KeyBorderStyle
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.ThemeBuiltInPhotoBackdrop
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toDeckColor
import com.example.ui.theme.toHighlightColor
import com.example.ui.theme.toKeyBottomColor
import com.example.ui.theme.toKeyColor
import com.example.ui.theme.toKeyTopColor
import com.example.ui.theme.toSpecialBottomColor
import com.example.ui.theme.toSpecialKeyColor
import com.example.ui.theme.toSpecialTopColor
import com.example.ui.theme.toToolbarBgColor
import com.example.ui.theme.toToolbarIconColor

/**
 * Sleek miniature QWERTY keyboard-shaped preview (replaces uniform grid/ludo boxes):
 * - Authentic 4-row staggered mechanical/Gboard keycap proportions (10 / 9 staggered / Shift+7+Del / ?123+Space+Enter)
 * - Optional slim top toolbar strip bar
 * - Optional HD photo / banner / gradient / built-in KeyboardThemeItem backdrop beneath keycaps
 * - 60fps Canvas-only rendering for live Ambient RGB waves & Touch-Reactive ripples with zero layout churn.
 */
@Composable
fun MiniKeyboardEffectPreview(
    modifier: Modifier = Modifier,
    effect: RgbEffect = RgbEffect.NORMAL_DEFAULT,
    touchEffect: TouchTypingEffect = TouchTypingEffect.NONE,
    palette: RgbPalette = RgbPalette.SPECTRUM_PRISM,
    keycapStyle: KeycapStyle = KeycapStyle.PUDDING,
    glowIntensity: Float = 0.85f,
    animationSpeed: Float = 1.0f,
    showKeyBorders: Boolean = true,
    timeProvider: () -> Float = { 0f },
    bannerPresetId: String? = null,
    galleryBackgroundId: String? = null,
    remoteImageUrl: String? = null,
    gradientColors: List<Long>? = null,
    customBitmap: ImageBitmap? = null,
    dimAlpha: Float = CustomBackgroundManager.DEFAULT_DIM_ALPHA,
    forceDefaultBlack: Boolean = false,
    showTopStrip: Boolean = true,
    keyboardTheme: KeyboardThemeItem? = null
) {
    val context = LocalContext.current
    val activeKbTheme = if (forceDefaultBlack) null else keyboardTheme
    val galleryBg = remember(galleryBackgroundId, forceDefaultBlack, activeKbTheme) {
        if (forceDefaultBlack || activeKbTheme != null || galleryBackgroundId.isNullOrBlank()) null
        else KeyboardBackgroundGallery.findById(galleryBackgroundId)
    }
    val preset = remember(bannerPresetId, forceDefaultBlack, activeKbTheme, galleryBg) {
        if (forceDefaultBlack || activeKbTheme != null || galleryBg != null) null
        else BannerPresetCatalog.findById(bannerPresetId)
    }

    val hasBackdropArt = !forceDefaultBlack && (
        activeKbTheme != null ||
            customBitmap != null ||
            !remoteImageUrl.isNullOrBlank() ||
            galleryBg != null ||
            preset != null ||
            !gradientColors.isNullOrEmpty()
        )

    val gradientBrush = remember(gradientColors, preset) {
        val cols = gradientColors?.takeIf { it.size >= 2 }
            ?: preset?.previewColors?.takeIf { it.size >= 2 }
            ?: listOf(0xFF0B0D21, 0xFF161B36)
        Brush.linearGradient(cols.map { Color(it) })
    }

    val previewSettings = remember(effect, touchEffect, palette, keycapStyle, glowIntensity, animationSpeed, showKeyBorders) {
        KeyboardSettings(
            effect = effect,
            touchEffect = touchEffect,
            palette = palette,
            keycapStyle = keycapStyle,
            glowIntensity = glowIntensity,
            animationSpeed = animationSpeed,
            showKeyBorders = showKeyBorders
        )
    }

    val containerShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(containerShape)
            .background(activeKbTheme?.toDeckColor() ?: Color(0xFF1F2024))
            .border(
                width = 0.85.dp,
                brush = when {
                    activeKbTheme != null -> {
                        val b = activeKbTheme.toBorderColor()
                        val col = if (b.alpha > 0.02f) b else activeKbTheme.toAccentColor().copy(alpha = 0.7f)
                        Brush.horizontalGradient(listOf(col, activeKbTheme.toAccentColor()))
                    }
                    touchEffect != TouchTypingEffect.NONE -> Brush.horizontalGradient(
                        listOf(Color(touchEffect.primaryHex).copy(alpha = 0.72f), Color(touchEffect.secondaryHex).copy(alpha = 0.62f))
                    )
                    effect != RgbEffect.NORMAL_DEFAULT -> {
                        val c0 = palette.colors.firstOrNull()?.copy(alpha = 0.7f) ?: Color(0xFF8B5CF6)
                        val c1 = palette.colors.lastOrNull()?.copy(alpha = 0.65f) ?: Color(0xFF00E5FF)
                        Brush.horizontalGradient(listOf(c0, c1))
                    }
                    else -> Brush.verticalGradient(
                        listOf(Color(0xFF2D2E35), Color(0xFF222328))
                    )
                },
                shape = containerShape
            )
    ) {
        if (hasBackdropArt) {
            when {
                activeKbTheme != null && customBitmap != null -> {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(activeKbTheme.toDeckColor())
                    )
                }
                activeKbTheme != null -> {
                    ThemeBuiltInPhotoBackdrop(
                        theme = activeKbTheme,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(activeKbTheme.toDeckColor())
                    )
                }
                customBitmap != null -> {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !remoteImageUrl.isNullOrBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(gradientBrush)
                    )
                    AsyncImage(
                        model = remoteImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                galleryBg != null -> {
                    val gBmp = remember(galleryBg.id) {
                        CustomBackgroundManager.getInstance(context).renderProceduralPresetBitmap(
                            presetId = galleryBg.id,
                            w = 320,
                            h = 180
                        )
                    }
                    Image(
                        bitmap = gBmp.asImageBitmap(),
                        contentDescription = galleryBg.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                preset?.drawableRes != null -> {
                    Image(
                        painter = painterResource(id = preset.drawableRes),
                        contentDescription = preset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                preset != null -> {
                    val procBmp = remember(preset.id) {
                        CustomBackgroundManager.getInstance(context).renderProceduralPresetBitmap(
                            presetId = preset.id,
                            w = 320,
                            h = 180
                        )
                    }
                    Image(
                        bitmap = procBmp.asImageBitmap(),
                        contentDescription = preset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(gradientBrush)
                    )
                }
            }

            if (activeKbTheme == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060713).copy(alpha = dimAlpha.coerceIn(0.12f, 0.72f)))
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val nowSec = timeProvider()
            val padX = 5.dp.toPx()
            val padY = 4.5.dp.toPx()
            val innerW = (size.width - padX * 2f).coerceAtLeast(12f)
            val innerH = (size.height - padY * 2f).coerceAtLeast(12f)

            val stripHeight = if (showTopStrip) (innerH * 0.13f).coerceIn(3.dp.toPx(), 7.dp.toPx()) else 0f
            val stripGap = if (showTopStrip) 2.5.dp.toPx() else 0f

            if (showTopStrip) {
                val stripBg = when {
                    activeKbTheme != null -> activeKbTheme.toToolbarBgColor()
                    hasBackdropArt -> Color(0x580B0D21)
                    else -> Color(0xFF0B0D21)
                }
                drawRoundRect(
                    color = stripBg,
                    topLeft = Offset(padX, padY),
                    size = Size(innerW, stripHeight),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                val accentBar = when {
                    activeKbTheme != null -> activeKbTheme.toAccentColor()
                    effect != RgbEffect.NORMAL_DEFAULT -> RgbLightingEngine.computeKeyColor(
                        nx = 0.2f,
                        ny = 0.1f,
                        keyHash = 7,
                        timeSec = nowSec,
                        settings = previewSettings,
                        ripples = emptyList(),
                        isPressed = false,
                        keyLabel = ""
                    )
                    touchEffect != TouchTypingEffect.NONE -> Color(touchEffect.primaryHex)
                    else -> Color(0xFF9B5CFF)
                }
                drawRoundRect(
                    color = accentBar.copy(alpha = 0.92f),
                    topLeft = Offset(padX + 4.dp.toPx(), padY + stripHeight * 0.25f),
                    size = Size((innerW * 0.18f).coerceAtLeast(10.dp.toPx()), stripHeight * 0.5f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                if (activeKbTheme != null) {
                    val iconDot = activeKbTheme.toToolbarIconColor().copy(alpha = 0.72f)
                    for (d in 0 until 3) {
                        drawCircle(
                            color = iconDot,
                            radius = stripHeight * 0.22f,
                            center = Offset(padX + innerW - (6 + d * 8).dp.toPx(), padY + stripHeight * 0.5f)
                        )
                    }
                }
            }

            val deckTop = padY + stripHeight + stripGap
            val deckH = (innerH - stripHeight - stripGap).coerceAtLeast(10f)
            val rowGap = (deckH * 0.065f).coerceIn(1.5.dp.toPx(), 3.2.dp.toPx())
            val keyGap = (innerW * 0.015f).coerceIn(1.2.dp.toPx(), 2.6.dp.toPx())
            val rowH = ((deckH - rowGap * 3f) / 4f).coerceAtLeast(2f)
            val keyRadius = CornerRadius(2.8.dp.toPx(), 2.8.dp.toPx())
            val borderPx = 0.8.dp.toPx()

            val rowSpecs = listOf(
                listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f),
                listOf(-0.45f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, -0.45f),
                listOf(1.45f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.45f),
                listOf(1.35f, 0.85f, 4.3f, 0.85f, 1.35f)
            )

            rowSpecs.forEachIndexed { rowIdx, weights ->
                val y = deckTop + rowIdx * (rowH + rowGap)
                val visibleCount = weights.count { it > 0f }
                val totalWeight = weights.sumOf { kotlin.math.abs(it).toDouble() }.toFloat().coerceAtLeast(1f)
                val totalGaps = (visibleCount - 1).coerceAtLeast(0) * keyGap
                val usableW = (innerW - totalGaps).coerceAtLeast(4f)

                var cursorX = padX
                var visibleCol = 0

                weights.forEach { rawW ->
                    if (rawW < 0f) {
                        cursorX += usableW * ((-rawW) / totalWeight)
                        return@forEach
                    }

                    val keyW = (usableW * (rawW / totalWeight)).coerceAtLeast(2f)
                    val nx = ((cursorX - padX + keyW * 0.5f) / innerW).coerceIn(0f, 1f)
                    val ny = ((rowIdx + 0.5f) / 4f).coerceIn(0f, 1f)

                    val isEnterKey = rowIdx == 3 && visibleCol == visibleCount - 1
                    val isModKey = (rowIdx == 2 && (visibleCol == 0 || visibleCol == visibleCount - 1)) ||
                        (rowIdx == 3 && visibleCol == 0)

                    val ambientCol = if (effect != RgbEffect.NORMAL_DEFAULT) {
                        RgbLightingEngine.computeKeyColor(
                            nx = nx,
                            ny = ny,
                            keyHash = rowIdx * 31 + visibleCol * 17,
                            timeSec = nowSec,
                            settings = previewSettings,
                            ripples = emptyList(),
                            isPressed = false,
                            keyLabel = "K"
                        )
                    } else Color.Transparent

                    val touchCol = if (touchEffect != TouchTypingEffect.NONE) {
                        RgbLightingEngine.computeTouchPreviewColor(
                            touchEffect = touchEffect,
                            nx = nx,
                            ny = ny,
                            row = rowIdx,
                            col = visibleCol,
                            rows = 4,
                            cols = visibleCount,
                            timeSec = nowSec,
                            palette = palette,
                            glowIntensity = glowIntensity
                        )
                    } else Color.Transparent

                    val isTouchLit = activeKbTheme == null && touchCol.alpha > 0.08f
                    val hasAmbient = activeKbTheme == null && ambientCol.alpha > 0.06f
                    val useFrostedGlass = hasBackdropArt && activeKbTheme == null

                    val tl = Offset(cursorX, y)
                    val sz = Size(keyW, rowH)
                    val themedKeyRadius = if (activeKbTheme != null) {
                        val rPx = (activeKbTheme.keyCornerRadiusDp * 0.36f).dp.toPx().coerceIn(1.2.dp.toPx(), rowH * 0.45f)
                        CornerRadius(rPx, rPx)
                    } else {
                        keyRadius
                    }

                    if (activeKbTheme != null) {
                        val surfA = activeKbTheme.keySurfaceAlpha.coerceIn(0.22f, 1f)
                        val drawR = if (isEnterKey) CornerRadius(sz.height * 0.5f, sz.height * 0.5f) else themedKeyRadius
                        if (isEnterKey) {
                            drawRoundRect(
                                color = activeKbTheme.toAccentColor(),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = drawR
                            )
                        } else {
                            val topC = (if (isModKey) activeKbTheme.toSpecialTopColor() else activeKbTheme.toKeyTopColor())
                            val botC = (if (isModKey) activeKbTheme.toSpecialBottomColor() else activeKbTheme.toKeyBottomColor())
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        topC.copy(alpha = (topC.alpha * surfA).coerceIn(0.18f, 1f)),
                                        botC.copy(alpha = (botC.alpha * surfA).coerceIn(0.18f, 1f))
                                    ),
                                    startY = tl.y,
                                    endY = tl.y + sz.height
                                ),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = drawR
                            )
                            if (activeKbTheme.isGlassEffect) {
                                drawRoundRect(
                                    color = activeKbTheme.toHighlightColor().copy(alpha = 0.20f),
                                    topLeft = Offset(tl.x + 0.5f, tl.y + 0.5f),
                                    size = Size(sz.width - 1f, sz.height * 0.36f),
                                    cornerRadius = drawR
                                )
                            }
                        }
                        if (showKeyBorders && activeKbTheme.borderStyle != KeyBorderStyle.NONE && activeKbTheme.toBorderColor().alpha > 0.02f) {
                            drawRoundRect(
                                color = activeKbTheme.toBorderColor(),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = drawR,
                                style = Stroke(width = (activeKbTheme.borderWidthDp * 0.75f).coerceIn(0.55f, 1.3f).dp.toPx())
                            )
                        }
                    } else {
                        val keyFill = when {
                            isTouchLit -> touchCol.copy(alpha = (touchCol.alpha * 0.88f).coerceIn(0.44f, 0.96f))
                            hasAmbient -> ambientCol.copy(alpha = if (useFrostedGlass) 0.36f else 0.44f)
                            useFrostedGlass -> Color.Transparent
                            isEnterKey -> Color(0xFF5B9CF6)
                            isModKey -> Color(0xFF2B2C30)
                            else -> Color(0xFF36373B)
                        }
                        val keyBorder = when {
                            !showKeyBorders -> Color.Transparent
                            isTouchLit -> touchCol
                            useFrostedGlass -> Color(0x78E2E8F0)
                            hasAmbient -> ambientCol.copy(alpha = 0.94f)
                            else -> Color.Transparent
                        }

                        if (isEnterKey && !isTouchLit && !hasAmbient) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF5B9CF6), Color(0xFF4D90F2)),
                                    startX = tl.x,
                                    endX = tl.x + sz.width
                                ),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = CornerRadius(sz.height * 0.5f, sz.height * 0.5f)
                            )
                        } else if (useFrostedGlass && !isTouchLit && !hasAmbient && !isEnterKey) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (showKeyBorders) {
                                        listOf(Color(0x471E2235), Color(0x33141826))
                                    } else {
                                        listOf(Color(0x2B1E2235), Color(0x1C141826))
                                    },
                                    startY = tl.y,
                                    endY = tl.y + sz.height
                                ),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = keyRadius
                            )
                        } else if (keyFill != Color.Transparent) {
                            val radius = if (isEnterKey) CornerRadius(sz.height * 0.5f, sz.height * 0.5f) else keyRadius
                            drawRoundRect(
                                color = keyFill,
                                topLeft = tl,
                                size = sz,
                                cornerRadius = radius
                            )
                        }

                        if (keyBorder != Color.Transparent && keyBorder.alpha > 0.01f) {
                            val strokeRadius = if (isEnterKey && !isTouchLit && !hasAmbient) {
                                CornerRadius(sz.height * 0.5f, sz.height * 0.5f)
                            } else {
                                keyRadius
                            }
                            drawRoundRect(
                                color = keyBorder,
                                topLeft = tl,
                                size = sz,
                                cornerRadius = strokeRadius,
                                style = Stroke(width = if (isTouchLit) borderPx * 1.35f else borderPx)
                            )
                        }
                    }

                    cursorX += keyW + keyGap
                    visibleCol++
                }
            }
        }
    }
}

