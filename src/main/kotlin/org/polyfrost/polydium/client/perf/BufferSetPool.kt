package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.objects.ObjectArrayList
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet

import java.util.function.Function

class BufferSetPool : Function<Any, Any> {
    private val free = ObjectArrayList<ReferenceLinkedOpenHashSet<Any>>()

    override fun apply(key: Any): Any = this.take()

    fun take(): ReferenceLinkedOpenHashSet<Any> = if (this.free.isEmpty()) ReferenceLinkedOpenHashSet() else this.free.pop()

    @Suppress("UNCHECKED_CAST") // a cleared set holds no elements, so any element type is safe
    fun release(set: Any?) {
        if (set !is ReferenceLinkedOpenHashSet<*> || this.free.size >= MAX_POOLED) {
            return
        }
        var i = 0
        val n = this.free.size
        while (i < n) {
            if (this.free[i] === set) {
                return
            }
            i++
        }
        set.clear()
        this.free.push(set as ReferenceLinkedOpenHashSet<Any>)
    }

    fun pooled(): Int = this.free.size

    companion object {
        const val MAX_POOLED = 256
    }
}
