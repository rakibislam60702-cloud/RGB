package com.example

import com.example.keyboard.CursorTextLayout
import com.example.keyboard.SpacebarPrecisionCursorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.BreakIterator
import kotlin.math.abs

class SpacebarPrecisionCursorEngineTest {

    /**
     * Proportional multi-script test layout that models realistic variable glyph widths:
     * - narrow glyphs ('i', 'l', '.', ',', '!', ' ') -> ~12px
     * - average Latin lowercase -> ~24px
     * - wide Latin ('W', 'M', '@') -> ~44px
     * - Bengali / Devanagari clusters -> ~34px per grapheme cluster
     * - Emoji / ZWJ sequences -> ~52px per cluster
     */
    private class ProportionalTestLayout(
        private val text: String,
        private val density: Float = 2.0f
    ) : CursorTextLayout {

        private val boundaries: IntArray
        private val xPositions: FloatArray

        init {
            val iter = BreakIterator.getCharacterInstance()
            iter.setText(text)
            val boundList = mutableListOf(0)
            var b = iter.next()
            while (b != BreakIterator.DONE) {
                boundList.add(b)
                b = iter.next()
            }
            boundaries = boundList.toIntArray()
            xPositions = FloatArray(boundaries.size)
            var acc = 0f
            for (i in 0 until boundaries.lastIndex) {
                val start = boundaries[i]
                val end = boundaries[i + 1]
                acc += clusterWidthPx(text.substring(start, end))
                xPositions[i + 1] = acc
            }
        }

        private fun clusterWidthPx(cluster: String): Float {
            if (cluster.isEmpty()) return 0f
            val cp = cluster.codePointAt(0)
            val widthDp = when {
                cp in 0x1F000..0x1FAFF || cluster.contains('\u200D') || cluster.contains('\uFE0F') -> 26f
                cp in 0x0980..0x09FF || cp in 0x0900..0x097F -> 17f
                cluster.length == 1 && cluster[0] in charArrayOf('i', 'l', 'I', '.', ',', '!', ':', ';', '\'') -> 6f
                cluster.length == 1 && cluster[0] == ' ' -> 7f
                cluster.length == 1 && cluster[0] in charArrayOf('W', 'M', '@', 'G', 'Q') -> 22f
                cluster.length == 1 && cluster[0].isUpperCase() -> 15f
                else -> 12f
            }
            return widthDp * density
        }

        override val textLength: Int = text.length
        override val maxHorizontalPx: Float = xPositions.lastOrNull() ?: 0f

        override fun getCursorHorizontalPx(offset: Int): Float {
            val clamped = offset.coerceIn(0, text.length)
            for (i in boundaries.indices) {
                if (boundaries[i] == clamped) return xPositions[i]
                if (boundaries[i] > clamped && i > 0) {
                    val prevB = boundaries[i - 1]
                    val nextB = boundaries[i]
                    val frac = (clamped - prevB).toFloat() / (nextB - prevB).coerceAtLeast(1)
                    return xPositions[i - 1] + (xPositions[i] - xPositions[i - 1]) * frac
                }
            }
            return maxHorizontalPx
        }

        override fun getOffsetForHorizontalPx(horizontalPx: Float): Int {
            val target = horizontalPx.coerceIn(0f, maxHorizontalPx)
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            for (i in xPositions.indices) {
                val dist = abs(target - xPositions[i])
                if (dist < bestDist) {
                    bestDist = dist
                    bestIdx = i
                }
            }
            return boundaries[bestIdx]
        }
    }

    @Test
    fun variableCharacterWidthUsesActualLayoutNotFixedCharsPerPixel() {
        val density = 2f
        val text = "iiiiiiWWWWWW"
        val layout = ProportionalTestLayout(text, density)
        val engine = SpacebarPrecisionCursorEngine()

        // Start at 0, drag +36dp right -> should cross ~4-5 narrow 'i's
        engine.beginSession(text, 0, anchorTouchX = 200f, density = density, layout = layout, uptimeMs = 100L)
        val afterNarrowDrag = engine.updateDrag(currentTouchX = 200f + 36f * density, viewWidthPx = 800f, uptimeMs = 132L)
        val narrowCharsCrossed = afterNarrowDrag

        // Now start at 'W' boundary (index 6), drag identical +36dp right -> should cross far fewer wide 'W's!
        val engineWide = SpacebarPrecisionCursorEngine()
        engineWide.beginSession(text, 6, anchorTouchX = 200f, density = density, layout = layout, uptimeMs = 100L)
        val afterWideDrag = engineWide.updateDrag(currentTouchX = 200f + 36f * density, viewWidthPx = 800f, uptimeMs = 132L)
        val wideCharsCrossed = afterWideDrag - 6

        assertTrue("Expected narrow 'i' run ($narrowCharsCrossed) > wide 'W' run ($wideCharsCrossed)", narrowCharsCrossed > wideCharsCrossed)
    }

    @Test
    fun shortWordAnchorDeadZoneAndReturnToOriginWorkAccurately() {
        val density = 2f
        val text = "Hello"
        val layout = ProportionalTestLayout(text, density)
        val engine = SpacebarPrecisionCursorEngine()

        val start = engine.beginSession(text, 2, anchorTouchX = 300f, density = density, layout = layout, uptimeMs = 100L)
        assertEquals(2, start)

        // Small jitter within dead-zone (< 3dp) must not move cursor
        assertEquals(2, engine.updateDrag(300f + 2f * density, 720f, 116L))
        assertEquals(2, engine.updateDrag(300f - 2.5f * density, 720f, 132L))

        // Drag right to end, then back to original touch X -> preserves anchor offset
        val movedRight = engine.updateDrag(300f + 40f * density, 720f, 160L)
        assertTrue(movedRight > 2)
        val backToAnchor = engine.updateDrag(300f, 720f, 200L)
        assertEquals(2, backToAnchor)

        // Release keeps committed position without resetting
        val finalPos = engine.finishSession(300f + 40f * density, 720f, 220L)
        assertTrue(finalPos > 2)
        assertFalse(engine.isActive)
    }

    @Test
    fun bengaliAndHindiGraphemeClustersAreNeverSplitMidCluster() {
        val density = 2f
        val bengali = "আমার সোনার বাংলা"
        val bnLayout = ProportionalTestLayout(bengali, density)
        val bnEngine = SpacebarPrecisionCursorEngine()
        bnEngine.beginSession(bengali, bengali.length, anchorTouchX = 400f, density = density, layout = bnLayout, uptimeMs = 100L)

        val bnIter = BreakIterator.getCharacterInstance().apply { setText(bengali) }
        for (step in 1..20) {
            val pos = bnEngine.updateDrag(400f - step * 8f * density, 800f, 100L + step * 16L)
            assertTrue("Bengali offset $pos split grapheme cluster", bnIter.isBoundary(pos))
        }

        val hindi = "नमस्ते भारत दुनिया"
        val hiLayout = ProportionalTestLayout(hindi, density)
        val hiEngine = SpacebarPrecisionCursorEngine()
        hiEngine.beginSession(hindi, 0, anchorTouchX = 200f, density = density, layout = hiLayout, uptimeMs = 100L)

        val hiIter = BreakIterator.getCharacterInstance().apply { setText(hindi) }
        for (step in 1..20) {
            val pos = hiEngine.updateDrag(200f + step * 8f * density, 800f, 100L + step * 16L)
            assertTrue("Hindi offset $pos split grapheme cluster", hiIter.isBoundary(pos))
        }
    }

    @Test
    fun mixedLanguagePunctuationSpacesAndComplexEmojisMoveSafelyInBothDirections() {
        val density = 2f
        val mixed = "Ami বাংলা & नमस्ते!  👍🏽👨‍👩‍👧‍👦 ok?"
        val layout = ProportionalTestLayout(mixed, density)
        val engine = SpacebarPrecisionCursorEngine()

        // Start in middle
        val start = engine.beginSession(mixed, 15, anchorTouchX = 360f, density = density, layout = layout, uptimeMs = 100L)
        val emojiIter = BreakIterator.getCharacterInstance().apply { setText(mixed) }
        assertTrue(emojiIter.isBoundary(start))

        // Sweep right across spaces and multi-codepoint emojis to end
        var prev = start
        for (i in 1..15) {
            val pos = engine.updateDrag(360f + i * 16f * density, 720f, 100L + i * 16L)
            assertTrue("Offset $pos broke cluster/emoji", emojiIter.isBoundary(pos))
            assertTrue("Should clamp within bounds", pos in 0..mixed.length)
            assertTrue("Monotonic right drag", pos >= prev)
            prev = pos
        }
        assertEquals(mixed.length, prev)

        // Sweep left all the way to start (0)
        for (i in 1..30) {
            val pos = engine.updateDrag(360f + (15 - i * 2) * 16f * density, 720f, 400L + i * 16L)
            assertTrue("Offset $pos broke cluster/emoji", emojiIter.isBoundary(pos))
            assertTrue(pos in 0..mixed.length)
        }
        assertEquals(0, engine.currentOffset)
    }

    @Test
    fun longSentenceReachesBeginningMiddleAndEndWithEdgeAutoPanAndClampsCleanly() {
        val density = 2f
        val longSentence = "This is a much longer mixed sentence with English, বাংলা, और हिंदी words to verify beginning middle and end placement."
        val layout = ProportionalTestLayout(longSentence, density)
        val engine = SpacebarPrecisionCursorEngine()

        val viewWidth = 360f * density
        engine.beginSession(longSentence, longSentence.length, anchorTouchX = viewWidth * 0.5f, density = density, layout = layout, uptimeMs = 100L)

        // Drag to left edge and hold for edge auto-pan until hitting start (0)
        var t = 120L
        var reachedMiddle = false
        for (frame in 1..180) {
            t += 16L
            val pos = engine.updateDrag(currentTouchX = 4f * density, viewWidthPx = viewWidth, uptimeMs = t)
            if (pos in (longSentence.length / 3)..(2 * longSentence.length / 3)) {
                reachedMiddle = true
            }
            assertTrue(pos in 0..longSentence.length)
        }
        assertTrue("Expected cursor to pass smoothly through middle of long sentence", reachedMiddle)
        assertEquals("Expected long press edge pan to reach beginning (0)", 0, engine.currentOffset)

        // Overshooting left stays clamped at 0 and reversing moves smoothly to end
        for (frame in 1..220) {
            t += 16L
            val pos = engine.updateDrag(currentTouchX = viewWidth - 4f * density, viewWidthPx = viewWidth, uptimeMs = t)
            assertTrue(pos in 0..longSentence.length)
        }
        assertEquals("Expected drag to right edge to reach end", longSentence.length, engine.finishSession())
    }

    @Test
    fun emptyTextStaysAtZeroWithoutCrash() {
        val density = 3f
        val layout = ProportionalTestLayout("", density)
        val engine = SpacebarPrecisionCursorEngine()

        assertEquals(0, engine.beginSession("", 5, anchorTouchX = 400f, density = density, layout = layout, uptimeMs = 100L))
        assertEquals(0, engine.updateDrag(100f, 1080f, 120L))
        assertEquals(0, engine.updateDrag(900f, 1080f, 140L))
        assertEquals(0, engine.finishSession(900f, 1080f, 160L))
    }
}
