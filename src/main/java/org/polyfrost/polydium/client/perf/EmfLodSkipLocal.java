package org.polyfrost.polydium.client.perf;

/** Clears by writing null: EMF clears far more often than it sets, and removal makes the next read rebuild the entry. */
public final class EmfLodSkipLocal extends ThreadLocal<Boolean> {
    @Override
    public void remove() {
        if (this.get() != null) {
            this.set(null);
        }
    }
}
