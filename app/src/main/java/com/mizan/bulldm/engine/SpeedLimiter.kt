package com.mizan.bulldm.engine

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

@Singleton
class SpeedLimiter @Inject constructor() {
    private val mutex = Mutex()

    @Volatile
    private var limitBytesPerSec: Long = 0L
    private var availableTokens: Double = 0.0
    private var lastRefillNanos: Long = System.nanoTime()

    fun setLimitBytesPerSec(limit: Long) {
        limitBytesPerSec = limit.coerceAtLeast(0L)
    }

    suspend fun acquire(bytes: Int) {
        if (bytes <= 0) return
        val limit = limitBytesPerSec
        if (limit <= 0L) return

        while (true) {
            val waitMs: Long = mutex.withLock {
                val currentLimit = limitBytesPerSec
                if (currentLimit <= 0L) return

                val now = System.nanoTime()
                val elapsedSec = ((now - lastRefillNanos).coerceAtLeast(0L)) / 1_000_000_000.0
                lastRefillNanos = now

                val maxBucket = max(currentLimit / 4.0, 64.0 * 1024.0)
                availableTokens = min(maxBucket, availableTokens + elapsedSec * currentLimit)

                if (availableTokens >= bytes) {
                    availableTokens -= bytes
                    0L
                } else {
                    val deficit = bytes - availableTokens
                    max(1L, ((deficit / currentLimit) * 1000.0).toLong())
                }
            }

            if (waitMs <= 0L) return
            delay(waitMs.coerceAtMost(500L))
        }
    }
}
