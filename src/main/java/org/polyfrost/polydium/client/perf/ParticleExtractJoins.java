package org.polyfrost.polydium.client.perf;

/**
 * Which of the joins that protect a particle extraction left running have been seen running (Overlapped Particle
 * Extraction). A join another mod's rewrite removed never runs, so it never shows up here and overlap stays off.
 * Without game types so it can be tested. Render thread only.
 */
public final class ParticleExtractJoins {
    public enum Join {
        SUBMIT, DISPATCH, TICK, SET_LEVEL, CLEAR_PARTICLES
    }

    private static final int ALL = (1 << Join.values().length) - 1;
    private int seen;

    public void seen(Join join) {
        this.seen |= 1 << join.ordinal();
    }

    public boolean hasSeen(Join join) {
        return (this.seen & 1 << join.ordinal()) != 0;
    }

    public boolean allSeen() {
        return this.seen == ALL;
    }
}
