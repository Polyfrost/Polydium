package org.polyfrost.polydium.client.perf

/**
 * Which of the joins that protect a particle extraction left running have been seen running. A join another mod's
 * rewrite removed never runs, so it never shows up here and every extraction is finished on the spot.
 * Without game types so it can be tested. Render thread only.
 */
class ParticleExtractJoins {
    enum class Join {
        SUBMIT,
        DISPATCH,
        TICK,
        SET_LEVEL,
        CLEAR_PARTICLES,
        //? if >= 26.1 && < 26.2
        //ALL_CHANGED,
    }

    private var seen = 0

    fun seen(join: Join) {
        this.seen = this.seen or (1 shl join.ordinal)
    }

    fun allSeen(): Boolean = this.seen == ALL

    private companion object {
        private val ALL = (1 shl Join.entries.size) - 1
    }
}
