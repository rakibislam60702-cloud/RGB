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

        // Setting identical angle does not trigger redundant invalidation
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

        // Repeated reset is a safe no-op
        assertFalse(state.resetToStatic())

        // Re-opening starts rotation again smoothly from 0 degrees
        assertTrue(state.setActiveRotation(0f))
        assertTrue(state.isRotating)
        assertEquals(0f, state.rotationDegrees, 0.0001f)
    }
}
