package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.commands.GpuFence
import java.util.ArrayDeque
import java.util.function.IntFunction
import java.util.function.Supplier

// Buffers written once and read by one game frame. A buffer comes back once the fence after its frame has signaled, and is
// closed when nothing has needed it for a while.
class FrameBufferPool<B : AutoCloseable>(private val factory: IntFunction<B>, private val fences: Supplier<GpuFence>) {
    private val free = ArrayList<Entry<B>>()
    private val pending = ArrayDeque<Pending<B>>()
    private var used = ArrayList<Entry<B>>()

    private class Entry<B>(@JvmField val buffer: B, @JvmField val size: Int) {
        @JvmField var idle = 0
    }

    private class Pending<B>(@JvmField val buffers: List<Entry<B>>, @JvmField val fence: GpuFence)

    fun acquire(size: Int): B {
        for (i in this.free.size - 1 downTo 0) {
            if (this.free[i].size == size) {
                val entry = this.free.removeAt(i)
                entry.idle = 0
                this.used.add(entry)
                return entry.buffer
            }
        }
        val entry = Entry(this.factory.apply(size), size)
        this.used.add(entry)
        return entry.buffer
    }

    fun endFrame() {
        if (!this.used.isEmpty()) {
            this.pending.add(Pending(this.used, this.fences.get()))
            this.used = ArrayList(2)
        }
        for (i in this.free.size - 1 downTo 0) {
            if (++this.free[i].idle > MAX_IDLE_FRAMES) {
                close(this.free.removeAt(i).buffer)
            }
        }
        while (!this.pending.isEmpty() && this.pending.element().fence.awaitCompletion(0L)) {
            val done = this.pending.remove()
            done.fence.close()
            this.free.addAll(done.buffers)
        }
    }

    // The game is closing: whatever the GPU still reads, the device destroys only once it is done
    fun close() {
        while (!this.pending.isEmpty()) {
            val last = this.pending.remove()
            last.fence.close()
            this.free.addAll(last.buffers)
        }
        this.free.addAll(this.used)
        this.used.clear()
        while (!this.free.isEmpty()) {
            close(this.free.removeAt(this.free.size - 1).buffer)
        }
    }

    private fun close(buffer: AutoCloseable) {
        try {
            buffer.close()
        } catch (e: Exception) {
            throw IllegalStateException("Failed to close a frame buffer", e)
        }
    }

    companion object {
        internal const val MAX_IDLE_FRAMES = 120
    }
}
//?}
