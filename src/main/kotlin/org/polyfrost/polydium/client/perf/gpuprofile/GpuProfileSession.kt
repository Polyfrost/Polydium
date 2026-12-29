package org.polyfrost.polydium.client.perf.gpuprofile

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap
import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap

import java.util.Arrays

internal class GpuProfileSession internal constructor(@JvmField internal val request: GpuProfiler.Request, now: Long, @JvmField internal val environment: Map<String, String>, @JvmField internal val passLevel: Boolean) {
    @JvmField internal val startNanos: Long

    @JvmField internal val endNanos: Long

    @JvmField internal var frames = 0

    @JvmField internal var skippedFrames = 0

    @JvmField internal var lostFrames = 0

    @JvmField internal var overflowFrames = 0

    @JvmField internal var recordedFrames = 0

    @JvmField internal var incompletePresentFrames = 0

    @JvmField internal var samples = 0

    @JvmField internal val cpuFrames = LongArrayList()

    @JvmField internal val allCpuFrames = LongArrayList()

    @JvmField internal val gpuSpans = LongArrayList()

    @JvmField internal val measured = LongArrayList()

    @JvmField internal val presentWaits = LongArrayList()

    @JvmField internal val presentThreads = Object2IntLinkedOpenHashMap<String>()

    @JvmField internal val byKey = Totals()

    @JvmField internal val byPass = Totals()

    @JvmField internal val passGroups = Int2IntOpenHashMap()

    init {
        this.startNanos = now
        this.endNanos = now + request.seconds * 1_000_000_000L
    }

    internal fun frameEnded(presentWaitNanos: Long, presentThread: String?, presentMissing: Boolean) {
        presentWaits.add(presentWaitNanos)

        if (presentMissing)
            incompletePresentFrames++

        if (presentThread != null)
            presentThreads.addTo(presentThread, 1)
    }

    internal fun mergePasses(first: Int, continued: Int) {
        val group = passGroup(first)
        val other = passGroup(continued)

        if (group != other)
            passGroups.put(other, group)
    }

    internal fun passGroup(initialPass: Int): Int {
        var pass = initialPass
        while (passGroups.containsKey(pass))
            pass = passGroups[pass]

        return pass
    }

    internal fun addFrame(keys: IntArray, draws: IntArray, stamps: LongArray, count: Int, cpuNanos: Long, overflow: Boolean, keyParts: List<LongArray>) {
        frames++
        cpuFrames.add(cpuNanos)

        if (overflow)
            overflowFrames++

        var sum = 0L
        var previousEnd = if (count == 0) 0L else stamps[0]

        for (i in 0 until count) {
            val key = keys[i]

            if (key == GpuProfiler.DISCARDED)
                continue

            val end = stamps[i * 2 + 1]
            val duration = Math.max(0L, end - (if (passLevel) previousEnd else stamps[i * 2]))

            previousEnd = Math.max(previousEnd, end)
            sum += duration
            samples++
            byKey.add(key, duration, draws[i])
            byPass.add(keyParts[key][0].toInt(), duration, draws[i])
        }

        byKey.endFrame()
        byPass.endFrame()
        measured.add(sum)
        gpuSpans.add(if (count == 0) 0L else Math.max(0L, stamps[count * 2 - 1] - stamps[0]))
    }

    internal class Totals {
        @JvmField internal var nanos: LongArray = LongArray(256)

        @JvmField internal var maxFrameNanos: LongArray = LongArray(256)

        @JvmField internal var calls: LongArray = LongArray(256)

        @JvmField internal var draws: LongArray = LongArray(256)

        @JvmField internal var framesSeen: IntArray = IntArray(256)

        private var frameNanos = LongArray(256)
        private var touched = IntArray(256)
        private var isTouched = BooleanArray(256)
        private var touchedCount = 0

        internal fun add(id: Int, duration: Long, drawCount: Int) {
            grow(id + 1)

            if (!isTouched[id]) {
                isTouched[id] = true
                touched[touchedCount++] = id
            }

            frameNanos[id] += duration

            if (drawCount != GpuProfiler.CONTINUED) {
                calls[id]++
                draws[id] += drawCount
            }
        }

        internal fun endFrame() {
            for (i in 0 until touchedCount) {
                val id = touched[i]
                val frame = frameNanos[id]

                nanos[id] += frame
                maxFrameNanos[id] = Math.max(maxFrameNanos[id], frame)
                framesSeen[id]++
                frameNanos[id] = 0L
                isTouched[id] = false
            }

            touchedCount = 0
        }

        internal fun size(): Int = nanos.size

        private fun grow(needed: Int) {
            if (needed <= nanos.size)
                return

            val size = Math.max(needed, nanos.size * 2)

            nanos = Arrays.copyOf(nanos, size)
            maxFrameNanos = Arrays.copyOf(maxFrameNanos, size)
            calls = Arrays.copyOf(calls, size)
            draws = Arrays.copyOf(draws, size)
            framesSeen = Arrays.copyOf(framesSeen, size)
            frameNanos = Arrays.copyOf(frameNanos, size)
            isTouched = Arrays.copyOf(isTouched, size)
            touched = Arrays.copyOf(touched, size)
        }
    }
}
