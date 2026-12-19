package com.firerobot.android

import org.junit.Assert.*
import org.junit.Test

class TemporalPointTrackerTest {
    @Test fun tracksAndSmoothsPoint() {
        val tracker = TemporalPointTracker()
        val first = tracker.update(100f, 100f)
        val second = tracker.update(103f, 102f)
        assertEquals(1, first.age)
        assertEquals(2, second.age)
        assertTrue(second.x in first.x..103f)
    }
    @Test fun resetsAfterMissLimit() {
        val tracker = TemporalPointTracker(maxMisses = 2)
        tracker.update(20f, 30f)
        assertNotNull(tracker.markMiss())
        assertNotNull(tracker.markMiss())
        assertNull(tracker.markMiss())
    }
}
