package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.KeyboardBackgroundGallery
import com.example.ui.components.computeCropPanBounds
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toDeckColor
import com.example.ui.theme.toKeyBottomColor
import com.example.ui.theme.toKeyColor
import com.example.ui.theme.toKeyTopColor
import com.example.ui.theme.toSpecialKeyColor
import com.example.ui.theme.toSpecialTextColor
import com.example.ui.theme.toTextColor
import com.example.ui.theme.toToolbarBgColor
import com.example.ui.theme.toToolbarIconColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardThemesCatalogTest {

    @Test
    fun catalog_contains90UniquePremiumThemesAndNoLegacyIds() {
        val all = KeyboardThemesCatalog.allThemes
        assertEquals(90, all.size)
        assertEquals((101..190).toList(), all.map { it.id })
        assertEquals(90, all.map { it.name }.distinct().size)
        assertEquals(90, all.map { it.defaultBackgroundId }.distinct().size)

        // Ensure zero legacy IDs remain (1..51)
        for (legacyId in 1..51) {
            assertNull("Legacy theme id=$legacyId must be removed", KeyboardThemesCatalog.findById(legacyId))
        }
        for (id in 101..190) {
            assertNotNull("Expected premium theme for id=$id", KeyboardThemesCatalog.findById(id))
        }
        assertNull(KeyboardThemesCatalog.findById(null))
        assertNull(KeyboardThemesCatalog.findById(0))
        assertNull(KeyboardThemesCatalog.findById(-1))
        assertNull(KeyboardThemesCatalog.findById(999))
    }

    @Test
    fun catalog_coversAll30DesignFamiliesWith3DistinctVariantsEach() {
        val expectedFamilies = listOf(
            "Liquid Glass", "Crystal Glass", "Premium Black", "Black & Gold Luxury",
            "Royal Blue", "Neon Gaming", "Cyberpunk", "Aurora Lights",
            "Galaxy Space", "Deep Universe", "AMOLED Dark", "Titanium Metal",
            "Silver Chrome", "Holographic", "Diamond Crystal", "Ocean Blue",
            "Deep Sea", "Sunset Gradient", "Purple Dream", "Emerald Green",
            "Rose Gold", "Carbon Fiber", "Futuristic Tech", "Minimal White",
            "Soft Pastel", "Nature Forest", "Mountain Mist", "Midnight Blue",
            "Electric Violet", "Arctic Ice"
        )
        assertEquals(30, KeyboardThemesCatalog.familyNames.size)
        assertEquals(expectedFamilies, KeyboardThemesCatalog.familyNames)
        assertEquals(listOf("All") + expectedFamilies, KeyboardThemesCatalog.categories)

        for (family in expectedFamilies) {
            val items = KeyboardThemesCatalog.byCategory(family)
            assertEquals("Expected 3 themes for family=$family", 3, items.size)
            assertEquals("Expected 3 distinct names for family=$family", 3, items.map { it.name }.distinct().size)
            assertEquals("Expected 3 distinct variants for family=$family", 3, items.map { it.variantLabel }.distinct().size)
        }
    }

    @Test
    fun backgroundGallery_contains108UniqueItemsCoveringAll90Themes() {
        val allBgs = KeyboardBackgroundGallery.allBackgrounds
        assertEquals(108, allBgs.size)
        assertEquals(108, allBgs.map { it.id }.distinct().size)
        assertEquals(108, allBgs.map { it.title }.distinct().size)

        for (theme in KeyboardThemesCatalog.allThemes) {
            assertNotNull(
                "Missing default background ${theme.defaultBackgroundId} for theme ${theme.id}",
                KeyboardBackgroundGallery.findById(theme.defaultBackgroundId)
            )
        }
        assertTrue(KeyboardBackgroundGallery.categories.size >= 10)
        assertTrue(KeyboardBackgroundGallery.search("Aurora", "All").isNotEmpty())
    }

    @Test
    fun backdropStyles_search_andColorHelpers_resolveCorrectly() {
        val styles = KeyboardThemesCatalog.allThemes.map { it.backdropStyle }.distinct().sorted()
        assertEquals((0..11).toList(), styles)

        val glassResults = KeyboardThemesCatalog.search("Glass", "All")
        assertTrue(glassResults.isNotEmpty())
        assertTrue(KeyboardThemesCatalog.search("nonexistent_xyz_theme_999", "All").isEmpty())

        val theme = KeyboardThemesCatalog.glassEffectTheme
        assertEquals(101, theme.id)
        assertTrue(theme.isGlassEffect)
        assertEquals(Color(theme.deckBackground), theme.toDeckColor())
        assertEquals(Color(theme.keyBackground), theme.toKeyColor())
        assertEquals(Color(theme.keyGradientTop), theme.toKeyTopColor())
        assertEquals(Color(theme.keyGradientBottom), theme.toKeyBottomColor())
        assertEquals(Color(theme.keyBorder), theme.toBorderColor())
        assertEquals(Color(theme.keyText), theme.toTextColor())
        assertEquals(Color(theme.accentColor), theme.toAccentColor())
        assertEquals(Color(theme.specialKeyBackground), theme.toSpecialKeyColor())
        assertEquals(Color(theme.specialKeyText), theme.toSpecialTextColor())
        assertEquals(Color(theme.toolbarBg), theme.toToolbarBgColor())
        assertEquals(Color(theme.toolbarIconColor), theme.toToolbarIconColor())
    }

    @Test
    fun cropPanBounds_guardBlankEdgesInFillModeEvenWhenRotated() {
        val (unrotatedX, unrotatedY) = computeCropPanBounds(
            imageWidth = 1000f,
            imageHeight = 1000f,
            viewportWidth = 800f,
            viewportHeight = 400f,
            rotationDegrees = 0f,
            scale = 1f,
            isFitMode = false
        )
        assertEquals(0f, unrotatedX, 0.01f)
        assertEquals(200f, unrotatedY, 0.01f)

        val (rotX, rotY) = computeCropPanBounds(
            imageWidth = 1600f,
            imageHeight = 800f,
            viewportWidth = 800f,
            viewportHeight = 500f,
            rotationDegrees = 90f,
            scale = 1f,
            isFitMode = false
        )
        assertEquals(0f, rotX, 0.01f)
        assertTrue("Expected positive vertical pan room after 90° rotation", rotY > 100f)

        val (fitX, fitY) = computeCropPanBounds(
            imageWidth = 1600f,
            imageHeight = 800f,
            viewportWidth = 800f,
            viewportHeight = 500f,
            rotationDegrees = 0f,
            scale = 1f,
            isFitMode = true
        )
        assertEquals(0f, fitX, 0.01f)
        assertEquals(0f, fitY, 0.01f)
    }
}
