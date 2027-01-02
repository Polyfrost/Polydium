package org.polyfrost.polydium.client.perf.gpuprofile

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap

import java.util.Arrays
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier

object GpuProfiler {
    internal const val SLOTS = 4
    internal const val SAMPLES_PER_FRAME = 8192
    private const val QUERIES_PER_FRAME = SAMPLES_PER_FRAME * 2
    internal const val READ_BACK_FRAMES = SLOTS * 8

    internal const val DISCARDED = -1
    internal const val CONTINUED = -1

    @JvmField var recording = false

    private var stamps: GpuStamps? = null
    private var abandoned: GpuStamps? = null

    @JvmField internal var session: GpuProfileSession? = null
    private var request: Request? = null
    private var draining = false
    private var drainFrames = 0

    private var slot = 0
    private var slotWaitFrames = 0
    private var cursor = 0
    private var depth = 0
    private var sampleOpen = false
    private var flushOpen = false
    private var resumeAfterFlush = false
    private var resumeKey = 0
    private var frameStart = 0L
    private var frameTimed = false
    private val keys = Array(SLOTS) { IntArray(SAMPLES_PER_FRAME) }
    private val draws = Array(SLOTS) { IntArray(SAMPLES_PER_FRAME) }
    private val counts = IntArray(SLOTS)
    private val cpuNanos = LongArray(SLOTS)
    private val overflowed = BooleanArray(SLOTS)
    private val readBuffer = LongArray(QUERIES_PER_FRAME)

    private val labelIds = Object2IntOpenHashMap<String>()
    private val labelNames: MutableList<String> = ArrayList()
    private val pipelineIds = Reference2IntOpenHashMap<Any>()
    private val shaderNames = Reference2ObjectOpenHashMap<Any, String>()
    private val keyIds = Long2IntOpenHashMap()
    private val keyParts: MutableList<LongArray> = ArrayList()

    @Volatile private var timingPresent = false
    internal const val PRESENT_FRAMES = 8
    private val presentLock = Any()
    private var frameId = 0L
    private var nextPresentFrame = 0L
    private val presentFrames = LongArray(PRESENT_FRAMES)
    private val presentWaitNanos = LongArray(PRESENT_FRAMES)
    private val presentThreads = arrayOfNulls<String>(PRESENT_FRAMES)
    private val presentPending = BooleanArray(PRESENT_FRAMES)

    init {
        keyIds.defaultReturnValue(-1)
        pipelineIds.defaultReturnValue(-1)
        labelIds.defaultReturnValue(-1)
    }

    @JvmField val NO_PASS: Int = label("(no render pass)")

    @JvmField val UNNAMED: Int = label("(unnamed)")

    @JvmField val ENCODER: Int = label("command encoder")

    @JvmField val OP_CLEAR: Int = label("clear")

    @JvmField val OP_UPLOAD: Int = label("upload")

    @JvmField val OP_COPY: Int = label("copy")

    @JvmField val OP_PRESENT: Int = label("present")

    @JvmField val OP_BARRIER: Int = label("barrier")
    internal const val PASS_BEGIN_NAME = "(begin pass, attachment clears)"
    private val PASS_BEGIN = label(PASS_BEGIN_NAME)
    private val FIXED_LABELS = labelNames.size

    private var passLabel = NO_PASS
    private var encoderPass = NO_PASS
    private var drawLabel = UNNAMED
    private var legacyLabel: String? = null

    @JvmRecord internal data class Request(val seconds: Int, val done: Consumer<String>)

    @JvmStatic fun start(seconds: Int, done: Consumer<String>): Boolean {
        if (session != null || request != null)
            return false

        request = Request(seconds, done)

        return true
    }

    @JvmStatic fun busy(): Boolean = session != null || request != null

    @JvmStatic fun frame() {
        if (session == null && request == null)
            return

        frame(System.nanoTime())
    }

    @JvmStatic internal fun frame(initialNow: Long) {
        var now = initialNow
        if (session == null) {
            val started = request

            request = null

            if (started == null || !open(started))
                return

            session?.let { now = it.startNanos }
        }

        val current = session ?: return
        val presented: Boolean

        if (frameTimed)
            current.allCpuFrames.add(now - frameStart)

        frameTimed = false

        synchronized(presentLock) {
            presented = takePresents(current, frameId, false)
            frameId++
        }

        if (recording) {
            counts[slot] = cursor
            cpuNanos[slot] = now - frameStart
            current.recordedFrames++
            slot = (slot + 1) % SLOTS
        }

        recording = false
        sampleOpen = false
        flushOpen = false
        depth = 0
        cursor = 0
        frameStart = now

        var slotFree = collect(slot)

        if (slotFree) {
            slotWaitFrames = 0
        } else if (++slotWaitFrames > READ_BACK_FRAMES) {
            stamps?.recycle(slot * QUERIES_PER_FRAME, counts[slot] * 2)
            counts[slot] = -1
            current.lostFrames++
            slotWaitFrames = 0
            slotFree = true
        }

        if (!draining && now >= current.endNanos)
            draining = true

        if (draining) {
            var collected = slotFree

            var i = 1
            while (i < SLOTS && collected) {
                collected = collect((slot + i) % SLOTS)
                i++
            }

            if (collected && presented)
                finish(true)
            else if (++drainFrames > READ_BACK_FRAMES)
                finish(false)

            return
        }

        synchronized(presentLock) {
            val index = (frameId % PRESENT_FRAMES).toInt()

            if (presentFrames[index] >= 0) {
                takePresents(current, frameId - PRESENT_FRAMES, true)
                takePresents(current, frameId - 1, false)
            }

            presentFrames[index] = frameId
            presentWaitNanos[index] = 0L
            presentThreads[index] = null
            presentPending[index] = false
        }

        frameTimed = true

        if (!slotFree) {
            current.skippedFrames++

            return
        }

        overflowed[slot] = false
        recording = true
    }

    @JvmStatic private fun open(started: Request): Boolean {
        val environment = GpuProfileBackend.describe()
        val unsupported = GpuProfileBackend.unsupported(environment)

        if (unsupported != null) {
            started.done.accept("Could not start the GPU profiler: $unsupported")

            return false
        }

        if (stamps == null) {
            try {
                stamps = GpuProfileBackend.createStamps(SLOTS * QUERIES_PER_FRAME)
            } catch (error: Throwable) {
                started.done.accept("Could not start the GPU profiler: $error")

                return false
            }
        }

        return open(started, System.nanoTime(), environment) { throw IllegalStateException("The timestamp queries were already created") }
    }

    @JvmStatic internal fun open(started: Request, now: Long, environment: MutableMap<String, String>, create: Supplier<GpuStamps>): Boolean {
        abandoned?.close()
        abandoned = null

        try {
            if (stamps == null)
                stamps = create.get()
        } catch (error: Throwable) {
            started.done.accept("Could not start the GPU profiler: $error")

            return false
        }

        val passLevel = GpuProfileBackend.passLevelOnly(environment)

        if (passLevel)
            environment.put("timing", "per render pass (Apple GPUs resolve timestamps at encoder boundaries)")

        synchronized(presentLock) {
            Arrays.fill(presentFrames, -1L)
            nextPresentFrame = frameId
        }

        session = GpuProfileSession(started, now, environment, passLevel)
        timingPresent = true
        draining = false
        drainFrames = 0
        frameTimed = false
        slot = 0
        slotWaitFrames = 0

        for (i in 0 until SLOTS)
            counts[i] = -1

        return true
    }

    @JvmStatic private fun takePresents(current: GpuProfileSession, last: Long, force: Boolean): Boolean {
        while (nextPresentFrame <= last) {
            val index = (nextPresentFrame % PRESENT_FRAMES).toInt()

            if (presentFrames[index] != nextPresentFrame)
                { nextPresentFrame++; continue }

            if (presentPending[index] && !force)
                return false

            current.frameEnded(presentWaitNanos[index], presentThreads[index], presentPending[index])
            presentFrames[index] = -1L
            nextPresentFrame++
        }

        return true
    }

    @JvmStatic private fun collect(index: Int): Boolean {
        val count = counts[index]

        if (count < 0)
            return true

        val active = stamps ?: return true
        val session = session ?: return true
        val base = index * QUERIES_PER_FRAME

        if (count > 0 && !active.read(base, count * 2, readBuffer))
            return false

        session.addFrame(keys[index], draws[index], readBuffer, count, cpuNanos[index], overflowed[index], keyParts)

        if (count > 0)
            active.recycle(base, count * 2)

        counts[index] = -1

        return true
    }

    @JvmStatic private fun finish(drained: Boolean) {
        val done = session ?: return

        session = null
        recording = false
        draining = false
        timingPresent = false

        synchronized(presentLock) {
            takePresents(done, frameId, true)
        }

        val closing = stamps

        stamps = null

        if (drained)
            closing?.close()
        else
            abandoned = closing

        pipelineIds.clear()

        var summary: String

        try {
            summary = GpuProfileReport.write(done, labelNames, keyParts)
        } catch (error: Throwable) {
            summary = "GPU profile finished, but the report could not be written: $error"
        }

        clearNames()
        done.request.done.accept(summary)
    }

    @JvmStatic private fun clearNames() {
        labelNames.subList(FIXED_LABELS, labelNames.size).clear()
        labelIds.clear()

        for (i in 0 until FIXED_LABELS)
            labelIds.put(labelNames[i], i)

        keyIds.clear()
        keyParts.clear()
        shaderNames.clear()
        passLabel = NO_PASS
        encoderPass = NO_PASS
        drawLabel = UNNAMED
    }

    @JvmStatic fun shutdown() {
        session = null
        request = null
        recording = false
        draining = false
        timingPresent = false

        stamps?.close()
        stamps = null

        abandoned?.close()
        abandoned = null

        pipelineIds.clear()
        clearNames()
    }

    @JvmStatic fun presentStart(): Long = if (timingPresent) System.nanoTime() else 0L

    @JvmStatic fun presentWait(startNanos: Long, present: Boolean) {
        if (timingPresent)
            presentWait(startNanos, present, frameId)
    }

    @JvmStatic fun presentHandedOff(): Long {
        if (!timingPresent)
            return -1L

        synchronized(presentLock) {
            val index = (frameId % PRESENT_FRAMES).toInt()

            if (presentFrames[index] == frameId)
                presentPending[index] = true

            return frameId
        }
    }

    @JvmStatic fun presentWait(startNanos: Long, present: Boolean, frame: Long) {
        if (!timingPresent || frame < 0 || startNanos == 0L)
            return

        val waited = System.nanoTime() - startNanos
        val index = (frame % PRESENT_FRAMES).toInt()

        synchronized(presentLock) {
            if (presentFrames[index] != frame)
                return

            presentWaitNanos[index] += waited

            if (present) {
                presentThreads[index] = Thread.currentThread().name
                presentPending[index] = false
            }
        }
    }

    @JvmStatic fun label(name: String): Int {
        var id = labelIds.getInt(name)

        if (id < 0) {
            id = labelNames.size
            labelNames.add(name)
            labelIds.put(name, id)
        }

        return id
    }

    @JvmStatic fun pass(label: Supplier<String>?) {
        val name = if (label == null) null else label.get()

        passLabel = if (name == null) UNNAMED else label(name)
        drawLabel = UNNAMED
    }

    @JvmStatic fun pass(label: String) {
        passLabel = label(label)
        drawLabel = UNNAMED
    }

    @JvmStatic fun passName(): String = labelNames.getOrNull(passLabel) ?: "?"

    @JvmStatic fun renamePass(label: String) {
        passLabel = label(label)
    }

    @JvmStatic fun labels(): Long = (passLabel.toLong() shl 32) or (drawLabel.toLong() and 0xFFFFFFFFL)

    @JvmStatic fun restoreLabels(labels: Long) {
        passLabel = (labels ushr 32).toInt()
        drawLabel = labels.toInt()
    }

    @JvmStatic fun <T> pipeline(pipeline: T, name: Function<T, String>) {
        var id = pipelineIds.getInt(pipeline)

        if (id < 0) {
            id = label(name.apply(pipeline))
            pipelineIds.put(pipeline, id)
        }

        drawLabel = id
    }

    @JvmStatic fun legacyLabel(name: String?) {
        legacyLabel = name
    }

    @JvmStatic fun legacyLabel(): String? = legacyLabel

    @JvmStatic fun shaderName(program: Any?, name: String) {
        if (program != null)
            shaderNames.putIfAbsent(program, name)
    }

    @JvmStatic fun shaderName(program: Any?): String = if (program == null) "(no shader)" else shaderNames.getOrDefault(program, "(unnamed shader)")

    @JvmStatic fun key(pass: Int, label: Int): Int {
        val packed = (pass.toLong() shl 32) or (label.toLong() and 0xFFFFFFFFL)
        var id = keyIds[packed]

        if (id < 0) {
            id = keyParts.size
            keyParts.add(longArrayOf(pass.toLong(), label.toLong()))
            keyIds.put(packed, id)
        }

        return id
    }

    @JvmStatic fun beginDraw(context: Any?, drawCount: Int) {
        begin(context, key(passLabel, drawLabel), drawCount)
    }

    @JvmStatic fun beginDraw(context: Any?, label: String, drawCount: Int) {
        begin(context, key(passLabel, label(label)), drawCount)
    }

    @JvmStatic fun beginPass(context: Any?) {
        encoderPass = passLabel
        begin(context, key(passLabel, PASS_BEGIN), 0)
    }

    @JvmStatic fun passContinued() {
        val session = session ?: return
        if (session.passLevel)
            session.mergePasses(encoderPass, passLabel)
    }

    @JvmStatic fun beginOp(context: Any?, op: Int) {
        begin(context, key(ENCODER, op), 0)
    }

    @JvmStatic fun begin(context: Any?, key: Int, drawCount: Int) {
        val stamps = stamps
        if (depth++ != 0 || stamps == null || !stamps.accepts(context))
            return

        open(context, key, drawCount)
    }

    @JvmStatic fun end(context: Any?) {
        if (depth == 0 || --depth != 0 || !sampleOpen)
            return

        close(context)
    }

    @JvmStatic fun discard() {
        if (sampleOpen)
            keys[slot][cursor] = DISCARDED
    }

    @JvmStatic fun beginFlush(context: Any?, op: Int): Boolean {
        val stamps = stamps
        if (!recording || context == null || flushOpen || stamps == null || !stamps.accepts(context))
            return false

        resumeAfterFlush = sampleOpen

        if (sampleOpen) {
            resumeKey = keys[slot][cursor]
            close(context)
        }

        open(context, key(ENCODER, op), 0)
        flushOpen = sampleOpen
        return flushOpen
    }

    @JvmStatic fun endFlush(context: Any?) {
        if (!flushOpen)
            return

        flushOpen = false
        close(context)

        if (resumeAfterFlush)
            open(context, resumeKey, CONTINUED)
    }

    @JvmStatic private fun open(context: Any?, key: Int, drawCount: Int) {
        stamps?.settle(context)

        if (cursor == SAMPLES_PER_FRAME) {
            overflowed[slot] = true

            return
        }

        stamps?.write(slot * QUERIES_PER_FRAME + cursor * 2, context)
        keys[slot][cursor] = key
        draws[slot][cursor] = drawCount
        sampleOpen = true
    }

    @JvmStatic private fun close(context: Any?) {
        stamps?.settle(context)

        if (!sampleOpen)
            return

        sampleOpen = false
        stamps?.write(slot * QUERIES_PER_FRAME + cursor * 2 + 1, context)
        cursor++
    }
}
