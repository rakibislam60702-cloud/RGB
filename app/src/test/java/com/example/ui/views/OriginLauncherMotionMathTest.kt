package com.example.ui.views

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OriginLauncherMotionMathTest {

    private val originX = -60f
    private val itemCenters = listOf(90f, 175f, 255f, 335f, 415f, 505f, 600f)

    @Test
    fun `at progress 0 all items sit inside left launcher origin with zero alpha`() {
        val capsule = OriginLauncherMotionMath.computeCapsuleFrame(0f)
        assertEquals(0f, capsule.revealProgress, 0.0001f)
        assertEquals(0f, capsule.capsuleAlpha, 0.0001f)
        assertEquals(0f, capsule.launcherGlowProgress, 0.0001f)
        assertEquals(1f, capsule.launcherScale, 0.0001f)

        itemCenters.forEachIndexed { idx, center ->
            val frame = OriginLauncherMotionMath.computeItemFrame(
                progress = 0f,
                itemIndex = idx,
                totalItems = itemCenters.size,
                itemCenterXInViewport = center,
                launcherOriginXInViewport = originX
            )
            assertEquals(0f, frame.alpha, 0.0001f)
            assertEquals(originX, center + frame.translationX, 0.01f)
            assertEquals(0.42f, frame.scale, 0.001f)
        }
    }

    @Test
    fun `opening reveals launcher cyan glow first and icons sequentially left to right`() {
        val earlyCapsule = OriginLauncherMotionMath.computeCapsuleFrame(0.18f)
        assertTrue("Launcher cyan glow should illuminate early on tap", earlyCapsule.launcherGlowProgress > 0.75f)
        assertTrue("Glass capsule should begin expanding right", earlyCapsule.revealProgress > 0.35f)

        val midProgress = 0.32f
        val frames = itemCenters.mapIndexed { idx, center ->
            OriginLauncherMotionMath.computeItemFrame(
                progress = midProgress,
                itemIndex = idx,
                totalItems = itemCenters.size,
                itemCenterXInViewport = center,
                launcherOriginXInViewport = originX
            )
        }

        // Leftmost branding item emerges before middle icons, which emerge before rightmost icons
        assertTrue(frames[0].alpha > frames[3].alpha)
        assertTrue(frames[3].alpha > frames[6].alpha)
        assertEquals(0f, frames[6].alpha, 0.0001f)
        assertTrue(frames[0].scale > frames[3].scale)
    }

    @Test
    fun `closing retracts icons sequentially right to left towards launcher origin`() {
        // High closing progress (just started closing from 1 -> 0): rightmost item leaves settled state first
        val nearOpen = itemCenters.mapIndexed { idx, center ->
            OriginLauncherMotionMath.computeItemFrame(
                progress = 0.80f,
                itemIndex = idx,
                totalItems = itemCenters.size,
                itemCenterXInViewport = center,
                launcherOriginXInViewport = originX
            )
        }
        assertEquals(1f, nearOpen[0].alpha, 0.001f)
        assertEquals(0f, nearOpen[0].translationX, 0.01f)
        assertTrue("Rightmost icon must begin moving back toward origin first", nearOpen[6].translationX < 0f)

        // Low closing progress (nearly merged into launcher): rightmost is already gone while leftmost is last remaining
        val nearClosed = itemCenters.mapIndexed { idx, center ->
            OriginLauncherMotionMath.computeItemFrame(
                progress = 0.16f,
                itemIndex = idx,
                totalItems = itemCenters.size,
                itemCenterXInViewport = center,
                launcherOriginXInViewport = originX
            )
        }
        assertTrue("Leftmost branding capsule is final remaining item on close", nearClosed[0].alpha > 0.4f)
        assertEquals(0f, nearClosed[5].alpha, 0.0001f)
        assertEquals(0f, nearClosed[6].alpha, 0.0001f)
        assertTrue("Leftmost item is returning towards launcher origin", nearClosed[0].translationX < 0f)
    }

    @Test
    fun `at progress 1 capsule and all items settle cleanly at full scale and zero offset`() {
        val capsule = OriginLauncherMotionMath.computeCapsuleFrame(1f)
        assertEquals(1f, capsule.revealProgress, 0.0001f)
        assertEquals(1f, capsule.capsuleAlpha, 0.0001f)
        assertEquals(1f, capsule.launcherGlowProgress, 0.0001f)
        assertEquals(1f, capsule.launcherScale, 0.0001f)

        itemCenters.forEachIndexed { idx, center ->
            val frame = OriginLauncherMotionMath.computeItemFrame(
                progress = 1f,
                itemIndex = idx,
                totalItems = itemCenters.size,
                itemCenterXInViewport = center,
                launcherOriginXInViewport = originX
            )
            assertEquals(1f, frame.alpha, 0.0001f)
            assertEquals(1f, frame.scale, 0.0001f)
            assertEquals(0f, frame.translationX, 0.0001f)
        }
    }

    @Test
    fun `capsule width never overflows bounds and item spring overshoot stays controlled`() {
        for (step in 0..100) {
            val p = step / 100f
            val capsule = OriginLauncherMotionMath.computeCapsuleFrame(p)
            assertTrue(capsule.revealProgress in 0f..1f)
            assertTrue(capsule.capsuleAlpha in 0f..1f)
            assertTrue(capsule.launcherGlowProgress in 0f..1f)

            itemCenters.forEachIndexed { idx, center ->
                val item = OriginLauncherMotionMath.computeItemFrame(
                    progress = p,
                    itemIndex = idx,
                    totalItems = itemCenters.size,
                    itemCenterXInViewport = center,
                    launcherOriginXInViewport = originX
                )
                assertTrue(item.alpha in 0f..1f)
                assertTrue(item.scale in 0.42f..1.05f)
            }
        }
    }
}
