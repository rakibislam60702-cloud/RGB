package com.example.engine

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * RGB Sticker styles selectable inline inside AI Keyboard.
 * #1 Default option: [TEXT_ONLY_TRANSPARENT] renders ONLY glowing multi-color RGB neon text
 * on a 100% transparent background (NO border box, NO frame, NO dark background).
 */
enum class RgbStickerStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val badgeIcon: String,
    val borderColors: IntArray,
    val textColors: IntArray,
    val cardBgColors: IntArray,
    val haloColor: Int,
    val accentPrimary: Int,
    val accentSecondary: Int,
    val accentSymbol: String,
    val isTransparentTextOnly: Boolean = false
) {
    TEXT_ONLY_TRANSPARENT(
        id = "text_only_transparent",
        displayName = "Text Only (Transparent)",
        subtitle = "শুধুমাত্র রঙিন লেখা • No Box",
        badgeIcon = "✨",
        borderColors = intArrayOf(
            Color.parseColor("#FF2A85"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#B565FF")
        ),
        textColors = intArrayOf(
            Color.parseColor("#FF2A85"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#B565FF")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#FF181428"),
            Color.parseColor("#FF101929")
        ),
        haloColor = Color.parseColor("#DD00F5D4"),
        accentPrimary = Color.parseColor("#00F5D4"),
        accentSecondary = Color.parseColor("#FF2A85"),
        accentSymbol = "✨",
        isTransparentTextOnly = true
    ),
    VICE_CITY_SUNSET(
        id = "vice_city_sunset",
        displayName = "Vice City Sunset",
        subtitle = "Pink-Orange Neon Glow",
        badgeIcon = "🌴",
        borderColors = intArrayOf(
            Color.parseColor("#FF2A85"),
            Color.parseColor("#FF6D00"),
            Color.parseColor("#FF9E00"),
            Color.parseColor("#FF2A85")
        ),
        textColors = intArrayOf(
            Color.parseColor("#FF74B8"),
            Color.parseColor("#FFD166"),
            Color.parseColor("#FF9E00")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F01C0B2A"),
            Color.parseColor("#F40E0618"),
            Color.parseColor("#F02A0C26")
        ),
        haloColor = Color.parseColor("#CCFF2A85"),
        accentPrimary = Color.parseColor("#FF2A85"),
        accentSecondary = Color.parseColor("#FF9E00"),
        accentSymbol = "✦"
    ),
    ELECTRIC_CYAN(
        id = "electric_cyan",
        displayName = "Electric Cyan",
        subtitle = "Cyber Blue Glow",
        badgeIcon = "⚡",
        borderColors = intArrayOf(
            Color.parseColor("#00F5D4"),
            Color.parseColor("#00B4D8"),
            Color.parseColor("#38BDF8"),
            Color.parseColor("#00F5D4")
        ),
        textColors = intArrayOf(
            Color.parseColor("#E0FBFC"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#38BDF8")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F0071A2B"),
            Color.parseColor("#F4050E1B"),
            Color.parseColor("#F00A2238")
        ),
        haloColor = Color.parseColor("#CC00E5FF"),
        accentPrimary = Color.parseColor("#00F5D4"),
        accentSecondary = Color.parseColor("#38BDF8"),
        accentSymbol = "⚡"
    ),
    MATRIX_PULSE(
        id = "matrix_pulse",
        displayName = "Matrix Pulse",
        subtitle = "Neon Green Frame",
        badgeIcon = "🟩",
        borderColors = intArrayOf(
            Color.parseColor("#00FF66"),
            Color.parseColor("#00D68F"),
            Color.parseColor("#70FFBA"),
            Color.parseColor("#00C853")
        ),
        textColors = intArrayOf(
            Color.parseColor("#D8FFE8"),
            Color.parseColor("#00FF66"),
            Color.parseColor("#00E676")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F0061B12"),
            Color.parseColor("#F4030E09"),
            Color.parseColor("#F0092619")
        ),
        haloColor = Color.parseColor("#CC00FF66"),
        accentPrimary = Color.parseColor("#00FF66"),
        accentSecondary = Color.parseColor("#70FFBA"),
        accentSymbol = "◈"
    ),
    ROYAL_GOLD(
        id = "royal_gold",
        displayName = "Royal Gold",
        subtitle = "Luxury Amber Glow",
        badgeIcon = "👑",
        borderColors = intArrayOf(
            Color.parseColor("#FFF3B0"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#FF9E00"),
            Color.parseColor("#FFD60A")
        ),
        textColors = intArrayOf(
            Color.parseColor("#FFF8D6"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#FF9E00")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F21C1408"),
            Color.parseColor("#F5100B05"),
            Color.parseColor("#F224190A")
        ),
        haloColor = Color.parseColor("#CCFFB703"),
        accentPrimary = Color.parseColor("#FFD60A"),
        accentSecondary = Color.parseColor("#FF9E00"),
        accentSymbol = "♛"
    ),
    FIRE_WAVE(
        id = "fire_wave",
        displayName = "Fire Wave",
        subtitle = "Multi-Color Gradient",
        badgeIcon = "🔥",
        borderColors = intArrayOf(
            Color.parseColor("#FF2A85"),
            Color.parseColor("#FF5E00"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#9D4EDD")
        ),
        textColors = intArrayOf(
            Color.parseColor("#FF4D6D"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#FF74B8")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F0220A1E"),
            Color.parseColor("#F4120718"),
            Color.parseColor("#F0141C2B")
        ),
        haloColor = Color.parseColor("#CCFF5E00"),
        accentPrimary = Color.parseColor("#FF5E00"),
        accentSecondary = Color.parseColor("#00F5D4"),
        accentSymbol = "🔥"
    ),
    GALAXY_NEON(
        id = "galaxy_neon",
        displayName = "Galaxy Neon",
        subtitle = "Purple-Cyan Starlight",
        badgeIcon = "🌌",
        borderColors = intArrayOf(
            Color.parseColor("#C77DFF"),
            Color.parseColor("#9D4EDD"),
            Color.parseColor("#00F5D4"),
            Color.parseColor("#7209B7")
        ),
        textColors = intArrayOf(
            Color.parseColor("#F3D9FF"),
            Color.parseColor("#C77DFF"),
            Color.parseColor("#00F5D4")
        ),
        cardBgColors = intArrayOf(
            Color.parseColor("#F2140A2C"),
            Color.parseColor("#F50A0619"),
            Color.parseColor("#F2111834")
        ),
        haloColor = Color.parseColor("#CC9D4EDD"),
        accentPrimary = Color.parseColor("#C77DFF"),
        accentSecondary = Color.parseColor("#00F5D4"),
        accentSymbol = "★"
    )
}

data class SocialStickerCategory(
    val id: String,
    val icon: String,
    val title: String,
    val items: List<String>
)

object SocialStickerCatalog {
    const val defaultQuickPhrase = "❤️ ভালোবাসা"

    val categories: List<SocialStickerCategory> = listOf(
        SocialStickerCategory(
            id = "popular",
            icon = "🔥",
            title = "Popular",
            items = listOf(
                "❤️ ভালোবাসা",
                "😂 হা হা",
                "🔥 আগুন",
                "🙏 ধন্যবাদ",
                "😍 অসাধারণ",
                "🎉 অভিনন্দন",
                "😢 কষ্ট",
                "👑 বস",
                "💯 একদম ঠিক",
                "💋 উম্মাহ",
                "Love You ❤️",
                "Good Night 🌙"
            )
        ),
        SocialStickerCategory(
            id = "bangla",
            icon = "🇧🇩",
            title = "বাংলা",
            items = listOf(
                "শুভ সকাল ☀️",
                "শুভ রাত্রি 🌙",
                "ভালো থেকো 💚",
                "কেমন আছো? 😊",
                "মিস করছি 🥺",
                "অনেক ভালোবাসা ❤️",
                "জন্মদিনের শুভেচ্ছা 🎂",
                "ঈদ মোবারক 🌙",
                "দারুণ হয়েছে 🔥",
                "সরি 🙏",
                "ওকে বস 👍",
                "চলো আড্ডা দেই ☕"
            )
        ),
        SocialStickerCategory(
            id = "chat",
            icon = "💬",
            title = "Chat",
            items = listOf(
                "Love You ❤️",
                "Miss You 🥺",
                "Thank You 🙏",
                "Congrats 🎉",
                "Good Morning ☀️",
                "Good Night 🌙",
                "Happy Birthday 🎂",
                "LOL 😂",
                "OMG 😱",
                "On My Way 🚗",
                "Best Friends 🤝",
                "Wait Please ⏳"
            )
        ),
        SocialStickerCategory(
            id = "emoji",
            icon = "😍",
            title = "Emoji",
            items = listOf(
                "❤️‍🔥",
                "😂🤣",
                "🥹🫶",
                "🔥💯",
                "🥳🎉",
                "😍✨",
                "👑⚡",
                "🙏💐",
                "😭💔",
                "😎🔥",
                "💋❤️",
                "🫶✨"
            )
        )
    )
}

/**
 * Loads the 50 bundled 3D cartoon stickers (`assets/stickers/sticker-001.png`..`sticker-050.png`),
 * manages user-imported custom gallery stickers, and renders box-free/framed RGB neon text stickers,
 * committing them directly to WhatsApp, Messenger, Telegram, Instagram, etc. via
 * `InputConnectionCompat.commitContent()` (with an `ACTION_SEND` share-sheet fallback).
 */
object RgbStickerGenerator {

    private const val TAG = "RgbStickerGenerator"
    private const val STICKER_DIR = "stickers"
    private const val CUSTOM_STICKER_DIR = "custom_stickers"
    private const val MAX_CACHED_STICKERS = 12
    private const val MAX_CUSTOM_STICKERS = 60
    private const val STICKER_WIDTH = 512
    private const val STICKER_HEIGHT = 512
    private const val THUMBNAIL_SIZE = 240
    private const val PREFS_CUSTOM_STICKERS = "rakib_custom_stickers_prefs"
    private const val KEY_JUST_ADDED_MS = "custom_sticker_just_added_ms"

    private val thumbnailCache = android.util.LruCache<String, Bitmap>(80)

    private val _customStickersVersion = MutableStateFlow(0)
    val customStickersVersion: StateFlow<Int> = _customStickersVersion.asStateFlow()

    data class CustomStickerEntry(
        val id: String,
        val file: File,
        val createdAtMs: Long
    )

    data class StickerArtifact(
        val file: File,
        val uri: Uri,
        val bitmap: Bitmap,
        val phrase: String,
        val style: RgbStickerStyle,
        val mimeType: String = "image/png",
        val premiumStickerId: String? = null,
        val subtitleLabel: String? = null,
        val isCustomGalleryImage: Boolean = false
    )

    fun listCustomStickers(context: Context): List<CustomStickerEntry> {
        val dir = File(context.filesDir, CUSTOM_STICKER_DIR)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && (it.name.endsWith(".png", true) || it.name.endsWith(".webp", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                CustomStickerEntry(
                    id = file.nameWithoutExtension,
                    file = file,
                    createdAtMs = file.lastModified()
                )
            }
            .orEmpty()
    }

    fun markCustomStickerJustAdded(context: Context) {
        context.getSharedPreferences(PREFS_CUSTOM_STICKERS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_JUST_ADDED_MS, System.currentTimeMillis())
            .apply()
    }

    fun consumeCustomStickerJustAdded(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_CUSTOM_STICKERS, Context.MODE_PRIVATE)
        val ts = prefs.getLong(KEY_JUST_ADDED_MS, 0L)
        if (ts <= 0L) return false
        prefs.edit().remove(KEY_JUST_ADDED_MS).apply()
        return (System.currentTimeMillis() - ts) in 0L..120_000L
    }

    fun importCustomStickerFromUri(context: Context, uri: Uri): CustomStickerEntry? {
        return runCatching {
            val decoded = decodeScaledBitmapFromUri(context, uri, STICKER_WIDTH) ?: return@runCatching null
            val normalized = normalizeToStickerCanvas(decoded, STICKER_WIDTH)
            if (normalized !== decoded && !decoded.isRecycled) {
                decoded.recycle()
            }

            val dir = File(context.filesDir, CUSTOM_STICKER_DIR).apply {
                if (!exists()) mkdirs()
            }
            pruneOldCustomStickers(dir)

            val id = "custom_${System.currentTimeMillis()}"
            val outFile = File(dir, "$id.png")
            FileOutputStream(outFile).use { fos ->
                normalized.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            if (!normalized.isRecycled) {
                normalized.recycle()
            }
            _customStickersVersion.value = _customStickersVersion.value + 1
            CustomStickerEntry(
                id = id,
                file = outFile,
                createdAtMs = outFile.lastModified()
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed to import custom sticker from gallery URI", err)
        }.getOrNull()
    }

    fun deleteCustomSticker(context: Context, entry: CustomStickerEntry): Boolean {
        val deleted = runCatching { entry.file.delete() }.getOrDefault(false)
        synchronized(thumbnailCache) {
            thumbnailCache.remove("custom|${entry.id}|${entry.createdAtMs}")
        }
        if (deleted) {
            _customStickersVersion.value = _customStickersVersion.value + 1
        }
        return deleted
    }

    fun getCustomStickerThumbnail(context: Context, entry: CustomStickerEntry): Bitmap? {
        if (!entry.file.exists()) return null
        val cacheKey = "custom|${entry.id}|${entry.createdAtMs}"
        synchronized(thumbnailCache) {
            thumbnailCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        val decoded = runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(entry.file.absolutePath, boundsOpts)
            val sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, THUMBNAIL_SIZE)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(entry.file.absolutePath, decodeOpts) ?: return@runCatching null
            if (raw.width > THUMBNAIL_SIZE || raw.height > THUMBNAIL_SIZE) {
                val scale = THUMBNAIL_SIZE.toFloat() / max(raw.width, raw.height).coerceAtLeast(1)
                val targetW = (raw.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (raw.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                if (scaled !== raw && !raw.isRecycled) raw.recycle()
                scaled
            } else {
                raw
            }
        }.getOrNull() ?: return null

        synchronized(thumbnailCache) {
            thumbnailCache.put(cacheKey, decoded)
        }
        return decoded
    }

    fun generateCustomImageSticker(
        context: Context,
        entry: CustomStickerEntry,
        editorInfo: EditorInfo? = null
    ): StickerArtifact? {
        if (!entry.file.exists()) return null
        val bitmap = runCatching {
            BitmapFactory.decodeFile(
                entry.file.absolutePath,
                BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            )
        }.getOrNull() ?: return null
        return saveAndBuildArtifact(
            context = context,
            bitmap = bitmap,
            phrase = "Custom Sticker",
            style = RgbStickerStyle.TEXT_ONLY_TRANSPARENT,
            filePrefix = entry.id,
            editorInfo = editorInfo,
            isCustomGalleryImage = true
        )
    }

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val largest = max(w, h)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, reqMaxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > reqMaxDim) {
            while ((largest / inSampleSize) > reqMaxDim * 2) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun normalizeToStickerCanvas(source: Bitmap, targetSize: Int): Bitmap {
        val canvasBitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        canvasBitmap.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(canvasBitmap)

        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val margin = if (source.hasAlpha()) 12f else 22f
        val maxContentSpan = (targetSize - margin * 2f).coerceAtLeast(64f)
        val scale = maxContentSpan / max(srcW, srcH).toFloat()
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (targetSize - drawW) / 2f
        val top = (targetSize - drawH) / 2f
        val destRect = RectF(left, top, left + drawW, top + drawH)

        if (!source.hasAlpha()) {
            val corner = (minOf(drawW, drawH) * 0.14f).coerceIn(22f, 44f)
            val saveLayer = canvas.saveLayer(destRect, null)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(destRect, corner, corner, maskPaint)
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(source, null, destRect, imgPaint)
            canvas.restoreToCount(saveLayer)
        } else {
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, null, destRect, imgPaint)
        }
        return canvasBitmap
    }

    private fun pruneOldCustomStickers(dir: File) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size >= MAX_CUSTOM_STICKERS) {
            files.drop(MAX_CUSTOM_STICKERS - 1).forEach { runCatching { it.delete() } }
        }
    }

    fun getPremiumStickerThumbnail(context: Context, item: PremiumStickerItem): Bitmap? {
        val cacheKey = "premium|${item.id}"
        synchronized(thumbnailCache) {
            thumbnailCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        val decoded = runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(item.assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, THUMBNAIL_SIZE)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.assets.open(item.assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null
            if (raw.width > THUMBNAIL_SIZE || raw.height > THUMBNAIL_SIZE) {
                val scale = THUMBNAIL_SIZE.toFloat() / max(raw.width, raw.height).coerceAtLeast(1)
                val targetW = (raw.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (raw.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                if (scaled !== raw && !raw.isRecycled) raw.recycle()
                scaled
            } else {
                raw
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to load premium sticker thumbnail ${item.assetPath}", err)
        }.getOrNull() ?: return null

        synchronized(thumbnailCache) {
            thumbnailCache.put(cacheKey, decoded)
        }
        return decoded
    }

    fun getPremiumStickerPreviewBitmap(context: Context, item: PremiumStickerItem): Bitmap? {
        return runCatching {
            context.assets.open(item.assetPath).use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to load premium sticker preview ${item.assetPath}", err)
        }.getOrNull()
    }

    fun generatePremiumAssetSticker(
        context: Context,
        item: PremiumStickerItem,
        editorInfo: EditorInfo? = null
    ): StickerArtifact? {
        val bitmap = getPremiumStickerPreviewBitmap(context, item) ?: return null
        return saveAndBuildArtifact(
            context = context,
            bitmap = bitmap,
            phrase = item.title,
            style = RgbStickerStyle.TEXT_ONLY_TRANSPARENT,
            filePrefix = item.id,
            editorInfo = editorInfo,
            premiumStickerId = item.id,
            subtitleLabel = "${item.category.badge} ${item.category.title} • ${item.outfitDescription}"
        )
    }

    fun generateSticker(
        context: Context,
        rawPhrase: String,
        style: RgbStickerStyle = RgbStickerStyle.TEXT_ONLY_TRANSPARENT,
        editorInfo: EditorInfo? = null
    ): StickerArtifact? {
        val phrase = rawPhrase.trim().take(64)
        if (phrase.isEmpty()) return null

        val bitmap = renderStickerBitmap(context, phrase, style)
        return saveAndBuildArtifact(
            context = context,
            bitmap = bitmap,
            phrase = phrase,
            style = style,
            filePrefix = "rgb_sticker_${style.id}",
            editorInfo = editorInfo
        )
    }

    private fun saveAndBuildArtifact(
        context: Context,
        bitmap: Bitmap,
        phrase: String,
        style: RgbStickerStyle,
        filePrefix: String,
        editorInfo: EditorInfo?,
        premiumStickerId: String? = null,
        subtitleLabel: String? = null,
        isCustomGalleryImage: Boolean = false
    ): StickerArtifact? {
        val stickersDir = File(context.cacheDir, STICKER_DIR).apply {
            if (!exists()) mkdirs()
        }
        pruneOldStickers(stickersDir)

        // Prefer transparent WebP when the active chat app explicitly declares image/webp sticker support
        val preferWebp = shouldUseWebp(editorInfo)
        val ext = if (preferWebp) "webp" else "png"
        val mimeType = if (preferWebp) "image/webp" else "image/png"
        val outFile = File(stickersDir, "${filePrefix}_${System.currentTimeMillis()}.$ext")

        val saved = runCatching {
            FileOutputStream(outFile).use { fos ->
                if (preferWebp) {
                    val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSLESS
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    bitmap.compress(fmt, 100, fos)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                fos.flush()
            }
            true
        }.getOrDefault(false)

        if (!saved) {
            bitmap.recycle()
            return null
        }

        val authority = "${context.packageName}.stickerprovider"
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, authority, outFile)
        }.getOrNull() ?: run {
            bitmap.recycle()
            return null
        }

        return StickerArtifact(
            file = outFile,
            uri = contentUri,
            bitmap = bitmap,
            phrase = phrase,
            style = style,
            mimeType = mimeType,
            premiumStickerId = premiumStickerId,
            subtitleLabel = subtitleLabel,
            isCustomGalleryImage = isCustomGalleryImage
        )
    }

    private fun shouldUseWebp(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        return mimeTypes.any { mime ->
            ClipDescription.compareMimeTypes(mime, "image/webp")
        }
    }

    /**
     * Commits the generated WebP/PNG sticker directly to the active chat app via
     * `InputConnectionCompat.commitContent()`. Returns `true` if committed directly,
     * or launches a system share sheet fallback when the target field does not accept image content.
     */
    fun sendStickerToActiveApp(
        context: Context,
        inputConnection: InputConnection?,
        editorInfo: EditorInfo?,
        artifact: StickerArtifact
    ): Boolean {
        val mimeTypes = if (editorInfo != null) {
            EditorInfoCompat.getContentMimeTypes(editorInfo)
        } else {
            emptyArray()
        }

        val supportsArtifactMime = mimeTypes.any { mime ->
            ClipDescription.compareMimeTypes(mime, artifact.mimeType) ||
                ClipDescription.compareMimeTypes(mime, "image/webp") ||
                ClipDescription.compareMimeTypes(mime, "image/png") ||
                ClipDescription.compareMimeTypes(mime, "image/*")
        }

        if (supportsArtifactMime && inputConnection != null && editorInfo != null) {
            val targetPackage = editorInfo.packageName
            if (!targetPackage.isNullOrBlank()) {
                runCatching {
                    context.grantUriPermission(
                        targetPackage,
                        artifact.uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }

            val description = ClipDescription(artifact.phrase, arrayOf(artifact.mimeType))
            val inputContentInfo = InputContentInfoCompat(artifact.uri, description, null)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            } else {
                0
            }

            val committed = runCatching {
                InputConnectionCompat.commitContent(
                    inputConnection,
                    editorInfo,
                    inputContentInfo,
                    flags,
                    null
                )
            }.getOrDefault(false)

            if (committed) {
                return true
            }
        }

        shareStickerFallback(context, artifact)
        return false
    }

    fun shareStickerFallback(context: Context, artifact: StickerArtifact) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = artifact.mimeType
            putExtra(Intent.EXTRA_STREAM, artifact.uri)
            putExtra(Intent.EXTRA_TEXT, artifact.phrase)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Send 3D Sticker").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun renderStickerBitmap(
        context: Context,
        phrase: String,
        style: RgbStickerStyle
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(STICKER_WIDTH, STICKER_HEIGHT, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bitmap)

        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        if (style.isTransparentTextOnly) {
            renderBoxFreeTransparentRgbText(canvas, phrase, typeface, style)
            return bitmap
        }

        val horizontalCardMargin = 42f
        val innerTextPaddingX = 36f
        val maxTextWidth = (STICKER_WIDTH - (horizontalCardMargin + innerTextPaddingX) * 2).toInt().coerceAtLeast(180)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
        }

        val chosenSize = pickOptimalTextSize(phrase, textPaint, maxTextWidth, isTransparent = false)
        textPaint.textSize = chosenSize
        val textLayout = buildCenteredLayout(phrase, textPaint, maxTextWidth)

        val minCardHeight = 204f
        val maxCardHeight = STICKER_HEIGHT - 84f
        val cardHeight = (textLayout.height + 120f).coerceIn(minCardHeight, maxCardHeight)
        val cardTop = (STICKER_HEIGHT - cardHeight) / 2f
        val cardRect = RectF(
            horizontalCardMargin,
            cardTop,
            STICKER_WIDTH - horizontalCardMargin,
            cardTop + cardHeight
        )
        val cornerRadius = when (style) {
            RgbStickerStyle.MATRIX_PULSE -> 26f
            RgbStickerStyle.ROYAL_GOLD -> 34f
            else -> 46f
        }

        val neonBorderShader = LinearGradient(
            cardRect.left,
            cardRect.top,
            cardRect.right,
            cardRect.bottom,
            style.borderColors,
            null,
            Shader.TileMode.CLAMP
        )

        val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 20f
            shader = neonBorderShader
            maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, outerGlowPaint)

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            shader = LinearGradient(
                cardRect.left,
                cardRect.top,
                cardRect.right,
                cardRect.bottom,
                style.cardBgColors,
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardFillPaint)

        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        drawStyleBackdropArt(canvas, cardRect, style)

        val glassSheenRect = RectF(
            cardRect.left + 8f,
            cardRect.top + 8f,
            cardRect.right - 8f,
            cardRect.top + cardHeight * 0.42f
        )
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                glassSheenRect.top,
                0f,
                glassSheenRect.bottom,
                Color.parseColor("#26FFFFFF"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(glassSheenRect, cornerRadius - 6f, cornerRadius - 6f, sheenPaint)
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 7f
            shader = neonBorderShader
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, borderPaint)

        if (style == RgbStickerStyle.ROYAL_GOLD || style == RgbStickerStyle.MATRIX_PULSE) {
            val innerRect = RectF(
                cardRect.left + 12f,
                cardRect.top + 12f,
                cardRect.right - 12f,
                cardRect.bottom - 12f
            )
            val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2f
                color = style.accentPrimary
                alpha = 115
            }
            canvas.drawRoundRect(innerRect, (cornerRadius - 8f).coerceAtLeast(10f), (cornerRadius - 8f).coerceAtLeast(10f), innerStroke)
        }

        val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 23f
            color = style.accentPrimary
            alpha = 215
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(style.accentSymbol, cardRect.left + 32f, cardRect.top + 38f, sparklePaint)
        sparklePaint.color = style.accentSecondary
        canvas.drawText(style.accentSymbol, cardRect.right - 32f, cardRect.bottom - 20f, sparklePaint)

        val textOriginX = cardRect.left + (cardRect.width() - maxTextWidth) / 2f
        val textOriginY = cardRect.centerY() - textLayout.height / 2f - 4f

        val textHaloPaint = TextPaint(textPaint).apply {
            shader = null
            color = style.haloColor
            maskFilter = BlurMaskFilter(13f, BlurMaskFilter.Blur.NORMAL)
        }
        val haloLayout = buildCenteredLayout(phrase, textHaloPaint, maxTextWidth)

        canvas.save()
        canvas.translate(textOriginX, textOriginY)
        haloLayout.draw(canvas)

        textPaint.shader = LinearGradient(
            0f,
            0f,
            maxTextWidth.toFloat(),
            textLayout.height.toFloat(),
            style.textColors,
            null,
            Shader.TileMode.CLAMP
        )
        val gradientLayout = buildCenteredLayout(phrase, textPaint, maxTextWidth)
        gradientLayout.draw(canvas)
        canvas.restore()

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14.5f
            this.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = style.accentSecondary
            alpha = 165
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.16f
        }
        canvas.drawText("RAKIB OFFICIAL", cardRect.centerX(), cardRect.bottom - 18f, brandPaint)

        return bitmap
    }

    private fun isEmojiOnlyPhrase(phrase: String): Boolean {
        return phrase.none { ch ->
            Character.isLetterOrDigit(ch) || ch in '\u0980'..'\u09FF' || ch in '\u0900'..'\u097F'
        }
    }

    private fun renderBoxFreeTransparentRgbText(
        canvas: Canvas,
        phrase: String,
        typeface: Typeface,
        style: RgbStickerStyle
    ) {
        val horizontalMargin = 28
        val maxTextWidth = (STICKER_WIDTH - horizontalMargin * 2).coerceAtLeast(220)
        val emojiOnly = isEmojiOnlyPhrase(phrase)

        val basePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
        }

        val chosenSize = pickOptimalTextSize(phrase, basePaint, maxTextWidth, isTransparent = true, emojiOnly = emojiOnly)
        basePaint.textSize = chosenSize
        val measureLayout = buildCenteredLayout(phrase, basePaint, maxTextWidth)

        val originX = (STICKER_WIDTH - maxTextWidth) / 2f
        val originY = (STICKER_HEIGHT - measureLayout.height) / 2f

        val rgbShader = LinearGradient(
            0f,
            0f,
            maxTextWidth.toFloat(),
            measureLayout.height.toFloat().coerceAtLeast(chosenSize),
            style.textColors,
            null,
            Shader.TileMode.CLAMP
        )

        canvas.save()
        canvas.translate(originX, originY)

        if (!emojiOnly) {
            val outerGlowPaint = TextPaint(basePaint).apply {
                this.style = Paint.Style.FILL_AND_STROKE
                strokeWidth = (chosenSize * 0.14f).coerceIn(5f, 12f)
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                shader = rgbShader
                alpha = 215
                maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL)
            }
            buildCenteredLayout(phrase, outerGlowPaint, maxTextWidth).draw(canvas)

            val contourPaint = TextPaint(basePaint).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = (chosenSize * 0.10f).coerceIn(4f, 8.5f)
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                shader = null
                color = Color.parseColor("#E6090B14")
            }
            buildCenteredLayout(phrase, contourPaint, maxTextWidth).draw(canvas)
        } else {
            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = style.haloColor
                alpha = 110
                maskFilter = BlurMaskFilter(34f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(maxTextWidth / 2f, measureLayout.height / 2f, chosenSize * 0.65f, auraPaint)
        }

        val fillPaint = TextPaint(basePaint).apply {
            this.style = Paint.Style.FILL
            shader = if (emojiOnly) null else rgbShader
        }
        buildCenteredLayout(phrase, fillPaint, maxTextWidth).draw(canvas)

        canvas.restore()
    }

    private fun drawStyleBackdropArt(canvas: Canvas, rect: RectF, style: RgbStickerStyle) {
        when (style) {
            RgbStickerStyle.TEXT_ONLY_TRANSPARENT -> Unit
            RgbStickerStyle.GALAXY_NEON -> {
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.FILL
                }
                val coords = listOf(
                    0.14f to 0.24f, 0.28f to 0.18f, 0.72f to 0.20f, 0.86f to 0.30f,
                    0.18f to 0.78f, 0.36f to 0.84f, 0.68f to 0.82f, 0.84f to 0.72f,
                    0.50f to 0.14f, 0.90f to 0.52f, 0.10f to 0.50f
                )
                coords.forEachIndexed { idx, (fx, fy) ->
                    starPaint.color = if (idx % 2 == 0) style.accentSecondary else Color.WHITE
                    starPaint.alpha = if (idx % 3 == 0) 200 else 120
                    val radius = if (idx % 3 == 0) 3.6f else 2.2f
                    canvas.drawCircle(rect.left + rect.width() * fx, rect.top + rect.height() * fy, radius, starPaint)
                }
            }
            RgbStickerStyle.MATRIX_PULSE -> {
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = style.accentPrimary
                    alpha = 32
                }
                var x = rect.left + 32f
                while (x < rect.right) {
                    canvas.drawLine(x, rect.top, x, rect.bottom, gridPaint)
                    x += 36f
                }
            }
            RgbStickerStyle.FIRE_WAVE -> {
                val wavePath = Path()
                val baseY = rect.bottom - 34f
                wavePath.moveTo(rect.left, baseY)
                val steps = 24
                for (i in 0..steps) {
                    val ratio = i.toFloat() / steps
                    val x = rect.left + rect.width() * ratio
                    val y = baseY + (sin(ratio * 4f * PI) * 9f).toFloat()
                    wavePath.lineTo(x, y)
                }
                val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 5f
                    shader = LinearGradient(
                        rect.left, baseY, rect.right, baseY,
                        style.borderColors, null, Shader.TileMode.CLAMP
                    )
                    alpha = 140
                }
                canvas.drawPath(wavePath, wavePaint)
            }
            RgbStickerStyle.ELECTRIC_CYAN -> {
                val scanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                    color = style.accentPrimary
                    alpha = 26
                }
                var y = rect.top + 22f
                while (y < rect.bottom) {
                    canvas.drawLine(rect.left, y, rect.right, y, scanPaint)
                    y += 18f
                }
            }
            RgbStickerStyle.VICE_CITY_SUNSET, RgbStickerStyle.ROYAL_GOLD -> {
                val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.FILL
                    color = style.accentPrimary
                    alpha = 28
                    maskFilter = BlurMaskFilter(36f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawCircle(rect.left + rect.width() * 0.22f, rect.top + rect.height() * 0.25f, 68f, orbPaint)
                orbPaint.color = style.accentSecondary
                canvas.drawCircle(rect.right - rect.width() * 0.22f, rect.bottom - rect.height() * 0.25f, 68f, orbPaint)
            }
        }
    }

    private fun pickOptimalTextSize(
        phrase: String,
        paint: TextPaint,
        maxWidth: Int,
        isTransparent: Boolean,
        emojiOnly: Boolean = false
    ): Float {
        val candidates = when {
            emojiOnly && isTransparent -> floatArrayOf(156f, 136f, 118f, 96f, 80f, 64f)
            isTransparent -> floatArrayOf(92f, 80f, 70f, 62f, 54f, 46f, 38f, 32f)
            else -> floatArrayOf(68f, 60f, 52f, 46f, 40f, 34f, 29f)
        }
        val maxHeight = if (isTransparent) 380 else 270
        for (size in candidates) {
            paint.textSize = size
            val layout = buildCenteredLayout(phrase, paint, maxWidth)
            if (layout.lineCount <= 3 && layout.height <= maxHeight) {
                return size
            }
        }
        return if (isTransparent) 28f else 26f
    }

    private fun buildCenteredLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.08f)
            .setIncludePad(false)
            .build()
    }

    private fun pruneOldStickers(dir: File) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size > MAX_CACHED_STICKERS) {
            files.drop(MAX_CACHED_STICKERS).forEach { runCatching { it.delete() } }
        }
    }
}
