package org.polyfrost.polydium.client.perf

import java.util.Arrays

class FrameStats {
    private val timestamps = LongArray(CAPACITY)
    private val deltas = LongArray(CAPACITY)
    private val sorted = LongArray(CAPACITY)
    private var head = 0
    private var size = 0
    private var lastFrame = -1L
    private var lastUpdate = 0L

    @JvmField var smooth = 0.0

    @JvmField var average = 0.0

    @JvmField var onePercentLow = 0.0

    @JvmField var pointOnePercentLow = 0.0

    fun pause() {
        this.lastFrame = -1L
    }

    fun frame(now: Long): Boolean {
        if (this.lastFrame != -1L) {
            if (this.size == CAPACITY) {
                this.head = (this.head + 1) and MASK
                this.size--
            }

            val index = (this.head + this.size++) and MASK
            this.timestamps[index] = now
            this.deltas[index] = now - this.lastFrame
        }

        this.lastFrame = now

        while (this.size > 0 && now - this.timestamps[this.head] > WINDOW_NANOS) {
            this.head = (this.head + 1) and MASK
            this.size--
        }

        if (now - this.lastUpdate < UPDATE_NANOS)
            return false

        this.lastUpdate = now
        if (this.size == 0) {
            this.average = (0.0.also { this.pointOnePercentLow = it }).also { this.onePercentLow = it }
            this.smooth = this.average
            return true
        }

        var total = 0L
        var recentTotal = 0L
        var recent = 0
        for (i in 0 until this.size) {
            val index = (this.head + i) and MASK
            val delta = this.deltas[index]
            this.sorted[i] = delta
            total += delta
            if (now - this.timestamps[index] <= SMOOTH_NANOS) {
                recentTotal += delta
                recent++
            }
        }

        Arrays.sort(this.sorted, 0, this.size)
        this.average = this.size * 1_000_000_000.0 / total
        this.onePercentLow = this.low(1.0)
        this.pointOnePercentLow = this.low(0.1)
        this.smooth = if (recent == 0) 0.0 else recent * 1_000_000_000.0 / recentTotal
        return true
    }

    private fun low(percent: Double): Double {
        val count = Math.max(1, Math.ceil(this.size * (percent / 100.0)).toInt())
        var sum = 0L
        for (i in this.size - count until this.size)
            sum += this.sorted[i]

        return count * 1_000_000_000.0 / sum
    }

    companion object {
        private const val SMOOTH_NANOS = 500_000_000L
        private const val WINDOW_NANOS = 5_000_000_000L
        private const val UPDATE_NANOS = 500_000_000L
        private const val CAPACITY = 1 shl 14
        private const val MASK = CAPACITY - 1
    }
}
