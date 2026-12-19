package com.firerobot.android

/** Maps capture-frame coordinates to physical display pixels, including crop offset. */
class CoordinateTransform(
    private val displayWidth: Int, private val displayHeight: Int,
    private val capturedWidth: Int, private val capturedHeight: Int,
    private val fullCapturedHeight: Int, private val statusBarPx: Int,
    private val capturedTopOffsetPx: Int = (statusBarPx.toDouble() * fullCapturedHeight / displayHeight.coerceAtLeast(1)).toInt()
) {
    data class Point(val x: Float, val y: Float)
    private val valid = displayWidth > 0 && displayHeight > 0 && capturedWidth > 0 && capturedHeight > 0 && fullCapturedHeight > 0
    private val sx = if (capturedWidth > 0) displayWidth.toFloat() / capturedWidth else 0f
    private val sy = if (fullCapturedHeight > 0) displayHeight.toFloat() / fullCapturedHeight else 0f
    fun toDisplay(x: Float, y: Float): Point = Point(x * sx, (y + capturedTopOffsetPx) * sy)
    fun isValidPoint(point: Point): Boolean = valid && point.x.isFinite() && point.y.isFinite() &&
        point.x >= 0f && point.x < displayWidth.toFloat() && point.y >= 0f && point.y < displayHeight.toFloat()
}
