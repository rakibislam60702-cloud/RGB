package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BannerThemePreset
import com.example.data.CustomBackgroundManager
import com.example.data.CustomPhotoTheme
import com.example.data.KeyboardBackgroundGallery
import com.example.data.KeyboardBackgroundItem
import com.example.model.KeyboardSettings
import com.example.ui.theme.KeyboardThemeItem
import com.example.ui.theme.KeyboardThemesCatalog
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
sealed interface BackdropEditTarget {
    data class PhotoUri(val uri: Uri, val forThemeId: Int? = null) : BackdropEditTarget
    data class BannerPreset(val preset: BannerThemePreset) : BackdropEditTarget
    data class GalleryBackground(
        val item: KeyboardBackgroundItem,
        val forThemeId: Int? = null
    ) : BackdropEditTarget
    data class RemoteBanner(
        val title: String,
        val subtitle: String,
        val imageSource: String
    ) : BackdropEditTarget
}

/**
 * Single-step Gboard-style Photo Position, Crop, Rotate, Fit/Fill & Brightness Editor modal supporting:
 * - Gallery Photos (`PhotoUri`): optional per-theme custom background (`forThemeId`).
 * - 108 Studio Gallery Backgrounds (`GalleryBackground`).
 * - Legacy HD Presets (`BannerPreset`) and Remote Banners (`RemoteBanner`).
 */
@Composable
fun BackdropBrightnessEditorDialog(
    target: BackdropEditTarget,
    settings: KeyboardSettings,
    customPhotoTheme: CustomPhotoTheme,
    timeSec: Float,
    previewTheme: KeyboardThemeItem? = null,
    onDismiss: () -> Unit,
    onApplyCroppedPhoto: (bitmap: Bitmap, dimAlpha: Float, showKeyBorders: Boolean) -> Unit,
    onApplyBannerPreset: (presetId: String, dimAlpha: Float, showKeyBorders: Boolean) -> Unit,
    onApplyRemoteBanner: (imageSource: String, dimAlpha: Float, showKeyBorders: Boolean) -> Unit,
    onApplyGalleryBackground: ((bgId: String, dimAlpha: Float, showKeyBorders: Boolean) -> Unit)? = null,
    onApplyThemeCustomPhoto: ((themeId: Int, bitmap: Bitmap, dimAlpha: Float, showKeyBorders: Boolean) -> Unit)? = null
) {
    @Suppress("UNUSED_VARIABLE")
    val unusedTimeSec = timeSec

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val targetThemeId: Int? = when (target) {
        is BackdropEditTarget.PhotoUri -> target.forThemeId
        is BackdropEditTarget.GalleryBackground -> target.forThemeId
        else -> null
    }
    val effectiveTheme = remember(previewTheme, targetThemeId) {
        previewTheme ?: targetThemeId?.let { KeyboardThemesCatalog.findById(it) }
    }
    val editorTitle = remember(target, effectiveTheme) {
        when {
            targetThemeId != null && effectiveTheme != null -> "Custom BG • ${effectiveTheme.name}"
            target is BackdropEditTarget.GalleryBackground -> target.item.title
            else -> "Adjust Background"
        }
    }

    var sourceBitmap by remember(target) { mutableStateOf<Bitmap?>(null) }
    var isLoadingPhoto by remember(target) { mutableStateOf(true) }
    var loadError by remember(target) { mutableStateOf<String?>(null) }
    var isSaving by remember(target) { mutableStateOf(false) }
    var previewViewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(target) {
        isLoadingPhoto = true
        loadError = null
        val loaded = withContext(Dispatchers.IO) {
            when (target) {
                is BackdropEditTarget.PhotoUri -> {
                    decodeOrientedSampledBitmap(context, target.uri, maxDim = 1440)
                }
                is BackdropEditTarget.GalleryBackground -> {
                    val mgr = CustomBackgroundManager.getInstance(context)
                    mgr.decodeCachedBitmap(CustomPhotoTheme(galleryBackgroundId = target.item.id))
                        ?: KeyboardBackgroundGallery.renderBitmap(target.item)
                }
                is BackdropEditTarget.BannerPreset -> {
                    CustomBackgroundManager.getInstance(context).decodeCachedBitmap(
                        CustomPhotoTheme(presetId = target.preset.id)
                    )
                }
                is BackdropEditTarget.RemoteBanner -> {
                    decodeRemoteOrBase64Bitmap(target.imageSource)
                }
            }
        }
        sourceBitmap = loaded
        if (loaded == null && target is BackdropEditTarget.PhotoUri) {
            loadError = "Unable to load selected photo"
        }
        isLoadingPhoto = false
    }

    val initialConfig = remember(target, settings.showKeyBorders, customPhotoTheme.dimAlpha) {
        PureGlassyThemeConfig(
            brightnessPercent = 63f,
            scale = 1f,
            panX = 0f,
            panY = 0f,
            keyBordersEnabled = settings.showKeyBorders,
            rotationDegrees = 0f,
            isFitMode = false
        )
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 560.dp)
                .testTag("backdrop_brightness_editor_dialog")
        ) {
            when {
                isLoadingPhoto -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF14181F))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFF7CC6FE))
                        Text(
                            text = "Loading preview...",
                            color = Color(0xFFE2E8F0),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                loadError != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF14181F))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = loadError.orEmpty(),
                            color = Color(0xFFF8FAFC),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2B3544),
                                contentColor = Color(0xFFF8FAFC)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("brightness_btn_cancel")
                        ) {
                            Text(text = "Close")
                        }
                    }
                }

                else -> {
                    val photoImageBitmap = remember(sourceBitmap) { sourceBitmap?.asImageBitmap() }

                    PureGlassyKeyboardCustomizer(
                        photoBitmap = photoImageBitmap,
                        initialConfig = initialConfig,
                        previewTheme = effectiveTheme,
                        title = editorTitle,
                        onViewportSizeChanged = { previewViewportSize = it },
                        onCancel = { if (!isSaving) onDismiss() },
                        onApply = { config ->
                            if (isSaving) return@PureGlassyKeyboardCustomizer
                            isSaving = true
                            val savedDimAlpha = CustomBackgroundManager.brightnessToDimAlpha(
                                (config.brightnessPercent / 100f).coerceIn(0f, 1f)
                            )
                            val hasTransform = config.scale > 1.001f ||
                                abs(config.panX) > 0.5f ||
                                abs(config.panY) > 0.5f ||
                                abs(config.rotationDegrees) > 0.5f ||
                                config.isFitMode

                            scope.launch {
                                try {
                                    when (target) {
                                        is BackdropEditTarget.PhotoUri -> {
                                            val bmp = sourceBitmap
                                            if (bmp != null) {
                                                val cropped = withContext(Dispatchers.Default) {
                                                    renderCroppedKeyboardBitmap(
                                                        source = bmp,
                                                        viewportW = previewViewportSize.width,
                                                        viewportH = previewViewportSize.height,
                                                        userScale = config.scale,
                                                        offsetX = config.panX,
                                                        offsetY = config.panY,
                                                        rotationDegrees = config.rotationDegrees,
                                                        isFitMode = config.isFitMode,
                                                        fitBgTop = effectiveTheme?.photoPrimaryColor?.toInt() ?: 0xFF1A2232.toInt(),
                                                        fitBgBottom = effectiveTheme?.photoSecondaryColor?.toInt() ?: 0xFF0E131C.toInt()
                                                    )
                                                }
                                                val themeId = target.forThemeId
                                                if (themeId != null && onApplyThemeCustomPhoto != null) {
                                                    onApplyThemeCustomPhoto(
                                                        themeId,
                                                        cropped,
                                                        savedDimAlpha,
                                                        config.keyBordersEnabled
                                                    )
                                                } else {
                                                    onApplyCroppedPhoto(
                                                        cropped,
                                                        savedDimAlpha,
                                                        config.keyBordersEnabled
                                                    )
                                                }
                                            } else {
                                                onDismiss()
                                            }
                                        }

                                        is BackdropEditTarget.GalleryBackground -> {
                                            val bmp = sourceBitmap
                                            val themeId = target.forThemeId
                                            if (themeId != null && bmp != null && onApplyThemeCustomPhoto != null) {
                                                val cropped = withContext(Dispatchers.Default) {
                                                    renderCroppedKeyboardBitmap(
                                                        source = bmp,
                                                        viewportW = previewViewportSize.width,
                                                        viewportH = previewViewportSize.height,
                                                        userScale = config.scale,
                                                        offsetX = config.panX,
                                                        offsetY = config.panY,
                                                        rotationDegrees = config.rotationDegrees,
                                                        isFitMode = config.isFitMode,
                                                        fitBgTop = effectiveTheme?.photoPrimaryColor?.toInt() ?: 0xFF1A2232.toInt(),
                                                        fitBgBottom = effectiveTheme?.photoSecondaryColor?.toInt() ?: 0xFF0E131C.toInt()
                                                    )
                                                }
                                                onApplyThemeCustomPhoto(
                                                    themeId,
                                                    cropped,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            } else if (hasTransform && bmp != null) {
                                                val cropped = withContext(Dispatchers.Default) {
                                                    renderCroppedKeyboardBitmap(
                                                        source = bmp,
                                                        viewportW = previewViewportSize.width,
                                                        viewportH = previewViewportSize.height,
                                                        userScale = config.scale,
                                                        offsetX = config.panX,
                                                        offsetY = config.panY,
                                                        rotationDegrees = config.rotationDegrees,
                                                        isFitMode = config.isFitMode
                                                    )
                                                }
                                                onApplyCroppedPhoto(
                                                    cropped,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            } else if (onApplyGalleryBackground != null) {
                                                onApplyGalleryBackground(
                                                    target.item.id,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            } else if (bmp != null) {
                                                onApplyCroppedPhoto(bmp, savedDimAlpha, config.keyBordersEnabled)
                                            } else {
                                                onDismiss()
                                            }
                                        }

                                        is BackdropEditTarget.BannerPreset -> {
                                            val bmp = sourceBitmap
                                            if (hasTransform && bmp != null) {
                                                val cropped = withContext(Dispatchers.Default) {
                                                    renderCroppedKeyboardBitmap(
                                                        source = bmp,
                                                        viewportW = previewViewportSize.width,
                                                        viewportH = previewViewportSize.height,
                                                        userScale = config.scale,
                                                        offsetX = config.panX,
                                                        offsetY = config.panY,
                                                        rotationDegrees = config.rotationDegrees,
                                                        isFitMode = config.isFitMode
                                                    )
                                                }
                                                onApplyCroppedPhoto(
                                                    cropped,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            } else {
                                                onApplyBannerPreset(
                                                    target.preset.id,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            }
                                        }

                                        is BackdropEditTarget.RemoteBanner -> {
                                            val bmp = sourceBitmap
                                            if (hasTransform && bmp != null) {
                                                val cropped = withContext(Dispatchers.Default) {
                                                    renderCroppedKeyboardBitmap(
                                                        source = bmp,
                                                        viewportW = previewViewportSize.width,
                                                        viewportH = previewViewportSize.height,
                                                        userScale = config.scale,
                                                        offsetX = config.panX,
                                                        offsetY = config.panY,
                                                        rotationDegrees = config.rotationDegrees,
                                                        isFitMode = config.isFitMode
                                                    )
                                                }
                                                onApplyCroppedPhoto(
                                                    cropped,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            } else {
                                                onApplyRemoteBanner(
                                                    target.imageSource,
                                                    savedDimAlpha,
                                                    config.keyBordersEnabled
                                                )
                                            }
                                        }
                                    }
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun decodeOrientedSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null
        var inSample = 1
        while ((boundsOpts.outWidth / inSample) > maxDim || (boundsOpts.outHeight / inSample) > maxDim) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) {
            raw
        } else {
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        }
    }.getOrNull()
}

private fun decodeRemoteOrBase64Bitmap(source: String): Bitmap? {
    return runCatching {
        val trimmed = source.trim()
        if (trimmed.isBlank()) return@runCatching null
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        } else {
            val rawB64 = trimmed.substringAfter("base64,", trimmed)
            val bytes = Base64.decode(rawB64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }.getOrNull()
}

internal fun renderCroppedKeyboardBitmap(
    source: Bitmap,
    viewportW: Int,
    viewportH: Int,
    userScale: Float,
    offsetX: Float,
    offsetY: Float,
    rotationDegrees: Float = 0f,
    isFitMode: Boolean = false,
    fitBgTop: Int = 0xFF1A2232.toInt(),
    fitBgBottom: Int = 0xFF0E131C.toInt(),
    outW: Int = 960
): Bitmap {
    val vw = if (viewportW > 0) viewportW.toFloat() else 960f
    val vh = if (viewportH > 0) viewportH.toFloat() else 592f
    val outH = (outW * (vh / vw)).roundToInt().coerceIn(400, 760)

    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
    val canvas = android.graphics.Canvas(bmp)

    // Soft gradient backing (shown in Fit mode)
    val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, outH.toFloat(),
            fitBgTop, fitBgBottom,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)

    val sw = source.width.toFloat().coerceAtLeast(1f)
    val sh = source.height.toFloat().coerceAtLeast(1f)
    val normRot = ((rotationDegrees.roundToInt() % 360) + 360) % 360
    val swapped = normRot == 90 || normRot == 270
    val effW = if (swapped) sh else sw
    val effH = if (swapped) sw else sh

    val cropBaseScale = if (isFitMode) {
        min(vw / effW, vh / effH)
    } else {
        max(vw / effW, vh / effH)
    }
    val totalScaleInViewport = cropBaseScale * userScale
    val scaleToOutputX = outW / vw
    val scaleToOutputY = outH / vh

    val matrix = Matrix().apply {
        postTranslate(-sw / 2f, -sh / 2f)
        if (normRot != 0) postRotate(normRot.toFloat())
        postScale(
            totalScaleInViewport * scaleToOutputX,
            totalScaleInViewport * scaleToOutputY
        )
        postTranslate(
            outW / 2f + offsetX * scaleToOutputX,
            outH / 2f + offsetY * scaleToOutputY
        )
    }

    val paint = android.graphics.Paint(
        android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
    )
    canvas.drawBitmap(source, matrix, paint)
    return bmp
}
