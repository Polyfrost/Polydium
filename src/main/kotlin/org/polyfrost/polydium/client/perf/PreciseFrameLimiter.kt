package org.polyfrost.polydium.client.perf

//? if < 26.1 {
/*import org.lwjgl.glfw.GLFW
import org.polyfrost.polydium.compat.Mods

import java.util.concurrent.locks.LockSupport

object PreciseFrameLimiter {
    private const val SPIN_NANOS = 500_000L
    private const val MAX_OVERSHOOT_SAMPLE = 25_000_000L
    private const val MAX_AVERAGE_OVERSHOOT = 2_000_000L
    private val POLL_EVENTS = !ixerisActive()
    private var lastFrame = System.nanoTime()
    private var averageOvershoot = 0L

    @JvmStatic fun limit(fps: Int) {
        val due = due(lastFrame, System.nanoTime(), 1_000_000_000L / fps)
        var remaining: Long
        var parked = false
        while (((due - System.nanoTime()).also { remaining = it }) > 0L) {
            if (remaining > averageOvershoot + SPIN_NANOS) {
                val sleep = remaining - averageOvershoot - SPIN_NANOS
                val start = System.nanoTime()
                LockSupport.parkNanos(sleep)
                parked = true
                averageOvershoot = averageOvershoot(averageOvershoot, System.nanoTime() - start - sleep)
                if (POLL_EVENTS) {
                    GLFW.glfwPollEvents()
                }
            } else {
                Thread.onSpinWait()
            }
        }
        if (!parked) {
            averageOvershoot -= averageOvershoot shr 4
        }
        lastFrame = due
    }

    @JvmStatic private fun ixerisActive(): Boolean {
        if (!Mods.loaded("ixeris")) {
            return false
        }
        try {
            val config = Class.forName("me.decce.ixeris.core.Ixeris").getMethod("getConfig").invoke(null)
            return config.javaClass.getMethod("isEnabled").invoke(config) as Boolean
        } catch (ignored: ReflectiveOperationException) {
            return false
            } catch (ignored: RuntimeException) {
            return false
            }
    }

    @JvmStatic internal fun due(last: Long, now: Long, interval: Long): Long {
        val due = last + interval
        return if (now - due > interval) now else due
    }

    @JvmStatic internal fun averageOvershoot(average: Long, overshoot: Long): Long {
        if (overshoot <= 0L || overshoot >= MAX_OVERSHOOT_SAMPLE) {
            return average
        }
        return Math.min((0.1 * overshoot + 0.9 * average).toLong(), MAX_AVERAGE_OVERSHOOT)
    }

    @JvmStatic fun main(args: Array<String>) {
        check(averageOvershoot(0L, 1_000_000L) == 100_000L, "oversleep raises the margin")
        check(averageOvershoot(500_000L, -1L) == 500_000L, "early wake keeps the margin")
        check(averageOvershoot(500_000L, 30_000_000L) == 500_000L, "stall spikes are ignored")
        check(averageOvershoot(1_990_000L, 20_000_000L) == MAX_AVERAGE_OVERSHOOT, "margin is capped")
        check(due(0L, 400L, 1000L) == 1000L, "early frame waits for the schedule")
        check(due(0L, 1500L, 1000L) == 1000L, "late frame does not wait and keeps the schedule")
        check(due(0L, 2000L, 1000L) == 1000L, "exactly one interval behind keeps the schedule")
        check(due(0L, 2001L, 1000L) == 2001L, "more than one interval behind restarts")
    }

    @JvmStatic private fun check(ok: Boolean, what: String) {
        if (!ok) {
            throw AssertionError(what)
        }
    }
}
*///?}
