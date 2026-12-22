package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.min

enum class KeySurfaceStyle {
    FROSTED_GLASS,
    LIQUID_PILL,
    MATTE_OBSIDIAN,
    BRUSHED_METAL,
    CARBON_WEAVE,
    CRYSTAL_FACET,
    CERAMIC_SOFT,
    NEON_SLATE,
    CHROME_MIRROR,
    HOLO_SHEEN,
    VELVET_DARK,
    BOTANICAL_SILK,
    FROSTED_ARCTIC
}

enum class KeyBorderStyle {
    HAIRLINE,
    DOUBLE_RIM,
    TOP_HIGHLIGHT,
    BEVEL_3D,
    GLASS_EDGE,
    CORNER_ACCENT,
    SOFT_GLOW,
    NONE
}

data class KeyboardThemeItem(
    val id: Int,
    val name: String,
    val category: String,
    val isGlassEffect: Boolean,
    val deckBackground: Long,
    val keyBackground: Long,
    val keyBorder: Long,
    val keyText: Long,
    val accentColor: Long,
    val specialKeyBackground: Long,
    val specialKeyText: Long,
    val photoPrimaryColor: Long,
    val photoSecondaryColor: Long,
    val photoGlowColor: Long,
    val backdropStyle: Int,
    val variantLabel: String = "Signature",
    val description: String = "",
    val surfaceStyle: KeySurfaceStyle = KeySurfaceStyle.MATTE_OBSIDIAN,
    val borderStyle: KeyBorderStyle = KeyBorderStyle.HAIRLINE,
    val keyCornerRadiusDp: Float = 8f,
    val keyElevationDp: Float = 2f,
    val keySurfaceAlpha: Float = 1f,
    val borderWidthDp: Float = 0.85f,
    val keyGradientTop: Long = keyBackground,
    val keyGradientBottom: Long = keyBackground,
    val specialKeyTop: Long = specialKeyBackground,
    val specialKeyBottom: Long = specialKeyBackground,
    val pressedKeyColor: Long = accentColor,
    val pressedKeyText: Long = 0xFFFFFFFF,
    val toolbarBg: Long = deckBackground,
    val toolbarIconColor: Long = keyText,
    val suggestionBg: Long = specialKeyBackground,
    val suggestionText: Long = keyText,
    val suggestionHighlight: Long = accentColor,
    val shadowColor: Long = 0x66000000,
    val highlightColor: Long = 0x33FFFFFF,
    val defaultBackgroundId: String = "tbg_$id"
)

fun KeyboardThemeItem.toDeckColor(): Color = Color(deckBackground)
fun KeyboardThemeItem.toKeyColor(): Color = Color(keyBackground)
fun KeyboardThemeItem.toKeyTopColor(): Color = Color(keyGradientTop)
fun KeyboardThemeItem.toKeyBottomColor(): Color = Color(keyGradientBottom)
fun KeyboardThemeItem.toBorderColor(): Color = Color(keyBorder)
fun KeyboardThemeItem.toTextColor(): Color = Color(keyText)
fun KeyboardThemeItem.toAccentColor(): Color = Color(accentColor)
fun KeyboardThemeItem.toSpecialKeyColor(): Color = Color(specialKeyBackground)
fun KeyboardThemeItem.toSpecialTopColor(): Color = Color(specialKeyTop)
fun KeyboardThemeItem.toSpecialBottomColor(): Color = Color(specialKeyBottom)
fun KeyboardThemeItem.toSpecialTextColor(): Color = Color(specialKeyText)
fun KeyboardThemeItem.toPressedKeyColor(): Color = Color(pressedKeyColor)
fun KeyboardThemeItem.toPressedTextColor(): Color = Color(pressedKeyText)
fun KeyboardThemeItem.toToolbarBgColor(): Color = Color(toolbarBg)
fun KeyboardThemeItem.toToolbarIconColor(): Color = Color(toolbarIconColor)
fun KeyboardThemeItem.toSuggestionBgColor(): Color = Color(suggestionBg)
fun KeyboardThemeItem.toSuggestionTextColor(): Color = Color(suggestionText)
fun KeyboardThemeItem.toSuggestionHighlightColor(): Color = Color(suggestionHighlight)
fun KeyboardThemeItem.toShadowColor(): Color = Color(shadowColor)
fun KeyboardThemeItem.toHighlightColor(): Color = Color(highlightColor)

/**
 * Renders 12 distinct, high-craft procedural theme backdrops inside Compose previews,
 * matching the Android Canvas renderer inside RgbKeyboardView.
 */
@Composable
fun ThemeBuiltInPhotoBackdrop(
    theme: KeyboardThemeItem,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val primary = Color(theme.photoPrimaryColor)
        val secondary = Color(theme.photoSecondaryColor)
        val glow = Color(theme.photoGlowColor)
        val seed = abs(theme.id * 73 + theme.name.hashCode())

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary, primary.copy(alpha = 0.96f)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        when (theme.backdropStyle % 12) {
            0 -> { // Liquid glass caustic orbs
                val c1 = Offset(w * 0.20f, h * 0.26f)
                val r1 = min(w, h) * 0.72f
                drawCircle(
                    brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.72f), Color.Transparent), c1, r1),
                    radius = r1,
                    center = c1
                )
                val c2 = Offset(w * 0.82f, h * 0.74f)
                val r2 = min(w, h) * 0.58f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), c2, r2),
                    radius = r2,
                    center = c2
                )
            }
            1 -> { // Crystal geometric facets
                val facet = Path().apply {
                    moveTo(0f, h * 0.15f)
                    lineTo(w * 0.38f, 0f)
                    lineTo(w * 0.56f, h * 0.55f)
                    lineTo(w * 0.16f, h)
                    lineTo(0f, h * 0.82f)
                    close()
                }
                drawPath(facet, color = glow.copy(alpha = 0.26f))
                val facet2 = Path().apply {
                    moveTo(w * 0.56f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.62f)
                    lineTo(w * 0.70f, h * 0.88f)
                    close()
                }
                drawPath(facet2, color = Color.White.copy(alpha = 0.10f))
            }
            2 -> { // Aurora flowing ribbons
                val wave = Path().apply {
                    moveTo(-w * 0.05f, h * 0.62f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.62f, h * 0.90f, w * 1.05f, h * 0.36f)
                    lineTo(w * 1.05f, h * 0.68f)
                    cubicTo(w * 0.66f, h * 1.05f, w * 0.28f, h * 0.50f, -w * 0.05f, h * 0.88f)
                    close()
                }
                drawPath(wave, color = glow.copy(alpha = 0.38f))
            }
            3 -> { // Deep space nebula starfield
                val c = Offset(w * 0.74f, h * 0.28f)
                val rad = min(w, h) * 0.78f
                drawCircle(
                    brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.60f), Color.Transparent), c, rad),
                    radius = rad,
                    center = c
                )
                for (i in 0..18) {
                    val sx = ((i * 179 + seed) % 1000) / 1000f * w
                    val sy = ((i * 113 + seed * 3) % 1000) / 1000f * h
                    drawCircle(Color.White.copy(alpha = 0.30f + (i % 3) * 0.18f), 1.1f + (i % 3) * 0.5f, Offset(sx, sy))
                }
            }
            4 -> { // Luxury gold/chrome diagonal light bands
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, glow.copy(alpha = 0.24f), Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawLine(glow.copy(alpha = 0.42f), Offset(w * 0.08f, h), Offset(w * 0.42f, 0f), strokeWidth = 2.5f)
                drawLine(glow.copy(alpha = 0.28f), Offset(w * 0.58f, h), Offset(w * 0.92f, 0f), strokeWidth = 1.5f)
            }
            5 -> { // Carbon diagonal weave texture
                val step = min(w, h) * 0.12f
                val weaveCol = glow.copy(alpha = 0.14f)
                var x = -h
                while (x < w + h) {
                    drawLine(weaveCol, Offset(x, 0f), Offset(x + h, h), strokeWidth = step * 0.24f)
                    x += step
                }
            }
            6 -> { // Brushed titanium / metallic sheen
                var y = 0f
                val step = (h / 18f).coerceAtLeast(3f)
                var idx = 0
                while (y < h) {
                    drawLine(
                        color = if (idx % 2 == 0) Color.White.copy(alpha = 0.06f) else glow.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f
                    )
                    y += step
                    idx++
                }
            }
            7 -> { // Ocean caustics & layered swell
                val swell = Path().apply {
                    moveTo(0f, h * 0.58f)
                    cubicTo(w * 0.30f, h * 0.40f, w * 0.65f, h * 0.78f, w, h * 0.52f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(swell, color = glow.copy(alpha = 0.32f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.40f), Color.Transparent), Offset(w * 0.32f, h * 0.20f), min(w, h) * 0.6f),
                    radius = min(w, h) * 0.6f,
                    center = Offset(w * 0.32f, h * 0.20f)
                )
            }
            8 -> { // Horizon sunset layered glow
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, glow.copy(alpha = 0.45f), secondary.copy(alpha = 0.65f))
                    )
                )
                val sunCenter = Offset(w * 0.50f, h * 0.58f)
                val sunR = min(w, h) * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), glow.copy(alpha = 0.28f), Color.Transparent), sunCenter, sunR),
                    radius = sunR,
                    center = sunCenter
                )
            }
            9 -> { // Botanical forest / mist bokeh
                for (b in 0..8) {
                    val bx = ((b * 167 + seed) % 1000) / 1000f * w
                    val by = ((b * 131 + seed) % 1000) / 1000f * h
                    val r = min(w, h) * (0.12f + (b % 3) * 0.08f)
                    drawCircle(glow.copy(alpha = 0.14f), r, Offset(bx, by))
                }
            }
            10 -> { // Mountain ridge silhouette
                val backRidge = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.65f)
                    lineTo(w * 0.25f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.60f)
                    lineTo(w * 0.78f, h * 0.28f)
                    lineTo(w, h * 0.56f)
                    lineTo(w, h)
                    close()
                }
                drawPath(backRidge, color = glow.copy(alpha = 0.20f))
                val frontRidge = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.76f)
                    lineTo(w * 0.34f, h * 0.48f)
                    lineTo(w * 0.66f, h * 0.72f)
                    lineTo(w, h * 0.42f)
                    lineTo(w, h)
                    close()
                }
                drawPath(frontRidge, color = primary.copy(alpha = 0.65f))
            }
            else -> { // Futuristic micro-grid circuit
                val step = min(w, h) * 0.18f
                val gridColor = glow.copy(alpha = 0.16f)
                var gx = step
                while (gx < w) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 0.9f)
                    gx += step
                }
                var gy = step
                while (gy < h) {
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 0.9f)
                    gy += step
                }
                drawRect(
                    color = glow.copy(alpha = 0.24f),
                    topLeft = Offset(w * 0.06f, h * 0.10f),
                    size = Size(w * 0.88f, h * 0.80f),
                    style = Stroke(width = 1.2f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * 90 completely distinct Premium Keyboard Themes organized across 30 curated design families
 * (3 structurally & visually distinct variations per family, IDs 101..190).
 * Every old theme preset (1..51) has been completely removed and replaced.
 */
object KeyboardThemesCatalog {

    private data class FamilySpec(
        val familyName: String,
        val isLight: Boolean,
        val isGlass: Boolean,
        val backdropStyle: Int,
        val primarySurface: KeySurfaceStyle,
        val altSurfaceA: KeySurfaceStyle,
        val altSurfaceB: KeySurfaceStyle,
        val borderStyleA: KeyBorderStyle,
        val borderStyleB: KeyBorderStyle,
        val borderStyleC: KeyBorderStyle,
        val accentHex: Long,
        val secondaryAccentHex: Long,
        val tertiaryAccentHex: Long,
        val baseDarkHex: Long,
        val baseMidHex: Long,
        val keyBaseHex: Long,
        val keyAltHex: Long,
        val specialBaseHex: Long,
        val photoGlowHex: Long,
        val baseCornerDp: Float,
        val slug: String,
        val variantNames: Triple<String, String, String>,
        val descriptions: Triple<String, String, String>
    )

    private fun withAlpha(argb: Long, alpha: Int): Long {
        val a = alpha.coerceIn(0, 255).toLong() shl 24
        return a or (argb and 0x00FFFFFFL)
    }

    private fun blendHex(a: Long, b: Long, t: Float): Long {
        val inv = 1f - t.coerceIn(0f, 1f)
        val ar = ((a shr 16) and 0xFF).toFloat()
        val ag = ((a shr 8) and 0xFF).toFloat()
        val ab = (a and 0xFF).toFloat()
        val br = ((b shr 16) and 0xFF).toFloat()
        val bg = ((b shr 8) and 0xFF).toFloat()
        val bb = (b and 0xFF).toFloat()
        val rr = (ar * inv + br * t).toInt().coerceIn(0, 255)
        val rg = (ag * inv + bg * t).toInt().coerceIn(0, 255)
        val rb = (ab * inv + bb * t).toInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (rr.toLong() shl 16) or (rg.toLong() shl 8) or rb.toLong()
    }

    private val families: List<FamilySpec> = listOf(
        // 1. Liquid Glass
        FamilySpec(
            "Liquid Glass", false, true, 0,
            KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.CRYSTAL_FACET,
            KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.SOFT_GLOW,
            0xFF38BDF8, 0xFF22D3EE, 0xFF818CF8,
            0xFF0A1628, 0xFF152E52, 0xFF1C2E4A, 0xFF213A5E, 0xFF132238, 0x9938BDF8,
            11f, "liquid_glass",
            Triple("Aqua Veil", "Mist Frost", "Deep Prism"),
            Triple("Translucent liquid pill keys over caustic water light", "Airy frosted glass with crisp top specular rim", "Smoked glass panes with prismatic depth")
        ),
        // 2. Crystal Glass
        FamilySpec(
            "Crystal Glass", false, true, 1,
            KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.HOLO_SHEEN,
            KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.BEVEL_3D,
            0xFF7DD3FC, 0xFFA5B4FC, 0xFF67E8F9,
            0xFF0E152B, 0xFF23325C, 0xFF24345C, 0xFF2A3E6E, 0xFF172342, 0x8C7DD3FC,
            8f, "crystal_glass",
            Triple("Ice Cut", "Prism Clear", "Quartz Edge"),
            Triple("Sharp faceted crystal keycaps with double specular edges", "Transparent beveled quartz floating over light shards", "Reflective icy glass with architectural polish")
        ),
        // 3. Premium Black
        FamilySpec(
            "Premium Black", false, false, 4,
            KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.BRUSHED_METAL,
            KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.HAIRLINE, KeyBorderStyle.BEVEL_3D,
            0xFF94A3B8, 0xFFE2E8F0, 0xFF64748B,
            0xFF0B0C0F, 0xFF17191F, 0xFF1C1F26, 0xFF232730, 0xFF14161B, 0x5594A3B8,
            7.5f, "premium_black",
            Triple("Matte Stealth", "Velvet Noir", "Satin Slate"),
            Triple("Refined executive matte black with subtle rim sheen", "Plush low-glare velvet keys for effortless night typing", "Sculpted dark anodized aluminum finish")
        ),
        // 4. Black & Gold Luxury
        FamilySpec(
            "Black & Gold Luxury", false, false, 4,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.MATTE_OBSIDIAN,
            KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFFF5C84C, 0xFFD99B26, 0xFFFDE68A,
            0xFF0D0A06, 0xFF241B0D, 0xFF1F1A12, 0xFF282117, 0xFF16120B, 0x8CF5C84C,
            8f, "black_gold",
            Triple("24K Sovereign", "Champagne Noir", "Imperial Crown"),
            Triple("Obsidian velvet framed in rich 24K brushed gold rims", "Warm champagne gold corner accents on satin black", "Ultra-luxury watchmaker bevel finish")
        ),
        // 5. Royal Blue
        FamilySpec(
            "Royal Blue", false, false, 7,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.BRUSHED_METAL,
            KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.HAIRLINE,
            0xFF3B82F6, 0xFF60A5FA, 0xFF2563EB,
            0xFF050E29, 0xFF102A6B, 0xFF142F6E, 0xFF1B3B85, 0xFF0C1E4B, 0x883B82F6,
            8.5f, "royal_blue",
            Triple("Sapphire Velvet", "Cobalt Glass", "Monarch Navy"),
            Triple("Deep sapphire keys with soft top light reflection", "Translucent cobalt glass over silky navy depths", "Crisp royal blue tailored chassis with silver edge")
        ),
        // 6. Neon Gaming
        FamilySpec(
            "Neon Gaming", false, false, 11,
            KeySurfaceStyle.NEON_SLATE, KeySurfaceStyle.CARBON_WEAVE, KeySurfaceStyle.MATTE_OBSIDIAN,
            KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.DOUBLE_RIM,
            0xFF00F5D4, 0xFF22D3EE, 0xFF4ADE80,
            0xFF060B14, 0xFF0F2036, 0xFF111C2E, 0xFF15253B, 0xFF0A1320, 0x9900F5D4,
            6.5f, "neon_gaming",
            Triple("Tactical Cyan", "Apex Carbon", "Hyper Lime"),
            Triple("Sharp esports deck with subtle corner reticle accents", "Carbon-textured gaming switches with soft glow edge", "Precision dark slate with crisp electric lime legend")
        ),
        // 7. Cyberpunk
        FamilySpec(
            "Cyberpunk", false, false, 11,
            KeySurfaceStyle.NEON_SLATE, KeySurfaceStyle.HOLO_SHEEN, KeySurfaceStyle.BRUSHED_METAL,
            KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.BEVEL_3D, KeyBorderStyle.DOUBLE_RIM,
            0xFFF43F5E, 0xFF00E5FF, 0xFFFACC15,
            0xFF0F0718, 0xFF2A0D3D, 0xFF1F1230, 0xFF291642, 0xFF150A22, 0x99F43F5E,
            6f, "cyberpunk",
            Triple("Neo Tokyo", "Synthwave Grid", "Volt Street"),
            Triple("Dark cyber alloy with crimson corner accents", "Holographic violet slate echoing city rain reflections", "Industrial night-city yellow-accented control deck")
        ),
        // 8. Aurora Lights
        FamilySpec(
            "Aurora Lights", false, true, 2,
            KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_ARCTIC,
            KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF2DD4BF, 0xFF34D399, 0xFFA78BFA,
            0xFF061626, 0xFF0F3B4C, 0xFF12324A, 0xFF174059, 0xFF0C2233, 0x992DD4BF,
            10f, "aurora_lights",
            Triple("Polar Ribbon", "Borealis Mist", "Nordic Violet"),
            Triple("Glass keys hovering over sweeping teal aurora ribbons", "Soft pillowy frost capturing emerald northern light", "Arctic violet aurora glow with serene legibility")
        ),
        // 9. Galaxy Space
        FamilySpec(
            "Galaxy Space", false, false, 3,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.HOLO_SHEEN, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.HAIRLINE, KeyBorderStyle.GLASS_EDGE,
            0xFFA855F7, 0xFF38BDF8, 0xFFC084FC,
            0xFF08061A, 0xFF1B1247, 0xFF191438, 0xFF221A4C, 0xFF100C26, 0x99A855F7,
            9f, "galaxy_space",
            Triple("Nebula Drift", "Starlight Dust", "Supernova Rim"),
            Triple("Velvet cosmos keys drifting across luminous star nebula", "Fine silver starlight shimmer over indigo space haze", "Crisp frosted window into deep violet galaxy clouds")
        ),
        // 10. Deep Universe
        FamilySpec(
            "Deep Universe", false, false, 3,
            KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.VELVET_DARK,
            KeyBorderStyle.HAIRLINE, KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.NONE,
            0xFF6366F1, 0xFF818CF8, 0xFF22D3EE,
            0xFF03040E, 0xFF0E1436, 0xFF0E1226, 0xFF141A36, 0xFF090C1A, 0x806366F1,
            8f, "deep_universe",
            Triple("Void Horizon", "Orbital Glass", "Dark Matter"),
            Triple("Ultra-deep indigo void with whisper-thin starlight rim", "Faceted cosmic observatory keys in deep space tone", "Borderless obsidian velvet disappearing into infinity")
        ),
        // 11. AMOLED Dark
        FamilySpec(
            "AMOLED Dark", false, false, 4,
            KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.NEON_SLATE,
            KeyBorderStyle.NONE, KeyBorderStyle.HAIRLINE, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF60A5FA, 0xFFE2E8F0, 0xFF34D399,
            0xFF000000, 0xFF050507, 0xFF0B0C0E, 0xFF121317, 0xFF07080A, 0x4460A5FA,
            8.5f, "amoled_dark",
            Triple("True Pitch", "Pure Outline", "Night Pulse"),
            Triple("Battery-saving true #000000 pitch deck with clean legends", "Crisp hairline keys on absolute OLED black", "Minimal dark keycaps with subtle top light strip")
        ),
        // 12. Titanium Metal
        FamilySpec(
            "Titanium Metal", false, false, 6,
            KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.CHROME_MIRROR, KeySurfaceStyle.MATTE_OBSIDIAN,
            KeyBorderStyle.BEVEL_3D, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.DOUBLE_RIM,
            0xFF93C5FD, 0xFFCBD5E1, 0xFF38BDF8,
            0xFF11161F, 0xFF2B3545, 0xFF2A3240, 0xFF354052, 0xFF1D2430, 0x6693C5FD,
            7f, "titanium_metal",
            Triple("Natural Grade 5", "Desert Steel", "Graphite Alloy"),
            Triple("Precision CNC-milled titanium keys with 3D lower bevel", "Linear brushed alloy finish reflecting crisp light", "Dark gunmetal titanium with double chamfered edges")
        ),
        // 13. Silver Chrome
        FamilySpec(
            "Silver Chrome", true, false, 6,
            KeySurfaceStyle.CHROME_MIRROR, KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.CERAMIC_SOFT,
            KeyBorderStyle.BEVEL_3D, KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF2563EB, 0xFF475569, 0xFF0EA5E9,
            0xFFDDE3EC, 0xFFEFF3F8, 0xFFF3F6FA, 0xFFE8EDF5, 0xFFD5DCE8, 0x6694A3B8,
            8f, "silver_chrome",
            Triple("Liquid Silver", "Brushed Platinum", "Sterling Frost"),
            Triple("Mirror-polished silver keys with tactile metallic bevel", "Refined platinum grain with crisp dark ink legends", "Cool satin sterling finish engineered for daytime clarity")
        ),
        // 14. Holographic
        FamilySpec(
            "Holographic", false, true, 1,
            KeySurfaceStyle.HOLO_SHEEN, KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.LIQUID_PILL,
            KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.DOUBLE_RIM,
            0xFFE879F9, 0xFF38BDF8, 0xFF2DD4BF,
            0xFF120E28, 0xFF281F54, 0xFF27214F, 0xFF302861, 0xFF1A1538, 0x99E879F9,
            10f, "holographic",
            Triple("Opal Prism", "Iridescent Foil", "Chromatic Veil"),
            Triple("Shifting opal glass reflection balanced for crisp reading", "Faceted prismatic foil keys with soft dual tint", "Smooth iridescent pill keys with calm elegance")
        ),
        // 15. Diamond Crystal
        FamilySpec(
            "Diamond Crystal", false, true, 1,
            KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.CHROME_MIRROR, KeySurfaceStyle.FROSTED_ARCTIC,
            KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.BEVEL_3D, KeyBorderStyle.GLASS_EDGE,
            0xFFE0F2FE, 0xFFBAE6FD, 0xFFF8FAFC,
            0xFF0A1120, 0xFF1E2D4D, 0xFF203052, 0xFF283C66, 0xFF15223D, 0x99E0F2FE,
            7f, "diamond_crystal",
            Triple("Crown Facet", "Pure Brilliant", "Ice Solitaire"),
            Triple("Jewelry-cut sapphire-white diamond edges and depth", "High-clarity specular facets over dark velvet", "Crisp frosted crystal solitaire with serene shine")
        ),
        // 16. Ocean Blue
        FamilySpec(
            "Ocean Blue", false, false, 7,
            KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.CERAMIC_SOFT,
            KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.SOFT_GLOW,
            0xFF0EA5E9, 0xFF06B6D4, 0xFF38BDF8,
            0xFF051A2B, 0xFF0C3E63, 0xFF0F3D5E, 0xFF144E78, 0xFF092A42, 0x8C0EA5E9,
            10f, "ocean_blue",
            Triple("Pacific Wave", "Lagoon Glass", "Azure Foam"),
            Triple("Smooth rounded ocean waves with luminous aqua highlights", "Translucent lagoon glass keys bathed in sunlit blue", "Calm coastal azure with crisp white top edge")
        ),
        // 17. Deep Sea
        FamilySpec(
            "Deep Sea", false, false, 7,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.HAIRLINE, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF14B8A6, 0xFF0D9488, 0xFF22D3EE,
            0xFF020F17, 0xFF06293B, 0xFF0A2A3B, 0xFF0F364A, 0xFF061B26, 0x8014B8A6,
            8.5f, "deep_sea",
            Triple("Abyss Trench", "Biolum Reef", "Pelagic Slate"),
            Triple("Mysterious midnight teal inspired by deep ocean calm", "Subtle bioluminescent teal contour across dark slate", "Clean glass keys over serene deep-water gradients")
        ),
        // 18. Sunset Gradient
        FamilySpec(
            "Sunset Gradient", false, false, 8,
            KeySurfaceStyle.CERAMIC_SOFT, KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.GLASS_EDGE,
            0xFFFB923C, 0xFFF43F5E, 0xFFFBBF24,
            0xFF240C1F, 0xFF6B2145, 0xFF421C35, 0xFF542240, 0xFF2D1224, 0x99FB923C,
            9.5f, "sunset_gradient",
            Triple("Golden Horizon", "Coral Dusk", "Amber Sky"),
            Triple("Warm tangerine-to-plum dusk keys with soft ceramic sheen", "Rounded coral twilight pills radiating cozy warmth", "Smoked dusk glass kissing the golden horizon line")
        ),
        // 19. Purple Dream
        FamilySpec(
            "Purple Dream", false, false, 2,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.GLASS_EDGE,
            0xFFC084FC, 0xFFA855F7, 0xFFE879F9,
            0xFF130924, 0xFF331861, 0xFF2A164F, 0xFF361D63, 0xFF1D0E38, 0x99C084FC,
            10f, "purple_dream",
            Triple("Velvet Orchid", "Lavender Haze", "Amethyst Mist"),
            Triple("Plush orchid velvet with soothing lavender luminescence", "Dreamy rounded pastel-violet silhouette", "Translucent amethyst glass for refined evening typing")
        ),
        // 20. Emerald Green
        FamilySpec(
            "Emerald Green", false, false, 1,
            KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.BRUSHED_METAL,
            KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.BEVEL_3D,
            0xFF10B981, 0xFF34D399, 0xFF059669,
            0xFF041711, 0xFF0A3D2C, 0xFF0E3829, 0xFF134A36, 0xFF08241A, 0x8C10B981,
            8f, "emerald_green",
            Triple("Jade Facet", "Royal Emerald", "Malachite Edge"),
            Triple("Cut emerald gemstone facets with gleaming double rim", "Deep jewel-box velvet green tailored for rich contrast", "Brushed dark jade alloy with precision beveled edges")
        ),
        // 21. Rose Gold
        FamilySpec(
            "Rose Gold", true, false, 8,
            KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.CERAMIC_SOFT, KeySurfaceStyle.CHROME_MIRROR,
            KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.HAIRLINE,
            0xFFBE185D, 0xFFDB2777, 0xFF9D174D,
            0xFFFCEEF2, 0xFFF7DCE4, 0xFFFFF8FA, 0xFFFAEBEF, 0xFFEFD4DC, 0x77F472B6,
            9.5f, "rose_gold",
            Triple("Blush Satin", "Petal Ceramic", "Copper Pearl"),
            Triple("Warm brushed rose-gold metallic sheen on soft blush", "Silky ceramic ivory-rose keys with dainty top highlight", "Polished rose-copper rim for timeless boutique appeal")
        ),
        // 22. Carbon Fiber
        FamilySpec(
            "Carbon Fiber", false, false, 5,
            KeySurfaceStyle.CARBON_WEAVE, KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.MATTE_OBSIDIAN,
            KeyBorderStyle.BEVEL_3D, KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.DOUBLE_RIM,
            0xFFF97316, 0xFF00E5FF, 0xFFEAB308,
            0xFF0B0D12, 0xFF1B1F29, 0xFF1B202B, 0xFF232938, 0xFF12161F, 0x5594A3B8,
            7f, "carbon_fiber",
            Triple("Motorsport GT", "Stealth Twill", "Titanium Kevlar"),
            Triple("Woven motorsport carbon with subtle orange accent key", "Precision diagonal twill pattern with cyan corner ticks", "Tactical kevlar matte keys with warm gold action pill")
        ),
        // 23. Futuristic Tech
        FamilySpec(
            "Futuristic Tech", false, false, 11,
            KeySurfaceStyle.NEON_SLATE, KeySurfaceStyle.BRUSHED_METAL, KeySurfaceStyle.CRYSTAL_FACET,
            KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.BEVEL_3D,
            0xFF00D4FF, 0xFF38BDF8, 0xFF2DD4BF,
            0xFF07101F, 0xFF11294A, 0xFF12233B, 0xFF182E4D, 0xFF0C1829, 0x8800D4FF,
            6.5f, "futuristic_tech",
            Triple("HUD Control", "Quantum Deck", "Orbital Slate"),
            Triple("Instrument-grade micro-grid deck with crisp HUD ticks", "Machined aerospace console keys with precision borders", "Faceted sci-fi control console with balanced luminance")
        ),
        // 24. Minimal White
        FamilySpec(
            "Minimal White", true, false, 6,
            KeySurfaceStyle.CERAMIC_SOFT, KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.HAIRLINE, KeyBorderStyle.NONE, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF2563EB, 0xFF0F172A, 0xFF0284C7,
            0xFFF1F5F9, 0xFFE2E8F0, 0xFFFFFFFF, 0xFFF8FAFC, 0xFFE5EAF2, 0x4460A5FA,
            9f, "minimal_white",
            Triple("Paper Clean", "Studio Flat", "Porcelain Soft"),
            Triple("Airy daylight ceramic white with ultra-fine hairline", "Pure borderless minimalist key layout with high clarity", "Warm porcelain keys with featherlight elevation shadow")
        ),
        // 25. Soft Pastel
        FamilySpec(
            "Soft Pastel", true, false, 9,
            KeySurfaceStyle.CERAMIC_SOFT, KeySurfaceStyle.LIQUID_PILL, KeySurfaceStyle.FROSTED_ARCTIC,
            KeyBorderStyle.NONE, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.HAIRLINE,
            0xFF7C3AED, 0xFFEC4899, 0xFF0D9488,
            0xFFEEEBFA, 0xFFE3F0FB, 0xFFFCFBFF, 0xFFF5F3FF, 0xFFE4E0F5, 0x66C084FC,
            12f, "soft_pastel",
            Triple("Lavender Milk", "Cotton Peach", "Mint Cloud"),
            Triple("Plush rounded pastel keys with soothing daylight tone", "Dreamy pill-shaped soft-touch keys in airy blush", "Fresh frosted mint-cream keys built for relaxed typing")
        ),
        // 26. Nature Forest
        FamilySpec(
            "Nature Forest", false, false, 9,
            KeySurfaceStyle.BOTANICAL_SILK, KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.CERAMIC_SOFT,
            KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.HAIRLINE, KeyBorderStyle.SOFT_GLOW,
            0xFF4ADE80, 0xFF86EFAC, 0xFF22C55E,
            0xFF07160D, 0xFF143822, 0xFF14301F, 0xFF1B3F29, 0xFF0D2115, 0x774ADE80,
            9.5f, "nature_forest",
            Triple("Moss Canopy", "Pine Shadow", "Fern Glow"),
            Triple("Organic matte botanical silk shaded by dappled light", "Deep peaceful pine-green keys with gentle hairline rim", "Lush forest fern tones softened for effortless reading")
        ),
        // 27. Mountain Mist
        FamilySpec(
            "Mountain Mist", false, false, 10,
            KeySurfaceStyle.FROSTED_ARCTIC, KeySurfaceStyle.BOTANICAL_SILK, KeySurfaceStyle.MATTE_OBSIDIAN,
            KeyBorderStyle.HAIRLINE, KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.GLASS_EDGE,
            0xFF7DD3FC, 0xFF94A3B8, 0xFF38BDF8,
            0xFF0F1A26, 0xFF273D54, 0xFF223347, 0xFF2C425C, 0xFF172536, 0x777DD3FC,
            8.5f, "mountain_mist",
            Triple("Alpine Fog", "Ridge Slate", "Summit Dawn"),
            Triple("Cool misty ridge silhouettes behind airy slate frost", "Calm granite mountain keys with subtle top highlight", "Crisp high-altitude frost edge over layered blue peaks")
        ),
        // 28. Midnight Blue
        FamilySpec(
            "Midnight Blue", false, false, 3,
            KeySurfaceStyle.VELVET_DARK, KeySurfaceStyle.MATTE_OBSIDIAN, KeySurfaceStyle.FROSTED_GLASS,
            KeyBorderStyle.TOP_HIGHLIGHT, KeyBorderStyle.HAIRLINE, KeyBorderStyle.GLASS_EDGE,
            0xFF60A5FA, 0xFF818CF8, 0xFF38BDF8,
            0xFF04091A, 0xFF0E1D45, 0xFF101F42, 0xFF162957, 0xFF0A142E, 0x8060A5FA,
            9f, "midnight_blue",
            Triple("Indigo Night", "Moonlit Navy", "Starlit Slate"),
            Triple("Deep quiet night blue with refined top sheen", "Minimal moonlit matte navy built for late-night typing", "Translucent slate frost capturing faint starlight")
        ),
        // 29. Electric Violet
        FamilySpec(
            "Electric Violet", false, false, 2,
            KeySurfaceStyle.NEON_SLATE, KeySurfaceStyle.HOLO_SHEEN, KeySurfaceStyle.LIQUID_PILL,
            KeyBorderStyle.CORNER_ACCENT, KeyBorderStyle.SOFT_GLOW, KeyBorderStyle.DOUBLE_RIM,
            0xFF8B5CF6, 0xFFD946EF, 0xFF6366F1,
            0xFF0D0620, 0xFF281159, 0xFF211045, 0xFF2D165E, 0xFF15092E, 0x998B5CF6,
            8f, "electric_violet",
            Triple("Plasma Pulse", "Ultraviolet Sheen", "Indigo Arc"),
            Triple("Bold dark violet deck with crisp precision corner marks", "Luminous ultraviolet satin sheen over deep plum", "Smooth rounded violet pill keys with controlled edge glow")
        ),
        // 30. Arctic Ice
        FamilySpec(
            "Arctic Ice", true, true, 10,
            KeySurfaceStyle.FROSTED_ARCTIC, KeySurfaceStyle.CRYSTAL_FACET, KeySurfaceStyle.LIQUID_PILL,
            KeyBorderStyle.GLASS_EDGE, KeyBorderStyle.DOUBLE_RIM, KeyBorderStyle.TOP_HIGHLIGHT,
            0xFF0284C7, 0xFF0891B2, 0xFF0369A1,
            0xFFDCF0FA, 0xFFBDE2F5, 0xFFF2FAFF, 0xFFE3F4FC, 0xFFD1EAF7, 0x8838BDF8,
            9.5f, "arctic_ice",
            Triple("Glacier Frost", "Polar Crystal", "Snow Drift"),
            Triple("Cool frosted glacier panes with high-contrast navy ink", "Faceted polar ice keycaps over sunlit mountain ridge", "Pillowy snow-white ice keys with serene blue accents")
        )
    )

    val allThemes: List<KeyboardThemeItem> = buildList {
        var nextId = 101
        families.forEach { f ->
            val variants = listOf(
                Triple(f.variantNames.first, f.primarySurface, f.borderStyleA),
                Triple(f.variantNames.second, f.altSurfaceA, f.borderStyleB),
                Triple(f.variantNames.third, f.altSurfaceB, f.borderStyleC)
            )
            val accents = listOf(f.accentHex, f.secondaryAccentHex, f.tertiaryAccentHex)
            val descs = listOf(f.descriptions.first, f.descriptions.second, f.descriptions.third)
            val suffixes = listOf("a", "b", "c")

            variants.forEachIndexed { idx, (variantName, surfaceStyle, borderStyle) ->
                val accent = accents[idx]
                val isLight = f.isLight
                val keyBase = when (idx) {
                    0 -> f.keyBaseHex
                    1 -> f.keyAltHex
                    else -> blendHex(f.keyBaseHex, accent, if (isLight) 0.08f else 0.14f)
                }
                val surfaceAlpha = when {
                    surfaceStyle == KeySurfaceStyle.FROSTED_GLASS -> if (isLight) 0.62f else 0.42f
                    surfaceStyle == KeySurfaceStyle.LIQUID_PILL -> if (isLight) 0.72f else 0.56f
                    surfaceStyle == KeySurfaceStyle.CRYSTAL_FACET -> if (isLight) 0.68f else 0.52f
                    surfaceStyle == KeySurfaceStyle.HOLO_SHEEN -> if (isLight) 0.70f else 0.62f
                    surfaceStyle == KeySurfaceStyle.FROSTED_ARCTIC -> if (isLight) 0.78f else 0.58f
                    f.isGlass -> if (isLight) 0.68f else 0.48f
                    else -> if (isLight) 0.94f else 0.88f
                }
                val deckAlpha = when {
                    f.isGlass -> 0x45
                    surfaceStyle == KeySurfaceStyle.FROSTED_GLASS -> 0x52
                    isLight -> 0xD8
                    else -> 0xC8
                }
                val cornerRadius = when (surfaceStyle) {
                    KeySurfaceStyle.LIQUID_PILL -> (f.baseCornerDp + 3f).coerceAtMost(14f)
                    KeySurfaceStyle.CERAMIC_SOFT -> (f.baseCornerDp + 1.5f).coerceAtMost(13f)
                    KeySurfaceStyle.NEON_SLATE,
                    KeySurfaceStyle.CARBON_WEAVE -> (f.baseCornerDp - 1.5f).coerceAtLeast(5.5f)
                    KeySurfaceStyle.CRYSTAL_FACET -> (f.baseCornerDp - 1f).coerceAtLeast(6f)
                    else -> f.baseCornerDp
                }
                val borderAlpha = when (borderStyle) {
                    KeyBorderStyle.NONE -> 0
                    KeyBorderStyle.HAIRLINE -> if (isLight) 0x36 else 0x44
                    KeyBorderStyle.TOP_HIGHLIGHT -> if (isLight) 0x55 else 0x62
                    KeyBorderStyle.GLASS_EDGE -> if (isLight) 0x88 else 0x7A
                    KeyBorderStyle.DOUBLE_RIM -> if (isLight) 0x68 else 0x78
                    KeyBorderStyle.BEVEL_3D -> if (isLight) 0x58 else 0x66
                    KeyBorderStyle.CORNER_ACCENT -> 0xCC
                    KeyBorderStyle.SOFT_GLOW -> 0x72
                }
                val borderColor = when {
                    borderStyle == KeyBorderStyle.NONE -> 0x00000000L
                    borderStyle == KeyBorderStyle.GLASS_EDGE && !isLight -> withAlpha(0xFFE2E8F0L, borderAlpha)
                    borderStyle == KeyBorderStyle.CORNER_ACCENT || borderStyle == KeyBorderStyle.SOFT_GLOW ->
                        withAlpha(accent, borderAlpha)
                    borderStyle == KeyBorderStyle.DOUBLE_RIM ->
                        withAlpha(blendHex(accent, 0xFFFFFFFFL, 0.35f), borderAlpha)
                    isLight -> withAlpha(blendHex(accent, 0xFF64748BL, 0.65f), borderAlpha)
                    else -> withAlpha(blendHex(accent, 0xFFFFFFFFL, 0.25f), borderAlpha)
                }

                val keyGradTop = withAlpha(
                    blendHex(keyBase, if (isLight) 0xFFFFFFFFL else 0xFFCBD5E1L, if (isLight) 0.30f else 0.14f),
                    (surfaceAlpha * 255).toInt()
                )
                val keyGradBottom = withAlpha(
                    blendHex(keyBase, if (isLight) 0xFFCBD5E1L else 0xFF000000L, if (isLight) 0.16f else 0.22f),
                    (surfaceAlpha * 255).toInt()
                )
                val spBase = blendHex(f.specialBaseHex, accent, if (idx == 2) 0.16f else 0.06f)
                val spGradTop = withAlpha(
                    blendHex(spBase, if (isLight) 0xFFFFFFFFL else 0xFF94A3B8L, if (isLight) 0.20f else 0.10f),
                    ((surfaceAlpha + 0.06f).coerceAtMost(0.96f) * 255).toInt()
                )
                val spGradBottom = withAlpha(
                    blendHex(spBase, 0xFF000000L, if (isLight) 0.08f else 0.26f),
                    ((surfaceAlpha + 0.06f).coerceAtMost(0.96f) * 255).toInt()
                )

                val keyText = if (isLight) 0xFF0F172AL else 0xFFF8FAFC.toLong()
                val spText = if (isLight) 0xFF1E293BL else 0xFFE2E8F0.toLong()
                val pressedBg = if (isLight) {
                    withAlpha(blendHex(accent, 0xFFFFFFFFL, 0.55f), 0xE6)
                } else {
                    withAlpha(blendHex(accent, keyBase, 0.35f), 0xEB)
                }
                val pressedText = if (isLight) 0xFF0F172AL else 0xFFFFFFFFL

                val photoPrimary = when (idx) {
                    0 -> f.baseDarkHex
                    1 -> blendHex(f.baseDarkHex, f.baseMidHex, 0.35f)
                    else -> blendHex(f.baseDarkHex, accent, 0.18f)
                }
                val photoSecondary = when (idx) {
                    0 -> f.baseMidHex
                    1 -> blendHex(f.baseMidHex, accent, 0.22f)
                    else -> blendHex(f.baseMidHex, 0xFF000000L, 0.20f)
                }
                val backdropStyle = (f.backdropStyle + idx * 4) % 12
                val elevation = when (surfaceStyle) {
                    KeySurfaceStyle.LIQUID_PILL,
                    KeySurfaceStyle.CERAMIC_SOFT -> 3.0f
                    KeySurfaceStyle.BRUSHED_METAL,
                    KeySurfaceStyle.CHROME_MIRROR -> 2.8f
                    KeySurfaceStyle.MATTE_OBSIDIAN -> if (borderStyle == KeyBorderStyle.NONE) 0.5f else 1.8f
                    else -> 2.2f
                }

                add(
                    KeyboardThemeItem(
                        id = nextId++,
                        name = "${f.familyName} — $variantName",
                        category = f.familyName,
                        variantLabel = variantName,
                        description = descs[idx],
                        isGlassEffect = f.isGlass && idx == 0,
                        surfaceStyle = surfaceStyle,
                        borderStyle = borderStyle,
                        keyCornerRadiusDp = cornerRadius,
                        keyElevationDp = elevation,
                        keySurfaceAlpha = surfaceAlpha,
                        borderWidthDp = when (borderStyle) {
                            KeyBorderStyle.DOUBLE_RIM -> 1.15f
                            KeyBorderStyle.CORNER_ACCENT -> 1.1f
                            KeyBorderStyle.GLASS_EDGE -> 0.9f
                            KeyBorderStyle.NONE -> 0f
                            else -> 0.8f
                        },
                        deckBackground = withAlpha(f.baseDarkHex, deckAlpha),
                        keyBackground = keyGradTop,
                        keyGradientTop = keyGradTop,
                        keyGradientBottom = keyGradBottom,
                        keyBorder = borderColor,
                        keyText = keyText,
                        accentColor = accent,
                        specialKeyBackground = spGradTop,
                        specialKeyTop = spGradTop,
                        specialKeyBottom = spGradBottom,
                        specialKeyText = spText,
                        pressedKeyColor = pressedBg,
                        pressedKeyText = pressedText,
                        toolbarBg = withAlpha(blendHex(f.baseDarkHex, f.baseMidHex, 0.28f), if (isLight) 0xE6 else 0xC4),
                        toolbarIconColor = if (isLight) 0xFF1E293BL else blendHex(accent, 0xFFFFFFFFL, 0.45f),
                        suggestionBg = withAlpha(spBase, if (isLight) 0xE0 else 0xB8),
                        suggestionText = keyText,
                        suggestionHighlight = accent,
                        shadowColor = if (isLight) 0x260F172AL else 0x70000000L,
                        highlightColor = if (isLight) 0xB0FFFFFFL else 0x2EFFFFFFL,
                        photoPrimaryColor = photoPrimary,
                        photoSecondaryColor = photoSecondary,
                        photoGlowColor = withAlpha(
                            blendHex(f.photoGlowHex and 0x00FFFFFFL or 0xFF000000L, accent, idx * 0.25f),
                            0x8C
                        ),
                        backdropStyle = backdropStyle,
                        defaultBackgroundId = "bg_${f.slug}_${suffixes[idx]}"
                    )
                )
            }
        }
    }

    /** Primary signature glass theme reference (Liquid Glass — Aqua Veil, ID 101). */
    val glassEffectTheme: KeyboardThemeItem
        get() = allThemes.first()

    val familyNames: List<String> = families.map { it.familyName }

    val categories: List<String> = listOf("All") + familyNames

    fun findById(id: Int?): KeyboardThemeItem? {
        if (id == null || id <= 0) return null
        return allThemes.firstOrNull { it.id == id }
    }

    fun byCategory(category: String): List<KeyboardThemeItem> {
        if (category == "All" || category.isBlank()) return allThemes
        return allThemes.filter { it.category.equals(category, ignoreCase = true) }
    }

    fun search(query: String, category: String = "All"): List<KeyboardThemeItem> {
        val base = byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter { theme ->
            theme.name.lowercase().contains(q) ||
                theme.category.lowercase().contains(q) ||
                theme.variantLabel.lowercase().contains(q) ||
                theme.description.lowercase().contains(q)
        }
    }
}
