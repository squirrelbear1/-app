package com.oslab.faceos.infer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InferenceServiceFrameValidationTest {
    @Test
    fun acceptsMaximumCameraFrameAndQuarterTurnRotations() {
        assertTrue(InferenceService.isValidFrame(480, 360, 480 * 360 * 4, 270))
    }

    @Test
    fun rejectsInvalidDimensionsLengthsAndRotations() {
        assertFalse(InferenceService.isValidFrame(0, 1, 0, 0))
        assertFalse(InferenceService.isValidFrame(481, 360, 481 * 360 * 4, 0))
        assertFalse(InferenceService.isValidFrame(2, 3, 23, 90))
        assertFalse(InferenceService.isValidFrame(1, 1, 4, 45))
        assertFalse(InferenceService.isValidFrame(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, 0))
    }
}
