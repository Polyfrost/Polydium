package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.longs.LongArrayList

import java.util.Random

class PendingRanges {
    private val ranges = LongArrayList()
    private val scratch = LongArray(3)

    fun clear() {
        this.ranges.clear()
    }

    fun overlaps(buffer: Long, start: Long, end: Long): Boolean {
        val before = this.firstAtOrAfter(buffer, end) - 1
        return before >= 0 && this.ranges.getLong(before * 3) == buffer && start < this.ranges.getLong(before * 3 + 2)
    }

    fun add(buffer: Long, start: Long, end: Long) {
        val range = this.scratch
        range[0] = buffer
        range[1] = start
        range[2] = end
        this.ranges.addElements(this.insertion(buffer, start, end) * 3, range, 0, 3)
    }

    fun add(buffer: Long, start: Long, end: Long, readBuffer: Long, readStart: Long, readEnd: Long) {
        if (readBuffer == 0L) {
            this.add(buffer, start, end)
        } else if (readBuffer == buffer && readStart < end && start < readEnd) {
            this.add(buffer, Math.min(start, readStart), Math.max(end, readEnd))
        } else {
            this.add(buffer, start, end)
            this.add(readBuffer, readStart, readEnd)
        }
    }

    private fun insertion(buffer: Long, start: Long, end: Long): Int {
        val ranges = this.ranges
        var low = 0
        var high = ranges.size / 3
        while (low < high) {
            val middle = (low + high) ushr 1
            val middleBuffer = ranges.getLong(middle * 3)
            val middleStart = ranges.getLong(middle * 3 + 1)
            if (middleBuffer < buffer || (middleBuffer == buffer && (middleStart < start || (middleStart == start && ranges.getLong(middle * 3 + 2) <= end)))) {
                low = middle + 1
            } else {
                high = middle
            }
        }
        return low
    }

    private fun firstAtOrAfter(buffer: Long, start: Long): Int {
        val ranges = this.ranges
        var low = 0
        var high = ranges.size / 3
        while (low < high) {
            val middle = (low + high) ushr 1
            val middleBuffer = ranges.getLong(middle * 3)
            if (middleBuffer < buffer || (middleBuffer == buffer && ranges.getLong(middle * 3 + 1) < start)) {
                low = middle + 1
            } else {
                high = middle
            }
        }
        return low
    }

    companion object {
        @JvmStatic fun main(args: Array<String>) {
            val random = Random(if (args.size > 0) java.lang.Long.parseLong(args[0]) else 1L)
            var checks = 0L
            for (sequence in 0 until 50_000) {
                val sorted = PendingRanges()
                val linear = LongArrayList()
                var op = 0
                val ops = 1 + random.nextInt(48)
                while (op < ops) {
                    val target = randomRange(random)
                    val source = if (random.nextBoolean()) randomRange(random) else null
                    for (query in 0 until 4) {
                        val probe = randomRange(random)
                        check(sorted.overlaps(probe[0], probe[1], probe[2]) == linearOverlaps(linear, probe), "overlap differs from the linear scan")
                        checks++
                    }
                    val flush = linearOverlaps(linear, target) || (source != null && linearOverlaps(linear, source))
                    check(flush == (sorted.overlaps(target[0], target[1], target[2]) || (source != null && sorted.overlaps(source[0], source[1], source[2]))), "flush decision differs")
                    if (flush) {
                        sorted.clear()
                        linear.clear()
                    }
                    linear.addElements(linear.size, target)
                    if (source != null) {
                        linear.addElements(linear.size, source)
                    }
                    sorted.add(target[0], target[1], target[2], if (source == null) 0L else source[0], if (source == null) 0L else source[1], if (source == null) 0L else source[2])
                    op++
                }
            }
            System.out.println("PendingRanges: $checks overlap checks match the linear scan")
        }

        private fun randomRange(random: Random): LongArray {
            val start = random.nextInt(64).toLong()
            return longArrayOf((1 + random.nextInt(3)).toLong(), start, start + random.nextInt(17))
        }

        private fun linearOverlaps(ranges: LongArrayList, probe: LongArray): Boolean {
            var index = 0
            while (index < ranges.size) {
                if (ranges.getLong(index) == probe[0] && ranges.getLong(index + 1) < probe[2] && probe[1] < ranges.getLong(index + 2)) {
                    return true
                }
                index += 3
            }
            return false
        }

        private fun check(ok: Boolean, what: String) {
            if (!ok) {
                throw AssertionError(what)
            }
        }
    }
}
//?}
