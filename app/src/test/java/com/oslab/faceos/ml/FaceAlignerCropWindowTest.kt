package com.oslab.faceos.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FaceAlignerCropWindowTest {
    @Test
    fun preservesExistingScaleAndClampsSquareCropInsideTheImage() {
        assertEquals(SquareCropWindow(0, 10, 60), squareCropWindow(100, 80, 4f, 40f, 60f))
        assertEquals(SquareCropWindow(40, 20, 60), squareCropWindow(100, 80, 96f, 76f, 60f))
        assertEquals(SquareCropWindow(0, 0, 80), squareCropWindow(100, 80, 30f, 30f, 500f))
        assertEquals(SquareCropWindow(30, 20, 40), squareCropWindow(100, 80, 50f, 40f, 40.9f))
    }

    @Test
    fun rejectsInvalidGeometryBeforeAllocatingBitmap() {
        assertNull(squareCropWindow(100, 80, 20f, 20f, Float.NaN))
        assertNull(squareCropWindow(100, 80, 20f, 20f, Float.POSITIVE_INFINITY))
        assertNull(squareCropWindow(100, 80, 20f, 20f, 0f))
        assertNull(squareCropWindow(0, 80, 20f, 20f, 40f))
        assertNull(squareCropWindow(100, 80, Float.NaN, 20f, 40f))
    }
}
