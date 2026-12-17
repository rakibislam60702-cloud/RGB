package com.example.keyboard

import com.example.model.KeyboardHeightPreset
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveKeyboardMetricsTest {

    @Test
    fun portraitGalaxyM21_standardFourRow_isCompactLikeGboard() {
        // Samsung Galaxy M21: 1080x2340 @ ~420dpi (2.625) -> ~411.4dp x 891.4dp
        val metrics = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 411.4f,
            screenHeightDp = 891.4f,
            rowCount = 4,
            heightPreset = KeyboardHeightPreset.STANDARD
        )

        assertTrue("Toolbar should be compact (40-44dp), was ${metrics.toolbarHeightDp}", metrics.toolbarHeightDp in 40..44)
        assertTrue("Suggestion bar should be compact (30-34dp), was ${metrics.suggestionBarHeightDp}", metrics.suggestionBarHeightDp in 30..34)
        assertTrue("4-row total height should be compact (~255-285dp), was ${metrics.totalHeightDp}", metrics.totalHeightDp in 255..285)
        assertTrue("Key height must stay comfortable like Gboard (>= 44dp), was ${metrics.estimatedKeyHeightDp}", metrics.estimatedKeyHeightDp >= 44f)
    }

    @Test
    fun portraitGalaxyM21_standardFiveRowBengali_isMoreCompactThanGboardReference() {
        // Gboard 6-row reference screenshot on 1080x2340 is 1080x843 (~321dp total).
        // Zara Keyboard's 5-row Bengali (with toolbar + suggestion strip) should stay <= 315dp
        // while keeping individual key heights comfortable (~39-42dp).
        val metrics = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 411.4f,
            screenHeightDp = 891.4f,
            rowCount = 5,
            heightPreset = KeyboardHeightPreset.STANDARD
        )

        assertTrue("5-row Bengali total height should be <= 315dp, was ${metrics.totalHeightDp}", metrics.totalHeightDp <= 315)
        assertTrue("5-row Bengali total height should not collapse (< 285dp), was ${metrics.totalHeightDp}", metrics.totalHeightDp >= 285)
        assertTrue("Bengali key height must stay comfortable (>= 42dp), was ${metrics.estimatedKeyHeightDp}", metrics.estimatedKeyHeightDp >= 42f)
    }

    @Test
    fun heightPresets_orderMonotonicallyWithoutCramping() {
        val compact = ResponsiveKeyboardMetrics.calculate(411f, 891f, rowCount = 5, heightPreset = KeyboardHeightPreset.COMPACT)
        val standard = ResponsiveKeyboardMetrics.calculate(411f, 891f, rowCount = 5, heightPreset = KeyboardHeightPreset.STANDARD)
        val tall = ResponsiveKeyboardMetrics.calculate(411f, 891f, rowCount = 5, heightPreset = KeyboardHeightPreset.TALL)

        assertTrue(compact.deckHeightDp < standard.deckHeightDp)
        assertTrue(standard.deckHeightDp < tall.deckHeightDp)
        assertTrue("Compact 5-row key height must stay >= 34dp, was ${compact.estimatedKeyHeightDp}", compact.estimatedKeyHeightDp >= 34f)
    }

    @Test
    fun smallPhoneAndLandscape_scaleResponsivelyWithoutExceedingScreenShare() {
        val smallPhone = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 340f,
            screenHeightDp = 640f,
            rowCount = 5,
            heightPreset = KeyboardHeightPreset.STANDARD
        )
        assertTrue("Small phone total height <= 42% of height (268.8dp), was ${smallPhone.totalHeightDp}", smallPhone.totalHeightDp <= 269)
        assertTrue("Small phone keys stay >= 30dp, was ${smallPhone.estimatedKeyHeightDp}", smallPhone.estimatedKeyHeightDp >= 30f)

        val landscape = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 891f,
            screenHeightDp = 411f,
            rowCount = 5,
            heightPreset = KeyboardHeightPreset.STANDARD
        )
        assertTrue("Landscape total height <= 55% of height (~226dp), was ${landscape.totalHeightDp}", landscape.totalHeightDp <= 226)
        assertTrue("Landscape toolbar compact (<= 38dp), was ${landscape.toolbarHeightDp}", landscape.toolbarHeightDp <= 38)
    }

    @Test
    fun tabletWidth_capsScaleSoKeysDoNotOverstretch() {
        val tablet = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 900f,
            screenHeightDp = 1280f,
            rowCount = 4,
            heightPreset = KeyboardHeightPreset.STANDARD
        )
        val phone = ResponsiveKeyboardMetrics.calculate(
            screenWidthDp = 411f,
            screenHeightDp = 891f,
            rowCount = 4,
            heightPreset = KeyboardHeightPreset.STANDARD
        )
        assertTrue("Tablet deck should not scale excessively vs phone (${tablet.deckHeightDp} vs ${phone.deckHeightDp})", tablet.deckHeightDp <= (phone.deckHeightDp * 1.15f))
    }
}
