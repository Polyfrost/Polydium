package org.polyfrost.polydium.vulkan

import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import it.unimi.dsi.fastutil.objects.ReferenceList

class DestructionQueue<T>(internalQueueCount: Int, private val destroyCallback: Destroyer<T>) : AutoCloseable {
    private val destructionQueues: ReferenceList<ReferenceArrayList<T>> = ReferenceArrayList(internalQueueCount)
    private var currentDestructionQueueIndex = 0

    init {

        for (i in 0 until internalQueueCount) {
            this.destructionQueues.add(ReferenceArrayList())
        }
    }

    override fun close() {
        var i = 0
        while (i < this.destructionQueues.size) {
            if (this.rotate()) {
                i = 0
            }
            i++
        }
    }

    fun rotate(): Boolean {
        this.currentDestructionQueueIndex++
        this.currentDestructionQueueIndex = this.currentDestructionQueueIndex % this.destructionQueues.size
        val currentQueue = this.destructionQueues.set(this.currentDestructionQueueIndex, ReferenceArrayList())
        if (currentQueue.isEmpty()) {
            return false
        } else {
            this.destroyCallback.begin(currentQueue.size)
            for (i in 0 until currentQueue.size) {
                this.destroyCallback.destroy(currentQueue[i])
            }
            this.destroyCallback.end()
            return true
        }
    }

    fun add(t: T) {
        val currentQueue = this.destructionQueues[this.currentDestructionQueueIndex]
        currentQueue.add(t)
    }

    fun interface Destroyer<T> {
        fun begin(count: Int) {
        }

        fun destroy(destroyable: T)

        fun end() {
        }
    }
}
