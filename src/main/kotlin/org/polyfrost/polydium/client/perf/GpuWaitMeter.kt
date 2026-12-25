package org.polyfrost.polydium.client.perf

object GpuWaitMeter {
    private const val WINDOW = 500_000_000L
    private const val DECAY = 0.95
    private const val MIN_WAIT = 0.02
    private const val NO_GAIN = 2.0
    private const val PROBE_AT = 60
    private const val NOISE = 0.03
    private const val MAX_FAILURES = 5

    private var windowStart = System.nanoTime()
    private var waited = 0L
    private var waitStart = 0L
    private var culled = 0L
    private var frames = 0
    private var cullWindows = 0
    private var failures = 0
    private var warm = 0
    private var cullingRan = false
    private var cullingTested = false
    private var cullingHid = false
    private var cullingPays = false
    private var share = 0.0
    private var waitWithoutCulling = 0.0
    private var cullShare = 0.0
    private var teardown = 0.0
    private var waitPerFrameOff = 0.0
    private var frameTimeOff = 0.0

    @JvmStatic fun beginWait() {
        waitStart = System.nanoTime()
    }

    @JvmStatic fun endWait() {
        endWait(System.nanoTime())
    }

    @JvmStatic internal fun endWait(now: Long) {
        waited += now - waitStart

        if (now - windowStart < WINDOW)
            return

        val span = now - windowStart

        share = waited.toDouble() / span

        var trial = false
        var settled = true

        if (cullingRan) {
            if (warm > 0) {
                cullShare = culled.toDouble() / span
                teardown = 0.0
            }

            waitWithoutCulling = Math.max(share, waitWithoutCulling * DECAY)

            val measured = cullingTested && warm == 2 && frameTimeOff > 0.0 && frames > 0
            val margin = frameTimeOff * NOISE
            val frameTime = span.toDouble() / frames
            val gains = measured && (frameTime < frameTimeOff - margin
                || (frameTime <= frameTimeOff + margin && (waited + culled).toDouble() / frames < waitPerFrameOff - margin))

            if (measured)
                frameTimeOff = 0.0

            if (cullingTested && (!cullingHid || (measured && !gains))) {
                penalize()
            } else {
                trial = warm < 2

                if (gains)
                    failures = 0
            }

            warm = if (cullingTested) warm + 1 else 0
            cullWindows++
        } else {
            settled = cullWindows == 0
            waitWithoutCulling = share

            if (settled) {
                waitPerFrameOff = if (frames > 0) waited.toDouble() / frames else 0.0
                frameTimeOff = if (frames > 0) span.toDouble() / frames else 0.0
            }

            cullShare *= DECAY
            teardown = Math.max(teardown * DECAY, culled.toDouble() / span)

            cullWindows = 0
            warm = 0
        }

        cullingPays = (trial || waitWithoutCulling > Math.max(cullShare + teardown, MIN_WAIT)) && cullWindows < PROBE_AT && settled
        windowStart = now
        waited = 0L
        culled = 0L
        frames = 0
        cullingRan = false
        cullingTested = false
        cullingHid = false
    }

    @JvmStatic private fun penalize() {
        cullShare = Math.max(cullShare, waitWithoutCulling * Math.scalb(NO_GAIN, failures))
        failures = Math.min(failures + 1, MAX_FAILURES)
    }

    @JvmStatic fun addCullFrame(nanos: Long, tested: Boolean, hiding: Boolean) {
        culled += nanos
        cullingRan = true
        cullingTested = cullingTested or tested
        cullingHid = cullingHid or hiding
    }

    @JvmStatic fun frame() {
        frames++
    }

    @JvmStatic fun addCullCost(nanos: Long) {
        culled += nanos
    }

    @JvmStatic fun cullingPays(): Boolean = cullingPays

    @JvmStatic fun waitShare(): Double = share
}
