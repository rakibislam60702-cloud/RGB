package com.example.ui.views

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CornerLauncherRotationStateTest {

    @Test
    fun `initial collapsed state is strictly static at zero degrees`() {
        val state = CornerLauncherRotationState()
        assertFalse(state.isRotating)
        assertEquals(0f, state.rotationDegrees, 0.0001f)
    }

    @Test
    fun `active state wraps continuous rotation smoothly around 360 degrees`() {
        val state = CornerLauncherRotationState()
        assertTrue(state.setActiveRotation(0f))
        assertTrue(state.isRotating)
        assertEquals(0f, state.rotationDegrees, 0.0001f)

        assertTrue(state.setActiveRotation(90f))
        assertEquals(90f, state.rotationDegrees, 0.0001f)

        assertTrue(state.setActiveRotation(360f))
        assertEquals(0f, state.rotationDegrees, 0.0001f)

        assertTrue(state.setActiveRotation(450f))
        assertEquals(90f, state.rotationDegrees, 0.0001f)

        assertFalse(state.setActiveRotation(90f))
    }

    @Test
    fun `close reset stops rotation immediately and returns to exact zero degrees`() {
        val state = CornerLauncherRotationState()
        state.setActiveRotation(142.5f)
        assertTrue(state.isRotating)

        assertTrue(state.resetToStatic())
        assertFalse(state.isRotating)
        assertEquals(0f, state.rotationDegrees, 0.0001f)
        assertFalse(state.resetToStatic())

        assertTrue(state.setActiveRotation(0f))
        assertTrue(state.isRotating)
        assertEquals(0f, state.rotationDegrees, 0.0001f)
    }

    @Test
    fun `dual icon closed state shows ONLY state 1 corners with zero orbital visibility`() {
        val state = LauncherDualIconState()
        assertEquals(0f, state.transitionProgress, 0.0001f)
        assertEquals(1f, state.state1Alpha, 0.0001f)
        assertEquals(0f, state.state2Alpha, 0.0001f)
        assertFalse(state.isOrbRotating)
        assertEquals(0f, state.orbAngleDegrees, 0.0001f)
    }

    @Test
    fun `dual icon open state hides state 1 completely and shows ONLY rotating orbital icon`() {
        val state = LauncherDualIconState()
        assertTrue(state.setTransitionProgress(0.45f))
        assertEquals(0f, state.state1Alpha, 0.0001f)
        assertEquals(1f, state.state2Alpha, 0.0001f)

        assertTrue(state.setTransitionProgress(1f))
        assertEquals(0f, state.state1Alpha, 0.0001f)
        assertEquals(1f, state.state2Alpha, 0.0001f)

        assertTrue(state.setOrbRotation(120f))
        assertTrue(state.isOrbRotating)
        assertEquals(120f, state.orbAngleDegrees, 0.0001f)

        assertTrue(state.setOrbRotation(420f))
        assertEquals(60f, state.orbAngleDegrees, 0.0001f)
    }

    @Test
    fun `dual icon close stops orb rotation immediately and restores state 1 cleanly`() {
        val state = LauncherDualIconState()
        state.setTransitionProgress(1f)
        state.setOrbRotation(215f)
        assertTrue(state.isOrbRotating)

        // Immediately stop orb rotation on close tap
        assertTrue(state.stopOrbRotation())
        assertFalse(state.isOrbRotating)
        assertEquals(0f, state.orbAngleDegrees, 0.0001f)

        // Finish closing back to State 1
        assertTrue(state.resetToClosedStatic())
        assertEquals(0f, state.transitionProgress, 0.0001f)
        assertEquals(1f, state.state1Alpha, 0.0001f)
        assertEquals(0f, state.state2Alpha, 0.0001f)
        assertFalse(state.isOrbRotating)
        assertEquals(0f, state.orbAngleDegrees, 0.0001f)

        // Reopening resumes State 2 and orb rotation cleanly
        assertTrue(state.setTransitionProgress(1f))
        assertTrue(state.setOrbRotation(15f))
        assertEquals(0f, state.state1Alpha, 0.0001f)
        assertEquals(1f, state.state2Alpha, 0.0001f)
        assertTrue(state.isOrbRotating)
    }
}
