package org.polyfrost.polydium.client.perf

import java.lang.ref.WeakReference

class DebugTextCache {
    private var lines: List<String>? = null
    private var level = WeakReference<Any>(null)
    private var chunk = 0L
    private var flags = 0
    private var at = 0L
    private var fpsIndex = -1

    fun get(level: Any, chunk: Long, flags: Int, now: Long, fps: String?): List<String>? {
        val lines = this.lines
        if (lines == null || now - this.at >= INTERVAL_NANOS || chunk != this.chunk || flags != this.flags || !this.level.refersTo(level)) {
            return null
        }
        val copy = ArrayList<String>(lines)
        if (this.fpsIndex >= 0 && fps != null) {
            copy.set(this.fpsIndex, fps)
        }
        return copy
    }

    fun put(lines: List<String>, level: Any, chunk: Long, flags: Int, now: Long, fps: String?) {
        this.lines = ArrayList(lines)
        if (!this.level.refersTo(level)) {
            this.level = WeakReference(level)
        }
        this.chunk = chunk
        this.flags = flags
        this.at = now
        this.fpsIndex = -1
        if (fps != null) {
            var i = 0
            val size = lines.size
            while (i < size) {
                if (lines[i] === fps) {
                    this.fpsIndex = i
                    break
                }
                i++
            }
        }
    }

    companion object {
        private val INTERVAL_NANOS = Integer.getInteger("polydium.debugEntryCacheMs", 250) * 1_000_000L
    }
}
