package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
object RecyclePolling {
    private var pendingFrame = -1L
    private var lowestPending = 0L

    @JvmField var glSubmitIndex = -1L

    @JvmStatic fun isKnownPending(submitIndex: Long): Boolean = pendingFrame == PerfClock.frame && submitIndex >= lowestPending

    @JvmStatic fun isGlInFlight(submitIndex: Long): Boolean = glSubmitIndex >= 0L && submitIndex >= glSubmitIndex - 1L

    @JvmStatic fun markPending(submitIndex: Long) {
        if (pendingFrame != PerfClock.frame) {
            pendingFrame = PerfClock.frame
            lowestPending = submitIndex
        } else if (submitIndex < lowestPending) {
            lowestPending = submitIndex
        }
    }
}
//?}
