package com.example

import com.example.engine.PremiumStickerCatalog
import com.example.engine.PremiumStickerCategory
import com.example.engine.StickerGalleryFilter
import com.example.model.EmojiCatalog
import com.example.model.EmojiSkinTone
import com.example.model.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit tests verifying the 78-sticker 3D cartoon character catalog (50 original + 28 new),
 * 9 category counts, search & filter logic, and on-disk asset integrity.
 */
class ExampleUnitTest {

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun premiumStickersCatalog_has78UniqueConsistentAssets() {
    assertEquals(78, PremiumStickerCatalog.totalCount)
    assertEquals(78, PremiumStickerCatalog.allStickers.size)
    assertEquals(78, PremiumStickerCatalog.allStickers.map { it.id }.distinct().size)
    assertEquals(78, PremiumStickerCatalog.allStickers.map { it.fileName }.distinct().size)
    assertEquals(78, PremiumStickerCatalog.allStickers.map { it.title }.distinct().size)

    assertEquals(9, PremiumStickerCategory.entries.size)
    assertEquals(10, PremiumStickerCatalog.byCategory(PremiumStickerCategory.FUNNY_HAPPY).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.LOVE_ROMANTIC).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.ANGRY_ATTITUDE).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.SAD_EMOTIONAL).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.OMG_SURPRISE).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.FASHION_SPECIAL).size)
    assertEquals(10, PremiumStickerCatalog.byCategory(PremiumStickerCategory.SCHOOL_STUDY).size)
    assertEquals(10, PremiumStickerCatalog.byCategory(PremiumStickerCategory.DAILY_LIFE).size)
    assertEquals(8, PremiumStickerCatalog.byCategory(PremiumStickerCategory.FRIENDSHIP_FUN).size)

    PremiumStickerCategory.entries.forEach { category ->
      assertEquals(category.expectedCount, PremiumStickerCatalog.byCategory(category).size)
    }

    val expectedNumbers = (1..75).toList() + listOf(77, 79, 80)
    val expectedNames = expectedNumbers.map { idx ->
      "sticker-${idx.toString().padStart(3, '0')}.png"
    }
    assertEquals(expectedNames, PremiumStickerCatalog.allStickers.map { it.fileName })
  }

  @Test
  fun premiumStickerAssets_existOnDisk() {
    val assetsDir = listOf(
      File("app/src/main/assets/stickers"),
      File("src/main/assets/stickers")
    ).firstOrNull { it.isDirectory }
      ?: error("Could not locate assets/stickers directory from ${File(".").absolutePath}")

    PremiumStickerCatalog.allStickers.forEach { item ->
      val assetFile = File(assetsDir, item.fileName)
      assertTrue("Missing sticker asset: ${assetFile.path}", assetFile.isFile)
      assertTrue("Empty sticker asset: ${assetFile.path}", assetFile.length() > 1000L)
    }

    val diskPngNames = assetsDir.listFiles { file -> file.isFile && file.extension == "png" }
      ?.map { it.name }
      ?.toSet()
      ?: emptySet()
    assertEquals(78, diskPngNames.size)
    assertEquals(PremiumStickerCatalog.allStickers.map { it.fileName }.toSet(), diskPngNames)
  }

  @Test
  fun premiumStickerFiltering_supportsSearchFavoritesAndRecents() {
    val allStickers = PremiumStickerCatalog.allStickers
    assertEquals(78, PremiumStickerCatalog.filterStickers("", StickerGalleryFilter.ALL, emptySet(), emptyList()).size)

    val laughResults = PremiumStickerCatalog.filterStickers("laugh", StickerGalleryFilter.ALL, emptySet(), emptyList())
    assertTrue(laughResults.any { it.id == "sticker_001" })

    val numberResult = PremiumStickerCatalog.filterStickers("35", StickerGalleryFilter.ALL, emptySet(), emptyList())
    assertEquals(listOf("sticker_035"), numberResult.map { it.id })

    val pizzaResults = PremiumStickerCatalog.filterStickers("pizza", StickerGalleryFilter.ALL, emptySet(), emptyList())
    assertEquals(listOf("sticker_062"), pizzaResults.map { it.id })

    val graduationResults = PremiumStickerCatalog.filterStickers("graduation", StickerGalleryFilter.SCHOOL_STUDY, emptySet(), emptyList())
    assertEquals(listOf("sticker_060"), graduationResults.map { it.id })

    val newNumberResult = PremiumStickerCatalog.filterStickers("59", StickerGalleryFilter.ALL, emptySet(), emptyList())
    assertEquals(listOf("sticker_059"), newNumberResult.map { it.id })

    assertEquals(10, PremiumStickerCatalog.filterStickers("", StickerGalleryFilter.SCHOOL_STUDY, emptySet(), emptyList()).size)
    assertEquals(10, PremiumStickerCatalog.filterStickers("", StickerGalleryFilter.DAILY_LIFE, emptySet(), emptyList()).size)
    assertEquals(8, PremiumStickerCatalog.filterStickers("", StickerGalleryFilter.FRIENDSHIP_FUN, emptySet(), emptyList()).size)

    val favResults = PremiumStickerCatalog.filterStickers(
      query = "",
      filter = StickerGalleryFilter.FAVORITES,
      favoriteIds = setOf("sticker_011", "sticker_044", "sticker_080"),
      recentIds = emptyList()
    )
    assertEquals(listOf("sticker_011", "sticker_044", "sticker_080"), favResults.map { it.id })

    val recentResults = PremiumStickerCatalog.filterStickers(
      query = "",
      filter = StickerGalleryFilter.RECENT,
      favoriteIds = emptySet(),
      recentIds = listOf("sticker_077", "sticker_020", "sticker_003")
    )
    assertEquals(listOf("sticker_077", "sticker_020", "sticker_003"), recentResults.map { it.id })

    assertTrue(allStickers.all { it.assetPath.startsWith("stickers/sticker-") && it.assetPath.endsWith(".png") })
  }

  @Test
  fun modernEmojiLibrary_hasNineCategoriesSkinTonesAndSearch() {
    assertEquals(
      listOf(
        "Smileys & Emotion",
        "People & Body",
        "Animals & Nature",
        "Food & Drink",
        "Travel & Places",
        "Activities",
        "Objects",
        "Symbols",
        "Flags"
      ),
      EmojiCatalog.categories.map { it.title }
    )
    assertNull(EmojiCatalog.categories.firstOrNull { it.id == "ai_unique" || it.icon == "\uD83E\uDD16" })
    assertTrue(EmojiCatalog.categories.all { it.entries.size >= 40 })

    // Skin tones apply to simple, variation-selector, and ZWJ human emojis cleanly
    assertEquals("👍🏽", EmojiCatalog.applySkinToneToEmoji("👍", EmojiSkinTone.MEDIUM))
    assertEquals("✌🏽", EmojiCatalog.applySkinToneToEmoji("✌️", EmojiSkinTone.MEDIUM))
    assertEquals("🙋🏽‍♂️", EmojiCatalog.applySkinToneToEmoji("🙋‍♂️", EmojiSkinTone.MEDIUM))

    val bangladeshMatches = EmojiCatalog.search("bangladesh", EmojiSkinTone.DEFAULT, null)
    assertTrue(bangladeshMatches.contains("🇧🇩"))

    val heartMatches = EmojiCatalog.search("heart", EmojiSkinTone.DEFAULT, null)
    assertTrue(heartMatches.contains("❤️"))

    val defaults = KeyboardSettings()
    assertEquals(EmojiSkinTone.DEFAULT, defaults.emojiSkinTone)
    assertTrue(defaults.showEmojiRecents)
    assertTrue(defaults.showEmojiFrequent)
    assertTrue(defaults.voiceAutoPunctuation)
    assertTrue(defaults.voiceContinuousLockEnabled)
  }
}
