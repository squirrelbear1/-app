package com.oslab.faceos.ml

/** Model-specific channel order, from Android's packed ARGB pixels. */
internal enum class ChannelOrder(val firstShift: Int, val lastShift: Int) {
    RGB(16, 0),
    BGR(0, 16)
}

/** Preserve the bundled models' planar RGB/BGR and pixel-range contracts. */
internal fun packNchw(pixels: IntArray, order: ChannelOrder, normalize: Boolean): FloatArray {
    val plane = pixels.size
    val values = FloatArray(plane * 3)
    for (i in pixels.indices) {
        val pixel = pixels[i]
        val first = ((pixel shr order.firstShift) and 0xFF).toFloat()
        val green = ((pixel shr 8) and 0xFF).toFloat()
        val last = ((pixel shr order.lastShift) and 0xFF).toFloat()
        values[i] = if (normalize) (first - 127.5f) / 128f else first
        values[plane + i] = if (normalize) (green - 127.5f) / 128f else green
        values[2 * plane + i] = if (normalize) (last - 127.5f) / 128f else last
    }
    return values
}

internal data class SquareCropWindow(val left: Int, val top: Int, val side: Int)

/** Keep the existing liveness crop scale and edge-shifting behavior. */
internal fun squareCropWindow(
    imageWidth: Int,
    imageHeight: Int,
    centerX: Float,
    centerY: Float,
    requestedSide: Float
): SquareCropWindow? {
    if (imageWidth <= 0 || imageHeight <= 0 || !centerX.isFinite() || !centerY.isFinite() ||
        !requestedSide.isFinite() || requestedSide < 1f
    ) return null
    val side = requestedSide.coerceAtMost(minOf(imageWidth, imageHeight).toFloat()).toInt().coerceAtLeast(1)
    val left = (centerX - side / 2f).toInt().coerceIn(0, (imageWidth - side).coerceAtLeast(0))
    val top = (centerY - side / 2f).toInt().coerceIn(0, (imageHeight - side).coerceAtLeast(0))
    return SquareCropWindow(left, top, side)
}
