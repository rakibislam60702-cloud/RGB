package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.runtime.Immutable
import com.example.ui.theme.KeyboardThemesCatalog
import kotlin.math.abs

@Immutable
data class KeyboardBackgroundItem(
    val id: String,
    val title: String,
    val category: String,
    val familyName: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val glowColor: Long,
    val style: Int,
    val linkedThemeId: Int? = null
)

/**
 * 108 unique categorized keyboard backgrounds:
 * - 90 backgrounds paired 1-to-1 with the 90 Premium Themes (never duplicated).
 * - 18 additional curated studio backgrounds across categories.
 * Every background renders offline cleanly with graceful fallback and can be saved locally to disk.
 */
object KeyboardBackgroundGallery {

    val categories: List<String> = listOf(
        "All",
        "Glass & Crystal",
        "Black & Luxury",
        "Blue & Ocean",
        "Cyber & Neon",
        "Space & Aurora",
        "Metal & Carbon",
        "Sunset & Pastel",
        "Nature & Mist",
        "Minimal & Ice"
    )

    private fun mapFamilyToGalleryCategory(family: String): String = when (family) {
        "Liquid Glass", "Crystal Glass", "Diamond Crystal", "Holographic" -> "Glass & Crystal"
        "Premium Black", "Black & Gold Luxury", "AMOLED Dark", "Rose Gold" -> "Black & Luxury"
        "Royal Blue", "Ocean Blue", "Deep Sea", "Midnight Blue" -> "Blue & Ocean"
        "Neon Gaming", "Cyberpunk", "Futuristic Tech", "Electric Violet" -> "Cyber & Neon"
        "Aurora Lights", "Galaxy Space", "Deep Universe", "Purple Dream" -> "Space & Aurora"
        "Titanium Metal", "Silver Chrome", "Carbon Fiber" -> "Metal & Carbon"
        "Sunset Gradient", "Soft Pastel" -> "Sunset & Pastel"
        "Nature Forest", "Mountain Mist", "Emerald Green" -> "Nature & Mist"
        "Minimal White", "Arctic Ice" -> "Minimal & Ice"
        else -> "Glass & Crystal"
    }

    private val themeMatchedBackgrounds: List<KeyboardBackgroundItem> = KeyboardThemesCatalog.allThemes.map { theme ->
        KeyboardBackgroundItem(
            id = theme.defaultBackgroundId,
            title = theme.name.replace(" — ", " · "),
            category = mapFamilyToGalleryCategory(theme.category),
            familyName = theme.category,
            primaryColor = theme.photoPrimaryColor,
            secondaryColor = theme.photoSecondaryColor,
            glowColor = theme.photoGlowColor,
            style = theme.backdropStyle,
            linkedThemeId = theme.id
        )
    }

    private val bonusGalleryBackgrounds: List<KeyboardBackgroundItem> = listOf(
        KeyboardBackgroundItem("bg_extra_sapphire_mist", "Sapphire Water Mist", "Glass & Crystal", "Liquid Glass", 0xFF061A33, 0xFF144B75, 0x9938BDF8, 0),
        KeyboardBackgroundItem("bg_extra_opal_prism", "Opal Glass Prism", "Glass & Crystal", "Holographic", 0xFF181133, 0xFF3E266B, 0x99F0ABFC, 1),
        KeyboardBackgroundItem("bg_extra_obsidian_silk", "Obsidian Gold Silk", "Black & Luxury", "Black & Gold Luxury", 0xFF0C0906, 0xFF2B2010, 0x99F5C84C, 4),
        KeyboardBackgroundItem("bg_extra_velvet_rose", "Rose Quartz Silk", "Black & Luxury", "Rose Gold", 0xFF291420, 0xFF6B334B, 0x99FDA4AF, 8),
        KeyboardBackgroundItem("bg_extra_pacific_depth", "Pacific Twilight", "Blue & Ocean", "Ocean Blue", 0xFF041A2B, 0xFF0E4D75, 0x9900E5FF, 7),
        KeyboardBackgroundItem("bg_extra_indigo_tide", "Indigo Night Tide", "Blue & Ocean", "Midnight Blue", 0xFF050B21, 0xFF142A66, 0x99818CF8, 2),
        KeyboardBackgroundItem("bg_extra_neon_grid", "Neon Horizon Grid", "Cyber & Neon", "Neon Gaming", 0xFF070C1A, 0xFF12304D, 0x9900F5D4, 11),
        KeyboardBackgroundItem("bg_extra_tokyo_dusk", "Neo Tokyo Rain", "Cyber & Neon", "Cyberpunk", 0xFF14071F, 0xFF3E1048, 0x99F43F5E, 11),
        KeyboardBackgroundItem("bg_extra_polar_arc", "Polar Aurora Arc", "Space & Aurora", "Aurora Lights", 0xFF051824, 0xFF0F4C54, 0x992DD4BF, 2),
        KeyboardBackgroundItem("bg_extra_nebula_veil", "Andromeda Veil", "Space & Aurora", "Galaxy Space", 0xFF09061C, 0xFF241354, 0x99A855F7, 3),
        KeyboardBackgroundItem("bg_extra_carbon_sport", "Carbon GT Weave", "Metal & Carbon", "Carbon Fiber", 0xFF0A0D12, 0xFF202634, 0x88F97316, 5),
        KeyboardBackgroundItem("bg_extra_titanium_line", "Brushed Steel Line", "Metal & Carbon", "Titanium Metal", 0xFF121822, 0xFF324054, 0x8893C5FD, 6),
        KeyboardBackgroundItem("bg_extra_sunset_cloud", "Crimson Sunset Cloud", "Sunset & Pastel", "Sunset Gradient", 0xFF2A0C1E, 0xFF8C2A44, 0x99FB923C, 8),
        KeyboardBackgroundItem("bg_extra_pastel_bloom", "Soft Lavender Bloom", "Sunset & Pastel", "Soft Pastel", 0xFFE9E6FB, 0xFFD9EBFC, 0x88A78BFA, 9),
        KeyboardBackgroundItem("bg_extra_pine_fog", "Emerald Pine Fog", "Nature & Mist", "Nature Forest", 0xFF06190F, 0xFF124028, 0x884ADE80, 9),
        KeyboardBackgroundItem("bg_extra_alpine_dusk", "Alpine Peak Dusk", "Nature & Mist", "Mountain Mist", 0xFF0D1826, 0xFF2B435E, 0x887DD3FC, 10),
        KeyboardBackgroundItem("bg_extra_porcelain", "Porcelain Studio", "Minimal & Ice", "Minimal White", 0xFFEEF2F7, 0xFFDDE5F0, 0x6660A5FA, 6),
        KeyboardBackgroundItem("bg_extra_glacier_ridge", "Glacier Ice Ridge", "Minimal & Ice", "Arctic Ice", 0xFFD2ECFA, 0xFFAEDBF2, 0x880284C7, 10)
    )

    val allBackgrounds: List<KeyboardBackgroundItem> = themeMatchedBackgrounds + bonusGalleryBackgrounds

    fun findById(id: String?): KeyboardBackgroundItem? {
        if (id.isNullOrBlank()) return null
        return allBackgrounds.firstOrNull { it.id == id }
    }

    fun byCategory(category: String): List<KeyboardBackgroundItem> {
        if (category == "All" || category.isBlank()) return allBackgrounds
        return allBackgrounds.filter { it.category.equals(category, ignoreCase = true) }
    }

    fun search(query: String, category: String = "All"): List<KeyboardBackgroundItem> {
        val base = byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter {
            it.title.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.familyName.lowercase().contains(q)
        }
    }

    /**
     * Renders a crisp offline keyboard background Bitmap matching the item's exact style & palette.
     * Uses RGB_565 when opaque to halve memory footprint on low-RAM Android devices.
     */
    fun renderBitmap(item: KeyboardBackgroundItem, w: Int = 960, h: Int = 480): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(16), h.coerceAtLeast(16), Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        val wf = bmp.width.toFloat()
        val hf = bmp.height.toFloat()
        val c0 = item.primaryColor.toInt()
        val c1 = item.secondaryColor.toInt()
        val glow = item.glowColor.toInt()
        val seed = abs(item.id.hashCode())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, wf, hf,
            intArrayOf(c0, c1, blend(c0, c1, 0.25f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, wf, hf, paint)
        paint.shader = null

        when (item.style % 12) {
            0 -> { // Liquid glass caustic orbs
                paint.shader = RadialGradient(wf * 0.22f, hf * 0.25f, wf * 0.45f, intArrayOf(withAlpha(glow, 185), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
                paint.shader = RadialGradient(wf * 0.78f, hf * 0.76f, wf * 0.38f, intArrayOf(Color.argb(65, 255, 255, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
            }
            1 -> { // Crystal facets
                val p1 = Path().apply {
                    moveTo(0f, hf * 0.14f); lineTo(wf * 0.38f, 0f); lineTo(wf * 0.55f, hf * 0.56f); lineTo(wf * 0.16f, hf); lineTo(0f, hf * 0.84f); close()
                }
                paint.color = withAlpha(glow, 72)
                canvas.drawPath(p1, paint)
                val p2 = Path().apply {
                    moveTo(wf * 0.58f, 0f); lineTo(wf, 0f); lineTo(wf, hf * 0.65f); lineTo(wf * 0.72f, hf * 0.90f); close()
                }
                paint.color = Color.argb(30, 255, 255, 255)
                canvas.drawPath(p2, paint)
            }
            2 -> { // Aurora flowing ribbon
                val wave = Path().apply {
                    moveTo(-20f, hf * 0.60f)
                    cubicTo(wf * 0.28f, hf * 0.18f, wf * 0.62f, hf * 0.92f, wf + 20f, hf * 0.34f)
                    lineTo(wf + 20f, hf * 0.68f)
                    cubicTo(wf * 0.66f, hf * 1.08f, wf * 0.28f, hf * 0.48f, -20f, hf * 0.88f)
                    close()
                }
                paint.color = withAlpha(glow, 102)
                canvas.drawPath(wave, paint)
            }
            3 -> { // Deep space nebula starfield
                paint.shader = RadialGradient(wf * 0.72f, hf * 0.30f, wf * 0.48f, intArrayOf(withAlpha(glow, 155), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
                paint.shader = null
                for (i in 0..38) {
                    val sx = ((i * 197 + seed) % bmp.width).toFloat()
                    val sy = ((i * 131 + seed * 3) % bmp.height).toFloat()
                    paint.color = Color.argb(95 + (i % 4) * 38, 255, 255, 255)
                    canvas.drawCircle(sx, sy, 1.5f + (i % 3) * 0.9f, paint)
                }
            }
            4 -> { // Luxury diagonal sheen beams
                paint.strokeWidth = 6f
                paint.color = withAlpha(glow, 96)
                canvas.drawLine(wf * 0.08f, hf, wf * 0.42f, 0f, paint)
                paint.strokeWidth = 3f
                paint.color = withAlpha(glow, 68)
                canvas.drawLine(wf * 0.56f, hf, wf * 0.90f, 0f, paint)
                paint.shader = RadialGradient(wf * 0.5f, hf * 0.45f, wf * 0.55f, intArrayOf(withAlpha(glow, 52), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
            }
            5 -> { // Carbon diagonal twill weave
                val step = (wf / 24f).coerceAtLeast(18f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = step * 0.28f
                paint.color = withAlpha(glow, 34)
                var x = -hf
                while (x < wf + hf) {
                    canvas.drawLine(x, 0f, x + hf, hf, paint)
                    x += step
                }
                paint.style = Paint.Style.FILL
            }
            6 -> { // Brushed metallic sheen
                val step = (hf / 42f).coerceAtLeast(5f)
                paint.strokeWidth = 2f
                var y = 0f
                var idx = 0
                while (y < hf) {
                    paint.color = if (idx % 2 == 0) Color.argb(18, 255, 255, 255) else withAlpha(glow, 22)
                    canvas.drawLine(0f, y, wf, y, paint)
                    y += step
                    idx++
                }
            }
            7 -> { // Ocean swell & caustics
                val swell = Path().apply {
                    moveTo(0f, hf * 0.56f)
                    cubicTo(wf * 0.30f, hf * 0.36f, wf * 0.66f, hf * 0.80f, wf, hf * 0.50f)
                    lineTo(wf, hf); lineTo(0f, hf); close()
                }
                paint.color = withAlpha(glow, 88)
                canvas.drawPath(swell, paint)
                paint.shader = RadialGradient(wf * 0.30f, hf * 0.20f, wf * 0.46f, intArrayOf(withAlpha(glow, 110), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
            }
            8 -> { // Horizon sunset
                paint.shader = LinearGradient(0f, 0f, 0f, hf, intArrayOf(Color.TRANSPARENT, withAlpha(glow, 118), withAlpha(c1, 168)), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
                paint.shader = RadialGradient(wf * 0.5f, hf * 0.58f, hf * 0.58f, intArrayOf(Color.argb(95, 255, 255, 255), withAlpha(glow, 70), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, wf, hf, paint)
            }
            9 -> { // Botanical canopy / pastel bokeh
                for (b in 0..14) {
                    val bx = ((b * 181 + seed) % bmp.width).toFloat()
                    val by = ((b * 127 + seed) % bmp.height).toFloat()
                    paint.color = withAlpha(glow, 38)
                    canvas.drawCircle(bx, by, (wf * 0.05f) + (b % 4) * (wf * 0.028f), paint)
                }
            }
            10 -> { // Mountain ridge silhouette
                val back = Path().apply {
                    moveTo(0f, hf); lineTo(0f, hf * 0.64f); lineTo(wf * 0.25f, hf * 0.32f)
                    lineTo(wf * 0.50f, hf * 0.60f); lineTo(wf * 0.78f, hf * 0.28f); lineTo(wf, hf * 0.56f); lineTo(wf, hf); close()
                }
                paint.color = withAlpha(glow, 58)
                canvas.drawPath(back, paint)
                val front = Path().apply {
                    moveTo(0f, hf); lineTo(0f, hf * 0.76f); lineTo(wf * 0.34f, hf * 0.46f)
                    lineTo(wf * 0.66f, hf * 0.72f); lineTo(wf, hf * 0.42f); lineTo(wf, hf); close()
                }
                paint.color = withAlpha(c0, 172)
                canvas.drawPath(front, paint)
            }
            else -> { // Futuristic micro-grid circuit
                val step = (wf / 14f).coerceAtLeast(36f)
                paint.strokeWidth = 1.6f
                paint.color = withAlpha(glow, 48)
                var gx = step
                while (gx < wf) {
                    canvas.drawLine(gx, 0f, gx, hf, paint)
                    gx += step
                }
                var gy = step
                while (gy < hf) {
                    canvas.drawLine(0f, gy, wf, gy, paint)
                    gy += step
                }
            }
        }
        return bmp
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun blend(a: Int, b: Int, t: Float): Int {
        val inv = 1f - t
        return Color.rgb(
            (Color.red(a) * inv + Color.red(b) * t).toInt().coerceIn(0, 255),
            (Color.green(a) * inv + Color.green(b) * t).toInt().coerceIn(0, 255),
            (Color.blue(a) * inv + Color.blue(b) * t).toInt().coerceIn(0, 255)
        )
    }
}
