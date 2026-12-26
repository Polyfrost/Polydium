package org.polyfrost.polydium.compat

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet

class XaeroRegionScanGate {
    private var previous = ReferenceOpenHashSet<Any>()
    private var pending = ReferenceOpenHashSet<Any>()
    private var current: Any? = null
    private var pass = 0

    fun scan(region: Any): Boolean {
        current = region
        return previous.contains(region) || ((pass + System.identityHashCode(region)) and IDLE_PASS_MASK) == 0
    }

    fun markPending() {
        pending.add(current)
    }

    fun endPass() {
        val swap = previous
        previous = pending
        pending = swap
        pending.clear()
        current = null
        pass++
    }

    companion object {
        private const val IDLE_PASS_MASK = 7
    }
}
