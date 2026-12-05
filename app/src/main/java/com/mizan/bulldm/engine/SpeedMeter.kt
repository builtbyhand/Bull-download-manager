package com.mizan.bulldm.engine

import java.util.concurrent.atomic.AtomicLong

class SpeedMeter {
    private val accumulator = AtomicLong(0L)
    private val window = LongArray(WINDOW_SAMPLES)
    private var index = 0
    private var count = 0

    fun recordBytes(bytes: Long) {
        if (bytes > 0L) {
            accumulator.addAndGet(bytes)
        }
    }

    fun sampleAndGetSpeed(): Long {
        val delta = accumulator.getAndSet(0L)
        window[index] = delta
        index = (index + 1) % WINDOW_SAMPLES
        if (count < WINDOW_SAMPLES) {
            count++
        }
        var sum = 0L
        for (i in 0 until count) {
            sum += window[i]
        }
        val windowSeconds = (count * SAMPLE_INTERVAL_MS) / 1000.0
        return if (windowSeconds > 0.0) (sum / windowSeconds).toLong() else 0L
    }

    fun reset() {
        accumulator.set(0L)
        window.fill(0L)
        index = 0
        count = 0
    }

    companion object {
        const val SAMPLE_INTERVAL_MS = 500L
        private const val WINDOW_SAMPLES = 6 // 3 seconds at 500 ms intervals
    }
}
