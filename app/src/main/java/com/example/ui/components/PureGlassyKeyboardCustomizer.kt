package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomBackgroundManager
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toKeyBottomColor
import com.example.ui.theme.toKeyTopColor
import com.example.ui.theme.toTextColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PureGlassyThemeConfig(
    val brightnessPercent: Float = 63f,
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val keyBordersEnabled: Boolean = true,
    val rotationDegrees: Float = 0f,
    val isFitMode: Boolean = false
)

internal fun computeCropPanBounds(
    imageWidth: Float,
    imageHeight: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    rotationDegrees: Float,
    scale: Float,
    isFitMode: Boolean
): Pair<Float, Float> {
    val safeVw = viewportWidth.coerceAtLeast(1f)
    val safeVh = viewportHeight.coerceAtLeast(1f)
    val safeIw = imageWidth.coerceAtLeast(1f)
    val safeIh = imageHeight.coerceAtLeast(1f)

    val normRot = ((rotationDegrees.roundToInt() % 360) + 360) % 360
    val swapped = normRot == 90 || normRot == 270
    val effW = if (swapped) safeIh else safeIw
    val effH = if (swapped) safeIw else safeIh

    val baseScale = if (isFitMode) {
        min(safeVw / effW, safeVh / effH)
    } else {
        max(safeVw / effW, safeVh / effH)
    }
    val drawnW = effW * baseScale * scale
    val drawnH = effH * baseScale * scale

    return if (isFitMode) {
        val mx = maxOf(0f, (drawnW - safeVw) * 0.5f)
        val my = maxOf(0f, (drawnH - safeVh) * 0.5f)
        mx to my
    } else {
        // Strict Fill clamping: zero blank edges ever visible inside crop frame
        val mx = maxOf(0f, (drawnW - safeVw) * 0.5f)
        val my = maxOf(0f, (drawnH - safeVh) * 0.5f)
        mx to my
    }
}

@Composable
fun PureGlassyKeyboardCustomizer(
    photoBitmap: ImageBitmap?,
    initialConfig: PureGlassyThemeConfig = PureGlassyThemeConfig(
        brightnessPercent = 63f,
        keyBordersEnabled = true
    ),
    previewTheme: KeyboardThemeItem? = null,
    title: String = "Adjust Background",
    keyboardAspectRatio: Float = 1.62f,
    onCancel: () -> Unit,
    onApply: (PureGlassyThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    onViewportSizeChanged: (IntSize) -> Unit = {}
) {
    var brightness by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.brightnessPercent.coerceIn(0f, 100f))
    }
    var scale by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.scale.coerceIn(1f, 4f))
    }
    var panX by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.panX)
    }
    var panY by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.panY)
    }
    var keyBordersEnabled by remember(initialConfig) {
        mutableStateOf(initialConfig.keyBordersEnabled)
    }
    var rotationDegrees by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.rotationDegrees)
    }
    var isFitMode by remember(initialConfig) {
        mutableStateOf(initialConfig.isFitMode)
    }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val clampedAspect = keyboardAspectRatio.coerceIn(1.30f, 2.20f)
    val previewDimAlpha = CustomBackgroundManager.brightnessToDimAlpha(
        (brightness / 100f).coerceIn(0f, 1f)
    )

    fun clampPan(
        nextScale: Float,
        nextPanX: Float,
        nextPanY: Float,
        nextRotation: Float = rotationDegrees,
        nextFitMode: Boolean = isFitMode
    ): Pair<Float, Float> {
        val vw = viewportSize.width.toFloat().coerceAtLeast(1f)
        val vh = viewportSize.height.toFloat().coerceAtLeast(1f)
        val (maxPanX, maxPanY) = if (photoBitmap != null && photoBitmap.width > 0 && photoBitmap.height > 0) {
            computeCropPanBounds(
                imageWidth = photoBitmap.width.toFloat(),
                imageHeight = photoBitmap.height.toFloat(),
                viewportWidth = vw,
                viewportHeight = vh,
                rotationDegrees = nextRotation,
                scale = nextScale,
                isFitMode = nextFitMode
            )
        } else {
            val fallback = 180f * (nextScale - 1f).coerceAtLeast(0.4f)
            fallback to fallback
        }
        return nextPanX.coerceIn(-maxPanX, maxPanX) to nextPanY.coerceIn(-maxPanY, maxPanY)
    }

    val accentColor = previewTheme?.toAccentColor() ?: Color(0xFF78B9F2)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF141821))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = Color(0xFFF1F5F9),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Pinch, drag or use controls to frame",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = "${(scale * 100f).roundToInt()}%",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        // Aspect-ratio matched keyboard crop frame + live key preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(clampedAspect)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF11161F))
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .onSizeChanged { measured ->
                    viewportSize = measured
                    onViewportSizeChanged(measured)
                }
                .pointerInput(photoBitmap, viewportSize, rotationDegrees, isFitMode) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        val (cx, cy) = clampPan(
                            nextScale = nextScale,
                            nextPanX = panX + pan.x,
                            nextPanY = panY + pan.y
                        )
                        scale = nextScale
                        panX = cx
                        panY = cy
                    }
                }
                .testTag("photo_crop_viewport")
        ) {
            // Soft tinted background visible in Fit mode instead of harsh black void
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                previewTheme?.let { Color(it.photoPrimaryColor) } ?: Color(0xFF1A2232),
                                previewTheme?.let { Color(it.photoSecondaryColor) } ?: Color(0xFF0E131C)
                            )
                        )
                    )
            )

            if (photoBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dstW = size.width
                    val dstH = size.height
                    val bw = photoBitmap.width.toFloat().coerceAtLeast(1f)
                    val bh = photoBitmap.height.toFloat().coerceAtLeast(1f)
                    val normRot = ((rotationDegrees.roundToInt() % 360) + 360) % 360
                    val swapped = normRot == 90 || normRot == 270
                    val effW = if (swapped) bh else bw
                    val effH = if (swapped) bw else bh
                    val baseScale = if (isFitMode) {
                        min(dstW / effW, dstH / effH)
                    } else {
                        max(dstW / effW, dstH / effH)
                    }
                    val totalScale = baseScale * scale
                    val drawW = (bw * totalScale).roundToInt().coerceAtLeast(1)
                    val drawH = (bh * totalScale).roundToInt().coerceAtLeast(1)

                    withTransform({
                        translate(left = dstW * 0.5f + panX, top = dstH * 0.5f + panY)
                        rotate(degrees = rotationDegrees, pivot = androidx.compose.ui.geometry.Offset.Zero)
                    }) {
                        drawImage(
                            image = photoBitmap,
                            dstOffset = IntOffset(-drawW / 2, -drawH / 2),
                            dstSize = IntSize(drawW, drawH),
                            alpha = 1f
                        )
                    }
                }
            }

            // Brightness dim overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF06090F).copy(alpha = previewDimAlpha))
            )

            // Live mini keyboard overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val topRow = listOf(
                    "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
                    "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    topRow.forEach { (ch, num) ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = num,
                            showBorder = keyBordersEnabled,
                            previewTheme = previewTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val midRow = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    midRow.forEach { ch ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = null,
                            showBorder = keyBordersEnabled,
                            previewTheme = previewTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val botRow = listOf("z", "x", "c", "v", "b", "n", "m")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    botRow.forEach { ch ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = null,
                            showBorder = keyBordersEnabled,
                            previewTheme = previewTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PureGlassyKeyCap(
                        label = "?123",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        previewTheme = previewTheme,
                        modifier = Modifier.weight(1.4f)
                    )
                    PureGlassyKeyCap(
                        label = "EN / বাংলা",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        previewTheme = previewTheme,
                        modifier = Modifier.weight(4.5f)
                    )
                    PureGlassyKeyCap(
                        label = "\u21B5",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        isActionAccent = true,
                        previewTheme = previewTheme,
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        }

        // Crop Toolbar: Zoom Out, Zoom In, Rotate 90°, Fit/Fill, Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CropToolChip(
                icon = Icons.Rounded.Remove,
                label = "Zoom Out",
                contentDescription = "Zoom out",
                testTag = "crop_btn_zoom_out",
                onClick = {
                    val nextScale = (scale - 0.25f).coerceIn(1f, 4f)
                    val (cx, cy) = clampPan(nextScale, panX, panY)
                    scale = nextScale
                    panX = cx
                    panY = cy
                }
            )
            CropToolChip(
                icon = Icons.Rounded.Add,
                label = "Zoom In",
                contentDescription = "Zoom in",
                testTag = "crop_btn_zoom_in",
                onClick = {
                    val nextScale = (scale + 0.25f).coerceIn(1f, 4f)
                    val (cx, cy) = clampPan(nextScale, panX, panY)
                    scale = nextScale
                    panX = cx
                    panY = cy
                }
            )
            CropToolChip(
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                label = "Rotate",
                contentDescription = "Rotate 90 degrees",
                testTag = "crop_btn_rotate",
                onClick = {
                    val nextRot = (rotationDegrees + 90f) % 360f
                    val (cx, cy) = clampPan(scale, panX, panY, nextRotation = nextRot)
                    rotationDegrees = nextRot
                    panX = cx
                    panY = cy
                }
            )
            CropToolChip(
                icon = if (isFitMode) Icons.Rounded.FitScreen else Icons.Rounded.AspectRatio,
                label = if (isFitMode) "Fit" else "Fill",
                contentDescription = if (isFitMode) "Switch to Fill mode" else "Switch to Fit mode",
                highlighted = isFitMode,
                accentColor = accentColor,
                testTag = "crop_btn_fit_fill",
                onClick = {
                    val nextFit = !isFitMode
                    val (cx, cy) = clampPan(scale, panX, panY, nextFitMode = nextFit)
                    isFitMode = nextFit
                    panX = cx
                    panY = cy
                }
            )
            CropToolChip(
                icon = Icons.Rounded.Refresh,
                label = "Reset",
                contentDescription = "Reset crop",
                testTag = "crop_btn_reset",
                onClick = {
                    scale = 1f
                    panX = 0f
                    panY = 0f
                    rotationDegrees = 0f
                    isFitMode = false
                    brightness = 63f
                }
            )
        }

        // Brightness Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Brightness",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${brightness.roundToInt()}%",
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Slider(
                value = brightness,
                onValueChange = { brightness = it.coerceIn(0f, 100f) },
                valueRange = 0f..100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slider_adjust_brightness"),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color(0xFF334155)
                )
            )
        }

        // Key borders toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { keyBordersEnabled = !keyBordersEnabled },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Key borders",
                color = Color(0xFFF1F5F9),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )

            Switch(
                checked = keyBordersEnabled,
                onCheckedChange = { keyBordersEnabled = it },
                modifier = Modifier.testTag("brightness_switch_key_borders"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF0A1424),
                    checkedTrackColor = accentColor,
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = Color(0xFF334155)
                )
            )
        }

        // Cancel & Apply buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .border(1.dp, Color(0xFF475569), CircleShape)
                    .clickable { onCancel() }
                    .testTag("brightness_btn_cancel"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cancel",
                    color = Color(0xFFE2E8F0),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable {
                        onApply(
                            PureGlassyThemeConfig(
                                brightnessPercent = brightness,
                                scale = scale,
                                panX = panX,
                                panY = panY,
                                keyBordersEnabled = keyBordersEnabled,
                                rotationDegrees = rotationDegrees,
                                isFitMode = isFitMode
                            )
                        )
                    }
                    .testTag("brightness_btn_done"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Apply",
                    color = Color(0xFF06101D),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun CropToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean = false,
    accentColor: Color = Color(0xFF78B9F2),
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = if (highlighted) accentColor.copy(alpha = 0.22f) else Color(0xFF1F2736)
    val borderColor = if (highlighted) accentColor.copy(alpha = 0.72f) else Color(0x28FFFFFF)
    val contentColor = if (highlighted) accentColor else Color(0xFFE2E8F0)

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PureGlassyKeyCap(
    label: String,
    subLabel: String?,
    showBorder: Boolean,
    isActionAccent: Boolean = false,
    previewTheme: KeyboardThemeItem? = null,
    modifier: Modifier = Modifier
) {
    val keyShape = if (isActionAccent) RoundedCornerShape(12.dp) else RoundedCornerShape(
        (previewTheme?.keyCornerRadiusDp ?: 7f).dp
    )
    val fillBrush = when {
        isActionAccent && previewTheme != null -> Brush.verticalGradient(
            colors = listOf(previewTheme.toAccentColor(), previewTheme.toAccentColor().copy(alpha = 0.85f))
        )
        isActionAccent -> Brush.horizontalGradient(
            colors = listOf(Color(0xFF5B9CF6), Color(0xFF4D90F2))
        )
        previewTheme != null -> Brush.verticalGradient(
            colors = listOf(
                previewTheme.toKeyTopColor().copy(alpha = if (showBorder) 0.72f else 0.56f),
                previewTheme.toKeyBottomColor().copy(alpha = if (showBorder) 0.72f else 0.56f)
            )
        )
        showBorder -> Brush.verticalGradient(
            colors = listOf(Color(0x521E2235), Color(0x3D141826))
        )
        else -> Brush.verticalGradient(
            colors = listOf(Color(0x321E2235), Color(0x20141826))
        )
    }
    val borderColor = previewTheme?.toBorderColor() ?: Color(0x78E2E8F0)
    val textColor = when {
        isActionAccent && previewTheme != null -> Color(previewTheme.pressedKeyText)
        isActionAccent -> Color.White
        previewTheme != null -> previewTheme.toTextColor()
        else -> Color.White
    }

    val appliedModifier = if (showBorder && !isActionAccent) {
        modifier
            .height(34.dp)
            .clip(keyShape)
            .background(fillBrush)
            .border(0.8.dp, borderColor, keyShape)
    } else {
        modifier
            .height(34.dp)
            .clip(keyShape)
            .background(fillBrush)
    }

    Box(
        modifier = appliedModifier,
        contentAlignment = Alignment.Center
    ) {
        if (subLabel != null) {
            Text(
                text = subLabel,
                color = textColor.copy(alpha = 0.75f),
                fontFamily = FontFamily.SansSerif,
                fontSize = 8.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 3.dp)
            )
        }

        Text(
            text = label,
            color = textColor,
            fontFamily = FontFamily.SansSerif,
            fontSize = if (label.length > 3) 9.5.sp else if (label.length > 1) 10.5.sp else 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}
