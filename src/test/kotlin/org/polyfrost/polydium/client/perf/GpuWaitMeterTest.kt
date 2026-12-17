package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.lang.reflect.Modifier

class GpuWaitMeterTest {
    private val window = 500_000_000L
    private var now = 0L

    @BeforeEach
    fun reset() {
        for (field in GpuWaitMeter::class.java.declaredFields) {
            if (!Modifier.isStatic(field.modifiers) || Modifier.isFinal(field.modifiers))
                continue
            field.isAccessible = true
            when (field.type) {
                java.lang.Long.TYPE -> field.setLong(null, 0L)
                Integer.TYPE -> field.setInt(null, 0)
                java.lang.Double.TYPE -> field.setDouble(null, 0.0)
                java.lang.Boolean.TYPE -> field.setBoolean(null, false)
            }
        }
        now = 0L
    }

    private fun setLong(name: String, value: Long) =
        GpuWaitMeter::class.java.getDeclaredField(name).apply { isAccessible = true }.setLong(null, value)

    /**
     * One 500 ms window of a machine whose render thread spends [cpuMs] per frame and whose GPU spends [gpuMs]; culling,
     * while engaged, costs [cullMs] of render-thread time, removes [saved] of the GPU work and [cpuSaved] ms of other
     * render-thread work. [tested] is false while no depth result has arrived yet. Returns whether it ran.
     */
    private fun window(cpuMs: Double, gpuMs: Double, cullMs: Double, saved: Double, cpuSaved: Double = 0.0, tested: Boolean = true): Boolean {
        val culling = GpuWaitMeter.cullingPays()
        val cpu = cpuMs + if (culling) cullMs - cpuSaved else 0.0
        val gpu = gpuMs * if (culling) 1.0 - saved else 1.0
        val frame = maxOf(cpu, gpu)
        val frames = (window / (frame * 1e6)).toInt()

        setLong("windowStart", now)
        repeat(frames) { GpuWaitMeter.frame() }
        if (culling)
            GpuWaitMeter.addCullFrame((cullMs * 1e6 * frames).toLong(), tested, tested)

        now += window
        setLong("waitStart", now - ((frame - cpu) * 1e6 * frames).toLong())
        GpuWaitMeter.endWait(now)

        return culling
    }

    private fun windowsOn(cpuMs: Double, gpuMs: Double, cullMs: Double, saved: Double, cpuSaved: Double = 0.0, windows: Int = 120) =
        (1..windows).count { window(cpuMs, gpuMs, cullMs, saved, cpuSaved) }

    /** One 500 ms window with a fixed [frames], [waitedMs] and [costMs] of culling cost; returns whether culling ran. */
    private fun fixed(frames: Int, waitedMs: Double, costMs: Double): Boolean {
        val culling = GpuWaitMeter.cullingPays()

        setLong("windowStart", now)
        repeat(frames) { GpuWaitMeter.frame() }
        if (culling)
            GpuWaitMeter.addCullFrame((costMs * 1e6).toLong(), true, true)
        else
            GpuWaitMeter.addCullCost((costMs * 1e6).toLong())

        now += window
        setLong("waitStart", now - (waitedMs * 1e6).toLong())
        GpuWaitMeter.endWait(now)

        return culling
    }

    private fun field(name: String) = GpuWaitMeter::class.java.getDeclaredField(name).apply { isAccessible = true }

    @Test
    fun `fast GPU with a busy wait but nothing to gain stays mostly off`() {
        // RTX 2080 in fly (combined4 spark, Vulkan): ~19% of the render thread waits on the GPU without culling and ~22%
        // with it, so culling frees no GPU time (the depth capture adds a little); it costs ~0.03 ms a frame on average.
        val on = windowsOn(cpuMs = 0.45, gpuMs = 0.55, cullMs = 0.03, saved = -0.02)

        assertTrue(on <= 12, "culling ran $on of 120 windows")
    }

    @Test
    fun `GPU-bound machine where culling hides nothing useful stays mostly off`() {
        val on = windowsOn(cpuMs = 5.0, gpuMs = 12.0, cullMs = 0.3, saved = 0.0)

        assertTrue(on <= 12, "culling ran $on of 120 windows")
    }

    @Test
    fun `frame time drift under the noise margin does not keep useless culling on`() {
        val on = (0 until 120).count { window(cpuMs = 5.0, gpuMs = 12.0 + 0.25 * Math.sin(it * 0.5), cullMs = 0.3, saved = 0.0) }

        assertTrue(on <= 12, "culling ran $on of 120 windows")
    }

    @Test
    fun `a trial whose depth result arrives a window late is still measured`() {
        val on = (0 until 120).count {
            window(cpuMs = 5.0, gpuMs = 12.0, cullMs = 0.3, saved = 0.0, tested = field("cullWindows").getInt(null) > 0)
        }

        assertTrue(on <= 18, "culling ran $on of 120 windows")
    }

    @Test
    fun `a window without world frames is no baseline`() {
        setLong("waitStart", 480_000_000L)
        now = window
        GpuWaitMeter.endWait(now)

        val on = windowsOn(cpuMs = 5.0, gpuMs = 12.0, cullMs = 0.3, saved = 0.2, windows = 3)

        assertTrue(on == 3 && field("failures").getInt(null) == 0, "on $on, failures ${field("failures").getInt(null)}")
    }

    @Test
    fun `GPU-bound machine where culling frees GPU time keeps it on`() {
        val on = windowsOn(cpuMs = 5.0, gpuMs = 12.0, cullMs = 0.3, saved = 0.2)

        assertTrue(on >= 110, "culling ran only $on of 120 windows")
    }

    @Test
    fun `CPU-bound machine never engages`() {
        val on = windowsOn(cpuMs = 2.0, gpuMs = 1.0, cullMs = 0.1, saved = 0.5)

        assertTrue(on == 0, "culling ran $on of 120 windows")
    }

    @Test
    fun `retries after a failed trial grow further apart`() {
        val starts = mutableListOf<Int>()
        var last = false

        for (index in 0 until 240) {
            val on = window(cpuMs = 0.50, gpuMs = 0.55, cullMs = 0.08, saved = 0.0)
            if (on && !last)
                starts.add(index)
            last = on
        }

        val gaps = starts.zipWithNext { a, b -> b - a }
        assertTrue(gaps.size >= 3 && gaps.zipWithNext().all { (a, b) -> b >= a } && gaps.last() > gaps.first(), "trial starts $starts")
    }

    @Test
    fun `culling that also saves render-thread work keeps it on`() {
        val on = windowsOn(cpuMs = 10.0, gpuMs = 12.0, cullMs = 1.0, saved = 0.2, cpuSaved = 4.0)

        assertTrue(on >= 110, "culling ran only $on of 120 windows")
    }

    @Test
    fun `GPU load rising during a long run keeps useful culling on`() {
        val on = (0 until 120).count { window(cpuMs = 5.0, gpuMs = 12.0 + it * 0.1, cullMs = 0.3, saved = 0.2) }

        assertTrue(on >= 110, "culling ran only $on of 120 windows")
    }

    @Test
    fun `a trial that hides nothing keeps the failure streak`() {
        setLong("windowStart", 0L)
        setLong("waitStart", 450_000_000L)
        field("culled").setLong(null, 10_000_000L)
        field("frames").setInt(null, 50)
        field("cullWindows").setInt(null, 1)
        field("failures").setInt(null, 3)
        field("warm").setInt(null, 2)
        field("cullingRan").setBoolean(null, true)
        field("cullingTested").setBoolean(null, true)
        field("waitPerFrameOff").setDouble(null, 7_000_000.0)
        field("frameTimeOff").setDouble(null, 12_000_000.0)

        GpuWaitMeter.endWait(window)

        assertTrue(field("failures").getInt(null) == 4, "failures ${field("failures").getInt(null)}")
    }

    @Test
    fun `startup cost in the first warm window does not reject useful culling`() {
        var streak = 0
        val on = (0 until 120).count {
            val culling = GpuWaitMeter.cullingPays()
            streak = if (culling) streak + 1 else 0
            when {
                !culling -> fixed(frames = 50, waitedMs = 250.0, costMs = 0.0)
                streak == 1 -> fixed(frames = 50, waitedMs = 250.0, costMs = 0.0)
                streak == 2 -> fixed(frames = 50, waitedMs = 200.0, costMs = 50.0)
                else -> fixed(frames = 56, waitedMs = 219.4, costMs = 2.8)
            }
        }

        assertTrue(on >= 110, "culling ran only $on of 120 windows")
    }

    @Test
    fun `teardown in the first off window is no baseline`() {
        field("cullShare").setDouble(null, 0.012)
        field("cullWindows").setInt(null, 60)

        val teardown = fixed(frames = 30, waitedMs = 90.0, costMs = 60.0)
        val clean = fixed(frames = 30, waitedMs = 150.0, costMs = 0.0)
        val on = (0 until 4).count { fixed(frames = 30, waitedMs = 84.0, costMs = 6.0) }

        assertTrue(!teardown && !clean && on == 4 && field("failures").getInt(null) == 0, "on $on, failures ${field("failures").getInt(null)}")
    }
}
