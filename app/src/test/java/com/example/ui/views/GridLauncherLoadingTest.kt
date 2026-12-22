package com.example.ui.views

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM verification for the 3x3 Grid Launcher loading animation sequence,
 * neon glow activation, seamless loop wrapping, and zero-idle static defaults.
 */
class GridLauncherLoadingTest {

    @Test
    fun sequenceOrder_visitsAllNineSquaresExactlyOnce() {
        val seq = GridLauncherMotionMath.SEQUENCE_ORDER
        assertEquals(GridLauncherMotionMath.CELL_COUNT, seq.size)
        assertEquals(9, seq.size)
        assertEquals((0..8).toSet(), seq.toSet())
    }

    @Test
    fun staggeredSequence_illuminatesSquaresSequentiallyWithTrailingDim() {
        val step0Peak = GridLauncherMotionMath.SEQUENCE_ORDER[0]
        val step1Peak = GridLauncherMotionMath.SEQUENCE_ORDER[1]
        val farUnlit = GridLauncherMotionMath.SEQUENCE_ORDER[3]

        // Just after entering cell 0 plateau
        val phase0 = 0.055f
        val i0 = GridLauncherMotionMath.cellIntensity(step0Peak, phase0)
        val iFar = GridLauncherMotionMath.cellIntensity(farUnlit, phase0)
        assertTrue("Expected active cell to illuminate brightly (was $i0)", i0 > 0.90f)
        assertEquals("Expected distant cell to stay unlit outline", 0f, iFar, 0.001f)
        assertTrue("Expected neon glow on lit cell", GridLauncherMotionMath.cellGlowAlpha(i0) > 0.70f)
        assertEquals("Expected zero glow on unlit cell", 0f, GridLauncherMotionMath.cellGlowAlpha(iFar), 0.001f)

        // Advance one step forward: cell 1 peaks while cell 0 dims softly behind it
        val phase1 = phase0 + (1f / 9f)
        val i0After = GridLauncherMotionMath.cellIntensity(step0Peak, phase1)
        val i1Peak = GridLauncherMotionMath.cellIntensity(step1Peak, phase1)
        assertTrue("Expected next square to peak (was $i1Peak)", i1Peak > 0.90f)
        assertTrue("Expected previous square to dim below peak (was $i0After)", i0After in 0.2f..0.95f)
    }

    @Test
    fun cycleWrapsSeamlesslyWithNoDiscontinuity() {
        for (cell in 0 until GridLauncherMotionMath.CELL_COUNT) {
            val atStart = GridLauncherMotionMath.cellIntensity(cell, 0f)
            val atEnd = GridLauncherMotionMath.cellIntensity(cell, 1f)
            val atTwoCycles = GridLauncherMotionMath.cellIntensity(cell, 2f)
            assertEquals("Cell $cell wrap 0 vs 1", atStart, atEnd, 0.0001f)
            assertEquals("Cell $cell wrap 0 vs 2", atStart, atTwoCycles, 0.0001f)
        }
    }

    @Test
    fun cellScale_staysNeutralWhenUnlitAndLiftsWhenLit() {
        assertEquals(1.0f, GridLauncherMotionMath.cellScale(0f), 0.001f)
        assertTrue(GridLauncherMotionMath.cellScale(1f) > 1.05f)
        assertTrue(GridLauncherMotionMath.cellScale(1f) < 1.12f)
    }

    @Test
    fun allCellsGlowInRangeAndStayBoundedAcrossFullLoop() {
        for (sample in 0..180) {
            val phase = sample / 180f
            var litCount = 0
            for (cell in 0 until 9) {
                val intensity = GridLauncherMotionMath.cellIntensity(cell, phase)
                val glow = GridLauncherMotionMath.cellGlowAlpha(intensity)
                assertTrue("Intensity out of bounds: $intensity", intensity in 0f..1f)
                assertTrue("Glow out of bounds: $glow", glow in 0f..1f)
                if (intensity > 0.01f) litCount++
            }
            assertTrue("Expected active staggered wave throughout loop (lit=$litCount)", litCount in 3..6)
        }
    }

    @Test
    fun loadingState_defaultsStatic_animatesOnExpanded_andResetsCleanly() {
        val state = GridLauncherLoadingState()
        // Collapsed default = strictly static
        assertFalse(state.isAnimating)
        assertEquals(0f, state.cyclePhase, 0.0001f)

        // Repeated static reset is a clean no-op
        assertFalse(state.resetToStatic())

        // Expanded cycle updates phase smoothly
        assertTrue(state.setAnimatingPhase(0.35f))
        assertTrue(state.isAnimating)
        assertEquals(0.35f, state.cyclePhase, 0.0001f)

        // Repeated wrap stays bounded in [0, 1)
        assertTrue(state.setAnimatingPhase(1.25f))
        assertTrue(state.isAnimating)
        assertEquals(0.25f, state.cyclePhase, 0.0001f)

        // Collapse resets immediately to original static appearance
        assertTrue(state.resetToStatic())
        assertFalse(state.isAnimating)
        assertEquals(0f, state.cyclePhase, 0.0001f)

        // Repeated open -> close cycles stay clean with zero stuck state
        repeat(10) { i ->
            assertTrue(state.setAnimatingPhase(i * 0.1f))
            assertTrue(state.isAnimating)
            assertTrue(state.resetToStatic())
            assertFalse(state.isAnimating)
            assertEquals(0f, state.cyclePhase, 0.0001f)
        }
    }
}
