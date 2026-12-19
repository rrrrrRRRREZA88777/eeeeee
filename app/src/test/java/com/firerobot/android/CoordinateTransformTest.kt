package com.firerobot.android

import org.junit.Assert.*
import org.junit.Test

class CoordinateTransformTest {
    @Test fun mapsCroppedCoordinates() {
        val transform = CoordinateTransform(1080, 2400, 540, 1100, 1200, 50, 50)
        val p = transform.toDisplay(100f, 100f)
        assertEquals(200f, p.x, .01f)
        assertEquals(300f, p.y, .01f)
        assertTrue(transform.isValidPoint(p))
    }
    @Test fun rejectsOutOfDisplayPoint() {
        val transform = CoordinateTransform(100, 100, 100, 100, 100, 0, 0)
        assertFalse(transform.isValidPoint(transform.toDisplay(120f, 20f)))
    }
}
