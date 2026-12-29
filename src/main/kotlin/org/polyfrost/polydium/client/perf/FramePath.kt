package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
object FramePath {
    private const val WINDOW_FRAMES = 128
    private const val PROBE_WINDOWS = 16
    private const val MAX_PROBE_WINDOWS = PROBE_WINDOWS shl 3
    private const val BLOCKED_LIMIT = 0.20

    private var worker = false
    private var frameUsesWorker = false
    private var frameEligible = false
    private var lastSubmit = 0L
    private var windowFrameNanos = 0L
    private var windowWaitNanos = 0L
    private var windowAcquireNanos = 0L
    private var windowFrames = 0
    private var workerFrameNanos = 0L
    private var inlineFrameNanos = 0L
    private var workerAge = Int.MAX_VALUE / 2
    private var inlineAge = Int.MAX_VALUE / 2
    private var probeWindows = PROBE_WINDOWS

    @JvmStatic fun beginFrame(eligible: Boolean): Boolean {
        frameEligible = eligible
        frameUsesWorker = eligible && worker

        return frameUsesWorker
    }

    @JvmStatic fun nextFrameAcquiresEarly(eligible: Boolean): Boolean = eligible && !worker

    @JvmStatic fun frameUsesWorker(): Boolean = frameUsesWorker

    @JvmStatic fun recordGpuWait(nanos: Long) {
        windowWaitNanos += nanos
    }

    @JvmStatic fun recordAcquire(nanos: Long) {
        windowAcquireNanos += nanos
    }

    @JvmStatic fun frameSubmitted() {
        frameSubmitted(System.nanoTime())
    }

    @JvmStatic internal fun frameSubmitted(now: Long) {
        if (lastSubmit == 0L) {
            lastSubmit = now

            return
        }

        val frameNanos = now - lastSubmit

        lastSubmit = now

        if (!frameEligible) {
            reset(now)

            return
        }

        windowFrameNanos += frameNanos
        windowFrames++

        if (windowFrames < WINDOW_FRAMES)
            return

        val average = windowFrameNanos / windowFrames

        workerAge++
        inlineAge++

        if (worker) {
            workerFrameNanos = average
            workerAge = 0
            if (inlineAge <= PROBE_WINDOWS) {
                worker = average < inlineFrameNanos
                probeWindows = if (worker) PROBE_WINDOWS else Math.min(probeWindows * 2, MAX_PROBE_WINDOWS)
            } else {
                worker = windowAcquireNanos + windowWaitNanos <= windowFrameNanos * BLOCKED_LIMIT
            }
        } else {
            inlineFrameNanos = average
            inlineAge = 0
            worker = workerAge > probeWindows || workerFrameNanos < average
        }

        resetWindow()
    }

    @JvmStatic fun reset() {
        reset(0L)
    }

    @JvmStatic private fun reset(now: Long) {
        worker = false
        lastSubmit = now
        workerAge = Int.MAX_VALUE / 2
        inlineAge = Int.MAX_VALUE / 2
        probeWindows = PROBE_WINDOWS
        resetWindow()
    }

    @JvmStatic private fun resetWindow() {
        windowFrameNanos = 0L
        windowWaitNanos = 0L
        windowAcquireNanos = 0L
        windowFrames = 0
    }
}
//?}
