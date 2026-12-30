package org.polyfrost.polydium.client.perf

import org.lwjgl.system.MemoryUtil
import org.slf4j.LoggerFactory

import java.util.Arrays
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.LockSupport

interface VertexCopyOwner {
    fun `polydium$finishVertexCopy`() {
        throw UnsupportedOperationException()
    }
}

class VertexCopy {
    private val next = AtomicInteger()
    private val state = AtomicInteger()

    @Volatile private var failure: Throwable? = null
    private var sources = LongArray(64)
    private var targets = LongArray(64)
    private var sizes = IntArray(64)
    private var count = 0
    private var pending = false
    private var measured = false
    private var bytes = 0L
    private var workerNanos = 0L

    fun begin(measureDirect: Boolean) {
        if (this.pending)
            error("The previous vertex copies have not finished")

        this.count = 0
        this.measured = measureDirect
        this.bytes = 0L
        this.workerNanos = 0L
    }

    fun add(source: Long, target: Long, size: Int) {
        this.bytes += size

        var offset = 0
        while (offset < size) {
            if (this.count == this.sizes.size) {
                this.sources = Arrays.copyOf(this.sources, this.count * 2)
                this.targets = Arrays.copyOf(this.targets, this.count * 2)
                this.sizes = Arrays.copyOf(this.sizes, this.count * 2)
            }

            this.sources[this.count] = source + offset
            this.targets[this.count] = target + offset
            this.sizes[this.count] = Math.min(CHUNK_BYTES, size - offset)
            this.count++
            offset += CHUNK_BYTES
        }
    }

    fun seal() {
        if (this.pending)
            error("The previous vertex copies have not finished")

        if (this.count == 0)
            return

        this.next.set(0)
        this.pending = true
        VertexCopies.toStart = this
    }

    internal fun startInBackground() {
        if (!this.pending)
            return

        if (this.state.get() != IDLE)
            error("The vertex copies were already started")

        this.state.set(QUEUED)
        Worker.queue(this, !VertexCopies.fastFrames)
    }

    fun finish() {
        if (!this.pending)
            return

        val renderNanos = try {
            this.state.compareAndSet(QUEUED, IDLE)
            this.copyClaimed()
        } finally {
            while (this.state.get() == RUNNING)
                Thread.onSpinWait()

            this.pending = false

            if (VertexCopies.toStart === this)
                VertexCopies.toStart = null
        }

        val thrown = this.failure

        if (thrown == null) {
            if (this.measured)
                VertexCopies.measureDirectWrite(this.bytes, renderNanos + this.workerNanos)

            return
        }

        this.failure = null

        throw IllegalStateException("Copying vertices on the vertex copy thread failed", thrown)
    }

    internal fun runQueued() {
        if (!this.state.compareAndSet(QUEUED, RUNNING))
            return

        try {
            this.workerNanos = this.copyClaimed()
        } catch (thrown: Throwable) {
            this.failure = thrown
        } finally {
            this.state.set(IDLE)
        }
    }

    private fun copyClaimed(): Long {
        val start = System.nanoTime()
        val jobs = this.count

        var job = this.next.getAndIncrement()
        while (job < jobs) {
            MemoryUtil.memCopy(this.sources[job], this.targets[job], this.sizes[job].toLong())
            job = this.next.getAndIncrement()
        }

        return System.nanoTime() - start
    }

    companion object {
        private const val CHUNK_BYTES = 32768
        private const val IDLE = 0
        private const val QUEUED = 1
        private const val RUNNING = 2
    }

    private object Worker {
        private val JOB = AtomicReference<VertexCopy>()
        private val THREAD = Thread.ofPlatform().name("Polydium Vertex Copy").daemon().priority(Thread.MAX_PRIORITY).start { work() }

        @JvmStatic fun queue(copy: VertexCopy, wake: Boolean) {
            JOB.set(copy)

            if (wake)
                LockSupport.unpark(THREAD)
        }

        @JvmStatic private fun work() {
            while (true) {
                if (JOB.get() == null) {
                    LockSupport.park(Worker::class.java)
                    continue
                }

                val copy = JOB.getAndSet(null)

                if (copy != null)
                    copy.runQueued()
            }
        }
    }
}

object VertexCopies {
    private const val FAST_FRAME_NANOS = 250_000L
    private const val SMOOTHING_SHIFT = 4
    private const val SLOW_WRITES_TO_STAGE = 32
    private const val MEASURE_BYTES = 256 * 1024
    const val MIN_MEASURED_BYTES = 4 * 1024
    private val STAGING_MODE = System.getProperty("polydium.stagedUploads", "auto")

    private var levelPrepare = false
    private var inFlight: VertexCopyOwner? = null

    @JvmField internal var toStart: VertexCopy? = null
    private var lastLevelFrame = 0L
    private var averageFrameNanos = 0L

    @JvmField internal var fastFrames = false
    private var measuredBytes = 0L
    private var measuredNanos = 0L
    private var slowDirectWrites = 0
    private var directWritesSlow = false

    @JvmStatic fun beginLevelPrepare() {
        val now = System.nanoTime()

        if (lastLevelFrame != 0L) {
            val frameNanos = now - lastLevelFrame

            averageFrameNanos = if (averageFrameNanos == 0L) frameNanos else averageFrameNanos + ((frameNanos - averageFrameNanos) shr SMOOTHING_SHIFT)
            fastFrames = averageFrameNanos < FAST_FRAME_NANOS
        }

        lastLevelFrame = now
        levelPrepare = true
    }

    @JvmStatic fun endLevelPrepare() {
        levelPrepare = false

        val copy = toStart

        toStart = null

        copy?.startInBackground()
    }

    @JvmStatic fun isLevelPrepare(): Boolean = levelPrepare

    @JvmStatic fun track(owner: VertexCopyOwner) {
        val previous = inFlight
        if (previous != null && previous !== owner)
            previous.`polydium$finishVertexCopy`()

        inFlight = owner
    }

    @JvmStatic fun untrack(owner: VertexCopyOwner) {
        if (inFlight === owner)
            inFlight = null
    }

    @JvmStatic fun finishInFlight() {
        inFlight?.`polydium$finishVertexCopy`()
    }

    @JvmStatic fun stagesUploads(): Boolean = when (STAGING_MODE) {
        "on" -> true
        "off" -> false
        else -> directWritesSlow
    }

    @JvmStatic fun measureDirectWrite(bytes: Long, nanos: Long) {
        if (directWritesSlow || STAGING_MODE == "off" || bytes == 0L)
            return

        measuredBytes += bytes
        measuredNanos += nanos

        if (measuredBytes < MEASURE_BYTES)
            return

        val sampleBytes = measuredBytes
        val sampleNanos = measuredNanos
        measuredBytes = 0L
        measuredNanos = 0L

        if (sampleNanos <= sampleBytes) {
            slowDirectWrites = Math.max(0, slowDirectWrites - 1)
            return
        }

        if (++slowDirectWrites < SLOW_WRITES_TO_STAGE)
            return

        directWritesSlow = true
        LoggerFactory.getLogger("polydium/vulkan").info("Direct vertex writes ran at {} GB/s, moving them to system memory", "%.2f".format(Locale.ROOT, sampleBytes.toDouble() / sampleNanos))
    }
}
