package org.polyfrost.polydium.client.perf

import org.polyfrost.polydium.client.PolydiumToggles

object ClientLightBudget {
    private const val BUDGET_NS = 2_000_000L
    private const val MAX_DELAY_NS = 50_000_000L

    private var start = 0L
    private var deferredSince = 0L
    private var deferred = false
    private var tickFrame = false
    private var flushing = false

    @JvmField var ticked = false

    @JvmField var flush = false

    @JvmStatic fun begin(client: Boolean) {
        if (!client) {
            return
        }
        start = System.nanoTime()
        flushing = flush
        flush = false
        tickFrame = ticked && PolydiumToggles.clientLightBudget
        ticked = false
        if (!deferred) {
            deferredSince = 0L
        }
        deferred = false
    }

    @JvmStatic fun takeNext(client: Boolean): Boolean {
        if (!client || flushing || !PolydiumToggles.clientLightBudget) {
            return true
        }
        val now = System.nanoTime()
        if (!tickFrame && now - start < BUDGET_NS) {
            return true
        }
        if (deferredSince == 0L) {
            deferredSince = start
        }
        if (now - deferredSince > MAX_DELAY_NS) {
            return true
        }
        deferred = true
        return false
    }
}
