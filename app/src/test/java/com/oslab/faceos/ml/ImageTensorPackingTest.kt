package com.oslab.faceos.ml

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class ImageTensorPackingTest {
    @Test
    fun preservesRgbNormalizationAndBgrByteRange() {
        val pixels = intArrayOf(0xFF804020.toInt(), 0x0000FF7F)

        assertArrayEquals(
            floatArrayOf(
                (128f - 127.5f) / 128f, (0f - 127.5f) / 128f,
                (64f - 127.5f) / 128f, (255f - 127.5f) / 128f,
                (32f - 127.5f) / 128f, (127f - 127.5f) / 128f
            ),
            packNchw(pixels, ChannelOrder.RGB, normalize = true),
            1e-6f
        )
        assertArrayEquals(
            floatArrayOf(32f, 127f, 64f, 255f, 128f, 0f),
            packNchw(pixels, ChannelOrder.BGR, normalize = false),
            0f
        )
    }
}
