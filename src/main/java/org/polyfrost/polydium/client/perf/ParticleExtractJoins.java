package org.polyfrost.polydium.client.perf;

/**
 * Which of the joins that protect a particle extraction left running have been seen running. A join another mod's
 * rewrite removed never runs, so it never shows up here and every extraction is finished on the spot.
 * Without game types so it can be tested. Render thread only.
 */
public final class ParticleExtractJoins {
    public enum Join {
        SUBMIT, DISPATCH, TICK, SET_LEVEL, CLEAR_PARTICLES/*? if >= 26.1 && < 26.2 {*//*, ALL_CHANGED*//*?}*/
    }

    private static final int ALL = (1 << Join.values().length) - 1;
    private int seen;

    public void seen(Join join) {
        this.seen |= 1 << join.ordinal();
    }

    public boolean allSeen() {
        return this.seen == ALL;
    }
}
