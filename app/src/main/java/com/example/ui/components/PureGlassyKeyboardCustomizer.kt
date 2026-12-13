package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomBackgroundManager
import kotlin.math.max
import kotlin.math.roundToInt

data class PureGlassyThemeConfig(
    val brightnessPercent: Float = 63f,
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val keyBordersEnabled: Boolean = true
)

@Composable
fun PureGlassyKeyboardCustomizer(
    photoBitmap: ImageBitmap?,
    initialConfig: PureGlassyThemeConfig = PureGlassyThemeConfig(
        brightnessPercent = 63f,
        keyBordersEnabled = true
    ),
    onCancel: () -> Unit,
    onApply: (PureGlassyThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    onViewportSizeChanged: (IntSize) -> Unit = {}
) {
    var brightness by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.brightnessPercent.coerceIn(0f, 100f))
    }
    var scale by remember(initialConfig) {
        mutableFloatStateOf(initialConfig.scale.coerceIn(1f, 3f))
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
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val previewDimAlpha = CustomBackgroundManager.brightnessToDimAlpha((brightness / 100f).coerceIn(0f, 1f))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF181C22))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Adjust Brightness",
            color = Color(0xFFF1F5F9),
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            maxLines = 1,
            softWrap = false
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Slider(
                value = brightness,
                onValueChange = { brightness = it.coerceIn(0f, 100f) },
                valueRange = 0f..100f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_adjust_brightness"),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF78B9F2),
                    activeTrackColor = Color(0xFF78B9F2),
                    inactiveTrackColor = Color(0xFF3A414A)
                )
            )

            Text(
                text = "${brightness.roundToInt()}%",
                color = Color(0xFFE2E8F0),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }

        // Glassy keyboard preview with pinch/drag photo positioning
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1B2028))
                .onSizeChanged { measured ->
                    viewportSize = measured
                    onViewportSizeChanged(measured)
                }
                .pointerInput(photoBitmap, viewportSize) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3f)
                        val vw = viewportSize.width.toFloat().coerceAtLeast(1f)
                        val vh = viewportSize.height.toFloat().coerceAtLeast(1f)
                        val (maxPanX, maxPanY) = if (photoBitmap != null && photoBitmap.width > 0 && photoBitmap.height > 0) {
                            val bw = photoBitmap.width.toFloat()
                            val bh = photoBitmap.height.toFloat()
                            val coverScale = max(vw / bw, vh / bh)
                            val mx = maxOf(0f, (bw * coverScale * nextScale - vw) * 0.5f)
                            val my = maxOf(0f, (bh * coverScale * nextScale - vh) * 0.5f)
                            mx to my
                        } else {
                            val fallback = 180f * (nextScale - 1f).coerceAtLeast(0.4f)
                            fallback to fallback
                        }
                        scale = nextScale
                        panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                        panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                    }
                }
                .testTag("photo_crop_viewport")
        ) {
            if (photoBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dstW = size.width
                    val dstH = size.height
                    val bw = photoBitmap.width.toFloat().coerceAtLeast(1f)
                    val bh = photoBitmap.height.toFloat().coerceAtLeast(1f)
                    val coverScale = max(dstW / bw, dstH / bh)
                    val sw = (bw * coverScale * scale).roundToInt().coerceAtLeast(1)
                    val sh = (bh * coverScale * scale).roundToInt().coerceAtLeast(1)
                    val dx = ((dstW - sw) * 0.5f + panX).roundToInt()
                    val dy = ((dstH - sh) * 0.5f + panY).roundToInt()

                    drawImage(
                        image = photoBitmap,
                        dstOffset = IntOffset(dx, dy),
                        dstSize = IntSize(sw, sh),
                        alpha = 1f
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        }
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF233042), Color(0xFF151C26))
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF080A10).copy(alpha = previewDimAlpha))
            )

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
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    topRow.forEach { (ch, num) ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = num,
                            showBorder = keyBordersEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val midRow = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    midRow.forEach { ch ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = null,
                            showBorder = keyBordersEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val botRow = listOf("z", "x", "c", "v", "b", "n", "m")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    botRow.forEach { ch ->
                        PureGlassyKeyCap(
                            label = ch,
                            subLabel = null,
                            showBorder = keyBordersEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PureGlassyKeyCap(
                        label = "?123",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        modifier = Modifier.weight(1.4f)
                    )
                    PureGlassyKeyCap(
                        label = "English",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        modifier = Modifier.weight(4.5f)
                    )
                    PureGlassyKeyCap(
                        label = "\u21B5",
                        subLabel = null,
                        showBorder = keyBordersEnabled,
                        isActionAccent = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        }

        // Strict toggle: when OFF, no border is drawn anywhere on keys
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
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )

            Switch(
                checked = keyBordersEnabled,
                onCheckedChange = { keyBordersEnabled = it },
                modifier = Modifier.testTag("brightness_switch_key_borders"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF102A43),
                    checkedTrackColor = Color(0xFF78B9F2),
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = Color(0xFF334155)
                )
            )
        }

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
                    .background(Color(0xFF3A414A))
                    .clickable {
                        onApply(
                            PureGlassyThemeConfig(
                                brightnessPercent = brightness,
                                scale = scale,
                                panX = panX,
                                panY = panY,
                                keyBordersEnabled = keyBordersEnabled
                            )
                        )
                    }
                    .testTag("brightness_btn_done"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Apply",
                    color = Color(0xFFF8FAFC),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun PureGlassyKeyCap(
    label: String,
    subLabel: String?,
    showBorder: Boolean,
    isActionAccent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isItalic = !isActionAccent && label != "," && label != "." && label != "\u21E7" && label != "\u232B"
    val keyShape = if (isActionAccent) CircleShape else RoundedCornerShape(7.dp)
    val fillBrush = when {
        isActionAccent -> Brush.horizontalGradient(
            colors = listOf(Color(0xFF5B9CF6), Color(0xFF4D90F2))
        )
        showBorder -> Brush.verticalGradient(
            colors = listOf(Color(0x471E2235), Color(0x33141826))
        )
        else -> Brush.verticalGradient(
            colors = listOf(Color(0x2B1E2235), Color(0x1C141826))
        )
    }

    val appliedModifier = if (showBorder && !isActionAccent) {
        modifier
            .height(40.dp)
            .clip(keyShape)
            .background(fillBrush)
            .border(0.8.dp, Color(0x78E2E8F0), keyShape)
    } else {
        modifier
            .height(40.dp)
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
                color = Color(0xE6FFFFFF),
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 9.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }

        Text(
            text = label,
            color = Color(0xFFFFFFFF),
            fontFamily = FontFamily.Serif,
            fontSize = if (label.length > 2) 11.sp else 16.sp,
            fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}
