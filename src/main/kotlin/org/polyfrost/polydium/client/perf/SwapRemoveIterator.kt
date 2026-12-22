package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.objects.ObjectIterator

import java.util.NoSuchElementException
import java.util.function.Consumer

// Unordered iterator over a reusable list; remove() swaps the last element into the hole in O(1)
class SwapRemoveIterator<V>(private val onRemove: Consumer<V>) : ObjectIterator<V> {
    @JvmField val list = ArrayList<V>()
    private var index = 0

    fun restart(): SwapRemoveIterator<V> {
        this.index = 0
        return this
    }

    override fun hasNext(): Boolean = this.index < this.list.size

    override fun next(): V {
        if (!this.hasNext()) {
            throw NoSuchElementException()
        }
        return this.list[this.index++]
    }

    override fun remove() {
        if (this.index == 0) {
            error("next() was not called")
        }
        val removed = this.list[--this.index]
        val last = this.list.removeLast()
        if (this.index < this.list.size) {
            this.list.set(this.index, last)
        }
        this.onRemove.accept(removed)
    }
}
