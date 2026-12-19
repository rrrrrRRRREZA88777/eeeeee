package com.firerobot.android

/** Low-allocation alpha-beta tracker for stabilizing a detected point across frames. */
class TemporalPointTracker(private val alpha: Float = .68f, private val beta: Float = .16f, private val maxMisses: Int = 4) {
    data class Estimate(val x: Float, val y: Float, val velocityX: Float, val velocityY: Float, val age: Int)
    private var current: Estimate? = null
    private var misses = 0

    @Synchronized fun update(x: Float, y: Float, dtSeconds: Float = .125f): Estimate {
        require(x.isFinite() && y.isFinite())
        val dt = dtSeconds.coerceIn(.02f, .5f)
        val old = current
        val next = if (old == null) Estimate(x, y, 0f, 0f, 1) else {
            val px = old.x + old.velocityX * dt
            val py = old.y + old.velocityY * dt
            val rx = x - px; val ry = y - py
            Estimate(px + alpha * rx, py + alpha * ry, old.velocityX + beta * rx / dt,
                old.velocityY + beta * ry / dt, old.age + 1)
        }
        current = next; misses = 0
        return next
    }

    @Synchronized fun markMiss(): Estimate? {
        if (++misses > maxMisses) { reset(); return null }
        val old = current ?: return null
        return old.copy(x = old.x + old.velocityX * .125f, y = old.y + old.velocityY * .125f).also { current = it }
    }

    @Synchronized fun reset() { current = null; misses = 0 }
}
