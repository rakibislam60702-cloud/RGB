package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.min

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
    val backdropStyle: Int
)

fun KeyboardThemeItem.toDeckColor(): Color = Color(deckBackground)
fun KeyboardThemeItem.toKeyColor(): Color = Color(keyBackground)
fun KeyboardThemeItem.toBorderColor(): Color = Color(keyBorder)
fun KeyboardThemeItem.toTextColor(): Color = Color(keyText)
fun KeyboardThemeItem.toAccentColor(): Color = Color(accentColor)
fun KeyboardThemeItem.toSpecialKeyColor(): Color = Color(specialKeyBackground)
fun KeyboardThemeItem.toSpecialTextColor(): Color = Color(specialKeyText)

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

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary, primary),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        when (theme.backdropStyle) {
            0 -> {
                val center = Offset(w * 0.22f, h * 0.25f)
                val radius = min(w, h) * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = center,
                        radius = radius.coerceAtLeast(1f)
                    ),
                    radius = radius,
                    center = center
                )
            }
            1 -> {
                val wavePath = Path().apply {
                    moveTo(0f, h * 0.65f)
                    cubicTo(
                        w * 0.35f, h * 0.45f,
                        w * 0.65f, h * 0.85f,
                        w, h * 0.55f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wavePath,
                    color = glow.copy(alpha = 0.45f)
                )
            }
            2 -> {
                val center = Offset(w * 0.78f, h * 0.30f)
                val radius = min(w, h) * 0.70f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = center,
                        radius = radius.coerceAtLeast(1f)
                    ),
                    radius = radius,
                    center = center
                )
            }
            else -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.45f),
                            Color.Transparent,
                            glow.copy(alpha = 0.35f)
                        )
                    )
                )
            }
        }
    }
}

object KeyboardThemesCatalog {

    private data class PaletteSeed(
        val baseName: String,
        val isDark: Boolean,
        val accentHex: Long,
        val classicBorderHex: Long,
        val deckHex: Long,
        val keyHex: Long,
        val specialKeyHex: Long,
        val photoPrimaryHex: Long,
        val photoSecondaryHex: Long,
        val photoGlowHex: Long,
        val backdropStyle: Int
    )

    val glassEffectTheme = KeyboardThemeItem(
        id = 1,
        name = "Glass Effect Theme",
        category = "Glass",
        isGlassEffect = true,
        deckBackground = 0x18101624,
        keyBackground = 0x471E2235,
        keyBorder = 0x78E2E8F0,
        keyText = 0xFFFFFFFF,
        accentColor = 0xFF5B9CF6,
        specialKeyBackground = 0x33141826,
        specialKeyText = 0xFFFFFFFF,
        photoPrimaryColor = 0xFF1A2B50,
        photoSecondaryColor = 0xFF3A1F5D,
        photoGlowColor = 0x8000E5FF,
        backdropStyle = 0
    )

    // 25 curated studio palettes × 2 variants ("Classic" & "Soft") = 50 themes (+ Glass Effect = 51 total)
    private val paletteSeeds: List<PaletteSeed> = listOf(
        PaletteSeed(
            baseName = "Midnight Slate",
            isDark = true,
            accentHex = 0xFF7CACF8,
            classicBorderHex = 0x667CACF8,
            deckHex = 0xB80E1420,
            keyHex = 0xD9242C3D,
            specialKeyHex = 0xE6181F2E,
            photoPrimaryHex = 0xFF0B1221,
            photoSecondaryHex = 0xFF1E2942,
            photoGlowHex = 0x807CACF8,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Pure Snow",
            isDark = false,
            accentHex = 0xFF2563EB,
            classicBorderHex = 0x662563EB,
            deckHex = 0xB8EDF2FA,
            keyHex = 0xEBFFFFFF,
            specialKeyHex = 0xE0DCE6F7,
            photoPrimaryHex = 0xFFE8EEF8,
            photoSecondaryHex = 0xFFD2E0F7,
            photoGlowHex = 0x8060A5FA,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Royal Navy",
            isDark = true,
            accentHex = 0xFF38BDF8,
            classicBorderHex = 0x6638BDF8,
            deckHex = 0xB80A1633,
            keyHex = 0xD916274F,
            specialKeyHex = 0xE6101D3D,
            photoPrimaryHex = 0xFF07112B,
            photoSecondaryHex = 0xFF132D63,
            photoGlowHex = 0x8038BDF8,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Blush Rose",
            isDark = false,
            accentHex = 0xFFDB2777,
            classicBorderHex = 0x66DB2777,
            deckHex = 0xB8FCEEF5,
            keyHex = 0xEBFFF8FB,
            specialKeyHex = 0xE0F9D8E8,
            photoPrimaryHex = 0xFFFCE7F3,
            photoSecondaryHex = 0xFFFBCFE8,
            photoGlowHex = 0x80F472B6,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Obsidian Gold",
            isDark = true,
            accentHex = 0xFFF5C84C,
            classicBorderHex = 0x66F5C84C,
            deckHex = 0xB812100B,
            keyHex = 0xD9242016,
            specialKeyHex = 0xE61A160E,
            photoPrimaryHex = 0xFF0F0C06,
            photoSecondaryHex = 0xFF2B2110,
            photoGlowHex = 0x80F5C84C,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Mint Breeze",
            isDark = false,
            accentHex = 0xFF059669,
            classicBorderHex = 0x66059669,
            deckHex = 0xB8E8FAF3,
            keyHex = 0xEBF7FFFC,
            specialKeyHex = 0xE0CEF2E4,
            photoPrimaryHex = 0xFFDCFCE7,
            photoSecondaryHex = 0xFFA7F3D0,
            photoGlowHex = 0x8034D399,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Cyber Violet",
            isDark = true,
            accentHex = 0xFFA855F7,
            classicBorderHex = 0x66A855F7,
            deckHex = 0xB8150D26,
            keyHex = 0xD9281A45,
            specialKeyHex = 0xE61E1336,
            photoPrimaryHex = 0xFF140829,
            photoSecondaryHex = 0xFF33145C,
            photoGlowHex = 0x80C084FC,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Warm Cream",
            isDark = false,
            accentHex = 0xFFD97706,
            classicBorderHex = 0x66D97706,
            deckHex = 0xB8FDF6E7,
            keyHex = 0xEBFFFDF8,
            specialKeyHex = 0xE0F5E4C3,
            photoPrimaryHex = 0xFFFEF3C7,
            photoSecondaryHex = 0xFFFDE68A,
            photoGlowHex = 0x80FBBF24,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Emerald Night",
            isDark = true,
            accentHex = 0xFF10B981,
            classicBorderHex = 0x6610B981,
            deckHex = 0xB8081C15,
            keyHex = 0xD9123328,
            specialKeyHex = 0xE60C241B,
            photoPrimaryHex = 0xFF051811,
            photoSecondaryHex = 0xFF0F3D2D,
            photoGlowHex = 0x8034D399,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Sky Frost",
            isDark = false,
            accentHex = 0xFF0284C7,
            classicBorderHex = 0x660284C7,
            deckHex = 0xB8E6F4FE,
            keyHex = 0xEBF5FBFF,
            specialKeyHex = 0xE0CCE8FA,
            photoPrimaryHex = 0xFFE0F2FE,
            photoSecondaryHex = 0xFFBAE6FD,
            photoGlowHex = 0x8038BDF8,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Crimson Velvet",
            isDark = true,
            accentHex = 0xFFF43F5E,
            classicBorderHex = 0x66F43F5E,
            deckHex = 0xB81F0910,
            keyHex = 0xD938121E,
            specialKeyHex = 0xE6290C15,
            photoPrimaryHex = 0xFF21070E,
            photoSecondaryHex = 0xFF4D1122,
            photoGlowHex = 0x80FB7185,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Lavender Mist",
            isDark = false,
            accentHex = 0xFF7C3AED,
            classicBorderHex = 0x667C3AED,
            deckHex = 0xB8F1ECFE,
            keyHex = 0xEBFBF9FF,
            specialKeyHex = 0xE0DFD4FC,
            photoPrimaryHex = 0xFFEDE9FE,
            photoSecondaryHex = 0xFFDDD6FE,
            photoGlowHex = 0x80A78BFA,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Deep Teal",
            isDark = true,
            accentHex = 0xFF00E5FF,
            classicBorderHex = 0x6600E5FF,
            deckHex = 0xB8061A20,
            keyHex = 0xD90E303A,
            specialKeyHex = 0xE6092229,
            photoPrimaryHex = 0xFF04171D,
            photoSecondaryHex = 0xFF0B3A47,
            photoGlowHex = 0x8000E5FF,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Peach Blossom",
            isDark = false,
            accentHex = 0xFFEA580C,
            classicBorderHex = 0x66EA580C,
            deckHex = 0xB8FFF0E6,
            keyHex = 0xEBFFF9F5,
            specialKeyHex = 0xE0FCDACA,
            photoPrimaryHex = 0xFFFFEDD5,
            photoSecondaryHex = 0xFFFED7AA,
            photoGlowHex = 0x80FB923C,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Carbon Amber",
            isDark = true,
            accentHex = 0xFFF59E0B,
            classicBorderHex = 0x66F59E0B,
            deckHex = 0xB8141416,
            keyHex = 0xD9282622,
            specialKeyHex = 0xE61D1B18,
            photoPrimaryHex = 0xFF111114,
            photoSecondaryHex = 0xFF2D2514,
            photoGlowHex = 0x80FBBF24,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Glacier Blue",
            isDark = false,
            accentHex = 0xFF0891B2,
            classicBorderHex = 0x660891B2,
            deckHex = 0xB8E5F8FA,
            keyHex = 0xEBF4FDFF,
            specialKeyHex = 0xE0C9EEF2,
            photoPrimaryHex = 0xFFCFFAFE,
            photoSecondaryHex = 0xFFA5F3FC,
            photoGlowHex = 0x8022D3EE,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Mocha Espresso",
            isDark = true,
            accentHex = 0xFFEAB308,
            classicBorderHex = 0x66EAB308,
            deckHex = 0xB81B120E,
            keyHex = 0xD932221B,
            specialKeyHex = 0xE6251813,
            photoPrimaryHex = 0xFF1A100C,
            photoSecondaryHex = 0xFF3E261C,
            photoGlowHex = 0x80F59E0B,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Ivory Pearl",
            isDark = false,
            accentHex = 0xFF4F46E5,
            classicBorderHex = 0x664F46E5,
            deckHex = 0xB8F3F4F8,
            keyHex = 0xEBFFFFFF,
            specialKeyHex = 0xE0E2E5F0,
            photoPrimaryHex = 0xFFF8FAFC,
            photoSecondaryHex = 0xFFE2E8F0,
            photoGlowHex = 0x80818CF8,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Indigo Storm",
            isDark = true,
            accentHex = 0xFF818CF8,
            classicBorderHex = 0x66818CF8,
            deckHex = 0xB80E1026,
            keyHex = 0xD91E2247,
            specialKeyHex = 0xE6151836,
            photoPrimaryHex = 0xFF0B0D24,
            photoSecondaryHex = 0xFF252A63,
            photoGlowHex = 0x80818CF8,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Sage Garden",
            isDark = false,
            accentHex = 0xFF15803D,
            classicBorderHex = 0x6615803D,
            deckHex = 0xB8EAF5EC,
            keyHex = 0xEBF7FCF8,
            specialKeyHex = 0xE0D1E7D5,
            photoPrimaryHex = 0xFFECFDF5,
            photoSecondaryHex = 0xFFBBF7D0,
            photoGlowHex = 0x804ADE80,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Ruby Dusk",
            isDark = true,
            accentHex = 0xFFEC4899,
            classicBorderHex = 0x66EC4899,
            deckHex = 0xB81E0B1A,
            keyHex = 0xD9381731,
            specialKeyHex = 0xE6280F23,
            photoPrimaryHex = 0xFF1F081A,
            photoSecondaryHex = 0xFF4F143F,
            photoGlowHex = 0x80F472B6,
            backdropStyle = 0
        ),
        PaletteSeed(
            baseName = "Champagne Silk",
            isDark = false,
            accentHex = 0xFFB45309,
            classicBorderHex = 0x66B45309,
            deckHex = 0xB8FAF2E4,
            keyHex = 0xEBFFFDF9,
            specialKeyHex = 0xE0EEDEC2,
            photoPrimaryHex = 0xFFFAF5EA,
            photoSecondaryHex = 0xFFF3E2C7,
            photoGlowHex = 0x80F59E0B,
            backdropStyle = 1
        ),
        PaletteSeed(
            baseName = "Graphite Neon",
            isDark = true,
            accentHex = 0xFF22D3EE,
            classicBorderHex = 0x6622D3EE,
            deckHex = 0xB812141A,
            keyHex = 0xD9232833,
            specialKeyHex = 0xE6191D26,
            photoPrimaryHex = 0xFF0E1016,
            photoSecondaryHex = 0xFF1D2838,
            photoGlowHex = 0x8022D3EE,
            backdropStyle = 2
        ),
        PaletteSeed(
            baseName = "Coral Sunrise",
            isDark = false,
            accentHex = 0xFFE11D48,
            classicBorderHex = 0x66E11D48,
            deckHex = 0xB8FFECEE,
            keyHex = 0xEBFFF7F8,
            specialKeyHex = 0xE0FCD4DB,
            photoPrimaryHex = 0xFFFFE4E6,
            photoSecondaryHex = 0xFFFECDD3,
            photoGlowHex = 0x80FB7185,
            backdropStyle = 3
        ),
        PaletteSeed(
            baseName = "Starlight Noir",
            isDark = true,
            accentHex = 0xFF60A5FA,
            classicBorderHex = 0x6660A5FA,
            deckHex = 0xB8090B12,
            keyHex = 0xD91A1F2E,
            specialKeyHex = 0xE6111521,
            photoPrimaryHex = 0xFF05070E,
            photoSecondaryHex = 0xFF161E38,
            photoGlowHex = 0x8060A5FA,
            backdropStyle = 0
        )
    )

    val allThemes: List<KeyboardThemeItem> = buildList {
        add(glassEffectTheme)
        var nextId = 2
        paletteSeeds.forEach { seed ->
            val category = if (seed.isDark) "Dark" else "Light"
            val keyText = if (seed.isDark) 0xFFF9FAFB else 0xFF111827
            val specialKeyText = if (seed.isDark) 0xFFE5E7EB else 0xFF1F2937

            // Variant A: Classic (crisp accented rim)
            add(
                KeyboardThemeItem(
                    id = nextId++,
                    name = "${seed.baseName} • Classic",
                    category = category,
                    isGlassEffect = false,
                    deckBackground = seed.deckHex,
                    keyBackground = seed.keyHex,
                    keyBorder = seed.classicBorderHex,
                    keyText = keyText,
                    accentColor = seed.accentHex,
                    specialKeyBackground = seed.specialKeyHex,
                    specialKeyText = specialKeyText,
                    photoPrimaryColor = seed.photoPrimaryHex,
                    photoSecondaryColor = seed.photoSecondaryHex,
                    photoGlowColor = seed.photoGlowHex,
                    backdropStyle = seed.backdropStyle
                )
            )

            // Variant B: Soft (whisper-subtle rim & velvety surface)
            add(
                KeyboardThemeItem(
                    id = nextId++,
                    name = "${seed.baseName} • Soft",
                    category = category,
                    isGlassEffect = false,
                    deckBackground = (seed.deckHex and 0x00FFFFFFL) or 0xA6000000L,
                    keyBackground = (seed.keyHex and 0x00FFFFFFL) or if (seed.isDark) 0xB8000000L else 0xD8000000L,
                    keyBorder = 0x338899AA,
                    keyText = keyText,
                    accentColor = seed.accentHex,
                    specialKeyBackground = (seed.specialKeyHex and 0x00FFFFFFL) or if (seed.isDark) 0xCC000000L else 0xD0000000L,
                    specialKeyText = specialKeyText,
                    photoPrimaryColor = seed.photoPrimaryHex,
                    photoSecondaryColor = seed.photoSecondaryHex,
                    photoGlowColor = seed.photoGlowHex,
                    backdropStyle = (seed.backdropStyle + 1) % 4
                )
            )
        }
    }

    val categories: List<String> = listOf("All", "Glass", "Dark", "Light")

    fun findById(id: Int?): KeyboardThemeItem? {
        if (id == null || id <= 0) return null
        return allThemes.firstOrNull { it.id == id }
    }

    fun byCategory(category: String): List<KeyboardThemeItem> {
        return when (category) {
            "Glass" -> allThemes.filter { it.category == "Glass" || it.isGlassEffect }
            "Dark" -> allThemes.filter { it.category == "Dark" }
            "Light" -> allThemes.filter { it.category == "Light" }
            else -> allThemes
        }
    }
}
