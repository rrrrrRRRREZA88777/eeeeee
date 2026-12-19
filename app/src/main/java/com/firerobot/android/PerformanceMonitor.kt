package com.firerobot.android

import android.os.Debug
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

/** Low-allocation rolling performance telemetry for the real-time analysis loop. */
class PerformanceMonitor(private val windowSize: Int = 24) {
    private val frames = AtomicLong(0)
    private var lastFrameNs = 0L
    private var fpsEma = 0.0
    private var latencyEma = 0.0
    private var samples = 0

    @Synchronized
    fun record(processingMs: Long, nowNs: Long = System.nanoTime()): Snapshot {
        if (lastFrameNs != 0L) {
            val instantaneous = 1_000_000_000.0 / max(1L, nowNs - lastFrameNs)
            fpsEma = if (samples == 0) instantaneous else fpsEma * 0.82 + instantaneous * 0.18
        }
        latencyEma = if (samples == 0) processingMs.toDouble() else latencyEma * 0.82 + processingMs * 0.18
        lastFrameNs = nowNs
        samples = (samples + 1).coerceAtMost(windowSize)
        frames.incrementAndGet()
        val runtime = Runtime.getRuntime()
        val javaHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)
        val stable = if (fpsEma >= 6.0 && latencyEma <= 125.0) 1f else 0f
        return Snapshot(fpsEma.toFloat(), latencyEma.toFloat(), Debug.getNativeHeapAllocatedSize() / (1024f * 1024f), frames.get(), javaHeapMb, stable)
    }

    data class Snapshot(val fps: Float, val latencyMs: Float, val nativeHeapMb: Float, val totalFrames: Long,
        val javaHeapMb: Float, val frameStability: Float)
}
