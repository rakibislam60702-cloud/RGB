package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.KeyboardThemesCatalog
import com.example.ui.theme.toAccentColor
import com.example.ui.theme.toBorderColor
import com.example.ui.theme.toDeckColor
import com.example.ui.theme.toKeyColor
import com.example.ui.theme.toSpecialKeyColor
import com.example.ui.theme.toSpecialTextColor
import com.example.ui.theme.toTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardThemesCatalogTest {

    @Test
    fun catalog_containsExactly51UniqueThemesFrom1To51() {
        val all = KeyboardThemesCatalog.allThemes
        assertEquals(51, all.size)
        assertEquals((1..51).toList(), all.map { it.id })
        assertEquals(51, all.map { it.name }.distinct().size)

        for (id in 1..51) {
            assertNotNull("Expected theme for id=$id", KeyboardThemesCatalog.findById(id))
        }
        assertNull(KeyboardThemesCatalog.findById(null))
        assertNull(KeyboardThemesCatalog.findById(0))
        assertNull(KeyboardThemesCatalog.findById(-1))
        assertNull(KeyboardThemesCatalog.findById(999))
    }

    @Test
    fun glassEffectTheme_hasExpectedIdentityAndGlassFlag() {
        val glass = KeyboardThemesCatalog.glassEffectTheme
        assertEquals(1, glass.id)
        assertEquals("Glass Effect Theme", glass.name)
        assertEquals("Glass", glass.category)
        assertTrue(glass.isGlassEffect)
        assertTrue(KeyboardThemesCatalog.allThemes.drop(1).none { it.isGlassEffect })
    }

    @Test
    fun categories_partitionAll51ThemesWithHighContrastText() {
        assertEquals(listOf("All", "Glass", "Dark", "Light"), KeyboardThemesCatalog.categories)

        val all = KeyboardThemesCatalog.byCategory("All")
        val glass = KeyboardThemesCatalog.byCategory("Glass")
        val dark = KeyboardThemesCatalog.byCategory("Dark")
        val light = KeyboardThemesCatalog.byCategory("Light")

        assertEquals(51, all.size)
        assertEquals(1, glass.size)
        assertEquals(26, dark.size)
        assertEquals(24, light.size)
        assertEquals(all.size, glass.size + dark.size + light.size)

        assertTrue(dark.all { it.keyText == 0xFFF9FAFB })
        assertTrue(light.all { it.keyText == 0xFF111827 })
        assertFalse(glass.isEmpty())
    }

    @Test
    fun backdropStyles_andColorHelpers_resolveCorrectly() {
        val styles = KeyboardThemesCatalog.allThemes.map { it.backdropStyle }.distinct().sorted()
        assertEquals(listOf(0, 1, 2, 3), styles)

        val theme = KeyboardThemesCatalog.glassEffectTheme
        assertEquals(Color(theme.deckBackground), theme.toDeckColor())
        assertEquals(Color(theme.keyBackground), theme.toKeyColor())
        assertEquals(Color(theme.keyBorder), theme.toBorderColor())
        assertEquals(Color(theme.keyText), theme.toTextColor())
        assertEquals(Color(theme.accentColor), theme.toAccentColor())
        assertEquals(Color(theme.specialKeyBackground), theme.toSpecialKeyColor())
        assertEquals(Color(theme.specialKeyText), theme.toSpecialTextColor())
    }
}
